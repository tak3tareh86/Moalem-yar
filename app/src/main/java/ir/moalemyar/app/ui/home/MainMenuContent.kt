package ir.moalemyar.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.MoreHoriz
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
import androidx.compose.ui.platform.LocalContext
import android.icu.util.Calendar
import android.icu.util.ULocale
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.R
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients

/**
 * کلاس‌ها و آمار از پایگاه داده محلی برنامه خوانده می‌شوند.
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
        title = "جعبه‌ابزار معلم",
        subtitle = "ابزارهای کاربردی برای کارهای روزمره و مدیریت فعالیت‌ها",
        icon = Icons.Default.Build,
        groups = listOf(
            "محاسبات و زمان" to listOf(
                MenuOption("ماشین‌حساب معلم", "محاسبات سریع و روزمره", R.drawable.guide),
                MenuOption("محاسبه درصد و نمره", "محاسبه درصد، میانگین و تبدیل نمره", R.drawable.reports),
                MenuOption("محاسبه تاریخ و روزها", "فاصله تاریخ‌ها و شمارش روزها", R.drawable.calendar),
                MenuOption("زمان‌سنج و کرنومتر", "مدیریت زمان فعالیت‌ها و زنگ کلاس", R.drawable.calendar)
            ),
            "ابزارهای تعاملی کلاس" to listOf(
                MenuOption("گروه‌بندی تصادفی", "تقسیم دانش‌آموزان به گروه‌های متعادل", R.drawable.students),
                MenuOption("انتخاب تصادفی دانش‌آموز", "انتخاب منصفانه برای مشارکت کلاسی", R.drawable.students),
                MenuOption("قرعه‌کشی و نوبت‌دهی", "تعیین نوبت و انتخاب تصادفی", R.drawable.attendance),
                MenuOption("گردونه فعالیت", "انتخاب بازی و فعالیت کلاسی", R.drawable.assignments)
            ),
            "ابزارهای فایل و محتوا" to listOf(
                MenuOption("تبدیل عکس به PDF", "ساخت سند PDF از تصاویر", R.drawable.learning_resources),
                MenuOption("مدیریت PDF", "ادغام و مرتب‌سازی صفحات فایل", R.drawable.learning_resources),
                MenuOption("ساخت QR Code", "تولید کد برای لینک و منابع", R.drawable.guide),
                MenuOption("ساخت جدول و فرم", "آماده‌سازی فرم‌ها و جدول‌های ساده", R.drawable.lesson_plan)
            ),
            "ابزارهای شخصی معلم" to listOf(
                MenuOption("یادداشت سریع", "ثبت نکته‌های کوتاه و فوری", R.drawable.profile),
                MenuOption("فهرست کارهای روزانه", "سامان‌دهی کارهای شخصی معلم", R.drawable.assignments),
                MenuOption("مدیریت فایل‌های پرکاربرد", "دسترسی سریع به فایل‌های منتخب", R.drawable.learning_resources),
                MenuOption("یادآور کارهای معلم", "یادآوری کارها و پیگیری‌های شخصی", R.drawable.notifications)
            )
        )
    ),
    MenuPage(
        title = "بیشتر",
        subtitle = "مرکز ارتباطات، پیگیری‌ها و گزارش‌های برنامه",
        icon = Icons.Default.MoreHoriz,
        groups = listOf(
            "گزارش‌ها و تحلیل" to listOf(
                MenuOption("گزارش حضور و غیاب", "مرور وضعیت حضور دانش‌آموزان", R.drawable.attendance),
                MenuOption("گزارش تکالیف", "پیگیری وضعیت انجام و بررسی تکالیف", R.drawable.assignments),
                MenuOption("گزارش ارزشیابی", "جمع‌بندی نتایج ارزشیابی‌ها", R.drawable.evaluation),
                MenuOption("عملکرد دانش‌آموزان", "مرور وضعیت آموزشی هر دانش‌آموز", R.drawable.students),
                MenuOption("پیشرفت کلاس", "نمای کلی روند آموزشی کلاس", R.drawable.reports)
            )
        )
    )
)

private val learningFeatures = listOf(
    MenuOption("طرح درس", "از هدف آموزشی تا برنامه جلسه", R.drawable.lesson_plan),
    MenuOption("منابع آموزشی", "محتوای کمک‌آموزشی و ابزار تدریس", R.drawable.learning_resources),
    MenuOption("تکالیف و تمرین", "طراحی فعالیت و پیگیری یادگیری", R.drawable.assignments),
    MenuOption("آزمون و پرسش", "سنجش آموخته‌ها و طراحی سؤال", R.drawable.exams),
    MenuOption("ارزشیابی توصیفی", "ثبت بازخورد و مسیر رشد دانش‌آموز", R.drawable.evaluation),
    MenuOption("کلاس تعاملی", "فعالیت گروهی و افزایش مشارکت یادگیرندگان", R.drawable.parent_communication),
    MenuOption("بازی‌وارسازی آموزشی", "چالش‌ها و امتیازهای انگیزشی یادگیری", R.drawable.attendance),
    MenuOption("نقشه پیشرفت یادگیری", "نمایش مسیر رشد و نقاط نیازمند تقویت", R.drawable.reports),
    MenuOption("کارگاه تولید محتوا", "طراحی کاربرگ، تمرین و محتوای تدریس", R.drawable.learning_resources),
    MenuOption("دستیار هوشمند آموزشی", "پیشنهاد فعالیت و پشتیبانی در طراحی آموزش", R.drawable.smart_assistant)
)

@Composable
private fun EducationLearningDashboard() {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.lesson_plan),
                    contentDescription = null,
                    modifier = Modifier.size(104.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "استودیوی آموزش",
                        color = MoalemYarColors.GoldLight,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "از ایده تا یادگیری",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "همه ابزارهای طراحی، تدریس و سنجش در یک فضای یکپارچه.",
                        color = MoalemYarColors.Ivory,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "چرخه هوشمند آموزش",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LearningStageCard("۱", "برنامه‌ریزی", "طرح درس", Modifier.weight(1f))
                LearningStageCard("۲", "یاددهی", "منابع و تمرین", Modifier.weight(1f))
                LearningStageCard("۳", "سنجش", "آزمون و بازخورد", Modifier.weight(1f))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "ابزارهای آموزشی",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            learningFeatures.chunked(2).forEachIndexed { index, rowFeatures ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowFeatures.forEach { feature ->
                        LearningFeatureCard(feature, Modifier.weight(1f))
                    }
                    if (rowFeatures.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }


    }
}

@Composable
private fun LearningStageCard(
    number: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(92.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Forest)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(9.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                number,
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                title,
                color = MoalemYarColors.OnDark,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                subtitle,
                color = MoalemYarColors.Ivory,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun LearningFeatureCard(
    feature: MenuOption,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(174.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(feature.iconRes),
                contentDescription = null,
                modifier = Modifier.size(66.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    feature.title,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    feature.description,
                    color = MoalemYarColors.MutedInk,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private val communicationFeatures = listOf(
    MenuOption("پرونده ارتباط با اولیا", "ثبت اطلاعات تماس و سوابق ارتباط حضوری یا خارج از برنامه", R.drawable.parent_communication),
    MenuOption("دفتر ثبت مکاتبات", "ثبت دستی خلاصه گفتگوها و مکاتبات انجام‌شده خارج از برنامه", R.drawable.notifications),
    MenuOption("متن و آرشیو اطلاعیه‌ها", "تهیه متن اطلاعیه و نگهداری نسخه محلی برای استفاده معلم", R.drawable.guide),
    MenuOption("جلسات و ملاقات‌ها", "برنامه‌ریزی محلی جلسه و ثبت صورت‌جلسه", R.drawable.calendar),
    MenuOption("درخواست‌ها و پیگیری‌ها", "ثبت دستی درخواست‌ها و مدیریت وضعیت پیگیری روی گوشی", R.drawable.profile),
    MenuOption("تقویم ارتباطات", "یادآوری محلی جلسه‌ها و پیگیری‌های معلم", R.drawable.calendar)
)

@Composable
private fun CommunicationFeatureCard(feature: MenuOption, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(116.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(feature.iconRes),
                contentDescription = feature.title,
                modifier = Modifier.size(58.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    feature.title,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    feature.description,
                    color = MoalemYarColors.MutedInk,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CommunicationDashboard() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.parent_communication),
                    contentDescription = null,
                    modifier = Modifier.size(92.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "مرکز ارتباطات",
                        color = MoalemYarColors.GoldLight,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "دفتر محلی سوابق ارتباط معلم با خانواده",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "سوابق و برنامه‌های ارتباطی را بدون نیاز به اینترنت روی گوشی نگهداری کنید.",
                        color = MoalemYarColors.Ivory,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(13.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "کاملاً آفلاین و محلی",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "اطلاعات فقط روی گوشی معلم ثبت می‌شود؛ این بخش هیچ پیامکی ارسال یا دریافت نمی‌کند و به اینترنت یا سرور متصل نیست.",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Image(
                    painter = painterResource(R.drawable.profile),
                    contentDescription = null,
                    modifier = Modifier.size(42.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(
                "نمای کلی ارتباطات",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CommunicationStatusCard("مکاتبات", "ثبت‌های محلی", R.drawable.notifications, Modifier.weight(1f))
                CommunicationStatusCard("پیگیری‌ها", "یادداشت‌های معلم", R.drawable.profile, Modifier.weight(1f))
                CommunicationStatusCard("جلسات", "برنامه محلی", R.drawable.calendar, Modifier.weight(1f))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "امکانات ارتباطی",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            communicationFeatures.chunked(2).forEach { featureRow ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    featureRow.forEach { feature ->
                        CommunicationFeatureCard(feature, Modifier.weight(1f))
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Forest)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(15.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "ابزارهای هوشمند ارتباطی",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "پرونده سوابق هر دانش‌آموز، پیش‌نویس متن اطلاعیه و پیام برای استفاده دستی، و یادآوری پیگیری‌ها؛ همه به‌صورت محلی و بدون ارسال یا دریافت پیام.",
                    color = MoalemYarColors.Ivory,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CommunicationStatusCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(9.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(34.dp)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    title,
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    subtitle,
                    color = MoalemYarColors.OnDark,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}


private val reportSections = listOf(
    MenuOption("گزارش حضور و غیاب", "مرور حضور، غیبت و تأخیر دانش‌آموزان", R.drawable.attendance),
    MenuOption("گزارش تکالیف و تمرین", "بررسی تکالیف ثبت‌شده و وضعیت انجام آن‌ها", R.drawable.assignments),
    MenuOption("گزارش ارزشیابی", "جمع‌بندی بازخوردها و نتایج ارزشیابی توصیفی", R.drawable.evaluation),
    MenuOption("عملکرد دانش‌آموز", "مشاهده روند آموزشی و سوابق یک دانش‌آموز", R.drawable.students),
    MenuOption("پیشرفت کلاس", "نمای کلی وضعیت آموزشی و تغییرات کلاس", R.drawable.reports),
    MenuOption("گزارش دوره‌ای", "تهیه گزارش در بازه زمانی انتخابی", R.drawable.calendar),
    MenuOption("پرونده جامع عملکرد", "نمای یکپارچه سوابق آموزشی هر دانش‌آموز", R.drawable.profile),
    MenuOption("خروجی و چاپ گزارش", "آماده‌سازی گزارش برای ذخیره PDF یا چاپ", R.drawable.learning_resources)
)

@Composable
private fun ReportsDashboard() {
    var selectedPeriod by remember { mutableStateOf("این ماه") }
    var periodMenuExpanded by remember { mutableStateOf(false) }
    var selectedReportGroup by remember { mutableStateOf("همه گزارش‌ها") }
    val reportGroups = listOf("همه گزارش‌ها", "کلاس", "دانش‌آموز", "ارزشیابی")

    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "مرکز تحلیل و گزارش‌گیری",
                color = MoalemYarColors.GoldLight,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "تصویری روشن از روند آموزش و عملکرد کلاس",
                color = MoalemYarColors.Ivory,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.reports),
                        contentDescription = null,
                        modifier = Modifier.size(76.dp)
                    )
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "داشبورد عملکرد آموزشی",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "گزارش‌های دقیق بر پایه اطلاعات ثبت‌شده",
                            color = MoalemYarColors.OnDark,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Box {
                    Card(
                        onClick = { periodMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.ExpandMore,
                                contentDescription = "انتخاب بازه گزارش",
                                tint = MoalemYarColors.GoldLight
                            )
                            Text(
                                "بازه گزارش: $selectedPeriod",
                                color = MoalemYarColors.OnDark,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = periodMenuExpanded,
                        onDismissRequest = { periodMenuExpanded = false }
                    ) {
                        listOf("این هفته", "این ماه", "این نیم‌سال", "کل سال تحصیلی").forEach { period ->
                            DropdownMenuItem(
                                text = { Text(period) },
                                onClick = {
                                    selectedPeriod = period
                                    periodMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(17.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(13.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.profile),
                    contentDescription = null,
                    modifier = Modifier.size(39.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "گزارش‌های محلی و آفلاین",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "گزارش‌ها فقط از داده‌های ذخیره‌شده روی گوشی تهیه می‌شوند؛ هیچ اطلاعاتی به سرور ارسال نمی‌شود.",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(
                "نمای کلی",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                ReportMetricCard("حضور", "—", R.drawable.attendance, Modifier.weight(1f))
                ReportMetricCard("تکالیف", "—", R.drawable.assignments, Modifier.weight(1f))
                ReportMetricCard("ارزشیابی", "—", R.drawable.evaluation, Modifier.weight(1f))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(
                "دسته گزارش‌ها",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(MoalemYarColors.Forest),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                reportGroups.forEach { group ->
                    Column(
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selectedReportGroup == group) MoalemYarColors.Emerald else Color.Transparent)
                            .clickable { selectedReportGroup = group }
                            .padding(vertical = 11.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            group,
                            color = if (selectedReportGroup == group) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                            fontWeight = if (selectedReportGroup == group) FontWeight.Bold else FontWeight.Medium,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(
                "گزارش‌های قابل تهیه",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            val visibleReports = when (selectedReportGroup) {
                "کلاس" -> reportSections.filter { it.title in listOf("گزارش حضور و غیاب", "گزارش تکالیف و تمرین", "پیشرفت کلاس") }
                "دانش‌آموز" -> reportSections.filter { it.title in listOf("عملکرد دانش‌آموز", "پرونده جامع عملکرد") }
                "ارزشیابی" -> reportSections.filter { it.title == "گزارش ارزشیابی" }
                else -> reportSections
            }
            visibleReports.forEach { report ->
                MenuOptionCard(report)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(15.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "آماده‌سازی گزارش‌های واقعی",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "پس از اتصال بخش‌های حضور و غیاب، تکالیف و ارزشیابی به داده‌های واقعی، آمارها و نمودارهای این داشبورد به‌صورت خودکار تکمیل می‌شوند.",
                    color = MoalemYarColors.MutedInk,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ReportMetricCard(
    title: String,
    value: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(31.dp)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    title,
                    color = MoalemYarColors.MutedInk,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    value,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}


private val reminderCategories = listOf(
    "شخصی" to R.drawable.profile,
    "آموزشی" to R.drawable.lesson_plan,
    "کلاسی" to R.drawable.students,
    "جلسات" to R.drawable.calendar,
    "اداری" to R.drawable.guide,
    "تکرارشونده" to R.drawable.notifications
)

@Composable
private fun ReminderDashboard() {
    var selectedTab by remember { mutableStateOf("همه") }
    val tabs = listOf("همه", "امروز", "آینده", "تکمیل‌شده")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.notifications),
                    contentDescription = null,
                    modifier = Modifier.size(88.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "مرکز مدیریت یادآورها",
                        color = MoalemYarColors.GoldLight,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "هیچ کاری را از قلم نیندازید",
                        color = MoalemYarColors.OnDark,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "برنامه‌ریزی و پیگیری کارهای آموزشی، شخصی و اداری",
                        color = MoalemYarColors.Ivory,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Emerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(13.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "کاملاً آفلاین و روی دستگاه",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "یادآورها برای استفاده شخصی معلم طراحی شده‌اند؛ اطلاعات در خود برنامه نگهداری می‌شوند و اعلان‌ها در صورت فعال‌سازی از قابلیت محلی گوشی استفاده خواهند کرد.",
                    color = MoalemYarColors.OnDark,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ReminderSummaryCard("امروز", "—", R.drawable.calendar, Modifier.weight(1f))
            ReminderSummaryCard("آینده", "—", R.drawable.notifications, Modifier.weight(1f))
            ReminderSummaryCard("تکمیل‌شده", "—", R.drawable.evaluation, Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MoalemYarColors.Forest),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            tabs.forEach { tab ->
                Column(
                    modifier = Modifier.weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selectedTab == tab) MoalemYarColors.Emerald else Color.Transparent)
                        .clickable { selectedTab = tab }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        tab,
                        color = if (selectedTab == tab) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                        fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "دسته‌بندی یادآورها",
                modifier = Modifier.fillMaxWidth(),
                color = MoalemYarColors.GoldLight,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            reminderCategories.chunked(2).forEach { categoryRow ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    categoryRow.forEach { (title, iconRes) ->
                        Card(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    title,
                                    color = MoalemYarColors.ForestDeep,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.calendar),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    if (selectedTab == "همه") "هنوز یادآوری ثبت نشده است" else "یادآوری‌ای در این بخش وجود ندارد",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "پس از راه‌اندازی ثبت یادآورها، موارد شما در این قسمت نمایش داده می‌شوند.",
                    color = MoalemYarColors.MutedInk,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ReminderSummaryCard(
    title: String,
    value: String,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Forest)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    title,
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    value,
                    color = MoalemYarColors.OnDark,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

private fun newPersianCalendar(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

@Composable
fun MainMenuContent(
    menuIndex: Int,
    modifier: Modifier = Modifier,
    classOptions: List<ClassDashboardItem> = emptyList()
) {
    val page = menuPages.getOrNull(menuIndex - 1) ?: menuPages.first()
    val context = LocalContext.current
    val teacherRepository = remember { LocalTeacherRepository(context) }
    val localClassOptions = remember(menuIndex) {
        val calendar = newPersianCalendar()
        val today = calendar.get(Calendar.YEAR).toString() + "/" +
            (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0') + "/" +
            calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        teacherRepository.getClasses().map { localClass ->
            val students = teacherRepository.getStudents(localClass.id)
            val attendance = teacherRepository.getAttendanceCounts(localClass.id, today)
            ClassDashboardItem(
                id = localClass.id.toString(), title = localClass.title, grade = localClass.grade,
                schoolYear = localClass.schoolYear, studentCount = students.size,
                presentCount = attendance.first, absentCount = attendance.second,
                pendingFiles = teacherRepository.getIncompleteProfileCount(localClass.id)
            )
        }
    }
    val availableClasses = classOptions.ifEmpty { localClassOptions }
    var selectedClass by remember(availableClasses) {
        mutableStateOf(availableClasses.firstOrNull())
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
                    if (menuIndex == 5) "یادآورها" else page.title,
                    color = MoalemYarColors.GoldLight,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (menuIndex == 5) "مدیریت منظم کارها و برنامه‌های معلم" else page.subtitle,
                    color = MoalemYarColors.Ivory,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (menuIndex == 1) {
            item {
                ClassDashboardHeader(
                    classes = availableClasses,
                    selectedClass = selectedClass,
                    onClassSelected = { selectedClass = it }
                )
            }
            item {
                ClassStatistics(selectedClass)
            }
        }

        when (menuIndex) {
            2 -> item { EducationLearningDashboard() }
            5 -> item { ReminderDashboard() }
            else -> {
                if (menuIndex == 4) {
                    item { CommunicationDashboard() }
                    item { ReportsDashboard() }
                } else {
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
                }
            }
        }
        item { LocalWorkspaceScreen(menuIndex) }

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
