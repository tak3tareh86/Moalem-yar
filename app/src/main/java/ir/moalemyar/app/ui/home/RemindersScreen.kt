package ir.moalemyar.app.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.icu.util.Calendar
import android.icu.util.ULocale
import android.os.Build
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.PersianHolidayCalendar
import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

private fun newRemCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private val REMINDER_CATEGORIES = listOf("آموزشی", "کلاسی", "جلسات", "اداری", "شخصی")

@Composable
fun RemindersScreen(
    selectedClassId: Long? = null,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val eduRepo = remember { LocalEducationRepository(context) }
    val toolsRepo = remember { LocalClassToolsRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }

    var viewMode by remember { mutableIntStateOf(0) } // 0 = فهرست یادآورها، 1 = تقویم ماهانه
    var selectedTab by remember { mutableIntStateOf(0) }
    var categoryFilter by remember { mutableStateOf("همه") }
    var searchQuery by remember { mutableStateOf("") }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val initCal = remember { newRemCal() }
    var calYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var calMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var calDay by remember { mutableIntStateOf(initCal.get(Calendar.DAY_OF_MONTH)) }
    var prefilledDateForNew by remember { mutableStateOf<String?>(null) }

    var showDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<LocalReminder?>(null) }
    var pendingDeleteReminder by remember { mutableStateOf<LocalReminder?>(null) }
    var confirmClearCompleted by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
        feedbackMessage = if (granted) "اعلان‌های یادآور فعال شدند." else "برای دریافت هشدار به موقع، مجوز اعلان را از تنظیمات فعال کنید."
    }

    val allReminders = remember(dataVersion, localRefresh) { teacherRepo.getReminders(includeCompleted = true) }
    val events = remember(dataVersion, localRefresh) { opsRepo.getEvents() }
    val activeClassId = remember(selectedClassId, dataVersion, localRefresh) {
        selectedClassId ?: featureRepo.getPreference("selected_class_id").toLongOrNull() ?: teacherRepo.getClasses().firstOrNull()?.id
    }
    val exams = remember(activeClassId, dataVersion, localRefresh) { eduRepo.getExams(activeClassId) }
    val assignments = remember(activeClassId, dataVersion, localRefresh) {
        activeClassId?.let { eduRepo.getAssignments(it) }.orEmpty()
    }
    val weeklyLessons = remember(activeClassId, dataVersion, localRefresh) {
        activeClassId?.let { toolsRepo.getAllWeeklyLessons(it) }.orEmpty()
    }
    val nowMs = System.currentTimeMillis()
    val todayCal = remember(localRefresh, dataVersion) { newRemCal() }
    val todayAscii = remember(localRefresh, dataVersion) { formatNumericPersianDate(todayCal) }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)

    fun isSamePersianDay(millis: Long): Boolean {
        val c = newRemCal().apply { timeInMillis = millis }
        return c.get(Calendar.YEAR) == todayYear && c.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
    }

    val todayCount = allReminders.count { !it.completed && isSamePersianDay(it.dueAt) }
    val overdueCount = allReminders.count { !it.completed && it.dueAt < nowMs && !isSamePersianDay(it.dueAt) }
    val upcomingCount = allReminders.count { !it.completed && it.dueAt > nowMs && !isSamePersianDay(it.dueAt) }
    val completedCount = allReminders.count { it.completed }

    val refreshAll: () -> Unit = { localRefresh++; onDataChanged() }

    val toggleCompletedAction: (LocalReminder) -> Unit = { rem ->
        teacherRepo.setReminderCompleted(rem.id, !rem.completed)
        refreshAll()
        feedbackMessage = if (!rem.completed) {
            if (rem.repeatRule != "none") "انجام شد و نوبت بعدی زمان‌بندی گردید." else "یادآور تکمیل شد."
        } else "یادآور دوباره فعال شد."
    }

    LazyColumn(
        modifier = modifier.background(MoalemYarGradients.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= 33) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("فعال‌سازی هشدار روی گوشی", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text("برای نمایش اعلان در زمان مقرر، مجوز اعلان را تأیید کنید.", color = MoalemYarColors.OnDark, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("فعال‌سازی", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModernKpiTile("امروز", todayCount.toString(), R.drawable.calendar, Modifier.weight(1f)) { viewMode = 0; selectedTab = 1 }
                ModernKpiTile("عقب‌افتاده", overdueCount.toString(), R.drawable.notifications, Modifier.weight(1f)) { viewMode = 0; selectedTab = 2 }
                ModernKpiTile("آینده", upcomingCount.toString(), R.drawable.lesson_plan, Modifier.weight(1f)) { viewMode = 0; selectedTab = 3 }
                ModernKpiTile("انجام‌شده", completedCount.toString(), R.drawable.evaluation, Modifier.weight(1f)) { viewMode = 0; selectedTab = 4 }
            }
        }

        item {
            ModernSubSegmentedToggle(
                options = listOf("فهرست یادآورها", "تقویم ماهانه شمسی"),
                selectedIndex = viewMode,
                onSelect = { viewMode = it; feedbackMessage = null }
            )
        }

        if (viewMode == 1) {
            persianMonthlyCalendarItems(
                monthYear = calYear,
                monthZeroBased = calMonth,
                selectedDay = calDay,
                todayAscii = todayAscii,
                reminders = allReminders,
                events = events,
                exams = exams,
                assignments = assignments,
                weeklyLessons = weeklyLessons,
                onPrevMonth = {
                    val (ny, nm) = shiftYearMonth(calYear, calMonth, -1)
                    calYear = ny; calMonth = nm
                },
                onNextMonth = {
                    val (ny, nm) = shiftYearMonth(calYear, calMonth, 1)
                    calYear = ny; calMonth = nm
                },
                onJumpToToday = {
                    val nowC = newRemCal()
                    calYear = nowC.get(Calendar.YEAR)
                    calMonth = nowC.get(Calendar.MONTH)
                    calDay = nowC.get(Calendar.DAY_OF_MONTH)
                },
                onSelectDay = { calDay = it },
                onToggleReminderCompleted = toggleCompletedAction,
                onAddReminderForDate = { d ->
                    editingReminder = null
                    prefilledDateForNew = d
                    showDialog = true
                }
            )
        } else {
            item {
                ModernTabBar(
                    tabs = listOf(
                        ModernTabItem(0, "همه", Icons.Default.NotificationsActive),
                        ModernTabItem(1, "امروز", Icons.Default.Event),
                        ModernTabItem(2, "عقب‌افتاده", Icons.Default.WarningAmber),
                        ModernTabItem(3, "آینده", Icons.Default.Alarm),
                        ModernTabItem(4, "تکمیل‌شده", Icons.Default.CheckCircle)
                    ),
                    selectedTab = selectedTab,
                    tagPrefix = "rem_tab",
                    onSelectTab = { selectedTab = it; feedbackMessage = null }
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernSearchField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = "جستجو در یادآورها...", modifier = Modifier.weight(1f))
                    Button(
                        onClick = { editingReminder = null; prefilledDateForNew = null; showDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 52.dp).testTag("rem_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "یادآور جدید", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("یادآور جدید", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            item {
                ModernFilterChipRow(
                    options = listOf("همه") + REMINDER_CATEGORIES,
                    selected = categoryFilter,
                    onSelect = { categoryFilter = it }
                )
            }

            if (completedCount > 0 && (selectedTab == 0 || selectedTab == 4)) {
                item {
                    OutlinedButton(
                        onClick = { confirmClearCompleted = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rem_clear_completed_btn")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color(0xFFFFDAD6), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "پاک‌سازی یادآورهای انجام‌شده (${completedCount.toPersianDigits()})",
                            color = Color(0xFFFFDAD6),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            feedbackMessage?.let { msg -> item { ModernFeedbackBanner(msg) { feedbackMessage = null } } }

            val visible = allReminders.filter { item ->
                val tabOk = when (selectedTab) {
                    1 -> !item.completed && isSamePersianDay(item.dueAt)
                    2 -> !item.completed && item.dueAt < nowMs && !isSamePersianDay(item.dueAt)
                    3 -> !item.completed && item.dueAt > nowMs && !isSamePersianDay(item.dueAt)
                    4 -> item.completed
                    else -> true
                }
                val catOk = categoryFilter == "همه" || item.category == categoryFilter
                val q = searchQuery.trim()
                val qOk = q.isBlank() || item.title.contains(q, true) || item.description.contains(q, true)
                tabOk && catOk && qOk
            }

            if (visible.isEmpty()) {
                item {
                    val hasFilter = searchQuery.isNotBlank() || categoryFilter != "همه"
                    MyClassEmptyStateCard(
                        title = if (hasFilter) "یادآوری مطابق فیلتر پیدا نشد" else "یادآوری در این بخش ثبت نشده است",
                        description = if (hasFilter) {
                            "برای دیدن همه یادآورها عبارت جستجو یا دسته‌بندی را پاک کنید."
                        } else {
                            "با «یادآور جدید» جلسات اولیا، تاریخ آزمون‌ها و کارهای اداری را بدون فراموشی زمان‌بندی کنید."
                        },
                        actionLabel = if (hasFilter) "پاک کردن فیلترها" else "ثبت یادآور جدید",
                        onAction = {
                            if (hasFilter) {
                                searchQuery = ""
                                categoryFilter = "همه"
                            } else {
                                editingReminder = null
                                prefilledDateForNew = null
                                showDialog = true
                            }
                        },
                        testTag = "rem_empty"
                    )
                }
            } else {
                items(visible, key = { it.id }) { rem ->
                    val cal = newRemCal().apply { timeInMillis = rem.dueAt }
                    val remDateAscii = formatNumericPersianDate(cal)
                    val dateLabel = formatFullPersianDate(cal)
                    val clockLabel = "${cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${cal.get(Calendar.MINUTE).toString().padStart(2, '0')}".toPersianDigits()
                    val isOverdue = !rem.completed && rem.dueAt < nowMs
                    val dayDelta = daysBetweenPersianDates(todayAscii, remDateAscii)
                    val statusTag = when {
                        rem.completed -> "انجام‌شده"
                        dayDelta == null -> null
                        dayDelta < 0 -> "${(-dayDelta).toPersianDigits()} روز تأخیر"
                        dayDelta == 0 && rem.dueAt < nowMs -> "گذشته از ساعت امروز"
                        dayDelta == 0 -> "امروز"
                        dayDelta == 1 -> "فردا"
                        else -> "${dayDelta.toPersianDigits()} روز دیگر"
                    }
                    val (prioLabel, prioColor) = when (rem.priority) {
                        "high" -> "فوری" to Color(0xFF9E2A2B)
                        "low" -> "کم" to MoalemYarColors.MutedInk
                        else -> "عادی" to MoalemYarColors.Emerald
                    }
                    val repeatLabel = when (rem.repeatRule) {
                        "daily" -> "روزانه"
                        "weekly" -> "هفتگی"
                        "monthly" -> "ماهانه"
                        else -> ""
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isOverdue) {
                                    Modifier.border(1.dp, Color(0xFF9E2A2B).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                } else Modifier
                            ),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(onClick = { toggleCompletedAction(rem) }) {
                                    Icon(
                                        imageVector = if (rem.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = "تکمیل یادآور",
                                        tint = MoalemYarColors.Emerald
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rem.title,
                                        color = if (rem.completed) MoalemYarColors.MutedInk else MoalemYarColors.ForestDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        textDecoration = if (rem.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        "$dateLabel • ساعت $clockLabel",
                                        color = if (isOverdue) Color(0xFF9E2A2B) else MoalemYarColors.MutedInk,
                                        fontSize = 11.sp,
                                        fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                Box(modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(prioColor).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                    Text(prioLabel, color = MoalemYarColors.OnDark, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MoalemYarColors.Cream).padding(horizontal = 7.dp, vertical = 3.dp)) {
                                    Text(rem.category, color = MoalemYarColors.ForestDeep, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                statusTag?.let { st ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isOverdue) Color(0xFFFDECEC) else MoalemYarColors.Gold.copy(alpha = 0.25f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            st,
                                            color = if (isOverdue) Color(0xFF9E2A2B) else MoalemYarColors.ForestDeep,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (repeatLabel.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MoalemYarColors.Emerald.copy(alpha = 0.14f)).padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.Repeat, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(12.dp))
                                        Text(repeatLabel, color = MoalemYarColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (rem.description.isNotBlank()) Text(rem.description, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!rem.completed) {
                                    OutlinedButton(
                                        onClick = {
                                            teacherRepo.snoozeReminder(rem.id, 60)
                                            refreshAll()
                                            feedbackMessage = "یادآور ۱ ساعت به تعویق افتاد."
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Snooze, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.size(3.dp))
                                        Text("+۱ ساعت", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            teacherRepo.snoozeReminder(rem.id, 24 * 60)
                                            refreshAll()
                                            feedbackMessage = "یادآور به فردا منتقل شد."
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("فردا", color = MoalemYarColors.ForestDeep, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold) }
                                }
                                OutlinedButton(
                                    onClick = { editingReminder = rem; showDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش یادآور", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = { pendingDeleteReminder = rem },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف یادآور", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteReminder?.let { rem ->
        AlertDialog(
            onDismissRequest = { pendingDeleteReminder = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("حذف یادآور", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف یادآور «${rem.title}» مطمئن هستید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        teacherRepo.deleteReminder(rem.id)
                        pendingDeleteReminder = null
                        refreshAll()
                        feedbackMessage = "یادآور حذف شد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("حذف", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteReminder = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (confirmClearCompleted) {
        AlertDialog(
            onDismissRequest = { confirmClearCompleted = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("پاک‌سازی یادآورهای انجام‌شده", fontWeight = FontWeight.Bold) },
            text = { Text("آیا همه ${completedCount.toPersianDigits()} یادآور تکمیل‌شده حذف شوند؟") },
            confirmButton = {
                Button(
                    onClick = {
                        val removed = teacherRepo.deleteCompletedReminders()
                        confirmClearCompleted = false
                        refreshAll()
                        feedbackMessage = "${removed.toPersianDigits()} یادآور انجام‌شده پاک‌سازی شد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("پاک‌سازی", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearCompleted = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (showDialog) {
        ModernReminderFormDialog(
            existing = editingReminder,
            prefilledDateShamsi = prefilledDateForNew,
            onDismiss = { showDialog = false; prefilledDateForNew = null },
            onSave = { title, dueAt, desc, cat, repeatRule, priority ->
                val target = editingReminder
                if (target == null) {
                    teacherRepo.addReminder(title, dueAt, desc, cat, repeatRule, priority)
                    feedbackMessage = "یادآور «$title» ثبت شد."
                } else {
                    teacherRepo.updateReminder(target.id, title, dueAt, desc, cat, repeatRule, priority)
                    feedbackMessage = "یادآور «$title» به‌روزرسانی شد."
                }
                showDialog = false
                prefilledDateForNew = null
                refreshAll()
            }
        )
    }
}

@Composable
private fun ModernReminderFormDialog(
    existing: LocalReminder?,
    prefilledDateShamsi: String? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, dueAt: Long, description: String, category: String, repeatRule: String, priority: String) -> Unit
) {
    val baseCal = remember(existing) {
        newRemCal().apply {
            if (existing != null) timeInMillis = existing.dueAt else add(Calendar.HOUR_OF_DAY, 1)
        }
    }
    val todayNumeric = remember { formatNumericPersianDate(newRemCal()) }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var dateShamsi by remember(existing, prefilledDateShamsi) {
        mutableStateOf(
            if (existing == null && !prefilledDateShamsi.isNullOrBlank()) prefilledDateShamsi
            else formatNumericPersianDate(baseCal)
        )
    }
    var hourStr by remember(existing) { mutableStateOf(baseCal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')) }
    var minuteStr by remember(existing) { mutableStateOf(baseCal.get(Calendar.MINUTE).toString().padStart(2, '0')) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "آموزشی") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "normal") }
    var repeatRule by remember(existing) { mutableStateOf(existing?.repeatRule ?: "none") }
    var error by remember { mutableStateOf<String?>(null) }

    val validatedDate = remember(dateShamsi) { validateAndNormalizePersianDate(dateShamsi).first }
    val holidayHint = remember(validatedDate) {
        validatedDate?.let { norm ->
            val p = norm.split("/")
            val y = p.getOrNull(0)?.toIntOrNull()
            val m = p.getOrNull(1)?.toIntOrNull()
            val d = p.getOrNull(2)?.toIntOrNull()
            if (y != null && m != null && d != null) {
                val meta = PersianHolidayCalendar.getDayMeta(y, m, d)
                when {
                    meta.holidayTitles.isNotEmpty() -> "توجه: این تاریخ تعطیل رسمی است (${meta.holidayTitles.joinToString("، ")})."
                    meta.isFriday -> "توجه: این تاریخ جمعه است."
                    else -> null
                }
            } else null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت یادآور جدید" else "ویرایش یادآور", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = "عنوان یادآور",
                    options = FieldPresetOptions.reminderTitlePresets,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("تاریخ سریع:", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("امروز" to 0, "فردا" to 1, "پس‌فردا" to 2, "هفته بعد" to 7).forEach { (label, delta) ->
                        val targetDate = shiftNumericPersianDate(todayNumeric, delta)
                        val picked = dateShamsi.toAsciiDigits() == targetDate
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { dateShamsi = targetDate; error = null }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(label, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(
                    value = dateShamsi.toPersianDigits(),
                    onValueChange = { dateShamsi = it; error = null },
                    label = { Text("تاریخ شمسی (مثلاً ۱۴۰۵/۰۹/۲۴)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                holidayHint?.let { hint ->
                    Text(hint, color = Color(0xFFFFB4AB), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                Text("ساعت سریع:", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("07" to "30", "09" to "00", "12" to "00", "16" to "00", "20" to "00").forEach { (h, m) ->
                        val picked = hourStr.toAsciiDigits().padStart(2, '0') == h && minuteStr.toAsciiDigits().padStart(2, '0') == m
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { hourStr = h; minuteStr = m; error = null }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("$h:$m".toPersianDigits(), color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = hourStr,
                        onValueChange = { hourStr = it; error = null },
                        label = "ساعت",
                        options = FieldPresetOptions.hourPresets,
                        displayPersianDigits = true,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = minuteStr,
                        onValueChange = { minuteStr = it; error = null },
                        label = "دقیقه",
                        options = FieldPresetOptions.minutePresets,
                        displayPersianDigits = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("دسته‌بندی:", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    REMINDER_CATEGORIES.forEach { cat ->
                        val picked = category == cat
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { category = cat }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(cat, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }

                ModernSubSegmentedToggle(listOf("فوری", "عادی", "کم"), when (priority) { "high" -> 0; "low" -> 2; else -> 1 }) {
                    priority = when (it) { 0 -> "high"; 2 -> "low"; else -> "normal" }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none" to "یک‌بار", "daily" to "روزانه", "weekly" to "هفتگی", "monthly" to "ماهانه").forEach { (code, lbl) ->
                        val picked = repeatRule == code
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { repeatRule = code }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(lbl, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }

                OutlinedTextField(description, { description = it }, label = { Text("توضیحات (اختیاری)") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = hourStr.toAsciiDigits().toIntOrNull()
                    val m = minuteStr.toAsciiDigits().toIntOrNull()
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi)
                    when {
                        title.isBlank() -> error = "عنوان یادآور را وارد کنید."
                        dateErr != null || normDate == null -> error = dateErr ?: "تاریخ شمسی معتبر نیست."
                        h == null || h !in 0..23 || m == null || m !in 0..59 -> error = "ساعت یا دقیقه معتبر نیست."
                        else -> {
                            val cal = parseNumericPersianDate(normDate).apply {
                                set(Calendar.HOUR_OF_DAY, h)
                                set(Calendar.MINUTE, m)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onSave(title, cal.timeInMillis, description, category, repeatRule, priority)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
