package ir.moalemyar.app.ui.home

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.ExamResultRecord
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.ReadingCheckRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.delay

internal fun LazyListScope.readingChecksTabItems(
    checks: List<ReadingCheckRecord>,
    onAddReadingCheck: () -> Unit,
    onDeleteReadingCheck: (ReadingCheckRecord) -> Unit
) {
    item {
        Button(
            onClick = onAddReadingCheck,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("edu_add_reading_check")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(5.dp))
            Text("سنجش روان‌خوانی و املا (با زمان‌سنج)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }

    if (checks.isNotEmpty()) {
        val avgWpm = (checks.sumOf { it.wpm } / checks.size).coerceAtLeast(0)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Forest.copy(alpha = 0.85f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "میانگین سرعت روان‌خوانی کلاس",
                        color = MoalemYarColors.Ivory,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        "${avgWpm.toPersianDigits()} کلمه/دقیقه (${checks.size.toPersianDigits()} سنجش)",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }

    if (checks.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "هنوز سنجش روان‌خوانی ثبت نشده است",
                description = "با زمان‌سنج داخلی سرعت قرائت هر دانش‌آموز (کلمه در دقیقه) و نکات املایی را ثبت و پیگیری کنید.",
                actionLabel = "ثبت اولین سنجش",
                onAction = onAddReadingCheck,
                testTag = "edu_reading_empty"
            )
        }
    } else {
        items(checks, key = { it.id }) { rec ->
            val speedColor = when {
                rec.wpm >= 80 -> MoalemYarColors.Emerald
                rec.wpm >= 55 -> MoalemYarColors.Turquoise
                else -> MoalemYarColors.GoldDeep
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(17.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.studentName, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            Text(
                                "${rec.passageTitle} • ${rec.dateShamsi.toPersianDigits()}",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(speedColor).padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text("${rec.wpm.toPersianDigits()} کلمه/دقیقه", color = MoalemYarColors.OnDark, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "تعداد کلمات: ${rec.wordsCount.toPersianDigits()}  •  زمان قرائت: ${rec.durationSeconds.toPersianDigits()} ثانیه",
                        color = MoalemYarColors.Ink,
                        fontSize = 11.5.sp
                    )
                    if (rec.errorsNote.isNotBlank()) {
                        Text("نکات روان‌خوانی/املا: ${rec.errorsNote}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { onDeleteReadingCheck(rec) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 38.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف سنجش", tint = Color(0xFF9E2A2B), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReadingCheckDialog(
    students: List<LocalStudent>,
    defaultDateShamsi: String,
    onDismiss: () -> Unit,
    onSave: (studentId: Long, dateShamsi: String, passageTitle: String, wordsCount: Int, durationSec: Int, errorsNote: String) -> Unit
) {
    var selectedStudentId by remember(students) { mutableStateOf(students.firstOrNull()?.id) }
    var passageTitle by remember { mutableStateOf("") }
    var wordsText by remember { mutableStateOf("100") }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var manualSecText by remember { mutableStateOf("") }
    var timerRunning by remember { mutableStateOf(false) }
    var errorsNote by remember { mutableStateOf("") }
    var dateShamsi by remember { mutableStateOf(defaultDateShamsi) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000L)
            elapsedSec++
            manualSecText = elapsedSec.toString()
        }
    }

    val parsedWords = wordsText.toAsciiDigits().toIntOrNull() ?: 0
    val parsedDuration = manualSecText.toAsciiDigits().toIntOrNull() ?: elapsedSec
    val liveWpm = if (parsedWords > 0 && parsedDuration > 0) {
        kotlin.math.round(parsedWords * 60.0 / parsedDuration).toInt()
    } else 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("سنجش روان‌خوانی و املا", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("انتخاب دانش‌آموز:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.forEach { stu ->
                        val picked = selectedStudentId == stu.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.9.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .clickable { selectedStudentId = stu.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("${stu.firstName} ${stu.lastName}", color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp)
                        }
                    }
                }

                // زمان‌سنج زنده قرائت
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Forest)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val mins = elapsedSec / 60
                        val secs = elapsedSec % 60
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "زمان‌سنج: ${mins.toString().padStart(2, '0').toPersianDigits()}:${secs.toString().padStart(2, '0').toPersianDigits()}",
                                color = MoalemYarColors.GoldLight,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                if (liveWpm > 0) "${liveWpm.toPersianDigits()} کلمه/دقیقه" else "— کلمه/دقیقه",
                                color = MoalemYarColors.OnDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { timerRunning = !timerRunning },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timerRunning) MoalemYarColors.GoldDeep else MoalemYarColors.Emerald,
                                    contentColor = MoalemYarColors.OnDark
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                            ) {
                                Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (timerRunning) "توقف" else "شروع", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { timerRunning = false; elapsedSec = 0; manualSecText = "" },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 38.dp)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = "صفر کردن", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                OutlinedTextField(passageTitle, { passageTitle = it; error = null }, label = { Text("عنوان متن / درس فارسی") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(wordsText.toPersianDigits(), { wordsText = it; error = null }, label = { Text("تعداد کلمات") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(manualSecText.toPersianDigits(), { manualSecText = it; error = null }, label = { Text("مدت (ثانیه)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(dateShamsi.toPersianDigits(), { dateShamsi = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(errorsNote, { errorsNote = it }, label = { Text("غلط‌های املایی / نکات تلفظ (اختیاری)") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sid = selectedStudentId
                    when {
                        sid == null -> error = "ابتدا دانش‌آموزی در کلاس ثبت کنید."
                        passageTitle.isBlank() -> error = "عنوان متن را وارد کنید."
                        parsedWords <= 0 || parsedDuration <= 0 -> error = "تعداد کلمات و زمان قرائت را وارد کنید."
                        else -> {
                            timerRunning = false
                            onSave(sid, dateShamsi, passageTitle, parsedWords, parsedDuration, errorsNote)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ثبت سنجش", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun ExamResultsDialog(
    exam: ExamRecord,
    students: List<LocalStudent>,
    results: Map<Long, ExamResultRecord>,
    onSaveStudentResult: (studentId: Long, score: Float?, level: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val recordedCount = results.size
    val scores = results.values.mapNotNull { it.score }
    val avg = if (scores.isNotEmpty()) (scores.sum() / scores.size) else null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Column {
                Text("ثبت نتایج: ${exam.title}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "ثبت‌شده: ${recordedCount.toPersianDigits()} از ${students.size.toPersianDigits()}" +
                        (avg?.let { " • میانگین نمره: ${"%.1f".format(it).removeSuffix(".0").toPersianDigits()}" }.orEmpty()),
                    color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }
        },
        text = {
            if (students.isEmpty()) {
                Text("دانش‌آموزی در کلاس فعال وجود ندارد.", fontSize = 12.sp)
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    students.forEach { stu ->
                        val existing = results[stu.id]
                        var scoreText by remember(stu.id, existing?.score) {
                            mutableStateOf(existing?.score?.toString()?.removeSuffix(".0").orEmpty())
                        }
                        var selectedLevel by remember(stu.id, existing?.descriptiveLevel) {
                            mutableStateOf(existing?.descriptiveLevel.orEmpty().ifBlank { "خوب" })
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${stu.firstName} ${stu.lastName}", color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                OutlinedTextField(
                                    value = scoreText.toPersianDigits(),
                                    onValueChange = { scoreText = it },
                                    label = { Text("نمره از ${exam.totalScore.toString().removeSuffix(".0").toPersianDigits()}", fontSize = 9.5.sp) },
                                    singleLine = true,
                                    colors = myClassFieldColors(),
                                    modifier = Modifier.weight(0.75f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                DESCRIPTIVE_LEVELS.forEach { lvl ->
                                    val picked = selectedLevel == lvl
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep)
                                            .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedLevel = lvl
                                                val parsed = scoreText.toAsciiDigits().toFloatOrNull()
                                                onSaveStudentResult(stu.id, parsed, lvl, existing?.note.orEmpty())
                                            }
                                            .padding(vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(lvl, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 9.5.sp, maxLines = 1)
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = {
                                        val parsed = scoreText.toAsciiDigits().toFloatOrNull()
                                        onSaveStudentResult(stu.id, parsed, selectedLevel, existing?.note.orEmpty())
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(if (existing != null) "به‌روزرسانی نمره ✓" else "ثبت نمره", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.12f))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("اتمام", fontWeight = FontWeight.Bold) }
        }
    )
}
