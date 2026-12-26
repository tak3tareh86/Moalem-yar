package ir.moalemyar.app.ui.home

import android.content.Intent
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.BackupProgress
import ir.moalemyar.app.data.local.BackupStorageUtils
import ir.moalemyar.app.data.local.CommunicationLogItem
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.data.local.LocalBackupAndSecurity
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.StudentDossierCsvManager
import ir.moalemyar.app.data.local.StudentDossierRepository
import ir.moalemyar.app.ui.theme.AppColorTheme
import ir.moalemyar.app.ui.theme.CardColorTheme
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.formatWithPersianThousands
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    onOpenMyClass: () -> Unit = {},
    onOpenDocumentVault: () -> Unit = {},
    requestedModuleTable: String? = null,
    settingsTrigger: Int = 0,
    onActiveTabChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val eduRepo = remember { LocalEducationRepository(context) }
    val toolsRepo = remember { LocalClassToolsRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val dossierRepo = remember { StudentDossierRepository(context) }
    val appLock = remember { LocalAppLock(context) }
    val backup = remember { LocalBackupAndSecurity(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    var commFilter by remember { mutableStateOf("همه") }
    var commSearchQuery by remember { mutableStateOf("") }
    var showCommDialog by remember { mutableStateOf(false) }
    var editingComm by remember { mutableStateOf<CommunicationLogItem?>(null) }
    var pendingDeleteLog by remember { mutableStateOf<CommunicationLogItem?>(null) }
    var showParentTemplatesDialog by remember { mutableStateOf(false) }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }
    var showCertificateDialog by remember { mutableStateOf(false) }

    val initCal = remember { newMoreCal() }
    var reportYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var reportMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    var reportTermTitle by remember { mutableStateOf("نوبت اول") }
    var selectedReportStudentId by remember(selectedClassId) { mutableStateOf<Long?>(null) }
    var studentSearchQuery by remember(selectedClassId) { mutableStateOf("") }

    var globalSearchQuery by remember { mutableStateOf("") }
    var searchSectionFilter by remember { mutableStateOf("همه") }

    var lockMode by remember { mutableStateOf(appLock.getLockMode()) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf("") }
    var passphraseConfirm by remember { mutableStateOf("") }
    var isSecurityBusy by remember { mutableStateOf(false) }
    var backupProgress by remember { mutableStateOf<BackupProgress?>(null) }
    var estimatedBackupSizeLabel by remember { mutableStateOf("") }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showFactoryResetDialog by remember { mutableStateOf(false) }
    var isResetBusy by remember { mutableStateOf(false) }
    var showAppThemeDialog by remember { mutableStateOf(false) }
    var showCardThemeDialog by remember { mutableStateOf(false) }
    var showDocumentBrandingDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        onActiveTabChanged(selectedTab)
    }

    LaunchedEffect(requestedModuleTable, settingsTrigger) {
        when (requestedModuleTable) {
            "communication_logs" -> selectedTab = 0
            "reports", "evaluations" -> selectedTab = 1
            "search" -> selectedTab = 2
            "security", "backup" -> selectedTab = 3
        }
    }

    LaunchedEffect(showBackupDialog, dataVersion, localRefresh) {
        if (showBackupDialog) {
            estimatedBackupSizeLabel = withContext(Dispatchers.IO) {
                runCatching { BackupStorageUtils.formatSizePersian(backup.estimateBackupBytes()) }.getOrDefault("")
            }
        }
    }

    val todayShamsi = remember { formatNumericPersianDate(newMoreCal()) }
    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val students = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty()
    }
    val classSubjects = remember(activeClass?.id, activeClass?.grade, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getClassSubjects(it.id, it.grade).map { s -> s.title } }.orEmpty()
    }
    val selectedStudent = students.firstOrNull { it.id == selectedReportStudentId } ?: students.firstOrNull()
    val commLogs = remember(activeClass?.id, dataVersion, localRefresh) { opsRepo.getCommunicationLogs(activeClass?.id) }
    val classReport = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { opsRepo.getClassAnalyticsReport(it.id) }
    }
    val portfolio = remember(selectedStudent?.id, dataVersion, localRefresh) {
        selectedStudent?.let { opsRepo.getStudentPortfolio(it, teacherRepo) }
    }
    val searchResults = remember(globalSearchQuery, dataVersion, localRefresh) {
        if (globalSearchQuery.trim().length >= 2) featureRepo.searchLocal(globalSearchQuery, 80) else emptyList()
    }
    val teacherName = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_name") }
    val teacherSchool = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_school") }
    val lastBackupShamsi = remember(dataVersion, localRefresh) { featureRepo.getPreference("last_backup_shamsi") }
    val hasDemoClass = remember(dataVersion, localRefresh) { opsRepo.hasDemoClassSample(teacherRepo) }
    var backupFolderUri by remember(dataVersion, localRefresh) {
        mutableStateOf(
            featureRepo.getPreference("backup_folder_uri").takeIf { backup.isTreeUriWritable(it) }.orEmpty()
        )
    }
    val hasBackupFolder = backupFolderUri.isNotBlank()
    val backupFolderLabel = remember(backupFolderUri) {
        if (hasBackupFolder) backup.resolveTreeFolderLabel(backupFolderUri) else ""
    }
    val backupFileName = remember(todayShamsi) {
        val appName = context.applicationInfo.loadLabel(context.packageManager).toString().trim().ifBlank { "معلم‌یار" }
        val safeShamsiDate = todayShamsi.toAsciiDigits().replace('/', '-')
        "$appName-$safeShamsiDate.myb"
    }

    val localStats = remember(dataVersion, localRefresh) {
        val dbBytes = runCatching { context.getDatabasePath("moalem_yar_local.db").length() }.getOrDefault(0L)
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
        LocalAppStats(
            classesCount = classes.size,
            studentsCount = featureRepo.count("students"),
            examsAndPlansCount = featureRepo.count("exams") + featureRepo.count("lesson_plans") + featureRepo.count("assignments"),
            dbSizeKb = (dbBytes / 1024L).coerceAtLeast(1L),
            versionName = version
        )
    }

    val refreshAll: () -> Unit = { localRefresh++; onDataChanged() }

    val reportMonthPrefix = "$reportYear/${(reportMonth + 1).toString().padStart(2, '0')}"
    val reportMonthTitle = formatYearMonthTitle(reportYear, reportMonth)
    val daysInReportMonth = persianMonthDaysCount(reportYear, reportMonth)

    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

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
                val csv = StudentDossierCsvManager.buildClassComprehensiveCsv(context, activeClass, students)
                TeacherPdfAndShareUtils.exportTextToUri(context, uri, csv)
            }.onSuccess { feedbackMessage = "فهرست جامع پرونده دانش‌آموزان در فایل CSV ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ذخیره CSV ناموفق بود." }
        }
    }

    val pickBackupFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri: Uri? ->
        if (treeUri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            val uriStr = treeUri.toString()
            if (backup.isTreeUriWritable(uriStr)) {
                featureRepo.savePreference("backup_folder_uri", uriStr)
                backupFolderUri = uriStr
                feedbackMessage = "پوشه پشتیبان انتخاب شد: ${backup.resolveTreeFolderLabel(uriStr)}"
            } else {
                feedbackMessage = "امکان نوشتن در این پوشه وجود ندارد؛ لطفاً پوشه دیگری انتخاب کنید."
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val chars = passphrase.toCharArray()
            isSecurityBusy = true
            backupProgress = BackupProgress(0L, 0L, "در حال آماده‌سازی بازیابی...")
            coroutineScope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        backup.restoreEncrypted(uri, chars) { progress ->
                            coroutineScope.launch { backupProgress = progress }
                        }
                    }
                }
                chars.fill('\u0000')
                isSecurityBusy = false
                backupProgress = null
                res.onSuccess {
                    passphrase = ""; passphraseConfirm = ""
                    showBackupDialog = false
                    MoalemYarColors.setAppThemeByCode(featureRepo.getPreference("app_color_theme"))
                    MoalemYarColors.setCardThemeByCode(featureRepo.getPreference("card_color_theme"))
                    refreshAll()
                    feedbackMessage = "بازیابی اطلاعات با موفقیت انجام شد."
                }.onFailure { feedbackMessage = it.message ?: "بازیابی ناموفق بود. عبارت عبور یا فایل را بررسی کنید." }
            }
        }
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
                onSelectClass = { onSelectClass(it.id) },
                onEmptyClick = onOpenMyClass
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ModernKpiTile("ارتباطات", commLogs.size.toString(), R.drawable.parent_communication, Modifier.weight(1f)) {
                    selectedTab = 0; commFilter = "همه"
                }
                ModernKpiTile("پیگیری باز", commLogs.count { it.status == "follow_up" }.toString(), R.drawable.notifications, Modifier.weight(1f)) {
                    selectedTab = 0; commFilter = "نیازمند پیگیری"
                }
                ModernKpiTile("دانش‌آموز", students.size.toString(), R.drawable.students, Modifier.weight(1f)) { selectedTab = 1 }
                ModernKpiTile("قفل برنامه", lockMode.persianLabel, R.drawable.settings, Modifier.weight(1f)) { selectedTab = 3 }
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
                todayShamsi = todayShamsi,
                filterStatus = commFilter,
                searchQuery = commSearchQuery,
                onFilterChange = { commFilter = it },
                onSearchChange = { commSearchQuery = it },
                onAddLog = { editingComm = null; showCommDialog = true },
                onToggleResolved = { log ->
                    val next = if (log.status == "resolved") "follow_up" else "resolved"
                    opsRepo.setCommunicationStatus(log.id, next)
                    refreshAll()
                    feedbackMessage = if (next == "resolved") "پیگیری تکمیل شد." else "به‌عنوان نیازمند پیگیری علامت‌گذاری شد."
                },
                onEditLog = { editingComm = it; showCommDialog = true },
                onRequestDeleteLog = { pendingDeleteLog = it },
                onCallParent = { phone ->
                    val clean = phone.toAsciiDigits().trim()
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
                    }.onFailure { feedbackMessage = "امکان باز کردن شماره‌گیر گوشی وجود ندارد." }
                },
                onSmsParent = { log ->
                    val clean = log.studentPhone.toAsciiDigits().trim()
                    val greeting = if (log.contactName.isNotBlank()) "با سلام و احترام ${log.contactName} گرامی؛" else "با سلام و احترام؛"
                    val studentRef = if (log.studentName.isNotBlank()) " در خصوص دانش‌آموز «${log.studentName}»" else ""
                    val sender = buildString {
                        append(teacherName.trim().ifBlank { "آموزگار کلاس" })
                        if (teacherSchool.isNotBlank()) append(" — ${teacherSchool.trim()}")
                    }
                    val body = "$greeting$studentRef، پیرو موضوع «${log.subject}» خدمتتان پیام ارسال شد.\nبا تشکر، $sender"
                    runCatching {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
                            putExtra("sms_body", body)
                        }
                        context.startActivity(intent)
                    }.onFailure { feedbackMessage = "امکان باز کردن برنامه پیامک وجود ندارد." }
                },
                onOpenTemplateById = { id ->
                    selectedTemplateId = id
                    showParentTemplatesDialog = true
                },
                onOpenTemplatesDialog = {
                    selectedTemplateId = null
                    showParentTemplatesDialog = true
                },
                onExportCommPdf = {
                    val safeClass = activeClass?.title.orEmpty().trim().ifBlank { "کلاس" }
                    val logsCopy = commLogs
                    val gradeCopy = activeClass?.grade.orEmpty()
                    val titleCopy = activeClass?.title.orEmpty()
                    pendingPdfPreview = PdfPreviewRequest(
                        title = "سوابق ارتباط با اولیا — $safeClass",
                        suggestedFileName = "ارتباط_اولیا_$safeClass.pdf",
                        badgeText = "ارتباط با اولیا",
                        successMessage = "گزارش رسمی PDF ارتباط با اولیا ذخیره شد."
                    ) { ctx, uri ->
                        TeacherPdfAndShareUtils.exportCommunicationLogPdf(
                            context = ctx,
                            destination = uri,
                            logs = logsCopy,
                            schoolName = teacherSchool,
                            gradeLabel = gradeCopy,
                            classTitle = titleCopy,
                            dateShamsi = todayShamsi,
                            teacherName = teacherName
                        )
                    }
                }
            )

            1 -> moreReportsTabItems(
                activeClass = activeClass,
                classReport = classReport,
                students = students,
                studentSearchQuery = studentSearchQuery,
                onStudentSearchChange = { studentSearchQuery = it },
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
                onOpenMyClass = onOpenMyClass,
                onExportClassPdf = {
                    val cls = activeClass
                    val rep = classReport
                    if (cls != null && rep != null) {
                        val sections = listOf(
                            "آمار کلی" to "تعداد دانش‌آموز: ${rep.studentCount}\nتکالیف کل: ${rep.assignmentsTotal} (باز: ${rep.assignmentsOpen})\nستاره‌های تشویقی: ${rep.totalStars} • گروه‌ها: ${rep.groupsCount}\nموجودی صندوق کلاس: ${rep.financeBalance.formatWithPersianThousands()} تومان",
                            "وضعیت حضور و غیاب" to "حاضر: ${rep.presentCount} • غایب: ${rep.absentCount} • تأخیر: ${rep.lateCount} • موجه: ${rep.excusedCount}",
                            "توزیع ارزشیابی توصیفی" to DESCRIPTIVE_LEVELS.joinToString("\n") { "$it: ${rep.evaluationLevels[it] ?: 0}" }
                        )
                        pendingPdfPreview = PdfPreviewRequest(
                            title = "گزارش تحلیلی کلاس ${cls.title}",
                            suggestedFileName = "گزارش_${cls.title}.pdf",
                            badgeText = "گزارش کلاس",
                            successMessage = "گزارش PDF کلاس ذخیره شد."
                        ) { ctx, uri ->
                            TeacherPdfAndShareUtils.exportStructuredPdf(
                                ctx, uri, "گزارش تحلیلی کلاس ${cls.title}", "تاریخ تهیه: $todayShamsi", sections
                            )
                        }
                    }
                },
                onShareClassReport = {
                    if (activeClass != null && classReport != null) {
                        val txt = buildString {
                            appendLine("گزارش کلاس ${activeClass.title} (${todayShamsi.toPersianDigits()})")
                            appendLine("دانش‌آموزان: ${classReport.studentCount.toPersianDigits()}")
                            appendLine("حاضر: ${classReport.presentCount.toPersianDigits()} | غایب: ${classReport.absentCount.toPersianDigits()} | تأخیر: ${classReport.lateCount.toPersianDigits()}")
                            appendLine("تکالیف کل: ${classReport.assignmentsTotal.toPersianDigits()} (باز: ${classReport.assignmentsOpen.toPersianDigits()})")
                            appendLine("موجودی صندوق کلاس: ${classReport.financeBalance.formatWithPersianThousands()} تومان")
                        }
                        TeacherPdfAndShareUtils.sharePlainText(context, "گزارش کلاس ${activeClass.title}", txt)
                    }
                },
                onExportMonthlyAttendancePdf = {
                    val cls = activeClass
                    if (cls != null) {
                        val prefix = reportMonthPrefix
                        val mTitle = reportMonthTitle
                        val dCount = daysInReportMonth
                        val stuCopy = students
                        pendingPdfPreview = PdfPreviewRequest(
                            title = "حضور و غیاب $mTitle — ${cls.title}",
                            suggestedFileName = "حضور_${cls.title}.pdf",
                            badgeText = "حضور و غیاب",
                            successMessage = "دفتر حضوروغیاب ماهانه PDF ذخیره شد."
                        ) { ctx, uri ->
                            val matrix = opsRepo.getMonthlyAttendanceMatrix(cls.id, prefix)
                            TeacherPdfAndShareUtils.exportMonthlyAttendancePdf(
                                ctx, uri, cls.title, mTitle, dCount, stuCopy, matrix
                            )
                        }
                    }
                },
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
                onExportOfficialReportCardPdf = {
                    val stu = selectedStudent
                    val cls = activeClass
                    if (stu != null && cls != null) {
                        val term = reportTermTitle
                        val tName = teacherName
                        val sName = teacherSchool
                        pendingPdfPreview = PdfPreviewRequest(
                            title = "کارنامه $term — ${stu.firstName} ${stu.lastName}".trim(),
                            suggestedFileName = "کارنامه_${stu.firstName}_${stu.lastName}.pdf",
                            badgeText = "کارنامه رسمی",
                            successMessage = "کارنامه رسمی توصیفی ($term) ذخیره شد."
                        ) { ctx, uri ->
                            val cardData = opsRepo.getOfficialReportCardData(stu, cls, teacherRepo, term)
                            TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                                ctx, uri, cardData, term, tName, sName
                            )
                        }
                    }
                },
                onShareOfficialReportCardPdf = {
                    if (selectedStudent != null && activeClass != null) {
                        runCatching {
                            val cardData = opsRepo.getOfficialReportCardData(selectedStudent, activeClass, teacherRepo, reportTermTitle)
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
                        val txt = buildString {
                            appendLine("کارنامه خلاصه ${s.firstName} ${s.lastName} (${activeClass.title} • $reportTermTitle)")
                            appendLine("حاضر: ${portfolio.presentCount.toPersianDigits()} | غایب: ${portfolio.absentCount.toPersianDigits()} | تأخیر: ${portfolio.lateCount.toPersianDigits()} | ستاره: ${portfolio.starCount.toPersianDigits()}")
                            append("تکالیف تحویلی: ${portfolio.submittedTasksCount.toPersianDigits()} | در انتظار: ${portfolio.pendingTasksCount.toPersianDigits()}")
                            portfolio.averageProgress?.let { append(" | میانگین مهارت: ${it.toPersianDigits()}٪") }
                        }
                        TeacherPdfAndShareUtils.sharePlainText(context, "وضعیت ${s.firstName} ${s.lastName}", txt)
                    }
                },
                onExportAllClassReportCardsPdf = {
                    val cls = activeClass
                    val stuCopy = students
                    if (cls != null && stuCopy.isNotEmpty()) {
                        val term = reportTermTitle
                        val tName = teacherName
                        val sName = teacherSchool
                        pendingPdfPreview = PdfPreviewRequest(
                            title = "کارنامه‌های کل کلاس ${cls.title} ($term)",
                            suggestedFileName = "کارنامه_کل_${cls.title}_$term.pdf",
                            badgeText = "کارنامه‌های کلاس",
                            successMessage = "کارنامه‌های کل کلاس ($term) ذخیره شد."
                        ) { ctx, uri ->
                            val allCards = stuCopy.map { s -> opsRepo.getOfficialReportCardData(s, cls, teacherRepo, term) }
                            TeacherPdfAndShareUtils.exportAllClassReportCardsPdf(
                                ctx, uri, allCards, term, tName, sName
                            )
                        }
                    }
                },
                onShareAllClassReportCardsPdf = {
                    if (activeClass != null && students.isNotEmpty()) {
                        runCatching {
                            val allCards = students.map { s -> opsRepo.getOfficialReportCardData(s, activeClass, teacherRepo, reportTermTitle) }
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
                sectionFilter = searchSectionFilter,
                results = searchResults,
                onQueryChange = { globalSearchQuery = it; searchSectionFilter = "همه" },
                onSectionFilterChange = { searchSectionFilter = it }
            )

            else -> moreSecurityAndBackupItems(
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                appTheme = MoalemYarColors.currentAppTheme,
                onOpenAppThemePicker = { showAppThemeDialog = true },
                cardTheme = MoalemYarColors.currentCardTheme,
                onOpenCardThemePicker = { showCardThemeDialog = true },
                lockMode = lockMode,
                lastBackupShamsi = lastBackupShamsi,
                hasDemoClass = hasDemoClass,
                localStats = localStats,
                onOpenLockSetup = { showLockDialog = true },
                onOpenBackupDialog = { showBackupDialog = true },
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
                onLoadDemoSample = {
                    val demoClassId = opsRepo.loadDemoClassSample(teacherRepo, eduRepo, toolsRepo, todayShamsi)
                    onSelectClass(demoClassId)
                    refreshAll()
                    feedbackMessage = "کلاس نمونه «پنجم الف — نمونه» آماده شد."
                },
                onRemoveDemoSample = {
                    val removed = opsRepo.removeDemoClassSample(teacherRepo)
                    refreshAll()
                    feedbackMessage = if (removed) {
                        "کلاس نمونه و داده‌های آزمایشی با موفقیت پاک شدند."
                    } else {
                        "کلاس نمونه‌ای برای حذف وجود ندارد."
                    }
                },
                onRequestFactoryReset = { showFactoryResetDialog = true },
                onOpenDocumentVault = onOpenDocumentVault,
                onOpenDocumentBranding = { showDocumentBrandingDialog = true }
            )
        }
    }

    if (showCommDialog) {
        CommunicationLogDialog(
            existing = editingComm,
            students = students,
            guardiansForStudent = { stuId -> dossierRepo.getGuardians(stuId) },
            defaultDateShamsi = todayShamsi,
            onDismiss = { showCommDialog = false },
            onSave = { stuId, guardianId, contact, method, subject, details, agreement, happenedDate, followUp, status ->
                opsRepo.saveCommunicationLog(
                    id = editingComm?.id,
                    studentId = stuId,
                    contactName = contact,
                    method = method,
                    subject = subject,
                    details = details,
                    followUpDateShamsi = followUp,
                    status = status,
                    guardianId = guardianId,
                    happenedDateShamsi = happenedDate,
                    agreement = agreement
                )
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
            classSubjects = classSubjects,
            initialTemplateId = selectedTemplateId,
            onDismiss = {
                showParentTemplatesDialog = false
                selectedTemplateId = null
            },
            onLogCommunication = { stuId, contact, subj, details ->
                opsRepo.saveCommunicationLog(null, stuId, contact, "message", subj, details, "", "logged")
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

    pendingDeleteLog?.let { log ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLog = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("حذف سابقه ارتباط", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف «${log.subject}» مطمئن هستید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        opsRepo.deleteCommunicationLog(log.id)
                        pendingDeleteLog = null
                        refreshAll()
                        feedbackMessage = "سابقه ارتباط حذف شد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = Color.White)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteLog = null }) { Text("انصراف", color = MoalemYarColors.Ivory) } }
        )
    }

    if (showLockDialog) {
        AppLockSetupDialog(
            appLock = appLock,
            currentMode = lockMode,
            onDismiss = { showLockDialog = false },
            onCompleted = { nextMode, msg ->
                lockMode = nextMode
                showLockDialog = false
                feedbackMessage = msg
            }
        )
    }

    if (showBackupDialog) {
        EncryptedBackupDialog(
            selectedFolderLabel = backupFolderLabel,
            hasSelectedFolder = hasBackupFolder,
            backupFileNamePreview = backupFileName,
            passphrase = passphrase,
            passphraseConfirm = passphraseConfirm,
            lastBackupShamsi = lastBackupShamsi,
            isSecurityBusy = isSecurityBusy,
            estimatedSizeLabel = estimatedBackupSizeLabel,
            backupStatusText = backupProgress?.phase.orEmpty(),
            backupProgressFraction = backupProgress?.takeIf { it.totalBytes > 0L }?.fraction,
            onPickBackupFolder = { pickBackupFolderLauncher.launch(null) },
            onPassphraseChange = { passphrase = it },
            onPassphraseConfirmChange = { passphraseConfirm = it },
            onExportBackup = {
                if (!backup.isTreeUriWritable(backupFolderUri)) {
                    backupFolderUri = ""
                    featureRepo.savePreference("backup_folder_uri", "")
                    feedbackMessage = "ابتدا یک پوشه معتبر برای ذخیره فایل پشتیبان انتخاب کنید."
                } else {
                    val targetTreeUri = Uri.parse(backupFolderUri)
                    val chars = passphrase.toCharArray()
                    isSecurityBusy = true
                    backupProgress = BackupProgress(0L, 0L, "در حال آماده‌سازی پشتیبان‌گیری...")
                    coroutineScope.launch {
                        val res = withContext(Dispatchers.IO) {
                            runCatching {
                                backup.exportEncryptedToTree(targetTreeUri, backupFileName, chars) { progress ->
                                    coroutineScope.launch { backupProgress = progress }
                                }
                            }
                        }
                        chars.fill('\u0000')
                        isSecurityBusy = false
                        backupProgress = null
                        res.onSuccess { savedName ->
                            featureRepo.savePreference("last_backup_shamsi", todayShamsi)
                            passphrase = ""; passphraseConfirm = ""
                            showBackupDialog = false
                            refreshAll()
                            feedbackMessage = "پشتیبان رمزگذاری‌شده «$savedName» در پوشه انتخاب‌شده ذخیره شد."
                        }.onFailure { feedbackMessage = it.message ?: "تهیه پشتیبان ناموفق بود." }
                    }
                }
            },
            onRequestRestoreBackup = { showRestoreConfirmDialog = true },
            onDismiss = { showBackupDialog = false }
        )
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("تأیید بازیابی پشتیبان", fontWeight = FontWeight.Bold) },
            text = { Text("با بازیابی فایل پشتیبان، تمام داده‌ها و عکس‌های فعلی با اطلاعات فایل جایگزین می‌شوند. ادامه می‌دهید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        importBackupLauncher.launch(arrayOf("*/*"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) { Text("انتخاب فایل و بازیابی") }
            },
            dismissButton = { TextButton(onClick = { showRestoreConfirmDialog = false }) { Text("انصراف", color = MoalemYarColors.Ivory) } }
        )
    }

    if (showFactoryResetDialog) {
        FactoryResetDialog(
            appLock = appLock,
            currentLockMode = lockMode,
            isResetBusy = isResetBusy,
            onOpenBackupInstead = {
                showFactoryResetDialog = false
                showBackupDialog = true
            },
            onConfirmFactoryReset = {
                isResetBusy = true
                coroutineScope.launch {
                    val res = withContext(Dispatchers.IO) {
                        runCatching { backup.resetAppToFactoryState(appLock) }
                    }
                    isResetBusy = false
                    res.onSuccess {
                        lockMode = ir.moalemyar.app.data.local.AppLockMode.NONE
                        backupFolderUri = ""
                        passphrase = ""
                        passphraseConfirm = ""
                        onToggleDarkTheme(false)
                        MoalemYarColors.setAppTheme(AppColorTheme.EMERALD_GOLD)
                        MoalemYarColors.setCardTheme(CardColorTheme.MINT_WHITE)
                        showFactoryResetDialog = false
                        refreshAll()
                        feedbackMessage = "برنامه به‌طور کامل به حالت خام و اولیه بازگشت."
                    }.onFailure {
                        feedbackMessage = it.message ?: "بازنشانی برنامه ناموفق بود."
                    }
                }
            },
            onDismiss = { showFactoryResetDialog = false }
        )
    }

    if (showAppThemeDialog) {
        AppThemePickerDialog(
            selectedTheme = MoalemYarColors.currentAppTheme,
            onSelectTheme = { chosen ->
                MoalemYarColors.setAppTheme(chosen)
                featureRepo.savePreference("app_color_theme", chosen.code)
                feedbackMessage = "تم اصلی برنامه به «${chosen.persianTitle}» تغییر یافت."
            },
            onDismiss = { showAppThemeDialog = false }
        )
    }

    if (showCardThemeDialog) {
        CardThemePickerDialog(
            selectedTheme = MoalemYarColors.currentCardTheme,
            onSelectTheme = { chosen ->
                MoalemYarColors.setCardTheme(chosen)
                featureRepo.savePreference("card_color_theme", chosen.code)
                feedbackMessage = "رنگ کادرها به «${chosen.persianTitle}» تغییر یافت."
            },
            onDismiss = { showCardThemeDialog = false }
        )
    }

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = { feedbackMessage = it }
        )
    }

    if (showDocumentBrandingDialog) {
        DocumentBrandingSettingsDialog(
            initialTab = 0,
            onDismiss = { showDocumentBrandingDialog = false },
            onSaved = {
                localRefresh++
                feedbackMessage = "تنظیمات هویت، سربرگ و قالب اسناد ذخیره شد."
            }
        )
    }
}
