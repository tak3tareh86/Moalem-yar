package com.moalemyar.app

import android.os.Bundle
import android.content.Context
import android.net.Uri
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
    val features = listOf(
        Feature("خانه", Icons.Rounded.Home, Icons.Rounded.Home, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("یادآورها", Icons.Rounded.NotificationsActive, Icons.Rounded.NotificationsActive, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("دانش‌آموزان", Icons.Rounded.Groups, Icons.Rounded.Groups, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("تقویم", Icons.Rounded.CalendarMonth, Icons.Rounded.CalendarMonth, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("حضور و غیاب", Icons.Rounded.FactCheck, Icons.Rounded.FactCheck, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("طرح درس", Icons.Rounded.MenuBook, Icons.Rounded.MenuBook, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("ارزشیابی", Icons.Rounded.Assessment, Icons.Rounded.Assessment, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("دفتر معلم", Icons.Rounded.EditNote, Icons.Rounded.EditNote, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("بانک سؤال", Icons.Rounded.Quiz, Icons.Rounded.Quiz, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("تشویق", Icons.Rounded.EmojiEvents, Icons.Rounded.EmojiEvents, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.tertiary),
        Feature("ابزارها", Icons.Rounded.Build, Icons.Rounded.Build, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer),
        Feature("تنظیمات", Icons.Rounded.Settings, Icons.Rounded.Settings, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline)
    )
    var selectedDestination by remember { mutableStateOf(MainDestination.HOME) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences("moalem_yar_preferences", Context.MODE_PRIVATE) }
    var profileImageUri by remember { mutableStateOf(preferences.getString("profile_image_uri", null)) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            profileImageUri = uri.toString()
            preferences.edit().putString("profile_image_uri", profileImageUri).apply()
        }
    }
    val chooseProfilePhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primaryContainer))
            )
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
                        profileImageUri,
                        preferences.getString("teacher_name", "") ?: ""
                    ) {
                        selectedDestination = MainDestination.CLASS
                    }
                    MainDestination.CLASS -> ClassWorkspaceScreen()
                    MainDestination.EDUCATION -> PlaceholderScreen(
                        "آموزش", Icons.Rounded.MenuBook,
                        "کتابخانه آموزشی پایه‌های اول تا ششم، درس‌نامه‌ها و محتوای کمک‌آموزشی."
                    )
                    MainDestination.PLANNER -> PlaceholderScreen(
                        "برنامه", Icons.Rounded.CalendarMonth,
                        "تقویم شمسی، برنامه هفتگی و روزانه، رویدادها و یادآورها."
                    )
                    MainDestination.TOOLS -> ToolsScreen(features) { selectedDestination = MainDestination.SETTINGS }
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
                onSelect = { selectedDestination = it }
            )
        }
    }
}

@Composable
private fun HomeLandingScreen(profileImageUri: String?, teacherName: String, onOpenClass: () -> Unit) {
    val persianDate = remember {
        SimpleDateFormat("EEEE، d MMMM", Locale("fa", "IR")).format(Date())
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 13.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp, max = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)))
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (profileImageUri != null) {
                    AsyncImage(
                        model = Uri.parse(profileImageUri),
                        contentDescription = "تصویر پروفایل معلم",
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else BrandLogoMark()
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("معلم‌یار", color = MaterialTheme.colorScheme.onSurface, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("همراه هوشمند معلمان", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Text(persianDate, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .shadow(4.dp, RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)))
                .border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.outline)), RoundedCornerShape(20.dp))
                .padding(horizontal = 13.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (teacherName.isBlank()) "سلام، روزت بخیر 🌱" else "سلام، " + teacherName.trim() + " 🌱", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Text("برای یک روز پربار در کلاس آماده‌ای؟", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeStatCard("دانش‌آموزان", "—", Icons.Rounded.Groups, Modifier.weight(1f))
            HomeStatCard("کلاس‌های امروز", "—", Icons.Rounded.CalendarMonth, Modifier.weight(1f))
            HomeStatCard("کارهای باقی‌مانده", "—", Icons.Rounded.TaskAlt, Modifier.weight(1f))
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                .shadow(3.dp, RoundedCornerShape(19.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline)), RoundedCornerShape(19.dp))
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("برنامه امروز", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("مشاهده برنامه", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp)
            }
            ScheduleRow("۸:۰۰", "فارسی", "کلاس فعال", Icons.Rounded.MenuBook, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
            ScheduleRow("۹:۰۰", "ریاضی", "کلاس فعال", Icons.Rounded.Calculate, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("دسترسی سریع", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                QuickAccessTile("کلاس من", Icons.Rounded.Groups, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenClass)
                QuickAccessTile("حضور و غیاب", Icons.Rounded.FactCheck, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenClass)
                QuickAccessTile("تکالیف", Icons.Rounded.Assignment, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenClass)
                QuickAccessTile("ارزشیابی", Icons.Rounded.Assessment, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f), onOpenClass)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                .background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.WifiOff, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            Text("امکانات مدیریتی روی دستگاه در دسترس‌اند.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun HomeStatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .shadow(3.dp, RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant)), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
            .border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline)), RoundedCornerShape(23.dp))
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
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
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
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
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
        Icon(Icons.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(27.dp))
        Icon(
            Icons.Rounded.School,
            null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-3).dp).size(15.dp)
        )
        Icon(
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
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(35.dp))
    }
}

@Composable
private fun TodayMetric(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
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
                Icon(Icons.Rounded.AccountCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(68.dp))
            }
        }
        Button(onClick = onChoosePhoto) {
            Icon(Icons.Rounded.AddAPhoto, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (profileImageUri == null) "انتخاب عکس پروفایل" else "تغییر عکس پروفایل")
        }
        Text("عکس انتخاب‌شده در سربرگ صفحه خانه هم نمایش داده می‌شود.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ToolsScreen(features: List<Feature>, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("جعبه‌ابزار معلم", color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
            Text("ابزارهای موردنیاز کلاس و تدریس", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            features.chunked(3).forEach { rowFeatures ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowFeatures.forEach { feature -> FeatureTile(feature, Modifier.weight(1f)) { if (feature.title == "تنظیمات") onOpenSettings() } }
                }
            }
        }
    }
}

@Composable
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
                .border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline)), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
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
            .border(1.dp, Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.outline)), RoundedCornerShape(30.dp))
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
                Icon(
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
                    Icon(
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
