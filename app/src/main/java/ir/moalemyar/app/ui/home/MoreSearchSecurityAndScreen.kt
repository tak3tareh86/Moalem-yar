package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import ir.moalemyar.app.data.local.CommunicationLogItem
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.data.local.LocalBackupAndSecurity
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentPhotoUtils
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

private fun newMoreCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

@Composable
fun MoreScreen(
    selectedClassId: Long?,
    onSelectClass: (Long) -> Unit,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onOpenOnboarding: () -> Unit = {},
    requestedModuleTable: String? = null,
    settingsTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val eduRepo = remember { LocalEducationRepository(context) }
    val toolsRepo = remember { LocalClassToolsRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val appLock = remember { LocalAppLock(context) }
    val backup = remember { LocalBackupAndSecurity(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    var commFilter by remember { mutableStateOf("همه") }
    var showCommDialog by remember { mutableStateOf(false) }
    var editingComm by remember { mutableStateOf<CommunicationLogItem?>(null) }
    var showParentTemplatesDialog by remember { mutableStateOf(false) }
    var showCertificateDialog by remember { mutableStateOf(false) }

    val initCal = remember { newMoreCal() }
    var reportYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var reportMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var reportTermTitle by remember { mutableStateOf("نوبت اول") }
    var selectedReportStudentId by remember(selectedClassId) { mutableStateOf<Long?>(null) }
    var globalSearchQuery by remember { mutableStateOf("") }

    var pin by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var lockConfigured by remember { mutableStateOf(appLock.isConfigured()) }
    var passphrase by remember { mutableStateOf("") }

    LaunchedEffect(requestedModuleTable, settingsTrigger) {
        when (requestedModuleTable) {
            "communication_logs" -> selectedTab = 0
            "reports", "evaluations" -> selectedTab = 1
            "search" -> selectedTab = 2
            "security", "backup" -> selectedTab = 3
        }
    }

    val todayShamsi = remember { formatNumericPersianDate(newMoreCal()) }
    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val students = remember(activeClass?.id, dataVersion, localRefresh) { activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty() }
    val selectedStudent = students.firstOrNull { it.id == selectedReportStudentId } ?: students.firstOrNull()
    val commLogs = remember(activeClass?.id, dataVersion, localRefresh) { opsRepo.getCommunicationLogs(activeClass?.id) }
    val classReport = remember(activeClass?.id, dataVersion, localRefresh) { activeClass?.let { opsRepo.getClassAnalyticsReport(it.id) } }
    val portfolio = remember(selectedStudent?.id, dataVersion, localRefresh) {
        selectedStudent?.let { opsRepo.getStudentPortfolio(it, teacherRepo) }
    }
    val searchResults = remember(globalSearchQuery, dataVersion, localRefresh) {
        if (globalSearchQuery.trim().length >= 2) featureRepo.searchLocal(globalSearchQuery, 40) else emptyList()
    }
    val teacherName = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_name") }
    val teacherSchool = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_school") }
    val teacherPhotoPath = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_photo_path") }

    val refreshAll: () -> Unit = { localRefresh++; onDataChanged() }

    val teacherPhotoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val path = StudentPhotoUtils.savePhotoFromUri(context, uri, 999999L)
            if (path != null) {
                featureRepo.savePreference("teacher_photo_path", path)
                refreshAll()
                feedbackMessage = "عکس پروفایل آموزگار ذخیره شد."
            }
        }
    }

    val reportMonthPrefix = "$reportYear/${(reportMonth + 1).toString().padStart(2, '0')}"
    val reportMonthTitle = formatYearMonthTitle(reportYear, reportMonth)
    val daysInReportMonth = persianMonthDaysCount(reportYear, reportMonth)

    val classPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null && activeClass != null && classReport != null) {
            runCatching {
                val sections = listOf(
                    "آمار کلی" to "تعداد دانش‌آموز: ${classReport.studentCount}\nتکالیف کل: ${classReport.assignmentsTotal} (باز: ${classReport.assignmentsOpen})\nستاره‌های تشویقی: ${classReport.totalStars} • گروه‌ها: ${classReport.groupsCount}",
                    "وضعیت حضور و غیاب" to "حاضر: ${classReport.presentCount} • غایب: ${classReport.absentCount} • تأخیر: ${classReport.lateCount} • موجه: ${classReport.excusedCount}",
                    "توزیع ارزشیابی توصیفی" to DESCRIPTIVE_LEVELS.joinToString("\n") { "$it: ${classReport.evaluationLevels[it] ?: 0}" }
                )
                TeacherPdfAndShareUtils.exportStructuredPdf(context, uri, "گزارش تحلیلی کلاس ${activeClass.title}", "تاریخ تهیه: $todayShamsi", sections)
            }.onSuccess { feedbackMessage = "گزارش PDF کلاس ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ساخت PDF ناموفق بود." }
        }
    }

    val monthlyAttendancePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null && activeClass != null) {
            runCatching {
                val matrix = opsRepo.getMonthlyAttendanceMatrix(activeClass.id, reportMonthPrefix)
                TeacherPdfAndShareUtils.exportMonthlyAttendancePdf(
                    context, uri, activeClass.title, reportMonthTitle, daysInReportMonth, students, matrix
                )
            }.onSuccess { feedbackMessage = "دفتر حضوروغیاب ماهانه PDF ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ساخت PDF ناموفق بود." }
        }
    }

    val monthlyAttendanceCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null && activeClass != null) {
            runCatching {
                val matrix = opsRepo.getMonthlyAttendanceMatrix(activeClass.id, reportMonthPrefix)
                val csv = TeacherPdfAndShareUtils.buildMonthlyAttendanceCsv(
                    activeClass.title, reportMonthTitle, daysInReportMonth, students, matrix
                )
                TeacherPdfAndShareUtils.exportTextToUri(context, uri, csv)
            }.onSuccess { feedbackMessage = "دفتر حضوروغیاب اکسل (CSV) ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ذخیره CSV ناموفق بود." }
        }
    }

    val studentRosterCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null && activeClass != null) {
            runCatching {
                val csv = TeacherPdfAndShareUtils.buildStudentsRosterCsv(students)
                TeacherPdfAndShareUtils.exportTextToUri(context, uri, csv)
            }.onSuccess { feedbackMessage = "فهرست دانش‌آموزان در فایل CSV ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ذخیره CSV ناموفق بود." }
        }
    }

    val officialReportCardPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null && selectedStudent != null && activeClass != null) {
            runCatching {
                val cardData = opsRepo.getOfficialReportCardData(selectedStudent, activeClass, teacherRepo)
                TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                    context, uri, cardData, reportTermTitle, teacherName, teacherSchool
                )
            }.onSuccess { feedbackMessage = "کارنامه رسمی توصیفی PDF ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ساخت کارنامه PDF ناموفق بود." }
        }
    }

    val allClassReportCardsPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null && activeClass != null && students.isNotEmpty()) {
            runCatching {
                val allCards = students.map { s -> opsRepo.getOfficialReportCardData(s, activeClass, teacherRepo) }
                TeacherPdfAndShareUtils.exportAllClassReportCardsPdf(
                    context, uri, allCards, reportTermTitle, teacherName, teacherSchool
                )
            }.onSuccess { feedbackMessage = "کارنامه‌های کل کلاس با موفقیت در یک فایل PDF ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ساخت فایل کارنامه‌های کل کلاس ناموفق بود." }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        if (uri != null) {
            runCatching { backup.exportEncrypted(uri, passphrase.toCharArray()) }
                .onSuccess { feedbackMessage = "پشتیبان رمزگذاری‌شده با موفقیت ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "تهیه پشتیبان ناموفق بود." }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { backup.restoreEncrypted(uri, passphrase.toCharArray()) }
                .onSuccess { refreshAll(); feedbackMessage = "بازیابی اطلاعات انجام شد." }
                .onFailure { feedbackMessage = it.message ?: "بازیابی ناموفق بود." }
        }
    }

    LazyColumn(
        modifier = modifier.background(MoalemYarGradients.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CompactClassSelectorStrip(classes = classes, activeClass = activeClass, onSelectClass = { onSelectClass(it.id) })
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModernKpiTile("ارتباطات", commLogs.size.toString(), R.drawable.parent_communication, Modifier.weight(1f)) { selectedTab = 0 }
                ModernKpiTile("پیگیری باز", commLogs.count { it.status == "follow_up" }.toString(), R.drawable.notifications, Modifier.weight(1f)) { selectedTab = 0 }
                ModernKpiTile("دانش‌آموز", students.size.toString(), R.drawable.students, Modifier.weight(1f)) { selectedTab = 1 }
                ModernKpiTile("قفل برنامه", if (lockConfigured) "فعال" else "خاموش", R.drawable.settings, Modifier.weight(1f)) { selectedTab = 3 }
            }
        }

        item {
            ModernTabBar(
                tabs = listOf(
                    ModernTabItem(0, "اولیا", Icons.Default.FamilyRestroom),
                    ModernTabItem(1, "گزارش‌ها", Icons.Default.Assessment),
                    ModernTabItem(2, "جستجو", Icons.Default.Search),
                    ModernTabItem(3, "تنظیمات", Icons.Default.Settings)
                ),
                selectedTab = selectedTab,
                tagPrefix = "more_tab",
                onSelectTab = { selectedTab = it; feedbackMessage = null }
            )
        }

        feedbackMessage?.let { msg -> item { ModernFeedbackBanner(msg) { feedbackMessage = null } } }

        when (selectedTab) {
            0 -> moreCommunicationTabItems(
                logs = commLogs,
                filterStatus = commFilter,
                onFilterChange = { commFilter = it },
                onAddLog = { editingComm = null; showCommDialog = true },
                onToggleResolved = { log ->
                    val next = if (log.status == "resolved") "follow_up" else "resolved"
                    opsRepo.setCommunicationStatus(log.id, next)
                    refreshAll()
                    feedbackMessage = if (next == "resolved") "پیگیری تکمیل شد." else "به‌عنوان نیازمند پیگیری علامت‌گذاری شد."
                },
                onEditLog = { editingComm = it; showCommDialog = true },
                onDeleteLog = { opsRepo.deleteCommunicationLog(it.id); refreshAll(); feedbackMessage = "سابقه ارتباط حذف شد." },
                onShareTemplate = { title, body -> TeacherPdfAndShareUtils.sharePlainText(context, title, body) },
                onOpenTemplatesDialog = { showParentTemplatesDialog = true }
            )

            1 -> moreReportsTabItems(
                activeClass = activeClass,
                classReport = classReport,
                students = students,
                selectedStudent = selectedStudent,
                portfolio = portfolio,
                reportMonthTitle = reportMonthTitle,
                reportTermTitle = reportTermTitle,
                onSelectTermTitle = { reportTermTitle = it },
                onPrevReportMonth = {
                    val (ny, nm) = shiftYearMonth(reportYear, reportMonth, -1)
                    reportYear = ny; reportMonth = nm
                },
                onNextReportMonth = {
                    val (ny, nm) = shiftYearMonth(reportYear, reportMonth, 1)
                    reportYear = ny; reportMonth = nm
                },
                onSelectStudent = { selectedReportStudentId = it.id },
                onExportClassPdf = { activeClass?.let { classPdfLauncher.launch("گزارش_${it.title}.pdf") } },
                onShareClassReport = {
                    if (activeClass != null && classReport != null) {
                        val txt = buildString {
                            appendLine("گزارش کلاس ${activeClass.title} ($todayShamsi)")
                            appendLine("دانش‌آموزان: ${classReport.studentCount.toPersianDigits()}")
                            appendLine("حاضر: ${classReport.presentCount.toPersianDigits()} | غایب: ${classReport.absentCount.toPersianDigits()} | تأخیر: ${classReport.lateCount.toPersianDigits()}")
                            appendLine("تکالیف کل: ${classReport.assignmentsTotal.toPersianDigits()} (باز: ${classReport.assignmentsOpen.toPersianDigits()})")
                        }
                        TeacherPdfAndShareUtils.sharePlainText(context, "گزارش کلاس ${activeClass.title}", txt)
                    }
                },
                onExportMonthlyAttendancePdf = { activeClass?.let { monthlyAttendancePdfLauncher.launch("حضور_${it.title}.pdf") } },
                onShareMonthlyAttendancePdf = {
                    if (activeClass != null) {
                        runCatching {
                            val matrix = opsRepo.getMonthlyAttendanceMatrix(activeClass.id, reportMonthPrefix)
                            TeacherPdfAndShareUtils.shareCachePdf(context, "attendance_${activeClass.id}") { uri ->
                                TeacherPdfAndShareUtils.exportMonthlyAttendancePdf(
                                    context, uri, activeClass.title, reportMonthTitle, daysInReportMonth, students, matrix
                                )
                            }
                        }.onFailure { feedbackMessage = it.message ?: "ارسال فایل انجام نشد." }
                    }
                },
                onExportMonthlyAttendanceCsv = { activeClass?.let { monthlyAttendanceCsvLauncher.launch("حضور_${it.title}.csv") } },
                onExportStudentCsvRoster = { activeClass?.let { studentRosterCsvLauncher.launch("لیست_${it.title}.csv") } },
                onExportOfficialReportCardPdf = { selectedStudent?.let { officialReportCardPdfLauncher.launch("کارنامه_${it.firstName}_${it.lastName}.pdf") } },
                onShareOfficialReportCardPdf = {
                    if (selectedStudent != null && activeClass != null) {
                        runCatching {
                            val cardData = opsRepo.getOfficialReportCardData(selectedStudent, activeClass, teacherRepo)
                            TeacherPdfAndShareUtils.shareCachePdf(context, "reportcard_${selectedStudent.id}") { uri ->
                                TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                                    context, uri, cardData, reportTermTitle, teacherName, teacherSchool
                                )
                            }
                        }.onFailure { feedbackMessage = it.message ?: "ارسال کارنامه انجام نشد." }
                    }
                },
                onShareStudentPortfolio = {
                    if (portfolio != null && activeClass != null) {
                        val s = portfolio.student
                        val txt = "کارنامه خلاصه ${s.firstName} ${s.lastName} (${activeClass.title})\n" +
                            "حاضر: ${portfolio.presentCount.toPersianDigits()} | غایب: ${portfolio.absentCount.toPersianDigits()} | ستاره: ${portfolio.starCount.toPersianDigits()}\n" +
                            "تکالیف تحویلی: ${portfolio.submittedTasksCount.toPersianDigits()} | در انتظار: ${portfolio.pendingTasksCount.toPersianDigits()}"
                        TeacherPdfAndShareUtils.sharePlainText(context, "کارنامه ${s.firstName} ${s.lastName}", txt)
                    }
                },
                onExportAllClassReportCardsPdf = {
                    activeClass?.let { allClassReportCardsPdfLauncher.launch("کارنامه_کل_${it.title}_$reportTermTitle.pdf") }
                },
                onShareAllClassReportCardsPdf = {
                    if (activeClass != null && students.isNotEmpty()) {
                        runCatching {
                            val allCards = students.map { s -> opsRepo.getOfficialReportCardData(s, activeClass, teacherRepo) }
                            TeacherPdfAndShareUtils.shareCachePdf(context, "all_reports_${activeClass.id}") { uri ->
                                TeacherPdfAndShareUtils.exportAllClassReportCardsPdf(
                                    context, uri, allCards, reportTermTitle, teacherName, teacherSchool
                                )
                            }
                        }.onFailure { feedbackMessage = it.message ?: "ارسال کارنامه‌های کلاسی انجام نشد." }
                    }
                },
                onOpenCertificateDialog = { showCertificateDialog = true }
            )

            2 -> moreSearchTabItems(
                query = globalSearchQuery,
                results = searchResults,
                onQueryChange = { globalSearchQuery = it }
            )

            else -> moreSecurityAndBackupItems(
                teacherName = teacherName,
                teacherSchool = teacherSchool,
                teacherPhotoPath = teacherPhotoPath,
                onChangeTeacherPhoto = {
                    teacherPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onSaveTeacherInfo = { name, school ->
                    featureRepo.savePreference("teacher_name", name)
                    featureRepo.savePreference("teacher_school", school)
                    refreshAll()
                    feedbackMessage = "مشخصات و عکس پروفایل آموزگار با موفقیت ذخیره شد."
                },
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onLoadDemoSample = {
                    val demoClassId = opsRepo.loadDemoClassSample(teacherRepo, eduRepo, toolsRepo, todayShamsi)
                    onSelectClass(demoClassId)
                    refreshAll()
                    feedbackMessage = "کلاس نمونه «پنجم الف» با دانش‌آموزان، تکالیف، آزمون و برنامه کلاسی آماده شد."
                },
                onScheduleWeeklyBackupReminder = {
                    val nextWeek = System.currentTimeMillis() + 7L * 24L * 3_600_000L
                    teacherRepo.addReminder(
                        title = "تهیه فایل پشتیبان رمزنگاری‌شده معلم‌یار",
                        dueAt = nextWeek,
                        description = "برای اطمینان، از بخش تنظیمات فایل پشتیبان محلی تهیه کنید.",
                        category = "اداری",
                        repeatRule = "weekly",
                        priority = "normal"
                    )
                    refreshAll()
                    feedbackMessage = "یادآور هفتگی پشتیبان‌گیری تنظیم شد."
                },
                onOpenOnboardingGuide = onOpenOnboarding,
                lockConfigured = lockConfigured,
                pin = pin,
                pinConfirm = pinConfirm,
                passphrase = passphrase,
                onPinChange = { pin = it.filter { ch -> ch.isDigit() }.take(12) },
                onPinConfirmChange = { pinConfirm = it.filter { ch -> ch.isDigit() }.take(12) },
                onSavePin = {
                    runCatching {
                        require(pin == pinConfirm) { "رمز و تکرار آن یکسان نیست." }
                        appLock.configure(pin.toCharArray())
                        lockConfigured = true; pin = ""; pinConfirm = ""
                    }.onSuccess { feedbackMessage = "قفل امنیتی برنامه فعال شد." }
                        .onFailure { feedbackMessage = it.message ?: "خطا در تنظیم رمز." }
                },
                onRemovePin = {
                    val ok = appLock.removeAfterVerification(pin.toCharArray())
                    pin = ""; pinConfirm = ""
                    if (ok) { lockConfigured = false; feedbackMessage = "قفل برنامه غیرفعال شد." }
                    else feedbackMessage = "برای حذف قفل، رمز فعلی را صحیح وارد کنید."
                },
                onPassphraseChange = { passphrase = it },
                onExportBackup = { exportBackupLauncher.launch("moalem-yar-backup.myb") },
                onRestoreBackup = { importBackupLauncher.launch(arrayOf("*/*")) }
            )
        }
    }

    if (showCommDialog) {
        CommunicationLogDialog(
            existing = editingComm,
            students = students,
            defaultDateShamsi = todayShamsi,
            onDismiss = { showCommDialog = false },
            onSave = { stuId, contact, method, subject, details, followUp, status ->
                opsRepo.saveCommunicationLog(editingComm?.id, stuId, contact, method, subject, details, followUp, status)
                showCommDialog = false
                refreshAll()
                feedbackMessage = "سابقه ارتباط با اولیا ذخیره شد."
            }
        )
    }

    if (showParentTemplatesDialog) {
        ParentMessageTemplatesDialog(
            students = students,
            teacherName = teacherName,
            schoolName = teacherSchool,
            todayShamsi = todayShamsi,
            onDismiss = { showParentTemplatesDialog = false },
            onLogCommunication = { stuId, contact, subj, details ->
                opsRepo.saveCommunicationLog(null, stuId, contact, "پیامک/پیام‌رسان", subj, details, "", "logged")
                refreshAll()
                feedbackMessage = "پیام در سوابق ارتباط با اولیا ثبت شد."
            }
        )
    }

    if (showCertificateDialog && activeClass != null) {
        DigitalCertificateDialog(
            students = students,
            selectedStudentInitial = selectedStudent,
            classTitle = activeClass.title,
            teacherName = teacherName,
            schoolName = teacherSchool,
            todayShamsi = todayShamsi,
            onDismiss = { showCertificateDialog = false }
        )
    }
}
