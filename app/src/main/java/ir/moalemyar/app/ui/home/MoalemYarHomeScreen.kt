package ir.moalemyar.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.icu.util.Calendar
import android.icu.util.ULocale
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.R
import ir.moalemyar.app.ui.components.EmeraldGoldSection
import ir.moalemyar.app.ui.components.EmeraldIconBadge
import ir.moalemyar.app.ui.components.IvoryGradientCard
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients

private fun newPersianCalendar(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private data class HomeAction(val title: String, val subtitle: String, val iconRes: Int)
private data class HomeStat(val title: String, val value: String, val detail: String, val iconRes: Int)

private val homeActions = listOf(
    HomeAction("دانش‌آموزان", "پرونده و فهرست کلاس", R.drawable.students),
    HomeAction("حضور و غیاب", "ثبت وضعیت روزانه", R.drawable.attendance),
    HomeAction("تکالیف و تمرین", "تعریف و پیگیری تکلیف", R.drawable.assignments),
    HomeAction("ارزشیابی توصیفی", "ثبت بازخورد آموزشی", R.drawable.evaluation),
    HomeAction("طرح درس", "برنامه‌ریزی تدریس", R.drawable.lesson_plan),
    HomeAction("آزمون و پرسش", "طراحی ارزیابی", R.drawable.exams),
    HomeAction("ارتباط با اولیا", "پیام‌ها و اطلاع‌رسانی", R.drawable.parent_communication),
    HomeAction("منابع آموزشی", "کاربرگ و محتوای درسی", R.drawable.learning_resources)
)

@Composable
fun MoalemYarHomeScreen() {
    var selectedMenu by remember { mutableIntStateOf(0) }
    Scaffold(
        containerColor = MoalemYarColors.ForestDeep,
        topBar = {
            if (selectedMenu != 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(MoalemYarGradients.background)
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    MenuFloatingHeader(menuIndex = selectedMenu)
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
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
                        R.drawable.home to "خانه",
                        R.drawable.students to "کلاس من",
                        R.drawable.lesson_plan to "آموزش",
                        R.drawable.guide to "ابزارها",
                        R.drawable.reports to "بیشتر",
                        R.drawable.notifications to "یادآورها"
                    ).forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selectedMenu == index,
                            onClick = { selectedMenu = index },
                            icon = { Image(painter = painterResource(item.first), contentDescription = item.second, modifier = Modifier.size(26.dp)) },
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
        if (selectedMenu == 0) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MoalemYarGradients.background)
                    .padding(scaffoldPadding),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item { HomeProfileStrip() }
                item { HomeBanner() }
                item { DailyOverview() }
                item { TodayScheduleSection() }
                item { QuickActionsSection() }
                item { AttentionSection() }
                item { SmartAssistantSection() }
                item { SchoolCalendarSection() }
                item { FooterMotto() }
            }
        } else {
            MainMenuContent(
                menuIndex = selectedMenu,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MoalemYarGradients.background)
                    .padding(scaffoldPadding)
            )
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
            .aspectRatio(1.95f)
            .clip(RoundedCornerShape(26.dp))
            .background(MoalemYarColors.ForestDeep)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.75f), RoundedCornerShape(26.dp)),
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun HomeProfileStrip() {
    val calendar = remember { newPersianCalendar() }
    val today = calendar.get(Calendar.YEAR).toString() + "/" +
        (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0') + "/" +
        calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.profile),
            contentDescription = "تصویر پروفایل معلم",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .shadow(7.dp, CircleShape)
                .clip(CircleShape)
                .background(MoalemYarColors.ForestDeep)
                .border(2.dp, MoalemYarColors.Gold, CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .shadow(6.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(MoalemYarColors.ForestDeep)
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.78f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                "نام و نام خانوادگی معلم",
                color = MoalemYarColors.GoldLight,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(today, color = MoalemYarColors.Ivory, style = MaterialTheme.typography.labelSmall)
            Text(
                "همراه هوشمند معلمان ابتدایی",
                color = MoalemYarColors.OnDark,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuFloatingHeader(menuIndex: Int) {
    val header = when (menuIndex) {
        1 -> Triple("کلاس من", "مدیریت کلاس و پرونده دانش‌آموزان", R.drawable.students)
        2 -> Triple("آموزش و یادگیری", "برنامه‌ریزی، تدریس و سنجش آموزشی", R.drawable.lesson_plan)
        3 -> Triple("جعبه‌ابزار معلم", "ابزارهای کاربردی و محاسبات روزانه", R.drawable.guide)
        4 -> Triple("بیشتر", "ارتباطات، پیگیری‌ها و گزارش‌های برنامه", R.drawable.reports)
        5 -> Triple("یادآورها", "مدیریت یادآوری‌ها و برنامه‌های معلم", R.drawable.notifications)
        else -> Triple("معلم‌یار", "همراه هوشمند معلمان ابتدایی", R.drawable.home)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(9.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(MoalemYarColors.ForestDeep)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(header.third),
            contentDescription = null,
            modifier = Modifier.size(42.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                header.first,
                color = MoalemYarColors.GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                header.second,
                color = MoalemYarColors.Ivory,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeaderIcon(iconRes: Int, description: String) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(MoalemYarColors.Emerald)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(27.dp)
        )
    }
}

@Composable
private fun DailyOverview() {
    val context = LocalContext.current
    val teacherRepository = remember { LocalTeacherRepository(context) }
    val featureRepository = remember { LocalFeatureRepository(context) }
    val classes = remember { teacherRepository.getClasses() }
    val students = classes.sumOf { teacherRepository.getStudents(it.id).size }
    val calendar = remember { newPersianCalendar() }
    val today = calendar.get(Calendar.YEAR).toString() + "/" +
        (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0') + "/" +
        calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    val attendance = classes.map { teacherRepository.getAttendanceCounts(it.id, today) }
    val present = attendance.sumOf { it.first }
    val absent = attendance.sumOf { it.second }
    val stats = listOf(
        HomeStat("دانش‌آموزان", students.toString(), classes.size.toString() + " کلاس ثبت‌شده", R.drawable.students),
        HomeStat("حضور امروز", present.toString(), absent.toString() + " نفر غایب", R.drawable.attendance),
        HomeStat("تکالیف", featureRepository.count("assignments").toString(), "تکلیف ثبت‌شده", R.drawable.assignments),
        HomeStat("ارزشیابی", featureRepository.count("evaluations").toString(), "ارزشیابی ثبت‌شده", R.drawable.evaluation)
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("خلاصه وضعیت امروز", "آمار بر اساس اطلاعات ثبت‌شده", Icons.Default.Assessment)
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.height(184.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false
        ) {
            items(stats) { stat ->
                IvoryGradientCard(modifier = Modifier.fillMaxWidth().height(88.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EmeraldIconBadge(modifier = Modifier.size(38.dp)) {
                            Image(painter = painterResource(stat.iconRes), contentDescription = null, modifier = Modifier.size(33.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stat.title, color = MoalemYarColors.MutedInk, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(stat.value, color = MoalemYarColors.ForestDeep, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(stat.detail, color = MoalemYarColors.MutedInk, fontSize = 9.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayScheduleSection() {
    val context = LocalContext.current
    val repository = remember { LocalTeacherRepository(context) }
    val classes = remember { repository.getClasses() }
    val weekday = remember { newPersianCalendar().get(Calendar.DAY_OF_WEEK) % 7 + 1 }
    val lessons = remember(classes, weekday) {
        classes.firstOrNull()?.let { repository.getWeeklyLessons(it.id, weekday) }.orEmpty()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("برنامه امروز", "برنامه هفتگی ثبت‌شده برای کلاس", Icons.Default.CalendarMonth)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MoalemYarGradients.ivoryCard)
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (lessons.isEmpty()) {
                Text("برای امروز برنامه‌ای ثبت نشده است.", color = MoalemYarColors.MutedInk)
            } else {
                lessons.forEach { lesson ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.ForestDeep)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(lesson.startTime.ifBlank { "زنگ " + lesson.period }, color = MoalemYarColors.IvoryLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(lesson.subject, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                            Text(lesson.endTime.ifBlank { "زنگ " + lesson.period }, color = MoalemYarColors.MutedInk, style = MaterialTheme.typography.bodySmall)
                        }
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
                            Image(painter = painterResource(action.iconRes), contentDescription = null, modifier = Modifier.size(40.dp))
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
    val context = LocalContext.current
    val repository = remember { LocalFeatureRepository(context) }
    val pendingAssignments = repository.count("assignments", "status = 'open'")
    val pendingTasks = repository.count("teacher_tasks", "completed = 0")
    val pendingReminders = repository.count("reminders", "completed = 0")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeading("نیازمند رسیدگی", "موارد ثبت‌شده و باز در برنامه", Icons.Default.PendingActions)
        EmeraldGoldSection(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (pendingAssignments + pendingTasks + pendingReminders == 0) {
                    Text("در حال حاضر مورد بازی برای پیگیری ثبت نشده است.", color = MoalemYarColors.OnDark)
                } else {
                    if (pendingAssignments > 0) AttentionRow(R.drawable.assignments, "$pendingAssignments تکلیف باز", "تکالیف ثبت‌شده و بررسی‌نشده")
                    if (pendingTasks > 0) AttentionRow(R.drawable.profile, "$pendingTasks کار روزانه باز", "فهرست کارهای شخصی معلم")
                    if (pendingReminders > 0) AttentionRow(R.drawable.notifications, "$pendingReminders یادآور فعال", "یادآورهای تکمیل‌نشده")
                }
            }
        }
    }
}

@Composable
private fun AttentionRow(iconRes: Int, title: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(34.dp))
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
                Image(painter = painterResource(R.drawable.smart_assistant), contentDescription = null, modifier = Modifier.size(46.dp))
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
                Image(painter = painterResource(R.drawable.calendar), contentDescription = null, modifier = Modifier.size(40.dp))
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
