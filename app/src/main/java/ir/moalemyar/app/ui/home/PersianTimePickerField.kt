package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

/**
 * انتخابگر ساعت شناور، جمع‌وجور و مدرن:
 * به‌جای بازشدن تمام‌صفحه، در یک کارت مینیمال مرکزی با چرخ روان سه‌ردیفه،
 * دکمه‌های سریع دقیقه، حالت ورود عددی و کشوی اختیاری ساعت‌های پیشنهادی نمایش داده می‌شود.
 */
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
    var selectedHour by remember(initialHour) { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var selectedMinute by remember(initialMinute) { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }
    var keyboardMode by remember { mutableStateOf(false) }
    var showPresets by remember { mutableStateOf(false) }
    var hourText by remember(initialHour) { mutableStateOf(selectedHour.toString().padStart(2, '0')) }
    var minuteText by remember(initialMinute) { mutableStateOf(selectedMinute.toString().padStart(2, '0')) }

    var pendingScrollRequest by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var scrollRequestToken by remember { mutableIntStateOf(0) }

    val distinctPresets = remember(quickPresets) { quickPresets.distinct() }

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

    fun resolvedHour(): Int =
        if (keyboardMode) hourText.toIntOrNull()?.coerceIn(0, 23) ?: selectedHour else selectedHour

    fun resolvedMinute(): Int =
        if (keyboardMode) minuteText.toIntOrNull()?.coerceIn(0, 59) ?: selectedMinute else selectedMinute

    val themeStops = MoalemYarColors.currentAppTheme.nocturnalStops

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MoalemYarColors.ForestDeep,
                shadowElevation = 18.dp,
                border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.36f)),
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 316.dp)
                    .testTag("persian_time_picker_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MoalemYarColors.ForestDeep,
                                    themeStops[0]
                                )
                            )
                        )
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // هدر فشرده تک‌خطی با عنوان، بازه روز و دکمه‌های کوچک ابزار
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Gold.copy(alpha = 0.14f))
                                    .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.38f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = title,
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = persianDayPeriodLabel(resolvedHour()),
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }

                        if (distinctPresets.isNotEmpty()) {
                            IconButton(
                                onClick = { showPresets = !showPresets },
                                modifier = Modifier.testTag("time_picker_presets_toggle")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (showPresets) MoalemYarColors.Gold.copy(alpha = 0.24f)
                                            else Color.White.copy(alpha = 0.06f)
                                        )
                                        .border(
                                            0.7.dp,
                                            if (showPresets) MoalemYarColors.GoldLight
                                            else MoalemYarColors.Gold.copy(alpha = 0.22f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = "ساعت‌های پیشنهادی",
                                        tint = if (showPresets) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                if (keyboardMode) {
                                    val h = resolvedHour()
                                    val m = resolvedMinute()
                                    selectedHour = h
                                    selectedMinute = m
                                    hourText = h.toString().padStart(2, '0')
                                    minuteText = m.toString().padStart(2, '0')
                                    keyboardMode = false
                                } else {
                                    hourText = selectedHour.toString().padStart(2, '0')
                                    minuteText = selectedMinute.toString().padStart(2, '0')
                                    keyboardMode = true
                                }
                            },
                            modifier = Modifier.testTag("time_picker_mode_toggle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (keyboardMode) MoalemYarColors.Gold.copy(alpha = 0.24f)
                                        else Color.White.copy(alpha = 0.06f)
                                    )
                                    .border(
                                        0.7.dp,
                                        if (keyboardMode) MoalemYarColors.GoldLight
                                        else MoalemYarColors.Gold.copy(alpha = 0.22f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (keyboardMode) Icons.Default.Tune else Icons.Default.Keyboard,
                                    contentDescription = if (keyboardMode) "حالت چرخ انتخاب" else "ورود دستی ساعت",
                                    tint = if (keyboardMode) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // بخش اصلی جمع‌وجور: چرخ سه‌ردیفه یا ورود دستی با ارتفاع ثابت و هماهنگ
                    AnimatedContent(
                        targetState = keyboardMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "compact_time_picker_body"
                    ) { isManual ->
                        if (!isManual) {
                            CompactTimeWheel(
                                hour = selectedHour,
                                minute = selectedMinute,
                                cardBg = themeStops[1],
                                scrollRequest = pendingScrollRequest,
                                scrollRequestToken = scrollRequestToken,
                                onHourChanged = { syncHour(it, scrollWheel = false) },
                                onMinuteChanged = { syncMinute(it, scrollWheel = false) }
                            )
                        } else {
                            CompactManualTimePanel(
                                hourText = hourText,
                                minuteText = minuteText,
                                cardBg = themeStops[1],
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
                                onStepHour = { delta -> syncHour(resolvedHour() + delta, scrollWheel = false) },
                                onStepMinute = { delta -> syncMinute(resolvedMinute() + delta, scrollWheel = false) }
                            )
                        }
                    }

                    // میانبر دقیقه‌های ربع‌ساعتی ظریف (ظاهر جمع‌وجور با لمس ۴۸.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val activeMinute = resolvedMinute()
                        listOf(0, 15, 30, 45).forEach { m ->
                            val active = activeMinute == m
                            val bg by animateColorAsState(
                                targetValue = if (active) MoalemYarColors.Gold else Color.White.copy(alpha = 0.06f),
                                animationSpec = spring(),
                                label = "compact_minute_pill_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable { syncMinute(m, scrollWheel = true) },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(
                                            0.7.dp,
                                            if (active) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.2f),
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ":${m.toString().padStart(2, '0')}".toPersianDigits(),
                                        color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory.copy(alpha = 0.88f),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // کشوی اختیاری ساعت‌های پیشنهادی (پیش‌فرض بسته تا پنجره کوچک و تمیز بماند)
                    AnimatedVisibility(
                        visible = showPresets && distinctPresets.isNotEmpty(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            distinctPresets.chunked(3).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        val (ph, pm) = parseHourMinute(preset)
                                        val isCurrent = ph == resolvedHour() && pm == resolvedMinute()
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    syncBoth(ph, pm)
                                                    showPresets = false
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(30.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(
                                                        if (isCurrent) MoalemYarColors.Gold.copy(alpha = 0.22f)
                                                        else MoalemYarColors.Emerald.copy(alpha = 0.42f)
                                                    )
                                                    .border(
                                                        0.7.dp,
                                                        if (isCurrent) MoalemYarColors.GoldLight
                                                        else MoalemYarColors.Gold.copy(alpha = 0.24f),
                                                        RoundedCornerShape(9.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = formatHourMinuteAscii(ph, pm).toPersianDigits(),
                                                    color = if (isCurrent) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                                    fontSize = 11.5.sp,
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (allowClear && onClear != null) {
                            IconButton(
                                onClick = onClear,
                                modifier = Modifier.testTag("time_picker_clear")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF9E2A2B).copy(alpha = 0.22f))
                                        .border(0.7.dp, Color(0xFFFFB4AB).copy(alpha = 0.42f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "پاک کردن ساعت",
                                        tint = Color(0xFFFFB4AB),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("time_picker_cancel")
                        ) {
                            Text(
                                text = "انصراف",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = { onConfirm(resolvedHour(), resolvedMinute()) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoalemYarColors.Gold,
                                contentColor = MoalemYarColors.ForestDeep
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("time_picker_confirm")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "تأیید ${formatHourMinuteAscii(resolvedHour(), resolvedMinute()).toPersianDigits()}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTimeWheel(
    hour: Int,
    minute: Int,
    cardBg: Color,
    scrollRequest: Pair<Int, Int>?,
    scrollRequestToken: Int,
    onHourChanged: (Int) -> Unit,
    onMinuteChanged: (Int) -> Unit
) {
    val itemHeight = 48.dp
    val wheelHeight = itemHeight * 3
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
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(wheelHeight)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                // نوار هایلایت مرکزی شیشه‌ای-طلایی
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MoalemYarColors.Emerald.copy(alpha = 0.48f),
                                    MoalemYarColors.Gold.copy(alpha = 0.16f),
                                    MoalemYarColors.Emerald.copy(alpha = 0.48f)
                                )
                            )
                        )
                        .border(
                            0.9.dp,
                            MoalemYarColors.Gold.copy(alpha = 0.48f),
                            RoundedCornerShape(12.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactWheelColumn(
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
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(20.dp)
                    )
                    CompactWheelColumn(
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

                // محوشوندگی ظریف بالا و پایین
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(cardBg.copy(alpha = 0.94f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, cardBg.copy(alpha = 0.94f))
                            )
                        )
                )

                // برچسب بسیار ظریف ساعت و دقیقه بدون افزایش ارتفاع
                Text(
                    text = "ساعت",
                    color = MoalemYarColors.GoldLight.copy(alpha = 0.58f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 6.dp, top = 4.dp)
                )
                Text(
                    text = "دقیقه",
                    color = MoalemYarColors.GoldLight.copy(alpha = 0.58f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactWheelColumn(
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
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * 3)
    ) {
        items(count = count, key = { it }) { value ->
            val distance by remember(value, itemHeightPx) {
                derivedStateOf {
                    val info = listState.layoutInfo
                    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                    val item = info.visibleItemsInfo.firstOrNull { it.index == value }
                    if (item == null) 1.5f
                    else (abs((item.offset + item.size / 2f) - viewportCenter) / itemHeightPx).coerceIn(0f, 1.8f)
                }
            }
            val isCentered = distance < 0.45f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable(onClick = { onItemTap(value) })
                    .graphicsLayer {
                        val scale = (1.1f - distance * 0.2f).coerceIn(0.8f, 1.1f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - distance * 0.56f).coerceIn(0.22f, 1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.toString().padStart(2, '0').toPersianDigits(),
                    color = if (isCentered) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                    fontSize = 23.sp,
                    fontWeight = if (isCentered) FontWeight.ExtraBold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CompactManualTimePanel(
    hourText: String,
    minuteText: String,
    cardBg: Color,
    onHourTextChange: (String) -> Unit,
    onMinuteTextChange: (String) -> Unit,
    onStepHour: (Int) -> Unit,
    onStepMinute: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 144.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactManualUnit(
                        label = "ساعت",
                        value = hourText,
                        onValueChange = onHourTextChange,
                        onIncrement = { onStepHour(1) },
                        onDecrement = { onStepHour(-1) },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = ":",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    CompactManualUnit(
                        label = "دقیقه",
                        value = minuteText,
                        onValueChange = onMinuteTextChange,
                        onIncrement = { onStepMinute(1) },
                        onDecrement = { onStepMinute(-1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactManualUnit(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = MoalemYarColors.GoldLight.copy(alpha = 0.72f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.42f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value.toPersianDigits(),
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(MoalemYarColors.GoldLight),
                textStyle = TextStyle(
                    color = MoalemYarColors.GoldLight,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDecrement) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MoalemYarColors.Emerald.copy(alpha = 0.55f))
                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.38f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "کاهش $label", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                }
            }
            IconButton(onClick = onIncrement) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MoalemYarColors.Emerald.copy(alpha = 0.55f))
                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.38f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "افزایش $label", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
