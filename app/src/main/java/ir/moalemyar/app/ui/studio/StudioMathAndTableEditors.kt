package ir.moalemyar.app.ui.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.EducationalTableData
import ir.moalemyar.app.data.local.EducationalTableType
import ir.moalemyar.app.data.local.MathExerciseType
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioGeneratorsAndValidation
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioTextAlign
import ir.moalemyar.app.data.local.TableCellData
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioMathEditorSection(
    payload: StudioPayload.WorksheetPayload,
    onUpdate: (StudioPayload.WorksheetPayload) -> Unit,
    onTextUpdate: (StudioPayload.WorksheetPayload) -> Unit = onUpdate
) {
    val config = payload.mathConfig
    val blocks = payload.blocks
    val fieldColors = lightCardFieldColors()
    val mathSymbols = listOf("+", "−", "×", "÷", "=", "<", ">", "≤", "≥", "⬜", "⁄", "°", "٪")
    var selectedBlockId by remember(blocks.firstOrNull()?.id) { mutableStateOf(blocks.firstOrNull()?.id) }
    var feedback by remember { mutableStateOf<String?>(null) }
    // null = closed, false = generate with current seed, true = shuffle with new seed
    var pendingGenerateShuffle by remember { mutableStateOf<Boolean?>(null) }

    var countText by remember(config.count) { mutableStateOf(config.count.toString()) }
    var minText by remember(config.minValue) { mutableStateOf(config.minValue.toString()) }
    var maxText by remember(config.maxValue) { mutableStateOf(config.maxValue.toString()) }

    fun executeGenerate(shuffle: Boolean, append: Boolean) {
        val nextConfig = if (shuffle) {
            config.copy(seed = config.seed + 137L + (System.currentTimeMillis() % 97L))
        } else {
            config
        }
        val raw = StudioGeneratorsAndValidation.generateMathBlocks(nextConfig)
        val generated = if (append) {
            val stamp = System.nanoTime()
            raw.mapIndexed { i, b -> b.copy(id = "${b.id}_app_${stamp}_$i") }
        } else {
            raw
        }
        val finalBlocks = if (append) blocks + generated else generated
        selectedBlockId = generated.firstOrNull()?.id ?: selectedBlockId
        onUpdate(payload.copy(blocks = finalBlocks, mathConfig = nextConfig))
        feedback = when {
            append -> "${generated.size.toPersianDigits()} تمرین جدید به انتها افزوده شد."
            shuffle -> "مجموعه جدید با اعداد تصادفی متفاوت ساخته شد."
            else -> "${generated.size.toPersianDigits()} تمرین با چیدمان فعلی تولید شد."
        }
    }

    val totalPoints = remember(blocks) { blocks.sumOf { it.points.toDouble() }.toFloat() }
    val totalPointsLabel = remember(totalPoints) {
        if (totalPoints % 1f == 0f) totalPoints.toInt().toPersianDigits()
        else String.format(java.util.Locale.US, "%.1f", totalPoints).replace('.', '٫').toPersianDigits()
    }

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
                    Text(
                        text = "تنظیمات تولید قطعی تمرین ریاضی",
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )

                    EditableDropdownField(
                        value = config.exerciseType.persianLabel,
                        onValueChange = { label ->
                            MathExerciseType.entries.firstOrNull { it.persianLabel == label }?.let { t ->
                                onUpdate(payload.copy(mathConfig = config.copy(exerciseType = t)))
                            }
                        },
                        label = "نوع تمرین ریاضی",
                        options = MathExerciseType.entries.map { it.persianLabel },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = countText,
                            onValueChange = {
                                countText = it.filter(Char::isDigit)
                                val v = countText.toIntOrNull()?.coerceIn(1, 30)
                                if (v != null) onTextUpdate(payload.copy(mathConfig = config.copy(count = v)))
                            },
                            label = { Text("تعداد") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minText,
                            onValueChange = {
                                minText = it.filter { ch -> ch.isDigit() || ch == '-' }
                                val v = minText.toIntOrNull()
                                if (v != null) onTextUpdate(payload.copy(mathConfig = config.copy(minValue = v)))
                            },
                            label = { Text("حداقل") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxText,
                            onValueChange = {
                                maxText = it.filter { ch -> ch.isDigit() || ch == '-' }
                                val v = maxText.toIntOrNull()
                                if (v != null) onTextUpdate(payload.copy(mathConfig = config.copy(maxValue = v)))
                            },
                            label = { Text("حداکثر") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // تنظیمات تکمیلی متناسب با نوع تمرین
                    if (config.exerciseType == MathExerciseType.ADDITION) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.Center) {
                            Text("تعداد جمله‌های جمع:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep, modifier = Modifier.align(Alignment.CenterVertically))
                            listOf(2, 3, 4).forEach { ops ->
                                FilterChip(
                                    selected = config.operandsCount == ops,
                                    onClick = { onUpdate(payload.copy(mathConfig = config.copy(operandsCount = ops))) },
                                    label = { Text("${ops.toPersianDigits()} عدد") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MoalemYarColors.Emerald,
                                        selectedLabelColor = MoalemYarColors.GoldLight
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (config.exerciseType == MathExerciseType.FRACTIONS) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("حداکثر مخرج:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep, modifier = Modifier.align(Alignment.CenterVertically))
                            listOf(4, 6, 8, 10, 12).forEach { den ->
                                FilterChip(
                                    selected = config.denominatorMax == den,
                                    onClick = { onUpdate(payload.copy(mathConfig = config.copy(denominatorMax = den))) },
                                    label = { Text(den.toPersianDigits()) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MoalemYarColors.Emerald,
                                        selectedLabelColor = MoalemYarColors.GoldLight
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (config.exerciseType == MathExerciseType.DIVISION) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مجاز بودن باقی‌مانده در تقسیم", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = config.allowRemainder,
                                onCheckedChange = { onUpdate(payload.copy(mathConfig = config.copy(allowRemainder = it))) },
                                colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                            )
                        }
                    }

                    if (config.exerciseType == MathExerciseType.SUBTRACTION) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مجاز بودن پاسخ منفی", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = config.allowNegative,
                                onCheckedChange = { onUpdate(payload.copy(mathConfig = config.copy(allowNegative = it))) },
                                colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نمایش شکل و دیاگرام هندسی/کسر", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = config.includeVectorDiagram,
                            onCheckedChange = { onUpdate(payload.copy(mathConfig = config.copy(includeVectorDiagram = it))) },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (blocks.isNotEmpty()) pendingGenerateShuffle = false
                                else executeGenerate(shuffle = false, append = false)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("تولید تمرین‌ها", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                if (blocks.isNotEmpty()) pendingGenerateShuffle = true
                                else executeGenerate(shuffle = true, append = false)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.ForestDeep)
                            Spacer(Modifier.size(4.dp))
                            Text("چیدمان تازه", fontSize = 11.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        }
                    }

                    feedback?.let {
                        Text(it, color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // نوار ابزار درج سریع نمادهای ریاضی (فعال روی بلوک انتخاب‌شده)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.92f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val activeIdx = blocks.indexOfFirst { it.id == selectedBlockId }
                    Text(
                        text = if (activeIdx >= 0) {
                            "نمادهای سریع (درج در سؤال ${(activeIdx + 1).toPersianDigits()}):"
                        } else {
                            "نمادهای سریع (ایجاد سؤال ریاضی جدید با نماد):"
                        },
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(mathSymbols) { sym ->
                            Surface(
                                onClick = {
                                    val idx = blocks.indexOfFirst { it.id == selectedBlockId }
                                    if (idx >= 0) {
                                        val target = blocks[idx]
                                        val nextBlocks = blocks.toMutableList().apply {
                                            set(idx, target.copy(text = target.text + " $sym "))
                                        }
                                        onUpdate(payload.copy(blocks = nextBlocks))
                                        feedback = "نماد «$sym» به سؤال ${(idx + 1).toPersianDigits()} اضافه شد."
                                    } else {
                                        val created = StudioBlock(
                                            id = "math_${System.nanoTime()}",
                                            type = StudioBlockType.MATH_EXPRESSION,
                                            text = "محاسبه کنید: $sym"
                                        )
                                        selectedBlockId = created.id
                                        onUpdate(payload.copy(blocks = blocks + created))
                                        feedback = "یک سؤال جدید با نماد «$sym» افزوده شد."
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MoalemYarColors.Emerald,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(sym, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // فهرست قابل ویرایش تمرین‌های تولیدشده
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "تمرین‌های تولیدشده (${blocks.size.toPersianDigits()} سؤال):",
                        color = MoalemYarColors.Ivory,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (blocks.isNotEmpty()) {
                        Text(
                            "جمع بارم کل: $totalPointsLabel نمره",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp
                        )
                    }
                }
                TextButton(
                    onClick = {
                        val added = StudioBlock(
                            id = "math_custom_${System.nanoTime()}",
                            type = StudioBlockType.MATH_EXPRESSION,
                            text = "تمرین دستی: "
                        )
                        selectedBlockId = added.id
                        onUpdate(payload.copy(blocks = blocks + added))
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                    Text("افزودن سؤال دستی", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (blocks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Text(
                        "هنوز تمرینی تولید نشده است. دکمه «تولید تمرین‌ها» را بزنید تا سؤالات همراه با پاسخ‌نامه و شکل‌ها ساخته شوند.",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(blocks, key = { _, b -> b.id }) { idx, block ->
                val isSelected = block.id == selectedBlockId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 2.dp else 0.dp,
                            color = if (isSelected) MoalemYarColors.Gold else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { selectedBlockId = block.id },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "سؤال ${(idx + 1).toPersianDigits()}" + if (isSelected) " (فعال برای درج نماد)" else "",
                                color = if (isSelected) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        val regen = StudioGeneratorsAndValidation.generateMathBlocks(
                                            config.copy(count = 1, seed = config.seed + System.nanoTime() % 10000L + idx)
                                        ).firstOrNull()
                                        if (regen != null) {
                                            val nextBlocks = blocks.toMutableList().apply {
                                                set(idx, regen.copy(id = block.id, points = block.points))
                                            }
                                            onUpdate(payload.copy(blocks = nextBlocks))
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "بازتولید این سؤال", tint = MoalemYarColors.Emerald, modifier = Modifier.size(18.dp))
                                }
                                if (idx > 0) {
                                    IconButton(
                                        onClick = {
                                            val nextBlocks = blocks.toMutableList().apply {
                                                val tmp = get(idx); set(idx, get(idx - 1)); set(idx - 1, tmp)
                                            }
                                            onUpdate(payload.copy(blocks = nextBlocks))
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "بالا", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < blocks.size - 1) {
                                    IconButton(
                                        onClick = {
                                            val nextBlocks = blocks.toMutableList().apply {
                                                val tmp = get(idx); set(idx, get(idx + 1)); set(idx + 1, tmp)
                                            }
                                            onUpdate(payload.copy(blocks = nextBlocks))
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "پایین", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val nextBlocks = blocks.toMutableList().apply { removeAt(idx) }
                                        onUpdate(payload.copy(blocks = nextBlocks))
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        OutlinedTextField(
                            value = block.text,
                            onValueChange = { txt ->
                                selectedBlockId = block.id
                                val nextBlocks = blocks.toMutableList().apply { set(idx, block.copy(text = txt)) }
                                onTextUpdate(payload.copy(blocks = nextBlocks))
                            },
                            label = { Text("صورت تمرین") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )

                        if (block.shapeKind in setOf("clock", "fraction_bar", "square", "rectangle", "triangle", "circle")) {
                            MathShapeMiniPreview(
                                shapeKind = block.shapeKind,
                                param1 = block.shapeParam1,
                                param2 = block.shapeParam2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(0.75.dp, MoalemYarColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = block.answerKey,
                                onValueChange = { ans ->
                                    val nextBlocks = blocks.toMutableList().apply { set(idx, block.copy(answerKey = ans)) }
                                    onTextUpdate(payload.copy(blocks = nextBlocks))
                                },
                                label = { Text("پاسخ") },
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            OutlinedTextField(
                                value = if (block.points % 1f == 0f) block.points.toInt().toString() else block.points.toString(),
                                onValueChange = { v ->
                                    val pts = v.replace('٫', '.').toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f
                                    val nextBlocks = blocks.toMutableList().apply { set(idx, block.copy(points = pts)) }
                                    onTextUpdate(payload.copy(blocks = nextBlocks))
                                },
                                label = { Text("امتیاز") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = fieldColors,
                                modifier = Modifier.width(88.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingGenerateShuffle?.let { isShuffle ->
        AlertDialog(
            onDismissRequest = { pendingGenerateShuffle = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text(if (isShuffle) "چیدمان تازه تمرین‌ها" else "تولید تمرین‌های جدید", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "در حال حاضر ${blocks.size.toPersianDigits()} تمرین در این برگه وجود دارد. می‌خواهید تمرین‌های جدید جایگزین شوند یا به انتهای فهرست اضافه گردند؟",
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            executeGenerate(shuffle = isShuffle, append = true)
                            pendingGenerateShuffle = null
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("افزودن به انتها", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            executeGenerate(shuffle = isShuffle, append = false)
                            pendingGenerateShuffle = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("جایگزینی همه", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingGenerateShuffle = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}

@Composable
private fun MathShapeMiniPreview(
    shapeKind: String,
    param1: String,
    param2: String,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.padding(8.dp)) {
        val strokeColor = Color(0xFF0B4F3F)
        val fillPrimary = Color(0xFF1F7A61).copy(alpha = 0.25f)
        val fillAccent = Color(0xFFD99B26).copy(alpha = 0.40f)
        val stroke = Stroke(width = 2.5f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val labelPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#0B4F3F")
            textSize = 24f
            textAlign = android.graphics.Paint.Align.CENTER
        }

        when (shapeKind) {
            "square" -> {
                val side = minOf(size.width, size.height) * 0.62f
                val left = cx - side / 2f
                val top = cy - side / 2f
                drawRect(fillPrimary, Offset(left, top), Size(side, side))
                drawRect(strokeColor, Offset(left, top), Size(side, side), style = stroke)
                if (param1.isNotBlank()) {
                    drawContext.canvas.nativeCanvas.drawText(param1.toPersianDigits(), cx, top + side + 20f, labelPaint)
                }
            }
            "rectangle" -> {
                val w = minOf(size.width * 0.68f, 220f)
                val h = minOf(size.height * 0.56f, 96f)
                val left = cx - w / 2f
                val top = cy - h / 2f
                drawRect(fillPrimary, Offset(left, top), Size(w, h))
                drawRect(strokeColor, Offset(left, top), Size(w, h), style = stroke)
                if (param1.isNotBlank()) {
                    drawContext.canvas.nativeCanvas.drawText(param1.toPersianDigits(), cx, top + h + 20f, labelPaint)
                }
                if (param2.isNotBlank()) {
                    drawContext.canvas.nativeCanvas.drawText(param2.toPersianDigits(), left - 22f, cy + 8f, labelPaint)
                }
            }
            "triangle" -> {
                val w = minOf(size.width * 0.62f, 180f)
                val h = minOf(size.height * 0.62f, 90f)
                val topY = cy - h / 2f
                val botY = cy + h / 2f
                val path = Path().apply {
                    moveTo(cx, topY)
                    lineTo(cx - w / 2f, botY)
                    lineTo(cx + w / 2f, botY)
                    close()
                }
                drawPath(path, fillPrimary)
                drawPath(path, strokeColor, style = stroke)
                if (param1.isNotBlank()) {
                    drawContext.canvas.nativeCanvas.drawText(param1.toPersianDigits(), cx, botY + 20f, labelPaint)
                }
            }
            "circle" -> {
                val r = minOf(size.width, size.height) * 0.36f
                drawCircle(fillPrimary, radius = r, center = Offset(cx, cy))
                drawCircle(strokeColor, radius = r, center = Offset(cx, cy), style = stroke)
                drawLine(strokeColor, Offset(cx, cy), Offset(cx + r, cy), strokeWidth = 2f)
                if (param1.isNotBlank()) {
                    drawContext.canvas.nativeCanvas.drawText("r=${param1.toPersianDigits()}", cx + r * 0.5f, cy - 8f, labelPaint)
                }
            }
            "fraction_bar" -> {
                val parts = param2.trim().toIntOrNull()?.coerceIn(2, 16) ?: 4
                val addNums = param1.split("+").mapNotNull { it.trim().toIntOrNull() }
                val n1 = (addNums.getOrNull(0) ?: 1).coerceIn(0, parts)
                val n2 = if (addNums.size >= 2) addNums[1].coerceIn(0, (parts - n1).coerceAtLeast(0)) else 0
                val barW = size.width * 0.78f
                val barH = minOf(size.height * 0.52f, 64f)
                val left = cx - barW / 2f
                val top = cy - barH / 2f
                val cellW = barW / parts
                for (i in 0 until parts) {
                    val x = left + i * cellW
                    val fill = when {
                        i < n1 -> Color(0xFF1F7A61).copy(alpha = 0.70f)
                        i < n1 + n2 -> Color(0xFFD99B26).copy(alpha = 0.78f)
                        else -> Color.White
                    }
                    drawRect(fill, Offset(x, top), Size(cellW, barH))
                    drawRect(strokeColor, Offset(x, top), Size(cellW, barH), style = Stroke(width = 1.6f))
                }
            }
            "clock" -> {
                val r = minOf(size.width, size.height) * 0.42f
                drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                drawCircle(strokeColor, radius = r, center = Offset(cx, cy), style = stroke)
                for (i in 0 until 12) {
                    val ang = (i * 30.0 - 90.0) * PI / 180.0
                    val inner = if (i % 3 == 0) r * 0.76f else r * 0.85f
                    drawLine(
                        strokeColor,
                        Offset(cx + (cos(ang) * inner).toFloat(), cy + (sin(ang) * inner).toFloat()),
                        Offset(cx + (cos(ang) * (r * 0.94f)).toFloat(), cy + (sin(ang) * (r * 0.94f)).toFloat()),
                        strokeWidth = if (i % 3 == 0) 2.5f else 1.5f
                    )
                }
                val numPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#0B4F3F")
                    textSize = (r * 0.30f).coerceIn(14f, 22f)
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                }
                drawContext.canvas.nativeCanvas.drawText("۱۲", cx, cy - r * 0.48f + numPaint.textSize * 0.3f, numPaint)
                drawContext.canvas.nativeCanvas.drawText("۶", cx, cy + r * 0.62f, numPaint)
                drawContext.canvas.nativeCanvas.drawText("۳", cx + r * 0.56f, cy + numPaint.textSize * 0.35f, numPaint)
                drawContext.canvas.nativeCanvas.drawText("۹", cx - r * 0.56f, cy + numPaint.textSize * 0.35f, numPaint)
                val h = param1.trim().toIntOrNull() ?: 3
                val m = param2.trim().toIntOrNull() ?: 0
                val hAng = (((h % 12) + m / 60f) * 30.0 - 90.0) * PI / 180.0
                val mAng = (m * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    strokeColor,
                    Offset(cx, cy),
                    Offset(cx + (cos(hAng) * r * 0.46f).toFloat(), cy + (sin(hAng) * r * 0.46f).toFloat()),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    Color(0xFFC0392B),
                    Offset(cx, cy),
                    Offset(cx + (cos(mAng) * r * 0.68f).toFloat(), cy + (sin(mAng) * r * 0.68f).toFloat()),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
                drawCircle(strokeColor, radius = 3.5f, center = Offset(cx, cy))
            }
        }
    }
}

private val tableBorderSwatches = listOf("#3D6053", "#004D40", "#1565C0", "#6A1B9A", "#D84315", "#212121")
private val tableCellBgSwatches = listOf("", "#E6F4EE", "#FFF3E0", "#E1F5FE", "#F3E5F5", "#FFFDE7")

private fun generateTablePreset(type: EducationalTableType): EducationalTableData {
    fun header(r: Int, c: Int, text: String) = TableCellData(r, c, text = text, isHeader = true, bold = true, bgColorHex = "#ECF4F0")
    fun cell(r: Int, c: Int, text: String = "") = TableCellData(r, c, text = text)
    return when (type) {
        EducationalTableType.TIMETABLE -> EducationalTableData(
            tableType = type, caption = "برنامه هفتگی کلاس", rows = 6, cols = 5,
            cells = listOf(
                header(0, 0, "روز"), header(0, 1, "زنگ ۱"), header(0, 2, "زنگ ۲"), header(0, 3, "زنگ ۳"), header(0, 4, "زنگ ۴"),
                cell(1, 0, "شنبه"), cell(2, 0, "یکشنبه"), cell(3, 0, "دوشنبه"), cell(4, 0, "سه‌شنبه"), cell(5, 0, "چهارشنبه")
            )
        )
        EducationalTableType.VOCABULARY -> EducationalTableData(
            tableType = type, caption = "جدول واژگان و معانی", rows = 6, cols = 3,
            cells = listOf(header(0, 0, "واژه"), header(0, 1, "معنی"), header(0, 2, "جمله نمونه"))
        )
        EducationalTableType.PROGRESS -> EducationalTableData(
            tableType = type, caption = "جدول پیگیری پیشرفت دانش‌آموز", rows = 6, cols = 4,
            cells = listOf(header(0, 0, "نام مهارت"), header(0, 1, "آغاز"), header(0, 2, "در حال رشد"), header(0, 3, "تسلط کامل"))
        )
        EducationalTableType.READING_TRACKING -> EducationalTableData(
            tableType = type, caption = "ثبت روان‌خوانی روزانه", rows = 7, cols = 4,
            cells = listOf(header(0, 0, "تاریخ"), header(0, 1, "عنوان متن"), header(0, 2, "مدت (دقیقه)"), header(0, 3, "امضای اولیا"))
        )
        EducationalTableType.EVALUATION_CHART -> EducationalTableData(
            tableType = type, caption = "چک‌لیست ارزشیابی توصیفی", rows = 6, cols = 5,
            cells = listOf(header(0, 0, "معیار"), header(0, 1, "خیلی خوب"), header(0, 2, "خوب"), header(0, 3, "قابل قبول"), header(0, 4, "نیاز به تلاش"))
        )
        EducationalTableType.CLASSIFICATION -> EducationalTableData(
            tableType = type, caption = "جدول طبقه‌بندی مفاهیم", rows = 5, cols = 3,
            cells = listOf(header(0, 0, "دسته اول"), header(0, 1, "دسته دوم"), header(0, 2, "دسته سوم"))
        )
        EducationalTableType.NUMBER_CHART -> EducationalTableData(
            tableType = type, caption = "جدول اعداد", rows = 5, cols = 5,
            cells = (0 until 5).flatMap { r -> (0 until 5).map { c -> cell(r, c, ((r * 5 + c + 1)).toPersianDigits()) } }
        )
        EducationalTableType.STUDENT_PRACTICE -> EducationalTableData(
            tableType = type, caption = "برگه تمرین جدولی دانش‌آموز", rows = 5, cols = 4,
            cells = listOf(header(0, 0, "ردیف"), header(0, 1, "موضوع"), header(0, 2, "پاسخ"), header(0, 3, "نتیجه"))
        )
        EducationalTableType.COMPARISON -> EducationalTableData(
            tableType = type, caption = "جدول مقایسه", rows = 5, cols = 3,
            cells = listOf(header(0, 0, "ویژگی"), header(0, 1, "مورد اول"), header(0, 2, "مورد دوم"))
        )
        EducationalTableType.BLANK -> EducationalTableData(tableType = type, caption = "", rows = 4, cols = 3)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioTableEditorSection(
    payload: StudioPayload.TablePayload,
    onUpdate: (StudioPayload.TablePayload) -> Unit,
    onTextUpdate: (StudioPayload.TablePayload) -> Unit = onUpdate
) {
    val table = payload.table
    val fieldColors = lightCardFieldColors()
    var rowsText by remember(table.rows) { mutableStateOf(table.rows.toString()) }
    var colsText by remember(table.cols) { mutableStateOf(table.cols.toString()) }
    var selectedCellKey by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var pendingResize by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var csvDraft by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val hasHeaderRow = (0 until table.cols).all { c -> table.cellAt(0, c)?.isHeader == true }

    fun applyResize(nextRows: Int, nextCols: Int) {
        val safeRows = nextRows.coerceIn(1, 30)
        val safeCols = nextCols.coerceIn(1, 12)
        val nextHeights = List(safeRows) { i -> table.rowHeightsPt.getOrElse(i) { 30f } }
        val nextWeights = List(safeCols) { i -> table.columnWeights.getOrElse(i) { 1f } }
        val keptCells = table.cells
            .filter { it.row < safeRows && it.col < safeCols }
            .map {
                it.copy(
                    colSpan = it.colSpan.coerceAtMost(safeCols - it.col),
                    rowSpan = it.rowSpan.coerceAtMost(safeRows - it.row)
                )
            }
        rowsText = safeRows.toString()
        colsText = safeCols.toString()
        selectedCellKey = selectedCellKey?.takeIf { it.first < safeRows && it.second < safeCols }
        onUpdate(
            StudioPayload.TablePayload(
                table.copy(
                    rows = safeRows,
                    cols = safeCols,
                    rowHeightsPt = nextHeights,
                    columnWeights = nextWeights,
                    cells = keptCells
                )
            )
        )
    }

    fun requestResize(nextRows: Int, nextCols: Int) {
        val losingData = table.cells.any { (it.row >= nextRows || it.col >= nextCols) && it.text.isNotBlank() }
        if (losingData) {
            pendingResize = nextRows to nextCols
        } else {
            applyResize(nextRows, nextCols)
        }
    }

    fun insertRowBelow(afterRow: Int) {
        if (table.rows >= 30) return
        val shiftedCells = table.cells.map { if (it.row > afterRow) it.copy(row = it.row + 1) else it }
        val nextHeights = table.rowHeightsPt.toMutableList().apply {
            while (size < table.rows) add(30f)
            add((afterRow + 1).coerceAtMost(size), 30f)
        }
        onUpdate(StudioPayload.TablePayload(table.copy(rows = table.rows + 1, rowHeightsPt = nextHeights, cells = shiftedCells)))
    }

    fun deleteRow(rowIdx: Int) {
        if (table.rows <= 1) return
        val updatedCells = table.cells
            .filterNot { it.row == rowIdx }
            .map { if (it.row > rowIdx) it.copy(row = it.row - 1) else it }
            .map { it.copy(rowSpan = it.rowSpan.coerceAtMost((table.rows - 1) - it.row)) }
        val nextHeights = table.rowHeightsPt.toMutableList().apply {
            while (size < table.rows) add(30f)
            if (rowIdx in indices) removeAt(rowIdx)
        }
        selectedCellKey = null
        onUpdate(StudioPayload.TablePayload(table.copy(rows = table.rows - 1, rowHeightsPt = nextHeights, cells = updatedCells)))
    }

    fun moveRow(fromIdx: Int, toIdx: Int) {
        if (toIdx !in 0 until table.rows || fromIdx == toIdx) return
        val swappedCells = table.cells.map {
            when (it.row) {
                fromIdx -> it.copy(row = toIdx)
                toIdx -> it.copy(row = fromIdx)
                else -> it
            }
        }
        val nextHeights = table.rowHeightsPt.toMutableList().apply {
            while (size < table.rows) add(30f)
            val tmp = get(fromIdx); set(fromIdx, get(toIdx)); set(toIdx, tmp)
        }
        onUpdate(StudioPayload.TablePayload(table.copy(rowHeightsPt = nextHeights, cells = swappedCells)))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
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
                    Text("تنظیمات ساختار جدول آموزشی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = table.tableType.persianLabel,
                        onValueChange = { label ->
                            EducationalTableType.entries.firstOrNull { it.persianLabel == label }?.let { t ->
                                onUpdate(StudioPayload.TablePayload(table.copy(tableType = t)))
                            }
                        },
                        label = "نوع جدول",
                        options = EducationalTableType.entries.map { it.persianLabel },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    OutlinedButton(
                        onClick = { onUpdate(StudioPayload.TablePayload(generateTablePreset(table.tableType))) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.Emerald)
                        Spacer(Modifier.width(6.dp))
                        Text("اعمال چیدمان پیشنهادی برای «${table.tableType.persianLabel}»", fontSize = 11.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { csvDraft = ""; showCsvDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("واردکردن CSV", fontSize = 11.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("پاک‌سازی متن‌ها", fontSize = 11.sp, color = Color(0xFF9E2A2B), fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedTextField(
                        value = table.caption,
                        onValueChange = { onTextUpdate(StudioPayload.TablePayload(table.copy(caption = it))) },
                        label = { Text("عنوان / شرح بالای جدول") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rowsText,
                            onValueChange = { r ->
                                rowsText = r.filter(Char::isDigit)
                                val n = rowsText.toIntOrNull()?.coerceIn(1, 30) ?: return@OutlinedTextField
                                requestResize(n, table.cols)
                            },
                            label = { Text("تعداد ردیف") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = colsText,
                            onValueChange = { c ->
                                colsText = c.filter(Char::isDigit)
                                val n = colsText.toIntOrNull()?.coerceIn(1, 12) ?: return@OutlinedTextField
                                requestResize(table.rows, n)
                            },
                            label = { Text("تعداد ستون") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // تنظیم وزن عرض ستون‌ها
                    Text("عرض نسبی ستون‌ها:", fontSize = 11.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until table.cols) {
                            val w = table.columnWeights.getOrElse(c) { 1f }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(0.75.dp, Color.LightGray, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("ستون ${(c + 1).toPersianDigits()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(0.7f to "باریک", 1.0f to "معمولی", 1.8f to "عریض").forEach { (wt, lbl) ->
                                        val sel = kotlin.math.abs(w - wt) < 0.15f
                                        FilterChip(
                                            selected = sel,
                                            onClick = {
                                                val nextW = List(table.cols) { i ->
                                                    if (i == c) wt else table.columnWeights.getOrElse(i) { 1f }
                                                }
                                                onUpdate(StudioPayload.TablePayload(table.copy(columnWeights = nextW)))
                                            },
                                            label = { Text(lbl, fontSize = 9.5.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // پیش‌نمایش زنده مینیاتوری جدول
                    Text("پیش‌نمایش سریع ساختار جدول:", fontSize = 11.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                    StudioTableMiniPreview(table = table)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ردیف اول به عنوان سرستون", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = hasHeaderRow,
                            onCheckedChange = { makeHeader ->
                                val updated = table.cells.toMutableList()
                                for (c in 0 until table.cols) {
                                    val idx = updated.indexOfFirst { it.row == 0 && it.col == c }
                                    if (idx >= 0) {
                                        updated[idx] = updated[idx].copy(isHeader = makeHeader, bold = makeHeader || updated[idx].bold)
                                    } else if (makeHeader) {
                                        updated += TableCellData(0, c, isHeader = true, bold = true)
                                    }
                                }
                                onUpdate(StudioPayload.TablePayload(table.copy(cells = updated)))
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("چیدمان راست‌به‌چپ (فارسی)", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = table.rtlLayout,
                            onCheckedChange = { onUpdate(StudioPayload.TablePayload(table.copy(rtlLayout = it))) },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }

                    Text("رنگ خطوط جدول:", fontSize = 11.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tableBorderSwatches.forEach { hex ->
                            val selected = table.borderColorHex.equals(hex, ignoreCase = true)
                            Surface(
                                onClick = { onUpdate(StudioPayload.TablePayload(table.copy(borderColorHex = hex))) },
                                shape = CircleShape,
                                color = parseStudioHexColor(hex),
                                modifier = Modifier
                                    .size(48.dp)
                                    .padding(6.dp)
                                    .border(if (selected) 2.5.dp else 1.dp, if (selected) MoalemYarColors.Gold else Color.LightGray, CircleShape)
                            ) {
                                if (selected) Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Check, contentDescription = "انتخاب شده", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                "ویرایش سلول‌ها (برای رنگ، ضخامت و ادغام روی دکمه تنظیمات سلول بزنید):",
                color = MoalemYarColors.Ivory,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp
            )
        }

        items(table.rows) { r ->
            val currentRowH = table.rowHeightsPt.getOrElse(r) { 30f }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (r == 0 && hasHeaderRow) "ردیف ۱ (سرستون)" else "ردیف ${(r + 1).toPersianDigits()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MoalemYarColors.ForestDeep
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { insertRowBelow(r) }) {
                                Icon(Icons.Default.Add, contentDescription = "درج ردیف پایین", tint = MoalemYarColors.Emerald, modifier = Modifier.size(18.dp))
                            }
                            if (r > 0) {
                                IconButton(onClick = { moveRow(r, r - 1) }) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال ردیف بالا", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (r < table.rows - 1) {
                                IconButton(onClick = { moveRow(r, r + 1) }) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال ردیف پایین", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (table.rows > 1) {
                                IconButton(onClick = { deleteRow(r) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف ردیف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ارتفاع:", fontSize = 10.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.SemiBold)
                        listOf(24f to "کوتاه", 30f to "معمولی", 44f to "بلند").forEach { (hPt, lbl) ->
                            val sel = kotlin.math.abs(currentRowH - hPt) < 3f
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    val nextH = List(table.rows) { i ->
                                        if (i == r) hPt else table.rowHeightsPt.getOrElse(i) { 30f }
                                    }
                                    onUpdate(StudioPayload.TablePayload(table.copy(rowHeightsPt = nextH)))
                                },
                                label = { Text(lbl, fontSize = 9.5.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until table.cols) {
                            val covering = table.coveringCell(r, c)
                            val isCovered = covering != null && (covering.row != r || covering.col != c)
                            if (isCovered) {
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFE9EEEB))
                                        .border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "ادغام‌شده با\nستون ${(covering.col + 1).toPersianDigits()}",
                                        fontSize = 10.sp,
                                        color = Color(0xFF5A6E69),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                val cell = table.cellAt(r, c) ?: TableCellData(r, c)
                                val isStyling = selectedCellKey == (r to c)
                                Column(
                                    modifier = Modifier
                                        .width(150.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (cell.bgColorHex.isNotBlank()) parseStudioHexColor(cell.bgColorHex, Color.White) else Color.White)
                                        .border(if (isStyling) 1.5.dp else 0.5.dp, if (isStyling) MoalemYarColors.Emerald else Color.LightGray, RoundedCornerShape(10.dp))
                                        .padding(4.dp)
                                ) {
                                    OutlinedTextField(
                                        value = cell.text,
                                        onValueChange = { txt ->
                                            val nextCells = table.cells.filterNot { it.row == r && it.col == c } + cell.copy(text = txt)
                                            onTextUpdate(StudioPayload.TablePayload(table.copy(cells = nextCells)))
                                        },
                                        label = { Text("ستون ${(c + 1).toPersianDigits()}") },
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    TextButton(
                                        onClick = { selectedCellKey = if (isStyling) null else (r to c) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp), tint = MoalemYarColors.Emerald)
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isStyling) "بستن ظاهر" else "ظاهر سلول", fontSize = 10.sp, color = MoalemYarColors.Emerald)
                                    }
                                }
                            }
                        }
                    }

                    // نوار ویرایش ظاهر سلول انتخاب‌شده در همین ردیف
                    val activeKey = selectedCellKey
                    AnimatedVisibility(visible = activeKey != null && activeKey.first == r) {
                        if (activeKey != null && activeKey.first == r) {
                            val c = activeKey.second
                            val cell = table.cellAt(r, c) ?: TableCellData(r, c)
                            fun patchCell(updated: TableCellData) {
                                val nextCells = table.cells.filterNot { it.row == r && it.col == c } + updated
                                onUpdate(StudioPayload.TablePayload(table.copy(cells = nextCells)))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(1.dp, MoalemYarColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("تنظیمات سلول (ردیف ${(r + 1).toPersianDigits()}، ستون ${(c + 1).toPersianDigits()}):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilterChip(
                                        selected = cell.bold,
                                        onClick = { patchCell(cell.copy(bold = !cell.bold)) },
                                        label = { Icon(Icons.Default.FormatBold, contentDescription = "ضخیم", modifier = Modifier.size(16.dp)) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    StudioTextAlign.entries.forEach { al ->
                                        FilterChip(
                                            selected = cell.align == al,
                                            onClick = { patchCell(cell.copy(align = al)) },
                                            label = { Text(al.persianLabel, fontSize = 10.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                    val maxSpan = (table.cols - c).coerceAtLeast(1)
                                    if (maxSpan > 1) {
                                        TextButton(
                                            onClick = {
                                                val nextSpan = if (cell.colSpan >= maxSpan) 1 else cell.colSpan + 1
                                                patchCell(cell.copy(colSpan = nextSpan))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("عرض ادغامی: ${cell.colSpan.toPersianDigits()} ستون", fontSize = 10.5.sp, color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text("رنگ پس‌زمینه سلول:", fontSize = 10.5.sp, color = MoalemYarColors.ForestDeep)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tableCellBgSwatches.forEach { hex ->
                                        val sel = cell.bgColorHex.equals(hex, ignoreCase = true)
                                        Surface(
                                            onClick = { patchCell(cell.copy(bgColorHex = hex)) },
                                            shape = CircleShape,
                                            color = if (hex.isBlank()) Color.White else parseStudioHexColor(hex, Color.White),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .padding(8.dp)
                                                .border(if (sel) 2.5.dp else 1.dp, if (sel) MoalemYarColors.Emerald else Color.Gray, CircleShape)
                                        ) {
                                            if (hex.isBlank()) Box(contentAlignment = Alignment.Center) { Text("×", fontSize = 12.sp, color = Color.Gray) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingResize?.let { (targetR, targetC) ->
        AlertDialog(
            onDismissRequest = {
                rowsText = table.rows.toString()
                colsText = table.cols.toString()
                pendingResize = null
            },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("کاهش اندازه جدول", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    "با تغییر اندازه به ${targetR.toPersianDigits()} ردیف × ${targetC.toPersianDigits()} ستون، برخی سلول‌های دارای متن حذف می‌شوند. ادامه می‌دهید؟",
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        applyResize(targetR, targetC)
                        pendingResize = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بله، کوچک شود", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        rowsText = table.rows.toString()
                        colsText = table.cols.toString()
                        pendingResize = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("پاک‌سازی متن سلول‌ها", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = { Text("تمام نوشته‌های داخل سلول‌های جدول پاک شوند؟ ساختار و رنگ‌بندی حفظ می‌شود.", fontSize = 12.5.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdate(StudioPayload.TablePayload(table.copy(cells = table.cells.map { it.copy(text = "") })))
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("پاک شود", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (showCsvDialog) {
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("واردکردن داده از متن CSV / تب", fontWeight = FontWeight.Bold, fontSize = 14.5.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هر خط یک ردیف است؛ ستون‌ها را با ویرگول (، یا ,) یا تب جدا کنید.", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                    OutlinedTextField(
                        value = csvDraft,
                        onValueChange = { csvDraft = it },
                        minLines = 5,
                        maxLines = 9,
                        placeholder = { Text("روز,زنگ ۱,زنگ ۲\nشنبه,ریاضی,فارسی") },
                        colors = ir.moalemyar.app.ui.home.myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedRows = csvDraft.lines()
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .take(30)
                            .map { line ->
                                val sep = when {
                                    line.contains('\t') -> '\t'
                                    line.contains('،') -> '،'
                                    line.contains(';') -> ';'
                                    else -> ','
                                }
                                line.split(sep).map { it.trim() }.take(12)
                            }
                        if (parsedRows.isNotEmpty()) {
                            val rCount = parsedRows.size
                            val cCount = parsedRows.maxOf { it.size }.coerceAtLeast(1)
                            val newCells = mutableListOf<TableCellData>()
                            parsedRows.forEachIndexed { rIdx, cols ->
                                cols.forEachIndexed { cIdx, txt ->
                                    newCells += TableCellData(
                                        row = rIdx,
                                        col = cIdx,
                                        text = txt,
                                        isHeader = rIdx == 0,
                                        bold = rIdx == 0,
                                        bgColorHex = if (rIdx == 0) "#ECF4F0" else ""
                                    )
                                }
                            }
                            rowsText = rCount.toString()
                            colsText = cCount.toString()
                            onUpdate(
                                StudioPayload.TablePayload(
                                    table.copy(
                                        rows = rCount,
                                        cols = cCount,
                                        columnWeights = List(cCount) { 1f },
                                        rowHeightsPt = List(rCount) { 30f },
                                        cells = newCells
                                    )
                                )
                            )
                        }
                        showCsvDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("اعمال به جدول", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}

@Composable
private fun StudioTableMiniPreview(table: EducationalTableData) {
    val borderColor = parseStudioHexColor(table.borderColorHex, MoalemYarColors.Emerald)
    val previewRows = table.rows.coerceAtMost(8)
    val weights = List(table.cols) { i -> table.columnWeights.getOrElse(i) { 1f }.coerceAtLeast(0.4f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
    ) {
        for (r in 0 until previewRows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                var c = 0
                while (c < table.cols) {
                    val cell = table.cellAt(r, c)
                    val span = (cell?.colSpan ?: 1).coerceIn(1, table.cols - c)
                    val sumW = (c until c + span).sumOf { weights[it].toDouble() }.toFloat()
                    val bg = when {
                        cell?.bgColorHex?.isNotBlank() == true -> parseStudioHexColor(cell.bgColorHex, Color.White)
                        cell?.isHeader == true -> Color(0xFFECF4F0)
                        else -> Color.White
                    }
                    Box(
                        modifier = Modifier
                            .weight(sumW)
                            .height(22.dp)
                            .background(bg)
                            .border(0.4.dp, borderColor.copy(alpha = 0.6f))
                            .padding(horizontal = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cell?.text.orEmpty(),
                            fontSize = 8.5.sp,
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = if (cell?.bold == true || cell?.isHeader == true) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    c += span
                }
            }
        }
        if (table.rows > previewRows) {
            Text(
                text = "+ ${(table.rows - previewRows).toPersianDigits()} ردیف دیگر در خروجی PDF",
                fontSize = 9.sp,
                color = Color(0xFF5A6E69),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            )
        }
    }
}
