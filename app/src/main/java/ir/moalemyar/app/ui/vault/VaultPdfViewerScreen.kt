package ir.moalemyar.app.ui.vault

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.vault.core.VaultCryptoManager
import ir.moalemyar.app.vault.core.VaultDocument
import ir.moalemyar.app.vault.core.VaultPdfPrintAdapter
import ir.moalemyar.app.vault.core.VaultRepository
import ir.moalemyar.app.vault.core.VaultSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

private enum class ViewerFitMode { FIT_PAGE, FIT_WIDTH }

@Composable
internal fun VaultPdfViewerScreen(
    documentId: Long,
    repository: VaultRepository,
    onBack: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var doc by remember(documentId) { mutableStateOf<VaultDocument?>(null) }
    var tempFile by remember(documentId) { mutableStateOf<File?>(null) }
    var pfd by remember(documentId) { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember(documentId) { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember(documentId) { mutableIntStateOf(0) }
    var currentPage by remember(documentId) { mutableIntStateOf(0) }
    var rotationDegrees by remember(documentId) { mutableIntStateOf(0) }
    var fitMode by remember { mutableStateOf(ViewerFitMode.FIT_PAGE) }

    var scale by remember(currentPage, fitMode) { mutableFloatStateOf(1f) }
    var offsetX by remember(currentPage, fitMode) { mutableFloatStateOf(0f) }
    var offsetY by remember(currentPage, fitMode) { mutableFloatStateOf(0f) }

    var isLoading by remember(documentId) { mutableStateOf(true) }
    var errorMsg by remember(documentId) { mutableStateOf<String?>(null) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRenderingPage by remember { mutableStateOf(false) }

    var showJumpDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var viewerBanner by remember { mutableStateOf<String?>(null) }

    val renderMutex = remember(documentId) { Mutex() }
    val isClosing = remember(documentId) { AtomicBoolean(false) }
    val bitmapCache = remember(documentId) {
        val maxCacheBytes = minOf(
            20 * 1024 * 1024,
            (Runtime.getRuntime().maxMemory() / 8L).toInt().coerceAtLeast(4 * 1024 * 1024)
        )
        object : LruCache<String, Bitmap>(maxCacheBytes) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
        }
    }

    BackHandler { onBack() }

    // بازگشایی امن فایل رمزنگاری‌شده در فایل موقت ایزوله و ایجاد PdfRenderer
    LaunchedEffect(documentId) {
        isLoading = true
        errorMsg = null
        try {
            val (loadedDoc, decrypted) = withContext(Dispatchers.IO) {
                repository.prepareDecryptedViewFile(documentId)
            }
            val descriptor = ParcelFileDescriptor.open(decrypted, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(descriptor)
            if (pdfRenderer.pageCount <= 0) {
                pdfRenderer.close()
                descriptor.close()
                VaultCryptoManager.secureDelete(decrypted)
                throw IllegalStateException("این سند PDF صفحه‌ای برای نمایش ندارد.")
            }
            doc = loadedDoc
            tempFile = decrypted
            pfd = descriptor
            renderer = pdfRenderer
            pageCount = pdfRenderer.pageCount
            rotationDegrees = loadedDoc.defaultRotationDegrees
        } catch (t: Throwable) {
            errorMsg = t.message ?: "باز کردن فایل PDF ناموفق بود."
        } finally {
            isLoading = false
        }
    }

    // آزادسازی کامل منابع PdfRenderer و پاک‌سازی امن فایل موقت رمزگشایی‌شده بدون تداخل با رندر در حال اجرا
    DisposableEffect(documentId) {
        onDispose {
            isClosing.set(true)
            val rendererToClose = renderer
            val pfdToClose = pfd
            val fileToDelete = tempFile
            renderer = null
            pfd = null
            tempFile = null
            currentBitmap = null
            bitmapCache.evictAll()
            CoroutineScope(Dispatchers.IO).launch {
                renderMutex.withLock {
                    runCatching { rendererToClose?.close() }
                    runCatching { pfdToClose?.close() }
                    VaultCryptoManager.secureDelete(fileToDelete)
                }
            }
        }
    }

    // سطل بزرگ‌نمایی برای رندر دوباره و حفظ وضوح متن هنگام زوم
    val renderZoomBucket = when {
        scale >= 2.6f -> 3
        scale >= 1.55f -> 2
        else -> 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarColors.currentAppTheme.nocturnalStops[0])
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // نوار بالا: عنوان سند، چرخش، اشتراک‌گذاری، چاپ، اطلاعات
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoalemYarColors.ForestDeep)
                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت", tint = MoalemYarColors.GoldLight)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                Text(
                    text = doc?.title ?: "نمایشگر اسناد",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (pageCount > 0) {
                    Text(
                        text = "صفحه ${(currentPage + 1).toPersianDigits()} از ${pageCount.toPersianDigits()} • ${(scale * 100).roundToInt().toPersianDigits()}٪",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 10.sp
                    )
                }
            }
            IconButton(
                onClick = {
                    val activeDoc = doc ?: return@IconButton
                    scope.launch {
                        runCatching {
                            val (shareUri, fileTitle) = withContext(Dispatchers.IO) {
                                repository.prepareSecureShareUri(activeDoc.id)
                            }
                            VaultSessionManager.markExternalShareLaunched()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                putExtra(Intent.EXTRA_TITLE, fileTitle)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری سند PDF"))
                        }.onFailure {
                            viewerBanner = it.message ?: "اشتراک‌گذاری سند انجام نشد."
                        }
                    }
                },
                enabled = doc != null && !isLoading,
                modifier = Modifier.size(48.dp).testTag("vault_viewer_share_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری PDF", tint = MoalemYarColors.GoldLight)
            }
            IconButton(
                onClick = {
                    val activeDoc = doc ?: return@IconButton
                    scope.launch {
                        runCatching {
                            val (loadedDoc, printTempPdf) = withContext(Dispatchers.IO) {
                                repository.prepareDecryptedViewFile(activeDoc.id)
                            }
                            VaultSessionManager.markSystemPickerLaunched()
                            VaultPdfPrintAdapter.printDocument(
                                context = context,
                                decryptedPdfFile = printTempPdf,
                                documentTitle = loadedDoc.title.ifBlank { "سند گاوصندوق" },
                                onFinished = {
                                    VaultSessionManager.clearSystemPickerFlag()
                                    VaultCryptoManager.secureDelete(printTempPdf)
                                },
                                onError = { err ->
                                    VaultSessionManager.clearSystemPickerFlag()
                                    viewerBanner = err
                                }
                            )
                        }.onFailure {
                            viewerBanner = it.message ?: "آماده‌سازی سند برای چاپ ناموفق بود."
                        }
                    }
                },
                enabled = doc != null && !isLoading,
                modifier = Modifier.size(48.dp).testTag("vault_viewer_print_btn")
            ) {
                Icon(Icons.Default.Print, contentDescription = "چاپ مستقیم PDF", tint = MoalemYarColors.GoldLight)
            }
            IconButton(
                onClick = { showDetailsDialog = true },
                enabled = doc != null,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Info, contentDescription = "جزئیات سند", tint = MoalemYarColors.Ivory)
            }
        }

        viewerBanner?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF4A2B12))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(msg, color = Color(0xFFFFD180), fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { viewerBanner = null }) {
                    Text("بستن", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                }
            }
        }

        // بوم اصلی نمایش PDF
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MoalemYarColors.currentAppTheme.nocturnalStops[1])
                .pointerInput(currentPage, fitMode) {
                    detectTapGestures(
                        onDoubleTap = {
                            VaultSessionManager.recordUserActivity()
                            if (scale > 1.2f) {
                                scale = 1f; offsetX = 0f; offsetY = 0f
                            } else {
                                scale = 2.4f
                            }
                        }
                    )
                }
                .pointerInput(currentPage, fitMode) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        VaultSessionManager.recordUserActivity()
                        val newScale = (scale * zoom).coerceIn(0.8f, 4.5f)
                        scale = newScale
                        if (newScale > 1.01f) {
                            val maxPanX = size.width * (newScale - 1f) * 0.65f
                            val maxPanY = size.height * (newScale - 1f) * 0.65f
                            offsetX = (offsetX + pan.x).coerceIn(-maxPanX, maxPanX)
                            offsetY = (offsetY + pan.y).coerceIn(-maxPanY, maxPanY)
                        } else {
                            offsetX = 0f; offsetY = 0f
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val availWidthPx = with(density) { maxWidth.toPx().roundToInt() }.coerceAtLeast(360)

            LaunchedEffect(renderer, currentPage, renderZoomBucket, availWidthPx) {
                val activeRenderer = renderer ?: return@LaunchedEffect
                val cacheKey = "${currentPage}_${renderZoomBucket}_$availWidthPx"
                bitmapCache.get(cacheKey)?.let { cached ->
                    currentBitmap = cached
                    return@LaunchedEffect
                }
                isRenderingPage = true
                try {
                    val rendered = withContext(Dispatchers.IO) {
                        renderMutex.withLock {
                            if (isClosing.get()) return@withLock null
                            val page = activeRenderer.openPage(currentPage)
                            try {
                                val targetScale = when (renderZoomBucket) {
                                    3 -> 2.8f
                                    2 -> 1.9f
                                    else -> 1.25f
                                }
                                val rawW = (availWidthPx * targetScale).roundToInt().coerceAtLeast(360)
                                val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                                var outW = rawW
                                var outH = (outW * ratio).roundToInt().coerceAtLeast(360)
                                val maxEdge = 2400
                                if (outW > maxEdge || outH > maxEdge) {
                                    val clamp = minOf(maxEdge.toFloat() / outW, maxEdge.toFloat() / outH)
                                    outW = (outW * clamp).roundToInt().coerceAtLeast(1)
                                    outH = (outH * clamp).roundToInt().coerceAtLeast(1)
                                }
                                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            } finally {
                                page.close()
                            }
                        }
                    }
                    if (rendered != null && !isClosing.get()) {
                        bitmapCache.put(cacheKey, rendered)
                        currentBitmap = rendered
                    }
                } catch (t: Throwable) {
                    if (!isClosing.get()) {
                        errorMsg = "رندر این صفحه انجام نشد: ${t.message ?: "خطای ناشناخته"}"
                    }
                } finally {
                    isRenderingPage = false
                }
            }

            when {
                isLoading -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = MoalemYarColors.GoldLight)
                    Text("در حال رمزگشایی امن سند...", color = MoalemYarColors.Ivory, fontSize = 12.5.sp)
                }

                errorMsg != null -> Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(44.dp))
                    Text(errorMsg.orEmpty(), color = Color(0xFFFFCDD2), fontSize = 13.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                    ) { Text("بازگشت به گاوصندوق", fontWeight = FontWeight.Bold) }
                }

                currentBitmap != null -> {
                    val bmp = currentBitmap!!
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "صفحه ${(currentPage + 1).toPersianDigits()} سند",
                        contentScale = if (fitMode == ViewerFitMode.FIT_WIDTH) ContentScale.FillWidth else ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                                rotationZ = rotationDegrees.toFloat()
                            }
                    )
                    if (isRenderingPage) {
                        CircularProgressIndicator(
                            color = MoalemYarColors.Gold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(20.dp)
                        )
                    }
                }
            }
        }

        // نوار کنترل پایین: چرخش، بزرگ‌نمایی، تطبیق عرض/صفحه، جابه‌جایی بین صفحات
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoalemYarColors.ForestDeep)
                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        VaultSessionManager.recordUserActivity()
                        val next = (rotationDegrees + 270) % 360
                        rotationDegrees = next
                        doc?.let { d ->
                            scope.launch(Dispatchers.IO) { repository.updateDocumentRotation(d.id, next) }
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag("vault_viewer_rotate_ccw")
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "چرخش پادساعتگرد", tint = MoalemYarColors.Ivory)
                }
                IconButton(
                    onClick = {
                        VaultSessionManager.recordUserActivity()
                        val next = (rotationDegrees + 90) % 360
                        rotationDegrees = next
                        doc?.let { d ->
                            scope.launch(Dispatchers.IO) { repository.updateDocumentRotation(d.id, next) }
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag("vault_viewer_rotate_cw")
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "چرخش ساعتگرد", tint = MoalemYarColors.Ivory)
                }
                IconButton(
                    onClick = {
                        VaultSessionManager.recordUserActivity()
                        scale = (scale - 0.35f).coerceAtLeast(0.8f)
                        if (scale <= 1.01f) { offsetX = 0f; offsetY = 0f }
                    },
                    modifier = Modifier.size(48.dp).testTag("vault_viewer_zoom_out")
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "کوچک‌نمایی", tint = MoalemYarColors.GoldLight)
                }
                IconButton(
                    onClick = {
                        VaultSessionManager.recordUserActivity()
                        scale = (scale + 0.45f).coerceAtMost(4.5f)
                    },
                    modifier = Modifier.size(48.dp).testTag("vault_viewer_zoom_in")
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "بزرگ‌نمایی", tint = MoalemYarColors.GoldLight)
                }
                IconButton(
                    onClick = {
                        VaultSessionManager.recordUserActivity()
                        fitMode = if (fitMode == ViewerFitMode.FIT_PAGE) ViewerFitMode.FIT_WIDTH else ViewerFitMode.FIT_PAGE
                        scale = 1f; offsetX = 0f; offsetY = 0f
                        onFeedback(if (fitMode == ViewerFitMode.FIT_WIDTH) "حالت تطبیق با عرض صفحه" else "حالت نمایش کل صفحه")
                    },
                    modifier = Modifier.size(48.dp).testTag("vault_viewer_fit_toggle")
                ) {
                    Icon(
                        Icons.Default.FitScreen,
                        contentDescription = "تطبیق با عرض یا کل صفحه",
                        tint = if (fitMode == ViewerFitMode.FIT_WIDTH) MoalemYarColors.Gold else MoalemYarColors.Ivory
                    )
                }
            }

            if (pageCount > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            VaultSessionManager.recordUserActivity()
                            if (currentPage > 0) currentPage--
                        },
                        enabled = currentPage > 0,
                        modifier = Modifier.size(48.dp).testTag("vault_viewer_prev_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "صفحه قبل",
                            tint = if (currentPage > 0) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.3f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Emerald.copy(alpha = 0.55f))
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { showJumpDialog = true }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "صفحه ${(currentPage + 1).toPersianDigits()} از ${pageCount.toPersianDigits()} (رفتن به صفحه)",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = {
                            VaultSessionManager.recordUserActivity()
                            if (currentPage < pageCount - 1) currentPage++
                        },
                        enabled = currentPage < pageCount - 1,
                        modifier = Modifier.size(48.dp).testTag("vault_viewer_next_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "صفحه بعد",
                            tint = if (currentPage < pageCount - 1) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.3f)
                        )
                    }
                }
            }
        }
    }

    if (showJumpDialog && pageCount > 1) {
        var pageInput by remember { mutableStateOf((currentPage + 1).toString()) }
        var sliderVal by remember { mutableFloatStateOf((currentPage + 1).toFloat()) }

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("رفتن به صفحه", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw ->
                            val clean = raw.toAsciiDigits().filter(Char::isDigit).take(5)
                            pageInput = clean
                            clean.toIntOrNull()?.coerceIn(1, pageCount)?.let { sliderVal = it.toFloat() }
                        },
                        label = { Text("شماره صفحه (۱ تا ${pageCount.toPersianDigits()})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = sliderVal,
                        onValueChange = {
                            sliderVal = it
                            pageInput = it.roundToInt().toString()
                        },
                        valueRange = 1f..pageCount.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = MoalemYarColors.GoldLight,
                            activeTrackColor = MoalemYarColors.Gold
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = (pageInput.toIntOrNull() ?: (currentPage + 1)).coerceIn(1, pageCount) - 1
                        currentPage = target
                        showJumpDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("برو", fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (showDetailsDialog) {
        doc?.let { d ->
            VaultDocumentDetailsDialog(document = d, onDismiss = { showDetailsDialog = false })
        }
    }
}
