package com.moalemyar.app

import com.moalemyar.MoalemIcon
import com.moalemyar.TeacherIcon
import com.moalemyar.app.ui.theme.subtleNeonCardBorder
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class ClassProgressLearner(val id: String, val name: String, val photo: String?)

private val SkillLabels = listOf("نیازمند حمایت", "در حال پیشرفت", "مسلط")

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ClassProgressScreen(
    schoolYear: String,
    grade: Int,
    classCode: String,
    learners: List<ClassProgressLearner>
) {
    val context = LocalContext.current
    val db = remember { TeacherLocalDatabase.get(context) }
    val dao = remember { db.teacherDao() }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var groups by remember { mutableStateOf(emptyList<LearningGroupRecord>()) }
    var groupMembers by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var groupActivities by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var profiles by remember { mutableStateOf<Map<String, LearningProfileRecord>>(emptyMap()) }
    var attendanceRows by remember { mutableStateOf(emptyList<AttendanceRecord>()) }
    var sessions by remember { mutableStateOf(emptyList<TeachingSessionRecord>()) }
    var groupCount by remember { mutableIntStateOf(3) }
    var strategy by remember { mutableStateOf("balanced") }
    var selectedStudentId by remember { mutableStateOf(learners.firstOrNull()?.id.orEmpty()) }
    var parentDraft by remember { mutableStateOf("") }
    var strengthsDraft by remember { mutableStateOf("") }
    var needsDraft by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var reportStatus by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val toDate = remember { dateFormat.format(Date()) }
    val calendar = remember { Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -29)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    } }
    val fromDate = remember { dateFormat.format(calendar.time) }
    val fromMillis = remember { calendar.timeInMillis }
    val toMillis = remember { System.currentTimeMillis() }

    LaunchedEffect(learners.size) {
        groupCount = if (learners.isEmpty()) 1 else groupCount.coerceIn(1, learners.size)
    }

    LaunchedEffect(schoolYear, grade, classCode, learners) {
        isLoading = true
        parentDraft = ""
        reportStatus = ""
        groups = dao.learningGroups(schoolYear, grade, classCode)
        groupActivities = groups.associate { it.id to it.activityTitle }
        groupMembers = groups.associate { group -> group.id to dao.membersOfLearningGroup(group.id).map { it.studentId } }
        profiles = dao.learningProfiles(schoolYear, grade, classCode).associateBy { it.studentId }
        attendanceRows = dao.attendanceRange(schoolYear, grade, classCode, fromDate, toDate)
        sessions = dao.teachingSessionsRange(schoolYear, grade, classCode, fromMillis, toMillis)
        if (selectedStudentId !in learners.map { it.id }) selectedStudentId = learners.firstOrNull()?.id.orEmpty()
        isLoading = false
    }

    val selectedLearner = learners.firstOrNull { it.id == selectedStudentId }
    val selectedProfile = profiles[selectedStudentId]
    LaunchedEffect(selectedStudentId, selectedProfile) {
        strengthsDraft = selectedProfile?.strengths.orEmpty()
        needsDraft = selectedProfile?.learningNeeds.orEmpty()
    }
    val finalizedAttendance = attendanceRows.filter { it.finalized }
    val pendingAttendanceCount = attendanceRows.count { !it.finalized }
    val present = finalizedAttendance.count { it.studentId == selectedStudentId && it.status == "PRESENT" }
    val absent = finalizedAttendance.count { it.studentId == selectedStudentId && it.status == "ABSENT" }
    val late = finalizedAttendance.count { it.studentId == selectedStudentId && it.status == "LATE" }
    val classPresent = finalizedAttendance.count { it.status == "PRESENT" }
    val classAbsent = finalizedAttendance.count { it.status == "ABSENT" }
    val classLate = finalizedAttendance.count { it.status == "LATE" }
    val classOtherAttendance = finalizedAttendance.count { it.status !in setOf("PRESENT", "ABSENT", "LATE") }
    val reportText = remember(schoolYear, grade, classCode, learners, attendanceRows, sessions, groups, profiles, fromDate, toDate) {
        buildString {
            appendLine("گزارش آموزشی معلم‌یار")
            appendLine("سال تحصیلی: $schoolYear")
            appendLine("پایه: $grade    کلاس: $classCode")
            appendLine("بازه گزارش: $fromDate تا $toDate")
            appendLine("تعداد دانش‌آموزان فعال: ${learners.size}")
            appendLine("ثبت‌های حضور: $classPresent")
            appendLine("ثبت‌های غیبت: $classAbsent")
            appendLine("ثبت‌های تأخیر قطعی: $classLate")
            appendLine("سایر وضعیت‌های قطعی: $classOtherAttendance")
            appendLine("ثبت‌های حضور و غیاب در انتظار تأیید: $pendingAttendanceCount")
            appendLine("تعداد جلسات تدریس ثبت‌شده: ${sessions.size}")
            appendLine("تعداد گروه‌های یادگیری: ${groups.size}")
            appendLine("")
            appendLine("جلسات تدریس:")
            sessions.take(12).forEach { session ->
                appendLine("• ${session.subject} - ${session.topic} | ${session.stage} | ${session.outcome}")
            }
            appendLine("")
            appendLine("گروه‌های یادگیری:")
            groups.forEach { group ->
                val method = if (group.strategy == "balanced") "متعادل بر اساس سطح" else "تصادفی"
                appendLine("• ${group.name} - $method")
                if (group.activityTitle.isNotBlank()) appendLine("  فعالیت: ${group.activityTitle}")
            }
            appendLine("")
            appendLine("فهرست دانش‌آموزان و سطح ثبت‌شده:")
            learners.forEach { learner ->
                val profile = profiles[learner.id]
                appendLine("• ${learner.name} - ${SkillLabels[((profile?.skillLevel ?: 2).coerceIn(1, 3)) - 1]}")
                if (!profile?.strengths.isNullOrBlank()) appendLine("  نقاط قوت: ${profile?.strengths}")
                if (!profile?.learningNeeds.isNullOrBlank()) appendLine("  نیاز آموزشی: ${profile?.learningNeeds}")
            }
            appendLine("")
            appendLine("این گزارش بر اساس داده‌های ثبت‌شده روی همین دستگاه تهیه شده است.")
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            val result = runCatching {
                val output = context.contentResolver.openOutputStream(uri) ?: error("امکان ایجاد فایل وجود ندارد")
                output.use { writeClassReportPdf(reportText, it) }
            }
            reportStatus = if (result.isSuccess) "گزارش PDF ذخیره شد." else "ذخیره گزارش انجام نشد؛ فضای ذخیره‌سازی را بررسی کن."
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("گروه‌بندی، گزارش و ارتباط با اولیا", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Text("ابزارهای تکمیلی کلاس $classCode · پایه $grade", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("گروه‌بندی", "گزارش‌ساز", "ارتباط با اولیا").forEachIndexed { index, label ->
                FilterChip(
                    selected = tab == index,
                    onClick = { tab = index },
                    label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (isLoading) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
        } else when (tab) {
            0 -> {
                ProgressCard("گروه‌بندی هوشمند", "گروه‌ها برای همین سال، پایه و کلاس ذخیره می‌شوند.") {
                    Text("تعداد گروه‌ها", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconButton(onClick = { groupCount = (groupCount - 1).coerceAtLeast(1) }, enabled = groupCount > 1) { TeacherIcon(MoalemIcon.DECREASE_COUNT, null) }
                        Text(groupCount.toString(), color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { groupCount = (groupCount + 1).coerceAtMost(learners.size.coerceAtLeast(1)) }, enabled = groupCount < learners.size) { TeacherIcon(MoalemIcon.INCREASE_COUNT, null) }
                    }
                    Text("روش گروه‌بندی", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = strategy == "balanced", onClick = { strategy = "balanced" }, label = { Text("متعادل بر اساس سطح", fontSize = 10.sp) })
                        FilterChip(selected = strategy == "random", onClick = { strategy = "random" }, label = { Text("تصادفی", fontSize = 10.sp) })
                    }
                    Button(
                        onClick = {
                            if (learners.isNotEmpty()) scope.launch {
                                val count = groupCount.coerceIn(1, learners.size)
                                val ordered = if (strategy == "random") learners.shuffled() else learners.sortedByDescending { (profiles[it.id]?.skillLevel ?: 2).coerceIn(1, 3) }
                                val buckets = List(count) { mutableListOf<ClassProgressLearner>() }
                                ordered.forEachIndexed { learnerIndex, learner ->
                                    buckets[learnerIndex % count].add(learner)
                                }
                                db.withTransaction {
                                    dao.clearLearningGroupMembers(schoolYear, grade, classCode)
                                    dao.clearLearningGroups(schoolYear, grade, classCode)
                                    buckets.forEachIndexed { groupIndex, bucket ->
                                        val leader = if (strategy == "balanced") bucket.maxByOrNull { profiles[it.id]?.skillLevel ?: 2 }?.id else bucket.firstOrNull()?.id
                                        val groupId = UUID.randomUUID().toString()
                                        dao.putLearningGroup(LearningGroupRecord(
                                            id = groupId, schoolYear = schoolYear, grade = grade, classCode = classCode,
                                            name = "گروه ${groupIndex + 1}", strategy = strategy, leaderStudentId = leader
                                        ))
                                        dao.putLearningGroupMembers(bucket.map { LearningGroupMemberRecord(UUID.randomUUID().toString(), groupId, it.id) })
                                    }
                                }
                                groups = dao.learningGroups(schoolYear, grade, classCode)
                                groupActivities = groups.associate { it.id to it.activityTitle }
                                groupMembers = groups.associate { group -> group.id to dao.membersOfLearningGroup(group.id).map { it.studentId } }
                            }
                        },
                        enabled = learners.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        TeacherIcon(MoalemIcon.GENERATE_GROUPS, null); Spacer(Modifier.width(7.dp)); Text("ساخت و ذخیره گروه‌ها")
                    }
                    if (learners.isNotEmpty()) {
                        Divider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Text("سطح یادگیری دانش‌آموزان", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("برای تنظیم گروه‌بندی متعادل، روی سطح هر دانش‌آموز بزن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        learners.forEach { learner ->
                            val level = profiles[learner.id]?.skillLevel ?: 2
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surface).clickable {
                                    val next = if (level >= 3) 1 else level + 1
                                    val updated = LearningProfileRecord(
                                        studentId = learner.id, schoolYear = schoolYear, grade = grade, classCode = classCode,
                                        skillLevel = next, strengths = profiles[learner.id]?.strengths.orEmpty(),
                                        learningNeeds = profiles[learner.id]?.learningNeeds.orEmpty()
                                    )
                                    scope.launch {
                                        dao.putLearningProfile(updated)
                                        profiles = profiles + (learner.id to updated)
                                    }
                                }.padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(learner.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Surface(color = when (level) { 1 -> MaterialTheme.colorScheme.errorContainer; 3 -> MaterialTheme.colorScheme.primaryContainer; else -> MaterialTheme.colorScheme.tertiaryContainer }, shape = RoundedCornerShape(9.dp)) {
                                    Text(SkillLabels[level - 1], color = when (level) { 1 -> MaterialTheme.colorScheme.onErrorContainer; 3 -> MaterialTheme.colorScheme.onPrimaryContainer; else -> MaterialTheme.colorScheme.onTertiaryContainer }, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                }
                if (groups.isNotEmpty()) {
                    ProgressCard("گروه‌های ذخیره‌شده", "سرگروه با نشان ستاره مشخص شده است.") {
                        groups.forEach { group ->
                            val ids = groupMembers[group.id].orEmpty()
                            val names = learners.filter { it.id in ids }
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(group.name, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text("${names.size} نفر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                                names.forEach { learner ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (learner.id == group.leaderStudentId) TeacherIcon(MoalemIcon.GROUP_LEADER, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                        Text(learner.name, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                        TextButton(
                                            onClick = {
                                                scope.launch {
                                                    dao.updateLearningGroupLeader(group.id, learner.id)
                                                    groups = dao.learningGroups(schoolYear, grade, classCode)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 5.dp, vertical = 1.dp)
                                        ) { Text(if (learner.id == group.leaderStudentId) "سرگروه" else "انتخاب سرگروه", fontSize = 8.sp) }
                                    }
                                }
                                OutlinedTextField(
                                    value = groupActivities[group.id] ?: group.activityTitle,
                                    onValueChange = { groupActivities = groupActivities + (group.id to it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("فعالیت اختصاصی گروه") },
                                    singleLine = true
                                )
                                OutlinedButton(
                                    onClick = {
                                        val activity = groupActivities[group.id].orEmpty().trim()
                                        scope.launch {
                                            dao.updateLearningGroupActivity(group.id, activity)
                                            groups = dao.learningGroups(schoolYear, grade, classCode)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { TeacherIcon(MoalemIcon.GROUP_ACTIVITY, null); Spacer(Modifier.width(5.dp)); Text("ذخیره فعالیت گروه") }
                            }
                        }
                    }
                }
            }
            1 -> {
                ProgressCard("گزارش عملکرد کلاس", "خلاصه ۳۰ روز اخیر بر اساس داده‌های ثبت‌شده") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        MetricCard("حاضر", classPresent.toString(), Modifier.weight(1f))
                        MetricCard("غایب", classAbsent.toString(), Modifier.weight(1f))
                        MetricCard("تأخیر", classLate.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        MetricCard("دانش‌آموز", learners.size.toString(), Modifier.weight(1f))
                        MetricCard("جلسه تدریس", sessions.size.toString(), Modifier.weight(1f))
                        MetricCard("گروه", groups.size.toString(), Modifier.weight(1f))
                    }
                    Text("گزارش شامل آمار حضور و غیاب، تعداد جلسات، گروه‌ها و فهرست دانش‌آموزان است.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Button(onClick = { reportStatus = ""; pdfLauncher.launch("گزارش کلاس $classCode.pdf") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                        TeacherIcon(MoalemIcon.EXPORT_PDF, null); Spacer(Modifier.width(7.dp)); Text("ساخت و ذخیره گزارش PDF")
                    }
                    if (reportStatus.isNotBlank()) Text(reportStatus, color = MaterialTheme.colorScheme.primary, fontSize = 10.sp)
                    OutlinedButton(onClick = { val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager; clipboard.setPrimaryClip(ClipData.newPlainText("گزارش کلاس", reportText)) }, modifier = Modifier.fillMaxWidth()) {
                        TeacherIcon(MoalemIcon.ACTION_COPY, null); Spacer(Modifier.width(7.dp)); Text("کپی متن گزارش")
                    }
                }
            }
            else -> {
                ProgressCard("پیش‌نویس پیام برای اولیا", "پیام فقط ساخته می‌شود؛ ارسال خودکار یا دسترسی به شماره والدین وجود ندارد.") {
                    if (learners.isEmpty()) {
                        Text("ابتدا دانش‌آموزان کلاس را ثبت کن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    } else {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                            OutlinedTextField(
                                value = selectedLearner?.name.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("انتخاب دانش‌آموز") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                learners.forEach { learner ->
                                    DropdownMenuItem(text = { Text(learner.name) }, onClick = { selectedStudentId = learner.id; parentDraft = ""; expanded = false })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = strengthsDraft,
                            onValueChange = { strengthsDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("نقاط قوت و توانمندی‌ها") },
                            minLines = 2
                        )
                        OutlinedTextField(
                            value = needsDraft,
                            onValueChange = { needsDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("زمینه‌های نیازمند تمرین") },
                            minLines = 2
                        )
                        OutlinedButton(
                            onClick = {
                                val learner = selectedLearner
                                if (learner != null) {
                                    val updated = LearningProfileRecord(
                                        studentId = learner.id, schoolYear = schoolYear, grade = grade, classCode = classCode,
                                        skillLevel = selectedProfile?.skillLevel ?: 2,
                                        strengths = strengthsDraft.trim(), learningNeeds = needsDraft.trim()
                                    )
                                    scope.launch {
                                        dao.putLearningProfile(updated)
                                        profiles = profiles + (learner.id to updated)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TeacherIcon(MoalemIcon.ACTION_SAVE, null); Spacer(Modifier.width(6.dp)); Text("ذخیره یادداشت آموزشی")
                        }
                        Button(onClick = {
                            val learner = selectedLearner
                            if (learner != null) {
                                val profile = profiles[learner.id]
                                parentDraft = buildString {
                                    append("سلام و وقت بخیر\n")
                                    append("درباره روند آموزشی ${learner.name} در کلاس پایه $grade، خواستم گزارشی کوتاه خدمتتان ارائه کنم.\n")
                                    append("بر اساس ثبت‌های قطعی در بازه ۳۰ روز اخیر: ${present} ثبت حضور، ${absent} ثبت غیبت و ${late} ثبت تأخیر داشته است.\n")
                                    if (!profile?.strengths.isNullOrBlank()) append("نقاط قوت ثبت‌شده: ${profile?.strengths}\n")
                                    if (!profile?.learningNeeds.isNullOrBlank()) append("زمینه‌های نیازمند تمرین: ${profile?.learningNeeds}\n")
                                    append("خوشحال می‌شوم با همراهی شما روند پیشرفت ایشان را تقویت کنیم.\nبا احترام، معلم کلاس")
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                            TeacherIcon(MoalemIcon.PARENT_MESSAGE_DRAFT, null); Spacer(Modifier.width(7.dp)); Text("ساخت پیش‌نویس پیام")
                        }
                        OutlinedTextField(value = parentDraft, onValueChange = { parentDraft = it }, modifier = Modifier.fillMaxWidth(), minLines = 5, label = { Text("متن قابل ویرایش پیام") })
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            OutlinedButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("پیام اولیا", parentDraft))
                            }, enabled = parentDraft.isNotBlank(), modifier = Modifier.weight(1f)) {
                                TeacherIcon(MoalemIcon.ACTION_COPY, null); Text("کپی", fontSize = 10.sp)
                            }
                            Button(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, parentDraft) }
                                context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری پیام"))
                            }, enabled = parentDraft.isNotBlank(), modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                                TeacherIcon(MoalemIcon.ACTION_SHARE, null); Text("اشتراک‌گذاری", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(20.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        content()
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.background).padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, textAlign = TextAlign.Center)
    }
}

private fun writeClassReportPdf(report: String, output: java.io.OutputStream) {
    val document = PdfDocument()
    try {
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(8, 92, 79)
            textSize = 21f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.DKGRAY
            textSize = 12f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        }
        val body = report.substringAfter("گزارش آموزشی معلم‌یار\\n", report)
        val layout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, 500)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(4f, 1.12f)
            .build()
        val contentHeight = 660
        val pageRanges = mutableListOf<Pair<Int, Int>>()
        var startLine = 0
        while (startLine < layout.lineCount) {
            var endLine = startLine + 1
            while (
                endLine < layout.lineCount &&
                layout.getLineBottom(endLine) - layout.getLineTop(startLine) <= contentHeight
            ) {
                endLine++
            }
            pageRanges += startLine to endLine
            startLine = endLine
        }
        pageRanges.forEachIndexed { index, range ->
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, index + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.drawText(
                if (index == 0) "گزارش آموزشی معلم‌یار" else "گزارش آموزشی معلم‌یار - ادامه",
                297f, 62f, titlePaint
            )
            val top = layout.getLineTop(range.first)
            canvas.save()
            canvas.translate(48f, 105f - top)
            canvas.clipRect(0f, 0f, 500f, contentHeight.toFloat())
            layout.draw(canvas)
            canvas.restore()
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.GRAY
                textSize = 9f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "صفحه ${index + 1} از ${pageRanges.size} · تهیه‌شده محلی در معلم‌یار",
                297f, 810f, footerPaint
            )
            document.finishPage(page)
        }
        document.writeTo(output)
    } finally {
        document.close()
    }
}
