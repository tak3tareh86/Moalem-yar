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
import androidx.compose.runtime.Composable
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

private val EmeraldDeep = Color(0xFF073B35)
private val Emerald = Color(0xFF087F68)
private val MintNeon = Color(0xFF65E6B5)
private val PageWhite = Color(0xFFF9FBFF)
private val Navy = Color(0xFF142A65)
private val Muted = Color(0xFF4F5870)

private data class Feature(
    val title: String,
    val icon: ImageVector,
    val iconTint: Color,
    val tileColor: Color
)

// Items are intentionally ordered right-to-left to match the supplied reference image.
private val features = listOf(
    Feature("دانش‌آموزان", Icons.Rounded.Groups, Color(0xFF07865D), Color(0xFFDDF6ED)),
    Feature("یادآورها", Icons.Rounded.NotificationsActive, Color(0xFFE7A000), Color(0xFFFFF0C8)),
    Feature("خانه", Icons.Rounded.Home, Color(0xFF1674D5), Color(0xFFDDEEFF)),

    Feature("طرح درس", Icons.Rounded.MenuBook, Color(0xFF1768D5), Color(0xFFE5E9FF)),
    Feature("حضور و غیاب", Icons.Rounded.FactCheck, Color(0xFF15965A), Color(0xFFFFF0C9)),
    Feature("تقویم", Icons.Rounded.CalendarMonth, Color(0xFFB32DBD), Color(0xFFF9E3F1)),

    Feature("بانک سؤال", Icons.Rounded.Quiz, Color(0xFF1678D4), Color(0xFFE3EAFF)),
    Feature("دفتر معلم", Icons.Rounded.EditNote, Color(0xFF5935C7), Color(0xFFE8E5FF)),
    Feature("ارزشیابی", Icons.Rounded.BarChart, Color(0xFFB52AB8), Color(0xFFF8E3F6)),

    Feature("تنظیمات", Icons.Rounded.Settings, Color(0xFF586273), Color(0xFFE9ECF3)),
    Feature("ابزارها", Icons.Rounded.Build, Color(0xFF1679D4), Color(0xFFE0EEFF)),
    Feature("تشویق", Icons.Rounded.EmojiEvents, Color(0xFFE29A00), Color(0xFFFFEFC5))
)

@Composable
fun MoalemYarApp() {
    HomeScreen()
}

@Composable
private fun HomeScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF052B2C), Color(0xFF087B63), Color(0xFF063D3A))
                )
            )
            .padding(horizontal = 7.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFEAF3FF), Color(0xFFFDFBFF), Color(0xFFEFF1FF))
                )
            )
            .border(2.dp, Color(0xFF8EB9E8), RoundedCornerShape(34.dp))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 17.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // A compact educational emblem: graduation cap, open book and leaves.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.LocalFlorist,
                            contentDescription = null,
                            tint = Color(0xFF159B65),
                            modifier = Modifier.size(35.dp)
                        )
                        Box(
                            modifier = Modifier.size(width = 142.dp, height = 112.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.MenuBook,
                                contentDescription = "کتاب باز معلم‌یار",
                                tint = Color(0xFF1767C4),
                                modifier = Modifier.size(100.dp)
                            )
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = "کلاه فارغ‌التحصیلی",
                                tint = Color(0xFF0C3F91),
                                modifier = Modifier.size(62.dp).align(Alignment.TopCenter).offset(y = 1.dp)
                            )
                        }
                        Icon(
                            Icons.Rounded.LocalFlorist,
                            contentDescription = null,
                            tint = Color(0xFF159B65),
                            modifier = Modifier.size(35.dp)
                        )
                    }
                    Text(
                        "معلم‌یار",
                        color = Navy,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "همراه همیشگی معلم‌های ابتدایی",
                        color = Color(0xFF20243A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(5.dp))
                }
            }

            items(features.chunked(3)) { rowFeatures ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    rowFeatures.forEach { feature ->
                        FeatureTile(feature, Modifier.weight(1f))
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .shadow(4.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFE6A2), Color(0xFFFFF3D0), Color(0xFFFFE3A0))
                            )
                        )
                        .border(1.dp, Color(0xFFFFF9E8), RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFlorist, null, tint = Color(0xFFE65C79), modifier = Modifier.size(31.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "با معلم‌یار، آموزش را",
                                color = Color(0xFF263B38),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "ساده‌تر مدیریت کنید",
                                color = Color(0xFF263B38),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        Icon(Icons.Rounded.LocalFlorist, null, tint = Color(0xFFE65C79), modifier = Modifier.size(31.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(feature: Feature, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(119.dp)
            .shadow(4.dp, RoundedCornerShape(23.dp))
            .clip(RoundedCornerShape(23.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.96f), feature.tileColor, feature.tileColor)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(23.dp))
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                feature.icon,
                contentDescription = feature.title,
                tint = feature.iconTint,
                modifier = Modifier.size(47.dp)
            )
        }
        Text(
            feature.title,
            color = Color(0xFF17233C),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
