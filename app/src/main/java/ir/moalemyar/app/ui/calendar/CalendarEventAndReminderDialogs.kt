package ir.moalemyar.app.ui.calendar

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.CalendarAttachmentRecord
import ir.moalemyar.app.data.local.CalendarCategoryRecord
import ir.moalemyar.app.data.local.CalendarConflict
import ir.moalemyar.app.data.local.CalendarEventRecord
import ir.moalemyar.app.data.local.CalendarPriority
import ir.moalemyar.app.data.local.CalendarRecurrenceEndType
import ir.moalemyar.app.data.local.CalendarRecurrenceType
import ir.moalemyar.app.data.local.CalendarReminderConfigRecord
import ir.moalemyar.app.data.local.ExtendedTeacherTask
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.data.local.RecurrenceEditScope
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.PersianTimePickerField
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

private val REMINDER_OFFSET_PRESETS = listOf(
    0 to "در زمان شروع",
    15 to "۱۵ دقیقه قبل",
    30 to "۳۰ دقیقه قبل",
    60 to "۱ ساعت قبل",
    1440 to "۱ روز قبل",
    4320 to "۳ روز قبل"
)

@Composable
internal fun CalendarEventFormDialog(
    existing: CalendarEventRecord?,
    initialDateShamsi: String,
    categories: List<CalendarCategoryRecord>,
    classes: List<LocalClass>,
    studentsByClass: Map<Long, List<LocalStudent>>,
    initialReminderConfigs: List<CalendarReminderConfigRecord>,
    existingAttachments: List<CalendarAttachmentRecord>,
    academicYearTitle: String,
    onDeleteAttachment: (CalendarAttachmentRecord) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        record: CalendarEventRecord,
        reminderConfigs: List<CalendarReminderConfigRecord>,
        pendingAttachmentUris: List<Uri>
    ) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: categories.firstOrNull()?.title ?: "رویداد مدرسه") }
    var startDate by remember(existing, initialDateShamsi) { mutableStateOf(existing?.startDateShamsi ?: initialDateShamsi) }
    var endDate by remember(existing) { mutableStateOf(existing?.endDateShamsi.orEmpty()) }
    var allDay by remember(existing) { mutableStateOf(existing?.allDay ?: false) }
    var startTime by remember(existing) { mutableStateOf(existing?.startTime?.ifBlank { "08:00" } ?: "08:00") }
    var endTime by remember(existing) { mutableStateOf(existing?.endTime?.ifBlank { "09:00" } ?: "09:00") }
    var location by remember(existing) { mutableStateOf(existing?.location.orEmpty()) }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: CalendarPriority.NORMAL.code) }
    var classId by remember(existing) { mutableStateOf(existing?.classId) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var studentId by remember(existing) { mutableStateOf(existing?.studentId) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

    var recType by remember(existing) { mutableStateOf(CalendarRecurrenceType.fromCode(existing?.recurrenceType ?: "none")) }
    var recIntervalStr by remember(existing) { mutableStateOf((existing?.recurrenceInterval ?: 1).toString()) }
    var recWeekdays by remember(existing) { mutableStateOf(existing?.recurrenceDays?.toSet() ?: setOf(PersianCalendarRecurrence.persianWeekdayOneBased(initialDateShamsi))) }
    var recEndType by remember(existing) { mutableStateOf(CalendarRecurrenceEndType.fromCode(existing?.recurrenceEndType ?: "never")) }
    var recEndDate by remember(existing) { mutableStateOf(existing?.recurrenceEndDate.orEmpty()) }
    var recCountStr by remember(existing) { mutableStateOf((existing?.recurrenceCount?.takeIf { it > 0 } ?: 10).toString()) }

    var selectedOffsets by remember(existing) {
        mutableStateOf(
            initialReminderConfigs.map { it.offsetMinutes }.toSet().ifEmpty { emptySet() }
        )
    }
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingUris = pendingUris + uri
    }

    val classStudents = remember(classId, studentsByClass) {
        classId?.let { studentsByClass[it].orEmpty() }.orEmpty()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت رویداد جدید تقویم" else "ویرایش رویداد تقویم", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = "عنوان رویداد *",
                    options = FieldPresetOptions.eventTitlePresets,
                    testTag = "cal_event_title_input",
                    modifier = Modifier.fillMaxWidth()
                )

                Text("دسته‌بندی:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val active = category == cat.title
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .clickable { category = cat.title }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CategoryDot(cat.colorHex, 9)
                            Text(cat.title, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp)
                        }
                    }
                }

                PersianDatePickerField(startDate, { startDate = it; errorMsg = null }, "تاریخ شروع (شمسی) *", modifier = Modifier.fillMaxWidth())
                PersianDatePickerField(endDate, { endDate = it; errorMsg = null }, "تاریخ پایان (اختیاری برای چندروزه)", modifier = Modifier.fillMaxWidth())

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MoalemYarColors.Forest)
                        .clickable { allDay = !allDay }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("رویداد تمام‌روز (بدون ساعت مشخص)", color = MoalemYarColors.Ivory, fontSize = 11.5.sp)
                    Switch(
                        checked = allDay,
                        onCheckedChange = { allDay = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = MoalemYarColors.ForestDeep, checkedTrackColor = MoalemYarColors.Gold)
                    )
                }

                if (!allDay) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersianTimePickerField(
                            value = startTime,
                            onValueChange = { startTime = it; errorMsg = null },
                            label = "ساعت شروع *",
                            modifier = Modifier.weight(1f)
                        )
                        PersianTimePickerField(
                            value = endTime,
                            onValueChange = { endTime = it; errorMsg = null },
                            label = "ساعت پایان",
                            allowClear = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(location, { location = it }, label = { Text("مکان (اختیاری)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())

                Text("اولویت:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarPriority.entries.forEach { p ->
                        val active = priority == p.code
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) priorityBadgeColor(p) else MoalemYarColors.Forest)
                                .clickable { priority = p.code }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.persianLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (classes.isNotEmpty()) {
                    Text("اتصال به کلاس (اختیاری):", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (classId == null) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { classId = null; studentId = null }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("همه / شخصی", color = MoalemYarColors.Ivory, fontSize = 11.sp) }
                        classes.forEach { cls ->
                            val active = classId == cls.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .clickable {
                                        classId = cls.id
                                        if (studentId != null && studentsByClass[cls.id].orEmpty().none { it.id == studentId }) {
                                            studentId = null
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(cls.title, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                        }
                    }
                }

                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "درس مرتبط (اختیاری)",
                    options = FieldPresetOptions.allElementarySubjects,
                    modifier = Modifier.fillMaxWidth()
                )

                if (classStudents.isNotEmpty()) {
                    Text("دانش‌آموز مرتبط (اختیاری):", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (studentId == null) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { studentId = null }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("بدون دانش‌آموز", color = MoalemYarColors.Ivory, fontSize = 11.sp) }
                        classStudents.forEach { stu ->
                            val active = studentId == stu.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .clickable { studentId = stu.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("${stu.firstName} ${stu.lastName}", color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                        }
                    }
                }

                Text("الگوی تکرار:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarRecurrenceType.entries.forEach { rt ->
                        val active = recType == rt
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { recType = rt }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(rt.label, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }

                if (recType != CalendarRecurrenceType.NONE) {
                    OutlinedTextField(
                        value = recIntervalStr,
                        onValueChange = { recIntervalStr = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = {
                            Text(
                                if (recType == CalendarRecurrenceType.CUSTOM_DAYS) "فاصله تکرار (هر چند روز)" else "فاصله تکرار (مثلاً ۱ یا ۲)"
                            )
                        },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recType == CalendarRecurrenceType.SELECTED_WEEKDAYS) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            (1..7).forEach { wd ->
                                val active = wd in recWeekdays
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                        .clickable {
                                            recWeekdays = if (active && recWeekdays.size > 1) recWeekdays - wd else recWeekdays + wd
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        PersianCalendarRecurrence.weekdayName(wd),
                                        color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CalendarRecurrenceEndType.entries.forEach { et ->
                            val active = recEndType == et
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .clickable { recEndType = et }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(et.label, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                        }
                    }
                    if (recEndType == CalendarRecurrenceEndType.UNTIL_DATE) {
                        PersianDatePickerField(recEndDate, { recEndDate = it; errorMsg = null }, "تاریخ پایان تکرار", modifier = Modifier.fillMaxWidth())
                    } else if (recEndType == CalendarRecurrenceEndType.COUNT) {
                        OutlinedTextField(
                            value = recCountStr,
                            onValueChange = { recCountStr = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("تعداد دفعات تکرار") },
                            singleLine = true,
                            colors = myClassFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text("یادآورهای زمان‌بندی‌شده (انتخاب چندگانه):", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    REMINDER_OFFSET_PRESETS.forEach { (mins, lbl) ->
                        val active = mins in selectedOffsets
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                .clickable {
                                    selectedOffsets = if (active) selectedOffsets - mins else selectedOffsets + mins
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                lbl,
                                color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text("پیوست‌ها (اختیاری):", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                existingAttachments.forEach { att ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(MoalemYarColors.Forest).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(att.fileName, color = MoalemYarColors.Ivory, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { onDeleteAttachment(att) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف پیوست", tint = Color(0xFFFFB4AB), modifier = Modifier.size(17.dp))
                        }
                    }
                }
                pendingUris.forEachIndexed { idx, uri ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(MoalemYarColors.Emerald.copy(alpha = 0.4f)).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(uri.lastPathSegment ?: "فایل انتخاب‌شده", color = MoalemYarColors.GoldLight, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { pendingUris = pendingUris.toMutableList().apply { removeAt(idx) } }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف فایل موقت", tint = Color(0xFFFFB4AB), modifier = Modifier.size(17.dp))
                        }
                    }
                }
                OutlinedButton(
                    onClick = { attachLauncher.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن فایل پیوست (تصویر یا PDF)", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(description, { description = it }, label = { Text("توضیحات") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("یادداشت تکمیلی") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())

                errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rangeErr = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = true)
                    val timeErr = PersianCalendarRecurrence.validateTimeRange(allDay, startTime, endTime)
                    val recEndErr = if (recType != CalendarRecurrenceType.NONE && recEndType == CalendarRecurrenceEndType.UNTIL_DATE) {
                        PersianCalendarRecurrence.validateDateRange(startDate, recEndDate, allowBlankEnd = false)
                    } else null
                    when {
                        title.isBlank() -> errorMsg = "عنوان رویداد الزامی است."
                        rangeErr != null -> errorMsg = rangeErr
                        timeErr != null -> errorMsg = timeErr
                        recEndErr != null -> errorMsg = recEndErr
                        else -> {
                            val selectedCatColor = categories.firstOrNull { it.title == category }?.colorHex.orEmpty()
                            val record = CalendarEventRecord(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                startDateShamsi = startDate,
                                endDateShamsi = endDate,
                                startTime = if (allDay) "" else startTime,
                                endTime = if (allDay) "" else endTime,
                                allDay = allDay,
                                description = description.trim(),
                                category = category,
                                location = location.trim(),
                                priority = priority,
                                colorHex = selectedCatColor,
                                classId = classId,
                                subject = subject.trim(),
                                studentId = studentId,
                                completed = existing?.completed ?: false,
                                notes = notes.trim(),
                                recurrenceType = recType.code,
                                recurrenceInterval = recIntervalStr.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                recurrenceDays = if (recType == CalendarRecurrenceType.SELECTED_WEEKDAYS) recWeekdays.sorted() else emptyList(),
                                recurrenceEndType = recEndType.code,
                                recurrenceEndDate = if (recEndType == CalendarRecurrenceEndType.UNTIL_DATE) recEndDate else "",
                                recurrenceCount = if (recEndType == CalendarRecurrenceEndType.COUNT) (recCountStr.toIntOrNull()?.coerceAtLeast(1) ?: 10) else 0,
                                academicYear = existing?.academicYear?.ifBlank { academicYearTitle } ?: academicYearTitle
                            )
                            val configs = selectedOffsets.sorted().map { off ->
                                val lbl = REMINDER_OFFSET_PRESETS.firstOrNull { it.first == off }?.second ?: "یادآور"
                                CalendarReminderConfigRecord(
                                    sourceType = "event",
                                    sourceId = record.id,
                                    offsetMinutes = off,
                                    label = lbl,
                                    repeatRule = "none",
                                    active = true
                                )
                            }
                            onSubmit(record, configs, pendingUris)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("cal_event_save_btn")
            ) { Text("ذخیره رویداد", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun RecurrenceScopeDialog(
    isDelete: Boolean,
    title: String,
    onSelectScope: (RecurrenceEditScope) -> Unit,
    onDismiss: () -> Unit
) {
    val actionWord = if (isDelete) "حذف" else "اعمال تغییرات"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("$actionWord رویداد تکرارشونده", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("«$title» یک رویداد تکرارشونده است. محدوده $actionWord را انتخاب کنید:", fontSize = 12.sp)
                listOf(
                    RecurrenceEditScope.THIS_ONLY to "فقط همین نوبت",
                    RecurrenceEditScope.THIS_AND_FUTURE to "این نوبت و نوبت‌های بعدی",
                    RecurrenceEditScope.ENTIRE_SERIES to "کل سری تکرار"
                ).forEach { (scope, lbl) ->
                    Button(
                        onClick = { onSelectScope(scope) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDelete && scope == RecurrenceEditScope.ENTIRE_SERIES) Color(0xFFC62828) else MoalemYarColors.Emerald,
                            contentColor = if (isDelete && scope == RecurrenceEditScope.ENTIRE_SERIES) Color.White else MoalemYarColors.GoldLight
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(lbl, fontWeight = FontWeight.Bold) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun ConflictWarningDialog(
    conflicts: List<CalendarConflict>,
    onReviewAndEdit: () -> Unit,
    onSaveAnyway: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onReviewAndEdit,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = Color(0xFFFFB4AB),
        textContentColor = MoalemYarColors.Ivory,
        icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(30.dp)) },
        title = { Text("هشدار تداخل زمانی", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("زمان انتخاب‌شده با برنامه‌های زیر هم‌پوشانی یا تداخل دارد:", fontSize = 12.sp)
                conflicts.forEach { c ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFC62828).copy(alpha = 0.22f))
                            .border(0.8.dp, Color(0xFFFFB4AB).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(c.otherTitle, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("${c.otherSourceLabel} • ${c.otherTimeRange.toPersianDigits()}", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveAnyway,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("cal_conflict_save_anyway")
            ) { Text("ذخیره با وجود تداخل", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onReviewAndEdit,
                modifier = Modifier.heightIn(min = 48.dp).testTag("cal_conflict_review")
            ) { Text("بازبینی ساعت", color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
internal fun ExtendedTaskFormDialog(
    existing: ExtendedTeacherTask?,
    initialDateShamsi: String,
    classes: List<LocalClass>,
    onDismiss: () -> Unit,
    onSave: (
        id: Long?,
        title: String,
        details: String,
        priority: String,
        dueDateShamsi: String,
        dueTime: String,
        category: String,
        classId: Long?,
        subject: String,
        notes: String
    ) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var details by remember(existing) { mutableStateOf(existing?.details.orEmpty()) }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "normal") }
    var dueDate by remember(existing, initialDateShamsi) { mutableStateOf(existing?.dueDateShamsi ?: initialDateShamsi) }
    var dueTime by remember(existing) { mutableStateOf(existing?.dueTime.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "کار شخصی") }
    var classId by remember(existing) { mutableStateOf(existing?.classId) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت کار روزانه معلم" else "ویرایش کار", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; errorMsg = null }, label = { Text("عنوان کار *") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth().testTag("cal_task_title_input"))
                OutlinedTextField(details, { details = it }, label = { Text("شرح کار") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                PersianDatePickerField(dueDate, { dueDate = it; errorMsg = null }, "تاریخ انجام (خالی = کار بدون زمان)", modifier = Modifier.fillMaxWidth())
                PersianTimePickerField(dueTime, { dueTime = it }, "ساعت انجام (اختیاری)", allowClear = true, modifier = Modifier.fillMaxWidth())
                Text("اولویت:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarPriority.entries.forEach { p ->
                        val active = priority == p.code
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) priorityBadgeColor(p) else MoalemYarColors.Forest)
                                .clickable { priority = p.code }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(p.persianLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                if (classes.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (classId == null) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { classId = null }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("کلاس: عمومی", color = MoalemYarColors.Ivory, fontSize = 11.sp) }
                        classes.forEach { cls ->
                            val active = classId == cls.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .clickable { classId = cls.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(cls.title, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                        }
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("یادداشت") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dueDate, allowBlank = true)
                    when {
                        title.isBlank() -> errorMsg = "عنوان کار الزامی است."
                        dateErr != null -> errorMsg = dateErr
                        else -> onSave(existing?.id, title.trim(), details.trim(), priority, normDate.orEmpty(), dueTime.trim(), category, classId, subject.trim(), notes.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("cal_task_save_btn")
            ) { Text("ذخیره کار", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun PostponeDateDialog(
    itemTitle: String,
    currentDateShamsi: String,
    onDismiss: () -> Unit,
    onConfirmDate: (String) -> Unit
) {
    val anchor = remember(currentDateShamsi) {
        currentDateShamsi.ifBlank { PersianCalendarRecurrence.todayShamsi() }
    }
    var targetDate by remember(anchor) { mutableStateOf(shiftNumericPersianDate(anchor, 1)) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("انتقال / تعویق تاریخ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("انتخاب تاریخ جدید برای «$itemTitle»:", fontSize = 12.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("فردا" to 1, "پس‌فردا" to 2, "۳ روز بعد" to 3, "هفته بعد" to 7).forEach { (lbl, delta) ->
                        val d = shiftNumericPersianDate(anchor, delta)
                        val picked = targetDate.toAsciiDigits() == d
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { targetDate = d; errMsg = null }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(lbl, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                PersianDatePickerField(targetDate, { targetDate = it; errMsg = null }, "تاریخ جدید شمسی", modifier = Modifier.fillMaxWidth())
                errMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (norm, err) = validateAndNormalizePersianDate(targetDate)
                    if (norm == null || err != null) errMsg = err ?: "تاریخ معتبر نیست."
                    else onConfirmDate(norm)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("انتقال", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
