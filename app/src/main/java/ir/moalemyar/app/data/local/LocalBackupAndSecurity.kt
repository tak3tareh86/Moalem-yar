package ir.moalemyar.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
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
 * پشتیبان‌گیری رمزگذاری‌شده و بازیابی پایگاه داده و تصاویر دانش‌آموزان فقط از طریق فایل انتخاب‌شده توسط خود معلم.
 * فایل پشتیبان با عبارت عبور رمزگذاری می‌شود و به کلید سروری/آنلاین وابسته نیست.
 */
class LocalBackupAndSecurity(private val context: Context) {
    private val random = SecureRandom()
    private val databaseFile: File
        get() = context.getDatabasePath("moalem_yar_local.db")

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
            var extractedDb: File? = null

            ZipInputStream(FileInputStream(tempZip)).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val outFile = File(unzipDir, entry.name)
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

/** قفل محلی با مشتق‌سازی کلید؛ PIN خام ذخیره نمی‌شود. */
class LocalAppLock(context: Context) {
    private val preferences = context.getSharedPreferences("local_app_lock", Context.MODE_PRIVATE)

    fun isConfigured(): Boolean = preferences.contains("salt") && preferences.contains("hash")

    fun configure(pin: CharArray) {
        require(pin.size in 4..12 && pin.all { it.isDigit() }) { "رمز باید ۴ تا ۱۲ رقم باشد." }
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = derive(pin, salt)
        preferences.edit()
            .putString("salt", salt.toHex())
            .putString("hash", hash.toHex())
            .apply()
        pin.fill('\u0000')
        hash.fill(0)
    }

    fun verify(pin: CharArray): Boolean {
        val salt = preferences.getString("salt", null)?.hexToBytes() ?: return false
        val expected = preferences.getString("hash", null)?.hexToBytes() ?: return false
        val actual = derive(pin, salt)
        pin.fill('\u0000')
        return try {
            MessageDigest.isEqual(expected, actual)
        } finally {
            actual.fill(0)
            expected.fill(0)
        }
    }

    fun removeAfterVerification(pin: CharArray): Boolean {
        val valid = verify(pin)
        if (valid) preferences.edit().clear().apply()
        return valid
    }

    private fun derive(pin: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin, salt, 180_000, 256)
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
