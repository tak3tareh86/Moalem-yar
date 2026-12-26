package ir.moalemyar.app.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassroomActivityFormat
import ir.moalemyar.app.data.local.EducationalTableData
import ir.moalemyar.app.data.local.PosterElement
import ir.moalemyar.app.data.local.PosterElementKind
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioPageSettings
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioTextAlign
import ir.moalemyar.app.data.local.TableCellData
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private val posterFrameOptions = listOf(
    "emerald_gold" to "زمردی و طلایی رسمی",
    "clean_border" to "کادر ساده تمیز",
    "pastel_grid" to "شطرنجی ملایم",
    "playful_stars" to "شاد ستاره‌ای",
    "none" to "بدون کادر"
)

private val posterBgSwatches = listOf("#FAFDFB", "#FFF8E1", "#E3F2FD", "#F3E5F5", "#FFF3E0", "#FFFFFF")
private val posterElBgSwatches = listOf("#FFFFFF", "#ECF4F0", "#004D40", "#FFF3E0", "#E1F5FE", "#FCE4EC")
private val posterTextSwatches = listOf("#003D33", "#FFFFFF", "#D84315", "#1565C0", "#6A1B9A", "#212121")
private val posterBorderSwatches = listOf("#C9A23F", "#004D40", "#FFB300", "#0277BD", "#EC407A", "#9E9E9E")

