package com.moalemyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

private val Ink = Color(0xFF285B70)
private val Mint = Color(0xFF45B8A0)
private val Cream = Color(0xFFF5F1E9)
private val Gold = Color(0xFFF4B860)
private val Muted = Color(0xFF7C898B)

@Composable
fun MoalemYarApp() {
    var selected by remember { mutableIntStateOf(0) }
    val tabs = listOf("خانه", "کلاس‌ها", "یادآورها", "دفتر من")
    val icons = listOf(Icons.Rounded.Home, Icons.Rounded.Groups, Icons.Rounded.Notifications, Icons.Rounded.MenuBook)

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(icons[index], contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Ink,
                            selectedTextColor = Ink,
                            indicatorColor = Mint.copy(alpha = 0.18f),
                            unselectedIconColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        when (selected) {
            0 -> HomeScreen(Modifier.padding(padding))
            1 -> PlaceholderScreen("کلاس‌های من", "مدیریت کلاس‌ها و دانش‌آموزان")
            2 -> PlaceholderScreen("یادآورها", "قرارها، تکالیف و کارهای مهم")
            else -> PlaceholderScreen("دفتر من", "یادداشت‌ها و برنامه‌ریزی روزانه")
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("سلام، روزتون بخیر 🌱", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("امروز رو با برنامه‌ریزی قشنگ‌تر کن", color = Muted, fontSize = 13.sp)
                }
                Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.School, null, tint = Ink, modifier = Modifier.padding(12.dp))
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(24.dp), color = Ink, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("داشبورد امروز", color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
                    Text("یک روز پربار در انتظار شماست!", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = Color.White.copy(alpha = .14f), shape = RoundedCornerShape(12.dp)) {
                            Text("📚  برنامه‌ریزی کن", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
                        }
                        Surface(color = Gold, shape = RoundedCornerShape(12.dp)) {
                            Text("یادآورهای من", color = Ink, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item {
            Text("نگاهی سریع", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("کلاس‌ها", "۰", Icons.Rounded.Groups, Mint, Modifier.weight(1f))
                StatCard("دانش‌آموزان", "۰", Icons.Rounded.Face, Gold, Modifier.weight(1f))
                StatCard("کارهای امروز", "۰", Icons.Rounded.TaskAlt, Color(0xFF9B8AD6), Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("یادآورهای نزدیک", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("مشاهده همه", color = Mint, fontSize = 12.sp)
            }
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Gold.copy(alpha = .22f), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = Ink, modifier = Modifier.padding(10.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("هنوز یادآوری ثبت نشده", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("یادآورهای مهم کلاس را اینجا ببینید.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Text("ابزارهای پرکاربرد", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuickTool("حضور و غیاب", Icons.Rounded.FactCheck, Modifier.weight(1f))
                QuickTool("طرح درس", Icons.Rounded.EditNote, Modifier.weight(1f))
                QuickTool("ارزشیابی", Icons.Rounded.Star, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = tint.copy(alpha = .2f), shape = RoundedCornerShape(10.dp)) {
                Icon(icon, null, tint = Ink, modifier = Modifier.padding(8.dp).size(18.dp))
            }
            Text(value, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(title, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun QuickTool(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = Mint, modifier = Modifier.size(25.dp))
            Text(title, color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String) {
    Column(Modifier.fillMaxSize().background(Cream).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Text("این بخش در مرحله بعد تکمیل می‌شود.", color = Ink)
    }
}
