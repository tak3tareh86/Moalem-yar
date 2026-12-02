package com.moalemyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

private val DeepGreen = Color(0xFF062F2B)
private val Emerald = Color(0xFF087F68)
private val MintGlow = Color(0xFF75F0C3)
private val SoftText = Color(0xFFD8F5E9)
private val MutedText = Color(0xFFA8CFC0)

private data class Feature(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val tile: Color
)

private val features = listOf(
    Feature("خانه", Icons.Rounded.Home, Color(0xFF0877D8), Color(0xFFDCEEFF)),
    Feature("یادآورها", Icons.Rounded.NotificationsActive, Color(0xFFE5A000), Color(0xFFFFF0C8)),
    Feature("دانش‌آموزان", Icons.Rounded.Groups, Color(0xFF07966C), Color(0xFFD8F5E9)),
    Feature("تقویم", Icons.Rounded.CalendarMonth, Color(0xFFB32DBD), Color(0xFFF9E0F5)),
    Feature("حضور و غیاب", Icons.Rounded.FactCheck, Color(0xFF15965A), Color(0xFFE1F5D9)),
    Feature("طرح درس", Icons.Rounded.MenuBook, Color(0xFF2868D8), Color(0xFFE0E9FF)),
    Feature("ارزشیابی", Icons.Rounded.BarChart, Color(0xFFB52AB8), Color(0xFFF6E0FA)),
    Feature("دفتر معلم", Icons.Rounded.EditNote, Color(0xFF5935C7), Color(0xFFE8E3FF)),
    Feature("بانک سؤال", Icons.Rounded.Quiz, Color(0xFF1678D4), Color(0xFFE0EEFF)),
    Feature("تشویق", Icons.Rounded.EmojiEvents, Color(0xFFE29A00), Color(0xFFFFEFC5)),
    Feature("ابزارها", Icons.Rounded.Build, Color(0xFF1679D4), Color(0xFFE0EEFF)),
    Feature("تنظیمات", Icons.Rounded.Settings, Color(0xFF586273), Color(0xFFE9ECF3))
)

@Composable
fun MoalemYarApp() {
    var selected by remember { mutableIntStateOf(0) }
    val tabs = listOf("خانه", "کلاس‌ها", "یادآورها", "دفتر من")
    val tabIcons = listOf(Icons.Rounded.Home, Icons.Rounded.Groups, Icons.Rounded.Notifications, Icons.Rounded.MenuBook)

    Scaffold(
        containerColor = DeepGreen,
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF082F2B),
                contentColor = SoftText,
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(tabIcons[index], contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DeepGreen,
                            selectedTextColor = MintGlow,
                            indicatorColor = MintGlow,
                            unselectedIconColor = MutedText,
                            unselectedTextColor = MutedText
                        )
                    )
                }
            }
        }
    ) { padding ->
        if (selected == 0) {
            HomeScreen(Modifier.padding(padding))
        } else {
            PlaceholderScreen(
                tabs[selected],
                when (selected) {
                    1 -> "مدیریت کلاس‌ها و دانش‌آموزان"
                    2 -> "قرارها، تکالیف و کارهای مهم"
                    else -> "یادداشت‌ها و برنامه‌ریزی روزانه"
                },
                Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun HomeScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061F25), Color(0xFF073F37), Color(0xFF0A5A49))
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .shadow(18.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFFB7FFE0), Color(0xFF48CFA2), Color(0xFF087B68)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.School,
                            contentDescription = "نشان معلم‌یار",
                            tint = Color(0xFF073D37),
                            modifier = Modifier.size(66.dp)
                        )
                        Icon(
                            Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFFFFC85C),
                            modifier = Modifier.size(35.dp).align(Alignment.BottomCenter).offset(y = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    Text(
                        "معلم‌یار",
                        color = Color.White,
                        fontSize = 35.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "همراه همیشگی معلم‌های ابتدایی",
                        color = SoftText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        Modifier.width(72.dp).height(3.dp).clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, MintGlow, Color.Transparent)))
                    )
                }
            }

            items(features.chunked(3)) { rowFeatures ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowFeatures.forEach { feature ->
                        FeatureTile(feature, Modifier.weight(1f))
                    }
                    repeat(3 - rowFeatures.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFE7A8), Color(0xFFFFF4D6), Color(0xFFFFD98A))
                            )
                        )
                        .border(1.dp, Color(0xFFFFF4CF), RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 17.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "با معلم‌یار، آموزش را",
                            color = Color(0xFF254D40),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "ساده‌تر و شیرین‌تر مدیریت کنید",
                            color = Color(0xFF254D40),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            item {
                Text(
                    "همراه شما در مسیر یادگیری 🌱",
                    color = MutedText,
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FeatureTile(feature: Feature, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(128.dp)
            .shadow(7.dp, RoundedCornerShape(23.dp))
            .clip(RoundedCornerShape(23.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.White, feature.tile, feature.tile.copy(red = (feature.tile.red * 0.96f).coerceIn(0f, 1f)))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.82f), RoundedCornerShape(23.dp))
            .padding(horizontal = 5.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                feature.icon,
                contentDescription = null,
                tint = feature.tint,
                modifier = Modifier.size(45.dp)
            )
        }
        Text(
            feature.title,
            color = Color(0xFF172D37),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun PlaceholderScreen(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF061F25), Color(0xFF0A5A49)))
        ).padding(24.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = SoftText, fontSize = 14.sp)
            Text("این بخش بعد از نهایی‌شدن طراحی صفحه خانه تکمیل می‌شود.", color = MutedText, fontSize = 13.sp)
        }
    }
}
