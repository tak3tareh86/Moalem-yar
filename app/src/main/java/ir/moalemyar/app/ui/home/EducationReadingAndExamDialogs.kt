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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.ExamResultRecord
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.ReadingCheckRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import kotlinx.coroutines.delay

internal fun LazyListScope.readingChecksTabItems(
    checks: List<ReadingCheckRecord>,
    onAddReadingCheck: () -> Unit,
    onEditReadingCheck: (ReadingCheckRecord) -> Unit,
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
        // محاسبه روند تغییر هر دانش‌آموز نسبت به سنجش قبلی‌اش
        val deltaByCheckId = mutableMapOf<Long, Int>()
        checks.groupBy { it.studentId }.values.forEach { stuChecks ->
            val sortedAsc = stuChecks.sortedBy { it.id }
            for (i in 1 until sortedAsc.size) {
                deltaByCheckId[sortedAsc[i].id] = sortedAsc[i].wpm - sortedAsc[i - 1].wpm
            }
        }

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

        items(checks, key = { it.id }) { rec ->
            val speedColor = when {
                rec.wpm >= 80 -> MoalemYarColors.Emerald
                rec.wpm >= 55 -> MoalemYarColors.Turquoise
                else -> MoalemYarColors.GoldDeep
            }
            val delta = deltaByCheckId[rec.id]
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "تعداد کلمات: ${rec.wordsCount.toPersianDigits()}  •  زمان: ${rec.durationSeconds.toPersianDigits()} ثانیه",
                            color = MoalemYarColors.Ink,
                            fontSize = 11.5.sp
                        )
                        if (delta != null && delta != 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (delta > 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = if (delta > 0) MoalemYarColors.Emerald else Color(0xFF9E2A2B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (delta > 0) "+${delta.toPersianDigits()} پیشرفت" else "${kotlin.math.abs(delta).toPersianDigits()} کاهش",
                                    color = if (delta > 0) MoalemYarColors.Emerald else Color(0xFF9E2A2B),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (rec.errorsNote.isNotBlank()) {
                        Text("نکات روان‌خوانی/املا: ${rec.errorsNote}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onEditReadingCheck(rec) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش سنجش", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                        }
                        OutlinedButton(onClick = { onDeleteReadingCheck(rec) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف سنجش", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    } else {
        item {
            MyClassEmptyStateCard(
                title = "هنوز سنجش روان‌خوانی ثبت نشده است",
                description = "با زمان‌سنج داخلی سرعت قرائت هر دانش‌آموز (کلمه در دقیقه) و نکات املایی را ثبت و پیگیری کنید.",
                actionLabel = "ثبت اولین سنجش",
                onAction = onAddReadingCheck,
                testTag = "edu_reading_empty"
            )
        }
    }
}

@Composable
internal fun ReadingCheckDialog(
    existing: ReadingCheckRecord? = null,
    students: List<LocalStudent>,
    defaultDateShamsi: String,
    onDismiss: () -> Unit,
    onSave: (studentId: Long, dateShamsi: String, passageTitle: String, wordsCount: Int, durationSec: Int, errorsNote: String) -> Unit
) {
    var selectedStudentId by remember(existing, students) { mutableStateOf(existing?.studentId ?: students.firstOrNull()?.id) }
    var passageTitle by remember(existing) { mutableStateOf(existing?.passageTitle.orEmpty()) }
    var wordsText by remember(existing) { mutableStateOf((existing?.wordsCount ?: 100).toString()) }
    var elapsedSec by remember(existing) { mutableIntStateOf(existing?.durationSeconds ?: 0) }
    var manualSecText by remember(existing) { mutableStateOf(existing?.durationSeconds?.toString().orEmpty()) }
    var timerRunning by remember { mutableStateOf(false) }
    var errorsNote by remember(existing) { mutableStateOf(existing?.errorsNote.orEmpty()) }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.dateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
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
        title = { Text(if (existing == null) "سنجش روان‌خوانی و املا" else "ویرایش سنجش روان‌خوانی", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("انتخاب دانش‌آموز:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.forEach { stu ->
                        val picked = selectedStudentId == stu.id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.9.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .clickable { selectedStudentId = stu.id }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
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
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) {
                                Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (timerRunning) "توقف" else "شروع", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { timerRunning = false; elapsedSec = 0; manualSecText = "" },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = "صفر کردن", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                EditableDropdownField(
                    value = passageTitle,
                    onValueChange = { passageTitle = it; error = null },
                    label = "عنوان متن / درس فارسی",
                    options = FieldPresetOptions.readingPassagePresets,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = wordsText,
                        onValueChange = { wordsText = it; error = null },
                        label = "تعداد کلمات",
                        options = FieldPresetOptions.readingWordCountPresets,
                        displayPersianDigits = true,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = manualSecText,
                        onValueChange = { newVal ->
                            manualSecText = newVal
                            val parsed = newVal.toAsciiDigits().toIntOrNull()
                            if (parsed != null && parsed >= 0 && !timerRunning) {
                                elapsedSec = parsed
                            }
                            error = null
                        },
                        label = "مدت (ثانیه)",
                        options = FieldPresetOptions.readingDurationPresets,
                        displayPersianDigits = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                PersianDateQuickInput(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ (شمسی)",
                    todayShamsi = defaultDateShamsi
                )
                OutlinedTextField(errorsNote, { errorsNote = it }, label = { Text("غلط‌های املایی / نکات تلفظ (اختیاری)") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sid = selectedStudentId
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi, allowBlank = false)
                    when {
                        sid == null -> error = "ابتدا دانش‌آموزی در کلاس ثبت کنید."
                        passageTitle.isBlank() -> error = "عنوان متن را وارد کنید."
                        parsedWords <= 0 || parsedDuration <= 0 -> error = "تعداد کلمات و زمان قرائت را وارد کنید."
                        dateErr != null || normDate == null -> error = dateErr
                        else -> {
                            timerRunning = false
                            onSave(sid, normDate, passageTitle, parsedWords, parsedDuration, errorsNote)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text(if (existing == null) "ثبت سنجش" else "ذخیره تغییرات", fontWeight = FontWeight.Bold) }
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
    val maxScore = exam.totalScore.takeIf { it > 0f }
    val maxScoreLabel = maxScore?.let {
        if (it % 1f == 0f) it.toInt().toString() else it.toString().removeSuffix(".0")
    }?.toPersianDigits()

    val scoreDrafts = remember(exam.id, students) {
        mutableStateMapOf<Long, String>().apply {
            students.forEach { stu ->
                put(stu.id, results[stu.id]?.score?.toString()?.removeSuffix(".0").orEmpty())
            }
        }
    }
    val levelDrafts = remember(exam.id, students) {
        mutableStateMapOf<Long, String>().apply {
            students.forEach { stu ->
                put(stu.id, results[stu.id]?.descriptiveLevel.orEmpty().ifBlank { "خوب" })
            }
        }
    }
    val noteDrafts = remember(exam.id, students) {
        mutableStateMapOf<Long, String>().apply {
            students.forEach { stu ->
                put(stu.id, results[stu.id]?.note.orEmpty())
            }
        }
    }
    val expandedNotes = remember(exam.id, students) {
        mutableStateMapOf<Long, Boolean>().apply {
            students.forEach { stu ->
                put(stu.id, results[stu.id]?.note?.isNotBlank() == true)
            }
        }
    }
    val rowErrors = remember(exam.id) { mutableStateMapOf<Long, String>() }
    val dirtyIds = remember(exam.id) { mutableStateMapOf<Long, Boolean>() }

    val recordedCount = results.size
    val scores = results.values.mapNotNull { it.score }
    val avg = if (scores.isNotEmpty()) (scores.sum() / scores.size) else null

    fun normalizeScoreInput(raw: String): String {
        val ascii = raw.toAsciiDigits().replace('٫', '.').replace(',', '.')
        val filtered = buildString {
            var dotSeen = false
            for (ch in ascii) {
                when {
                    ch.isDigit() -> append(ch)
                    ch == '.' && !dotSeen -> {
                        dotSeen = true
                        append(ch)
                    }
                }
            }
        }
        return filtered.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 460.dp),
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "ثبت نتایج: ${exam.title}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "ثبت‌شده: ${recordedCount.toPersianDigits()} از ${students.size.toPersianDigits()}" +
                        (maxScoreLabel?.let { "  •  بارم: $it" }.orEmpty()) +
                        (avg?.let { "  •  میانگین: ${"%.1f".format(it).removeSuffix(".0").toPersianDigits()}" }.orEmpty()),
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        },
        text = {
            if (students.isEmpty()) {
                Text("دانش‌آموزی در کلاس فعال وجود ندارد.", fontSize = 12.sp)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (results.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest)
                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DESCRIPTIVE_LEVELS.forEach { lvl ->
                                val cnt = results.values.count { it.descriptiveLevel == lvl }
                                val short = if (lvl == "نیاز به تلاش بیشتر") "تلاش" else lvl
                                Text(
                                    "$short: ${cnt.toPersianDigits()}",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    students.forEachIndexed { idx, stu ->
                        val existing = results[stu.id]
                        val scoreText = scoreDrafts[stu.id].orEmpty()
                        val selectedLevel = levelDrafts[stu.id] ?: "خوب"
                        val noteText = noteDrafts[stu.id].orEmpty()
                        val showNoteField = expandedNotes[stu.id] == true || noteText.isNotBlank()
                        val rowErr = rowErrors[stu.id]
                        val isDirty = dirtyIds[stu.id] == true

                        fun saveThisStudent(): Boolean {
                            val trimmed = scoreText.trim().toAsciiDigits().replace('٫', '.')
                            val parsed = if (trimmed.isBlank()) null else trimmed.toFloatOrNull()
                            if (trimmed.isNotBlank() && parsed == null) {
                                rowErrors[stu.id] = "عدد نمره معتبر نیست."
                                return false
                            }
                            if (parsed != null && parsed < 0f) {
                                rowErrors[stu.id] = "نمره نمی‌تواند منفی باشد."
                                return false
                            }
                            if (parsed != null && maxScore != null && parsed > maxScore) {
                                rowErrors[stu.id] = "نمره نمی‌تواند از ${maxScoreLabel ?: ""} بیشتر باشد."
                                return false
                            }
                            rowErrors.remove(stu.id)
                            dirtyIds[stu.id] = false
                            onSaveStudentResult(stu.id, parsed, selectedLevel, noteText.trim())
                            return true
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MoalemYarColors.Forest)
                                .border(
                                    width = if (rowErr != null) 1.dp else if (isDirty) 1.dp else 0.7.dp,
                                    color = when {
                                        rowErr != null -> Color(0xFFFFB4AB)
                                        isDirty -> MoalemYarColors.Gold.copy(alpha = 0.75f)
                                        else -> MoalemYarColors.Gold.copy(alpha = 0.22f)
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // ردیف نام دانش‌آموز + فیلد جمع‌وجور و شیک نمره
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MoalemYarColors.Emerald)
                                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        (idx + 1).toPersianDigits(),
                                        color = MoalemYarColors.GoldLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "${stu.firstName} ${stu.lastName}",
                                    color = MoalemYarColors.OnDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                CompactExamScoreInput(
                                    value = scoreText,
                                    maxScoreLabel = maxScoreLabel,
                                    isError = rowErr != null,
                                    testTag = "exam_score_input_${stu.id}",
                                    onValueChange = { raw ->
                                        scoreDrafts[stu.id] = normalizeScoreInput(raw)
                                        dirtyIds[stu.id] = true
                                        rowErrors.remove(stu.id)
                                    }
                                )
                            }

                            // انتخاب سطح توصیفی
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                DESCRIPTIVE_LEVELS.forEach { lvl ->
                                    val picked = selectedLevel == lvl
                                    val activeBg = when (lvl) {
                                        "خیلی خوب" -> MoalemYarColors.Emerald
                                        "خوب" -> Color(0xFF1F6F78)
                                        "قابل قبول" -> Color(0xFF8C6219)
                                        else -> Color(0xFF8C362E)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (picked) activeBg else MoalemYarColors.ForestDeep.copy(alpha = 0.72f))
                                            .border(
                                                width = if (picked) 1.dp else 0.7.dp,
                                                color = if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(9.dp)
                                            )
                                            .clickable {
                                                levelDrafts[stu.id] = lvl
                                                dirtyIds[stu.id] = true
                                            }
                                            .padding(horizontal = 2.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (lvl == "نیاز به تلاش بیشتر") "تلاش بیشتر" else lvl,
                                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                            fontSize = 9.5.sp,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (showNoteField) {
                                OutlinedTextField(
                                    value = noteText,
                                    onValueChange = {
                                        noteDrafts[stu.id] = it
                                        dirtyIds[stu.id] = true
                                    },
                                    label = { Text("یادداشت معلم (اختیاری)", fontSize = 10.sp) },
                                    singleLine = true,
                                    colors = myClassFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            rowErr?.let {
                                Text(it, color = Color(0xFFFFB4AB), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }

                            // ردیف دکمه یادداشت و ثبت نتیجه
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { expandedNotes[stu.id] = !showNoteField },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        Icons.Default.EditNote,
                                        contentDescription = null,
                                        tint = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (showNoteField) "بستن یادداشت" else "افزودن یادداشت",
                                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                        fontSize = 10.5.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { saveThisStudent() }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                when {
                                                    isDirty -> MoalemYarColors.Gold
                                                    existing != null -> MoalemYarColors.Emerald.copy(alpha = 0.55f)
                                                    else -> MoalemYarColors.ForestDeep
                                                }
                                            )
                                            .border(
                                                0.8.dp,
                                                if (isDirty) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.4f),
                                                RoundedCornerShape(9.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (!isDirty && existing != null) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MoalemYarColors.GoldLight,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            when {
                                                isDirty -> "ذخیره"
                                                existing != null -> "ثبت‌شده"
                                                else -> "ثبت"
                                            },
                                            color = if (isDirty) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    var allValid = true
                    students.forEach { stu ->
                        if (dirtyIds[stu.id] == true) {
                            val trimmed = scoreDrafts[stu.id].orEmpty().trim().toAsciiDigits().replace('٫', '.')
                            val parsed = if (trimmed.isBlank()) null else trimmed.toFloatOrNull()
                            when {
                                trimmed.isNotBlank() && parsed == null -> {
                                    rowErrors[stu.id] = "عدد نمره معتبر نیست."
                                    allValid = false
                                }
                                parsed != null && parsed < 0f -> {
                                    rowErrors[stu.id] = "نمره نمی‌تواند منفی باشد."
                                    allValid = false
                                }
                                parsed != null && maxScore != null && parsed > maxScore -> {
                                    rowErrors[stu.id] = "حداکثر بارم ${maxScoreLabel ?: ""} است."
                                    allValid = false
                                }
                                else -> {
                                    rowErrors.remove(stu.id)
                                    dirtyIds[stu.id] = false
                                    onSaveStudentResult(stu.id, parsed, levelDrafts[stu.id] ?: "خوب", noteDrafts[stu.id].orEmpty().trim())
                                }
                            }
                        }
                    }
                    if (allValid) onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره همه و اتمام", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun CompactExamScoreInput(
    value: String,
    maxScoreLabel: String?,
    isError: Boolean,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> Color(0xFFFFB4AB)
        focused -> MoalemYarColors.Gold
        value.isNotBlank() -> MoalemYarColors.Gold.copy(alpha = 0.6f)
        else -> MoalemYarColors.Ivory.copy(alpha = 0.25f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MoalemYarColors.ForestDeep)
                .border(if (focused || isError) 1.3.dp else 0.9.dp, borderColor, RoundedCornerShape(11.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .testTag(testTag),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty() && !focused) {
                    Text(
                        "—",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.35f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
                BasicTextField(
                    value = value.toPersianDigits(),
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        color = if (isError) Color(0xFFFFB4AB) else MoalemYarColors.GoldLight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(MoalemYarColors.GoldLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            if (maxScoreLabel != null) {
                Text(
                    "/",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.45f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    maxScoreLabel,
                    color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

