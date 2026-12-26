package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.PersianHolidayCalendar
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.maxDaysInPersianMonth
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import kotlin.math.ceil

private val jalaliMonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

private val jalaliWeekDaysFull = listOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
)

private val jalaliSeasonLabels = listOf(
    "بهار", "بهار", "بهار",
    "تابستان", "تابستان", "تابستان",
    "پاییز", "پاییز", "پاییز",
    "زمستان", "زمستان", "زمستان"
)

private val PickerHolidayRed = Color(0xFFC62828)
private val PickerHolidayRedDark = Color(0xFFB71C1C)
private val PickerHolidayBg = Color(0xFFFDECEC)

private enum class JalaliPickerViewMode {
    DAY,
    MONTH,
    YEAR
}

private fun newJalaliCalendar(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private fun formatJalaliDate(year: Int, month: Int, day: Int): String =
    "${year.toString().padStart(4, '0')}/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"

private fun buildJalaliCalendar(year: Int, month: Int, day: Int): Calendar =
    newJalaliCalendar().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDaysInPersianMonth(year, month)))
        set(Calendar.HOUR_OF_DAY, 12)
    }

@Composable
internal fun PersianDatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "مثلاً ۱۴۰۵/۰۹/۲۴",
    singleLine: Boolean = true,
    isError: Boolean = false,
    fieldColors: TextFieldColors? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    val isLightSurface = fieldColors != null
    val iconTint = if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.GoldLight

    OutlinedTextField(
        value = value.toAsciiDigits().toPersianDigits(),
        onValueChange = { onValueChange(it.toAsciiDigits()) },
        label = {
            Text(
                text = label,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        singleLine = singleLine,
        isError = isError,
        colors = fieldColors ?: myClassFieldColors(),
        trailingIcon = {
            IconButton(
                onClick = { showPicker = true },
                modifier = Modifier.testTag("open_persian_calendar_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (isLightSurface) MoalemYarColors.Emerald.copy(alpha = 0.12f)
                            else MoalemYarColors.Gold.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = "انتخاب تاریخ از تقویم شمسی",
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        },
        modifier = modifier
    )
    if (showPicker) {
        PersianCalendarDialog(
            initialValue = value,
            title = label.ifBlank { "انتخاب تاریخ شمسی" },
            onSelect = { selected ->
                onValueChange(selected)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
internal fun PersianCalendarDialog(
    initialValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = "انتخاب تاریخ شمسی"
) {
    val todayCal = remember { newJalaliCalendar() }
    val todayYear = remember { todayCal.get(Calendar.YEAR) }
    val todayMonth = remember { todayCal.get(Calendar.MONTH) + 1 }
    val todayDay = remember { todayCal.get(Calendar.DAY_OF_MONTH) }

    val initialParsed = remember(initialValue) {
        val norm = validateAndNormalizePersianDate(initialValue).first
        if (norm != null) {
            val parts = norm.split("/")
            Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
        } else {
            Triple(todayYear, todayMonth, todayDay)
        }
    }

    var selectedYear by remember(initialValue) { mutableIntStateOf(initialParsed.first) }
    var selectedMonth by remember(initialValue) { mutableIntStateOf(initialParsed.second) }
    var selectedDay by remember(initialValue) { mutableIntStateOf(initialParsed.third) }

    var displayedYear by remember(initialValue) { mutableIntStateOf(initialParsed.first) }
    var displayedMonth by remember(initialValue) { mutableIntStateOf(initialParsed.second) }
    var viewMode by remember { mutableStateOf(JalaliPickerViewMode.DAY) }

    fun moveMonth(delta: Int) {
        val cal = buildJalaliCalendar(displayedYear, displayedMonth, 1).apply {
            add(Calendar.MONTH, delta)
        }
        displayedYear = cal.get(Calendar.YEAR)
        displayedMonth = cal.get(Calendar.MONTH) + 1
    }

    fun selectToday() {
        selectedYear = todayYear
        selectedMonth = todayMonth
        selectedDay = todayDay
        displayedYear = todayYear
        displayedMonth = todayMonth
        viewMode = JalaliPickerViewMode.DAY
    }

    val selectedCal = remember(selectedYear, selectedMonth, selectedDay) {
        buildJalaliCalendar(selectedYear, selectedMonth, selectedDay)
    }
    val selectedMeta = remember(selectedYear, selectedMonth, selectedDay) {
        PersianHolidayCalendar.getDayMeta(selectedYear, selectedMonth, selectedDay)
    }
    val selectedFullLabel = remember(selectedCal) {
        formatFullPersianDate(selectedCal)
    }
    val monthDaysCount = remember(displayedYear, displayedMonth) {
        maxDaysInPersianMonth(displayedYear, displayedMonth)
    }
    val firstDayOffset = remember(displayedYear, displayedMonth) {
        buildJalaliCalendar(displayedYear, displayedMonth, 1).get(Calendar.DAY_OF_WEEK) % 7
    }
    val weekRowCount = remember(monthDaysCount, firstDayOffset) {
        ceil((firstDayOffset + monthDaysCount) / 7f).toInt().coerceIn(4, 6)
    }
    val monthDayMetas = remember(displayedYear, displayedMonth, monthDaysCount) {
        (1..monthDaysCount).associateWith { day ->
            PersianHolidayCalendar.getDayMeta(displayedYear, displayedMonth, day)
        }
    }
    val yearRange = remember(todayYear) {
        val minY = minOf(1330, todayYear - 70)
        val maxY = maxOf(1430, todayYear + 25)
        (minY..maxY).toList()
    }
    val isTodaySelected = selectedYear == todayYear && selectedMonth == todayMonth && selectedDay == todayDay

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 410.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = MoalemYarColors.Gold.copy(alpha = 0.25f),
                    spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
                )
                .testTag("persian_calendar_dialog"),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                    .verticalScroll(rememberScrollState())
            ) {
                // هدر مدرن زمردی-طلایی با نمایش کامل تاریخ انتخابی
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarGradients.darkSurface)
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Gold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = title,
                                color = MoalemYarColors.OnDark.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("calendar_dialog_close")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "بستن تقویم",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    displayedYear = selectedYear
                                    displayedMonth = selectedMonth
                                    viewMode = JalaliPickerViewMode.DAY
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = selectedFullLabel,
                                color = MoalemYarColors.GoldLight,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedMeta.hijriLabel}  •  ${jalaliSeasonLabels[selectedMonth - 1]}",
                                color = MoalemYarColors.OnDark.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isTodaySelected) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectToday() }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MoalemYarColors.Gold)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Today,
                                        contentDescription = "پرش به امروز",
                                        tint = MoalemYarColors.ForestDeep,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "امروز",
                                        color = MoalemYarColors.ForestDeep,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // بدنه روشن و افقی تقویم
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // نوار انتخاب ماه و سال با فلش‌های جهت‌دار
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Cream)
                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            IconButton(
                                onClick = {
                                    if (viewMode == JalaliPickerViewMode.YEAR) {
                                        displayedYear = (displayedYear - 1).coerceIn(yearRange.first(), yearRange.last())
                                    } else if (viewMode == JalaliPickerViewMode.MONTH) {
                                        displayedYear = (displayedYear - 1).coerceIn(yearRange.first(), yearRange.last())
                                    } else {
                                        moveMonth(-1)
                                    }
                                },
                                modifier = Modifier.testTag("calendar_prev_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = if (viewMode == JalaliPickerViewMode.DAY) "ماه قبل" else "سال قبل",
                                    tint = MoalemYarColors.ForestDeep
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarModePill(
                                label = jalaliMonthNames[displayedMonth - 1],
                                active = viewMode == JalaliPickerViewMode.MONTH,
                                testTag = "calendar_month_selector_pill",
                                onClick = {
                                    viewMode = if (viewMode == JalaliPickerViewMode.MONTH) {
                                        JalaliPickerViewMode.DAY
                                    } else {
                                        JalaliPickerViewMode.MONTH
                                    }
                                }
                            )
                            CalendarModePill(
                                label = displayedYear.toPersianDigits(),
                                active = viewMode == JalaliPickerViewMode.YEAR,
                                testTag = "calendar_year_selector_pill",
                                onClick = {
                                    viewMode = if (viewMode == JalaliPickerViewMode.YEAR) {
                                        JalaliPickerViewMode.DAY
                                    } else {
                                        JalaliPickerViewMode.YEAR
                                    }
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Cream)
                                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            IconButton(
                                onClick = {
                                    if (viewMode == JalaliPickerViewMode.YEAR || viewMode == JalaliPickerViewMode.MONTH) {
                                        displayedYear = (displayedYear + 1).coerceIn(yearRange.first(), yearRange.last())
                                    } else {
                                        moveMonth(1)
                                    }
                                },
                                modifier = Modifier.testTag("calendar_next_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = if (viewMode == JalaliPickerViewMode.DAY) "ماه بعد" else "سال بعد",
                                    tint = MoalemYarColors.ForestDeep
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = viewMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "jalali_calendar_view_mode"
                    ) { mode ->
                        when (mode) {
                            JalaliPickerViewMode.DAY -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // نوار نام روزهای هفته
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val headerFontSize = when {
                                            maxWidth < 300.dp -> 8.5.sp
                                            maxWidth < 350.dp -> 9.5.sp
                                            else -> 10.5.sp
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MoalemYarColors.Cream)
                                                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                                .padding(horizontal = 2.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            jalaliWeekDaysFull.forEachIndexed { idx, wd ->
                                                val isFriday = idx == 6
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isFriday) PickerHolidayBg else Color.Transparent)
                                                        .padding(vertical = 3.dp, horizontal = 1.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = wd,
                                                        color = if (isFriday) PickerHolidayRedDark else MoalemYarColors.ForestDeep,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = headerFontSize,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Clip
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // شبکه افقی روزهای ماه
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        repeat(weekRowCount) { week ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                repeat(7) { column ->
                                                    val day = week * 7 + column - firstDayOffset + 1
                                                    val validDay = day in 1..monthDaysCount
                                                    val isSelected = validDay &&
                                                        selectedYear == displayedYear &&
                                                        selectedMonth == displayedMonth &&
                                                        selectedDay == day
                                                    val isToday = validDay &&
                                                        displayedYear == todayYear &&
                                                        displayedMonth == todayMonth &&
                                                        day == todayDay
                                                    val dayMeta = if (validDay) monthDayMetas[day] else null
                                                    val isRedDay = dayMeta?.isRedDay == true
                                                    val isOfficialHoliday = dayMeta?.isOfficialHoliday == true

                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .then(
                                                                if (validDay) Modifier.clickable {
                                                                    selectedYear = displayedYear
                                                                    selectedMonth = displayedMonth
                                                                    selectedDay = day
                                                                } else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (validDay) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(38.dp)
                                                                    .clip(CircleShape)
                                                                    .then(
                                                                        when {
                                                                            isSelected -> Modifier.background(MoalemYarColors.Emerald)
                                                                            isOfficialHoliday -> Modifier.background(PickerHolidayBg)
                                                                            else -> Modifier
                                                                        }
                                                                    )
                                                                    .then(
                                                                        when {
                                                                            isSelected -> Modifier.border(1.4.dp, MoalemYarColors.Gold, CircleShape)
                                                                            isToday -> Modifier.border(1.3.dp, MoalemYarColors.GoldDeep, CircleShape)
                                                                            else -> Modifier
                                                                        }
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                                    Text(
                                                                        text = day.toPersianDigits(),
                                                                        color = when {
                                                                            isSelected -> MoalemYarColors.GoldLight
                                                                            isRedDay -> PickerHolidayRed
                                                                            else -> MoalemYarColors.Ink
                                                                        },
                                                                        fontSize = 13.sp,
                                                                        fontWeight = if (isSelected || isToday || isRedDay) FontWeight.Bold else FontWeight.Medium,
                                                                        lineHeight = 14.sp
                                                                    )
                                                                    if ((isToday && !isSelected) || (isOfficialHoliday && !isSelected)) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(4.dp)
                                                                                .clip(CircleShape)
                                                                                .background(
                                                                                    if (isOfficialHoliday) PickerHolidayRed
                                                                                    else MoalemYarColors.GoldDeep
                                                                                )
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // نوار نمایش مناسبت یا تعطیلی روز انتخاب‌شده
                                    val occasionText = when {
                                        selectedMeta.holidayTitles.isNotEmpty() -> selectedMeta.holidayTitles.joinToString(" • ")
                                        selectedMeta.schoolOccasionTitles.isNotEmpty() -> selectedMeta.schoolOccasionTitles.joinToString(" • ")
                                        selectedMeta.isFriday -> "جمعه — روز تعطیل هفتگی"
                                        else -> null
                                    }
                                    if (occasionText != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (selectedMeta.isRedDay) PickerHolidayBg
                                                    else MoalemYarColors.Cream
                                                )
                                                .border(
                                                    0.8.dp,
                                                    if (selectedMeta.isRedDay) PickerHolidayRed.copy(alpha = 0.35f)
                                                    else MoalemYarColors.Gold.copy(alpha = 0.45f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Celebration,
                                                contentDescription = null,
                                                tint = if (selectedMeta.isRedDay) PickerHolidayRed else MoalemYarColors.GoldDeep,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = occasionText,
                                                color = if (selectedMeta.isRedDay) PickerHolidayRedDark else MoalemYarColors.ForestDeep,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            JalaliPickerViewMode.MONTH -> {
                                // شبکه ۳×۴ انتخاب سریع ماه‌های سال
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    jalaliMonthNames.chunked(3).forEachIndexed { seasonIdx, months ->
                                        val seasonTitle = when (seasonIdx) {
                                            0 -> "بهار"
                                            1 -> "تابستان"
                                            2 -> "پاییز"
                                            else -> "زمستان"
                                        }
                                        val seasonAccent = when (seasonIdx) {
                                            0 -> MoalemYarColors.Emerald
                                            1 -> MoalemYarColors.GoldDeep
                                            2 -> Color(0xFFB85C27)
                                            else -> Color(0xFF2B6B8A)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = seasonTitle,
                                                color = seasonAccent,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.widthIn(min = 42.dp)
                                            )
                                            months.forEachIndexed { colIdx, mName ->
                                                val mNum = seasonIdx * 3 + colIdx + 1
                                                val isDisplayed = mNum == displayedMonth
                                                val isTodayMonth = displayedYear == todayYear && mNum == todayMonth
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(
                                                            when {
                                                                isDisplayed -> MoalemYarColors.Emerald
                                                                else -> MoalemYarColors.Cream
                                                            }
                                                        )
                                                        .border(
                                                            width = if (isDisplayed || isTodayMonth) 1.2.dp else 0.7.dp,
                                                            color = when {
                                                                isDisplayed -> MoalemYarColors.Gold
                                                                isTodayMonth -> seasonAccent
                                                                else -> MoalemYarColors.Gold.copy(alpha = 0.25f)
                                                            },
                                                            shape = RoundedCornerShape(13.dp)
                                                        )
                                                        .clickable {
                                                            displayedMonth = mNum
                                                            viewMode = JalaliPickerViewMode.DAY
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 10.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = mName,
                                                        color = if (isDisplayed) MoalemYarColors.GoldLight else MoalemYarColors.Ink,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isDisplayed || isTodayMonth) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            JalaliPickerViewMode.YEAR -> {
                                val gridState = rememberLazyGridState()
                                LaunchedEffect(displayedYear) {
                                    val idx = yearRange.indexOf(displayedYear).coerceAtLeast(0)
                                    gridState.scrollToItem((idx - 8).coerceAtLeast(0))
                                }
                                LazyVerticalGrid(
                                    state = gridState,
                                    columns = GridCells.Fixed(4),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(yearRange) { yr ->
                                        val isDisplayed = yr == displayedYear
                                        val isCurrentYear = yr == todayYear
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isDisplayed) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                                                .border(
                                                    width = if (isDisplayed || isCurrentYear) 1.2.dp else 0.7.dp,
                                                    color = when {
                                                        isDisplayed -> MoalemYarColors.Gold
                                                        isCurrentYear -> MoalemYarColors.Emerald
                                                        else -> MoalemYarColors.Gold.copy(alpha = 0.25f)
                                                    },
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    displayedYear = yr
                                                    viewMode = JalaliPickerViewMode.MONTH
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = yr.toPersianDigits(),
                                                color = if (isDisplayed) MoalemYarColors.GoldLight else MoalemYarColors.Ink,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isDisplayed || isCurrentYear) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // نوار پایین: انصراف و تأیید تاریخ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatJalaliDate(selectedYear, selectedMonth, selectedDay).toPersianDigits(),
                            color = MoalemYarColors.MutedInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("calendar_cancel_button")
                            ) {
                                Text(
                                    "انصراف",
                                    color = MoalemYarColors.MutedInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = {
                                    onSelect(formatJalaliDate(selectedYear, selectedMonth, selectedDay))
                                },
                                shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoalemYarColors.Emerald,
                                    contentColor = MoalemYarColors.GoldLight
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("calendar_confirm_button")
                            ) {
                                Text("تأیید تاریخ", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarModePill(
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Cream)
            .border(
                0.9.dp,
                if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.45f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
        Icon(
            Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Emerald,
            modifier = Modifier.size(16.dp)
        )
    }
}
