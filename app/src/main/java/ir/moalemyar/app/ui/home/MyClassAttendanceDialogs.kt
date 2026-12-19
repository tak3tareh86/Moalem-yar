package ir.moalemyar.app.ui.home

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.icu.util.Calendar
import android.icu.util.ULocale
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.persianAttendanceStatusLabel
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits

private fun maxDaysInPersianMonth(year: Int, month: Int): Int {
    if (month in 1..6) return 31
    if (month in 7..11) return 30
    return runCatching {
        val cal = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }.getOrDefault(29)
}

@Composable
internal fun AttendanceStudentNoteDialog(
    student: LocalStudent,
    currentStatus: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (status: String, note: String) -> Unit
) {
    val context = LocalContext.current
    var selectedStatus by remember(student.id) { mutableStateOf(currentStatus.ifBlank { "absent" }) }
    var noteText by remember(student.id) { mutableStateOf(initialNote) }

    val quickNotes = listOf(
        "تماس با ولی",
        "بیماری / استعلاجی",
        "تأخیر سرویس",
        "مرخصی با اطلاع قبلی",
        "سفر خانوادگی"
    )
    val statuses = listOf("present", "absent", "late", "excused")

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
                    imageVector = Icons.Default.EditNote,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "${student.firstName} ${student.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    )
                    Text(
                        text = "یادداشت و وضعیت حضور امروز",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (student.parentPhone.isNotBlank() || student.parentName.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Forest)
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.parentName.ifBlank { "ولی دانش‌آموز" },
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (student.parentPhone.isNotBlank()) {
                                Text(
                                    text = student.parentPhone.toPersianDigits(),
                                    color = MoalemYarColors.Ivory,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (student.parentPhone.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Emerald)
                                    .clickable {
                                        val dialIntent = Intent(
                                            Intent.ACTION_DIAL,
                                            Uri.parse("tel:${student.parentPhone.trim()}")
                                        )
                                        runCatching { context.startActivity(dialIntent) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("attendance_call_parent_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "تماس با ولی",
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "تماس",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "وضعیت ثبت‌شده:",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statuses.forEach { st ->
                        val active = selectedStatus == st
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(
                                    0.8.dp,
                                    if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedStatus = st }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = persianAttendanceStatusLabel(st),
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Text(
                    text = "یادداشت آماده:",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickNotes.forEach { preset ->
                        val active = noteText == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(
                                    0.8.dp,
                                    if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { noteText = preset }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = preset,
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("توضیح معلم (علت غیبت یا تأخیر)") },
                    maxLines = 3,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("attendance_student_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedStatus, noteText.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.testTag("save_attendance_note_button")
            ) {
                Text("ذخیره", fontWeight = FontWeight.Bold)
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
internal fun AttendanceDateJumpDialog(
    initialDateAscii: String,
    todayAscii: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var dateInput by remember(initialDateAscii) { mutableStateOf(initialDateAscii.toPersianDigits()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text("انتخاب تاریخ شمسی", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "تاریخ را با قالب ۱۴۰۵/۰۹/۲۴ وارد کنید یا به امروز برگردید.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.5.sp
                )
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it; errorText = null },
                    label = { Text("تاریخ (سال/ماه/روز)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("attendance_jump_date_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onApply(todayAscii) }) {
                    Text("امروز", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val parts = dateInput.trim().toAsciiDigits().split("/")
                        val year = parts.getOrNull(0)?.toIntOrNull()
                        val month = parts.getOrNull(1)?.toIntOrNull()
                        val day = parts.getOrNull(2)?.toIntOrNull()
                        val maxDay = if (year != null && month in 1..12) {
                            maxDaysInPersianMonth(year, month!!)
                        } else 0
                        val valid = parts.size == 3 &&
                            year in 1300..1500 &&
                            month in 1..12 &&
                            day in 1..maxDay
                        if (!valid) {
                            errorText = if (month in 1..12 && year in 1300..1500 && day != null && day > maxDay) {
                                "ماه انتخابی حداکثر ${maxDay.toPersianDigits()} روز دارد."
                            } else {
                                "لطفاً تاریخ معتبر مثل ۱۴۰۵/۰۹/۲۴ وارد کنید."
                            }
                        } else {
                            val normalized = parts[0].padStart(4, '0') + "/" +
                                parts[1].padStart(2, '0') + "/" +
                                parts[2].padStart(2, '0')
                            onApply(normalized)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Emerald,
                        contentColor = MoalemYarColors.GoldLight
                    )
                ) {
                    Text("نمایش تاریخ", fontWeight = FontWeight.Bold)
                }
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
internal fun ClearAttendanceConfirmDialog(
    formattedDate: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text("پاک‌کردن حضور و غیاب این روز", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
        },
        text = {
            Text(
                text = "آیا تمام وضعیت‌های ثبت‌شده برای «$formattedDate» پاک شوند تا دوباره ثبت کنید؟",
                fontSize = 12.5.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB3261E),
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_clear_attendance_button")
            ) {
                Text("پاک‌کردن", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
