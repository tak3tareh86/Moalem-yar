package com.moalemyar.app

import com.moalemyar.TeacherIcon
import android.Manifest
import android.app.DatePickerDialog
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

private val reminderCategories = listOf("تکالیف و ارزشیابی", "برنامه و جلسات", "پیگیری دانش‌آموز", "کارهای کلاس", "مناسبت‌ها", "شخصی")

@Composable
fun RemindersScreen() {
    val context = LocalContext.current
    val dao = remember { TeacherLocalDatabase.get(context).teacherDao() }
    val scope = rememberCoroutineScope()
    var reminders by remember { mutableStateOf<List<ReminderRecord>>(emptyList()) }
    var editorOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReminderRecord?>(null) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(reminderCategories.first()) }
    var notes by remember { mutableStateOf("") }
    var dueAt by remember { mutableLongStateOf(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1)) }
    var status by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }

    fun refresh() { scope.launch { reminders = withContext(Dispatchers.IO) { dao.allReminders() } } }
    fun openEditor(record: ReminderRecord? = null) {
        editing = record
        title = record?.title.orEmpty()
        category = record?.category ?: reminderCategories.first()
        notes = record?.notes.orEmpty()
        dueAt = record?.dueAt ?: (System.currentTimeMillis() + TimeUnit.HOURS.toMillis(1))
        editorOpen = true
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted) "مجوز اعلان فعال شد." else "یادآور ذخیره می‌شود؛ برای اعلان، مجوز اعلان را فعال کن."
    }

    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("یادآورهای من", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("ثبت کارها و دریافت اعلان در زمان مقرر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            FilledTonalButton(onClick = { openEditor() }) {
                TeacherIcon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("یادآور جدید")
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeacherIcon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary)
            Text("یادآورها روی دستگاه ذخیره می‌شوند؛ زمان اعلان ممکن است با محدودیت‌های باتری اندکی جابه‌جا شود.", color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp)
        }
        if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        if (reminders.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                TeacherIcon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(8.dp))
                Text("هنوز یادآوری ثبت نکرده‌ای", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                Text("برای تکالیف، جلسه‌ها و کارهای کلاس یک یادآور بساز.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
                items(reminders, key = { it.id }) { item ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if (item.completed) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface).padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Checkbox(checked = item.completed, onCheckedChange = { checked ->
                            scope.launch {
                                withContext(Dispatchers.IO) { dao.setReminderCompleted(item.id, checked) }
                                if (checked) WorkManager.getInstance(context).cancelUniqueWork("teacher_reminder_${item.id}")
                                else scheduleReminder(context, item.copy(completed = false))
                                refresh()
                            }
                        })
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                            Text("${item.category} • ${formatReminderDate(item.dueAt)}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            if (item.notes.isNotBlank()) Text(item.notes, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 2)
                        }
                        IconButton(onClick = { openEditor(item) }) { TeacherIcon(Icons.Rounded.Edit, "ویرایش", tint = MaterialTheme.colorScheme.primary) }
                        IconButton(onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) { dao.deleteReminder(item.id) }
                                WorkManager.getInstance(context).cancelUniqueWork("teacher_reminder_${item.id}")
                                refresh()
                            }
                        }) { TeacherIcon(Icons.Rounded.DeleteOutline, "حذف", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }

    if (editorOpen) {
        AlertDialog(
            onDismissRequest = { editorOpen = false },
            title = { Text(if (editing == null) "یادآور جدید" else "ویرایش یادآور", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان") }, singleLine = true)
                    Box {
                        OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) { Text(category, modifier = Modifier.weight(1f)); Text("⌄") }
                        DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                            reminderCategories.forEach { value -> DropdownMenuItem(text = { Text(value) }, onClick = { category = value; categoryExpanded = false }) }
                        }
                    }
                    val calendar = Calendar.getInstance().apply { timeInMillis = dueAt }
                    OutlinedButton(onClick = {
                        DatePickerDialog(context, { _, year, month, day ->
                            val updated = Calendar.getInstance().apply { timeInMillis = dueAt; set(Calendar.DAY_OF_MONTH, 1); set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, day) }
                            dueAt = updated.timeInMillis
                        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        TeacherIcon(Icons.Rounded.CalendarMonth, null); Spacer(Modifier.width(7.dp)); Text(SimpleDateFormat("yyyy/MM/dd", Locale("fa", "IR")).format(Date(dueAt)))
                    }
                    OutlinedButton(onClick = {
                        val current = Calendar.getInstance().apply { timeInMillis = dueAt }
                        TimePickerDialog(context, { _, hour, minute ->
                            val updated = Calendar.getInstance().apply { timeInMillis = dueAt; set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0) }
                            dueAt = updated.timeInMillis
                        }, current.get(Calendar.HOUR_OF_DAY), current.get(Calendar.MINUTE), true).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        TeacherIcon(Icons.Rounded.Schedule, null); Spacer(Modifier.width(7.dp)); Text(SimpleDateFormat("HH:mm", Locale("fa", "IR")).format(Date(dueAt)))
                    }
                    OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("توضیحات (اختیاری)") }, minLines = 2, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = title.trim()
                    if (clean.isBlank()) status = "عنوان یادآور را وارد کن."
                    else if (dueAt <= System.currentTimeMillis()) status = "زمان یادآور باید در آینده باشد."
                    else {
                        val record = ReminderRecord(id = editing?.id ?: UUID.randomUUID().toString(), title = clean, category = category, notes = notes.trim(), dueAt = dueAt, completed = false, createdAt = editing?.createdAt ?: System.currentTimeMillis())
                        scope.launch {
                            withContext(Dispatchers.IO) { dao.putReminder(record) }
                            scheduleReminder(context, record)
                            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            status = "یادآور ذخیره و زمان‌بندی شد."
                            editorOpen = false
                            refresh()
                        }
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { editorOpen = false }) { Text("انصراف") } }
        )
    }
}

private fun formatReminderDate(time: Long): String =
    SimpleDateFormat("yyyy/MM/dd • HH:mm", Locale("fa", "IR")).format(Date(time))

private fun scheduleReminder(context: Context, reminder: ReminderRecord) {
    if (reminder.completed) return
    val delay = (reminder.dueAt - System.currentTimeMillis()).coerceAtLeast(0L)
    val request = OneTimeWorkRequestBuilder<TeacherReminderWorker>()
        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
        .setInputData(androidx.work.workDataOf("title" to reminder.title, "notes" to reminder.notes, "id" to reminder.id))
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("teacher_reminder_${reminder.id}", ExistingWorkPolicy.REPLACE, request)
}

class TeacherReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("teacher_reminders", "یادآورهای معلم‌یار", NotificationManager.IMPORTANCE_DEFAULT))
        }
        if (Build.VERSION.SDK_INT >= 33 && applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return@withContext Result.success()
        val title = inputData.getString("title") ?: "یادآور معلم‌یار"
        val notes = inputData.getString("notes").orEmpty()
        val notification = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(applicationContext, "teacher_reminders") else Notification.Builder(applicationContext)
        notification.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(notes.ifBlank { "زمان انجام این کار رسیده است." })
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
        manager.notify(inputData.getString("id")?.hashCode() ?: System.currentTimeMillis().toInt(), notification.build())
        Result.success()
    }
}
