package com.moalemyar.app

import com.moalemyar.app.ui.theme.subtleNeonCardBorder
import android.os.Bundle
import android.content.Context
import android.net.Uri
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.moalemyar.app.ui.theme.MoalemYarTheme

class MainActivity : FragmentActivity() {
    private var appLockState: androidx.compose.runtime.MutableState<Boolean>? = null

    override fun onStop() {
        super.onStop()
        if (LocalAppSecurity.hasAnyCredential(this)) appLockState?.value = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (LocalAppSecurity.hasAnyCredential(this)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        setContent {
            val themePrefs = remember { getSharedPreferences("moalem_yar_preferences", Context.MODE_PRIVATE) }
            var themeMode by remember { mutableStateOf(themePrefs.getString("theme_mode", "system") ?: "system") }
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MoalemYarTheme(darkTheme = darkTheme) {
                    val appUnlocked = remember { mutableStateOf(!LocalAppSecurity.hasAnyCredential(this@MainActivity)) }
                    androidx.compose.runtime.SideEffect { appLockState = appUnlocked }
                    if (appUnlocked.value) {
                        MoalemYarApp(
                            themeMode = themeMode,
                            onThemeChange = { mode ->
                                themePrefs.edit().putString("theme_mode", mode).apply()
                                themeMode = mode
                            }
                        )
                    } else {
                        AppLockScreen(this@MainActivity) { appUnlocked.value = true }
                    }
                }
            }
        }
    }
}


private data class Feature(
    val title: String,
    val icon: ImageVector,
    val accentIcon: ImageVector,
    val iconTint: Color,
    val tileColor: Color,
    val glowColor: Color
)



private enum class MainDestination(val label: String, val icon: ImageVector) {
    HOME("خانه", Icons.Rounded.Home),
    CLASS("کلاس", Icons.Rounded.Groups),
    EDUCATION("آموزش", Icons.Rounded.MenuBook),
    PLANNER("برنامه", Icons.Rounded.CalendarMonth),
    TOOLS("ابزار", Icons.Rounded.GridView),
    ASSISTANT("هوشمند", Icons.Rounded.AutoAwesome),
    REMINDERS("یادآور", Icons.Rounded.NotificationsActive),
    SETTINGS("تنظیمات", Icons.Rounded.Settings)
}

