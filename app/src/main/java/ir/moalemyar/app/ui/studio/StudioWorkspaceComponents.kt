package ir.moalemyar.app.ui.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.moalemyar.app.data.local.StudioAssetRecord
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioContentCategory
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioTemplateRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class StudioMainTab(
    val index: Int,
    val label: String,
    val subtitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CREATE(0, "ساخت", "انتخاب نوع محتوا و شروع طراحی آفلاین", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    LIBRARY(1, "پروژه‌ها", "مدیریت، ویرایش و خروجی PDF پروژه‌های من", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    TEMPLATES(2, "قالب‌ها", "قالب‌های استاندارد و شخصی آماده استفاده", Icons.Filled.Style, Icons.Outlined.Style),
    ASSETS(3, "فایل‌ها", "تصاویر و اسناد PDF مرجع استودیو", Icons.Filled.PermMedia, Icons.Outlined.PermMedia)
}

internal data class StudioCategoryGroup(
    val title: String,
    val subtitle: String,
    val accent: Color,
    val categories: List<StudioContentCategory>
)

internal val studioCategoryGroups: List<StudioCategoryGroup> = listOf(
    StudioCategoryGroup(
        title = "کاربرگ و آزمون",
        subtitle = "تمرین، ارزیابی و ریاضی",
        accent = Color(0xFF1F7A61),
        categories = listOf(
            StudioContentCategory.WORKSHEET,
            StudioContentCategory.PRACTICE_SHEET,
            StudioContentCategory.MATH,
            StudioContentCategory.DICTATION
        )
    ),
    StudioCategoryGroup(
        title = "خواندن، نوشتن و مطالعه",
        subtitle = "سوادآموزی، فلش‌کارت و ارائه",
        accent = Color(0xFF2D6A7B),
        categories = listOf(
            StudioContentCategory.READING,
            StudioContentCategory.WRITING,
            StudioContentCategory.FLASHCARD,
            StudioContentCategory.LESSON_PRESENTATION
        )
    ),
    StudioCategoryGroup(
        title = "کلاس، بازی و فعالیت",
        subtitle = "تعامل، تقویت و محتوای آزاد",
        accent = Color(0xFF9C7222),
        categories = listOf(
            StudioContentCategory.CLASSROOM_ACTIVITY,
            StudioContentCategory.CLASSROOM_GAME,
            StudioContentCategory.STUDENT_PRACTICE,
            StudioContentCategory.CUSTOM_MATERIAL
        )
    ),
    StudioCategoryGroup(
        title = "طراحی، جداول و چاپ",
        subtitle = "پوستر، چک‌لیست و فرم چاپی",
        accent = Color(0xFF5D4E7A),
        categories = listOf(
            StudioContentCategory.POSTER,
            StudioContentCategory.TABLE_CHART,
            StudioContentCategory.CHECKLIST,
            StudioContentCategory.PRINTABLE_TEMPLATE
        )
    )
)

internal fun studioCategoryIcon(category: StudioContentCategory): ImageVector = when (category) {
    StudioContentCategory.WORKSHEET -> Icons.Default.Assignment
    StudioContentCategory.PRACTICE_SHEET -> Icons.Default.Description
    StudioContentCategory.MATH -> Icons.Default.Calculate
    StudioContentCategory.DICTATION -> Icons.Default.Spellcheck
    StudioContentCategory.READING -> Icons.AutoMirrored.Filled.MenuBook
    StudioContentCategory.WRITING -> Icons.Default.Draw
    StudioContentCategory.FLASHCARD -> Icons.Default.Style
    StudioContentCategory.LESSON_PRESENTATION -> Icons.Default.LibraryBooks
    StudioContentCategory.CLASSROOM_ACTIVITY -> Icons.Default.Groups
    StudioContentCategory.CLASSROOM_GAME -> Icons.Default.Extension
    StudioContentCategory.STUDENT_PRACTICE -> Icons.Default.AutoAwesome
    StudioContentCategory.CUSTOM_MATERIAL -> Icons.Default.Tune
    StudioContentCategory.POSTER -> Icons.Default.Brush
    StudioContentCategory.TABLE_CHART -> Icons.Default.TableChart
    StudioContentCategory.CHECKLIST -> Icons.Default.CheckBox
    StudioContentCategory.PRINTABLE_TEMPLATE -> Icons.Default.Print
}

internal fun studioEditorAccent(kind: StudioEditorKind): Color = when (kind) {
    StudioEditorKind.WORKSHEET -> Color(0xFF1F7A61)
    StudioEditorKind.MATH -> Color(0xFF19665B)
    StudioEditorKind.READING -> Color(0xFF2D6A7B)
    StudioEditorKind.DICTATION -> Color(0xFF2E5B7C)
    StudioEditorKind.FLASHCARD -> Color(0xFF9C7222)
    StudioEditorKind.POSTER -> Color(0xFF5D4E7A)
    StudioEditorKind.ACTIVITY -> Color(0xFF8C5D2B)
    StudioEditorKind.TABLE -> Color(0xFF3E635A)
}

internal fun studioEditorIcon(kind: StudioEditorKind): ImageVector = when (kind) {
    StudioEditorKind.WORKSHEET -> Icons.Default.Assignment
    StudioEditorKind.MATH -> Icons.Default.Calculate
    StudioEditorKind.READING -> Icons.AutoMirrored.Filled.MenuBook
    StudioEditorKind.DICTATION -> Icons.Default.Spellcheck
    StudioEditorKind.FLASHCARD -> Icons.Default.Style
    StudioEditorKind.POSTER -> Icons.Default.Brush
    StudioEditorKind.ACTIVITY -> Icons.Default.Extension
    StudioEditorKind.TABLE -> Icons.Default.TableChart
}

@Composable
internal fun StudioTopBar(
    currentTab: StudioMainTab,
    onClose: () -> Unit
) {
    Surface(
        color = MoalemYarColors.ForestDeep.copy(alpha = 0.94f),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MoalemYarColors.Emerald)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = currentTab.selectedIcon,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "استودیو محتوا • ${currentTab.label}",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentTab.subtitle,
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MoalemYarColors.Forest,
                    border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onClose)
                        .testTag("studio_close_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "خانه",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت به خانه",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.8.dp, color = MoalemYarColors.Gold.copy(alpha = 0.3f))
        }
    }
}

