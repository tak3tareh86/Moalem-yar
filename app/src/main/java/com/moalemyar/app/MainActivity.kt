package com.moalemyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private val PageWhite = Color(0xFFF9FBFF)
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
                    MainDestination.HOME -> HomeLandingScreen()
                    MainDestination.TOOLS -> ToolsScreen()
                    MainDestination.CLASS -> PlaceholderScreen("کلاس من", Icons.Rounded.Groups, "مدیریت کلاس‌ها و دانش‌آموزان در این بخش قرار می‌گیرد.")
                    MainDestination.REMINDERS -> PlaceholderScreen("یادآور", Icons.Rounded.NotificationsActive, "یادآوری‌ها و اعلان‌های برنامه در این بخش نمایش داده می‌شوند.")
                    MainDestination.PROFILE -> PlaceholderScreen("پروفایل", Icons.Rounded.AccountCircle, "اطلاعات معلم و تنظیمات شخصی در این بخش قرار می‌گیرد.")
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
private fun HomeLandingScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("همراه همیشگی معلم‌های ابتدایی", color = Muted, fontSize = 12.sp)
                Text("سلام، روزت بخیر 🌱", color = EmeraldDeep, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFD9F2E5), Color(0xFFB8E5D1)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.School, null, tint = Emerald, modifier = Modifier.size(30.dp))
            }
        }
        Box(
            modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(25.dp))
                .clip(RoundedCornerShape(25.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF075B4B), Color(0xFF159477))))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("داشبورد امروز", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("اینجا قرار است برنامه روزانه، کارهای مهم و وضعیت کلاس شما را یک‌جا ببینید.", color = Color(0xFFE0F5EC), fontSize = 13.sp, lineHeight = 21.sp)
                Text("چیدمان و امکانات این صفحه را با هم نهایی می‌کنیم.", color = MintNeon, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text("فضای صفحه خانه", color = EmeraldDeep, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.82f))
                .border(1.dp, Color(0xFFDCEAE1), RoundedCornerShape(22.dp))
                .padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Icon(Icons.Rounded.DashboardCustomize, null, tint = Color(0xFF64A88B), modifier = Modifier.size(42.dp))
                Text("این داشبورد را با پیشنهادهای تو و من کامل می‌کنیم.", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun ToolsScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 13.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text("جعبه‌ابزار معلم", color = EmeraldDeep, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            Text("ابزارهای موردنیاز کلاس و تدریس", color = Muted, fontSize = 12.sp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            features.chunked(3).forEach { rowFeatures ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
    Column(
        modifier = modifier
            .fillMaxHeight()
            .shadow(6.dp, RoundedCornerShape(23.dp), clip = false)
            .clip(RoundedCornerShape(23.dp))
            .background(Brush.verticalGradient(listOf(Color.White, feature.tileColor, feature.tileColor.copy(alpha = 0.92f))))
            .border(1.2.dp, Color.White.copy(alpha = 0.98f), RoundedCornerShape(23.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.size(58.dp).background(feature.glowColor.copy(alpha = 0.34f), CircleShape))
            Box(
                modifier = Modifier.size(51.dp).shadow(7.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color.White, feature.glowColor, feature.iconTint.copy(alpha = 0.18f))))
                    .border(1.dp, Color.White.copy(alpha = 0.95f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(feature.icon, contentDescription = feature.title, tint = feature.iconTint, modifier = Modifier.size(34.dp))
            }
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 13.dp, bottom = 1.dp)
                    .size(23.dp).shadow(4.dp, CircleShape).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color.White, feature.glowColor)))
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(feature.accentIcon, contentDescription = null, tint = feature.iconTint, modifier = Modifier.size(14.dp))
            }
        }
        Text(
            text = feature.title,
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF17233C),
            fontFamily = FontFamily.Serif,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}
