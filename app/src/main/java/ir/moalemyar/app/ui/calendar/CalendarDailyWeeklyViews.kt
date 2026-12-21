package ir.moalemyar.app.ui.calendar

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoveDown
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Today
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AcademicMilestoneRecord
import ir.moalemyar.app.data.local.CalendarDayHolidaysSummary
import ir.moalemyar.app.data.local.CalendarSourceModule
import ir.moalemyar.app.data.local.CalendarTimelineEntry
import ir.moalemyar.app.data.local.ExtendedTeacherTask
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.ui.home.MyClassEmptyStateCard
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.calendarDailyPlannerItems(
    selectedDateShamsi: String,
    todayShamsi: String,
    compactLayout: Boolean,
    showOfficialHolidays: Boolean,
    dayHolidays: CalendarDayHolidaysSummary,
    dayEntries: List<CalendarTimelineEntry>,
    untimedOpenTasks: List<ExtendedTeacherTask>,
    onShiftDay: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onAddEventForDay: () -> Unit,
    onAddTaskForDay: () -> Unit,
    onAddReminderForDay: () -> Unit,
    onToggleEntryComplete: (CalendarTimelineEntry) -> Unit,
    onEntryClick: (CalendarTimelineEntry) -> Unit,
    onOpenEntrySource: (CalendarTimelineEntry) -> Unit,
    onPostponeEntry: (CalendarTimelineEntry) -> Unit,
    onToggleUntimedTask: (ExtendedTeacherTask) -> Unit,
    onMoveTaskOrder: (ExtendedTeacherTask, ExtendedTeacherTask) -> Unit,
    onPostponeTask: (ExtendedTeacherTask) -> Unit,
    onEditTask: (ExtendedTeacherTask) -> Unit
) {
    val fullDateTitle = runCatching { formatFullPersianDate(parseNumericPersianDate(selectedDateShamsi)) }.getOrDefault(selectedDateShamsi)
    val timedEntries = dayEntries.filter { !it.allDay || it.startTime.isNotBlank() }
    val allDayEntries = dayEntries.filter { it.allDay && it.startTime.isBlank() }

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { onShiftDay(-1) }, modifier = Modifier.testTag("cal_daily_prev")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "روز قبل", tint = MoalemYarColors.GoldLight)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(fullDateTitle, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text(
                            "${dayHolidays.hijriLabel} هجری قمری • ${dayEntries.size.toPersianDigits()} برنامه",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = { onShiftDay(1) }, modifier = Modifier.testTag("cal_daily_next")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "روز بعد", tint = MoalemYarColors.GoldLight)
                    }
                }

                if (selectedDateShamsi != todayShamsi) {
                    OutlinedButton(
                        onClick = onJumpToday,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بازگشت به امروز", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                    }
                }

                val hasHolidayNotice = (showOfficialHolidays && dayHolidays.isOfficialHoliday) || dayHolidays.isFriday || dayHolidays.customHolidays.isNotEmpty()
                if (hasHolidayNotice) {
                    val holMsg = buildList {
                        if (showOfficialHolidays && dayHolidays.officialHolidayTitles.isNotEmpty()) {
                            add("تعطیل رسمی: ${dayHolidays.officialHolidayTitles.joinToString("، ")}")
                        } else if (dayHolidays.isFriday) {
                            add("تعطیل هفتگی (جمعه)")
                        }
                        dayHolidays.customHolidays.forEach { add(it.title) }
                    }.joinToString(" • ")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFC62828).copy(alpha = 0.25f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Celebration, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(16.dp))
                        Text(holMsg, color = Color(0xFFFFDAD6), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onAddEventForDay,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_daily_add_event")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("رویداد", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = onAddTaskForDay,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_daily_add_task")
                    ) { Text("+ کار", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = onAddReminderForDay,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_daily_add_reminder")
                    ) { Text("+ یادآور", color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (dayEntries.isEmpty() && untimedOpenTasks.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "برای این روز برنامه‌ای ثبت نشده است",
                description = "می‌توانید رویداد، کار روزانه یا یادآور جدید برای این تاریخ اضافه کنید.",
                actionLabel = "ثبت رویداد جدید",
                onAction = onAddEventForDay,
                testTag = "cal_daily_empty"
            )
        }
    } else {
        if (timedEntries.isNotEmpty()) {
            item {
                Text(
                    "برنامه زمان‌بندی‌شده (${timedEntries.size.toPersianDigits()})",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
            items(timedEntries, key = { "daily_timed_${it.uniqueKey}" }) { entry ->
                CalendarTimelineCard(
                    entry = entry,
                    compact = compactLayout,
                    onToggleComplete = { onToggleEntryComplete(entry) },
                    onClick = { onEntryClick(entry) },
                    onPostpone = if (entry.sourceModule == CalendarSourceModule.TASK || entry.sourceModule == CalendarSourceModule.EVENT) {
                        { onPostponeEntry(entry) }
                    } else null,
                    onOpenSource = { onOpenEntrySource(entry) }
                )
            }
        }

        if (allDayEntries.isNotEmpty()) {
            item {
                Text(
                    "رویدادها، آزمون‌ها و تکالیف این روز (${allDayEntries.size.toPersianDigits()})",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
            items(allDayEntries, key = { "daily_allday_${it.uniqueKey}" }) { entry ->
                CalendarTimelineCard(
                    entry = entry,
                    compact = compactLayout,
                    onToggleComplete = { onToggleEntryComplete(entry) },
                    onClick = { onEntryClick(entry) },
                    onPostpone = if (entry.sourceModule == CalendarSourceModule.TASK || entry.sourceModule == CalendarSourceModule.EVENT) {
                        { onPostponeEntry(entry) }
                    } else null,
                    onOpenSource = { onOpenEntrySource(entry) }
                )
            }
        }

        if (untimedOpenTasks.isNotEmpty()) {
            item {
                Text(
                    "کارهای بدون تاریخ (اولویت‌بندی روزانه معلم)",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
            items(untimedOpenTasks.size, key = { idx -> "untimed_${untimedOpenTasks[idx].id}" }) { idx ->
                val task = untimedOpenTasks[idx]
                val syntheticEntry = CalendarTimelineEntry(
                    uniqueKey = "untimed_task_${task.id}",
                    sourceModule = CalendarSourceModule.TASK,
                    sourceId = task.id,
                    title = task.title,
                    subtitle = task.details,
                    category = task.category,
                    colorHex = "#8D6E63",
                    dateShamsi = selectedDateShamsi,
                    startTime = "",
                    allDay = true,
                    priority = ir.moalemyar.app.data.local.CalendarPriority.fromCode(task.priority),
                    completed = task.completed,
                    canToggleComplete = true,
                    notes = task.notes
                )
                CalendarTimelineCard(
                    entry = syntheticEntry,
                    compact = compactLayout,
                    showReorderControls = true,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < untimedOpenTasks.lastIndex,
                    onMoveUp = { if (idx > 0) onMoveTaskOrder(task, untimedOpenTasks[idx - 1]) },
                    onMoveDown = { if (idx < untimedOpenTasks.lastIndex) onMoveTaskOrder(task, untimedOpenTasks[idx + 1]) },
                    onToggleComplete = { onToggleUntimedTask(task) },
                    onClick = { onEditTask(task) },
                    onPostpone = { onPostponeTask(task) }
                )
            }
        }
    }
}

internal fun LazyListScope.calendarWeeklyPlannerItems(
    weekStartShamsi: String,
    weekEndShamsi: String,
    todayShamsi: String,
    compactLayout: Boolean,
    showOfficialHolidays: Boolean,
    entriesByDate: Map<String, List<CalendarTimelineEntry>>,
    holidaysByDate: Map<String, CalendarDayHolidaysSummary>,
    weeklyGoals: List<AcademicMilestoneRecord>,
    onShiftWeek: (Int) -> Unit,
    onJumpCurrentWeek: () -> Unit,
    onDuplicatePrevWeek: () -> Unit,
    onMoveUnfinishedToToday: () -> Unit,
    onOpenTemplates: () -> Unit,
    onAddWeeklyGoal: () -> Unit,
    onToggleGoal: (AcademicMilestoneRecord) -> Unit,
    onDeleteGoal: (AcademicMilestoneRecord) -> Unit,
    onSelectDayToDaily: (String) -> Unit,
    onToggleEntryComplete: (CalendarTimelineEntry) -> Unit,
    onEntryClick: (CalendarTimelineEntry) -> Unit
) {
    val weekDates = PersianCalendarRecurrence.listDatesInRange(weekStartShamsi, weekEndShamsi, maxDays = 7)

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = { onShiftWeek(-7) }, modifier = Modifier.testTag("cal_week_prev")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "هفته قبل", tint = MoalemYarColors.GoldLight)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("برنامه هفتگی معلم", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text(
                            "${weekStartShamsi.toPersianDigits()} تا ${weekEndShamsi.toPersianDigits()}",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(onClick = { onShiftWeek(7) }, modifier = Modifier.testTag("cal_week_next")) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "هفته بعد", tint = MoalemYarColors.GoldLight)
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onJumpCurrentWeek, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Today, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("این هفته", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onDuplicatePrevWeek, modifier = Modifier.heightIn(min = 48.dp).testTag("cal_week_duplicate_prev")) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("کپی هفته قبل", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onOpenTemplates, modifier = Modifier.heightIn(min = 48.dp).testTag("cal_week_templates_btn")) {
                        Icon(Icons.Default.Style, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الگوهای هفتگی", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onMoveUnfinishedToToday, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.MoveDown, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("انتقال کارهای ناتمام", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    // اهداف هفتگی
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Flag, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(18.dp))
                        Text("اهداف آموزشی و کاری این هفته", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = onAddWeeklyGoal, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("هدف هفتگی", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (weeklyGoals.isEmpty()) {
                    Text("هنوز هدفی برای این هفته ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                } else {
                    weeklyGoals.forEach { goal ->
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
                            Icon(
                                if (goal.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = "وضعیت هدف",
                                tint = MoalemYarColors.Emerald
                            )
                            Text(
                                goal.title,
                                color = if (goal.completed) MoalemYarColors.MutedInk else MoalemYarColors.ForestDeep,
                                textDecoration = if (goal.completed) TextDecoration.LineThrough else TextDecoration.None,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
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

    // ۷ روز هفته از شنبه تا جمعه
    items(weekDates, key = { "week_day_$it" }) { dStr ->
        val dayEntries = entriesByDate[dStr].orEmpty()
        val hol = holidaysByDate[dStr]
        val isToday = dStr == todayShamsi
        val dayTitle = runCatching { formatFullPersianDate(parseNumericPersianDate(dStr)) }.getOrDefault(dStr)
        val isRed = (hol?.isFriday == true) || (showOfficialHolidays && hol?.isOfficialHoliday == true) ||
            (hol?.customHolidays?.any { it.holidayType == "school" || it.holidayType == "official" } == true)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isToday) 1.5.dp else 0.8.dp,
                    color = if (isToday) MoalemYarColors.Gold else if (isRed) Color(0xFFE57373) else MoalemYarColors.Gold.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(18.dp)
                ),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isRed) Color(0xFFFDECEC) else if (isToday) MoalemYarColors.Gold.copy(alpha = 0.22f) else MoalemYarColors.Cream)
                        .clickable { onSelectDayToDaily(dStr) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isToday) "$dayTitle (امروز)" else dayTitle,
                            color = if (isRed) Color(0xFFB71C1C) else MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.5.sp
                        )
                        if (showOfficialHolidays && hol?.officialHolidayTitles?.isNotEmpty() == true) {
                            Text(hol.officialHolidayTitles.joinToString(" • "), color = Color(0xFFB71C1C), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "${dayEntries.size.toPersianDigits()} مورد • نمای روزانه",
                        color = MoalemYarColors.Emerald,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (dayEntries.isEmpty()) {
                    Text("برنامه‌ای ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 4.dp))
                } else {
                    dayEntries.forEach { entry ->
                        val accent = parseCalendarHexColor(entry.colorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Cream.copy(alpha = 0.7f))
                                .clickable { onEntryClick(entry) }
                                .padding(horizontal = 8.dp, vertical = if (compactLayout) 4.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(accent))
                            Text(
                                formatTimelineClock(entry),
                                color = MoalemYarColors.Emerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                entry.title,
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (entry.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (entry.canToggleComplete) {
                                IconButton(onClick = { onToggleEntryComplete(entry) }) {
                                    Icon(
                                        if (entry.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = "وضعیت",
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
