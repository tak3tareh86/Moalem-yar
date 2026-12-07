package com.moalemyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val Night = Color(0xFF08090D)
private val Panel = Color(0xFF151821)
private val Gold = Color(0xFFFFA928)
private val Muted = Color(0xFF9298A8)
private val Purple = Color(0xFFB36BFF)
private val Cyan = Color(0xFF43D9E8)
private val Green = Color(0xFF51D69A)
private val Blue = Color(0xFF5C9BFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 13)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 13)
        setContent { MaterialTheme { MoalemYarApp() } }
    }
}

@Composable
fun MoalemYarApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(modifier = Modifier.fillMaxSize(), color = Night) {
            Box {
                AmbientBackground()
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                ) {
                    Spacer(Modifier.height(18.dp))
                    Header()
                    Spacer(Modifier.height(25.dp))
                    WelcomeBlock()
                    Spacer(Modifier.height(20.dp))
                    OverviewCard()
                    Spacer(Modifier.height(22.dp))
                    SectionTitle("دسترسی سریع", "همه ابزارهای موردنیاز شما")
                    Spacer(Modifier.height(13.dp))
                    QuickActions()
                    Spacer(Modifier.height(23.dp))
                    SectionTitle("برنامه امروز", "یک نگاه به کارهای پیش رو")
                    Spacer(Modifier.height(13.dp))
                    TodayCard()
                    Spacer(Modifier.height(22.dp))
                    SectionTitle("ابزارهای معلم", "مدیریت هوشمند کلاس")
                    Spacer(Modifier.height(13.dp))
                    ToolsList()
                    Spacer(Modifier.height(100.dp))
                }
                BottomBar(selectedTab = selectedTab, onSelect = { selectedTab = it }, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun AmbientBackground() {
    Box(Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(Color(0xFF11121A), Night, Color(0xFF090B11)))
    )) {
        Box(Modifier.offset(x = 220.dp, y = 110.dp).size(190.dp).blur(85.dp).background(Purple.copy(alpha = .13f), CircleShape))
        Box(Modifier.offset(x = (-75).dp, y = 390.dp).size(180.dp).blur(80.dp).background(Cyan.copy(alpha = .09f), CircleShape))
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFC45B), Color(0xFFEF7B19)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.School, null, tint = Color(0xFF211407), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text("معلم‌یار", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("همراه هوشمند معلم", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.weight(1f))
        GlassIcon(Icons.Rounded.NotificationsNone, "اعلان‌ها")
        Spacer(Modifier.width(9.dp))
        GlassIcon(Icons.Rounded.AccountCircle, "حساب کاربری")
    }
}

@Composable
private fun GlassIcon(icon: ImageVector, description: String) {
    Box(
        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = .055f))
            .border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, tint = Color(0xFFE7E8EF), modifier = Modifier.size(21.dp)) }
}

@Composable
private fun WelcomeBlock() {
    Text("شنبه، ۱۶ آذر ۱۴۰۵", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(8.dp))
    Text("سلام، روزت بخیر 👋", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(5.dp))
    Text("امروز هم با خیال راحت، کلاس‌هات رو مدیریت کن.", color = Muted, fontSize = 13.sp)
}

