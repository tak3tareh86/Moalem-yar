package com.moalemyar.app

import com.moalemyar.TeacherIcon
import com.moalemyar.app.ui.theme.subtleNeonCardBorder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val TeachingStages = listOf("آماده‌سازی و ایجاد انگیزه", "ارائه و آموزش مفهوم", "تمرین و فعالیت یادگیری", "ارزشیابی پایانی و جمع‌بندی")
private val TeachingStageIcons = listOf(Icons.Rounded.WbSunny, Icons.Rounded.AutoStories, Icons.Rounded.Groups, Icons.Rounded.EmojiEvents)

@Composable
fun TeachingStudioScreen(schoolYear: String, grade: Int, classCode: String) {
    val context = LocalContext.current
    val dao = remember { TeacherLocalDatabase.get(context).teacherDao() }
    val scope = rememberCoroutineScope()
    var subject by remember { mutableStateOf("ریاضی") }
    var topic by remember { mutableStateOf("") }
    var objectives by remember { mutableStateOf("") }
    var lessonPlan by remember { mutableStateOf("") }
    var activityNotes by remember { mutableStateOf("") }
    var teacherNotes by remember { mutableStateOf("") }
    var groupPath by remember { mutableStateOf("") }
    var stage by remember { mutableIntStateOf(0) }
    var sessionId by remember { mutableStateOf<String?>(null) }
    var startedAt by remember { mutableStateOf<Long?>(null) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var stageStartedAt by remember { mutableStateOf<Long?>(null) }
    var stageElapsedSeconds by remember { mutableLongStateOf(0L) }
    var stageDurations by remember { mutableStateOf<Map<Int, Long>>(emptyMap()) }
    var history by remember { mutableStateOf<List<TeachingSessionRecord>>(emptyList()) }
    var showFinish by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf("اهداف جلسه تا حد زیادی محقق شد") }
    var expandedSubject by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }
    LaunchedEffect(schoolYear, grade, classCode) {
        isLoading = true
        sessionId = null
        startedAt = null
        elapsedSeconds = 0L
        stageStartedAt = null
        stageElapsedSeconds = 0L
        stageDurations = emptyMap()
        subject = "ریاضی"
        topic = ""
        objectives = ""
        lessonPlan = ""
        activityNotes = ""
        groupPath = ""
        teacherNotes = ""
        stage = 0
        history = dao.teachingSessions(schoolYear, grade, classCode)
        val active = history.firstOrNull { it.endedAt == null }
        if (active != null) {
            sessionId = active.id
            startedAt = active.startedAt
            stageStartedAt = active.stageStartedAt.takeIf { it > 0L } ?: active.startedAt
            stageDurations = runCatching {
                val json = JSONObject(active.stageDurations)
                (0..3).mapNotNull { index -> if (json.has(index.toString())) index to json.optLong(index.toString()) else null }.toMap()
            }.getOrDefault(emptyMap())
            subject = active.subject
            topic = active.topic
            objectives = active.objectives
            lessonPlan = active.lessonPlan
            stage = TeachingStages.indexOf(active.stage).coerceAtLeast(0)
            teacherNotes = active.teacherNotes
            activityNotes = active.activityNotes
            groupPath = active.groupPath
        }
        isLoading = false
    }
    LaunchedEffect(startedAt) {
        while (startedAt != null) {
            elapsedSeconds = ((System.currentTimeMillis() - (startedAt ?: System.currentTimeMillis())) / 1000L).coerceAtLeast(0)
            delay(1000)
        }
    }
    LaunchedEffect(stageStartedAt, stage) {
        while (stageStartedAt != null) {
            stageElapsedSeconds = ((System.currentTimeMillis() - (stageStartedAt ?: System.currentTimeMillis())) / 1000L).coerceAtLeast(0)
            delay(1000)
        }
    }
    fun changeTeachingStage(next: Int) {
        val now = System.currentTimeMillis()
        val previousStart = stageStartedAt
        if (startedAt != null && previousStart != null) {
            stageDurations = stageDurations + (stage to ((stageDurations[stage] ?: 0L) + (now - previousStart)))
        }
        stage = next.coerceIn(0, 3)
        stageElapsedSeconds = 0L
        stageStartedAt = if (startedAt != null) now else null
    }

    LaunchedEffect(sessionId, subject, topic, objectives, lessonPlan, activityNotes, teacherNotes, groupPath, stage, startedAt, stageStartedAt, stageDurations) {
        val id = sessionId ?: return@LaunchedEffect
        val start = startedAt ?: return@LaunchedEffect
        val durationJson = JSONObject().apply { stageDurations.forEach { (index, millis) -> put(index.toString(), millis) } }
        dao.updateTeachingSessionDraft(id, subject, topic, objectives, lessonPlan, TeachingStages[stage], activityNotes, groupPath, teacherNotes, stageStartedAt ?: start, durationJson.toString())
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(horizontal = 13.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))).padding(17.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("استودیوی تدریس", color = MaterialTheme.colorScheme.primaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("کلاس $classCode · پایه $grade", color = MaterialTheme.colorScheme.onPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text("سال تحصیلی $schoolYear", color = MaterialTheme.colorScheme.primaryContainer, fontSize = 10.sp)
                    }
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                        TeacherIcon(Icons.Rounded.CastForEducation, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(27.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (startedAt == null) "آماده شروع یک تجربه یادگیری" else "جلسه در حال برگزاری", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(if (startedAt == null) "هدف، مسیر و فعالیت‌ها را ثبت کن." else "زمان سپری‌شده جلسه", color = MaterialTheme.colorScheme.primaryContainer, fontSize = 10.sp)
                    }
                    Text(formatTeachingTime(elapsedSeconds), color = MaterialTheme.colorScheme.onPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (startedAt == null) {
                    Button(onClick = {
                        val now = System.currentTimeMillis()
                        val id = UUID.randomUUID().toString()
                        startedAt = now
                        stageStartedAt = now
                        stageDurations = emptyMap()
                        sessionId = id
                        scope.launch {
                            dao.putTeachingSession(TeachingSessionRecord(id = id, schoolYear = schoolYear, grade = grade, classCode = classCode, subject = subject, topic = topic, objectives = objectives, lessonPlan = lessonPlan, stage = TeachingStages[stage], activityNotes = activityNotes, groupPath = groupPath, teacherNotes = teacherNotes, startedAt = now, stageStartedAt = now))
                            history = dao.teachingSessions(schoolYear, grade, classCode)
                        }
                    }, enabled = !isLoading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface), shape = RoundedCornerShape(14.dp)) {
                        TeacherIcon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("شروع جلسه تدریس", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(onClick = { showFinish = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer), shape = RoundedCornerShape(14.dp)) {
                        TeacherIcon(Icons.Rounded.StopCircle, null); Spacer(Modifier.width(6.dp)); Text("پایان جلسه و ثبت گزارش", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        TeachingSectionTitle("طراحی چارچوب جلسه", "پیش از شروع یا حین تدریس قابل ویرایش است", Icons.Rounded.Tune)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(20.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                OutlinedButton(onClick = { expandedSubject = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
                    TeacherIcon(Icons.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp)); Text("درس: $subject", color = MaterialTheme.colorScheme.onSurface); Spacer(Modifier.weight(1f)); TeacherIcon(Icons.Rounded.ExpandMore, null)
                }
                DropdownMenu(expanded = expandedSubject, onDismissRequest = { expandedSubject = false }) {
                    listOf("فارسی", "ریاضی", "علوم", "مطالعات اجتماعی", "قرآن", "هدیه‌های آسمان", "هنر", "تربیت بدنی").forEach { item ->
                        DropdownMenuItem(text = { Text(item) }, onClick = { subject = item; expandedSubject = false })
                    }
                }
            }
            OutlinedTextField(value = topic, onValueChange = { topic = it }, modifier = Modifier.fillMaxWidth(), label = { Text("موضوع یا عنوان درس") }, placeholder = { Text("مثلاً تقسیم عددهای دو رقمی") }, singleLine = true, shape = RoundedCornerShape(13.dp))
            OutlinedTextField(value = objectives, onValueChange = { objectives = it }, modifier = Modifier.fillMaxWidth(), label = { Text("اهداف قابل مشاهده یادگیری") }, placeholder = { Text("در پایان درس دانش‌آموز بتواند…") }, minLines = 2, shape = RoundedCornerShape(13.dp))
            OutlinedTextField(value = lessonPlan, onValueChange = { lessonPlan = it }, modifier = Modifier.fillMaxWidth(), label = { Text("وسایل و طرح اجرای درس") }, placeholder = { Text("وسایل موردنیاز، مثال‌ها و روش تدریس…") }, minLines = 2, shape = RoundedCornerShape(13.dp))
        }

        TeachingSectionTitle("چهار گام جریان تدریس", "با پیشرفت کلاس، مرحله جاری را تغییر بده", Icons.Rounded.Route)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(20.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TeachingStages.forEachIndexed { index, title ->
                val selected = stage == index
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface).border(1.dp, if (selected) Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)) else subtleNeonCardBorder(), RoundedCornerShape(15.dp)).clickable { changeTeachingStage(index) }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                        TeacherIcon(TeachingStageIcons[index], null, tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
                    if (selected) TeacherIcon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("زمان این مرحله", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text(formatTeachingTime(stageElapsedSeconds + ((stageDurations[stage] ?: 0L) / 1000L)), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { changeTeachingStage(stage - 1) }, enabled = stage > 0, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("مرحله قبل") }
                Button(onClick = { changeTeachingStage(stage + 1) }, enabled = stage < 3, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(12.dp)) { Text("مرحله بعد") }
            }
        }

        TeachingSectionTitle("فعالیت و مشاهده‌های معلم", "یادداشت‌ها در همین دستگاه ذخیره می‌شوند", Icons.Rounded.EditNote)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(20.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = activityNotes, onValueChange = { activityNotes = it }, modifier = Modifier.fillMaxWidth(), label = { Text("فعالیت‌ها و مشارکت دانش‌آموزان") }, placeholder = { Text("چه فعالیتی انجام شد؟ چه کسی مشارکت داشت؟") }, minLines = 3, shape = RoundedCornerShape(13.dp))
            OutlinedTextField(value = teacherNotes, onValueChange = { teacherNotes = it }, modifier = Modifier.fillMaxWidth(), label = { Text("یادداشت محرمانه معلم") }, placeholder = { Text("مشاهده‌ها، دشواری‌ها و نکات پیگیری…") }, minLines = 3, shape = RoundedCornerShape(13.dp))
        }

        TeachingSectionTitle("مسیرهای موازی کلاس چندپایه", "برای هر گروه پایه، تکلیف و مسیر مستقل تعریف کن", Icons.Rounded.AccountTree)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(20.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) { Text("نمونه: پایه دوم ریاضی هم‌زمان با پایه سوم علوم", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) }
            OutlinedTextField(value = groupPath, onValueChange = { groupPath = it }, modifier = Modifier.fillMaxWidth(), label = { Text("گروه‌ها و فعالیت مستقل هر پایه") }, placeholder = { Text("پایه دوم: تمرین جمع و تفریق\nپایه سوم: مشاهده و ثبت آزمایش…") }, minLines = 3, shape = RoundedCornerShape(13.dp))
        }

        TeachingSectionTitle("دفتر جلسات این کلاس", "سوابق جلسات پایان‌یافته و در حال اجرا", Icons.Rounded.History)
        if (history.isEmpty()) {
            Text("هنوز جلسه‌ای ثبت نشده است. با شروع اولین تدریس، دفتر جلسات اینجا شکل می‌گیرد.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        } else {
            history.take(8).forEach { item ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(15.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { TeacherIcon(Icons.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (item.topic.isBlank()) item.subject else item.topic, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(item.subject + " · " + SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale("fa", "IR")).format(Date(item.startedAt)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                        if (item.endedAt != null) Text(item.outcome, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 2)
                    }
                    Text(if (item.endedAt == null) "باز" else "پایان‌یافته", color = if (item.endedAt == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showFinish) {
        AlertDialog(
            onDismissRequest = { showFinish = false },
            title = { Text("گزارش پایان جلسه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("جلسه با زمان ${formatTeachingTime(elapsedSeconds)} به پایان می‌رسد.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    OutlinedTextField(value = outcome, onValueChange = { outcome = it }, label = { Text("میزان تحقق هدف") }, minLines = 2)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = sessionId
                    if (id != null) {
                        val now = System.currentTimeMillis()
                        val finalDurations = stageDurations.toMutableMap()
                        val activeStageStart = stageStartedAt
                        if (activeStageStart != null) finalDurations[stage] = (finalDurations[stage] ?: 0L) + (now - activeStageStart)
                        val durationJson = JSONObject().apply { finalDurations.forEach { (index, millis) -> put(index.toString(), millis) } }
                        scope.launch {
                            dao.finishTeachingSession(id, now, outcome, teacherNotes, now, durationJson.toString())
                            history = dao.teachingSessions(schoolYear, grade, classCode)
                            startedAt = null
                            stageStartedAt = null
                            sessionId = null
                        }
                    }
                    showFinish = false
                }) { Text("ثبت پایان جلسه") }
            },
            dismissButton = { TextButton(onClick = { showFinish = false }) { Text("ادامه تدریس") } }
        )
    }
}

@Composable
private fun TeachingSectionTitle(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(9.dp))
        Column {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
        }
    }
}

private fun formatTeachingTime(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, secs)
    else String.format(Locale.US, "%02d:%02d", minutes, secs)
}
