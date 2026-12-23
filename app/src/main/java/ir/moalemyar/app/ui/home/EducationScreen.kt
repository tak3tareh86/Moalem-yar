package ir.moalemyar.app.ui.home

import android.content.Intent
import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.EvaluationRecord
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LearningResourceRecord
import ir.moalemyar.app.data.local.LessonPlanRecord
import ir.moalemyar.app.data.local.IranianElementaryCurriculum
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.QuestionRecord
import ir.moalemyar.app.data.local.QuestionPackageDocument
import ir.moalemyar.app.data.local.QuestionPackageIO
import ir.moalemyar.app.data.local.ReadingCheckRecord
import ir.moalemyar.app.data.local.StudentProgressRecord
import ir.moalemyar.app.data.local.WorksheetRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun newEduPersianCalendar(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private sealed interface PendingEduDelete {
    val label: String
    data class Assignment(val item: AssignmentRecord) : PendingEduDelete {
        override val label = "تکلیف «${item.title}»"
    }
    data class Evaluation(val item: EvaluationRecord) : PendingEduDelete {
        override val label = "ارزشیابی «${item.studentName}»"
    }
    data class Progress(val item: StudentProgressRecord) : PendingEduDelete {
        override val label = "رکورد پیشرفت «${item.skill}»"
    }
    data class Reading(val item: ReadingCheckRecord) : PendingEduDelete {
        override val label = "سنجش روان‌خوانی «${item.studentName}»"
    }
    data class Plan(val item: LessonPlanRecord) : PendingEduDelete {
        override val label = "طرح درس «${item.title}»"
    }
    data class Exam(val item: ExamRecord) : PendingEduDelete {
        override val label = "آزمون «${item.title}»"
    }
    data class Question(val item: QuestionRecord) : PendingEduDelete {
        override val label = "این سؤال از بانک سؤال"
    }
    data class Resource(val item: LearningResourceRecord) : PendingEduDelete {
        override val label = "منبع «${item.title}»"
    }
    data class Worksheet(val item: WorksheetRecord) : PendingEduDelete {
        override val label = "کاربرگ «${item.title}»"
    }
}

private sealed interface PendingEduCopy {
    val title: String
    data class Assignment(val item: AssignmentRecord) : PendingEduCopy {
        override val title = "کپی تکلیف «${item.title}»"
    }
    data class Plan(val item: LessonPlanRecord) : PendingEduCopy {
        override val title = "کپی طرح درس «${item.title}»"
    }
    data class Exam(val item: ExamRecord) : PendingEduCopy {
        override val title = "کپی آزمون «${item.title}»"
    }
}

@Composable
fun EducationScreen(
    selectedClassId: Long?,
    onSelectClass: (Long) -> Unit,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    requestedModuleTable: String? = null,
    onOpenMyClass: () -> Unit = {},
    onOpenContentStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val eduRepo = remember { LocalEducationRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var evalSubTab by remember { mutableIntStateOf(0) }
    var examSubTab by remember { mutableIntStateOf(0) }
    var resourceSubTab by remember { mutableIntStateOf(0) }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    var assignmentFilter by remember { mutableStateOf("همه") }
    var assignmentSubjectFilter by remember { mutableStateOf("همه دروس") }
    var evalLevelFilter by remember { mutableStateOf("همه") }
    var evalSubjectFilter by remember { mutableStateOf("همه دروس") }
    var planSubjectFilter by remember { mutableStateOf("همه دروس") }
    var questionTypeFilter by remember { mutableStateOf("همه") }
    var questionSubjectFilter by remember { mutableStateOf("همه دروس") }
    var questionPackageFilterId by remember { mutableStateOf<Long?>(null) }
    var resourceTypeFilter by remember { mutableStateOf("همه") }
    var searchQuery by remember { mutableStateOf("") }

    var showAssignmentDialog by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentRecord?>(null) }
    var trackingAssignment by remember { mutableStateOf<AssignmentRecord?>(null) }

    var showBatchEvalDialog by remember { mutableStateOf(false) }
    var showSingleEvalDialog by remember { mutableStateOf(false) }
    var editingEvaluation by remember { mutableStateOf<EvaluationRecord?>(null) }
    var showProgressDialog by remember { mutableStateOf(false) }
    var editingProgress by remember { mutableStateOf<StudentProgressRecord?>(null) }
    var showReadingDialog by remember { mutableStateOf(false) }
    var editingReadingCheck by remember { mutableStateOf<ReadingCheckRecord?>(null) }

    var showLessonPlanDialog by remember { mutableStateOf(false) }
    var editingLessonPlan by remember { mutableStateOf<LessonPlanRecord?>(null) }

    var showExamDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamRecord?>(null) }
    var previewingExam by remember { mutableStateOf<ExamRecord?>(null) }
    var resultsExam by remember { mutableStateOf<ExamRecord?>(null) }
    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<QuestionRecord?>(null) }
    var showQuestionPackageManager by remember { mutableStateOf(false) }
    var packageManagerFeedback by remember { mutableStateOf<String?>(null) }
    var showQuestionBulkPasteDialog by remember { mutableStateOf(false) }
    var pendingQuestionPackage by remember { mutableStateOf<QuestionPackageDocument?>(null) }
    var pendingQuestionPackageSource by remember { mutableStateOf("") }
    var pendingQuestionPackageExport by remember { mutableStateOf<String?>(null) }
    var pendingQuestionPackageCsvExport by remember { mutableStateOf<String?>(null) }
    var pendingQuestionPackageXlsxExport by remember { mutableStateOf<ByteArray?>(null) }
    var isImportingQuestionPackage by remember { mutableStateOf(false) }

    var showResourceDialog by remember { mutableStateOf(false) }
    var editingResource by remember { mutableStateOf<LearningResourceRecord?>(null) }
    var showWorksheetDialog by remember { mutableStateOf(false) }
    var editingWorksheet by remember { mutableStateOf<WorksheetRecord?>(null) }

    var pendingDelete by remember { mutableStateOf<PendingEduDelete?>(null) }
    var pendingCopy by remember { mutableStateOf<PendingEduCopy?>(null) }

    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

    val questionPackagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val fileName = context.contentResolver.query(
                            uri,
                            arrayOf(OpenableColumns.DISPLAY_NAME),
                            null,
                            null,
                            null
                        )?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                        }.orEmpty().ifBlank { "بسته واردشده" }

                        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 8 * 1024 * 1024) { "حجم فایل نباید بیشتر از ۸ مگابایت باشد." }
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } ?: error("خواندن فایل انتخاب‌شده ممکن نیست.")

                        val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
                        val extension = QuestionPackageIO.detectFormat(bytes, fileName, mimeType)
                        val baseName = fileName.substringBeforeLast('.', fileName).ifBlank { "بسته واردشده" }
                        val parsed = when (extension) {
                            "json" -> QuestionPackageIO.parseJson(QuestionPackageIO.decodeUtf8Bytes(bytes), baseName)
                            "csv" -> QuestionPackageIO.parseCsv(QuestionPackageIO.decodeCsvBytes(bytes), baseName)
                            "xlsx" -> QuestionPackageIO.parseXlsx(bytes, baseName)
                            "xls" -> error("فایل‌های قدیمی با پسوند .xls پشتیبانی نمی‌شوند؛ لطفاً فایل را با فرمت .xlsx یا CSV ذخیره کنید.")
                            else -> error("فقط فایل‌های JSON، CSV و Excel با پسوند XLSX پشتیبانی می‌شوند.")
                        }
                        val document = parsed.document ?: error(
                            parsed.issues.take(5).joinToString("؛ ") { issue ->
                                if (issue.row > 0) "ردیف ${issue.row.toPersianDigits()}: ${issue.message}" else issue.message
                            }.ifBlank { "ساختار فایل معتبر نیست." }
                        )
                        document to fileName
                    }
                }
                result.onSuccess { (document, fileName) ->
                    pendingQuestionPackage = document
                    pendingQuestionPackageSource = fileName
                    feedbackMessage = null
                }.onFailure {
                    feedbackMessage = it.message ?: "خطا در خواندن بسته سؤال."
                }
            }
        }
    }

    val questionPackageExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingQuestionPackageExport
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    ?: error("ذخیره فایل ممکن نشد.")
            }.onSuccess {
                val msg = "بسته سؤال با فرمت JSON ذخیره شد."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }.onFailure {
                val msg = it.message ?: "خطا در خروجی بسته سؤال."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }
        }
        pendingQuestionPackageExport = null
    }

    val questionPackageCsvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val csv = pendingQuestionPackageCsvExport
        if (uri != null && csv != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                    ?: error("ذخیره فایل ممکن نشد.")
            }.onSuccess {
                val msg = "بسته سؤال با فرمت CSV سازگار با Excel ذخیره شد."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }.onFailure {
                val msg = it.message ?: "خطا در خروجی CSV بسته سؤال."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }
        }
        pendingQuestionPackageCsvExport = null
    }

    val questionPackageXlsxExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri: Uri? ->
        val xlsxBytes = pendingQuestionPackageXlsxExport
        if (uri != null && xlsxBytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(xlsxBytes) }
                    ?: error("ذخیره فایل ممکن نشد.")
            }.onSuccess {
                val msg = "بسته سؤال با فرمت Excel (.xlsx) ذخیره شد."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }.onFailure {
                val msg = it.message ?: "خطا در خروجی Excel بسته سؤال."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }
        }
        pendingQuestionPackageXlsxExport = null
    }

    val questionPackageXlsxTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(QuestionPackageIO.xlsxTemplateBytes())
                } ?: error("ذخیره قالب ممکن نشد.")
            }.onSuccess {
                val msg = "قالب Excel (.xlsx) ذخیره شد؛ آن را تکمیل و دوباره وارد کنید."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }.onFailure {
                val msg = it.message ?: "خطا در ذخیره قالب Excel."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }
        }
    }

    val questionPackageJsonTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(QuestionPackageIO.jsonTemplate().toByteArray(Charsets.UTF_8))
                } ?: error("ذخیره قالب ممکن نشد.")
            }.onSuccess {
                val msg = "قالب JSON ذخیره شد؛ آن را تکمیل و دوباره وارد کنید."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }.onFailure {
                val msg = it.message ?: "خطا در ذخیره قالب JSON."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }
        }
    }

    val questionPackageTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(QuestionPackageIO.csvTemplate().toByteArray(Charsets.UTF_8))
                } ?: error("ذخیره قالب ممکن نشد.")
            }.onSuccess {
                val msg = "قالب CSV ذخیره شد؛ آن را تکمیل و دوباره وارد کنید."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }.onFailure {
                val msg = it.message ?: "خطا در ذخیره قالب."
                feedbackMessage = msg
                if (showQuestionPackageManager) packageManagerFeedback = msg
            }
        }
    }

    LaunchedEffect(requestedModuleTable) {
        when (requestedModuleTable) {
            "assignments", "student_tasks" -> selectedTab = 0
            "evaluations" -> { selectedTab = 1; evalSubTab = 0 }
            "student_progress" -> { selectedTab = 1; evalSubTab = 1 }
            "reading_checks" -> { selectedTab = 1; evalSubTab = 2 }
            "lesson_plans" -> selectedTab = 2
            "exams" -> { selectedTab = 3; examSubTab = 0 }
            "questions" -> { selectedTab = 3; examSubTab = 1 }
            "learning_resources" -> { selectedTab = 4; resourceSubTab = 0 }
            "worksheets" -> { selectedTab = 4; resourceSubTab = 1 }
        }
    }

    val todayShamsi = remember { formatNumericPersianDate(newEduPersianCalendar()) }
    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val otherClasses = remember(classes, activeClass?.id) {
        classes.filter { it.id != activeClass?.id }
    }
    val students = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty()
    }
    val classSubjects: List<String> = remember(activeClass?.id, activeClass?.grade, dataVersion, localRefresh) {
        val classId = activeClass?.id
        if (classId != null) {
            val configured = teacherRepo.getClassSubjects(classId, activeClass.grade).map { it.title.trim() }
            val fromWeekly = runCatching {
                LocalClassToolsRepository(context).getAllWeeklyLessons(classId).map { it.subject.trim() }
            }.getOrDefault(emptyList())
            val fromAssignments = runCatching {
                eduRepo.getAssignments(classId).map { it.subject.trim() }
            }.getOrDefault(emptyList())
            (configured + fromWeekly + fromAssignments)
                .filter { it.isNotBlank() }
                .distinct()
                .ifEmpty { IranianElementaryCurriculum.officialSubjectsForGrade(activeClass.grade) }
        } else {
            IranianElementaryCurriculum.officialSubjectsForGrade("")
        }
    }
    val assignments = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { eduRepo.getAssignments(it.id) }.orEmpty()
    }
    val evaluations = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { eduRepo.getEvaluations(it.id) }.orEmpty()
    }
    val progressList = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { eduRepo.getStudentProgress(it.id) }.orEmpty()
    }
    val readingChecks = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { eduRepo.getReadingChecks(it.id) }.orEmpty()
    }
    val lessonPlans = remember(activeClass?.id, dataVersion, localRefresh) {
        eduRepo.getLessonPlans(activeClass?.id)
    }
    val exams = remember(activeClass?.id, dataVersion, localRefresh) {
        eduRepo.getExams(activeClass?.id)
    }
    val questions = remember(dataVersion, localRefresh) { eduRepo.getQuestions() }
    val teacherQuestionSubjects: List<String> = remember(classes, activeClass?.id, questions, dataVersion, localRefresh) {
        val toolsRepo = LocalClassToolsRepository(context)
        val orderedClasses = if (activeClass != null) {
            listOf(activeClass) + classes.filter { it.id != activeClass.id }
        } else {
            classes
        }
        val fromClasses = orderedClasses.flatMap { cls ->
            val configured = runCatching {
                teacherRepo.getClassSubjects(cls.id, cls.grade).map { it.title.trim() }
            }.getOrDefault(emptyList())
            val fromWeekly = runCatching {
                toolsRepo.getAllWeeklyLessons(cls.id).map { it.subject.trim() }
            }.getOrDefault(emptyList())
            val fromAssignments = runCatching {
                eduRepo.getAssignments(cls.id).map { it.subject.trim() }
            }.getOrDefault(emptyList())
            configured + fromWeekly + fromAssignments
        }
        val fromQuestions = questions.map { it.subject.trim() }
        (fromClasses + fromQuestions)
            .filter { it.isNotBlank() }
            .distinct()
    }
    val questionPackages = remember(dataVersion, localRefresh) { eduRepo.getQuestionPackages() }
    val packageQuestionIds = remember(questionPackages, dataVersion, localRefresh) {
        questionPackages.associate { pack ->
            pack.id to eduRepo.getQuestionsForPackage(pack.id).map { it.id }.toSet()
        }
    }
    val resources = remember(dataVersion, localRefresh) { eduRepo.getLearningResources() }
    val worksheets = remember(dataVersion, localRefresh) { eduRepo.getWorksheets() }

    val refreshAll: () -> Unit = {
        localRefresh++
        onDataChanged()
    }

    LazyColumn(
        modifier = modifier.background(MoalemYarGradients.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CompactClassSelectorStrip(
                classes = classes,
                activeClass = activeClass,
                onSelectClass = { cls ->
                    onSelectClass(cls.id)
                    feedbackMessage = null
                },
                onEmptyClick = onOpenMyClass
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenContentStudio)
                    .testTag("edu_studio_banner_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(MoalemYarColors.Gold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("استودیو تولید محتوای آموزشی پیشرفته", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Text("ساخت کاربرگ، تمرین ریاضی، فلش‌کارت، دیکته، پوستر و جدول با خروجی PDF حرفه‌ای", color = MoalemYarColors.Ivory.copy(alpha = 0.85f), fontSize = 10.5.sp)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModernKpiTile(
                    title = "تکلیف باز",
                    value = assignments.count { it.status == "open" }.toString(),
                    iconRes = R.drawable.assignments,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0; assignmentFilter = "باز"; searchQuery = "" }
                )
                ModernKpiTile(
                    title = "ارزشیابی",
                    value = evaluations.size.toString(),
                    iconRes = R.drawable.evaluation,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 1; evalSubTab = 0; searchQuery = "" }
                )
                ModernKpiTile(
                    title = "طرح درس",
                    value = lessonPlans.size.toString(),
                    iconRes = R.drawable.lesson_plan,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 2; searchQuery = "" }
                )
                ModernKpiTile(
                    title = "آزمون/سؤال",
                    value = "${exams.size}/${questions.size}",
                    iconRes = R.drawable.exams,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3; examSubTab = 0; searchQuery = "" }
                )
            }
        }

        item {
            ModernTabBar(
                tabs = listOf(
                    ModernTabItem(0, "تکالیف", Icons.Default.Assignment),
                    ModernTabItem(1, "ارزشیابی", Icons.Default.FactCheck),
                    ModernTabItem(2, "طرح درس", Icons.Default.MenuBook),
                    ModernTabItem(3, "آزمون", Icons.Default.Quiz),
                    ModernTabItem(4, "منابع", Icons.Default.AutoStories)
                ),
                selectedTab = selectedTab,
                tagPrefix = "edu_tab",
                onSelectTab = {
                    selectedTab = it
                    searchQuery = ""
                    feedbackMessage = null
                }
            )
        }

        feedbackMessage?.let { msg ->
            item { ModernFeedbackBanner(msg, onDismiss = { feedbackMessage = null }) }
        }

        when (selectedTab) {
            0 -> assignmentsTabItems(
                activeClass = activeClass,
                todayShamsi = todayShamsi,
                studentCount = students.size,
                canDuplicateToOtherClass = otherClasses.isNotEmpty(),
                assignments = assignments,
                filterStatus = assignmentFilter,
                subjectFilter = assignmentSubjectFilter,
                searchQuery = searchQuery,
                onFilterChange = { assignmentFilter = it },
                onSubjectFilterChange = { assignmentSubjectFilter = it },
                onSearchChange = { searchQuery = it },
                onOpenMyClass = onOpenMyClass,
                onNewAssignment = {
                    editingAssignment = null
                    showAssignmentDialog = true
                },
                onTrackSubmission = { trackingAssignment = it },
                onShareAssignment = { item ->
                    val text = buildString {
                        appendLine("تکلیف درسی${activeClass?.let { " - کلاس ${it.title}" }.orEmpty()}")
                        appendLine("عنوان: ${item.title}")
                        if (item.subject.isNotBlank()) appendLine("درس: ${item.subject}")
                        if (item.dueDateShamsi.isNotBlank()) appendLine("موعد تحویل: ${item.dueDateShamsi.toPersianDigits()}")
                        if (item.description.isNotBlank()) {
                            appendLine()
                            appendLine(item.description)
                        }
                    }
                    TeacherPdfAndShareUtils.sharePlainText(context, item.title, text)
                },
                onDuplicateAssignment = { item -> pendingCopy = PendingEduCopy.Assignment(item) },
                onToggleStatus = { item ->
                    val nextStatus = if (item.status == "open") "closed" else "open"
                    eduRepo.setAssignmentStatus(item.id, nextStatus)
                    feedbackMessage = if (nextStatus == "closed") "تکلیف «${item.title}» بسته شد." else "تکلیف «${item.title}» دوباره باز شد."
                    refreshAll()
                },
                onEditAssignment = { item ->
                    editingAssignment = item
                    showAssignmentDialog = true
                },
                onDeleteAssignment = { item -> pendingDelete = PendingEduDelete.Assignment(item) }
            )

            1 -> evaluationsAndProgressTabItems(
                activeClass = activeClass,
                subTab = evalSubTab,
                evaluations = evaluations,
                progressList = progressList,
                readingChecks = readingChecks,
                levelFilter = evalLevelFilter,
                subjectFilter = evalSubjectFilter,
                searchQuery = searchQuery,
                onSelectSubTab = { evalSubTab = it; searchQuery = "" },
                onLevelFilterChange = { evalLevelFilter = it },
                onSubjectFilterChange = { evalSubjectFilter = it },
                onSearchChange = { searchQuery = it },
                onOpenMyClass = onOpenMyClass,
                onBatchEvalClick = { showBatchEvalDialog = true },
                onSingleEvalClick = { editingEvaluation = null; showSingleEvalDialog = true },
                onEditEvalClick = { editingEvaluation = it; showSingleEvalDialog = true },
                onDeleteEvalClick = { ev -> pendingDelete = PendingEduDelete.Evaluation(ev) },
                onAddProgressClick = { editingProgress = null; showProgressDialog = true },
                onEditProgressClick = { editingProgress = it; showProgressDialog = true },
                onDeleteProgressClick = { pr -> pendingDelete = PendingEduDelete.Progress(pr) },
                onAddReadingCheck = { editingReadingCheck = null; showReadingDialog = true },
                onEditReadingCheck = { editingReadingCheck = it; showReadingDialog = true },
                onDeleteReadingCheck = { rc -> pendingDelete = PendingEduDelete.Reading(rc) }
            )

            2 -> lessonPlansTabItems(
                plans = lessonPlans,
                subjectFilter = planSubjectFilter,
                searchQuery = searchQuery,
                canDuplicateToOtherClass = otherClasses.isNotEmpty(),
                onSubjectFilterChange = { planSubjectFilter = it },
                onSearchChange = { searchQuery = it },
                onAddPlan = { editingLessonPlan = null; showLessonPlanDialog = true },
                onEditPlan = { editingLessonPlan = it; showLessonPlanDialog = true },
                onSharePlan = { plan ->
                    val body = buildString {
                        appendLine("طرح درس: ${plan.title}")
                        if (plan.subject.isNotBlank()) appendLine("درس: ${plan.subject}")
                        if (plan.lessonDateShamsi.isNotBlank()) appendLine("تاریخ: ${plan.lessonDateShamsi.toPersianDigits()}")
                        if (plan.objectives.isNotBlank()) appendLine("اهداف آموزشی:\n${plan.objectives}")
                        if (plan.steps.isNotBlank()) appendLine("مراحل تدریس:\n${plan.steps}")
                        if (plan.materials.isNotBlank()) appendLine("وسایل مورد نیاز:\n${plan.materials}")
                    }
                    TeacherPdfAndShareUtils.sharePlainText(context, plan.title, body)
                },
                onExportPlanPdf = { plan ->
                    val featureRepo = LocalFeatureRepository(context)
                    val savedSchool = featureRepo.getPreference("teacher_school").ifBlank {
                        context.getSharedPreferences("exam_pdf_settings", android.content.Context.MODE_PRIVATE)
                            .getString("school_name", "").orEmpty()
                    }
                    val savedTeacher = featureRepo.getPreference("teacher_name")
                    val allClasses = teacherRepo.getClasses()
                    val planClass = allClasses.firstOrNull { it.id == plan.classId }
                        ?: allClasses.firstOrNull { it.id == selectedClassId }
                        ?: allClasses.firstOrNull()
                    val sections = buildList {
                        if (plan.objectives.isNotBlank()) add("اهداف آموزشی" to plan.objectives)
                        if (plan.steps.isNotBlank()) add("مراحل تدریس و فعالیت‌های یاددهی-یادگیری" to plan.steps)
                        if (plan.materials.isNotBlank()) add("وسایل و امکانات مورد نیاز" to plan.materials)
                    }.ifEmpty { listOf("شرح طرح درس" to "محتوایی ثبت نشده است.") }
                    pendingPdfPreview = PdfPreviewRequest(
                        title = "طرح درس: ${plan.title}",
                        suggestedFileName = "طرح_درس_${plan.title}.pdf",
                        badgeText = "طرح درس",
                        successMessage = "طرح درس با فرمت PDF ذخیره شد."
                    ) { ctx, uri ->
                        TeacherPdfAndShareUtils.exportStructuredPdf(
                            context = ctx,
                            destination = uri,
                            title = "طرح درس: ${plan.title}",
                            subtitle = listOfNotNull(
                                plan.subject.ifBlank { null },
                                planClass?.grade?.takeIf { it.isNotBlank() }?.let { "پایه $it" }
                            ).joinToString(" • "),
                            sections = sections,
                            schoolName = savedSchool,
                            gradeLabel = planClass?.grade.orEmpty(),
                            classTitle = planClass?.title.orEmpty(),
                            subjectLabel = plan.subject,
                            dateShamsi = plan.lessonDateShamsi,
                            teacherName = savedTeacher,
                            documentTypeLabel = "برگه رسمی طرح درس",
                            includeSignatureRow = true
                        )
                    }
                },
                onDuplicatePlan = { plan -> pendingCopy = PendingEduCopy.Plan(plan) },
                onDeletePlan = { plan -> pendingDelete = PendingEduDelete.Plan(plan) }
            )

            3 -> examsAndQuestionsTabItems(
                subTab = examSubTab,
                exams = exams,
                questions = questions,
                questionPackages = questionPackages,
                packageQuestionIds = packageQuestionIds,
                selectedPackageFilterId = questionPackageFilterId,
                questionTypeFilter = questionTypeFilter,
                questionSubjectFilter = questionSubjectFilter,
                canDuplicateToOtherClass = otherClasses.isNotEmpty(),
                searchQuery = searchQuery,
                onSelectSubTab = { examSubTab = it; searchQuery = "" },
                onQuestionTypeFilterChange = { questionTypeFilter = it },
                onQuestionSubjectFilterChange = { questionSubjectFilter = it },
                onPackageFilterChange = { questionPackageFilterId = it },
                onSearchChange = { searchQuery = it },
                onAddExam = { editingExam = null; showExamDialog = true },
                onPreviewExam = { previewingExam = it },
                onOpenExamResults = { resultsExam = it },
                onDuplicateExam = { exam -> pendingCopy = PendingEduCopy.Exam(exam) },
                onEditExam = { editingExam = it; showExamDialog = true },
                onDeleteExam = { exam -> pendingDelete = PendingEduDelete.Exam(exam) },
                onAddQuestion = { editingQuestion = null; showQuestionDialog = true },
                onImportQuestionPackage = { questionPackagePicker.launch(arrayOf("*/*")) },
                onBulkPasteQuestions = { showQuestionBulkPasteDialog = true },
                onManageQuestionPackages = {
                    packageManagerFeedback = null
                    showQuestionPackageManager = true
                },
                onEditQuestion = { editingQuestion = it; showQuestionDialog = true },
                onDeleteQuestion = { q -> pendingDelete = PendingEduDelete.Question(q) }
            )

            else -> resourcesAndWorksheetsTabItems(
                subTab = resourceSubTab,
                resources = resources,
                worksheets = worksheets,
                resourceTypeFilter = resourceTypeFilter,
                searchQuery = searchQuery,
                onSelectSubTab = { resourceSubTab = it; searchQuery = "" },
                onResourceFilterChange = { resourceTypeFilter = it },
                onSearchChange = { searchQuery = it },
                onAddResource = { editingResource = null; showResourceDialog = true },
                onOpenResourceLink = { res ->
                    val normalizedUrl = normalizeWebResourceUrl(res.uri)
                    if (normalizedUrl != null) {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl))
                            context.startActivity(intent)
                        }.onFailure {
                            feedbackMessage = "برنامه‌ای برای باز کردن این لینک یافت نشد."
                        }
                    } else {
                        feedbackMessage = "نشانی واردشده یک لینک وب معتبر نیست."
                    }
                },
                onCopyResourceLink = { res ->
                    feedbackMessage = "نشانی منبع «${res.title}» کپی شد."
                },
                onEditResource = { editingResource = it; showResourceDialog = true },
                onShareResource = { res ->
                    val typeLabel = when (res.resourceType) {
                        "link" -> "لینک"
                        "book" -> "کتاب/جزوه"
                        "media" -> "رسانه"
                        else -> "یادداشت"
                    }
                    val text = buildString {
                        appendLine(res.title)
                        appendLine("نوع: $typeLabel")
                        if (res.subject.isNotBlank()) appendLine("درس: ${res.subject}")
                        if (res.grade.isNotBlank()) appendLine("پایه: ${res.grade}")
                        if (res.uri.isNotBlank()) appendLine("نشانی: ${res.uri}")
                        if (res.description.isNotBlank()) appendLine(res.description)
                    }
                    TeacherPdfAndShareUtils.sharePlainText(context, res.title, text)
                },
                onDeleteResource = { res -> pendingDelete = PendingEduDelete.Resource(res) },
                onAddWorksheet = { editingWorksheet = null; showWorksheetDialog = true },
                onEditWorksheet = { editingWorksheet = it; showWorksheetDialog = true },
                onExportWorksheetPdf = { sheet ->
                    val safeName = sheet.title
                        .replace(Regex("[^\\p{L}\\p{N} _-]"), "")
                        .trim()
                        .take(60)
                        .ifBlank { "کاربرگ" }
                    val featureRepo = LocalFeatureRepository(context)
                    val savedSchool = featureRepo.getPreference("teacher_school").ifBlank {
                        context.getSharedPreferences("exam_pdf_settings", android.content.Context.MODE_PRIVATE)
                            .getString("school_name", "").orEmpty()
                    }
                    val savedTeacher = featureRepo.getPreference("teacher_name")
                    val activeCls = teacherRepo.getClasses().let { list ->
                        list.firstOrNull { it.id == selectedClassId } ?: list.firstOrNull()
                    }
                    pendingPdfPreview = PdfPreviewRequest(
                        title = sheet.title,
                        suggestedFileName = "$safeName.pdf",
                        badgeText = "کاربرگ آموزشی",
                        successMessage = "کاربرگ با فرمت PDF ذخیره شد."
                    ) { ctx, uri ->
                        TeacherPdfAndShareUtils.exportStructuredPdf(
                            context = ctx,
                            destination = uri,
                            title = sheet.title,
                            subtitle = listOfNotNull(sheet.subject.ifBlank { null }, sheet.grade.ifBlank { null }).joinToString(" • "),
                            sections = listOf("محتوای کاربرگ" to sheet.body),
                            schoolName = savedSchool,
                            gradeLabel = sheet.grade.ifBlank { activeCls?.grade.orEmpty() },
                            classTitle = activeCls?.title.orEmpty(),
                            subjectLabel = sheet.subject,
                            teacherName = savedTeacher,
                            documentTypeLabel = "کاربرگ آموزشی",
                            includeSignatureRow = false
                        )
                    }
                },
                onShareWorksheet = { sheet ->
                    val text = buildString {
                        appendLine(sheet.title)
                        val meta = listOfNotNull(
                            sheet.subject.ifBlank { null },
                            sheet.grade.ifBlank { null }
                        ).joinToString(" • ")
                        if (meta.isNotBlank()) appendLine(meta)
                        if (sheet.body.isNotBlank()) {
                            appendLine()
                            append(sheet.body)
                        }
                    }
                    TeacherPdfAndShareUtils.sharePlainText(context, sheet.title, text)
                },
                onDeleteWorksheet = { sheet -> pendingDelete = PendingEduDelete.Worksheet(sheet) }
            )
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("تأیید حذف", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
            text = { Text("آیا از حذف ${target.label} مطمئن هستید؟ این عملیات قابل بازگشت نیست.", fontSize = 12.5.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is PendingEduDelete.Assignment -> eduRepo.deleteAssignment(target.item.id)
                            is PendingEduDelete.Evaluation -> eduRepo.deleteEvaluation(target.item.id)
                            is PendingEduDelete.Progress -> eduRepo.deleteStudentProgress(target.item.id)
                            is PendingEduDelete.Reading -> eduRepo.deleteReadingCheck(target.item.id)
                            is PendingEduDelete.Plan -> eduRepo.deleteLessonPlan(target.item.id)
                            is PendingEduDelete.Exam -> eduRepo.deleteExam(target.item.id)
                            is PendingEduDelete.Question -> eduRepo.deleteQuestion(target.item.id)
                            is PendingEduDelete.Resource -> eduRepo.deleteLearningResource(target.item.id)
                            is PendingEduDelete.Worksheet -> eduRepo.deleteWorksheet(target.item.id)
                        }
                        feedbackMessage = "${target.label} حذف شد."
                        pendingDelete = null
                        refreshAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = MoalemYarColors.OnDark)
                ) { Text("حذف", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }

    pendingCopy?.let { target ->
        CopyToClassDialog(
            title = target.title,
            targetClasses = otherClasses,
            onDismiss = { pendingCopy = null },
            onSelectClass = { cls ->
                when (target) {
                    is PendingEduCopy.Assignment -> eduRepo.duplicateAssignmentToClass(target.item, cls.id)
                    is PendingEduCopy.Plan -> eduRepo.duplicateLessonPlanToClass(target.item, cls.id)
                    is PendingEduCopy.Exam -> eduRepo.duplicateExamToClass(target.item, cls.id)
                }
                feedbackMessage = "${target.title} با موفقیت به کلاس «${cls.title}» انجام شد."
                pendingCopy = null
                refreshAll()
            }
        )
    }

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = { feedbackMessage = it }
        )
    }

    if (showAssignmentDialog && activeClass != null) {
        AssignmentFormDialog(
            existing = editingAssignment,
            defaultDateShamsi = todayShamsi,
            subjectSuggestions = classSubjects,
            onDismiss = { showAssignmentDialog = false },
            onSave = { title, subject, desc, due, status ->
                val target = editingAssignment
                if (target == null) {
                    eduRepo.addAssignment(activeClass.id, title, subject, desc, due)
                    if (subject.isNotBlank()) {
                        runCatching { teacherRepo.addClassSubject(activeClass.id, subject.trim(), isCustom = true) }
                    }
                    feedbackMessage = "تکلیف «$title» ثبت شد."
                } else {
                    eduRepo.updateAssignment(target.id, title, subject, desc, due, status)
                    if (subject.isNotBlank()) {
                        runCatching { teacherRepo.addClassSubject(activeClass.id, subject.trim(), isCustom = true) }
                    }
                    feedbackMessage = "تکلیف «$title» به‌روزرسانی شد."
                }
                showAssignmentDialog = false
                refreshAll()
            }
        )
    }

    val currentTracking = trackingAssignment
    if (currentTracking != null && activeClass != null) {
        val tasksMap = remember(currentTracking.id, localRefresh, dataVersion) {
            eduRepo.getStudentTasksForAssignment(currentTracking.id)
        }
        AssignmentChecklistDialog(
            assignment = currentTracking,
            classTitle = activeClass.title,
            students = students,
            tasksMap = tasksMap,
            onSetStudentTask = { studentId, status ->
                eduRepo.upsertStudentTask(studentId, currentTracking.id, status)
                refreshAll()
                trackingAssignment = eduRepo.getAssignments(activeClass.id).firstOrNull { it.id == currentTracking.id }
            },
            onSaveStudentTaskMeta = { studentId, status, feedback, score ->
                eduRepo.upsertStudentTask(studentId, currentTracking.id, status, feedback, score, updateMeta = true)
                refreshAll()
                trackingAssignment = eduRepo.getAssignments(activeClass.id).firstOrNull { it.id == currentTracking.id }
                feedbackMessage = "بازخورد تکلیف ذخیره شد."
            },
            onMarkAllSubmitted = {
                eduRepo.markAllStudentsTaskStatus(activeClass.id, currentTracking.id, "submitted")
                refreshAll()
                trackingAssignment = eduRepo.getAssignments(activeClass.id).firstOrNull { it.id == currentTracking.id }
                feedbackMessage = "تحویل تکلیف برای همه دانش‌آموزان ثبت شد."
            },
            onMarkAllChecked = {
                eduRepo.markAllStudentsTaskStatus(activeClass.id, currentTracking.id, "checked")
                refreshAll()
                trackingAssignment = eduRepo.getAssignments(activeClass.id).firstOrNull { it.id == currentTracking.id }
                feedbackMessage = "تکلیف همه دانش‌آموزان بررسی‌شده ثبت شد."
            },
            onDismiss = { trackingAssignment = null }
        )
    }

    if (showSingleEvalDialog && activeClass != null) {
        SingleEvaluationDialog(
            existing = editingEvaluation,
            students = students,
            defaultDateShamsi = todayShamsi,
            subjectSuggestions = classSubjects,
            onDismiss = { showSingleEvalDialog = false },
            onSave = { studentId, subject, criterion, level, date, fb ->
                val target = editingEvaluation
                if (target == null) {
                    eduRepo.addEvaluation(studentId, activeClass.id, date, subject, criterion, level, fb)
                    feedbackMessage = "ارزشیابی توصیفی ثبت شد."
                } else {
                    eduRepo.updateEvaluation(target.id, date, subject, criterion, level, fb)
                    feedbackMessage = "ارزشیابی به‌روزرسانی شد."
                }
                showSingleEvalDialog = false
                refreshAll()
            }
        )
    }

    if (showBatchEvalDialog && activeClass != null) {
        BatchClassEvaluationDialog(
            classTitle = activeClass.title,
            students = students,
            defaultDateShamsi = todayShamsi,
            subjectSuggestions = classSubjects,
            onDismiss = { showBatchEvalDialog = false },
            onSaveBatch = { subject, criterion, date, levels ->
                val count = eduRepo.addBatchEvaluations(activeClass.id, date, subject, criterion, levels)
                showBatchEvalDialog = false
                refreshAll()
                feedbackMessage = "ارزشیابی «$criterion» برای ${count.toPersianDigits()} دانش‌آموز ثبت شد."
            }
        )
    }

    if (showProgressDialog) {
        SkillProgressDialog(
            existing = editingProgress,
            students = students,
            subjectSuggestions = classSubjects,
            onDismiss = { showProgressDialog = false },
            onSave = { studentId, subject, skill, progress, note ->
                eduRepo.saveStudentProgress(editingProgress?.id, studentId, subject, skill, progress, note)
                showProgressDialog = false
                refreshAll()
                feedbackMessage = "روند پیشرفت مهارت ذخیره شد."
            }
        )
    }

    if (showLessonPlanDialog) {
        LessonPlanFormDialog(
            existing = editingLessonPlan,
            defaultDateShamsi = todayShamsi,
            subjectSuggestions = classSubjects,
            onDismiss = { showLessonPlanDialog = false },
            onSave = { title, subject, date, objectives, steps, materials ->
                eduRepo.saveLessonPlan(editingLessonPlan?.id, activeClass?.id, title, subject, date, objectives, steps, materials)
                showLessonPlanDialog = false
                refreshAll()
                feedbackMessage = "طرح درس «$title» ذخیره شد."
            }
        )
    }

    if (showQuestionDialog) {
        QuestionFormDialog(
            existing = editingQuestion,
            subjectSuggestions = teacherQuestionSubjects,
            onDismiss = { showQuestionDialog = false },
            onSave = { subject, grade, q, type, options, ans, score, difficulty, topic ->
                eduRepo.saveQuestion(editingQuestion?.id, subject, grade, q, type, options, ans, score, difficulty, topic)
                showQuestionDialog = false
                refreshAll()
                feedbackMessage = "سؤال در بانک سؤال ذخیره شد."
            }
        )
    }

    if (showQuestionBulkPasteDialog) {
        QuestionBulkPasteDialog(
            defaultSubjectOptions = classSubjects,
            initialGrade = activeClass?.grade.orEmpty(),
            onDismiss = { showQuestionBulkPasteDialog = false },
            onPrepare = { document ->
                pendingQuestionPackage = document
                pendingQuestionPackageSource = "ورود متن گروهی"
                showQuestionBulkPasteDialog = false
            }
        )
    }

    pendingQuestionPackage?.let { document ->
        QuestionPackagePreviewDialog(
            document = document,
            sourceFile = pendingQuestionPackageSource,
            isImporting = isImportingQuestionPackage,
            onDismiss = {
                if (!isImportingQuestionPackage) {
                    pendingQuestionPackage = null
                    pendingQuestionPackageSource = ""
                }
            },
            onImport = {
                if (!isImportingQuestionPackage) {
                    isImportingQuestionPackage = true
                    val sourceName = pendingQuestionPackageSource
                    scope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                eduRepo.importQuestionPackage(document, sourceName)
                            }
                        }
                        isImportingQuestionPackage = false
                        result.onSuccess { summary ->
                            pendingQuestionPackage = null
                            pendingQuestionPackageSource = ""
                            refreshAll()
                            val parts = buildList {
                                add("${summary.addedQuestions.toPersianDigits()} سؤال جدید")
                                if (summary.linkedExistingQuestions > 0) {
                                    add("${summary.linkedExistingQuestions.toPersianDigits()} سؤال موجود")
                                }
                                if (summary.duplicateInFile > 0) {
                                    add("${summary.duplicateInFile.toPersianDigits()} مورد تکراری در فایل نادیده گرفته شد")
                                }
                            }
                            feedbackMessage = "بسته ثبت شد (جمع ${summary.totalQuestions.toPersianDigits()} سؤال): ${parts.joinToString(" • ")}"
                        }.onFailure {
                            feedbackMessage = it.message ?: "ثبت بسته سؤال انجام نشد."
                        }
                    }
                }
            }
        )
    }

    if (showQuestionPackageManager) {
        val packages = remember(showQuestionPackageManager, localRefresh, dataVersion) { eduRepo.getQuestionPackages() }
        QuestionPackageManagerDialog(
            packages = packages,
            subjectSuggestions = classSubjects,
            feedbackMessage = packageManagerFeedback,
            onDismissFeedback = { packageManagerFeedback = null },
            onDismiss = {
                packageManagerFeedback = null
                showQuestionPackageManager = false
            },
            onViewPackage = { pack ->
                questionPackageFilterId = pack.id
                packageManagerFeedback = null
                showQuestionPackageManager = false
                selectedTab = 3
                examSubTab = 1
            },
            onRenamePackage = { pack, newTitle, newSubject, newGrade ->
                val ok = eduRepo.renameQuestionPackage(pack.id, newTitle, newSubject, newGrade)
                if (ok) {
                    refreshAll()
                    packageManagerFeedback = "مشخصات بسته «$newTitle» به‌روزرسانی شد."
                } else {
                    packageManagerFeedback = "ویرایش نام بسته انجام نشد."
                }
            },
            onExportXlsx = { pack ->
                val xlsx = eduRepo.exportQuestionPackageXlsx(pack.id)
                if (xlsx == null) {
                    packageManagerFeedback = "این بسته سؤال خالی است و قابل خروجی گرفتن نیست."
                } else {
                    pendingQuestionPackageXlsxExport = xlsx
                    val safeName = pack.title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").take(50).ifBlank { "بسته_سؤال" }
                    questionPackageXlsxExportLauncher.launch("$safeName.xlsx")
                }
            },
            onExportJson = { pack ->
                val json = eduRepo.exportQuestionPackageJson(pack.id)
                if (json == null) {
                    packageManagerFeedback = "این بسته سؤال خالی است و قابل خروجی گرفتن نیست."
                } else {
                    pendingQuestionPackageExport = json
                    val safeName = pack.title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").take(50).ifBlank { "بسته_سؤال" }
                    questionPackageExportLauncher.launch("$safeName.json")
                }
            },
            onExportCsv = { pack ->
                val csv = eduRepo.exportQuestionPackageCsv(pack.id)
                if (csv == null) {
                    packageManagerFeedback = "این بسته سؤال خالی است و قابل خروجی گرفتن نیست."
                } else {
                    pendingQuestionPackageCsvExport = csv
                    val safeName = pack.title.replace(Regex("[^\\p{L}\\p{N} _-]"), "").take(50).ifBlank { "بسته_سؤال" }
                    questionPackageCsvExportLauncher.launch("$safeName.csv")
                }
            },
            onDeleteOnlyPackage = { pack ->
                eduRepo.deleteQuestionPackage(pack.id)
                if (questionPackageFilterId == pack.id) {
                    questionPackageFilterId = null
                }
                refreshAll()
                packageManagerFeedback = "اطلاعات بسته حذف شد؛ سؤال‌های بانک باقی ماندند."
            },
            onDeletePackageWithQuestions = { pack ->
                val removedCount = eduRepo.deleteQuestionPackageWithQuestions(pack.id)
                if (questionPackageFilterId == pack.id) {
                    questionPackageFilterId = null
                }
                refreshAll()
                packageManagerFeedback = "بسته همراه با ${removedCount.toPersianDigits()} سؤال اختصاصی آن حذف شد."
            },
            onDownloadXlsxTemplate = {
                questionPackageXlsxTemplateLauncher.launch("قالب_بانک_سؤال.xlsx")
            },
            onDownloadCsvTemplate = {
                questionPackageTemplateLauncher.launch("قالب_بانک_سؤال.csv")
            },
            onDownloadJsonTemplate = {
                questionPackageJsonTemplateLauncher.launch("قالب_بانک_سؤال.json")
            }
        )
    }

    if (showExamDialog) {
        val initialLinks = remember(editingExam?.id, localRefresh) {
            editingExam?.let { eduRepo.getExamQuestions(it.id) }.orEmpty()
        }
        val initialIds = initialLinks.map { it.questionId }.filterNotNull()
        val initialScores = initialLinks.mapNotNull { link -> link.questionId?.let { it to link.score } }.toMap()
        ExamBuilderDialog(
            existing = editingExam,
            initialSelectedQuestionIds = initialIds,
            initialQuestionScores = initialScores,
            allQuestions = questions,
            questionPackages = questionPackages,
            packageQuestionIds = packageQuestionIds,
            defaultDateShamsi = todayShamsi,
            subjectSuggestions = classSubjects,
            onDismiss = { showExamDialog = false },
            onSave = { title, subject, date, dur, inst, picked ->
                eduRepo.saveExamWithQuestions(editingExam?.id, activeClass?.id, title, subject, date, dur, inst, picked)
                showExamDialog = false
                refreshAll()
                feedbackMessage = "آزمون «$title» با ${picked.size.toPersianDigits()} سؤال ذخیره شد."
            }
        )
    }

    val currentPreviewExam = previewingExam
    if (currentPreviewExam != null) {
        val examQs = remember(currentPreviewExam.id, localRefresh) {
            eduRepo.getExamQuestionDetails(currentPreviewExam.id)
        }
        ExamPreviewDialog(
            exam = currentPreviewExam,
            questions = examQs,
            classTitle = activeClass?.title ?: "همه کلاس‌ها",
            onDismiss = { previewingExam = null },
            onExportedMessage = { msg -> feedbackMessage = msg }
        )
    }

    val currentResultsExam = resultsExam
    if (currentResultsExam != null) {
        val examResults = remember(currentResultsExam.id, localRefresh, dataVersion) {
            eduRepo.getExamResults(currentResultsExam.id)
        }
        ExamResultsDialog(
            exam = currentResultsExam,
            students = students,
            results = examResults,
            onSaveStudentResult = { stuId, score, level, note ->
                eduRepo.upsertExamResult(currentResultsExam.id, stuId, score, level, note)
                refreshAll()
                feedbackMessage = "نتیجه آزمون ثبت شد."
            },
            onDismiss = { resultsExam = null }
        )
    }

    if (showReadingDialog && activeClass != null) {
        ReadingCheckDialog(
            existing = editingReadingCheck,
            students = students,
            defaultDateShamsi = todayShamsi,
            onDismiss = { showReadingDialog = false; editingReadingCheck = null },
            onSave = { studentId, date, title, words, secs, note ->
                val target = editingReadingCheck
                if (target == null) {
                    eduRepo.addReadingCheck(activeClass.id, studentId, date, title, words, secs, note)
                    feedbackMessage = "سنجش روان‌خوانی با سرعت قرائت ثبت شد."
                } else {
                    eduRepo.updateReadingCheck(target.id, studentId, date, title, words, secs, note)
                    feedbackMessage = "سنجش روان‌خوانی به‌روزرسانی شد."
                }
                showReadingDialog = false
                editingReadingCheck = null
                refreshAll()
            }
        )
    }

    if (showResourceDialog) {
        ResourceFormDialog(
            existing = editingResource,
            subjectSuggestions = classSubjects,
            initialGrade = activeClass?.grade.orEmpty(),
            onDismiss = { showResourceDialog = false },
            onSave = { title, subject, grade, type, uri, desc ->
                eduRepo.saveLearningResource(editingResource?.id, title, subject, grade, type, uri, desc)
                showResourceDialog = false
                refreshAll()
                feedbackMessage = "منبع «$title» ذخیره شد."
            }
        )
    }

    if (showWorksheetDialog) {
        WorksheetFormDialog(
            existing = editingWorksheet,
            subjectSuggestions = classSubjects,
            initialGrade = activeClass?.grade.orEmpty(),
            onDismiss = { showWorksheetDialog = false },
            onSave = { title, subject, grade, body ->
                eduRepo.saveWorksheet(editingWorksheet?.id, title, subject, grade, body)
                showWorksheetDialog = false
                refreshAll()
                feedbackMessage = "کاربرگ «$title» ذخیره شد."
            }
        )
    }
}

@Composable
private fun CopyToClassDialog(
    title: String,
    targetClasses: List<LocalClass>,
    onDismiss: () -> Unit,
    onSelectClass: (LocalClass) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("کلاس مقصد را انتخاب کنید:", fontSize = 12.sp, color = MoalemYarColors.Ivory.copy(alpha = 0.85f))
                targetClasses.forEach { cls ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Forest)
                            .clickable { onSelectClass(cls) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                        Column {
                            Text(cls.title, color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            val meta = listOfNotNull(cls.grade.ifBlank { null }, "\u2066${cls.schoolYear.toPersianDigits()}\u2069".ifBlank { null }).joinToString(" • ")
                            if (meta.isNotBlank()) Text(meta, color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
