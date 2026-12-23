package ir.moalemyar.app.ui.home

import android.content.Context
import android.icu.util.Calendar
import android.icu.util.ULocale
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.ClassEventItem
import ir.moalemyar.app.data.local.ClassFinanceItem
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.TeacherNoteItem
import ir.moalemyar.app.data.local.TeacherTaskItem
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.formatWithPersianThousands
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import kotlinx.coroutines.delay

private fun newToolsCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private fun encodeTeamScores(scores: Map<String, Int>): String =
    scores.entries.filter { it.value > 0 }.joinToString("||") { "${it.key}::${it.value}" }

private fun decodeTeamScores(raw: String): Map<String, Int> =
    if (raw.isBlank()) emptyMap()
    else raw.split("||").mapNotNull { part ->
        val idx = part.lastIndexOf("::")
        if (idx <= 0) null
        else {
            val k = part.substring(0, idx)
            val v = part.substring(idx + 2).toIntOrNull()
            if (k.isNotBlank() && v != null && v >= 0) k to v else null
        }
    }.toMap()

private fun playTimerDoneFeedback(context: Context) {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 380)
        // Release after playback starts cleanly on background thread isn't necessary; short wait via Handler
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            runCatching { tone.release() }
        }, 500L)
    }
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 220), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(320L)
            }
        }
    }
}

