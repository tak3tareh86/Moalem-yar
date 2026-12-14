package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.components.EmeraldGoldSection
import ir.moalemyar.app.ui.components.EmeraldIconBadge
import ir.moalemyar.app.ui.components.IvoryGradientCard
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients

private data class ThemeTile(val title: String, val icon: ImageVector)

private val sampleTiles = listOf(
    ThemeTile("برنامه کلاسی", Icons.Default.CalendarMonth),
    ThemeTile("مدیریت دانش‌آموزان", Icons.Default.Groups),
    ThemeTile("ارزیابی و کارنامه", Icons.Default.Assessment),
    ThemeTile("برنامه امتحانات", Icons.Default.Quiz),
    ThemeTile("منابع آموزشی", Icons.Default.MenuBook),
    ThemeTile("یادآورها", Icons.Default.Notifications)
)

@Composable
fun MoalemYarHomeScreen() {
    Scaffold(
        containerColor = MoalemYarColors.Forest,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(30.dp),
                            ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f),
                            spotColor = MoalemYarColors.Gold.copy(alpha = 0.20f)
                        )
                        .clip(RoundedCornerShape(30.dp))
                        .border(
                            width = 1.dp,
                            color = MoalemYarColors.Gold.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(30.dp)
                        ),
                    containerColor = MoalemYarColors.ForestDeep,
                    contentColor = MoalemYarColors.OnDark
                ) {
                listOf(
                    Icons.Default.AutoStories to "خانه",
                    Icons.Default.Assessment to "گزارش‌ها",
                    Icons.Default.MenuBook to "راهنما",
                    Icons.Default.Groups to "پروفایل"
                ).forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = index == 0,
                        onClick = {},
                        icon = { Icon(item.first, contentDescription = item.second) },
                        label = { Text(item.second) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MoalemYarColors.Gold,
                            selectedTextColor = MoalemYarColors.Gold,
                            unselectedIconColor = MoalemYarColors.Ivory,
                            unselectedTextColor = MoalemYarColors.Ivory,
                            indicatorColor = MoalemYarColors.Emerald
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MoalemYarGradients.background)
                .padding(padding)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "معلم‌یار",
                        color = MoalemYarColors.Gold,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "همراه هوشمند معلمان",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MoalemYarColors.Emerald)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "تنظیمات", tint = MoalemYarColors.Gold)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MoalemYarGradients.ivoryCard)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "آموزش، آغاز آینده‌ای روشن است...",
                    color = MoalemYarColors.Forest,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sampleTiles) { tile ->
                    IvoryGradientCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EmeraldIconBadge {
                                Icon(
                                    tile.icon,
                                    contentDescription = null,
                                    tint = MoalemYarColors.IvoryLight,
                                    modifier = Modifier.size(31.dp)
                                )
                            }
                            Text(
                                text = tile.title,
                                color = MoalemYarColors.Ink,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }

            EmeraldGoldSection(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MoalemYarColors.Gold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoStories, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("معلم خوب،", color = MoalemYarColors.Gold, fontWeight = FontWeight.Bold)
                        Text("آینده را می‌سازد...", color = MoalemYarColors.OnDark)
                    }
                }
            }
        }
    }
}
