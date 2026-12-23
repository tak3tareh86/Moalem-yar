package ir.moalemyar.app.ui.calendar

import android.Manifest
import android.content.Intent
import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.AcademicMilestoneRecord
import ir.moalemyar.app.data.local.AcademicYearRecord
import ir.moalemyar.app.data.local.CalendarDayHolidaysSummary
import ir.moalemyar.app.data.local.CalendarEventRecord
import ir.moalemyar.app.data.local.CalendarFilterState
import ir.moalemyar.app.data.local.CalendarHolidayRecord
import ir.moalemyar.app.data.local.CalendarPlanningRepository
import ir.moalemyar.app.data.local.CalendarPriority
import ir.moalemyar.app.data.local.CalendarRepository
import ir.moalemyar.app.data.local.CalendarTimelineEntry
import ir.moalemyar.app.data.local.CalendarViewMode
import ir.moalemyar.app.data.local.ExtendedTeacherTask
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.data.local.RecurrenceEditScope
import ir.moalemyar.app.data.local.ReminderScheduler
import ir.moalemyar.app.ui.home.CompactClassSelectorStrip
import ir.moalemyar.app.ui.home.ModernFeedbackBanner
import ir.moalemyar.app.ui.home.ModernFilterChipRow
import ir.moalemyar.app.ui.home.ModernKpiTile
import ir.moalemyar.app.ui.home.ModernSearchField
import ir.moalemyar.app.ui.home.ModernSubSegmentedToggle
import ir.moalemyar.app.ui.home.ModernTabBar
import ir.moalemyar.app.ui.home.ModernTabItem
import ir.moalemyar.app.ui.home.remindersManagementItems
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

private fun newPersCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

