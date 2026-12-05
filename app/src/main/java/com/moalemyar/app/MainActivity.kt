package com.moalemyar.app

import android.os.Bundle
import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MoalemYarTheme { MoalemYarApp() }
            }
        }
    }
}

private val EmeraldDeep = Color(0xFF073B35)
private val Emerald = Color(0xFF087F68)
private val MintNeon = Color(0xFF65E6B5)
private val PageWhite = Color(0xFFFAF8F2)
private val Navy = Color(0xFF142A65)
private val Muted = Color(0xFF4F5870)

private data class Feature(
    val title: String,
    val icon: ImageVector,
    val accentIcon: ImageVector,
    val iconTint: Color,
    val tileColor: Color,
    val glowColor: Color
)

private val features = listOf(
    Feature("خانه", Icons.Rounded.Home, Icons.Rounded.Home, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("یادآورها", Icons.Rounded.NotificationsActive, Icons.Rounded.NotificationsActive, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("دانش‌آموزان", Icons.Rounded.Groups, Icons.Rounded.Groups, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("تقویم", Icons.Rounded.CalendarMonth, Icons.Rounded.CalendarMonth, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("حضور و غیاب", Icons.Rounded.FactCheck, Icons.Rounded.FactCheck, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("طرح درس", Icons.Rounded.MenuBook, Icons.Rounded.MenuBook, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("ارزشیابی", Icons.Rounded.Assessment, Icons.Rounded.Assessment, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("دفتر معلم", Icons.Rounded.EditNote, Icons.Rounded.EditNote, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("بانک سؤال", Icons.Rounded.Quiz, Icons.Rounded.Quiz, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("تشویق", Icons.Rounded.EmojiEvents, Icons.Rounded.EmojiEvents, Color(0xFFB87908), Color(0xFFFFF3D9), Color(0xFFFFD98A)),
    Feature("ابزارها", Icons.Rounded.Build, Icons.Rounded.Build, Color(0xFF087F68), Color(0xFFE7F4EE), Color(0xFFB8DDCA)),
    Feature("تنظیمات", Icons.Rounded.Settings, Icons.Rounded.Settings, Color(0xFF586273), Color(0xFFEDF0F2), Color(0xFFD1D8DE))
)

private enum class MainDestination(val label: String, val icon: ImageVector) {
    HOME("خانه", Icons.Rounded.Home),
    CLASS("کلاس", Icons.Rounded.Groups),
    EDUCATION("آموزش", Icons.Rounded.MenuBook),
    PLANNER("برنامه", Icons.Rounded.CalendarMonth),
    TOOLS("ابزار", Icons.Rounded.GridView),
    ASSISTANT("هوشمند", Icons.Rounded.AutoAwesome),
    REMINDERS("یادآور", Icons.Rounded.NotificationsActive)
}

@Composable
fun MoalemYarApp() {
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
                Brush.linearGradient(
                    listOf(Color(0xFF052B2C), Color(0xFF087B63), Color(0xFF063D3A))
                )
            )
            .padding(horizontal = 7.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF0F6F2), Color(0xFFFCFBF8), Color(0xFFEAF2EE))))
            .border(1.5.dp, Color(0xFF9CCDB9), RoundedCornerShape(32.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 12.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedDestination) {
                    MainDestination.HOME -> HomeLandingScreen(profileImageUri) {
                        selectedDestination = MainDestination.CLASS
                    }
                    MainDestination.CLASS -> StudentManagementScreen()
                    MainDestination.EDUCATION -> PlaceholderScreen(
                        "آموزش", Icons.Rounded.MenuBook,
                        "کتابخانه آموزشی پایه‌های اول تا ششم، درس‌نامه‌ها و محتوای کمک‌آموزشی."
                    )
                    MainDestination.PLANNER -> PlaceholderScreen(
                        "برنامه", Icons.Rounded.CalendarMonth,
                        "تقویم شمسی، برنامه هفتگی و روزانه، رویدادها و یادآورها."
                    )
                    MainDestination.TOOLS -> ToolsScreen()
                    MainDestination.ASSISTANT -> PlaceholderScreen(
                        "دستیار هوشمند", Icons.Rounded.AutoAwesome,
                        "برای طراحی طرح درس، ساخت تمرین و آزمون یا تحلیل وضعیت یادگیری از دستیار کمک بگیر."
                    )
                    MainDestination.REMINDERS -> RemindersScreen()
                }
            }
            FloatingBottomNavigation(
                selected = selectedDestination,
                onSelect = { selectedDestination = it }
            )
        }
    }
}

@Composable
private fun HomeLandingScreen(profileImageUri: String?, onOpenClass: () -> Unit) {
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
                    .background(Brush.linearGradient(listOf(Color(0xFFD9F2E5), Color(0xFFB8E5D1))))
                    .border(2.dp, Color.White, CircleShape),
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
                Text("معلم‌یار", color = EmeraldDeep, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("همراه هوشمند معلمان", color = Muted, fontSize = 10.sp)
            }
            Text(persianDate, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }

        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .shadow(4.dp, RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFFCF5), Color(0xFFFFFDF9))))
                .border(1.dp, Brush.linearGradient(listOf(Color(0xFFE9C982), Color(0xFFF4E7C9), Color(0xFFD8B86F))), RoundedCornerShape(20.dp))
                .padding(horizontal = 13.dp, vertical = 12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("سلام، روزت بخیر 🌱", color = EmeraldDeep, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("برای یک روز پربار در کلاس آماده‌ای؟", color = Muted, fontSize = 11.sp)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomeStatCard("دانش‌آموزان", "—", Icons.Rounded.Groups, Modifier.weight(1f))
            HomeStatCard("کلاس‌های امروز", "—", Icons.Rounded.CalendarMonth, Modifier.weight(1f))
            HomeStatCard("کارهای باقی‌مانده", "—", Icons.Rounded.TaskAlt, Modifier.weight(1f))
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                .shadow(3.dp, RoundedCornerShape(19.dp)).background(Color(0xFFFFFEFC)).border(1.dp, Brush.linearGradient(listOf(Color(0xFFB8DCCB), Color(0xFFE6EFE9), Color(0xFF9CCDB9))), RoundedCornerShape(19.dp))
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("برنامه امروز", color = EmeraldDeep, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("مشاهده برنامه", color = Emerald, fontSize = 10.sp)
            }
            ScheduleRow("۸:۰۰", "فارسی", "کلاس فعال", Icons.Rounded.MenuBook, Emerald, Color(0xFFE7F4EE))
            ScheduleRow("۹:۰۰", "ریاضی", "کلاس فعال", Icons.Rounded.Calculate, Color(0xFFB87908), Color(0xFFFFF3D9))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("دسترسی سریع", color = EmeraldDeep, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                QuickAccessTile("کلاس من", Icons.Rounded.Groups, Emerald, Color(0xFFE7F4EE), Modifier.weight(1f), onOpenClass)
                QuickAccessTile("حضور و غیاب", Icons.Rounded.FactCheck, Emerald, Color(0xFFE7F4EE), Modifier.weight(1f), onOpenClass)
                QuickAccessTile("تکالیف", Icons.Rounded.Assignment, Emerald, Color(0xFFE7F4EE), Modifier.weight(1f), onOpenClass)
                QuickAccessTile("ارزشیابی", Icons.Rounded.Assessment, Emerald, Color(0xFFE7F4EE), Modifier.weight(1f), onOpenClass)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                .background(Color(0xFFEAF4EF)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.WifiOff, null, tint = Emerald, modifier = Modifier.size(17.dp))
            Text("امکانات مدیریتی روی دستگاه در دسترس‌اند.", color = Muted, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun HomeStatCard(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .shadow(3.dp, RoundedCornerShape(16.dp)).background(Color(0xFFFFFEFD)).border(1.dp, Brush.linearGradient(listOf(Color(0xFFB8DCCB), Color(0xFFE8F0EA))), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, null, tint = Emerald, modifier = Modifier.size(18.dp))
        Text(value, color = EmeraldDeep, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 1)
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
            .background(Color(0xFFFFFEFC))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xFFB5D9C6), Color(0xFFE7EFE9), Color(0xFF9FCBB7))), RoundedCornerShape(23.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = EmeraldDeep, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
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
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF8FAF8))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(tile), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(subject, color = EmeraldDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(grade, color = Muted, fontSize = 9.sp)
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
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFEFC), tile)))
            .border(1.dp, Brush.linearGradient(listOf(tint.copy(alpha = 0.48f), Color.White, tint.copy(alpha = 0.22f))), RoundedCornerShape(19.dp))
            .clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier.size(20.dp).shadow(2.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Text(title, color = Color(0xFF26364A), fontSize = 7.sp, lineHeight = 8.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun BrandLogoMark() {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFE3F5E9), Color(0xFFBDE7D2))))
            .border(1.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.MenuBook, null, tint = Color(0xFF287A63), modifier = Modifier.size(27.dp))
        Icon(
            Icons.Rounded.School,
            null,
            tint = Color(0xFFB87908),
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-3).dp).size(15.dp)
        )
        Icon(
            Icons.Rounded.Spa,
            null,
            tint = Color(0xFF4AAB83),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 1.dp, y = 1.dp).size(12.dp)
        )
    }
}

