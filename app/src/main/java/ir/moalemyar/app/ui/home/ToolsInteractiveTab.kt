package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
    isStopwatchMode: Boolean,
    timerRunning: Boolean,
    timerSecondsLeft: Int,
    stopwatchSeconds: Int,
    drawnStudentIds: Set<Long>,
    pickedStudent: LocalStudent?,
    teamScores: Map<String, Int>,
    onToggleTimerMode: (Boolean) -> Unit,
    onSelectPresetMinutes: (Int) -> Unit,
    onToggleTimerRun: () -> Unit,
    onResetTimer: () -> Unit,
    onPickFairStudent: () -> Unit,
    onResetDrawRound: () -> Unit,
    onAwardStarPicked: (LocalStudent) -> Unit,
    onAdjustTeamScore: (String, Int) -> Unit,
    onResetTeamScores: () -> Unit
) {
    // ۱. تایمر و کرنومتر کلاس
    item {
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
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ModernSubSegmentedToggle(
                    options = listOf("زمان‌سنج معکوس", "کرنومتر"),
                    selectedIndex = if (isStopwatchMode) 1 else 0,
                    onSelect = { onToggleTimerMode(it == 1) }
                )

                val displaySec = if (isStopwatchMode) stopwatchSeconds else timerSecondsLeft
                val mins = (displaySec / 60).toString().padStart(2, '0')
                val secs = (displaySec % 60).toString().padStart(2, '0')
                Text(
                    text = "$mins:$secs".toPersianDigits(),
                    color = if (!isStopwatchMode && timerSecondsLeft == 0) MoalemYarColors.Gold else MoalemYarColors.GoldLight,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("tools_timer_display")
                )

                if (!isStopwatchMode) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 5, 10, 15, 30, 45).forEach { min ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MoalemYarColors.Emerald.copy(alpha = 0.72f))
                                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable { onSelectPresetMinutes(min) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${min.toPersianDigits()} دقیقه", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onToggleTimerRun,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("tools_timer_toggle")
                    ) {
                        Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (timerRunning) "توقف" else "شروع", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onResetTimer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 46.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "بازنشانی زمان", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("صفر کردن", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }

    // ۲. قرعه‌کشی و نوبت‌دهی منصفانه
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("قرعه‌کشی و نوبت‌دهی منصفانه", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    if (students.isNotEmpty()) {
                        Text(
                            "${drawnStudentIds.size.toPersianDigits()} از ${students.size.toPersianDigits()} نوبت",
                            color = MoalemYarColors.Emerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                if (activeClass == null || students.isEmpty()) {
                    Text("برای قرعه‌کشی، کلاس فعالی انتخاب کنید که دارای دانش‌آموز باشد.", color = MoalemYarColors.MutedInk, fontSize = 12.sp)
                } else {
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
                                Text("${pickedStudent.firstName} ${pickedStudent.lastName}", color = MoalemYarColors.OnDark, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }
                            Button(
                                onClick = { onAwardStarPicked(pickedStudent) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("ستاره", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickFairStudent,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("tools_pick_student")
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("انتخاب دانش‌آموز بعدی", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onResetDrawRound, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 46.dp)) {
                            Text("دور جدید", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    // ۳. تخته امتیاز و بازی‌وارسازی کلاسی
    item {
        val teamNames = if (groups.isNotEmpty()) groups.map { it.title } else listOf("گروه ۱", "گروه ۲", "گروه ۳", "گروه ۴")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تخته امتیاز گروه‌های کلاسی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    OutlinedButton(onClick = onResetTeamScores, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("صفر کردن", color = MoalemYarColors.ForestDeep, fontSize = 10.5.sp)
                    }
                }
                teamNames.forEach { team ->
                    val score = teamScores[team] ?: 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.08f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(team, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { onAdjustTeamScore(team, -1) },
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(MoalemYarColors.Cream)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "کاهش امتیاز", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = score.toPersianDigits(),
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            IconButton(
                                onClick = { onAdjustTeamScore(team, 1) },
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(MoalemYarColors.Emerald)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "افزایش امتیاز", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
