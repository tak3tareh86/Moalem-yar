package ir.moalemyar.app.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * مدیریت ایمن پیوست‌های رویدادهای تقویم در مسیر `filesDir/calendar_docs`.
 * کاملاً ایزوله از گاوصندوق اسناد (`secure_vault`) و پوشه پرونده دانش‌آموز (`student_dossier_docs`).
 */
object CalendarAttachmentsManager {
    private const val DOCS_ROOT_DIR = "calendar_docs"
    private const val MAX_FILE_BYTES = 20L * 1024L * 1024L

    fun rootDir(context: Context): File =
        File(context.applicationContext.filesDir, DOCS_ROOT_DIR).apply { mkdirs() }

    private fun eventDir(context: Context, eventId: Long): File =
        File(rootDir(context), "event_$eventId").apply { mkdirs() }

    private fun ensureSafeChild(root: File, candidate: File): File {
        val rootPath = root.canonicalPath + File.separator
        val candPath = candidate.canonicalPath
        require(candPath.startsWith(rootPath)) { "مسیر فایل مجاز نیست." }
        return candidate
    }

    fun resolveStoredFile(context: Context, filePath: String): File? {
        if (filePath.isBlank()) return null
        return runCatching {
            val file = File(filePath)
            ensureSafeChild(rootDir(context), file)
        }.getOrNull()?.takeIf { it.exists() && it.isFile }
    }

    fun importAttachment(context: Context, eventId: Long, sourceUri: Uri): ImportedAttachmentResult {
        val resolver = context.contentResolver
        val rawDisplayName = runCatching {
            resolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.trim().orEmpty()
        val mime = resolver.getType(sourceUri).orEmpty()
        val ext = when {
            rawDisplayName.substringAfterLast('.', "").isNotBlank() ->
                rawDisplayName.substringAfterLast('.').lowercase()
            mime.contains("pdf", true) -> "pdf"
            mime.contains("png", true) -> "png"
            else -> "jpg"
        }.take(6)

        val safeBase = rawDisplayName.substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF._-]"), "_")
            .trim('_')
            .ifBlank { "event_doc" }
            .take(40)
        val fileName = "${safeBase}_${System.currentTimeMillis()}.$ext"
        val destFile = ensureSafeChild(rootDir(context), File(eventDir(context, eventId), fileName))
        val input = resolver.openInputStream(sourceUri) ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
        var copied = 0L
        try {
            input.use { stream ->
                FileOutputStream(destFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        copied += read
                        if (copied > MAX_FILE_BYTES) error("حجم فایل پیوست نباید از ۲۰ مگابایت بیشتر باشد.")
                        out.write(buffer, 0, read)
                    }
                }
            }
        } catch (t: Throwable) {
            runCatching { destFile.delete() }
            throw t
        }

        val finalMime = when (ext) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> if (mime.isNotBlank()) mime else "application/octet-stream"
        }
        return ImportedAttachmentResult(
            displayName = rawDisplayName.ifBlank { fileName },
            filePath = destFile.absolutePath,
            mimeType = finalMime,
            sizeBytes = destFile.length()
        )
    }

    fun deleteStoredFile(context: Context, filePath: String) {
        resolveStoredFile(context, filePath)?.let { runCatching { it.delete() } }
    }

    fun deleteAllForEvent(context: Context, eventId: Long) {
        runCatching {
            val dir = File(rootDir(context), "event_$eventId")
            ensureSafeChild(rootDir(context), dir)
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    fun deleteAllForAppReset(context: Context) {
        runCatching { rootDir(context).deleteRecursively() }
    }

    fun shareAttachment(context: Context, att: CalendarAttachmentRecord) {
        val file = resolveStoredFile(context, att.filePath) ?: error("فایل پیوست یافت نشد.")
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = att.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "cal_att_${att.id}" }
        val ext = file.extension.ifBlank { if (att.mimeType.contains("pdf")) "pdf" else "dat" }
        val target = File(exportsDir, if (safeName.endsWith(".$ext", true)) safeName else "$safeName.$ext")
        file.copyTo(target, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = att.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری پیوست تقویم"))
    }
}
