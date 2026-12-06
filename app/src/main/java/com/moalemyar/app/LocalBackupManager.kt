package com.moalemyar.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.security.KeyStore
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.security.SecureRandom

private const val BACKUP_PREFS = "moalem_yar_backup"
private const val TREE_URI = "backup_tree_uri"
private const val DAILY_ENABLED = "daily_enabled"
private const val WEEKLY_ENABLED = "weekly_enabled"
private const val KEY_ALIAS = "moalem_yar_backup_aes"
private val MANUAL_MAGIC = byteArrayOf(77, 89, 77, 65, 78, 48, 48, 49)
private val PORTABLE_AUTO_MAGIC = byteArrayOf(77, 89, 65, 85, 84, 48, 48, 49)
private const val AUTO_PASSWORD_CIPHER = "auto_backup_password_cipher"
private const val AUTO_PASSWORD_IV = "auto_backup_password_iv"

object LocalBackupManager {
    private fun prefs(context: Context) = context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)

    fun setFolder(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        prefs(context).edit().putString(TREE_URI, uri.toString()).apply()
    }

    fun folder(context: Context): Uri? = prefs(context).getString(TREE_URI, null)?.let(Uri::parse)
    fun dailyEnabled(context: Context) = prefs(context).getBoolean(DAILY_ENABLED, false)
    fun weeklyEnabled(context: Context) = prefs(context).getBoolean(WEEKLY_ENABLED, false)

    fun hasAutoBackupPassword(context: Context): Boolean =
        prefs(context).contains(AUTO_PASSWORD_CIPHER) && prefs(context).contains(AUTO_PASSWORD_IV)

    fun setAutoBackupPassword(context: Context, password: String) {
        requireValidAutoBackupPassword(password)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        prefs(context).edit()
            .putString(AUTO_PASSWORD_IV, android.util.Base64.encodeToString(cipher.iv, android.util.Base64.NO_WRAP))
            .putString(AUTO_PASSWORD_CIPHER, android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP))
            .apply()
    }

    private fun autoBackupPassword(context: Context): String {
        val p = prefs(context)
        val iv = android.util.Base64.decode(p.getString(AUTO_PASSWORD_IV, null) ?: error("رمز بازیابی خودکار تنظیم نشده است"), android.util.Base64.NO_WRAP)
        val data = android.util.Base64.decode(p.getString(AUTO_PASSWORD_CIPHER, null) ?: error("رمز بازیابی خودکار تنظیم نشده است"), android.util.Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(data), Charsets.UTF_8)
    }

    fun isPortableAutoBackup(context: Context, source: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(source)?.use { input ->
            val header = ByteArray(PORTABLE_AUTO_MAGIC.size)
            input.read(header) == header.size && header.contentEquals(PORTABLE_AUTO_MAGIC)
        } ?: false
    }.getOrDefault(false)

    fun setDaily(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(DAILY_ENABLED, enabled).apply()
        val work = PeriodicWorkRequestBuilder<LocalBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build()
        if (enabled) WorkManager.getInstance(context).enqueueUniquePeriodicWork("moalem_daily_backup", ExistingPeriodicWorkPolicy.UPDATE, work)
        else WorkManager.getInstance(context).cancelUniqueWork("moalem_daily_backup")
    }

    fun setWeekly(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(WEEKLY_ENABLED, enabled).apply()
        val work = PeriodicWorkRequestBuilder<LocalBackupWorker>(7, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .setInputData(workDataOf("kind" to "weekly")).build()
        if (enabled) WorkManager.getInstance(context).enqueueUniquePeriodicWork("moalem_weekly_backup", ExistingPeriodicWorkPolicy.UPDATE, work)
        else WorkManager.getInstance(context).cancelUniqueWork("moalem_weekly_backup")
    }

    suspend fun create(context: Context, kind: String, manualPassword: String? = null): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val tree = folder(context) ?: error("ابتدا پوشه پشتیبان را انتخاب کن")
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            val root = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)
            val fileName = when (kind) {
                "daily" -> "MoalemYar_Daily.mybackup"
                "weekly" -> "MoalemYar_Weekly.mybackup"
                else -> "معلم‌یار_پشتیبان_دستی_${android.icu.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.forLanguageTag("fa-IR-u-ca-persian")).format(Date())}.mybackup"
            }
            val previous = findChild(context, tree, fileName)
            val temp = File(context.cacheDir, "backup_payload.zip")
            val snapshot = File(context.cacheDir, "backup_database_snapshot.db").apply { delete() }
            ZipOutputStream(BufferedOutputStream(FileOutputStream(temp))).use { zip ->
                val database = TeacherLocalDatabase.get(context)
                val writable = database.openHelper.writableDatabase
                writable.query("PRAGMA wal_checkpoint(FULL)").use { }
                writable.execSQL("VACUUM INTO '${snapshot.absolutePath.replace("'", "''")}'")
                zipFile(zip, snapshot, "database/moalem_yar_local.db")
                snapshot.delete()
                val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
                prefsDir.listFiles()?.filter { it.isFile && it.extension == "xml" }?.forEach { zipFile(zip, it, "preferences/${it.name}") }
                val files = context.filesDir
                files.walkTopDown().filter { it.isFile }.forEach { f -> zipFile(zip, f, "files/${f.relativeTo(files).path}") }
                val noBackup = context.noBackupFilesDir
                noBackup.walkTopDown().filter { it.isFile }.forEach { f -> zipFile(zip, f, "no_backup/${f.relativeTo(noBackup).path}") }
                context.getExternalFilesDir(null)?.let { external ->
                    external.walkTopDown().filter { it.isFile }.forEach { f -> zipFile(zip, f, "external_files/${f.relativeTo(external).path}") }
                }
            }
            val payload = temp.readBytes()
            val secret = if (kind == "manual") {
                requireValidManualPassword(manualPassword ?: error("رمز پشتیبان دستی وارد نشده است"))
                encryptManual(payload, manualPassword)
            } else encryptPortableAuto(payload, autoBackupPassword(context))
            val target = DocumentsContract.createDocument(resolver, root, "application/octet-stream", fileName) ?: error("ساخت فایل پشتیبان ممکن نشد")
            resolver.openOutputStream(target, "wt")!!.use { it.write(secret) }
            previous?.let { resolver.delete(it, null, null) }
            temp.delete()
            target
        }
    }

    suspend fun restore(context: Context, source: Uri, manualPassword: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = context.contentResolver.openInputStream(source)?.use { it.readBytes() } ?: error("خواندن فایل ممکن نشد")
            val bytes = when {
                isManualPayload(encrypted) -> {
                    requireValidManualPassword(manualPassword ?: error("رمز پشتیبان دستی را وارد کن"))
                    decryptManual(encrypted, manualPassword)
                }
                isPortableAutoPayload(encrypted) -> decryptPortableAuto(
                    encrypted, manualPassword ?: error("رمز بازیابی پشتیبان خودکار را وارد کن")
                )
                else -> decrypt(encrypted) // سازگاری با نسخه‌های قدیمی؛ فقط روی دستگاه سازنده
            }
            val stage = File(context.cacheDir, "restore_stage").apply { deleteRecursively(); mkdirs() }
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val out = File(stage, entry.name).canonicalFile
                    require(out.path.startsWith(stage.canonicalPath + File.separator)) { "ساختار فایل پشتیبان نامعتبر است" }
                    if (!entry.isDirectory) {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zip.copyTo(it) }
                    }
                    zip.closeEntry()
                }
            }
            val restoredDb = File(stage, "database/moalem_yar_local.db")
            require(restoredDb.isFile && restoredDb.length() > 0L) { "فایل پایگاه داده در پشتیبان وجود ندارد یا خالی است" }
            val checkDb = android.database.sqlite.SQLiteDatabase.openDatabase(
                restoredDb.absolutePath, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            )
            try {
                checkDb.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    require(cursor.moveToFirst() && cursor.getString(0) == "ok") { "سلامت پایگاه داده پشتیبان تأیید نشد" }
                }
            } finally { checkDb.close() }

            val db = context.getDatabasePath("moalem_yar_local.db")
            db.parentFile?.mkdirs()
            val rollbackDb = File(context.cacheDir, "pre_restore_database.db")
            if (db.exists()) db.copyTo(rollbackDb, overwrite = true)
            TeacherLocalDatabase.closeForRestore()
            try {
                val stagedDb = File(db.parentFile, "moalem_yar_local.db.restore")
                restoredDb.copyTo(stagedDb, overwrite = true)
                File(db.path + "-wal").delete()
                File(db.path + "-shm").delete()
                if (db.exists() && !db.delete()) error("بستن پایگاه داده فعلی ممکن نشد")
                if (!stagedDb.renameTo(db)) error("جایگزینی پایگاه داده انجام نشد")
                File(stage, "preferences").listFiles()?.filter { it.isFile && it.name != "${BACKUP_PREFS}.xml" }?.forEach {
                    it.copyTo(File(context.applicationInfo.dataDir, "shared_prefs/${it.name}").apply { parentFile?.mkdirs() }, true)
                }
                copyTree(File(stage, "files"), context.filesDir)
                copyTree(File(stage, "no_backup"), context.noBackupFilesDir)
                context.getExternalFilesDir(null)?.let { copyTree(File(stage, "external_files"), it) }
                rollbackDb.delete()
            } catch (failure: Throwable) {
                File(db.path + "-wal").delete()
                File(db.path + "-shm").delete()
                db.delete()
                if (rollbackDb.exists()) rollbackDb.copyTo(db, overwrite = true)
                throw failure
            } finally { stage.deleteRecursively() }
            Unit
        }
    }

    fun list(context: Context): List<Pair<String, Uri>> {
        val tree = folder(context) ?: return emptyList()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val result = mutableListOf<Pair<String, Uri>>()
        context.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (c.moveToNext()) {
                val name = c.getString(nameCol)
                if (name.endsWith(".mybackup")) result += name to DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(idCol))
            }
        }
        return result.sortedByDescending { it.first }
    }

    private fun findChild(context: Context, tree: Uri, name: String): Uri? = list(context).firstOrNull { it.first == name }?.second

    private fun copyTree(source: File, destination: File) {
        if (!source.exists()) return
        source.walkTopDown().filter { it.isFile }.forEach { file ->
            val relative = file.relativeTo(source)
            val target = File(destination, relative.path)
            target.parentFile?.mkdirs()
            file.copyTo(target, overwrite = true)
        }
    }

    private fun zipFile(zip: ZipOutputStream, file: File, path: String) {
        zip.putNextEntry(ZipEntry(path))
        file.inputStream().buffered().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    fun isManualBackup(context: Context, source: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(source)?.use { input ->
            val header = ByteArray(MANUAL_MAGIC.size)
            input.read(header) == header.size && header.contentEquals(MANUAL_MAGIC)
        } ?: false
    }.getOrDefault(false)

    fun isPasswordProtectedBackup(context: Context, source: Uri): Boolean =
        isManualBackup(context, source) || isPortableAutoBackup(context, source)

    fun requireValidAutoBackupPassword(password: String) {
        require(password.matches(Regex("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])[A-Za-z0-9]{6}$"))) {
            "رمز باید دقیقاً ۶ نویسه و شامل حداقل یک عدد، یک حرف کوچک و یک حرف بزرگ انگلیسی باشد"
        }
    }

    fun requireValidManualPassword(password: String) {
        require(password.matches(Regex("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])[A-Za-z0-9]{6}$"))) {
            "رمز باید دقیقاً ۶ نویسه و شامل حداقل یک عدد، یک حرف کوچک و یک حرف بزرگ انگلیسی باشد"
        }
    }

    private fun isManualPayload(input: ByteArray): Boolean =
        input.size > MANUAL_MAGIC.size && input.copyOfRange(0, MANUAL_MAGIC.size).contentEquals(MANUAL_MAGIC)

    private fun isPortableAutoPayload(input: ByteArray): Boolean =
        input.size > PORTABLE_AUTO_MAGIC.size && input.copyOfRange(0, PORTABLE_AUTO_MAGIC.size).contentEquals(PORTABLE_AUTO_MAGIC)

    private fun derivePortableKey(password: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password.toCharArray(), salt, 600_000, 256)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            javax.crypto.spec.SecretKeySpec(encoded, "AES")
        } finally { spec.clearPassword() }
    }

    private fun encryptPortableAuto(input: ByteArray, password: String): ByteArray {
        requireValidAutoBackupPassword(password)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, derivePortableKey(password, salt))
        return PORTABLE_AUTO_MAGIC + salt + cipher.iv + cipher.doFinal(input)
    }

    private fun decryptPortableAuto(input: ByteArray, password: String): ByteArray {
        requireValidAutoBackupPassword(password)
        val headerSize = PORTABLE_AUTO_MAGIC.size + 16 + 12
        require(input.size > headerSize && isPortableAutoPayload(input)) { "ساختار بکاپ خودکار قابل‌انتقال معتبر نیست" }
        val salt = input.copyOfRange(PORTABLE_AUTO_MAGIC.size, PORTABLE_AUTO_MAGIC.size + 16)
        val iv = input.copyOfRange(PORTABLE_AUTO_MAGIC.size + 16, headerSize)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, derivePortableKey(password, salt), GCMParameterSpec(128, iv))
        return try { cipher.doFinal(input.copyOfRange(headerSize, input.size)) }
        catch (_: javax.crypto.AEADBadTagException) { throw IllegalArgumentException("رمز بازیابی اشتباه است یا فایل آسیب دیده است") }
    }

    private fun deriveManualKey(password: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password.toCharArray(), salt, 310_000, 256)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            javax.crypto.spec.SecretKeySpec(encoded, "AES")
        } finally { spec.clearPassword() }
    }

    private fun encryptManual(input: ByteArray, password: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveManualKey(password, salt))
        return MANUAL_MAGIC + salt + cipher.iv + cipher.doFinal(input)
    }

    private fun decryptManual(input: ByteArray, password: String): ByteArray {
        val headerSize = MANUAL_MAGIC.size + 16 + 12
        require(input.size > headerSize && isManualPayload(input)) { "ساختار فایل پشتیبان دستی معتبر نیست" }
        val saltStart = MANUAL_MAGIC.size
        val salt = input.copyOfRange(saltStart, saltStart + 16)
        val iv = input.copyOfRange(saltStart + 16, headerSize)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveManualKey(password, salt), GCMParameterSpec(128, iv))
        return try { cipher.doFinal(input.copyOfRange(headerSize, input.size)) }
        catch (_: javax.crypto.AEADBadTagException) { throw IllegalArgumentException("رمز پشتیبان اشتباه است یا فایل آسیب دیده است") }
    }
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(KEY_ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    private fun encrypt(input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return cipher.iv + cipher.doFinal(input)
    }

    private fun decrypt(input: ByteArray): ByteArray {
        require(input.size > 12) { "فایل پشتیبان ناقص است" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, input.copyOfRange(0, 12)))
        return cipher.doFinal(input.copyOfRange(12, input.size))
    }
}

class LocalBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kind = inputData.getString("kind") ?: "daily"
        if (LocalBackupManager.folder(applicationContext) == null) return Result.retry()
        return LocalBackupManager.create(applicationContext, kind).fold({ Result.success() }, { Result.retry() })
    }
}
