package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AppLockMode
import ir.moalemyar.app.data.local.CommunicationLogItem
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalSearchResult
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.StudentGuardianRecord
import ir.moalemyar.app.ui.theme.AppColorTheme
import ir.moalemyar.app.ui.theme.CardColorTheme
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

internal data class LocalAppStats(
    val classesCount: Int,
    val studentsCount: Int,
    val examsAndPlansCount: Int,
    val dbSizeKb: Long,
    val versionName: String
)

internal fun LazyListScope.moreSearchTabItems(
    query: String,
    sectionFilter: String,
    results: List<LocalSearchResult>,
    onQueryChange: (String) -> Unit,
    onSectionFilterChange: (String) -> Unit
) {
    item {
        ModernSearchField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "جستجو در دانش‌آموز، آزمون، بانک سؤال، طرح درس، مالی...",
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (query.trim().length < 2) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("جستجوی سراسری در تمام داده‌های آفلاین", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text(
                        "حداقل ۲ حرف وارد کنید تا میان دانش‌آموزان، تکالیف، آزمون‌ها، بانک سؤال، روان‌خوانی، طرح درس، یادداشت‌ها، رویدادها، اولیا و صندوق جستجو شود.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    } else if (results.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "نتیجه‌ای پیدا نشد",
                description = "عبارتی مشابه «${query.trim()}» در اطلاعات ذخیره‌شده روی دستگاه ثبت نشده است.",
                actionLabel = "پاک کردن جستجو",
                onAction = { onQueryChange("") },
                testTag = "more_search_empty_clear"
            )
        }
    } else {
        val groupedCounts = results.groupingBy { it.section }.eachCount()
        val sections = listOf("همه") + groupedCounts.keys.toList()
        val activeSection = if (sectionFilter in sections) sectionFilter else "همه"
        val chipLabels = sections.map { sec ->
            if (sec == "همه") "همه (${results.size})"
            else "$sec (${groupedCounts[sec] ?: 0})"
        }
        val selectedLabel = if (activeSection == "همه") "همه (${results.size})"
        else "$activeSection (${groupedCounts[activeSection] ?: 0})"

        item {
            ModernFilterChipRow(
                options = chipLabels,
                selected = selectedLabel,
                onSelect = { picked ->
                    val rawSection = picked.substringBeforeLast(" (").trim()
                    onSectionFilterChange(if (rawSection == "همه") "همه" else rawSection)
                }
            )
        }

        val filteredResults = if (activeSection == "همه") results else results.filter { it.section == activeSection }
        items(filteredResults, key = { "${it.section}_${it.recordId}_${it.title.hashCode()}" }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title.toPersianDigits(), color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MoalemYarColors.Emerald).padding(horizontal = 8.dp, vertical = 3.dp)) {
                            Text(item.section, color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (item.detail.isNotBlank()) Text(item.detail.toPersianDigits(), color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                }
            }
        }
    }
}

