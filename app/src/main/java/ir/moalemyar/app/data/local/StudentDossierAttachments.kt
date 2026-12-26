package ir.moalemyar.app.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * مدیریت ایمن فایل‌های پیوست دانش‌آموز در مسیر اختصاصی داخلی `filesDir/student_dossier_docs`.
 * این ماژول هیچ ارتباطی با گاوصندوق اسناد معلم (`secure_vault` و `moalem_yar_vault.db`) ندارد.
 */
object StudentDossierAttachments {
    private const val DOCS_ROOT_DIR = "student_dossier_docs"
    private const val MAX_FILE_BYTES = 25L * 1024L * 1024L // 25 MB سقف هر فایل پیوست

    fun rootDir(context: Context): File =
        File(context.applicationContext.filesDir, DOCS_ROOT_DIR).apply { mkdirs() }

    private fun studentDir(context: Context, studentId: Long): File =
        File(rootDir(context), "student_$studentId").apply { mkdirs() }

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

    fun importDocumentWithMime(
        context: Context,
        studentId: Long,
        sourceUri: Uri
    ): ImportedAttachmentResult {
        val resolver = context.contentResolver
        val rawDisplayName = queryDisplayName(context, sourceUri)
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
            .ifBlank { "doc" }
            .take(40)
        val fileName = "${safeBase}_${System.currentTimeMillis()}.$ext"
        val destFile = ensureSafeChild(rootDir(context), File(studentDir(context, studentId), fileName))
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
                        if (copied > MAX_FILE_BYTES) error("حجم فایل بیشتر از ۲۵ مگابایت است.")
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
            else -> if (mime.startsWith("image/")) mime else "image/jpeg"
        }
        return ImportedAttachmentResult(
            displayName = rawDisplayName.ifBlank { fileName },
            filePath = destFile.absolutePath,
            mimeType = finalMime,
            sizeBytes = destFile.length()
        )
    }

    fun convertImagesToStoredPdf(
        context: Context,
        studentId: Long,
        imageUris: List<Uri>,
        docTitle: String,
        schoolName: String = "",
        classTitle: String = "",
        dateShamsi: String = ""
    ): ImportedAttachmentResult {
        require(imageUris.isNotEmpty()) { "حداقل یک تصویر انتخاب کنید." }
        val fileName = "scan_${System.currentTimeMillis()}.pdf"
        val destFile = ensureSafeChild(rootDir(context), File(studentDir(context, studentId), fileName))
        val targetUri = Uri.fromFile(destFile)
        try {
            TeacherPdfAndShareUtils.exportImagesToPdf(
                context = context,
                destination = targetUri,
                imageUris = imageUris,
                docTitle = docTitle,
                schoolName = schoolName,
                classTitle = classTitle,
                dateShamsi = dateShamsi
            )
        } catch (t: Throwable) {
            runCatching { destFile.delete() }
            throw t
        }
        return ImportedAttachmentResult(
            displayName = "${docTitle.ifBlank { "اسکن_مدرک" }}.pdf",
            filePath = destFile.absolutePath,
            mimeType = "application/pdf",
            sizeBytes = destFile.length()
        )
    }

    fun deleteStoredFile(context: Context, filePath: String) {
        val file = resolveStoredFile(context, filePath) ?: return
        runCatching { file.delete() }
    }

    fun deleteAllForStudent(context: Context, studentId: Long) {
        runCatching {
            val dir = File(rootDir(context), "student_$studentId")
            ensureSafeChild(rootDir(context), dir)
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    fun deleteAllForAppReset(context: Context) {
        runCatching { rootDir(context).deleteRecursively() }
    }

    fun shareDocument(context: Context, doc: StudentDocumentRecord) {
        val file = resolveStoredFile(context, doc.filePath) ?: error("فایل پیوست یافت نشد.")
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.fileName
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF._-]"), "_")
            .trim('_')
            .ifBlank { "student_doc_${doc.id}" }
        val ext = file.extension.ifBlank { if (doc.mimeType.contains("pdf")) "pdf" else "jpg" }
        val shareTarget = File(exportsDir, if (safeName.endsWith(".$ext", true)) safeName else "$safeName.$ext")
        file.copyTo(shareTarget, overwrite = true)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareTarget)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = doc.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ارسال مدرک دانش‌آموز"))
    }

    fun printStoredPdf(context: Context, file: File, jobTitle: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("سرویس چاپ در این دستگاه در دسترس نیست.")
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(
                    jobTitle.ifBlank { "پرونده_دانش_آموز" }.take(50) + ".pdf"
                )
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pfd = destination ?: run {
                    callback.onWriteFailed("مقصد چاپ در دسترس نیست.")
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(pfd.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                    } else {
                        callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    }
                } catch (t: Throwable) {
                    callback.onWriteFailed(t.message ?: "خطا در آماده‌سازی چاپ")
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobTitle.ifBlank { "چاپ مدرک" }, adapter, attrs)
    }

    fun renderPdfPage(file: File, pageIndex: Int): Pair<Bitmap, Int> {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount
                require(count > 0) { "فایل PDF بدون صفحه است." }
                val safeIdx = pageIndex.coerceIn(0, count - 1)
                renderer.openPage(safeIdx).use { page ->
                    val scale = 2
                    val bmp = Bitmap.createBitmap(
                        (page.width * scale).coerceAtLeast(1),
                        (page.height * scale).coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bmp to count
                }
            }
        }
    }

    fun decodeImagePreview(file: File, maxDim: Int = 1400): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    fun formatReadableSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f مگابایت", mb)
            kb >= 1.0 -> String.format("%.0f کیلوبایت", kb)
            else -> "$bytes بایت"
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.trim().orEmpty()
    }
}

data class ImportedAttachmentResult(
    val displayName: String,
    val filePath: String,
    val mimeType: String,
    val sizeBytes: Long
)
