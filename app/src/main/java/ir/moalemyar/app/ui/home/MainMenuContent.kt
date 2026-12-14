package ir.moalemyar.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.R
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients

/**
 * کلاس‌ها باید از منبع داده واقعی برنامه به این صفحه تزریق شوند.
 * در نسخه فعلی هنوز مدل/مخزن ثبت کلاس در پروژه وجود ندارد؛ بنابراین
 * صفحه به‌جای نمایش اطلاعات ساختگی، حالت خالی و آمار ناموجود را نشان می‌دهد.
 */
data class ClassDashboardItem(
    val id: String,
    val title: String,
    val grade: String,
    val schoolYear: String,
    val studentCount: Int,
    val presentCount: Int,
    val absentCount: Int,
    val pendingFiles: Int
)

private data class MenuOption(
    val title: String,
    val description: String,
    val iconRes: Int
)

private data class MenuPage(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val groups: List<Pair<String, List<MenuOption>>>
)

private val menuPages = listOf(
    MenuPage(
        title = "کلاس من",
        subtitle = "مدیریت کلاس و شناخت وضعیت دانش‌آموزان",
        icon = Icons.Default.Class,
        groups = listOf(
            "مدیریت دانش‌آموزان" to listOf(
                MenuOption("فهرست دانش‌آموزان", "مشاهده و مدیریت فهرست کلاس", R.drawable.students),
                MenuOption("پرونده دانش‌آموز", "اطلاعات و سوابق هر دانش‌آموز", R.drawable.profile)
            ),
            "مدیریت کلاس" to listOf(
                MenuOption("اطلاعات کلاس", "مشخصات و جزئیات کلاس", R.drawable.guide),
                MenuOption("حضور و غیاب", "ثبت و مرور وضعیت حضور روزانه", R.drawable.attendance)
            )
        )
    ),
    MenuPage(
        title = "آموزش و یادگیری",
        subtitle = "ابزارهای طراحی، اجرا و ارزیابی آموزش",
        icon = Icons.Default.MenuBook,
        groups = listOf(
            "برنامه‌ریزی و تدریس" to listOf(
                MenuOption("طرح درس", "طراحی و سامان‌دهی برنامه تدریس", R.drawable.lesson_plan),
                MenuOption("منابع آموزشی", "دسترسی به محتوای کمک‌آموزشی", R.drawable.learning_resources)
            ),
            "فعالیت‌ها و سنجش" to listOf(
                MenuOption("تکالیف و تمرین", "تعریف و پیگیری فعالیت‌های درسی", R.drawable.assignments),
                MenuOption("آزمون و پرسش", "آماده‌سازی ابزارهای سنجش", R.drawable.exams),
                MenuOption("ارزشیابی توصیفی", "ثبت بازخورد و ارزیابی یادگیری", R.drawable.evaluation)
            )
        )
    ),
    MenuPage(
        title = "ارتباطات",
        subtitle = "راه‌های ارتباط و هماهنگی با خانواده‌ها",
        icon = Icons.Default.FamilyRestroom,
        groups = listOf(
            "ارتباط با خانواده" to listOf(
                MenuOption("ارتباط با اولیا", "پیگیری ارتباطات دانش‌آموزان و خانواده‌ها", R.drawable.parent_communication),
                MenuOption("پیام‌ها", "سامان‌دهی پیام‌های ارسالی و دریافتی", R.drawable.notifications)
            ),
            "اطلاع‌رسانی و هماهنگی" to listOf(
                MenuOption("اطلاعیه‌ها", "اطلاع‌رسانی موضوعات مهم کلاس", R.drawable.guide),
                MenuOption("جلسات و پیگیری‌ها", "هماهنگی جلسه‌ها و موارد نیازمند پیگیری", R.drawable.calendar)
            )
        )
    ),
    MenuPage(
        title = "گزارش‌ها و تحلیل",
        subtitle = "مرور عملکرد کلاس و روند فعالیت‌های آموزشی",
        icon = Icons.Default.Assessment,
        groups = listOf(
            "گزارش‌های کلاسی" to listOf(
                MenuOption("گزارش حضور و غیاب", "مرور وضعیت حضور دانش‌آموزان", R.drawable.attendance),
                MenuOption("گزارش تکالیف", "پیگیری وضعیت انجام و بررسی تکالیف", R.drawable.assignments)
            ),
            "عملکرد آموزشی" to listOf(
                MenuOption("گزارش ارزشیابی", "جمع‌بندی نتایج ارزشیابی‌ها", R.drawable.evaluation),
                MenuOption("عملکرد دانش‌آموزان", "مرور وضعیت آموزشی هر دانش‌آموز", R.drawable.students),
                MenuOption("پیشرفت کلاس", "نمای کلی روند آموزشی کلاس", R.drawable.reports)
            )
        )
    )
)

