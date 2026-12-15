package ir.moalemyar.app.ui.home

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.EvaluationRecord
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.StudentAssignmentTaskRecord
import ir.moalemyar.app.data.local.StudentProgressRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

internal val ELEMENTARY_SUBJECTS = listOf(
    "فارسی", "ریاضی", "علوم تجربی", "هدیه‌های آسمان", "قرآن", "مطالعات اجتماعی", "املا و نگارش", "هنر"
)

internal val DESCRIPTIVE_LEVELS = listOf(
    "خیلی خوب", "خوب", "قابل قبول", "نیاز به تلاش بیشتر"
)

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
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("عنوان تکلیف") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("assignment_title_input")
                )
                Text("انتخاب سریع درس:", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("نام درس") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate.toPersianDigits(),
                    onValueChange = { dueDate = it },
                    label = { Text("موعد تحویل (شمسی)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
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
                    if (title.isBlank()) error = "عنوان تکلیف را وارد کنید."
                    else onSave(title, subject, description, dueDate, status)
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
    onMarkAllSubmitted: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val taskStatuses = listOf("submitted" to "تحویل داد", "checked" to "بررسی شد", "pending" to "در انتظار")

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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onMarkAllSubmitted,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                        ) { Text("همه تحویل دادند", fontSize = 11.sp, fontWeight = FontWeight.Bold) }

                        OutlinedButton(
                            onClick = {
                                val missing = students.filter {
                                    val st = tasksMap[it.id]?.status ?: "pending"
                                    st == "pending"
                                }
                                val report = buildString {
                                    appendLine("گزارش تکلیف «${assignment.title}» - کلاس $classTitle")
                                    appendLine("تحویل داده‌شده: ${assignment.submittedCount.toPersianDigits()} از ${students.size.toPersianDigits()} نفر")
                                    if (missing.isEmpty()) appendLine("همه دانش‌آموزان این تکلیف را تحویل داده‌اند.")
                                    else {
                                        appendLine("در انتظار تحویل:")
                                        missing.forEachIndexed { idx, s -> appendLine("${(idx + 1).toPersianDigits()}. ${s.firstName} ${s.lastName}") }
                                    }
                                }
                                TeacherPdfAndShareUtils.sharePlainText(context, "گزارش تکلیف ${assignment.title}", report)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "اشتراک‌گذاری", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("گزارش", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                        }
                    }
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                    students.forEach { student ->
                        val currentStatus = tasksMap[student.id]?.status ?: "pending"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("${student.firstName} ${student.lastName}", color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                taskStatuses.forEach { (code, label) ->
                                    val active = currentStatus == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 36.dp)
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
                if (existing == null && students.isNotEmpty()) {
                    Text("انتخاب دانش‌آموز:", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { stu ->
                            val picked = selectedStudentId == stu.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable { selectedStudentId = stu.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${stu.firstName} ${stu.lastName}", color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp)
                        }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp)
                        }
                    }
                }
                OutlinedTextField(subject, { subject = it }, label = { Text("درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(criterion, { criterion = it; error = null }, label = { Text("معیار یا انتظار آموزشی") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Text("سطح عملکرد:", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    DESCRIPTIVE_LEVELS.forEach { lvl ->
                        val picked = level == lvl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.9.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { level = lvl }
                                .padding(horizontal = 3.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lvl, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(dateShamsi.toPersianDigits(), { dateShamsi = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(feedback, { feedback = it }, label = { Text("بازخورد توصیفی برای اولیا/دانش‌آموز") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val stuId = selectedStudentId
                    if (stuId == null) error = "دانش‌آموز انتخاب نشده است."
                    else if (criterion.isBlank()) error = "معیار ارزشیابی را وارد کنید."
                    else onSave(stuId, subject, criterion, level, dateShamsi, feedback)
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
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp)
                        }
                    }
                }
                OutlinedTextField(criterion, { criterion = it; error = null }, label = { Text("معیار ارزشیابی (مثلاً روان‌خوانی درس ۴)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dateShamsi.toPersianDigits(), { dateShamsi = it }, label = { Text("تاریخ (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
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
                    if (criterion.isBlank()) error = "ابتدا معیار ارزشیابی را بنویسید."
                    else onSaveBatch(subject, criterion, dateShamsi, selectedLevels.toMap())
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
                if (existing == null && students.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { stu ->
                            val picked = selectedStudentId == stu.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable { selectedStudentId = stu.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${stu.firstName} ${stu.lastName}", color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(subject, { subject = it }, label = { Text("درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(skill, { skill = it; error = null }, label = { Text("مهارت (مثلاً ضرب دو رقمی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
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
