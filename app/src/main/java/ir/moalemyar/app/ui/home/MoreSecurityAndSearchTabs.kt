package ir.moalemyar.app.ui.home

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.CommunicationLogItem
import ir.moalemyar.app.data.local.LocalSearchResult
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar
import androidx.compose.material.icons.filled.AddAPhoto

internal fun LazyListScope.moreSearchTabItems(
    query: String,
    results: List<LocalSearchResult>,
    onQueryChange: (String) -> Unit
) {
    item {
        ModernSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "جستجو در دانش‌آموز، تکلیف، طرح درس، یادآور...",
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (query.trim().length < 2) {
        item { Text("حداقل ۲ حرف وارد کنید تا تمام داده‌های ذخیره‌شده روی دستگاه جستجو شوند.", color = MoalemYarColors.Ivory, fontSize = 12.sp) }
    } else if (results.isEmpty()) {
        item { Text("موردی با این عبارت پیدا نشد.", color = MoalemYarColors.Ivory, fontSize = 12.sp) }
    } else {
        items(results, key = { "${it.section}_${it.recordId}" }) { item ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MoalemYarColors.Emerald).padding(horizontal = 7.dp, vertical = 2.dp)) {
                            Text(item.section, color = MoalemYarColors.GoldLight, fontSize = 10.sp)
                        }
                    }
                    if (item.detail.isNotBlank()) Text(item.detail.toPersianDigits(), color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                }
            }
        }
    }
}

