package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.ClassEventItem
import ir.moalemyar.app.data.local.ClassFinanceItem
import ir.moalemyar.app.data.local.ClassFinanceSummary
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.TeacherNoteItem
import ir.moalemyar.app.data.local.TeacherTaskItem
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import kotlinx.coroutines.delay

private fun newToolsCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

@Composable
fun ToolsScreen(
    selectedClassId: Long?,
    onSelectClass: (Long) -> Unit,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val classToolsRepo = remember { LocalClassToolsRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var prodSubTab by remember { mutableIntStateOf(0) }
    var localRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    // Timer & Interactive state
    var isStopwatchMode by remember { mutableStateOf(false) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerSecondsLeft by remember { mutableIntStateOf(300) }
    var stopwatchSeconds by remember { mutableIntStateOf(0) }
    var drawnStudentIds by remember(selectedClassId) { mutableStateOf(emptySet<Long>()) }
    var pickedStudent by remember(selectedClassId) { mutableStateOf<LocalStudent?>(null) }
    val teamScores = remember { mutableStateMapOf<String, Int>() }

    // PDF state
    var selectedImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pdfDocTitle by remember { mutableStateOf("جزوه کلاسی") }
    var checklistTitle by remember { mutableStateOf("چک‌لیست کلاسی") }
    var checklistColumns by remember { mutableStateOf("شنبه، یکشنبه، دوشنبه، سه‌شنبه، چهارشنبه") }

    // Dialogs
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TeacherTaskItem?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<TeacherNoteItem?>(null) }
    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<ClassEventItem?>(null) }
    var showFinanceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning, isStopwatchMode) {
        while (timerRunning) {
            delay(1000L)
            if (isStopwatchMode) stopwatchSeconds++
            else if (timerSecondsLeft > 0) timerSecondsLeft--
            else {
                timerRunning = false
                feedbackMessage = "زمان تعیین‌شده به پایان رسید!"
            }
        }
    }

    val todayShamsi = remember { formatNumericPersianDate(newToolsCal()) }
    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val students = remember(activeClass?.id, dataVersion, localRefresh) { activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty() }
    val groups = remember(activeClass?.id, dataVersion, localRefresh) { activeClass?.let { classToolsRepo.getClassGroups(it.id) }.orEmpty() }

    val tasks = remember(dataVersion, localRefresh) { opsRepo.getTeacherTasks() }
    val notes = remember(dataVersion, localRefresh) { opsRepo.getTeacherNotes() }
    val events = remember(dataVersion, localRefresh) { opsRepo.getEvents() }
    val financeItems = remember(activeClass?.id, dataVersion, localRefresh) { opsRepo.getClassFinance(activeClass?.id) }
    val financeSummary = remember(activeClass?.id, dataVersion, localRefresh) { opsRepo.getFinanceSummary(activeClass?.id) }

    val pickImagesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) {
            selectedImageUris = selectedImageUris + uris
            feedbackMessage = "${uris.size.toPersianDigits()} تصویر انتخاب شد."
        }
    }
    val imagesPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) {
            runCatching { TeacherPdfAndShareUtils.exportImagesToPdf(context, uri, selectedImageUris, pdfDocTitle) }
                .onSuccess { feedbackMessage = "فایل PDF تصاویر ساخته و ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ساخت PDF ناموفق بود." }
        }
    }
    val checklistPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val rows = if (students.isNotEmpty()) students.map { "${it.firstName} ${it.lastName}" } else (1..25).map { "ردیف ${it.toPersianDigits()}" }
                val cols = checklistColumns.split('،', ',').map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه") }
                TeacherPdfAndShareUtils.exportTableChecklistPdf(
                    context = context,
                    destination = uri,
                    title = checklistTitle.ifBlank { "جدول کلاسی" },
                    subtitle = activeClass?.title ?: "کلاس",
                    rowLabels = rows,
                    columnHeaders = cols
                )
            }.onSuccess { feedbackMessage = "جدول کلاسی PDF ذخیره شد." }
                .onFailure { feedbackMessage = it.message ?: "ساخت جدول ناموفق بود." }
        }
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
                    onClick = { selectedTab = 3; prodSubTab = 0 }
                )
                ModernKpiTile(
                    title = "یادداشت‌ها",
                    value = notes.size.toString(),
                    iconRes = R.drawable.profile,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3; prodSubTab = 1 }
                )
                ModernKpiTile(
                    title = "رویدادها",
                    value = events.size.toString(),
                    iconRes = R.drawable.notifications,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 3; prodSubTab = 2 }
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
                isStopwatchMode = isStopwatchMode,
                timerRunning = timerRunning,
                timerSecondsLeft = timerSecondsLeft,
                stopwatchSeconds = stopwatchSeconds,
                drawnStudentIds = drawnStudentIds,
                pickedStudent = pickedStudent,
                teamScores = teamScores,
                onToggleTimerMode = { sw -> timerRunning = false; isStopwatchMode = sw },
                onSelectPresetMinutes = { min -> timerRunning = false; isStopwatchMode = false; timerSecondsLeft = min * 60 },
                onToggleTimerRun = { timerRunning = !timerRunning },
                onResetTimer = { timerRunning = false; if (isStopwatchMode) stopwatchSeconds = 0 else timerSecondsLeft = 300 },
                onPickFairStudent = {
                    val remaining = students.filter { it.id !in drawnStudentIds }
                    val pool = if (remaining.isNotEmpty()) remaining else {
                        drawnStudentIds = emptySet()
                        students
                    }
                    pool.randomOrNull()?.let { chosen ->
                        pickedStudent = chosen
                        drawnStudentIds = drawnStudentIds + chosen.id
                    }
                },
                onResetDrawRound = { drawnStudentIds = emptySet(); pickedStudent = null },
                onAwardStarPicked = { stu ->
                    activeClass?.let { cls ->
                        classToolsRepo.awardStar(stu.id, cls.id, "مشارکت کلاسی", todayShamsi)
                        refreshAll()
                        feedbackMessage = "ستاره مشارکت برای «${stu.firstName} ${stu.lastName}» ثبت شد."
                    }
                },
                onAdjustTeamScore = { team, delta -> teamScores[team] = ((teamScores[team] ?: 0) + delta).coerceAtLeast(0) },
                onResetTeamScores = { teamScores.clear() }
            )

            1 -> toolsCalculatorsTabItems(defaultDateShamsi = todayShamsi)

            2 -> toolsFilesAndPdfTabItems(
                activeClass = activeClass,
                students = students,
                selectedImageUris = selectedImageUris,
                pdfDocTitle = pdfDocTitle,
                checklistTitle = checklistTitle,
                checklistColumns = checklistColumns,
                onPdfTitleChange = { pdfDocTitle = it },
                onPickImages = { pickImagesLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onClearImages = { selectedImageUris = emptyList() },
                onExportImagesPdf = { imagesPdfLauncher.launch("${pdfDocTitle.ifBlank { "images" }}.pdf") },
                onChecklistTitleChange = { checklistTitle = it },
                onChecklistColumnsChange = { checklistColumns = it },
                onExportChecklistPdf = { checklistPdfLauncher.launch("${checklistTitle.ifBlank { "checklist" }}.pdf") }
            )

            else -> toolsProductivityItems(
                subTab = prodSubTab,
                tasks = tasks,
                notes = notes,
                events = events,
                financeItems = financeItems,
                financeSummary = financeSummary,
                onSelectSubTab = { prodSubTab = it },
                onAddTask = { editingTask = null; showTaskDialog = true },
                onToggleTask = { t -> opsRepo.setTeacherTaskCompleted(t.id, !t.completed); refreshAll() },
                onEditTask = { editingTask = it; showTaskDialog = true },
                onDeleteTask = { opsRepo.deleteTeacherTask(it.id); refreshAll() },
                onAddNote = { editingNote = null; showNoteDialog = true },
                onEditNote = { editingNote = it; showNoteDialog = true },
                onShareNote = { n -> TeacherPdfAndShareUtils.sharePlainText(context, n.title, "${n.title}\n\n${n.body}") },
                onDeleteNote = { opsRepo.deleteTeacherNote(it.id); refreshAll() },
                onAddEvent = { editingEvent = null; showEventDialog = true },
                onEditEvent = { editingEvent = it; showEventDialog = true },
                onDeleteEvent = { opsRepo.deleteEvent(it.id); refreshAll() },
                onAddFinance = { showFinanceDialog = true },
                onDeleteFinance = { opsRepo.deleteClassFinance(it.id); refreshAll() }
            )
        }
    }

    if (showTaskDialog) {
        SimpleTaskDialog(editingTask, { showTaskDialog = false }) { title, details, priority ->
            opsRepo.saveTeacherTask(editingTask?.id, title, details, priority)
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
            showEventDialog = false; refreshAll(); feedbackMessage = "رویداد ثبت شد."
        }
    }
    if (showFinanceDialog) {
        SimpleFinanceDialog(todayShamsi, { showFinanceDialog = false }) { title, amount, dir, date, note ->
            opsRepo.addClassFinance(activeClass?.id, title, amount, dir, date, note)
            showFinanceDialog = false; refreshAll(); feedbackMessage = "تراکنش مالی ثبت شد."
        }
    }
}

