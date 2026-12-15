package ir.moalemyar.app.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.StudentEvaluationSummary
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar
import ir.moalemyar.app.util.StudentPhotoUtils

@Composable
internal fun myClassFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MoalemYarColors.Gold,
    unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.48f),
    focusedTextColor = MoalemYarColors.IvoryLight,
    unfocusedTextColor = MoalemYarColors.IvoryLight,
    focusedLabelColor = MoalemYarColors.GoldLight,
    unfocusedLabelColor = MoalemYarColors.Ivory.copy(alpha = 0.85f),
    focusedPlaceholderColor = MoalemYarColors.Ivory.copy(alpha = 0.55f),
    unfocusedPlaceholderColor = MoalemYarColors.Ivory.copy(alpha = 0.55f),
    cursorColor = MoalemYarColors.GoldLight
)

@Composable
internal fun ClassFormDialog(
    existing: LocalClass?,
    onDismiss: () -> Unit,
    onSave: (title: String, grade: String, schoolYear: String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var grade by remember(existing) { mutableStateOf(existing?.grade.orEmpty()) }
    var schoolYear by remember(existing) { mutableStateOf(existing?.schoolYear.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickGrades = listOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text(
                text = if (existing == null) "ثبت کلاس جدید" else "ویرایش کلاس",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = { Text("نام کلاس (مثلاً پنجم الف)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_class_title_input")
                )

                Text(
                    text = "انتخاب سریع پایه:",
                    color = MoalemYarColors.Ivory,
                    style = MaterialTheme.typography.labelSmall
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickGrades.forEach { suggestion ->
                        val selected = grade == suggestion
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MoalemYarColors.Emerald
                                    else MoalemYarColors.Forest
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { grade = suggestion }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = suggestion,
                                color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("پایه تحصیلی") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_class_grade_input")
                )

                OutlinedTextField(
                    value = schoolYear,
                    onValueChange = { schoolYear = it },
                    label = { Text("سال تحصیلی (مثلاً ۱۴۰۵-۱۴۰۶)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_class_year_input")
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MoalemYarColors.GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorText = "لطفاً نام کلاس را وارد کنید."
                    } else {
                        onSave(title.trim(), grade.trim(), schoolYear.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.testTag("dialog_save_class_button")
            ) {
                Text(if (existing == null) "ثبت کلاس" else "ذخیره تغییرات", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun StudentAddDialog(
    classTitle: String,
    onDismiss: () -> Unit,
    onSave: (
        firstName: String,
        lastName: String,
        nationalId: String,
        birthDate: String,
        parentName: String,
        parentPhone: String,
        notes: String,
        photoPath: String
    ) -> Unit
) {
    val context = LocalContext.current
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = StudentPhotoUtils.savePhotoFromUri(context, uri)
            if (saved != null) {
                if (photoPath.isNotBlank() && photoPath != saved) {
                    StudentPhotoUtils.deletePhotoFile(photoPath)
                }
                photoPath = saved
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (photoPath.isNotBlank()) StudentPhotoUtils.deletePhotoFile(photoPath)
            onDismiss()
        },
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("افزودن دانش‌آموز", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    text = "کلاس: $classTitle",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.Forest.copy(alpha = 0.72f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .clickable {
                            photoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(10.dp)
                        .testTag("dialog_student_photo_picker"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudentAvatar(
                        photoPath = photoPath,
                        firstName = firstName.ifBlank { "د" },
                        size = 48.dp,
                        borderColor = MoalemYarColors.Gold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (photoPath.isBlank()) "انتخاب عکس دانش‌آموز (اختیاری)" else "عکس انتخاب شد (لمس برای تغییر)",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "عکس داخل پرونده و کارنامه رسمی نمایش داده می‌شود",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                            fontSize = 10.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "انتخاب عکس",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; errorText = null },
                    label = { Text("نام *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_student_first_name")
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; errorText = null },
                    label = { Text("نام خانوادگی *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_student_last_name")
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = nationalId,
                        onValueChange = { nationalId = it },
                        label = { Text("کد ملی") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("تولد") },
                        placeholder = { Text("۱۳۹۵/۰۶/۱۲", fontSize = 10.sp) },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("نام ولی (اختیاری)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_student_parent_name")
                )
                OutlinedTextField(
                    value = parentPhone,
                    onValueChange = { parentPhone = it },
                    label = { Text("شماره تماس ولی (اختیاری)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_student_parent_phone")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت تربیتی / آموزشی (اختیاری)") },
                    maxLines = 3,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_student_notes")
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MoalemYarColors.GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (firstName.isBlank() || lastName.isBlank()) {
                        errorText = "نام و نام خانوادگی دانش‌آموز الزامی است."
                    } else {
                        onSave(
                            firstName.trim(),
                            lastName.trim(),
                            nationalId.trim(),
                            birthDate.trim(),
                            parentName.trim(),
                            parentPhone.trim(),
                            notes.trim(),
                            photoPath
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.testTag("dialog_save_student_button")
            ) {
                Text("ثبت دانش‌آموز", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (photoPath.isNotBlank()) StudentPhotoUtils.deletePhotoFile(photoPath)
                onDismiss()
            }) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun StudentDetailDialog(
    student: LocalStudent,
    attendanceSummary: Map<String, Int>,
    evaluations: List<StudentEvaluationSummary>,
    starCount: Int,
    onAwardStar: () -> Unit,
    onDismiss: () -> Unit,
    onSaveEdit: (firstName: String, lastName: String, parentName: String, parentPhone: String, notes: String) -> Unit,
    onDelete: () -> Unit
) {
    var firstName by remember(student.id) { mutableStateOf(student.firstName) }
    var lastName by remember(student.id) { mutableStateOf(student.lastName) }
    var parentName by remember(student.id) { mutableStateOf(student.parentName) }
    var parentPhone by remember(student.id) { mutableStateOf(student.parentPhone) }
    var notes by remember(student.id) { mutableStateOf(student.notes) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MoalemYarColors.Emerald)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "${student.firstName} ${student.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "پرونده دانش‌آموز",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "خلاصه سوابق حضور و غیاب",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailMiniStat("حاضر", attendanceSummary["present"] ?: 0, Modifier.weight(1f))
                    DetailMiniStat("غایب", attendanceSummary["absent"] ?: 0, Modifier.weight(1f))
                    DetailMiniStat("تأخیر", attendanceSummary["late"] ?: 0, Modifier.weight(1f))
                    DetailMiniStat("موجه", attendanceSummary["excused"] ?: 0, Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(MoalemYarColors.Forest)
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(11.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MoalemYarColors.Gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ستاره‌های تشویقی: ${starCount.toPersianDigits()}",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = onAwardStar) {
                        Text("+ ثبت ستاره", color = MoalemYarColors.Gold, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Text(
                    text = "آخرین ارزشیابی‌های توصیفی",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (evaluations.isEmpty()) {
                    Text(
                        text = "هنوز ارزشیابی توصیفی برای این دانش‌آموز ثبت نشده است.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                        fontSize = 11.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        evaluations.take(4).forEach { eval ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Forest.copy(alpha = 0.75f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = listOf(eval.subject, eval.criterion)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                            .ifBlank { "ارزشیابی کلاسی" },
                                        color = MoalemYarColors.IvoryLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (eval.dateShamsi.isNotBlank()) {
                                        Text(
                                            text = eval.dateShamsi.toPersianDigits(),
                                            color = MoalemYarColors.Ivory.copy(alpha = 0.7f),
                                            fontSize = 9.5.sp
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MoalemYarColors.Emerald)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = eval.level,
                                        color = MoalemYarColors.GoldLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                Text(
                    text = "ویرایش مشخصات پرونده",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; errorText = null },
                    label = { Text("نام *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("detail_student_first_name")
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; errorText = null },
                    label = { Text("نام خانوادگی *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("detail_student_last_name")
                )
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
                    label = { Text("یادداشت معلم") },
                    maxLines = 3,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("detail_student_notes")
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(2.dp))
                if (!confirmDelete) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("detail_student_delete_prompt")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف دانش‌آموز",
                            tint = Color(0xFFFFB4A9),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " حذف دانش‌آموز از کلاس",
                            color = Color(0xFFFFB4A9),
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF4A1B17))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "حذف شود؟",
                            color = Color(0xFFFFD5CE),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { confirmDelete = false }) {
                                Text("لغو", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                            }
                            Button(
                                onClick = onDelete,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFB3261E),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("detail_student_confirm_delete")
                            ) {
                                Text("تأیید حذف", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (firstName.isBlank() || lastName.isBlank()) {
                        errorText = "نام و نام خانوادگی نمی‌تواند خالی باشد."
                    } else {
                        onSaveEdit(firstName.trim(), lastName.trim(), parentName.trim(), parentPhone.trim(), notes.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.testTag("detail_student_save_button")
            ) {
                Text("ذخیره تغییرات", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun DetailMiniStat(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MoalemYarColors.Forest)
            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toPersianDigits(),
            color = MoalemYarColors.GoldLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = MoalemYarColors.Ivory,
            fontSize = 9.5.sp
        )
    }
}

@Composable
internal fun DeleteClassConfirmDialog(
    classItem: LocalClass,
    studentCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text("حذف کلاس «${classItem.title}»", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Text(
                text = if (studentCount > 0) {
                    "با حذف این کلاس، پرونده ${studentCount.toPersianDigits()} دانش‌آموز و سوابق حضور و غیاب آن نیز پاک می‌شود. آیا مطمئن هستید؟"
                } else {
                    "آیا از حذف این کلاس مطمئن هستید؟"
                },
                fontSize = 13.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB3261E),
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_class_button")
            ) {
                Text("حذف کلاس", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
