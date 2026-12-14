package ir.moalemyar.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.UserCheck
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.R
import ir.moalemyar.app.ui.components.EmeraldGoldSection
import ir.moalemyar.app.ui.components.EmeraldIconBadge
import ir.moalemyar.app.ui.components.IvoryGradientCard
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients

private data class HomeAction(val title: String, val subtitle: String, val icon: ImageVector)
private data class HomeStat(val title: String, val value: String, val detail: String, val icon: ImageVector)
private data class ScheduleItem(val time: String, val subject: String, val detail: String, val active: Boolean)

private val homeActions = listOf(
    HomeAction("دانش‌آموزان", "پرونده و فهرست کلاس", Icons.Default.Groups),
    HomeAction("حضور و غیاب", "ثبت وضعیت روزانه", Icons.Default.UserCheck),
    HomeAction("تکالیف و تمرین", "تعریف و پیگیری تکلیف", Icons.Default.EditNote),
    HomeAction("ارزشیابی توصیفی", "ثبت بازخورد آموزشی", Icons.Default.Assessment),
    HomeAction("طرح درس", "برنامه‌ریزی تدریس", Icons.Default.MenuBook),
    HomeAction("آزمون و پرسش", "طراحی ارزیابی", Icons.Default.Quiz),
    HomeAction("ارتباط با اولیا", "پیام‌ها و اطلاع‌رسانی", Icons.Default.FamilyRestroom),
    HomeAction("منابع آموزشی", "کاربرگ و محتوای درسی", Icons.Default.Book)
)

private val homeStats = listOf(
    HomeStat("دانش‌آموزان", "۲۸", "کلاس فعال", Icons.Default.Groups),
    HomeStat("حضور امروز", "۲۶", "۲ نفر غایب", Icons.Default.UserCheck),
    HomeStat("تکالیف", "۸", "در انتظار بررسی", Icons.Default.EditNote),
    HomeStat("ارزشیابی", "۳", "نیازمند ثبت", Icons.Default.Assessment)
)

private val todaySchedule = listOf(
    ScheduleItem("۰۸:۰۰", "فارسی", "زنگ اول • درس فارسی", false),
    ScheduleItem("۰۹:۰۰", "ریاضی", "زنگ دوم • تمرین و فعالیت", true),
    ScheduleItem("۱۰:۱۵", "علوم تجربی", "زنگ سوم • آزمایش و مشاهده", false)
)

@Composable
fun MoalemYarHomeScreen() {
    Scaffold(
        containerColor = MoalemYarColors.ForestDeep,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoalemYarColors.ForestDeep)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(30.dp), ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f), spotColor = MoalemYarColors.Gold.copy(alpha = 0.20f))
                        .clip(RoundedCornerShape(30.dp))
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(30.dp)),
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
        }
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MoalemYarGradients.background)
                .padding(scaffoldPadding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item { HomeHeader() }
            item { HomeBanner() }
            item { DailyOverview() }
            item { TodayScheduleSection() }
            item { QuickActionsSection() }
            item { AttentionSection() }
            item { SmartAssistantSection() }
            item { SchoolCalendarSection() }
            item { FooterMotto() }
        }
    }
}

@Composable
private fun HomeBanner() {
    Image(
        painter = painterResource(id = R.drawable.home_banner),
        contentDescription = "بنر معرفی معلم‌یار",
        modifier = Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.75f), RoundedCornerShape(26.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("معلم‌یار", color = MoalemYarColors.GoldLight, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
            Text("همراه هوشمند معلمان ابتدایی", color = MoalemYarColors.OnDark, style = MaterialTheme.typography.titleSmall)
            Text("دوشنبه • ۲۳ آذر ۱۴۰۵", color = MoalemYarColors.Ivory, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeaderIcon(Icons.Default.Notifications, "اعلان‌ها")
            HeaderIcon(Icons.Default.Settings, "تنظیمات")
        }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, description: String) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarColors.Emerald)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = MoalemYarColors.GoldLight)
    }
}

