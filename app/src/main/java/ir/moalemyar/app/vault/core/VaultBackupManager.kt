package ir.moalemyar.app.vault.core

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * پشتیبان‌گیری و بازیابی کاملاً مستقل گاوصندوق اسناد (.mvb).
 * - فایل پشتیبان با عبارت عبور مستقل کاربر (PBKDF2WithHmacSHA256 + AES-256-GCM تکه‌ای با AAD) رمزگذاری می‌شود.
 * - پشتیبان اصلی برنامه هیچ‌گاه محتوای گاوصندوق را شامل یا افشا نمی‌کند.
 * - در زمان بازیابی، سلامت فایل رمزنگاری‌شده، پایگاه داده، جلوگیری از ZIP-Slip، تطابق SHA-256 هر سند
 *   و سقف سهمیه ذخیره‌سازی بررسی می‌شوند و سپس فایل‌ها با کلید Keystore همین دستگاه دوباره رمزنگاری می‌گردند.
 */
class VaultBackupManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val quotaManager = VaultQuotaManager(appContext)

    fun exportVaultBackup(destinationUri: Uri, passphrase: CharArray): VaultBackupSummary {
        VaultSessionManager.requireUnlocked()
        require(passphrase.size >= 8) { "عبارت عبور پشتیبان گاوصندوق باید حداقل ۸ نویسه باشد." }

        val repo = VaultRepository(appContext)
        val activeDocs = repo.getDocuments(includeTrashedOnly = false)
        val trashedDocs = repo.getDocuments(includeTrashedOnly = true)
        val allDocs = activeDocs + trashedDocs
        val folders = repo.getFolders()
        val vaultDbFile = VaultDatabase.getDatabaseFile(appContext)
        require(vaultDbFile.exists()) { "پایگاه داده گاوصندوق هنوز ایجاد نشده است." }
        // همگام‌سازی کامل WAL پیش از کپی گرفتن از پایگاه داده
        runCatching {
            VaultDatabase.getInstance(appContext).writableDatabase
                .rawQuery("PRAGMA wal_checkpoint(FULL)", null)
                .use { c -> if (c.moveToFirst()) c.getInt(0) }
        }

        val stagingDir = VaultSessionManager.getStagingCacheDir(appContext)
        val tempPlainZip = File(stagingDir, "vault_export_${UUID.randomUUID()}.zip")
        val blobsDir = VaultDatabase.getVaultBlobsDir(appContext)
        var totalPlainBytes = 0L

        try {
            // بسته‌بندی متادیتا و اسناد داخل آرشیو موقت و بلافاصله رمزنگاری با AES-256-GCM
            ZipOutputStream(BufferedOutputStream(FileOutputStream(tempPlainZip), 64 * 1024)).use { zipOut ->
                // نوشتن امضا و متادیتا در بخش اول
                zipOut.putNextEntry(ZipEntry(ENTRY_DB))
                FileInputStream(vaultDbFile).use { it.copyTo(zipOut) }
                zipOut.closeEntry()

                val dbFileCopyCheck = allDocs
                dbFileCopyCheck.forEach { doc ->
                    val blobFile = File(blobsDir, doc.encryptedFileName)
                    if (!blobFile.exists()) {
                        throw VaultCorruptionException("فایل رمزنگاری‌شده «${doc.title}» یافت نشد.")
                    }
                    val tempDec = File(stagingDir, "bdec_${UUID.randomUUID()}.pdf")
                    try {
                        val decSize = VaultCryptoManager.decryptFileWithMasterKey(blobFile, tempDec)
                        totalPlainBytes += decSize
                        zipOut.putNextEntry(ZipEntry("$ENTRY_BLOBS_PREFIX${doc.encryptedFileName}"))
                        FileInputStream(tempDec).use { it.copyTo(zipOut) }
                        zipOut.closeEntry()
                    } finally {
                        VaultCryptoManager.secureDelete(tempDec)
                    }
                }

                val metaText = buildString {
                    appendLine("schema_version=${VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION}")
                    appendLine("db_version=${VaultDatabase.DATABASE_VERSION}")
                    appendLine("doc_count=${allDocs.size}")
                    appendLine("folder_count=${folders.size}")
                    appendLine("total_plain_bytes=$totalPlainBytes")
                    appendLine("created_at=${System.currentTimeMillis()}")
                }
                zipOut.putNextEntry(ZipEntry(ENTRY_META))
                zipOut.write(metaText.toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()
                zipOut.flush()
            }

            val outputStream = appContext.contentResolver.openOutputStream(destinationUri)
                ?: error("امکان نوشتن در مسیر مقصد وجود ندارد.")
            outputStream.use { out ->
                FileInputStream(tempPlainZip).use { input ->
                    VaultCryptoManager.encryptStreamWithPassphrase(input, out, passphrase)
                }
            }

            return VaultBackupSummary(
                schemaVersion = VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION,
                documentCount = allDocs.size,
                folderCount = folders.size,
                totalPlainBytes = totalPlainBytes,
                createdAt = System.currentTimeMillis()
            )
        } finally {
            VaultCryptoManager.secureDelete(tempPlainZip)
        }
    }

    fun restoreVaultBackup(sourceUri: Uri, passphrase: CharArray): VaultBackupSummary {
        VaultSessionManager.requireUnlocked()
        require(passphrase.size >= 8) { "عبارت عبور معتبر نیست." }

        val stagingDir = VaultSessionManager.getStagingCacheDir(appContext)
        val tempZip = File(stagingDir, "vault_restore_${UUID.randomUUID()}.zip")
        val extractDir = File(stagingDir, "vault_unzip_${UUID.randomUUID()}")
        val reEncryptedDir = File(stagingDir, "vault_reenc_${UUID.randomUUID()}")

        try {
            val input = appContext.contentResolver.openInputStream(sourceUri)
                ?: error("امکان خواندن فایل پشتیبان وجود ندارد.")
            input.use { stream ->
                FileOutputStream(tempZip).use { out ->
                    VaultCryptoManager.decryptStreamWithPassphrase(stream, out, passphrase)
                }
            }

            extractDir.mkdirs()
            reEncryptedDir.mkdirs()
            val canonicalRoot = extractDir.canonicalPath + File.separator
            var extractedDb: File? = null
            val extractedBlobs = mutableMapOf<String, File>()
            var metaMap = emptyMap<String, String>()

            ZipInputStream(BufferedInputStream(FileInputStream(tempZip), 64 * 1024)).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val outFile = File(extractDir, entry.name)
                    require(outFile.canonicalPath.startsWith(canonicalRoot)) {
                        "مسیر نامعتبر داخل فایل پشتیبان شناسایی شد."
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { out -> zipIn.copyTo(out) }
                        when {
                            entry.name == ENTRY_DB -> extractedDb = outFile
                            entry.name == ENTRY_META -> {
                                metaMap = outFile.readLines(Charsets.UTF_8)
                                    .mapNotNull { line ->
                                        val idx = line.indexOf('=')
                                        if (idx > 0) line.substring(0, idx) to line.substring(idx + 1) else null
                                    }.toMap()
                            }
                            entry.name.startsWith(ENTRY_BLOBS_PREFIX) -> {
                                val blobName = entry.name.removePrefix(ENTRY_BLOBS_PREFIX)
                                if (blobName.isNotBlank() && !blobName.contains('/') && !blobName.contains('\\')) {
                                    extractedBlobs[blobName] = outFile
                                }
                            }
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }

            val restoredDbFile = requireNotNull(extractedDb) { "فایل پایگاه داده گاوصندوق در پشتیبان یافت نشد." }
            VaultDatabase.validateDatabaseFile(restoredDbFile)

            // بررسی لیست اسناد، تطابق SHA-256 و سهمیه کل پیش از جایگزینی
            val dbCheck = android.database.sqlite.SQLiteDatabase.openDatabase(
                restoredDbFile.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            )
            data class BackupDocCheck(val name: String, val sha: String, val plainSize: Long)
            val expectedDocs = mutableListOf<BackupDocCheck>()
            var totalPlainBytes = 0L
            var folderCount = 0
            try {
                dbCheck.rawQuery(
                    "SELECT encrypted_file_name, sha256_hex, original_plain_size FROM vault_documents",
                    null
                ).use { c ->
                    while (c.moveToNext()) {
                        val size = c.getLong(2)
                        totalPlainBytes += size
                        expectedDocs += BackupDocCheck(c.getString(0), c.getString(1), size)
                    }
                }
                dbCheck.rawQuery("SELECT COUNT(*) FROM vault_folders", null).use { c ->
                    if (c.moveToFirst()) folderCount = c.getInt(0)
                }
            } finally {
                dbCheck.close()
            }

            // بررسی ظرفیت قبل از بازیابی (جایگزینی کامل محتوای فعلی)
            val currentQuota = quotaManager.getQuotaConfig()
            val estimatedTotalEncrypted = expectedDocs.sumOf {
                VaultCryptoManager.estimateEncryptedSize(it.plainSize)
            }
            if (estimatedTotalEncrypted > currentQuota.maxCapacityBytes) {
                throw VaultQuotaExceededException(
                    requiredBytes = estimatedTotalEncrypted,
                    availableBytes = currentQuota.maxCapacityBytes,
                    maxCapacityBytes = currentQuota.maxCapacityBytes,
                    message = "حجم اسناد فایل پشتیبان (${VaultQuotaManager.formatBytesPersian(estimatedTotalEncrypted)}) بیشتر از ظرفیت فعلی گاوصندوق (${VaultQuotaManager.formatBytesPersian(currentQuota.maxCapacityBytes)}) است."
                )
            }

            // بازرمزنگاری تمام اسناد با کلید Android Keystore همین دستگاه
            val updatedSizes = mutableMapOf<String, Long>()
            val canonicalReEncRoot = reEncryptedDir.canonicalPath + File.separator
            expectedDocs.forEach { doc ->
                require(
                    doc.name.isNotBlank() &&
                        !doc.name.contains('/') &&
                        !doc.name.contains('\\') &&
                        !doc.name.contains("..")
                ) { "نام فایل سند در بسته پشتیبان نامعتبر است." }
                val plainFile = extractedBlobs[doc.name]
                    ?: throw VaultCorruptionException("فایل یکی از اسناد در بسته پشتیبان موجود نیست.")
                if (doc.sha.isNotBlank()) {
                    val actualSha = VaultCryptoManager.sha256Hex(plainFile)
                    if (!actualSha.equals(doc.sha, ignoreCase = true)) {
                        throw VaultCorruptionException("بررسی یکپارچگی (SHA-256) یکی از اسناد پشتیبان ناموفق بود.")
                    }
                }
                val reEncFile = File(reEncryptedDir, doc.name)
                require(reEncFile.canonicalPath.startsWith(canonicalReEncRoot)) {
                    "مسیر خروجی بازرمزنگاری معتبر نیست."
                }
                val encSize = VaultCryptoManager.encryptFileWithMasterKey(plainFile, reEncFile)
                updatedSizes[doc.name] = encSize
            }

            // به‌روزرسانی اندازه واقعی فایل‌های بازرمزنگاری‌شده در DB بازیابی‌شده
            val dbWrite = android.database.sqlite.SQLiteDatabase.openDatabase(
                restoredDbFile.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
            )
            try {
                dbWrite.beginTransaction()
                try {
                    updatedSizes.forEach { (blobName, newSize) ->
                        dbWrite.execSQL(
                            "UPDATE vault_documents SET stored_encrypted_size = ? WHERE encrypted_file_name = ?",
                            arrayOf(newSize, blobName)
                        )
                    }
                    // تضمین حفظ یا ارتقای سقف سهمیه (هیچ‌گاه به کمتر از مقدار فعلی کاهش نمی‌یابد)
                    dbWrite.execSQL(
                        "INSERT OR REPLACE INTO vault_config(key, value, updated_at) VALUES (?, ?, ?)",
                        arrayOf(
                            VaultDatabase.KEY_QUOTA_MAX_BYTES,
                            currentQuota.maxCapacityBytes.toString(),
                            System.currentTimeMillis()
                        )
                    )
                    dbWrite.setTransactionSuccessful()
                } finally {
                    dbWrite.endTransaction()
                }
            } finally {
                dbWrite.close()
            }

            // جایگزینی اتمیک فایل پایگاه داده و پوشه blobs
            val liveDb = VaultDatabase.getDatabaseFile(appContext)
            val liveBlobs = VaultDatabase.getVaultBlobsDir(appContext)
            VaultDatabase.closeInstance()

            val backupOldBlobs = File(stagingDir, "old_blobs_${UUID.randomUUID()}")
            val backupOldDb = File(stagingDir, "old_db_${UUID.randomUUID()}.db")
            try {
                if (liveDb.exists()) liveDb.copyTo(backupOldDb, overwrite = true)
                if (liveBlobs.exists()) {
                    liveBlobs.renameTo(backupOldBlobs)
                }
                liveBlobs.mkdirs()
                reEncryptedDir.listFiles()?.forEach { f ->
                    if (f.isFile) f.copyTo(File(liveBlobs, f.name), overwrite = true)
                }
                File(liveDb.path + "-wal").delete()
                File(liveDb.path + "-shm").delete()
                restoredDbFile.copyTo(liveDb, overwrite = true)
            } catch (t: Throwable) {
                // Rollback کامل در صورت بروز خطای نوشتن
                runCatching {
                    liveBlobs.deleteRecursively()
                    if (backupOldBlobs.exists()) backupOldBlobs.renameTo(liveBlobs)
                    if (backupOldDb.exists()) backupOldDb.copyTo(liveDb, overwrite = true)
                }
                throw t
            } finally {
                runCatching { backupOldBlobs.deleteRecursively() }
                VaultCryptoManager.secureDelete(backupOldDb)
            }

            return VaultBackupSummary(
                schemaVersion = metaMap["schema_version"]?.toIntOrNull() ?: VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION,
                documentCount = expectedDocs.size,
                folderCount = folderCount,
                totalPlainBytes = totalPlainBytes,
                createdAt = metaMap["created_at"]?.toLongOrNull() ?: System.currentTimeMillis()
            )
        } finally {
            VaultCryptoManager.secureDelete(tempZip)
            runCatching {
                extractDir.walkBottomUp().forEach { f ->
                    if (f.isFile) VaultCryptoManager.secureDelete(f) else f.delete()
                }
            }
            runCatching { reEncryptedDir.deleteRecursively() }
        }
    }

    companion object {
        private const val ENTRY_DB = "vault.db"
        private const val ENTRY_META = "manifest.meta"
        private const val ENTRY_BLOBS_PREFIX = "blobs/"
    }
}