@Composable
fun MoalemYarApp(themeMode: String, onThemeChange: (String) -> Unit) {
    var selectedDestination by remember { mutableStateOf(MainDestination.HOME) }
    var selectedTool by remember { mutableStateOf<String?>(null) }
    var requestedClassSection by remember { mutableIntStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences("moalem_yar_preferences", Context.MODE_PRIVATE) }
    var profileImageUri by remember { mutableStateOf(preferences.getString("profile_image_uri", null)) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val storedUri = runCatching {
                val profileDir = java.io.File(context.filesDir, "profile").apply { mkdirs() }
                val imageFile = java.io.File(profileDir, "teacher_profile_image")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    imageFile.outputStream().use { output -> input.copyTo(output) }
                } ?: error("خواندن تصویر انتخاب‌شده ممکن نشد")
                Uri.fromFile(imageFile).toString()
            }.getOrElse {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                uri.toString()
            }
            profileImageUri = storedUri
            preferences.edit().putString("profile_image_uri", storedUri).apply()
        }
    }
    val chooseProfilePhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 7.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(32.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedDestination) {
                    MainDestination.HOME -> HomeLandingScreen(
                        profileImageUri = profileImageUri,
                        teacherName = preferences.getString("teacher_name", "") ?: "",
                        onChooseProfilePhoto = chooseProfilePhoto,
                        onOpenClass = { requestedClassSection = 0; selectedDestination = MainDestination.CLASS },
                        onOpenAttendance = { requestedClassSection = 2; selectedDestination = MainDestination.CLASS },
                        onOpenReminders = { selectedDestination = MainDestination.REMINDERS },
                        onOpenAssessment = { requestedClassSection = 4; selectedDestination = MainDestination.CLASS }
                    )
                    MainDestination.CLASS -> ClassWorkspaceScreen(initialSection = requestedClassSection)
                    MainDestination.EDUCATION -> PlaceholderScreen(
                        "آموزش", Icons.Rounded.MenuBook,
                        "کتابخانه آموزشی پایه‌های اول تا ششم، درس‌نامه‌ها و محتوای کمک‌آموزشی."
                    )
                    MainDestination.PLANNER -> PlaceholderScreen(
                        "برنامه", Icons.Rounded.CalendarMonth,
                        "تقویم شمسی، برنامه هفتگی و روزانه، رویدادها و یادآورها."
                    )
                    MainDestination.TOOLS -> when (selectedTool) {
                        "reminders" -> ToolDetailScreen("تکالیف و یادآورها", Icons.Rounded.NotificationsActive, { selectedTool = null }) { RemindersScreen() }
                        "students" -> ToolDetailScreen("مدیریت دانش‌آموزان", Icons.Rounded.Groups, { selectedTool = null }) { StudentManagementScreen() }
                        "teaching" -> ToolDetailScreen("فضای تدریس کلاس", Icons.Rounded.CastForEducation, { selectedTool = null }) { ClassWorkspaceScreen(initialSection = 3) }
                        "reports" -> ToolDetailScreen("گروه‌بندی و ارزشیابی", Icons.Rounded.Assessment, { selectedTool = null }) { ClassWorkspaceScreen(initialSection = 4) }
                        else -> ToolsScreen(
                            onOpenReminders = { selectedTool = "reminders" },
                            onOpenStudents = { selectedTool = "students" },
                            onOpenTeaching = { selectedTool = "teaching" },
                            onOpenReports = { selectedTool = "reports" },
                            onOpenSettings = { selectedDestination = MainDestination.SETTINGS }
                        )
                    }
                    MainDestination.SETTINGS -> SettingsScreen(
                        onBack = { selectedDestination = MainDestination.TOOLS },
                        onSecurityChanged = { (context as? FragmentActivity)?.recreate() },
                        themeMode = themeMode,
                        onThemeChange = onThemeChange
                    )
                    MainDestination.ASSISTANT -> AssistantScreen()
                    MainDestination.REMINDERS -> RemindersScreen()
                }
            }
            FloatingBottomNavigation(
                selected = if (selectedDestination == MainDestination.SETTINGS) MainDestination.TOOLS else selectedDestination,
                onSelect = { selectedTool = null; selectedDestination = it }
            )
        }
    }
}