@Composable
private fun DailyOverview() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("خلاصه وضعیت امروز", "نمای کلی کلاس شما", Icons.Default.Assessment)
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.height(206.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false
        ) {
            items(homeStats) { stat ->
                IvoryGradientCard(modifier = Modifier.fillMaxWidth().height(98.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EmeraldIconBadge(modifier = Modifier.size(44.dp)) {
                            Icon(stat.icon, contentDescription = null, tint = MoalemYarColors.IvoryLight, modifier = Modifier.size(23.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stat.title, color = MoalemYarColors.MutedInk, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Text(stat.value, color = MoalemYarColors.ForestDeep, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                            Text(stat.detail, color = MoalemYarColors.MutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayScheduleSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("برنامه امروز", "زنگ‌ها و درس‌های کلاس", Icons.Default.CalendarMonth)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MoalemYarGradients.ivoryCard)
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            todaySchedule.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (item.active) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(item.time, color = MoalemYarColors.IvoryLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.subject, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        Text(item.detail, color = MoalemYarColors.MutedInk, style = MaterialTheme.typography.bodySmall)
                    }
                    if (item.active) {
                        Text("اکنون", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("امکانات آموزشی", "دسترسی سریع به ابزارهای پرکاربرد", Icons.Default.Class)
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.height(440.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(homeActions) { action ->
                IvoryGradientCard(modifier = Modifier.fillMaxWidth().height(98.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EmeraldIconBadge(modifier = Modifier.size(46.dp)) {
                            Icon(action.icon, contentDescription = null, tint = MoalemYarColors.IvoryLight, modifier = Modifier.size(24.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(action.title, color = MoalemYarColors.Ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(action.subtitle, color = MoalemYarColors.MutedInk, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttentionSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("نیازمند رسیدگی", "کارهایی که بهتر است فراموش نشوند", Icons.Default.PendingActions)
        EmeraldGoldSection(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AttentionRow(Icons.Default.TaskAlt, "۸ تکلیف در انتظار بررسی", "پیگیری فعالیت‌های دانش‌آموزان")
                Box(Modifier.fillMaxWidth().height(1.dp).background(MoalemYarColors.DividerGold))
                AttentionRow(Icons.Default.UserCheck, "۲ وضعیت حضور ثبت نشده", "تکمیل حضور و غیاب امروز")
                Box(Modifier.fillMaxWidth().height(1.dp).background(MoalemYarColors.DividerGold))
                AttentionRow(Icons.Default.Event, "جلسه اولیا و مربیان", "نمونه رویداد برنامه‌ریزی‌شده")
            }
        }
    }
}

@Composable
private fun AttentionRow(icon: ImageVector, title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(25.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(detail, color = MoalemYarColors.Ivory, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SmartAssistantSection() {
    EmeraldGoldSection(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Gold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(29.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("دستیار هوشمند معلم", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("برای طراحی تمرین، کاربرگ یا فعالیت کلاسی ایده بگیرید.", color = MoalemYarColors.OnDark, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MoalemYarColors.Gold)
        }
    }
}

@Composable
private fun SchoolCalendarSection() {
    IvoryGradientCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EmeraldIconBadge(modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MoalemYarColors.IvoryLight, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("تقویم آموزشی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                Text("مناسبت‌ها، جلسات و برنامه‌های مدرسه", color = MoalemYarColors.MutedInk, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MoalemYarColors.Emerald)
        }
    }
}

@Composable
private fun FooterMotto() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MoalemYarColors.Gold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(8.dp))
        Text("معلم خوب، آینده را می‌سازد", color = MoalemYarColors.Ivory, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MoalemYarColors.Emerald),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = MoalemYarColors.Ivory, style = MaterialTheme.typography.bodySmall)
        }
    }
}