internal fun LazyListScope.moreSecurityAndBackupItems(
    teacherName: String,
    teacherSchool: String,
    teacherPhotoPath: String,
    onChangeTeacherPhoto: () -> Unit,
    onSaveTeacherInfo: (String, String) -> Unit,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onLoadDemoSample: () -> Unit,
    onScheduleWeeklyBackupReminder: () -> Unit,
    onOpenOnboardingGuide: () -> Unit,
    lockConfigured: Boolean,
    pin: String,
    pinConfirm: String,
    passphrase: String,
    onPinChange: (String) -> Unit,
    onPinConfirmChange: (String) -> Unit,
    onSavePin: () -> Unit,
    onRemovePin: () -> Unit,
    onPassphraseChange: (String) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit
) {
    item {
        var editName by remember(teacherName) { mutableStateOf(teacherName) }
        var editSchool by remember(teacherSchool) { mutableStateOf(teacherSchool) }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MoalemYarColors.Emerald,
            unfocusedBorderColor = MoalemYarColors.MutedInk.copy(alpha = 0.45f),
            focusedTextColor = MoalemYarColors.ForestDeep,
            unfocusedTextColor = MoalemYarColors.ForestDeep,
            focusedLabelColor = MoalemYarColors.Emerald,
            unfocusedLabelColor = MoalemYarColors.MutedInk
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clickable(onClick = onChangeTeacherPhoto)
                            .testTag("teacher_avatar_picker")
                    ) {
                        StudentAvatar(
                            photoPath = teacherPhotoPath,
                            firstName = editName.ifBlank { "م" },
                            size = 58.dp,
                            borderColor = MoalemYarColors.Emerald,
                            fontSizeSp = 18
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Gold)
                                .border(1.dp, MoalemYarColors.ForestDeep, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(11.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("پروفایل و عکس آموزگار", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text("نمایش در سربرگ کارنامه رسمی و اطلاعات من", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    }
                }
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("نام و نام خانوادگی آموزگار") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editSchool,
                    onValueChange = { editSchool = it },
                    label = { Text("نام آموزشگاه / مدرسه") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveTeacherInfo(editName.trim(), editSchool.trim()) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text("ذخیره مشخصات و عکس پروفایل", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تنظیمات ظاهری، راهنما و دمو", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("حالت شب (تیره)", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("کاهش خستگی چشم در محیط‌های کم‌نور", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("more_dark_theme_switch")
                    )
                }
                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onLoadDemoSample,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("more_load_demo_btn")
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("کلاس نمونه (دمو)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenOnboardingGuide,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.9f).heightIn(min = 44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("راهنمای شروع", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onScheduleWeeklyBackupReminder,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("تنظیم یادآور پشتیبان‌گیری هفتگی", color = MoalemYarColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    item {
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MoalemYarColors.Emerald,
            unfocusedBorderColor = MoalemYarColors.MutedInk.copy(alpha = 0.45f),
            focusedTextColor = MoalemYarColors.ForestDeep,
            unfocusedTextColor = MoalemYarColors.ForestDeep,
            focusedLabelColor = MoalemYarColors.Emerald,
            unfocusedLabelColor = MoalemYarColors.MutedInk
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(20.dp))
                        Text("قفل امنیتی برنامه", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(if (lockConfigured) MoalemYarColors.Emerald else MoalemYarColors.Cream).padding(horizontal = 9.dp, vertical = 4.dp)) {
                        Text(if (lockConfigured) "فعال" else "غیرفعال", color = if (lockConfigured) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(pin, onPinChange, label = { Text("رمز عددی (۴ تا ۱۲ رقم)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pinConfirm, onPinConfirmChange, label = { Text("تکرار رمز برای تنظیم") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSavePin,
                        enabled = pin.length in 4..12 && pinConfirm.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) { Text(if (lockConfigured) "تغییر رمز" else "فعال‌سازی قفل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                    if (lockConfigured) {
                        OutlinedButton(onClick = onRemovePin, enabled = pin.length in 4..12, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 44.dp)) {
                            Text("حذف قفل با رمز فعلی", color = Color(0xFF9E2A2B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    item {
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MoalemYarColors.Emerald,
            unfocusedBorderColor = MoalemYarColors.MutedInk.copy(alpha = 0.45f),
            focusedTextColor = MoalemYarColors.ForestDeep,
            unfocusedTextColor = MoalemYarColors.ForestDeep,
            focusedLabelColor = MoalemYarColors.Emerald,
            unfocusedLabelColor = MoalemYarColors.MutedInk
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("پشتیبان‌گیری و بازیابی رمزگذاری‌شده (۱۰۰٪ آفلاین)", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                Text("ابتدا عبارت عبور (رمز پشتیبان) را وارد کنید، سپس با انتخاب پوشه یا محل دلخواه در دستگاه، فایل پشتیبان را ذخیره یا بازیابی کنید.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                OutlinedTextField(passphrase, onPassphraseChange, label = { Text("عبارت عبور پشتیبان (حداقل ۸ نویسه)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportBackup,
                        enabled = passphrase.length >= 8,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) { Text("انتخاب پوشه و پشتیبان‌گیری", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp) }
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        enabled = passphrase.length >= 8,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) { Text("انتخاب فایل و بازیابی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 11.5.sp) }
                }
            }
        }
    }

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Email, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(20.dp))
                    Text("ارتباط با پشتیبانی و راهنمایی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                }
                Text("برای پرسش، پیشنهاد یا دریافت راهنمایی در خصوص امکانات معلم‌یار، می‌توانید از راه‌های زیر با تیم پشتیبانی در ارتباط باشید:", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Cream)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("• ایمیل پشتیبانی: support@moalemyar.app", color = MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("• ساعات پاسخگویی: روزهای اداری ۸ صبح الی ۱۴", color = MoalemYarColors.Ink, fontSize = 11.sp)
                    Text("• وضعیت اتصال: کاملاً آفلاین (بدون نیاز به اینترنت)", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun CommunicationLogDialog(
    existing: CommunicationLogItem?,
    students: List<LocalStudent>,
    defaultDateShamsi: String,
    onDismiss: () -> Unit,
    onSave: (studentId: Long?, contactName: String, method: String, subject: String, details: String, followUp: String, status: String) -> Unit
) {
    var selectedStudentId by remember(existing) { mutableStateOf(existing?.studentId ?: students.firstOrNull()?.id) }
    var contactName by remember(existing) { mutableStateOf(existing?.contactName.orEmpty()) }
    var method by remember(existing) { mutableStateOf(existing?.method ?: "in_person") }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var details by remember(existing) { mutableStateOf(existing?.details.orEmpty()) }
    var followUp by remember(existing) { mutableStateOf(existing?.followUpDateShamsi.orEmpty().ifBlank { defaultDateShamsi }) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "logged") }

    AlertDialog(
        onDismissRequest = onDismiss, containerColor = MoalemYarColors.ForestDeep, titleContentColor = MoalemYarColors.GoldLight, textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت ارتباط با اولیا" else "ویرایش ارتباط", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (students.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        students.forEach { stu ->
                            val picked = selectedStudentId == stu.id
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                    .clickable { selectedStudentId = stu.id; if (contactName.isBlank()) contactName = stu.parentName }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) { Text("${stu.firstName} ${stu.lastName}", color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                        }
                    }
                }
                ModernSubSegmentedToggle(listOf("حضوری", "تلفنی", "پیام"), when (method) { "phone" -> 1; "message" -> 2; else -> 0 }) {
                    method = when (it) { 1 -> "phone"; 2 -> "message"; else -> "in_person" }
                }
                OutlinedTextField(subject, { subject = it }, label = { Text("موضوع گفتگو یا پیگیری") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(contactName, { contactName = it }, label = { Text("نام ولی / مخاطب") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(details, { details = it }, label = { Text("خلاصه گفتگو") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(followUp.toPersianDigits(), { followUp = it }, label = { Text("تاریخ پیگیری (شمسی)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                ModernSubSegmentedToggle(listOf("ثبت‌شده", "نیازمند پیگیری", "انجام‌شده"), when (status) { "follow_up" -> 1; "resolved" -> 2; else -> 0 }) {
                    status = when (it) { 1 -> "follow_up"; 2 -> "resolved"; else -> "logged" }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (subject.isNotBlank()) onSave(selectedStudentId, contactName, method, subject, details, followUp, status) }, colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}
