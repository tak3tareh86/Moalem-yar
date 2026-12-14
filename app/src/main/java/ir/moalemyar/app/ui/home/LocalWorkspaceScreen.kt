package ir.moalemyar.app.ui.home

import android.net.Uri
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.data.local.LocalBackupAndSecurity
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.ui.theme.MoalemYarColors
import android.icu.util.PersianCalendar

private data class WorkspaceModule(val title: String, val table: String)

@Composable
fun LocalWorkspaceScreen(menuIndex: Int) {
    val context = LocalContext.current
    val featureRepo = remember { LocalFeatureRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val backup = remember { LocalBackupAndSecurity(context) }
    var refresh by remember { mutableStateOf(false) }
    val classes = remember(refresh) { teacherRepo.getClasses() }
    var selectedClassId by remember(classes) { mutableStateOf(classes.firstOrNull()?.id) }
    val selectedClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val students = remember(selectedClass, refresh) { selectedClass?.let { teacherRepo.getStudents(it.id) }.orEmpty() }
    var selectedStudentId by remember(students) { mutableStateOf(students.firstOrNull()?.id) }
    val selectedStudent = students.firstOrNull { it.id == selectedStudentId } ?: students.firstOrNull()
    val modules = when (menuIndex) {
        1 -> listOf(WorkspaceModule("ثبت کلاس", "classes"), WorkspaceModule("ثبت دانش‌آموز", "students"), WorkspaceModule("حضور و غیاب", "attendance"))
        2 -> listOf(
            WorkspaceModule("تکالیف و تمرین", "assignments"),
            WorkspaceModule("طرح درس", "lesson_plans"),
            WorkspaceModule("بانک سؤال", "questions"),
            WorkspaceModule("آزمون‌ساز", "exams"),
            WorkspaceModule("منابع آموزشی", "learning_resources"),
            WorkspaceModule("کاربرگ‌ساز", "worksheets"),
            WorkspaceModule("ارزشیابی توصیفی", "evaluations"),
            WorkspaceModule("پیشرفت یادگیری", "student_progress"),
            WorkspaceModule("برنامه هفتگی", "weekly_lessons"),
            WorkspaceModule("پیگیری تکالیف", "student_tasks")
        )
        3 -> listOf(
            WorkspaceModule("کارهای روزانه معلم", "teacher_tasks"),
            WorkspaceModule("یادداشت سریع", "teacher_notes"),
            WorkspaceModule("رویدادها و مناسبت‌ها", "events"),
            WorkspaceModule("هزینه‌های کلاس", "expenses"),
            WorkspaceModule("امور مالی کلاس", "class_finance"),
            WorkspaceModule("گروه‌بندی کلاس", "class_groups")
        )
        4 -> listOf(
            WorkspaceModule("دفتر ارتباطات آفلاین", "communication_logs"),
            WorkspaceModule("رویدادها", "events"),
            WorkspaceModule("گزارش هزینه‌ها", "expenses"),
            WorkspaceModule("گزارش امور مالی", "class_finance")
        )
        else -> listOf(WorkspaceModule("یادآور معلم", "reminders"))
    }
    var selected by remember(menuIndex) { mutableStateOf(modules.first()) }
    var expanded by remember { mutableStateOf(false) }
    var classExpanded by remember { mutableStateOf(false) }
    var studentExpanded by remember { mutableStateOf(false) }
    var title by remember(selected) { mutableStateOf("") }
    var detail by remember(selected) { mutableStateOf("") }
    var date by remember(selected) { mutableStateOf("") }
    var extra by remember(selected) { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    val appLock = remember { LocalAppLock(context) }
    var assistantQuestion by remember { mutableStateOf("") }
    var assistantAnswer by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var randomStudentName by remember { mutableStateOf("") }
    var reminderTab by remember { mutableStateOf("همه") }
    val reminders = remember(refresh) { teacherRepo.getReminders(true) }
    val currentPersianDate = remember { PersianCalendar() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        if (uri != null) {
            runCatching { backup.exportEncrypted(uri, passphrase.toCharArray()) }
                .onSuccess { feedback = "پشتیبان رمزگذاری‌شده ذخیره شد." }
                .onFailure { feedback = it.message ?: "تهیه پشتیبان ناموفق بود." }
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        feedback = if (granted) "اعلان‌های یادآور فعال شدند." else "برای اعلان یادآورها، مجوز اعلان را از تنظیمات گوشی فعال کنید."
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { backup.restoreEncrypted(uri, passphrase.toCharArray()) }
                .onSuccess { feedback = "بازیابی انجام شد؛ برای بارگذاری مجدد اطلاعات، صفحه را دوباره باز کنید." }
                .onFailure { feedback = it.message ?: "بازیابی ناموفق بود." }
        }
    }

    val recent = remember(selected, refresh) {
        runCatching { featureRepo.recentRecords(selected.table, 8) }.getOrDefault(emptyList())
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("فضای عملیاتی آفلاین", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold)
                Text("ثبت و مدیریت اطلاعات روی همین گوشی؛ بدون سرور، پیامک یا ارسال خودکار.", color = MoalemYarColors.Ivory)
            }
        }

        if (menuIndex == 3) {
            Button(onClick = {
                randomStudentName = students.randomOrNull()?.let { it.firstName + " " + it.lastName } ?: "هنوز دانش‌آموزی ثبت نشده است."
            }, enabled = students.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("انتخاب تصادفی دانش‌آموز") }
            if (randomStudentName.isNotBlank()) Text("انتخاب‌شده: " + randomStudentName, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
        }

        if (menuIndex == 3) {
            Button(onClick = {
                randomStudentName = students.randomOrNull()?.let { it.firstName + " " + it.lastName } ?: "هنوز دانش‌آموزی ثبت نشده است."
            }, enabled = students.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("انتخاب تصادفی دانش‌آموز") }
            if (randomStudentName.isNotBlank()) Text("انتخاب‌شده: " + randomStudentName, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
        }

        if (classes.size > 1) {
            TextButton(onClick = { classExpanded = true }) {
                Text("کلاس فعال: " + (selectedClass?.title ?: "انتخاب کلاس") + "  ▾", color = MoalemYarColors.GoldLight)
            }
            DropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                classes.forEach { item ->
                    DropdownMenuItem(text = { Text(item.title) }, onClick = {
                        selectedClassId = item.id
                        classExpanded = false
                    })
                }
            }
        }

        if (menuIndex == 5) {
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else feedback = "اعلان‌های محلی آماده‌اند."
            }, modifier = Modifier.fillMaxWidth()) { Text("فعال‌سازی اعلان‌های محلی") }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("همه", "امروز", "آینده", "تکمیل‌شده").forEach { tab ->
                    TextButton(onClick = { reminderTab = tab }) { Text(tab, color = if (reminderTab == tab) MoalemYarColors.GoldLight else MoalemYarColors.Ivory) }
                }
            }
            val visibleReminders = reminders.filter { item ->
                when (reminderTab) {
                    "امروز" -> PersianCalendar().run { timeInMillis = item.dueAt; get(PersianCalendar.YEAR) == currentPersianDate.get(PersianCalendar.YEAR) && get(PersianCalendar.DAY_OF_YEAR) == currentPersianDate.get(PersianCalendar.DAY_OF_YEAR) }
                    "آینده" -> !item.completed && item.dueAt > System.currentTimeMillis()
                    "تکمیل‌شده" -> item.completed
                    else -> true
                }
            }
            if (visibleReminders.isEmpty()) Text("در این بخش یادآوری ثبت نشده است.", color = MoalemYarColors.Ivory)
            visibleReminders.forEach { item ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Button(onClick = { teacherRepo.setReminderCompleted(item.id, !item.completed); refresh = !refresh }) { Text(if (item.completed) "بازگردانی" else "تکمیل") }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text(item.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                            Text(item.category + " • " + item.priority, color = MoalemYarColors.MutedInk)
                        }
                    }
                }
            }
        }

        if (menuIndex != 5) {
            TextButton(onClick = { expanded = true }) {
                Text("بخش فعال: ${selected.title}  ▾", color = MoalemYarColors.GoldLight)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                modules.forEach { module ->
                    DropdownMenuItem(text = { Text(module.title) }, onClick = {
                        selected = module
                        expanded = false
                        title = ""
                        detail = ""
                        date = ""
                        extra = ""
                    })
                }
            }
        }

        if (selected.table == "classes") {
            OutlinedTextField(title, { title = it }, label = { Text("نام کلاس") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(detail, { detail = it }, label = { Text("پایه تحصیلی") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(date, { date = it }, label = { Text("سال تحصیلی") }, modifier = Modifier.fillMaxWidth())
        } else if (selected.table == "students") {
            if (classes.isEmpty()) {
                Text("ابتدا از بخش «ثبت کلاس» یک کلاس ایجاد کنید.")
            } else {
                OutlinedTextField(title, { title = it }, label = { Text("نام دانش‌آموز") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(detail, { detail = it }, label = { Text("نام خانوادگی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("نام ولی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(extra, { extra = it }, label = { Text("شماره تماس ولی (اختیاری)") }, modifier = Modifier.fillMaxWidth())
                Text("کلاس مقصد: ${selectedClass?.title ?: ""}", color = MoalemYarColors.GoldLight)
            }
        } else if (selected.table == "attendance") {
            if (students.isEmpty()) Text("ابتدا کلاس و دانش‌آموز ثبت کنید.")
            else {
                OutlinedTextField(title, { title = it }, label = { Text("وضعیت: present / absent / late / excused") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(detail, { detail = it }, label = { Text("یادداشت") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("تاریخ شمسی") }, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { studentExpanded = true }) {
                    Text("دانش‌آموز: " + (selectedStudent?.let { it.firstName + " " + it.lastName } ?: "انتخاب کنید"), color = MoalemYarColors.GoldLight)
                }
                DropdownMenu(expanded = studentExpanded, onDismissRequest = { studentExpanded = false }) {
                    students.forEach { student ->
                        DropdownMenuItem(text = { Text(student.firstName + " " + student.lastName) }, onClick = {
                            selectedStudentId = student.id
                            studentExpanded = false
                        })
                    }
                }
            }
        } else if (selected.table == "attendance") {
            if (students.isEmpty()) Text("ابتدا کلاس و دانش‌آموز ثبت کنید.")
            else {
                OutlinedTextField(title, { title = it }, label = { Text("وضعیت: present / absent / late / excused") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(detail, { detail = it }, label = { Text("یادداشت") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("تاریخ شمسی") }, modifier = Modifier.fillMaxWidth())
                Text("دانش‌آموز: " + students.first().firstName + " " + students.first().lastName, color = MoalemYarColors.GoldLight)
            }
        } else if (selected.table == "reminders") {
            OutlinedTextField(title, { title = it }, label = { Text("عنوان یادآور") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(detail, { detail = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(date, { date = it }, label = { Text("زمان سررسید شمسی (مثال: ۱۴۰۵/۰۹/۲۴ ۰۹:۳۰)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(extra, { extra = it }, label = { Text("دسته‌بندی") }, modifier = Modifier.fillMaxWidth())
        } else {
            OutlinedTextField(title, { title = it }, label = { Text(fieldLabel(selected.table)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(detail, { detail = it }, label = { Text(detailLabel(selected.table)) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(date, { date = it }, label = { Text(dateLabel(selected.table)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(extra, { extra = it }, label = { Text(extraLabel(selected.table)) }, modifier = Modifier.fillMaxWidth())
        }

        Button(
            onClick = {
                runCatching {
                    when (selected.table) {
                        "classes" -> teacherRepo.addClass(title, detail, date)
                        "students" -> teacherRepo.addStudent(selectedClass?.id ?: error("کلاس انتخاب نشده است"), title, detail, date, extra)
                        "reminders" -> {
                            val dueAt = parsePersianDateTime(date)
                            teacherRepo.addReminder(title, dueAt, detail, extra.ifBlank { "عمومی" })
                        }
                        "attendance" -> {
                            require(selectedClass != null && selectedStudent != null) { "ابتدا کلاس و دانش‌آموز انتخاب کنید." }
                            teacherRepo.saveAttendance(selectedStudent.id, selectedClass.id, normalizePersianDigits(date).replace('-', '/'), title.trim(), detail)
                        }
                        "assignments" -> {
                            require(selectedClass != null) { "ابتدا یک کلاس ثبت کنید." }
                            featureRepo.create("assignments", mapOf(
                                "class_id" to selectedClass.id, "title" to title, "description" to detail,
                                "due_date_shamsi" to date, "status" to "open", "created_at" to System.currentTimeMillis()
                            ))
                        }
                        "lesson_plans" -> featureRepo.create("lesson_plans", mapOf(
                            "title" to title, "subject" to detail, "lesson_date_shamsi" to date,
                            "objectives" to extra, "created_at" to System.currentTimeMillis()
                        ))
                        "questions" -> featureRepo.create("questions", mapOf(
                            "subject" to detail, "grade" to extra, "question" to title,
                            "question_type" to "short", "options_json" to "", "answer" to date, "score" to 1
                        ))
                        "exams" -> featureRepo.create("exams", mapOf(
                            "title" to title, "subject" to detail, "exam_date_shamsi" to date,
                            "instructions" to extra, "created_at" to System.currentTimeMillis()
                        ))
                        "learning_resources" -> featureRepo.create("learning_resources", mapOf(
                            "title" to title, "subject" to detail, "grade" to date,
                            "resource_type" to "note", "uri" to "", "description" to extra,
                            "created_at" to System.currentTimeMillis()
                        ))
                        "worksheets" -> featureRepo.create("worksheets", mapOf(
                            "title" to title, "subject" to detail, "grade" to date, "body" to extra,
                            "created_at" to System.currentTimeMillis()
                        ))
                        "evaluations" -> {
                            require(students.isNotEmpty() && classes.isNotEmpty()) { "ابتدا کلاس و دانش‌آموز ثبت کنید." }
                            featureRepo.create("evaluations", mapOf(
                                "student_id" to (selectedStudent?.id ?: error("دانش‌آموز انتخاب نشده است")), "class_id" to selectedClass?.id ?: error("کلاس انتخاب نشده است"),
                                "date_shamsi" to date, "subject" to detail, "criterion" to title,
                                "level" to extra, "feedback" to ""
                            ))
                        }
                        "student_progress" -> {
                            require(selectedStudent != null) { "ابتدا دانش‌آموز انتخاب کنید." }
                            featureRepo.create("student_progress", mapOf(
                                "student_id" to selectedStudent.id, "subject" to detail, "skill" to title,
                                "progress_value" to (extra.toFloatOrNull() ?: 0f), "note" to date,
                                "updated_at" to System.currentTimeMillis()
                            ))
                        }
                        "weekly_lessons" -> {
                            require(selectedClass != null) { "ابتدا کلاس ثبت کنید." }
                            featureRepo.create("weekly_lessons", mapOf("class_id" to selectedClass.id, "weekday" to (detail.toIntOrNull() ?: 1), "period" to (date.toIntOrNull() ?: 1), "subject" to title, "start_time" to extra, "end_time" to ""))
                        }
                        "student_tasks" -> {
                            require(selectedStudent != null) { "ابتدا دانش‌آموز انتخاب کنید." }
                            val assignmentId = featureRepo.recentRecords("assignments", 1).firstOrNull()?.first ?: error("ابتدا یک تکلیف ثبت کنید.")
                            featureRepo.create("student_tasks", mapOf("student_id" to selectedStudent.id, "assignment_id" to assignmentId, "status" to (extra.ifBlank { "pending" }), "teacher_feedback" to detail, "submitted_at" to System.currentTimeMillis()))
                        }
                        "teacher_tasks" -> featureRepo.create("teacher_tasks", mapOf(
                            "title" to title, "details" to detail, "priority" to "normal",
                            "completed" to 0, "created_at" to System.currentTimeMillis()
                        ))
                        "teacher_notes" -> featureRepo.create("teacher_notes", mapOf(
                            "title" to title, "body" to detail + "\n" + extra,
                            "updated_at" to System.currentTimeMillis()
                        ))
                        "events" -> featureRepo.create("events", mapOf(
                            "title" to title, "event_date_shamsi" to date, "description" to detail, "category" to extra
                        ))
                        "expenses" -> featureRepo.create("expenses", mapOf(
                            "title" to title, "amount" to (extra.toLongOrNull() ?: 0L),
                            "expense_date_shamsi" to date, "note" to detail
                        ))
                        "class_finance" -> featureRepo.create("class_finance", mapOf(
                            "title" to title, "amount" to (extra.toLongOrNull() ?: 0L),
                            "direction" to "expense", "date_shamsi" to date, "note" to detail
                        ))
                        "communication_logs" -> featureRepo.create("communication_logs", mapOf(
                            "contact_name" to title, "contact_type" to "guardian", "method" to "in_person",
                            "subject" to detail, "details" to extra, "happened_at" to System.currentTimeMillis(),
                            "follow_up_date_shamsi" to date, "status" to "logged"
                        ))
                        "class_groups" -> {
                            require(selectedClass != null && students.isNotEmpty()) { "ابتدا برای کلاس فعال دانش‌آموز ثبت کنید." }
                            val groupCount = (extra.toIntOrNull() ?: 1).coerceIn(1, students.size)
                            val groupIds = (1..groupCount).map { number ->
                                featureRepo.create("class_groups", mapOf(
                                    "class_id" to selectedClass.id, "title" to (title + " " + number),
                                    "color_tag" to "random", "created_at" to System.currentTimeMillis()
                                ))
                            }
                            students.shuffled().forEachIndexed { index, student ->
                                featureRepo.create("group_members", mapOf("group_id" to groupIds[index % groupIds.size], "student_id" to student.id))
                            }
                        }
                        else -> error("این بخش هنوز فرم ثبت ندارد.")
                    }
                }.onSuccess {
                    feedback = "اطلاعات در گوشی ذخیره شد."
                    title = ""; detail = ""; date = ""; extra = ""; refresh = !refresh
                }.onFailure { feedback = it.message ?: "ثبت اطلاعات ناموفق بود." }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = title.isNotBlank()
        ) { Text("ذخیره اطلاعات روی دستگاه") }

        if (recent.isNotEmpty()) {
            Text("آخرین موارد ثبت‌شده", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            recent.forEach { (id, label) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Button(onClick = {
                            when (selected.table) {
                                "classes" -> teacherRepo.deleteClass(id)
                                "students" -> teacherRepo.deleteStudent(id)
                                "attendance" -> teacherRepo.deleteAttendance(id)
                                "reminders" -> teacherRepo.deleteReminder(id)
                                else -> featureRepo.delete(selected.table, id)
                            }
                            refresh = !refresh
                        }) { Text("حذف") }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text(label, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                            Text("#$id", color = MoalemYarColors.MutedInk)
                        }
                    }
                }
            }
        }

        if (menuIndex == 4) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("گزارش زنده اطلاعات ثبت‌شده", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                    Text("کلاس‌ها: " + featureRepo.count("classes") + "  •  دانش‌آموزان: " + featureRepo.count("students"), color = MoalemYarColors.Ivory)
                    Text("تکالیف: " + featureRepo.count("assignments") + "  •  حضور و غیاب: " + featureRepo.count("attendance"), color = MoalemYarColors.Ivory)
                    Text("یادآورها: " + featureRepo.count("reminders") + "  •  رویدادها: " + featureRepo.count("events"), color = MoalemYarColors.Ivory)
                }
            }
        }
        if (menuIndex == 4) {
            OutlinedTextField(assistantQuestion, { assistantQuestion = it }, label = { Text("جست‌وجو یا پرسش از اطلاعات محلی") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { assistantAnswer = featureRepo.answerOffline(assistantQuestion) }, enabled = assistantQuestion.isNotBlank()) {
                Text("جست‌وجوی آفلاین")
            }
            if (assistantAnswer.isNotBlank()) Text(assistantAnswer, color = MoalemYarColors.Ivory)
            Text("امنیت اطلاعات", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            OutlinedTextField(pin, { pin = it.filter { ch -> ch.isDigit() }.take(12) }, label = { Text("رمز عددی ۴ تا ۱۲ رقم") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pinConfirm, { pinConfirm = it.filter { ch -> ch.isDigit() }.take(12) }, label = { Text("تکرار رمز جدید") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                runCatching {
                    require(pin == pinConfirm) { "رمز و تکرار آن یکسان نیست." }
                    appLock.configure(pin.toCharArray())
                    pin = ""; pinConfirm = ""
                }.onSuccess { feedback = "قفل برنامه فعال شد؛ از اجرای بعدی رمز درخواست می‌شود." }
                 .onFailure { feedback = it.message ?: "فعال‌سازی قفل ناموفق بود." }
            }, enabled = pin.length in 4..12 && pinConfirm.isNotBlank()) { Text("فعال‌سازی قفل محلی") }
            Button(onClick = {
                val removed = appLock.removeAfterVerification(pin.toCharArray())
                pin = ""; pinConfirm = ""
                feedback = if (removed) "قفل غیرفعال شد." else "رمز صحیح نیست."
            }, enabled = pin.length in 4..12 && appLock.isConfigured()) { Text("غیرفعال‌سازی با رمز فعلی") }
            Text("امنیت اطلاعات", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            OutlinedTextField(pin, { pin = it.filter { ch -> ch.isDigit() }.take(12) }, label = { Text("رمز عددی ۴ تا ۱۲ رقم") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pinConfirm, { pinConfirm = it.filter { ch -> ch.isDigit() }.take(12) }, label = { Text("تکرار رمز جدید") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                runCatching {
                    require(pin == pinConfirm) { "رمز و تکرار آن یکسان نیست." }
                    appLock.configure(pin.toCharArray())
                    pin = ""; pinConfirm = ""
                }.onSuccess { feedback = "قفل برنامه فعال شد؛ از اجرای بعدی رمز درخواست می‌شود." }
                 .onFailure { feedback = it.message ?: "فعال‌سازی قفل ناموفق بود." }
            }, enabled = pin.length in 4..12 && pinConfirm.isNotBlank()) { Text("فعال‌سازی قفل محلی") }
            Button(onClick = {
                val removed = appLock.removeAfterVerification(pin.toCharArray())
                pin = ""; pinConfirm = ""
                feedback = if (removed) "قفل غیرفعال شد." else "رمز صحیح نیست."
            }, enabled = pin.length in 4..12 && appLock.isConfigured()) { Text("غیرفعال‌سازی با رمز فعلی") }
            Text("پشتیبان‌گیری و بازیابی رمزگذاری‌شده", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            OutlinedTextField(passphrase, { passphrase = it }, label = { Text("عبارت عبور پشتیبان (حداقل ۸ نویسه)") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { exportLauncher.launch("moalem-yar-backup.myb") }, enabled = passphrase.length >= 8) { Text("تهیه پشتیبان") }
                Button(onClick = { importLauncher.launch(arrayOf("*/*")) }, enabled = passphrase.length >= 8) { Text("بازیابی") }
            }
        }

        if (feedback.isNotBlank()) Text(feedback, color = MoalemYarColors.GoldLight)
        Spacer(Modifier.height(8.dp))
    }
}

private fun fieldLabel(table: String) = when (table) {
    "weekly_lessons" -> "نام درس"
    "student_tasks" -> "وضعیت تکلیف"
    "assignments" -> "عنوان تکلیف"
    "lesson_plans" -> "عنوان طرح درس"
    "questions" -> "متن سؤال"
    "exams" -> "عنوان آزمون"
    "learning_resources" -> "عنوان منبع"
    "worksheets" -> "عنوان کاربرگ"
    "evaluations" -> "معیار ارزشیابی"
    "student_progress" -> "مهارت"
    "teacher_tasks" -> "عنوان کار"
    "teacher_notes" -> "عنوان یادداشت"
    "events" -> "عنوان رویداد"
    "expenses", "class_finance" -> "عنوان هزینه"
    "communication_logs" -> "نام ولی یا مخاطب"
    "class_groups" -> "نام گروه"
    else -> "عنوان"
}

private fun detailLabel(table: String) = when (table) {
    "weekly_lessons" -> "روز هفته (۱ تا ۶)"
    "student_tasks" -> "بازخورد معلم"
    "assignments" -> "شرح تکلیف"
    "lesson_plans" -> "درس یا موضوع"
    "questions" -> "موضوع درس"
    "exams" -> "موضوع آزمون"
    "learning_resources", "worksheets" -> "موضوع"
    "evaluations" -> "موضوع درس"
    "student_progress" -> "موضوع"
    "teacher_tasks", "teacher_notes" -> "توضیحات"
    "events" -> "شرح رویداد"
    "expenses", "class_finance" -> "یادداشت"
    "communication_logs" -> "موضوع گفتگو یا تماس"
    else -> "توضیحات"
}

private fun dateLabel(table: String) = when (table) {
    "weekly_lessons" -> "شماره زنگ"
    "student_tasks" -> "تاریخ تحویل (شمسی)"
    "assignments" -> "موعد تحویل (شمسی)"
    "lesson_plans", "evaluations" -> "تاریخ (شمسی)"
    "questions" -> "پاسخ پیشنهادی"
    "exams" -> "تاریخ آزمون (شمسی)"
    "learning_resources" -> "پایه تحصیلی"
    "worksheets" -> "پایه تحصیلی"
    "student_progress" -> "یادداشت پیشرفت"
    "events" -> "تاریخ رویداد (شمسی)"
    "expenses", "class_finance" -> "تاریخ (شمسی)"
    "communication_logs" -> "تاریخ پیگیری (شمسی)"
    else -> "تاریخ (شمسی)"
}

private fun extraLabel(table: String) = when (table) {
    "weekly_lessons" -> "ساعت شروع (مثال ۰۸:۰۰)"
    "student_tasks" -> "وضعیت: pending / submitted / checked"
    "questions" -> "پایه تحصیلی"
    "lesson_plans" -> "هدف آموزشی"
    "exams" -> "دستورالعمل آزمون"
    "learning_resources" -> "توضیحات منبع"
    "worksheets" -> "متن کاربرگ"
    "evaluations" -> "سطح عملکرد"
    "student_progress" -> "درصد پیشرفت (۰ تا ۱۰۰)"
    "events" -> "دسته‌بندی"
    "expenses", "class_finance" -> "مبلغ (ریال)"
    "communication_logs" -> "خلاصه سوابق ارتباطی"
    "class_groups" -> "تعداد گروه‌ها (مثلاً ۴)"
    else -> "اطلاعات تکمیلی"
}

private fun parsePersianDateTime(input: String): Long {
    val digits = input.map { ch -> when (ch) {
        in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
        in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
        else -> ch
    } }.joinToString("").trim()
    val match = Regex("""^(\d{4})[-/](\d{1,2})[-/](\d{1,2})\s+(\d{1,2}):(\d{2})$""").matchEntire(digits)
        ?: error("تاریخ را به شکل ۱۴۰۵/۰۹/۲۴ و ساعت را مانند ۰۹:۳۰ وارد کنید.")
    val year = match.groupValues[1].toInt()
    val month = match.groupValues[2].toInt()
    val day = match.groupValues[3].toInt()
    val hour = match.groupValues[4].toInt()
    val minute = match.groupValues[5].toInt()
    require(month in 1..12 && day in 1..31 && hour in 0..23 && minute in 0..59) { "تاریخ یا ساعت معتبر نیست." }
    val calendar = PersianCalendar()
    calendar.clear()
    calendar.set(year, month - 1, day, hour, minute)
    return calendar.timeInMillis
}

private fun normalizePersianDigits(value: String): String = value.map { ch ->
    when (ch) {
        in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
        in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
        else -> ch
    }
}.joinToString("").trim()
