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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = "نام درس",
                    options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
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
    subjectSuggestions: List<String> = ELEMENTARY_SUBJECTS,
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
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "درس",
                        options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
                        modifier = Modifier.weight(1.1f)
                    )
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it },
                        label = "پایه",
                        options = FieldPresetOptions.grades,
                        modifier = Modifier.weight(0.9f)
                    )
                    EditableDropdownField(
                        value = scoreText,
                        onValueChange = { scoreText = it },
                        label = "بارم",
                        options = FieldPresetOptions.questionScores,
                        displayPersianDigits = true,
                        modifier = Modifier.weight(0.8f)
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
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjectSuggestions.forEach { subj ->
                        val picked = subject == subj
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "درس",
                        options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = targetTotalScore,
                        onValueChange = { targetTotalScore = it.filter { ch -> ch.isDigit() || ch in "۰۱۲۳۴۵۶۷۸۹.٫," }.take(7) },
                        label = { Text("نمره کل هدف") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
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
                        modifier = Modifier.weight(1.25f).heightIn(min = 54.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("توزیع مساوی بارم", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pair.first, color = MoalemYarColors.Ivory, fontSize = 10.sp)
                                OutlinedTextField(
                                    value = pair.second,
                                    onValueChange = { value ->
                                        val normalized = value.filter { it.isDigit() || it in "۰۱۲۳۴۵۶۷۸۹" }.take(3)
                                        when (index) { 0 -> easyQuota = normalized; 1 -> mediumQuota = normalized; else -> hardQuota = normalized }
                                    },
                                    singleLine = true,
                                    colors = myClassFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    Text("برای انتخاب ترکیبی، تعداد هر سطح را وارد کنید؛ مقدار صفر یعنی آن سطح در ترکیب درخواستی نیست.", color = MoalemYarColors.Ivory.copy(alpha = 0.72f), fontSize = 9.5.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = randomQuestionCount,
                            onValueChange = { value -> randomQuestionCount = value.filter { it.isDigit() || it in "۰۱۲۳۴۵۶۷۸۹" }.take(3) },
                            label = { Text("تعداد کل (حالت عادی)") },
                            singleLine = true,
                            colors = myClassFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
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
                            modifier = Modifier.weight(1.2f).heightIn(min = 54.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("افزودن تصادفی", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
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
internal fun ExamPreviewDialog(
    exam: ExamRecord,
    questions: List<ExamQuestionDetailRecord>,
    classTitle: String,
    onDismiss: () -> Unit,
    onExportedMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("exam_pdf_settings", android.content.Context.MODE_PRIVATE) }
    var schoolName by remember { mutableStateOf(prefs.getString("school_name", "").orEmpty()) }
    var logoUri by remember { mutableStateOf(prefs.getString("logo_uri", "").orEmpty()) }
    var fontScale by remember { mutableStateOf(prefs.getFloat("font_scale", 1f).coerceIn(0.9f, 1.2f)) }
    var grayscale by remember { mutableStateOf(prefs.getBoolean("grayscale", false)) }
    var compactMargins by remember { mutableStateOf(prefs.getBoolean("compact_margins", false)) }
    var previewAnswerKey by remember { mutableStateOf(false) }
    var previewFile by remember { mutableStateOf<java.io.File?>(null) }
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var previewPage by remember { mutableStateOf(0) }
    var previewPageCount by remember { mutableStateOf(0) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    val hasAnswers = questions.any { it.answerText.isNotBlank() }
    val currentSettings = ExamPdfSettings(schoolName.trim(), logoUri, fontScale, grayscale, compactMargins)
    LaunchedEffect(exam.title, questions, currentSettings, previewAnswerKey) {
        previewLoading = true
        previewError = null
        val oldFile = previewFile
        val result = withContext(Dispatchers.IO) {
            runCatching {
                TeacherPdfAndShareUtils.createExamPreviewFile(
                    context, exam.title, exam.subject, classTitle, exam.examDateShamsi,
                    exam.durationMinutes, exam.totalScore, exam.instructions, questions,
                    previewAnswerKey, currentSettings
                )
            }
        }
        result.onSuccess { file ->
            previewFile = file
            previewPage = 0
            previewBitmap?.recycle()
            previewBitmap = null
            oldFile?.delete()
        }.onFailure { previewError = it.message ?: "ساخت پیش‌نمایش ممکن نشد." }
        previewLoading = false
    }
    LaunchedEffect(previewFile, previewPage) {
        val file = previewFile ?: return@LaunchedEffect
        val result = withContext(Dispatchers.IO) {
            runCatching { TeacherPdfAndShareUtils.renderExamPreviewPage(file, previewPage) }
        }
        result.onSuccess { (bitmap, count) ->
            previewBitmap?.recycle()
            previewBitmap = bitmap
            previewPageCount = count
        }.onFailure { previewError = it.message ?: "نمایش صفحه PDF ممکن نشد." }
    }
    DisposableEffect(previewFile) {
        onDispose { previewFile?.delete() }
    }
    DisposableEffect(previewBitmap) {
        onDispose { previewBitmap?.recycle() }
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            logoUri = uri.toString()
        }
    }
    fun export(uri: Uri, teacher: Boolean) {
        val settings = ExamPdfSettings(schoolName.trim(), logoUri, fontScale, grayscale, compactMargins)
        prefs.edit()
            .putString("school_name", settings.schoolName)
            .putString("logo_uri", settings.logoUri)
            .putFloat("font_scale", settings.fontScale)
            .putBoolean("grayscale", settings.grayscale)
            .putBoolean("compact_margins", settings.compactMargins)
            .apply()
        TeacherPdfAndShareUtils.exportExamPdf(
            context, uri, exam.title, exam.subject, classTitle, exam.examDateShamsi,
            exam.durationMinutes, exam.totalScore, exam.instructions, questions, teacher, settings
        )
    }
    val studentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) runCatching { export(uri,false) }
            .onSuccess { onExportedMessage("نسخه دانش‌آموز بدون پاسخ‌نامه ذخیره شد.") }
            .onFailure { onExportedMessage(it.message ?: "ساخت PDF انجام نشد.") }
    }
    val teacherLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) runCatching { export(uri,true) }
            .onSuccess { onExportedMessage("نسخه آموزگار همراه پاسخ‌نامه ذخیره شد.") }
            .onFailure { onExportedMessage(it.message ?: "ساخت PDF انجام نشد.") }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("پیش‌نمایش: " + exam.title, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("پیش‌نمایش واقعی برگه چاپی", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { previewAnswerKey = false }, enabled = !previewLoading) {
                        Text("نسخه دانش‌آموز", fontSize = 10.sp)
                    }
                    if (hasAnswers) OutlinedButton(onClick = { previewAnswerKey = true }, enabled = !previewLoading) {
                        Text("نسخه معلم", fontSize = 10.sp)
                    }
                }
                when {
                    previewLoading -> Text("در حال آماده‌سازی پیش‌نمایش صفحات…", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                    previewError != null -> Text(previewError.orEmpty(), color = Color(0xFFFFB4AB), fontSize = 11.sp)
                    previewBitmap != null -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFFF4F2EC), RoundedCornerShape(8.dp)).padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "پیش‌نمایش صفحه " + (previewPage + 1),
                                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { previewPage = (previewPage - 1).coerceAtLeast(0) }, enabled = previewPage > 0) { Text("صفحه قبل", fontSize = 10.sp) }
                            Text("صفحه " + (previewPage + 1).toPersianDigits() + " از " + previewPageCount.toPersianDigits(), color = MoalemYarColors.GoldLight, fontSize = 10.5.sp)
                            OutlinedButton(onClick = { previewPage = (previewPage + 1).coerceAtMost(previewPageCount - 1) }, enabled = previewPage + 1 < previewPageCount) { Text("صفحه بعد", fontSize = 10.sp) }
                        }
                    }
                }
                Text(
                    "درس: " + exam.subject.ifBlank { "عمومی" } + " • کلاس: " + classTitle +
                        " • زمان: " + exam.durationMinutes.toPersianDigits() + " دقیقه • بارم کل: " +
                        exam.totalScore.toString().removeSuffix(".0").toPersianDigits(),
                    color = MoalemYarColors.GoldLight, fontSize = 11.5.sp
                )
                if (exam.instructions.isNotBlank()) Text(exam.instructions, fontSize = 11.5.sp)
                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                if (questions.isEmpty()) Text("هنوز سؤالی به این آزمون متصل نشده است.", fontSize = 11.5.sp)
                else questions.forEachIndexed { idx,q ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text((idx+1).toPersianDigits() + ". " + q.questionText.substringBefore("\n") + " (" + q.score.toString().removeSuffix(".0").toPersianDigits() + " نمره)",fontSize=12.sp)
                        if (q.questionType == "mcq" && q.optionsText.isNotBlank())
                            Text(q.optionsText,color=MoalemYarColors.Ivory.copy(alpha=0.8f),fontSize=10.5.sp)
                    }
                }
                Text("تنظیمات چاپ", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                OutlinedTextField(
                    value = schoolName, onValueChange = { schoolName = it },
                    label = { Text("نام مدرسه (اختیاری)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { logoPicker.launch(arrayOf("image/*")) }) {
                        Text(if (logoUri.isBlank()) "انتخاب لوگوی مدرسه" else "تغییر لوگوی مدرسه", fontSize = 10.5.sp)
                    }
                    if (logoUri.isNotBlank()) TextButton(onClick = { logoUri = "" }) {
                        Text("حذف لوگو", color = MoalemYarColors.GoldLight, fontSize = 10.sp)
                    }
                }
                Text("اندازه نوشته: " + (fontScale * 100).toInt().toPersianDigits() + "٪", color = MoalemYarColors.Ivory, fontSize = 10.5.sp)
                Slider(value = fontScale, onValueChange = { fontScale = it }, valueRange = 0.9f..1.2f, steps = 2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("چاپ سیاه‌وسفید", fontSize = 11.sp)
                    Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("حاشیه:", fontSize = 11.sp)
                    OutlinedButton(onClick = { compactMargins = false }) { Text("استاندارد", fontSize = 10.sp) }
                    OutlinedButton(onClick = { compactMargins = true }) { Text("کم", fontSize = 10.sp) }
                }
                Text("تنظیمات هنگام ذخیره حفظ می‌شوند. نسخه دانش‌آموز فاقد پاسخ‌نامه است؛ پاسخ‌نامه فقط در فایل جداگانه آموزگار درج می‌شود.",color=MoalemYarColors.GoldLight,fontSize=11.sp)
                Button(
                    onClick = { studentLauncher.launch(exam.title + "_نسخه_دانش‌آموز.pdf") },
                    enabled = questions.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor=MoalemYarColors.Emerald,contentColor=MoalemYarColors.GoldLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min=48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf,contentDescription=null,modifier=Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp)); Text("ذخیره PDF دانش‌آموز",fontSize=11.sp,fontWeight=FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { teacherLauncher.launch(exam.title + "_نسخه_معلم.pdf") },
                    enabled = questions.isNotEmpty() && hasAnswers,
                    modifier = Modifier.fillMaxWidth().heightIn(min=46.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf,contentDescription=null,tint=MoalemYarColors.GoldLight,modifier=Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp)); Text("ذخیره PDF معلم با پاسخ‌نامه",color=MoalemYarColors.GoldLight,fontSize=11.sp)
                }
                Text("برای چاپ، فایل ذخیره‌شده را باز کنید و گزینه چاپ را در برنامه PDF یا منوی اشتراک‌گذاری اندروید انتخاب کنید.",color=MoalemYarColors.Ivory.copy(alpha=0.72f),fontSize=10.5.sp)
            }
        },
        confirmButton = { TextButton(onClick=onDismiss) { Text("بستن",color=MoalemYarColors.GoldLight) } }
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
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { resourceType = code }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(label, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(title, { title = it; error = null }, label = { Text("عنوان منبع") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "درس",
                        options = FieldPresetOptions.allElementarySubjects,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it },
                        label = "پایه",
                        options = FieldPresetOptions.grades,
                        modifier = Modifier.weight(0.85f)
                    )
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
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = subj }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(subj, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 10.5.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = "درس",
                        options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it },
                        label = "پایه",
                        options = FieldPresetOptions.grades,
                        modifier = Modifier.weight(0.85f)
                    )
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
