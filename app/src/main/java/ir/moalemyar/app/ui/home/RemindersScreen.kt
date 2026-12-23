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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.ui.calendar.CalendarDashboardScreen
import ir.moalemyar.app.ui.theme.MoalemYarColors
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
    onSelectClass: (Long) -> Unit = {},
    dataVersion: Int,
    onDataChanged: () -> Unit,
    requestedModuleTable: String? = null,
    onNavigateToModule: (Int, String?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    CalendarDashboardScreen(
        selectedClassId = selectedClassId,
        onSelectClass = onSelectClass,
        dataVersion = dataVersion,
        onDataChanged = onDataChanged,
        requestedModuleTable = requestedModuleTable,
        onNavigateToModule = onNavigateToModule,
        modifier = modifier
    )
}
internal fun LazyListScope.remindersManagementItems(
    allReminders: List<LocalReminder>,
    selectedTab: Int,
    categoryFilter: String,
    searchQuery: String,
    todayAscii: String,
    todayYear: Int,
    todayDayOfYear: Int,
    nowMs: Long,
    notificationsEnabled: Boolean = true,
    canExactAlarm: Boolean = true,
    onSendTestNotification: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onSelectTab: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (String) -> Unit,
    onAddNewReminder: () -> Unit,
    onClearCompleted: () -> Unit,
    onToggleCompleted: (LocalReminder) -> Unit,
    onSnooze: (LocalReminder, Int) -> Unit,
    onEditReminder: (LocalReminder) -> Unit,
    onDeleteReminder: (LocalReminder) -> Unit
) {
    fun isSamePersianDay(millis: Long): Boolean {
        val c = newRemCal().apply { timeInMillis = millis }
        return c.get(Calendar.YEAR) == todayYear && c.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
    }
    val completedCount = allReminders.count { it.completed }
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
                    onSelectTab = onSelectTab
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernSearchField(value = searchQuery, onValueChange = onSearchChange, placeholder = "جستجو در یادآورها...", modifier = Modifier.weight(1f))
                    Button(
                        onClick = onAddNewReminder,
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
                    onSelect = onCategoryFilterChange
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = if (notificationsEnabled) MoalemYarColors.GoldLight else Color(0xFFFFB4AB),
                        modifier = Modifier.size(18.dp)
                    )
                    val statusText = when {
                        !notificationsEnabled -> "وضعیت اعلان: خاموش"
                        !canExactAlarm -> "وضعیت اعلان: فعال (غیر‌دقیق)"
                        else -> "وضعیت اعلان: فعال و دقیق"
                    }
                    Text(
                        text = statusText,
                        color = MoalemYarColors.Ivory,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = if (notificationsEnabled) onSendTestNotification else onOpenNotificationSettings,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("rem_test_notif_btn")
                    ) {
                        Text(
                            text = if (notificationsEnabled) "اعلان تستی" else "فعال‌سازی",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (completedCount > 0 && (selectedTab == 0 || selectedTab == 4)) {
                item {
                    OutlinedButton(
                        onClick = onClearCompleted,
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
                                onSearchChange("")
                                onCategoryFilterChange("همه")
                            } else {
                                onAddNewReminder()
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
                                IconButton(onClick = { onToggleCompleted(rem) }) {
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
                                        onClick = { onSnooze(rem, 60) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Snooze, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.size(3.dp))
                                        Text("+۱ ساعت", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onSnooze(rem, 24 * 60) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("فردا", color = MoalemYarColors.ForestDeep, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold) }
                                }
                                OutlinedButton(
                                    onClick = { onEditReminder(rem) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش یادآور", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = { onDeleteReminder(rem) },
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

@Composable
internal fun ModernReminderFormDialog(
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
                PersianDatePickerField(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ شمسی",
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
                PersianTimePickerField(
                    value = formatHourMinuteAscii(
                        hourStr.toAsciiDigits().toIntOrNull() ?: 8,
                        minuteStr.toAsciiDigits().toIntOrNull() ?: 0
                    ),
                    onValueChange = { picked ->
                        val (ph, pm) = parseHourMinute(picked, 8, 0)
                        hourStr = ph.toString().padStart(2, '0')
                        minuteStr = pm.toString().padStart(2, '0')
                        error = null
                    },
                    label = "زمان یادآور (ساعت و دقیقه)",
                    dialogTitle = "انتخاب ساعت یادآور",
                    quickPresets = listOf("07:30", "09:00", "12:00", "16:00", "20:00", "21:30"),
                    testTag = "reminder_time_picker_field",
                    modifier = Modifier.fillMaxWidth()
                )
                val isSelectedTimeInPast = remember(validatedDate, hourStr, minuteStr) {
                    val norm = validatedDate ?: return@remember false
                    val h = hourStr.toAsciiDigits().toIntOrNull() ?: return@remember false
                    val m = minuteStr.toAsciiDigits().toIntOrNull() ?: return@remember false
                    if (h !in 0..23 || m !in 0..59) return@remember false
                    val candidate = parseNumericPersianDate(norm).apply {
                        set(Calendar.HOUR_OF_DAY, h)
                        set(Calendar.MINUTE, m)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    candidate <= System.currentTimeMillis()
                }
                if (isSelectedTimeInPast) {
                    Text(
                        "توجه: زمان انتخاب‌شده گذشته است و برای آن اعلانی ارسال نمی‌شود.",
                        color = Color(0xFFFFB4AB),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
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
