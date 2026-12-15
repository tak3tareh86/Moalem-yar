package ir.moalemyar.app.ui.home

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.data.local.LearningResourceRecord
import ir.moalemyar.app.data.local.LessonPlanRecord
import ir.moalemyar.app.data.local.QuestionRecord
import ir.moalemyar.app.data.local.WorksheetRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.lessonPlansTabItems(
    plans: List<LessonPlanRecord>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddPlan: () -> Unit,
    onEditPlan: (LessonPlanRecord) -> Unit,
    onSharePlan: (LessonPlanRecord) -> Unit,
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

    val visible = plans.filter {
        val q = searchQuery.trim()
        q.isBlank() || it.title.contains(q, true) || it.subject.contains(q, true) || it.objectives.contains(q, true)
    }

    if (visible.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "هنوز طرح درسی ثبت نشده است",
                description = "اهداف آموزشی، مراحل تدریس و وسایل مورد نیاز هر جلسه را ثبت کنید و در صورت نیاز به‌راحتی به اشتراک بگذارید.",
                actionLabel = "ثبت طرح درس جدید",
                onAction = onAddPlan,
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
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        OutlinedButton(onClick = { onSharePlan(plan) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onEditPlan(plan) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onDeletePlan(plan) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 40.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف طرح درس", tint = Color(0xFF9E2A2B), modifier = Modifier.size(15.dp))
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
    searchQuery: String,
    onSelectSubTab: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddExam: () -> Unit,
    onPreviewExam: (ExamRecord) -> Unit,
    onOpenExamResults: (ExamRecord) -> Unit,
    onEditExam: (ExamRecord) -> Unit,
    onDeleteExam: (ExamRecord) -> Unit,
    onAddQuestion: () -> Unit,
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

    val q = searchQuery.trim()
    if (subTab == 0) {
        val visible = exams.filter { q.isBlank() || it.title.contains(q, true) || it.subject.contains(q, true) }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "هنوز آزمونی ساخته نشده است",
                    description = "سؤال‌ها را در «بانک سؤال» ذخیره کنید و مستقیماً درون آزمون‌ساز انتخاب کرده و خروجی PDF بگیرید.",
                    actionLabel = "ساخت آزمون جدید",
                    onAction = onAddExam,
                    testTag = "edu_exams_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { exam ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("پیش‌نمایش/PDF", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenExamResults(exam) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.9f).heightIn(min = 40.dp)
                            ) {
                                Icon(Icons.Default.FactCheck, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("نتایج", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { onEditExam(exam) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 40.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش آزمون", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                            }
                            OutlinedButton(onClick = { onDeleteExam(exam) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 40.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف آزمون", tint = Color(0xFF9E2A2B), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        val visible = questions.filter { q.isBlank() || it.question.contains(q, true) || it.subject.contains(q, true) || it.grade.contains(q, true) }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "بانک سؤال خالی است",
                    description = "سؤال‌های تستی، کوتاه‌پاسخ و تشریحی خود را دسته‌بندی‌شده ذخیره کنید تا در آزمون‌ساز استفاده شوند.",
                    actionLabel = "ثبت اولین سؤال",
                    onAction = onAddQuestion,
                    testTag = "edu_questions_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { item ->
                val typeLabel = when (item.questionType) {
                    "mcq" -> "تستی"
                    "essay" -> "تشریحی"
                    else -> "کوتاه‌پاسخ"
                }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                listOfNotNull(typeLabel, item.subject.ifBlank { null }, item.grade.ifBlank { null }).joinToString(" • "),
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text("بارم: ${item.score.toString().removeSuffix(".0").toPersianDigits()}", color = MoalemYarColors.MutedInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(item.question, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        if (item.optionsText.isNotBlank()) Text(item.optionsText, color = MoalemYarColors.Ink.copy(alpha = 0.8f), fontSize = 11.sp)
                        if (item.answer.isNotBlank()) Text("پاسخ: ${item.answer}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onEditQuestion(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 38.dp)) {
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onDeleteQuestion(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 38.dp)) {
                                Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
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
                placeholder = if (subTab == 0) "جستجو در منابع..." else "جستجو در کاربرگ‌ها...",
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
        item {
            ModernFilterChipRow(
                options = listOf("همه", "یادداشت", "لینک", "کتاب/جزوه", "رسانه"),
                selected = resourceTypeFilter,
                onSelect = onResourceFilterChange
            )
        }
        val typeToCode = mapOf("یادداشت" to "note", "لینک" to "link", "کتاب/جزوه" to "book", "رسانه" to "media")
        val visible = resources.filter { r ->
            val typeOk = resourceTypeFilter == "همه" || r.resourceType == typeToCode[resourceTypeFilter]
            val qOk = q.isBlank() || r.title.contains(q, true) || r.subject.contains(q, true) || r.description.contains(q, true)
            typeOk && qOk
        }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "منبع آموزشی ثبت نشده است",
                    description = "لینک‌های آموزشی، خلاصه نکات تدریس و معرفی کتاب‌های کمک‌درسی را اینجا دسته‌بندی کنید.",
                    actionLabel = "افزودن منبع آموزشی",
                    onAction = onAddResource,
                    testTag = "edu_resources_empty"
                )
            }
        } else {
            items(visible, key = { it.id }) { item ->
                val typeLabel = when (item.resourceType) {
                    "link" -> "لینک"
                    "book" -> "کتاب/جزوه"
                    "media" -> "رسانه"
                    else -> "یادداشت"
                }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                            Box(modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(MoalemYarColors.Emerald).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                Text(typeLabel, color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        val meta = listOfNotNull(item.subject.ifBlank { null }, item.grade.ifBlank { null }).joinToString(" • ")
                        if (meta.isNotBlank()) Text(meta, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        if (item.uri.isNotBlank()) Text("نشانی: ${item.uri}", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                        if (item.description.isNotBlank()) Text(item.description, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onShareResource(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 38.dp)) {
                                Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onEditResource(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 38.dp)) {
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onDeleteResource(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 38.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف منبع", tint = Color(0xFF9E2A2B), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        val visible = worksheets.filter { q.isBlank() || it.title.contains(q, true) || it.subject.contains(q, true) || it.body.contains(q, true) }
        if (visible.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "هنوز کاربرگی ساخته نشده است",
                    description = "کاربرگ‌های تمرین و املای کلاسی بسازید و خروجی PDF آماده چاپ بگیرید.",
                    actionLabel = "ساخت کاربرگ جدید",
                    onAction = onAddWorksheet,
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
                                modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { onShareWorksheet(sheet) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 38.dp)) {
                                Text("اشتراک", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onEditWorksheet(sheet) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 38.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش کاربرگ", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                            }
                            OutlinedButton(onClick = { onDeleteWorksheet(sheet) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 38.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف کاربرگ", tint = Color(0xFF9E2A2B), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
