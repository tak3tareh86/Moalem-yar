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
    Feature("دانش‌آموزان", Icons.Rounded.Groups, Icons.Rounded.Favorite, Color(0xFF087F62), Color(0xFFDDF6ED), Color(0xFF8BE0C2)),
    Feature("یادآورها", Icons.Rounded.NotificationsActive, Icons.Rounded.Schedule, Color(0xFFB87908), Color(0xFFFFF0C8), Color(0xFFFFD66E)),
    Feature("خانه", Icons.Rounded.Home, Icons.Rounded.Favorite, Color(0xFF246FC0), Color(0xFFDDEEFF), Color(0xFF9BC8FF)),
    Feature("طرح درس", Icons.Rounded.MenuBook, Icons.Rounded.Create, Color(0xFF315FC4), Color(0xFFE5E9FF), Color(0xFFAABEFF)),
    Feature("حضور و غیاب", Icons.Rounded.FactCheck, Icons.Rounded.CheckCircle, Color(0xFF16845B), Color(0xFFFFF0C9), Color(0xFF9BE2B8)),
    Feature("تقویم", Icons.Rounded.CalendarMonth, Icons.Rounded.Event, Color(0xFFA33AA8), Color(0xFFF9E3F1), Color(0xFFE8A9D7)),
    Feature("بانک سؤال", Icons.Rounded.Quiz, Icons.Rounded.Lightbulb, Color(0xFF286DBB), Color(0xFFE3EAFF), Color(0xFFA8C9FF)),
    Feature("دفتر معلم", Icons.Rounded.EditNote, Icons.Rounded.Create, Color(0xFF6545B5), Color(0xFFE8E5FF), Color(0xFFC1B1FF)),
    Feature("ارزشیابی", Icons.Rounded.Assessment, Icons.Rounded.Star, Color(0xFFAA3C9C), Color(0xFFF8E3F6), Color(0xFFE7A5D9)),
    Feature("تنظیمات", Icons.Rounded.Settings, Icons.Rounded.Tune, Color(0xFF586273), Color(0xFFE9ECF3), Color(0xFFBEC7D5)),
    Feature("ابزارها", Icons.Rounded.AutoAwesome, Icons.Rounded.Extension, Color(0xFF2676B8), Color(0xFFE0EEFF), Color(0xFF9CCEFF)),
    Feature("تشویق", Icons.Rounded.EmojiEvents, Icons.Rounded.Star, Color(0xFFB87908), Color(0xFFFFEFC5), Color(0xFFFFD66E))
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
                    WelcomeIllustration(Icons.Rounded.MenuBook, Color(0xFF3977B8), Color(0xFFDCEBFA), Modifier.weight(1f).height(38.dp))
                    WelcomeIllustration(Icons.Rounded.Edit, Color(0xFFB77A25), Color(0xFFFFEBCB), Modifier.weight(1f).height(38.dp))
                    WelcomeIllustration(Icons.Rounded.LocalCafe, Color(0xFF27866D), Color(0xFFDDF2E8), Modifier.weight(1f).height(38.dp))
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
                ScheduleRow("۸:۰۰", "فارسی", "پایه چهارم", Icons.Rounded.MenuBook, Color(0xFF3977B8), Color(0xFFE5F0FC))
                ScheduleRow("۹:۰۰", "ریاضی", "پایه چهارم", Icons.Rounded.Calculate, Color(0xFFB77A25), Color(0xFFFFF1D9))
                ScheduleRow("۱۰:۰۰", "علوم", "پایه چهارم", Icons.Rounded.Science, Color(0xFF27866D), Color(0xFFE1F3E9))
            }
        }
        HomeSectionCard(title = "دسترسی سریع", subtitle = "ابزارهای پرکاربرد کلاس") {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickAccessTile("یادآورها", Icons.Rounded.NotificationsActive, Color(0xFFB87908), Color(0xFFFFF0C8), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("تکالیف", Icons.Rounded.Assignment, Color(0xFF3977B8), Color(0xFFE5F0FC), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("طرح درس", Icons.Rounded.MenuBook, Color(0xFF6545B5), Color(0xFFECE8FF), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("حضور و غیاب", Icons.Rounded.FactCheck, Color(0xFF27866D), Color(0xFFE1F3E9), Modifier.weight(1f), onOpenTools)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickAccessTile("ارتباط با اولیا", Icons.Rounded.Groups, Color(0xFF3977B8), Color(0xFFE5F0FC), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("منابع آموزشی", Icons.Rounded.AutoStories, Color(0xFFAA3C9C), Color(0xFFF8E3F6), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("بازی و فعالیت", Icons.Rounded.Extension, Color(0xFF27866D), Color(0xFFE1F3E9), Modifier.weight(1f), onOpenTools)
                    QuickAccessTile("ارزشیابی", Icons.Rounded.Assessment, Color(0xFFB87908), Color(0xFFFFF0C8), Modifier.weight(1f), onOpenTools)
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
            .shadow(11.dp, RoundedCornerShape(25.dp), clip = false)
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color.White, feature.tileColor.copy(alpha = 0.96f), feature.glowColor.copy(alpha = 0.58f)),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(520f, 760f)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White, feature.glowColor.copy(alpha = 0.72f), Color.White.copy(alpha = 0.8f))),
                RoundedCornerShape(25.dp)
            )
            .clickable { }
    ) {
        Box(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(5.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, feature.iconTint.copy(alpha = 0.55f), Color.Transparent)))
        )
        Box(
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 24.dp, y = (-24).dp)
                .size(104.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0f))))
        )
        Box(
            modifier = Modifier.align(Alignment.BottomStart).offset(x = (-28).dp, y = 28.dp)
                .size(94.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(feature.glowColor.copy(alpha = 0.34f), Color.Transparent)))
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier.size(82.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(feature.glowColor.copy(alpha = 0.8f), Color.Transparent)))
                )
                Box(
                    modifier = Modifier.size(68.dp).shadow(12.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color.White, feature.glowColor.copy(alpha = 0.95f), feature.iconTint.copy(alpha = 0.88f)),
                                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                end = androidx.compose.ui.geometry.Offset(170f, 190f)
                            )
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.98f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 5.dp)
                            .fillMaxWidth(0.52f).height(7.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.55f))
                    )
                    Icon(feature.icon, contentDescription = feature.title, tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 5.dp)
                        .size(27.dp).shadow(5.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color.White, feature.glowColor)))
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(feature.accentIcon, contentDescription = null, tint = feature.iconTint, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                text = feature.title,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.42f))
                    .padding(horizontal = 2.dp, vertical = 5.dp),
                color = Color(0xFF172F38),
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