@Composable
fun CalendarDashboardScreen(
    selectedClassId: Long? = null,
    onSelectClass: (Long) -> Unit = {},
    dataVersion: Int,
    onDataChanged: () -> Unit,
    requestedModuleTable: String? = null,
    onNavigateToModule: (Int, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val calendarRepo = remember { CalendarRepository(context) }
    val planningRepo = remember { CalendarPlanningRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }

    var localRefresh by remember { mutableIntStateOf(0) }
    val refreshAll: () -> Unit = { localRefresh++; onDataChanged() }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val initCal = remember { newPersCal() }
    val todayShamsi = remember { PersianCalendarRecurrence.todayShamsi() }
    val todayYear = remember { initCal.get(Calendar.YEAR) }
    val todayDayOfYear = remember { initCal.get(Calendar.DAY_OF_YEAR) }

    val prefs = remember(dataVersion, localRefresh) { planningRepo.getPersonalizationPrefs() }
    var subHub by remember { mutableIntStateOf(0) } // 0: تقویم, 1: یادآورها, 2: تعطیلات, 3: سال تحصیلی
    var viewMode by remember { mutableStateOf(prefs.defaultView) }
    var selectedDateShamsi by remember { mutableStateOf(todayShamsi) }
    var monthYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var monthZeroBased by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var overviewYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var includeAllClasses by remember { mutableStateOf(true) }
    var showFilterPanel by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(CalendarFilterState()) }

    // Reminders hub state
    var remTab by remember { mutableIntStateOf(0) }
    var remCategoryFilter by remember { mutableStateOf("همه") }
    var remSearchQuery by remember { mutableStateOf("") }

    // Dialog states
    var detailEntry by remember { mutableStateOf<CalendarTimelineEntry?>(null) }
    var editingEventState by remember { mutableStateOf<Pair<CalendarEventRecord?, RecurrenceEditScope>?>(null) }
    var editingEventOccDate by remember { mutableStateOf(todayShamsi) }
    var editingTaskState by remember { mutableStateOf<Pair<Boolean, ExtendedTeacherTask?>>(false to null) }
    var editingReminderState by remember { mutableStateOf<Pair<Boolean, Pair<LocalReminder?, String?>>>(false to (null to null)) }
    var postponeEntryTarget by remember { mutableStateOf<CalendarTimelineEntry?>(null) }
    var postponeTaskTarget by remember { mutableStateOf<ExtendedTeacherTask?>(null) }
    var showPersonalization by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var editingYearDialog by remember { mutableStateOf<Pair<Boolean, AcademicYearRecord?>>(false to null) }
    var milestoneDialogState by remember { mutableStateOf<Triple<Boolean, AcademicMilestoneRecord?, String>>(Triple(false, null, "annual")) }
    var holidayDialogState by remember { mutableStateOf<Pair<Boolean, CalendarHolidayRecord?>>(false to null) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<CalendarPendingConfirm?>(null) }
    var pendingRecurrencePrompt by remember { mutableStateOf<PendingRecurrencePrompt?>(null) }

    var hasNotifPerm by remember { mutableStateOf(ReminderScheduler.hasNotificationPermission(context)) }
    var notificationsEnabled by remember { mutableStateOf(ReminderScheduler.areNotificationsFullyEnabled(context)) }
    var canExactAlarm by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarmsIfApplicable(context)) }

    val refreshNotifStatuses: () -> Unit = {
        ReminderScheduler.ensureNotificationChannel(context)
        hasNotifPerm = ReminderScheduler.hasNotificationPermission(context)
        notificationsEnabled = ReminderScheduler.areNotificationsFullyEnabled(context)
        canExactAlarm = ReminderScheduler.canScheduleExactAlarmsIfApplicable(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshNotifStatuses()
                if (notificationsEnabled) {
                    ReminderScheduler.rescheduleAll(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openAppNotificationSettings: () -> Unit = {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }.onFailure {
                    feedbackMessage = "امکان باز کردن تنظیمات اعلان گوشی وجود ندارد."
                }
            }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            runCatching { context.startActivity(intent) }
                .onFailure {
                    feedbackMessage = "امکان باز کردن تنظیمات آلارم دقیق وجود ندارد؛ از تنظیمات برنامه مجوز آلارم و یادآور را فعال کنید."
                }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refreshNotifStatuses()
        feedbackMessage = if (granted) {
            ReminderScheduler.rescheduleAll(context)
            if (notificationsEnabled) {
                "دسترسی اعلان یادآورها فعال شد."
            } else {
                "مجوز داده شد، اما اعلان برنامه یا کانال «یادآورهای معلم‌یار» در تنظیمات گوشی خاموش است."
            }
        } else {
            "مجوز اعلان داده نشد؛ برای دریافت نوتیفیکیشن از تنظیمات گوشی آن را فعال کنید."
        }
    }

    val requestOrOpenNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings()
        }
    }

    val sendTestNotification: () -> Unit = {
        refreshNotifStatuses()
        if (!notificationsEnabled) {
            feedbackMessage = "اعلان‌ها غیرفعال هستند؛ ابتدا مجوز اعلان را فعال کنید."
            requestOrOpenNotifications()
        } else {
            val sent = ReminderScheduler.sendTestNotification(context)
            feedbackMessage = if (sent) {
                "اعلان تستی ارسال شد؛ نوار اعلان بالای گوشی را بررسی کنید."
            } else {
                "ارسال اعلان تستی انجام نشد؛ وضعیت اعلان برنامه را در تنظیمات گوشی بررسی کنید."
            }
        }
    }

    LaunchedEffect(requestedModuleTable) {
        when (requestedModuleTable) {
            "daily" -> { subHub = 0; viewMode = CalendarViewMode.DAILY }
            "weekly" -> { subHub = 0; viewMode = CalendarViewMode.WEEKLY }
            "monthly" -> { subHub = 0; viewMode = CalendarViewMode.MONTHLY }
            "yearly" -> { subHub = 0; viewMode = CalendarViewMode.YEARLY }
            "reminders" -> subHub = 1
            "holidays" -> subHub = 2
            "academic" -> subHub = 3
            "add_event" -> {
                subHub = 0
                editingEventOccDate = selectedDateShamsi
                editingEventState = null to RecurrenceEditScope.ENTIRE_SERIES
            }
            "add_task" -> {
                subHub = 0; viewMode = CalendarViewMode.DAILY
                editingTaskState = true to null
            }
            "add_reminder" -> {
                subHub = 1
                editingReminderState = true to (null to selectedDateShamsi)
            }
        }
    }

    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val studentsByClass = remember(classes, dataVersion, localRefresh) {
        classes.associate { it.id to teacherRepo.getStudents(it.id) }
    }
    val categories = remember(dataVersion, localRefresh) { planningRepo.getCategories() }
    val customHolidays = remember(dataVersion, localRefresh) { planningRepo.getCustomHolidays() }
    val academicYears = remember(dataVersion, localRefresh) { planningRepo.getAcademicYears() }
    val activeAcademicYear = remember(academicYears, todayYear) { planningRepo.ensureDefaultAcademicYear(todayYear) }
    val milestones = remember(activeAcademicYear.id, dataVersion, localRefresh) {
        planningRepo.getAcademicMilestones(activeAcademicYear.id)
    }
    val templates = remember(dataVersion, localRefresh) { planningRepo.getWeeklyTemplates() }
    val allReminders = remember(dataVersion, localRefresh) { teacherRepo.getReminders(includeCompleted = true) }
    val allTasks = remember(dataVersion, localRefresh) { calendarRepo.getExtendedTasks() }
    val homeSummary = remember(activeClass?.id, dataVersion, localRefresh) { calendarRepo.getHomeSummary(activeClass?.id) }

    val (weekStartShamsi, weekEndShamsi) = remember(selectedDateShamsi) {
        PersianCalendarRecurrence.weekBoundsForDate(selectedDateShamsi)
    }

    val (activeRangeStart, activeRangeEnd) = remember(viewMode, selectedDateShamsi, weekStartShamsi, weekEndShamsi, monthYear, monthZeroBased, overviewYear) {
        when (viewMode) {
            CalendarViewMode.DAILY -> selectedDateShamsi to selectedDateShamsi
            CalendarViewMode.WEEKLY -> weekStartShamsi to weekEndShamsi
            CalendarViewMode.MONTHLY -> PersianCalendarRecurrence.monthBounds(monthYear, monthZeroBased + 1)
            CalendarViewMode.YEARLY -> PersianCalendarRecurrence.yearBounds(overviewYear)
        }
    }

    val timelineEntries = remember(activeRangeStart, activeRangeEnd, activeClass?.id, includeAllClasses, filter, dataVersion, localRefresh) {
        calendarRepo.getTimelineForRange(
            rangeStartShamsi = activeRangeStart,
            rangeEndShamsi = activeRangeEnd,
            activeClassIdFilter = activeClass?.id,
            includeAllClasses = includeAllClasses,
            filter = filter
        )
    }
    val entriesByDate = remember(timelineEntries) { timelineEntries.groupBy { it.dateShamsi } }

    val holidaysByDate: Map<String, CalendarDayHolidaysSummary> = remember(activeRangeStart, activeRangeEnd, customHolidays, viewMode) {
        if (viewMode == CalendarViewMode.YEARLY) emptyMap()
        else PersianCalendarRecurrence.listDatesInRange(activeRangeStart, activeRangeEnd, maxDays = 40)
            .associateWith { d -> planningRepo.getDayHolidaysSummary(d, customHolidays) }
    }

    val untimedOpenTasks = remember(allTasks, filter) {
        allTasks.filter { t ->
            !t.completed && t.dueDateShamsi.isBlank() &&
                (filter.query.isBlank() || t.title.contains(filter.query, true) || t.details.contains(filter.query, true))
        }
    }

    val monthlyReview = remember(monthYear, monthZeroBased, activeClass?.id, dataVersion, localRefresh) {
        calendarRepo.computeMonthlyReview(monthYear, monthZeroBased + 1, activeClass?.id)
    }

    val jumpToToday: () -> Unit = {
        val c = newPersCal()
        selectedDateShamsi = todayShamsi
        monthYear = c.get(Calendar.YEAR)
        monthZeroBased = c.get(Calendar.MONTH)
        overviewYear = c.get(Calendar.YEAR)
    }

    val selectDateAndSyncMonth: (String) -> Unit = { dateStr ->
        selectedDateShamsi = dateStr
        val c = parseNumericPersianDate(dateStr)
        monthYear = c.get(Calendar.YEAR)
        monthZeroBased = c.get(Calendar.MONTH)
        overviewYear = c.get(Calendar.YEAR)
    }

    val shiftMonthBy: (Int) -> Unit = { delta ->
        var newM = monthZeroBased + delta
        var newY = monthYear
        while (newM < 0) { newM += 12; newY-- }
        while (newM > 11) { newM -= 12; newY++ }
        monthZeroBased = newM
        monthYear = newY
    }

    val openModuleSource: (CalendarTimelineEntry) -> Unit = { entry ->
        entry.classId?.let(onSelectClass)
        onNavigateToModule(entry.sourceModule.targetMenuIndex, entry.sourceModule.targetModuleTable)
    }

    val nowMs = System.currentTimeMillis()

    LazyColumn(
        modifier = modifier.background(MoalemYarGradients.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CompactClassSelectorStrip(classes = classes, activeClass = activeClass, onSelectClass = { onSelectClass(it.id) })
        }

        if (!notificationsEnabled) {
            item {
                val msg = when {
                    !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        "مجوز اعلان غیرفعال است؛ تا زمانی که فعال نشود نوتیفیکیشن یادآورها ارسال نمی‌شود."
                    !ReminderScheduler.isChannelEnabled(context) ->
                        "کانال «یادآورهای معلم‌یار» در تنظیمات گوشی خاموش شده است."
                    else ->
                        "نمایش اعلان‌های این برنامه در تنظیمات گوشی غیرفعال است."
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MoalemYarColors.GoldDeep)
                        Text(msg, color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        Button(
                            onClick = requestOrOpenNotifications,
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("cal_grant_notif_btn")
                        ) { Text("فعال‌سازی", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                    Text(
                        "مجوز «آلارم دقیق» خاموش است؛ بدون آن ممکن است اعلان با چند دقیقه تأخیر برسد.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.92f),
                        fontSize = 10.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = openExactAlarmSettings,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cal_exact_alarm_btn")
                    ) {
                        Text("فعال‌سازی", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModernKpiTile("امروز", homeSummary.todayEventsCount.toPersianDigits(), R.drawable.calendar, Modifier.weight(1f)) {
                    subHub = 0; viewMode = CalendarViewMode.DAILY; jumpToToday()
                }
                ModernKpiTile("عقب‌افتاده", homeSummary.overdueCount.toPersianDigits(), R.drawable.notifications, Modifier.weight(1f)) {
                    subHub = 0; filter = filter.copy(statusFilter = "عقب‌افتاده"); showFilterPanel = true
                }
                ModernKpiTile("کارهای باز", homeSummary.pendingTasksCount.toPersianDigits(), R.drawable.assignments, Modifier.weight(1f)) {
                    subHub = 0; viewMode = CalendarViewMode.DAILY
                }
                ModernKpiTile("یادآور فعال", homeSummary.upcomingRemindersCount.toPersianDigits(), R.drawable.profile, Modifier.weight(1f)) {
                    subHub = 1
                }
            }
        }

        item {
            ModernTabBar(
                tabs = listOf(
                    ModernTabItem(0, "تقویم", Icons.Default.CalendarMonth),
                    ModernTabItem(1, "یادآورها", Icons.Default.Alarm),
                    ModernTabItem(2, "تعطیلات", Icons.Default.Celebration),
                    ModernTabItem(3, "سال تحصیلی", Icons.Default.School)
                ),
                selectedTab = subHub,
                tagPrefix = "cal_hub_tab",
                onSelectTab = { subHub = it; feedbackMessage = null }
            )
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { editingEventOccDate = selectedDateShamsi; editingEventState = null to RecurrenceEditScope.ENTIRE_SERIES },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_quick_add_event")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("رویداد", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = { editingTaskState = true to null },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_quick_add_task")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("کار روزانه", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = { editingReminderState = true to (null to selectedDateShamsi) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_quick_add_reminder")
                ) {
                    Icon(Icons.Default.Alarm, contentDescription = null, tint = MoalemYarColors.Ivory, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("یادآور", color = MoalemYarColors.Ivory, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = { showExportDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_quick_export")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF / چاپ", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = { showPersonalization = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_quick_personalize")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MoalemYarColors.Ivory, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("شخصی‌سازی", color = MoalemYarColors.Ivory, fontSize = 11.5.sp)
                }
            }
        }

        feedbackMessage?.let { msg -> item { ModernFeedbackBanner(msg) { feedbackMessage = null } } }

        when (subHub) {
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModernSubSegmentedToggle(
                            options = CalendarViewMode.entries.map { it.label },
                            selectedIndex = CalendarViewMode.entries.indexOf(viewMode)
                        ) { idx -> viewMode = CalendarViewMode.entries[idx] }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { showFilterPanel = !showFilterPanel },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_toggle_filter_btn")
                            ) {
                                Icon(Icons.Default.FilterList, contentDescription = null, tint = if (filter.isActive) MoalemYarColors.Gold else MoalemYarColors.Ivory, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (filter.isActive) "فیلتر فعال" else "جستجو و فیلتر", color = if (filter.isActive) MoalemYarColors.Gold else MoalemYarColors.Ivory, fontSize = 11.5.sp)
                            }
                            if (activeClass != null) {
                                OutlinedButton(
                                    onClick = { includeAllClasses = !includeAllClasses },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cal_scope_class_btn")
                                ) {
                                    Text(if (includeAllClasses) "همه کلاس‌ها" else "فقط ${activeClass.title}", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (showFilterPanel) {
                            CalendarFilterCard(
                                filter = filter,
                                categories = categories.map { it.title },
                                onChange = { filter = it },
                                onClear = { filter = CalendarFilterState() }
                            )
                        }
                    }
                }

                when (viewMode) {
                    CalendarViewMode.DAILY -> calendarDailyPlannerItems(
                        selectedDateShamsi = selectedDateShamsi,
                        todayShamsi = todayShamsi,
                        compactLayout = prefs.compactLayout,
                        showOfficialHolidays = prefs.showOfficialHolidays,
                        dayHolidays = holidaysByDate[selectedDateShamsi] ?: planningRepo.getDayHolidaysSummary(selectedDateShamsi, customHolidays),
                        dayEntries = entriesByDate[selectedDateShamsi].orEmpty(),
                        untimedOpenTasks = untimedOpenTasks,
                        onShiftDay = { delta -> selectDateAndSyncMonth(shiftNumericPersianDate(selectedDateShamsi, delta)) },
                        onJumpToday = jumpToToday,
                        onAddEventForDay = { editingEventOccDate = selectedDateShamsi; editingEventState = null to RecurrenceEditScope.ENTIRE_SERIES },
                        onAddTaskForDay = { editingTaskState = true to null },
                        onAddReminderForDay = { editingReminderState = true to (null to selectedDateShamsi) },
                        onToggleEntryComplete = { entry -> calendarRepo.toggleTimelineCompletion(entry, !entry.completed); refreshAll() },
                        onEntryClick = { detailEntry = it },
                        onOpenEntrySource = openModuleSource,
                        onPostponeEntry = { postponeEntryTarget = it },
                        onToggleUntimedTask = { task -> opsRepo.setTeacherTaskCompleted(task.id, !task.completed); refreshAll() },
                        onMoveTaskOrder = { a, b -> planningRepo.swapTaskOrder(a.id, a.sortOrder, b.id, b.sortOrder); refreshAll() },
                        onPostponeTask = { postponeTaskTarget = it },
                        onEditTask = { editingTaskState = true to it }
                    )

                    CalendarViewMode.WEEKLY -> calendarWeeklyPlannerItems(
                        weekStartShamsi = weekStartShamsi,
                        weekEndShamsi = weekEndShamsi,
                        todayShamsi = todayShamsi,
                        compactLayout = prefs.compactLayout,
                        showOfficialHolidays = prefs.showOfficialHolidays,
                        entriesByDate = entriesByDate,
                        holidaysByDate = holidaysByDate,
                        weeklyGoals = milestones.filter { it.goalType == "weekly" && (it.weekStartShamsi.isBlank() || it.weekStartShamsi == weekStartShamsi) },
                        onShiftWeek = { delta -> selectDateAndSyncMonth(shiftNumericPersianDate(selectedDateShamsi, delta)) },
                        onJumpCurrentWeek = jumpToToday,
                        onDuplicatePrevWeek = {
                            val copied = calendarRepo.duplicatePreviousWeek(weekStartShamsi)
                            refreshAll()
                            feedbackMessage = if (copied > 0) "${copied.toPersianDigits()} مورد از هفته قبل کپی شد." else "موردی در هفته قبل برای کپی یافت نشد."
                        },
                        onMoveUnfinishedToToday = {
                            var moved = 0
                            allTasks.filter { !it.completed && it.dueDateShamsi.isNotBlank() && it.dueDateShamsi < todayShamsi }.forEach {
                                if (planningRepo.postponeTaskToDate(it.id, todayShamsi)) moved++
                            }
                            refreshAll()
                            feedbackMessage = if (moved > 0) "${moved.toPersianDigits()} کار ناتمام به امروز منتقل شد." else "کار ناتمام عقب‌افتاده‌ای وجود ندارد."
                        },
                        onOpenTemplates = { showTemplatesDialog = true },
                        onAddWeeklyGoal = { milestoneDialogState = Triple(true, null, "weekly") },
                        onToggleGoal = { ms -> planningRepo.toggleMilestoneCompleted(ms.id, !ms.completed); refreshAll() },
                        onDeleteGoal = { ms -> pendingConfirm = CalendarPendingConfirm.DeleteMilestone(ms) },
                        onSelectDayToDaily = { d -> selectDateAndSyncMonth(d); viewMode = CalendarViewMode.DAILY },
                        onToggleEntryComplete = { entry -> calendarRepo.toggleTimelineCompletion(entry, !entry.completed); refreshAll() },
                        onEntryClick = { detailEntry = it }
                    )

                    CalendarViewMode.MONTHLY -> calendarMonthlyPlannerItems(
                        monthYear = monthYear,
                        monthZeroBased = monthZeroBased,
                        selectedDateShamsi = selectedDateShamsi,
                        todayShamsi = todayShamsi,
                        prefs = prefs,
                        entriesByDate = entriesByDate,
                        holidaysByDate = holidaysByDate,
                        monthlyReview = monthlyReview,
                        monthlyGoals = milestones.filter { it.goalType == "monthly" && (it.monthIndex == monthZeroBased + 1 || it.monthIndex == 0) },
                        onPrevMonth = { shiftMonthBy(-1) },
                        onNextMonth = { shiftMonthBy(1) },
                        onJumpToday = jumpToToday,
                        onSelectDate = { d -> selectedDateShamsi = d },
                        onAddEventForDate = { d -> editingEventOccDate = d; selectedDateShamsi = d; editingEventState = null to RecurrenceEditScope.ENTIRE_SERIES },
                        onAddTaskForDate = { d -> selectedDateShamsi = d; editingTaskState = true to null },
                        onAddReminderForDate = { d -> editingReminderState = true to (null to d) },
                        onToggleEntryComplete = { entry -> calendarRepo.toggleTimelineCompletion(entry, !entry.completed); refreshAll() },
                        onEntryClick = { detailEntry = it },
                        onOpenEntrySource = openModuleSource,
                        onAddMonthlyGoal = { milestoneDialogState = Triple(true, null, "monthly") },
                        onToggleGoal = { ms -> planningRepo.toggleMilestoneCompleted(ms.id, !ms.completed); refreshAll() },
                        onDeleteGoal = { ms -> pendingConfirm = CalendarPendingConfirm.DeleteMilestone(ms) }
                    )

                    CalendarViewMode.YEARLY -> calendarYearlyOverviewItems(
                        year = overviewYear,
                        allYearEntries = timelineEntries,
                        customHolidays = customHolidays,
                        activeAcademicYear = activeAcademicYear,
                        milestones = milestones,
                        onPrevYear = { overviewYear-- },
                        onNextYear = { overviewYear++ },
                        onOpenMonth = { mZero -> monthYear = overviewYear; monthZeroBased = mZero; viewMode = CalendarViewMode.MONTHLY },
                        onAddMilestone = { milestoneDialogState = Triple(true, null, "annual") },
                        onToggleMilestone = { ms -> planningRepo.toggleMilestoneCompleted(ms.id, !ms.completed); refreshAll() },
                        onDeleteMilestone = { ms -> pendingConfirm = CalendarPendingConfirm.DeleteMilestone(ms) }
                    )
                }
            }

            1 -> remindersManagementItems(
                allReminders = allReminders,
                selectedTab = remTab,
                categoryFilter = remCategoryFilter,
                searchQuery = remSearchQuery,
                todayAscii = todayShamsi,
                todayYear = todayYear,
                todayDayOfYear = todayDayOfYear,
                nowMs = nowMs,
                notificationsEnabled = notificationsEnabled,
                canExactAlarm = canExactAlarm,
                onSendTestNotification = sendTestNotification,
                onOpenNotificationSettings = requestOrOpenNotifications,
                onSelectTab = { remTab = it },
                onSearchChange = { remSearchQuery = it },
                onCategoryFilterChange = { remCategoryFilter = it },
                onAddNewReminder = { editingReminderState = true to (null to selectedDateShamsi) },
                onClearCompleted = { pendingConfirm = CalendarPendingConfirm.ClearCompletedReminders(allReminders.count { it.completed }) },
                onToggleCompleted = { rem -> teacherRepo.setReminderCompleted(rem.id, !rem.completed); refreshAll() },
                onSnooze = { rem, mins -> teacherRepo.snoozeReminder(rem.id, mins); refreshAll(); feedbackMessage = "یادآور به‌تعویق افتاد." },
                onEditReminder = { rem -> editingReminderState = true to (rem to null) },
                onDeleteReminder = { rem -> pendingConfirm = CalendarPendingConfirm.DeleteReminder(rem) }
            )

            2 -> calendarHolidaysManagementItems(
                monthYear = monthYear,
                monthZeroBased = monthZeroBased,
                customHolidays = customHolidays,
                onAddHoliday = { holidayDialogState = true to null },
                onEditHoliday = { hol -> holidayDialogState = true to hol },
                onDeleteHoliday = { hol -> pendingConfirm = CalendarPendingConfirm.DeleteHoliday(hol) },
                onToggleOfficialVisibility = { dateStr, title, hide ->
                    planningRepo.toggleHideOfficialHoliday(dateStr, title, hide)
                    refreshAll()
                    feedbackMessage = if (hide) "تعطیلی رسمی در تقویم محلی مخفی شد." else "تعطیلی رسمی دوباره نمایش داده شد."
                }
            )

            else -> calendarAcademicPlanningItems(
                academicYears = academicYears,
                activeYear = activeAcademicYear,
                milestones = milestones,
                onAddAcademicYear = { editingYearDialog = true to null },
                onActivateYear = { yr -> planningRepo.setActiveAcademicYear(yr.id); refreshAll(); feedbackMessage = "سال تحصیلی «${yr.title.toPersianDigits()}» فعال شد." },
                onEditYear = { yr -> editingYearDialog = true to yr },
                onAddMilestone = { milestoneDialogState = Triple(true, null, "annual") },
                onToggleMilestone = { ms -> planningRepo.toggleMilestoneCompleted(ms.id, !ms.completed); refreshAll() },
                onEditMilestone = { ms -> milestoneDialogState = Triple(true, ms, ms.goalType) },
                onDeleteMilestone = { ms -> pendingConfirm = CalendarPendingConfirm.DeleteMilestone(ms) }
            )
        }
    }

    CalendarDashboardDialogsHost(
        context = context,
        calendarRepo = calendarRepo,
        planningRepo = planningRepo,
        teacherRepo = teacherRepo,
        opsRepo = opsRepo,
        featureRepo = featureRepo,
        classes = classes,
        studentsByClass = studentsByClass,
        categories = categories,
        prefs = prefs,
        activeAcademicYear = activeAcademicYear,
        templates = templates,
        selectedDateShamsi = selectedDateShamsi,
        weekStartShamsi = weekStartShamsi,
        weekEndShamsi = weekEndShamsi,
        monthYear = monthYear,
        monthZeroBased = monthZeroBased,
        weekEntries = if (viewMode == CalendarViewMode.WEEKLY) timelineEntries else calendarRepo.getTimelineForRange(weekStartShamsi, weekEndShamsi, includeAllClasses = true),
        detailEntry = detailEntry,
        onDismissDetail = { detailEntry = null },
        editingEventState = editingEventState,
        editingEventOccDate = editingEventOccDate,
        onOpenEventForm = { ev, scope, occDate -> editingEventOccDate = occDate; editingEventState = ev to scope },
        onDismissEventForm = { editingEventState = null },
        editingTaskState = editingTaskState,
        onOpenTaskForm = { editingTaskState = true to it },
        onDismissTaskForm = { editingTaskState = false to null },
        editingReminderState = editingReminderState,
        onOpenReminderForm = { r, d -> editingReminderState = true to (r to d) },
        onDismissReminderForm = { editingReminderState = false to (null to null) },
        postponeEntryTarget = postponeEntryTarget,
        onOpenPostponeEntry = { postponeEntryTarget = it },
        onDismissPostponeEntry = { postponeEntryTarget = null },
        postponeTaskTarget = postponeTaskTarget,
        onDismissPostponeTask = { postponeTaskTarget = null },
        showPersonalization = showPersonalization,
        onDismissPersonalization = { showPersonalization = false },
        showExportDialog = showExportDialog,
        onDismissExport = { showExportDialog = false },
        editingYearDialog = editingYearDialog,
        onDismissYearDialog = { editingYearDialog = false to null },
        milestoneDialogState = milestoneDialogState,
        onDismissMilestoneDialog = { milestoneDialogState = Triple(false, null, "annual") },
        holidayDialogState = holidayDialogState,
        onDismissHolidayDialog = { holidayDialogState = false to null },
        showTemplatesDialog = showTemplatesDialog,
        onDismissTemplates = { showTemplatesDialog = false },
        pendingConfirm = pendingConfirm,
        onSetPendingConfirm = { pendingConfirm = it },
        pendingRecurrencePrompt = pendingRecurrencePrompt,
        onSetPendingRecurrencePrompt = { pendingRecurrencePrompt = it },
        onOpenModuleSource = openModuleSource,
        onFeedback = { feedbackMessage = it },
        onRefresh = refreshAll
    )
}

@Composable
private fun CalendarFilterCard(
    filter: CalendarFilterState,
    categories: List<String>,
    onChange: (CalendarFilterState) -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.9f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernSearchField(
                value = filter.query,
                onValueChange = { onChange(filter.copy(query = it)) },
                placeholder = "جستجو در عنوان، مکان، درس، تاریخ یا دانش‌آموز..."
            )
            ModernFilterChipRow(
                options = listOf("همه") + categories,
                selected = filter.category,
                onSelect = { onChange(filter.copy(category = it)) }
            )
            ModernFilterChipRow(
                options = listOf("همه", "باز", "انجام‌شده", "عقب‌افتاده", "بدون_زمان"),
                selected = filter.statusFilter,
                onSelect = { onChange(filter.copy(statusFilter = it)) }
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("همه" to "همه اولویت‌ها") + CalendarPriority.entries.map { it.code to it.persianLabel }).forEach { (code, lbl) ->
                    val picked = filter.priority == code
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                            .clickable { onChange(filter.copy(priority = code)) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(lbl, color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
            if (filter.isActive) {
                TextButton(onClick = onClear, modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)) {
                    Text("پاک کردن همه فیلترها", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
