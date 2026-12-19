package ir.moalemyar.app.ui.home

import android.content.Context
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
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.ParentMessageTemplates
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun ParentMessageTemplatesDialog(
    students: List<LocalStudent>,
    teacherName: String,
    schoolName: String,
    todayShamsi: String,
    onDismiss: () -> Unit,
    onLogCommunication: ((studentId: Long?, contactName: String, subject: String, details: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var selectedTemplate by remember { mutableStateOf(ParentMessageTemplates.templates.first()) }
    var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
    var subjectText by remember { mutableStateOf("ریاضی") }
    var noticeText by remember { mutableStateOf<String?>(null) }

    var messageBody by remember(selectedTemplate, selectedStudent, subjectText, teacherName, schoolName) {
        val sName = selectedStudent?.let { "${it.firstName} ${it.lastName}" } ?: ""
        mutableStateOf(
            ParentMessageTemplates.fillTemplate(
                pattern = selectedTemplate.textPattern,
                studentName = sName,
                teacherName = teacherName,
                schoolName = schoolName,
                dateShamsi = todayShamsi,
                subject = subjectText
            )
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MoalemYarColors.Emerald,
        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.5f),
        focusedTextColor = MoalemYarColors.Ivory,
        unfocusedTextColor = MoalemYarColors.Ivory,
        focusedLabelColor = MoalemYarColors.GoldLight,
        unfocusedLabelColor = MoalemYarColors.GoldLight.copy(alpha = 0.7f)
    )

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
                    imageVector = Icons.Default.Chat,
                    contentDescription = null,
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text("قالب‌های پیام ارتباط با اولیا", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("آماده‌سازی پیام شکیل برای شاد، ایتا و پیامک", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // انتخاب قالب
                Text("نوع پیام:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ParentMessageTemplates.templates.forEach { t ->
                        val picked = selectedTemplate.id == t.id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                                .clickable {
                                    selectedTemplate = t
                                    val sName = selectedStudent?.let { "${it.firstName} ${it.lastName}" } ?: ""
                                    messageBody = ParentMessageTemplates.fillTemplate(
                                        pattern = t.textPattern,
                                        studentName = sName,
                                        teacherName = teacherName,
                                        schoolName = schoolName,
                                        dateShamsi = todayShamsi,
                                        subject = subjectText
                                    )
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.title,
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // انتخاب دانش‌آموز
                if (students.isNotEmpty()) {
                    Text("انتخاب دانش‌آموز:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        students.forEach { s ->
                            val picked = selectedStudent?.id == s.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .border(0.7.dp, MoalemYarColors.Emerald, RoundedCornerShape(9.dp))
                                    .clickable {
                                        selectedStudent = s
                                        val sName = "${s.firstName} ${s.lastName}"
                                        messageBody = ParentMessageTemplates.fillTemplate(
                                            pattern = selectedTemplate.textPattern,
                                            studentName = sName,
                                            teacherName = teacherName,
                                            schoolName = schoolName,
                                            dateShamsi = todayShamsi,
                                            subject = subjectText
                                        )
                                    }
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${s.firstName} ${s.lastName}",
                                    color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // فیلد موضوع درس (در صورت لزوم)
                if (selectedTemplate.id in listOf("study_reminder", "appreciation", "homework_missing")) {
                    EditableDropdownField(
                        value = subjectText,
                        onValueChange = {
                            subjectText = it
                            val sName = selectedStudent?.let { s -> "${s.firstName} ${s.lastName}" } ?: ""
                            messageBody = ParentMessageTemplates.fillTemplate(
                                pattern = selectedTemplate.textPattern,
                                studentName = sName,
                                teacherName = teacherName,
                                schoolName = schoolName,
                                dateShamsi = todayShamsi,
                                subject = it
                            )
                        },
                        label = "نام درس مربوطه",
                        options = FieldPresetOptions.allElementarySubjects,
                        placeholder = "مثلاً ریاضی یا علوم",
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // متن پیام نهایی با امکان ویرایش دلخواه
                Text("متن نهایی پیام (قابل ویرایش):", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    minLines = 4,
                    maxLines = 7,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                noticeText?.let {
                    Text(it, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // دکمه‌های عملیاتی
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(messageBody))
                            noticeText = "متن پیام کپی شد. می‌توانید در شاد، ایتا یا پیامک الصاق (Paste) کنید."
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("کپی متن", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            TeacherPdfAndShareUtils.sharePlainText(context, selectedTemplate.title, messageBody)
                        },
                        shape = RoundedCornerShape(11.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MoalemYarColors.Gold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ارسال مستقیم", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (onLogCommunication != null && selectedStudent != null) {
                    OutlinedButton(
                        onClick = {
                            onLogCommunication(
                                selectedStudent?.id,
                                selectedStudent?.parentName?.ifBlank { "ولی دانش‌آموز" } ?: "ولی دانش‌آموز",
                                selectedTemplate.title,
                                messageBody
                            )
                            noticeText = "پیام با موفقیت در دفتر سوابق ارتباطی ثبت شد."
                        },
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("ثبت در سوابق ارتباط با اولیا", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            }
        }
    )
}
