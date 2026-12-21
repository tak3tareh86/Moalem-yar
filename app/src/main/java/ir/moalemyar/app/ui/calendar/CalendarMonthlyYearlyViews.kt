package ir.moalemyar.app.ui.calendar

import android.icu.util.Calendar
import android.icu.util.ULocale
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AcademicMilestoneRecord
import ir.moalemyar.app.data.local.AcademicYearRecord
import ir.moalemyar.app.data.local.CalendarDayHolidaysSummary
import ir.moalemyar.app.data.local.CalendarHolidayRecord
import ir.moalemyar.app.data.local.CalendarMonthlyReviewSummary
import ir.moalemyar.app.data.local.CalendarPersonalizationPrefs
import ir.moalemyar.app.data.local.CalendarSourceModule
import ir.moalemyar.app.data.local.CalendarTimelineEntry
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.ui.home.formatYearMonthTitle
import ir.moalemyar.app.ui.home.persianMonthDaysCount
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.PersianHolidayCalendar
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits

private val CAL_WEEKDAYS_SHORT = listOf("شنبه", "یک", "دو", "سه", "چهار", "پنج", "جمعه")

internal fun LazyListScope.calendarMonthlyPlannerItems(
    monthYear: Int,
    monthZeroBased: Int,
    selectedDateShamsi: String,
    todayShamsi: String,
    prefs: CalendarPersonalizationPrefs,
    entriesByDate: Map<String, List<CalendarTimelineEntry>>,
    holidaysByDate: Map<String, CalendarDayHolidaysSummary>,
    monthlyReview: CalendarMonthlyReviewSummary,
    monthlyGoals: List<AcademicMilestoneRecord>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit,
    onAddEventForDate: (String) -> Unit,
    onAddTaskForDate: (String) -> Unit,
    onAddReminderForDate: (String) -> Unit,
    onToggleEntryComplete: (CalendarTimelineEntry) -> Unit,
    onEntryClick: (CalendarTimelineEntry) -> Unit,
    onOpenEntrySource: (CalendarTimelineEntry) -> Unit,
    onAddMonthlyGoal: () -> Unit,
    onToggleGoal: (AcademicMilestoneRecord) -> Unit,
    onDeleteGoal: (AcademicMilestoneRecord) -> Unit
) {
    val monthOneBased = monthZeroBased + 1
    val daysInMonth = persianMonthDaysCount(monthYear, monthZeroBased)
    val firstDayCal = Calendar.getInstance(ULocale("fa_IR@calendar=persian")).apply {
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
    val prefix = "${monthYear.toString().padStart(4, '0')}/${monthOneBased.toString().padStart(2, '0')}"
    fun dForDay(d: Int): String = "$prefix/${d.toString().padStart(2, '0')}"

    val (seasonTitle, seasonSub) = PersianHolidayCalendar.getSeasonInfo(monthOneBased)
    val cellHeight = if (prefs.compactLayout) 44.dp else 52.dp

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarColors.ForestDeep)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("cal_month_prev")) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل", tint = MoalemYarColors.GoldLight)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatYearMonthTitle(monthYear, monthZeroBased), color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text("$seasonTitle • $seasonSub", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 10.5.sp)
                        }
                        IconButton(onClick = onNextMonth, modifier = Modifier.testTag("cal_month_next")) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد", tint = MoalemYarColors.GoldLight)
                        }
                    }

                    if (!selectedDateShamsi.startsWith(prefix)) {
                        OutlinedButton(onClick = onJumpToday, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Today, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("برو به امروز", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        CAL_WEEKDAYS_SHORT.forEachIndexed { idx, label ->
                            val isFri = idx == 6 && prefs.showWeekends
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isFri) Color(0xFFFDECEC) else MoalemYarColors.Cream)
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = if (isFri) Color(0xFFB71C1C) else MoalemYarColors.ForestDeep, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    val totalCells = firstOffset + daysInMonth
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (c in 0 until 7) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - firstOffset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(Modifier.weight(1f).heightIn(min = cellHeight))
                                } else {
                                    val dStr = dForDay(dayNum)
                                    val hol = holidaysByDate[dStr]
                                    val dayEntries = entriesByDate[dStr].orEmpty()
                                    val isToday = dStr == todayShamsi
                                    val isSelected = dStr == selectedDateShamsi
                                    val isRed = (c == 6 && prefs.showWeekends) ||
                                        (prefs.showOfficialHolidays && hol?.isOfficialHoliday == true) ||
                                        (hol?.customHolidays?.any { it.holidayType == "school" || it.holidayType == "official" } == true)
                                    val hasOverdue = dayEntries.any { it.isOverdue }
                                    val dotColors = dayEntries.map { it.colorHex }.distinct().take(3)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = cellHeight)
                                            .clip(RoundedCornerShape(11.dp))
                                            .then(
                                                when {
                                                    isSelected && isRed -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFFD32F2F), Color(0xFF8E1616))))
                                                    isSelected -> Modifier.background(Brush.verticalGradient(listOf(MoalemYarColors.EmeraldLight, MoalemYarColors.ForestDeep)))
                                                    isRed -> Modifier.background(Color(0xFFFDECEC))
                                                    isToday -> Modifier.background(MoalemYarColors.Gold.copy(alpha = 0.25f))
                                                    else -> Modifier.background(MoalemYarColors.Cream.copy(alpha = 0.72f))
                                                }
                                            )
                                            .border(
                                                width = if (isSelected || isToday) 1.3.dp else 0.6.dp,
                                                color = when {
                                                    isSelected -> MoalemYarColors.Gold
                                                    isToday -> MoalemYarColors.Emerald
                                                    isRed -> Color(0xFFE57373)
                                                    else -> MoalemYarColors.Gold.copy(alpha = 0.18f)
                                                },
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                            .clickable { onSelectDate(dStr) }
                                            .padding(3.dp)
                                            .testTag("cal_month_day_$dayNum")
                                    ) {
                                        if (hasOverdue) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFC62828))
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.align(Alignment.Center),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                dayNum.toPersianDigits(),
                                                color = when {
                                                    isSelected -> MoalemYarColors.GoldLight
                                                    isRed -> Color(0xFFB71C1C)
                                                    else -> MoalemYarColors.ForestDeep
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || isToday || isRed) FontWeight.ExtraBold else FontWeight.SemiBold
                                            )
                                            if (dotColors.isNotEmpty()) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    dotColors.forEach { hex ->
                                                        Box(Modifier.size(5.dp).clip(CircleShape).background(parseCalendarHexColor(hex)))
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
            }
        }
    }

    // جزئیات روز انتخاب‌شده در ماه
    val chosenEntries = entriesByDate[selectedDateShamsi].orEmpty()
    val chosenHoliday = holidaysByDate[selectedDateShamsi]
    val chosenLabel = runCatching { formatFullPersianDate(parseNumericPersianDate(selectedDateShamsi)) }.getOrDefault(selectedDateShamsi)

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(chosenLabel, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                chosenHoliday?.let { hol ->
                    if ((prefs.showOfficialHolidays && hol.isOfficialHoliday) || hol.customHolidays.isNotEmpty()) {
                        val msgs = buildList {
                            if (prefs.showOfficialHolidays && hol.officialHolidayTitles.isNotEmpty()) {
                                add("تعطیل رسمی: ${hol.officialHolidayTitles.joinToString("، ")}")
                            }
                            hol.customHolidays.forEach { add(it.title) }
                        }
                        if (msgs.isNotEmpty()) {
                            Text(msgs.joinToString(" • "), color = Color(0xFFFFB4AB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (hol.schoolOccasionTitles.isNotEmpty()) {
                        Text("مناسبت: ${hol.schoolOccasionTitles.joinToString("، ")}", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onAddEventForDate(selectedDateShamsi) },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("+ رویداد", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                    OutlinedButton(
                        onClick = { onAddTaskForDate(selectedDateShamsi) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("+ کار", color = MoalemYarColors.GoldLight, fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { onAddReminderForDate(selectedDateShamsi) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("+ یادآور", color = MoalemYarColors.Ivory, fontSize = 11.sp) }
                }
                if (chosenEntries.isEmpty()) {
                    Text("برای این تاریخ موردی ثبت نشده است.", color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.5.sp)
                }
            }
        }
    }

    items(chosenEntries, key = { "month_sel_${it.uniqueKey}" }) { entry ->
        CalendarTimelineCard(
            entry = entry,
            compact = prefs.compactLayout,
            onToggleComplete = { onToggleEntryComplete(entry) },
            onClick = { onEntryClick(entry) },
            onOpenSource = { onOpenEntrySource(entry) }
        )
    }

    // اهداف ماهانه و خلاصه بازبینی ماه
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(18.dp))
                        Text("مرور و اهداف ماهانه", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = onAddMonthlyGoal, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("هدف ماهانه", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "کل برنامه‌ها: ${monthlyReview.totalScheduled.toPersianDigits()} • انجام‌شده: ${monthlyReview.completedCount.toPersianDigits()} • باز: ${monthlyReview.unfinishedCount.toPersianDigits()} • معوق: ${monthlyReview.postponedTasksCount.toPersianDigits()}",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                monthlyGoals.forEach { goal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Cream)
                            .clickable { onToggleGoal(goal) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(if (goal.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank, contentDescription = "وضعیت", tint = MoalemYarColors.Emerald)
                        Text(
                            goal.title,
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 11.5.sp,
                            textDecoration = if (goal.completed) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteGoal(goal) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف هدف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.calendarYearlyOverviewItems(
    year: Int,
    allYearEntries: List<CalendarTimelineEntry>,
    customHolidays: List<CalendarHolidayRecord>,
    activeAcademicYear: AcademicYearRecord,
    milestones: List<AcademicMilestoneRecord>,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onOpenMonth: (Int) -> Unit,
    onAddMilestone: () -> Unit,
    onToggleMilestone: (AcademicMilestoneRecord) -> Unit,
    onDeleteMilestone: (AcademicMilestoneRecord) -> Unit
) {
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = onPrevYear, modifier = Modifier.testTag("cal_year_prev")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "سال قبل", tint = MoalemYarColors.GoldLight)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("نمای سالانه ${year.toPersianDigits()}", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text("سال تحصیلی فعال: ${activeAcademicYear.title.toPersianDigits()}", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                    IconButton(onClick = onNextYear, modifier = Modifier.testTag("cal_year_next")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "سال بعد", tint = MoalemYarColors.GoldLight)
                    }
                }
            }
        }
    }

    val entriesByMonth = allYearEntries.groupBy {
        it.dateShamsi.split("/").getOrNull(1)?.toIntOrNull() ?: 0
    }

    // شبکه ۱۲ ماه سال (۴ ردیف × ۳ ستون)
    val monthPairs = (1..12).chunked(3)
    items(monthPairs, key = { "year_row_${it.first()}" }) { rowMonths ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rowMonths.forEach { mOne ->
                val mPrefix = "${year.toString().padStart(4, '0')}/${mOne.toString().padStart(2, '0')}"
                val count = entriesByMonth[mOne]?.size ?: 0
                val examsCount = entriesByMonth[mOne]?.count { it.sourceModule == CalendarSourceModule.EXAM } ?: 0
                val customCount = customHolidays.count { !it.isHiddenOfficial && it.dateShamsi.toAsciiDigits().startsWith(mPrefix) }
                val daysCnt = persianMonthDaysCount(year, mOne - 1)
                val officialHolidaysCount = (1..daysCnt).count { d ->
                    PersianHolidayCalendar.getDayMeta(year, mOne, d).isOfficialHoliday
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenMonth(mOne - 1) }
                        .testTag("cal_year_month_$mOne"),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(15.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(PersianCalendarRecurrence.monthName(mOne), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Text("${count.toPersianDigits()} برنامه", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        Text("${(officialHolidaysCount + customCount).toPersianDigits()} تعطیلی/رویداد", color = Color(0xFFB71C1C), fontSize = 9.5.sp)
                        if (examsCount > 0) {
                            Text("${examsCount.toPersianDigits()} آزمون", color = Color(0xFFD97706), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("نقاط عطف و تاریخ‌های مهم سال تحصیلی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    OutlinedButton(onClick = onAddMilestone, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("نقطه عطف", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (milestones.isEmpty()) {
                    Text("نقطه عطفی ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                } else {
                    milestones.forEach { ms ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Cream)
                                .clickable { onToggleMilestone(ms) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(if (ms.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank, contentDescription = null, tint = MoalemYarColors.Emerald)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ms.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp, textDecoration = if (ms.completed) TextDecoration.LineThrough else TextDecoration.None)
                                Text(listOf(ms.termTitle, ms.targetDateShamsi.toPersianDigits()).filter { it.isNotBlank() }.joinToString(" • "), color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                            }
                            IconButton(onClick = { onDeleteMilestone(ms) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.calendarHolidaysManagementItems(
    monthYear: Int,
    monthZeroBased: Int,
    customHolidays: List<CalendarHolidayRecord>,
    onAddHoliday: () -> Unit,
    onEditHoliday: (CalendarHolidayRecord) -> Unit,
    onDeleteHoliday: (CalendarHolidayRecord) -> Unit,
    onToggleOfficialVisibility: (dateShamsi: String, title: String, hide: Boolean) -> Unit
) {
    val monthOneBased = monthZeroBased + 1
    val daysCount = persianMonthDaysCount(monthYear, monthZeroBased)
    val hiddenKeys = customHolidays.filter { it.isHiddenOfficial && it.holidayType == "official" }
        .map { "${it.dateShamsi.toAsciiDigits()}::${it.title}" }.toSet()

    item {
        Button(
            onClick = onAddHoliday,
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cal_add_holiday_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("ثبت تعطیلی مدرسه / تاریخ مهم معلم", fontWeight = FontWeight.ExtraBold)
        }
    }

    val visibleCustom = customHolidays.filterNot { it.isHiddenOfficial }
    item {
        Text("تعطیلات و تاریخ‌های مهم ثبت‌شده (${visibleCustom.size.toPersianDigits()})", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
    if (visibleCustom.isEmpty()) {
        item {
            Text("هنوز تاریخ سفارشی یا تعطیلی مدرسه ثبت نکرده‌اید.", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.5.sp)
        }
    } else {
        items(visibleCustom, key = { "hol_custom_${it.id}" }) { hol ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Celebration, contentDescription = null, tint = Color(0xFFC62828))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hol.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        val rangeTxt = if (hol.endDateShamsi.isNotBlank() && hol.endDateShamsi != hol.dateShamsi) {
                            "${hol.dateShamsi} تا ${hol.endDateShamsi}"
                        } else hol.dateShamsi
                        Text("${rangeTxt.toPersianDigits()} • ${hol.holidayType}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                    }
                    IconButton(onClick = { onEditHoliday(hol) }) {
                        Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MoalemYarColors.Emerald)
                    }
                    IconButton(onClick = { onDeleteHoliday(hol) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B))
                    }
                }
            }
        }
    }

    val officialInMonth = (1..daysCount).flatMap { d ->
        val dStr = "${monthYear.toString().padStart(4, '0')}/${monthOneBased.toString().padStart(2, '0')}/${d.toString().padStart(2, '0')}"
        PersianHolidayCalendar.getDayMeta(monthYear, monthOneBased, d).holidayTitles.map { title -> dStr to title }
    }
    if (officialInMonth.isNotEmpty()) {
        item {
            Text("تعطیلات رسمی ${PersianCalendarRecurrence.monthName(monthOneBased)} ${monthYear.toPersianDigits()}", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
        items(officialInMonth, key = { "hol_off_${it.first}_${it.second}" }) { (dStr, title) ->
            val isHidden = "$dStr::$title" in hiddenKeys
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = if (isHidden) MoalemYarColors.MutedInk else Color(0xFFB71C1C), fontWeight = FontWeight.Bold, fontSize = 12.sp, textDecoration = if (isHidden) TextDecoration.LineThrough else TextDecoration.None)
                        Text(dStr.toPersianDigits(), color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                    }
                    IconButton(onClick = { onToggleOfficialVisibility(dStr, title, !isHidden) }) {
                        Icon(
                            if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = if (isHidden) "نمایش در تقویم" else "مخفی کردن",
                            tint = MoalemYarColors.ForestDeep
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.calendarAcademicPlanningItems(
    academicYears: List<AcademicYearRecord>,
    activeYear: AcademicYearRecord,
    milestones: List<AcademicMilestoneRecord>,
    onAddAcademicYear: () -> Unit,
    onActivateYear: (AcademicYearRecord) -> Unit,
    onEditYear: (AcademicYearRecord) -> Unit,
    onAddMilestone: () -> Unit,
    onToggleMilestone: (AcademicMilestoneRecord) -> Unit,
    onEditMilestone: (AcademicMilestoneRecord) -> Unit,
    onDeleteMilestone: (AcademicMilestoneRecord) -> Unit
) {
    item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onAddAcademicYear,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_add_acad_year_btn")
            ) {
                Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("سال تحصیلی جدید", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onAddMilestone,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_add_milestone_btn")
            ) {
                Icon(Icons.Default.Flag, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("هدف / نقطه عطف", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    item {
        Text("سال‌های تحصیلی (${academicYears.size.toPersianDigits()}) — تاریخچه کاملاً حفظ می‌شود", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
    }
    items(academicYears, key = { "ay_${it.id}" }) { yr ->
        val isActive = yr.id == activeYear.id
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(if (isActive) 1.3.dp else 0.7.dp, if (isActive) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(15.dp)),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${yr.title.toPersianDigits()}${if (isActive) " (فعال)" else ""}",
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Text("${yr.startDateShamsi.toPersianDigits()} تا ${yr.endDateShamsi.toPersianDigits()}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                }
                if (!isActive) {
                    OutlinedButton(onClick = { onActivateYear(yr) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("فعال‌سازی", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(onClick = { onEditYear(yr) }) {
                    Icon(Icons.Default.Edit, contentDescription = "ویرایش سال تحصیلی", tint = MoalemYarColors.ForestDeep)
                }
            }
        }
    }

    item {
        Text("اهداف و سرفصل‌های «${activeYear.title.toPersianDigits()}» (${milestones.size.toPersianDigits()})", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
    }
    items(milestones, key = { "ms_${it.id}" }) { ms ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { onToggleMilestone(ms) }) {
                    Icon(if (ms.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank, contentDescription = "وضعیت هدف", tint = MoalemYarColors.Emerald)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(ms.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, textDecoration = if (ms.completed) TextDecoration.LineThrough else TextDecoration.None)
                    Text(listOf(ms.goalType, ms.termTitle, ms.targetDateShamsi.toPersianDigits()).filter { it.isNotBlank() }.joinToString(" • "), color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                }
                IconButton(onClick = { onEditMilestone(ms) }) {
                    Icon(Icons.Default.Edit, contentDescription = "ویرایش هدف", tint = MoalemYarColors.Emerald)
                }
                IconButton(onClick = { onDeleteMilestone(ms) }) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف هدف", tint = Color(0xFF9E2A2B))
                }
            }
        }
    }
}
