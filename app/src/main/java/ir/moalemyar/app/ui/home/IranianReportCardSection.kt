package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.IranianElementaryCurriculum
import ir.moalemyar.app.data.local.IranianReportCardSubjectRow
import ir.moalemyar.app.data.local.OfficialReportCardData
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar

@Composable
internal fun IranianOfficialReportCardSection(
    data: OfficialReportCardData,
    termTitle: String,
    term1Month: String,
    term2Month: String,
    onSetTermMonth: (term: String, month: String) -> Unit,
    schoolName: String,
    teacherName: String,
    onSelectTerm: (String) -> Unit,
    onSaveSubjectGrade: (subject: String, level: String, comment: String) -> Unit,
    onSaveTermRemarks: (discipline: String, cooperation: String, hygiene: String, generalComment: String) -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    var editingSubjectRow by remember { mutableStateOf<IranianReportCardSubjectRow?>(null) }
    var showRemarksDialog by remember { mutableStateOf(false) }
    var showBrandingDialog by remember { mutableStateOf(false) }
    var activeMonthPickerTerm by remember { mutableStateOf<String?>(null) }
    val selectedMonth = if (termTitle == "نوبت دوم") term2Month else term1Month

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // انتخاب نوبت
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("نوبت اول", "نوبت دوم").forEach { term ->
                val picked = termTitle == term
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                        .border(
                            0.8.dp,
                            if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.45f),
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { onSelectTerm(term) }
                        .padding(vertical = 10.dp)
                        .testTag("report_term_${if (term == "نوبت اول") "1" else "2"}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = term,
                        color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TermMonthButton(
                term = "نوبت اول",
                selectedMonth = term1Month,
                expanded = activeMonthPickerTerm == "نوبت اول",
                modifier = Modifier.weight(1f)
            ) {
                activeMonthPickerTerm = if (activeMonthPickerTerm == "نوبت اول") null else "نوبت اول"
            }
            TermMonthButton(
                term = "نوبت دوم",
                selectedMonth = term2Month,
                expanded = activeMonthPickerTerm == "نوبت دوم",
                modifier = Modifier.weight(1f)
            ) {
                activeMonthPickerTerm = if (activeMonthPickerTerm == "نوبت دوم") null else "نوبت دوم"
            }
        }
        InlineTermMonthGrid(
            activeTerm = activeMonthPickerTerm,
            currentMonth = when (activeMonthPickerTerm) {
                "نوبت دوم" -> term2Month
                "نوبت اول" -> term1Month
                else -> ""
            },
            onSelect = { month ->
                val targetTerm = activeMonthPickerTerm ?: return@InlineTermMonthGrid
                onSetTermMonth(targetTerm, month)
                activeMonthPickerTerm = null
            }
        )
        // سربرگ و شناسنامه کارنامه ایران
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MoalemYarColors.IvoryLight)
                .border(1.4.dp, MoalemYarColors.Emerald, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.Emerald.copy(alpha = 0.12f))
                    .padding(vertical = 7.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "جمهوری اسلامی ایران — وزارت آموزش و پرورش",
                    color = MoalemYarColors.ForestDeep,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "کارنامه توصیفی ${IranianElementaryCurriculum.periodLabelForGrade(data.grade)} ($termTitle${selectedMonth.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""})",
                    color = MoalemYarColors.Emerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentAvatar(
                    photoPath = data.student.photoPath,
                    firstName = data.student.firstName,
                    size = 54.dp,
                    borderColor = MoalemYarColors.Emerald,
                    fontSizeSp = 18
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${data.student.firstName} ${data.student.lastName}",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "ولی: ${data.student.parentName.ifBlank { "—" }} • کلاس: ${data.classTitle} (پایه ${data.grade.ifBlank { "ابتدایی" }})",
                        color = MoalemYarColors.Ink,
                        fontSize = 10.5.sp
                    )
                    Text(
                        text = buildList {
                            if (schoolName.isNotBlank()) add("آموزشگاه: $schoolName")
                            if (teacherName.isNotBlank()) add("آموزگار: $teacherName")
                            if (data.schoolYear.isNotBlank()) add("سال ${data.schoolYear.toPersianDigits()}")
                        }.joinToString(" • ").ifBlank { "پرونده رسمی آموزشگاهی" },
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.sp
                    )
                }
            }

            HorizontalDivider(color = MoalemYarColors.Emerald.copy(alpha = 0.25f))

            Text(
                text = "برای ثبت یا ویرایش نمره توصیفی هر درس، روی ردیف آن بزنید:",
                color = MoalemYarColors.MutedInk,
                fontSize = 10.sp
            )

            // هدر جدول
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MoalemYarColors.Emerald)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("درس", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                Text("نوبت ۱", color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
                Text("نوبت ۲", color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
            }

            data.iranianSubjectRows.forEachIndexed { idx, row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (idx % 2 == 0) Color(0xFFFFF8E8) else MoalemYarColors.Ivory)
                        .border(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .clickable { editingSubjectRow = row }
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                        .testTag("report_subject_row_$idx"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${(idx + 1).toPersianDigits()}. ${row.subject}",
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1.3f)
                        )
                        ReportGradeChip(level = row.term1Level, modifier = Modifier.weight(0.8f))
                        Spacer(Modifier.size(4.dp))
                        ReportGradeChip(level = row.term2Level, modifier = Modifier.weight(0.8f))
                    }
                    if (row.teacherComment.isNotBlank()) {
                        Text(
                            text = "توصیه معلم: ${row.teacherComment}",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // بخش اخلاقی و انضباطی کارنامه ایران
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.Emerald.copy(alpha = 0.08f))
                    .border(0.8.dp, MoalemYarColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .clickable { showRemarksDialog = true }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ارزشیابی اخلاقی، انضباطی و نظر کلی ($termTitle)",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش انضباط و نظر کلی",
                        tint = MoalemYarColors.Emerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "انضباط: ${data.termRemarks.disciplineLevel} • همکاری: ${data.termRemarks.cooperationLevel} • بهداشت و نظم: ${data.termRemarks.hygieneLevel}",
                    color = MoalemYarColors.Ink,
                    fontSize = 10.5.sp
                )
                Text(
                    text = "حضور: ${data.presentCount.toPersianDigits()} | غیبت: ${data.absentCount.toPersianDigits()} | تأخیر: ${data.lateCount.toPersianDigits()} | موجه: ${data.excusedCount.toPersianDigits()}" +
                        (data.readingWpmLatest?.let { " | روان‌خوانی: ${it.toPersianDigits()} کلمه/دقیقه" } ?: ""),
                    color = MoalemYarColors.MutedInk,
                    fontSize = 10.sp
                )
                if (data.termRemarks.generalComment.isNotBlank()) {
                    Text(
                        text = "نظر آموزگار: ${data.termRemarks.generalComment}",
                        color = MoalemYarColors.Forest,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportPdf,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dossier_export_report_pdf")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(5.dp))
                Text("ذخیره کارنامه PDF", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onSharePdf,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MoalemYarColors.Gold),
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 48.dp)
                    .testTag("dossier_share_report_pdf")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(5.dp))
                Text("ارسال PDF", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        OutlinedButton(
            onClick = { showBrandingDialog = true },
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("report_card_customize_branding_btn")
        ) {
            Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text("شخصی‌سازی قالب، سربرگ و امضاهای کارنامه", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }

    editingSubjectRow?.let { row ->
        val initialLevel = if (termTitle == "نوبت دوم") row.term2Level.ifBlank { "خوب" } else row.term1Level.ifBlank { "خوب" }
        ReportSubjectGradeDialog(
            subject = row.subject,
            termTitle = termTitle,
            initialLevel = initialLevel,
            initialComment = row.teacherComment,
            classId = data.student.classId,
            classGrade = data.grade,
            classSubjects = data.classSubjects,
            onDismiss = { editingSubjectRow = null },
            onSave = { level, comment ->
                onSaveSubjectGrade(row.subject, level, comment)
                editingSubjectRow = null
            }
        )
    }

    if (showRemarksDialog) {
        ReportTermRemarksDialog(
            termTitle = termTitle,
            initialDiscipline = data.termRemarks.disciplineLevel,
            initialCooperation = data.termRemarks.cooperationLevel,
            initialHygiene = data.termRemarks.hygieneLevel,
            initialComment = data.termRemarks.generalComment,
            classId = data.student.classId,
            classGrade = data.grade,
            classSubjects = data.classSubjects,
            onDismiss = { showRemarksDialog = false },
            onSave = { d, c, h, comment ->
                onSaveTermRemarks(d, c, h, comment)
                showRemarksDialog = false
            }
        )
    }

    if (showBrandingDialog) {
        DocumentBrandingSettingsDialog(
            initialTab = 1,
            onDismiss = { showBrandingDialog = false }
        )
    }
}

@Composable
private fun TermMonthButton(
    term: String,
    selectedMonth: String,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    OutlinedButton(
        onClick = onToggle,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(
            width = if (expanded) 1.2.dp else 0.9.dp,
            color = if (expanded) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.65f)
        )
    ) {
        Text(
            text = "$term: ${selectedMonth.ifBlank { "بدون ماه" }}",
            color = MoalemYarColors.GoldLight,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "انتخاب ماه $term",
            tint = MoalemYarColors.GoldLight,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (expanded) 180f else 0f)
        )
    }
}

@Composable
private fun InlineTermMonthGrid(
    activeTerm: String?,
    currentMonth: String,
    onSelect: (String) -> Unit
) {
    val months = remember {
        listOf("بدون ماه", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند", "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور")
    }
    AnimatedVisibility(
        visible = activeTerm != null,
        enter = expandVertically(animationSpec = tween(180)) + fadeIn(tween(150)),
        exit = shrinkVertically(animationSpec = tween(140)) + fadeOut(tween(120))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MoalemYarColors.ForestDeep)
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "انتخاب ماه کارنامه برای ${activeTerm.orEmpty()}:",
                color = MoalemYarColors.GoldLight,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
            months.chunked(4).forEach { rowMonths ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowMonths.forEach { month ->
                        val normalizedMonth = if (month == "بدون ماه") "" else month
                        val picked = currentMonth == normalizedMonth
                        Surface(
                            onClick = { onSelect(normalizedMonth) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(
                                0.75.dp,
                                if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = month,
                                    color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    repeat(4 - rowMonths.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
@Composable
private fun ReportGradeChip(level: String, modifier: Modifier = Modifier) {
    val bg = when (level) {
        "خیلی خوب" -> MoalemYarColors.Emerald
        "خوب" -> MoalemYarColors.Jade
        "قابل قبول" -> MoalemYarColors.GoldDeep
        "نیاز به تلاش بیشتر" -> Color(0xFF9E2A2B)
        else -> MoalemYarColors.Cream
    }
    val fg = if (level.isBlank()) MoalemYarColors.MutedInk else Color.White
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = level.ifBlank { "—" },
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ReportSubjectGradeDialog(
    subject: String,
    termTitle: String,
    initialLevel: String,
    initialComment: String,
    classId: Long,
    classGrade: String,
    classSubjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (level: String, comment: String) -> Unit
) {
    var level by remember { mutableStateOf(initialLevel) }
    var comment by remember { mutableStateOf(initialComment) }
    var showFeedbackBank by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ارزشیابی درس «$subject» — $termTitle", fontWeight = FontWeight.Bold, fontSize = 14.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("مقیاس رسمی توصیفی:", color = MoalemYarColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IranianElementaryCurriculum.OFFICIAL_DESCRIPTIVE_GRADES.forEach { lvl ->
                        val picked = level == lvl
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .clickable { level = lvl }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = lvl,
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.IvoryLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("توصیه و شرح پیشرفت معلم:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { showFeedbackBank = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, MoalemYarColors.Gold)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("بانک جملات آماده", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    placeholder = { Text("توصیه معلم برای ثبت در کارنامه...", fontSize = 11.5.sp) },
                    maxLines = 3,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(level, comment) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight)
            ) {
                Text("ثبت در کارنامه", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )

    if (showFeedbackBank) {
        DescriptiveFeedbackDialog(
            initialSubject = subject,
            initialLevel = level,
            classId = classId,
            classGrade = classGrade,
            classSubjects = classSubjects,
            onDismiss = { showFeedbackBank = false },
            onSelectFeedback = { selectedText ->
                comment = if (comment.isBlank()) selectedText else "$comment. $selectedText"
                showFeedbackBank = false
            }
        )
    }
}

@Composable
private fun ReportTermRemarksDialog(
    termTitle: String,
    initialDiscipline: String,
    initialCooperation: String,
    initialHygiene: String,
    initialComment: String,
    classId: Long,
    classGrade: String,
    classSubjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (discipline: String, cooperation: String, hygiene: String, comment: String) -> Unit
) {
    var discipline by remember { mutableStateOf(initialDiscipline) }
    var cooperation by remember { mutableStateOf(initialCooperation) }
    var hygiene by remember { mutableStateOf(initialHygiene) }
    var generalComment by remember { mutableStateOf(initialComment) }
    var showFeedbackBank by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("انضباط و نظر کلی کارنامه ($termTitle)", fontWeight = FontWeight.Bold, fontSize = 14.5.sp) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 390.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                GradeSelectorRow("انضباط و رعایت مقررات:", discipline) { discipline = it }
                GradeSelectorRow("همکاری و مسئولیت‌پذیری:", cooperation) { cooperation = it }
                GradeSelectorRow("بهداشت و نظم فردی:", hygiene) { hygiene = it }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نظر و توصیه کلی آموزگار برای والدین:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { showFeedbackBank = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, MoalemYarColors.Gold)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("بانک توصیه‌ها", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(
                    value = generalComment,
                    onValueChange = { generalComment = it },
                    placeholder = { Text("نظر و توصیه کلی آموزگار جهت راهنمایی اولیا...", fontSize = 11.5.sp) },
                    maxLines = 4,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(discipline, cooperation, hygiene, generalComment) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight)
            ) {
                Text("ذخیره در کارنامه", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )

    if (showFeedbackBank) {
        DescriptiveFeedbackDialog(
            initialSubject = "شایستگی‌های عمومی",
            initialLevel = "خیلی خوب",
            classId = classId,
            classGrade = classGrade,
            classSubjects = classSubjects,
            onDismiss = { showFeedbackBank = false },
            onSelectFeedback = { selectedText ->
                generalComment = if (generalComment.isBlank()) selectedText else "$generalComment. $selectedText"
                showFeedbackBank = false
            }
        )
    }
}

@Composable
private fun GradeSelectorRow(label: String, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IranianElementaryCurriculum.OFFICIAL_DESCRIPTIVE_GRADES.forEach { lvl ->
                val picked = selected == lvl
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable { onSelect(lvl) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lvl,
                        color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
