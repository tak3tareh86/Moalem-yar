package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun parseHourMinute(raw: String, fallbackHour: Int = 8, fallbackMinute: Int = 0): Pair<Int, Int> {
    val clean = raw.trim().toAsciiDigits()
    val parts = clean.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: fallbackHour.coerceIn(0, 23)
    val m = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: fallbackMinute.coerceIn(0, 59)
    return h to m
}

internal fun formatHourMinuteAscii(hour: Int, minute: Int): String =
    "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:${minute.coerceIn(0, 59).toString().padStart(2, '0')}"

private fun persianDayPeriodLabel(hour: Int): String = when (hour) {
    in 0..4 -> "بامداد"
    in 5..11 -> "صبح"
    12 -> "ظهر"
    in 13..16 -> "بعدازظهر"
    in 17..19 -> "عصر"
    else -> "شب"
}

@Composable
internal fun PersianTimePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "۰۸:۰۰",
    dialogTitle: String = "انتخاب ساعت",
    defaultHour: Int = 8,
    defaultMinute: Int = 0,
    allowClear: Boolean = false,
    quickPresets: List<String> = emptyList(),
    isError: Boolean = false,
    fieldColors: TextFieldColors? = null,
    testTag: String? = null
) {
    var showPicker by remember { mutableStateOf(false) }
    val isLightSurface = fieldColors != null
    val iconTint = if (isLightSurface) MoalemYarColors.Emerald else MoalemYarColors.GoldLight
    val displayText = value.trim().toAsciiDigits().toPersianDigits()

    Box(modifier = modifier) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text(placeholder, fontSize = 11.5.sp) },
            singleLine = true,
            isError = isError,
            colors = fieldColors ?: myClassFieldColors(),
            trailingIcon = {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (isLightSurface) MoalemYarColors.Emerald.copy(alpha = 0.12f)
                            else MoalemYarColors.Gold.copy(alpha = 0.18f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = "انتخاب زمان",
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showPicker = true }
        )
    }

    if (showPicker) {
        val (initH, initM) = parseHourMinute(value, defaultHour, defaultMinute)
        PersianTimePickerDialog(
            initialHour = initH,
            initialMinute = initM,
            title = dialogTitle,
            allowClear = allowClear && value.isNotBlank(),
            quickPresets = quickPresets,
            onConfirm = { h, m ->
                onValueChange(formatHourMinuteAscii(h, m))
                showPicker = false
            },
            onClear = {
                onValueChange("")
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersianTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
    title: String = "انتخاب ساعت",
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null,
    quickPresets: List<String> = emptyList()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var selectedHour by remember(initialHour) { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var selectedMinute by remember(initialMinute) { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }
    var keyboardMode by remember { mutableStateOf(false) }
    var hourText by remember(initialHour) { mutableStateOf(selectedHour.toString().padStart(2, '0')) }
    var minuteText by remember(initialMinute) { mutableStateOf(selectedMinute.toString().padStart(2, '0')) }

    // همگام‌سازی دکمه‌های میانبر با چرخ اسکرول
    var pendingScrollRequest by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var scrollRequestToken by remember { mutableIntStateOf(0) }

    fun syncHour(h: Int, scrollWheel: Boolean = false) {
        val safe = ((h % 24) + 24) % 24
        selectedHour = safe
        hourText = safe.toString().padStart(2, '0')
        if (scrollWheel && !keyboardMode) {
            pendingScrollRequest = safe to selectedMinute
            scrollRequestToken++
        }
    }

    fun syncMinute(m: Int, scrollWheel: Boolean = false) {
        val safe = ((m % 60) + 60) % 60
        selectedMinute = safe
        minuteText = safe.toString().padStart(2, '0')
        if (scrollWheel && !keyboardMode) {
            pendingScrollRequest = selectedHour to safe
            scrollRequestToken++
        }
    }

    fun syncBoth(h: Int, m: Int) {
        val safeH = ((h % 24) + 24) % 24
        val safeM = ((m % 60) + 60) % 60
        selectedHour = safeH
        selectedMinute = safeM
        hourText = safeH.toString().padStart(2, '0')
        minuteText = safeM.toString().padStart(2, '0')
        if (!keyboardMode) {
            pendingScrollRequest = safeH to safeM
            scrollRequestToken++
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MoalemYarColors.ForestDeep,
        contentColor = MoalemYarColors.Ivory,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 4.5.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Gold.copy(alpha = 0.5f))
            )
        },
        modifier = Modifier.testTag("persian_time_picker_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 4.dp, bottom = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // هدر تمیز و مدرن با نمایش زمان انتخابی و بازه روز
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Gold.copy(alpha = 0.16f))
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            color = MoalemYarColors.GoldLight,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatHourMinuteAscii(selectedHour, selectedMinute).toPersianDigits(),
                                color = MoalemYarColors.Ivory,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MoalemYarColors.Emerald
                            ) {
                                Text(
                                    text = persianDayPeriodLabel(selectedHour),
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("time_picker_close")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن انتخاب ساعت",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // سوئیچر مدرن دو حالته: چرخ اسکرول / ورود دستی
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.22f),
                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("time_picker_mode_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeSegmentButton(
                        label = "چرخ انتخاب",
                        icon = Icons.Default.Tune,
                        selected = !keyboardMode,
                        onClick = {
                            if (keyboardMode) {
                                val h = hourText.toIntOrNull()?.coerceIn(0, 23) ?: selectedHour
                                val m = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: selectedMinute
                                selectedHour = h
                                selectedMinute = m
                                hourText = h.toString().padStart(2, '0')
                                minuteText = m.toString().padStart(2, '0')
                                keyboardMode = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ModeSegmentButton(
                        label = "ورود دستی",
                        icon = Icons.Default.Keyboard,
                        selected = keyboardMode,
                        onClick = {
                            if (!keyboardMode) {
                                hourText = selectedHour.toString().padStart(2, '0')
                                minuteText = selectedMinute.toString().padStart(2, '0')
                                keyboardMode = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // بدنه اصلی: چرخ اسکرول روان یا ورود عددی دستی
            AnimatedContent(
                targetState = keyboardMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "time_picker_mode_content"
            ) { isManual ->
                if (!isManual) {
                    PersianDualTimeWheel(
                        hour = selectedHour,
                        minute = selectedMinute,
                        scrollRequest = pendingScrollRequest,
                        scrollRequestToken = scrollRequestToken,
                        onHourChanged = { syncHour(it, scrollWheel = false) },
                        onMinuteChanged = { syncMinute(it, scrollWheel = false) }
                    )
                } else {
                    ManualTimeInputPanel(
                        hourText = hourText,
                        minuteText = minuteText,
                        onHourTextChange = { raw ->
                            val digits = raw.toAsciiDigits().filter { it.isDigit() }.take(2)
                            hourText = digits
                            digits.toIntOrNull()?.takeIf { it in 0..23 }?.let { selectedHour = it }
                        },
                        onMinuteTextChange = { raw ->
                            val digits = raw.toAsciiDigits().filter { it.isDigit() }.take(2)
                            minuteText = digits
                            digits.toIntOrNull()?.takeIf { it in 0..59 }?.let { selectedMinute = it }
                        },
                        onStepHour = { delta -> syncHour(selectedHour + delta, scrollWheel = false) },
                        onStepMinute = { delta -> syncMinute(selectedMinute + delta, scrollWheel = false) }
                    )
                }
            }

            // میانبر دقیقه‌های پرکاربرد (تک‌ضربه بدون اسکرول افقی)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0, 15, 30, 45).forEach { m ->
                    val active = selectedMinute == m
                    val bg by animateColorAsState(
                        targetValue = if (active) MoalemYarColors.Gold else MoalemYarColors.Emerald.copy(alpha = 0.5f),
                        animationSpec = spring(),
                        label = "minute_chip_bg"
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { syncMinute(m, scrollWheel = true) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ":${m.toString().padStart(2, '0')}".toPersianDigits(),
                                color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // ساعت‌های پیشنهادی در شبکه ۳ ستونه مرتب (بدون اسکرول افقی)
            if (quickPresets.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ساعت‌های پیشنهادی:",
                        color = MoalemYarColors.GoldLight.copy(alpha = 0.9f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    quickPresets.distinct().chunked(3).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val (ph, pm) = parseHourMinute(preset)
                                val isCurrent = ph == selectedHour && pm == selectedMinute
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) MoalemYarColors.Gold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(
                                        width = if (isCurrent) 1.2.dp else 0.8.dp,
                                        color = if (isCurrent) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable { syncBoth(ph, pm) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = formatHourMinuteAscii(ph, pm).toPersianDigits(),
                                            color = if (isCurrent) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowPresets.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // نوار دکمه‌های اقدام پایین
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allowClear && onClear != null) {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                runCatching { sheetState.hide() }
                                onClear()
                            }
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF9E2A2B).copy(alpha = 0.22f))
                            .border(0.9.dp, Color(0xFFFFB4AB).copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                            .testTag("time_picker_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "پاک کردن ساعت",
                            tint = Color(0xFFFFB4AB),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            runCatching { sheetState.hide() }
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("time_picker_cancel")
                ) {
                    Text(
                        text = "انصراف",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val finalH = if (keyboardMode) {
                            hourText.toIntOrNull()?.coerceIn(0, 23) ?: selectedHour
                        } else selectedHour
                        val finalM = if (keyboardMode) {
                            minuteText.toIntOrNull()?.coerceIn(0, 59) ?: selectedMinute
                        } else selectedMinute
                        coroutineScope.launch {
                            runCatching { sheetState.hide() }
                            onConfirm(finalH, finalM)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Gold,
                        contentColor = MoalemYarColors.ForestDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("time_picker_confirm")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "تأیید ${formatHourMinuteAscii(
                            if (keyboardMode) hourText.toIntOrNull()?.coerceIn(0, 23) ?: selectedHour else selectedHour,
                            if (keyboardMode) minuteText.toIntOrNull()?.coerceIn(0, 59) ?: selectedMinute else selectedMinute
                        ).toPersianDigits()}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MoalemYarColors.Gold else Color.Transparent,
        animationSpec = spring(),
        label = "mode_segment_bg"
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory.copy(alpha = 0.78f),
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PersianDualTimeWheel(
    hour: Int,
    minute: Int,
    scrollRequest: Pair<Int, Int>?,
    scrollRequestToken: Int,
    onHourChanged: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit
) {
    val itemHeight = 48.dp
    val wheelHeight = itemHeight * 5
    val wheelCardBg = Color(0xFF0B221D)
    val hourListState = rememberLazyListState(initialFirstVisibleItemIndex = hour.coerceIn(0, 23))
    val minuteListState = rememberLazyListState(initialFirstVisibleItemIndex = minute.coerceIn(0, 59))
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(scrollRequestToken) {
        val req = scrollRequest ?: return@LaunchedEffect
        val (targetH, targetM) = req
        launch { hourListState.animateScrollToItem(targetH.coerceIn(0, 23)) }
        launch { minuteListState.animateScrollToItem(targetM.coerceIn(0, 59)) }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = wheelCardBg,
        border = BorderStroke(1.dp, MoalemYarColors.Gold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ساعت",
                        color = MoalemYarColors.GoldLight.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(24.dp))
                    Text(
                        text = "دقیقه",
                        color = MoalemYarColors.GoldLight.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(wheelHeight),
                    contentAlignment = Alignment.Center
                ) {
                    // نوار طلایی-زمردی هایلایت برای ردیف مرکزی
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MoalemYarColors.Emerald.copy(alpha = 0.52f),
                                        MoalemYarColors.Gold.copy(alpha = 0.18f),
                                        MoalemYarColors.Emerald.copy(alpha = 0.52f)
                                    )
                                )
                            )
                            .border(
                                width = 1.1.dp,
                                color = MoalemYarColors.Gold.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp)
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WheelColumn(
                            count = 24,
                            itemHeight = itemHeight,
                            listState = hourListState,
                            onValueSelected = onHourChanged,
                            onItemTap = { idx ->
                                onHourChanged(idx)
                                coroutineScope.launch { hourListState.animateScrollToItem(idx) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("time_picker_hour_wheel")
                        )
                        Text(
                            text = ":",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(24.dp)
                        )
                        WheelColumn(
                            count = 60,
                            itemHeight = itemHeight,
                            listState = minuteListState,
                            onValueSelected = onMinuteChanged,
                            onItemTap = { idx ->
                                onMinuteChanged(idx)
                                coroutineScope.launch { minuteListState.animateScrollToItem(idx) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("time_picker_minute_wheel")
                        )
                    }

                    // محوشوندگی نرم بالا و پایین برای حس سه‌بعدی چرخ
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight * 1.6f)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(wheelCardBg, wheelCardBg.copy(alpha = 0.65f), Color.Transparent)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight * 1.6f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, wheelCardBg.copy(alpha = 0.65f), wheelCardBg)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun WheelColumn(
    count: Int,
    itemHeight: Dp,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onValueSelected: (Int) -> Unit,
    onItemTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState, snapPosition = SnapPosition.Center)

    val centerIndex by remember(itemHeightPx, count) {
        derivedStateOf {
            val info = listState.layoutInfo
            val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
            val closest = info.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2f) - viewportCenter)
            }
            (closest?.index ?: listState.firstVisibleItemIndex).coerceIn(0, count - 1)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                onValueSelected(idx)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
    }

    LazyColumn(
        state = listState,
        flingBehavior = snapFling,
        contentPadding = PaddingValues(vertical = itemHeight * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * 5)
    ) {
        items(count = count, key = { it }) { value ->
            val distance by remember(value, itemHeightPx) {
                derivedStateOf {
                    val info = listState.layoutInfo
                    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                    val item = info.visibleItemsInfo.firstOrNull { it.index == value }
                    if (item == null) 2f
                    else (abs((item.offset + item.size / 2f) - viewportCenter) / itemHeightPx).coerceIn(0f, 2.5f)
                }
            }
            val isCentered = distance < 0.45f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(onClick = { onItemTap(value) })
                    .graphicsLayer {
                        val scale = (1.12f - distance * 0.16f).coerceIn(0.76f, 1.12f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - distance * 0.36f).coerceIn(0.24f, 1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.toString().padStart(2, '0').toPersianDigits(),
                    color = if (isCentered) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                    fontSize = 24.sp,
                    fontWeight = if (isCentered) FontWeight.ExtraBold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ManualTimeInputPanel(
    hourText: String,
    minuteText: String,
    onHourTextChange: (String) -> Unit,
    onMinuteTextChange: (String) -> Unit,
    onStepHour: (Int) -> Unit,
    onStepMinute: (Int) -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MoalemYarColors.GoldLight,
        unfocusedTextColor = MoalemYarColors.Ivory,
        focusedBorderColor = MoalemYarColors.Gold,
        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.35f),
        focusedLabelColor = MoalemYarColors.GoldLight,
        unfocusedLabelColor = MoalemYarColors.Ivory.copy(alpha = 0.65f),
        cursorColor = MoalemYarColors.GoldLight,
        focusedContainerColor = Color.Black.copy(alpha = 0.25f),
        unfocusedContainerColor = Color.Black.copy(alpha = 0.18f)
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0B221D),
        border = BorderStroke(1.dp, MoalemYarColors.Gold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DarkUnitStepper(
                    value = hourText,
                    label = "ساعت (۰۰-۲۳)",
                    colors = fieldColors,
                    onValueChange = onHourTextChange,
                    onIncrement = { onStepHour(1) },
                    onDecrement = { onStepHour(-1) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ":",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                DarkUnitStepper(
                    value = minuteText,
                    label = "دقیقه (۰۰-۵۹)",
                    colors = fieldColors,
                    onValueChange = onMinuteTextChange,
                    onIncrement = { onStepMinute(1) },
                    onDecrement = { onStepMinute(-1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DarkUnitStepper(
    value: String,
    label: String,
    colors: TextFieldColors,
    onValueChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onIncrement) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Emerald.copy(alpha = 0.55f))
                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "افزایش $label",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        OutlinedTextField(
            value = value.toPersianDigits(),
            onValueChange = onValueChange,
            singleLine = true,
            label = { Text(label, fontSize = 10.sp, maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            textStyle = TextStyle(
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            ),
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        IconButton(onClick = onDecrement) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Emerald.copy(alpha = 0.55f))
                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "کاهش $label",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
