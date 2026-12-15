package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.ClassEventItem
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.data.local.WeeklyLessonRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits

private val CAL_MONTH_NAMES = listOf(
    "فروردین", "اردیبهشت", "خرداد",
    "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر",
    "دی", "بهمن", "اسفند"
)

private val CAL_WEEKDAYS_SHORT = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

private fun persianCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

internal fun formatYearMonthTitle(year: Int, monthZeroBased: Int): String {
    val mName = CAL_MONTH_NAMES.getOrElse(monthZeroBased.coerceIn(0, 11)) { "" }
    return "$mName ${year.toPersianDigits()}"
}

internal fun persianMonthDaysCount(year: Int, monthZeroBased: Int): Int {
    val c = persianCal().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return c.getActualMaximum(Calendar.DAY_OF_MONTH)
}

internal fun shiftYearMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
    val c = persianCal().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return c.get(Calendar.YEAR) to c.get(Calendar.MONTH)
}

internal fun LazyListScope.persianMonthlyCalendarItems(
    monthYear: Int,
    monthZeroBased: Int,
    selectedDay: Int,
    todayAscii: String,
    reminders: List<LocalReminder>,
    events: List<ClassEventItem>,
    exams: List<ExamRecord>,
    assignments: List<AssignmentRecord>,
    weeklyLessons: List<WeeklyLessonRecord>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onAddReminderForDate: (String) -> Unit
) {
    val daysInMonth = persianMonthDaysCount(monthYear, monthZeroBased)
    val clampedDay = selectedDay.coerceIn(1, daysInMonth)
    val firstDayCal = persianCal().apply {
        set(Calendar.YEAR, monthYear)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    // شنبه = 0 ... جمعه = 6
    val firstOffset = when (firstDayCal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        Calendar.FRIDAY -> 6
        else -> 0
    }

    val yearMonthPrefix = "$monthYear/${(monthZeroBased + 1).toString().padStart(2, '0')}"
    fun dayDateAscii(day: Int): String = "$yearMonthPrefix/${day.toString().padStart(2, '0')}"

    val reminderDays = reminders.map { rem ->
        val c = persianCal().apply { timeInMillis = rem.dueAt }
        formatNumericPersianDate(c)
    }.toSet()
    val eventDays = events.map { it.eventDateShamsi.toAsciiDigits() }.toSet()
    val examDays = exams.map { it.examDateShamsi.toAsciiDigits() }.toSet()
    val assignDays = assignments.map { it.dueDateShamsi.toAsciiDigits() }.toSet()

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("cal_prev_month")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل", tint = MoalemYarColors.ForestDeep)
                    }
                    Text(
                        text = formatYearMonthTitle(monthYear, monthZeroBased),
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    IconButton(onClick = onNextMonth, modifier = Modifier.testTag("cal_next_month")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد", tint = MoalemYarColors.ForestDeep)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    CAL_WEEKDAYS_SHORT.forEach { wd ->
                        Text(
                            text = wd,
                            color = MoalemYarColors.MutedInk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val totalCells = firstOffset + daysInMonth
                val rowCount = (totalCells + 6) / 7
                for (r in 0 until rowCount) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - firstOffset + 1
                            if (dayNum !in 1..daysInMonth) {
                                Spacer(Modifier.weight(1f).heightIn(min = 42.dp))
                            } else {
                                val dStr = dayDateAscii(dayNum)
                                val isToday = dStr == todayAscii
                                val isSelected = dayNum == clampedDay
                                val hasRem = dStr in reminderDays
                                val hasEvent = dStr in eventDays
                                val hasExamOrAssign = dStr in examDays || dStr in assignDays

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) MoalemYarColors.Emerald else if (isToday) MoalemYarColors.Gold.copy(alpha = 0.22f) else MoalemYarColors.Cream)
                                        .border(
                                            width = if (isToday || isSelected) 1.dp else 0.dp,
                                            color = if (isSelected) MoalemYarColors.Gold else if (isToday) MoalemYarColors.Emerald else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectDay(dayNum) }
                                        .padding(vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toPersianDigits(),
                                        color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                        fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                    if (hasRem || hasEvent || hasExamOrAssign) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasRem) Box(Modifier.size(5.dp).clip(CircleShape).background(MoalemYarColors.Gold))
                                            if (hasEvent) Box(Modifier.size(5.dp).clip(CircleShape).background(MoalemYarColors.Turquoise))
                                            if (hasExamOrAssign) Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF9E2A2B)))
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

    val chosenDateAscii = dayDateAscii(clampedDay)
    val chosenCal = persianCal().apply {
        set(Calendar.YEAR, monthYear)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, clampedDay)
    }
    val chosenWeekday = (chosenCal.get(Calendar.DAY_OF_WEEK) % 7 + 1)
    val dayReminders = reminders.filter {
        formatNumericPersianDate(persianCal().apply { timeInMillis = it.dueAt }) == chosenDateAscii
    }
    val dayEvents = events.filter { it.eventDateShamsi.toAsciiDigits() == chosenDateAscii }
    val dayExams = exams.filter { it.examDateShamsi.toAsciiDigits() == chosenDateAscii }
    val dayAssignments = assignments.filter { it.dueDateShamsi.toAsciiDigits() == chosenDateAscii }
    val dayLessons = if (chosenWeekday in 1..6) weeklyLessons.filter { it.weekday == chosenWeekday } else emptyList()

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "برنامه روز ${clampedDay.toPersianDigits()} ${formatYearMonthTitle(monthYear, monthZeroBased)}",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                    Button(
                        onClick = { onAddReminderForDate(chosenDateAscii) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(3.dp))
                        Text("یادآور این روز", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (dayReminders.isEmpty() && dayEvents.isEmpty() && dayExams.isEmpty() && dayAssignments.isEmpty() && dayLessons.isEmpty()) {
                    Text("برای این تاریخ موردی ثبت نشده است.", color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.5.sp)
                } else {
                    dayReminders.forEach {
                        Text("• یادآور: ${it.title}" + if (it.completed) " (انجام‌شده)" else "", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                    }
                    dayEvents.forEach {
                        Text("• رویداد: ${it.title} (${it.category})", color = MoalemYarColors.Ivory, fontSize = 11.5.sp)
                    }
                    dayExams.forEach {
                        Text("• آزمون: ${it.title} (${it.subject})", color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    dayAssignments.forEach {
                        Text("• موعد تکلیف: ${it.title}", color = MoalemYarColors.IvoryLight, fontSize = 11.5.sp)
                    }
                    if (dayLessons.isNotEmpty()) {
                        Text(
                            "• برنامه زنگ‌های کلاس: " + dayLessons.sortedBy { it.period }.joinToString("، ") { it.subject },
                            color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
