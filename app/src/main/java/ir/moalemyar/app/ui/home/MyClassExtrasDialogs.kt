package ir.moalemyar.app.ui.home

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DailyAttendanceRecord
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.persianAttendanceStatusLabel
import ir.moalemyar.app.data.local.SidaExcelParser
import ir.moalemyar.app.data.local.SidaStudentImportItem
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun BulkImportStudentsDialog(
    classTitle: String,
    onDismiss: () -> Unit,
    onImportText: (String) -> Unit,
    onImportSida: (List<SidaStudentImportItem>) -> Unit
) {
    val context = LocalContext.current
    var rawText by remember { mutableStateOf("") }
    var fileNotice by remember { mutableStateOf<String?>(null) }
    var parsedSidaList by remember { mutableStateOf<List<SidaStudentImportItem>>(emptyList()) }

    val detectedCount = remember(rawText) {
        rawText.lineSequence().count { it.trim().isNotBlank() }
    }

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val items = SidaExcelParser.parseUri(context, uri)
            if (items.isNotEmpty()) {
                parsedSidaList = items
                fileNotice = "تعداد ${items.size.toPersianDigits()} دانش‌آموز با مشخصات کامل (کد ملی، ولی و...) از سامانه سیدا/اکسل شناسایی شد."
            } else {
                val importedLines = TeacherPdfAndShareUtils.parseStudentsCsvLines(context, uri)
                if (importedLines.isNotBlank()) {
                    rawText = if (rawText.isBlank()) importedLines else "$rawText\n$importedLines"
                    parsedSidaList = emptyList()
                    fileNotice = "فایل خوانده شد. اسامی به کادر اضافه شدند."
                } else {
                    fileNotice = "اطلاعات معتبری در فایل پیدا نشد."
                }
            }
        }
    }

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
                    imageVector = Icons.Default.GroupAdd,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text("ورود دانش‌آموزان از سیدا / اکسل", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    Text("کلاس: $classTitle", color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "می‌توانید مستقیم فایل اکسل (XLSX) دانلودشده از سامانه سیدا یا فایل CSV/متنی را انتخاب کنید یا اسامی را دستی بنویسید:",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.9f),
                    fontSize = 11.5.sp
                )
                OutlinedButton(
                    onClick = {
                        csvPicker.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "text/comma-separated-values",
                                "text/csv",
                                "text/plain",
                                "application/csv",
                                "*/*"
                            )
                        )
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().testTag("pick_csv_students_btn")
                ) {
                    Text("انتخاب فایل اکسل سیدا (XLSX / CSV / متنی)", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                fileNotice?.let {
                    Text(it, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }

                if (parsedSidaList.isNotEmpty()) {
                    Text("پیش‌نمایش اطلاعات استخراج‌شده:", color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Forest)
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        parsedSidaList.forEachIndexed { idx, s ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${(idx + 1).toPersianDigits()}. ${s.firstName} ${s.lastName}", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                if (s.nationalId.isNotBlank()) {
                                    Text("کد ملی: ${s.nationalId.toPersianDigits()}", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        placeholder = {
                            Text(
                                text = "علی رضایی\nحسین محمدی\nمهدی کریمی",
                                fontSize = 12.sp
                            )
                        },
                        minLines = 4,
                        maxLines = 6,
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("bulk_students_input")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MoalemYarColors.Forest)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    val count = if (parsedSidaList.isNotEmpty()) parsedSidaList.size else detectedCount
                    Text(
                        text = if (count > 0) {
                            "${count.toPersianDigits()} دانش‌آموز آماده ثبت در این کلاس است."
                        } else {
                            "هنوز فایلی انتخاب یا اسمی وارد نشده است."
                        },
                        color = if (count > 0) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            val count = if (parsedSidaList.isNotEmpty()) parsedSidaList.size else detectedCount
            Button(
                onClick = {
                    if (parsedSidaList.isNotEmpty()) {
                        onImportSida(parsedSidaList)
                    } else if (detectedCount > 0) {
                        onImportText(rawText)
                    }
                },
                enabled = count > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.testTag("confirm_bulk_import_button")
            ) {
                Text("ثبت ${count.toPersianDigits()} نفر", fontWeight = FontWeight.ExtraBold)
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
internal fun RandomStudentPickerDialog(
    classTitle: String,
    students: List<LocalStudent>,
    todayAttendance: Map<Long, String>,
    studentGroupMap: Map<Long, String>,
    onDismiss: () -> Unit,
    onAwardStar: (LocalStudent) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val hasTodayPresent = todayAttendance.values.any { it == "present" }
    var onlyPresentToday by remember(hasTodayPresent) { mutableStateOf(hasTodayPresent) }
    var pickedIds by remember { mutableStateOf(setOf<Long>()) }
    var currentStudent by remember { mutableStateOf<LocalStudent?>(null) }
    var starGivenForCurrent by remember { mutableStateOf(false) }

    val pool = remember(students, todayAttendance, onlyPresentToday) {
        if (onlyPresentToday && hasTodayPresent) {
            students.filter { todayAttendance[it.id] == "present" }
        } else {
            students
        }
    }
    val remaining = remember(pool, pickedIds) {
        pool.filter { it.id !in pickedIds }
    }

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
                    imageVector = Icons.Default.Casino,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text("قرعه‌کشی منصفانه کلاسی", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    Text("کلاس: $classTitle", color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasTodayPresent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PickerFilterChip(
                            label = "فقط حاضران امروز",
                            selected = onlyPresentToday,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onlyPresentToday = true
                                pickedIds = emptySet()
                                currentStudent = null
                            }
                        )
                        PickerFilterChip(
                            label = "کل کلاس",
                            selected = !onlyPresentToday,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onlyPresentToday = false
                                pickedIds = emptySet()
                                currentStudent = null
                            }
                        )
                    }
                }

                val activePick = currentStudent
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MoalemYarColors.Forest)
                        .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.8f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (pool.isEmpty()) {
                        Text(
                            text = "دانش‌آموزی برای انتخاب در این فهرست وجود ندارد.",
                            color = MoalemYarColors.Ivory,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    } else if (activePick == null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "آماده قرعه‌کشی",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${pool.size.toPersianDigits()} دانش‌آموز در قرعه هستند",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                fontSize = 11.5.sp
                            )
                        }
                    } else {
                        val groupName = studentGroupMap[activePick.id]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MoalemYarGradients.iconSurface)
                                    .border(1.4.dp, MoalemYarColors.Gold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activePick.firstName.trim().firstOrNull()?.toString() ?: "د",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "${activePick.firstName} ${activePick.lastName}",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            if (!groupName.isNullOrBlank()) {
                                Text(
                                    text = groupName,
                                    color = MoalemYarColors.Ivory,
                                    fontSize = 11.sp
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (starGivenForCurrent) MoalemYarColors.Emerald else MoalemYarColors.Gold)
                                    .clickable(enabled = !starGivenForCurrent) {
                                        onAwardStar(activePick)
                                        starGivenForCurrent = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("random_picker_award_star_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (starGivenForCurrent) Icons.Default.Check else Icons.Default.Star,
                                    contentDescription = "ستاره تشویقی",
                                    tint = if (starGivenForCurrent) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (starGivenForCurrent) "ستاره ثبت شد" else "+۱ ستاره تشویقی",
                                    color = if (starGivenForCurrent) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "باقی‌مانده این دور: ${remaining.size.toPersianDigits()} از ${pool.size.toPersianDigits()}",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                    if (pickedIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    pickedIds = emptySet()
                                    currentStudent = null
                                    starGivenForCurrent = false
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "شروع مجدد",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "دور جدید",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val activePool = remaining.ifEmpty {
                        pickedIds = emptySet()
                        pool
                    }
                    if (activePool.isNotEmpty()) {
                        val chosen = activePool.random()
                        currentStudent = chosen
                        pickedIds = pickedIds + chosen.id
                        starGivenForCurrent = false
                    }
                },
                enabled = pool.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.testTag("draw_random_student_button")
            ) {
                Text(
                    text = if (remaining.isEmpty() && pickedIds.isNotEmpty()) "شروع دور جدید و انتخاب" else "انتخاب تصادفی",
                    fontWeight = FontWeight.ExtraBold
                )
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
private fun PickerFilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest)
            .border(
                0.8.dp,
                if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
internal fun AwardStarDialog(
    student: LocalStudent,
    currentStars: Int,
    onDismiss: () -> Unit,
    onSave: (category: String, note: String) -> Unit
) {
    val categories = listOf(
        "مشارکت کلاسی",
        "نظم و انضباط",
        "همکاری گروهی",
        "تکلیف برتر",
        "پیشرفت درسی"
    )
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var note by remember { mutableStateOf("") }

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
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text("${student.firstName} ${student.lastName}", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    Text(
                        text = "امتیاز فعلی: ${currentStars.toPersianDigits()} ستاره",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("علت تشویق:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(
                                    0.8.dp,
                                    if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat,
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("توضیح کوتاه (اختیاری)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("star_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCategory, note.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.testTag("confirm_award_star_button")
            ) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("ثبت ستاره تشویقی", fontWeight = FontWeight.ExtraBold)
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
internal fun AttendanceShareDialog(
    classTitle: String,
    formattedDate: String,
    students: List<LocalStudent>,
    recordsMap: Map<Long, DailyAttendanceRecord>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    val presentCount = recordsMap.values.count { it.status == "present" }
    val absentStudents = students.filter { recordsMap[it.id]?.status == "absent" }
    val lateStudents = students.filter { recordsMap[it.id]?.status == "late" }
    val excusedStudents = students.filter { recordsMap[it.id]?.status == "excused" }

    val officeReport = remember(classTitle, formattedDate, students, recordsMap) {
        buildString {
            appendLine("گزارش حضور و غیاب کلاس «$classTitle»")
            appendLine("تاریخ: $formattedDate")
            appendLine("تعداد کل: ${students.size.toPersianDigits()} | حاضر: ${presentCount.toPersianDigits()} | غایب: ${absentStudents.size.toPersianDigits()} | تأخیر: ${lateStudents.size.toPersianDigits()}")
            if (absentStudents.isNotEmpty()) {
                appendLine()
                appendLine("غایبین:")
                absentStudents.forEachIndexed { idx, s ->
                    val note = recordsMap[s.id]?.note.orEmpty()
                    val suffix = if (note.isNotBlank()) " ($note)" else ""
                    appendLine("${(idx + 1).toPersianDigits()}. ${s.firstName} ${s.lastName}$suffix")
                }
            }
            if (lateStudents.isNotEmpty()) {
                appendLine()
                appendLine("دارای تأخیر:")
                lateStudents.forEachIndexed { idx, s ->
                    val note = recordsMap[s.id]?.note.orEmpty()
                    val suffix = if (note.isNotBlank()) " ($note)" else ""
                    appendLine("${(idx + 1).toPersianDigits()}. ${s.firstName} ${s.lastName}$suffix")
                }
            }
            if (excusedStudents.isNotEmpty()) {
                appendLine()
                appendLine("غیبت موجه:")
                excusedStudents.forEachIndexed { idx, s ->
                    appendLine("${(idx + 1).toPersianDigits()}. ${s.firstName} ${s.lastName}")
                }
            }
            if (absentStudents.isEmpty() && lateStudents.isEmpty() && excusedStudents.isEmpty()) {
                appendLine("همه دانش‌آموزان کلاس امروز حاضر هستند.")
            }
        }.trim()
    }

    val shareText: (String, String) -> Unit = { title, body ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, title)) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text("گزارش آماده حضور و غیاب", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "متن گزارش برای دفتر مدرسه / معاون:",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Forest)
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = officeReport,
                        color = MoalemYarColors.IvoryLight,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(officeReport))
                            copiedNotice = "گزارش کلاس در حافظه کپی شد."
                        },
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier.weight(1f).testTag("copy_office_report_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("کپی متن", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                    }
                    Button(
                        onClick = { shareText("گزارش حضور و غیاب $classTitle", officeReport) },
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Emerald,
                            contentColor = MoalemYarColors.GoldLight
                        ),
                        modifier = Modifier.weight(1f).testTag("share_office_report_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("اشتراک‌گذاری", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val notifyList = absentStudents + lateStudents
                if (notifyList.isNotEmpty()) {
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    Text(
                        text = "پیام آماده برای اولیای غایبین و تأخیری‌ها:",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    notifyList.forEach { st ->
                        val statusLabel = persianAttendanceStatusLabel(recordsMap[st.id]?.status.orEmpty())
                        val guardianGreeting = st.parentName.takeIf { it.isNotBlank() }?.let { "جناب/سرکار $it، ولی محترم" } ?: "ولی محترم"
                        val parentMessage = "$guardianGreeting دانش‌آموز ${st.firstName} ${st.lastName}؛ سلام و احترام. به اطلاع می‌رساند امروز ($formattedDate) وضعیت «$statusLabel» برای ایشان در کلاس $classTitle ثبت شده است. لطفاً در صورت نیاز با مدرسه یا معلم هماهنگ فرمایید."

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest.copy(alpha = 0.85f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${st.firstName} ${st.lastName} ($statusLabel)",
                                    color = MoalemYarColors.IvoryLight,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = st.parentName.ifBlank { "پیام محترمانه به ولی" },
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                                    fontSize = 10.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(parentMessage))
                                    copiedNotice = "پیام اولیای ${st.firstName} ${st.lastName} کپی شد."
                                }) {
                                    Text("کپی", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                                }
                                TextButton(onClick = {
                                    shareText("اطلاع‌رسانی به ولی ${st.firstName} ${st.lastName}", parentMessage)
                                }) {
                                    Text("ارسال", color = MoalemYarColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (!copiedNotice.isNullOrBlank()) {
                    Text(
                        text = copiedNotice.orEmpty(),
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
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
