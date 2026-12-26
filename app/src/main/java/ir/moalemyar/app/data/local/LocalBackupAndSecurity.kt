package ir.moalemyar.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * پشتیبان‌گیری رمزگذاری‌شده و بازیابی پایگاه داده و تصاویر دانش‌آموزان فقط از طریق پوشه یا فایل انتخاب‌شده توسط خود معلم.
 * فایل پشتیبان با عبارت عبور رمزگذاری می‌شود و به کلید سروری/آنلاین وابسته نیست.
 */
class LocalBackupAndSecurity(private val context: Context) {
    private val random = SecureRandom()
    private val databaseFile: File
        get() = context.getDatabasePath("moalem_yar_local.db")

    fun isTreeUriWritable(treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return false
        val hasPersistedGrant = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        if (!hasPersistedGrant) return false
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(uri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(uri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor -> cursor.moveToFirst() } == true
        }.getOrDefault(false)
    }

    fun resolveTreeFolderLabel(treeUriString: String?): String {
        if (treeUriString.isNullOrBlank()) return ""
        val uri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return ""
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull().orEmpty()
        val queriedName = runCatching {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(uri, treeDocId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()

        if (treeDocId.startsWith("primary:")) {
            val rel = treeDocId.removePrefix("primary:").trim('/')
            return if (rel.isBlank()) "حافظه داخلی" else "حافظه داخلی / $rel"
        }
        return queriedName?.takeIf { it.isNotBlank() }
            ?: treeDocId.substringAfter(':', treeDocId).ifBlank { "پوشه انتخاب‌شده" }
    }

    fun exportEncryptedToTree(
        treeUri: Uri,
        fileName: String,
        passphrase: CharArray,
        onProgress: ((BackupProgress) -> Unit)? = null
    ): String {
        require(passphrase.size >= 8) { "عبارت عبور باید حداقل ۸ نویسه باشد." }
        val source = databaseFile
        require(source.exists()) { "هنوز اطلاعاتی برای پشتیبان‌گیری ثبت نشده است." }
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        val createdUri = DocumentsContract.createDocument(
            context.contentResolver,
            parentDocUri,
            "application/octet-stream",
            fileName
        ) ?: error("امکان ساخت فایل در پوشه انتخاب‌شده وجود ندارد. لطفاً پوشه دیگری انتخاب کنید.")

        try {
            exportEncrypted(createdUri, passphrase, onProgress)
        } catch (t: Throwable) {
            runCatching { DocumentsContract.deleteDocument(context.contentResolver, createdUri) }
            throw t
        }

        return runCatching {
            context.contentResolver.query(
                createdUri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fileName
    }

    fun resetAppToFactoryState(appLock: LocalAppLock) {
        ReminderScheduler.cancelAllActive(context)
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
        runCatching { File(context.getDatabasePath("moalem_yar_local.db").path).delete() }
        runCatching { File(context.getDatabasePath("moalem_yar_local.db-wal").path).delete() }
        runCatching { File(context.getDatabasePath("moalem_yar_local.db-shm").path).delete() }
        runCatching { File(context.filesDir, "student_photos").deleteRecursively() }
        runCatching { File(context.filesDir, "branding").deleteRecursively() }
        runCatching {
            context.getSharedPreferences(BRANDING_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        }
        StudentDossierAttachments.deleteAllForAppReset(context)
        CalendarAttachmentsManager.deleteAllForAppReset(context)
        StudioAssetsManager.deleteAllForAppReset(context)
        appLock.removeLock()
        runCatching {
            val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.persistedUriPermissions.forEach { perm ->
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(perm.uri, flags)
                }
            }
        }
    }

    fun estimateBackupBytes(): Long {
        var total = 0L
        if (databaseFile.exists()) total += databaseFile.length()
        backupDirectorySpecs().forEach { (_, dir) ->
            if (dir.exists() && dir.isDirectory) {
                dir.walkTopDown().filter { it.isFile }.forEach { f ->
                    total += f.length()
                }
            }
        }
        return total
    }

    private fun backupDirectorySpecs(): List<Pair<String, File>> = listOf(
        "student_photos" to File(context.filesDir, "student_photos"),
        "student_dossier_docs" to StudentDossierAttachments.rootDir(context),
        "calendar_docs" to CalendarAttachmentsManager.rootDir(context),
        "studio_assets" to StudioAssetsManager.rootDir(context),
        "branding" to File(context.filesDir, "branding")
    )

    private fun checkpointMainDatabase() {
        runCatching {
            val db = MoalemYarDatabase.getInstance(context).writableDatabase
            db.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { c ->
                if (c.moveToFirst()) c.getInt(0)
            }
        }
    }

    private fun cleanupOrphanedStagingDirs() {
        runCatching {
            context.filesDir.listFiles()?.forEach { child ->
                if (child.isDirectory && (
                        child.name.startsWith(STAGING_PREFIX) ||
                            child.name.startsWith(ROLLBACK_PREFIX)
                        )
                ) {
                    child.deleteRecursively()
                }
            }
        }
    }

    private fun buildBrandingPrefsJson(): ByteArray? {
        val prefs = context.getSharedPreferences(BRANDING_PREFS_NAME, Context.MODE_PRIVATE)
        val settingsJson = prefs.getString(BRANDING_SETTINGS_KEY, null)
        val templatesJson = prefs.getString(BRANDING_TEMPLATES_KEY, null)
        if (settingsJson.isNullOrBlank() && templatesJson.isNullOrBlank()) return null
        val obj = JSONObject().apply {
            if (!settingsJson.isNullOrBlank()) put(BRANDING_SETTINGS_KEY, settingsJson)
            if (!templatesJson.isNullOrBlank()) put(BRANDING_TEMPLATES_KEY, templatesJson)
        }
        return obj.toString().toByteArray(Charsets.UTF_8)
    }

    private fun restoreBrandingPrefsFromFile(file: File) {
        if (!file.exists()) return
        val obj = JSONObject(file.readText(Charsets.UTF_8))
        val editor = context.getSharedPreferences(BRANDING_PREFS_NAME, Context.MODE_PRIVATE).edit()
        if (obj.has(BRANDING_SETTINGS_KEY)) {
            editor.putString(BRANDING_SETTINGS_KEY, obj.optString(BRANDING_SETTINGS_KEY))
        }
        if (obj.has(BRANDING_TEMPLATES_KEY)) {
            editor.putString(BRANDING_TEMPLATES_KEY, obj.optString(BRANDING_TEMPLATES_KEY))
        }
        editor.commit()
    }

    private fun copyStreamWithProgress(
        input: InputStream,
        output: java.io.OutputStream,
        onBytesCopied: (Long) -> Unit
    ) {
        val buf = ByteArray(IO_BUFFER_SIZE)
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            output.write(buf, 0, read)
            onBytesCopied(read.toLong())
        }
    }

    /**
     * پشتیبان‌گیری جریان‌محور با قالب MYB2 (تکه‌ای AES-256-GCM با AAD):
     * - بدون نیاز به ساخت فایل ZIP موقت روی کش داخلی
     * - مصرف حافظه رم ثابت (~۱٫۵ مگابایت) حتی برای پشتیبان‌های چند گیگابایتی
     * - سرعت بالا با غیرفعال کردن فشرده‌سازی مجدد روی عکس‌ها و PDFها
     */
    fun exportEncrypted(
        destination: Uri,
        passphrase: CharArray,
        onProgress: ((BackupProgress) -> Unit)? = null
    ) {
        require(passphrase.size >= 8) { "عبارت عبور باید حداقل ۸ نویسه باشد." }
        val source = databaseFile
        require(source.exists()) { "هنوز اطلاعاتی برای پشتیبان‌گیری ثبت نشده است." }

        cleanupOrphanedStagingDirs()
        onProgress?.invoke(BackupProgress(0L, 0L, "در حال آماده‌سازی پایگاه داده..."))
        checkpointMainDatabase()

        val filesToPack = mutableListOf<Pair<String, File>>()
        filesToPack += "database.db" to source
        backupDirectorySpecs().forEach { (prefix, rootDir) ->
            if (rootDir.exists() && rootDir.isDirectory) {
                rootDir.walkTopDown()
                    .filter { it.isFile }
                    .forEach { f ->
                        val rel = f.relativeTo(rootDir).invariantSeparatorsPath
                        filesToPack += "$prefix/$rel" to f
                    }
            }
        }
        val totalPlainBytes = filesToPack.sumOf { it.second.length() }.coerceAtLeast(1L)
        val brandingJsonBytes = buildBrandingPrefsJson()

        // در صورت در دسترس بودن فضای مقصد فایل‌محور، پیش از شروع فضای آزاد چک می‌شود
        if (destination.scheme == "file") {
            destination.path?.let { p ->
                File(p).parentFile?.let { parent ->
                    BackupStorageUtils.requireSufficientDiskSpace(
                        parent,
                        (totalPlainBytes * 1.05).toLong() + 4L * 1024L * 1024L,
                        "ذخیره فایل پشتیبان"
                    )
                }
            }
        }

        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val keySpec = deriveSecretKey(passphrase, salt)
        var processedBytes = 0L
        var lastEmitMs = 0L

        fun emit(phase: String, force: Boolean = false) {
            if (onProgress == null) return
            val now = System.currentTimeMillis()
            if (force || now - lastEmitMs >= PROGRESS_INTERVAL_MS) {
                lastEmitMs = now
                onProgress.invoke(BackupProgress(processedBytes.coerceAtMost(totalPlainBytes), totalPlainBytes, phase))
            }
        }

        emit("در حال بسته‌بندی و رمزگذاری...", force = true)
        val output = requireNotNull(context.contentResolver.openOutputStream(destination)) {
            "امکان نوشتن در فایل مقصد وجود ندارد."
        }
        try {
            BufferedOutputStream(output, IO_BUFFER_SIZE).use { bufferedOut ->
                val dataHeader = DataOutputStream(bufferedOut)
                dataHeader.write(MAGIC_V2)
                dataHeader.writeByte(VERSION_V2.toInt())
                dataHeader.write(salt)
                dataHeader.flush()

                val chunkedOut = ChunkedGcmOutputStream(
                    rawOutput = bufferedOut,
                    secretKey = keySpec,
                    magic = MAGIC_V2,
                    version = VERSION_V2,
                    chunkSize = CHUNK_SIZE_BYTES,
                    secureRandom = random
                )
                ZipOutputStream(BufferedOutputStream(chunkedOut, IO_BUFFER_SIZE)).use { zipOut ->
                    filesToPack.forEach { (entryName, file) ->
                        if (!file.exists() || !file.isFile) return@forEach
                        val level = if (BackupStorageUtils.isLikelyCompressed(entryName)) {
                            Deflater.NO_COMPRESSION
                        } else {
                            Deflater.BEST_SPEED
                        }
                        zipOut.setLevel(level)
                        zipOut.putNextEntry(ZipEntry(entryName))
                        FileInputStream(file).buffered(IO_BUFFER_SIZE).use { input ->
                            copyStreamWithProgress(input, zipOut) { delta ->
                                processedBytes += delta
                                emit("در حال بسته‌بندی و رمزگذاری...")
                            }
                        }
                        zipOut.closeEntry()
                    }

                    if (brandingJsonBytes != null) {
                        zipOut.setLevel(Deflater.BEST_SPEED)
                        zipOut.putNextEntry(ZipEntry(ENTRY_BRANDING_PREFS))
                        zipOut.write(brandingJsonBytes)
                        zipOut.closeEntry()
                    }

                    val manifest = JSONObject().apply {
                        put("format", 2)
                        put("file_count", filesToPack.size)
                        put("total_plain_bytes", processedBytes)
                        put("created_at", System.currentTimeMillis())
                    }.toString().toByteArray(Charsets.UTF_8)
                    zipOut.setLevel(Deflater.BEST_SPEED)
                    zipOut.putNextEntry(ZipEntry(ENTRY_MANIFEST))
                    zipOut.write(manifest)
                    zipOut.closeEntry()
                    zipOut.flush()
                }
            }
            emit("پشتیبان‌گیری با موفقیت تکمیل شد.", force = true)
        } finally {
            keySpec.encoded?.fill(0)
        }
    }

    /**
     * بازیابی جریان‌محور با پشتیبانی هم‌زمان از قالب جدید MYB2 (تکه‌ای) و قالب قدیمی MYB1:
     * - بدون ساخت فایل ZIP میانی روی کش داخلی
     * - اعتبارسنجی کامل سلامت پایگاه داده و مسیر فایل‌ها پیش از تغییر داده‌های فعلی
     * - جایگزینی اتمیک روی همان سیستم‌فایل با بازگشت کامل (Rollback) در صورت بروز خطا
     */
    fun restoreEncrypted(
        source: Uri,
        passphrase: CharArray,
        onProgress: ((BackupProgress) -> Unit)? = null
    ) {
        require(passphrase.size >= 8) { "عبارت عبور معتبر نیست." }
        cleanupOrphanedStagingDirs()

        val sourceSizeBytes = BackupStorageUtils.queryDocumentSize(context, source)
        if (sourceSizeBytes > 0L) {
            val minNeeded = (sourceSizeBytes * 1.15).toLong() + 16L * 1024L * 1024L
            BackupStorageUtils.requireSufficientDiskSpace(
                context.filesDir,
                minNeeded,
                "بازیابی فایل پشتیبان"
            )
        }

        val input = requireNotNull(context.contentResolver.openInputStream(source)) {
            "امکان خواندن فایل پشتیبان وجود ندارد."
        }

        val opId = UUID.randomUUID().toString()
        val stagingDir = File(context.filesDir, "$STAGING_PREFIX$opId")
        val rollbackDir = File(context.filesDir, "$ROLLBACK_PREFIX$opId")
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
            stagingDir.mkdirs()
            val canonicalStagingRoot = stagingDir.canonicalPath + File.separator
            var extractedDb: File? = null
            var extractedBrandingPrefs: File? = null

            emit("در حال بررسی و رمزگشایی فایل پشتیبان...", force = true)
            val bufferedIn = BufferedInputStream(input, IO_BUFFER_SIZE)
            bufferedIn.use { stream ->
                val dataIn = DataInputStream(stream)
                val magic = ByteArray(MAGIC_SIZE)
                try {
                    dataIn.readFully(magic)
                } catch (e: EOFException) {
                    error("فایل پشتیبان خالی یا ناقص است.")
                }

                val decryptStream: InputStream = when {
                    magic.contentEquals(MAGIC_V2) -> {
                        val version = try {
                            dataIn.readByte()
                        } catch (e: EOFException) {
                            error("فایل پشتیبان ناقص است.")
                        }
                        require(version == VERSION_V2) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود." }
                        val salt = ByteArray(SALT_SIZE).also(dataIn::readFully)
                        val keySpec = deriveSecretKey(passphrase, salt)
                        ChunkedGcmInputStream(
                            rawInput = stream,
                            secretKey = keySpec,
                            expectedMagic = MAGIC_V2,
                            expectedVersion = VERSION_V2,
                            headerAlreadyRead = false,
                            onCipherBytesRead = { delta ->
                                processedCipherBytes += delta
                                emit("در حال رمزگشایی و استخراج اطلاعات...")
                            },
                            badTagMessage = "عبارت عبور اشتباه است یا فایل پشتیبان آسیب دیده است."
                        )
                    }

                    magic.contentEquals(MAGIC_V1) -> {
                        val salt = ByteArray(SALT_SIZE).also(dataIn::readFully)
                        val iv = ByteArray(IV_SIZE).also(dataIn::readFully)
                        val keySpec = deriveSecretKey(passphrase, salt)
                        val legacyCipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                            init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
                        }
                        CipherInputStream(stream, legacyCipher)
                    }

                    else -> error("قالب فایل پشتیبان معلم‌یار معتبر نیست.")
                }

                ZipInputStream(BufferedInputStream(decryptStream, IO_BUFFER_SIZE)).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        require(
                            name.isNotBlank() &&
                                !name.startsWith("/") &&
                                !name.contains("\\") &&
                                !name.split('/').any { it == ".." }
                        ) { "مسیر فایل داخل بسته پشتیبان معتبر نیست." }
                        val outFile = File(stagingDir, name)
                        require(outFile.canonicalPath.startsWith(canonicalStagingRoot)) {
                            "مسیر فایل داخل بسته پشتیبان معتبر نیست."
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).buffered(IO_BUFFER_SIZE).use { out ->
                                zipIn.copyTo(out, bufferSize = IO_BUFFER_SIZE)
                            }
                            when (name) {
                                "database.db" -> extractedDb = outFile
                                ENTRY_BRANDING_PREFS -> extractedBrandingPrefs = outFile
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                    (decryptStream as? ChunkedGcmInputStream)?.verifyFinalChunkRead()
                }
            }

            val tempDb = requireNotNull(extractedDb) { "فایل پایگاه داده در پشتیبان یافت نشد." }
            emit("در حال بررسی سلامت پایگاه داده...", force = true)
            validateDatabase(tempDb)

            extractedBrandingPrefs?.let { prefsFile ->
                runCatching { JSONObject(prefsFile.readText(Charsets.UTF_8)) }
                    .getOrElse { error("تنظیمات هویت و سربرگ داخل پشتیبان آسیب دیده است.") }
            }

            emit("در حال جایگزینی ایمن داده‌ها...", force = true)
            rollbackDir.mkdirs()
            val dirSpecs = backupDirectorySpecs()
            val oldDbBackup = File(rollbackDir, "old_database.db")
            val movedDirs = mutableListOf<Pair<File, File>>()
            val prefsBackup = buildBrandingPrefsJson()

            MoalemYarDatabase.closeInstance()
            val targetDb = databaseFile
            targetDb.parentFile?.mkdirs()
            val targetWal = File("${targetDb.path}-wal")
            val targetShm = File("${targetDb.path}-shm")

            try {
                if (targetDb.exists()) {
                    BackupStorageUtils.copyFileStreaming(targetDb, oldDbBackup)
                }
                targetWal.delete()
                targetShm.delete()
                BackupStorageUtils.copyFileStreaming(tempDb, targetDb)

                dirSpecs.forEach { (relName, liveDir) ->
                    val stagedSub = File(stagingDir, relName)
                    if (stagedSub.exists() && stagedSub.isDirectory) {
                        val savedOld = File(rollbackDir, relName)
                        BackupStorageUtils.replaceDirectorySafely(stagedSub, liveDir, savedOld)
                        movedDirs += savedOld to liveDir
                    }
                }

                extractedBrandingPrefs?.let { restoreBrandingPrefsFromFile(it) }
            } catch (t: Throwable) {
                // بازگشت کامل (Rollback) در صورت هرگونه خطا هنگام جایگزینی
                runCatching {
                    targetWal.delete()
                    targetShm.delete()
                    if (oldDbBackup.exists()) {
                        BackupStorageUtils.copyFileStreaming(oldDbBackup, targetDb)
                    }
                    movedDirs.asReversed().forEach { (savedOld, liveDir) ->
                        BackupStorageUtils.restoreDirectoryFromRollback(savedOld, liveDir)
                    }
                    if (prefsBackup != null) {
                        val oldPrefsObj = JSONObject(String(prefsBackup, Charsets.UTF_8))
                        val editor = context.getSharedPreferences(BRANDING_PREFS_NAME, Context.MODE_PRIVATE).edit()
                        if (oldPrefsObj.has(BRANDING_SETTINGS_KEY)) {
                            editor.putString(BRANDING_SETTINGS_KEY, oldPrefsObj.optString(BRANDING_SETTINGS_KEY))
                        }
                        if (oldPrefsObj.has(BRANDING_TEMPLATES_KEY)) {
                            editor.putString(BRANDING_TEMPLATES_KEY, oldPrefsObj.optString(BRANDING_TEMPLATES_KEY))
                        }
                        editor.commit()
                    }
                }
                throw t
            }

            // بازسازی تمام اعلان‌ها و یادآورهای تقویم پس از بازیابی
            ReminderScheduler.rescheduleAll(context)
            emit("بازیابی با موفقیت انجام شد.", force = true)
        } finally {
            stagingDir.deleteRecursively()
            rollbackDir.deleteRecursively()
        }
    }

    private fun validateDatabase(file: File) {
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                require(cursor.moveToFirst() && cursor.getString(0) == "ok") {
                    "فایل پشتیبان سالم نیست."
                }
            }
            val tables = mutableSetOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
                while (cursor.moveToNext()) tables += cursor.getString(0)
            }
            require("classes" in tables && "students" in tables && "reminders" in tables) {
                "این فایل، پایگاه داده معتبر معلم‌یار نیست."
            }
        } finally {
            db.close()
        }
    }

    private fun deriveSecretKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, ITERATIONS, KEY_BITS)
        val keyBytes = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return try {
            SecretKeySpec(keyBytes, "AES")
        } finally {
            keyBytes.fill(0)
        }
    }

    companion object {
        private const val MAGIC_SIZE = 4
        internal val MAGIC_V1 = byteArrayOf(0x4D, 0x59, 0x42, 0x31) // "MYB1" (legacy)
        internal val MAGIC_V2 = byteArrayOf(0x4D, 0x59, 0x42, 0x32) // "MYB2" (chunked streaming)
        private const val VERSION_V2: Byte = 2
        private const val SALT_SIZE = 16
        private const val IV_SIZE = 12
        private const val ITERATIONS = 160_000
        private const val KEY_BITS = 256
        private const val CHUNK_SIZE_BYTES = 512 * 1024
        private const val IO_BUFFER_SIZE = 64 * 1024
        private const val PROGRESS_INTERVAL_MS = 120L
        private const val STAGING_PREFIX = ".restore_staging_"
        private const val ROLLBACK_PREFIX = ".restore_rollback_"
        private const val ENTRY_MANIFEST = "manifest.json"
        private const val ENTRY_BRANDING_PREFS = "branding_prefs.json"
        private const val BRANDING_PREFS_NAME = "moalemyar_doc_branding"
        private const val BRANDING_SETTINGS_KEY = "settings_json"
        private const val BRANDING_TEMPLATES_KEY = "personal_templates_json"
    }
}