@Composable
fun MainMenuContent(
    menuIndex: Int,
    modifier: Modifier = Modifier,
    classOptions: List<ClassDashboardItem> = emptyList()
) {
    val page = menuPages.getOrNull(menuIndex - 1) ?: menuPages.first()
    var selectedClass by remember(classOptions) {
        mutableStateOf(classOptions.firstOrNull())
    }

    LazyColumn(
        modifier = modifier.background(MoalemYarGradients.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    page.title,
                    color = MoalemYarColors.GoldLight,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    page.subtitle,
                    color = MoalemYarColors.Ivory,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (menuIndex == 1) {
            item {
                ClassDashboardHeader(
                    classes = classOptions,
                    selectedClass = selectedClass,
                    onClassSelected = { selectedClass = it }
                )
            }
            item {
                ClassStatistics(selectedClass)
            }
        }

        items(page.groups) { group ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    group.first,
                    color = MoalemYarColors.GoldLight,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                group.second.forEach { option ->
                    MenuOptionCard(option)
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                "برای دسترسی سریع، از منوهای پایین صفحه استفاده کنید.",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.Ivory,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ClassDashboardHeader(
    classes: List<ClassDashboardItem>,
    selectedClass: ClassDashboardItem?,
    onClassSelected: (ClassDashboardItem) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.students),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp)
                )
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "پنل مدیریت کلاس",
                        color = MoalemYarColors.GoldLight,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "کلاس من",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "مدیریت هوشمند دانش‌آموزان",
                        color = MoalemYarColors.Ivory,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Card(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald),
                    enabled = classes.isNotEmpty()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.ExpandMore,
                            contentDescription = "انتخاب کلاس",
                            tint = MoalemYarColors.GoldLight
                        )
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "انتخاب کلاس",
                                color = MoalemYarColors.Ivory,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                selectedClass?.title ?: "هنوز کلاسی ثبت نشده است",
                                color = MoalemYarColors.OnDark,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    classes.forEach { classItem ->
                        DropdownMenuItem(
                            text = { Text(classItem.title) },
                            onClick = {
                                onClassSelected(classItem)
                                expanded = false
                            },
                            trailingIcon = {
                                if (classItem.id == selectedClass?.id) {
                                    Icon(
                                        Icons.Default.Class,
                                        contentDescription = "کلاس انتخاب‌شده",
                                        tint = MoalemYarColors.Emerald
                                    )
                                }
                            }
                        )
                    }
                }
            }

            Text(
                selectedClass?.let { "سال تحصیلی ${it.schoolYear}  •  ${it.grade}" }
                    ?: "پس از ثبت کلاس، اطلاعات همان کلاس در این بخش نمایش داده می‌شود.",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.Ivory,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ClassStatistics(selectedClass: ClassDashboardItem?) {
    val stats = listOf(
        Triple("دانش‌آموزان", selectedClass?.studentCount?.toString() ?: "—", R.drawable.students),
        Triple("حاضرین امروز", selectedClass?.presentCount?.toString() ?: "—", R.drawable.attendance),
        Triple("غایبین", selectedClass?.absentCount?.toString() ?: "—", R.drawable.attendance),
        Triple("پرونده‌های نیازمند تکمیل", selectedClass?.pendingFiles?.toString() ?: "—", R.drawable.profile)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ClassStatCard(stats[0].first, stats[0].second, stats[0].third, Modifier.weight(1f))
            ClassStatCard(stats[1].first, stats[1].second, stats[1].third, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ClassStatCard(stats[2].first, stats[2].second, stats[2].third, Modifier.weight(1f))
            ClassStatCard(stats[3].first, stats[3].second, stats[3].third, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ClassStatCard(
    title: String,
    value: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(112.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(42.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    title,
                    color = MoalemYarColors.MutedInk,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    value,
                    color = MoalemYarColors.ForestDeep,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun MenuOptionCard(option: MenuOption) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(option.iconRes),
                contentDescription = null,
                modifier = Modifier.size(46.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    option.title,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    option.description,
                    color = MoalemYarColors.MutedInk,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(
                Icons.Default.ChevronLeft,
                contentDescription = null,
                tint = MoalemYarColors.Emerald
            )
        }
    }
}
