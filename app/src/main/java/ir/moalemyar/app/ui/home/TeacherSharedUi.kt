package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.ui.components.EmeraldIconBadge
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits

internal data class ModernTabItem(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

@Composable
internal fun CompactClassSelectorStrip(
    classes: List<LocalClass>,
    activeClass: LocalClass?,
    onSelectClass: (LocalClass) -> Unit,
    @Suppress("UNUSED_PARAMETER") emptyActionLabel: String = "ثبت کلاس جدید",
    onEmptyClick: (() -> Unit)? = null
) {
    ActiveClassSelectorBar(
        classes = classes,
        activeClass = activeClass,
        onSelectClass = { classId ->
            classes.firstOrNull { it.id == classId }?.let(onSelectClass)
        },
        onAddClassClick = onEmptyClick,
        dropdownTestTag = "compact_class_dropdown",
        itemTestTagPrefix = "compact_class_item",
        addButtonTestTag = "compact_add_class_btn",
        emptyPromptTestTag = "compact_empty_class_prompt",
        emptySubtitle = "برای ثبت کلاس جدید بزنید"
    )
}

@Composable
internal fun ModernKpiTile(
    title: String,
    value: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .height(82.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.16f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarGradients.ivoryCard)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmeraldIconBadge(modifier = Modifier.size(25.dp)) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = title,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value.toPersianDigits(),
            color = MoalemYarColors.ForestDeep,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = title,
            color = MoalemYarColors.MutedInk,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ModernTabBar(
    tabs: List<ModernTabItem>,
    selectedTab: Int,
    tagPrefix: String,
    onSelectTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEach { tab ->
            val selected = selectedTab == tab.index
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MoalemYarColors.Emerald else Color.Transparent)
                    .border(
                        width = if (selected) 0.9.dp else 0.dp,
                        color = if (selected) MoalemYarColors.Gold.copy(alpha = 0.78f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectTab(tab.index) }
                    .padding(horizontal = 2.dp, vertical = 6.dp)
                    .testTag("${tagPrefix}_${tab.index}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun ModernSubSegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.72f))
            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = selectedIndex == idx
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) MoalemYarColors.Emerald else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun ModernFilterChipRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(options) { option ->
            val picked = selected == option
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                    .border(
                        width = 0.8.dp,
                        color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(option) }
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.toPersianDigits(),
                    color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                    fontSize = 11.sp,
                    fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
internal fun ModernFeedbackBanner(message: String, onDismiss: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MoalemYarColors.Emerald)
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = if (onDismiss != null) 4.dp else 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MoalemYarColors.GoldLight,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = message.toPersianDigits(),
            color = MoalemYarColors.OnDark,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(vertical = 4.dp)
        )
        if (onDismiss != null) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "بستن پیام", tint = MoalemYarColors.Ivory, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun ModernSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, fontSize = 12.sp) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "جستجو",
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "پاک کردن",
                        tint = MoalemYarColors.Ivory,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(15.dp),
        colors = myClassFieldColors(),
        modifier = modifier
    )
}

@Composable
internal fun InlineDropdownChipTray(
    visible: Boolean,
    options: List<String>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    isLightSurface: Boolean = false,
    displayPersianDigits: Boolean = false,
    modifier: Modifier = Modifier
) {
    val uniqueOptions = remember(options) {
        options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val menuBg = if (isLightSurface) MoalemYarColors.IvoryLight else MoalemYarColors.ForestDeep
    val menuBorder = if (isLightSurface) MoalemYarColors.Emerald.copy(alpha = 0.35f) else MoalemYarColors.Gold.copy(alpha = 0.55f)
    val itemTextColor = if (isLightSurface) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory

    AnimatedVisibility(
        visible = visible && uniqueOptions.isNotEmpty(),
        enter = expandVertically(animationSpec = tween(180)) + fadeIn(tween(150)),
        exit = shrinkVertically(animationSpec = tween(140)) + fadeOut(tween(120)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(menuBg)
                .border(0.9.dp, menuBorder, RoundedCornerShape(12.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            uniqueOptions.forEach { option ->
                val isSelected = selectedValue.trim() == option ||
                    (displayPersianDigits && selectedValue.trim().toPersianDigits() == option.toPersianDigits())
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) {
                        if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.Gold
                    } else {
                        if (isLightSurface) MoalemYarColors.Cream else MoalemYarColors.Emerald.copy(alpha = 0.25f)
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        0.85.dp,
                        if (isSelected) MoalemYarColors.Gold else menuBorder
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (isLightSurface) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = if (displayPersianDigits) option.toPersianDigits() else option,
                            color = if (isSelected) {
                                if (isLightSurface) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep
                            } else {
                                itemTextColor
                            },
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * فیلد ورودی ترکیبی: هم امکان تایپ دستی آزاد دارد و هم یک لیست کشویی با گزینه‌های آماده
 * برای انتخاب سریع و بدون خطای املایی ارائه می‌دهد.
 */
@Composable
internal fun EditableDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isLightSurface: Boolean = false,
    colors: TextFieldColors = if (isLightSurface) lightCardFieldColors() else myClassFieldColors(),
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    displayPersianDigits: Boolean = false,
    textFontSize: TextUnit = TextUnit.Unspecified,
    labelFontSize: TextUnit = TextUnit.Unspecified,
    placeholderFontSize: TextUnit = 11.5.sp,
    testTag: String? = null,
    gridColumns: Int = 1,
    horizontalScrollMenu: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    expandedOverride: Boolean? = null,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    suppressInlineMenu: Boolean = false
) {
    var internalExpanded by remember { mutableStateOf(false) }
    val expanded = expandedOverride ?: internalExpanded
    fun setExpanded(next: Boolean) {
        internalExpanded = next
        onExpandedChange?.invoke(next)
    }
    var fieldWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val uniqueOptions = remember(options) {
        options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }
    val menuBg = if (isLightSurface) MoalemYarColors.IvoryLight else MoalemYarColors.ForestDeep
    val menuBorder = if (isLightSurface) MoalemYarColors.Emerald.copy(alpha = 0.35f) else MoalemYarColors.Gold.copy(alpha = 0.55f)
    val itemTextColor = if (isLightSurface) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
    val selectedTextColor = if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.GoldLight
    val arrowTint = if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.GoldLight

    if (horizontalScrollMenu) {
        val fieldContent: @Composable () -> Unit = {
            OutlinedTextField(
                value = if (displayPersianDigits) value.toPersianDigits() else value,
                onValueChange = onValueChange,
                keyboardOptions = keyboardOptions,
                textStyle = LocalTextStyle.current.copy(
                    fontSize = if (textFontSize != TextUnit.Unspecified) textFontSize else LocalTextStyle.current.fontSize,
                    textDirection = if (label.contains("سال تحصیلی")) TextDirection.Ltr else LocalTextStyle.current.textDirection
                ),
                label = {
                    Text(
                        text = label,
                        fontSize = labelFontSize,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                placeholder = placeholder?.let { p ->
                    {
                        Text(
                            text = p,
                            fontSize = placeholderFontSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                singleLine = singleLine,
                maxLines = maxLines,
                colors = colors,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (uniqueOptions.isNotEmpty()) {
                        IconButton(
                            onClick = { setExpanded(!expanded) },
                            modifier = if (testTag != null) Modifier.testTag("${testTag}_dropdown_btn") else Modifier
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "باز کردن لیست انتخاب $label",
                                tint = arrowTint,
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(if (expanded) 180f else 0f)
                            )
                        }
                    }
                },
                modifier = (if (suppressInlineMenu) modifier else Modifier.fillMaxWidth())
                    .onSizeChanged { fieldWidthPx = it.width }
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            )
        }

        if (suppressInlineMenu) {
            fieldContent()
        } else {
            Column(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fieldContent()
                InlineDropdownChipTray(
                    visible = expanded && uniqueOptions.isNotEmpty(),
                    options = uniqueOptions,
                    selectedValue = value,
                    onSelect = { option ->
                        onValueChange(option)
                        setExpanded(false)
                    },
                    isLightSurface = isLightSurface,
                    displayPersianDigits = displayPersianDigits
                )
            }
        }
        return
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = if (displayPersianDigits) value.toPersianDigits() else value,
            onValueChange = onValueChange,
            keyboardOptions = keyboardOptions,
            textStyle = LocalTextStyle.current.copy(
                fontSize = if (textFontSize != TextUnit.Unspecified) textFontSize else LocalTextStyle.current.fontSize,
                textDirection = if (label == "سال تحصیلی") TextDirection.Ltr else LocalTextStyle.current.textDirection
            ),
            label = {
                Text(
                    text = label,
                    fontSize = labelFontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            placeholder = placeholder?.let { p ->
                {
                    Text(
                        text = p,
                        fontSize = placeholderFontSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            singleLine = singleLine,
            maxLines = maxLines,
            colors = colors,
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                if (uniqueOptions.isNotEmpty()) {
                    IconButton(
                        onClick = { setExpanded(!expanded) },
                        modifier = if (testTag != null) Modifier.testTag("${testTag}_dropdown_btn") else Modifier
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "باز کردن لیست انتخاب $label",
                            tint = arrowTint,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(if (expanded) 180f else 0f)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { fieldWidthPx = it.width }
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )

        val columns = gridColumns.coerceIn(1, 4)
        val fieldWidthDp = with(density) { fieldWidthPx.toDp() }
        val minGridWidth = if (columns >= 3) 268.dp else if (columns == 2) 220.dp else 200.dp
        val menuModifier = if (fieldWidthPx > 0) {
            if (columns > 1 && fieldWidthDp < minGridWidth) {
                Modifier.width(minGridWidth)
            } else {
                Modifier.width(fieldWidthDp)
            }
        } else {
            Modifier.widthIn(min = if (columns > 1) 280.dp else 240.dp)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { setExpanded(false) },
            modifier = menuModifier
                .heightIn(max = 280.dp)
                .background(menuBg)
                .border(0.9.dp, menuBorder, RoundedCornerShape(10.dp))
        ) {
            if (columns == 1) {
                uniqueOptions.forEach { option ->
                    val isSelected = value.trim() == option ||
                        (displayPersianDigits && value.trim().toPersianDigits() == option.toPersianDigits())
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = selectedTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (displayPersianDigits) option.toPersianDigits() else option,
                                    style = if (label == "سال تحصیلی") LocalTextStyle.current.copy(textDirection = TextDirection.Ltr) else LocalTextStyle.current,
                                    color = if (isSelected) selectedTextColor else itemTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        onClick = {
                            onValueChange(option)
                            setExpanded(false)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uniqueOptions.chunked(columns).forEach { optionRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            optionRow.forEach { option ->
                                val isSelected = value.trim() == option ||
                                    (displayPersianDigits && value.trim().toPersianDigits() == option.toPersianDigits())
                                val tileBg = if (isSelected) {
                                    if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.Gold
                                } else {
                                    if (isLightSurface) MoalemYarColors.Cream else MoalemYarColors.Emerald.copy(alpha = 0.24f)
                                }
                                val tileBorder = if (isSelected) {
                                    if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.GoldLight
                                } else {
                                    menuBorder.copy(alpha = 0.55f)
                                }
                                val tileText = if (isSelected) {
                                    if (isLightSurface) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep
                                } else {
                                    itemTextColor
                                }
                                Surface(
                                    onClick = {
                                        onValueChange(option)
                                        setExpanded(false)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = tileBg,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.2.dp else 0.75.dp,
                                        color = tileBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = if (columns >= 4) 2.dp else 5.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (displayPersianDigits) option.toPersianDigits() else option,
                                            style = if (label == "سال تحصیلی") LocalTextStyle.current.copy(textDirection = TextDirection.Ltr) else LocalTextStyle.current,
                                            color = tileText,
                                            fontSize = if (columns >= 4) 10.sp else 11.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 2,
                                            lineHeight = 14.sp,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            repeat(columns - optionRow.size) {
                                Spacer(modifier = Modifier.weight(1f).height(48.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

