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
import androidx.compose.runtime.CompositionLocalProvider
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

// Items are intentionally ordered right-to-left to match the supplied reference image.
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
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
            .height(128.dp)
            .shadow(6.dp, RoundedCornerShape(23.dp), clip = false)
            .clip(RoundedCornerShape(23.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color.White, feature.tileColor, feature.tileColor.copy(alpha = 0.92f))
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.98f), RoundedCornerShape(23.dp))
            .padding(horizontal = 5.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Layered sticker-style illustration: soft halo, dimensional badge and a second symbol.
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .background(feature.glowColor.copy(alpha = 0.34f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(65.dp)
                    .shadow(7.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color.White, feature.glowColor, feature.iconTint.copy(alpha = 0.18f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.95f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    feature.icon,
                    contentDescription = feature.title,
                    tint = feature.iconTint,
                    modifier = Modifier.size(43.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 13.dp, bottom = 1.dp)
                    .size(29.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Color.White, feature.glowColor))
                    )
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    feature.accentIcon,
                    contentDescription = null,
                    tint = feature.iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Text(
            text = feature.title,
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF17233C),
            fontFamily = FontFamily.Serif,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}
