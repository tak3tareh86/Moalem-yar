package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.ClassEventItem
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.data.local.WeeklyLessonRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.PersianHolidayCalendar
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits

private val CAL_MONTH_NAMES = listOf(
    "فروردین", "اردیبهشت", "خرداد",
    "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر",
    "دی", "بهمن", "اسفند"
)

private val CAL_WEEKDAYS_FULL = listOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
)

private val HolidayCrimson = Color(0xFFC62828)
private val HolidayCrimsonDark = Color(0xFFB71C1C)
private val HolidaySurfaceLight = Color(0xFFFDECEC)
private val HolidayBorderLight = Color(0xFFE57373)

private fun persianCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

internal fun formatYearMonthTitle(year: Int, monthZeroBased: Int): String {
    val mName = CAL_MONTH_NAMES.getOrElse(monthZeroBased.coerceIn(0, 11)) { "" }
    return "$mName ${year.toPersianDigits()}"
}

internal fun persianMonthDaysCount(year: Int, monthZeroBased: Int): Int {
    val c = persianCal().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return c.getActualMaximum(Calendar.DAY_OF_MONTH)
}

internal fun shiftYearMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
    val c = persianCal().apply {
        clear()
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
    onJumpToToday: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onToggleReminderCompleted: (LocalReminder) -> Unit,
    onAddReminderForDate: (String) -> Unit
) {
    val daysInMonth = persianMonthDaysCount(monthYear, monthZeroBased)
    val clampedDay = selectedDay.coerceIn(1, daysInMonth)
    val monthOneBased = monthZeroBased + 1

    val firstDayCal = persianCal().apply {
        clear()
        set(Calendar.YEAR, monthYear)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 12)
    }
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

    val yearMonthPrefix = "$monthYear/${monthOneBased.toString().padStart(2, '0')}"
    fun dayDateAscii(day: Int): String = "$yearMonthPrefix/${day.toString().padStart(2, '0')}"

    val dayMetas = (1..daysInMonth).associateWith { day ->
        PersianHolidayCalendar.getDayMeta(monthYear, monthOneBased, day)
    }
    val monthOfficialHolidays = (1..daysInMonth).mapNotNull { day ->
        val meta = dayMetas[day]
        if (meta != null && meta.isOfficialHoliday) day to meta.holidayTitles else null
    }

    val reminderDays = reminders.map { rem ->
        val c = persianCal().apply { timeInMillis = rem.dueAt }
        formatNumericPersianDate(c)
    }.toSet()
    val eventDays = events.map { it.eventDateShamsi.toAsciiDigits() }.toSet()
    val examDays = exams.map { it.examDateShamsi.toAsciiDigits() }.toSet()
    val assignDays = assignments.map { it.dueDateShamsi.toAsciiDigits() }.toSet()

    val todayParts = todayAscii.toAsciiDigits().split("/")
    val todayY = todayParts.getOrNull(0)?.toIntOrNull()
    val todayM = todayParts.getOrNull(1)?.toIntOrNull()?.minus(1)
    val todayD = todayParts.getOrNull(2)?.toIntOrNull()
    val isViewingToday = monthYear == todayY && monthZeroBased == todayM && clampedDay == todayD
    val (seasonTitle, seasonSub) = PersianHolidayCalendar.getSeasonInfo(monthOneBased)

    item {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = MoalemYarColors.Gold.copy(alpha = 0.22f),
                    spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.28f)
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
            ) {
                // هدر زیبای تقویم ماهانه
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarGradients.darkSurface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.42f))
                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        ) {
                            IconButton(
                                onClick = onPrevMonth,
                                modifier = Modifier.testTag("cal_prev_month")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "ماه قبل",
                                    tint = MoalemYarColors.GoldLight
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatYearMonthTitle(monthYear, monthZeroBased),
                                color = MoalemYarColors.GoldLight,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.5.sp
                            )
                            Text(
                                text = "$seasonTitle • $seasonSub",
                                color = MoalemYarColors.OnDark.copy(alpha = 0.85f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.42f))
                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        ) {
                            IconButton(
                                onClick = onNextMonth,
                                modifier = Modifier.testTag("cal_next_month")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "ماه بعد",
                                    tint = MoalemYarColors.GoldLight
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarHeaderBadge(
                                text = "${monthOfficialHolidays.size.toPersianDigits()} تعطیل رسمی",
                                bgColor = HolidayCrimson.copy(alpha = 0.88f),
                                textColor = Color.White
                            )
                            val monthReminderCount = (1..daysInMonth).count { dayDateAscii(it) in reminderDays }
                            CalendarHeaderBadge(
                                text = "${monthReminderCount.toPersianDigits()} روز یادآور",
                                bgColor = MoalemYarColors.Gold.copy(alpha = 0.25f),
                                textColor = MoalemYarColors.GoldLight
                            )
                        }

                        if (!isViewingToday) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MoalemYarColors.Gold)
                                    .clickable { onJumpToToday() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("cal_jump_today"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Today,
                                    contentDescription = "برو به امروز",
                                    tint = MoalemYarColors.ForestDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "امروز",
                                    color = MoalemYarColors.ForestDeep,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // نوار نام کامل روزهای هفته (جمعه با رنگ قرمز)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val headerFontSize = when {
                            maxWidth < 310.dp -> 8.sp
                            maxWidth < 360.dp -> 9.sp
                            else -> 10.sp
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(MoalemYarColors.Cream)
                                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                                .padding(horizontal = 3.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CAL_WEEKDAYS_FULL.forEachIndexed { idx, wd ->
                                val isFridayCol = idx == 6
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (isFridayCol) HolidaySurfaceLight else Color.Transparent)
                                        .padding(vertical = 4.dp, horizontal = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = wd,
                                        color = if (isFridayCol) HolidayCrimsonDark else MoalemYarColors.ForestDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = headerFontSize,
                                        letterSpacing = (-0.2).sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }

                    // شبکه روزهای ماه
                    val totalCells = firstOffset + daysInMonth
                    val rowCount = (totalCells + 6) / 7
                    for (r in 0 until rowCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstOffset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(Modifier.weight(1f).heightIn(min = 50.dp))
                                } else {
                                    val dStr = dayDateAscii(dayNum)
                                    val meta = dayMetas[dayNum]
                                    val isRedDay = meta?.isRedDay == true || c == 6
                                    val isOfficialHoliday = meta?.isOfficialHoliday == true
                                    val hasOccasion = meta?.schoolOccasionTitles?.isNotEmpty() == true
                                    val isToday = dStr == todayAscii
                                    val isSelected = dayNum == clampedDay
                                    val hasRem = dStr in reminderDays
                                    val hasEvent = dStr in eventDays
                                    val hasExamOrAssign = dStr in examDays || dStr in assignDays

                                    val cellModifier = when {
                                        isSelected && isRedDay -> Modifier.background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFD32F2F), Color(0xFF8E1616))
                                            )
                                        )
                                        isSelected -> Modifier.background(
                                            Brush.verticalGradient(
                                                listOf(MoalemYarColors.EmeraldLight, MoalemYarColors.ForestDeep)
                                            )
                                        )
                                        isRedDay -> Modifier.background(HolidaySurfaceLight)
                                        isToday -> Modifier.background(MoalemYarColors.Gold.copy(alpha = 0.24f))
                                        else -> Modifier.background(MoalemYarColors.Cream.copy(alpha = 0.72f))
                                    }

                                    val borderColor = when {
                                        isSelected -> MoalemYarColors.Gold
                                        isToday -> MoalemYarColors.Emerald
                                        isOfficialHoliday -> HolidayCrimson.copy(alpha = 0.75f)
                                        isRedDay -> HolidayBorderLight.copy(alpha = 0.65f)
                                        else -> MoalemYarColors.Gold.copy(alpha = 0.16f)
                                    }
                                    val borderWidth = if (isSelected || isToday || isOfficialHoliday) 1.2.dp else 0.6.dp

                                    val dayTextColor = when {
                                        isSelected -> MoalemYarColors.GoldLight
                                        isRedDay -> HolidayCrimsonDark
                                        else -> MoalemYarColors.ForestDeep
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .then(cellModifier)
                                            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
                                            .clickable { onSelectDay(dayNum) }
                                            .padding(horizontal = 2.dp, vertical = 4.dp)
                                            .testTag("cal_day_$dayNum")
                                    ) {
                                        if (isOfficialHoliday) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MoalemYarColors.GoldLight else HolidayCrimson)
                                            )
                                        } else if (isToday) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Emerald)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.align(Alignment.Center),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = dayNum.toPersianDigits(),
                                                color = dayTextColor,
                                                fontWeight = if (isSelected || isToday || isRedDay) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontSize = 12.5.sp
                                            )
                                            if (hasRem || hasEvent || hasExamOrAssign || hasOccasion) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    if (hasRem) Box(Modifier.size(5.dp).clip(CircleShape).background(MoalemYarColors.Gold))
                                                    if (hasEvent) Box(Modifier.size(5.dp).clip(CircleShape).background(MoalemYarColors.Turquoise))
                                                    if (hasExamOrAssign) Box(Modifier.size(5.dp).clip(CircleShape).background(HolidayCrimson))
                                                    if (hasOccasion && !isOfficialHoliday) Box(Modifier.size(5.dp).clip(CircleShape).background(MoalemYarColors.Emerald))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // راهنمای رنگ‌های تقویم
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CalendarLegendItem(color = HolidayCrimson, label = "جمعه / تعطیل رسمی")
                        CalendarLegendItem(color = MoalemYarColors.Gold, label = "یادآور")
                        CalendarLegendItem(color = MoalemYarColors.Turquoise, label = "رویداد")
                        CalendarLegendItem(color = MoalemYarColors.Emerald, label = "مناسبت آموزشی")
                    }
                }
            }
        }
    }

    val chosenDateAscii = dayDateAscii(clampedDay)
    val chosenCal = persianCal().apply {
        clear()
        set(Calendar.YEAR, monthYear)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, clampedDay)
        set(Calendar.HOUR_OF_DAY, 12)
    }
    val selectedMeta = dayMetas[clampedDay] ?: PersianHolidayCalendar.getDayMeta(monthYear, monthOneBased, clampedDay)
    val chosenWeekday = (chosenCal.get(Calendar.DAY_OF_WEEK) % 7 + 1)
    val dayReminders = reminders.filter {
        formatNumericPersianDate(persianCal().apply { timeInMillis = it.dueAt }) == chosenDateAscii
    }
    val dayEvents = events.filter { it.eventDateShamsi.toAsciiDigits() == chosenDateAscii }
    val dayExams = exams.filter { it.examDateShamsi.toAsciiDigits() == chosenDateAscii }
    val dayAssignments = assignments.filter { it.dueDateShamsi.toAsciiDigits() == chosenDateAscii }
    val dayLessons = if (chosenWeekday in 1..6) weeklyLessons.filter { it.weekday == chosenWeekday } else emptyList()

    // کارت جزئیات روز انتخاب‌شده
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (selectedMeta.isRedDay) HolidayBorderLight.copy(alpha = 0.75f) else MoalemYarColors.Gold.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatFullPersianDate(chosenCal),
                            color = if (selectedMeta.isRedDay) Color(0xFFFFB4AB) else MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${selectedMeta.hijriLabel} هجری قمری",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onAddReminderForDate(chosenDateAscii) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("یادآور این روز", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (selectedMeta.isRedDay) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HolidayCrimson.copy(alpha = 0.24f))
                            .border(0.8.dp, HolidayBorderLight.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Celebration, contentDescription = "تعطیل", tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (selectedMeta.holidayTitles.isNotEmpty()) {
                                selectedMeta.holidayTitles.forEach { holidayName ->
                                    Text(
                                        text = "تعطیل رسمی: $holidayName",
                                        color = Color(0xFFFFDAD6),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    text = "تعطیل هفتگی (جمعه)",
                                    color = Color(0xFFFFDAD6),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (selectedMeta.schoolOccasionTitles.isNotEmpty()) {
                    selectedMeta.schoolOccasionTitles.forEach { occ ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(MoalemYarColors.Emerald.copy(alpha = 0.45f))
                                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                            Text("مناسبت آموزشی: $occ", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (dayReminders.isEmpty() && dayEvents.isEmpty() && dayExams.isEmpty() && dayAssignments.isEmpty() && dayLessons.isEmpty()) {
                    Text(
                        "برای این تاریخ برنامه یا یادآوری ثبت نشده است.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 11.5.sp
                    )
                } else {
                    dayReminders.forEach { rem ->
                        val remCal = persianCal().apply { timeInMillis = rem.dueAt }
                        val remTime = "${remCal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${remCal.get(Calendar.MINUTE).toString().padStart(2, '0')}".toPersianDigits()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MoalemYarColors.Forest)
                                .clickable { onToggleReminderCompleted(rem) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (rem.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = "تغییر وضعیت یادآور",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(19.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MoalemYarColors.Gold,
                                modifier = Modifier.size(15.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rem.title,
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (rem.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = "${rem.category} • ساعت $remTime" + if (rem.completed) " (انجام‌شده)" else "",
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    dayEvents.forEach { ev ->
                        CalendarDayEntryRow(
                            icon = Icons.Default.EventAvailable,
                            tint = MoalemYarColors.TurquoiseLight,
                            text = "رویداد: ${ev.title} (${ev.category})"
                        )
                    }
                    dayExams.forEach { ex ->
                        CalendarDayEntryRow(
                            icon = Icons.Default.Quiz,
                            tint = Color(0xFFFFB4AB),
                            text = "آزمون: ${ex.title} (${ex.subject})"
                        )
                    }
                    dayAssignments.forEach { asg ->
                        CalendarDayEntryRow(
                            icon = Icons.Default.Assignment,
                            tint = MoalemYarColors.IvoryLight,
                            text = "موعد تکلیف: ${asg.title}"
                        )
                    }
                    if (dayLessons.isNotEmpty()) {
                        val bellPrefix = if (selectedMeta.isRedDay) "زنگ‌های عادی این روز هفته (در روزهای غیرتعطیل): " else "برنامه زنگ‌های کلاس: "
                        CalendarDayEntryRow(
                            icon = Icons.Default.Schedule,
                            tint = MoalemYarColors.Gold,
                            text = bellPrefix + dayLessons.sortedBy { it.period }.joinToString("، ") { it.subject }
                        )
                    }
                }
            }
        }
    }

    // فهرست تعطیلات رسمی ماه جاری برای دسترسی سریع معلم
    if (monthOfficialHolidays.isNotEmpty()) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.9.dp, HolidayBorderLight.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "تعطیلات رسمی ${formatYearMonthTitle(monthYear, monthZeroBased)}",
                        color = HolidayCrimsonDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    monthOfficialHolidays.forEach { (hDay, titles) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (hDay == clampedDay) HolidaySurfaceLight else MoalemYarColors.Cream.copy(alpha = 0.7f))
                                .clickable { onSelectDay(hDay) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HolidayCrimson),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = hDay.toPersianDigits(),
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp
                                )
                            }
                            Text(
                                text = titles.joinToString(" • "),
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun CalendarHeaderBadge(text: String, bgColor: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = textColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@androidx.compose.runtime.Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = MoalemYarColors.MutedInk, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@androidx.compose.runtime.Composable
private fun CalendarDayEntryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.72f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(text, color = MoalemYarColors.Ivory, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
    }
}