/** قفل محلی سه‌حالته (پین عددی، الگوی ۳×۳ و اثر انگشت اندروید). */
enum class AppLockMode(val code: String, val persianLabel: String) {
    NONE("none", "غیرفعال"),
    PIN("pin", "پین عددی"),
    PATTERN("pattern", "الگو"),
    BIOMETRIC("biometric", "اثر انگشت")
}

enum class BiometricAvailability {
    READY,
    NONE_ENROLLED,
    UNAVAILABLE
}

object BiometricAuthHelper {
    fun checkAvailability(context: android.content.Context): BiometricAvailability {
        val manager = androidx.biometric.BiometricManager.from(context)
        return when (manager.canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
            androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            androidx.biometric.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun authenticate(
        activity: androidx.fragment.app.FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String = "انصراف",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = androidx.core.content.ContextCompat.getMainExecutor(activity)
        val prompt = androidx.biometric.BiometricPrompt(
            activity,
            executor,
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString().ifBlank { "احراز هویت بیومتریک انجام نشد." })
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("اثر انگشت شناسایی نشد. دوباره تلاش کنید.")
                }
            }
        )
        val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }
}

class LocalAppLock(context: Context) {
    private val preferences = context.getSharedPreferences("local_app_lock", Context.MODE_PRIVATE)

