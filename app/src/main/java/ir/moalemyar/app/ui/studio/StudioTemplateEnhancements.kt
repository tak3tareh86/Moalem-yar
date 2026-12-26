package ir.moalemyar.app.ui.studio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.PosterElementKind
import ir.moalemyar.app.data.local.StudioContentCategory
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioJsonCodec
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioTemplateRecord
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudioPdfExporter
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پیش‌نمایش مینیاتوری زنده A4 روی کارت قالب بر اساس محتوای واقعی قالب.
 */
@Composable
internal fun StudioTemplateMiniPreview(
    template: StudioTemplateRecord,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val payload = remember(template.id, template.payloadJson, template.editorKind) {
        runCatching { StudioJsonCodec.decodePayload(template.payloadJson, template.editorKind) }.getOrNull()
    }
    val theme = template.pageSettings.visualTheme
    val themePrimary = remember(theme) {
        runCatching { Color(android.graphics.Color.parseColor(theme.primaryHex)) }.getOrDefault(accent)
    }
    val themeAccent = remember(theme) {
        runCatching { Color(android.graphics.Color.parseColor(theme.accentHex)) }.getOrDefault(accent)
    }
    val themeHeaderBg = remember(theme) {
        runCatching { Color(android.graphics.Color.parseColor(theme.headerBgHex)) }.getOrDefault(Color(0xFFF3F6F4))
    }
    val themeCardBg = remember(theme) {
        runCatching { Color(android.graphics.Color.parseColor(theme.cardBgHex)) }.getOrDefault(Color.White)
    }
    val themeBorder = remember(theme) {
        runCatching { Color(android.graphics.Color.parseColor(theme.borderHex)) }.getOrDefault(accent.copy(alpha = 0.45f))
    }

    Box(
        modifier = modifier
            .width(76.dp)
            .height(104.dp)
            .shadow(2.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(themeCardBg)
            .border(1.dp, themeBorder, RoundedCornerShape(8.dp))
    ) {
        if (theme.pattern != "none") {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                val pColor = themeBorder.copy(alpha = 0.28f)
                when (theme.pattern) {
                    "dots" -> {
                        var y = 8f
                        while (y < size.height) {
                            var x = 8f
                            while (x < size.width) {
                                drawCircle(pColor, radius = 1.1f, center = androidx.compose.ui.geometry.Offset(x, y))
                                x += 12f
                            }
                            y += 12f
                        }
                    }
                    "grid" -> {
                        var x = 10f
                        while (x < size.width) {
                            drawLine(pColor, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 0.7f)
                            x += 12f
                        }
                        var y = 10f
                        while (y < size.height) {
                            drawLine(pColor, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 0.7f)
                            y += 12f
                        }
                    }
                    "lined" -> {
                        var y = 14f
                        while (y < size.height) {
                            drawLine(pColor, androidx.compose.ui.geometry.Offset(4f, y), androidx.compose.ui.geometry.Offset(size.width - 4f, y), 0.7f)
                            y += 11f
                        }
                    }
                    "stars" -> {
                        val sColor = themeAccent.copy(alpha = 0.35f)
                        listOf(
                            androidx.compose.ui.geometry.Offset(10f, 12f),
                            androidx.compose.ui.geometry.Offset(size.width - 10f, 14f),
                            androidx.compose.ui.geometry.Offset(12f, size.height - 12f),
                            androidx.compose.ui.geometry.Offset(size.width - 12f, size.height - 14f)
                        ).forEach { pt ->
                            drawCircle(sColor, radius = 2.2f, center = pt)
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // نوار تم بصری بالای کاغذ مینیاتوری
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(themeAccent)
            )
            // سربرگ مینیاتوری کاغذ
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(themeHeaderBg)
                    .border(0.4.dp, themeBorder, RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = template.metadata.title.ifBlank { template.title },
                    color = themePrimary,
                    fontSize = 5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }

            when (payload) {
                is StudioPayload.FlashcardPayload -> {
                    val cards = payload.flashcardSet.cards.take(4)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (rowIdx in 0..1) {
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                for (colIdx in 0..1) {
                                    val card = cards.getOrNull(rowIdx * 2 + colIdx)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(themeHeaderBg.copy(alpha = 0.7f))
                                            .border(0.6.dp, themePrimary.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = card?.frontText ?: "کارت",
                                            color = themePrimary,
                                            fontSize = 5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 6.sp,
                                            modifier = Modifier.padding(2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is StudioPayload.PosterPayload -> {
                    val posterBg = runCatching { Color(android.graphics.Color.parseColor(payload.poster.backgroundColorHex)) }
                        .getOrDefault(themeCardBg)
                    val titleEl = payload.poster.elements.firstOrNull { it.kind == PosterElementKind.TITLE }
                    val bannerBg = titleEl?.let { runCatching { Color(android.graphics.Color.parseColor(it.bgColorHex)) }.getOrNull() } ?: themePrimary
                    val bannerFg = titleEl?.let { runCatching { Color(android.graphics.Color.parseColor(it.textColorHex)) }.getOrNull() } ?: Color.White
                    val titleText = titleEl?.text ?: template.title
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(posterBg)
                            .border(1.2.dp, themeAccent, RoundedCornerShape(4.dp))
                            .padding(3.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(bannerBg)
                                    .padding(vertical = 3.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = titleText,
                                    color = bannerFg,
                                    fontSize = 4.8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                repeat(4) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(modifier = Modifier.size(3.dp).clip(RoundedCornerShape(2.dp)).background(themeAccent))
                                        Box(modifier = Modifier.weight(1f).height(2.dp).background(themePrimary.copy(alpha = 0.45f)))
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(themeAccent.copy(alpha = 0.35f))
                            )
                        }
                    }
                }

                is StudioPayload.TablePayload -> {
                    val cols = payload.table.cols.coerceIn(2, 5)
                    val rows = payload.table.rows.coerceIn(3, 6)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(0.6.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                    ) {
                        for (r in 0 until rows) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(if (r == 0) accent.copy(alpha = 0.22f) else if (r % 2 == 0) Color(0xFFF4F8F6) else Color.White)
                            ) {
                                for (c in 0 until cols) {
                                    val cellText = payload.table.cells.firstOrNull { it.row == r && it.col == c }?.text.orEmpty()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .border(0.3.dp, accent.copy(alpha = 0.3f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cellText.isNotBlank() && (r == 0 || c == 0)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.7f)
                                                    .height(2.dp)
                                                    .background(accent.copy(alpha = 0.55f))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is StudioPayload.ReadingPayload -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFF2F7F5))
                            .padding(3.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = payload.reading.passageTitle.ifBlank { "متن خوانداری" },
                                color = accent,
                                fontSize = 5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            repeat(4) { i ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (i == 3) 0.65f else 1f)
                                        .height(2.dp)
                                        .background(Color(0xFF37474F).copy(alpha = 0.35f))
                                )
                            }
                        }
                    }
                    repeat(3) {
                        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(accent.copy(alpha = 0.28f)))
                        Box(modifier = Modifier.fillMaxWidth(0.8f).height(1.5.dp).background(Color(0xFFB0BEC5)))
                    }
                }

                is StudioPayload.DictationPayload -> {
                    val words = payload.dictation.wordList.take(4)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (words.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                words.take(2).forEach { w ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(accent.copy(alpha = 0.12f))
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(w, fontSize = 4.5.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        repeat(5) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .border(0.4.dp, Color(0xFFCFD8DC), RoundedCornerShape(2.dp))
                                    .padding(horizontal = 2.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(modifier = Modifier.fillMaxWidth(0.55f).height(1.5.dp).background(Color(0xFF78909C).copy(alpha = 0.5f)))
                            }
                        }
                    }
                }

                is StudioPayload.ActivityPayload -> {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent.copy(alpha = 0.1f))
                        )
                        val stepCount = payload.activity.steps.size.coerceIn(2, 5)
                        repeat(stepCount) { idx ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text((idx + 1).toPersianDigits(), fontSize = 5.sp, color = accent, fontWeight = FontWeight.Bold)
                                Box(modifier = Modifier.weight(1f).height(2.dp).background(Color(0xFF546E7A).copy(alpha = 0.4f)))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MoalemYarColors.Gold.copy(alpha = 0.22f))
                        )
                    }
                }

                else -> {
                    val blockCount = (payload as? StudioPayload.WorksheetPayload)?.blocks?.size?.coerceIn(2, 5) ?: 4
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(blockCount) { idx ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${(idx + 1).toPersianDigits()}.", fontSize = 5.sp, color = accent, fontWeight = FontWeight.Bold)
                                    Box(modifier = Modifier.weight(1f).height(2.dp).background(Color(0xFF37474F).copy(alpha = 0.55f)))
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(6.dp)
                                        .border(0.4.dp, Color(0xFFCFD8DC), RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * پیش‌نمایش واقعی PDF قالب (نسخه دانش‌آموز و معلم) پیش از ساخت پروژه از روی آن.
 */
@Composable
internal fun StudioTemplatePreviewDialog(
    template: StudioTemplateRecord,
    onDismiss: () -> Unit,
    onUseTemplate: () -> Unit
) {
    val context = LocalContext.current
    var exportVersion by remember { mutableStateOf(StudioExportVersion.STUDENT) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewPage by remember { mutableIntStateOf(0) }
    var previewPageCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val virtualProject = remember(template) {
        StudioProjectRecord(
            id = 0L,
            title = template.title,
            category = template.category,
            editorKind = template.editorKind,
            metadata = template.metadata,
            pageSettings = template.pageSettings,
            payload = runCatching {
                StudioJsonCodec.decodePayload(template.payloadJson, template.editorKind)
            }.getOrElse { StudioJsonCodec.defaultPayloadFor(template.editorKind) },
            attachmentAssetIds = template.attachmentAssetIds
        )
    }

    var isRenderingPage by remember { mutableStateOf(false) }

    // پاس ۱: تولید فایل PDF فقط هنگام تغییر قالب یا نسخه دانش‌آموز/معلم
    LaunchedEffect(virtualProject, exportVersion) {
        isLoading = true
        errorMessage = null
        previewPage = 0
        val res = withContext(Dispatchers.IO) {
            runCatching {
                StudioPdfExporter.createPreviewFile(context, virtualProject, exportVersion)
            }
        }
        isLoading = false
        res.onSuccess { f ->
            previewFile?.delete()
            previewFile = f
        }.onFailure {
            errorMessage = it.message ?: "خطا در آماده‌سازی پیش‌نمایش قالب."
        }
    }

    // پاس ۲: رندر فوری فقط صفحه فعال هنگام ورق‌زدن
    LaunchedEffect(previewFile, previewPage) {
        val f = previewFile ?: return@LaunchedEffect
        isRenderingPage = true
        val res = withContext(Dispatchers.IO) {
            runCatching {
                StudioPdfExporter.renderPreviewPage(f, previewPage.coerceAtLeast(0), targetWidth = 1080)
            }
        }
        isRenderingPage = false
        res.onSuccess { (bmp, count) ->
            previewBitmap = bmp
            previewPageCount = count
            val safeMax = (count - 1).coerceAtLeast(0)
            if (previewPage > safeMax) previewPage = safeMax
        }.onFailure {
            errorMessage = it.message ?: "خطا در نمایش این صفحه."
        }
    }

    DisposableEffect(Unit) {
        onDispose { previewFile?.delete() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("پیش‌نمایش قالب", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    Text(
                        "${template.title} • ${template.pageSettings.visualTheme.persianLabel}",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن", tint = MoalemYarColors.Ivory)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { exportVersion = StudioExportVersion.STUDENT; previewPage = 0 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (exportVersion == StudioExportVersion.STUDENT) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            contentColor = if (exportVersion == StudioExportVersion.STUDENT) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("نسخه دانش‌آموز", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = { exportVersion = StudioExportVersion.TEACHER; previewPage = 0 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (exportVersion == StudioExportVersion.TEACHER) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            contentColor = if (exportVersion == StudioExportVersion.TEACHER) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("نسخه معلم", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> CircularProgressIndicator(color = MoalemYarColors.Emerald)
                        errorMessage != null -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFF9E2A2B))
                            Text(errorMessage.orEmpty(), color = Color(0xFF9E2A2B), fontSize = 11.5.sp, textAlign = TextAlign.Center)
                        }
                        previewBitmap != null -> {
                            StudioZoomablePdfImage(
                                bitmap = previewBitmap!!,
                                pageResetKey = "${exportVersion.name}_$previewPage",
                                contentDescription = "پیش‌نمایش صفحه PDF قالب",
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isRenderingPage) {
                                CircularProgressIndicator(color = MoalemYarColors.Emerald, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }

                if (previewPageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (previewPage > 0) previewPage-- },
                            enabled = previewPage > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "صفحه قبل", tint = if (previewPage > 0) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.35f))
                        }
                        Text(
                            "صفحه ${(previewPage + 1).toPersianDigits()} از ${previewPageCount.toPersianDigits()}",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { if (previewPage < previewPageCount - 1) previewPage++ },
                            enabled = previewPage < previewPageCount - 1
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "صفحه بعد", tint = if (previewPage < previewPageCount - 1) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    enabled = !isLoading && previewFile != null,
                    onClick = {
                        previewFile?.let { f ->
                            StudioPdfExporter.printProjectPdf(context, f, template.title, template.pageSettings)
                        }
                    },
                    border = BorderStroke(1.dp, MoalemYarColors.GoldLight),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("چاپ", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onUseTemplate,
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("استفاده", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun StudioEditTemplateMetadataDialog(
    template: StudioTemplateRecord,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, gradeHint: String, subjectHint: String) -> Unit
) {
    var title by remember(template.id) { mutableStateOf(template.title) }
    var description by remember(template.id) { mutableStateOf(template.description) }
    var gradeHint by remember(template.id) { mutableStateOf(template.gradeHint) }
    var subjectHint by remember(template.id) { mutableStateOf(template.subjectHint) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ویرایش مشخصات قالب", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100); error = null },
                    label = { Text("عنوان قالب *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gradeHint,
                        onValueChange = { gradeHint = it.take(30) },
                        label = { Text("پایه") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = subjectHint,
                        onValueChange = { subjectHint = it.take(40) },
                        label = { Text("درس") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(260) },
                    label = { Text("توضیحات قالب") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isBlank()) {
                        error = "عنوان قالب نمی‌تواند خالی باشد."
                        return@Button
                    }
                    onSave(clean, description.trim(), gradeHint.trim(), subjectHint.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

/**
 * شیت فیلتر پایه و درس در صفحه قالب‌ها (بدون اسکرول افقی).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudioGradeSubjectFilterSheet(
    availableGrades: List<String>,
    availableSubjects: List<String>,
    selectedGrade: String?,
    selectedSubject: String?,
    onSelectGrade: (String?) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        contentColor = MoalemYarColors.Ivory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.School, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                    Text("فیلتر پایه و درس", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                if (selectedGrade != null || selectedSubject != null) {
                    TextButton(onClick = { onSelectGrade(null); onSelectSubject(null) }) {
                        Text("پاک کردن", color = MoalemYarColors.GoldLight, fontSize = 12.sp)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (availableGrades.isNotEmpty()) {
                    item {
                        Text("پایه تحصیلی:", color = MoalemYarColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    item {
                        val rows = (listOf<String?>(null) + availableGrades).chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    pair.forEach { g ->
                                        val isActive = selectedGrade == g
                                        val label = g?.let {
                                            if (it in setOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم")) "پایه $it" else it
                                        } ?: "همه پایه‌ها"
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isActive) MoalemYarColors.Gold else MoalemYarColors.Forest,
                                            border = BorderStroke(0.9.dp, if (isActive) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { onSelectGrade(g) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (isActive) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                Text(
                                                    label,
                                                    color = if (isActive) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (availableSubjects.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("درس / موضوع:", color = MoalemYarColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    item {
                        val rows = (listOf<String?>(null) + availableSubjects).chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    pair.forEach { s ->
                                        val isActive = selectedSubject == s
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isActive) MoalemYarColors.Gold else MoalemYarColors.Forest,
                                            border = BorderStroke(0.9.dp, if (isActive) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { onSelectSubject(s) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (isActive) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                Text(
                                                    s ?: "همه درس‌ها",
                                                    color = if (isActive) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("اعمال فیلتر", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/**
 * دیالوگ ساخت مستقیم قالب شخصی جدید داخل تب قالب‌ها (خالی یا از روی یک پروژه موجود).
 */
@Composable
internal fun StudioCreateCustomTemplateDialog(
    projects: List<StudioProjectRecord>,
    onDismiss: () -> Unit,
    onCreateFromScratch: (title: String, description: String, category: StudioContentCategory, gradeHint: String, subjectHint: String) -> Unit,
    onCreateFromProject: (project: StudioProjectRecord, title: String, description: String) -> Unit
) {
    var mode by remember { mutableIntStateOf(if (projects.isNotEmpty()) 0 else 0) } // 0=جدید خالی, 1=از پروژه موجود
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(StudioContentCategory.WORKSHEET) }
    var gradeHint by remember { mutableStateOf("") }
    var subjectHint by remember { mutableStateOf("") }
    var selectedProject by remember { mutableStateOf(projects.firstOrNull()) }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var projMenuExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Style, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(22.dp))
                Text("ساخت قالب شخصی جدید", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (projects.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0 to "قالب جدید", 1 to "از پروژه‌های من").forEach { (idx, lbl) ->
                            val active = mode == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) MoalemYarColors.Gold else MoalemYarColors.Forest,
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (active) 1f else 0.35f)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { mode = idx; error = null }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        lbl,
                                        color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                if (mode == 1 && projects.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MoalemYarColors.Forest,
                            border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { projMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.FolderCopy, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                                    Text(
                                        selectedProject?.title ?: "انتخاب پروژه",
                                        color = MoalemYarColors.Ivory,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MoalemYarColors.GoldLight)
                            }
                        }
                        DropdownMenu(
                            expanded = projMenuExpanded,
                            onDismissRequest = { projMenuExpanded = false },
                            containerColor = MoalemYarColors.ForestDeep
                        ) {
                            projects.forEach { proj ->
                                DropdownMenuItem(
                                    text = { Text(proj.title, color = MoalemYarColors.Ivory, fontSize = 12.sp) },
                                    onClick = {
                                        selectedProject = proj
                                        if (title.isBlank()) title = "${proj.title} (قالب)"
                                        projMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100); error = null },
                    label = { Text("عنوان قالب *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (mode == 0) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MoalemYarColors.Forest,
                            border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { catMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    Icon(studioCategoryIcon(selectedCategory), contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                                    Text(selectedCategory.persianTitle, color = MoalemYarColors.Ivory, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MoalemYarColors.GoldLight)
                            }
                        }
                        DropdownMenu(
                            expanded = catMenuExpanded,
                            onDismissRequest = { catMenuExpanded = false },
                            containerColor = MoalemYarColors.ForestDeep
                        ) {
                            StudioContentCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    leadingIcon = { Icon(studioCategoryIcon(cat), null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp)) },
                                    text = { Text(cat.persianTitle, color = MoalemYarColors.Ivory, fontSize = 12.sp) },
                                    onClick = { selectedCategory = cat; catMenuExpanded = false }
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gradeHint,
                            onValueChange = { gradeHint = it.take(30) },
                            label = { Text("پایه") },
                            placeholder = { Text("مثلاً سوم") },
                            singleLine = true,
                            colors = myClassFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = subjectHint,
                            onValueChange = { subjectHint = it.take(40) },
                            label = { Text("درس") },
                            placeholder = { Text("مثلاً ریاضی") },
                            singleLine = true,
                            colors = myClassFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(220) },
                    label = { Text("توضیح کوتاه (اختیاری)") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let {
                    Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isBlank()) {
                        error = "لطفاً عنوان قالب را وارد کنید."
                        return@Button
                    }
                    if (mode == 1) {
                        val src = selectedProject
                        if (src == null) {
                            error = "ابتدا یک پروژه انتخاب کنید."
                            return@Button
                        }
                        onCreateFromProject(src, cleanTitle, description)
                    } else {
                        onCreateFromScratch(cleanTitle, description, selectedCategory, gradeHint, subjectHint)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("ذخیره قالب", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

/**
 * نمایشگر PDF با قابلیت بزرگ‌نمایی (Pinch-to-Zoom)، جابه‌جایی، دو ضربه برای زوم سریع و حفظ نسبت واقعی صفحه.
 */
@Composable
internal fun StudioZoomablePdfImage(
    bitmap: Bitmap,
    pageResetKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    var scale by remember(pageResetKey) { mutableStateOf(1f) }
    var offset by remember(pageResetKey) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .pointerInput(pageResetKey) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.15f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.2f
                        }
                    }
                )
            }
            .pointerInput(pageResetKey) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = nextScale
                    if (nextScale <= 1.01f) {
                        offset = Offset.Zero
                    } else {
                        val maxX = size.width * (nextScale - 1f) / 2f
                        val maxY = size.height * (nextScale - 1f) / 2f
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        )
        if (scale > 1.05f) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clickable {
                        scale = 1f
                        offset = Offset.Zero
                    }
            ) {
                Text(
                    text = "${(scale * 100).toInt().toPersianDigits()}٪ • بازنشانی",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MoalemYarColors.ForestDeep.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Text(
                    text = "برای بزرگ‌نمایی دو ضربه بزنید",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.92f),
                    fontSize = 9.sp,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

