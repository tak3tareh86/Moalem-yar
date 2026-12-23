package ir.moalemyar.app.ui.home

import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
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

private fun formatReadingDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return if (safe < 60) {
        "${safe.toPersianDigits()} ثانیه"
    } else {
        val m = safe / 60
        val s = safe % 60
        "${m.toPersianDigits()}:${s.toString().padStart(2, '0').toPersianDigits()} دقیقه"
    }
}

private fun readingFluencyInfo(wpm: Int): Pair<String, Color> = when {
    wpm >= 80 -> "روان و مسلط" to MoalemYarColors.Emerald
    wpm >= 55 -> "خوب و در حال رشد" to MoalemYarColors.Turquoise
    wpm > 0 -> "نیاز به تمرین" to MoalemYarColors.GoldDeep
    else -> "—" to MoalemYarColors.MutedInk
}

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
        val maxWpm = checks.maxOfOrNull { it.wpm } ?: 0
        val assessedStudents = checks.map { it.studentId }.distinct().size
        // محاسبه دقیق روند تغییر هر دانش‌آموز بر اساس تاریخ شمسی و سپس شناسه (سازگار با ثبت با تاریخ قبلی)
        val deltaByCheckId = mutableMapOf<Long, Int>()
        checks.groupBy { it.studentId }.values.forEach { stuChecks ->
            val sortedAsc = stuChecks.sortedWith(compareBy({ it.dateShamsi.toAsciiDigits() }, { it.id }))
            for (i in 1 until sortedAsc.size) {
                deltaByCheckId[sortedAsc[i].id] = sortedAsc[i].wpm - sortedAsc[i - 1].wpm
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "خلاصه سرعت روان‌خوانی کلاس",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReadingSummaryStatTile(
                            title = "میانگین کلاس",
                            value = "${avgWpm.toPersianDigits()}",
                            unit = "کلمه/دقیقه",
                            accent = MoalemYarColors.GoldLight,
                            modifier = Modifier.weight(1f)
                        )
                        ReadingSummaryStatTile(
                            title = "بالاترین سرعت",
                            value = "${maxWpm.toPersianDigits()}",
                            unit = "کلمه/دقیقه",
                            accent = Color(0xFF7BE4C3),
                            modifier = Modifier.weight(1f)
                        )
                        ReadingSummaryStatTile(
                            title = "سنجش ثبت‌شده",
                            value = "${checks.size.toPersianDigits()}",
                            unit = "${assessedStudents.toPersianDigits()} دانش‌آموز",
                            accent = MoalemYarColors.Ivory,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        items(checks, key = { it.id }) { rec ->
            val (fluencyLabel, speedColor) = readingFluencyInfo(rec.wpm)
            val delta = deltaByCheckId[rec.id]
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(17.dp)),
                shape = RoundedCornerShape(17.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(rec.studentName, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            Text(
                                "${rec.passageTitle} • ${rec.dateShamsi.toPersianDigits()}",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 11.sp
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(speedColor)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${rec.wpm.toPersianDigits()} کلمه/دقیقه",
                                    color = MoalemYarColors.OnDark,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = fluencyLabel,
                                color = speedColor,
                                fontSize = 9.8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "تعداد کلمات: ${rec.wordsCount.toPersianDigits()}  •  زمان: ${formatReadingDuration(rec.durationSeconds)}",
                            color = MoalemYarColors.Ink,
                            fontSize = 11.2.sp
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Cream.copy(alpha = 0.7f))
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "نکات روان‌خوانی و املا: ${rec.errorsNote}",
                                color = MoalemYarColors.ForestDeep.copy(alpha = 0.88f),
                                fontSize = 11.sp
                            )
                        }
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
                description = "با زمان‌سنج دقیق داخلی، سرعت قرائت هر دانش‌آموز (کلمه در دقیقه) و نکات املایی را ثبت و پیگیری کنید.",
                actionLabel = "ثبت اولین سنجش",
                onAction = onAddReadingCheck,
                testTag = "edu_reading_empty"
            )
        }
    }
}

