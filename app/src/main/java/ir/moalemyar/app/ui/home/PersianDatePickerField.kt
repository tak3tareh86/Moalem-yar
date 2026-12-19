package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

private val jalaliMonthNames = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)
private val jalaliWeekDays = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

private fun newJalaliCalendar(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private fun formatJalaliDate(year: Int, month: Int, day: Int): String =
    "${year.toString().padStart(4, '0')}/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"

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
    OutlinedTextField(
        value = value.toAsciiDigits().toPersianDigits(),
        onValueChange = { onValueChange(it.toAsciiDigits()) },
        label = { Text(label) },
        placeholder = { Text(placeholder, fontSize = 11.sp) },
        singleLine = singleLine,
        isError = isError,
        colors = fieldColors ?: myClassFieldColors(),
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(Icons.Default.CalendarMonth, contentDescription = "انتخاب تاریخ", tint = MoalemYarColors.GoldLight)
            }
        },
        modifier = modifier
    )
    if (showPicker) {
        PersianCalendarDialog(
            initialValue = value,
            onSelect = { selected -> onValueChange(selected); showPicker = false },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun PersianCalendarDialog(
    initialValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { newJalaliCalendar() }
    val normalized = remember(initialValue) { validateAndNormalizePersianDate(initialValue).first }
    val visibleCalendar = remember(initialValue) {
        (if (normalized != null) newJalaliCalendar().apply {
            val p = normalized.split("/")
            set(Calendar.YEAR, p[0].toInt())
            set(Calendar.MONTH, p[1].toInt() - 1)
            set(Calendar.DAY_OF_MONTH, p[2].toInt())
        } else newJalaliCalendar()).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    var displayedYear by remember { mutableStateOf(visibleCalendar.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableStateOf(visibleCalendar.get(Calendar.MONTH) + 1) }

    fun moveMonth(delta: Int) {
        visibleCalendar.set(Calendar.YEAR, displayedYear)
        visibleCalendar.set(Calendar.MONTH, displayedMonth - 1)
        visibleCalendar.set(Calendar.DAY_OF_MONTH, 1)
        visibleCalendar.add(Calendar.MONTH, delta)
        displayedYear = visibleCalendar.get(Calendar.YEAR)
        displayedMonth = visibleCalendar.get(Calendar.MONTH) + 1
    }

    val monthCalendar = remember(displayedYear, displayedMonth) {
        newJalaliCalendar().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = monthCalendar.get(Calendar.DAY_OF_WEEK) % 7 // Saturday is column zero.
    val todayYear = today.get(Calendar.YEAR)
    val todayMonth = today.get(Calendar.MONTH) + 1
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("انتخاب تاریخ شمسی", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("ماه و سال موردنظر را انتخاب کنید", color = MoalemYarColors.Ivory.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { moveMonth(-1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "ماه قبل", tint = MoalemYarColors.GoldLight)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(jalaliMonthNames[displayedMonth - 1], color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(displayedYear.toPersianDigits(), color = MoalemYarColors.Ivory, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = { moveMonth(1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "ماه بعد", tint = MoalemYarColors.GoldLight)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    jalaliWeekDays.forEach { day ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(day, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                repeat(6) { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        repeat(7) { column ->
                            val day = week * 7 + column - firstDayOffset + 1
                            val validDay = day in 1..daysInMonth
                            val selected = validDay && normalized != null &&
                                normalized == formatJalaliDate(displayedYear, displayedMonth, day)
                            val isToday = validDay && displayedYear == todayYear && displayedMonth == todayMonth && day == todayDay
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (selected) Modifier.background(MoalemYarColors.Gold)
                                        else if (isToday) Modifier.border(1.dp, MoalemYarColors.Gold, CircleShape)
                                        else Modifier
                                    )
                                    .then(if (validDay) Modifier.clickable {
                                        onSelect(formatJalaliDate(displayedYear, displayedMonth, day))
                                    } else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                if (validDay) {
                                    Text(
                                        day.toPersianDigits(),
                                        color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = {
                        onSelect(formatJalaliDate(todayYear, todayMonth, todayDay))
                    }) {
                        Text("رفتن به امروز", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.Ivory) }
        }
    )
}
