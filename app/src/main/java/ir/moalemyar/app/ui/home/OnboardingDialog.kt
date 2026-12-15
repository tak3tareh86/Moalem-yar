package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.theme.MoalemYarColors

@Composable
fun MoalemYarOnboardingDialog(
    onStartWithDemo: () -> Unit,
    onStartEmpty: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "معلم‌یار آفلاین",
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "خوش آمدید به معلم‌یار",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "دستیار حرفه‌ای و ۱۰۰٪ آفلاین آموزگار ابتدایی",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                        fontSize = 11.5.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OnboardingFeatureCard(
                    icon = Icons.Default.Class,
                    title = "۱. کلاس من، حضوروغیاب و چیدمان صندلی‌ها",
                    description = "ثبت سریع حضور، غیبت، تأخیر، ورود فایل CSV/اکسل دانش‌آموزان، گروه‌بندی، ستاره‌های تشویقی و قرعه‌کشی چیدمان کلاس."
                )
                OnboardingFeatureCard(
                    icon = Icons.Default.MenuBook,
                    title = "۲. آموزش، آزمون با پاسخ‌نامه و روان‌خوانی",
                    description = "طراحی آزمون با خروجی و اشتراک‌گذاری PDF همراه با پاسخ‌نامه مجزا، ثبت نتایج، طرح درس، تکالیف و زمان‌سنج روان‌خوانی."
                )
                OnboardingFeatureCard(
                    icon = Icons.Default.CalendarMonth,
                    title = "۳. کارنامه رسمی، تقویم شمسی و پشتیبان‌گیری",
                    description = "صدور کارنامه توصیفی نوبت اول/دوم و دفتر حضور ماهانه PDF و CSV، تقویم ماهانه شمسی و پشتیبان‌گیری امن بدون نیاز به اینترنت."
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartWithDemo,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_demo_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Gold,
                        contentColor = MoalemYarColors.ForestDeep
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "ساخت کلاس نمونه (دمو) و شروع",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                OutlinedButton(
                    onClick = onStartEmpty,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_empty_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MoalemYarColors.Gold.copy(alpha = 0.65f)
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MoalemYarColors.Ivory
                    )
                ) {
                    Text(
                        text = "شروع با فضای خالی",
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }
        }
    )
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.72f))
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MoalemYarColors.Emerald),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                color = MoalemYarColors.GoldLight,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = Color(0xFFF5EAD0),
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}
