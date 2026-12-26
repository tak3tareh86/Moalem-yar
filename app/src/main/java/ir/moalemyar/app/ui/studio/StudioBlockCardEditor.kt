package ir.moalemyar.app.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.EducationalTableData
import ir.moalemyar.app.data.local.StudioAssetRecord
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioTextAlign
import ir.moalemyar.app.data.local.StudioTextDirection
import ir.moalemyar.app.data.local.StudioVisualTheme
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun parseStudioHexColor(hex: String, fallback: Color = MoalemYarColors.Emerald): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

internal val studioShapeOptions = listOf(
    "" to "بدون شکل",
    "square" to "مربع",
    "rectangle" to "مستطیل",
    "triangle" to "مثلث",
    "circle" to "دایره",
    "fraction_bar" to "نوار کسر",
    "clock" to "ساعت آنالوگ"
)

@Composable
internal fun StudioThemeQuickPickerDialog(
    currentTheme: StudioVisualTheme,
    onDismiss: () -> Unit,
    onSelect: (StudioVisualTheme) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("انتخاب پوسته بصری سند", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 380.dp)
            ) {
                items(StudioVisualTheme.entries.toList()) { theme ->
                    val selected = theme == currentTheme
                    val pColor = parseStudioHexColor(theme.primaryHex)
                    val aColor = parseStudioHexColor(theme.accentHex)
                    val hColor = parseStudioHexColor(theme.headerBgHex)
                    Surface(
                        onClick = { onSelect(theme) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.DividerGold,
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(Modifier.size(18.dp).clip(CircleShape).background(pColor))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(aColor))
                                Box(Modifier.size(18.dp).clip(CircleShape).background(hColor).border(0.5.dp, Color.Gray, CircleShape))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    theme.persianLabel,
                                    color = MoalemYarColors.GoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Text(
                                    theme.description,
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "انتخاب شده", tint = MoalemYarColors.GoldLight)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun StudioImageAssetPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (StudioAssetRecord) -> Unit
) {
    val context = LocalContext.current
    val assets by produceState<List<StudioAssetRecord>>(initialValue = emptyList(), context) {
        value = withContext(Dispatchers.IO) {
            StudioAssetsManager.getAllAssets(context, assetType = "image")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("انتخاب تصویر از کتابخانه استودیو", fontWeight = FontWeight.Bold) },
        text = {
            if (assets.isEmpty()) {
                Text(
                    "هنوز تصویری در کتابخانه استودیو ثبت نشده است. از دکمه «انتخاب از گالری» استفاده کنید.",
                    fontSize = 12.sp,
                    color = MoalemYarColors.Ivory
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(assets, key = { it.id }) { asset ->
                        Surface(
                            onClick = { onSelect(asset) },
                            shape = RoundedCornerShape(12.dp),
                            color = MoalemYarColors.IvoryLight,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioAssetThumbnail(
                                    asset = asset,
                                    isPdf = false,
                                    modifier = Modifier.size(46.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        asset.displayName,
                                        color = MoalemYarColors.ForestDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        StudioAssetsManager.formatAssetSizePersian(asset.sizeBytes),
                                        color = MoalemYarColors.MutedInk,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun StudioInlineTableEditorDialog(
    initialTable: EducationalTableData,
    onDismiss: () -> Unit,
    onSave: (EducationalTableData) -> Unit
) {
    var draft by remember(initialTable) { mutableStateOf(initialTable) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ویرایش جدول درون کاربرگ", fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                StudioTableEditorSection(
                    payload = StudioPayload.TablePayload(draft),
                    onUpdate = { draft = it.table }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("اعمال جدول", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioBlockCard(
    block: StudioBlock,
    index: Int,
    totalCount: Int,
    onTextChange: (StudioBlock) -> Unit,
    onStructuralChange: (StudioBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDetails by remember(block.id) { mutableStateOf(false) }
    var showAssetLibrary by remember { mutableStateOf(false) }
    var showTableDialog by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    val fieldColors = lightCardFieldColors()

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { StudioAssetsManager.importImageFromUri(context, uri) }
                }
                res.onSuccess { asset ->
                    imageError = null
                    onStructuralChange(block.copy(imageAssetId = asset.id, imagePath = asset.filePath))
                }.onFailure {
                    imageError = it.message ?: "خطا در افزودن تصویر."
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // هدر کارت بلوک با دسترس‌پذیری ۴۸dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MoalemYarColors.Emerald.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${(index + 1).toPersianDigits()} • ${block.type.persianLabel}",
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (block.points > 0f && block.type in setOf(
                            StudioBlockType.QUESTION, StudioBlockType.MULTIPLE_CHOICE,
                            StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER,
                            StudioBlockType.FILL_IN_BLANK, StudioBlockType.TRUE_FALSE,
                            StudioBlockType.MATCHING, StudioBlockType.MATH_EXPRESSION
                        )
                    ) {
                        val ptsText = if (block.points % 1f == 0f) block.points.toInt().toString() else block.points.toString()
                        Text(
                            text = "${ptsText.toPersianDigits()} نمره",
                            color = MoalemYarColors.Emerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (index > 0) {
                        IconButton(onClick = onMoveUp) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (index < totalCount - 1) {
                        IconButton(onClick = onMoveDown) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "کپی بلوک", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف بلوک", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                    }
                }
            }

            when (block.type) {
                StudioBlockType.DIVIDER -> {
                    HorizontalDivider(color = MoalemYarColors.Emerald.copy(alpha = 0.5f), thickness = 1.5.dp)
                    Text("خط جداکننده افقی در خروجی چاپ نمایش داده می‌شود.", fontSize = 11.sp, color = MoalemYarColors.MutedInk)
                }

                StudioBlockType.PAGE_BREAK -> {
                    Surface(
                        color = MoalemYarColors.Gold.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "شکست صفحه: محتوای بعدی از صفحه جدید شروع می‌شود.",
                            fontSize = 11.sp,
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                StudioBlockType.IMAGE -> {
                    val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, block.imagePath) {
                        value = if (block.imagePath.isNotBlank()) {
                            withContext(Dispatchers.IO) {
                                StudioAssetsManager.loadAssetBitmap(context, block.imagePath, maxSidePx = 640)
                            }
                        } else null
                    }
                    if (bmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(1.dp, MoalemYarColors.Emerald.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp!!.asImageBitmap(),
                                contentDescription = block.text.ifBlank { "پیش‌نمایش تصویر" },
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(block.imageWidthFraction.coerceIn(0.25f, 1f))
                                    .heightIn(max = 180.dp)
                                    .rotate(block.imageRotation.toFloat())
                            )
                        }
                    } else {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MoalemYarColors.DividerGold, RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = MoalemYarColors.MutedInk)
                                Spacer(Modifier.width(6.dp))
                                Text("تصویری انتخاب نشده است.", fontSize = 11.5.sp, color = MoalemYarColors.MutedInk)
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("انتخاب از گالری", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showAssetLibrary = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("از کتابخانه", fontSize = 11.sp, color = MoalemYarColors.ForestDeep)
                        }
                        if (block.imagePath.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onStructuralChange(block.copy(imageRotation = (block.imageRotation + 90) % 360)) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.ForestDeep)
                                Spacer(Modifier.width(2.dp))
                                Text("${block.imageRotation.toPersianDigits()}°", fontSize = 11.sp, color = MoalemYarColors.ForestDeep)
                            }
                            OutlinedButton(
                                onClick = { onStructuralChange(block.copy(imageAssetId = null, imagePath = "")) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("حذف تصویر", fontSize = 11.sp, color = Color(0xFF9E2A2B))
                            }
                        }
                    }
                    imageError?.let { Text(it, fontSize = 11.sp, color = Color(0xFF9E2A2B)) }

                    if (block.imagePath.isNotBlank()) {
                        Column {
                            Text(
                                "عرض تصویر در صفحه: ${((block.imageWidthFraction * 100).toInt()).toPersianDigits()}٪",
                                fontSize = 11.sp,
                                color = MoalemYarColors.ForestDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = block.imageWidthFraction.coerceIn(0.25f, 1f),
                                onValueChange = { onTextChange(block.copy(imageWidthFraction = it)) },
                                valueRange = 0.25f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MoalemYarColors.Emerald,
                                    activeTrackColor = MoalemYarColors.Emerald
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onTextChange(block.copy(text = it)) },
                        label = { Text("شرح یا عنوان زیر تصویر (اختیاری)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                StudioBlockType.TABLE -> {
                    val tbl = block.tableData ?: EducationalTableData(rows = 3, cols = 3)
                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onTextChange(block.copy(text = it)) },
                        label = { Text("عنوان بالای جدول (اختیاری)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MoalemYarColors.Emerald.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${tbl.tableType.persianLabel} • ${tbl.rows.toPersianDigits()} ردیف × ${tbl.cols.toPersianDigits()} ستون",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoalemYarColors.ForestDeep
                            )
                            if (tbl.caption.isNotBlank()) {
                                Text(tbl.caption, fontSize = 11.sp, color = MoalemYarColors.MutedInk)
                            }
                            Button(
                                onClick = { showTableDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ویرایش ساختار و سلول‌های جدول", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                else -> {
                    OutlinedTextField(
                        value = block.text,
                        onValueChange = { onTextChange(block.copy(text = it)) },
                        label = {
                            Text(
                                when (block.type) {
                                    StudioBlockType.HEADING -> "متن سرتیتر"
                                    StudioBlockType.INSTRUCTION_BOX -> "متن راهنما"
                                    StudioBlockType.PARAGRAPH -> "متن و توضیح"
                                    StudioBlockType.WRITING_AREA -> "عنوان فضای نوشتن (اختیاری)"
                                    StudioBlockType.FILL_IN_BLANK -> "جمله با جای خالی (از ...... استفاده کنید)"
                                    StudioBlockType.TRUE_FALSE -> "گزاره درست / نادرست"
                                    else -> "متن / صورت سؤال"
                                }
                            )
                        },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            // بخش اختصاصی چهارگزینه‌ای
            if (block.type == StudioBlockType.MULTIPLE_CHOICE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("گزینه‌ها:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                        TextButton(
                            onClick = {
                                val nextOpts = block.options + "گزینه ${(block.options.size + 1).toPersianDigits()}"
                                onStructuralChange(block.copy(options = nextOpts))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.Emerald)
                            Text("افزودن گزینه", fontSize = 11.sp, color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold)
                        }
                    }
                    block.options.forEachIndexed { optIdx, optVal ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = optVal,
                                onValueChange = { newOpt ->
                                    val nextOpts = block.options.toMutableList().apply { set(optIdx, newOpt) }
                                    onTextChange(block.copy(options = nextOpts))
                                },
                                label = { Text("گزینه ${(optIdx + 1).toPersianDigits()}") },
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            if (block.options.size > 2) {
                                IconButton(
                                    onClick = {
                                        val nextOpts = block.options.toMutableList().apply { removeAt(optIdx) }
                                        onStructuralChange(block.copy(options = nextOpts))
                                    }
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف گزینه", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    val nonBlankOpts = block.options.filter { it.isNotBlank() }
                    if (nonBlankOpts.isNotEmpty()) {
                        Text("انتخاب گزینه درست (مخصوص پاسخ‌نامه معلم):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            nonBlankOpts.forEachIndexed { oIdx, opt ->
                                FilterChip(
                                    selected = block.answerKey == opt,
                                    onClick = { onStructuralChange(block.copy(answerKey = if (block.answerKey == opt) "" else opt)) },
                                    label = { Text("${(oIdx + 1).toPersianDigits()}. $opt", fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MoalemYarColors.Emerald,
                                        selectedLabelColor = MoalemYarColors.GoldLight
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = block.answerKey,
                            onValueChange = { onTextChange(block.copy(answerKey = it)) },
                            label = { Text("گزینه درست (مخصوص پاسخ‌نامه معلم)") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            // بخش اختصاصی درست/نادرست
            if (block.type == StudioBlockType.TRUE_FALSE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("پاسخ صحیح:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                    listOf("درست", "نادرست").forEach { choice ->
                        FilterChip(
                            selected = block.answerKey == choice,
                            onClick = { onStructuralChange(block.copy(answerKey = if (block.answerKey == choice) "" else choice)) },
                            label = { Text(choice, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoalemYarColors.Emerald,
                                selectedLabelColor = MoalemYarColors.GoldLight
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // بخش اختصاصی وصل‌کردنی
            if (block.type == StudioBlockType.MATCHING) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("جفت‌های وصل‌کردنی:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                        TextButton(
                            onClick = {
                                onStructuralChange(block.copy(matchingPairs = block.matchingPairs + ("" to "")))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.Emerald)
                            Text("افزودن جفت", fontSize = 11.sp, color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold)
                        }
                    }
                    block.matchingPairs.forEachIndexed { pIdx, pair ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = pair.first,
                                onValueChange = { v ->
                                    val next = block.matchingPairs.toMutableList().apply { set(pIdx, v to pair.second) }
                                    onTextChange(block.copy(matchingPairs = next))
                                },
                                label = { Text("ستون الف") },
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            Text("↔", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = pair.second,
                                onValueChange = { v ->
                                    val next = block.matchingPairs.toMutableList().apply { set(pIdx, pair.first to v) }
                                    onTextChange(block.copy(matchingPairs = next))
                                },
                                label = { Text("ستون ب") },
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            IconButton(
                                onClick = {
                                    val next = block.matchingPairs.toMutableList().apply { removeAt(pIdx) }
                                    onStructuralChange(block.copy(matchingPairs = next))
                                }
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "حذف جفت", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // پاسخ‌نامه برای سؤالات متنی و ریاضی
            if (block.type in setOf(
                    StudioBlockType.QUESTION,
                    StudioBlockType.SHORT_ANSWER,
                    StudioBlockType.LONG_ANSWER,
                    StudioBlockType.FILL_IN_BLANK,
                    StudioBlockType.MATH_EXPRESSION
                )
            ) {
                OutlinedTextField(
                    value = block.answerKey,
                    onValueChange = { onTextChange(block.copy(answerKey = it)) },
                    label = { Text("پاسخ‌نامه / پاسخ نمونه (مخصوص نسخه معلم)") },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            // خطوط نوشتن
            if (block.type in setOf(
                    StudioBlockType.WRITING_AREA,
                    StudioBlockType.QUESTION,
                    StudioBlockType.SHORT_ANSWER,
                    StudioBlockType.LONG_ANSWER,
                    StudioBlockType.MATH_EXPRESSION
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "تعداد خط‌های پاسخ: ${block.writingLines.toPersianDigits()}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoalemYarColors.ForestDeep
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onStructuralChange(block.copy(writingLines = (block.writingLines - 1).coerceAtLeast(0))) },
                            enabled = block.writingLines > 0
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "کاهش خط پاسخ", tint = MoalemYarColors.ForestDeep)
                        }
                        Text(block.writingLines.toPersianDigits(), fontWeight = FontWeight.ExtraBold, color = MoalemYarColors.Emerald)
                        IconButton(
                            onClick = { onStructuralChange(block.copy(writingLines = (block.writingLines + 1).coerceAtMost(12))) },
                            enabled = block.writingLines < 12
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "افزایش خط پاسخ", tint = MoalemYarColors.ForestDeep)
                        }
                    }
                }
            }

            // دکمه باز/بسته کردن جزئیات پیشرفته (شکل برداری، نمره، یادداشت معلم و قالب‌بندی)
            if (block.type !in setOf(StudioBlockType.DIVIDER, StudioBlockType.PAGE_BREAK)) {
                TextButton(
                    onClick = { showDetails = !showDetails },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.Emerald)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (showDetails) "بستن تنظیمات پیشرفته و قالب‌بندی" else "امتیاز، شکل برداری، یادداشت معلم و قالب‌بندی",
                        color = MoalemYarColors.Emerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (showDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MoalemYarColors.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showDetails) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                            .border(1.dp, MoalemYarColors.Emerald.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // نمره و یادداشت معلم
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = if (block.points % 1f == 0f) block.points.toInt().toString() else block.points.toString(),
                                onValueChange = { v ->
                                    val pts = v.replace('٫', '.').toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f
                                    onTextChange(block.copy(points = pts))
                                },
                                label = { Text("امتیاز / نمره") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.width(110.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                            OutlinedTextField(
                                value = block.teacherNote,
                                onValueChange = { onTextChange(block.copy(teacherNote = it)) },
                                label = { Text("یادداشت معلم (چاپ فقط در نسخه معلم)") },
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }

                        // شکل برداری کمکی
                        if (block.type in setOf(
                                StudioBlockType.MATH_EXPRESSION,
                                StudioBlockType.QUESTION,
                                StudioBlockType.SHORT_ANSWER,
                                StudioBlockType.LONG_ANSWER,
                                StudioBlockType.FILL_IN_BLANK
                            )
                        ) {
                            Text("شکل هندسی / ریاضی همراه:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                studioShapeOptions.forEach { (code, label) ->
                                    FilterChip(
                                        selected = block.shapeKind == code,
                                        onClick = { onStructuralChange(block.copy(shapeKind = code)) },
                                        label = { Text(label, fontSize = 10.5.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MoalemYarColors.Emerald,
                                            selectedLabelColor = MoalemYarColors.GoldLight
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            if (block.shapeKind in setOf("fraction_bar", "clock", "rectangle", "square", "triangle", "circle")) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = block.shapeParam1,
                                        onValueChange = { onTextChange(block.copy(shapeParam1 = it)) },
                                        label = {
                                            Text(
                                                when (block.shapeKind) {
                                                    "fraction_bar" -> "صورت (یا جمع مثل 2+1)"
                                                    "clock" -> "ساعت (۱ تا ۱۲)"
                                                    "rectangle" -> "طول"
                                                    "square" -> "طول ضلع"
                                                    "triangle" -> "قاعده"
                                                    "circle" -> "شعاع"
                                                    else -> "پارامتر اول"
                                                }
                                            )
                                        },
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    if (block.shapeKind != "square" && block.shapeKind != "circle") {
                                        OutlinedTextField(
                                            value = block.shapeParam2,
                                            onValueChange = { onTextChange(block.copy(shapeParam2 = it)) },
                                            label = {
                                                Text(
                                                    when (block.shapeKind) {
                                                        "fraction_bar" -> "مخرج کسر"
                                                        "clock" -> "دقیقه (۰ تا ۵۹)"
                                                        "rectangle" -> "عرض"
                                                        "triangle" -> "ارتفاع (اختیاری)"
                                                        else -> "پارامتر دوم"
                                                    }
                                                )
                                            },
                                            colors = fieldColors,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // قالب‌بندی متن بلوک
                        HorizontalDivider(color = MoalemYarColors.DividerGold.copy(alpha = 0.4f))
                        val fmt = block.format
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("اندازه فونت: ${fmt.fontSizeSp.toInt().toPersianDigits()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                            Row {
                                FilterChip(
                                    selected = fmt.bold,
                                    onClick = { onStructuralChange(block.copy(format = fmt.copy(bold = !fmt.bold))) },
                                    label = { Icon(Icons.Default.FormatBold, contentDescription = "ضخیم", modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                FilterChip(
                                    selected = fmt.italic,
                                    onClick = { onStructuralChange(block.copy(format = fmt.copy(italic = !fmt.italic))) },
                                    label = { Icon(Icons.Default.FormatItalic, contentDescription = "مورب", modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Slider(
                            value = fmt.fontSizeSp.coerceIn(8.5f, 22f),
                            onValueChange = { onTextChange(block.copy(format = fmt.copy(fontSizeSp = it))) },
                            valueRange = 8.5f..22f,
                            colors = SliderDefaults.colors(
                                thumbColor = MoalemYarColors.Emerald,
                                activeTrackColor = MoalemYarColors.Emerald
                            )
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StudioTextAlign.entries.forEach { al ->
                                FilterChip(
                                    selected = fmt.align == al,
                                    onClick = { onStructuralChange(block.copy(format = fmt.copy(align = al))) },
                                    label = { Text(al.persianLabel, fontSize = 10.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MoalemYarColors.Emerald,
                                        selectedLabelColor = MoalemYarColors.GoldLight
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            StudioTextDirection.entries.forEach { dir ->
                                FilterChip(
                                    selected = fmt.direction == dir,
                                    onClick = { onStructuralChange(block.copy(format = fmt.copy(direction = dir))) },
                                    label = { Text(dir.persianLabel, fontSize = 10.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MoalemYarColors.Gold,
                                        selectedLabelColor = MoalemYarColors.ForestDeep
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAssetLibrary) {
        StudioImageAssetPickerDialog(
            onDismiss = { showAssetLibrary = false },
            onSelect = { asset ->
                imageError = null
                onStructuralChange(block.copy(imageAssetId = asset.id, imagePath = asset.filePath))
                showAssetLibrary = false
            }
        )
    }

    if (showTableDialog) {
        StudioInlineTableEditorDialog(
            initialTable = block.tableData ?: EducationalTableData(rows = 3, cols = 3),
            onDismiss = { showTableDialog = false },
            onSave = { updatedTable ->
                onStructuralChange(block.copy(tableData = updatedTable))
                showTableDialog = false
            }
        )
    }
}
