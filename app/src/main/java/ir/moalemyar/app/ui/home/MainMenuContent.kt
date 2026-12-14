package ir.moalemyar.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
fun MainMenuContent(menuIndex: Int, modifier: Modifier = Modifier) {
    val page = menuPages.getOrNull(menuIndex - 1) ?: menuPages.first()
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