internal fun LazyListScope.moreSecurityAndBackupItems(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    appTheme: AppColorTheme,
    onOpenAppThemePicker: () -> Unit,
    cardTheme: CardColorTheme,
    onOpenCardThemePicker: () -> Unit,
    lockMode: AppLockMode,
    lastBackupShamsi: String,
    hasDemoClass: Boolean,
    localStats: LocalAppStats,
    onOpenLockSetup: () -> Unit,
    onOpenBackupDialog: () -> Unit,
    onScheduleWeeklyBackupReminder: () -> Unit,
    onLoadDemoSample: () -> Unit,
    onRemoveDemoSample: () -> Unit,
    onRequestFactoryReset: () -> Unit,
    onOpenDocumentVault: () -> Unit = {},
    onOpenDocumentBranding: () -> Unit = {}
) {
    val lockIcon = when (lockMode) {
        AppLockMode.PIN -> Icons.Default.Pin
        AppLockMode.PATTERN -> Icons.Default.GridOn
        AppLockMode.BIOMETRIC -> Icons.Default.Fingerprint
        AppLockMode.NONE -> Icons.Default.LockOpen
    }
    val lockActive = lockMode != AppLockMode.NONE

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoalemYarGradients.darkSurface)
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MoalemYarColors.Emerald)
                                .border(1.dp, MoalemYarColors.Gold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("مرکز تنظیمات و امنیت", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                            Text("مدیریت قفل سه‌حالته، ظاهر و پشتیبان محلی", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 11.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (lockActive) MoalemYarColors.Gold else MoalemYarColors.Forest)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (lockActive) lockMode.persianLabel else "بدون قفل",
                            color = if (lockActive) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSummaryPill(
                        label = "قفل فعلی",
                        value = lockMode.persianLabel,
                        modifier = Modifier.weight(1f)
                    )
                    SettingsSummaryPill(
                        label = "آخرین پشتیبان",
                        value = if (lastBackupShamsi.isBlank()) "ثبت نشده" else lastBackupShamsi.toPersianDigits(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // شبکه ۲×۲ تنظیمات اصلی (چیدمان افقی شیک به جای انباشتگی عمودی)
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsGridActionCard(
                    title = "قفل برنامه",
                    subtitle = if (lockActive) "حالت: ${lockMode.persianLabel}" else "الگو • پین • اثر انگشت",
                    icon = lockIcon,
                    accentColor = if (lockActive) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep,
                    badgeText = if (lockActive) "تغییر" else "تنظیم",
                    onClick = onOpenLockSetup,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("settings_lock_tile")
                )

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 112.dp)
                        .clickable(role = Role.Switch) { onToggleDarkTheme(!isDarkTheme) }
                        .testTag("more_dark_theme_switch"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 34.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.ForestDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            }
                            Switch(
                                checked = isDarkTheme,
                                onCheckedChange = null
                            )
                        }
                        Text(
                            "حالت شب",
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (isDarkTheme) "پوسته تیره فعال است" else "پوسته روشن فعال است",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsGridActionCard(
                    title = "پشتیبان رمزنگاری",
                    subtitle = if (lastBackupShamsi.isBlank()) "تهیه و بازیابی آفلاین" else "ثبت: ${lastBackupShamsi.toPersianDigits()}",
                    icon = Icons.Default.CloudDone,
                    accentColor = MoalemYarColors.Emerald,
                    badgeText = "مدیریت",
                    onClick = onOpenBackupDialog,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("settings_backup_tile")
                )

                SettingsGridActionCard(
                    title = "یادآور بکاپ",
                    subtitle = "اعلان خودکار هفتگی",
                    icon = Icons.Default.NotificationsActive,
                    accentColor = MoalemYarColors.GoldDeep,
                    badgeText = "تنظیم",
                    onClick = onScheduleWeeklyBackupReminder,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("settings_backup_reminder_tile")
                )
            }
        }
    }

    // کارت مستقل گاوصندوق اسناد با قفل و رمزنگاری مجزا
    item {
        IndependentSettingsCard(
            icon = Icons.Default.Security,
            title = "گاوصندوق اسناد محرمانه",
            subtitle = "کاملاً مستقل از قفل برنامه • رمزنگاری AES-256-GCM • آفلاین",
            onClick = onOpenDocumentVault,
            testTag = "settings_document_vault_btn",
            accentColor = MoalemYarColors.ForestDeep
        )
    }

    // کارت تنظیمات هویت، سربرگ و قالب شخصی اسناد PDF
    item {
        IndependentSettingsCard(
            icon = Icons.Default.Palette,
            title = "هویت، سربرگ و قالب اسناد PDF",
            subtitle = "نام آموزشگاه، لوگو، امضا، پانویس، متن کارنامه و لوح تقدیر و قالب‌های شخصی",
            onClick = onOpenDocumentBranding,
            testTag = "settings_document_branding_btn",
            accentColor = MoalemYarColors.Emerald
        )
    }

    // کارت‌های مجزا و مستقل برای هر گزینه تنظیمات
    item {
        IndependentSettingsCard(
            icon = Icons.Default.ColorLens,
            title = "تم اصلی برنامه",
            subtitle = "تم فعال: ${appTheme.persianTitle}",
            onClick = onOpenAppThemePicker,
            testTag = "more_app_theme_btn",
            accentColor = appTheme.emerald,
            trailingPreview = {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .border(1.2.dp, appTheme.gold, RoundedCornerShape(7.dp))
                ) {
                    appTheme.swatchColors.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(width = 8.dp, height = 22.dp)
                                .background(swatch)
                        )
                    }
                }
            }
        )
    }

    item {
        IndependentSettingsCard(
            icon = Icons.Default.Palette,
            title = "رنگ کادرهای برنامه",
            subtitle = "تم انتخابی: ${cardTheme.persianTitle}",
            onClick = onOpenCardThemePicker,
            testTag = "more_card_theme_btn",
            trailingPreview = {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(cardTheme.previewSwatch)
                        .border(1.3.dp, MoalemYarColors.Gold, CircleShape)
                )
            }
        )
    }

    item {
        IndependentSettingsCard(
            icon = Icons.Default.School,
            title = "بارگذاری کلاس نمونه (دمو)",
            subtitle = "ایجاد یک کلاس آزمایشی برای تست سریع امکانات",
            onClick = onLoadDemoSample,
            testTag = "more_load_demo_btn"
        )
    }

    if (hasDemoClass) {
        item {
            IndependentSettingsCard(
                icon = Icons.Default.DeleteSweep,
                title = "حذف داده‌های کلاس نمونه (دمو)",
                subtitle = "پاک کردن کلاس آزمایشی بدون تغییر در کلاس‌های واقعی",
                onClick = onRemoveDemoSample,
                testTag = "more_remove_demo_btn",
                accentColor = Color(0xFFB45309),
                titleColor = Color(0xFF92400E)
            )
        }
    }

    item {
        IndependentSettingsCard(
            icon = Icons.Default.RestartAlt,
            title = "بازگشت به حالت خام و اولیه",
            subtitle = "پاک‌سازی کامل تمام اطلاعات، تنظیمات و شروع دوباره",
            onClick = onRequestFactoryReset,
            testTag = "more_factory_reset_btn",
            accentColor = Color(0xFFB3261E),
            titleColor = Color(0xFF9E2A2B)
        )
    }

    // آمار واقعی پایگاه داده در قالب شبکه‌ای مرتب
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(19.dp))
                        Text("حریم خصوصی و آمار محلی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MoalemYarColors.Emerald.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "نسخه ${localStats.versionName.toPersianDigits()} • آفلاین",
                            color = MoalemYarColors.Emerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("کلاس‌ها", "${localStats.classesCount.toPersianDigits()} کلاس", Modifier.weight(1f))
                    MiniStatTile("دانش‌آموزان", "${localStats.studentsCount.toPersianDigits()} نفر", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStatTile("سوابق آموزشی", "${localStats.examsAndPlansCount.toPersianDigits()} مورد", Modifier.weight(1f))
                    MiniStatTile("حجم پایگاه داده", "${localStats.dbSizeKb.toString().toPersianDigits()} کیلوبایت", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SettingsSummaryPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.78f))
            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 10.sp)
        Text(value, color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SettingsGridActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 112.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MoalemYarColors.Cream)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(badgeText, color = MoalemYarColors.ForestDeep, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = MoalemYarColors.MutedInk, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun IndependentSettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    accentColor: Color = MoalemYarColors.Emerald,
    titleColor: Color = MoalemYarColors.ForestDeep,
    trailingPreview: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Text(subtitle, color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
            }
            trailingPreview?.invoke()
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MoalemYarColors.MutedInk, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MoalemYarColors.Cream)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = MoalemYarColors.MutedInk, fontSize = 10.sp)
        Text(value, color = MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun CommunicationLogDialog(
    existing: CommunicationLogItem?,
    students: List<LocalStudent>,
    guardiansForStudent: (Long) -> List<StudentGuardianRecord> = { emptyList() },
    defaultDateShamsi: String,
    onDismiss: () -> Unit,
    onSave: (
        studentId: Long?,
        guardianId: Long?,
        contactName: String,
        method: String,
        subject: String,
        details: String,
        agreement: String,
        happenedDateShamsi: String,
        followUp: String,
        status: String
    ) -> Unit
) {
    val normalizedInitMethod = when (existing?.method) {
        "phone" -> "phone"
        "message", "پیامک/پیام‌رسان" -> "message"
        else -> "in_person"
    }
    val initialStudent = if (existing == null) students.firstOrNull() else students.firstOrNull { it.id == existing.studentId }
    var selectedStudentId by remember(existing) {
        mutableStateOf(if (existing == null) initialStudent?.id else existing.studentId)
    }
    var selectedGuardianId by remember(existing) { mutableStateOf(existing?.guardianId) }
    val guardians = remember(selectedStudentId) {
        selectedStudentId?.let { guardiansForStudent(it) }.orEmpty()
    }
    var contactName by remember(existing) {
        mutableStateOf(
            if (existing != null) existing.contactName
            else initialStudent?.parentName.orEmpty()
        )
    }
    var method by remember(existing) { mutableStateOf(normalizedInitMethod) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var details by remember(existing) { mutableStateOf(existing?.details.orEmpty()) }
    var agreement by remember(existing) { mutableStateOf(existing?.agreement.orEmpty()) }
    var happenedDate by remember(existing) {
        mutableStateOf(existing?.happenedDateShamsi?.ifBlank { defaultDateShamsi } ?: defaultDateShamsi)
    }
    var followUp by remember(existing) { mutableStateOf(existing?.followUpDateShamsi.orEmpty()) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "logged") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت ارتباط با اولیا" else "ویرایش ارتباط", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("مخاطب / دانش‌آموز:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    val generalPicked = selectedStudentId == null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (generalPicked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                            .border(
                                width = if (generalPicked) 1.1.dp else 0.7.dp,
                                color = if (generalPicked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedStudentId = null
                                selectedGuardianId = null
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ارتباط عمومی / بدون دانش‌آموز",
                            color = if (generalPicked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                            fontSize = 11.sp,
                            fontWeight = if (generalPicked) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (students.isNotEmpty()) {
                        students.chunked(3).forEach { rowStudents ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowStudents.forEach { stu ->
                                    val picked = selectedStudentId == stu.id
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                            .border(
                                                width = if (picked) 1.1.dp else 0.7.dp,
                                                color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                selectedStudentId = stu.id
                                                val stuGuardians = guardiansForStudent(stu.id)
                                                val primary = stuGuardians.firstOrNull { it.isPrimary } ?: stuGuardians.firstOrNull()
                                                selectedGuardianId = primary?.id
                                                if (primary != null) {
                                                    contactName = "${primary.fullName} (${primary.relationship})"
                                                } else if (stu.parentName.isNotBlank()) {
                                                    contactName = stu.parentName
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${stu.firstName} ${stu.lastName}",
                                            color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                            fontSize = 11.sp,
                                            fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (rowStudents.size < 3) {
                                    repeat(3 - rowStudents.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                if (guardians.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("انتخاب ولی ثبت‌شده در پرونده:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            guardians.forEach { g ->
                                val picked = selectedGuardianId == g.id
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                        .border(
                                            width = 0.8.dp,
                                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            selectedGuardianId = g.id
                                            contactName = "${g.fullName} (${g.relationship})"
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (g.isPrimary) "${g.fullName} (${g.relationship}) • اصلی" else "${g.fullName} (${g.relationship})",
                                        color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 11.sp,
                                        fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                ModernSubSegmentedToggle(
                    listOf("حضوری", "تلفنی", "پیام"),
                    when (method) { "phone" -> 1; "message" -> 2; else -> 0 }
                ) {
                    method = when (it) { 1 -> "phone"; 2 -> "message"; else -> "in_person" }
                }
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it; errorMsg = null },
                    label = "موضوع گفتگو یا پیگیری",
                    options = FieldPresetOptions.communicationSubjectPresets,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth().testTag("comm_subject_input")
                )
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("نام ولی / مخاطب") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDateQuickInput(
                    value = happenedDate,
                    onValueChange = { happenedDate = it; errorMsg = null },
                    label = "تاریخ ارتباط",
                    todayShamsi = defaultDateShamsi,
                    showFuturePresets = false
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("خلاصه گفتگو") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = agreement,
                    onValueChange = { agreement = it },
                    label = { Text("توافق‌نامه / مصوبه جلسه (اختیاری)") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        PersianDateQuickInput(
                            value = followUp,
                            onValueChange = { followUp = it; errorMsg = null },
                            label = "تاریخ پیگیری (اختیاری)",
                            todayShamsi = defaultDateShamsi,
                            showFuturePresets = true
                        )
                    }
                    if (followUp.isNotBlank()) {
                        IconButton(onClick = { followUp = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "پاک کردن تاریخ پیگیری",
                                tint = MoalemYarColors.GoldLight
                            )
                        }
                    }
                }
                ModernSubSegmentedToggle(
                    listOf("ثبت‌شده", "نیازمند پیگیری", "انجام‌شده"),
                    when (status) { "follow_up" -> 1; "resolved" -> 2; else -> 0 }
                ) {
                    status = when (it) { 1 -> "follow_up"; 2 -> "resolved"; else -> "logged" }
                }
                errorMsg?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (normHappened, happenedErr) = validateAndNormalizePersianDate(happenedDate, allowBlank = true)
                    val (normFollow, dateErr) = validateAndNormalizePersianDate(followUp, allowBlank = true)
                    when {
                        subject.isBlank() -> errorMsg = "لطفاً موضوع گفتگو یا پیگیری را وارد کنید."
                        normHappened == null || happenedErr != null -> errorMsg = happenedErr ?: "تاریخ ارتباط معتبر نیست."
                        normFollow == null || dateErr != null -> errorMsg = dateErr ?: "تاریخ پیگیری معتبر نیست."
                        else -> onSave(
                            selectedStudentId,
                            selectedGuardianId,
                            contactName.trim(),
                            method,
                            subject.trim(),
                            details.trim(),
                            agreement.trim(),
                            normHappened,
                            normFollow,
                            status
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.testTag("comm_save_btn")
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}
