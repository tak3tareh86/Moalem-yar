package ir.moalemyar.app.ui.dossier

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.StudentBehavioralRecord
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.data.local.StudentDossierPresets
import ir.moalemyar.app.data.local.StudentSupportPlanRecord
import ir.moalemyar.app.data.local.SupportPlanStatus
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.ModernSubSegmentedToggle
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.persianAttendanceStatusLabel
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun DossierAttendanceTab(
    dossier: StudentComprehensiveDossier,
    onOpenAttendanceModule: () -> Unit
) {
    val stats = dossier.attendanceAnalytics
    var filterMode by remember { mutableStateOf("all") }
    val records = remember(dossier.baseDossier.attendanceHistory, filterMode) {
        if (filterMode == "issues") {
            dossier.baseDossier.attendanceHistory.filter { it.status != "present" }
        } else {
            dossier.baseDossier.attendanceHistory
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DossierSectionCard(
            title = "خلاصه حضور و غیاب",
            subtitle = "مجموع روزهای ثبت‌شده: ${stats.totalRecordedDays.toPersianDigits()} روز",
            trailingContent = {
                OutlinedButton(
                    onClick = onOpenAttendanceModule,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("دفتر حضور", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            Text(
                text = "نرخ حضور مؤثر: ${stats.attendancePercent.toPersianDigits()}٪",
                color = MoalemYarColors.ForestDeep,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            LinearProgressIndicator(
                progress = { (stats.attendancePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(6.dp)),
                color = if (stats.attendancePercent >= 85) MoalemYarColors.Emerald else MoalemYarColors.GoldDeep,
                trackColor = MoalemYarColors.Cream
            )
            Text(
                text = "حاضر: ${stats.presentCount.toPersianDigits()}  •  غیبت غیرموجه: ${stats.absentCount.toPersianDigits()}  •  تأخیر: ${stats.lateCount.toPersianDigits()}  •  موجه: ${stats.excusedCount.toPersianDigits()}",
                color = MoalemYarColors.Ink,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (stats.consecutiveAbsences >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.09f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Text(
                        text = "توجه: ${stats.consecutiveAbsences.toPersianDigits()} روز غیبت متوالی در آخرین ثبت‌ها مشاهده شد.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (stats.monthlyBreakdown.isNotEmpty()) {
            DossierSectionCard(
                title = "مقایسه ماهانه حضور و غیاب",
                subtitle = "تفکیک وضعیت دانش‌آموز در هر ماه سال تحصیلی"
            ) {
                stats.monthlyBreakdown.forEachIndexed { idx, (month, map) ->
                    if (idx > 0) HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(month.toPersianDigits(), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Text(
                            text = "حاضر ${(map["present"] ?: 0).toPersianDigits()} | غایب ${(map["absent"] ?: 0).toPersianDigits()} | تأخیر ${(map["late"] ?: 0).toPersianDigits()} | موجه ${(map["excused"] ?: 0).toPersianDigits()}",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        }

        DossierSectionCard(
            title = "ریز سوابق روزانه (${records.size.toPersianDigits()})",
            subtitle = "نمایش کل روزها یا فقط غیبت‌ها و تأخیرها"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "همه روزها", "issues" to "غیبت و تأخیرها").forEach { (key, label) ->
                    val picked = filterMode == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                            .clickable { filterMode = key }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
            if (records.isEmpty()) {
                Text("موردی برای نمایش وجود ندارد.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
            } else {
                records.take(60).forEach { rec ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.dateShamsi.toPersianDigits(), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            if (rec.note.isNotBlank()) {
                                Text(rec.note, color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                            }
                        }
                        DossierBadgePill(
                            text = persianAttendanceStatusLabel(rec.status),
                            backgroundColor = when (rec.status) {
                                "present" -> MoalemYarColors.Emerald.copy(alpha = 0.14f)
                                "absent" -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                else -> MoalemYarColors.Gold.copy(alpha = 0.22f)
                            },
                            contentColor = when (rec.status) {
                                "present" -> MoalemYarColors.Emerald
                                "absent" -> MaterialTheme.colorScheme.error
                                else -> MoalemYarColors.ForestDeep
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DossierBehaviorTab(
    dossier: StudentComprehensiveDossier,
    todayShamsi: String,
    onSaveBehavior: (StudentBehavioralRecord) -> Unit,
    onDeleteBehavior: (Long) -> Unit
) {
    var filterType by remember { mutableStateOf("all") }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudentBehavioralRecord?>(null) }
    var expandedHistoryId by remember { mutableStateOf<Long?>(null) }

    val items = remember(dossier.behavioralRecords, filterType) {
        when (filterType) {
            "positive" -> dossier.behavioralRecords.filter { it.observationType != "concern" }
            "concern" -> dossier.behavioralRecords.filter { it.observationType == "concern" }
            else -> dossier.behavioralRecords
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { editing = null; showDialog = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_add_behavior_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(5.dp))
            Text("ثبت مشاهده رفتاری یا رشدی", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("all" to "همه (${dossier.behavioralRecords.size})", "positive" to "نکات مثبت", "concern" to "نیازمند پیگیری").forEach { (k, label) ->
                val picked = filterType == k
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable { filterType = k }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label.toPersianDigits(), color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (items.isEmpty()) {
            DossierEmptyState(
                title = "مشاهده رفتاری ثبت نشده است",
                description = "نقاط قوت اخلاقی، همکاری گروهی یا موارد نیازمند توجه رفتاری را به‌صورت عینی و حرفه‌ای ثبت کنید.",
                actionLabel = "ثبت اولین مشاهده",
                onAction = { editing = null; showDialog = true }
            )
        } else {
            items.forEach { rec ->
                val isConcern = rec.observationType == "concern"
                DossierSectionCard(
                    title = "${rec.category} • ${rec.dateShamsi.toPersianDigits()}",
                    subtitle = if (isConcern) "مورد نیازمند پیگیری و اقدام تربیتی" else "نکته مثبت و رشد رفتاری",
                    borderColor = if (isConcern) MoalemYarColors.GoldDeep else MoalemYarColors.Emerald.copy(alpha = 0.45f),
                    trailingContent = {
                        Row {
                            IconButton(onClick = { expandedHistoryId = if (expandedHistoryId == rec.id) null else rec.id }) {
                                Icon(Icons.Default.History, contentDescription = "تاریخچه تغییرات", tint = MoalemYarColors.MutedInk)
                            }
                            IconButton(onClick = { editing = rec; showDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش مشاهده", tint = MoalemYarColors.Emerald)
                            }
                            IconButton(onClick = { onDeleteBehavior(rec.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف مشاهده", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                ) {
                    DossierBadgePill(
                        text = if (isConcern) "نیازمند توجه" else "نکته مثبت",
                        backgroundColor = if (isConcern) MoalemYarColors.Gold.copy(alpha = 0.22f) else MoalemYarColors.Emerald.copy(alpha = 0.14f),
                        contentColor = MoalemYarColors.ForestDeep
                    )
                    Text(rec.description, color = MoalemYarColors.Ink, fontSize = 12.sp)
                    if (rec.context.isNotBlank()) Text("موقعیت: ${rec.context}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    if (rec.actionTaken.isNotBlank()) Text("اقدام معلم: ${rec.actionTaken}", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (rec.outcome.isNotBlank()) Text("نتیجه: ${rec.outcome}", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (rec.followUpDate.isNotBlank()) Text("تاریخ پیگیری: ${rec.followUpDate.toPersianDigits()}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                    if (rec.teacherNotes.isNotBlank()) Text("یادداشت معلم: ${rec.teacherNotes}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                    if (expandedHistoryId == rec.id && rec.historyLog.isNotBlank()) {
                        HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                        Text("تاریخچه ویرایش‌ها:\n${rec.historyLog.toPersianDigits()}", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    if (showDialog) {
        BehaviorRecordDialog(
            existing = editing,
            studentId = dossier.identity.studentId,
            todayShamsi = todayShamsi,
            onDismiss = { showDialog = false; editing = null },
            onSave = { rec ->
                onSaveBehavior(rec)
                showDialog = false
                editing = null
            }
        )
    }
}

@Composable
private fun BehaviorRecordDialog(
    existing: StudentBehavioralRecord?,
    studentId: Long,
    todayShamsi: String,
    onDismiss: () -> Unit,
    onSave: (StudentBehavioralRecord) -> Unit
) {
    var type by remember(existing) { mutableStateOf(existing?.observationType ?: "positive") }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.dateShamsi?.ifBlank { todayShamsi } ?: todayShamsi) }
    var category by remember(existing) { mutableStateOf(existing?.category?.ifBlank { StudentDossierPresets.behaviorCategories.first() } ?: StudentDossierPresets.behaviorCategories.first()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var context by remember(existing) { mutableStateOf(existing?.context.orEmpty()) }
    var actionTaken by remember(existing) { mutableStateOf(existing?.actionTaken.orEmpty()) }
    var outcome by remember(existing) { mutableStateOf(existing?.outcome.orEmpty()) }
    var followUpDate by remember(existing) { mutableStateOf(existing?.followUpDate.orEmpty()) }
    var teacherNotes by remember(existing) { mutableStateOf(existing?.teacherNotes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت مشاهده رفتاری" else "ویرایش مشاهده رفتاری", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSubSegmentedToggle(
                    options = listOf("نکته مثبت و رشد", "نیازمند توجه و پیگیری"),
                    selectedIndex = if (type == "concern") 1 else 0,
                    onSelect = { type = if (it == 1) "concern" else "positive" }
                )
                EditableDropdownField(
                    value = category,
                    onValueChange = { category = it },
                    label = "دسته‌بندی رفتاری",
                    options = StudentDossierPresets.behaviorCategories,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDatePickerField(value = dateShamsi, onValueChange = { dateShamsi = it }, label = "تاریخ مشاهده", modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; err = null },
                    label = { Text("شرح عینی مشاهده *") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = context,
                    onValueChange = { context = it },
                    label = { Text("موقعیت / بستر (کلاس، زنگ تفریح، کار گروهی)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actionTaken,
                    onValueChange = { actionTaken = it },
                    label = { Text("اقدام انجام‌شده توسط آموزگار") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outcome,
                    onValueChange = { outcome = it },
                    label = { Text("نتیجه / بازخورد") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDatePickerField(value = followUpDate, onValueChange = { followUpDate = it }, label = "تاریخ پیگیری (اختیاری)", modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = teacherNotes,
                    onValueChange = { teacherNotes = it },
                    label = { Text("یادداشت تکمیلی معلم") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (description.isBlank()) err = "شرح مشاهده الزامی است."
                    else onSave(
                        StudentBehavioralRecord(
                            id = existing?.id ?: 0L,
                            studentId = studentId,
                            observationType = type,
                            dateShamsi = dateShamsi,
                            category = category,
                            description = description,
                            context = context,
                            teacherNotes = teacherNotes,
                            actionTaken = actionTaken,
                            followUpDate = followUpDate,
                            outcome = outcome,
                            historyLog = existing?.historyLog.orEmpty(),
                            createdAt = existing?.createdAt ?: 0L,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun DossierSupportTab(
    dossier: StudentComprehensiveDossier,
    todayShamsi: String,
    onSavePlan: (StudentSupportPlanRecord) -> Unit,
    onDeletePlan: (Long) -> Unit
) {
    var statusFilter by remember { mutableStateOf<SupportPlanStatus?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudentSupportPlanRecord?>(null) }

    val subjectOptions = remember(dossier.baseDossier.reportCard.classSubjects) {
        (dossier.baseDossier.reportCard.classSubjects + StudentDossierPresets.elementarySubjects + listOf("دقت و تمرکز", "مهارت اجتماعی"))
            .map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val plans = remember(dossier.supportPlans, statusFilter) {
        if (statusFilter == null) dossier.supportPlans else dossier.supportPlans.filter { it.status == statusFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { editing = null; showDialog = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_add_support_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(5.dp))
            Text("ثبت برنامه حمایتی یا تمرین جبرانی", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val allPicked = statusFilter == null
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (allPicked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                    .clickable { statusFilter = null }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("همه (${dossier.supportPlans.size.toPersianDigits()})", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            SupportPlanStatus.entries.forEach { st ->
                val picked = statusFilter == st
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable { statusFilter = st }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(st.persianLabel, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (plans.isEmpty()) {
            DossierEmptyState(
                title = "برنامه حمایتی ثبت نشده است",
                description = "اهداف فردی، تمرین‌های تقویتی و مقایسه پیشرفت قبل و بعد دانش‌آموز را به‌صورت دستی ثبت و پیگیری کنید.",
                actionLabel = "ایجاد برنامه حمایتی",
                onAction = { editing = null; showDialog = true }
            )
        } else {
            plans.forEach { plan ->
                DossierSectionCard(
                    title = plan.subjectOrArea,
                    subtitle = buildList {
                        if (plan.startDate.isNotBlank()) add("شروع: ${plan.startDate.toPersianDigits()}")
                        if (plan.reviewDate.isNotBlank()) add("بازنگری: ${plan.reviewDate.toPersianDigits()}")
                    }.joinToString(" • ").ifBlank { "برنامه حمایتی فردی" },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { editing = plan; showDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش برنامه", tint = MoalemYarColors.Emerald)
                            }
                            IconButton(onClick = { onDeletePlan(plan.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف برنامه", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                ) {
                    DossierBadgePill(
                        text = plan.status.persianLabel,
                        backgroundColor = when (plan.status) {
                            SupportPlanStatus.COMPLETED -> MoalemYarColors.Emerald.copy(alpha = 0.16f)
                            SupportPlanStatus.NEEDS_REVIEW -> MoalemYarColors.Gold.copy(alpha = 0.25f)
                            SupportPlanStatus.DISCONTINUED -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            else -> MoalemYarColors.Cream
                        },
                        contentColor = MoalemYarColors.ForestDeep
                    )
                    if (plan.learningNeed.isNotBlank()) Text("نیاز مشخص‌شده: ${plan.learningNeed}", color = MoalemYarColors.Ink, fontSize = 11.5.sp)
                    if (plan.targetObjective.isNotBlank()) Text("هدف برنامه: ${plan.targetObjective}", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    if (plan.plannedActivities.isNotBlank()) Text("اقدامات و تمرین‌ها: ${plan.plannedActivities}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    if (plan.beforeMetric.isNotBlank() || plan.afterMetric.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Cream)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("وضعیت قبل: ${plan.beforeMetric.ifBlank { "—" }}", color = MoalemYarColors.MutedInk, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Text("پس از مداخله: ${plan.afterMetric.ifBlank { "—" }}", color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        }
                    }
                    if (plan.actualOutcome.isNotBlank()) Text("نتیجه ثبت‌شده: ${plan.actualOutcome}", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showDialog) {
        SupportPlanFormDialog(
            existing = editing,
            studentId = dossier.identity.studentId,
            todayShamsi = todayShamsi,
            subjectOptions = subjectOptions,
            onDismiss = { showDialog = false; editing = null },
            onSave = { rec ->
                onSavePlan(rec)
                showDialog = false
                editing = null
            }
        )
    }
}

@Composable
private fun SupportPlanFormDialog(
    existing: StudentSupportPlanRecord?,
    studentId: Long,
    todayShamsi: String,
    subjectOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (StudentSupportPlanRecord) -> Unit
) {
    var subjectOrArea by remember(existing) { mutableStateOf(existing?.subjectOrArea ?: subjectOptions.firstOrNull().orEmpty()) }
    var learningNeed by remember(existing) { mutableStateOf(existing?.learningNeed.orEmpty()) }
    var initialObs by remember(existing) { mutableStateOf(existing?.initialObservation.orEmpty()) }
    var targetObjective by remember(existing) { mutableStateOf(existing?.targetObjective.orEmpty()) }
    var plannedActivities by remember(existing) { mutableStateOf(existing?.plannedActivities.orEmpty()) }
    var startDate by remember(existing) { mutableStateOf(existing?.startDate?.ifBlank { todayShamsi } ?: todayShamsi) }
    var reviewDate by remember(existing) { mutableStateOf(existing?.reviewDate.orEmpty()) }
    var beforeMetric by remember(existing) { mutableStateOf(existing?.beforeMetric.orEmpty()) }
    var afterMetric by remember(existing) { mutableStateOf(existing?.afterMetric.orEmpty()) }
    var expectedOutcome by remember(existing) { mutableStateOf(existing?.expectedOutcome.orEmpty()) }
    var actualOutcome by remember(existing) { mutableStateOf(existing?.actualOutcome.orEmpty()) }
    var teacherNotes by remember(existing) { mutableStateOf(existing?.teacherNotes.orEmpty()) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: SupportPlanStatus.IN_PROGRESS) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت برنامه حمایتی" else "ویرایش برنامه حمایتی", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditableDropdownField(
                    value = subjectOrArea,
                    onValueChange = { subjectOrArea = it; err = null },
                    label = "درس یا حوزه حمایتی *",
                    options = subjectOptions,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("وضعیت برنامه:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SupportPlanStatus.entries.forEach { st ->
                        val picked = status == st
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                .clickable { status = st }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                st.persianLabel,
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                OutlinedTextField(value = learningNeed, onValueChange = { learningNeed = it }, label = { Text("نیاز یادگیری شناسایی‌شده") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = initialObs, onValueChange = { initialObs = it }, label = { Text("مشاهده اولیه معلم") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetObjective, onValueChange = { targetObjective = it }, label = { Text("هدف مشخص و قابل ارزیابی") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = plannedActivities, onValueChange = { plannedActivities = it }, label = { Text("فعالیت‌ها و تمرین‌های برنامه‌ریزی‌شده") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersianDatePickerField(value = startDate, onValueChange = { startDate = it }, label = "تاریخ شروع", modifier = Modifier.weight(1f))
                    PersianDatePickerField(value = reviewDate, onValueChange = { reviewDate = it }, label = "تاریخ بازنگری", modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = beforeMetric, onValueChange = { beforeMetric = it }, label = { Text("شاخص قبل از برنامه") }, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = afterMetric, onValueChange = { afterMetric = it }, label = { Text("شاخص بعد از برنامه") }, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = expectedOutcome, onValueChange = { expectedOutcome = it }, label = { Text("نتیجه مورد انتظار") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = actualOutcome, onValueChange = { actualOutcome = it }, label = { Text("نتیجه واقعی مشاهده‌شده") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = teacherNotes, onValueChange = { teacherNotes = it }, label = { Text("یادداشت معلم") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subjectOrArea.isBlank()) err = "نام درس یا حوزه هدف الزامی است."
                    else onSave(
                        StudentSupportPlanRecord(
                            id = existing?.id ?: 0L,
                            studentId = studentId,
                            subjectOrArea = subjectOrArea,
                            learningNeed = learningNeed,
                            initialObservation = initialObs,
                            targetObjective = targetObjective,
                            plannedActivities = plannedActivities,
                            startDate = startDate,
                            reviewDate = reviewDate,
                            expectedOutcome = expectedOutcome,
                            actualOutcome = actualOutcome,
                            teacherNotes = teacherNotes,
                            status = status,
                            beforeMetric = beforeMetric,
                            afterMetric = afterMetric,
                            createdAt = existing?.createdAt ?: 0L,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
