package ir.moalemyar.app.ui.dossier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.IranianElementaryCurriculum
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.data.local.StudentDossierPresets
import ir.moalemyar.app.data.local.StudentLearningProfile
import ir.moalemyar.app.data.local.StudentSubjectSkillRecord
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.InlineDropdownChipTray
import ir.moalemyar.app.ui.home.IranianOfficialReportCardSection
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun DossierEducationTab(
    dossier: StudentComprehensiveDossier,
    onSaveLearningProfile: (StudentLearningProfile) -> Unit,
    onSaveSubjectSkill: (StudentSubjectSkillRecord) -> Unit,
    onDeleteSubjectSkill: (Long) -> Unit
) {
    val lp = dossier.learningProfile
    var strengths by remember(lp) { mutableStateOf(lp.learningStrengths) }
    var difficulties by remember(lp) { mutableStateOf(lp.learningDifficulties) }
    var preferred by remember(lp) { mutableStateOf(lp.preferredActivities) }
    var practiceAreas by remember(lp) { mutableStateOf(lp.practiceAreas) }
    var interests by remember(lp) { mutableStateOf(lp.specialInterests) }
    var participation by remember(lp) { mutableStateOf(lp.participationNotes) }
    var engagement by remember(lp) { mutableStateOf(lp.engagementNotes) }
    var goals by remember(lp) { mutableStateOf(lp.learningGoals) }

    var editingSkill by remember { mutableStateOf<StudentSubjectSkillRecord?>(null) }
    var showSkillDialog by remember { mutableStateOf(false) }

    val subjectOptions = remember(dossier.baseDossier.reportCard.classSubjects) {
        (dossier.baseDossier.reportCard.classSubjects + StudentDossierPresets.elementarySubjects)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DossierSectionCard(
            title = "پروفایل یادگیری و ویژگی‌های آموزشی",
            subtitle = "شناخت نقاط قوت، علایق و زمینه‌های نیازمند تمرین بیشتر"
        ) {
            val colors = lightCardFieldColors()
            OutlinedTextField(
                value = strengths,
                onValueChange = { strengths = it },
                label = { Text("نقاط قوت یادگیری") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth().testTag("dossier_edu_strengths")
            )
            OutlinedTextField(
                value = difficulties,
                onValueChange = { difficulties = it },
                label = { Text("چالش‌ها و دشواری‌های یادگیری") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = preferred,
                onValueChange = { preferred = it },
                label = { Text("فعالیت‌های یادگیری مورد علاقه دانش‌آموز") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = practiceAreas,
                onValueChange = { practiceAreas = it },
                label = { Text("موضوعات نیازمند تمرین و مرور") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = interests,
                onValueChange = { interests = it },
                label = { Text("علایق و استعدادهای ویژه") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = participation,
                onValueChange = { participation = it },
                label = { Text("میزان مشارکت در فعالیت‌های کلاسی") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = engagement,
                onValueChange = { engagement = it },
                label = { Text("توجه، دقت و پیگیری در کلاس") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = goals,
                onValueChange = { goals = it },
                label = { Text("اهداف کوتاه‌مدت یادگیری") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSaveLearningProfile(
                        StudentLearningProfile(
                            studentId = dossier.identity.studentId,
                            learningStrengths = strengths,
                            learningDifficulties = difficulties,
                            preferredActivities = preferred,
                            practiceAreas = practiceAreas,
                            specialInterests = interests,
                            participationNotes = participation,
                            engagementNotes = engagement,
                            learningGoals = goals
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_save_learning_profile")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(5.dp))
                Text("ذخیره پروفایل آموزشی", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }

        DossierSectionCard(
            title = "مهارت‌های موضوعی و دروس ابتدایی",
            subtitle = "ثبت روند پیشرفت، شواهد و تاریخ پیگیری برای هر درس",
            trailingContent = {
                Button(
                    onClick = { editingSkill = null; showSkillDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Gold,
                        contentColor = MoalemYarColors.ForestDeep
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("dossier_add_skill_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ثبت درس", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        ) {
            if (dossier.subjectSkills.isEmpty()) {
                Text(
                    "هنوز ارزیابی مهارت اختصاصی برای دروس این دانش‌آموز ثبت نشده است.",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.5.sp
                )
            } else {
                dossier.subjectSkills.forEachIndexed { idx, sk ->
                    if (idx > 0) HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sk.subjectName, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    DossierBadgePill(sk.skillLevel)
                                    DossierBadgePill(
                                        text = sk.progressTrend,
                                        backgroundColor = MoalemYarColors.Gold.copy(alpha = 0.2f),
                                        contentColor = MoalemYarColors.ForestDeep
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { editingSkill = sk; showSkillDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش مهارت", tint = MoalemYarColors.Emerald)
                                }
                                IconButton(onClick = { onDeleteSubjectSkill(sk.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف مهارت", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        if (sk.observations.isNotBlank()) {
                            Text("مشاهده معلم: ${sk.observations}", color = MoalemYarColors.Ink, fontSize = 11.sp)
                        }
                        if (sk.improvementAreas.isNotBlank()) {
                            Text("نیاز به تقویت: ${sk.improvementAreas}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                        }
                        if (sk.evidence.isNotBlank() || sk.followUpDate.isNotBlank()) {
                            Text(
                                text = buildList {
                                    if (sk.evidence.isNotBlank()) add("شواهد: ${sk.evidence}")
                                    if (sk.followUpDate.isNotBlank()) add("پیگیری: ${sk.followUpDate.toPersianDigits()}")
                                    if (sk.academicYear.isNotBlank()) add("سال: ${sk.academicYear.toPersianDigits()}")
                                }.joinToString(" • "),
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSkillDialog) {
        SubjectSkillFormDialog(
            existing = editingSkill,
            studentId = dossier.identity.studentId,
            defaultYear = dossier.identity.academicYear.ifBlank { dossier.currentClass.schoolYear },
            subjectOptions = subjectOptions,
            onDismiss = { showSkillDialog = false; editingSkill = null },
            onSave = { rec ->
                onSaveSubjectSkill(rec)
                showSkillDialog = false
                editingSkill = null
            }
        )
    }
}

@Composable
private fun SubjectSkillFormDialog(
    existing: StudentSubjectSkillRecord?,
    studentId: Long,
    defaultYear: String,
    subjectOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (StudentSubjectSkillRecord) -> Unit
) {
    var subjectName by remember(existing) { mutableStateOf(existing?.subjectName ?: subjectOptions.firstOrNull().orEmpty()) }
    var skillLevel by remember(existing) { mutableStateOf(existing?.skillLevel?.ifBlank { "خوب" } ?: "خوب") }
    var progressTrend by remember(existing) { mutableStateOf(existing?.progressTrend?.ifBlank { "رو به رشد" } ?: "رو به رشد") }
    var observations by remember(existing) { mutableStateOf(existing?.observations.orEmpty()) }
    var improvementAreas by remember(existing) { mutableStateOf(existing?.improvementAreas.orEmpty()) }
    var evidence by remember(existing) { mutableStateOf(existing?.evidence.orEmpty()) }
    var followUpDate by remember(existing) { mutableStateOf(existing?.followUpDate.orEmpty()) }
    var year by remember(existing) { mutableStateOf(existing?.academicYear?.ifBlank { defaultYear } ?: defaultYear) }
    var err by remember { mutableStateOf<String?>(null) }
    var skillLevelExpanded by remember { mutableStateOf(false) }
    var trendExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت مهارت درس" else "ویرایش مهارت درس", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditableDropdownField(
                    value = subjectName,
                    onValueChange = { subjectName = it; err = null },
                    label = "نام درس / مهارت *",
                    options = subjectOptions,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditableDropdownField(
                        value = skillLevel,
                        onValueChange = { skillLevel = it },
                        label = "سطح مهارت",
                        options = IranianElementaryCurriculum.OFFICIAL_DESCRIPTIVE_GRADES,
                        horizontalScrollMenu = true,
                        suppressInlineMenu = true,
                        expandedOverride = skillLevelExpanded,
                        onExpandedChange = { next ->
                            skillLevelExpanded = next
                            if (next) trendExpanded = false
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    EditableDropdownField(
                        value = progressTrend,
                        onValueChange = { progressTrend = it },
                        label = "روند پیشرفت",
                        options = StudentDossierPresets.skillTrends,
                        horizontalScrollMenu = true,
                        suppressInlineMenu = true,
                        expandedOverride = trendExpanded,
                        onExpandedChange = { next ->
                            trendExpanded = next
                            if (next) skillLevelExpanded = false
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                InlineDropdownChipTray(
                    visible = skillLevelExpanded,
                    options = IranianElementaryCurriculum.OFFICIAL_DESCRIPTIVE_GRADES,
                    selectedValue = skillLevel,
                    onSelect = { skillLevel = it; skillLevelExpanded = false }
                )
                InlineDropdownChipTray(
                    visible = trendExpanded,
                    options = StudentDossierPresets.skillTrends,
                    selectedValue = progressTrend,
                    onSelect = { progressTrend = it; trendExpanded = false }
                )
                OutlinedTextField(
                    value = observations,
                    onValueChange = { observations = it },
                    label = { Text("مشاهدات و عملکرد دانش‌آموز") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = improvementAreas,
                    onValueChange = { improvementAreas = it },
                    label = { Text("بخش‌های نیازمند تقویت") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = evidence,
                    onValueChange = { evidence = it },
                    label = { Text("نمونه کار / شواهد ارزیابی") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PersianDatePickerField(
                        value = followUpDate,
                        onValueChange = { followUpDate = it },
                        label = "تاریخ پیگیری",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it },
                        label = {
                            Text(
                                text = "سال تحصیلی",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(0.8f).fillMaxHeight()
                    )
                }
                err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subjectName.isBlank()) {
                        err = "نام درس الزامی است."
                    } else {
                        onSave(
                            StudentSubjectSkillRecord(
                                id = existing?.id ?: 0L,
                                studentId = studentId,
                                academicYear = year.trim(),
                                subjectName = subjectName.trim(),
                                skillLevel = skillLevel.ifBlank { "خوب" },
                                observations = observations,
                                progressTrend = progressTrend.ifBlank { "پایدار" },
                                improvementAreas = improvementAreas,
                                evidence = evidence,
                                followUpDate = followUpDate,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun DossierAcademicsTab(
    dossier: StudentComprehensiveDossier,
    termTitle: String,
    term1Month: String,
    term2Month: String,
    onSetTermMonth: (term: String, month: String) -> Unit,
    schoolName: String,
    teacherName: String,
    onSelectTerm: (String) -> Unit,
    onSaveReportCardEntry: (subject: String, level: String, comment: String) -> Unit,
    onSaveTermRemarks: (discipline: String, cooperation: String, hygiene: String, generalComment: String) -> Unit,
    onExportReportCardPdf: () -> Unit,
    onShareReportCardPdf: () -> Unit,
    onOpenSourceModule: (menu: Int, moduleTable: String) -> Unit
) {
    val base = dossier.baseDossier
    var selectedSubject by remember { mutableStateOf("همه دروس") }
    val allSubjects = remember(base) {
        (listOf("همه دروس") +
            base.reportCard.classSubjects +
            base.examResults.map { it.subject } +
            base.evaluations.map { it.subject } +
            base.assignments.map { it.subject })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    fun matchesSubject(s: String): Boolean = selectedSubject == "همه دروس" || s.contains(selectedSubject, ignoreCase = true)

    val filteredExams = base.examResults.filter { matchesSubject(it.subject) }
    val filteredEvals = base.evaluations.filter { matchesSubject(it.subject) }
    val filteredTasks = base.assignments.filter { matchesSubject(it.subject) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // فیلتر درس و میانبر ماژول‌های اصلی
        DossierSectionCard(
            title = "فیلتر درس و دسترسی به ماژول‌های آموزشی",
            subtitle = "داده‌های این بخش مستقیماً از ماژول‌های آزمون، تکلیف، ارزشیابی و روان‌خوانی خوانده می‌شوند."
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allSubjects.forEach { subj ->
                    val picked = selectedSubject == subj
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(11.dp))
                            .clickable { selectedSubject = subj }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = subj,
                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                            fontSize = 11.sp,
                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onOpenSourceModule(2, "exams") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = MoalemYarColors.Emerald)
                    Spacer(Modifier.size(3.dp))
                    Text("آزمون‌ها", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onOpenSourceModule(2, "evaluations") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = MoalemYarColors.Emerald)
                    Spacer(Modifier.size(3.dp))
                    Text("ارزشیابی", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onOpenSourceModule(2, "assignments") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = MoalemYarColors.Emerald)
                    Spacer(Modifier.size(3.dp))
                    Text("تکالیف", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // کارنامه توصیفی رسمی ایران
        IranianOfficialReportCardSection(
            data = base.reportCard,
            termTitle = termTitle,
            term1Month = term1Month,
            term2Month = term2Month,
            onSetTermMonth = onSetTermMonth,
            schoolName = schoolName,
            teacherName = teacherName,
            onSelectTerm = onSelectTerm,
            onSaveSubjectGrade = onSaveReportCardEntry,
            onSaveTermRemarks = onSaveTermRemarks,
            onExportPdf = onExportReportCardPdf,
            onSharePdf = onShareReportCardPdf
        )

        // نتایج آزمون‌ها
        DossierSectionCard(
            title = "نتایج آزمون‌ها (${filteredExams.size.toPersianDigits()})",
            subtitle = "آزمون‌های کلاسی و مستمر دانش‌آموز"
        ) {
            if (filteredExams.isEmpty()) {
                Text("نتیجه آزمونی در این فیلتر ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
            } else {
                filteredExams.forEachIndexed { idx, ex ->
                    if (idx > 0) HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ex.examTitle} (${ex.subject.ifBlank { "کلاسی" }})", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("تاریخ: ${ex.examDateShamsi.toPersianDigits()}" + if (ex.note.isNotBlank()) " • ${ex.note}" else "", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                        }
                        DossierBadgePill(
                            ex.score?.let { "$it از ${ex.totalScore}".toPersianDigits() }
                                ?: ex.descriptiveLevel.ifBlank { "ثبت‌شده" }
                        )
                    }
                }
            }
        }

        // ارزشیابی‌های توصیفی و تکالیف و روان‌خوانی
        DossierSectionCard(
            title = "ارزشیابی‌های توصیفی (${filteredEvals.size.toPersianDigits()}) و تکالیف (${filteredTasks.size.toPersianDigits()})",
            subtitle = "روان‌خوانی ثبت‌شده: ${base.readingChecks.size.toPersianDigits()} مورد"
        ) {
            if (filteredEvals.isEmpty() && filteredTasks.isEmpty() && base.readingChecks.isEmpty()) {
                Text("سابقه‌ای در این بخش ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
            } else {
                filteredEvals.take(12).forEach { ev ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ev.subject} — ${ev.criterion} (${ev.dateShamsi.toPersianDigits()})", color = MoalemYarColors.Ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        DossierBadgePill(ev.level)
                    }
                }
                if (filteredTasks.isNotEmpty()) {
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    filteredTasks.take(12).forEach { t ->
                        val stLabel = when (t.status) {
                            "done" -> "تحویل شده"
                            "late" -> "با تأخیر"
                            else -> "در انتظار"
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t.assignmentTitle} (${t.subject})", color = MoalemYarColors.Ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            DossierBadgePill(stLabel, backgroundColor = MoalemYarColors.Cream, contentColor = MoalemYarColors.ForestDeep)
                        }
                    }
                }
                if (base.readingChecks.isNotEmpty()) {
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    base.readingChecks.take(6).forEach { rc ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("روان‌خوانی: ${rc.passageTitle} (${rc.dateShamsi.toPersianDigits()})", color = MoalemYarColors.Ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            DossierBadgePill("${rc.wpm} کلمه/دقیقه")
                        }
                    }
                }
            }
        }
    }
}
