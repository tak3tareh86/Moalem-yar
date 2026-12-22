package ir.moalemyar.app.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockFormat
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioDocumentMetadata
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.data.local.StudioTextAlign
import ir.moalemyar.app.data.local.StudioTextDirection
import ir.moalemyar.app.data.local.StudioUndoHistory
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.ModernSearchField
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
fun StudioProjectEditorScreen(
    project: StudioProjectRecord,
    onBack: () -> Unit,
    onSave: (StudioProjectRecord) -> Unit,
    onPreview: () -> Unit
) {
    val context = LocalContext.current
    val studioRepo = remember { StudioRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val eduRepo = remember { LocalEducationRepository(context) }

    var currentProject by remember { mutableStateOf(project) }
    val undoHistory = remember { StudioUndoHistory<StudioProjectRecord>().apply { pushSnapshot(project) } }

    var showMetadataDialog by remember { mutableStateOf(false) }
    var showAddBlockDialog by remember { mutableStateOf(false) }
    var showQuestionBankDialog by remember { mutableStateOf(false) }
    var showExportExamDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val classes = remember { teacherRepo.getClasses() }
    val subjects = remember { classes.flatMap { teacherRepo.getClassSubjects(it.id, it.grade).map { s -> s.title } }.distinct() }

    fun commitEdit(next: StudioProjectRecord) {
        undoHistory.pushSnapshot(next)
        currentProject = next
        onSave(next)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // نوار بالای ویرایشگر
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onBack,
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
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val prev = undoHistory.undo(currentProject)
                    if (prev != null) { currentProject = prev; onSave(prev) }
                },
                enabled = undoHistory.canUndo
            ) {
                Icon(
                    Icons.Default.Undo,
                    contentDescription = "برگشت (Undo)",
                    tint = if (undoHistory.canUndo) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = {
                    val next = undoHistory.redo(currentProject)
                    if (next != null) { currentProject = next; onSave(next) }
                },
                enabled = undoHistory.canRedo
            ) {
                Icon(
                    Icons.Default.Redo,
                    contentDescription = "تکرار (Redo)",
                    tint = if (undoHistory.canRedo) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Button(
                onClick = onPreview,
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

        // نوار تنظیمات سند و دکمه‌های اکشن سریع
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = { showMetadataDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("تنظیمات سربرگ و متادیتا", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
            }
            OutlinedButton(
                onClick = { showQuestionBankDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.QuestionAnswer, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(4.dp))
                Text("افزودن از بانک سؤال", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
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

        feedbackMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.Emerald)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(msg.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 11.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { feedbackMessage = null }) { Text("بستن", color = MoalemYarColors.GoldLight) }
            }
        }

        // نمایش بلوک‌های محتوا بر اساس نوع ویرایشگر
        when (val payload = currentProject.payload) {
            is StudioPayload.WorksheetPayload -> {
                if (currentProject.editorKind == StudioEditorKind.MATH) {
                    StudioMathEditorSection(
                        payload = payload,
                        onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                    )
                } else {
                    val blocks = payload.blocks
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "فهرست بخش‌ها و تمرین‌ها (${blocks.size.toPersianDigits()} بلوک)",
                                    color = MoalemYarColors.Ivory,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = { showAddBlockDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 46.dp).testTag("studio_add_block_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("افزودن بلوک جدید", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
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
                                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight)
                                        ) {
                                            Text("افزودن اولین بخش")
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(blocks, key = { _, b -> b.id }) { idx, block ->
                                StudioBlockCard(
                                    block = block,
                                    index = idx,
                                    totalCount = blocks.size,
                                    onUpdate = { updated ->
                                        val nextBlocks = blocks.toMutableList().apply { set(idx, updated) }
                                        commitEdit(currentProject.copy(payload = payload.copy(blocks = nextBlocks)))
                                    },
                                    onMoveUp = {
                                        if (idx > 0) {
                                            val nextBlocks = blocks.toMutableList().apply {
                                                val tmp = get(idx)
                                                set(idx, get(idx - 1))
                                                set(idx - 1, tmp)
                                            }
                                            commitEdit(currentProject.copy(payload = payload.copy(blocks = nextBlocks)))
                                        }
                                    },
                                    onMoveDown = {
                                        if (idx < blocks.size - 1) {
                                            val nextBlocks = blocks.toMutableList().apply {
                                                val tmp = get(idx)
                                                set(idx, get(idx + 1))
                                                set(idx + 1, tmp)
                                            }
                                            commitEdit(currentProject.copy(payload = payload.copy(blocks = nextBlocks)))
                                        }
                                    },
                                    onDuplicate = {
                                        val cloned = block.copy(id = "blk_${System.nanoTime()}")
                                        val nextBlocks = blocks.toMutableList().apply { add(idx + 1, cloned) }
                                        commitEdit(currentProject.copy(payload = payload.copy(blocks = nextBlocks)))
                                        feedbackMessage = "کپی بلوک اضافه شد."
                                    },
                                    onDelete = {
                                        val nextBlocks = blocks.toMutableList().apply { removeAt(idx) }
                                        commitEdit(currentProject.copy(payload = payload.copy(blocks = nextBlocks)))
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
                    onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                )
            }

            is StudioPayload.DictationPayload -> {
                StudioDictationEditorSection(
                    payload = payload,
                    onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                )
            }

            is StudioPayload.FlashcardPayload -> {
                StudioFlashcardEditorSection(
                    payload = payload,
                    onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                )
            }

            is StudioPayload.PosterPayload -> {
                StudioPosterEditorSection(
                    payload = payload,
                    onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                )
            }

            is StudioPayload.ActivityPayload -> {
                StudioActivityEditorSection(
                    payload = payload,
                    onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                )
            }

            is StudioPayload.TablePayload -> {
                StudioTableEditorSection(
                    payload = payload,
                    onUpdate = { next -> commitEdit(currentProject.copy(payload = next)) }
                )
            }
        }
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
                                    val nextBlocks = currentPayload.blocks + newBlock
                                    commitEdit(currentProject.copy(payload = currentPayload.copy(blocks = nextBlocks)))
                                }
                                showAddBlockDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(type.persianLabel, color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddBlockDialog = false }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }

    // دیالوگ متادیتا و سربرگ
    if (showMetadataDialog) {
        StudioMetadataDialog(
            metadata = currentProject.metadata,
            subjectSuggestions = subjects,
            onDismiss = { showMetadataDialog = false },
            onSave = { updatedMeta ->
                commitEdit(currentProject.copy(metadata = updatedMeta, title = updatedMeta.title.ifBlank { currentProject.title }))
                showMetadataDialog = false
                feedbackMessage = "سربرگ سند به‌روزرسانی شد."
            }
        )
    }

    // دیالوگ وارد کردن سؤال از بانک سؤال
    if (showQuestionBankDialog) {
        StudioQuestionBankPickerDialog(
            onDismiss = { showQuestionBankDialog = false },
            onSelectQuestions = { selectedQs ->
                val mapped = studioRepo.mapQuestionsToStudioBlocks(selectedQs)
                val currentPayload = currentProject.payload as? StudioPayload.WorksheetPayload
                if (currentPayload != null) {
                    val nextBlocks = currentPayload.blocks + mapped
                    commitEdit(currentProject.copy(payload = currentPayload.copy(blocks = nextBlocks)))
                    feedbackMessage = "${selectedQs.size.toPersianDigits()} سؤال به کاربرگ اضافه شد."
                }
                showQuestionBankDialog = false
            }
        )
    }

    // دیالوگ خروجی صریح به آزمون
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
private fun StudioBlockCard(
    block: StudioBlock,
    index: Int,
    totalCount: Int,
    onUpdate: (StudioBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "بخش ${(index + 1).toPersianDigits()} • ${block.type.persianLabel}",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (index > 0) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "بالا", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (index < totalCount - 1) {
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "پایین", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "کپی", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                    }
                }
            }

            OutlinedTextField(
                value = block.text,
                onValueChange = { onUpdate(block.copy(text = it)) },
                label = { Text("متن / صورت سؤال") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            if (block.type == StudioBlockType.MULTIPLE_CHOICE) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("گزینه‌ها:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                    block.options.forEachIndexed { optIdx, optVal ->
                        OutlinedTextField(
                            value = optVal,
                            onValueChange = { newOpt ->
                                val nextOpts = block.options.toMutableList().apply { set(optIdx, newOpt) }
                                onUpdate(block.copy(options = nextOpts))
                            },
                            label = { Text("گزینه ${optIdx + 1}") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }

            if (block.type in setOf(StudioBlockType.QUESTION, StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER)) {
                OutlinedTextField(
                    value = block.answerKey,
                    onValueChange = { onUpdate(block.copy(answerKey = it)) },
                    label = { Text("پاسخ‌نامه / پاسخ نمونه (مخصوص نسخه معلم)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("تنظیمات سربرگ و اطلاعات سند", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان اصلی سند") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("زیرتیتر یا شرح مختصر") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "درس",
                        options = subjectSuggestions,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it },
                        label = "پایه تحصیلی",
                        options = listOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم"),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = teacherName,
                        onValueChange = { teacherName = it },
                        label = { Text("نام آموزگار") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = { schoolName = it },
                        label = { Text("نام آموزشگاه") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = dateShamsi,
                        onValueChange = { dateShamsi = it },
                        label = { Text("تاریخ (مثال: ۱۴۰۵/۰۹/۲۴)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("راهنمای کلی آزمون یا کاربرگ") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        metadata.copy(
                            title = title,
                            subtitle = subtitle,
                            subject = subject,
                            grade = grade,
                            teacherName = teacherName,
                            schoolName = schoolName,
                            dateShamsi = dateShamsi,
                            instructions = instructions,
                            includeStudentNameField = includeName,
                            includeStudentNumberField = includeNumber
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره سربرگ", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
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
                onClick = {
                    val picked = allQuestions.filter { it.id in selectedIds }
                    onSelectQuestions(picked)
                },
                enabled = selectedIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("افزودن ${selectedIds.size.toPersianDigits()} سؤال به کاربرگ", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ارسال سؤالات به آزمون‌ساز رسمی", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان آزمون") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("درس") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("مدت زمان (دقیقه)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("دستورالعمل آزمون") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onExport(title, subject, grade, selectedClass?.id, "", duration.toIntOrNull() ?: 45, instructions)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ثبت در آزمون‌ها", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
