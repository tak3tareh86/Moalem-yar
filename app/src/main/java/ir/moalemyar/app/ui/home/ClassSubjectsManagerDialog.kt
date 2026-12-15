package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassSubjectRecord
import ir.moalemyar.app.data.local.IranianElementaryCurriculum
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun ClassSubjectsManagerDialog(
    localClass: LocalClass,
    subjects: List<ClassSubjectRecord>,
    onAddSubject: (String) -> Unit,
    onDeleteSubject: (ClassSubjectRecord) -> Unit,
    onResetToOfficial: () -> Unit,
    onDismiss: () -> Unit
) {
    var newSubjectTitle by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val normalizedGrade = IranianElementaryCurriculum.normalizeGrade(localClass.grade)
    val gradeDisplay = normalizedGrade.ifBlank { localClass.grade.ifBlank { "ابتدایی" } }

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
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "دروس کلاس ${localClass.title}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Text(
                        text = "مطابق لیست رسمی آموزش و پرورش (پایه $gradeDisplay)",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newSubjectTitle,
                        onValueChange = { newSubjectTitle = it; errorText = null },
                        label = { Text("افزودن درس دستی") },
                        placeholder = { Text("مثلاً: خوشنویسی یا مهارت‌های زندگی", fontSize = 11.sp) },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_subject_input")
                    )
                    Button(
                        onClick = {
                            if (newSubjectTitle.isBlank()) {
                                errorText = "نام درس را وارد کنید."
                            } else {
                                onAddSubject(newSubjectTitle.trim())
                                newSubjectTitle = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("add_custom_subject_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "افزودن درس", modifier = Modifier.size(18.dp))
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "فهرست دروس فعال (${subjects.size.toPersianDigits()} درس):",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                subjects.forEachIndexed { idx, subj ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Forest)
                            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${(idx + 1).toPersianDigits()}. ${subj.title}",
                                color = MoalemYarColors.IvoryLight,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (subj.isCustom) MoalemYarColors.Gold.copy(alpha = 0.25f)
                                        else MoalemYarColors.Emerald
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (subj.isCustom) "دستی" else "رسمی",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteSubject(subj) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف درس ${subj.title}",
                                tint = Color(0xFFFFB4A9),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onResetToOfficial,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("reset_official_subjects_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "همگام‌سازی مجدد با دروس رسمی پایه $gradeDisplay",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                )
            ) {
                Text("تأیید و بستن", fontWeight = FontWeight.Bold)
            }
        }
    )
}
