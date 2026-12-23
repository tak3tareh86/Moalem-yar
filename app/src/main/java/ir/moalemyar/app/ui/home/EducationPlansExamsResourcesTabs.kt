package ir.moalemyar.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LearningResourceRecord
import ir.moalemyar.app.data.local.LessonPlanRecord
import ir.moalemyar.app.data.local.QuestionPackageIO
import ir.moalemyar.app.data.local.QuestionPackageRecord
import ir.moalemyar.app.data.local.QuestionRecord
import ir.moalemyar.app.data.local.WorksheetRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.lessonPlansTabItems(
    plans: List<LessonPlanRecord>,
    subjectFilter: String,
    searchQuery: String,
    canDuplicateToOtherClass: Boolean,
    onSubjectFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddPlan: () -> Unit,
    onEditPlan: (LessonPlanRecord) -> Unit,
    onSharePlan: (LessonPlanRecord) -> Unit,
    onExportPlanPdf: (LessonPlanRecord) -> Unit,
    onDuplicatePlan: (LessonPlanRecord) -> Unit,
    onDeletePlan: (LessonPlanRecord) -> Unit
) {
    item {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernSearchField(value = searchQuery, onValueChange = onSearchChange, placeholder = "جستجو در طرح درس‌ها...", modifier = Modifier.weight(1f))
            Button(
                onClick = onAddPlan,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 52.dp).testTag("edu_add_lesson_plan")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text("طرح درس", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    val subjects = plans.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct()
    if (subjects.size > 1) {
        item {
            ModernFilterChipRow(
                options = listOf("همه دروس") + subjects,
                selected = subjectFilter,
                onSelect = onSubjectFilterChange
            )
        }
    }

    val visible = plans.filter {
        val subjOk = subjectFilter == "همه دروس" || it.subject.trim() == subjectFilter
        val q = searchQuery.trim()
        val qOk = q.isBlank() || it.title.contains(q, true) || it.subject.contains(q, true) || it.objectives.contains(q, true)
        subjOk && qOk
    }

    if (visible.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = if (plans.isEmpty()) "هنوز طرح درسی ثبت نشده است" else "طرح درسی با این فیلتر پیدا نشد",
                description = "اهداف آموزشی، مراحل تدریس و وسایل مورد نیاز هر جلسه را ثبت کنید و خروجی PDF یا متنی بگیرید.",
                actionLabel = if (plans.isEmpty()) "ثبت طرح درس جدید" else "پاک کردن فیلترها",
                onAction = {
                    if (plans.isEmpty()) onAddPlan()
                    else { onSubjectFilterChange("همه دروس"); onSearchChange("") }
                },
                testTag = "edu_lesson_plan_empty"
            )
        }
    } else {
        items(visible, key = { it.id }) { plan ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            val meta = listOfNotNull(plan.subject.ifBlank { null }, plan.lessonDateShamsi.toPersianDigits().ifBlank { null }).joinToString(" • ")
                            if (meta.isNotBlank()) Text(meta, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        }
                    }
                    if (plan.objectives.isNotBlank()) Text("اهداف: ${plan.objectives}", color = MoalemYarColors.Ink, fontSize = 11.5.sp)
                    if (plan.steps.isNotBlank()) Text("مراحل تدریس: ${plan.steps}", color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)
                    if (plan.materials.isNotBlank()) Text("وسایل: ${plan.materials}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onExportPlanPdf(plan) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onSharePlan(plan) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onEditPlan(plan) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش طرح درس", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        }
                        if (canDuplicateToOtherClass) {
                            OutlinedButton(
                                onClick = { onDuplicatePlan(plan) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "کپی به کلاس دیگر", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                            }
                        }
                        OutlinedButton(
                            onClick = { onDeletePlan(plan) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف طرح درس", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.examsAndQuestionsTabItems(
    subTab: Int,
    exams: List<ExamRecord>,
    questions: List<QuestionRecord>,
    questionPackages: List<QuestionPackageRecord> = emptyList(),
    packageQuestionIds: Map<Long, Set<Long>> = emptyMap(),
    selectedPackageFilterId: Long? = null,
    questionTypeFilter: String,
    questionSubjectFilter: String,
    canDuplicateToOtherClass: Boolean,
    searchQuery: String,
    onSelectSubTab: (Int) -> Unit,
    onQuestionTypeFilterChange: (String) -> Unit,
    onQuestionSubjectFilterChange: (String) -> Unit,
    onPackageFilterChange: (Long?) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onAddExam: () -> Unit,
    onPreviewExam: (ExamRecord) -> Unit,
    onOpenExamResults: (ExamRecord) -> Unit,
    onDuplicateExam: (ExamRecord) -> Unit,
    onEditExam: (ExamRecord) -> Unit,
    onDeleteExam: (ExamRecord) -> Unit,
    onAddQuestion: () -> Unit,
    onImportQuestionPackage: () -> Unit,
    onBulkPasteQuestions: () -> Unit,
    onManageQuestionPackages: () -> Unit,
    onEditQuestion: (QuestionRecord) -> Unit,
    onDeleteQuestion: (QuestionRecord) -> Unit
) {
    item {
        ModernSubSegmentedToggle(
            options = listOf("آزمون‌ها (${exams.size.toPersianDigits()})", "بانک سؤال (${questions.size.toPersianDigits()})"),
            selectedIndex = subTab,
            onSelect = onSelectSubTab
        )
    }

    item {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernSearchField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = if (subTab == 0) "جستجو در آزمون‌ها..." else "جستجو در بانک سؤال...",
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = if (subTab == 0) onAddExam else onAddQuestion,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 52.dp).testTag(if (subTab == 0) "edu_add_exam" else "edu_add_question")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(if (subTab == 0) "آزمون جدید" else "سؤال جدید", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    if (subTab == 1) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.88f)),
                border = BorderStroke(1.dp, MoalemYarColors.Gold.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ابزارهای بستهٔ سؤال",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "ورود و مدیریت سریع",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        QuestionActionTile(
                            title = "ورود از فایل",
                            subtitle = "Excel / CSV / JSON",
                            icon = Icons.Default.UploadFile,
                            onClick = onImportQuestionPackage,
                            testTag = "edu_q_import_file",
                            modifier = Modifier.weight(1f)
                        )
                        QuestionActionTile(
                            title = "چسباندن متن",
                            subtitle = "ورود هوشمند گروهی",
                            icon = Icons.Default.ContentPaste,
                            onClick = onBulkPasteQuestions,
                            testTag = "edu_q_bulk_paste",
                            modifier = Modifier.weight(1f)
                        )
                        QuestionActionTile(
                            title = "مدیریت بسته‌ها",
                            subtitle = "آرشیو و قالب‌ها",
                            icon = Icons.Default.FolderZip,
                            onClick = onManageQuestionPackages,
                            testTag = "edu_q_manage_packages",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    val q = searchQuery.trim()
    if (subTab == 0) {
        val visible = exams.filter { q.isBlank() || it.title.contains(q, true) || it.subject.contains(q, true) }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = if (exams.isEmpty()) "هنوز آزمونی ساخته نشده است" else "آزمونی پیدا نشد",
                    description = "سؤال‌ها را در «بانک سؤال» ذخیره کنید و مستقیماً درون آزمون‌ساز انتخاب کرده و خروجی PDF بگیرید.",
                    actionLabel = "ساخت آزمون جدید",
                    onAction = onAddExam,
                    testTag = "edu_exams_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { exam ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exam.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                val meta = listOfNotNull(
                                    exam.subject.ifBlank { null },
                                    exam.examDateShamsi.toPersianDigits().ifBlank { null },
                                    exam.durationMinutes.takeIf { it > 0 }?.let { "${it.toPersianDigits()} دقیقه" }
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) Text(meta, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                            }
                            Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(MoalemYarColors.Emerald).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(
                                    "${exam.questionCount.toPersianDigits()} سؤال • ${exam.totalScore.toString().removeSuffix(".0").toPersianDigits()} نمره",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (exam.instructions.isNotBlank()) Text(exam.instructions, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onPreviewExam(exam) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.weight(1.1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("پیش‌نمایش/PDF", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenExamResults(exam) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(0.85f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.FactCheck, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("نتایج", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onEditExam(exam) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش آزمون", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                            }
                            if (canDuplicateToOtherClass) {
                                OutlinedButton(
                                    onClick = { onDuplicateExam(exam) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "کپی آزمون به کلاس دیگر", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = { onDeleteExam(exam) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف آزمون", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        item {
            ModernFilterChipRow(
                options = listOf("همه", "تستی", "کوتاه‌پاسخ", "تشریحی"),
                selected = questionTypeFilter,
                onSelect = onQuestionTypeFilterChange
            )
        }
        val qSubjects = questions.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct()
        if (qSubjects.size > 1) {
            item {
                ModernFilterChipRow(
                    options = listOf("همه دروس") + qSubjects,
                    selected = questionSubjectFilter,
                    onSelect = onQuestionSubjectFilterChange
                )
            }
        }
        val activePackages = questionPackages.filter { it.questionCount > 0 }
        if (activePackages.isNotEmpty()) {
            val allLabel = "همه بسته‌ها"
            val chipLabels = listOf(allLabel) + activePackages.map { "${it.title} (${it.questionCount.toPersianDigits()})" }
            val selectedLabel = activePackages.firstOrNull { it.id == selectedPackageFilterId }
                ?.let { "${it.title} (${it.questionCount.toPersianDigits()})" } ?: allLabel
            item {
                ModernFilterChipRow(
                    options = chipLabels,
                    selected = selectedLabel,
                    onSelect = { picked ->
                        val match = activePackages.firstOrNull { "${it.title} (${it.questionCount.toPersianDigits()})" == picked }
                        onPackageFilterChange(match?.id)
                    }
                )
            }
        }

        val typeCodeMap = mapOf("تستی" to "mcq", "کوتاه‌پاسخ" to "short", "تشریحی" to "essay")
        val selectedPkgIds = selectedPackageFilterId?.let { packageQuestionIds[it] }
        val visible = questions.filter {
            val tOk = questionTypeFilter == "همه" || it.questionType == typeCodeMap[questionTypeFilter]
            val sOk = questionSubjectFilter == "همه دروس" || it.subject.trim() == questionSubjectFilter
            val pOk = selectedPkgIds == null || it.id in selectedPkgIds
            val qOk = q.isBlank() || it.question.contains(q, true) || it.subject.contains(q, true) || it.grade.contains(q, true) || it.topic.contains(q, true)
            tOk && sOk && pOk && qOk
        }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = if (questions.isEmpty()) "بانک سؤال خالی است" else "سؤالی با این فیلتر پیدا نشد",
                    description = "سؤال‌های تستی، کوتاه‌پاسخ و تشریحی خود را دسته‌بندی‌شده ذخیره کنید تا در آزمون‌ساز استفاده شوند.",
                    actionLabel = if (questions.isEmpty()) "ثبت اولین سؤال" else "پاک کردن فیلترها",
                    onAction = {
                        if (questions.isEmpty()) onAddQuestion()
                        else {
                            onQuestionTypeFilterChange("همه")
                            onQuestionSubjectFilterChange("همه دروس")
                            onPackageFilterChange(null)
                            onSearchChange("")
                        }
                    },
                    testTag = "edu_questions_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { item ->
                val typeLabel = QuestionPackageIO.questionTypeLabel(item.questionType)
                val diffLabel = QuestionPackageIO.difficultyLabel(item.difficulty)
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                listOfNotNull(typeLabel, item.subject.ifBlank { null }, item.grade.ifBlank { null }, item.topic.ifBlank { null }).joinToString(" • "),
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "بارم: ${item.score.toString().removeSuffix(".0").toPersianDigits()} • $diffLabel",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(item.question, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        if (item.optionsText.isNotBlank()) Text(item.optionsText, color = MoalemYarColors.Ink.copy(alpha = 0.8f), fontSize = 11.sp)
                        if (item.answer.isNotBlank()) Text("پاسخ: ${item.answer}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onEditQuestion(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                            }
                            OutlinedButton(onClick = { onDeleteQuestion(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun normalizeWebResourceUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank() || trimmed.any { it.isWhitespace() }) return null
    val lower = trimmed.lowercase(java.util.Locale.ROOT)
    if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:") || lower.startsWith("content:")) {
        return null
    }
    val withScheme = when {
        lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
        trimmed.contains("://") -> return null
        trimmed.contains('.') -> "https://$trimmed"
        else -> return null
    }
    val uri = android.net.Uri.parse(withScheme)
    val host = uri.host.orEmpty()
    if (host.isBlank() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) return null
    return if (android.util.Patterns.WEB_URL.matcher(withScheme).matches()) withScheme else null
}

internal fun LazyListScope.resourcesAndWorksheetsTabItems(
    subTab: Int,
    resources: List<LearningResourceRecord>,
    worksheets: List<WorksheetRecord>,
    resourceTypeFilter: String,
    searchQuery: String,
    onSelectSubTab: (Int) -> Unit,
    onResourceFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddResource: () -> Unit,
    onOpenResourceLink: (LearningResourceRecord) -> Unit,
    onCopyResourceLink: (LearningResourceRecord) -> Unit = {},
    onEditResource: (LearningResourceRecord) -> Unit,
    onShareResource: (LearningResourceRecord) -> Unit,
    onDeleteResource: (LearningResourceRecord) -> Unit,
    onAddWorksheet: () -> Unit,
    onEditWorksheet: (WorksheetRecord) -> Unit,
    onExportWorksheetPdf: (WorksheetRecord) -> Unit,
    onShareWorksheet: (WorksheetRecord) -> Unit,
    onDeleteWorksheet: (WorksheetRecord) -> Unit
) {
    item {
        ModernSubSegmentedToggle(
            options = listOf("منابع آموزشی (${resources.size.toPersianDigits()})", "کاربرگ‌ساز (${worksheets.size.toPersianDigits()})"),
            selectedIndex = subTab,
            onSelect = onSelectSubTab
        )
    }

    item {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernSearchField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = if (subTab == 0) "جستجو در عنوان، درس، پایه یا لینک..." else "جستجو در عنوان، درس، پایه یا متن...",
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = if (subTab == 0) onAddResource else onAddWorksheet,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 52.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(if (subTab == 0) "منبع جدید" else "کاربرگ جدید", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    val q = searchQuery.trim()
    if (subTab == 0) {
        val typeToCode = mapOf("یادداشت" to "note", "لینک" to "link", "کتاب/جزوه" to "book", "رسانه" to "media")
        item {
            ResourceFilterPanel(
                resources = resources,
                selectedFilter = resourceTypeFilter,
                onSelectFilter = onResourceFilterChange
            )
        }
        val visible = resources.filter { r ->
            val typeOk = resourceTypeFilter == "همه" || r.resourceType == typeToCode[resourceTypeFilter]
            val qOk = q.isBlank() ||
                r.title.contains(q, true) ||
                r.subject.contains(q, true) ||
                r.grade.contains(q, true) ||
                r.uri.contains(q, true) ||
                r.description.contains(q, true)
            typeOk && qOk
        }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = if (resources.isEmpty()) "منبع آموزشی ثبت نشده است" else "منبعی با این فیلتر پیدا نشد",
                    description = "لینک‌های آموزشی، خلاصه نکات تدریس و معرفی کتاب‌های کمک‌درسی را اینجا دسته‌بندی کنید.",
                    actionLabel = if (resources.isEmpty()) "افزودن منبع آموزشی" else "پاک کردن فیلترها",
                    onAction = {
                        if (resources.isEmpty()) onAddResource()
                        else { onResourceFilterChange("همه"); onSearchChange("") }
                    },
                    testTag = "edu_resources_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { item ->
                val clipboardManager = LocalClipboardManager.current
                val typeLabel = when (item.resourceType) {
                    "link" -> "لینک"
                    "book" -> "کتاب/جزوه"
                    "media" -> "رسانه"
                    else -> "یادداشت"
                }
                val hasWebLink = normalizeWebResourceUrl(item.uri) != null
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                            Box(modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(MoalemYarColors.Emerald).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                Text(typeLabel, color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        val meta = listOfNotNull(item.subject.ifBlank { null }, item.grade.ifBlank { null }).joinToString(" • ")
                        if (meta.isNotBlank()) Text(meta, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        if (item.uri.isNotBlank()) {
                            Text("نشانی: ${item.uri}", color = MoalemYarColors.Emerald, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (item.description.isNotBlank()) Text(item.description, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)
                        if (hasWebLink) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onOpenResourceLink(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("باز کردن", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(normalizeWebResourceUrl(item.uri) ?: item.uri.trim()))
                                            onCopyResourceLink(item)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("کپی لینک", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onShareResource(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.sp, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onEditResource(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "ویرایش منبع", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { onDeleteResource(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف منبع", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (item.uri.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(item.uri.trim()))
                                            onCopyResourceLink(item)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "کپی نشانی", tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onShareResource(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onEditResource(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش منبع", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = { onDeleteResource(item) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف منبع", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val visible = worksheets.filter {
            q.isBlank() ||
                it.title.contains(q, true) ||
                it.subject.contains(q, true) ||
                it.grade.contains(q, true) ||
                it.body.contains(q, true)
        }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = if (worksheets.isEmpty()) "هنوز کاربرگی ساخته نشده است" else "کاربرگی با این جستجو پیدا نشد",
                    description = "کاربرگ‌های تمرین و املای کلاسی بسازید و خروجی PDF آماده چاپ بگیرید.",
                    actionLabel = if (worksheets.isEmpty()) "ساخت کاربرگ جدید" else "پاک کردن جستجو",
                    onAction = {
                        if (worksheets.isEmpty()) onAddWorksheet() else onSearchChange("")
                    },
                    testTag = "edu_worksheets_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { sheet ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(sheet.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        val meta = listOfNotNull(sheet.subject.ifBlank { null }, sheet.grade.ifBlank { null }).joinToString(" • ")
                        if (meta.isNotBlank()) Text(meta, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        if (sheet.body.isNotBlank()) Text(sheet.body, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp, maxLines = 4)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onExportWorksheetPdf(sheet) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onShareWorksheet(sheet) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("اشتراک", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { onEditWorksheet(sheet) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش کاربرگ", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = { onDeleteWorksheet(sheet) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف کاربرگ", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceFilterPanel(
    resources: List<LearningResourceRecord>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit
) {
    val rowOne = listOf(
        "همه" to resources.size,
        "یادداشت" to resources.count { it.resourceType == "note" },
        "لینک" to resources.count { it.resourceType == "link" }
    )
    val rowTwo = listOf(
        "کتاب/جزوه" to resources.count { it.resourceType == "book" },
        "رسانه" to resources.count { it.resourceType == "media" }
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MoalemYarColors.ForestDeep.copy(alpha = 0.72f),
        border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowOne.forEach { (label, count) ->
                    ResourceFilterChip(
                        label = label,
                        count = count,
                        selected = selectedFilter == label,
                        onClick = { onSelectFilter(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowTwo.forEach { (label, count) ->
                    ResourceFilterChip(
                        label = label,
                        count = count,
                        selected = selectedFilter == label,
                        onClick = { onSelectFilter(label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourceFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest,
        border = BorderStroke(
            width = if (selected) 1.1.dp else 0.7.dp,
            color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.25f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.size(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) MoalemYarColors.Gold.copy(alpha = 0.22f) else MoalemYarColors.ForestDeep.copy(alpha = 0.7f))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toPersianDigits(),
                    color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.75f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun QuestionActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.95f))
            .border(
                width = 0.9.dp,
                color = MoalemYarColors.Gold.copy(alpha = 0.45f),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MoalemYarColors.Emerald.copy(alpha = 0.5f))
                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = title,
            color = MoalemYarColors.Ivory,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = MoalemYarColors.GoldLight.copy(alpha = 0.85f),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
