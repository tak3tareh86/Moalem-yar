package ir.moalemyar.app.vault.core

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * آداپتور چاپ بومی اندروید برای اسناد PDF داخل گاوصندوق.
 * امکان چاپ مستقیم اسناد چندصفحه‌ای را بدون نیاز به خروجی گرفتن دستی در برنامه‌های دیگر فراهم می‌کند.
 */
class VaultPdfPrintAdapter(
    private val decryptedPdfFile: File,
    private val documentTitle: String,
    private val onFinished: (() -> Unit)? = null,
    private val onError: ((String) -> Unit)? = null
) : PrintDocumentAdapter() {

    private var cachedPageCount: Int = PrintDocumentInfo.PAGE_COUNT_UNKNOWN

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        if (!decryptedPdfFile.exists() || !decryptedPdfFile.canRead()) {
            val msg = "فایل سند برای چاپ در دسترس نیست."
            onError?.invoke(msg)
            callback.onLayoutFailed(msg)
            return
        }

        val pageCount = runCatching {
            ParcelFileDescriptor.open(decryptedPdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrElse {
            PrintDocumentInfo.PAGE_COUNT_UNKNOWN
        }
        cachedPageCount = pageCount

        val safeName = documentTitle.trim().ifBlank { "سند_گاوصندوق" }
            .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
        val info = PrintDocumentInfo.Builder(safeName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pageCount)
            .build()

        val changed = oldAttributes == null || oldAttributes != newAttributes
        callback.onLayoutFinished(info, changed)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }
        try {
            FileInputStream(decryptedPdfFile).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (t: Throwable) {
            val msg = "خطا در ارسال سند به چاپگر: ${t.message ?: "نامشخص"}"
            onError?.invoke(msg)
            callback.onWriteFailed(msg)
        }
    }

    override fun onFinish() {
        super.onFinish()
        onFinished?.invoke()
    }

    companion object {
        fun printDocument(
            context: Context,
            decryptedPdfFile: File,
            documentTitle: String,
            onFinished: () -> Unit = {},
            onError: (String) -> Unit = {}
        ) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager == null) {
                onFinished()
                onError("سرویس چاپ در این دستگاه در دسترس نیست.")
                return
            }
            val safeJobName = documentTitle.trim().ifBlank { "سند محرمانه" }
            val attrs = PrintAttributes.Builder()
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()
            runCatching {
                printManager.print(
                    safeJobName,
                    VaultPdfPrintAdapter(
                        decryptedPdfFile = decryptedPdfFile,
                        documentTitle = safeJobName,
                        onFinished = onFinished,
                        onError = onError
                    ),
                    attrs
                )
            }.onFailure {
                onFinished()
                onError("امکان باز کردن صفحه چاپ وجود ندارد: ${it.message ?: "چاپگری یافت نشد."}")
            }
        }
    }
}
