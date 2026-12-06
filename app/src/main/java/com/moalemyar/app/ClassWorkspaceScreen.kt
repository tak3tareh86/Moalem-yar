package com.moalemyar.app

import com.moalemyar.MoalemIcon
import com.moalemyar.TeacherIcon
import com.moalemyar.app.ui.theme.subtleNeonCardBorder
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


private enum class AttendanceMark(val title: String) {
    PRESENT("حاضر"), ABSENT("غایب"), LATE("تأخیر"), EXCUSED("مرخصی"), EARLY_EXIT("خروج زودهنگام"), UNKNOWN("ثبت‌نشده");

    @Composable fun containerColor(): Color = when (this) {
        PRESENT -> MaterialTheme.colorScheme.primaryContainer
        ABSENT -> MaterialTheme.colorScheme.errorContainer
        LATE -> MaterialTheme.colorScheme.tertiaryContainer
        EXCUSED, EARLY_EXIT -> MaterialTheme.colorScheme.secondaryContainer
        UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
    }

    @Composable fun contentColor(): Color = when (this) {
        PRESENT -> MaterialTheme.colorScheme.primary
        ABSENT -> MaterialTheme.colorScheme.error
        LATE -> MaterialTheme.colorScheme.tertiary
        EXCUSED, EARLY_EXIT -> MaterialTheme.colorScheme.secondary
        UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

private data class ClassLearner(val id: String, val name: String, val photo: String?)

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun ClassWorkspaceScreen(initialSection: Int = 0) {
    val context = LocalContext.current
    val db = remember { TeacherLocalDatabase.get(context) }
    val dao = remember { db.teacherDao() }
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("moalem_yar_students", Context.MODE_PRIVATE) }
    val attendancePrefs = remember { context.getSharedPreferences("moalem_yar_attendance", Context.MODE_PRIVATE) }
    var section by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 4)) }
    var grade by remember { mutableIntStateOf(1) }
    var classLetter by remember { mutableStateOf("الف") }
    var learners by remember { mutableStateOf(readLearners(prefs)) }
    var schoolYear by remember { mutableStateOf(prefs.getString("active_school_year", "legacy-unknown") ?: "legacy-unknown") }
    var showYearEditor by remember { mutableStateOf(false) }
    var gradeMenuExpanded by remember { mutableStateOf(false) }
    var classMenuExpanded by remember { mutableStateOf(false) }
    var yearDraft by remember { mutableStateOf(schoolYear) }
    var roomReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        importLegacyTeacherData(context, db)
        learners = dao.activeStudents().map { ClassLearner(it.id, it.fullName, it.photoPath) }
        roomReady = true
    }
    val dateKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val classIdentity = "${grade}_${classLetter}"
    val classKey = "${classIdentity}_${dateKey}"
    val enrollmentPrefs = remember { context.getSharedPreferences("moalem_yar_enrollments", Context.MODE_PRIVATE) }
    var enrolledIds by remember(classIdentity) { mutableStateOf(readEnrollment(enrollmentPrefs, classIdentity)) }
    val classLearners = remember(learners, enrolledIds) { learners.filter { it.id in enrolledIds } }
    var marks by remember(schoolYear, classKey, classLearners) { mutableStateOf(readMarks(attendancePrefs, classKey, classLearners)) }
    var previousMarks by remember(classKey) { mutableStateOf<Map<String, AttendanceMark>?>(null) }
    var showFinalize by remember { mutableStateOf(false) }
    var finalized by remember(schoolYear, classKey) { mutableStateOf(attendancePrefs.getBoolean("finalized_$classKey", false)) }
    LaunchedEffect(classIdentity, schoolYear, roomReady) {
        if (roomReady) {
            enrolledIds = dao.currentClass(schoolYear, grade, classLetter).map { it.studentId }.toSet()
            val stored = dao.attendanceForClass(schoolYear, grade, classLetter, dateKey)
            if (stored.isNotEmpty()) {
                marks = stored.associate { row ->
                    row.studentId to (runCatching { AttendanceMark.valueOf(row.status) }.getOrDefault(AttendanceMark.UNKNOWN))
                }
                finalized = stored.all { it.finalized }
            } else {
                marks = readMarks(attendancePrefs, classKey, classLearners)
            }
        }
    }
    var showClassEditor by remember { mutableStateOf(false) }
    var classNameDraft by remember { mutableStateOf(classLetter) }
    var classLetters by remember { mutableStateOf(runCatching { val saved = JSONArray(prefs.getString("class_letters", """["الف","ب","ج"]""")); List(saved.length()) { i -> saved.getString(i) } }.getOrDefault(listOf("الف", "ب", "ج"))) }

    fun persist(updated: Map<String, AttendanceMark>) {
        marks = updated
        val json = JSONObject()
        updated.forEach { (id, mark) -> json.put(id, mark.name) }
        attendancePrefs.edit().putString(classKey, json.toString()).apply()
        scope.launch {
            dao.putAttendance(updated.map { (studentId, mark) ->
                AttendanceRecord(
                    id = "${schoolYear}_${grade}_${classLetter}_${dateKey}_${studentId}",
                    studentId = studentId,
                    schoolYear = schoolYear,
                    grade = grade,
                    classCode = classLetter,
                    dateKey = dateKey,
                    status = mark.name,
                    finalized = finalized
                )
            })
        }
    }

    fun changeMark(id: String, mark: AttendanceMark) {
        previousMarks = marks
        persist(marks.toMutableMap().apply { put(id, mark) })
    }

    val presentCount = marks.values.count { it == AttendanceMark.PRESENT }
    val absentCount = marks.values.count { it == AttendanceMark.ABSENT }
    val lateCount = marks.values.count { it == AttendanceMark.LATE }
    val unknownCount = classLearners.count { (marks[it.id] ?: AttendanceMark.UNKNOWN) == AttendanceMark.UNKNOWN }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 15.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("فضای مدیریت کلاس", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("سال تحصیلی: $schoolYear", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            IconButton(onClick = { yearDraft = schoolYear; showYearEditor = true }) { TeacherIcon(MoalemIcon.ACADEMIC_YEAR, "تغییر سال تحصیلی", tint = MaterialTheme.colorScheme.primary) }
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))), contentAlignment = Alignment.Center) {
                TeacherIcon(MoalemIcon.SCHOOL_BUILDING, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
            }
        }

        val sectionItems = listOf(
            Triple("نمای کلی", MoalemIcon.CLASS_OVERVIEW, 0),
            Triple("دانش‌آموزان", MoalemIcon.CLASS_ROSTER, 1),
            Triple("حضور و غیاب", MoalemIcon.ATTENDANCE_SHEET, 2),
            Triple("تدریس", MoalemIcon.TEACHING_BOARD, 3),
            Triple("گروه‌ها و گزارش", MoalemIcon.CLASS_REPORTS, 4)
        )
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sectionItems.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowItems.forEach { (label, icon, index) ->
                        val selected = section == index
                        val tileColor by animateColorAsState(
                            targetValue = if (selected) Color(0xFF244F78) else MaterialTheme.colorScheme.surface,
                            animationSpec = tween(220), label = "section-tile-color-$index"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 1f,
                            animationSpec = tween(220), label = "section-icon-scale-$index"
                        )
                        Column(
                            Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(15.dp))
                                .background(tileColor)
                                .clickable { section = index }
                                .padding(horizontal = 3.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TeacherIcon(
                                icon, null,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp).graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                label,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (rowItems.size < 3) repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("پایه تحصیلی", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(43.dp).clickable { gradeMenuExpanded = true },
                        shape = RoundedCornerShape(13.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(Modifier.padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("پایه ${grade.toString().map { ('۰'.code + it.digitToInt()).toChar() }.joinToString("")}", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            TeacherIcon(MoalemIcon.ACTION_EXPAND, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    DropdownMenu(expanded = gradeMenuExpanded, onDismissRequest = { gradeMenuExpanded = false }) {
                        FlowRow(
                            Modifier.width(222.dp).padding(7.dp),
                            maxItemsInEachRow = 3,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            (1..6).forEach { value ->
                                val selected = grade == value
                                Box(
                                    Modifier.width(66.dp).height(39.dp).clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { grade = value; gradeMenuExpanded = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(value.toString().map { ('۰'.code + it.digitToInt()).toChar() }.joinToString(""), color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("کلاس", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(43.dp).clickable { classMenuExpanded = true },
                            shape = RoundedCornerShape(13.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(Modifier.padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(classLetter, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                TeacherIcon(MoalemIcon.ACTION_EXPAND, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DropdownMenu(expanded = classMenuExpanded, onDismissRequest = { classMenuExpanded = false }) {
                            FlowRow(
                                Modifier.width(222.dp).padding(7.dp),
                                maxItemsInEachRow = 3,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                classLetters.forEach { letter ->
                                    Box(
                                        Modifier.width(66.dp).height(39.dp).clip(RoundedCornerShape(10.dp))
                                            .background(if (classLetter == letter) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { classLetter = letter; classMenuExpanded = false },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(letter, color = if (classLetter == letter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    IconButton(onClick = { classNameDraft = ""; showClassEditor = true }, modifier = Modifier.size(39.dp)) {
                        TeacherIcon(MoalemIcon.ADD_CLASS, "افزودن کلاس", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        AnimatedContent(
            targetState = section,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (slideInHorizontally(animationSpec = tween(230)) { direction * it / 12 } + fadeIn(animationSpec = tween(180))) togetherWith
                    (slideOutHorizontally(animationSpec = tween(200)) { -direction * it / 16 } + fadeOut(animationSpec = tween(150)))
            },
            label = "class-section",
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                0 -> OverviewPanel(grade, classLetter, classLearners.size, presentCount, absentCount, lateCount, unknownCount, onAttendance = { section = 2 }, onStudents = { section = 1 }, onTeaching = { section = 3 })
                1 -> ClassRosterPanel(
                    grade = grade, classLetter = classLetter, learners = learners, enrolledIds = enrolledIds,
                    onEnrollmentChange = { id, checked ->
                        enrolledIds = if (checked) enrolledIds + id else enrolledIds - id
                        enrollmentPrefs.edit().putString(classIdentity, JSONArray(enrolledIds.toList()).toString()).apply()
                        marks = readMarks(attendancePrefs, classKey, learners.filter { it.id in enrolledIds })
                        scope.launch {
                            val now = System.currentTimeMillis()
                            if (checked) {
                                dao.putEnrollment(EnrollmentRecord(java.util.UUID.randomUUID().toString(), id, schoolYear, grade, classLetter, now))
                            } else {
                                dao.currentClass(schoolYear, grade, classLetter)
                                    .filter { it.studentId == id }
                                    .forEach { dao.closeEnrollment(it.id, now) }
                            }
                        }
                    },
                    onRefresh = { scope.launch { learners = dao.activeStudents().map { ClassLearner(it.id, it.fullName, it.photoPath) } } }
                )
                2 -> AttendancePanel(
                    learners = classLearners,
                    marks = marks,
                    finalized = finalized,
                    presentCount = presentCount,
                    absentCount = absentCount,
                    lateCount = lateCount,
                    unknownCount = unknownCount,
                    onRefresh = { scope.launch { learners = dao.activeStudents().map { ClassLearner(it.id, it.fullName, it.photoPath) }; marks = readMarks(attendancePrefs, classKey, classLearners) } },
                    onMark = ::changeMark,
                    onBulkPresent = { previousMarks = marks; persist(classLearners.associate { it.id to AttendanceMark.PRESENT }) },
                    onUndo = { previousMarks?.let { persist(it) }; previousMarks = null },
                    canUndo = previousMarks != null,
                    onFinalize = { showFinalize = true }
                )
                3 -> TeachingStudioScreen(schoolYear = schoolYear, grade = grade, classCode = classLetter)
                else -> ClassProgressScreen(
                    schoolYear = schoolYear,
                    grade = grade,
                    classCode = classLetter,
                    learners = classLearners.map { ClassProgressLearner(it.id, it.name, it.photo) }
                )
            }
        }
    }

    if (showYearEditor) {
        AlertDialog(
            onDismissRequest = { showYearEditor = false },
            title = { Text("سال تحصیلی فعال") },
            text = { OutlinedTextField(value = yearDraft, onValueChange = { yearDraft = it }, label = { Text("مثلاً ۱۴۰۵-۱۴۰۶") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val clean = yearDraft.trim()
                    if (clean.isNotEmpty()) {
                        schoolYear = clean
                        prefs.edit().putString("active_school_year", clean).apply()
                    }
                    showYearEditor = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showYearEditor = false }) { Text("انصراف") } }
        )
    }

    if (showClassEditor) {
        AlertDialog(onDismissRequest = { showClassEditor = false }, title = { Text("افزودن عنوان کلاس") }, text = {
            OutlinedTextField(value = classNameDraft, onValueChange = { classNameDraft = it }, label = { Text("مثلاً ب یا چندپایه") }, singleLine = true)
        }, confirmButton = {
            TextButton(onClick = { val clean = classNameDraft.trim(); if (clean.isNotEmpty() && clean !in classLetters) { classLetters = classLetters + clean; prefs.edit().putString("class_letters", JSONArray(classLetters).toString()).apply(); classLetter = clean }; showClassEditor = false }) { Text("افزودن") }
        }, dismissButton = { TextButton(onClick = { showClassEditor = false }) { Text("انصراف") } })
    }
    if (showFinalize) {
        AlertDialog(onDismissRequest = { showFinalize = false }, title = { Text("تأیید ثبت حضور و غیاب") }, text = {
            Text("وضعیت ${unknownCount} دانش‌آموز هنوز مشخص نشده است. موارد ثبت‌نشده بدون تأیید شما غایب محسوب نمی‌شوند. ثبت نهایی همین وضعیت‌ها انجام شود؟")
        }, confirmButton = { TextButton(onClick = { attendancePrefs.edit().putBoolean("finalized_$classKey", true).apply(); finalized = true; scope.launch { dao.finalizeAttendance(schoolYear, grade, classLetter, dateKey, true) }; showFinalize = false }) { Text("تأیید ثبت") } }, dismissButton = { TextButton(onClick = { showFinalize = false }) { Text("بازبینی") } })
    }
}

@Composable
private fun ClassRosterPanel(
    grade: Int,
    classLetter: String,
    learners: List<ClassLearner>,
    enrolledIds: Set<String>,
    onEnrollmentChange: (String, Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    var showStudentManager by remember { mutableStateOf(false) }
    if (showStudentManager) {
        Column(Modifier.fillMaxSize()) {
            TextButton(onClick = { showStudentManager = false; onRefresh() }) {
                TeacherIcon(MoalemIcon.ACTION_BACK, null); Spacer(Modifier.width(5.dp)); Text("بازگشت به اعضای کلاس")
            }
            StudentManagementScreen()
        }
    } else {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("اعضای کلاس $classLetter", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("پایه $grade · اعضا را برای همین کلاس انتخاب کن", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
                IconButton(onClick = onRefresh) { TeacherIcon(MoalemIcon.ACTION_REFRESH, "بازخوانی", tint = MaterialTheme.colorScheme.primary) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Text("${enrolledIds.size} عضو انتخاب‌شده", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Text("${learners.size} پرونده موجود", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showStudentManager = true }) { TeacherIcon(MoalemIcon.CLASS_ENROLL_MANAGE, null); Text("مدیریت پرونده‌ها", fontSize = 10.sp) }
            }
            if (learners.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        TeacherIcon(MoalemIcon.ENROLL_STUDENT, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        Text("هنوز پرونده‌ای ثبت نشده", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Button(onClick = { showStudentManager = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) { Text("افزودن دانش‌آموز") }
                    }
                }
            } else {
                Text("برای افزودن یا خارج‌کردن دانش‌آموز از این کلاس، انتخاب را تغییر بده.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                    items(learners, key = { it.id }) { learner ->
                        val checked = learner.id in enrolledIds
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)).clickable { onEnrollmentChange(learner.id, !checked) }.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                if (learner.photo != null && File(learner.photo).exists()) {
                                    AsyncImage(model = File(learner.photo), contentDescription = "عکس ${learner.name}", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                                } else Text(learner.name.firstOrNull()?.toString() ?: "؟", color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(learner.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Checkbox(checked = checked, onCheckedChange = { onEnrollmentChange(learner.id, it) }, colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewPanel(grade: Int, classLetter: String, total: Int, present: Int, absent: Int, late: Int, unknown: Int, onAttendance: () -> Unit, onStudents: () -> Unit, onTeaching: () -> Unit) {
    val navy = Color(0xFF142B46)
    val navyLight = Color(0xFF254B6D)
    val gold = Color(0xFFD8B66A)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 6.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth()
                    .shadow(7.dp, RoundedCornerShape(19.dp), ambientColor = navy.copy(alpha = 0.18f), spotColor = gold.copy(alpha = 0.20f))
                    .clip(RoundedCornerShape(19.dp))
                    .background(Brush.linearGradient(listOf(navy, navyLight, Color(0xFF193650))))
                    .border(1.2.dp, Brush.linearGradient(listOf(gold.copy(alpha = 0.95f), Color(0xFF8F7445), gold.copy(alpha = 0.55f))), RoundedCornerShape(19.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(gold.copy(alpha = 0.28f), gold.copy(alpha = 0.10f))))
                            .border(1.dp, gold.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        TeacherIcon(MoalemIcon.CLASS_OVERVIEW, null, tint = gold, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("داشبورد کلاس", color = gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("پایه $grade · کلاس $classLetter", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("نمای امروز", color = Color.White.copy(alpha = 0.76f), fontSize = 9.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricPill("دانش‌آموز", total.toString(), Modifier.weight(1f))
                    MetricPill("حاضر", present.toString(), Modifier.weight(1f))
                    MetricPill("غایب", absent.toString(), Modifier.weight(1f))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatusMetric("تأخیر", late, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                StatusMetric("ثبت‌نشده", unknown, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                StatusMetric("حاضر", present, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("دسترسی سریع", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ActionTile("ثبت حضور", MoalemIcon.QUICK_TAKE_ATTENDANCE, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, Modifier.weight(1f), onAttendance)
                    ActionTile("پرونده‌ها", MoalemIcon.QUICK_STUDENT_FILES, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f), onStudents)
                    ActionTile("شروع تدریس", MoalemIcon.QUICK_START_TEACHING, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.primary, Modifier.weight(1f), onTeaching)
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, Brush.linearGradient(listOf(gold.copy(alpha = 0.75f), MaterialTheme.colorScheme.outlineVariant, gold.copy(alpha = 0.35f))), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("وضعیت حضور امروز", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("$present از $total حاضر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
                Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    if (present > 0) Box(Modifier.fillMaxHeight().weight(present.toFloat()).background(MaterialTheme.colorScheme.primary))
                    if (absent > 0) Box(Modifier.fillMaxHeight().weight(absent.toFloat()).background(MaterialTheme.colorScheme.error))
                    if (late > 0) Box(Modifier.fillMaxHeight().weight(late.toFloat()).background(MaterialTheme.colorScheme.tertiary))
                    if (unknown > 0) Box(Modifier.fillMaxHeight().weight(unknown.toFloat()).background(MaterialTheme.colorScheme.outlineVariant))
                    if (total == 0) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
                }
                Text("آمار بر اساس وضعیت ثبت‌شده برای همین کلاس است.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
            }
        }
        item {
            Text("ابزارهای تکمیلی در مسیر توسعه", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("پرونده چندساله، مدیریت کلاس‌های چندپایه، برنامه آموزشی، تدریس زنده، ارزشیابی و گزارش‌ساز در گام‌های بعدی همین فضای کاری تکمیل می‌شوند.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun AttendancePanel(learners: List<ClassLearner>, marks: Map<String, AttendanceMark>, finalized: Boolean, presentCount: Int, absentCount: Int, lateCount: Int, unknownCount: Int, onRefresh: () -> Unit, onMark: (String, AttendanceMark) -> Unit, onBulkPresent: () -> Unit, onUndo: () -> Unit, canUndo: Boolean, onFinalize: () -> Unit) {
    var searchQuery by remember { mutableStateOf("") }
    val visibleLearners = remember(learners, searchQuery) {
        if (searchQuery.isBlank()) learners
        else learners.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("حضور و غیاب سریع", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (finalized) "ثبت نهایی شده؛ تغییرات تازه نیز ذخیره می‌شوند." else "با یک لمس حاضر یا غایب را ثبت کن؛ موارد نامشخص را بازبینی کن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            IconButton(onClick = onRefresh) { TeacherIcon(MoalemIcon.ACTION_REFRESH, "بازخوانی فهرست", tint = MaterialTheme.colorScheme.primary) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            StatusMetric("حاضر", presentCount, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            StatusMetric("غایب", absentCount, MaterialTheme.colorScheme.error, Modifier.weight(1f))
            StatusMetric("تأخیر", lateCount, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            StatusMetric("نامشخص", unknownCount, if (unknownCount > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
        }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("جست‌وجوی نام دانش‌آموز", fontSize = 11.sp) },
            leadingIcon = { TeacherIcon(MoalemIcon.ACTION_SEARCH, null, tint = MaterialTheme.colorScheme.primary) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) IconButton(onClick = { searchQuery = "" }) {
                    TeacherIcon(MoalemIcon.ACTION_CLOSE, "پاک کردن جست‌وجو")
                }
            },
            shape = RoundedCornerShape(14.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Button(onClick = onBulkPresent, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(13.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                TeacherIcon(MoalemIcon.MARK_ALL_PRESENT, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(5.dp)); Text("همه حاضر", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                TeacherIcon(MoalemIcon.ACTION_UNDO, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(5.dp)); Text("بازگردانی", fontSize = 11.sp)
            }
        }
        if (learners.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeacherIcon(MoalemIcon.ATTENDANCE_EMPTY, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                    Text("فهرست دانش‌آموزان خالی است", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text("ابتدا از بخش دانش‌آموزان، افراد کلاس را ثبت کن.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        } else if (visibleLearners.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("دانش‌آموزی با این نام پیدا نشد.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 6.dp)) {
                items(visibleLearners, key = { it.id }) { learner ->
                    val mark = marks[learner.id] ?: AttendanceMark.UNKNOWN
                    val isUnknown = mark == AttendanceMark.UNKNOWN
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(19.dp))
                            .background(if (isUnknown) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (isUnknown) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(19.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier.size(54.dp).clip(RoundedCornerShape(16.dp))
                                    .background(if (isUnknown) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.dp, if (isUnknown) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (learner.photo != null && File(learner.photo).exists()) {
                                    AsyncImage(model = File(learner.photo), contentDescription = "عکس ${learner.name}", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                                } else {
                                    Text(learner.name.firstOrNull()?.toString() ?: "؟", color = MaterialTheme.colorScheme.primary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(learner.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(if (isUnknown) "نیازمند تعیین وضعیت" else "وضعیت ثبت‌شده", color = if (isUnknown) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                            }
                            Surface(color = mark.containerColor(), shape = RoundedCornerShape(10.dp)) {
                                Text(mark.title, color = mark.contentColor(), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Button(
                                onClick = { onMark(learner.id, AttendanceMark.PRESENT) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (mark == AttendanceMark.PRESENT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer, contentColor = if (mark == AttendanceMark.PRESENT) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) {
                                TeacherIcon(MoalemIcon.STATUS_PRESENT, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text("حاضر", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onMark(learner.id, AttendanceMark.ABSENT) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (mark == AttendanceMark.ABSENT) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer, contentColor = if (mark == AttendanceMark.ABSENT) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 9.dp)
                            ) {
                                TeacherIcon(MoalemIcon.STATUS_ABSENT, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text("غایب", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(AttendanceMark.LATE, AttendanceMark.EXCUSED, AttendanceMark.EARLY_EXIT).forEach { option ->
                                val selected = mark == option
                                Surface(
                                    modifier = Modifier.clickable { onMark(learner.id, option) },
                                    color = if (selected) option.containerColor() else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) option.contentColor().copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text(
                                        option.title,
                                        color = if (selected) option.contentColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 9.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Button(onClick = onFinalize, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface), shape = RoundedCornerShape(15.dp), contentPadding = PaddingValues(vertical = 13.dp)) {
            TeacherIcon(MoalemIcon.FINALIZE_ATTENDANCE, null); Spacer(Modifier.width(7.dp)); Text(if (finalized) "بازبینی و تأیید مجدد" else "بازبینی و ثبت نهایی")
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.13f)).padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = MaterialTheme.colorScheme.onPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.primaryContainer, fontSize = 9.sp)
    }
}

@Composable
private fun StatusMetric(label: String, value: Int, tint: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).border(0.8.dp, subtleNeonCardBorder(), RoundedCornerShape(14.dp)).padding(vertical = 9.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), color = tint, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun ActionTile(title: String, icon: MoalemIcon, surface: Color, tint: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(surface).clickable(onClick = onClick).padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TeacherIcon(icon, null, tint = tint)
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun readEnrollment(prefs: android.content.SharedPreferences, key: String): Set<String> = runCatching {
    val array = JSONArray(prefs.getString(key, "[]"))
    List(array.length()) { array.getString(it) }.toSet()
}.getOrDefault(emptySet())

private fun readLearners(prefs: android.content.SharedPreferences): List<ClassLearner> = runCatching {
    val array = JSONArray(prefs.getString("roster", "[]"))
    List(array.length()) { i ->
        val item = array.getJSONObject(i)
        ClassLearner(item.getString("id"), item.getString("name"), item.optString("photo").takeIf { it.isNotBlank() })
    }
}.getOrDefault(emptyList())

private fun readMarks(prefs: android.content.SharedPreferences, key: String, learners: List<ClassLearner>): Map<String, AttendanceMark> = runCatching {
    val json = JSONObject(prefs.getString(key, "{}") ?: "{}")
    learners.associate { learner -> learner.id to (runCatching { AttendanceMark.valueOf(json.optString(learner.id, "UNKNOWN")) }.getOrDefault(AttendanceMark.UNKNOWN)) }
}.getOrElse { learners.associate { it.id to AttendanceMark.UNKNOWN } }
