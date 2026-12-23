package ir.moalemyar.app.ui.home

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * درخواست واحد برای تولید و پیش‌نمایش هر فایل PDF پیش از ذخیره در حافظه گوشی، اشتراک‌گذاری یا چاپ.
 */
data class PdfPreviewRequest(
    val title: String,
    val suggestedFileName: String,
    val badgeText: String = "PDF رسمی",
    val successMessage: String = "فایل PDF با موفقیت ذخیره شد.",
    val generate: (Context, Uri) -> Unit
)

internal fun sanitizePdfFileName(raw: String): String {
    val cleaned = raw
        .trim()
        .replace(Regex("[\\\\/:*?\"<>|]+"), "_")
        .replace(Regex("\\s+"), "_")
        .trim('_')
        .ifBlank { "moalemyar_document" }
    return if (cleaned.endsWith(".pdf", ignoreCase = true)) cleaned else "$cleaned.pdf"
}

private fun formatPdfSizePersian(bytes: Long): String {
    return when {
        bytes <= 0L -> "۰ کیلوبایت"
        bytes < 1024L -> "${bytes.toPersianDigits()} بایت"
        bytes < 1024L * 1024L -> {
            val kb = ((bytes + 512L) / 1024L).coerceAtLeast(1L)
            "${kb.toPersianDigits()} کیلوبایت"
        }
        else -> {
            val tenths = ((bytes * 10L) / (1024L * 1024L)).coerceAtLeast(10L)
            val whole = tenths / 10L
            val frac = tenths % 10L
            "${whole.toPersianDigits()}٫${frac.toPersianDigits()} مگابایت"
        }
    }
}

private fun cleanupStalePreviewFiles(dir: File) {
    runCatching {
        val cutoff = System.currentTimeMillis() - 30L * 60_000L
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("preview_") && file.name.endsWith(".pdf") && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }
}

