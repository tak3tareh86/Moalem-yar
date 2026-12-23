package ir.moalemyar.app.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ExamQuestionDetailRecord
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LearningResourceRecord
import ir.moalemyar.app.data.local.LessonPlanRecord
import ir.moalemyar.app.data.local.QuestionRecord
import ir.moalemyar.app.data.local.QuestionPackageRecord
import ir.moalemyar.app.data.local.WorksheetRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import ir.moalemyar.app.util.ExamPdfSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = "عنوان جلسه / درس",
                    options = FieldPresetOptions.lessonPlanTitlePresets,
                    modifier = Modifier.fillMaxWidth()
                )
                val resolvedSubjects = remember(subjectSuggestions) {
                    subjectSuggestions.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                        .ifEmpty { FieldPresetOptions.allElementarySubjects }
                }
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "نام درس",
                    placeholder = "انتخاب از دروس کلاس یا تایپ دستی",
                    options = resolvedSubjects,
                    gridColumns = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDateQuickInput(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ تدریس (شمسی)",
                    todayShamsi = defaultDateShamsi,
                    showFuturePresets = true
                )
                OutlinedTextField(objectives, { objectives = it }, label = { Text("اهداف آموزشی") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(steps, { steps = it }, label = { Text("مراحل تدریس (آغاز، اجرا، جمع‌بندی)") }, minLines = 3, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(materials, { materials = it }, label = { Text("وسایل و امکانات مورد نیاز") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi, allowBlank = true)
                    when {
                        title.isBlank() -> error = "عنوان طرح درس را وارد کنید."
                        dateErr != null || normDate == null -> error = dateErr
                        else -> onSave(title, subject, normDate, objectives, steps, materials)
                    }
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
    subjectSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (subject: String, grade: String, question: String, type: String, options: String, answer: String, score: Float, difficulty: String, topic: String) -> Unit
) {
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var grade by remember(existing) { mutableStateOf(existing?.grade.orEmpty()) }
    var question by remember(existing) { mutableStateOf(existing?.question.orEmpty()) }
    var questionType by remember(existing) { mutableStateOf(existing?.questionType ?: "short") }
    var optionsText by remember(existing) { mutableStateOf(existing?.optionsText.orEmpty()) }
    var answer by remember(existing) { mutableStateOf(existing?.answer.orEmpty()) }
    var scoreText by remember(existing) { mutableStateOf((existing?.score ?: 1f).toString().removeSuffix(".0")) }
    var difficulty by remember(existing) { mutableStateOf(existing?.difficulty ?: "medium") }
    var topic by remember(existing) { mutableStateOf(existing?.topic.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val types = listOf("short" to "کوتاه‌پاسخ", "mcq" to "تستی", "essay" to "تشریحی")
    val difficultyLevels = listOf("easy" to "آسان", "medium" to "متوسط", "hard" to "دشوار")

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
                                .heightIn(min = 44.dp)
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
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "درس",
                    placeholder = if (subjectSuggestions.isEmpty()) "نام درس را وارد کنید" else "انتخاب از دروس کلاس‌ها یا تایپ درس جدید",
                    options = subjectSuggestions,
                    gridColumns = 4,
                    testTag = "question_subject_input",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it },
                        label = "پایه",
                        options = FieldPresetOptions.grades,
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = scoreText,
                        onValueChange = { scoreText = it },
                        label = "بارم",
                        options = FieldPresetOptions.questionScores,
                        displayPersianDigits = true,
                        gridColumns = 4,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(topic, { topic = it.take(100) }, label = { Text("فصل / مبحث (اختیاری)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Text("سطح دشواری سؤال", color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    difficultyLevels.forEach { (key, label) ->
                        val picked = difficulty == key
                        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest).clickable { difficulty = key }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedScore = scoreText.toAsciiDigits().toFloatOrNull()
                    when {
                        question.isBlank() -> error = "متن سؤال را وارد کنید."
                        parsedScore == null || parsedScore <= 0f -> error = "بارم سؤال باید عددی مثبت باشد."
                        else -> onSave(subject, grade, question, questionType, optionsText, answer, parsedScore, difficulty, topic)
                    }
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
    initialSelectedQuestionIds: List<Long>,
    initialQuestionScores: Map<Long, Float> = emptyMap(),
    allQuestions: List<QuestionRecord>,
    questionPackages: List<QuestionPackageRecord>,
    packageQuestionIds: Map<Long, Set<Long>>,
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
    var orderedSelectedIds by remember(existing, initialSelectedQuestionIds) {
        mutableStateOf(initialSelectedQuestionIds.distinct())
    }
    var targetTotalScore by remember(existing) { mutableStateOf("20") }
    var selectedScores by remember(allQuestions, initialSelectedQuestionIds, initialQuestionScores) {
        mutableStateOf(allQuestions.associate { it.id to (initialQuestionScores[it.id] ?: it.score) })
    }
    var questionSearch by remember { mutableStateOf("") }
    var filterSubject by remember { mutableStateOf("همه دروس") }
    var filterGrade by remember { mutableStateOf("همه پایه‌ها") }
    var filterQuestionType by remember { mutableStateOf("همه انواع") }
    var filterTopic by remember { mutableStateOf("همه مباحث") }
    var randomQuestionCount by remember { mutableStateOf("10") }
    var easyQuota by remember { mutableStateOf("0") }
    var mediumQuota by remember { mutableStateOf("0") }
    var hardQuota by remember { mutableStateOf("0") }
    var selectedPackageId by remember(existing) { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val questionById = remember(allQuestions) { allQuestions.associateBy { it.id } }
    val pickedQuestions = orderedSelectedIds.mapNotNull { id ->
        questionById[id]?.copy(score = selectedScores[id] ?: questionById[id]?.score ?: 1f)
    }
    val totalScore = pickedQuestions.sumOf { it.score.toDouble() }.toFloat()

    val availableSubjects = remember(allQuestions) {
        listOf("همه دروس") + allQuestions.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val availableGrades = remember(allQuestions) {
        listOf("همه پایه‌ها") + allQuestions.map { it.grade.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val availableTopics = remember(allQuestions, filterSubject, filterGrade) {
        listOf("همه مباحث") + allQuestions.filter { q ->
            (filterSubject == "همه دروس" || q.subject.trim() == filterSubject) &&
                (filterGrade == "همه پایه‌ها" || q.grade.trim() == filterGrade)
        }.map { it.topic.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val filteredPool = allQuestions.filter { q ->
        val subjOk = filterSubject == "همه دروس" || q.subject.trim() == filterSubject
        val gradeOk = filterGrade == "همه پایه‌ها" || q.grade.trim() == filterGrade
        val searchOk = questionSearch.isBlank() || q.question.contains(questionSearch.trim(), true) || q.subject.contains(questionSearch.trim(), true)
        val packageOk = selectedPackageId == null || q.id in packageQuestionIds[selectedPackageId].orEmpty()
        val typeOk = filterQuestionType == "همه انواع" || q.questionType == filterQuestionType
        val topicOk = filterTopic == "همه مباحث" || q.topic.trim() == filterTopic
        subjOk && gradeOk && searchOk && packageOk && typeOk && topicOk
    }
    val availableQuestionTypes = remember(allQuestions) {
        listOf("همه انواع") + allQuestions.map { it.questionType }.filter { it.isNotBlank() }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ساخت آزمون جدید" else "ویرایش آزمون", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = "عنوان آزمون",
                    options = FieldPresetOptions.examTitlePresets,
                    modifier = Modifier.fillMaxWidth()
                )
                val resolvedExamSubjects = remember(subjectSuggestions) {
                    subjectSuggestions.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                        .ifEmpty { FieldPresetOptions.allElementarySubjects }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "درس",
                        placeholder = "انتخاب یا تایپ",
                        options = resolvedExamSubjects,
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = "مدت (دقیقه)",
                        options = FieldPresetOptions.examDurations,
                        displayPersianDigits = true,
                        modifier = Modifier.weight(0.85f)
                    )
                }
                PersianDateQuickInput(
                    value = dateShamsi,
                    onValueChange = { dateShamsi = it; error = null },
                    label = "تاریخ برگزاری (شمسی)",
                    todayShamsi = defaultDateShamsi,
                    showFuturePresets = true
                )
                OutlinedTextField(instructions, { instructions = it }, label = { Text("توضیحات و نکات آزمون") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())

                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                Text("تنظیم بارم آزمون", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "نمره کل هدف",
                            color = MoalemYarColors.Ivory,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedTextField(
                            value = targetTotalScore,
                            onValueChange = { targetTotalScore = it.filter { ch -> ch.isDigit() || ch in "۰۱۲۳۴۵۶۷۸۹.٫," }.take(7) },
                            placeholder = { Text("مثلاً ۲۰", fontSize = 11.5.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = myClassFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val target = targetTotalScore.toAsciiDigits().replace(',', '.').replace('٫', '.').toFloatOrNull()
                            when {
                                pickedQuestions.isEmpty() -> error = "ابتدا سؤال‌های آزمون را انتخاب کنید."
                                target == null || !target.isFinite() || target <= 0f || target > 1000f -> error = "نمره کل باید عددی بزرگ‌تر از صفر و حداکثر ۱۰۰۰ باشد."
                                kotlin.math.round(target * 100f).toInt() < pickedQuestions.size -> error = "برای هر سؤال حداقل ۰٫۰۱ نمره لازم است."
                                else -> {
                                    val totalCents = kotlin.math.round(target * 100f).toInt()
                                    val base = totalCents / pickedQuestions.size
                                    val remainder = totalCents % pickedQuestions.size
                                    selectedScores = selectedScores.toMutableMap().apply {
                                        pickedQuestions.forEachIndexed { index, q ->
                                            put(q.id, (base + if (index < remainder) 1 else 0) / 100f)
                                        }
                                    }
                                    error = null
                                }
                            }
                        },
                        modifier = Modifier.weight(1.2f).heightIn(min = 56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("توزیع مساوی بارم", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Text(
                    "بارم هر سؤال برای همین آزمون ذخیره می‌شود و مقدار اصلی آن در بانک سؤال تغییر نمی‌کند. پس از توزیع خودکار نیز می‌توانید بارم‌ها را دستی اصلاح کنید.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                    fontSize = 9.5.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "سؤال‌های انتخاب‌شده (${pickedQuestions.size.toPersianDigits()})",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    val scoreLabel = "جمع بارم: ${totalScore.toString().removeSuffix(".0").toPersianDigits()}"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (totalScore == 20f) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                            .border(0.8.dp, if (totalScore == 20f) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (totalScore == 20f) "$scoreLabel ✓" else scoreLabel,
                            color = MoalemYarColors.GoldLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (pickedQuestions.isNotEmpty()) {
                    pickedQuestions.forEachIndexed { idx, q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Emerald.copy(alpha = 0.48f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${(idx + 1).toPersianDigits()}. ${q.question}",
                                    color = MoalemYarColors.OnDark,
                                    fontSize = 11.sp,
                                    maxLines = 2
                                )
                                Text("${q.subject} • ${q.topic.ifBlank { "بدون مبحث" }} • ${when(q.difficulty) { "easy" -> "آسان"; "hard" -> "دشوار"; else -> "متوسط" }}", color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 9.sp)
                                OutlinedTextField(
                                    value = (selectedScores[q.id] ?: q.score).toString().removeSuffix(".0"),
                                    onValueChange = { raw ->
                                        val normalized = raw.toAsciiDigits().replace(',', '.').replace('٫', '.')
                                        val score = normalized.toFloatOrNull()
                                        if (score != null && score.isFinite() && score in 0f..1000f) {
                                            selectedScores = selectedScores + (q.id to score)
                                            error = null
                                        } else if (raw.isBlank()) {
                                            selectedScores = selectedScores + (q.id to 0f)
                                        }
                                    },
                                    label = { Text("بارم این سؤال") },
                                    singleLine = true,
                                    colors = myClassFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val mutable = orderedSelectedIds.toMutableList()
                                        val tmp = mutable[idx - 1]
                                        mutable[idx - 1] = mutable[idx]
                                        mutable[idx] = tmp
                                        orderedSelectedIds = mutable
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "بالا", tint = if (idx > 0) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < pickedQuestions.lastIndex) {
                                        val mutable = orderedSelectedIds.toMutableList()
                                        val tmp = mutable[idx + 1]
                                        mutable[idx + 1] = mutable[idx]
                                        mutable[idx] = tmp
                                        orderedSelectedIds = mutable
                                    }
                                },
                                enabled = idx < pickedQuestions.lastIndex
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "پایین", tint = if (idx < pickedQuestions.lastIndex) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (allQuestions.isEmpty()) {
                    Text("ابتدا از بخش «بانک سؤال» چند سؤال ثبت کنید تا اینجا انتخاب شوند.", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
                } else {
                    if (questionPackages.isNotEmpty()) {
                        Text("منبع سؤال‌ها", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val allActive = selectedPackageId == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (allActive) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                    .clickable { selectedPackageId = null }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                Text("همه بانک", color = if (allActive) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            questionPackages.forEach { pack ->
                                val active = selectedPackageId == pack.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                        .clickable { selectedPackageId = pack.id }
                                        .padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Text(pack.title, color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = questionSearch,
                        onValueChange = { questionSearch = it },
                        label = { Text("جستجو در بانک سؤال...") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (availableSubjects.size > 2) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            availableSubjects.forEach { s ->
                                val active = filterSubject == s
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                        .clickable { filterSubject = s }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(s, color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (availableGrades.size > 2) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            availableGrades.forEach { g ->
                                val active = filterGrade == g
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) MoalemYarColors.Turquoise else MoalemYarColors.Forest)
                                        .clickable { filterGrade = g }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(g, color = MoalemYarColors.OnDark, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (availableTopics.size > 1) {
                        Text("فصل / مبحث", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            availableTopics.forEach { topic ->
                                val active = filterTopic == topic
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                        .background(if (active) MoalemYarColors.Turquoise else MoalemYarColors.Forest)
                                        .clickable { filterTopic = topic }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) { Text(topic, color = MoalemYarColors.OnDark, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                    if (availableQuestionTypes.size > 2) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            availableQuestionTypes.forEach { type ->
                                val active = filterQuestionType == type
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                        .clickable { filterQuestionType = type }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        when (type) {
                                            "mcq" -> "تستی"
                                            "short" -> "پاسخ کوتاه"
                                            "descriptive" -> "تشریحی"
                                            else -> type
                                        },
                                        color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Text("ترکیب دشواری سؤال‌ها", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("آسان" to easyQuota, "متوسط" to mediumQuota, "دشوار" to hardQuota).forEachIndexed { index, pair ->
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(pair.first, color = MoalemYarColors.Ivory, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                                OutlinedTextField(
                                    value = pair.second,
                                    onValueChange = { value ->
                                        val normalized = value.filter { it.isDigit() || it in "۰۱۲۳۴۵۶۷۸۹" }.take(3)
                                        when (index) { 0 -> easyQuota = normalized; 1 -> mediumQuota = normalized; else -> hardQuota = normalized }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = myClassFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    Text("برای انتخاب ترکیبی، تعداد هر سطح را وارد کنید؛ مقدار صفر یعنی آن سطح در ترکیب درخواستی نیست.", color = MoalemYarColors.Ivory.copy(alpha = 0.72f), fontSize = 9.5.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "تعداد کل (حالت عادی)",
                                color = MoalemYarColors.Ivory,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OutlinedTextField(
                                value = randomQuestionCount,
                                onValueChange = { value -> randomQuestionCount = value.filter { it.isDigit() || it in "۰۱۲۳۴۵۶۷۸۹" }.take(3) },
                                placeholder = { Text("مثلاً ۱۰", fontSize = 11.5.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val easy = easyQuota.toAsciiDigits().toIntOrNull() ?: 0
                                val medium = mediumQuota.toAsciiDigits().toIntOrNull() ?: 0
                                val hard = hardQuota.toAsciiDigits().toIntOrNull() ?: 0
                                val requested = easy + medium + hard
                                val selected = orderedSelectedIds.toSet()
                                val pools = mapOf(
                                    "easy" to filteredPool.filter { it.difficulty == "easy" && it.id !in selected }.shuffled(),
                                    "medium" to filteredPool.filter { it.difficulty == "medium" && it.id !in selected }.shuffled(),
                                    "hard" to filteredPool.filter { it.difficulty == "hard" && it.id !in selected }.shuffled()
                                )
                                val count = randomQuestionCount.toAsciiDigits().toIntOrNull()
                                when {
                                    easy < 0 || medium < 0 || hard < 0 -> error = "تعداد هر سطح معتبر نیست."
                                    requested > 100 -> error = "مجموع سؤال‌های درخواستی نمی‌تواند بیشتر از ۱۰۰ باشد."
                                    requested > 0 && (pools["easy"]!!.size < easy || pools["medium"]!!.size < medium || pools["hard"]!!.size < hard) -> error = "تعداد سؤال‌های موجود در یکی از سطح‌های دشواری کافی نیست."
                                    requested > 0 -> {
                                        val chosen = pools["easy"]!!.take(easy) + pools["medium"]!!.take(medium) + pools["hard"]!!.take(hard)
                                        orderedSelectedIds = orderedSelectedIds + chosen.map { it.id }; error = null
                                    }
                                    count == null || count !in 1..100 -> error = "تعداد سؤال باید بین ۱ تا ۱۰۰ باشد."
                                    else -> {
                                        val candidates = filteredPool.filterNot { it.id in selected }
                                        if (candidates.size < count) error = "تعداد سؤال‌های انتخاب‌نشده کافی نیست."
                                        else { orderedSelectedIds = orderedSelectedIds + candidates.shuffled().take(count).map { it.id }; error = null }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1.1f).heightIn(min = 56.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("افزودن تصادفی", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                    }
                    Text(
                        "انتخاب تصادفی با رعایت فیلترهای فعلی و ترکیب دشواری انجام می‌شود.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                        fontSize = 9.5.sp
                    )
                    filteredPool.forEach { q ->
                        val checked = q.id in orderedSelectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (checked) MoalemYarColors.Emerald.copy(alpha = 0.65f) else MoalemYarColors.Forest)
                                .clickable {
                                    orderedSelectedIds = if (checked) orderedSelectedIds - q.id else orderedSelectedIds + q.id
                                    if (!checked) selectedScores = selectedScores + (q.id to q.score)
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.question, color = MoalemYarColors.OnDark, fontSize = 11.5.sp, maxLines = 2)
                                Text(
                                    listOfNotNull(
                                        q.subject.ifBlank { null },
                                        q.grade.ifBlank { null },
                                        when (q.difficulty) { "easy" -> "آسان"; "hard" -> "دشوار"; else -> "متوسط" },
                                        "بارم ${q.score.toString().removeSuffix(".0").toPersianDigits()}"
                                    ).joinToString(" • "),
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
                    val (normDate, dateErr) = validateAndNormalizePersianDate(dateShamsi, allowBlank = true)
                    when {
                        title.isBlank() -> error = "عنوان آزمون را وارد کنید."
                        dateErr != null || normDate == null -> error = dateErr
                        pickedQuestions.any { !it.score.isFinite() || it.score <= 0f } -> error = "بارم هر سؤال باید بیشتر از صفر باشد."
                        else -> onSave(title, subject, normDate, dur, instructions, pickedQuestions)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره آزمون", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}


@Composable
internal fun ResourceFormDialog(
    existing: LearningResourceRecord?,
    subjectSuggestions: List<String> = FieldPresetOptions.allElementarySubjects,
    initialGrade: String = "",
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, grade: String, type: String, uri: String, description: String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var grade by remember(existing, initialGrade) { mutableStateOf(existing?.grade ?: initialGrade) }
    var resourceType by remember(existing) { mutableStateOf(existing?.resourceType ?: "note") }
    var uri by remember(existing) { mutableStateOf(existing?.uri.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val types = listOf(
        Triple("note", "یادداشت", Icons.Default.Description),
        Triple("link", "لینک", Icons.Default.Link),
        Triple("book", "کتاب/جزوه", Icons.AutoMirrored.Filled.MenuBook),
        Triple("media", "رسانه", Icons.Default.PlayCircle)
    )
    val isLinkType = resourceType == "link"
    val uriLabel = when (resourceType) {
        "link" -> "نشانی لینک وب"
        "book" -> "ناشر، صفحه یا لینک فایل (اختیاری)"
        "media" -> "نشانی ویدئو/فایل رسانه (اختیاری)"
        else -> "لینک یا مرجع (اختیاری)"
    }
    val uriPlaceholder = when (resourceType) {
        "link" -> "مثال: https://roshd.ir یا www.aparat.com/..."
        "book" -> "مثال: کمک‌درسی نشر ... یا نشانی PDF"
        "media" -> "مثال: نام فایل یا https://..."
        else -> "مثال: کتاب درسی ص ۴۲ یا https://..."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت منبع آموزشی" else "ویرایش منبع", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    types.forEach { (code, label, icon) ->
                        val picked = resourceType == code
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(
                                    width = if (picked) 1.2.dp else 0.7.dp,
                                    color = if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .clickable {
                                    resourceType = code
                                    error = null
                                }
                                .padding(horizontal = 2.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(2.dp))
                            Text(
                                text = label,
                                color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 9.5.sp,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(150); error = null },
                    label = { Text("عنوان منبع") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it.take(100) },
                        label = "درس",
                        options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it.take(40) },
                        label = "پایه",
                        options = FieldPresetOptions.grades,
                        gridColumns = 3,
                        modifier = Modifier.weight(0.85f)
                    )
                }
                OutlinedTextField(
                    value = uri,
                    onValueChange = { uri = it; error = null },
                    label = { Text(uriLabel, fontSize = 11.sp) },
                    placeholder = { Text(uriPlaceholder, fontSize = 10.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isLinkType) KeyboardType.Uri else KeyboardType.Text
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val pasted = clipboardManager.getText()?.text?.trim().orEmpty()
                                if (pasted.isNotBlank()) {
                                    uri = pasted
                                    error = null
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "چسباندن نشانی از کلیپ‌بورد",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات و خلاصه محتوا") },
                    minLines = 3,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val trimmedUri = uri.trim()
                    val normalizedWebUrl = if (trimmedUri.isNotBlank()) normalizeWebResourceUrl(trimmedUri) else null
                    when {
                        trimmedTitle.isBlank() -> error = "عنوان منبع را وارد کنید."
                        isLinkType && trimmedUri.isBlank() -> error = "برای منبع از نوع «لینک»، نشانی وب را وارد کنید."
                        isLinkType && normalizedWebUrl == null -> error = "نشانی وب واردشده معتبر نیست (مثال: https://roshd.ir)."
                        else -> {
                            val finalUri = when {
                                isLinkType -> normalizedWebUrl.orEmpty()
                                normalizedWebUrl != null -> normalizedWebUrl
                                else -> trimmedUri
                            }
                            onSave(trimmedTitle, subject.trim(), grade.trim(), resourceType, finalUri, description.trim())
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun WorksheetFormDialog(
    existing: WorksheetRecord?,
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
    initialGrade: String = "",
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, grade: String, body: String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var grade by remember(existing, initialGrade) { mutableStateOf(existing?.grade ?: initialGrade) }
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
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(150); error = null },
                    label = { Text("عنوان کاربرگ") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it.take(100) },
                    label = "درس",
                    placeholder = "انتخاب یا نوشتن نام درس",
                    options = subjectSuggestions.ifEmpty { ELEMENTARY_SUBJECTS },
                    gridColumns = 3,
                    testTag = "worksheet_subject_input",
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = grade,
                    onValueChange = { grade = it.take(40) },
                    label = "پایه",
                    placeholder = "انتخاب پایه تحصیلی",
                    options = FieldPresetOptions.grades,
                    gridColumns = 3,
                    testTag = "worksheet_grade_input",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("متن، تمرین‌ها و دستورالعمل کاربرگ") },
                    minLines = 5,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) error = "عنوان کاربرگ را وارد کنید."
                    else onSave(title.trim(), subject.trim(), grade.trim(), body.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
