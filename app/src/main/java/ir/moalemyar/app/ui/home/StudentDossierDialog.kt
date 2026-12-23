package ir.moalemyar.app.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.moalemyar.app.data.local.StudentFullDossierData
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.persianAttendanceStatusLabel
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar
import ir.moalemyar.app.util.StudentPhotoUtils
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun StudentDossierDialog(
    dossier: StudentFullDossierData,
    termTitle: String,
    term1Month: String,
    term2Month: String,
    onSetTermMonth: (term: String, month: String) -> Unit,
    schoolName: String,
    teacherName: String,
    onSelectTerm: (String) -> Unit,
    onChangePhoto: (String) -> Unit,
    onAwardStar: () -> Unit,
    onSaveProfile: (
        firstName: String,
        lastName: String,
        nationalId: String,
        birthDate: String,
        parentName: String,
        parentPhone: String,
        notes: String
    ) -> Unit,
    onSaveReportCardEntry: (subject: String, level: String, comment: String) -> Unit,
    onSaveTermRemarks: (discipline: String, cooperation: String, hygiene: String, generalComment: String) -> Unit,
    onDeleteStudent: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val student = dossier.student
    var selectedTab by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    var firstName by remember(student.id, student.firstName) { mutableStateOf(student.firstName) }
    var lastName by remember(student.id, student.lastName) { mutableStateOf(student.lastName) }
    var nationalId by remember(student.id, student.nationalId) { mutableStateOf(student.nationalId) }
    var birthDate by remember(student.id, student.birthDate) { mutableStateOf(student.birthDate) }
    var parentName by remember(student.id, student.parentName) { mutableStateOf(student.parentName) }
    var parentPhone by remember(student.id, student.parentPhone) { mutableStateOf(student.parentPhone) }
    var notes by remember(student.id, student.notes) { mutableStateOf(student.notes) }
    var confirmDelete by remember { mutableStateOf(false) }
    var profileError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = StudentPhotoUtils.savePhotoFromUri(context, uri, student.id)
            if (savedPath != null) {
                if (student.photoPath.isNotBlank() && student.photoPath != savedPath) {
                    StudentPhotoUtils.deletePhotoFile(student.photoPath)
                }
                onChangePhoto(savedPath)
                feedbackMessage = "عکس دانش‌آموز در پرونده ثبت شد."
            } else {
                feedbackMessage = "خواندن تصویر انتخاب‌شده انجام نشد."
            }
        }
    }

    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 18.dp)
                .widthIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            color = MoalemYarColors.ForestDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // هدر پرونده دانش‌آموز با عکس و مشخصات کلیدی
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("dossier_avatar_picker")
                    ) {
                        StudentAvatar(
                            photoPath = student.photoPath,
                            firstName = student.firstName,
                            size = 62.dp,
                            borderColor = MoalemYarColors.Gold,
                            fontSizeSp = 20
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MoalemYarColors.Gold)
                                .border(1.dp, MoalemYarColors.ForestDeep, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = "انتخاب عکس دانش‌آموز",
                                tint = MoalemYarColors.ForestDeep,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${student.firstName} ${student.lastName}",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "کلاس: ${dossier.localClass.title}".toPersianDigits(),
                                color = MoalemYarColors.Ivory.copy(alpha = 0.9f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (dossier.localClass.grade.isNotBlank()) {
                                Text(
                                    text = "پایه: ${dossier.localClass.grade}".toPersianDigits(),
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.82f),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (dossier.seatLabel.isNotBlank()) {
                                Text(
                                    text = "جایگاه: ${dossier.seatLabel}".toPersianDigits(),
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.82f),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (dossier.groupTitle.isNotBlank()) {
                                Text(
                                    text = "گروه: ${dossier.groupTitle}".toPersianDigits(),
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.82f),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MoalemYarColors.Gold.copy(alpha = 0.22f))
                                    .clickable(onClick = onAwardStar)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${dossier.starCount.toPersianDigits()} ستاره (+)",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (student.photoPath.isNotBlank()) {
                                Text(
                                    text = "حذف عکس",
                                    color = Color(0xFFFFB4A9),
                                    fontSize = 10.5.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            StudentPhotoUtils.deletePhotoFile(student.photoPath)
                                            onChangePhoto("")
                                            feedbackMessage = "عکس از پرونده حذف شد."
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dossier_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن پرونده",
                            tint = MoalemYarColors.Ivory
                        )
                    }
                }

                // تب‌های داخلی پرونده جامع
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DossierTabButton("مشخصات", Icons.Default.Person, selectedTab == 0, Modifier.weight(1f), "dossier_tab_0") { selectedTab = 0 }
                    DossierTabButton("حضور و درس", Icons.Default.AssignmentTurnedIn, selectedTab == 1, Modifier.weight(1f), "dossier_tab_1") { selectedTab = 1 }
                    DossierTabButton("ارزشیابی", Icons.Default.FamilyRestroom, selectedTab == 2, Modifier.weight(1f), "dossier_tab_2") { selectedTab = 2 }
                    DossierTabButton("کارنامه", Icons.Default.School, selectedTab == 3, Modifier.weight(1f), "dossier_tab_3") { selectedTab = 3 }
                }

                feedbackMessage?.let { msg ->
                    ModernFeedbackBanner(msg) { feedbackMessage = null }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(11.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.65f)),
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(5.dp))
                                    Text(
                                        text = if (student.photoPath.isBlank()) "انتخاب عکس دانش‌آموز" else "تغییر عکس پرونده",
                                        color = MoalemYarColors.GoldLight,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it; profileError = null },
                                label = { Text("نام *") },
                                singleLine = true,
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("detail_student_first_name")
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it; profileError = null },
                                label = { Text("نام خانوادگی *") },
                                singleLine = true,
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("detail_student_last_name")
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = nationalId,
                                    onValueChange = { nationalId = it },
                                    label = { Text("کد ملی") },
                                    singleLine = true,
                                    colors = myClassFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                PersianDatePickerField(
                                    value = birthDate,
                                    onValueChange = { birthDate = it },
                                    label = "تاریخ تولد",
                                    placeholder = "۱۳۹۵/۰۶/۱۲",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = parentName,
                                onValueChange = { parentName = it },
                                label = { Text("نام ولی") },
                                singleLine = true,
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("detail_student_parent_name")
                            )
                            OutlinedTextField(
                                value = parentPhone,
                                onValueChange = { parentPhone = it },
                                label = { Text("شماره تماس ولی") },
                                singleLine = true,
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("detail_student_parent_phone")
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("یادداشت تربیتی و آموزشی معلم") },
                                maxLines = 4,
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("detail_student_notes")
                            )

                            if (profileError != null) {
                                Text(profileError.orEmpty(), color = Color(0xFFFFB4A9), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    if (firstName.isBlank() || lastName.isBlank()) {
                                        profileError = "نام و نام خانوادگی نمی‌تواند خالی باشد."
                                    } else {
                                        onSaveProfile(firstName.trim(), lastName.trim(), nationalId.trim(), birthDate.trim(), parentName.trim(), parentPhone.trim(), notes.trim())
                                        feedbackMessage = "تغییرات مشخصات پرونده ذخیره شد."
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("detail_student_save_button")
                            ) {
                                Text("ذخیره تغییرات پرونده", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            if (!confirmDelete) {
                                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.testTag("detail_student_delete_prompt")) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB4A9), modifier = Modifier.size(16.dp))
                                    Text(" حذف دانش‌آموز از کلاس", color = Color(0xFFFFB4A9), fontSize = 12.sp)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF4A1B17)).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("پرونده و کل سوابق حذف شود؟", color = Color(0xFFFFD5CE), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { confirmDelete = false }) { Text("لغو", color = MoalemYarColors.Ivory, fontSize = 11.sp) }
                                        Button(
                                            onClick = onDeleteStudent,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E), contentColor = Color.White),
                                            modifier = Modifier.testTag("detail_student_confirm_delete")
                                        ) { Text("تأیید حذف", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }

                        1 -> {
                            DossierSectionTitle("آمار و تاریخچه حضور و غیاب")
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DossierStatBox("حاضر", dossier.attendanceSummary["present"] ?: 0, Modifier.weight(1f))
                                DossierStatBox("غایب", dossier.attendanceSummary["absent"] ?: 0, Modifier.weight(1f))
                                DossierStatBox("تأخیر", dossier.attendanceSummary["late"] ?: 0, Modifier.weight(1f))
                                DossierStatBox("موجه", dossier.attendanceSummary["excused"] ?: 0, Modifier.weight(1f))
                            }
                            if (dossier.attendanceHistory.isEmpty()) {
                                DossierEmptyHint("هنوز سابقه حضوروغیابی ثبت نشده است.")
                            } else {
                                dossier.attendanceHistory.take(10).forEach { rec ->
                                    DossierHistoryRow(
                                        title = rec.dateShamsi.toPersianDigits(),
                                        subtitle = rec.note.ifBlank { "بدون یادداشت" },
                                        badge = persianAttendanceStatusLabel(rec.status)
                                    )
                                }
                            }

                            DossierSectionTitle("وضعیت تکالیف کلاسی")
                            if (dossier.assignments.isEmpty()) {
                                DossierEmptyHint("هنوز تکلیفی برای این کلاس ثبت نشده است.")
                            } else {
                                dossier.assignments.forEach { task ->
                                    val stLabel = when (task.status) {
                                        "checked" -> "بررسی‌شده"
                                        "submitted" -> "تحویل داده‌شده"
                                        else -> "در انتظار"
                                    }
                                    DossierHistoryRow(
                                        title = listOf(task.subject, task.assignmentTitle).filter { it.isNotBlank() }.joinToString(" • "),
                                        subtitle = listOfNotNull(
                                            task.dueDateShamsi.takeIf { it.isNotBlank() }?.let { "موعد: ${it.toPersianDigits()}" },
                                            task.teacherFeedback.takeIf { it.isNotBlank() }
                                        ).joinToString(" — ").ifBlank { "بدون بازخورد" },
                                        badge = stLabel
                                    )
                                }
                            }

                            DossierSectionTitle("نتایج آزمون‌ها")
                            if (dossier.examResults.isEmpty()) {
                                DossierEmptyHint("هنوز نتیجه آزمونی برای این دانش‌آموز ثبت نشده است.")
                            } else {
                                dossier.examResults.forEach { ex ->
                                    val scoreTxt = ex.score?.let {
                                        val s = if (it % 1f == 0f) it.toInt().toString() else it.toString()
                                        val tot = if (ex.totalScore % 1f == 0f) ex.totalScore.toInt().toString() else ex.totalScore.toString()
                                        "$s از $tot".toPersianDigits()
                                    } ?: ex.descriptiveLevel.ifBlank { "ثبت‌شده" }
                                    DossierHistoryRow(
                                        title = "${ex.examTitle} (${ex.subject.ifBlank { "آزمون" }})",
                                        subtitle = listOfNotNull(ex.examDateShamsi.takeIf { it.isNotBlank() }?.toPersianDigits(), ex.note.takeIf { it.isNotBlank() }).joinToString(" • ").ifBlank { ex.descriptiveLevel },
                                        badge = scoreTxt
                                    )
                                }
                            }

                            DossierSectionTitle("سنجش روان‌خوانی و املا")
                            if (dossier.readingChecks.isEmpty()) {
                                DossierEmptyHint("هنوز سنجش روان‌خوانی ثبت نشده است.")
                            } else {
                                dossier.readingChecks.forEach { rc ->
                                    DossierHistoryRow(
                                        title = rc.passageTitle,
                                        subtitle = "${rc.dateShamsi.toPersianDigits()} • ${rc.wordsCount.toPersianDigits()} کلمه در ${rc.durationSeconds.toPersianDigits()} ثانیه" +
                                            if (rc.errorsNote.isNotBlank()) " — ${rc.errorsNote}" else "",
                                        badge = "${rc.wpm.toPersianDigits()} ک/د"
                                    )
                                }
                            }
                        }

                        2 -> {
                            DossierSectionTitle("سوابق ارزشیابی توصیفی")
                            if (dossier.evaluations.isEmpty()) {
                                DossierEmptyHint("هنوز ارزشیابی توصیفی برای این دانش‌آموز ثبت نشده است.")
                            } else {
                                dossier.evaluations.forEach { ev ->
                                    DossierHistoryRow(
                                        title = listOf(ev.subject, ev.criterion).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "ارزشیابی کلاسی" },
                                        subtitle = ev.dateShamsi.toPersianDigits().ifBlank { "بدون تاریخ" },
                                        badge = ev.level
                                    )
                                }
                            }

                            DossierSectionTitle("سوابق ارتباط و تماس با اولیا")
                            if (dossier.communicationLogs.isEmpty()) {
                                DossierEmptyHint("هنوز ارتباطی با اولیای این دانش‌آموز ثبت نشده است.")
                            } else {
                                dossier.communicationLogs.forEach { log ->
                                    DossierHistoryRow(
                                        title = log.subject,
                                        subtitle = "${log.contactName.ifBlank { "ولی" }} • ${log.details}".trim(),
                                        badge = if (log.status == "resolved") "انجام شد" else "پیگیری"
                                    )
                                }
                            }
                        }

                        else -> {
                            IranianOfficialReportCardSection(
                                data = dossier.reportCard,
                                termTitle = termTitle,
                                term1Month = term1Month,
                                term2Month = term2Month,
                                onSetTermMonth = onSetTermMonth,
                                schoolName = schoolName,
                                teacherName = teacherName,
                                onSelectTerm = onSelectTerm,
                                onSaveSubjectGrade = { subj, lvl, comment ->
                                    onSaveReportCardEntry(subj, lvl, comment)
                                    feedbackMessage = "نمره درس «$subj» در کارنامه $termTitle ثبت شد."
                                },
                                onSaveTermRemarks = { d, c, h, general ->
                                    onSaveTermRemarks(d, c, h, general)
                                    feedbackMessage = "انضباط و نظر کلی کارنامه $termTitle ذخیره شد."
                                },
                                onExportPdf = {
                                    val rcData = dossier.reportCard
                                    val term = termTitle
                                    val tMonth = if (termTitle == "نوبت دوم") term2Month else term1Month
                                    val stuName = "${student.firstName} ${student.lastName}".trim()
                                    pendingPdfPreview = PdfPreviewRequest(
                                        title = "کارنامه $term — $stuName",
                                        suggestedFileName = "کارنامه_${student.firstName}_${student.lastName}.pdf",
                                        badgeText = "کارنامه رسمی",
                                        successMessage = "کارنامه رسمی PDF دانش‌آموز ذخیره شد."
                                    ) { ctx, uri ->
                                        TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                                            context = ctx,
                                            destination = uri,
                                            data = rcData,
                                            termTitle = term,
                                            termMonth = tMonth,
                                            teacherName = teacherName,
                                            schoolName = schoolName
                                        )
                                    }
                                },
                                onSharePdf = {
                                    runCatching {
                                        TeacherPdfAndShareUtils.shareCachePdf(context, "report_card_${student.id}") { uri ->
                                            TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                                                context = context,
                                                destination = uri,
                                                data = dossier.reportCard,
                                                termTitle = termTitle,
                                                termMonth = if (termTitle == "نوبت دوم") term2Month else term1Month,
                                                teacherName = teacherName,
                                                schoolName = schoolName
                                            )
                                        }
                                    }.onFailure { feedbackMessage = it.message ?: "ارسال PDF انجام نشد." }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = { feedbackMessage = it }
        )
    }
}

@Composable
private fun DossierTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MoalemYarColors.Gold else MoalemYarColors.Forest)
            .border(0.8.dp, if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun DossierSectionTitle(text: String) {
    Text(
        text = text,
        color = MoalemYarColors.GoldLight,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
private fun DossierEmptyHint(text: String) {
    Text(
        text = text,
        color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
        fontSize = 11.5.sp
    )
}

@Composable
private fun DossierStatBox(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MoalemYarColors.Forest)
            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(count.toPersianDigits(), color = MoalemYarColors.GoldLight, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MoalemYarColors.Ivory, fontSize = 9.5.sp)
    }
}

@Composable
private fun DossierHistoryRow(title: String, subtitle: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.85f))
            .border(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MoalemYarColors.IvoryLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 10.sp)
            }
        }
        Spacer(Modifier.size(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(MoalemYarColors.Emerald)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(badge, color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}
