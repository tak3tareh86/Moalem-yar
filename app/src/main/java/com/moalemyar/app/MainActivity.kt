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
    TOOLS("ابزارها", Icons.Rounded.GridView),
    CLASS("کلاس من", Icons.Rounded.Groups),
    REMINDERS("یادآور", Icons.Rounded.NotificationsActive),
    PROFILE("پروفایل", Icons.Rounded.AccountCircle)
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
                    MainDestination.HOME -> HomeLandingScreen(profileImageUri) { selectedDestination = MainDestination.TOOLS }
                    MainDestination.TOOLS -> ToolsScreen()
                    MainDestination.CLASS -> PlaceholderScreen("کلاس من", Icons.Rounded.Groups, "مدیریت کلاس‌ها و دانش‌آموزان در این بخش قرار می‌گیرد.")
                    MainDestination.REMINDERS -> PlaceholderScreen("یادآور", Icons.Rounded.NotificationsActive, "یادآوری‌ها و اعلان‌های برنامه در این بخش نمایش داده می‌شوند.")
                    MainDestination.PROFILE -> ProfilePhotoScreen(profileImageUri, chooseProfilePhoto)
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
private fun HomeLandingScreen(profileImageUri: String?, onOpenTools: () -> Unit) {
    val persianDate = remember { SimpleDateFormat("EEEE، d MMMM yyyy", Locale("fa", "IR")).format(Date()) }
    Column(
        modifier = Modifier.fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(46.dp).clip(CircleShape)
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("معلم‌یار", color = EmeraldDeep, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text("همراه هوشمند معلمان", color = Muted, fontSize = 10.sp)
            }
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(13.dp))
                    .background(Color.White).border(1.dp, Color(0xFFE6EEE8), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.NotificationsNone, contentDescription = "اعلان‌ها", tint = Emerald, modifier = Modifier.size(20.dp))
                Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(6.dp).clip(CircleShape).background(Color(0xFFE9A64B)))
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(21.dp))
                .clip(RoundedCornerShape(21.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFF8E9), Color(0xFFFFFDF7))))
                .border(1.dp, Color(0xFFF2E8D4), RoundedCornerShape(21.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(persianDate, color = Color(0xFF8A7657), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                Text("سلام، روزت بخیر 🌱", color = EmeraldDeep, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("امروز قراره کلاس خوبی داشته باشیم!", color = Muted, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WelcomeIllustration(Icons.Rounded.MenuBook, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f).height(38.dp))
                    WelcomeIllustration(Icons.Rounded.Edit, Color(0xFFB87908), Color(0xFFFFF3D9), Modifier.weight(1f).height(38.dp))
                    WelcomeIllustration(Icons.Rounded.LocalCafe, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f).height(38.dp))
                }
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(21.dp))
                .clip(RoundedCornerShape(21.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF075B4B), Color(0xFF159477))))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("نمای امروز من", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    TodayMetric("زنگ درسی", "—", Icons.Rounded.School, Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(38.dp).background(Color.White.copy(alpha = 0.28f)))
                    TodayMetric("یادآوری امروز", "—", Icons.Rounded.NotificationsActive, Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(38.dp).background(Color.White.copy(alpha = 0.28f)))
                    TodayMetric("کار باقی‌مانده", "—", Icons.Rounded.TaskAlt, Modifier.weight(1f))
                }
            }
        }
        HomeSectionCard(title = "برنامه امروز", subtitle = "نمونه چیدمان زنگ‌های کلاسی") {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ScheduleRow("۸:۰۰", "فارسی", "پایه چهارم", Icons.Rounded.MenuBook, Color(0xFF087F68), Color(0xFFE7F4EE))
                ScheduleRow("۹:۰۰", "ریاضی", "پایه چهارم", Icons.Rounded.Calculate, Color(0xFFB87908), Color(0xFFFFF3D9))
                ScheduleRow("۱۰:۰۰", "علوم", "پایه چهارم", Icons.Rounded.Science, Color(0xFF087F68), Color(0xFFE7F4EE))
            }
        }
        HomeSectionCard(title = "دسترسی سریع", subtitle = "ابزارهای پرکاربرد کلاس") {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickAccessTile("یادآورها", Icons.Rounded.NotificationsActive, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("تکالیف", Icons.Rounded.Assignment, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("طرح درس", Icons.Rounded.MenuBook, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("حضور و غیاب", Icons.Rounded.FactCheck, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickAccessTile("ارتباط با اولیا", Icons.Rounded.Groups, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("منابع آموزشی", Icons.Rounded.AutoStories, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("بازی و فعالیت", Icons.Rounded.Extension, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("ارزشیابی", Icons.Rounded.Assessment, Color(0xFF087F68), Color(0xFFE7F4EE), Modifier.weight(1f), onOpenTools)
                }
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFF7E8), Color(0xFFFFFCF5))))
                .border(1.dp, Color(0xFFF1E4CC), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFFFE9BD)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = Color(0xFFB87908), modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("یادآوری مهم", color = EmeraldDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("نمونه: آماده‌کردن کاربرگ ریاضی برای کلاس فردا", color = Muted, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1)
                }
                Icon(Icons.Rounded.ChevronLeft, null, tint = Color(0xFFB87908), modifier = Modifier.size(18.dp))
            }
        }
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
            .background(Color.White)
            .border(1.dp, Color(0xFFE7EEE9), RoundedCornerShape(23.dp))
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
            .background(Brush.verticalGradient(listOf(Color.White, tile)))
            .border(1.dp, Color.White, RoundedCornerShape(19.dp))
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
                .background(Color.White.copy(alpha = 0.86f))
                .border(1.dp, Color(0xFFDCEAE1), RoundedCornerShape(24.dp)),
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            .shadow(12.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFFFDFEFC))
            .border(1.dp, Color(0xFFE1EEE6), RoundedCornerShape(30.dp))
            .padding(horizontal = 5.dp, vertical = 7.dp),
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
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    destination.icon,
                    contentDescription = destination.label,
                    tint = if (isSelected) Color(0xFF087653) else Color(0xFF7C8C83),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    destination.label,
                    color = if (isSelected) Color(0xFF087653) else Color(0xFF718078),
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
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
            .border(1.dp, Color.White, RoundedCornerShape(24.dp))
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