@Composable
fun ToolsScreen(
    selectedClassId: Long?,
    onSelectClass: (Long) -> Unit,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    requestedModuleTable: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val classToolsRepo = remember { LocalClassToolsRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var prodSubTab by remember { mutableIntStateOf(0) }
    var prodSearchQuery by remember { mutableStateOf("") }
    var taskFilter by remember { mutableStateOf("همه") }
    var eventCategoryFilter by remember { mutableStateOf("همه") }
    var financeFilter by remember { mutableStateOf("همه") }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requestedModuleTable) {
        when (requestedModuleTable) {
            "teacher_tasks" -> {
                selectedTab = 3
                prodSubTab = 0
            }
            "events" -> {
                selectedTab = 3
                prodSubTab = 2
            }
        }
    }

    // Timer & Interactive state (persisted preferences)
    var isStopwatchMode by remember { mutableStateOf(false) }
    var timerRunning by remember { mutableStateOf(false) }
    var selectedPresetMinutes by remember { mutableIntStateOf(5) }
    var timerSecondsLeft by remember { mutableIntStateOf(300) }
    var stopwatchSeconds by remember { mutableIntStateOf(0) }
    var timerMuted by remember {
        mutableStateOf(featureRepo.getPreference("tools_timer_muted", "0") == "1")
    }
    var excludeAbsentToday by remember {
        mutableStateOf(featureRepo.getPreference("tools_draw_exclude_absent", "1") == "1")
    }
    var noiseLevel by remember { mutableIntStateOf(0) }

    val todayShamsi = remember { formatNumericPersianDate(newToolsCal()) }
    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val classKey = activeClass?.id ?: 0L

    var drawnStudentIds by remember(classKey) {
        val raw = featureRepo.getPreference("tools_draw_$classKey", "")
        mutableStateOf(raw.split(",").mapNotNull { it.toLongOrNull() }.toSet())
    }
    var pickedStudent by remember(classKey) { mutableStateOf<LocalStudent?>(null) }
    val teamScores = remember(classKey) {
        mutableStateMapOf<String, Int>().apply {
            putAll(decodeTeamScores(featureRepo.getPreference("tools_team_scores_$classKey", "")))
        }
    }

    // PDF state
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pdfDocTitle by remember { mutableStateOf("جزوه کلاسی") }
    var checklistTitle by remember { mutableStateOf("چک‌لیست کلاسی") }
    var checklistColumns by remember { mutableStateOf("شنبه، یکشنبه، دوشنبه، سه‌شنبه، چهارشنبه") }
    var blankRowCount by remember { mutableIntStateOf(30) }

    // Dialogs & pending delete
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TeacherTaskItem?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<TeacherNoteItem?>(null) }
    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<ClassEventItem?>(null) }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var editingFinance by remember { mutableStateOf<ClassFinanceItem?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingToolsDelete?>(null) }

    LaunchedEffect(timerRunning, isStopwatchMode) {
        while (timerRunning) {
            delay(1000L)
            if (isStopwatchMode) {
                stopwatchSeconds++
            } else if (timerSecondsLeft > 0) {
                timerSecondsLeft--
                if (timerSecondsLeft == 0) {
                    timerRunning = false
                    feedbackMessage = "زمان تعیین‌شده به پایان رسید!"
                    if (!timerMuted) playTimerDoneFeedback(context)
                }
            } else {
                timerRunning = false
            }
        }
    }

    val students = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty()
    }
    val absentTodayIds = remember(activeClass?.id, todayShamsi, dataVersion, localRefresh) {
        activeClass?.let { cls ->
            teacherRepo.getAttendanceForDate(cls.id, todayShamsi)
                .filterValues { status -> status == "absent" || status == "excused" }
                .keys
        }.orEmpty()
    }
    val groups = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { classToolsRepo.getClassGroups(it.id) }.orEmpty()
    }

    val tasks = remember(dataVersion, localRefresh) { opsRepo.getTeacherTasks() }
    val notes = remember(dataVersion, localRefresh) { opsRepo.getTeacherNotes() }
    val events = remember(dataVersion, localRefresh) { opsRepo.getEvents() }
    val financeItems = remember(activeClass?.id, dataVersion, localRefresh) { opsRepo.getClassFinance(activeClass?.id) }
    val financeSummary = remember(activeClass?.id, dataVersion, localRefresh) { opsRepo.getFinanceSummary(activeClass?.id) }

    val buildChecklistArgs: () -> Pair<List<String>, List<String>> = {
        val rows = if (students.isNotEmpty()) students.map { "${it.firstName} ${it.lastName}" }
        else (1..blankRowCount).map { "ردیف ${it.toPersianDigits()}" }
        val cols = checklistColumns.split('،', ',').map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه") }
        rows to cols
    }

    val buildFinancePdfSections: () -> List<Pair<String, String>> = {
        val balanceLabel = if (financeSummary.balance < 0L) "کسری صندوق" else "مانده صندوق"
        val summaryLine = buildString {
            appendLine("جمع دریافتی: ${financeSummary.totalIncome.formatWithPersianThousands()} تومان")
            appendLine("جمع هزینه‌ها: ${financeSummary.totalExpense.formatWithPersianThousands()} تومان")
            append("$balanceLabel: ${financeSummary.balance.formatWithPersianThousands()} تومان")
        }
        val itemsText = financeItems.mapIndexed { idx, fin ->
            val dirLabel = if (fin.direction == "income") "دریافتی" else "هزینه"
            val sign = if (fin.direction == "income") "+" else "-"
            val notePart = if (fin.note.isNotBlank()) " — ${fin.note}" else ""
            val scopePart = if (activeClass != null && fin.classId == null) " [عمومی]" else ""
            "${(idx + 1).toPersianDigits()}. ${fin.title}$scopePart ($dirLabel | ${fin.dateShamsi.toPersianDigits()}): $sign${fin.amount.formatWithPersianThousands()} تومان$notePart"
        }.joinToString("\n")
        listOf(
            "خلاصه وضعیت صندوق" to summaryLine,
            "فهرست تراکنش‌ها (${financeItems.size.toPersianDigits()} مورد)" to itemsText.ifBlank { "تراکنشی ثبت نشده است." }
        )
    }

    val resolveSchoolName: () -> String = {
        featureRepo.getPreference("teacher_school").ifBlank {
            context.getSharedPreferences("exam_pdf_settings", Context.MODE_PRIVATE)
                .getString("school_name", "").orEmpty()
        }
    }
    val resolveTeacherName: () -> String = {
        featureRepo.getPreference("teacher_name")
    }

    val pickImagesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) {
            selectedImageUris = selectedImageUris + uris
            feedbackMessage = "${uris.size.toPersianDigits()} تصویر اضافه شد."
        }
    }
    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

    val persistDrawIds: (Set<Long>) -> Unit = { ids ->
        drawnStudentIds = ids
        featureRepo.savePreference("tools_draw_$classKey", ids.joinToString(","))
    }
    val persistTeamScores: () -> Unit = {
        featureRepo.savePreference("tools_team_scores_$classKey", encodeTeamScores(teamScores))
    }

    val refreshAll: () -> Unit = { localRefresh++; onDataChanged() }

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
                val displaySec = if (isStopwatchMode) stopwatchSeconds else timerSecondsLeft
                ModernKpiTile(
                    title = "زمان‌سنج",
                    value = "${(displaySec / 60).toString().padStart(2, '0')}:${(displaySec % 60).toString().padStart(2, '0')}",
                    iconRes = R.drawable.calendar,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0 }
                )
                ModernKpiTile(
                    title = "کارهای باز",
                    value = tasks.count { !it.completed }.toString(),
                    iconRes = R.drawable.assignments,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3; prodSubTab = 0; taskFilter = "باز"; prodSearchQuery = "" }
                )
                ModernKpiTile(
                    title = "یادداشت‌ها",
                    value = notes.size.toString(),
                    iconRes = R.drawable.profile,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3; prodSubTab = 1; prodSearchQuery = "" }
                )
                ModernKpiTile(
                    title = "رویدادها",
                    value = events.size.toString(),
                    iconRes = R.drawable.notifications,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3; prodSubTab = 2; prodSearchQuery = "" }
                )
            }
        }

        item {
            ModernTabBar(
                tabs = listOf(
                    ModernTabItem(0, "کلاس و زمان", Icons.Default.Timer),
                    ModernTabItem(1, "محاسبات", Icons.Default.Calculate),
                    ModernTabItem(2, "PDF و فرم", Icons.Default.PictureAsPdf),
                    ModernTabItem(3, "کار و مالی", Icons.Default.AccountBalanceWallet)
                ),
                selectedTab = selectedTab,
                tagPrefix = "tools_tab",
                onSelectTab = { selectedTab = it; feedbackMessage = null }
            )
        }

        feedbackMessage?.let { msg -> item { ModernFeedbackBanner(msg) { feedbackMessage = null } } }

        when (selectedTab) {
            0 -> toolsInteractiveTabItems(
                activeClass = activeClass,
                students = students,
                groups = groups,
                absentTodayIds = absentTodayIds,
                excludeAbsentToday = excludeAbsentToday,
                onToggleExcludeAbsent = { checked ->
                    excludeAbsentToday = checked
                    featureRepo.savePreference("tools_draw_exclude_absent", if (checked) "1" else "0")
                },
                isStopwatchMode = isStopwatchMode,
                timerRunning = timerRunning,
                timerSecondsLeft = timerSecondsLeft,
                selectedPresetMinutes = selectedPresetMinutes,
                stopwatchSeconds = stopwatchSeconds,
                timerMuted = timerMuted,
                onToggleTimerMuted = {
                    timerMuted = !timerMuted
                    featureRepo.savePreference("tools_timer_muted", if (timerMuted) "1" else "0")
                },
                onAdjustTimerMinutes = { delta ->
                    timerRunning = false
                    timerSecondsLeft = (timerSecondsLeft + delta * 60).coerceIn(60, 5940)
                },
                drawnStudentIds = drawnStudentIds,
                pickedStudent = pickedStudent,
                teamScores = teamScores,
                noiseLevel = noiseLevel,
                onNoiseLevelChange = { noiseLevel = it },
                onToggleTimerMode = { sw -> timerRunning = false; isStopwatchMode = sw },
                onSelectPresetMinutes = { min ->
                    timerRunning = false; isStopwatchMode = false
                    selectedPresetMinutes = min; timerSecondsLeft = min * 60
                },
                onToggleTimerRun = {
                    if (!isStopwatchMode && timerSecondsLeft == 0) timerSecondsLeft = selectedPresetMinutes * 60
                    timerRunning = !timerRunning
                },
                onResetTimer = {
                    timerRunning = false
                    if (isStopwatchMode) stopwatchSeconds = 0 else timerSecondsLeft = selectedPresetMinutes * 60
                },
                onPickFairStudent = {
                    val eligible = if (excludeAbsentToday) students.filter { it.id !in absentTodayIds } else students
                    if (eligible.isEmpty()) {
                        feedbackMessage = "دانش‌آموز واجد شرایطی برای قرعه‌کشی وجود ندارد."
                    } else {
                        val remaining = eligible.filter { it.id !in drawnStudentIds }
                        val pool = if (remaining.isNotEmpty()) remaining else {
                            persistDrawIds(emptySet())
                            eligible
                        }
                        pool.randomOrNull()?.let { chosen ->
                            pickedStudent = chosen
                            persistDrawIds(drawnStudentIds + chosen.id)
                        }
                    }
                },
                onResetDrawRound = {
                    persistDrawIds(emptySet())
                    pickedStudent = null
                    feedbackMessage = "دور جدید قرعه‌کشی شروع شد."
                },
                onAwardStarPicked = { stu ->
                    activeClass?.let { cls ->
                        classToolsRepo.awardStar(stu.id, cls.id, "مشارکت کلاسی", todayShamsi)
                        refreshAll()
                        feedbackMessage = "ستاره مشارکت برای «${stu.firstName} ${stu.lastName}» ثبت شد."
                    }
                },
                onAdjustTeamScore = { team, delta ->
                    teamScores[team] = ((teamScores[team] ?: 0) + delta).coerceAtLeast(0)
                    persistTeamScores()
                },
                onAwardStarWinningGroups = {
                    val cls = activeClass ?: return@toolsInteractiveTabItems
                    val maxScore = groups.maxOfOrNull { teamScores[it.title] ?: 0 } ?: 0
                    val winners = groups.filter { (teamScores[it.title] ?: 0) == maxScore && maxScore > 0 && it.memberIds.isNotEmpty() }
                    var awardedCount = 0
                    winners.forEach { grp ->
                        grp.memberIds.forEach { studentId ->
                            classToolsRepo.awardStar(studentId, cls.id, "برتری گروهی (${grp.title})", todayShamsi)
                            awardedCount++
                        }
                    }
                    if (awardedCount > 0) {
                        refreshAll()
                        feedbackMessage = "برای ${awardedCount.toPersianDigits()} عضو گروه برتر ستاره تشویقی ثبت شد."
                    }
                },
                onResetTeamScores = {
                    teamScores.clear()
                    persistTeamScores()
                    feedbackMessage = "امتیاز گروه‌ها صفر شد."
                }
            )

            1 -> toolsCalculatorsTabItems(defaultDateShamsi = todayShamsi)

            2 -> toolsFilesAndPdfTabItems(
                activeClass = activeClass,
                students = students,
                selectedImageUris = selectedImageUris,
                pdfDocTitle = pdfDocTitle,
                checklistTitle = checklistTitle,
                checklistColumns = checklistColumns,
                blankRowCount = blankRowCount,
                onBlankRowCountChange = { blankRowCount = it },
                onPdfTitleChange = { pdfDocTitle = it },
                onPickImages = { pickImagesLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onRemoveImageAt = { idx ->
                    if (idx in selectedImageUris.indices) {
                        selectedImageUris = selectedImageUris.toMutableList().also { it.removeAt(idx) }
                    }
                },
                onMoveImage = { from, to ->
                    if (from in selectedImageUris.indices && to in selectedImageUris.indices) {
                        val copy = selectedImageUris.toMutableList()
                        val item = copy.removeAt(from)
                        copy.add(to, item)
                        selectedImageUris = copy
                    }
                },
                onClearImages = { selectedImageUris = emptyList() },
                onExportImagesPdf = {
                    val urisCopy = selectedImageUris
                    val docTitleCopy = pdfDocTitle
                    val schoolCopy = resolveSchoolName()
                    val classTitleCopy = activeClass?.title.orEmpty()
                    pendingPdfPreview = PdfPreviewRequest(
                        title = docTitleCopy.ifBlank { "فایل تصاویر" },
                        suggestedFileName = "${docTitleCopy.ifBlank { "images" }}.pdf",
                        badgeText = "تبدیل تصاویر",
                        successMessage = "فایل PDF تصاویر ساخته و ذخیره شد."
                    ) { ctx, uri ->
                        TeacherPdfAndShareUtils.exportImagesToPdf(
                            context = ctx,
                            destination = uri,
                            imageUris = urisCopy,
                            docTitle = docTitleCopy,
                            schoolName = schoolCopy,
                            classTitle = classTitleCopy,
                            dateShamsi = todayShamsi
                        )
                    }
                },
                onShareImagesPdf = {
                    runCatching {
                        TeacherPdfAndShareUtils.shareCachePdf(context, "images_bundle.pdf") { uri ->
                            TeacherPdfAndShareUtils.exportImagesToPdf(
                                context = context,
                                destination = uri,
                                imageUris = selectedImageUris,
                                docTitle = pdfDocTitle,
                                schoolName = resolveSchoolName(),
                                classTitle = activeClass?.title.orEmpty(),
                                dateShamsi = todayShamsi
                            )
                        }
                    }.onFailure { feedbackMessage = it.message ?: "ارسال PDF ناموفق بود." }
                },
                onChecklistTitleChange = { checklistTitle = it },
                onChecklistColumnsChange = { checklistColumns = it },
                onExportChecklistPdf = {
                    val (rows, cols) = buildChecklistArgs()
                    val titleCopy = checklistTitle.ifBlank { "جدول کلاسی" }
                    val schoolCopy = resolveSchoolName()
                    val gradeCopy = activeClass?.grade.orEmpty()
                    val classTitleCopy = activeClass?.title.orEmpty()
                    val teacherCopy = resolveTeacherName()
                    pendingPdfPreview = PdfPreviewRequest(
                        title = titleCopy,
                        suggestedFileName = "${checklistTitle.ifBlank { "checklist" }}.pdf",
                        badgeText = "جدول کلاسی",
                        successMessage = "جدول کلاسی PDF ذخیره شد."
                    ) { ctx, uri ->
                        TeacherPdfAndShareUtils.exportTableChecklistPdf(
                            context = ctx,
                            destination = uri,
                            title = titleCopy,
                            subtitle = classTitleCopy,
                            rowLabels = rows,
                            columnHeaders = cols,
                            schoolName = schoolCopy,
                            gradeLabel = gradeCopy,
                            classTitle = classTitleCopy,
                            dateShamsi = todayShamsi,
                            teacherName = teacherCopy
                        )
                    }
                },
                onShareChecklistPdf = {
                    runCatching {
                        val (rows, cols) = buildChecklistArgs()
                        TeacherPdfAndShareUtils.shareCachePdf(context, "class_checklist.pdf") { uri ->
                            TeacherPdfAndShareUtils.exportTableChecklistPdf(
                                context = context,
                                destination = uri,
                                title = checklistTitle.ifBlank { "جدول کلاسی" },
                                subtitle = activeClass?.title.orEmpty(),
                                rowLabels = rows,
                                columnHeaders = cols,
                                schoolName = resolveSchoolName(),
                                gradeLabel = activeClass?.grade.orEmpty(),
                                classTitle = activeClass?.title.orEmpty(),
                                dateShamsi = todayShamsi,
                                teacherName = resolveTeacherName()
                            )
                        }
                    }.onFailure { feedbackMessage = it.message ?: "ارسال جدول PDF ناموفق بود." }
                }
            )

            else -> toolsProductivityItems(
                subTab = prodSubTab,
                todayShamsi = todayShamsi,
                activeClassId = activeClass?.id,
                searchQuery = prodSearchQuery,
                taskFilter = taskFilter,
                eventCategoryFilter = eventCategoryFilter,
                financeFilter = financeFilter,
                tasks = tasks,
                notes = notes,
                events = events,
                financeItems = financeItems,
                financeSummary = financeSummary,
                onSelectSubTab = { prodSubTab = it; prodSearchQuery = "" },
                onSearchChange = { prodSearchQuery = it },
                onTaskFilterChange = { taskFilter = it },
                onEventCategoryFilterChange = { eventCategoryFilter = it },
                onFinanceFilterChange = { financeFilter = it },
                onAddTask = { editingTask = null; showTaskDialog = true },
                onToggleTask = { t -> opsRepo.setTeacherTaskCompleted(t.id, !t.completed); refreshAll() },
                onEditTask = { editingTask = it; showTaskDialog = true },
                onRequestDeleteTask = { pendingDelete = PendingToolsDelete.Task(it) },
                onRequestClearCompletedTasks = { pendingDelete = PendingToolsDelete.CompletedTasks },
                onAddNote = { editingNote = null; showNoteDialog = true },
                onEditNote = { editingNote = it; showNoteDialog = true },
                onShareNote = { n -> TeacherPdfAndShareUtils.sharePlainText(context, n.title, "${n.title}\n\n${n.body}") },
                onRequestDeleteNote = { pendingDelete = PendingToolsDelete.Note(it) },
                onAddEvent = { editingEvent = null; showEventDialog = true },
                onEditEvent = { editingEvent = it; showEventDialog = true },
                onRequestDeleteEvent = { pendingDelete = PendingToolsDelete.Event(it) },
                onAddFinance = { editingFinance = null; showFinanceDialog = true },
                onEditFinance = { editingFinance = it; showFinanceDialog = true },
                onRequestDeleteFinance = { pendingDelete = PendingToolsDelete.Finance(it) },
                onExportFinancePdf = {
                    val itemsCopy = financeItems
                    val summaryCopy = financeSummary
                    val schoolCopy = resolveSchoolName()
                    val gradeCopy = activeClass?.grade.orEmpty()
                    val classTitleCopy = activeClass?.title.orEmpty()
                    val teacherCopy = resolveTeacherName()
                    pendingPdfPreview = PdfPreviewRequest(
                        title = "گزارش صندوق کلاس ${classTitleCopy.ifBlank { "" }}".trim(),
                        suggestedFileName = "finance_${classTitleCopy.ifBlank { "class" }}.pdf",
                        badgeText = "گزارش مالی",
                        successMessage = "گزارش رسمی PDF صندوق ذخیره شد."
                    ) { ctx, uri ->
                        TeacherPdfAndShareUtils.exportFinanceLedgerPdf(
                            context = ctx,
                            destination = uri,
                            items = itemsCopy,
                            summary = summaryCopy,
                            schoolName = schoolCopy,
                            gradeLabel = gradeCopy,
                            classTitle = classTitleCopy,
                            dateShamsi = todayShamsi,
                            teacherName = teacherCopy
                        )
                    }
                },
                onShareFinanceReport = {
                    val sections = buildFinancePdfSections()
                    val reportText = buildString {
                        appendLine("گزارش صندوق کلاس ${activeClass?.title.orEmpty()} (${todayShamsi.toPersianDigits()})")
                        sections.forEach { (secTitle, secBody) ->
                            appendLine("\n$secTitle")
                            appendLine(secBody)
                        }
                    }
                    TeacherPdfAndShareUtils.sharePlainText(context, "گزارش صندوق کلاس", reportText)
                }
            )
        }
    }

    if (showTaskDialog) {
        SimpleTaskDialog(editingTask, todayShamsi, { showTaskDialog = false }) { title, details, priority, dueAt ->
            opsRepo.saveTeacherTask(editingTask?.id, title, details, priority, dueAt)
            showTaskDialog = false; refreshAll(); feedbackMessage = "کار ذخیره شد."
        }
    }
    if (showNoteDialog) {
        SimpleNoteDialog(editingNote, { showNoteDialog = false }) { title, body ->
            opsRepo.saveTeacherNote(editingNote?.id, title, body)
            showNoteDialog = false; refreshAll(); feedbackMessage = "یادداشت ذخیره شد."
        }
    }
    if (showEventDialog) {
        SimpleEventDialog(editingEvent, todayShamsi, { showEventDialog = false }) { title, date, desc, cat ->
            opsRepo.saveEvent(editingEvent?.id, title, date, desc, cat)
            showEventDialog = false; refreshAll(); feedbackMessage = "رویداد ذخیره شد."
        }
    }
    if (showFinanceDialog) {
        SimpleFinanceDialog(editingFinance, todayShamsi, { showFinanceDialog = false }) { title, amount, dir, date, note ->
            val current = editingFinance
            if (current == null) opsRepo.addClassFinance(activeClass?.id, title, amount, dir, date, note)
            else opsRepo.updateClassFinance(current.id, title, amount, dir, date, note)
            showFinanceDialog = false; refreshAll()
            feedbackMessage = if (current == null) "تراکنش مالی ثبت شد." else "تراکنش مالی ویرایش شد."
        }
    }

    pendingDelete?.let { del ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text(del.title, fontWeight = FontWeight.Bold) },
            text = { Text(del.message) },
            confirmButton = {
                Button(
                    onClick = {
                        when (del) {
                            is PendingToolsDelete.Task -> { opsRepo.deleteTeacherTask(del.item.id); feedbackMessage = "کار حذف شد." }
                            is PendingToolsDelete.CompletedTasks -> {
                                val count = opsRepo.deleteCompletedTeacherTasks()
                                feedbackMessage = "${count.toPersianDigits()} کار انجام‌شده حذف شد."
                            }
                            is PendingToolsDelete.Note -> { opsRepo.deleteTeacherNote(del.item.id); feedbackMessage = "یادداشت حذف شد." }
                            is PendingToolsDelete.Event -> { opsRepo.deleteEvent(del.item.id); feedbackMessage = "رویداد حذف شد." }
                            is PendingToolsDelete.Finance -> { opsRepo.deleteClassFinance(del.item.id); feedbackMessage = "تراکنش حذف شد." }
                        }
                        pendingDelete = null
                        refreshAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = Color.White)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("انصراف", color = MoalemYarColors.Ivory) } }
        )
    }

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = { feedbackMessage = it }
        )
    }
}