@Composable
private fun HomeLandingScreen(
    profileImageUri: String?,
    teacherName: String,
    onChooseProfilePhoto: () -> Unit,
    onOpenClass: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenAssessment: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val dao = remember { TeacherLocalDatabase.get(context).teacherDao() }
    var studentCount by remember { mutableIntStateOf(0) }
    var activeClassCount by remember { mutableIntStateOf(0) }
    var pendingTaskCount by remember { mutableIntStateOf(0) }
    var todayReminders by remember { mutableStateOf<List<ReminderRecord>>(emptyList()) }
    var dashboardLoaded by remember { mutableStateOf(false) }
    var dashboardError by remember { mutableStateOf(false) }
    val today = remember {
        val calendar = Calendar.getInstance()
        val startOfDay = calendar.apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val endOfDay = calendar.apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }.timeInMillis
        Triple(startOfDay, endOfDay, SimpleDateFormat("EEEE، d MMMM", Locale("fa", "IR")).format(Date()))
    }
    LaunchedEffect(Unit) {
        val result = runCatching {
            importLegacyTeacherData(context, TeacherLocalDatabase.get(context))
            studentCount = withContext(Dispatchers.IO) { dao.activeStudents().size }
            activeClassCount = withContext(Dispatchers.IO) { dao.activeClassCount() }
            val reminders = withContext(Dispatchers.IO) { dao.allReminders() }
            pendingTaskCount = reminders.count { !it.completed }
            todayReminders = reminders.filter { !it.completed && it.dueAt <= today.second }.sortedBy { it.dueAt }
        }
        dashboardError = result.isFailure
        dashboardLoaded = true
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 13.dp, vertical = 5.dp), horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 42.dp, max = 52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer))).border(2.dp, MaterialTheme.colorScheme.outline, CircleShape).clickable(onClick = onChooseProfilePhoto), contentAlignment = Alignment.Center) {
                if (profileImageUri != null) AsyncImage(model = Uri.parse(profileImageUri), contentDescription = "تغییر تصویر پروفایل معلم", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop) else BrandLogoMark()
            }
            Column(Modifier.weight(1f)) {
                Text("معلم‌یار", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("همراه هوشمند معلمان", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Text(today.third, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .shadow(8.dp, RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF142B46), Color(0xFF203F60), Color(0xFF172F4B))
                    )
                )
                .border(1.dp, Color(0xFFB99A5B).copy(alpha = 0.72f), RoundedCornerShape(26.dp))
                .padding(horizontal = 15.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "معلم‌یار  ✦  همراه روزهای آموزشی",
                    color = Color(0xFFE6D4A8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Box(
                    Modifier.size(76.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(Color(0xFF294766))
                        .border(2.dp, Color(0xFFD8B96F), RoundedCornerShape(23.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!profileImageUri.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(profileImageUri),
                            contentDescription = "تصویر پروفایل معلم",
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(21.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        TeacherIcon(Icons.Rounded.AccountCircle, null, tint = Color(0xFFE6D4A8), modifier = Modifier.size(48.dp))
                    }
                }
                Text(
                    if (teacherName.isBlank()) "خوش آمدی، معلم عزیز" else "خوش آمدی، ${teacherName.trim()}",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    "امروز هم فرصتی تازه برای ساختن یک روز درخشان است.",
                    color = Color(0xFFD6E2EF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.width(34.dp).height(1.dp).background(Color(0xFFB99A5B).copy(alpha = 0.8f)))
                    TeacherIcon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFE6D4A8), modifier = Modifier.padding(horizontal = 9.dp).size(15.dp))
                    Box(Modifier.width(34.dp).height(1.dp).background(Color(0xFFB99A5B).copy(alpha = 0.8f)))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeStatCard("دانش‌آموزان فعال", if (dashboardError) "—" else if (dashboardLoaded) studentCount.toString() else "…", Icons.Rounded.Groups, Modifier.weight(1f))
            HomeStatCard("کلاس‌های فعال", if (dashboardError) "—" else if (dashboardLoaded) activeClassCount.toString() else "…", Icons.Rounded.CalendarMonth, Modifier.weight(1f))
            HomeStatCard("یادآورهای باز", if (dashboardError) "—" else if (dashboardLoaded) pendingTaskCount.toString() else "…", Icons.Rounded.TaskAlt, Modifier.weight(1f))
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).shadow(3.dp, RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(19.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("کارهای سررسیدشده امروز و عقب‌افتاده", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenReminders, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text("همه یادآورها", fontSize = 10.sp) }
            }
            if (!dashboardLoaded) Text("در حال دریافت اطلاعات…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            else if (dashboardError) Text("دریافت اطلاعات از پایگاه داده دستگاه ناموفق بود؛ آمار نمایش داده نمی‌شود.", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
            else if (todayReminders.isEmpty()) Text("برای امروز یا روزهای گذشته کارِ باز و سررسیدشده‌ای ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            else {
                todayReminders.take(3).forEach { reminder ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onOpenReminders).padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeacherIcon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(reminder.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(reminder.category, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, maxLines = 1)
                        }
                        Text(if (reminder.dueAt < today.first) "عقب‌افتاده" else SimpleDateFormat("HH:mm", Locale("fa", "IR")).format(Date(reminder.dueAt)), color = if (reminder.dueAt < today.first) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (todayReminders.size > 3) TextButton(onClick = onOpenReminders, modifier = Modifier.align(Alignment.End)) { Text("${todayReminders.size - 3} مورد دیگر", fontSize = 10.sp) }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("دسترسی سریع", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                QuickAccessTile("کلاس من", Icons.Rounded.Groups, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenClass)
                QuickAccessTile("حضور و غیاب", Icons.Rounded.FactCheck, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenAttendance)
                QuickAccessTile("تکالیف", Icons.Rounded.Assignment, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenReminders)
                QuickAccessTile("ارزشیابی", Icons.Rounded.Assessment, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenAssessment)
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeacherIcon(Icons.Rounded.WifiOff, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            Text("آمار دانش‌آموزان، کلاس‌ها و یادآورها از پایگاه داده محلی برنامه خوانده می‌شوند.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 2)
        }
    }
}
@Composable
private fun HomeStatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .shadow(3.dp, RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun HomeSectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(23.dp))
            .clip(RoundedCornerShape(23.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(23.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        content()
    }
}

@Composable
private fun ScheduleRow(
    time: String,
    subject: String,
    grade: String,
    icon: ImageVector,
    tint: Color,
    tile: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(tile), contentAlignment = Alignment.Center) {
            TeacherIcon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(subject, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(grade, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
        }
        Text(time, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    tile: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.height(47.dp).clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, tile)))
            .border(1.dp, Brush.linearGradient(listOf(tint.copy(alpha = 0.48f), MaterialTheme.colorScheme.outline, tint.copy(alpha = 0.22f))), RoundedCornerShape(19.dp))
            .clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier.size(20.dp).shadow(2.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            TeacherIcon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 7.sp, lineHeight = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BrandLogoMark() {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)))
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        TeacherIcon(Icons.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(27.dp))
        TeacherIcon(
            Icons.Rounded.School,
            null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-3).dp).size(15.dp)
        )
        TeacherIcon(
            Icons.Rounded.Spa,
            null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 1.dp, y = 1.dp).size(12.dp)
        )
    }
}

@Composable
private fun WelcomeIllustration(icon: ImageVector, tint: Color, background: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.height(66.dp).clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surface, background)))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(19.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(7.dp).clip(CircleShape).background(tint.copy(alpha = 0.25f)))
        TeacherIcon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(35.dp))
    }
}

