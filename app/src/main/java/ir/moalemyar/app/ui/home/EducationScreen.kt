package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.EvaluationRecord
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LearningResourceRecord
import ir.moalemyar.app.data.local.LessonPlanRecord
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.QuestionRecord
import ir.moalemyar.app.data.local.StudentProgressRecord
import ir.moalemyar.app.data.local.WorksheetRecord
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

private fun newEduPersianCalendar(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

@Composable
fun EducationScreen(
    selectedClassId: Long?,
    onSelectClass: (Long) -> Unit,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    requestedModuleTable: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val eduRepo = remember { LocalEducationRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var evalSubTab by remember { mutableIntStateOf(0) }
    var examSubTab by remember { mutableIntStateOf(0) }
    var resourceSubTab by remember { mutableIntStateOf(0) }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    var assignmentFilter by remember { mutableStateOf("همه") }
    var evalLevelFilter by remember { mutableStateOf("همه") }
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

    var showLessonPlanDialog by remember { mutableStateOf(false) }
    var editingLessonPlan by remember { mutableStateOf<LessonPlanRecord?>(null) }

    var showExamDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamRecord?>(null) }
    var previewingExam by remember { mutableStateOf<ExamRecord?>(null) }
    var resultsExam by remember { mutableStateOf<ExamRecord?>(null) }
    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<QuestionRecord?>(null) }

    var showResourceDialog by remember { mutableStateOf(false) }
    var editingResource by remember { mutableStateOf<LearningResourceRecord?>(null) }
    var showWorksheetDialog by remember { mutableStateOf(false) }
    var editingWorksheet by remember { mutableStateOf<WorksheetRecord?>(null) }
    var pendingPdfWorksheet by remember { mutableStateOf<WorksheetRecord?>(null) }

    val worksheetPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        val sheet = pendingPdfWorksheet
        if (uri != null && sheet != null) {
            runCatching {
                TeacherPdfAndShareUtils.exportStructuredPdf(
                    context = context,
                    destination = uri,
                    title = sheet.title,
                    subtitle = listOfNotNull(sheet.subject.ifBlank { null }, sheet.grade.ifBlank { null }).joinToString(" • "),
                    sections = listOf("محتوای کاربرگ" to sheet.body)
                )
            }.onSuccess { feedbackMessage = "کاربرگ با فرمت PDF ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "خطا در ذخیره PDF." }
        }
        pendingPdfWorksheet = null
    }

    LaunchedEffect(requestedModuleTable) {
        when (requestedModuleTable) {
            "assignments", "student_tasks" -> selectedTab = 0
            "evaluations" -> { selectedTab = 1; evalSubTab = 0 }
            "student_progress" -> { selectedTab = 1; evalSubTab = 1 }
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
    val students = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty()
    }
    val classSubjects = remember(activeClass?.id, activeClass?.grade, dataVersion, localRefresh) {
        activeClass?.let { cls -> teacherRepo.getClassSubjects(cls.id, cls.grade).map { it.title } }
            ?.ifEmpty { ELEMENTARY_SUBJECTS } ?: ELEMENTARY_SUBJECTS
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
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModernKpiTile(
                    title = "تکلیف باز",
                    value = assignments.count { it.status == "open" }.toString(),
                    iconRes = R.drawable.assignments,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0 }
                )
                ModernKpiTile(
                    title = "ارزشیابی",
                    value = evaluations.size.toString(),
                    iconRes = R.drawable.evaluation,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 1 }
                )
                ModernKpiTile(
                    title = "طرح درس",
                    value = lessonPlans.size.toString(),
                    iconRes = R.drawable.lesson_plan,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 2 }
                )
                ModernKpiTile(
                    title = "آزمون/سؤال",
                    value = "${exams.size}/${questions.size}",
                    iconRes = R.drawable.exams,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3 }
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
                studentCount = students.size,
                assignments = assignments,
                filterStatus = assignmentFilter,
                searchQuery = searchQuery,
                onFilterChange = { assignmentFilter = it },
                onSearchChange = { searchQuery = it },
                onNewAssignment = {
                    editingAssignment = null
                    showAssignmentDialog = true
                },
                onTrackSubmission = { trackingAssignment = it },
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
                onDeleteAssignment = { item ->
                    eduRepo.deleteAssignment(item.id)
                    feedbackMessage = "تکلیف «${item.title}» حذف شد."
                    refreshAll()
                }
            )

            1 -> evaluationsAndProgressTabItems(
                activeClass = activeClass,
                subTab = evalSubTab,
                evaluations = evaluations,
                progressList = progressList,
                readingChecks = readingChecks,
                levelFilter = evalLevelFilter,
                searchQuery = searchQuery,
                onSelectSubTab = { evalSubTab = it },
                onLevelFilterChange = { evalLevelFilter = it },
                onSearchChange = { searchQuery = it },
                onBatchEvalClick = { showBatchEvalDialog = true },
                onSingleEvalClick = { editingEvaluation = null; showSingleEvalDialog = true },
                onEditEvalClick = { editingEvaluation = it; showSingleEvalDialog = true },
                onDeleteEvalClick = { ev ->
                    eduRepo.deleteEvaluation(ev.id)
                    feedbackMessage = "ارزشیابی «${ev.studentName}» حذف شد."
                    refreshAll()
                },
                onAddProgressClick = { editingProgress = null; showProgressDialog = true },
                onEditProgressClick = { editingProgress = it; showProgressDialog = true },
                onDeleteProgressClick = { pr ->
                    eduRepo.deleteStudentProgress(pr.id)
                    feedbackMessage = "رکورد پیشرفت حذف شد."
                    refreshAll()
                },
                onAddReadingCheck = { showReadingDialog = true },
                onDeleteReadingCheck = { rc ->
                    eduRepo.deleteReadingCheck(rc.id)
                    feedbackMessage = "سنجش روان‌خوانی «${rc.studentName}» حذف شد."
                    refreshAll()
                }
            )

            2 -> lessonPlansTabItems(
                plans = lessonPlans,
                searchQuery = searchQuery,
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
                onDeletePlan = { plan ->
                    eduRepo.deleteLessonPlan(plan.id)
                    feedbackMessage = "طرح درس «${plan.title}» حذف شد."
                    refreshAll()
                }
            )

            3 -> examsAndQuestionsTabItems(
                subTab = examSubTab,
                exams = exams,
                questions = questions,
                searchQuery = searchQuery,
                onSelectSubTab = { examSubTab = it },
                onSearchChange = { searchQuery = it },
                onAddExam = { editingExam = null; showExamDialog = true },
                onPreviewExam = { previewingExam = it },
                onOpenExamResults = { resultsExam = it },
                onEditExam = { editingExam = it; showExamDialog = true },
                onDeleteExam = { exam ->
                    eduRepo.deleteExam(exam.id)
                    feedbackMessage = "آزمون «${exam.title}» حذف شد."
                    refreshAll()
                },
                onAddQuestion = { editingQuestion = null; showQuestionDialog = true },
                onEditQuestion = { editingQuestion = it; showQuestionDialog = true },
                onDeleteQuestion = { q ->
                    eduRepo.deleteQuestion(q.id)
                    feedbackMessage = "سؤال از بانک سؤال حذف شد."
                    refreshAll()
                }
            )

            else -> resourcesAndWorksheetsTabItems(
                subTab = resourceSubTab,
                resources = resources,
                worksheets = worksheets,
                resourceTypeFilter = resourceTypeFilter,
                searchQuery = searchQuery,
                onSelectSubTab = { resourceSubTab = it },
                onResourceFilterChange = { resourceTypeFilter = it },
                onSearchChange = { searchQuery = it },
                onAddResource = { editingResource = null; showResourceDialog = true },
                onEditResource = { editingResource = it; showResourceDialog = true },
                onShareResource = { res ->
                    val text = buildString {
                        appendLine(res.title)
                        if (res.subject.isNotBlank()) appendLine("درس: ${res.subject}")
                        if (res.uri.isNotBlank()) appendLine("نشانی: ${res.uri}")
                        if (res.description.isNotBlank()) appendLine(res.description)
                    }
                    TeacherPdfAndShareUtils.sharePlainText(context, res.title, text)
                },
                onDeleteResource = { res ->
                    eduRepo.deleteLearningResource(res.id)
                    feedbackMessage = "منبع «${res.title}» حذف شد."
                    refreshAll()
                },
                onAddWorksheet = { editingWorksheet = null; showWorksheetDialog = true },
                onEditWorksheet = { editingWorksheet = it; showWorksheetDialog = true },
                onExportWorksheetPdf = { sheet ->
                    pendingPdfWorksheet = sheet
                    worksheetPdfLauncher.launch("${sheet.title}.pdf")
                },
                onShareWorksheet = { sheet ->
                    TeacherPdfAndShareUtils.sharePlainText(context, sheet.title, "${sheet.title}\n${sheet.subject} ${sheet.grade}\n\n${sheet.body}")
                },
                onDeleteWorksheet = { sheet ->
                    eduRepo.deleteWorksheet(sheet.id)
                    feedbackMessage = "کاربرگ «${sheet.title}» حذف شد."
                    refreshAll()
                }
            )
        }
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
                    feedbackMessage = "تکلیف «$title» ثبت شد."
                } else {
                    eduRepo.updateAssignment(target.id, title, subject, desc, due, status)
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
            onMarkAllSubmitted = {
                eduRepo.markAllStudentsTaskStatus(activeClass.id, currentTracking.id, "submitted")
                refreshAll()
                trackingAssignment = eduRepo.getAssignments(activeClass.id).firstOrNull { it.id == currentTracking.id }
                feedbackMessage = "تحویل تکلیف برای همه دانش‌آموزان ثبت شد."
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
            subjectSuggestions = classSubjects,
            onDismiss = { showQuestionDialog = false },
            onSave = { subject, grade, q, type, options, ans, score ->
                eduRepo.saveQuestion(editingQuestion?.id, subject, grade, q, type, options, ans, score)
                showQuestionDialog = false
                refreshAll()
                feedbackMessage = "سؤال در بانک سؤال ذخیره شد."
            }
        )
    }

    if (showExamDialog) {
        val initialIds = remember(editingExam?.id, localRefresh) {
            editingExam?.let { eduRepo.getExamQuestionIds(it.id) } ?: emptySet()
        }
        ExamBuilderDialog(
            existing = editingExam,
            initialSelectedQuestionIds = initialIds,
            allQuestions = questions,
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
            students = students,
            defaultDateShamsi = todayShamsi,
            onDismiss = { showReadingDialog = false },
            onSave = { studentId, date, title, words, secs, note ->
                eduRepo.addReadingCheck(activeClass.id, studentId, date, title, words, secs, note)
                showReadingDialog = false
                refreshAll()
                feedbackMessage = "سنجش روان‌خوانی با سرعت قرائت ثبت شد."
            }
        )
    }

    if (showResourceDialog) {
        ResourceFormDialog(
            existing = editingResource,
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
