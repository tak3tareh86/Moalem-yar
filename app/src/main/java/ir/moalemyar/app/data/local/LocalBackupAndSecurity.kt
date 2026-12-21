package ir.moalemyar.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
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

    fun exportEncryptedToTree(treeUri: Uri, fileName: String, passphrase: CharArray): String {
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
            exportEncrypted(createdUri, passphrase)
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

    fun exportEncrypted(destination: Uri, passphrase: CharArray) {
        require(passphrase.size >= 8) { "عبارت عبور باید حداقل ۸ نویسه باشد." }
        val source = databaseFile
        require(source.exists()) { "هنوز اطلاعاتی برای پشتیبان‌گیری ثبت نشده است." }

        val zipFile = File(context.cacheDir, "moalem_yar_export_${System.currentTimeMillis()}.zip")
        try {
            ZipOutputStream(FileOutputStream(zipFile)).use { zipOut ->
                // Add database
                zipOut.putNextEntry(ZipEntry("database.db"))
                FileInputStream(source).use { it.copyTo(zipOut) }
                zipOut.closeEntry()

                // Add student photos directory
                val photosDir = File(context.filesDir, "student_photos")
                if (photosDir.exists() && photosDir.isDirectory) {
                    photosDir.listFiles()?.forEach { photo ->
                        if (photo.isFile) {
                            zipOut.putNextEntry(ZipEntry("student_photos/${photo.name}"))
                            FileInputStream(photo).use { it.copyTo(zipOut) }
                            zipOut.closeEntry()
                        }
                    }
                }

                // Add student dossier attachments directory (isolated from secure_vault)
                val docsRoot = StudentDossierAttachments.rootDir(context)
                if (docsRoot.exists() && docsRoot.isDirectory) {
                    docsRoot.walkTopDown().filter { it.isFile }.forEach { docFile ->
                        val rel = docFile.relativeTo(docsRoot).invariantSeparatorsPath
                        zipOut.putNextEntry(ZipEntry("student_dossier_docs/$rel"))
                        FileInputStream(docFile).use { it.copyTo(zipOut) }
                        zipOut.closeEntry()
                    }
                }

                // Add calendar event attachments directory (isolated from secure_vault)
                val calDocsRoot = CalendarAttachmentsManager.rootDir(context)
                if (calDocsRoot.exists() && calDocsRoot.isDirectory) {
                    calDocsRoot.walkTopDown().filter { it.isFile }.forEach { docFile ->
                        val rel = docFile.relativeTo(calDocsRoot).invariantSeparatorsPath
                        zipOut.putNextEntry(ZipEntry("calendar_docs/$rel"))
                        FileInputStream(docFile).use { it.copyTo(zipOut) }
                        zipOut.closeEntry()
                    }
                }

                // Add educational studio assets directory (isolated from secure_vault)
                val studioAssetsRoot = StudioAssetsManager.rootDir(context)
                if (studioAssetsRoot.exists() && studioAssetsRoot.isDirectory) {
                    studioAssetsRoot.walkTopDown().filter { it.isFile }.forEach { assetFile ->
                        val rel = assetFile.relativeTo(studioAssetsRoot).invariantSeparatorsPath
                        zipOut.putNextEntry(ZipEntry("studio_assets/$rel"))
                        FileInputStream(assetFile).use { it.copyTo(zipOut) }
                        zipOut.closeEntry()
                    }
                }
            }

            val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
            val iv = ByteArray(IV_SIZE).also(random::nextBytes)
            val cipher = cipher(Cipher.ENCRYPT_MODE, passphrase, salt, iv)
            val output = requireNotNull(context.contentResolver.openOutputStream(destination))
            DataOutputStream(output).use { data ->
                data.write(MAGIC)
                data.write(salt)
                data.write(iv)
                CipherOutputStream(data, cipher).use { encrypted ->
                    FileInputStream(zipFile).use { input -> input.copyTo(encrypted) }
                }
            }
        } finally {
            zipFile.delete()
        }
    }

    fun restoreEncrypted(source: Uri, passphrase: CharArray) {
        require(passphrase.size >= 8) { "عبارت عبور معتبر نیست." }
        val input = requireNotNull(context.contentResolver.openInputStream(source))
        val tempZip = File(context.cacheDir, "moalem_yar_restore_${System.currentTimeMillis()}.zip")
        val unzipDir = File(context.cacheDir, "moalem_yar_unzip_${System.currentTimeMillis()}")
        try {
            DataInputStream(input).use { data ->
                val magic = ByteArray(MAGIC.size)
                data.readFully(magic)
                require(magic.contentEquals(MAGIC)) { "قالب فایل پشتیبان معلم‌یار معتبر نیست." }
                val salt = ByteArray(SALT_SIZE).also(data::readFully)
                val iv = ByteArray(IV_SIZE).also(data::readFully)
                val decryptor = CipherInputStream(data, cipher(Cipher.DECRYPT_MODE, passphrase, salt, iv))
                FileOutputStream(tempZip).use { output -> decryptor.use { it.copyTo(output) } }
            }

            unzipDir.mkdirs()
            val canonicalUnzipRoot = unzipDir.canonicalPath + File.separator
            var extractedDb: File? = null

            ZipInputStream(FileInputStream(tempZip)).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val outFile = File(unzipDir, entry.name)
                    require(outFile.canonicalPath.startsWith(canonicalUnzipRoot)) {
                        "مسیر فایل داخل بسته پشتیبان معتبر نیست."
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { out -> zipIn.copyTo(out) }
                        if (entry.name == "database.db") {
                            extractedDb = outFile
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }

            val tempDb = requireNotNull(extractedDb) { "فایل پایگاه داده در پشتیبان یافت نشد." }
            validateDatabase(tempDb)

            MoalemYarDatabase.closeInstance()
            val target = databaseFile
            target.parentFile?.mkdirs()
            File(context.getDatabasePath("moalem_yar_local.db-wal").path).delete()
            File(context.getDatabasePath("moalem_yar_local.db-shm").path).delete()
            require(tempDb.copyTo(target, overwrite = true).exists()) { "بازیابی فایل پایگاه داده انجام نشد." }

            // Restore student photos directory
            val restoredPhotosDir = File(unzipDir, "student_photos")
            if (restoredPhotosDir.exists() && restoredPhotosDir.isDirectory) {
                val targetPhotosDir = File(context.filesDir, "student_photos").apply { mkdirs() }
                restoredPhotosDir.listFiles()?.forEach { f ->
                    if (f.isFile) {
                        f.copyTo(File(targetPhotosDir, f.name), overwrite = true)
                    }
                }
            }

            // Restore student dossier documents directory safely
            val restoredDocsDir = File(unzipDir, "student_dossier_docs")
            if (restoredDocsDir.exists() && restoredDocsDir.isDirectory) {
                val targetDocsDir = StudentDossierAttachments.rootDir(context)
                val canonicalTargetDocs = targetDocsDir.canonicalPath + File.separator
                restoredDocsDir.walkTopDown().filter { it.isFile }.forEach { f ->
                    val rel = f.relativeTo(restoredDocsDir).invariantSeparatorsPath
                    val out = File(targetDocsDir, rel)
                    require(out.canonicalPath.startsWith(canonicalTargetDocs)) {
                        "مسیر مدرک دانش‌آموز در فایل پشتیبان معتبر نیست."
                    }
                    out.parentFile?.mkdirs()
                    f.copyTo(out, overwrite = true)
                }
            }

            // Restore calendar event attachments safely
            val restoredCalDir = File(unzipDir, "calendar_docs")
            if (restoredCalDir.exists() && restoredCalDir.isDirectory) {
                val targetCalDir = CalendarAttachmentsManager.rootDir(context)
                val canonicalCalDocs = targetCalDir.canonicalPath + File.separator
                restoredCalDir.walkTopDown().filter { it.isFile }.forEach { f ->
                    val rel = f.relativeTo(restoredCalDir).invariantSeparatorsPath
                    val out = File(targetCalDir, rel)
                    require(out.canonicalPath.startsWith(canonicalCalDocs)) {
                        "مسیر پیوست تقویم در فایل پشتیبان معتبر نیست."
                    }
                    out.parentFile?.mkdirs()
                    f.copyTo(out, overwrite = true)
                }
            }

            // Restore educational studio assets safely
            val restoredStudioDir = File(unzipDir, "studio_assets")
            if (restoredStudioDir.exists() && restoredStudioDir.isDirectory) {
                val targetStudioDir = StudioAssetsManager.rootDir(context)
                val canonicalStudioDocs = targetStudioDir.canonicalPath + File.separator
                restoredStudioDir.walkTopDown().filter { it.isFile }.forEach { f ->
                    val rel = f.relativeTo(restoredStudioDir).invariantSeparatorsPath
                    val out = File(targetStudioDir, rel)
                    require(out.canonicalPath.startsWith(canonicalStudioDocs)) {
                        "مسیر فایل استودیو در فایل پشتیبان معتبر نیست."
                    }
                    out.parentFile?.mkdirs()
                    f.copyTo(out, overwrite = true)
                }
            }

            // بازسازی تمام اعلان‌ها و یادآورهای تقویم پس از بازیابی
            ReminderScheduler.rescheduleAll(context)
        } finally {
            tempZip.delete()
            unzipDir.deleteRecursively()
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

    private fun cipher(mode: Int, passphrase: CharArray, salt: ByteArray, iv: ByteArray): Cipher {
        val spec = PBEKeySpec(passphrase, salt, ITERATIONS, KEY_BITS)
        val keyBytes = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(mode, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        keyBytes.fill(0)
        return cipher
    }

    companion object {
        private val MAGIC = byteArrayOf(0x4D, 0x59, 0x42, 0x31)
        private const val SALT_SIZE = 16
        private const val IV_SIZE = 12
        private const val ITERATIONS = 160_000
        private const val KEY_BITS = 256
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
