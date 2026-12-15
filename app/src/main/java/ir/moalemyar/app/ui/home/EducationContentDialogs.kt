package ir.moalemyar.app.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ExamQuestionDetailRecord
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LearningResourceRecord
import ir.moalemyar.app.data.local.LessonPlanRecord
import ir.moalemyar.app.data.local.QuestionRecord
import ir.moalemyar.app.data.local.WorksheetRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun LessonPlanFormDialog(
    existing: LessonPlanRecord?,
    defaultDateShamsi: String,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, dateShamsi: String, objectives: String, steps: String, materials: String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.lessonDateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
    var objectives by remember(existing) { mutableStateOf(existing?.objectives.orEmpty()) }
    var steps by remember(existing) { mutableStateOf(existing?.steps.orEmpty()) }
    var materials by remember(existing) { mutableStateOf(existing?.materials.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت طرح درس" else "ویرایش طرح درس", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; error = null }, label = { Text("عنوان جلسه / درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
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
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                OutlinedTextField(subject, { subject = it }, label = { Text("نام درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dateShamsi.toPersianDigits(), { dateShamsi = it }, label = { Text("تاریخ تدریس (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(objectives, { objectives = it }, label = { Text("اهداف آموزشی") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(steps, { steps = it }, label = { Text("مراحل تدریس (آغاز، اجرا، جمع‌بندی)") }, minLines = 3, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(materials, { materials = it }, label = { Text("وسایل و امکانات مورد نیاز") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) error = "عنوان طرح درس را وارد کنید."
                    else onSave(title, subject, dateShamsi, objectives, steps, materials)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun QuestionFormDialog(
    existing: QuestionRecord?,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (subject: String, grade: String, question: String, type: String, options: String, answer: String, score: Float) -> Unit
) {
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var grade by remember(existing) { mutableStateOf(existing?.grade.orEmpty()) }
    var question by remember(existing) { mutableStateOf(existing?.question.orEmpty()) }
    var questionType by remember(existing) { mutableStateOf(existing?.questionType ?: "short") }
    var optionsText by remember(existing) { mutableStateOf(existing?.optionsText.orEmpty()) }
    var answer by remember(existing) { mutableStateOf(existing?.answer.orEmpty()) }
    var scoreText by remember(existing) { mutableStateOf((existing?.score ?: 1f).toString().removeSuffix(".0")) }
    var error by remember { mutableStateOf<String?>(null) }

    val types = listOf("short" to "کوتاه‌پاسخ", "mcq" to "تستی", "essay" to "تشریحی")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "افزودن به بانک سؤال" else "ویرایش سؤال", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.forEach { (code, label) ->
                        val picked = questionType == code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.9.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { questionType = code }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(label, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                OutlinedTextField(question, { question = it; error = null }, label = { Text("متن سؤال") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                if (questionType == "mcq") {
                    OutlinedTextField(optionsText, { optionsText = it }, label = { Text("گزینه‌ها (مثلاً الف) ... ب) ...)") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(answer, { answer = it }, label = { Text("پاسخ کلیدی / راهنما") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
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
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(grade, { grade = it }, label = { Text("پایه") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(0.8f))
                    OutlinedTextField(scoreText.toPersianDigits(), { scoreText = it }, label = { Text("بارم") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(0.7f))
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedScore = scoreText.toAsciiDigits().toFloatOrNull() ?: 1f
                    if (question.isBlank()) error = "متن سؤال را وارد کنید."
                    else onSave(subject, grade, question, questionType, optionsText, answer, parsedScore)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun ExamBuilderDialog(
    existing: ExamRecord?,
    initialSelectedQuestionIds: Set<Long>,
    allQuestions: List<QuestionRecord>,
    defaultDateShamsi: String,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, dateShamsi: String, durationMinutes: Int, instructions: String, selectedQuestions: List<QuestionRecord>) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.examDateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
    var durationText by remember(existing) { mutableStateOf((existing?.durationMinutes ?: 30).toString()) }
    var instructions by remember(existing) { mutableStateOf(existing?.instructions.orEmpty()) }
    var selectedIds by remember(existing, initialSelectedQuestionIds) { mutableStateOf(initialSelectedQuestionIds) }
    var error by remember { mutableStateOf<String?>(null) }

    val pickedQuestions = allQuestions.filter { it.id in selectedIds }
    val totalScore = pickedQuestions.sumOf { it.score.toDouble() }.toFloat()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ساخت آزمون جدید" else "ویرایش آزمون", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; error = null }, label = { Text("عنوان آزمون") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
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
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(durationText.toPersianDigits(), { durationText = it }, label = { Text("مدت (دقیقه)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(dateShamsi.toPersianDigits(), { dateShamsi = it }, label = { Text("تاریخ برگزاری (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(instructions, { instructions = it }, label = { Text("توضیحات و نکات آزمون") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                Text(
                    text = "انتخاب سؤال از بانک (${pickedQuestions.size.toPersianDigits()} سؤال • جمع بارم: ${totalScore.toString().removeSuffix(".0").toPersianDigits()})",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                if (allQuestions.isEmpty()) {
                    Text("ابتدا از بخش «بانک سؤال» چند سؤال ثبت کنید تا اینجا انتخاب شوند.", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
                } else {
                    allQuestions.forEach { q ->
                        val checked = q.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (checked) MoalemYarColors.Emerald.copy(alpha = 0.65f) else MoalemYarColors.Forest)
                                .clickable {
                                    selectedIds = if (checked) selectedIds - q.id else selectedIds + q.id
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.question, color = MoalemYarColors.OnDark, fontSize = 11.5.sp, maxLines = 2)
                                Text(
                                    listOfNotNull(q.subject.ifBlank { null }, "بارم ${q.score.toString().removeSuffix(".0").toPersianDigits()}").joinToString(" • "),
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                                    fontSize = 10.sp
                                )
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
                    val dur = durationText.toAsciiDigits().toIntOrNull() ?: 0
                    if (title.isBlank()) error = "عنوان آزمون را وارد کنید."
                    else onSave(title, subject, dateShamsi, dur, instructions, pickedQuestions)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره آزمون", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun ExamPreviewDialog(
    exam: ExamRecord,
    questions: List<ExamQuestionDetailRecord>,
    classTitle: String,
    onDismiss: () -> Unit,
    onExportedMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var includeAnswerKey by remember(questions) {
        mutableStateOf(questions.any { it.answerText.isNotBlank() })
    }

    fun buildSections(): List<Pair<String, String>> {
        val sections = mutableListOf<Pair<String, String>>()
        if (exam.instructions.isNotBlank()) sections += "دستورالعمل:" to exam.instructions
        questions.forEachIndexed { idx, q ->
            sections += "سؤال ${(idx + 1).toPersianDigits()} (${q.score.toString().removeSuffix(".0").toPersianDigits()} نمره)" to q.questionText
        }
        if (includeAnswerKey && questions.any { it.answerText.isNotBlank() }) {
            val answerBody = questions.mapIndexedNotNull { idx, q ->
                q.answerText.takeIf { it.isNotBlank() }?.let { ans ->
                    "پاسخ سؤال ${(idx + 1).toPersianDigits()}: $ans"
                }
            }.joinToString("\n\n")
            if (answerBody.isNotBlank()) {
                sections += "پاسخ‌نامه تشریحی و کلید آزمون (ویژه آموزگار)" to answerBody
            }
        }
        return sections
    }

    val createPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                TeacherPdfAndShareUtils.exportStructuredPdf(
                    context = context,
                    destination = uri,
                    title = exam.title,
                    subtitle = "درس: ${exam.subject.ifBlank { "عمومی" }} • کلاس: $classTitle • تاریخ: ${exam.examDateShamsi} • زمان: ${exam.durationMinutes} دقیقه • جمع بارم: ${exam.totalScore.toString().removeSuffix(".0")}",
                    sections = buildSections()
                )
            }.onSuccess { onExportedMessage("فایل PDF آزمون ذخیره شد.") }
                .onFailure { onExportedMessage(it.message ?: "ساخت PDF انجام نشد.") }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("پیش‌نمایش: ${exam.title}", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "درس ${exam.subject.ifBlank { "عمومی" }} • زمان: ${exam.durationMinutes.toPersianDigits()} دقیقه • بارم کل: ${exam.totalScore.toString().removeSuffix(".0").toPersianDigits()}",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp
                )
                if (exam.instructions.isNotBlank()) Text(exam.instructions, fontSize = 11.5.sp)
                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                if (questions.isEmpty()) {
                    Text("هنوز سؤالی از بانک سؤال به این آزمون متصل نشده است.", fontSize = 11.5.sp)
                } else {
                    questions.forEachIndexed { idx, q ->
                        Text(
                            "${(idx + 1).toPersianDigits()}. ${q.questionText} (${q.score.toString().removeSuffix(".0").toPersianDigits()} نمره)",
                            fontSize = 12.sp
                        )
                    }
                }
                if (questions.any { it.answerText.isNotBlank() }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("شامل پاسخ‌نامه مجزا در انتهای PDF", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                        Switch(checked = includeAnswerKey, onCheckedChange = { includeAnswerKey = it })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { createPdfLauncher.launch("${exam.title}.pdf") },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ذخیره PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                TeacherPdfAndShareUtils.shareCachePdf(context, "exam_${exam.id}") { uri ->
                                    TeacherPdfAndShareUtils.exportStructuredPdf(
                                        context = context,
                                        destination = uri,
                                        title = exam.title,
                                        subtitle = "درس: ${exam.subject.ifBlank { "عمومی" }} • کلاس: $classTitle • تاریخ: ${exam.examDateShamsi}",
                                        sections = buildSections()
                                    )
                                }
                            }.onFailure { onExportedMessage(it.message ?: "ارسال PDF انجام نشد.") }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ارسال PDF", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val text = buildString {
                            appendLine(exam.title)
                            appendLine("درس: ${exam.subject} • زمان: ${exam.durationMinutes.toPersianDigits()} دقیقه")
                            if (exam.instructions.isNotBlank()) appendLine(exam.instructions)
                            appendLine("---")
                            questions.forEachIndexed { idx, q ->
                                appendLine("${(idx + 1).toPersianDigits()}. ${q.questionText} (${q.score.toString().removeSuffix(".0").toPersianDigits()} نمره)")
                            }
                        }
                        TeacherPdfAndShareUtils.sharePlainText(context, exam.title, text)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("اشتراک متن آزمون", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.GoldLight) }
        }
    )
}

@Composable
internal fun ResourceFormDialog(
    existing: LearningResourceRecord?,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, grade: String, type: String, uri: String, description: String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var grade by remember(existing) { mutableStateOf(existing?.grade.orEmpty()) }
    var resourceType by remember(existing) { mutableStateOf(existing?.resourceType ?: "note") }
    var uri by remember(existing) { mutableStateOf(existing?.uri.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val types = listOf("note" to "یادداشت", "link" to "لینک", "book" to "کتاب/جزوه", "media" to "رسانه")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت منبع آموزشی" else "ویرایش منبع", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.forEach { (code, label) ->
                        val picked = resourceType == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { resourceType = code }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text(label, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(title, { title = it; error = null }, label = { Text("عنوان منبع") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(grade, { grade = it }, label = { Text("پایه") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(uri, { uri = it }, label = { Text("لینک یا نشانی منبع (اختیاری)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("توضیحات و خلاصه محتوا") }, minLines = 3, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) error = "عنوان منبع را وارد کنید."
                    else onSave(title, subject, grade, resourceType, uri, description)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun WorksheetFormDialog(
    existing: WorksheetRecord?,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, grade: String, body: String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var grade by remember(existing) { mutableStateOf(existing?.grade.orEmpty()) }
    var body by remember(existing) { mutableStateOf(existing?.body.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ساخت کاربرگ جدید" else "ویرایش کاربرگ", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; error = null }, label = { Text("عنوان کاربرگ") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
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
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("درس") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(1f))
                    OutlinedTextField(grade, { grade = it }, label = { Text("پایه") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(body, { body = it }, label = { Text("متن، تمرین‌ها و دستورالعمل کاربرگ") }, minLines = 5, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) error = "عنوان کاربرگ را وارد کنید."
                    else onSave(title, subject, grade, body)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}
