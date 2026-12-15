package ir.moalemyar.app.ui.home

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
private fun lightCardFieldColors() = OutlinedTextFieldDefaults.colors(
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

        val total = totalStr.toAsciiDigits().toFloatOrNull()?.coerceAtLeast(1f) ?: 20f
        val correct = correctStr.toAsciiDigits().toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
        val wrong = wrongStr.toAsciiDigits().toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
        val rawPct = if (negativeRule) ((correct * 3f - wrong) / (total * 3f)) * 100f else (correct / total) * 100f
        val clampedPct = rawPct.coerceIn(0f, 100f)
        val outOf20 = (clampedPct / 5f)
        val descLevel = when {
            clampedPct >= 85f -> "خیلی خوب"
            clampedPct >= 70f -> "خوب"
            clampedPct >= 50f -> "قابل قبول"
            else -> "نیاز به تلاش بیشتر"
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("محاسبه درصد، نمره و سطح توصیفی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(totalStr.toPersianDigits(), { totalStr = it }, label = { Text("کل سؤال") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(correctStr.toPersianDigits(), { correctStr = it }, label = { Text("درست") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(wrongStr.toPersianDigits(), { wrongStr = it }, label = { Text("نادرست") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("محاسبه نمره منفی (۳ به ۱)", color = MoalemYarColors.ForestDeep, fontSize = 12.sp)
                    Switch(checked = negativeRule, onCheckedChange = { negativeRule = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MoalemYarColors.Emerald).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("درصد: ${((clampedPct * 10).roundToInt() / 10f).toString().toPersianDigits()}٪", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("از ۲۰: ${((outOf20 * 100).roundToInt() / 100f).toString().toPersianDigits()}", color = MoalemYarColors.OnDark, fontSize = 12.sp)
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(MoalemYarColors.ForestDeep).padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(descLevel, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    // ۲. ماشین‌حساب معلم
    item {
        var expr by remember { mutableStateOf("0") }
        var acc by remember { mutableStateOf<Double?>(null) }
        var op by remember { mutableStateOf<Char?>(null) }
        var freshInput by remember { mutableStateOf(true) }

        fun fmt(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v).trimEnd('0').trimEnd('.')
        fun compute(a: Double, b: Double, operator: Char): Double = when (operator) {
            '+' -> a + b
            '-' -> a - b
            '×' -> a * b
            '÷' -> if (b != 0.0) a / b else 0.0
            else -> b
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)) {
            Column(modifier = Modifier.fillMaxWidth().border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ماشین‌حساب سریع معلم", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MoalemYarColors.Emerald.copy(alpha = 0.45f)).padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(expr.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                val rows = listOf(
                    listOf("C", "⌫", "÷", "×"),
                    listOf("7", "8", "9", "-"),
                    listOf("4", "5", "6", "+"),
                    listOf("1", "2", "3", "="),
                    listOf("0", ".", "")
                )
                rows.forEach { rowKeys ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowKeys.forEach { key ->
                            if (key.isEmpty()) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val isOp = key in setOf("÷", "×", "-", "+", "=", "C", "⌫")
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (key == "=") MoalemYarColors.Gold else if (isOp) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                        .clickable {
                                            when (key) {
                                                "C" -> { expr = "0"; acc = null; op = null; freshInput = true }
                                                "⌫" -> {
                                                    expr = if (expr.length <= 1) "0" else expr.dropLast(1)
                                                }
                                                "÷", "×", "-", "+" -> {
                                                    val cur = expr.toDoubleOrNull() ?: 0.0
                                                    acc = if (acc != null && op != null && !freshInput) compute(acc!!, cur, op!!) else cur
                                                    expr = fmt(acc!!)
                                                    op = key.first()
                                                    freshInput = true
                                                }
                                                "=" -> {
                                                    val cur = expr.toDoubleOrNull() ?: 0.0
                                                    if (acc != null && op != null) {
                                                        expr = fmt(compute(acc!!, cur, op!!))
                                                        acc = null; op = null; freshInput = true
                                                    }
                                                }
                                                "." -> {
                                                    if (freshInput) { expr = "0."; freshInput = false }
                                                    else if (!expr.contains('.')) expr += "."
                                                }
                                                else -> {
                                                    expr = if (freshInput || expr == "0") key else expr + key
                                                    freshInput = false
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (key == "⌫") Icon(Icons.Default.Backspace, contentDescription = "پاک کردن", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                    else Text(key.toPersianDigits(), color = if (key == "=") MoalemYarColors.ForestDeep else MoalemYarColors.OnDark, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ۳. محاسبه‌گر تاریخ شمسی و روزها
    item {
        var dateA by remember { mutableStateOf(defaultDateShamsi) }
        var dateB by remember { mutableStateOf(shiftNumericPersianDate(defaultDateShamsi, 14)) }
        var addDaysStr by remember { mutableStateOf("7") }

        val calA = remember(dateA) { parseNumericPersianDate(dateA) }
        val calB = remember(dateB) { parseNumericPersianDate(dateB) }
        val diffDays = abs(((calB.timeInMillis - calA.timeInMillis) / 86_400_000L).toInt())
        val shiftedDate = shiftNumericPersianDate(dateA, addDaysStr.toAsciiDigits().toIntOrNull() ?: 0)

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("محاسبه‌گر تاریخ شمسی و روزها", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(dateA.toPersianDigits(), { dateA = it }, label = { Text("تاریخ اول") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(dateB.toPersianDigits(), { dateB = it }, label = { Text("تاریخ دوم") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.weight(1f))
                }
                Text("فاصله دو تاریخ: ${diffDays.toPersianDigits()} روز", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(addDaysStr.toPersianDigits(), { addDaysStr = it }, label = { Text("افزودن روز به تاریخ اول") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.weight(1f))
                    Text("نتیجه: ${shiftedDate.toPersianDigits()}", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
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
    onPdfTitleChange: (String) -> Unit,
    onPickImages: () -> Unit,
    onClearImages: () -> Unit,
    onExportImagesPdf: () -> Unit,
    onChecklistTitleChange: (String) -> Unit,
    onChecklistColumnsChange: (String) -> Unit,
    onExportChecklistPdf: () -> Unit
) {
    // ۱. تبدیل تصاویر به PDF
    item {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("تبدیل عکس‌ها به فایل PDF", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text("برگه امتحانی، جزوه یا تصویر تمرین‌ها را از گالری انتخاب کنید و یکجا به PDF تبدیل کنید.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                OutlinedTextField(pdfDocTitle, onPdfTitleChange, label = { Text("عنوان سند PDF") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onPickImages, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 46.dp)) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("انتخاب عکس (${selectedImageUris.size.toPersianDigits()})", color = MoalemYarColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (selectedImageUris.isNotEmpty()) {
                        OutlinedButton(onClick = onClearImages, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 46.dp)) {
                            Text("پاک کردن", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                        }
                    }
                }
                Button(
                    onClick = onExportImagesPdf,
                    enabled = selectedImageUris.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("ساخت و ذخیره PDF", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    // ۲. ساخت فرم و جدول کلاسی آماده چاپ PDF
    item {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("ساخت جدول و چک‌لیست کلاسی (PDF)", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(
                    activeClass?.let { "اسامی ${students.size.toPersianDigits()} دانش‌آموز کلاس «${it.title}» به‌صورت خودکار در جدول قرار می‌گیرند." }
                        ?: "جدول خام ۳۰ ردیفه یا پس از انتخاب کلاس همراه با اسامی دانش‌آموزان ساخته می‌شود.",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.5.sp
                )
                OutlinedTextField(checklistTitle, onChecklistTitleChange, label = { Text("عنوان جدول (مثلاً چک‌لیست تکالیف هفته)") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(checklistColumns, onChecklistColumnsChange, label = { Text("ستون‌ها (با ویرگول جدا کنید)") }, singleLine = true, colors = lightCardFieldColors(), modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = onExportChecklistPdf,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("خروجی PDF جدول کلاسی", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
    }
}
