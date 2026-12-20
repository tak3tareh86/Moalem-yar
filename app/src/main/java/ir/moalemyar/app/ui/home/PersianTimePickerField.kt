package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun parseHourMinute(raw: String, fallbackHour: Int = 8, fallbackMinute: Int = 0): Pair<Int, Int> {
    val clean = raw.trim().toAsciiDigits()
    val parts = clean.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: fallbackHour.coerceIn(0, 23)
    val m = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: fallbackMinute.coerceIn(0, 59)
    return h to m
}

internal fun formatHourMinuteAscii(hour: Int, minute: Int): String =
    "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:${minute.coerceIn(0, 59).toString().padStart(2, '0')}"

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
                            else MoalemYarColors.Gold.copy(alpha = 0.16f)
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

private enum class TimePickerFieldFocus {
    HOUR,
    MINUTE
}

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
    var activeField by remember { mutableStateOf(TimePickerFieldFocus.HOUR) }
    var keyboardMode by remember { mutableStateOf(false) }
    var hourText by remember(initialHour) { mutableStateOf(selectedHour.toString().padStart(2, '0')) }
    var minuteText by remember(initialMinute) { mutableStateOf(selectedMinute.toString().padStart(2, '0')) }

    fun syncHour(h: Int) {
        val safe = ((h % 24) + 24) % 24
        selectedHour = safe
        hourText = safe.toString().padStart(2, '0')
    }

    fun syncMinute(m: Int) {
        val safe = ((m % 60) + 60) % 60
        selectedMinute = safe
        minuteText = safe.toString().padStart(2, '0')
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 380.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = MoalemYarColors.Gold.copy(alpha = 0.25f),
                    spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
                )
                .testTag("persian_time_picker_dialog"),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                    .verticalScroll(rememberScrollState())
            ) {
                // هدر زمردی-طلایی با نمایش دیجیتال ساعت و دقیقه
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarGradients.darkSurface)
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = title,
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (selectedHour < 12) "قبل از ظهر (۲۴ ساعته)" else "بعد از ظهر (۲۴ ساعته)",
                                    color = MoalemYarColors.OnDark.copy(alpha = 0.74f),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("time_picker_close")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "بستن انتخاب ساعت",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // نمایش چپ‌به‌راست HH : MM برای جلوگیری از برعکس شدن ساعت در حالت RTL
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DigitalTimeTile(
                                value = selectedHour.toString().padStart(2, '0').toPersianDigits(),
                                label = "ساعت",
                                active = activeField == TimePickerFieldFocus.HOUR,
                                testTag = "time_picker_hour_tile",
                                onClick = { activeField = TimePickerFieldFocus.HOUR }
                            )
                            Text(
                                text = ":",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            DigitalTimeTile(
                                value = selectedMinute.toString().padStart(2, '0').toPersianDigits(),
                                label = "دقیقه",
                                active = activeField == TimePickerFieldFocus.MINUTE,
                                testTag = "time_picker_minute_tile",
                                onClick = { activeField = TimePickerFieldFocus.MINUTE }
                            )
                        }
                    }
                }

                // بدنه اصلی: صفحه ساعت ۲۴ساعته یا ورود دستی دقیق
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedContent(
                        targetState = keyboardMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "time_picker_input_mode"
                    ) { isKeyboard ->
                        if (!isKeyboard) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (activeField == TimePickerFieldFocus.HOUR) {
                                        "ساعت را روی صفحه لمس کنید (حلقه بیرونی ۱ تا ۱۲، داخلی ۱۳ تا ۰۰)"
                                    } else {
                                        "دقیقه موردنظر را روی صفحه بچرخانید یا لمس کنید"
                                    },
                                    color = MoalemYarColors.MutedInk,
                                    fontSize = 10.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                AnalogClockDial24h(
                                    hour = selectedHour,
                                    minute = selectedMinute,
                                    selectingHour = activeField == TimePickerFieldFocus.HOUR,
                                    onHourChange = { syncHour(it) },
                                    onHourGestureEnd = { activeField = TimePickerFieldFocus.MINUTE },
                                    onMinuteChange = { syncMinute(it) }
                                )
                            }
                        } else {
                            NumericTimeEntryPanel(
                                hour = selectedHour,
                                minute = selectedMinute,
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
                                onStepHour = { syncHour(selectedHour + it) },
                                onStepMinute = { syncMinute(selectedMinute + it) },
                                onPickMinute = { syncMinute(it) }
                            )
                        }
                    }

                    if (quickPresets.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "انتخاب سریع:",
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickPresets.forEach { preset ->
                                    val (ph, pm) = parseHourMinute(preset)
                                    val isCurrent = ph == selectedHour && pm == selectedMinute
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (isCurrent) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                                            .border(
                                                0.9.dp,
                                                if (isCurrent) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                                RoundedCornerShape(11.dp)
                                            )
                                            .clickable {
                                                syncHour(ph)
                                                syncMinute(pm)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = formatHourMinuteAscii(ph, pm).toPersianDigits(),
                                            color = if (isCurrent) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                            fontSize = 12.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // نوار ابزار پایین
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { keyboardMode = !keyboardMode },
                                modifier = Modifier.testTag("time_picker_mode_toggle")
                            ) {
                                Icon(
                                    imageVector = if (keyboardMode) Icons.Default.Schedule else Icons.Default.Keyboard,
                                    contentDescription = if (keyboardMode) "نمای صفحه ساعت" else "ورود عددی ساعت",
                                    tint = MoalemYarColors.ForestDeep
                                )
                            }
                            if (allowClear && onClear != null) {
                                IconButton(
                                    onClick = onClear,
                                    modifier = Modifier.testTag("time_picker_clear")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "پاک کردن ساعت",
                                        tint = Color(0xFFB3261E)
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("time_picker_cancel")
                            ) {
                                Text("انصراف", color = MoalemYarColors.MutedInk, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    val finalH = if (keyboardMode) {
                                        hourText.toIntOrNull()?.coerceIn(0, 23) ?: selectedHour
                                    } else selectedHour
                                    val finalM = if (keyboardMode) {
                                        minuteText.toIntOrNull()?.coerceIn(0, 59) ?: selectedMinute
                                    } else selectedMinute
                                    onConfirm(finalH, finalM)
                                },
                                shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoalemYarColors.Emerald,
                                    contentColor = MoalemYarColors.GoldLight
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("time_picker_confirm")
                            ) {
                                Text("تأیید", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalTimeTile(
    value: String,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(min = 82.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (active) MoalemYarColors.Gold.copy(alpha = 0.22f)
                else MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
            )
            .border(
                width = if (active) 1.6.dp else 0.9.dp,
                color = if (active) MoalemYarColors.Gold else MoalemYarColors.OnDark.copy(alpha = 0.22f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.OnDark,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 34.sp
        )
        Text(
            text = label,
            color = if (active) MoalemYarColors.GoldLight.copy(alpha = 0.85f) else MoalemYarColors.OnDark.copy(alpha = 0.6f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AnalogClockDial24h(
    hour: Int,
    minute: Int,
    selectingHour: Boolean,
    onHourChange: (Int) -> Unit,
    onHourGestureEnd: () -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    val dialBg = MoalemYarColors.Cream
    val dialBorder = MoalemYarColors.Gold.copy(alpha = 0.45f)
    val handColor = MoalemYarColors.Emerald
    val knobColor = MoalemYarColors.Emerald
    val ringDotColor = MoalemYarColors.GoldDeep

    BoxWithConstraints(
        modifier = Modifier
            .size(248.dp)
            .clip(CircleShape)
    ) {
        val density = LocalDensity.current
        val dialSizePx = with(density) { maxWidth.toPx() }
        val center = dialSizePx / 2f
        val outerRadius = dialSizePx * 0.40f
        val innerRadius = dialSizePx * 0.25f

        val isInnerSelected = selectingHour && (hour == 0 || hour in 13..23)
        val selectedAngleDeg = if (selectingHour) {
            (hour % 12) * 30.0 - 90.0
        } else {
            minute * 6.0 - 90.0
        }
        val selectedRadius = if (isInnerSelected) innerRadius else outerRadius
        val selectedAngleRad = selectedAngleDeg * PI / 180.0
        val knobX = center + (selectedRadius * cos(selectedAngleRad)).toFloat()
        val knobY = center + (selectedRadius * sin(selectedAngleRad)).toFloat()
        val knobRadiusPx = with(density) { 18.dp.toPx() }

        fun applyTouch(pos: Offset) {
            val dx = pos.x - center
            val dy = pos.y - center
            val dist = hypot(dx, dy)
            val angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI + 90.0 + 360.0) % 360.0
            if (selectingHour) {
                val slot = ((angleDeg / 30.0).roundToInt()) % 12
                val inner = dist < (outerRadius + innerRadius) / 2f
                val pickedHour = when {
                    inner && slot == 0 -> 0
                    inner -> slot + 12
                    slot == 0 -> 12
                    else -> slot
                }
                onHourChange(pickedHour)
            } else {
                val pickedMinute = ((angleDeg / 6.0).roundToInt()) % 60
                onMinuteChange(pickedMinute)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectingHour) {
                    detectTapGestures { offset ->
                        applyTouch(offset)
                        if (selectingHour) onHourGestureEnd()
                    }
                }
                .pointerInput(selectingHour) {
                    detectDragGestures(
                        onDragStart = { offset -> applyTouch(offset) },
                        onDragEnd = { if (selectingHour) onHourGestureEnd() },
                        onDrag = { change, _ ->
                            change.consume()
                            applyTouch(change.position)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = dialBg, radius = size.minDimension / 2f)
                drawCircle(
                    color = dialBorder,
                    radius = size.minDimension / 2f - 1.dp.toPx(),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
                )

                // نشانگرهای ظریف دقایق روی حاشیه
                if (!selectingHour) {
                    for (tick in 0 until 60) {
                        val a = (tick * 6.0 - 90.0) * PI / 180.0
                        val rOut = outerRadius + 18.dp.toPx()
                        val isMajor = tick % 5 == 0
                        val rIn = rOut - (if (isMajor) 5.dp.toPx() else 2.5.dp.toPx())
                        drawLine(
                            color = ringDotColor.copy(alpha = if (isMajor) 0.45f else 0.18f),
                            start = Offset(center + (rIn * cos(a)).toFloat(), center + (rIn * sin(a)).toFloat()),
                            end = Offset(center + (rOut * cos(a)).toFloat(), center + (rOut * sin(a)).toFloat()),
                            strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
                        )
                    }
                }

                // عقربه انتخاب‌گر
                drawLine(
                    color = handColor,
                    start = Offset(center, center),
                    end = Offset(knobX, knobY),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = handColor, radius = 4.5.dp.toPx(), center = Offset(center, center))
                drawCircle(color = knobColor, radius = knobRadiusPx, center = Offset(knobX, knobY))
                if (!selectingHour && minute % 5 != 0) {
                    drawCircle(color = MoalemYarColors.GoldLight, radius = 3.dp.toPx(), center = Offset(knobX, knobY))
                }
            }

            // اعداد واضح با فونت وزیرمتن روی صفحه ساعت
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val labelBoxPx = with(density) { 36.dp.toPx() }
                if (selectingHour) {
                    // حلقه بیرونی: ۱۲، ۱..۱۱
                    for (slot in 0 until 12) {
                        val value = if (slot == 0) 12 else slot
                        val angle = (slot * 30.0 - 90.0) * PI / 180.0
                        val x = center + (outerRadius * cos(angle)).toFloat() - labelBoxPx / 2f
                        val y = center + (outerRadius * sin(angle)).toFloat() - labelBoxPx / 2f
                        val isSelected = hour == value
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                                .size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = value.toPersianDigits(),
                                color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                    // حلقه داخلی: ۰۰، ۱۳..۲۳
                    for (slot in 0 until 12) {
                        val value = if (slot == 0) 0 else slot + 12
                        val label = if (slot == 0) "۰۰" else value.toPersianDigits()
                        val angle = (slot * 30.0 - 90.0) * PI / 180.0
                        val x = center + (innerRadius * cos(angle)).toFloat() - labelBoxPx / 2f
                        val y = center + (innerRadius * sin(angle)).toFloat() - labelBoxPx / 2f
                        val isSelected = hour == value
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                                .size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.MutedInk,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                } else {
                    for (slot in 0 until 12) {
                        val value = slot * 5
                        val angle = (slot * 30.0 - 90.0) * PI / 180.0
                        val x = center + (outerRadius * cos(angle)).toFloat() - labelBoxPx / 2f
                        val y = center + (outerRadius * sin(angle)).toFloat() - labelBoxPx / 2f
                        val isSelected = minute == value
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                                .size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = value.toString().padStart(2, '0').toPersianDigits(),
                                color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericTimeEntryPanel(
    hour: Int,
    minute: Int,
    hourText: String,
    minuteText: String,
    onHourTextChange: (String) -> Unit,
    onMinuteTextChange: (String) -> Unit,
    onStepHour: (Int) -> Unit,
    onStepMinute: (Int) -> Unit,
    onPickMinute: (Int) -> Unit
) {
    val lightColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MoalemYarColors.ForestDeep,
        unfocusedTextColor = MoalemYarColors.Ink,
        focusedBorderColor = MoalemYarColors.Emerald,
        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.5f),
        focusedLabelColor = MoalemYarColors.Emerald,
        unfocusedLabelColor = MoalemYarColors.MutedInk,
        cursorColor = MoalemYarColors.Emerald
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumericUnitStepper(
                    value = hourText,
                    label = "ساعت (۰۰ تا ۲۳)",
                    colors = lightColors,
                    onValueChange = onHourTextChange,
                    onIncrement = { onStepHour(1) },
                    onDecrement = { onStepHour(-1) },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    ":",
                    color = MoalemYarColors.ForestDeep,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                NumericUnitStepper(
                    value = minuteText,
                    label = "دقیقه (۰۰ تا ۵۹)",
                    colors = lightColors,
                    onValueChange = onMinuteTextChange,
                    onIncrement = { onStepMinute(5) },
                    onDecrement = { onStepMinute(-5) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 15, 30, 45).forEach { m ->
                val active = minute == m
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                        .border(
                            0.9.dp,
                            if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { onPickMinute(m) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ":${m.toString().padStart(2, '0')}".toPersianDigits(),
                        color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
        Text(
            text = "زمان انتخابی: ${formatHourMinuteAscii(hour, minute).toPersianDigits()}",
            color = MoalemYarColors.MutedInk,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun NumericUnitStepper(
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
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onIncrement) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Cream)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "افزایش $label", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
            }
        }
        OutlinedTextField(
            value = value.toPersianDigits(),
            onValueChange = onValueChange,
            singleLine = true,
            label = { Text(label, fontSize = 9.5.sp, maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            ),
            colors = colors,
            modifier = Modifier.fillMaxWidth()
        )
        IconButton(onClick = onDecrement) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Cream)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "کاهش $label", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
            }
        }
    }
}