private val posterShapeOptions = listOf("rounded_rect" to "مستطیل گرد", "rect" to "مستطیل", "circle" to "دایره")
private val posterIconOptions = listOf("trophy" to "جام قهرمانی", "star" to "ستاره", "check" to "تیک", "heart" to "قلب", "spark" to "درخشش")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioPosterEditorSection(
    payload: StudioPayload.PosterPayload,
    pageSettings: StudioPageSettings = StudioPageSettings(),
    onUpdate: (StudioPayload.PosterPayload) -> Unit,
    onTextUpdate: (StudioPayload.PosterPayload) -> Unit = onUpdate
) {
    val poster = payload.poster
    val fieldColors = lightCardFieldColors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val (pageWPt, pageHPt) = remember(pageSettings.pageSize, pageSettings.orientation, pageSettings.customWidthPt, pageSettings.customHeightPt) {
        pageSettings.resolvedDimensionsPt()
    }
    val canvasAspectRatio = (pageWPt.toFloat() / pageHPt.toFloat().coerceAtLeast(1f)).coerceIn(0.45f, 2.2f)

    var selectedElId by remember(poster.elements.firstOrNull()?.id) { mutableStateOf(poster.elements.firstOrNull()?.id) }
    var showAddKindDialog by remember { mutableStateOf(false) }
    var imagePickerTargetId by remember { mutableStateOf<String?>(null) }
    var assetLibraryTargetId by remember { mutableStateOf<String?>(null) }
    var tableEditorTargetId by remember { mutableStateOf<String?>(null) }
    var snapGuideV by remember { mutableStateOf(false) }
    var snapGuideH by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val tid = imagePickerTargetId
        if (uri != null && tid != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { runCatching { StudioAssetsManager.importImageFromUri(context, uri) } }
                res.onSuccess { asset ->
                    val next = poster.elements.map { if (it.id == tid) it.copy(imageAssetId = asset.id, imagePath = asset.filePath) else it }
                    onUpdate(StudioPayload.PosterPayload(poster.copy(elements = next)))
                }
            }
        }
    }

    val currentFrameLabel = posterFrameOptions.firstOrNull { it.first == poster.frameStyle }?.second ?: "زمردی و طلایی رسمی"

    fun patchElement(id: String, immediate: Boolean = true, transform: (PosterElement) -> PosterElement) {
        val next = poster.elements.map { if (it.id == id) transform(it) else it }
        val updated = StudioPayload.PosterPayload(poster.copy(elements = next))
        if (immediate) onUpdate(updated) else onTextUpdate(updated)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // بوم پیش‌نمایش زنده و تعاملی پوستر (مطابق نسبت واقعی صفحه انتخاب‌شده)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("پیش‌نمایش زنده پوستر (بکشید تا جابه‌جا شود)", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text(
                                "${pageSettings.pageSize.persianLabel} • ${pageSettings.orientation.persianLabel}",
                                color = MoalemYarColors.Emerald,
                                fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = { showAddKindDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("افزودن عنصر", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .then(
                                if (canvasAspectRatio >= 1f) Modifier.fillMaxWidth().aspectRatio(canvasAspectRatio)
                                else Modifier.heightIn(max = 320.dp).aspectRatio(canvasAspectRatio)
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(parseStudioHexColor(poster.backgroundColorHex, Color.White))
                            .border(1.dp, MoalemYarColors.DividerGold, RoundedCornerShape(8.dp))
                    ) {
                        val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                        val ptToPxScale = (canvasW / pageWPt.toFloat().coerceAtLeast(1f))

                        // قاب بیرونی + راهنمای مرکز (Snap)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            when (poster.frameStyle) {
                                "emerald_gold" -> {
                                    drawRect(Color(0xFFC9A23F), Offset(6f, 6f), Size(size.width - 12f, size.height - 12f), style = Stroke(3f))
                                    drawRect(Color(0xFF004D40), Offset(11f, 11f), Size(size.width - 22f, size.height - 22f), style = Stroke(1.5f))
                                }
                                "clean_border" -> {
                                    drawRoundRect(Color(0xFF004D40), Offset(8f, 8f), Size(size.width - 16f, size.height - 16f), CornerRadius(8f, 8f), style = Stroke(2f))
                                }
                                "pastel_grid" -> {
                                    val step = 22f
                                    var x = step
                                    while (x < size.width) {
                                        drawLine(Color(0x5581D4FA), Offset(x, 0f), Offset(x, size.height), 1f)
                                        x += step
                                    }
                                    var y = step
                                    while (y < size.height) {
                                        drawLine(Color(0x5581D4FA), Offset(0f, y), Offset(size.width, y), 1f)
                                        y += step
                                    }
                                }
                                "playful_stars" -> {
                                    drawRoundRect(
                                        Color(0xFFFFB300), Offset(8f, 8f), Size(size.width - 16f, size.height - 16f),
                                        CornerRadius(12f, 12f),
                                        style = Stroke(2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
                                    )
                                }
                            }
                            if (snapGuideV) {
                                drawLine(
                                    color = Color(0xFFC9A23F),
                                    start = Offset(size.width / 2f, 0f),
                                    end = Offset(size.width / 2f, size.height),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            }
                            if (snapGuideH) {
                                drawLine(
                                    color = Color(0xFFC9A23F),
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 2f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                )
                            }
                        }

                        // عناصر پوستر (قابل انتخاب و کشیدن با راهنمای مرکز)
                        val latestPosterState = androidx.compose.runtime.rememberUpdatedState(poster)
                        poster.elements.sortedBy { it.zIndex }.forEach { el ->
                            val isSelected = el.id == selectedElId
                            val elX = (el.xFrac.coerceIn(0f, 0.94f) * canvasW).roundToInt()
                            val elY = (el.yFrac.coerceIn(0f, 0.94f) * canvasH).roundToInt()
                            val elWDp = with(density) { (el.widthFrac.coerceIn(0.06f, 1f) * canvasW).toDp() }
                            val elHDp = with(density) { (el.heightFrac.coerceIn(0.04f, 0.85f) * canvasH).toDp() }
                            val elBg = parseStudioHexColor(el.bgColorHex, Color.White)
                            val elBorder = when {
                                isSelected && el.locked -> Color(0xFF9E2A2B)
                                isSelected -> MoalemYarColors.Gold
                                else -> parseStudioHexColor(el.borderColorHex, Color.Gray)
                            }
                            val elTextCol = parseStudioHexColor(el.textColorHex, Color.Black)
                            val scaledFontSp = with(density) { (el.fontSizeSp * ptToPxScale).coerceAtLeast(5f).toSp() }

                            val previewBmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = el.kind, key2 = el.imagePath) {
                                value = if (el.kind == PosterElementKind.IMAGE && el.imagePath.isNotBlank()) {
                                    withContext(Dispatchers.IO) {
                                        StudioAssetsManager.loadAssetBitmap(context, el.imagePath, maxSidePx = 480)
                                    }
                                } else null
                            }

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(elX, elY) }
                                    .size(elWDp, elHDp)
                                    .graphicsLayer { rotationZ = el.rotationDeg }
                                    .clip(if (el.shapeType == "circle" || el.kind == PosterElementKind.ICON) CircleShape else RoundedCornerShape(4.dp))
                                    .background(if (el.kind == PosterElementKind.LINE || el.kind == PosterElementKind.BORDER_FRAME) Color.Transparent else elBg.copy(alpha = 0.94f))
                                    .border(if (isSelected) 2.dp else 1.dp, elBorder, if (el.shapeType == "circle" || el.kind == PosterElementKind.ICON) CircleShape else RoundedCornerShape(4.dp))
                                    .clickable { selectedElId = el.id }
                                    .pointerInput(el.id, el.locked, canvasW, canvasH) {
                                        if (el.locked) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = { selectedElId = el.id },
                                            onDragEnd = {
                                                snapGuideV = false
                                                snapGuideH = false
                                            },
                                            onDragCancel = {
                                                snapGuideV = false
                                                snapGuideH = false
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val currentPoster = latestPosterState.value
                                                val next = currentPoster.elements.map { cur ->
                                                    if (cur.id == el.id && !cur.locked) {
                                                        var nx = (cur.xFrac + dragAmount.x / canvasW).coerceIn(0f, (1f - cur.widthFrac).coerceAtLeast(0.05f))
                                                        var ny = (cur.yFrac + dragAmount.y / canvasH).coerceIn(0f, (1f - cur.heightFrac).coerceAtLeast(0.04f))
                                                        val cx = nx + cur.widthFrac / 2f
                                                        val cy = ny + cur.heightFrac / 2f
                                                        val snappedV = abs(cx - 0.5f) < 0.025f
                                                        val snappedH = abs(cy - 0.5f) < 0.025f
                                                        if (snappedV) nx = (0.5f - cur.widthFrac / 2f).coerceIn(0f, 0.95f)
                                                        if (snappedH) ny = (0.5f - cur.heightFrac / 2f).coerceIn(0f, 0.95f)
                                                        snapGuideV = snappedV
                                                        snapGuideH = snappedH
                                                        cur.copy(xFrac = nx, yFrac = ny)
                                                    } else cur
                                                }
                                                onTextUpdate(StudioPayload.PosterPayload(currentPoster.copy(elements = next)))
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when (el.kind) {
                                    PosterElementKind.IMAGE -> {
                                        val bmp = previewBmp
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "تصویر پوستر",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(1.dp)
                                            )
                                        } else {
                                            Text("بدون تصویر", color = elTextCol, fontSize = 7.sp, maxLines = 1)
                                        }
                                    }
                                    PosterElementKind.NUMBERED_LIST -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(2.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            if (el.text.isNotBlank()) {
                                                Text(
                                                    text = el.text,
                                                    color = elTextCol,
                                                    fontSize = (scaledFontSp.value * 1.05f).coerceAtLeast(5f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            el.listItems.take(4).forEachIndexed { li, txt ->
                                                Text(
                                                    text = "${(li + 1).toPersianDigits()}. $txt",
                                                    color = elTextCol,
                                                    fontSize = (scaledFontSp.value * 0.85f).coerceAtLeast(4.5f).sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                    PosterElementKind.TABLE -> {
                                        val td = el.tableData
                                        val rCount = td?.rows ?: 2
                                        val cCount = td?.cols ?: 2
                                        Text(
                                            text = "جدول ${rCount.toPersianDigits()}×${cCount.toPersianDigits()}",
                                            color = elTextCol,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                    else -> {
                                        val previewText = when (el.kind) {
                                            PosterElementKind.ICON -> when (el.iconName) {
                                                "trophy" -> "🏆"
                                                "star" -> "★"
                                                "check" -> "✓"
                                                "heart" -> "♥"
                                                "spark" -> "✦"
                                                else -> "★"
                                            }
                                            PosterElementKind.LINE -> "────────"
                                            else -> el.text.ifBlank { el.kind.persianLabel }
                                        }
                                        Text(
                                            text = previewText,
                                            color = elTextCol,
                                            fontSize = scaledFontSp,
                                            fontWeight = if (el.bold) FontWeight.Bold else FontWeight.Normal,
                                            textAlign = TextAlign.Center,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                    }
                                }
                                if (el.locked && isSelected) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "قفل شده",
                                        tint = Color(0xFF9E2A2B),
                                        modifier = Modifier.align(Alignment.TopEnd).size(10.dp).padding(1.dp)
                                    )
                                }
                            }
                        }
                    }

                    // تنظیمات سبک کادر و رنگ پس‌زمینه
                    EditableDropdownField(
                        value = currentFrameLabel,
                        onValueChange = { label ->
                            val code = posterFrameOptions.firstOrNull { it.second == label }?.first ?: "emerald_gold"
                            onUpdate(StudioPayload.PosterPayload(poster.copy(frameStyle = code)))
                        },
                        label = "سبک کادر پوستر",
                        options = posterFrameOptions.map { it.second },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("رنگ پس‌زمینه پوستر:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            posterBgSwatches.forEach { hex ->
                                val sel = poster.backgroundColorHex.equals(hex, ignoreCase = true)
                                Surface(
                                    onClick = { onUpdate(StudioPayload.PosterPayload(poster.copy(backgroundColorHex = hex))) },
                                    shape = CircleShape,
                                    color = parseStudioHexColor(hex, Color.White),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .padding(7.dp)
                                        .border(if (sel) 2.5.dp else 1.dp, if (sel) MoalemYarColors.Emerald else Color.Gray, CircleShape)
                                ) {
                                    if (sel) Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Check, contentDescription = "انتخاب شده", tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // فهرست و ویرایشگر عناصر
        itemsIndexed(poster.elements, key = { _, e -> e.id }) { idx, el ->
            val isSelected = el.id == selectedElId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(if (isSelected) 2.dp else 0.dp, if (isSelected) MoalemYarColors.Gold else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { selectedElId = el.id },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "عنصر ${(idx + 1).toPersianDigits()} • ${el.kind.persianLabel}" + if (el.locked) " (قفل)" else "",
                            fontWeight = FontWeight.Bold,
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(onClick = { patchElement(el.id) { it.copy(locked = !it.locked) } }) {
                                Icon(
                                    if (el.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (el.locked) "باز کردن قفل" else "قفل کردن عنصر",
                                    tint = if (el.locked) Color(0xFF9E2A2B) else MoalemYarColors.ForestDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { patchElement(el.id) { it.copy(zIndex = it.zIndex + 1) } }) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "آوردن جلو", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { patchElement(el.id) { it.copy(zIndex = (it.zIndex - 1).coerceAtLeast(0)) } }) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "فرستادن عقب", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                val clone = el.copy(
                                    id = "el_${System.nanoTime()}",
                                    xFrac = (el.xFrac + 0.04f).coerceAtMost(0.85f),
                                    yFrac = (el.yFrac + 0.05f).coerceAtMost(0.85f),
                                    locked = false
                                )
                                onUpdate(StudioPayload.PosterPayload(poster.copy(elements = poster.elements + clone)))
                                selectedElId = clone.id
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "کپی عنصر", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                onUpdate(StudioPayload.PosterPayload(poster.copy(elements = poster.elements.filterNot { it.id == el.id })))
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف عنصر", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (el.kind == PosterElementKind.IMAGE) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    imagePickerTargetId = el.id
                                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تصویر از گالری", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { assetLibraryTargetId = el.id },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("از کتابخانه", fontSize = 11.sp, color = MoalemYarColors.ForestDeep)
                            }
                        }
                    } else if (el.kind == PosterElementKind.TABLE) {
                        Button(
                            onClick = { tableEditorTargetId = el.id },
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("ویرایش جدول پوستر", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (el.kind != PosterElementKind.LINE && el.kind != PosterElementKind.BORDER_FRAME && el.kind != PosterElementKind.ICON) {
                        OutlinedTextField(
                            value = el.text,
                            onValueChange = { txt -> patchElement(el.id, immediate = false) { it.copy(text = txt) } },
                            label = { Text(if (el.kind == PosterElementKind.NUMBERED_LIST) "عنوان فهرست" else "متن عنصر") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (el.kind == PosterElementKind.NUMBERED_LIST) {
                        OutlinedTextField(
                            value = el.listItems.joinToString("\n"),
                            onValueChange = { txt -> patchElement(el.id, immediate = false) { it.copy(listItems = if (txt.isBlank()) emptyList() else txt.lines()) } },
                            label = { Text("آیتم‌های فهرست (هر خط یک مورد)") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 5
                        )
                    }

                    if (el.kind == PosterElementKind.SHAPE) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            posterShapeOptions.forEach { (code, label) ->
                                FilterChip(
                                    selected = el.shapeType == code,
                                    onClick = { patchElement(el.id) { it.copy(shapeType = code) } },
                                    label = { Text(label, fontSize = 10.5.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (el.kind == PosterElementKind.ICON) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            posterIconOptions.forEach { (code, label) ->
                                FilterChip(
                                    selected = el.iconName == code,
                                    onClick = { patchElement(el.id) { it.copy(iconName = code) } },
                                    label = { Text(label, fontSize = 10.5.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    // ابعاد و اندازه فونت و چرخش
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("عرض: ${(el.widthFrac * 100).toInt().toPersianDigits()}٪", fontSize = 10.sp, color = MoalemYarColors.ForestDeep)
                            Slider(
                                value = el.widthFrac.coerceIn(0.08f, 1f),
                                onValueChange = { v -> patchElement(el.id, immediate = false) { it.copy(widthFrac = v) } },
                                valueRange = 0.08f..1f,
                                colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Emerald, activeTrackColor = MoalemYarColors.Emerald)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ارتفاع: ${(el.heightFrac * 100).toInt().toPersianDigits()}٪", fontSize = 10.sp, color = MoalemYarColors.ForestDeep)
                            Slider(
                                value = el.heightFrac.coerceIn(0.04f, 0.7f),
                                onValueChange = { v -> patchElement(el.id, immediate = false) { it.copy(heightFrac = v) } },
                                valueRange = 0.04f..0.7f,
                                colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Emerald, activeTrackColor = MoalemYarColors.Emerald)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("تراز و چرخش:", fontSize = 10.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        FilterChip(
                            selected = abs((el.xFrac + el.widthFrac / 2f) - 0.5f) < 0.01f,
                            onClick = { patchElement(el.id) { it.copy(xFrac = (0.5f - it.widthFrac / 2f).coerceIn(0f, 0.95f)) } },
                            label = { Text("مرکز افقی", fontSize = 9.5.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        listOf(-15f, 0f, 15f).forEach { deg ->
                            FilterChip(
                                selected = abs(el.rotationDeg - deg) < 0.5f,
                                onClick = { patchElement(el.id) { it.copy(rotationDeg = deg) } },
                                label = { Text("${deg.toInt().toPersianDigits()}°", fontSize = 9.5.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (el.kind !in setOf(PosterElementKind.IMAGE, PosterElementKind.LINE, PosterElementKind.BORDER_FRAME, PosterElementKind.TABLE)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("فونت: ${el.fontSizeSp.toInt().toPersianDigits()}", fontSize = 10.5.sp, color = MoalemYarColors.ForestDeep)
                            FilterChip(
                                selected = el.bold,
                                onClick = { patchElement(el.id) { it.copy(bold = !it.bold) } },
                                label = { Icon(Icons.Default.FormatBold, contentDescription = "ضخیم", modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        Slider(
                            value = el.fontSizeSp.coerceIn(9f, 34f),
                            onValueChange = { v -> patchElement(el.id, immediate = false) { it.copy(fontSizeSp = v) } },
                            valueRange = 9f..34f,
                            colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Emerald, activeTrackColor = MoalemYarColors.Emerald)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioTextAlign.entries.forEach { al ->
                                FilterChip(
                                    selected = el.align == al,
                                    onClick = { patchElement(el.id) { it.copy(align = al) } },
                                    label = { Text(al.persianLabel, fontSize = 10.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    // پالت رنگ‌های عنصر با برچسب مجزا برای هر ردیف
                    if (isSelected) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("رنگ پس‌زمینه عنصر:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                posterElBgSwatches.forEach { hex ->
                                    Surface(
                                        onClick = { patchElement(el.id) { it.copy(bgColorHex = hex) } },
                                        shape = CircleShape,
                                        color = parseStudioHexColor(hex, Color.White),
                                        modifier = Modifier.size(48.dp).padding(10.dp).border(if (el.bgColorHex.equals(hex, true)) 2.dp else 0.8.dp, if (el.bgColorHex.equals(hex, true)) MoalemYarColors.Gold else Color.Gray, CircleShape)
                                    ) {}
                                }
                            }
                            Text("رنگ متن / نماد:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                posterTextSwatches.forEach { hex ->
                                    Surface(
                                        onClick = { patchElement(el.id) { it.copy(textColorHex = hex) } },
                                        shape = CircleShape,
                                        color = parseStudioHexColor(hex, Color.Black),
                                        modifier = Modifier.size(48.dp).padding(10.dp).border(if (el.textColorHex.equals(hex, true)) 2.dp else 0.8.dp, if (el.textColorHex.equals(hex, true)) MoalemYarColors.Gold else Color.Gray, CircleShape)
                                    ) {}
                                }
                            }
                            Text("رنگ کادر / خط:", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                posterBorderSwatches.forEach { hex ->
                                    Surface(
                                        onClick = { patchElement(el.id) { it.copy(borderColorHex = hex) } },
                                        shape = CircleShape,
                                        color = parseStudioHexColor(hex, Color.Gray),
                                        modifier = Modifier.size(48.dp).padding(10.dp).border(if (el.borderColorHex.equals(hex, true)) 2.dp else 0.8.dp, if (el.borderColorHex.equals(hex, true)) MoalemYarColors.ForestDeep else Color.Gray, CircleShape)
                                    ) {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddKindDialog) {
        val selectableKinds = listOf(
            PosterElementKind.TITLE, PosterElementKind.TEXT, PosterElementKind.LABEL,
            PosterElementKind.NUMBERED_LIST, PosterElementKind.TABLE, PosterElementKind.SHAPE,
            PosterElementKind.ICON, PosterElementKind.IMAGE, PosterElementKind.LINE,
            PosterElementKind.BORDER_FRAME
        )
        AlertDialog(
            onDismissRequest = { showAddKindDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            title = { Text("انتخاب نوع عنصر پوستر", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    itemsIndexed(selectableKinds) { _, kind ->
                        OutlinedButton(
                            onClick = {
                                val count = poster.elements.size
                                val nextY = (0.08f + (count % 6) * 0.13f).coerceAtMost(0.80f)
                                val defaultTable = if (kind == PosterElementKind.TABLE) {
                                    EducationalTableData(
                                        rows = 3,
                                        cols = 3,
                                        columnWeights = listOf(1f, 1f, 1f),
                                        rowHeightsPt = listOf(26f, 26f, 26f),
                                        cells = listOf(
                                            TableCellData(0, 0, text = "عنوان ۱", isHeader = true, bold = true),
                                            TableCellData(0, 1, text = "عنوان ۲", isHeader = true, bold = true),
                                            TableCellData(0, 2, text = "عنوان ۳", isHeader = true, bold = true)
                                        )
                                    )
                                } else null
                                val newEl = PosterElement(
                                    id = "el_${System.nanoTime()}",
                                    kind = kind,
                                    xFrac = if (kind == PosterElementKind.ICON) 0.38f else 0.08f,
                                    yFrac = nextY,
                                    widthFrac = if (kind == PosterElementKind.ICON) 0.22f else 0.84f,
                                    heightFrac = when (kind) {
                                        PosterElementKind.LINE -> 0.04f
                                        PosterElementKind.NUMBERED_LIST -> 0.24f
                                        PosterElementKind.TABLE -> 0.22f
                                        PosterElementKind.IMAGE -> 0.22f
                                        PosterElementKind.ICON -> 0.14f
                                        else -> 0.11f
                                    },
                                    text = when (kind) {
                                        PosterElementKind.TITLE -> "تیتر پوستر"
                                        PosterElementKind.TEXT -> "متن آموزشی جدید"
                                        PosterElementKind.LABEL -> "نکته مهم"
                                        PosterElementKind.NUMBERED_LIST -> "موارد کلیدی"
                                        else -> ""
                                    },
                                    tableData = defaultTable,
                                    listItems = if (kind == PosterElementKind.NUMBERED_LIST) listOf("مورد اول", "مورد دوم") else emptyList(),
                                    bgColorHex = if (kind == PosterElementKind.TITLE) "#004D40" else "#FFFFFF",
                                    textColorHex = if (kind == PosterElementKind.TITLE) "#FFFFFF" else "#003D33",
                                    fontSizeSp = if (kind == PosterElementKind.TITLE) 20f else 14f,
                                    zIndex = count + 1
                                )
                                onUpdate(StudioPayload.PosterPayload(poster.copy(elements = poster.elements + newEl)))
                                selectedElId = newEl.id
                                showAddKindDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(kind.persianLabel, color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddKindDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    val libTarget = assetLibraryTargetId
    if (libTarget != null) {
        StudioImageAssetPickerDialog(
            onDismiss = { assetLibraryTargetId = null },
            onSelect = { asset ->
                patchElement(libTarget) { it.copy(imageAssetId = asset.id, imagePath = asset.filePath) }
                assetLibraryTargetId = null
            }
        )
    }

    val tblTarget = tableEditorTargetId
    val tblElement = tblTarget?.let { id -> poster.elements.firstOrNull { it.id == id } }
    if (tblTarget != null && tblElement != null) {
        StudioInlineTableEditorDialog(
            initialTable = tblElement.tableData ?: EducationalTableData(rows = 3, cols = 3),
            onDismiss = { tableEditorTargetId = null },
            onSave = { updatedTable ->
                patchElement(tblTarget) { it.copy(tableData = updatedTable) }
                tableEditorTargetId = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioActivityEditorSection(
    payload: StudioPayload.ActivityPayload,
    onUpdate: (StudioPayload.ActivityPayload) -> Unit,
    onTextUpdate: (StudioPayload.ActivityPayload) -> Unit = onUpdate
) {
    val act = payload.activity
    val fieldColors = lightCardFieldColors()

    fun patch(next: ir.moalemyar.app.data.local.ClassroomActivityData) = onUpdate(StudioPayload.ActivityPayload(next))
    fun patchText(next: ir.moalemyar.app.data.local.ClassroomActivityData) = onTextUpdate(StudioPayload.ActivityPayload(next))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("سازنده فعالیت و بازی کلاسی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = act.format.persianLabel,
                        onValueChange = { label ->
                            ClassroomActivityFormat.entries.firstOrNull { it.persianLabel == label }?.let { f ->
                                patch(act.copy(format = f))
                            }
                        },
                        label = "فرمت فعالیت",
                        options = ClassroomActivityFormat.entries.map { it.persianLabel },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    Text("شیوه مشارکت:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("فردی", "دونفره", "گروهی", "کل کلاس").forEach { mode ->
                            FilterChip(
                                selected = act.participationMode == mode,
                                onClick = { patch(act.copy(participationMode = mode)) },
                                label = { Text(mode) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoalemYarColors.Emerald,
                                    selectedLabelColor = MoalemYarColors.GoldLight
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مدت زمان اجرا: ${act.durationMinutes.toPersianDigits()} دقیقه", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { patch(act.copy(durationMinutes = (act.durationMinutes - 5).coerceAtLeast(5))) }) {
                                Icon(Icons.Default.Remove, contentDescription = "کاهش زمان", tint = MoalemYarColors.ForestDeep)
                            }
                            Text(act.durationMinutes.toPersianDigits(), fontWeight = FontWeight.ExtraBold, color = MoalemYarColors.Emerald)
                            IconButton(onClick = { patch(act.copy(durationMinutes = (act.durationMinutes + 5).coerceAtMost(120))) }) {
                                Icon(Icons.Default.Add, contentDescription = "افزایش زمان", tint = MoalemYarColors.ForestDeep)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = act.objective,
                        onValueChange = { patchText(act.copy(objective = it)) },
                        label = { Text("هدف آموزشی فعالیت") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = act.materialsNeeded,
                        onValueChange = { patchText(act.copy(materialsNeeded = it)) },
                        label = { Text("وسایل مورد نیاز") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = act.instructions,
                        onValueChange = { patchText(act.copy(instructions = it)) },
                        label = { Text("دستورالعمل و شرح اجرا") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )

                    OutlinedTextField(
                        value = act.teacherNotes,
                        onValueChange = { patchText(act.copy(teacherNotes = it)) },
                        label = { Text("یادداشت معلم (چاپ فقط در نسخه معلم)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            }
        }

        item {
            ActivityDynamicListCard(
                title = "مراحل اجرای فعالیت",
                addLabel = "افزودن مرحله",
                itemLabelPrefix = "مرحله",
                items = act.steps,
                onUpdateItems = { patch(act.copy(steps = it)) },
                onTextUpdateItems = { patchText(act.copy(steps = it)) }
            )
        }

        item {
            ActivityDynamicListCard(
                title = "معیارهای ارزشیابی و بازخورد",
                addLabel = "افزودن معیار",
                itemLabelPrefix = "معیار",
                items = act.evaluationCriteria,
                onUpdateItems = { patch(act.copy(evaluationCriteria = it)) },
                onTextUpdateItems = { patchText(act.copy(evaluationCriteria = it)) }
            )
        }

        item {
            ActivityDynamicListCard(
                title = "کارت‌ها / آیتم‌های بازی و مسابقه",
                addLabel = "افزودن آیتم",
                itemLabelPrefix = "آیتم",
                items = act.gameItems,
                onUpdateItems = { patch(act.copy(gameItems = it)) },
                onTextUpdateItems = { patchText(act.copy(gameItems = it)) },
                hintText = "این موارد در PDF به‌صورت کارت‌های برش‌پذیر با خط‌چین چاپ می‌شوند."
            )
        }
    }
}

@Composable
private fun ActivityDynamicListCard(
    title: String,
    addLabel: String,
    itemLabelPrefix: String,
    items: List<String>,
    onUpdateItems: (List<String>) -> Unit,
    onTextUpdateItems: (List<String>) -> Unit = onUpdateItems,
    hintText: String? = null
) {
    val fieldColors = lightCardFieldColors()
    var showBulkDialog by remember { mutableStateOf(false) }
    var bulkText by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("$title (${items.size.toPersianDigits()})", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { bulkText = ""; showBulkDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("گروهی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                    }
                    TextButton(
                        onClick = { onUpdateItems(items + "") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                        Text(addLabel, color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
            if (!hintText.isNullOrBlank()) {
                Text(hintText, fontSize = 10.5.sp, color = MoalemYarColors.Emerald)
            }
            items.forEachIndexed { idx, value ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { txt ->
                            val next = items.toMutableList().apply { set(idx, txt) }
                            onTextUpdateItems(next)
                        },
                        label = { Text("$itemLabelPrefix ${(idx + 1).toPersianDigits()}") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val next = items.toMutableList().apply {
                                    val tmp = get(idx); set(idx, get(idx - 1)); set(idx - 1, tmp)
                                }
                                onUpdateItems(next)
                            }
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا", tint = if (idx > 0) MoalemYarColors.ForestDeep else Color.Gray, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            enabled = idx < items.lastIndex,
                            onClick = {
                                val next = items.toMutableList().apply {
                                    val tmp = get(idx); set(idx, get(idx + 1)); set(idx + 1, tmp)
                                }
                                onUpdateItems(next)
                            }
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین", tint = if (idx < items.lastIndex) MoalemYarColors.ForestDeep else Color.Gray, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val next = items.toMutableList().apply { add((idx + 1).coerceAtMost(size), value) }
                                onUpdateItems(next)
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "کپی $itemLabelPrefix", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(17.dp))
                        }
                        IconButton(
                            onClick = {
                                val next = items.toMutableList().apply { removeAt(idx) }
                                onUpdateItems(next)
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف $itemLabelPrefix", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showBulkDialog) {
        AlertDialog(
            onDismissRequest = { showBulkDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("افزودن گروهی — $title", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هر مورد را در یک خط بنویسید:", fontSize = 11.5.sp)
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = { bulkText = it },
                        label = { Text("هر سطر یک مورد") },
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 8
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = bulkText.lines().map { it.trim() }.filter { it.isNotBlank() }
                        if (added.isNotEmpty()) onUpdateItems(items + added)
                        showBulkDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("افزودن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}