@Composable
private fun OverviewCard() {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accent = Gold,
        contentPadding = 18.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("نمای کلی فعالیت‌ها", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("خلاصه‌ای از وضعیت آموزشی شما", color = Muted, fontSize = 11.sp)
            }
            Box(Modifier.size(39.dp).clip(CircleShape).background(Gold.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoGraph, null, tint = Gold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            StatTile("کلاس‌ها", "۰۸", "فعال", Purple, Modifier.weight(1f))
            StatTile("دانش‌آموزان", "۲۴۶", "در مجموع", Cyan, Modifier.weight(1f))
            StatTile("تکالیف", "۱۲", "در انتظار", Green, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, hint: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(15.dp)).background(color.copy(alpha = .075f)).padding(11.dp)) {
        Text(label, color = Muted, fontSize = 10.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).background(color, CircleShape))
            Spacer(Modifier.width(4.dp))
            Text(hint, color = color, fontSize = 9.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Text("مشاهده همه", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun QuickActions() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionTile("حضور و غیاب", Icons.Rounded.FactCheck, Purple, Modifier.weight(1f))
        ActionTile("ثبت نمره", Icons.Rounded.EditNote, Cyan, Modifier.weight(1f))
        ActionTile("تکالیف", Icons.Rounded.Assignment, Green, Modifier.weight(1f))
        ActionTile("برنامه کلاس", Icons.Rounded.CalendarMonth, Gold, Modifier.weight(1f))
    }
}

@Composable
private fun ActionTile(title: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) .96f else 1f, animationSpec = tween(180, easing = FastOutSlowInEasing), label = "tileScale")
    Column(
        modifier = modifier.scale(scale).clip(RoundedCornerShape(17.dp))
            .background(Brush.linearGradient(listOf(color.copy(alpha = .16f), Color.White.copy(alpha = .035f))))
            .border(1.dp, color.copy(alpha = .22f), RoundedCornerShape(17.dp))
            .clickable { pressed = !pressed }.padding(vertical = 14.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(13.dp)).background(color.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(title, color = Color(0xFFE8E9EF), fontSize = 10.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TodayCard() {
    GlassCard(Modifier.fillMaxWidth(), accent = Blue, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("اولین کلاس", color = Muted, fontSize = 11.sp)
                Spacer(Modifier.height(5.dp))
                Text("ریاضی · پایه هشتم", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("کلاس ۸/۲  •  ۲۸ دانش‌آموز", color = Muted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("۰۸:۳۰", color = Blue, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("تا شروع", color = Muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = .08f))) {
            Box(Modifier.fillMaxWidth(.62f).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(Blue, Cyan))))
        }
    }
}

@Composable
private fun ToolsList() {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        ToolRow("دفتر نمرات", "ثبت و تحلیل عملکرد دانش‌آموزان", Icons.Rounded.BarChart, Purple)
        ToolRow("مدیریت کلاس‌ها", "کلاس‌ها و فهرست دانش‌آموزان", Icons.Rounded.Groups, Cyan)
        ToolRow("طراح آزمون", "ساخت آزمون و سوالات آنلاین", Icons.Rounded.Quiz, Gold)
    }
}

@Composable
private fun ToolRow(title: String, subtitle: String, icon: ImageVector, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
            .background(Color.White.copy(alpha = .045f))
            .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(17.dp))
            .clickable { }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(43.dp).clip(RoundedCornerShape(13.dp)).background(color.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
        Icon(Icons.Rounded.ChevronLeft, null, tint = Muted)
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color,
    contentPadding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(23.dp))
            .background(Brush.linearGradient(
                colors = listOf(Color(0xFF242631).copy(alpha = .94f), Color(0xFF141720).copy(alpha = .96f)),
                start = Offset.Zero, end = Offset(900f, 700f)
            ))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = .19f), accent.copy(alpha = .20f), Color.White.copy(alpha = .035f))), RoundedCornerShape(23.dp))
            .drawBehind {
                drawCircle(accent.copy(alpha = .075f), radius = size.width * .42f, center = Offset(size.width, 0f))
                drawLine(Color.White.copy(alpha = .055f), Offset(18f, 1f), Offset(size.width - 18f, 1f), strokeWidth = 1.dp.toPx())
            }
            .padding(contentPadding),
        content = content
    )
}

@Composable
private fun BottomBar(selectedTab: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val items = listOf(
        Triple("خانه", Icons.Rounded.Home, 0),
        Triple("کلاس‌ها", Icons.Rounded.Groups, 1),
        Triple("ابزارها", Icons.Rounded.GridView, 2),
        Triple("پروفایل", Icons.Rounded.Person, 3)
    )
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xF21A1D27))
            .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(22.dp))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (label, icon, index) ->
            val active = selectedTab == index
            val tint by animateColorAsState(if (active) Gold else Muted, label = "navTint")
            Column(
                modifier = Modifier.weight(1f).clickable { onSelect(index) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(4.dp))
                Text(label, color = tint, fontSize = 9.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                if (active) {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(13.dp).height(2.dp).clip(CircleShape).background(Gold))
                }
            }
        }
    }
}