@Composable
internal fun StudioBottomNavigationBar(
    currentTab: StudioMainTab,
    projectsCount: Int,
    templatesCount: Int,
    assetsCount: Int,
    onSelect: (StudioMainTab) -> Unit
) {
    Surface(
        color = MoalemYarColors.ForestDeep,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.9.dp, color = MoalemYarColors.Gold.copy(alpha = 0.35f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioMainTab.entries.forEach { tab ->
                    val isSelected = tab == currentTab
                    val badgeCount = when (tab) {
                        StudioMainTab.CREATE -> 0
                        StudioMainTab.LIBRARY -> projectsCount
                        StudioMainTab.TEMPLATES -> templatesCount
                        StudioMainTab.ASSETS -> assetsCount
                    }
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) MoalemYarColors.Gold.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = spring(stiffness = 500f),
                        label = "studio_nav_pill"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.68f),
                        animationSpec = spring(stiffness = 500f),
                        label = "studio_nav_fg"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(tab) }
                            .padding(vertical = 4.dp)
                            .testTag("studio_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .width(52.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(pillColor)
                                    .border(
                                        width = if (isSelected) 0.9.dp else 0.dp,
                                        color = if (isSelected) MoalemYarColors.Gold.copy(alpha = 0.65f) else Color.Transparent,
                                        shape = RoundedCornerShape(15.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-3).dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Emerald)
                                        .border(1.dp, MoalemYarColors.ForestDeep, CircleShape)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (badgeCount > 99) "۹۹+" else badgeCount.toPersianDigits(),
                                        color = if (isSelected) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Text(
                            text = tab.label,
                            color = contentColor,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioCategoryGridCard(
    category: StudioContentCategory,
    accent: Color,
    templateCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("studio_cat_${category.code}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = studioCategoryIcon(category),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (templateCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MoalemYarColors.Gold.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${templateCount.toPersianDigits()} قالب",
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = category.persianTitle,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = category.shortDescription,
                    color = MoalemYarColors.MutedInk,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun StudioTemplateModernCard(
    template: StudioTemplateRecord,
    onPreview: () -> Unit,
    onUse: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onEditMetadata: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null,
    onExportJson: (() -> Unit)? = null,
    onDelete: (() -> Unit)?
) {
    val accent = runCatching { Color(android.graphics.Color.parseColor(template.pageSettings.visualTheme.primaryHex)) }
        .getOrElse { studioEditorAccent(template.editorKind) }
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
        ) {
            // نوار رنگی ظریف بالای کارت بر اساس نوع ابزار
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // ردیف اصلی: پیش‌نمایش مینیاتوری زنده A4 در کنار عنوان، توضیح و برچسب‌ها
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    StudioTemplateMiniPreview(
                        template = template,
                        accent = accent,
                        modifier = Modifier.clickable(onClick = onPreview)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = template.title,
                                    color = MoalemYarColors.ForestDeep,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = template.category.persianTitle,
                                    color = accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (template.isBuiltIn) MoalemYarColors.Emerald else MoalemYarColors.Gold)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (template.isBuiltIn) "پیش‌فرض" else "شخصی",
                                    color = if (template.isBuiltIn) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (template.description.isNotBlank()) {
                            Text(
                                text = template.description,
                                color = MoalemYarColors.Ink.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // برچسب‌های مشخصات قالب (بدون تکرار عنوان دسته‌بندی)
                        val formattedGrade = template.gradeHint.trim().let { g ->
                            if (g in setOf("اول", "دوم", "سوم", "چهارم", "پنجم", "ششم")) "پایه $g" else g
                        }
                        val tags = buildList {
                            if (formattedGrade.isNotBlank()) add(formattedGrade)
                            if (template.subjectHint.isNotBlank()) add(template.subjectHint.trim())
                            if (template.editorKind.persianLabel != template.category.persianTitle) {
                                add(template.editorKind.persianLabel)
                            }
                        }.distinct()
                        if (tags.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                tags.take(2).forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(accent.copy(alpha = 0.1f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            color = MoalemYarColors.ForestDeep,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // نوار اکشن: پیش‌نمایش واقعی PDF + استفاده از قالب + حذف (برای قالب‌های شخصی)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("پیش‌نمایش", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onUse,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("استفاده", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    if (onEdit != null) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Emerald.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "ویرایش محتوای قالب",
                                tint = MoalemYarColors.Emerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "گزینه‌های بیشتر قالب",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = MoalemYarColors.ForestDeep
                        ) {
                            if (onDuplicate != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = MoalemYarColors.GoldLight) },
                                    text = { Text("ساخت کپی شخصی", color = MoalemYarColors.Ivory) },
                                    onClick = { menuOpen = false; onDuplicate() }
                                )
                            }
                            if (onEditMetadata != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Tune, null, tint = MoalemYarColors.GoldLight) },
                                    text = { Text("ویرایش مشخصات قالب", color = MoalemYarColors.Ivory) },
                                    onClick = { menuOpen = false; onEditMetadata() }
                                )
                            }
                            if (onExportJson != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Download, null, tint = MoalemYarColors.GoldLight) },
                                    text = { Text("خروجی JSON (اشتراک‌گذاری)", color = MoalemYarColors.Ivory) },
                                    onClick = { menuOpen = false; onExportJson() }
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFFFB4AB)) },
                                    text = { Text("حذف قالب", color = Color(0xFFFFB4AB)) },
                                    onClick = { menuOpen = false; onDelete() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioProjectModernCard(
    project: StudioProjectRecord,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onStudy: (() -> Unit)?,
    onPreviewPdf: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = studioEditorAccent(project.editorKind)
    var moreOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.7.dp, accent.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = studioEditorIcon(project.editorKind),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = project.title,
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaStr = listOfNotNull(
                        project.category.persianTitle,
                        project.metadata.subject.ifBlank { null },
                        project.metadata.grade.ifBlank { null },
                        project.metadata.className.ifBlank { null }
                    ).joinToString(" • ")
                    Text(
                        text = metaStr,
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (project.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "نشان‌گذاری",
                        tint = if (project.isFavorite) MoalemYarColors.GoldDeep else MoalemYarColors.MutedInk,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box {
                    IconButton(onClick = { moreOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "گزینه‌های بیشتر", tint = MoalemYarColors.ForestDeep)
                    }
                    DropdownMenu(
                        expanded = moreOpen,
                        onDismissRequest = { moreOpen = false },
                        containerColor = MoalemYarColors.ForestDeep
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Edit, null, tint = MoalemYarColors.GoldLight) },
                            text = { Text("تغییر نام", color = MoalemYarColors.Ivory) },
                            onClick = { moreOpen = false; onRename() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = MoalemYarColors.GoldLight) },
                            text = { Text("ساخت کپی", color = MoalemYarColors.Ivory) },
                            onClick = { moreOpen = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color(0xFFFFB4AB)) },
                            text = { Text("حذف پروژه", color = Color(0xFFFFB4AB)) },
                            onClick = { moreOpen = false; onDelete() }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (project.status == "completed") MoalemYarColors.Emerald else MoalemYarColors.Gold.copy(alpha = 0.25f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (project.status == "completed") "تکمیل‌شده" else "پیش‌نویس",
                        color = if (project.status == "completed") MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.weight(1f))
                if (onStudy != null) {
                    OutlinedButton(
                        onClick = onStudy,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Style, contentDescription = null, tint = MoalemYarColors.GoldDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مطالعه", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onPreviewPdf,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ویرایش", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun StudioFilterDropdownTrigger(
    label: String,
    isActive: Boolean,
    icon: ImageVector = Icons.Default.FilterList,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) MoalemYarColors.Gold else MoalemYarColors.ForestDeep.copy(alpha = 0.85f),
        border = BorderStroke(0.9.dp, if (isActive) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.4f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = label,
                    color = if (isActive) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (isActive) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StudioCategoryPickerSheet(
    selected: StudioContentCategory?,
    onSelect: (StudioContentCategory?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        contentColor = MoalemYarColors.Ivory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "فیلتر بر اساس دسته‌بندی",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
                if (selected != null) {
                    TextButton(onClick = { onSelect(null); onDismiss() }) {
                        Text("نمایش همه", color = MoalemYarColors.GoldLight, fontSize = 12.sp)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    val active = selected == null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MoalemYarColors.Gold.copy(alpha = 0.2f) else Color.Transparent,
                        border = BorderStroke(0.9.dp, if (active) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(null); onDismiss() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.GridView, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                            Text(
                                "همه دسته‌بندی‌ها",
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) Icon(Icons.Default.Check, null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                items(StudioContentCategory.entries) { cat ->
                    val active = selected == cat
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MoalemYarColors.Gold.copy(alpha = 0.2f) else Color.Transparent,
                        border = BorderStroke(0.9.dp, if (active) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(cat); onDismiss() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(studioCategoryIcon(cat), contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    cat.persianTitle,
                                    color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    cat.shortDescription,
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (active) Icon(Icons.Default.Check, null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
internal fun StudioEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Emerald.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(28.dp))
            }
            Text(title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textAlign = TextAlign.Center)
            Text(subtitle, color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.5.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
internal fun StudioAssetThumbnail(
    asset: StudioAssetRecord,
    isPdf: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(asset.filePath, isPdf) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(asset.filePath, isPdf) {
        bitmap = withContext(Dispatchers.IO) {
            if (isPdf) {
                StudioAssetsManager.renderPdfPageToBitmap(context, asset.filePath, pageIndex = 0, maxSidePx = 220)
            } else {
                StudioAssetsManager.loadAssetBitmap(context, asset.filePath, maxSidePx = 220)
            }
        }
    }

    Box(
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isPdf) Color(0xFF9E2A2B).copy(alpha = 0.12f) else MoalemYarColors.Emerald.copy(alpha = 0.14f))
            .border(
                width = 0.8.dp,
                color = if (isPdf) Color(0xFF9E2A2B).copy(alpha = 0.3f) else MoalemYarColors.Emerald.copy(alpha = 0.28f),
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = asset.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isPdf) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color(0xFFB71C1C).copy(alpha = 0.85f))
                        .padding(vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("PDF", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        } else {
            Icon(
                imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                contentDescription = null,
                tint = if (isPdf) Color(0xFF9E2A2B) else MoalemYarColors.Emerald,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun StudioAssetImagePreviewDialog(
    asset: StudioAssetRecord,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(asset.filePath) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(asset.filePath) { mutableStateOf(true) }

    LaunchedEffect(asset.filePath) {
        isLoading = true
        bitmap = withContext(Dispatchers.IO) {
            StudioAssetsManager.loadAssetBitmap(context, asset.filePath, maxSidePx = 1280)
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MoalemYarColors.ForestDeep,
            border = BorderStroke(1.dp, MoalemYarColors.Gold.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = asset.displayName,
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val dimPart = if (asset.widthPx > 0 && asset.heightPx > 0) {
                            " • ${asset.widthPx.toPersianDigits()}×${asset.heightPx.toPersianDigits()} پیکسل"
                        } else ""
                        Text(
                            text = StudioAssetsManager.formatAssetSizePersian(asset.sizeBytes) + dimPart,
                            color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن پیش‌نمایش",
                            tint = MoalemYarColors.GoldLight
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 460.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    val loaded = bitmap
                    when {
                        isLoading -> CircularProgressIndicator(color = MoalemYarColors.GoldLight)
                        loaded != null -> StudioZoomablePdfImage(
                            bitmap = loaded,
                            pageResetKey = "asset_${asset.id}_${asset.filePath}",
                            contentDescription = asset.displayName,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Text(
                            text = "بارگذاری تصویر ناموفق بود.",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                            fontSize = 12.5.sp
                        )
                    }
                }

                Text(
                    text = "برای بزرگ‌نمایی دو ضربه بزنید یا با دو انگشت زوم کنید.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