@Composable
private fun ReadingSummaryStatTile(
    title: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
            fontSize = 9.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = unit,
            color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    val initialSec = (existing?.durationSeconds ?: 0).coerceAtLeast(0)
    var selectedStudentId by remember(existing, students) { mutableStateOf(existing?.studentId ?: students.firstOrNull()?.id) }
    var passageTitle by remember(existing) { mutableStateOf(existing?.passageTitle.orEmpty()) }
    var wordsText by remember(existing) { mutableStateOf((existing?.wordsCount ?: 100).toString()) }
    var elapsedSec by remember(existing) { mutableIntStateOf(initialSec) }
    var totalElapsedMs by remember(existing) { mutableLongStateOf(initialSec * 1000L) }
    var accumulatedMs by remember(existing) { mutableLongStateOf(initialSec * 1000L) }
    var timerBaseMs by remember(existing) { mutableLongStateOf(0L) }
    var manualSecText by remember(existing) { mutableStateOf(if (initialSec > 0) initialSec.toString() else "") }
    var timerRunning by remember(existing) { mutableStateOf(false) }
    var errorsNote by remember(existing) { mutableStateOf(existing?.errorsNote.orEmpty()) }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.dateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
    var error by remember { mutableStateOf<String?>(null) }

    // جلوگیری از خاموش شدن صفحه هنگام زمان‌سنجی زنده قرائت دانش‌آموز
    val view = LocalView.current
    DisposableEffect(timerRunning) {
        val prev = view.keepScreenOn
        if (timerRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    // زمان‌سنج دقیق مبتنی بر ساعت یکنواخت سیستم (SystemClock.elapsedRealtime) بدون انحراف یا عقب‌ماندگی
    LaunchedEffect(timerRunning) {
        if (timerRunning) {
            if (timerBaseMs == 0L) {
                timerBaseMs = SystemClock.elapsedRealtime()
            }
            while (timerRunning) {
                val now = SystemClock.elapsedRealtime()
                val total = (accumulatedMs + (now - timerBaseMs)).coerceAtLeast(0L)
                totalElapsedMs = total
                val wholeSec = (total / 1000L).toInt()
                if (wholeSec != elapsedSec) {
                    elapsedSec = wholeSec
                    manualSecText = wholeSec.toString()
                }
                delay(100L)
            }
        }
    }

    fun pauseTimer(): Int {
        val total = if (timerRunning && timerBaseMs > 0L) {
            (accumulatedMs + (SystemClock.elapsedRealtime() - timerBaseMs)).coerceAtLeast(0L)
        } else {
            totalElapsedMs
        }
        accumulatedMs = total
        totalElapsedMs = total
        val roundedSec = if (total > 0L) ((total + 500L) / 1000L).toInt() else 0
        elapsedSec = roundedSec
        manualSecText = if (roundedSec > 0) roundedSec.toString() else ""
        timerRunning = false
        timerBaseMs = 0L
        return roundedSec
    }

    fun startTimer() {
        val currentMs = if (manualSecText.isBlank() && accumulatedMs == 0L) 0L else accumulatedMs
        accumulatedMs = currentMs
        totalElapsedMs = currentMs
        timerBaseMs = SystemClock.elapsedRealtime()
        timerRunning = true
        error = null
    }

    fun adjustSeconds(deltaSec: Int) {
        if (timerRunning) pauseTimer()
        val baseSec = manualSecText.toAsciiDigits().toIntOrNull() ?: elapsedSec
        val nextSec = (baseSec + deltaSec).coerceIn(0, 3600)
        elapsedSec = nextSec
        accumulatedMs = nextSec * 1000L
        totalElapsedMs = accumulatedMs
        manualSecText = if (nextSec > 0) nextSec.toString() else ""
        error = null
    }

    fun resetTimer() {
        timerRunning = false
        timerBaseMs = 0L
        accumulatedMs = 0L
        totalElapsedMs = 0L
        elapsedSec = 0
        manualSecText = ""
        error = null
    }

    val parsedWords = wordsText.toAsciiDigits().toIntOrNull() ?: 0
    val parsedDuration = if (timerRunning) {
        ((totalElapsedMs + 500L) / 1000L).toInt()
    } else {
        manualSecText.toAsciiDigits().toIntOrNull() ?: 0
    }
    val liveWpm = if (parsedWords > 0 && (if (timerRunning) totalElapsedMs >= 2000L else parsedDuration > 0)) {
        val secForCalc = if (timerRunning) totalElapsedMs / 1000.0 else parsedDuration.toDouble()
        kotlin.math.round(parsedWords * 60.0 / secForCalc).toInt().coerceAtLeast(1)
    } else 0
    val (liveFluencyLabel, liveFluencyColor) = readingFluencyInfo(liveWpm)

    val pulseAlpha = if (timerRunning) {
        val transition = rememberInfiniteTransition(label = "reading_timer_pulse")
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        ).value
    } else {
        1f
    }

    AlertDialog(
        onDismissRequest = {
            if (!timerRunning) {
                onDismiss()
            }
        },
        properties = DialogProperties(dismissOnClickOutside = !timerRunning),
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    if (existing == null) "سنجش روان‌خوانی و املا" else "ویرایش سنجش روان‌خوانی",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (students.isNotEmpty()) {
                    StudentSelectorField(
                        students = students,
                        selectedStudentId = selectedStudentId,
                        onSelectStudent = { selectedStudentId = it; error = null },
                        label = "دانش‌آموز",
                        testTag = "reading_student_selector",
                        gridColumns = 3
                    )
                } else {
                    Text(
                        "هنوز دانش‌آموزی در این کلاس ثبت نشده است.",
                        color = Color(0xFFFFB4AB),
                        fontSize = 11.5.sp
                    )
                }

                // زمان‌سنج دقیق زنده قرائت
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.Forest)
                        .border(
                            width = if (timerRunning) 1.3.dp else 1.dp,
                            color = if (timerRunning) Color(0xFF4CD9A4) else MoalemYarColors.Gold.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(11.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val displayTotalSec = (totalElapsedMs / 1000L).toInt().coerceAtLeast(0)
                        val mins = displayTotalSec / 60
                        val secs = displayTotalSec % 60
                        val tenths = ((totalElapsedMs % 1000L) / 100L).toInt()
                        val reachedOneMin = displayTotalSec >= 60

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .alpha(if (timerRunning) pulseAlpha else 1f)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                timerRunning -> Color(0xFF4CD9A4)
                                                totalElapsedMs > 0L -> MoalemYarColors.Gold
                                                else -> MoalemYarColors.Ivory.copy(alpha = 0.4f)
                                            }
                                        )
                                )
                                Text(
                                    text = when {
                                        timerRunning -> "در حال سنجش..."
                                        totalElapsedMs > 0L -> "متوقف‌شده"
                                        else -> "آماده شروع"
                                    },
                                    color = if (timerRunning) Color(0xFF7BE4C3) else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (reachedOneMin) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MoalemYarColors.Gold.copy(alpha = 0.22f))
                                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "۱ دقیقه گذشت ✓",
                                        color = MoalemYarColors.GoldLight,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "${mins.toString().padStart(2, '0').toPersianDigits()}:${secs.toString().padStart(2, '0').toPersianDigits()}",
                                        color = MoalemYarColors.GoldLight,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 26.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = ".${tenths.toPersianDigits()}",
                                        color = MoalemYarColors.GoldLight.copy(alpha = 0.72f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(bottom = 3.dp, start = 1.dp)
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    if (liveWpm > 0) "${liveWpm.toPersianDigits()} کلمه/دقیقه" else "— کلمه/دقیقه",
                                    color = MoalemYarColors.OnDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                                if (liveWpm > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(liveFluencyColor)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            liveFluencyLabel,
                                            color = MoalemYarColors.OnDark,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { if (timerRunning) pauseTimer() else startTimer() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timerRunning) MoalemYarColors.GoldDeep else MoalemYarColors.Emerald,
                                    contentColor = MoalemYarColors.OnDark
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1.35f).heightIn(min = 48.dp).testTag("reading_timer_toggle")
                            ) {
                                Icon(
                                    if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (timerRunning) "توقف زمان‌سنج" else "شروع زمان‌سنج",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    if (timerRunning) "توقف" else if (totalElapsedMs > 0L) "ادامه" else "شروع",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                onClick = { adjustSeconds(-5) },
                                shape = RoundedCornerShape(10.dp),
                                color = MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f)),
                                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text("-۵ث", color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                onClick = { adjustSeconds(5) },
                                shape = RoundedCornerShape(10.dp),
                                color = MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f)),
                                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text("+۵ث", color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = { resetTimer() },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).testTag("reading_timer_reset")
                            ) {
                                Icon(
                                    Icons.Default.RestartAlt,
                                    contentDescription = "صفر کردن زمان‌سنج",
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                EditableDropdownField(
                    value = passageTitle,
                    onValueChange = { passageTitle = it; error = null },
                    label = "عنوان متن / درس فارسی",
                    placeholder = "انتخاب یا نوشتن عنوان متن",
                    options = FieldPresetOptions.readingPassagePresets,
                    gridColumns = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = wordsText,
                        onValueChange = { raw ->
                            wordsText = raw.toAsciiDigits().filter { it.isDigit() }.take(4)
                            error = null
                        },
                        label = "تعداد کلمات",
                        options = FieldPresetOptions.readingWordCountPresets,
                        displayPersianDigits = true,
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = manualSecText,
                        onValueChange = { newVal ->
                            val clean = newVal.toAsciiDigits().filter { it.isDigit() }.take(4)
                            if (timerRunning) {
                                timerRunning = false
                                timerBaseMs = 0L
                            }
                            manualSecText = clean
                            val parsed = clean.toIntOrNull() ?: 0
                            elapsedSec = parsed.coerceIn(0, 3600)
                            accumulatedMs = elapsedSec * 1000L
                            totalElapsedMs = accumulatedMs
                            error = null
                        },
                        label = "مدت (ثانیه)",
                        options = FieldPresetOptions.readingDurationPresets,
                        displayPersianDigits = true,
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                }

                PersianDateQuickInput(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ (شمسی)",
                    todayShamsi = defaultDateShamsi
                )
                OutlinedTextField(
                    value = errorsNote,
                    onValueChange = { errorsNote = it },
                    label = { Text("غلط‌های املایی / نکات تلفظ (اختیاری)") },
                    placeholder = { Text("مثلاً: مکث در سطر سوم، اشتباه در کلمه «صفت»...", fontSize = 11.sp) },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sid = selectedStudentId
                    val finalDuration = if (timerRunning) pauseTimer() else (manualSecText.toAsciiDigits().toIntOrNull() ?: 0)
                    val finalWords = wordsText.toAsciiDigits().toIntOrNull() ?: 0
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi, allowBlank = false)
                    when {
                        sid == null -> error = "ابتدا دانش‌آموزی در کلاس ثبت کنید."
                        passageTitle.isBlank() -> error = "عنوان متن را وارد کنید."
                        finalWords !in 1..5000 -> error = "تعداد کلمات باید بین ۱ تا ۵۰۰۰ باشد."
                        finalDuration !in 1..3600 -> error = "مدت قرائت باید بین ۱ تا ۳۶۰۰ ثانیه باشد."
                        dateErr != null || normDate == null -> error = dateErr
                        else -> onSave(sid, normDate, passageTitle.trim(), finalWords, finalDuration, errorsNote.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text(if (existing == null) "ثبت سنجش" else "ذخیره تغییرات", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = { timerRunning = false; onDismiss() }) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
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
    var expandedScoreStudentId by remember(exam.id) { mutableStateOf<Long?>(null) }
    val supportsHalfToggle = maxScore == null || maxScore <= 40f
    var useHalfStepScores by remember(exam.id, maxScore) {
        mutableStateOf(maxScore != null && (maxScore <= 10f || (maxScore % 1f) != 0f))
    }
    val scoreOptions = remember(maxScore, useHalfStepScores) {
        buildExamScoreOptions(maxScore = maxScore, halfStep = supportsHalfToggle && useHalfStepScores)
    }
    val focusManager = LocalFocusManager.current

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
                                Box {
                                    CompactExamScoreInput(
                                        value = scoreText,
                                        maxScoreLabel = maxScoreLabel,
                                        isError = rowErr != null,
                                        isDropdownExpanded = expandedScoreStudentId == stu.id,
                                        testTag = "exam_score_input_${stu.id}",
                                        onToggleDropdown = {
                                            focusManager.clearFocus()
                                            expandedScoreStudentId = if (expandedScoreStudentId == stu.id) null else stu.id
                                        },
                                        onValueChange = { raw ->
                                            scoreDrafts[stu.id] = normalizeScoreInput(raw)
                                            dirtyIds[stu.id] = true
                                            rowErrors.remove(stu.id)
                                        }
                                    )

                                    ExamScoreGridDropdownMenu(
                                        expanded = expandedScoreStudentId == stu.id,
                                        options = scoreOptions,
                                        selectedValue = scoreText,
                                        supportsHalfToggle = supportsHalfToggle,
                                        useHalfStep = useHalfStepScores,
                                        testTagPrefix = "exam_score_grid_${stu.id}",
                                        onToggleHalfStep = { useHalfStepScores = !useHalfStepScores },
                                        onSelectScore = { chosen ->
                                            scoreDrafts[stu.id] = chosen
                                            dirtyIds[stu.id] = true
                                            rowErrors.remove(stu.id)
                                            expandedScoreStudentId = null
                                        },
                                        onClearScore = {
                                            scoreDrafts[stu.id] = ""
                                            dirtyIds[stu.id] = true
                                            rowErrors.remove(stu.id)
                                            expandedScoreStudentId = null
                                        },
                                        onDismiss = { expandedScoreStudentId = null }
                                    )
                                }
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

private fun formatExamScoreValue(value: Float): String {
    return if (value % 1f == 0f) {
        value.toInt().toString()
    } else {
        "%.2f".format(java.util.Locale.US, value).trimEnd('0').trimEnd('.')
    }
}

private fun buildExamScoreOptions(maxScore: Float?, halfStep: Boolean): List<String> {
    val safeMax = (maxScore ?: 20f).coerceAtLeast(1f)
    val result = mutableListOf<Float>()
    when {
        safeMax > 100f -> {
            val step = when {
                safeMax <= 250f -> 5
                safeMax <= 500f -> 10
                else -> 25
            }
            result.add(safeMax)
            val start = (safeMax.toInt() / step) * step
            var cur = start
            while (cur >= 0) {
                if (kotlin.math.abs(cur - safeMax) > 0.001f) result.add(cur.toFloat())
                cur -= step
            }
            if (result.lastOrNull() != 0f) result.add(0f)
        }
        halfStep -> {
            val topHalf = kotlin.math.floor(safeMax * 2f + 0.0001f).toInt()
            if (safeMax - (topHalf / 2f) > 0.01f) result.add(safeMax)
            for (h in topHalf downTo 0) {
                result.add(h / 2f)
            }
        }
        else -> {
            val topInt = kotlin.math.floor(safeMax + 0.0001f).toInt()
            if (safeMax - topInt > 0.01f) result.add(safeMax)
            for (n in topInt downTo 0) {
                result.add(n.toFloat())
            }
        }
    }
    return result.distinct().map { formatExamScoreValue(it) }
}

@Composable
private fun ExamScoreGridDropdownMenu(
    expanded: Boolean,
    options: List<String>,
    selectedValue: String,
    supportsHalfToggle: Boolean,
    useHalfStep: Boolean,
    testTagPrefix: String,
    onToggleHalfStep: () -> Unit,
    onSelectScore: (String) -> Unit,
    onClearScore: () -> Unit,
    onDismiss: () -> Unit
) {
    val normalizedSelected = remember(selectedValue) {
        val parsed = selectedValue.trim().toAsciiDigits().replace('٫', '.').toFloatOrNull()
        parsed?.let { formatExamScoreValue(it) } ?: ""
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .width(182.dp)
            .background(MoalemYarColors.ForestDeep)
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .testTag("${testTagPrefix}_panel")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (supportsHalfToggle) {
                        Surface(
                            onClick = onToggleHalfStep,
                            shape = RoundedCornerShape(8.dp),
                            color = if (useHalfStep) MoalemYarColors.Emerald else MoalemYarColors.Forest,
                            border = BorderStroke(
                                0.8.dp,
                                if (useHalfStep) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_half_toggle")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (useHalfStep) "۰٫۵" else "۱",
                                    color = if (useHalfStep) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "نمره",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selectedValue.isNotBlank()) {
                            IconButton(
                                onClick = onClearScore,
                                modifier = Modifier.testTag("${testTagPrefix}_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = "پاک کردن نمره",
                                    tint = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("${testTagPrefix}_close")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن لیست نمره",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 152.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    options.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowItems.forEach { scoreStr ->
                                val isSelected = normalizedSelected.isNotEmpty() && normalizedSelected == scoreStr
                                val displayLabel = scoreStr.replace('.', '٫').toPersianDigits()
                                Surface(
                                    onClick = { onSelectScore(scoreStr) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) MoalemYarColors.Emerald else MoalemYarColors.Forest,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.1.dp else 0.6.dp,
                                        color = if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("${testTagPrefix}_opt_$scoreStr")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = displayLabel,
                                            color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactExamScoreInput(
    value: String,
    maxScoreLabel: String?,
    isError: Boolean,
    isDropdownExpanded: Boolean,
    testTag: String,
    onToggleDropdown: () -> Unit,
    onValueChange: (String) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> Color(0xFFFFB4AB)
        focused || isDropdownExpanded -> MoalemYarColors.Gold
        value.isNotBlank() -> MoalemYarColors.Gold.copy(alpha = 0.6f)
        else -> MoalemYarColors.Ivory.copy(alpha = 0.25f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MoalemYarColors.ForestDeep)
                .border(if (focused || isError || isDropdownExpanded) 1.3.dp else 0.9.dp, borderColor, RoundedCornerShape(11.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleDropdown)
                    .padding(horizontal = 6.dp)
                    .testTag("${testTag}_dropdown_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = if (isDropdownExpanded) "بستن لیست نمره" else "باز کردن لیست نمره",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (isDropdownExpanded) 180f else 0f)
                )
            }
            Box(
                modifier = Modifier
                    .width(42.dp)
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
                    value = value.replace('.', '٫').toPersianDigits(),
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(
                        color = if (isError) Color(0xFFFFB4AB) else MoalemYarColors.GoldLight,
                        fontSize = 14.5.sp,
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
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onToggleDropdown)
                        .padding(start = 2.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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
            } else {
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}

