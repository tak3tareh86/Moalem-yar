package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.EvaluationRecord
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.StudentAssignmentTaskRecord
import ir.moalemyar.app.data.local.StudentProgressRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

internal val ELEMENTARY_SUBJECTS = listOf(
    "فارسی", "ریاضی", "علوم تجربی", "هدیه‌های آسمان", "قرآن", "مطالعات اجتماعی", "املا و نگارش", "هنر"
)

internal val DESCRIPTIVE_LEVELS = listOf(
    "خیلی خوب", "خوب", "قابل قبول", "نیاز به تلاش بیشتر"
)

@Composable
internal fun PersianDateQuickInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    todayShamsi: String,
    showFuturePresets: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        PersianDatePickerField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            modifier = Modifier.fillMaxWidth()
        )
        val presets = if (showFuturePresets) {
            listOf(
                "امروز" to todayShamsi,
                "فردا" to shiftNumericPersianDate(todayShamsi, 1),
                "۳ روز بعد" to shiftNumericPersianDate(todayShamsi, 3),
                "هفته بعد" to shiftNumericPersianDate(todayShamsi, 7)
            )
        } else {
            listOf(
                "دیروز" to shiftNumericPersianDate(todayShamsi, -1),
                "امروز" to todayShamsi,
                "فردا" to shiftNumericPersianDate(todayShamsi, 1)
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { (chipLabel, target) ->
                val picked = value.toAsciiDigits() == target.toAsciiDigits()
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                        .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(9.dp))
                        .clickable { onValueChange(target) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        chipLabel,
                        color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                        fontSize = 10.5.sp,
                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun AssignmentFormDialog(
    existing: AssignmentRecord?,
    defaultDateShamsi: String,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, description: String, dueDate: String, status: String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var dueDate by remember(existing) { mutableStateOf(existing?.dueDateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "open") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت تکلیف جدید" else "ویرایش تکلیف", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = "عنوان تکلیف",
                    options = FieldPresetOptions.assignmentTitlePresets,
                    testTag = "assignment_title_input",
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "نام درس",
                    placeholder = "انتخاب از دروس کلاس یا تایپ درس دلخواه",
                    options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
                    gridColumns = 3,
                    testTag = "assignment_subject_input",
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDateQuickInput(
                    value = dueDate,
                    onValueChange = { dueDate = it; error = null },
                    label = "موعد تحویل (شمسی)",
                    todayShamsi = defaultDateShamsi,
                    showFuturePresets = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("شرح و نکات تکلیف") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing != null) {
                    ModernSubSegmentedToggle(
                        options = listOf("باز", "بسته‌شده"),
                        selectedIndex = if (status == "open") 0 else 1,
                        onSelect = { status = if (it == 0) "open" else "closed" }
                    )
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dueDate, allowBlank = true)
                    when {
                        title.isBlank() -> error = "عنوان تکلیف را وارد کنید."
                        dateErr != null || normDate == null -> error = dateErr
                        else -> onSave(title, subject, description, normDate, status)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun AssignmentChecklistDialog(
    assignment: AssignmentRecord,
    classTitle: String,
    students: List<LocalStudent>,
    tasksMap: Map<Long, StudentAssignmentTaskRecord>,
    onSetStudentTask: (studentId: Long, status: String) -> Unit,
    onSaveStudentTaskMeta: (studentId: Long, status: String, feedback: String, score: Float?) -> Unit,
    onMarkAllSubmitted: () -> Unit,
    onMarkAllChecked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val taskStatuses = listOf("submitted" to "تحویل داد", "checked" to "بررسی شد", "pending" to "در انتظار")
    var editingStudentId by remember { mutableStateOf<Long?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("پیگیری تحویل: ${assignment.title}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("کلاس $classTitle (${students.size.toPersianDigits()} دانش‌آموز)", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (students.isEmpty()) {
                    Text("هنوز دانش‌آموزی در این کلاس ثبت نشده است.", fontSize = 12.sp)
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onMarkAllSubmitted,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("همه تحویل دادند", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }

                        Button(
                            onClick = onMarkAllChecked,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Turquoise, contentColor = MoalemYarColors.OnDark),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("همه بررسی شدند", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                    }

                    OutlinedButton(
                        onClick = {
                            val missing = students.filter { (tasksMap[it.id]?.status ?: "pending") == "pending" }
                            val report = buildString {
                                appendLine("گزارش تکلیف «${assignment.title}» - کلاس $classTitle")
                                appendLine("تحویل داده‌شده: ${assignment.submittedCount.toPersianDigits()} از ${students.size.toPersianDigits()} نفر")
                                appendLine("بررسی‌شده: ${assignment.checkedCount.toPersianDigits()} نفر")
                                if (missing.isEmpty()) appendLine("همه دانش‌آموزان این تکلیف را تحویل داده‌اند.")
                                else {
                                    appendLine("در انتظار تحویل:")
                                    missing.forEachIndexed { idx, s -> appendLine("${(idx + 1).toPersianDigits()}. ${s.firstName} ${s.lastName}") }
                                }
                            }
                            TeacherPdfAndShareUtils.sharePlainText(context, "گزارش تکلیف ${assignment.title}", report)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("اشتراک گزارش تحویل با اولیا", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                    students.forEach { student ->
                        val record = tasksMap[student.id]
                        val currentStatus = record?.status ?: "pending"
                        val isEditingMeta = editingStudentId == student.id
                        var feedbackInput by remember(student.id, record?.teacherFeedback, isEditingMeta) {
                            mutableStateOf(record?.teacherFeedback.orEmpty())
                        }
                        var scoreInput by remember(student.id, record?.score, isEditingMeta) {
                            mutableStateOf(record?.score?.toString()?.removeSuffix(".0").orEmpty())
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${student.firstName} ${student.lastName}", color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    val metaSummary = listOfNotNull(
                                        record?.score?.let { "نمره: ${it.toString().removeSuffix(".0").toPersianDigits()}" },
                                        record?.teacherFeedback?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (metaSummary.isNotBlank() && !isEditingMeta) {
                                        Text(metaSummary, color = MoalemYarColors.GoldLight.copy(alpha = 0.9f), fontSize = 10.sp)
                                    }
                                }
                                IconButton(
                                    onClick = { editingStudentId = if (isEditingMeta) null else student.id }
                                ) {
                                    Icon(
                                        Icons.Default.EditNote,
                                        contentDescription = "ثبت بازخورد و نمره",
                                        tint = if (isEditingMeta || !record?.teacherFeedback.isNullOrBlank() || record?.score != null) MoalemYarColors.Gold else MoalemYarColors.Ivory.copy(alpha = 0.7f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                taskStatuses.forEach { (code, label) ->
                                    val active = currentStatus == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep)
                                            .border(0.9.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(9.dp))
                                            .clickable { onSetStudentTask(student.id, code) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            if (isEditingMeta) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = scoreInput.toPersianDigits(),
                                        onValueChange = { scoreInput = it.toAsciiDigits() },
                                        label = { Text("نمره (اختیاری)", fontSize = 10.sp) },
                                        singleLine = true,
                                        colors = myClassFieldColors(),
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    OutlinedTextField(
                                        value = feedbackInput,
                                        onValueChange = { feedbackInput = it },
                                        label = { Text("بازخورد معلم", fontSize = 10.sp) },
                                        singleLine = true,
                                        colors = myClassFieldColors(),
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Button(
                                        onClick = {
                                            val parsedScore = scoreInput.toAsciiDigits().toFloatOrNull()
                                            val nextStatus = if (currentStatus == "pending") "checked" else currentStatus
                                            onSaveStudentTaskMeta(student.id, nextStatus, feedbackInput.trim(), parsedScore)
                                            editingStudentId = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                        modifier = Modifier.heightIn(min = 42.dp)
                                    ) { Text("ذخیره بازخورد", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("بستن", fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
internal fun SingleEvaluationDialog(
    existing: EvaluationRecord?,
    students: List<LocalStudent>,
    defaultDateShamsi: String,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (studentId: Long, subject: String, criterion: String, level: String, dateShamsi: String, feedback: String) -> Unit
) {
    var selectedStudentId by remember(existing, students) { mutableStateOf(existing?.studentId ?: students.firstOrNull()?.id) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var criterion by remember(existing) { mutableStateOf(existing?.criterion.orEmpty()) }
    var level by remember(existing) { mutableStateOf(existing?.level.orEmpty().ifBlank { "خیلی خوب" }) }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.dateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
    var feedback by remember(existing) { mutableStateOf(existing?.feedback.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت ارزشیابی توصیفی" else "ویرایش ارزشیابی", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                val resolvedSubjects = remember(subjectSuggestions) {
                    subjectSuggestions.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                        .ifEmpty { FieldPresetOptions.allElementarySubjects }
                }
                if (existing == null && students.isNotEmpty()) {
                    StudentSelectorField(
                        students = students,
                        selectedStudentId = selectedStudentId,
                        onSelectStudent = { selectedStudentId = it; error = null },
                        testTag = "eval_student_selector_field"
                    )
                } else if (existing != null) {
                    val studentDisplay = students.firstOrNull { it.id == existing.studentId }
                        ?.let { "${it.firstName} ${it.lastName}".trim() }
                        ?: existing.studentName
                    StudentReadOnlyBadge(studentName = studentDisplay)
                }
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "درس",
                    placeholder = "انتخاب از دروس کلاس یا تایپ دستی",
                    options = resolvedSubjects,
                    gridColumns = 3,
                    testTag = "eval_subject_input",
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = criterion,
                    onValueChange = { criterion = it; error = null },
                    label = "معیار یا انتظار آموزشی",
                    options = FieldPresetOptions.evaluationCriteriaPresets,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("سطح عملکرد:", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    DESCRIPTIVE_LEVELS.forEach { lvl ->
                        val picked = level == lvl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.9.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { level = lvl }
                                .padding(horizontal = 3.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (lvl == "نیاز به تلاش بیشتر") "تلاش بیشتر" else lvl,
                                color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                PersianDateQuickInput(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ (شمسی)",
                    todayShamsi = defaultDateShamsi
                )
                OutlinedTextField(feedback, { feedback = it }, label = { Text("بازخورد توصیفی برای اولیا/دانش‌آموز") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stuId = selectedStudentId
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi, allowBlank = false)
                    when {
                        stuId == null -> error = "دانش‌آموز انتخاب نشده است."
                        criterion.isBlank() -> error = "معیار ارزشیابی را وارد کنید."
                        dateErr != null || normDate == null -> error = dateErr
                        else -> onSave(stuId, subject, criterion, level, normDate, feedback)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun BatchClassEvaluationDialog(
    classTitle: String,
    students: List<LocalStudent>,
    defaultDateShamsi: String,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSaveBatch: (subject: String, criterion: String, dateShamsi: String, levels: Map<Long, String>) -> Unit
) {
    var subject by remember(subjectSuggestions) { mutableStateOf(subjectSuggestions.firstOrNull() ?: "فارسی") }
    var criterion by remember { mutableStateOf("") }
    var dateShamsi by remember { mutableStateOf(defaultDateShamsi) }
    val selectedLevels = remember(students) {
        mutableStateMapOf<Long, String>().apply { students.forEach { put(it.id, "خیلی خوب") } }
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ارزشیابی سریع کل کلاس ($classTitle)", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val resolvedSubjects = remember(subjectSuggestions) {
                    subjectSuggestions.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                        .ifEmpty { FieldPresetOptions.allElementarySubjects }
                }
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "درس",
                    placeholder = "انتخاب از دروس کلاس یا تایپ دستی",
                    options = resolvedSubjects,
                    gridColumns = 3,
                    testTag = "batch_eval_subject_input",
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = criterion,
                    onValueChange = { criterion = it; error = null },
                    label = "معیار ارزشیابی",
                    options = FieldPresetOptions.evaluationCriteriaPresets,
                    placeholder = "مثلاً روان‌خوانی درس ۴",
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDateQuickInput(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ (شمسی)",
                    todayShamsi = defaultDateShamsi
                )
                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                students.forEach { student ->
                    val current = selectedLevels[student.id] ?: "خیلی خوب"
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(MoalemYarColors.Forest).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("${student.firstName} ${student.lastName}", color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            DESCRIPTIVE_LEVELS.forEach { lvl ->
                                val picked = current == lvl
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep)
                                        .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                                        .clickable { selectedLevels[student.id] = lvl }
                                        .padding(vertical = 6.dp, horizontal = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (lvl == "نیاز به تلاش بیشتر") "تلاش بیشتر" else lvl,
                                        color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi, allowBlank = false)
                    when {
                        students.isEmpty() -> error = "ابتدا دانش‌آموزی در کلاس ثبت کنید."
                        criterion.isBlank() -> error = "ابتدا معیار ارزشیابی را بنویسید."
                        dateErr != null || normDate == null -> error = dateErr
                        else -> onSaveBatch(subject, criterion, normDate, selectedLevels.toMap())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ثبت همه (${students.size.toPersianDigits()})", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun SkillProgressDialog(
    existing: StudentProgressRecord?,
    students: List<LocalStudent>,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (studentId: Long, subject: String, skill: String, progress: Float, note: String) -> Unit
) {
    var selectedStudentId by remember(existing, students) { mutableStateOf(existing?.studentId ?: students.firstOrNull()?.id) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var skill by remember(existing) { mutableStateOf(existing?.skill.orEmpty()) }
    var progress by remember(existing) { mutableFloatStateOf(existing?.progressValue ?: 75f) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت پیشرفت مهارت" else "ویرایش پیشرفت", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                val resolvedSubjects = remember(subjectSuggestions) {
                    subjectSuggestions.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                        .ifEmpty { FieldPresetOptions.allElementarySubjects }
                }
                if (existing == null && students.isNotEmpty()) {
                    StudentSelectorField(
                        students = students,
                        selectedStudentId = selectedStudentId,
                        onSelectStudent = { selectedStudentId = it; error = null },
                        testTag = "skill_student_selector_field"
                    )
                } else if (existing != null) {
                    val studentDisplay = students.firstOrNull { it.id == existing.studentId }
                        ?.let { "${it.firstName} ${it.lastName}".trim() }
                        ?: existing.studentName
                    StudentReadOnlyBadge(studentName = studentDisplay)
                }
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "درس",
                    placeholder = "انتخاب از دروس کلاس یا تایپ دستی",
                    options = resolvedSubjects,
                    gridColumns = 3,
                    testTag = "skill_subject_input",
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = skill,
                    onValueChange = { skill = it; error = null },
                    label = "مهارت",
                    options = FieldPresetOptions.skillPresets,
                    placeholder = "مثلاً ضرب دو رقمی",
                    modifier = Modifier.fillMaxWidth()
                )
                Text("میزان تسلط: ${progress.toInt().toPersianDigits()}٪", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = progress,
                    onValueChange = { progress = it },
                    valueRange = 0f..100f,
                    steps = 19,
                    colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Gold, activeTrackColor = MoalemYarColors.Turquoise)
                )
                OutlinedTextField(note, { note = it }, label = { Text("توضیح پیشرفت") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stuId = selectedStudentId
                    if (stuId == null) error = "دانش‌آموز انتخاب نشده است."
                    else if (skill.isBlank()) error = "عنوان مهارت را وارد کنید."
                    else onSave(stuId, subject, skill, progress, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun StudentReadOnlyBadge(
    studentName: String,
    modifier: Modifier = Modifier
) {
    val initial = studentName.trim().firstOrNull()?.toString() ?: "؟"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.85f))
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MoalemYarColors.Emerald)
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "دانش‌آموز",
                color = MoalemYarColors.GoldLight.copy(alpha = 0.82f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = studentName.ifBlank { "—" },
                color = MoalemYarColors.OnDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun StudentSelectorField(
    students: List<LocalStudent>,
    selectedStudentId: Long?,
    onSelectStudent: (Long) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "دانش‌آموز",
    testTag: String = "student_selector_field",
    gridColumns: Int = 1
) {
    var pickerOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val selectedStudent = remember(students, selectedStudentId) {
        students.firstOrNull { it.id == selectedStudentId }
    }
    val selectedFullName = selectedStudent?.let { "${it.firstName} ${it.lastName}".trim() }.orEmpty()
    val initial = selectedFullName.firstOrNull()?.toString()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = {
                if (!pickerOpen) searchQuery = ""
                pickerOpen = !pickerOpen
            },
            shape = RoundedCornerShape(12.dp),
            color = MoalemYarColors.Forest.copy(alpha = 0.72f),
            border = BorderStroke(
                width = if (pickerOpen || selectedStudent != null) 1.1.dp else 0.9.dp,
                color = if (pickerOpen) MoalemYarColors.Gold else if (selectedStudent != null) MoalemYarColors.Gold.copy(alpha = 0.65f) else MoalemYarColors.Gold.copy(alpha = 0.38f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (initial != null) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (initial != null) {
                        Text(
                            text = initial,
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = label,
                        color = MoalemYarColors.GoldLight.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = selectedFullName.ifBlank { "انتخاب دانش‌آموز..." },
                        color = if (selectedFullName.isNotBlank()) MoalemYarColors.OnDark else MoalemYarColors.Ivory.copy(alpha = 0.65f),
                        fontSize = 12.5.sp,
                        fontWeight = if (selectedFullName.isNotBlank()) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = if (pickerOpen) "بستن لیست دانش‌آموزان" else "باز کردن لیست دانش‌آموزان",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(if (pickerOpen) 180f else 0f)
                )
            }
        }

        AnimatedVisibility(
            visible = pickerOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val filteredStudents = remember(students, searchQuery) {
                val q = searchQuery.trim()
                if (q.isBlank()) students
                else students.filter {
                    "${it.firstName} ${it.lastName}".contains(q, ignoreCase = true)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MoalemYarColors.Forest.copy(alpha = 0.92f))
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتخاب دانش‌آموز (${students.size.toPersianDigits()} نفر)",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    IconButton(
                        onClick = { pickerOpen = false },
                        modifier = Modifier.testTag("${testTag}_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن لیست دانش‌آموزان",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (students.size >= 5) {
                    ModernSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "جستجو نام دانش‌آموز...",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredStudents.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "دانش‌آموزی با این نام پیدا نشد.",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                            fontSize = 11.5.sp
                        )
                    }
                } else {
                    val columns = gridColumns.coerceIn(1, 3)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (columns == 1) {
                            filteredStudents.forEachIndexed { idx, stu ->
                                val fullName = "${stu.firstName} ${stu.lastName}".trim()
                                val picked = selectedStudentId == stu.id
                                Surface(
                                    onClick = {
                                        onSelectStudent(stu.id)
                                        pickerOpen = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        width = if (picked) 1.2.dp else 0.7.dp,
                                        color = if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = fullName.firstOrNull()?.toString() ?: (idx + 1).toPersianDigits(),
                                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Text(
                                            text = fullName,
                                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (picked) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "انتخاب شده",
                                                tint = MoalemYarColors.GoldLight,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        } else {
                                            Text(
                                                text = (idx + 1).toPersianDigits(),
                                                color = MoalemYarColors.Ivory.copy(alpha = 0.45f),
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            filteredStudents.chunked(columns).forEach { rowStudents ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowStudents.forEach { stu ->
                                        val fullName = "${stu.firstName} ${stu.lastName}".trim()
                                        val picked = selectedStudentId == stu.id
                                        Surface(
                                            onClick = {
                                                onSelectStudent(stu.id)
                                                pickerOpen = false
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (picked) MoalemYarColors.Gold else MoalemYarColors.ForestDeep.copy(alpha = 0.88f),
                                            border = BorderStroke(
                                                width = if (picked) 1.2.dp else 0.75.dp,
                                                color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.28f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = fullName,
                                                    color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                    fontSize = 10.8.sp,
                                                    fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    lineHeight = 13.5.sp,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    repeat(columns - rowStudents.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
