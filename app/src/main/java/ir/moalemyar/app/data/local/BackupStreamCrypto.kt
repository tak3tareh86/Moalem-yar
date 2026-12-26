package ir.moalemyar.app.data.local

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class BackupProgress(
    val bytesProcessed: Long,
    val totalBytes: Long,
    val phase: String
) {
    val fraction: Float
        get() = if (totalBytes <= 0L) 0f else (bytesProcessed.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
}

/**
 * جریان خروجی رمزگذاری تکه‌ای AES-256-GCM با AAD برای پشتیبانی از فایل‌های بسیار حجیم
 * (صدها مگابایت تا چند گیگابایت) با مصرف رم ثابت و بدون نیاز به بافر کردن کل فایل.
 *
 * قالب هدر:
 *   magic (N bytes) | version (1 byte) | chunkSize (4 bytes Int)
 * قالب هر بلاک:
 *   isFinal (1 byte: 0/1) | ivLen (1 byte) | iv | cipherLen (4 bytes Int) | cipherBytes
 */
class ChunkedGcmOutputStream(
    rawOutput: OutputStream,
    private val secretKey: SecretKey,
    private val magic: ByteArray,
    private val version: Byte,
    private val chunkSize: Int = DEFAULT_CHUNK_SIZE_BYTES,
    private val secureRandom: SecureRandom = SecureRandom(),
    private val onEncryptedChunkWritten: ((Long) -> Unit)? = null
) : OutputStream() {

    private val dataOut = DataOutputStream(rawOutput)
    private val buffer = ByteArray(chunkSize)
    private var bufferedLen = 0
    private var chunkIndex = 0
    private var headerWritten = false
    private var closed = false
    private var failed = false

    private fun ensureHeader() {
        if (!headerWritten) {
            dataOut.write(magic)
            dataOut.writeByte(version.toInt())
            dataOut.writeInt(chunkSize)
            headerWritten = true
        }
    }

    override fun write(b: Int) {
        check(!closed) { "جریان رمزنگاری بسته شده است." }
        buffer[bufferedLen++] = b.toByte()
        if (bufferedLen == buffer.size) {
            flushChunk(isFinal = false)
        }
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        check(!closed) { "جریان رمزنگاری بسته شده است." }
        if (len <= 0) return
        var offset = off
        var remaining = len
        while (remaining > 0) {
            val space = buffer.size - bufferedLen
            val toCopy = minOf(space, remaining)
            System.arraycopy(b, offset, buffer, bufferedLen, toCopy)
            bufferedLen += toCopy
            offset += toCopy
            remaining -= toCopy
            if (bufferedLen == buffer.size) {
                flushChunk(isFinal = false)
            }
        }
    }

    private fun flushChunk(isFinal: Boolean) {
        try {
            ensureHeader()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = ByteArray(IV_LENGTH_BYTES).also(secureRandom::nextBytes)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(buildChunkAad(magic, version, chunkIndex, isFinal))
            val plainLen = bufferedLen
            val cipherBytes = cipher.doFinal(buffer, 0, plainLen)
            dataOut.writeByte(if (isFinal) 1 else 0)
            dataOut.writeByte(iv.size)
            dataOut.write(iv)
            dataOut.writeInt(cipherBytes.size)
            dataOut.write(cipherBytes)
            bufferedLen = 0
            chunkIndex++
            cipherBytes.fill(0)
            onEncryptedChunkWritten?.invoke(plainLen.toLong())
        } catch (t: Throwable) {
            failed = true
            throw t
        }
    }

    override fun flush() {
        if (!closed) {
            dataOut.flush()
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        try {
            if (!failed) {
                flushChunk(isFinal = true)
                dataOut.flush()
            }
        } finally {
            buffer.fill(0)
            runCatching { dataOut.close() }
        }
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES = 512 * 1024
        const val MAX_ALLOWED_CHUNK_SIZE_BYTES = 4 * 1024 * 1024
        const val GCM_TAG_BITS = 128
        const val GCM_TAG_BYTES = GCM_TAG_BITS / 8
        const val IV_LENGTH_BYTES = 12
        const val TRANSFORMATION = "AES/GCM/NoPadding"

        fun buildChunkAad(magic: ByteArray, version: Byte, chunkIndex: Int, isFinal: Boolean): ByteArray =
            ByteBuffer.allocate(magic.size + 1 + 4 + 1)
                .put(magic)
                .put(version)
                .putInt(chunkIndex)
                .put(if (isFinal) 1.toByte() else 0.toByte())
                .array()
    }
}

/**
 * جریان ورودی رمزگشایی تکه‌ای AES-256-GCM با بررسی AAD و سقف ایمن هر بلاک.
 * خطای رمز اشتباه یا فایل دستکاری‌شده را بلافاصله روی همان بلاک اول تشخیص می‌دهد.
 */
class ChunkedGcmInputStream(
    rawInput: InputStream,
    private val secretKey: SecretKey,
    private val expectedMagic: ByteArray,
    private val expectedVersion: Byte,
    headerAlreadyRead: Boolean = false,
    private val onCipherBytesRead: ((Long) -> Unit)? = null,
    private val badTagMessage: String = "عبارت عبور اشتباه است یا فایل پشتیبان آسیب دیده است."
) : InputStream() {

    private val buffered = rawInput as? BufferedInputStream ?: BufferedInputStream(rawInput, 64 * 1024)
    private val dataIn = DataInputStream(buffered)
    private val chunkSize: Int
    private val maxCipherChunk: Int
    private var currentPlain: ByteArray = ByteArray(0)
    private var currentPos = 0
    private var chunkIndex = 0
    private var sawFinal = false
    private var closed = false

    init {
        if (!headerAlreadyRead) {
            val magic = ByteArray(expectedMagic.size)
            try {
                dataIn.readFully(magic)
            } catch (e: EOFException) {
                throw IOException("فایل پشتیبان ناقص یا خالی است.", e)
            }
            if (!magic.contentEquals(expectedMagic)) {
                throw IOException("قالب فایل پشتیبان معتبر نیست.")
            }
            val version = dataIn.readByte()
            if (version != expectedVersion) {
                throw IOException("نسخه این فایل پشتیبان پشتیبانی نمی‌شود.")
            }
        }
        chunkSize = try {
            dataIn.readInt()
        } catch (e: EOFException) {
            throw IOException("فایل پشتیبان ناقص است.", e)
        }
        if (chunkSize <= 0 || chunkSize > ChunkedGcmOutputStream.MAX_ALLOWED_CHUNK_SIZE_BYTES) {
            throw IOException("اندازه بلاک فایل پشتیبان نامعتبر است.")
        }
        maxCipherChunk = chunkSize + ChunkedGcmOutputStream.GCM_TAG_BYTES + 64
    }

    private fun readNextChunk(): Boolean {
        if (sawFinal) return false
        val finalFlagByte = dataIn.read()
        if (finalFlagByte < 0) {
            throw IOException("پایان غیرمنتظره فایل پشتیبان (فایل ناقص یا بریده‌شده است).")
        }
        if (finalFlagByte != 0 && finalFlagByte != 1) {
            throw IOException("ساختار فایل پشتیبان نامعتبر است.")
        }
        val isFinal = finalFlagByte == 1
        val ivLen = try {
            dataIn.readUnsignedByte()
        } catch (e: EOFException) {
            throw IOException("فایل پشتیبان ناقص است.", e)
        }
        if (ivLen !in 12..16) {
            throw IOException("طول شناسه رمزنگاری (IV) نامعتبر است.")
        }
        val iv = try {
            ByteArray(ivLen).also(dataIn::readFully)
        } catch (e: EOFException) {
            throw IOException("فایل پشتیبان ناقص است.", e)
        }
        val cipherLen = try {
            dataIn.readInt()
        } catch (e: EOFException) {
            throw IOException("فایل پشتیبان ناقص است.", e)
        }
        if (cipherLen < ChunkedGcmOutputStream.GCM_TAG_BYTES || cipherLen > maxCipherChunk) {
            throw IOException("اندازه داده رمزنگاری‌شده در فایل پشتیبان نامعتبر است.")
        }
        val cipherBytes = try {
            ByteArray(cipherLen).also(dataIn::readFully)
        } catch (e: EOFException) {
            throw IOException("فایل پشتیبان ناقص یا بریده‌شده است.", e)
        }
        onCipherBytesRead?.invoke(cipherLen.toLong())

        val cipher = Cipher.getInstance(ChunkedGcmOutputStream.TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(ChunkedGcmOutputStream.GCM_TAG_BITS, iv))
        cipher.updateAAD(ChunkedGcmOutputStream.buildChunkAad(expectedMagic, expectedVersion, chunkIndex, isFinal))
        currentPlain.fill(0)
        currentPlain = try {
            cipher.doFinal(cipherBytes)
        } catch (e: AEADBadTagException) {
            throw IOException(badTagMessage, e)
        } finally {
            cipherBytes.fill(0)
        }
        currentPos = 0
        chunkIndex++
        sawFinal = isFinal
        return true
    }

    override fun read(): Int {
        check(!closed) { "جریان رمزگشایی بسته شده است." }
        while (currentPos >= currentPlain.size) {
            if (!readNextChunk()) return -1
        }
        return currentPlain[currentPos++].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        check(!closed) { "جریان رمزگشایی بسته شده است." }
        if (len <= 0) return 0
        var totalRead = 0
        while (totalRead < len) {
            if (currentPos >= currentPlain.size) {
                if (!readNextChunk()) {
                    return if (totalRead == 0) -1 else totalRead
                }
                if (currentPlain.isEmpty()) continue
            }
            val avail = currentPlain.size - currentPos
            val toCopy = minOf(avail, len - totalRead)
            System.arraycopy(currentPlain, currentPos, b, off + totalRead, toCopy)
            currentPos += toCopy
            totalRead += toCopy
        }
        return totalRead
    }

    /**
     * تضمین می‌کند تمام بلاک‌های باقی‌مانده (از جمله بلاک نهایی با isFinal=1)
     * خوانده و از نظر یکپارچگی GCM/AAD بررسی شده‌اند.
     */
    fun verifyFinalChunkRead() {
        check(!closed) { "جریان رمزگشایی بسته شده است." }
        while (!sawFinal) {
            if (!readNextChunk()) break
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        currentPlain.fill(0)
        runCatching { dataIn.close() }
    }
}

object BackupStorageUtils {
    private val ALREADY_COMPRESSED_EXTENSIONS = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp",
        "pdf", "zip", "gz", "7z", "rar",
        "mp3", "m4a", "aac", "ogg", "opus",
        "mp4", "mkv", "mov", "webm", "avi", "3gp"
    )

    fun isLikelyCompressed(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext in ALREADY_COMPRESSED_EXTENSIONS
    }

    fun queryDocumentSize(context: Context, uri: Uri): Long {
        if (uri.scheme == "file") {
            val f = uri.path?.let { File(it) }
            if (f != null && f.exists()) return f.length()
        }
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }

    fun availableBytesFor(dir: File): Long {
        return runCatching {
            val probe = if (dir.exists()) dir else dir.parentFile ?: dir
            StatFs(probe.absolutePath).availableBytes
        }.getOrDefault(-1L)
    }

    fun requireSufficientDiskSpace(dir: File, requiredBytes: Long, actionLabel: String) {
        if (requiredBytes <= 0L) return
        val available = availableBytesFor(dir)
        // در برخی محیط‌های تست یا سیستم‌فایل‌های مجازی ممکن است StatFs عدد نامعتبر برگرداند
        if (available <= 0L) return
        if (available < requiredBytes) {
            error(
                "فضای خالی حافظه گوشی برای $actionLabel کافی نیست. " +
                    "حداقل فضای لازم: ${formatSizePersian(requiredBytes)} • " +
                    "فضای آزاد فعلی: ${formatSizePersian(available)}."
            )
        }
    }

    fun formatSizePersian(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "${safe.toString().toPersianDigits()} بایت"
            safe < 1024L * 1024L -> {
                val kb = safe / 1024.0
                String.format(Locale.US, "%.1f", kb).replace(".", "٫").toPersianDigits() + " کیلوبایت"
            }
            safe < 1024L * 1024L * 1024L -> {
                val mb = safe / (1024.0 * 1024.0)
                val fmt = if (mb >= 100.0) String.format(Locale.US, "%.0f", mb) else String.format(Locale.US, "%.1f", mb).replace(".", "٫")
                fmt.toPersianDigits() + " مگابایت"
            }
            else -> {
                val gb = safe / (1024.0 * 1024.0 * 1024.0)
                String.format(Locale.US, "%.2f", gb).replace(".", "٫").toPersianDigits() + " گیگابایت"
            }
        }
    }

    fun copyFileStreaming(source: File, target: File) {
        target.parentFile?.mkdirs()
        source.inputStream().buffered(64 * 1024).use { input ->
            target.outputStream().buffered(64 * 1024).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        }
    }

    fun replaceDirectorySafely(stagedDir: File, liveDir: File, rollbackDir: File) {
        if (!stagedDir.exists()) return
        if (liveDir.exists()) {
            if (!liveDir.renameTo(rollbackDir)) {
                rollbackDir.deleteRecursively()
                liveDir.copyRecursively(rollbackDir, overwrite = true)
                liveDir.deleteRecursively()
            }
        }
        liveDir.parentFile?.mkdirs()
        if (!stagedDir.renameTo(liveDir)) {
            liveDir.mkdirs()
            stagedDir.copyRecursively(liveDir, overwrite = true)
        }
    }

    fun restoreDirectoryFromRollback(rollbackDir: File, liveDir: File) {
        if (!rollbackDir.exists()) return
        runCatching { liveDir.deleteRecursively() }
        if (!rollbackDir.renameTo(liveDir)) {
            runCatching { rollbackDir.copyRecursively(liveDir, overwrite = true) }
        }
    }
}
