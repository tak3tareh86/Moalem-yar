package ir.moalemyar.app.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun DigitalCertificateDialog(
    students: List<LocalStudent>,
    selectedStudentInitial: LocalStudent?,
    classTitle: String,
    teacherName: String,
    schoolName: String,
    todayShamsi: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedStudent by remember { mutableStateOf(selectedStudentInitial ?: students.firstOrNull()) }

    val presetAwards = FieldPresetOptions.awardTitlePresets

    var awardTitle by remember { mutableStateOf(presetAwards.first()) }
    var description by remember {
        mutableStateOf("با آرزوی درخشش مستمر و پیمودن پله‌های بلند پیروزی، دانایی و موفقیت در تمامی مراحل زندگی.")
    }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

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
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text("صدور لوح تقدیر و کارت تشویق دیجیتال", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("کلاس: $classTitle", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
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
                // انتخاب دانش‌آموز
                Text("دانش‌آموز منتخب:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                                .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                                .clickable { selectedStudent = s }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${s.firstName} ${s.lastName}",
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // عنوان تشویق
                Text("عنوان تشویق و افتخار:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetAwards.forEach { a ->
                        val picked = awardTitle == a
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.7.dp, MoalemYarColors.Emerald, RoundedCornerShape(9.dp))
                                .clickable { awardTitle = a }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = a,
                                color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                EditableDropdownField(
                    value = awardTitle,
                    onValueChange = { awardTitle = it },
                    label = "عنوان تقدیر",
                    options = presetAwards,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("متن پیام تبریک و آرزوی موفقیت") },
                    minLines = 3,
                    maxLines = 5,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                feedbackMessage?.let {
                    Text(it, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // دکمه‌های صدور و اشتراک‌گذاری
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            selectedStudent?.let { s ->
                                val studentName = "${s.firstName} ${s.lastName}".trim()
                                val titleCopy = awardTitle
                                val descCopy = description
                                pendingPdfPreview = PdfPreviewRequest(
                                    title = "لوح تقدیر $studentName",
                                    suggestedFileName = "لوح_تقدیر_${s.firstName}_${s.lastName}.pdf",
                                    badgeText = "لوح تقدیر",
                                    successMessage = "لوح تقدیر با موفقیت در قالب فایل PDF ذخیره شد."
                                ) { ctx, uri ->
                                    TeacherPdfAndShareUtils.exportCertificatePdf(
                                        context = ctx,
                                        destination = uri,
                                        studentName = studentName,
                                        classTitle = classTitle,
                                        awardTitle = titleCopy,
                                        description = descCopy,
                                        dateShamsi = todayShamsi,
                                        teacherName = teacherName,
                                        schoolName = schoolName
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("پیش‌نمایش و ذخیره", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (selectedStudent != null) {
                                val s = selectedStudent!!
                                val sName = "${s.firstName} ${s.lastName}"
                                TeacherPdfAndShareUtils.shareCachePdf(context, "certificate_${s.id}") { uri ->
                                    TeacherPdfAndShareUtils.exportCertificatePdf(
                                        context = context,
                                        destination = uri,
                                        studentName = sName,
                                        classTitle = classTitle,
                                        awardTitle = awardTitle,
                                        description = description,
                                        dateShamsi = todayShamsi,
                                        teacherName = teacherName,
                                        schoolName = schoolName
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MoalemYarColors.Gold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ارسال مستقیم", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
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

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = { feedbackMessage = it }
        )
    }
}