private class FilePdfPrintAdapter(
    private val file: File,
    private val jobName: String,
    private val knownPageCount: Int
) : PrintDocumentAdapter() {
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
        val info = PrintDocumentInfo.Builder(jobName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(knownPageCount.takeIf { it > 0 } ?: PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        callback.onLayoutFinished(info, true)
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
        runCatching {
            FileInputStream(file).use { input ->
                FileOutputStream(destination.fileDescriptor).use { output ->
                    val buffer = ByteArray(16 * 1024)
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
        }.onFailure { err ->
            callback.onWriteFailed(err.message ?: "خطا در آماده‌سازی فایل برای چاپ.")
        }
    }
}

/**
 * پیش‌نمایش یکپارچه و شیک PDF برای تمام خروجی‌های برنامه.
 * فایل فقط یک بار در کش موقت ساخته می‌شود؛ ذخیره، اشتراک‌گذاری و چاپ از همان فایل آماده انجام می‌گیرند
 * و پس از بستن دیالوگ، منابع و فایل موقت به‌طور کامل پاک‌سازی می‌شوند.
 */
@Composable
fun UnifiedPdfPreviewDialog(
    request: PdfPreviewRequest,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safeFileName = remember(request.suggestedFileName) { sanitizePdfFileName(request.suggestedFileName) }

    val renderLock = remember(request) { Any() }
    var tempFile by remember(request) { mutableStateOf<File?>(null) }
    var tempUri by remember(request) { mutableStateOf<Uri?>(null) }
    var pfd by remember(request) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember(request) { mutableStateOf<PdfRenderer?>(null) }

    var isGenerating by remember(request) { mutableStateOf(true) }
    var isRenderingPage by remember(request) { mutableStateOf(false) }
    var errorMessage by remember(request) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(request) { mutableIntStateOf(0) }

    var pageCount by remember(request) { mutableIntStateOf(0) }
    var currentPage by remember(request) { mutableIntStateOf(0) }
    var fileSizeBytes by remember(request) { mutableStateOf(0L) }
    var pageBitmap by remember(request) { mutableStateOf<Bitmap?>(null) }

    var scale by remember(request) { mutableFloatStateOf(1f) }
    var offsetX by remember(request) { mutableFloatStateOf(0f) }
    var offsetY by remember(request) { mutableFloatStateOf(0f) }

    var isSaving by remember(request) { mutableStateOf(false) }
    var statusBanner by remember(request) { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun releaseResources() {
        synchronized(renderLock) {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            renderer = null
            pfd = null
        }
        runCatching { tempFile?.delete() }
        tempFile = null
        tempUri = null
    }

    LaunchedEffect(request, reloadNonce) {
        isGenerating = true
        errorMessage = null
        statusBanner = null
        pageBitmap = null
        pageCount = 0
        currentPage = 0
        fileSizeBytes = 0L
        scale = 1f
        offsetX = 0f
        offsetY = 0f

        releaseResources()

        val result = try {
            withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    cleanupStalePreviewFiles(dir)
                    val target = File(dir, "preview_${System.nanoTime()}.pdf")
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                    request.generate(context, uri)
                    if (!target.exists() || target.length() <= 0L) {
                        runCatching { target.delete() }
                        error("فایل PDF تولید نشد یا خالی است.")
                    }
                    if (!isActive) {
                        runCatching { target.delete() }
                        return@runCatching null
                    }
                    val descriptor = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
                    val pdfRenderer = PdfRenderer(descriptor)
                    if (pdfRenderer.pageCount <= 0) {
                        runCatching { pdfRenderer.close() }
                        runCatching { descriptor.close() }
                        runCatching { target.delete() }
                        error("فایل PDF صفحه‌ای برای نمایش ندارد.")
                    }
                    if (!isActive) {
                        runCatching { pdfRenderer.close() }
                        runCatching { descriptor.close() }
                        runCatching { target.delete() }
                        return@runCatching null
                    }
                    Triple(target, uri, descriptor to pdfRenderer)
                }
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            withContext(NonCancellable) { releaseResources() }
            throw ce
        }

        val outcome = result.getOrNull()
        when {
            result.isFailure -> {
                val err = result.exceptionOrNull()
                errorMessage = err?.message?.takeIf { it.isNotBlank() } ?: "خطا در آماده‌سازی پیش‌نمایش PDF."
                isGenerating = false
            }
            outcome == null -> {
                isGenerating = false
            }
            else -> {
                val (file, uri, pair) = outcome
                val (descriptor, pdfRenderer) = pair
                synchronized(renderLock) {
                    tempFile = file
                    tempUri = uri
                    pfd = descriptor
                    renderer = pdfRenderer
                }
                fileSizeBytes = file.length()
                pageCount = pdfRenderer.pageCount
                currentPage = 0
                isGenerating = false
            }
        }
    }

    DisposableEffect(request) {
        onDispose {
            releaseResources()
        }
    }

    val saveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destination: Uri? ->
        val sourceFile = tempFile
        if (destination != null && sourceFile != null && sourceFile.exists()) {
            isSaving = true
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(destination)?.use { output ->
                            FileInputStream(sourceFile).use { input ->
                                input.copyTo(output, bufferSize = 16 * 1024)
                            }
                            output.flush()
                        } ?: error("امکان نوشتن در مسیر انتخاب‌شده وجود ندارد.")
                    }
                }
                isSaving = false
                saved.onSuccess {
                    statusBanner = true to request.successMessage
                    onFeedback(request.successMessage)
                }.onFailure { err ->
                    val msg = err.message ?: "ذخیره فایل PDF انجام نشد."
                    statusBanner = false to msg
                    onFeedback(msg)
                }
            }
        }
    }

    val shareCurrentPdf: () -> Unit = {
        val uri = tempUri
        val file = tempFile
        if (uri != null && file != null && file.exists()) {
            runCatching {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TITLE, request.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری فایل PDF"))
            }.onFailure {
                val msg = "برنامه‌ای برای اشتراک‌گذاری PDF پیدا نشد."
                statusBanner = false to msg
                onFeedback(msg)
            }
        }
    }

    val printCurrentPdf: () -> Unit = {
        val file = tempFile
        if (file != null && file.exists()) {
            runCatching {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                printManager.print(
                    safeFileName.removeSuffix(".pdf"),
                    FilePdfPrintAdapter(file, request.title, pageCount),
                    PrintAttributes.Builder().build()
                )
            }.onFailure {
                val msg = "امکان باز کردن سرویس چاپ گوشی وجود ندارد."
                statusBanner = false to msg
                onFeedback(msg)
            }
        }
    }

    val themeStops = MoalemYarColors.currentAppTheme.nocturnalStops
    val density = LocalDensity.current

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(themeStops[0])
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("unified_pdf_preview_dialog")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // نوار بالا: عنوان سند، تعداد صفحات، حجم فایل و دکمه بستن
                    Surface(
                        color = MoalemYarColors.ForestDeep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MoalemYarColors.Emerald)
                                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = request.title.toPersianDigits(),
                                    color = MoalemYarColors.GoldLight,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MoalemYarColors.Forest)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = request.badgeText,
                                            color = MoalemYarColors.GoldLight,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (pageCount > 0) {
                                        Text(
                                            text = "${pageCount.toPersianDigits()} صفحه • ${formatPdfSizePersian(fileSizeBytes)}",
                                            color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                            fontSize = 10.5.sp
                                        )
                                    } else if (isGenerating) {
                                        Text(
                                            text = "در حال تولید پیش‌نمایش...",
                                            color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { if (!isSaving) onDismiss() },
                                enabled = !isSaving,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pdf_preview_close_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بستن پیش‌نمایش",
                                    tint = MoalemYarColors.Ivory.copy(alpha = if (isSaving) 0.38f else 1f)
                                )
                            }
                        }
                    }

                    // نوار پیام نتیجه ذخیره/خطا
                    statusBanner?.let { (ok, msg) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (ok) MoalemYarColors.Emerald.copy(alpha = 0.92f) else Color(0xFF7A1C1D))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg.toPersianDigits(),
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { statusBanner = null },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("باشه", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // بوم مرکزی پیش‌نمایش واقعی صفحات PDF
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(themeStops[1])
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val targetWidthPx = remember(maxWidth, density) {
                            with(density) { (maxWidth - 16.dp).toPx().toInt() }.coerceIn(640, 1480)
                        }

                        LaunchedEffect(renderer, currentPage, targetWidthPx) {
                            renderer ?: return@LaunchedEffect
                            isRenderingPage = true
                            val rendered = withContext(Dispatchers.IO) {
                                runCatching {
                                    synchronized(renderLock) {
                                        val r = renderer ?: return@synchronized null
                                        val idx = currentPage.coerceIn(0, (r.pageCount - 1).coerceAtLeast(0))
                                        r.openPage(idx).use { page ->
                                            val width = targetWidthPx
                                            val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                                            val height = (width * aspect).toInt().coerceIn(320, 2400)
                                            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                            bmp.eraseColor(AndroidColor.WHITE)
                                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            bmp
                                        }
                                    }
                                }.getOrNull()
                            }
                            if (rendered != null) {
                                pageBitmap = rendered
                            }
                            isRenderingPage = false
                        }

                        when {
                            isGenerating -> {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
                                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                        .padding(horizontal = 28.dp, vertical = 26.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MoalemYarColors.Gold,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "در حال آماده‌سازی پیش‌نمایش PDF...",
                                        color = MoalemYarColors.GoldLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "لطفاً چند لحظه صبر کنید",
                                        color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            errorMessage != null -> {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 360.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MoalemYarColors.ForestDeep)
                                        .border(1.dp, Color(0xFFFFB4AB).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB4AB),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "ساخت پیش‌نمایش انجام نشد",
                                        color = MoalemYarColors.GoldLight,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { reloadNonce++ },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MoalemYarColors.Gold,
                                                contentColor = MoalemYarColors.ForestDeep
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تلاش مجدد", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = onDismiss,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("بستن", color = MoalemYarColors.Ivory)
                                        }
                                    }
                                }
                            }

                            pageBitmap != null -> {
                                val bmp = pageBitmap!!
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .pointerInput(currentPage) {
                                            detectTapGestures(
                                                onDoubleTap = {
                                                    if (scale > 1.15f) {
                                                        scale = 1f; offsetX = 0f; offsetY = 0f
                                                    } else {
                                                        scale = 2.2f
                                                    }
                                                }
                                            )
                                        }
                                        .pointerInput(currentPage) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                                                if (nextScale <= 1.02f) {
                                                    scale = 1f
                                                    offsetX = 0f
                                                    offsetY = 0f
                                                } else {
                                                    val maxShiftX = (size.width * (nextScale - 1f)) / 2f
                                                    val maxShiftY = (size.height * (nextScale - 1f)) / 2f
                                                    scale = nextScale
                                                    offsetX = (offsetX + pan.x).coerceIn(-maxShiftX, maxShiftX)
                                                    offsetY = (offsetY + pan.y).coerceIn(-maxShiftY, maxShiftY)
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "صفحه ${(currentPage + 1).toPersianDigits()} از ${pageCount.toPersianDigits()}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = scale
                                                scaleY = scale
                                                translationX = offsetX
                                                translationY = offsetY
                                            }
                                            .shadow(12.dp, RoundedCornerShape(6.dp))
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White)
                                            .border(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                    )
                                    if (isRenderingPage) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.72f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = MoalemYarColors.Gold,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    if (scale > 1.05f) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 6.dp)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
                                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                                                .clickable { scale = 1f; offsetX = 0f; offsetY = 0f }
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "${(scale * 100).toInt().toPersianDigits()}٪ • بازنشانی",
                                                color = MoalemYarColors.GoldLight,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                CircularProgressIndicator(color = MoalemYarColors.Gold, modifier = Modifier.size(34.dp))
                            }
                        }
                    }

                    // نوار جابه‌جایی بین صفحات (در صورت چندصفحه‌ای بودن)
                    if (!isGenerating && errorMessage == null && pageCount > 1) {
                        Surface(
                            color = MoalemYarColors.ForestDeep.copy(alpha = 0.96f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (currentPage > 0) {
                                            currentPage--
                                            scale = 1f; offsetX = 0f; offsetY = 0f
                                        }
                                    },
                                    enabled = currentPage > 0,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "صفحه قبل",
                                        tint = if (currentPage > 0) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.28f)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (idx in 0 until pageCount) {
                                        val selected = idx == currentPage
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .widthIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    currentPage = idx
                                                    scale = 1f; offsetX = 0f; offsetY = 0f
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                                    .border(
                                                        0.8.dp,
                                                        if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.3f),
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (idx + 1).toPersianDigits(),
                                                    color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (currentPage < pageCount - 1) {
                                            currentPage++
                                            scale = 1f; offsetX = 0f; offsetY = 0f
                                        }
                                    },
                                    enabled = currentPage < pageCount - 1,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "صفحه بعد",
                                        tint = if (currentPage < pageCount - 1) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.28f)
                                    )
                                }
                            }
                        }
                    }

                    // نوار اکشن پایین: ذخیره در گوشی، اشتراک‌گذاری، چاپ
                    val actionsEnabled = !isGenerating && errorMessage == null && tempFile != null && !isSaving
                    Surface(
                        color = MoalemYarColors.ForestDeep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.42f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { saveDocLauncher.launch(safeFileName) },
                                    enabled = actionsEnabled,
                                    shape = RoundedCornerShape(13.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MoalemYarColors.Gold,
                                        contentColor = MoalemYarColors.ForestDeep
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1.45f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_preview_save_btn")
                                ) {
                                    if (isSaving) {
                                        CircularProgressIndicator(
                                            color = MoalemYarColors.ForestDeep,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (isSaving) "در حال ذخیره..." else "ذخیره در گوشی",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                OutlinedButton(
                                    onClick = shareCurrentPdf,
                                    enabled = actionsEnabled,
                                    shape = RoundedCornerShape(13.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.9.dp,
                                        MoalemYarColors.Gold.copy(alpha = if (actionsEnabled) 0.55f else 0.22f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_preview_share_btn")
                                ) {
                                    val shareTint = MoalemYarColors.GoldLight.copy(alpha = if (actionsEnabled) 1f else 0.38f)
                                    Icon(Icons.Default.Share, contentDescription = null, tint = shareTint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "اشتراک",
                                        color = shareTint,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }

                                OutlinedButton(
                                    onClick = printCurrentPdf,
                                    enabled = actionsEnabled,
                                    shape = RoundedCornerShape(13.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.9.dp,
                                        MoalemYarColors.Ivory.copy(alpha = if (actionsEnabled) 0.4f else 0.16f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_preview_print_btn")
                                ) {
                                    val printTint = MoalemYarColors.Ivory.copy(alpha = if (actionsEnabled) 1f else 0.38f)
                                    Icon(Icons.Default.Print, contentDescription = null, tint = printTint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "چاپ",
                                        color = printTint,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (pageCount > 0) {
                                Text(
                                    text = "فایل: $safeFileName • دوبار ضربه یا دو انگشت برای زوم",
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.62f),
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
