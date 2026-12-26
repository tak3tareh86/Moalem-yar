package ir.moalemyar.app.vault.core

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import ir.moalemyar.app.data.local.ChunkedGcmInputStream
import ir.moalemyar.app.data.local.ChunkedGcmOutputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * سرویس مستقل رمزنگاری و رمزگشایی گاوصندوق اسناد.
 * - تمام فایل‌های PDF با AES-256-GCM تکه‌ای (جریانی) و AAD احراز هویت‌شده رمزنگاری می‌شوند.
 * - کلید اصلی درون Android Keystore محافظت می‌شود و از حافظه برنامه بیرون نمی‌آید.
 * - برای پشتیبان مستقل (.mvb)، رمزنگاری مبتنی بر عبارت عبور (PBKDF2-HMAC-SHA256 + AES-256-GCM)
 *   استفاده می‌شود تا فایل پشتیبان روی دستگاه دیگر نیز به‌صورت امن قابل بازیابی باشد.
 */
object VaultCryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "moalem_yar_vault_master_key_v1"
    private const val BIOMETRIC_KEY_ALIAS = "moalem_yar_vault_biometric_key_v1"

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SIZE_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private const val CHUNK_SIZE_BYTES = 64 * 1024 // 64 KB — مناسب دستگاه‌های کم‌حافظه

    private val STREAM_MAGIC = byteArrayOf('M'.code.toByte(), 'Y'.code.toByte(), 'V'.code.toByte(), '1'.code.toByte())
    private const val STREAM_VERSION: Byte = 1

    private val BACKUP_MAGIC = byteArrayOf('M'.code.toByte(), 'V'.code.toByte(), 'B'.code.toByte(), '1'.code.toByte())
    private const val BACKUP_VERSION: Byte = 1
    private const val BACKUP_SALT_BYTES = 16
    private const val BACKUP_PBKDF2_ITERATIONS = 180_000

    private val secureRandom = SecureRandom()

    private fun getKeyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    @Synchronized
    fun getOrCreateMasterKey(): SecretKey {
        val ks = getKeyStore()
        (ks.getKey(MASTER_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(KEY_SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    /**
     * کلید سخت‌افزاری/Keystore وابسته به احراز هویت بیومتریک قوی (Class 3).
     * در صورت ثبت اثر انگشت جدید در گوشی، کلید نامعتبر می‌شود تا از سوءاستفاده جلوگیری شود.
     */
    @Synchronized
    fun getOrCreateBiometricKey(recreateIfInvalidated: Boolean = false): SecretKey? {
        val ks = getKeyStore()
        if (recreateIfInvalidated && ks.containsAlias(BIOMETRIC_KEY_ALIAS)) {
            runCatching { ks.deleteEntry(BIOMETRIC_KEY_ALIAS) }
        }
        (ks.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        return runCatching {
            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val builder = KeyGenParameterSpec.Builder(
                BIOMETRIC_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(KEY_SIZE_BITS)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
            } else {
                @Suppress("DEPRECATION")
                builder.setUserAuthenticationValidityDurationSeconds(-1)
            }
            keyGen.init(builder.build())
            keyGen.generateKey()
        }.getOrNull()
    }

    fun deleteBiometricKey() {
        runCatching {
            val ks = getKeyStore()
            if (ks.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                ks.deleteEntry(BIOMETRIC_KEY_ALIAS)
            }
        }
    }

    fun createBiometricEncryptCipher(): Pair<Cipher?, Boolean> {
        return try {
            val key = getOrCreateBiometricKey(recreateIfInvalidated = false) ?: return null to false
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher to false
        } catch (_: KeyPermanentlyInvalidatedException) {
            null to true
        } catch (_: Throwable) {
            null to false
        }
    }

    fun createBiometricDecryptCipher(iv: ByteArray): Pair<Cipher?, Boolean> {
        return try {
            val key = getOrCreateBiometricKey(recreateIfInvalidated = false) ?: return null to false
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher to false
        } catch (_: KeyPermanentlyInvalidatedException) {
            null to true
        } catch (_: Throwable) {
            null to false
        }
    }

    /** تخمین امن بیشینه حجم فایل رمزنگاری‌شده برای بررسی سهمیه پیش از شروع رمزنگاری. */
    fun estimateEncryptedSize(plainSizeBytes: Long): Long {
        if (plainSizeBytes <= 0L) return 64L
        val chunks = (plainSizeBytes + CHUNK_SIZE_BYTES - 1L) / CHUNK_SIZE_BYTES
        val header = STREAM_MAGIC.size + 1 + 4
        val perChunkOverhead = IV_LENGTH_BYTES + 1 + 4 + (GCM_TAG_BITS / 8)
        return plainSizeBytes + header + chunks * perChunkOverhead
    }

    fun encryptFileWithMasterKey(plainFile: File, destEncryptedFile: File): Long {
        val masterKey = getOrCreateMasterKey()
        destEncryptedFile.parentFile?.mkdirs()
        try {
            FileInputStream(plainFile).buffered(CHUNK_SIZE_BYTES).use { input ->
                FileOutputStream(destEncryptedFile).buffered(CHUNK_SIZE_BYTES).use { output ->
                    encryptStreamChunked(
                        input = input,
                        output = output,
                        secretKey = masterKey,
                        magic = STREAM_MAGIC,
                        version = STREAM_VERSION,
                        useKeystoreRandomIv = true
                    )
                }
            }
            return destEncryptedFile.length()
        } catch (t: Throwable) {
            destEncryptedFile.delete()
            throw t
        }
    }

    fun decryptFileWithMasterKey(encryptedFile: File, destPlainFile: File): Long {
        if (!encryptedFile.exists() || !encryptedFile.isFile) {
            throw VaultCorruptionException("فایل رمزنگاری‌شده در حافظه گاوصندوق یافت نشد.")
        }
        val masterKey = getOrCreateMasterKey()
        destPlainFile.parentFile?.mkdirs()
        try {
            FileInputStream(encryptedFile).buffered(CHUNK_SIZE_BYTES).use { input ->
                FileOutputStream(destPlainFile).buffered(CHUNK_SIZE_BYTES).use { output ->
                    return decryptStreamChunked(
                        input = input,
                        output = output,
                        secretKey = masterKey,
                        expectedMagic = STREAM_MAGIC,
                        expectedVersion = STREAM_VERSION
                    )
                }
            }
        } catch (t: Throwable) {
            secureDelete(destPlainFile)
            when (t) {
                is VaultCorruptionException -> throw t
                is AEADBadTagException -> throw VaultCorruptionException(
                    "یکپارچگی فایل رمزنگاری‌شده تأیید نشد (احتمال دستکاری یا خرابی فایل).",
                    t
                )
                else -> throw VaultCorruptionException("رمزگشایی فایل ناموفق بود.", t)
            }
        }
    }

    fun encryptStreamWithPassphrase(
        input: InputStream,
        rawOutput: OutputStream,
        passphrase: CharArray
    ) {
        val salt = ByteArray(BACKUP_SALT_BYTES).also(secureRandom::nextBytes)
        val keyBytes = deriveBackupKey(passphrase, salt)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        try {
            val out = BufferedOutputStream(rawOutput, CHUNK_SIZE_BYTES)
            out.write(BACKUP_MAGIC)
            out.write(BACKUP_VERSION.toInt())
            out.write(salt)
            encryptStreamChunked(
                input = input,
                output = out,
                secretKey = keySpec,
                magic = BACKUP_MAGIC,
                version = BACKUP_VERSION,
                useKeystoreRandomIv = false
            )
            out.flush()
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decryptStreamWithPassphrase(
        rawInput: InputStream,
        output: OutputStream,
        passphrase: CharArray
    ): Long {
        val buffered = BufferedInputStream(rawInput, CHUNK_SIZE_BYTES)
        val dataIn = DataInputStream(buffered)
        val magic = ByteArray(BACKUP_MAGIC.size)
        try {
            dataIn.readFully(magic)
        } catch (e: EOFException) {
            throw VaultCorruptionException("فایل پشتیبان گاوصندوق ناقص یا خالی است.", e)
        }
        if (!magic.contentEquals(BACKUP_MAGIC)) {
            throw VaultCorruptionException("قالب فایل پشتیبان گاوصندوق معتبر نیست.")
        }
        val version = dataIn.readByte()
        if (version != BACKUP_VERSION) {
            throw VaultCorruptionException("نسخه این فایل پشتیبان پشتیبانی نمی‌شود.")
        }
        val salt = ByteArray(BACKUP_SALT_BYTES).also(dataIn::readFully)
        val keyBytes = deriveBackupKey(passphrase, salt)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        return try {
            decryptStreamChunked(
                input = buffered,
                output = output,
                secretKey = keySpec,
                expectedMagic = BACKUP_MAGIC,
                expectedVersion = BACKUP_VERSION
            )
        } catch (e: AEADBadTagException) {
            throw VaultCorruptionException("عبارت عبور اشتباه است یا فایل پشتیبان آسیب دیده است.", e)
        } finally {
            keyBytes.fill(0)
        }
    }

    /**
     * جریان خروجی رمزگذاری جریان‌محور برای پشتیبان مستقل گاوصندوق (.mvb)
     * با حفظ کامل سازگاری باینری قالب MVB1 (هدر + نمک + جریان تکه‌ای AES-256-GCM با AAD).
     */
    fun openPassphraseEncryptStream(
        rawOutput: OutputStream,
        passphrase: CharArray,
        onChunkPlainBytesWritten: ((Long) -> Unit)? = null
    ): ChunkedGcmOutputStream {
        val salt = ByteArray(BACKUP_SALT_BYTES).also(secureRandom::nextBytes)
        val keyBytes = deriveBackupKey(passphrase, salt)
        val keySpec = try {
            SecretKeySpec(keyBytes, "AES")
        } finally {
            keyBytes.fill(0)
        }
        val out = BufferedOutputStream(rawOutput, CHUNK_SIZE_BYTES)
        out.write(BACKUP_MAGIC)
        out.write(BACKUP_VERSION.toInt())
        out.write(salt)
        out.flush()
        return ChunkedGcmOutputStream(
            rawOutput = out,
            secretKey = keySpec,
            magic = BACKUP_MAGIC,
            version = BACKUP_VERSION,
            chunkSize = CHUNK_SIZE_BYTES,
            secureRandom = secureRandom,
            onEncryptedChunkWritten = onChunkPlainBytesWritten
        )
    }

    /**
     * جریان ورودی رمزگشایی جریان‌محور برای پشتیبان مستقل گاوصندوق (.mvb)
     * با اعتبارسنجی امضا، نسخه، AAD و طول بلاک‌ها بدون ساخت فایل ZIP موقت روی حافظه.
     */
    fun openPassphraseDecryptStream(
        rawInput: InputStream,
        passphrase: CharArray,
        onCipherBytesRead: ((Long) -> Unit)? = null
    ): ChunkedGcmInputStream {
        val buffered = BufferedInputStream(rawInput, CHUNK_SIZE_BYTES)
        val dataIn = DataInputStream(buffered)
        val magic = ByteArray(BACKUP_MAGIC.size)
        try {
            dataIn.readFully(magic)
        } catch (e: EOFException) {
            throw VaultCorruptionException("فایل پشتیبان گاوصندوق ناقص یا خالی است.", e)
        }
        if (!magic.contentEquals(BACKUP_MAGIC)) {
            throw VaultCorruptionException("قالب فایل پشتیبان گاوصندوق معتبر نیست.")
        }
        val version = try {
            dataIn.readByte()
        } catch (e: EOFException) {
            throw VaultCorruptionException("فایل پشتیبان گاوصندوق ناقص است.", e)
        }
        if (version != BACKUP_VERSION) {
            throw VaultCorruptionException("نسخه این فایل پشتیبان پشتیبانی نمی‌شود.")
        }
        val salt = try {
            ByteArray(BACKUP_SALT_BYTES).also(dataIn::readFully)
        } catch (e: EOFException) {
            throw VaultCorruptionException("فایل پشتیبان گاوصندوق ناقص است.", e)
        }
        val keyBytes = deriveBackupKey(passphrase, salt)
        val keySpec = try {
            SecretKeySpec(keyBytes, "AES")
        } finally {
            keyBytes.fill(0)
        }
        return try {
            ChunkedGcmInputStream(
                rawInput = buffered,
                secretKey = keySpec,
                expectedMagic = BACKUP_MAGIC,
                expectedVersion = BACKUP_VERSION,
                headerAlreadyRead = false,
                onCipherBytesRead = onCipherBytesRead,
                badTagMessage = "عبارت عبور اشتباه است یا فایل پشتیبان آسیب دیده است."
            )
        } catch (e: java.io.IOException) {
            throw VaultCorruptionException(e.message ?: "ساختار فایل پشتیبان گاوصندوق نامعتبر است.", e)
        }
    }

    private fun encryptStreamChunked(
        input: InputStream,
        output: OutputStream,
        secretKey: SecretKey,
        magic: ByteArray,
        version: Byte,
        useKeystoreRandomIv: Boolean
    ) {
        val dataOut = DataOutputStream(output)
        dataOut.write(magic)
        dataOut.writeByte(version.toInt())
        dataOut.writeInt(CHUNK_SIZE_BYTES)

        val buffer = ByteArray(CHUNK_SIZE_BYTES)
        val nextBuffer = ByteArray(CHUNK_SIZE_BYTES)
        var currentLen = readFullyUpTo(input, buffer)
        var chunkIndex = 0

        try {
            while (true) {
                val nextLen = if (currentLen == buffer.size) readFullyUpTo(input, nextBuffer) else 0
                val isFinal = nextLen <= 0

                val cipher = Cipher.getInstance(TRANSFORMATION)
                val iv: ByteArray
                if (useKeystoreRandomIv) {
                    cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                    iv = cipher.iv
                } else {
                    iv = ByteArray(IV_LENGTH_BYTES).also(secureRandom::nextBytes)
                    cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                }
                val aad = buildChunkAad(magic, version, chunkIndex, isFinal)
                cipher.updateAAD(aad)
                val plainSlice = if (currentLen > 0) buffer else ByteArray(0)
                val cipherBytes = cipher.doFinal(plainSlice, 0, currentLen.coerceAtLeast(0))

                dataOut.writeByte(if (isFinal) 1 else 0)
                dataOut.writeByte(iv.size)
                dataOut.write(iv)
                dataOut.writeInt(cipherBytes.size)
                dataOut.write(cipherBytes)

                if (isFinal) break
                System.arraycopy(nextBuffer, 0, buffer, 0, nextLen)
                currentLen = nextLen
                chunkIndex++
            }
            dataOut.flush()
        } finally {
            buffer.fill(0)
            nextBuffer.fill(0)
        }
    }

    private fun decryptStreamChunked(
        input: InputStream,
        output: OutputStream,
        secretKey: SecretKey,
        expectedMagic: ByteArray,
        expectedVersion: Byte
    ): Long {
        val dataIn = DataInputStream(input)
        val magic = ByteArray(expectedMagic.size)
        dataIn.readFully(magic)
        if (!magic.contentEquals(expectedMagic)) {
            throw VaultCorruptionException("امضای فایل رمزنگاری‌شده نامعتبر است.")
        }
        val version = dataIn.readByte()
        if (version != expectedVersion) {
            throw VaultCorruptionException("نسخه رمزنگاری فایل پشتیبانی نمی‌شود.")
        }
        val chunkSize = dataIn.readInt()
        if (chunkSize <= 0 || chunkSize > 4 * 1024 * 1024) {
            throw VaultCorruptionException("اندازه بلاک فایل رمزنگاری‌شده نامعتبر است.")
        }

        var totalPlainBytes = 0L
        var chunkIndex = 0
        var sawFinal = false
        val maxCipherChunk = chunkSize + (GCM_TAG_BITS / 8) + 64

        while (!sawFinal) {
            val finalFlagByte = dataIn.read()
            if (finalFlagByte < 0) {
                throw VaultCorruptionException("پایان غیرمنتظره فایل رمزنگاری‌شده (احتمال بریدگی فایل).")
            }
            val isFinal = finalFlagByte == 1
            if (finalFlagByte != 0 && finalFlagByte != 1) {
                throw VaultCorruptionException("پرچم انتهای بلاک نامعتبر است.")
            }
            val ivLen = dataIn.readUnsignedByte()
            if (ivLen !in 12..16) {
                throw VaultCorruptionException("طول IV نامعتبر است.")
            }
            val iv = ByteArray(ivLen).also(dataIn::readFully)
            val cipherLen = dataIn.readInt()
            if (cipherLen < (GCM_TAG_BITS / 8) || cipherLen > maxCipherChunk) {
                throw VaultCorruptionException("طول داده رمزنگاری‌شده نامعتبر است.")
            }
            val cipherBytes = ByteArray(cipherLen).also(dataIn::readFully)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(buildChunkAad(magic, version, chunkIndex, isFinal))
            val plainBytes = cipher.doFinal(cipherBytes)
            try {
                if (plainBytes.isNotEmpty()) {
                    output.write(plainBytes)
                    totalPlainBytes += plainBytes.size
                }
            } finally {
                plainBytes.fill(0)
                cipherBytes.fill(0)
            }
            sawFinal = isFinal
            chunkIndex++
        }
        output.flush()
        return totalPlainBytes
    }

    private fun buildChunkAad(magic: ByteArray, version: Byte, chunkIndex: Int, isFinal: Boolean): ByteArray {
        return ByteBuffer.allocate(magic.size + 1 + 4 + 1)
            .put(magic)
            .put(version)
            .putInt(chunkIndex)
            .put(if (isFinal) 1.toByte() else 0.toByte())
            .array()
    }

    private fun readFullyUpTo(input: InputStream, target: ByteArray): Int {
        var total = 0
        while (total < target.size) {
            val read = input.read(target, total, target.size - total)
            if (read <= 0) break
            total += read
        }
        return total
    }

    private fun deriveBackupKey(passphrase: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, BACKUP_PBKDF2_ITERATIONS, KEY_SIZE_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** پاک‌سازی امن فایل موقت یا حساس قبل از حذف از سیستم فایل. */
    fun secureDelete(file: File?) {
        if (file == null || !file.exists()) return
        runCatching {
            if (file.isFile) {
                val len = file.length()
                if (len in 1..(8L * 1024L * 1024L)) {
                    RandomAccessFile(file, "rws").use { raf ->
                        val zeros = ByteArray(minOf(len, 64L * 1024L).toInt())
                        var remaining = len
                        raf.seek(0)
                        while (remaining > 0L) {
                            val toWrite = minOf(remaining, zeros.size.toLong()).toInt()
                            raf.write(zeros, 0, toWrite)
                            remaining -= toWrite
                        }
                    }
                }
            }
        }
        runCatching { file.delete() }
    }

    fun isKeystoreMasterKeyHealthy(): Boolean {
        return runCatching {
            val key = getOrCreateMasterKey()
            val sample = "vault-ok".toByteArray(Charsets.UTF_8)
            val enc = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key) }
            val ct = enc.doFinal(sample)
            val dec = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, enc.iv))
            }
            val pt = dec.doFinal(ct)
            pt.contentEquals(sample)
        }.getOrDefault(false)
    }
}