@Composable
private fun TodayMetric(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        TeacherIcon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
        Text(value, color = MaterialTheme.colorScheme.onPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = MaterialTheme.colorScheme.primaryContainer, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun ProfilePhotoScreen(profileImageUri: String?, onChoosePhoto: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("پروفایل", color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Box(
            modifier = Modifier.size(112.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (profileImageUri != null) {
                AsyncImage(
                    model = Uri.parse(profileImageUri),
                    contentDescription = "تصویر پروفایل",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                TeacherIcon(Icons.Rounded.AccountCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(68.dp))
            }
        }
        Button(onClick = onChoosePhoto) {
            TeacherIcon(Icons.Rounded.AddAPhoto, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (profileImageUri == null) "انتخاب عکس پروفایل" else "تغییر عکس پروفایل")
        }
        Text("عکس انتخاب‌شده در سربرگ صفحه خانه هم نمایش داده می‌شود.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ToolsScreen(onOpenReminders: () -> Unit, onOpenStudents: () -> Unit, onOpenTeaching: () -> Unit, onOpenReports: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 13.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("جعبه‌ابزار معلم", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("ابزارهای روزمره با دسترسی سریع", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            IconButton(onClick = onOpenSettings) {
                TeacherIcon(Icons.Rounded.Settings, "تنظیمات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            ToolActionCard("تکالیف و یادآورها", "ثبت، زمان‌بندی و پیگیری کارها", Icons.Rounded.NotificationsActive,
                Modifier.weight(1f), listOf(Color(0xFF102B49), Color(0xFF17466A), Color(0xFF0C223B)), Color(0xFF55B7F2), Color(0xFF1E78B5), onOpenReminders)
            ToolActionCard("مدیریت دانش‌آموزان", "فهرست، مشخصات و پرونده‌ها", Icons.Rounded.Groups,
                Modifier.weight(1f), listOf(Color(0xFF103A35), Color(0xFF15564B), Color(0xFF0B2A29)), Color(0xFF54D6B0), Color(0xFF258D75), onOpenStudents)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            ToolActionCard("فضای تدریس", "جلسه‌ها و مراحل اجرای تدریس", Icons.Rounded.CastForEducation,
                Modifier.weight(1f), listOf(Color(0xFF302044), Color(0xFF4A3068), Color(0xFF21172F)), Color(0xFFC19AF4), Color(0xFF7950A8), onOpenTeaching)
            ToolActionCard("گروه‌بندی و ارزشیابی", "گروه‌ها، پیشرفت و گزارش کلاس", Icons.Rounded.Assessment,
                Modifier.weight(1f), listOf(Color(0xFF40291D), Color(0xFF674128), Color(0xFF2D1C16)), Color(0xFFE6B36F), Color(0xFFAA713B), onOpenReports)
        }
        Text("هر کارت مستقیماً به ابزار عملیاتی مربوط متصل است.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 16.sp, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
private fun ToolDetailScreen(title: String, icon: ImageVector, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 13.dp, vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) { TeacherIcon(Icons.Rounded.ArrowForward, "بازگشت به ابزارها", tint = MaterialTheme.colorScheme.primary) }
            TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

@Composable
private fun ToolActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    cardGradient: List<Color>,
    accent: Color,
    secondaryAccent: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 15.dp, bottomEnd = 22.dp, bottomStart = 15.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "tool-card-press"
    )
    Column(
        modifier = modifier
            .height(146.dp)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .shadow(if (pressed) 4.dp else 9.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.linearGradient(cardGradient))
            .border(0.9.dp, Brush.linearGradient(listOf(accent.copy(alpha = 0.78f), secondaryAccent.copy(alpha = 0.38f), accent.copy(alpha = 0.62f))), shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(1.5.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), accent.copy(alpha = 0.72f), Color.Transparent))))
        Box(
            Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(53.dp).clip(RoundedCornerShape(18.dp))
                    .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), secondaryAccent.copy(alpha = 0.09f), Color.Transparent)))
            )
            Box(
                Modifier.size(43.dp)
                    .shadow(7.dp, RoundedCornerShape(14.dp), clip = false)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.34f), cardGradient[1], cardGradient[0])))
                    .border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Each tool keeps its own distinct Material vector silhouette,
                // rendered through the shared glossy 3D TeacherIcon treatment.
                TeacherIcon(icon, title, tint = accent, modifier = Modifier.size(27.dp))
            }
            val infiniteTransition = rememberInfiniteTransition(label = "tool-icon-ring")
            val ringRotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(animation = tween(durationMillis = 4200, easing = androidx.compose.animation.core.LinearEasing), repeatMode = RepeatMode.Restart),
                label = "tool-icon-ring-rotation"
            )
            Box(
                Modifier.size(49.dp).drawBehind {
                    rotate(ringRotation) {
                        drawRoundRect(
                            brush = Brush.sweepGradient(listOf(Color.Transparent, accent.copy(alpha = 0.10f), accent, Color.White.copy(alpha = 0.86f), secondaryAccent, Color.Transparent)),
                            style = Stroke(width = 1.5.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
                        )
                    }
                }
            )
        }
        Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
        Text(description, color = Color.White.copy(alpha = 0.70f), fontSize = 8.sp, lineHeight = 10.sp, maxLines = 1, softWrap = false)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text("ورود", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            TeacherIcon(Icons.Rounded.ArrowBack, null, tint = accent, modifier = Modifier.size(12.dp))
        }
    }
}
private fun PlaceholderScreen(title: String, icon: ImageVector, description: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .shadow(5.dp, RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface)
                .border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
                Text("امکانات این بخش در مرحله طراحی مشخص می‌شود.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun FloatingBottomNavigation(
    selected: MainDestination,
    onSelect: (MainDestination) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 8.dp)
            .shadow(12.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(30.dp))
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainDestination.values().filter { it != MainDestination.SETTINGS }.forEach { destination ->
            val isSelected = selected == destination
            Column(
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .clickable { onSelect(destination) }
                    .padding(vertical = 6.dp, horizontal = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                TeacherIcon(
                    destination.icon,
                    contentDescription = destination.label,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    destination.label,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 8.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FeatureTile(feature: Feature, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .shadow(7.dp, RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.surface, feature.tileColor, feature.glowColor.copy(alpha = 0.48f))
                )
            )
            .border(1.dp, Brush.linearGradient(listOf(feature.iconTint.copy(alpha = 0.42f), MaterialTheme.colorScheme.outline, feature.glowColor.copy(alpha = 0.7f))), RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(82.dp).clip(CircleShape)
                        .background(feature.glowColor.copy(alpha = 0.38f))
                )
                Box(
                    modifier = Modifier.size(68.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(feature.iconTint, feature.glowColor)))
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    TeacherIcon(
                        feature.icon,
                        contentDescription = feature.title,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = feature.title,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.SansSerif,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