@Composable
private fun WelcomeIllustration(icon: ImageVector, tint: Color, background: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.height(66.dp).clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(Color.White, background)))
            .border(1.dp, Color.White, RoundedCornerShape(19.dp)),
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
        Icon(icon, contentDescription = null, tint = MintNeon, modifier = Modifier.size(20.dp))
        Text(value, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Color(0xFFE0F5EC), fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun ProfilePhotoScreen(profileImageUri: String?, onChoosePhoto: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("پروفایل", color = EmeraldDeep, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Box(
            modifier = Modifier.size(112.dp).clip(CircleShape).background(Color(0xFFDDF1E5))
                .border(2.dp, Color.White, CircleShape),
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
                Icon(Icons.Rounded.AccountCircle, null, tint = Emerald, modifier = Modifier.size(68.dp))
            }
        }
        Button(onClick = onChoosePhoto) {
            Icon(Icons.Rounded.AddAPhoto, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (profileImageUri == null) "انتخاب عکس پروفایل" else "تغییر عکس پروفایل")
        }
        Text("عکس انتخاب‌شده در سربرگ صفحه خانه هم نمایش داده می‌شود.", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ToolsScreen() {
    Column(
        modifier = Modifier.fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("جعبه‌ابزار معلم", color = EmeraldDeep, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
            Text("ابزارهای موردنیاز کلاس و تدریس", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
                    rowFeatures.forEach { feature -> FeatureTile(feature, Modifier.weight(1f)) }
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
        Text(title, color = EmeraldDeep, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .shadow(5.dp, RoundedCornerShape(24.dp)).background(Color(0xFFFFFEFC))
                .border(1.dp, Brush.linearGradient(listOf(Color(0xFF9CCDB9), Color(0xFFE5EEE8), Color(0xFFB8DCCB))), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, null, tint = Emerald, modifier = Modifier.size(48.dp))
                Text(title, color = EmeraldDeep, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(description, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
                Text("امکانات این بخش در مرحله طراحی مشخص می‌شود.", color = Color(0xFF6B9B83), fontSize = 11.sp)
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
            .background(Color(0xFFFFFEFC))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xFF9CCDB9), Color(0xFFE5EEE8), Color(0xFFB8DCCB))), RoundedCornerShape(30.dp))
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainDestination.values().forEach { destination ->
            val isSelected = selected == destination
            Column(
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isSelected) Color(0xFFDDF1E5) else Color.Transparent)
                    .clickable { onSelect(destination) }
                    .padding(vertical = 6.dp, horizontal = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    destination.icon,
                    contentDescription = destination.label,
                    tint = if (isSelected) Color(0xFF087653) else Color(0xFF7C8C83),
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    destination.label,
                    color = if (isSelected) Color(0xFF087653) else Color(0xFF718078),
                    fontSize = 8.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RemindersScreen() {
    val reminderTypes = listOf(
        Triple("تکالیف و ارزشیابی", "مهلت تحویل، تصحیح تکالیف و ثبت نمره", Icons.Rounded.AssignmentTurnedIn),
        Triple("برنامه و جلسات", "زنگ‌های درسی، جلسه اولیا و شورای معلمان", Icons.Rounded.Event),
        Triple("پیگیری دانش‌آموز", "پیگیری غیبت، پیشرفت و وضعیت آموزشی", Icons.Rounded.PersonSearch),
        Triple("کارهای کلاس", "آماده‌سازی وسایل، کاربرگ و محتوای تدریس", Icons.Rounded.Backpack),
        Triple("مناسبت‌ها", "روزهای مهم آموزشی و مناسبت‌های تقویم", Icons.Rounded.Celebration)
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 15.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("یادآورها", color = EmeraldDeep, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("کارهای مهم کلاس و برنامه‌ات را به‌موقع پیگیری کن.", color = Muted, fontSize = 12.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .shadow(5.dp, RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(Color(0xFF075B4B), Color(0xFF159477))))
                .border(1.dp, Color(0xFF8ED9B8).copy(alpha = 0.72f), RoundedCornerShape(18.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = MintNeon, modifier = Modifier.size(30.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("یادآورهای معلم‌یار", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("همه پیگیری‌های آموزشی و شخصی در یک‌جا", color = Color(0xFFE0F5EC), fontSize = 10.sp)
            }
        }
        Text("دسته‌بندی یادآورها", color = EmeraldDeep, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            reminderTypes.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f.coerceAtMost(1f))
                        .clip(RoundedCornerShape(17.dp)).shadow(3.dp, RoundedCornerShape(17.dp)).background(Color(0xFFFFFEFC))
                        .border(1.dp, Brush.linearGradient(listOf(Color(0xFFB8DCCB), Color(0xFFE8F0EA))), RoundedCornerShape(17.dp))
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (index % 2 == 0) Color(0xFFE7F4EE) else Color(0xFFFFF3D9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.third, null, tint = if (index % 2 == 0) Emerald else Color(0xFFB87908), modifier = Modifier.size(21.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.first, color = EmeraldDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(item.second, color = Muted, fontSize = 9.sp, maxLines = 2, lineHeight = 13.sp)
                    }
                    Icon(Icons.Rounded.ChevronLeft, null, tint = Color(0xFF8A9A90), modifier = Modifier.size(18.dp))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFEAF4EF)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(Icons.Rounded.OfflinePin, null, tint = Emerald, modifier = Modifier.size(17.dp))
            Text("یادآورها به‌صورت محلی روی دستگاه نگهداری می‌شوند.", color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun FeatureTile(feature: Feature, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .shadow(7.dp, RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White, feature.tileColor, feature.glowColor.copy(alpha = 0.48f))
                )
            )
            .border(1.dp, Brush.linearGradient(listOf(feature.iconTint.copy(alpha = 0.42f), Color.White, feature.glowColor.copy(alpha = 0.7f))), RoundedCornerShape(24.dp))
            .clickable { }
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
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        feature.icon,
                        contentDescription = feature.title,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = feature.title,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.62f))
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                color = EmeraldDeep,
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
