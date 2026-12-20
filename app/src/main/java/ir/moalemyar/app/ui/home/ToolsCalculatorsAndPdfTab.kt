package ir.moalemyar.app.ui.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun lightCardFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MoalemYarColors.Emerald,
    unfocusedBorderColor = MoalemYarColors.MutedInk.copy(alpha = 0.45f),
    focusedTextColor = MoalemYarColors.ForestDeep,
    unfocusedTextColor = MoalemYarColors.ForestDeep,
    focusedLabelColor = MoalemYarColors.Emerald,
    unfocusedLabelColor = MoalemYarColors.MutedInk
)

internal fun LazyListScope.toolsCalculatorsTabItems(defaultDateShamsi: String) {
    // ۱. محاسبه‌گر درصد، نمره از ۲۰ و معادل توصیفی
    item {
        var totalStr by remember { mutableStateOf("20") }
        var correctStr by remember { mutableStateOf("18") }
        var wrongStr by remember { mutableStateOf("0") }
        var negativeRule by remember { mutableStateOf(false) }

        val totalParsed = totalStr.toAsciiDigits().replace('٫', '.').toFloatOrNull()
        val correctParsed = correctStr.toAsciiDigits().replace('٫', '.').toFloatOrNull() ?: 0f
        val wrongParsed = wrongStr.toAsciiDigits().replace('٫', '.').toFloatOrNull() ?: 0f
        val validationError = when {
            totalParsed == null || totalParsed <= 0f -> "تعداد کل سؤال‌ها باید عددی بزرگ‌تر از صفر باشد."
            correctParsed < 0f || wrongParsed < 0f -> "تعداد درست و نادرست نمی‌تواند منفی باشد."
            correctParsed + wrongParsed > totalParsed -> "مجموع درست و نادرست نمی‌تواند از کل سؤال‌ها بیشتر باشد."
            else -> null
        }

        val total = (totalParsed ?: 1f).coerceAtLeast(1f)
        val unanswered = (total - correctParsed - wrongParsed).coerceAtLeast(0f)
        val rawPct = if (negativeRule) ((correctParsed * 3f - wrongParsed) / (total * 3f)) * 100f else (correctParsed / total) * 100f
        val clampedPct = rawPct.coerceIn(0f, 100f)
        val outOf20 = clampedPct / 5f
        val descLevel = when {
            clampedPct >= 85f -> "خیلی خوب"
            clampedPct >= 70f -> "خوب"
            clampedPct >= 50f -> "قابل قبول"
            else -> "نیاز به تلاش بیشتر"
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "محاسبه درصد، نمره و سطح توصیفی",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalStr.toPersianDigits(),
                        onValueChange = { totalStr = it.toAsciiDigits() },
                        label = { Text("کل سؤال") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = lightCardFieldColors(),
                        modifier = Modifier.weight(1f).testTag("tools_pct_total")
                    )
                    OutlinedTextField(
                        value = correctStr.toPersianDigits(),
                        onValueChange = { correctStr = it.toAsciiDigits() },
                        label = { Text("درست") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = lightCardFieldColors(),
                        modifier = Modifier.weight(1f).testTag("tools_pct_correct")
                    )
                    OutlinedTextField(
                        value = wrongStr.toPersianDigits(),
                        onValueChange = { wrongStr = it.toAsciiDigits() },
                        label = { Text("نادرست") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = lightCardFieldColors(),
                        modifier = Modifier.weight(1f).testTag("tools_pct_wrong")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("محاسبه نمره منفی (۳ به ۱)", color = MoalemYarColors.ForestDeep, fontSize = 12.sp)
                    Switch(
                        checked = negativeRule,
                        onCheckedChange = { negativeRule = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald)
                    )
                }
                if (validationError != null) {
                    Text(
                        text = validationError,
                        color = Color(0xFF9E2A2B),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF9E2A2B).copy(alpha = 0.1f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                } else {
                    val unansweredText = if (unanswered % 1f == 0f) unanswered.toInt().toPersianDigits()
                    else ((unanswered * 10).roundToInt() / 10f).toString().toPersianDigits()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(MoalemYarColors.Emerald)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "درصد: ${((clampedPct * 10).roundToInt() / 10f).toString().toPersianDigits()}٪",
                                color = MoalemYarColors.GoldLight,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Text(
                                "از ۲۰: ${((outOf20 * 100).roundToInt() / 100f).toString().toPersianDigits()}  •  نزده: $unansweredText",
                                color = MoalemYarColors.OnDark,
                                fontSize = 11.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.ForestDeep)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(descLevel, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                    }
                    Text(
                        "آستانه توصیفی: ≥۸۵٪ خیلی خوب • ≥۷۰٪ خوب • ≥۵۰٪ قابل قبول",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }

    // ۲. میانگین سریع نمرات کلاس
    item {
        var scoresInput by remember { mutableStateOf("") }
        val parsedScores = remember(scoresInput) {
            scoresInput
                .toAsciiDigits()
                .replace('٫', '.')
                .split(Regex("[,،;؛\\s\\n]+"))
                .mapNotNull { it.trim().takeIf { t -> t.isNotEmpty() }?.toFloatOrNull() }
                .filter { it >= 0f }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "میانگین سریع نمرات",
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    if (scoresInput.isNotBlank()) {
                        OutlinedButton(
                            onClick = { scoresInput = "" },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("پاک کردن", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = scoresInput.toPersianDigits(),
                    onValueChange = { scoresInput = it.toAsciiDigits() },
                    label = { Text("نمرات (با فاصله یا ویرگول جدا کنید)") },
                    placeholder = { Text("مثلاً ۱۸، ۱۹.۵، ۱۶، ۲۰") },
                    minLines = 2,
                    colors = lightCardFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tools_avg_input")
                )
                if (parsedScores.isNotEmpty()) {
                    val avg = parsedScores.average().toFloat()
                    val minS = parsedScores.minOrNull() ?: 0f
                    val maxS = parsedScores.maxOrNull() ?: 0f
                    fun fmtScore(v: Float): String = if (v % 1f == 0f) v.toInt().toPersianDigits()
                    else ((v * 100).roundToInt() / 100f).toString().toPersianDigits()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("تعداد", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                            Text(parsedScores.size.toPersianDigits(), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("میانگین", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                            Text(fmtScore(avg), color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("کمترین", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                            Text(fmtScore(minS), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("بیشترین", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                            Text(fmtScore(maxS), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                } else {
                    Text(
                        "برای محاسبه فوری میانگین، حداقل یک نمره وارد کنید.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // ۳. ماشین‌حساب معلم
    item {
        var expr by remember { mutableStateOf("0") }
        var acc by remember { mutableStateOf<Double?>(null) }
        var op by remember { mutableStateOf<Char?>(null) }
        var freshInput by remember { mutableStateOf(true) }
        var hasError by remember { mutableStateOf(false) }

        fun fmt(v: Double): String {
            if (v.isNaN() || v.isInfinite()) return "خطا"
            return if (v % 1.0 == 0.0 && abs(v) < 1e14) v.toLong().toString()
            else "%.4f".format(v).trimEnd('0').trimEnd('.')
        }

        fun compute(a: Double, b: Double, operator: Char): Double? = when (operator) {
            '+' -> a + b
            '-' -> a - b
            '×' -> a * b
            '÷' -> if (b == 0.0) null else a / b
            else -> b
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ماشین‌حساب سریع معلم", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (acc != null && op != null && !hasError) {
                        Text(
                            "${fmt(acc!!)} $op".toPersianDigits(),
                            color = MoalemYarColors.Ivory.copy(alpha = 0.7f),
                            fontSize = 11.5.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Emerald.copy(alpha = 0.45f))
                        .horizontalScroll(rememberScrollState(), reverseScrolling = true)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = if (hasError) "خطا: تقسیم بر صفر" else expr.toPersianDigits(),
                        color = if (hasError) MoalemYarColors.Gold else MoalemYarColors.OnDark,
                        fontSize = if (hasError) 18.sp else 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("tools_calc_display")
                    )
                }
                val rows = listOf(
                    listOf("C", "⌫", "÷", "×"),
                    listOf("7", "8", "9", "-"),
                    listOf("4", "5", "6", "+"),
                    listOf("1", "2", "3", "="),
                    listOf("0", "00", ".", "٪")
                )
                rows.forEach { rowKeys ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowKeys.forEach { key ->
                            val isOp = key in setOf("÷", "×", "-", "+", "=", "C", "⌫", "٪")
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        when {
                                            key == "=" -> MoalemYarColors.Gold
                                            isOp -> MoalemYarColors.Emerald
                                            else -> MoalemYarColors.Forest
                                        }
                                    )
                                    .clickable {
                                        if (hasError && key != "C") {
                                            expr = "0"; acc = null; op = null; freshInput = true; hasError = false
                                        }
                                        when (key) {
                                            "C" -> { expr = "0"; acc = null; op = null; freshInput = true; hasError = false }
                                            "⌫" -> {
                                                expr = if (freshInput || expr.length <= 1) "0" else expr.dropLast(1)
                                            }
                                            "٪" -> {
                                                val cur = expr.toDoubleOrNull() ?: 0.0
                                                val pct = if (acc != null && (op == '+' || op == '-')) acc!! * (cur / 100.0) else cur / 100.0
                                                expr = fmt(pct)
                                                freshInput = false
                                            }
                                            "÷", "×", "-", "+" -> {
                                                val cur = expr.toDoubleOrNull() ?: 0.0
                                                if (acc != null && op != null && !freshInput) {
                                                    val res = compute(acc!!, cur, op!!)
                                                    if (res == null) {
                                                        hasError = true; acc = null; op = null; freshInput = true
                                                    } else {
                                                        acc = res; expr = fmt(res); op = key.first(); freshInput = true
                                                    }
                                                } else {
                                                    acc = cur; expr = fmt(cur); op = key.first(); freshInput = true
                                                }
                                            }
                                            "=" -> {
                                                val cur = expr.toDoubleOrNull() ?: 0.0
                                                if (acc != null && op != null) {
                                                    val res = compute(acc!!, cur, op!!)
                                                    if (res == null) {
                                                        hasError = true; acc = null; op = null; freshInput = true
                                                    } else {
                                                        expr = fmt(res); acc = null; op = null; freshInput = true
                                                    }
                                                }
                                            }
                                            "." -> {
                                                if (freshInput) { expr = "0."; freshInput = false }
                                                else if (!expr.contains('.')) expr += "."
                                            }
                                            "00" -> {
                                                expr = if (freshInput || expr == "0") "0" else expr + "00"
                                                freshInput = expr == "0"
                                            }
                                            else -> {
                                                expr = if (freshInput || expr == "0") key else expr + key
                                                freshInput = false
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (key == "⌫") Icon(Icons.Default.Backspace, contentDescription = "پاک کردن یک رقم", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                                else Text(
                                    key.toPersianDigits(),
                                    color = if (key == "=") MoalemYarColors.ForestDeep else MoalemYarColors.OnDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ۴. محاسبه‌گر تاریخ شمسی و روزها
    item {
        var dateA by remember { mutableStateOf(defaultDateShamsi) }
        var dateB by remember { mutableStateOf(shiftNumericPersianDate(defaultDateShamsi, 14)) }
        var addDaysStr by remember { mutableStateOf("7") }

        val (normA, errA) = validateAndNormalizePersianDate(dateA)
        val (normB, errB) = validateAndNormalizePersianDate(dateB)
        val diffSigned = remember(normA, normB) {
            if (normA != null && normB != null) daysBetweenPersianDates(normA, normB) else null
        }
        val deltaDays = addDaysStr.toAsciiDigits().toIntOrNull()
        val shiftedDate = remember(normA, deltaDays) {
            if (normA != null && deltaDays != null) shiftNumericPersianDate(normA, deltaDays) else null
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "محاسبه‌گر تاریخ شمسی و روزها",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersianDatePickerField(
                        value = dateA,
                        onValueChange = { dateA = it },
                        label = "تاریخ اول",
                        placeholder = "۱۴۰۵/۰۹/۲۴",
                        isError = errA != null,
                        fieldColors = lightCardFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    PersianDatePickerField(
                        value = dateB,
                        onValueChange = { dateB = it },
                        label = "تاریخ دوم",
                        placeholder = "۱۴۰۵/۱۰/۰۸",
                        isError = errB != null,
                        fieldColors = lightCardFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errA != null || errB != null) {
                    Text(
                        errA ?: errB.orEmpty(),
                        color = Color(0xFF9E2A2B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (diffSigned != null) {
                    val directionLabel = when {
                        diffSigned == 0 -> "هم‌روز هستند"
                        diffSigned > 0 -> "تاریخ دوم ${diffSigned.toPersianDigits()} روز بعد است"
                        else -> "تاریخ دوم ${abs(diffSigned).toPersianDigits()} روز قبل است"
                    }
                    Text(
                        "فاصله دو تاریخ: ${abs(diffSigned).toPersianDigits()} روز ($directionLabel)",
                        color = MoalemYarColors.Emerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = addDaysStr.toPersianDigits(),
                        onValueChange = { addDaysStr = it.toAsciiDigits() },
                        label = { Text("افزودن/کاستن روز") },
                        placeholder = { Text("مثلاً 7 یا -7") },
                        singleLine = true,
                        colors = lightCardFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = shiftedDate?.let { "نتیجه:\n${it.toPersianDigits()}" } ?: "ورودی نامعتبر",
                        color = if (shiftedDate != null) MoalemYarColors.ForestDeep else Color(0xFF9E2A2B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageThumbnailItem(
    uri: Uri,
    index: Int,
    totalCount: Int,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(uri) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > 220 || bounds.outHeight / sample > 220) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.08f))
            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MoalemYarColors.Cream),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "تصویر صفحه ${(index + 1).toPersianDigits()}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MoalemYarColors.MutedInk, modifier = Modifier.size(24.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("${(index + 1).toPersianDigits()}", color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMovePrev,
                enabled = index > 0
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "جلو بردن صفحه",
                    tint = if (index > 0) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "حذف تصویر",
                    tint = Color(0xFF9E2A2B),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onMoveNext,
                enabled = index < totalCount - 1
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "عقب بردن صفحه",
                    tint = if (index < totalCount - 1) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

internal fun LazyListScope.toolsFilesAndPdfTabItems(
    activeClass: LocalClass?,
    students: List<LocalStudent>,
    selectedImageUris: List<Uri>,
    pdfDocTitle: String,
    checklistTitle: String,
    checklistColumns: String,
    blankRowCount: Int,
    onBlankRowCountChange: (Int) -> Unit,
    onPdfTitleChange: (String) -> Unit,
    onPickImages: () -> Unit,
    onRemoveImageAt: (Int) -> Unit,
    onMoveImage: (Int, Int) -> Unit,
    onClearImages: () -> Unit,
    onExportImagesPdf: () -> Unit,
    onShareImagesPdf: () -> Unit,
    onChecklistTitleChange: (String) -> Unit,
    onChecklistColumnsChange: (String) -> Unit,
    onExportChecklistPdf: () -> Unit,
    onShareChecklistPdf: () -> Unit
) {
    // ۱. تبدیل تصاویر به PDF
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "تبدیل عکس‌ها به فایل PDF",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    "برگه امتحانی، جزوه یا تصویر تمرین‌ها را از گالری انتخاب کنید، ترتیب صفحات را بچینید و یکجا ذخیره یا ارسال کنید.",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.5.sp
                )
                EditableDropdownField(
                    value = pdfDocTitle,
                    onValueChange = onPdfTitleChange,
                    label = "عنوان سند PDF",
                    options = FieldPresetOptions.pdfTitlePresets,
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "tools_pdf_title_field"
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPickImages,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tools_pdf_pick_images")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("انتخاب عکس (${selectedImageUris.size.toPersianDigits()})", color = MoalemYarColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (selectedImageUris.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearImages,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("پاک کردن همه", color = Color(0xFF9E2A2B), fontSize = 11.sp)
                        }
                    }
                }
                if (selectedImageUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(selectedImageUris, key = { idx, uri -> "${uri}_$idx" }) { idx, uri ->
                            ImageThumbnailItem(
                                uri = uri,
                                index = idx,
                                totalCount = selectedImageUris.size,
                                onMovePrev = { onMoveImage(idx, idx - 1) },
                                onMoveNext = { onMoveImage(idx, idx + 1) },
                                onRemove = { onRemoveImageAt(idx) }
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportImagesPdf,
                        enabled = selectedImageUris.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Emerald,
                            contentColor = MoalemYarColors.GoldLight
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tools_pdf_export_images")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ذخیره PDF", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onShareImagesPdf,
                        enabled = selectedImageUris.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tools_pdf_share_images")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ارسال PDF", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    // ۲. ساخت فرم و جدول کلاسی آماده چاپ PDF
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "ساخت جدول و چک‌لیست کلاسی (PDF)",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    if (activeClass != null && students.isNotEmpty())
                        "اسامی ${students.size.toPersianDigits()} دانش‌آموز کلاس «${activeClass.title}» به‌صورت خودکار در جدول قرار می‌گیرند."
                    else
                        "جدول خام با ${blankRowCount.toPersianDigits()} ردیف ساخته می‌شود (یا پس از انتخاب کلاس همراه با اسامی).",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.5.sp
                )
                if (activeClass == null || students.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تعداد ردیف جدول خام:", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(20, 25, 30, 35).forEach { count ->
                                val picked = blankRowCount == count
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                                        .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.MutedInk.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                        .clickable { onBlankRowCountChange(count) }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${count.toPersianDigits()} ردیف",
                                        color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                EditableDropdownField(
                    value = checklistTitle,
                    onValueChange = onChecklistTitleChange,
                    label = "عنوان جدول",
                    options = FieldPresetOptions.checklistTitlePresets,
                    placeholder = "مثلاً چک‌لیست تکالیف هفته",
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "tools_checklist_title_field"
                )
                EditableDropdownField(
                    value = checklistColumns,
                    onValueChange = onChecklistColumnsChange,
                    label = "ستون‌ها (با ویرگول جدا کنید)",
                    options = FieldPresetOptions.checklistColumnPresets,
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "tools_checklist_columns_field"
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportChecklistPdf,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tools_pdf_export_checklist")
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ذخیره جدول", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onShareChecklistPdf,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tools_pdf_share_checklist")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ارسال جدول", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
