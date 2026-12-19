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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalClass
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
                EditableDropdownField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorText = null
                    },
                    label = "نام کلاس",
                    options = FieldPresetOptions.classTitlePresets,
                    placeholder = "مثلاً پنجم الف",
                    testTag = "dialog_class_title_input",
                    modifier = Modifier.fillMaxWidth()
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

                EditableDropdownField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = "پایه تحصیلی",
                    options = FieldPresetOptions.grades,
                    testTag = "dialog_class_grade_input",
                    modifier = Modifier.fillMaxWidth()
                )

                EditableDropdownField(
                    value = schoolYear,
                    onValueChange = { schoolYear = it },
                    label = "سال تحصیلی",
                    options = FieldPresetOptions.schoolYears,
                    placeholder = "مثلاً ۱۴۰۵-۱۴۰۶",
                    testTag = "dialog_class_year_input",
                    modifier = Modifier.fillMaxWidth()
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