    fun getLockMode(): AppLockMode {
        val saved = preferences.getString("lock_mode", null)
        return when (saved) {
            AppLockMode.PIN.code -> if (hasCredential()) AppLockMode.PIN else AppLockMode.NONE
            AppLockMode.PATTERN.code -> if (hasCredential()) AppLockMode.PATTERN else AppLockMode.NONE
            AppLockMode.BIOMETRIC.code -> AppLockMode.BIOMETRIC
            AppLockMode.NONE.code -> AppLockMode.NONE
            else -> if (hasCredential()) AppLockMode.PIN else AppLockMode.NONE
        }
    }

    private fun hasCredential(): Boolean = preferences.contains("salt") && preferences.contains("hash")

    fun isConfigured(): Boolean = getLockMode() != AppLockMode.NONE

    private fun normalizePin(pin: CharArray): CharArray {
        val out = CharArray(pin.size) { idx ->
            val ch = pin[idx]
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                else -> ch
            }
        }
        pin.fill('\u0000')
        return out
    }

    fun configurePin(pin: CharArray) {
        val normalized = normalizePin(pin)
        try {
            require(normalized.size in 4..12 && normalized.all { it.isDigit() }) { "پین باید ۴ تا ۱۲ رقم باشد." }
            saveSecret(AppLockMode.PIN, normalized)
        } finally {
            normalized.fill('\u0000')
        }
    }

    fun configure(pin: CharArray) = configurePin(pin)

    fun configurePattern(nodes: List<Int>) {
        require(nodes.size >= 4 && nodes.distinct().size == nodes.size && nodes.all { it in 0..8 }) {
            "الگو باید حداقل ۴ نقطه متصل داشته باشد."
        }
        val chars = nodes.joinToString("-").toCharArray()
        try {
            saveSecret(AppLockMode.PATTERN, chars)
        } finally {
            chars.fill('\u0000')
        }
    }

    fun configureBiometric() {
        preferences.edit()
            .remove("salt")
            .remove("hash")
            .putString("lock_mode", AppLockMode.BIOMETRIC.code)
            .apply()
    }

    private fun saveSecret(mode: AppLockMode, secret: CharArray) {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = derive(secret, salt)
        preferences.edit()
            .putString("lock_mode", mode.code)
            .putString("salt", salt.toHex())
            .putString("hash", hash.toHex())
            .apply()
        hash.fill(0)
    }

    fun verifyPin(pin: CharArray): Boolean {
        if (getLockMode() != AppLockMode.PIN) {
            pin.fill('\u0000')
            return false
        }
        val normalized = normalizePin(pin)
        return try {
            verifySecret(normalized)
        } finally {
            normalized.fill('\u0000')
        }
    }

    fun verify(pin: CharArray): Boolean = verifyPin(pin)

    fun verifyPattern(nodes: List<Int>): Boolean {
        if (getLockMode() != AppLockMode.PATTERN) return false
        if (nodes.size < 4) return false
        val chars = nodes.joinToString("-").toCharArray()
        return try {
            verifySecret(chars)
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun verifySecret(secret: CharArray): Boolean {
        val salt = preferences.getString("salt", null)?.hexToBytes() ?: return false
        val expected = preferences.getString("hash", null)?.hexToBytes() ?: return false
        val actual = derive(secret, salt)
        return try {
            MessageDigest.isEqual(expected, actual)
        } finally {
            actual.fill(0)
            expected.fill(0)
        }
    }

    fun removeLock() {
        preferences.edit().clear().apply()
    }

    fun removeAfterVerification(pin: CharArray): Boolean {
        val valid = verifyPin(pin)
        if (valid) removeLock()
        return valid
    }

    private fun derive(secret: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret, salt, 180_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray =
        chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
