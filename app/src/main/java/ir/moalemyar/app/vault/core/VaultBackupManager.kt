package ir.moalemyar.app.vault.core

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import ir.moalemyar.app.data.local.BackupProgress
import ir.moalemyar.app.data.local.BackupStorageUtils
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * پشتیبان‌گیری و بازیابی کاملاً مستقل گاوصندوق اسناد (.mvb) با معماری جریان‌محور:
 * - بدون ساخت فایل ZIP میانی حجیم روی حافظه داخلی (صفر سربار ZIP موقت)
 * - در زمان بازیابی، هر سند به‌صورت تکی رمزگشایی، اعتبارسنجی SHA-256، بلافاصله با کلید Keystore
 *   بازرمزنگاری و نسخه موقت متن ساده فوراً پاک‌سازی امن می‌شود (حداکثر یک فایل متن ساده روی دیسک).
 * - در صورت بازیابی پشتیبان سالم و معتبر با حجم بیش از ظرفیت فعلی، سقف سهمیه به‌طور خودکار
 *   (همراه با حاشیه امن) ارتقا می‌یابد تا بازیابی‌های حجیم دچار خطای سقف ظرفیت نشوند.
 * - جایگزینی اتمیک پایگاه داده و فایل‌ها همراه با بازگشت کامل (Rollback) در صورت بروز خطا.
 */
class VaultBackupManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val quotaManager = VaultQuotaManager(appContext)

    fun exportVaultBackup(
        destinationUri: Uri,
        passphrase: CharArray,
        onProgress: ((BackupProgress) -> Unit)? = null
    ): VaultBackupSummary {
        VaultSessionManager.requireUnlocked()
        require(passphrase.size >= 8) { "عبارت عبور پشتیبان گاوصندوق باید حداقل ۸ نویسه باشد." }

        val repo = VaultRepository(appContext)
        val activeDocs = repo.getDocuments(includeTrashedOnly = false)
        val trashedDocs = repo.getDocuments(includeTrashedOnly = true)
        val allDocs = activeDocs + trashedDocs
        val folders = repo.getFolders()
        val vaultDbFile = VaultDatabase.getDatabaseFile(appContext)
        require(vaultDbFile.exists()) { "پایگاه داده گاوصندوق هنوز ایجاد نشده است." }

        onProgress?.invoke(BackupProgress(0L, 0L, "در حال آماده‌سازی پایگاه داده گاوصندوق..."))
        runCatching {
            VaultDatabase.getInstance(appContext).writableDatabase
                .rawQuery("PRAGMA wal_checkpoint(FULL)", null)
                .use { c -> if (c.moveToFirst()) c.getInt(0) }
        }

        val blobsDir = VaultDatabase.getVaultBlobsDir(appContext)
        val totalEstimatedBytes = (vaultDbFile.length() + allDocs.sumOf { doc ->
            val f = File(blobsDir, doc.encryptedFileName)
            if (f.exists()) f.length() else doc.originalPlainSizeBytes
        }).coerceAtLeast(1L)

        // بررسی فضای آزاد مقصد در صورت دسترسی مستقیم فایلی
        if (destinationUri.scheme == "file") {
            destinationUri.path?.let { p ->
                File(p).parentFile?.let { parent ->
                    BackupStorageUtils.requireSufficientDiskSpace(
                        parent,
                        (totalEstimatedBytes * 1.05).toLong() + 4L * 1024L * 1024L,
                        "ذخیره پشتیبان گاوصندوق"
                    )
                }
            }
        }

        val stagingDir = VaultSessionManager.getStagingCacheDir(appContext)
        var totalPlainBytes = 0L
        var processedBytes = 0L
        var lastEmitMs = 0L

        fun emit(phase: String, force: Boolean = false) {
            if (onProgress == null) return
            val now = System.currentTimeMillis()
            if (force || now - lastEmitMs >= PROGRESS_INTERVAL_MS) {
                lastEmitMs = now
                onProgress.invoke(
                    BackupProgress(processedBytes.coerceAtMost(totalEstimatedBytes), totalEstimatedBytes, phase)
                )
            }
        }

        emit("در حال رمزگذاری و ذخیره اسناد...", force = true)
        val outputStream = appContext.contentResolver.openOutputStream(destinationUri)
            ?: error("امکان نوشتن در مسیر مقصد وجود ندارد.")

        val copyBuf = ByteArray(IO_BUFFER_SIZE)
        outputStream.use { rawOut ->
            val encryptedOut = VaultCryptoManager.openPassphraseEncryptStream(rawOut, passphrase)
            ZipOutputStream(BufferedOutputStream(encryptedOut, IO_BUFFER_SIZE)).use { zipOut ->
                zipOut.setLevel(Deflater.BEST_SPEED)
                zipOut.putNextEntry(ZipEntry(ENTRY_DB))
                FileInputStream(vaultDbFile).buffered(IO_BUFFER_SIZE).use { input ->
                    while (true) {
                        val read = input.read(copyBuf)
                        if (read <= 0) break
                        zipOut.write(copyBuf, 0, read)
                        processedBytes += read.toLong()
                        emit("در حال رمزگذاری و ذخیره اسناد...")
                    }
                }
                zipOut.closeEntry()

                allDocs.forEachIndexed { index, doc ->
                    val blobFile = File(blobsDir, doc.encryptedFileName)
                    if (!blobFile.exists()) {
                        throw VaultCorruptionException("فایل رمزنگاری‌شده «${doc.title}» یافت نشد.")
                    }
                    val tempDec = File(stagingDir, "bdec_${UUID.randomUUID()}.bin")
                    try {
                        val decSize = VaultCryptoManager.decryptFileWithMasterKey(blobFile, tempDec)
                        totalPlainBytes += decSize
                        val entryName = "$ENTRY_BLOBS_PREFIX${doc.encryptedFileName}"
                        val level = if (BackupStorageUtils.isLikelyCompressed(doc.originalFileName)) {
                            Deflater.NO_COMPRESSION
                        } else {
                            // فایل‌های PDF نیز معمولاً جریان فشرده داخلی دارند؛ عدم فشرده‌سازی مجدد سرعت را چند برابر می‌کند
                            Deflater.NO_COMPRESSION
                        }
                        zipOut.setLevel(level)
                        zipOut.putNextEntry(ZipEntry(entryName))
                        val label = "در حال پشتیبان‌گیری سند ${index + 1} از ${allDocs.size}..."
                        FileInputStream(tempDec).buffered(IO_BUFFER_SIZE).use { input ->
                            while (true) {
                                val read = input.read(copyBuf)
                                if (read <= 0) break
                                zipOut.write(copyBuf, 0, read)
                                processedBytes += read.toLong()
                                emit(label)
                            }
                        }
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
                zipOut.setLevel(Deflater.BEST_SPEED)
                zipOut.putNextEntry(ZipEntry(ENTRY_META))
                zipOut.write(metaText.toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()
                zipOut.flush()
            }
        }

        emit("پشتیبان‌گیری گاوصندوق با موفقیت کامل شد.", force = true)
        return VaultBackupSummary(
            schemaVersion = VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION,
            documentCount = allDocs.size,
            folderCount = folders.size,
            totalPlainBytes = totalPlainBytes,
            createdAt = System.currentTimeMillis()
        )
    }

    fun restoreVaultBackup(
        sourceUri: Uri,
        passphrase: CharArray,
        onProgress: ((BackupProgress) -> Unit)? = null
    ): VaultBackupSummary {
        VaultSessionManager.requireUnlocked()
        require(passphrase.size >= 8) { "عبارت عبور معتبر نیست." }

        val sourceSizeBytes = BackupStorageUtils.queryDocumentSize(appContext, sourceUri)
        val liveBlobs = VaultDatabase.getVaultBlobsDir(appContext)
        val liveDb = VaultDatabase.getDatabaseFile(appContext)
        if (sourceSizeBytes > 0L) {
            val minNeeded = (sourceSizeBytes * 1.15).toLong() + 16L * 1024L * 1024L
            BackupStorageUtils.requireSufficientDiskSpace(
                liveBlobs.parentFile ?: appContext.filesDir,
                minNeeded,
                "بازیابی پشتیبان گاوصندوق"
            )
        }

        val stagingDir = VaultSessionManager.getStagingCacheDir(appContext)
        val reEncryptedDir = File(appContext.filesDir, ".vault_reenc_${UUID.randomUUID()}")
        val extractedDbFile = File(stagingDir, "vault_restore_db_${UUID.randomUUID()}.db")
        val backupOldBlobs = File(appContext.filesDir, ".vault_old_blobs_${UUID.randomUUID()}")
        val backupOldDb = File(appContext.filesDir, ".vault_old_db_${UUID.randomUUID()}.db")

        var processedCipherBytes = 0L
        var lastEmitMs = 0L

        fun emit(phase: String, force: Boolean = false) {
            if (onProgress == null) return
            val now = System.currentTimeMillis()
            if (force || now - lastEmitMs >= PROGRESS_INTERVAL_MS) {
                lastEmitMs = now
                val total = if (sourceSizeBytes > 0L) sourceSizeBytes else 0L
                onProgress.invoke(BackupProgress(processedCipherBytes, total, phase))
            }
        }

        try {
            reEncryptedDir.mkdirs()
            val canonicalReEncRoot = reEncryptedDir.canonicalPath + File.separator
            var foundDb = false
            var metaMap = emptyMap<String, String>()
            val actualShaMap = mutableMapOf<String, String>()
            val updatedSizes = mutableMapOf<String, Long>()
            val copyBuf = ByteArray(IO_BUFFER_SIZE)

            emit("در حال رمزگشایی و بررسی یکپارچگی گاوصندوق...", force = true)
            val input = appContext.contentResolver.openInputStream(sourceUri)
                ?: error("امکان خواندن فایل پشتیبان وجود ندارد.")

            try {
                input.use { rawStream ->
                    val decryptStream = VaultCryptoManager.openPassphraseDecryptStream(
                        rawInput = rawStream,
                        passphrase = passphrase,
                        onCipherBytesRead = { delta ->
                            processedCipherBytes += delta
                            emit("در حال رمزگشایی و بازرمزنگاری اسناد...")
                        }
                    )
                    ZipInputStream(BufferedInputStream(decryptStream, IO_BUFFER_SIZE)).use { zipIn ->
                        var entry = zipIn.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            require(
                                name.isNotBlank() &&
                                    !name.startsWith("/") &&
                                    !name.contains("\\") &&
                                    !name.split('/').any { it == ".." }
                            ) { "مسیر نامعتبر داخل فایل پشتیبان شناسایی شد." }

                            if (!entry.isDirectory) {
                                when {
                                    name == ENTRY_DB -> {
                                        extractedDbFile.parentFile?.mkdirs()
                                        FileOutputStream(extractedDbFile).buffered(IO_BUFFER_SIZE).use { out ->
                                            zipIn.copyTo(out, bufferSize = IO_BUFFER_SIZE)
                                        }
                                        foundDb = true
                                    }

                                    name == ENTRY_META -> {
                                        metaMap = zipIn.readBytes().toString(Charsets.UTF_8)
                                            .lineSequence()
                                            .mapNotNull { line ->
                                                val idx = line.indexOf('=')
                                                if (idx > 0) line.substring(0, idx) to line.substring(idx + 1) else null
                                            }.toMap()
                                    }

                                    name.startsWith(ENTRY_BLOBS_PREFIX) -> {
                                        val blobName = name.removePrefix(ENTRY_BLOBS_PREFIX)
                                        require(
                                            blobName.isNotBlank() &&
                                                !blobName.contains('/') &&
                                                !blobName.contains('\\') &&
                                                !blobName.contains("..")
                                        ) { "نام فایل سند در بسته پشتیبان نامعتبر است." }
                                        val reEncFile = File(reEncryptedDir, blobName)
                                        require(reEncFile.canonicalPath.startsWith(canonicalReEncRoot)) {
                                            "مسیر خروجی بازرمزنگاری معتبر نیست."
                                        }

                                        val tempPlain = File(stagingDir, "brest_${UUID.randomUUID()}.bin")
                                        try {
                                            val digest = MessageDigest.getInstance("SHA-256")
                                            FileOutputStream(tempPlain).buffered(IO_BUFFER_SIZE).use { rawPlainOut ->
                                                DigestOutputStream(rawPlainOut, digest).use { digOut ->
                                                    while (true) {
                                                        val read = zipIn.read(copyBuf)
                                                        if (read <= 0) break
                                                        digOut.write(copyBuf, 0, read)
                                                    }
                                                }
                                            }
                                            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                                            val encSize = VaultCryptoManager.encryptFileWithMasterKey(tempPlain, reEncFile)
                                            actualShaMap[blobName] = actualSha
                                            updatedSizes[blobName] = encSize
                                        } finally {
                                            VaultCryptoManager.secureDelete(tempPlain)
                                        }
                                    }
                                }
                            }
                            zipIn.closeEntry()
                            entry = zipIn.nextEntry
                        }
                        decryptStream.verifyFinalChunkRead()
                    }
                }
            } catch (e: IOException) {
                throw VaultCorruptionException(
                    e.message ?: "عبارت عبور اشتباه است یا فایل پشتیبان آسیب دیده است.",
                    e
                )
            }

            if (!foundDb || !extractedDbFile.exists()) {
                throw VaultCorruptionException("فایل پایگاه داده گاوصندوق در پشتیبان یافت نشد.")
            }

            emit("در حال بررسی سلامت پایگاه داده و تطابق امضای اسناد...", force = true)
            VaultDatabase.validateDatabaseFile(extractedDbFile)

            data class BackupDocCheck(val name: String, val sha: String, val plainSize: Long)
            val expectedDocs = mutableListOf<BackupDocCheck>()
            var totalPlainBytes = 0L
            var folderCount = 0
            val dbCheck = SQLiteDatabase.openDatabase(
                extractedDbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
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

            expectedDocs.forEach { doc ->
                require(
                    doc.name.isNotBlank() &&
                        !doc.name.contains('/') &&
                        !doc.name.contains('\\') &&
                        !doc.name.contains("..")
                ) { "نام فایل سند در بسته پشتیبان نامعتبر است." }
                val actualSha = actualShaMap[doc.name]
                    ?: throw VaultCorruptionException("فایل یکی از اسناد در بسته پشتیبان موجود نیست.")
                if (doc.sha.isNotBlank() && !actualSha.equals(doc.sha, ignoreCase = true)) {
                    throw VaultCorruptionException("بررسی یکپارچگی (SHA-256) یکی از اسناد پشتیبان ناموفق بود.")
                }
            }

            // ارتقای خودکار سقف سهمیه در صورت معتبر بودن پشتیبان حجیم‌تر از سهمیه فعلی
            val currentQuota = quotaManager.getQuotaConfig()
            val totalEncryptedRestored = expectedDocs.sumOf { updatedSizes[it.name] ?: 0L }
            val resolvedMaxQuotaBytes = maxOf(
                currentQuota.maxCapacityBytes,
                roundUpTo100Mb(totalEncryptedRestored + QUOTA_HEADROOM_BYTES)
            )

            val dbWrite = SQLiteDatabase.openDatabase(
                extractedDbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE
            )
            try {
                dbWrite.beginTransaction()
                try {
                    expectedDocs.forEach { doc ->
                        val newSize = updatedSizes[doc.name] ?: 0L
                        dbWrite.execSQL(
                            "UPDATE vault_documents SET stored_encrypted_size = ? WHERE encrypted_file_name = ?",
                            arrayOf(newSize, doc.name)
                        )
                    }
                    dbWrite.execSQL(
                        "INSERT OR REPLACE INTO vault_config(key, value, updated_at) VALUES (?, ?, ?)",
                        arrayOf(
                            VaultDatabase.KEY_QUOTA_MAX_BYTES,
                            resolvedMaxQuotaBytes.toString(),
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

            // پاک‌سازی هر فایل اضافه‌ای که در فهرست اسناد معتبر DB وجود ندارد
            val expectedNameSet = expectedDocs.map { it.name }.toSet()
            reEncryptedDir.listFiles()?.forEach { f ->
                if (f.isFile && f.name !in expectedNameSet) f.delete()
            }

            emit("در حال جایگزینی ایمن داده‌های گاوصندوق...", force = true)
            VaultDatabase.closeInstance()
            val liveWal = File(liveDb.path + "-wal")
            val liveShm = File(liveDb.path + "-shm")
            try {
                if (liveDb.exists()) {
                    BackupStorageUtils.copyFileStreaming(liveDb, backupOldDb)
                }
                BackupStorageUtils.replaceDirectorySafely(reEncryptedDir, liveBlobs, backupOldBlobs)
                liveWal.delete()
                liveShm.delete()
                BackupStorageUtils.copyFileStreaming(extractedDbFile, liveDb)
            } catch (t: Throwable) {
                runCatching {
                    liveWal.delete()
                    liveShm.delete()
                    BackupStorageUtils.restoreDirectoryFromRollback(backupOldBlobs, liveBlobs)
                    if (backupOldDb.exists()) {
                        BackupStorageUtils.copyFileStreaming(backupOldDb, liveDb)
                    }
                }
                throw t
            } finally {
                runCatching { backupOldBlobs.deleteRecursively() }
                VaultCryptoManager.secureDelete(backupOldDb)
            }

            emit("بازیابی گاوصندوق با موفقیت کامل شد.", force = true)
            return VaultBackupSummary(
                schemaVersion = metaMap["schema_version"]?.toIntOrNull() ?: VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION,
                documentCount = expectedDocs.size,
                folderCount = folderCount,
                totalPlainBytes = totalPlainBytes,
                createdAt = metaMap["created_at"]?.toLongOrNull() ?: System.currentTimeMillis()
            )
        } finally {
            VaultCryptoManager.secureDelete(extractedDbFile)
            runCatching { reEncryptedDir.deleteRecursively() }
        }
    }

    private fun roundUpTo100Mb(bytes: Long): Long {
        val step = 100L * VaultStorageQuotaConfig.BYTES_PER_MB
        return ((bytes.coerceAtLeast(step) + step - 1L) / step) * step
    }

    companion object {
        private const val ENTRY_DB = "vault.db"
        private const val ENTRY_META = "manifest.meta"
        private const val ENTRY_BLOBS_PREFIX = "blobs/"
        private const val IO_BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_INTERVAL_MS = 120L
        private const val QUOTA_HEADROOM_BYTES = 64L * VaultStorageQuotaConfig.BYTES_PER_MB
    }
}
