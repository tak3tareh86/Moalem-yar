package ir.moalemyar.app.ui.home

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.ParentMessageTemplates
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun ParentMessageTemplatesDialog(
    students: List<LocalStudent>,
    teacherName: String,
    schoolName: String,
    todayShamsi: String,
    classSubjects: List<String> = emptyList(),
    initialTemplateId: String? = null,
    onDismiss: () -> Unit,
    onLogCommunication: ((studentId: Long?, contactName: String, subject: String, details: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val initialTemplate = remember(initialTemplateId) {
        ParentMessageTemplates.templates.firstOrNull { it.id == initialTemplateId }
            ?: ParentMessageTemplates.templates.first()
    }
    val subjectOptions = remember(classSubjects) {
        classSubjects.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { FieldPresetOptions.allElementarySubjects }
    }

    var selectedTemplate by remember(initialTemplate) { mutableStateOf(initialTemplate) }
    var selectedStudent by remember { mutableStateOf<LocalStudent?>(students.firstOrNull()) }
    var isGeneralClass by remember { mutableStateOf(students.isEmpty()) }
    var subjectText by remember(subjectOptions) { mutableStateOf(subjectOptions.firstOrNull().orEmpty()) }
    var messageDate by remember { mutableStateOf(todayShamsi) }
    var isManuallyEdited by remember { mutableStateOf(false) }
    var noticeText by remember { mutableStateOf<String?>(null) }

    fun buildMessage(
        tpl: ParentMessageTemplates.Template = selectedTemplate,
        stu: LocalStudent? = if (isGeneralClass) null else selectedStudent,
        subj: String = subjectText,
        date: String = messageDate
    ): String {
        val sName = stu?.let { "${it.firstName} ${it.lastName}" }.orEmpty()
        return ParentMessageTemplates.fillTemplate(
            pattern = tpl.textPattern,
            studentName = sName,
            teacherName = teacherName,
            schoolName = schoolName,
            dateShamsi = date.ifBlank { todayShamsi },
            subject = subj
        )
    }

    var messageBody by remember { mutableStateOf(buildMessage()) }

    val refreshIfAuto: (
        tpl: ParentMessageTemplates.Template,
        stu: LocalStudent?,
        subj: String,
        date: String
    ) -> Unit = { tpl, stu, subj, date ->
        if (!isManuallyEdited) {
            messageBody = buildMessage(tpl = tpl, stu = stu, subj = subj, date = date)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MoalemYarColors.Gold,
        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.5f),
        focusedTextColor = MoalemYarColors.Ivory,
        unfocusedTextColor = MoalemYarColors.Ivory,
        focusedLabelColor = MoalemYarColors.GoldLight,
        unfocusedLabelColor = MoalemYarColors.GoldLight.copy(alpha = 0.78f),
        cursorColor = MoalemYarColors.GoldLight
    )

    val activeStudent = if (isGeneralClass) null else selectedStudent
    val needsDate = selectedTemplate.textPattern.contains("{تاریخ}")
    val needsSubject = selectedTemplate.textPattern.contains("{درس}")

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
                    Text("آماده‌سازی پیام رسمی برای شاد، ایتا و پیامک", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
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
                                    isManuallyEdited = false
                                    noticeText = null
                                    messageBody = buildMessage(tpl = t)
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.title,
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // انتخاب دانش‌آموز یا پیام عمومی کلاس
                Text("مخاطب پیام:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isGeneralClass) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (isGeneralClass) 0.9f else 0.45f), RoundedCornerShape(9.dp))
                            .clickable {
                                isGeneralClass = true
                                noticeText = null
                                refreshIfAuto(selectedTemplate, null, subjectText, messageDate)
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "عمومی کلاس",
                            color = if (isGeneralClass) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    students.forEach { s ->
                        val picked = !isGeneralClass && selectedStudent?.id == s.id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.7.dp, MoalemYarColors.Emerald, RoundedCornerShape(9.dp))
                                .clickable {
                                    isGeneralClass = false
                                    selectedStudent = s
                                    noticeText = null
                                    refreshIfAuto(selectedTemplate, s, subjectText, messageDate)
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${s.firstName} ${s.lastName}",
                                color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // تاریخ جلسه / پیام (شمسی)
                if (needsDate) {
                    PersianDatePickerField(
                        value = messageDate,
                        onValueChange = { nextDate ->
                            messageDate = nextDate
                            refreshIfAuto(selectedTemplate, activeStudent, subjectText, nextDate)
                        },
                        label = if (selectedTemplate.id == "parent_meeting") "تاریخ جلسه اولیا" else "تاریخ درج‌شده در پیام",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // فیلد موضوع درس (۴ ستونه با دروس کلاس فعال)
                if (needsSubject) {
                    EditableDropdownField(
                        value = subjectText,
                        onValueChange = { nextSubj ->
                            subjectText = nextSubj
                            refreshIfAuto(selectedTemplate, activeStudent, nextSubj, messageDate)
                        },
                        label = "نام درس مربوطه",
                        options = subjectOptions,
                        placeholder = "مثلاً ریاضی یا فارسی",
                        colors = fieldColors,
                        gridColumns = 4,
                        modifier = Modifier.fillMaxWidth().testTag("template_subject_input")
                    )
                }

                // متن پیام نهایی با محافظت از ویرایش دستی
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("متن نهایی پیام (قابل ویرایش):", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (isManuallyEdited) {
                        TextButton(
                            onClick = {
                                isManuallyEdited = false
                                messageBody = buildMessage()
                                noticeText = "متن از روی قالب بروزرسانی شد."
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(3.dp))
                            Text("بازسازی قالب", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = messageBody,
                    onValueChange = {
                        messageBody = it
                        isManuallyEdited = true
                    },
                    minLines = 4,
                    maxLines = 7,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("template_body_input")
                )

                noticeText?.let {
                    Text(it, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // دکمه‌های عملیاتی: کپی و اشتراک‌گذاری
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(messageBody))
                            noticeText = "متن پیام کپی شد. می‌توانید در شاد، ایتا یا پیامک الصاق کنید."
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_copy_btn")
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
                        border = BorderStroke(1.dp, MoalemYarColors.Gold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("template_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("اشتراک‌گذاری", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // ارسال مستقیم پیامک به شماره ولی
                val parentPhone = activeStudent?.parentPhone?.toAsciiDigits()?.trim().orEmpty()
                if (parentPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$parentPhone")).apply {
                                    putExtra("sms_body", messageBody)
                                }
                                context.startActivity(smsIntent)
                            }.onFailure {
                                noticeText = "امکان باز کردن برنامه پیامک وجود ندارد."
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, MoalemYarColors.GoldLight.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_sms_btn")
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("ارسال پیامک مستقیم به ولی", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // ثبت در سوابق ارتباط با اولیا (با کنتراست خوانا)
                if (onLogCommunication != null) {
                    OutlinedButton(
                        onClick = {
                            val stu = activeStudent
                            val contact = stu?.parentName?.ifBlank { "ولی دانش‌آموز" } ?: "همه اولیای کلاس"
                            onLogCommunication(
                                stu?.id,
                                contact,
                                selectedTemplate.title,
                                messageBody
                            )
                            noticeText = "پیام با موفقیت در دفتر سوابق ارتباطی ثبت شد."
                        },
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, MoalemYarColors.Ivory.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("template_log_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = MoalemYarColors.Ivory, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("ثبت در سوابق ارتباط با اولیا", color = MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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
