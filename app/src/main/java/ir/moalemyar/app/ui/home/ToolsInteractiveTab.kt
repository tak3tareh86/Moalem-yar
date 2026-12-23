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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassGroupSummary
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.toolsInteractiveTabItems(
    activeClass: LocalClass?,
    students: List<LocalStudent>,
    groups: List<ClassGroupSummary>,
    absentTodayIds: Set<Long>,
    excludeAbsentToday: Boolean,
    onToggleExcludeAbsent: (Boolean) -> Unit,
    isStopwatchMode: Boolean,
    timerRunning: Boolean,
    timerSecondsLeft: Int,
    selectedPresetMinutes: Int,
    stopwatchSeconds: Int,
    timerMuted: Boolean,
    onToggleTimerMuted: () -> Unit,
    onAdjustTimerMinutes: (Int) -> Unit,
    drawnStudentIds: Set<Long>,
    pickedStudent: LocalStudent?,
    teamScores: Map<String, Int>,
    noiseLevel: Int,
    onNoiseLevelChange: (Int) -> Unit,
    onToggleTimerMode: (Boolean) -> Unit,
    onSelectPresetMinutes: (Int) -> Unit,
    onToggleTimerRun: () -> Unit,
    onResetTimer: () -> Unit,
    onPickFairStudent: () -> Unit,
    onResetDrawRound: () -> Unit,
    onAwardStarPicked: (LocalStudent) -> Unit,
    onAdjustTeamScore: (String, Int) -> Unit,
    onAwardStarWinningGroups: () -> Unit,
    onResetTeamScores: () -> Unit
) {
    // ۱. تایمر و کرنومتر کلاس (کشویی: با لمس هدر باز و بسته می‌شود)
    item {
        var timerCardExpanded by rememberSaveable { mutableStateOf(false) }
        val displaySec = if (isStopwatchMode) stopwatchSeconds else timerSecondsLeft
        val mins = (displaySec / 60).toString().padStart(2, '0')
        val secs = (displaySec % 60).toString().padStart(2, '0')
        val liveClockText = "$mins:$secs".toPersianDigits()
        val modeLabel = if (isStopwatchMode) "کرنومتر" else "زمان‌سنج معکوس"
        val statusSuffix = if (timerRunning) " • در حال اجرا" else ""

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { timerCardExpanded = !timerCardExpanded }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("tools_timer_card_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (timerRunning) MoalemYarColors.Gold.copy(alpha = 0.22f)
                                else MoalemYarColors.Emerald.copy(alpha = 0.72f)
                            )
                            .border(
                                0.9.dp,
                                MoalemYarColors.Gold.copy(alpha = if (timerRunning) 0.9f else 0.5f),
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "زمان‌سنج معکوس و کرنومتر",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$modeLabel • $liveClockText$statusSuffix",
                            color = if (timerRunning) MoalemYarColors.GoldLight.copy(alpha = 0.92f)
                            else MoalemYarColors.Ivory.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            fontWeight = if (timerRunning) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MoalemYarColors.Forest.copy(alpha = 0.85f))
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = if (timerCardExpanded) "جمع کردن کارت زمان‌سنج" else "باز کردن کارت زمان‌سنج",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(if (timerCardExpanded) 180f else 0f)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = timerCardExpanded,
                    enter = fadeIn(tween(150)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(190))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ModernSubSegmentedToggle(
                            options = listOf("زمان‌سنج معکوس", "کرنومتر"),
                            selectedIndex = if (isStopwatchMode) 1 else 0,
                            onSelect = { onToggleTimerMode(it == 1) }
                        )
                    }
                    IconButton(
                        onClick = onToggleTimerMuted,
                        modifier = Modifier.testTag("tools_timer_mute_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (timerMuted) MoalemYarColors.Forest
                                    else MoalemYarColors.Emerald.copy(alpha = 0.8f)
                                )
                                .border(
                                    0.8.dp,
                                    MoalemYarColors.Gold.copy(alpha = if (timerMuted) 0.35f else 0.7f),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (timerMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (timerMuted) "فعال کردن صدای پایان زمان" else "بی‌صدا کردن پایان زمان",
                                tint = if (timerMuted) MoalemYarColors.Ivory.copy(alpha = 0.7f) else MoalemYarColors.GoldLight,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isStopwatchMode) {
                        IconButton(
                            onClick = { onAdjustTimerMinutes(-1) },
                            modifier = Modifier.testTag("tools_timer_minus_min")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Forest)
                                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "کاهش یک دقیقه", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text(
                        text = "$mins:$secs".toPersianDigits(),
                        color = if (!isStopwatchMode && timerSecondsLeft == 0) MoalemYarColors.Gold else MoalemYarColors.GoldLight,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("tools_timer_display")
                    )
                    if (!isStopwatchMode) {
                        IconButton(
                            onClick = { onAdjustTimerMinutes(1) },
                            modifier = Modifier.testTag("tools_timer_plus_min")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Emerald)
                                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "افزایش یک دقیقه", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (!isStopwatchMode) {
                    var presetDropdownExpanded by remember { mutableStateOf(false) }
                    val timerPresets = listOf(1, 3, 5, 10, 15, 20, 30, 45)

                    Text(
                        text = if (timerMuted) "هشدار پایان زمان: بی‌صدا" else "هشدار پایان زمان: صدا و لرزش فعال",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                        fontSize = 10.5.sp
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest)
                                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .clickable { presetDropdownExpanded = !presetDropdownExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("tools_timer_preset_dropdown"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "زمان‌های آماده",
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "زمان آماده: ${selectedPresetMinutes.toPersianDigits()} دقیقه",
                                    color = MoalemYarColors.Ivory,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (presetDropdownExpanded) "بستن زمان‌ها" else "انتخاب زمان آماده",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (presetDropdownExpanded) 180f else 0f)
                            )
                        }

                        AnimatedVisibility(
                            visible = presetDropdownExpanded,
                            enter = fadeIn(tween(150)) + expandVertically(tween(200)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.92f))
                                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                timerPresets.chunked(4).forEach { rowMins ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowMins.forEach { min ->
                                            val isSelected = selectedPresetMinutes == min && !timerRunning && timerSecondsLeft == min * 60
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isSelected) MoalemYarColors.Gold
                                                        else MoalemYarColors.Emerald.copy(alpha = 0.65f)
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.1.dp else 0.7.dp,
                                                        color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        onSelectPresetMinutes(min)
                                                        presetDropdownExpanded = false
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                                                    .testTag("tools_timer_preset_$min"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${min.toPersianDigits()} دقیقه",
                                                    color = if (isSelected) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onToggleTimerRun,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tools_timer_toggle")
                    ) {
                        Icon(
                            if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(if (timerRunning) "توقف" else "شروع", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = onResetTimer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tools_timer_reset")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "بازنشانی زمان",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("بازنشانی", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                    }
                }
                    }
                }
            }
        }
    }

    // ۲. چراغ سکوت کلاسی (بدون میکروفون و بدون نیاز به مجوز)
    item {
        val (activeLabel, activeHint, activeColor) = when (noiseLevel) {
            0 -> Triple("سبز • گفت‌وگوی آزاد", "مناسب کار گروهی و تبادل نظر با صدای معمولی.", Color(0xFF2E7D32))
            1 -> Triple("زرد • زمزمه آرام", "فقط هم‌صحبتی آرام با هم‌میزی برای تمرکز بهتر.", Color(0xFFD49A1F))
            else -> Triple("قرمز • سکوت کامل", "مناسب آزمون، روان‌خوانی یا توضیح مهم معلم.", Color(0xFFB33939))
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "چراغ راهنمای سکوت کلاس",
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        "لمسی و آفلاین",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(activeColor.copy(alpha = 0.12f))
                        .border(1.dp, activeColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .border(2.dp, Color.White, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeLabel, color = activeColor, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Text(activeHint, color = MoalemYarColors.ForestDeep.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(0, "سبز", Color(0xFF2E7D32)),
                        Triple(1, "زرد", Color(0xFFD49A1F)),
                        Triple(2, "قرمز", Color(0xFFB33939))
                    ).forEach { (lvl, lbl, col) ->
                        val picked = noiseLevel == lvl
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) col else MoalemYarColors.Cream)
                                .border(1.dp, if (picked) col else MoalemYarColors.MutedInk.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable { onNoiseLevelChange(lvl) }
                                .padding(horizontal = 8.dp)
                                .testTag("tools_noise_level_$lvl"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (picked) Color.White else col)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                lbl,
                                color = if (picked) Color.White else MoalemYarColors.ForestDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // ۳. قرعه‌کشی و نوبت‌دهی منصفانه
    item {
        val eligibleStudents = if (excludeAbsentToday) students.filter { it.id !in absentTodayIds } else students
        val drawnInPool = eligibleStudents.count { it.id in drawnStudentIds }
        val excludedCount = students.count { it.id in absentTodayIds }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "قرعه‌کشی و نوبت‌دهی منصفانه",
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    if (eligibleStudents.isNotEmpty()) {
                        Text(
                            "${drawnInPool.toPersianDigits()} از ${eligibleStudents.size.toPersianDigits()} نوبت",
                            color = MoalemYarColors.Emerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                if (activeClass == null || students.isEmpty()) {
                    Text(
                        "برای قرعه‌کشی، کلاس فعالی انتخاب کنید که دارای دانش‌آموز باشد.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 12.sp
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.06f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "حذف غایبین امروز از قرعه‌کشی",
                                color = MoalemYarColors.ForestDeep,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            )
                            Text(
                                if (excludedCount > 0) "${excludedCount.toPersianDigits()} دانش‌آموز امروز غایب/موجه ثبت شده‌اند"
                                else "امروز غیبتی در دفتر حضوروغیاب ثبت نشده است",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = excludeAbsentToday,
                            onCheckedChange = onToggleExcludeAbsent,
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald),
                            modifier = Modifier.testTag("tools_draw_exclude_absent")
                        )
                    }

                    if (pickedStudent != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MoalemYarColors.Emerald)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("نوبت انتخاب‌شده:", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp)
                                Text(
                                    "${pickedStudent.firstName} ${pickedStudent.lastName}",
                                    color = MoalemYarColors.OnDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onAwardStarPicked(pickedStudent) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoalemYarColors.Gold,
                                    contentColor = MoalemYarColors.ForestDeep
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tools_draw_award_star")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ستاره", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (eligibleStudents.isEmpty()) {
                        Text(
                            "همه دانش‌آموزان این کلاس امروز غایب ثبت شده‌اند. گزینه حذف غایبین را خاموش کنید یا حضوروغیاب را بررسی کنید.",
                            color = Color(0xFF9E2A2B),
                            fontSize = 11.5.sp
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickFairStudent,
                            enabled = eligibleStudents.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoalemYarColors.Emerald,
                                contentColor = MoalemYarColors.GoldLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tools_pick_student")
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("انتخاب دانش‌آموز بعدی", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onResetDrawRound,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tools_draw_reset")
                        ) {
                            Text("دور جدید", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }

    // ۴. تخته امتیاز و بازی‌وارسازی کلاسی (ذخیره خودکار)
    item {
        val teamNames = if (groups.isNotEmpty()) groups.map { it.title } else listOf("گروه ۱", "گروه ۲", "گروه ۳", "گروه ۴")
        val maxScore = teamNames.maxOfOrNull { teamScores[it] ?: 0 } ?: 0
        val hasRealLeadingGroup = groups.isNotEmpty() && maxScore > 0 && groups.any { (teamScores[it.title] ?: 0) == maxScore && it.memberIds.isNotEmpty() }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "تخته امتیاز گروه‌های کلاسی",
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Text(
                            if (groups.isNotEmpty()) "متصل به گروه‌های واقعی کلاس • ذخیره خودکار"
                            else "حالت سریع ۴ گروهی • ذخیره خودکار",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.sp
                        )
                    }
                    OutlinedButton(
                        onClick = onResetTeamScores,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tools_team_reset")
                    ) {
                        Text("صفر کردن", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                    }
                }
                teamNames.forEach { team ->
                    val score = teamScores[team] ?: 0
                    val isLeader = maxScore > 0 && score == maxScore
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isLeader) MoalemYarColors.Gold.copy(alpha = 0.22f)
                                else MoalemYarColors.ForestDeep.copy(alpha = 0.08f)
                            )
                            .border(
                                if (isLeader) 1.dp else 0.dp,
                                if (isLeader) MoalemYarColors.Gold else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isLeader) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = "گروه برتر",
                                    tint = MoalemYarColors.GoldDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                team,
                                color = MoalemYarColors.ForestDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onAdjustTeamScore(team, -1) }) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(MoalemYarColors.Cream),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "کاهش امتیاز $team", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(17.dp))
                                }
                            }
                            Text(
                                text = score.toPersianDigits(),
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(onClick = { onAdjustTeamScore(team, 1) }) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(MoalemYarColors.Emerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "افزایش امتیاز $team", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
                if (hasRealLeadingGroup) {
                    Button(
                        onClick = onAwardStarWinningGroups,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tools_award_winning_group")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("اهدای ستاره تشویقی به اعضای گروه برتر", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