private fun LazyListScope.toolsProductivityItems(
    subTab: Int,
    tasks: List<TeacherTaskItem>,
    notes: List<TeacherNoteItem>,
    events: List<ClassEventItem>,
    financeItems: List<ClassFinanceItem>,
    financeSummary: ClassFinanceSummary,
    onSelectSubTab: (Int) -> Unit,
    onAddTask: () -> Unit,
    onToggleTask: (TeacherTaskItem) -> Unit,
    onEditTask: (TeacherTaskItem) -> Unit,
    onDeleteTask: (TeacherTaskItem) -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (TeacherNoteItem) -> Unit,
    onShareNote: (TeacherNoteItem) -> Unit,
    onDeleteNote: (TeacherNoteItem) -> Unit,
    onAddEvent: () -> Unit,
    onEditEvent: (ClassEventItem) -> Unit,
    onDeleteEvent: (ClassEventItem) -> Unit,
    onAddFinance: () -> Unit,
    onDeleteFinance: (ClassFinanceItem) -> Unit
) {
    item {
        ModernSubSegmentedToggle(
            options = listOf("کارها", "یادداشت", "رویدادها", "صندوق"),
            selectedIndex = subTab,
            onSelect = onSelectSubTab
        )
    }
    item {
        val btnText = when (subTab) {
            0 -> "افزودن کار جدید"
            1 -> "یادداشت جدید"
            2 -> "ثبت رویداد جدید"
            else -> "ثبت درآمد / هزینه"
        }
        Button(
            onClick = {
                when (subTab) {
                    0 -> onAddTask()
                    1 -> onAddNote()
                    2 -> onAddEvent()
                    else -> onAddFinance()
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(4.dp))
            Text(btnText, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }

    when (subTab) {
        0 -> {
            if (tasks.isEmpty()) item { Text("فهرست کارهای روزانه معلم خالی است.", color = MoalemYarColors.Ivory, fontSize = 12.sp) }
            items(tasks, key = { it.id }) { task ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { onToggleTask(task) }) {
                            Icon(if (task.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank, contentDescription = "تغییر وضعیت", tint = MoalemYarColors.Emerald)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (task.details.isNotBlank()) Text(task.details, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onEditTask(task) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = { onDeleteTask(task) }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
        1 -> {
            if (notes.isEmpty()) item { Text("یادداشتی ثبت نشده است.", color = MoalemYarColors.Ivory, fontSize = 12.sp) }
            items(notes, key = { it.id }) { note ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(note.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        if (note.body.isNotBlank()) Text(note.body, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onShareNote(note) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(14.dp)); Spacer(Modifier.size(4.dp)); Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onEditNote(note) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) { Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp) }
                            OutlinedButton(onClick = { onDeleteNote(note) }, shape = RoundedCornerShape(10.dp)) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(15.dp)) }
                        }
                    }
                }
            }
        }
        2 -> {
            if (events.isEmpty()) item { Text("رویداد یا مناسبتی ثبت نشده است.", color = MoalemYarColors.Ivory, fontSize = 12.sp) }
            items(events, key = { it.id }) { ev ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            Text("${ev.category} • ${ev.eventDateShamsi.toPersianDigits()}", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                            if (ev.description.isNotBlank()) Text(ev.description, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onEditEvent(ev) }) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = { onDeleteEvent(ev) }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
        else -> {
            item {
                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(MoalemYarColors.Emerald).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("دریافتی: ${financeSummary.totalIncome.toString().toPersianDigits()} تومان", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("هزینه: ${financeSummary.totalExpense.toString().toPersianDigits()}", color = MoalemYarColors.OnDark, fontSize = 11.sp)
                    Text("مانده: ${financeSummary.balance.toString().toPersianDigits()}", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (financeItems.isEmpty()) item { Text("تراکنش مالی برای صندوق کلاس ثبت نشده است.", color = MoalemYarColors.Ivory, fontSize = 12.sp) }
            items(financeItems, key = { it.id }) { fin ->
                val isInc = fin.direction == "income"
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fin.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("${if (isInc) "دریافتی" else "هزینه"} • ${fin.dateShamsi.toPersianDigits()}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        }
                        Text("${if (isInc) "+" else "-"}${fin.amount.toString().toPersianDigits()}", color = if (isInc) MoalemYarColors.Emerald else Color(0xFF9E2A2B), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        IconButton(onClick = { onDeleteFinance(fin) }) { Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleTaskDialog(existing: TeacherTaskItem?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var details by remember(existing) { mutableStateOf(existing?.details.orEmpty()) }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "normal") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = MoalemYarColors.ForestDeep, titleContentColor = MoalemYarColors.GoldLight, textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "کار جدید" else "ویرایش کار", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان کار") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(details, { details = it }, label = { Text("توضیحات") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                ModernSubSegmentedToggle(listOf("فوری", "عادی", "کم"), when (priority) { "high" -> 0; "low" -> 2; else -> 1 }) {
                    priority = when (it) { 0 -> "high"; 2 -> "low"; else -> "normal" }
                }
            }
        },
        confirmButton = { Button(onClick = { if (title.isNotBlank()) onSave(title, details, priority) }, colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
private fun SimpleNoteDialog(existing: TeacherNoteItem?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember(existing) { mutableStateOf(existing?.body.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = MoalemYarColors.ForestDeep, titleContentColor = MoalemYarColors.GoldLight, textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "یادداشت جدید" else "ویرایش یادداشت", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(body, { body = it }, label = { Text("متن یادداشت") }, minLines = 4, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { if (title.isNotBlank()) onSave(title, body) }, colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
private fun SimpleEventDialog(existing: ClassEventItem?, defaultDate: String, onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var date by remember(existing) { mutableStateOf(existing?.eventDateShamsi.orEmpty().ifBlank { defaultDate }) }
    var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var cat by remember(existing) { mutableStateOf(existing?.category ?: "کلاسی") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = MoalemYarColors.ForestDeep, titleContentColor = MoalemYarColors.GoldLight, textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت رویداد" else "ویرایش رویداد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان رویداد / مناسبت") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date.toPersianDigits(), { date = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(cat, { cat = it }, label = { Text("دسته‌بندی (مناسبت، اردو، جلسه)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("توضیحات") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { if (title.isNotBlank()) onSave(title, date, desc, cat) }, colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
private fun SimpleFinanceDialog(defaultDate: String, onDismiss: () -> Unit, onSave: (String, Long, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var dir by remember { mutableStateOf("expense") }
    var date by remember { mutableStateOf(defaultDate) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = MoalemYarColors.ForestDeep, titleContentColor = MoalemYarColors.GoldLight, textContentColor = MoalemYarColors.Ivory,
        title = { Text("ثبت تراکنش صندوق کلاس", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSubSegmentedToggle(listOf("هزینه", "دریافتی"), if (dir == "expense") 0 else 1) { dir = if (it == 0) "expense" else "income" }
                OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amountStr.toPersianDigits(), { amountStr = it }, label = { Text("مبلغ (تومان)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date.toPersianDigits(), { date = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("یادداشت") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toAsciiDigits().toLongOrNull() ?: 0L
                    if (title.isNotBlank() && amt > 0L) onSave(title, amt, dir, date, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}
