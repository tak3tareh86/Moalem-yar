package ir.moalemyar.app.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioDocumentMetadata
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.data.local.StudioUndoHistory
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.ModernSearchField
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.delay

@Composable
fun StudioProjectEditorScreen(
    project: StudioProjectRecord,
    onBack: () -> Unit,
    onSave: (StudioProjectRecord) -> Unit,
    onPreview: () -> Unit,
    onStartStudy: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val studioRepo = remember { StudioRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }

    var currentProject by remember { mutableStateOf(project) }
    var lastSavedProject by remember { mutableStateOf(project) }
    var pendingTextProject by remember { mutableStateOf<StudioProjectRecord?>(null) }
    var historyVersion by remember { mutableIntStateOf(0) }
    val undoHistory = remember { StudioUndoHistory<StudioProjectRecord>().apply { pushSnapshot(project) } }

    var showMetadataDialog by remember { mutableStateOf(false) }
    var showAddBlockDialog by remember { mutableStateOf(false) }
    var showQuestionBankDialog by remember { mutableStateOf(false) }
    var showExportExamDialog by remember { mutableStateOf(false) }
    var showThemePickerDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val classes = remember { teacherRepo.getClasses() }
    val subjects = remember { classes.flatMap { teacherRepo.getClassSubjects(it.id, it.grade).map { s -> s.title } }.distinct() }

    fun flushPendingText() {
        val pending = pendingTextProject
        if (pending != null) {
            pendingTextProject = null
            if (pending != lastSavedProject) {
                undoHistory.pushSnapshot(pending)
                historyVersion++
                lastSavedProject = pending
                onSave(pending)
            }
        }
    }

    fun commitImmediate(next: StudioProjectRecord) {
        flushPendingText()
        undoHistory.pushSnapshot(next)
        historyVersion++
        currentProject = next
        lastSavedProject = next
        onSave(next)
    }

    fun scheduleTextCommit(next: StudioProjectRecord) {
        currentProject = next
        pendingTextProject = next
    }

    LaunchedEffect(pendingTextProject) {
        val target = pendingTextProject ?: return@LaunchedEffect
        delay(600L)
        if (pendingTextProject == target) {
            pendingTextProject = null
            if (target != lastSavedProject) {
                undoHistory.pushSnapshot(target)
                historyVersion++
                lastSavedProject = target
                onSave(target)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { flushPendingText() }
    }

    // Read historyVersion to refresh Undo/Redo enabled states
    val canUndo = remember(historyVersion) { undoHistory.canUndo }
    val canRedo = remember(historyVersion) { undoHistory.canRedo }
    val isCompleted = currentProject.status == "completed"
    val activeTheme = currentProject.pageSettings.visualTheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // نوار بالای ویرایشگر
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    flushPendingText()
                    onBack()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Forest, contentColor = MoalemYarColors.GoldLight),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("بازگشت", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                text = currentProject.title.ifBlank { "ویرایش محتوا" },
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            )
            IconButton(
                onClick = {
                    flushPendingText()
                    val prev = undoHistory.undo(currentProject)
                    if (prev != null) {
                        currentProject = prev
                        lastSavedProject = prev
                        historyVersion++
                        onSave(prev)
                    }
                },
                enabled = canUndo
            ) {
                Icon(
                    Icons.Default.Undo,
                    contentDescription = "برگشت (Undo)",
                    tint = if (canUndo) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = {
                    flushPendingText()
                    val next = undoHistory.redo(currentProject)
                    if (next != null) {
                        currentProject = next
                        lastSavedProject = next
                        historyVersion++
                        onSave(next)
                    }
                },
                enabled = canRedo
            ) {
                Icon(
                    Icons.Default.Redo,
                    contentDescription = "تکرار (Redo)",
                    tint = if (canRedo) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Button(
                onClick = {
                    flushPendingText()
                    onPreview()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // نوار وضعیت، پوسته سریع و دکمه‌های اکشن
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // نشان وضعیت (پیش‌نویس / تکمیل‌شده)
            Surface(
                onClick = {
                    val nextStatus = if (isCompleted) "draft" else "completed"
                    commitImmediate(currentProject.copy(status = nextStatus))
                    feedbackMessage = if (nextStatus == "completed") "سند به عنوان تکمیل‌شده علامت‌گذاری شد." else "سند به حالت پیش‌نویس بازگشت."
                },
                shape = RoundedCornerShape(12.dp),
                color = if (isCompleted) MoalemYarColors.Emerald else MoalemYarColors.Forest,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, if (isCompleted) MoalemYarColors.Gold else MoalemYarColors.DividerGold, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (isCompleted) Icons.Default.CheckCircle else Icons.Default.Edit,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        if (isCompleted) "تکمیل‌شده" else "پیش‌نویس",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // انتخاب سریع پوسته بصری
            Surface(
                onClick = { showThemePickerDialog = true },
                shape = RoundedCornerShape(12.dp),
                color = MoalemYarColors.Forest,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(1.dp, parseStudioHexColor(activeTheme.accentHex), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(parseStudioHexColor(activeTheme.primaryHex)))
                    Icon(Icons.Default.Palette, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                    Text(activeTheme.persianLabel, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = { showMetadataDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("سربرگ و متادیتا", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
            }
            if (currentProject.editorKind in setOf(StudioEditorKind.WORKSHEET, StudioEditorKind.MATH)) {
                OutlinedButton(
                    onClick = { showQuestionBankDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.QuestionAnswer, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("بانک سؤال", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                }
            }
            if (currentProject.editorKind == StudioEditorKind.WORKSHEET) {
                OutlinedButton(
                    onClick = { showExportExamDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("ارسال به آزمون", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                }
            }
        }

        if (pendingTextProject != null) {
            Text(
                "در حال ذخیره‌سازی تغییرات...",
                color = MoalemYarColors.GoldLight.copy(alpha = 0.8f),
                fontSize = 10.sp
            )
        }

        feedbackMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.Emerald)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(msg.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 11.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { feedbackMessage = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("بستن", color = MoalemYarColors.GoldLight)
                }
            }
        }

        // نمایش ویرایشگر تخصصی بر اساس نوع پروژه
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val payload = currentProject.payload) {
                is StudioPayload.WorksheetPayload -> {
                    if (currentProject.editorKind == StudioEditorKind.MATH) {
                        StudioMathEditorSection(
                            payload = payload,
                            onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                            onTextUpdate = { next -> scheduleTextCommit(currentProject.copy(payload = next)) }
                        )
                    } else {
                        val blocks = payload.blocks
                        var blockSearchQuery by remember { mutableStateOf("") }
                        val totalPoints = remember(blocks) {
                            blocks.filter {
                                it.type in setOf(
                                    StudioBlockType.QUESTION,
                                    StudioBlockType.SHORT_ANSWER,
                                    StudioBlockType.LONG_ANSWER,
                                    StudioBlockType.MULTIPLE_CHOICE,
                                    StudioBlockType.TRUE_FALSE,
                                    StudioBlockType.FILL_IN_BLANK,
                                    StudioBlockType.MATCHING,
                                    StudioBlockType.MATH_EXPRESSION
                                )
                            }.sumOf { it.points.toDouble() }.toFloat()
                        }
                        val totalPtsLabel = remember(totalPoints) {
                            if (totalPoints % 1f == 0f) totalPoints.toInt().toPersianDigits()
                            else String.format(java.util.Locale.US, "%.1f", totalPoints).replace('.', '٫').toPersianDigits()
                        }
                        val indexedVisibleBlocks = remember(blocks, blockSearchQuery) {
                            val q = blockSearchQuery.trim()
                            blocks.mapIndexed { idx, b -> idx to b }.filter { (_, b) ->
                                q.isBlank() || b.text.contains(q, ignoreCase = true) || b.type.persianLabel.contains(q, ignoreCase = true)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 32.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "فهرست بخش‌ها (${blocks.size.toPersianDigits()} بلوک)",
                                            color = MoalemYarColors.Ivory,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (totalPoints > 0f) {
                                            Text(
                                                text = "جمع بارم کل: $totalPtsLabel امتیاز",
                                                color = MoalemYarColors.GoldLight,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { showAddBlockDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("studio_add_block_btn")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("افزودن بلوک جدید", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }

                            if (blocks.size >= 4) {
                                item {
                                    OutlinedTextField(
                                        value = blockSearchQuery,
                                        onValueChange = { blockSearchQuery = it },
                                        placeholder = { Text("جست‌وجو در سؤالات یا نوع بلوک...", fontSize = 11.5.sp) },
                                        singleLine = true,
                                        colors = myClassFieldColors(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (blocks.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("هنوز هیچ بلوکی به این کاربرگ اضافه نشده است.", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Button(
                                                onClick = { showAddBlockDialog = true },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("افزودن اولین بخش")
                                            }
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(indexedVisibleBlocks, key = { _, pair -> pair.second.id }) { _, (idx, block) ->
                                    StudioBlockCard(
                                        block = block,
                                        index = idx,
                                        totalCount = blocks.size,
                                        onTextChange = { updated ->
                                            val latest = (currentProject.payload as? StudioPayload.WorksheetPayload) ?: return@StudioBlockCard
                                            val nextBlocks = latest.blocks.toMutableList().apply { if (idx < size) set(idx, updated) }
                                            scheduleTextCommit(currentProject.copy(payload = latest.copy(blocks = nextBlocks)))
                                        },
                                        onStructuralChange = { updated ->
                                            val latest = (currentProject.payload as? StudioPayload.WorksheetPayload) ?: return@StudioBlockCard
                                            val nextBlocks = latest.blocks.toMutableList().apply { if (idx < size) set(idx, updated) }
                                            commitImmediate(currentProject.copy(payload = latest.copy(blocks = nextBlocks)))
                                        },
                                        onMoveUp = {
                                            val latest = (currentProject.payload as? StudioPayload.WorksheetPayload) ?: return@StudioBlockCard
                                            if (idx > 0 && idx < latest.blocks.size) {
                                                val nextBlocks = latest.blocks.toMutableList().apply {
                                                    val tmp = get(idx); set(idx, get(idx - 1)); set(idx - 1, tmp)
                                                }
                                                commitImmediate(currentProject.copy(payload = latest.copy(blocks = nextBlocks)))
                                            }
                                        },
                                        onMoveDown = {
                                            val latest = (currentProject.payload as? StudioPayload.WorksheetPayload) ?: return@StudioBlockCard
                                            if (idx < latest.blocks.size - 1) {
                                                val nextBlocks = latest.blocks.toMutableList().apply {
                                                    val tmp = get(idx); set(idx, get(idx + 1)); set(idx + 1, tmp)
                                                }
                                                commitImmediate(currentProject.copy(payload = latest.copy(blocks = nextBlocks)))
                                            }
                                        },
                                        onDuplicate = {
                                            val latest = (currentProject.payload as? StudioPayload.WorksheetPayload) ?: return@StudioBlockCard
                                            val cloned = block.copy(id = "blk_${System.nanoTime()}")
                                            val nextBlocks = latest.blocks.toMutableList().apply { add((idx + 1).coerceAtMost(size), cloned) }
                                            commitImmediate(currentProject.copy(payload = latest.copy(blocks = nextBlocks)))
                                            feedbackMessage = "کپی بلوک اضافه شد."
                                        },
                                        onDelete = {
                                            val latest = (currentProject.payload as? StudioPayload.WorksheetPayload) ?: return@StudioBlockCard
                                            if (idx < latest.blocks.size) {
                                                val nextBlocks = latest.blocks.toMutableList().apply { removeAt(idx) }
                                                commitImmediate(currentProject.copy(payload = latest.copy(blocks = nextBlocks)))
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                is StudioPayload.ReadingPayload -> {
                    StudioReadingEditorSection(
                        payload = payload,
                        onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                        onTextUpdate = { next -> scheduleTextCommit(currentProject.copy(payload = next)) }
                    )
                }

                is StudioPayload.DictationPayload -> {
                    StudioDictationEditorSection(
                        payload = payload,
                        onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                        onTextUpdate = { next -> scheduleTextCommit(currentProject.copy(payload = next)) }
                    )
                }

                is StudioPayload.FlashcardPayload -> {
                    StudioFlashcardEditorSection(
                        payload = payload,
                        onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                        onStartStudy = onStartStudy?.let { launchStudy ->
                            {
                                flushPendingText()
                                launchStudy()
                            }
                        }
                    )
                }

                is StudioPayload.PosterPayload -> {
                    StudioPosterEditorSection(
                        payload = payload,
                        pageSettings = currentProject.pageSettings,
                        onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                        onTextUpdate = { next -> scheduleTextCommit(currentProject.copy(payload = next)) }
                    )
                }

                is StudioPayload.ActivityPayload -> {
                    StudioActivityEditorSection(
                        payload = payload,
                        onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                        onTextUpdate = { next -> scheduleTextCommit(currentProject.copy(payload = next)) }
                    )
                }

                is StudioPayload.TablePayload -> {
                    StudioTableEditorSection(
                        payload = payload,
                        onUpdate = { next -> commitImmediate(currentProject.copy(payload = next)) },
                        onTextUpdate = { next -> scheduleTextCommit(currentProject.copy(payload = next)) }
                    )
                }
            }
        }
    }

    if (showThemePickerDialog) {
        StudioThemeQuickPickerDialog(
            currentTheme = currentProject.pageSettings.visualTheme,
            onDismiss = { showThemePickerDialog = false },
            onSelect = { theme ->
                commitImmediate(currentProject.copy(pageSettings = currentProject.pageSettings.copy(visualTheme = theme)))
                showThemePickerDialog = false
                feedbackMessage = "پوسته «${theme.persianLabel}» اعمال شد."
            }
        )
    }

    // دیالوگ افزودن بلوک جدید با انتخاب نوع
    if (showAddBlockDialog) {
        AlertDialog(
            onDismissRequest = { showAddBlockDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("انتخاب نوع بلوک محتوا", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    items(StudioBlockType.entries.toList()) { type ->
                        OutlinedButton(
                            onClick = {
                                val newBlock = StudioBlock(
                                    id = "blk_${System.nanoTime()}",
                                    type = type,
                                    text = when (type) {
                                        StudioBlockType.HEADING -> "عنوان بخش جدید"
                                        StudioBlockType.INSTRUCTION_BOX -> "راهنما: پاسخ را به دقت بنویسید."
                                        StudioBlockType.QUESTION -> "پرسش جدید..."
                                        StudioBlockType.MULTIPLE_CHOICE -> "سؤال چهارگزینه‌ای جدید..."
                                        StudioBlockType.TRUE_FALSE -> "گزاره زیر درست است یا نادرست؟"
                                        else -> ""
                                    },
                                    options = if (type == StudioBlockType.MULTIPLE_CHOICE) listOf("گزینه اول", "گزینه دوم", "گزینه سوم", "گزینه چهارم") else emptyList(),
                                    matchingPairs = if (type == StudioBlockType.MATCHING) listOf("مفهوم الف" to "تعریف اول", "مفهوم ب" to "تعریف دوم") else emptyList()
                                )
                                val currentPayload = currentProject.payload as? StudioPayload.WorksheetPayload
                                if (currentPayload != null) {
                                    commitImmediate(currentProject.copy(payload = currentPayload.copy(blocks = currentPayload.blocks + newBlock)))
                                }
                                showAddBlockDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(type.persianLabel, color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddBlockDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (showMetadataDialog) {
        StudioMetadataDialog(
            metadata = currentProject.metadata,
            subjectSuggestions = subjects,
            onDismiss = { showMetadataDialog = false },
            onSave = { updatedMeta ->
                commitImmediate(currentProject.copy(metadata = updatedMeta, title = updatedMeta.title.ifBlank { currentProject.title }))
                showMetadataDialog = false
                feedbackMessage = "سربرگ سند به‌روزرسانی شد."
            }
        )
    }

    if (showQuestionBankDialog) {
        StudioQuestionBankPickerDialog(
            onDismiss = { showQuestionBankDialog = false },
            onSelectQuestions = { selectedQs ->
                val mapped = studioRepo.mapQuestionsToStudioBlocks(selectedQs)
                val currentPayload = currentProject.payload as? StudioPayload.WorksheetPayload
                if (currentPayload != null) {
                    commitImmediate(currentProject.copy(payload = currentPayload.copy(blocks = currentPayload.blocks + mapped)))
                    feedbackMessage = "${selectedQs.size.toPersianDigits()} سؤال به کاربرگ اضافه شد."
                }
                showQuestionBankDialog = false
            }
        )
    }

    if (showExportExamDialog) {
        StudioExportExamDialog(
            defaultTitle = currentProject.title,
            defaultSubject = currentProject.metadata.subject,
            defaultGrade = currentProject.metadata.grade,
            onDismiss = { showExportExamDialog = false },
            onExport = { title, subject, grade, classId, date, dur, inst ->
                val currentPayload = currentProject.payload as? StudioPayload.WorksheetPayload
                if (currentPayload != null) {
                    runCatching {
                        studioRepo.exportBlocksToNewExam(
                            title = title,
                            subject = subject,
                            classId = classId,
                            dateShamsi = date,
                            durationMinutes = dur,
                            instructions = inst,
                            selectedBlocks = currentPayload.blocks,
                            grade = grade
                        )
                    }.onSuccess {
                        feedbackMessage = "آزمون با موفقیت ساخته شد و در بخش آزمون‌ها ذخیره گردید."
                    }.onFailure {
                        feedbackMessage = it.message ?: "خطا در ارسال به آزمون."
                    }
                }
                showExportExamDialog = false
            }
        )
    }
}

@Composable
private fun StudioMetadataDialog(
    metadata: StudioDocumentMetadata,
    subjectSuggestions: List<String>,
    onDismiss: () -> Unit,
    onSave: (StudioDocumentMetadata) -> Unit
) {
    var title by remember { mutableStateOf(metadata.title) }
    var subtitle by remember { mutableStateOf(metadata.subtitle) }
    var subject by remember { mutableStateOf(metadata.subject) }
    var grade by remember { mutableStateOf(metadata.grade) }
    var teacherName by remember { mutableStateOf(metadata.teacherName) }
    var schoolName by remember { mutableStateOf(metadata.schoolName) }
    var dateShamsi by remember { mutableStateOf(metadata.dateShamsi) }
    var instructions by remember { mutableStateOf(metadata.instructions) }
    var includeName by remember { mutableStateOf(metadata.includeStudentNameField) }
    var includeNumber by remember { mutableStateOf(metadata.includeStudentNumberField) }
    val fieldColors = myClassFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("تنظیمات سربرگ و اطلاعات سند", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    OutlinedTextField(
                        value = title, onValueChange = { title = it },
                        label = { Text("عنوان اصلی سند") }, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = subtitle, onValueChange = { subtitle = it },
                        label = { Text("زیرتیتر یا شرح مختصر") }, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    EditableDropdownField(
                        value = subject, onValueChange = { subject = it },
                        label = "درس", options = subjectSuggestions, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    EditableDropdownField(
                        value = grade, onValueChange = { grade = it },
                        label = "پایه تحصیلی", options = listOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم"),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = teacherName, onValueChange = { teacherName = it },
                        label = { Text("نام آموزگار") }, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = schoolName, onValueChange = { schoolName = it },
                        label = { Text("نام آموزشگاه") }, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = dateShamsi, onValueChange = { dateShamsi = it },
                        label = { Text("تاریخ (مثال: ۱۴۰۵/۰۹/۲۴)") }, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = instructions, onValueChange = { instructions = it },
                        label = { Text("راهنمای کلی آزمون یا کاربرگ") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), maxLines = 3
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نمایش کادر نام و نام‌خانوادگی دانش‌آموز", color = MoalemYarColors.Ivory, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        Switch(
                            checked = includeName,
                            onCheckedChange = { includeName = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نمایش کادر شماره / کد دانش‌آموز", color = MoalemYarColors.Ivory, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        Switch(
                            checked = includeNumber,
                            onCheckedChange = { includeNumber = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        metadata.copy(
                            title = title, subtitle = subtitle, subject = subject, grade = grade,
                            teacherName = teacherName, schoolName = schoolName, dateShamsi = dateShamsi,
                            instructions = instructions, includeStudentNameField = includeName,
                            includeStudentNumberField = includeNumber
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره سربرگ", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun StudioQuestionBankPickerDialog(
    onDismiss: () -> Unit,
    onSelectQuestions: (List<ir.moalemyar.app.data.local.QuestionRecord>) -> Unit
) {
    val context = LocalContext.current
    val eduRepo = remember { LocalEducationRepository(context) }
    val allQuestions = remember { eduRepo.getQuestions() }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var searchQuery by remember { mutableStateOf("") }

    val visibleQs = allQuestions.filter {
        searchQuery.isBlank() || it.question.contains(searchQuery, true) || it.subject.contains(searchQuery, true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("انتخاب سؤال از بانک سؤال", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                ModernSearchField(value = searchQuery, onValueChange = { searchQuery = it }, placeholder = "جستجو در بانک سؤال...", modifier = Modifier.fillMaxWidth())
                if (visibleQs.isEmpty()) {
                    Text("سؤالی در بانک سؤال یافت نشد.", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(items = visibleQs, key = { it.id }) { q ->
                            val isSelected = q.id in selectedIds
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (isSelected) selectedIds - q.id else selectedIds + q.id
                                    },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isSelected) MoalemYarColors.Emerald else MoalemYarColors.IvoryLight)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) MoalemYarColors.Gold else Color.LightGray),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.question, color = if (isSelected) MoalemYarColors.OnDark else MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 2)
                                        Text("${q.subject} • ${q.score.toString().removeSuffix(".0").toPersianDigits()} نمره", color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.MutedInk, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelectQuestions(allQuestions.filter { it.id in selectedIds }) },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("افزودن ${selectedIds.size.toPersianDigits()} سؤال", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun StudioExportExamDialog(
    defaultTitle: String,
    defaultSubject: String,
    defaultGrade: String,
    onDismiss: () -> Unit,
    onExport: (String, String, String, Long?, String, Int, String) -> Unit
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val classes = remember { teacherRepo.getClasses() }
    var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
    var title by remember { mutableStateOf("آزمون: $defaultTitle") }
    var subject by remember { mutableStateOf(defaultSubject) }
    var grade by remember { mutableStateOf(defaultGrade) }
    var duration by remember { mutableStateOf("45") }
    var instructions by remember { mutableStateOf("لطفاً به تمامی سؤالات با دقت پاسخ دهید.") }
    val fieldColors = myClassFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ارسال سؤالات به آزمون‌ساز رسمی", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                item {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان آزمون") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("درس") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                }
                if (classes.isNotEmpty()) {
                    item {
                        Text("انتخاب کلاس:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            classes.forEach { cls ->
                                FilterChip(
                                    selected = selectedClass?.id == cls.id,
                                    onClick = { selectedClass = cls; grade = cls.grade },
                                    label = { Text(cls.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MoalemYarColors.Emerald,
                                        selectedLabelColor = MoalemYarColors.GoldLight
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = duration, onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت زمان (دقیقه)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("دستورالعمل آزمون") }, colors = fieldColors, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onExport(title, subject, grade, selectedClass?.id, "", duration.toIntOrNull() ?: 45, instructions)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ثبت در آزمون‌ها", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
