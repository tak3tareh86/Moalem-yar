package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DailyAttendanceRecord
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.persianAttendanceStatusLabel
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.modernAttendanceTabItems(
    activeClass: LocalClass?,
    students: List<LocalStudent>,
    activeDateAscii: String,
    todayAscii: String,
    recordsMap: Map<Long, DailyAttendanceRecord>,
    absenceOrLateCounts: Map<Long, Int>,
    isSpeedMode: Boolean,
    statusFilter: String,
    speedStudentIndex: Int,
    speedCompleted: Boolean,
    onShiftDate: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onSelectMode: (Boolean) -> Unit,
    onSelectFilter: (String) -> Unit,
    onMarkAllOrRemainingPresent: () -> Unit,
    onRequestClearDay: () -> Unit,
    onOpenShareReport: () -> Unit,
    onSetStudentStatus: (LocalStudent, String, String) -> Unit,
    onOpenStudentNote: (LocalStudent) -> Unit,
    onSpeedIndexChange: (Int) -> Unit,
    onSpeedCompletedChange: (Boolean) -> Unit,
    onAddClassClick: () -> Unit,
    onGoStudentsTab: () -> Unit
) {
    if (activeClass == null) {
        item {
            EmptyAttendanceCard(
                title = "ابتدا یک کلاس بسازید",
                description = "برای حضور و غیاب حرفه‌ای، ابتدا یک کلاس تعریف کنید.",
                actionLabel = "ثبت کلاس جدید",
                onAction = onAddClassClick,
                testTag = "attendance_empty_add_class"
            )
        }
        return
    }

    if (students.isEmpty()) {
        item {
            EmptyAttendanceCard(
                title = "دانش‌آموزی در کلاس «${activeClass.title}» ثبت نشده است",
                description = "ابتدا فهرست دانش‌آموزان این کلاس را وارد کنید تا حضور و غیاب روزانه فعال شود.",
                actionLabel = "افزودن دانش‌آموز",
                onAction = onGoStudentsTab,
                testTag = "attendance_empty_go_students"
            )
        }
        return
    }

    val markedCount = recordsMap.size
    val presentCount = recordsMap.values.count { it.status == "present" }
    val absentCount = recordsMap.values.count { it.status == "absent" }
    val lateCount = recordsMap.values.count { it.status == "late" }
    val excusedCount = recordsMap.values.count { it.status == "excused" }
    val unmarkedCount = (students.size - markedCount).coerceAtLeast(0)

    item {
        AttendanceDateNavigatorCard(
            activeDateAscii = activeDateAscii,
            todayAscii = todayAscii,
            markedCount = markedCount,
            totalCount = students.size,
            onPrevDay = { onShiftDate(-1) },
            onNextDay = { onShiftDate(1) },
            onJumpToday = onJumpToday,
            onOpenDatePicker = onOpenDatePicker
        )
    }

    item {
        AttendanceModeSwitcher(
            isSpeedMode = isSpeedMode,
            onSelectMode = onSelectMode
        )
    }

    if (isSpeedMode) {
        item {
            SpeedRollCallSpotlight(
                students = students,
                recordsMap = recordsMap,
                absenceOrLateCounts = absenceOrLateCounts,
                currentIndex = speedStudentIndex.coerceIn(0, (students.size - 1).coerceAtLeast(0)),
                isCompleted = speedCompleted,
                presentCount = presentCount,
                absentCount = absentCount,
                lateCount = lateCount,
                excusedCount = excusedCount,
                onSelectStatus = { student, status ->
                    val existingNote = recordsMap[student.id]?.note.orEmpty()
                    onSetStudentStatus(student, status, existingNote)
                    val nextIndex = speedStudentIndex + 1
                    if (nextIndex >= students.size) {
                        onSpeedCompletedChange(true)
                    } else {
                        onSpeedIndexChange(nextIndex)
                    }
                },
                onPrevStudent = {
                    onSpeedCompletedChange(false)
                    onSpeedIndexChange((speedStudentIndex - 1).coerceAtLeast(0))
                },
                onSkipStudent = {
                    val nextIndex = speedStudentIndex + 1
                    if (nextIndex >= students.size) onSpeedCompletedChange(true)
                    else onSpeedIndexChange(nextIndex)
                },
                onStartUnmarked = {
                    val firstUnmarked = students.indexOfFirst { it.id !in recordsMap }
                    onSpeedCompletedChange(false)
                    onSpeedIndexChange(if (firstUnmarked >= 0) firstUnmarked else 0)
                },
                onRestart = {
                    onSpeedCompletedChange(false)
                    onSpeedIndexChange(0)
                },
                onReviewAbsentInList = {
                    onSelectFilter("absent_late")
                    onSelectMode(false)
                },
                onOpenShareReport = onOpenShareReport,
                onOpenStudentNote = onOpenStudentNote
            )
        }
        return
    }

    item {
        AttendanceBatchAndFilterBar(
            studentsCount = students.size,
            markedCount = markedCount,
            unmarkedCount = unmarkedCount,
            presentCount = presentCount,
            absentCount = absentCount,
            lateCount = lateCount,
            excusedCount = excusedCount,
            statusFilter = statusFilter,
            onSelectFilter = onSelectFilter,
            onMarkAllOrRemainingPresent = onMarkAllOrRemainingPresent,
            onOpenShareReport = onOpenShareReport,
            onRequestClearDay = onRequestClearDay
        )
    }

    val filteredStudents = when (statusFilter) {
        "unmarked" -> students.filter { it.id !in recordsMap }
        "present" -> students.filter { recordsMap[it.id]?.status == "present" }
        "absent" -> students.filter { recordsMap[it.id]?.status == "absent" }
        "late" -> students.filter { recordsMap[it.id]?.status == "late" }
        "excused" -> students.filter { recordsMap[it.id]?.status == "excused" }
        "absent_late" -> students.filter {
            val st = recordsMap[it.id]?.status
            st == "absent" || st == "late"
        }
        else -> students
    }

    if (filteredStudents.isEmpty()) {
        item {
            EmptyAttendanceCard(
                title = "دانش‌آموزی در این فیلتر نیست",
                description = "فیلتر را روی «همه» بگذارید تا تمام دانش‌آموزان کلاس نمایش داده شوند.",
                actionLabel = "نمایش همه دانش‌آموزان",
                onAction = { onSelectFilter("all") },
                testTag = "attendance_reset_filter_button"
            )
        }
    } else {
        items(filteredStudents, key = { "att_${it.id}" }) { student ->
            val record = recordsMap[student.id]
            ModernAttendanceStudentCard(
                student = student,
                record = record,
                priorAbsences = absenceOrLateCounts[student.id] ?: 0,
                onSelectStatus = { status ->
                    onSetStudentStatus(student, status, record?.note.orEmpty())
                },
                onOpenNote = { onOpenStudentNote(student) }
            )
        }
    }
}

@Composable
private fun AttendanceDateNavigatorCard(
    activeDateAscii: String,
    todayAscii: String,
    markedCount: Int,
    totalCount: Int,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToday: () -> Unit,
    onOpenDatePicker: () -> Unit
) {
    val isToday = activeDateAscii == todayAscii
    val fullLabel = formatFullPersianDate(parseNumericPersianDate(activeDateAscii))
    val fraction = if (totalCount > 0) markedCount.toFloat() / totalCount.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "attendance_progress"
    )
    val percent = (fraction * 100).toInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevDay,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Forest)
                        .testTag("attendance_prev_day")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "روز قبل",
                        tint = MoalemYarColors.GoldLight
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenDatePicker)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("attendance_date_center"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "تغییر تاریخ",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = fullLabel,
                            color = MoalemYarColors.GoldLight,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isToday) MoalemYarColors.Emerald else MoalemYarColors.Gold.copy(alpha = 0.22f))
                                .clickable(enabled = !isToday, onClick = onJumpToday)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isToday) "امروز" else "بازگشت به امروز",
                                color = if (isToday) MoalemYarColors.GoldLight else MoalemYarColors.Gold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = activeDateAscii.toPersianDigits(),
                            color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                            fontSize = 10.sp
                        )
                    }
                }

                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Forest)
                        .testTag("attendance_next_day")
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "روز بعد",
                        tint = MoalemYarColors.GoldLight
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${markedCount.toPersianDigits()} از ${totalCount.toPersianDigits()} نفر ثبت شده (${percent.toPersianDigits()}٪)",
                        color = MoalemYarColors.Ivory,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (markedCount >= totalCount && totalCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "تکمیل شد",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MoalemYarColors.Forest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (markedCount >= totalCount) MoalemYarGradients.goldAccent
                                else MoalemYarGradients.iconSurface
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceModeSwitcher(
    isSpeedMode: Boolean,
    onSelectMode: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ModePillButton(
            title = "فهرست سریع",
            icon = Icons.Default.FormatListBulleted,
            selected = !isSpeedMode,
            modifier = Modifier.weight(1f).testTag("attendance_mode_list"),
            onClick = { onSelectMode(false) }
        )
        ModePillButton(
            title = "تک‌نفره سریع (خواندن اسامی)",
            icon = Icons.Default.TouchApp,
            selected = isSpeedMode,
            modifier = Modifier.weight(1.25f).testTag("attendance_mode_speed"),
            onClick = { onSelectMode(true) }
        )
    }
}

@Composable
private fun ModePillButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) MoalemYarColors.Emerald else Color.Transparent)
            .border(
                width = if (selected) 0.9.dp else 0.dp,
                color = if (selected) MoalemYarColors.Gold.copy(alpha = 0.75f) else Color.Transparent,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.78f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.size(5.dp))
        Text(
            text = title,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AttendanceBatchAndFilterBar(
    studentsCount: Int,
    markedCount: Int,
    unmarkedCount: Int,
    presentCount: Int,
    absentCount: Int,
    lateCount: Int,
    excusedCount: Int,
    statusFilter: String,
    onSelectFilter: (String) -> Unit,
    onMarkAllOrRemainingPresent: () -> Unit,
    onOpenShareReport: () -> Unit,
    onRequestClearDay: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val partialMarked = markedCount in 1 until studentsCount
    val batchLabel = if (partialMarked) {
        "بقیه حاضرند (${unmarkedCount.toPersianDigits()} نفر)"
    } else {
        "همه حاضرند"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMarkAllOrRemainingPresent()
                },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("mark_all_present_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DoneAll,
                    contentDescription = batchLabel,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(5.dp))
                Text(batchLabel, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }

            if (markedCount > 0) {
                OutlinedButton(
                    onClick = onOpenShareReport,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("attendance_share_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "گزارش آماده",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("گزارش", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = onRequestClearDay,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MoalemYarColors.ForestDeep)
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(13.dp))
                        .testTag("attendance_clear_day_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "پاک‌کردن روز",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        val filters = listOf(
            Triple("all", "همه", studentsCount),
            Triple("unmarked", "ثبت‌نشده", unmarkedCount),
            Triple("absent_late", "غایب/تأخیر", absentCount + lateCount),
            Triple("present", "حاضر", presentCount),
            Triple("absent", "غایب", absentCount),
            Triple("late", "تأخیر", lateCount),
            Triple("excused", "موجه", excusedCount)
        )
        var filterExpanded by remember { mutableStateOf(false) }
        val activeFilter = filters.firstOrNull { it.first == statusFilter } ?: filters.first()

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
                    .border(
                        width = if (filterExpanded) 1.1.dp else 0.8.dp,
                        color = if (filterExpanded) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(13.dp)
                    )
                    .clickable { filterExpanded = !filterExpanded }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("attendance_filter_dropdown_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "فیلتر حضوروغیاب",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "فیلتر: ${activeFilter.second}",
                        color = MoalemYarColors.Ivory,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MoalemYarColors.Emerald)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${activeFilter.third.toPersianDigits()} نفر",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (filterExpanded) "بستن فیلترها" else "باز کردن فیلترها",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (filterExpanded) 180f else 0f)
                )
            }

            AnimatedVisibility(
                visible = filterExpanded,
                enter = fadeIn(tween(150)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.94f))
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filters.chunked(4).forEach { rowFilters ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowFilters.forEach { (key, label, count) ->
                                val selected = statusFilter == key
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                        .border(
                                            width = if (selected) 1.1.dp else 0.7.dp,
                                            color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(11.dp)
                                        )
                                        .clickable {
                                            onSelectFilter(key)
                                            filterExpanded = false
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("attendance_filter_$key"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (selected) MoalemYarColors.Gold else MoalemYarColors.ForestDeep.copy(alpha = 0.75f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = count.toPersianDigits(),
                                            color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            repeat(4 - rowFilters.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernAttendanceStudentCard(
    student: LocalStudent,
    record: DailyAttendanceRecord?,
    priorAbsences: Int,
    onSelectStatus: (String) -> Unit,
    onOpenNote: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val currentStatus = record?.status
    val hasNote = !record?.note.isNullOrBlank()
    val initial = student.firstName.trim().firstOrNull()?.toString() ?: "د"
    val avatarBg = when (currentStatus) {
        "present" -> MoalemYarColors.Emerald
        "absent" -> Color(0xFF9E2A2B)
        "late" -> MoalemYarColors.GoldDeep
        "excused" -> MoalemYarColors.Forest
        else -> MoalemYarColors.ForestDeep.copy(alpha = 0.85f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (currentStatus == null) 1.dp else 0.8.dp,
                    color = if (currentStatus == null) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(avatarBg)
                        .border(1.dp, MoalemYarColors.Gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${student.firstName} ${student.lastName}",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasNote) {
                        Text(
                            text = "یادداشت: ${record?.note.orEmpty()}",
                            color = MoalemYarColors.Emerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (priorAbsences > 0) {
                        Text(
                            text = "${priorAbsences.toPersianDigits()} مورد غیبت/تأخیر ثبت‌شده",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (hasNote) MoalemYarColors.Emerald else MoalemYarColors.Ivory)
                        .border(
                            0.8.dp,
                            if (hasNote) MoalemYarColors.Gold else MoalemYarColors.MutedInk.copy(alpha = 0.28f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onOpenNote)
                        .testTag("attendance_note_btn_${student.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "ثبت یادداشت یا تماس با ولی",
                        tint = if (hasNote) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AttendanceStatusPill("present", Icons.Default.Check, currentStatus == "present", Modifier.weight(1f), student.id) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectStatus("present")
                }
                AttendanceStatusPill("absent", Icons.Default.Close, currentStatus == "absent", Modifier.weight(1f), student.id) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectStatus("absent")
                }
                AttendanceStatusPill("late", Icons.Default.AccessTime, currentStatus == "late", Modifier.weight(1f), student.id) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectStatus("late")
                }
                AttendanceStatusPill("excused", Icons.Default.VerifiedUser, currentStatus == "excused", Modifier.weight(1f), student.id) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectStatus("excused")
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatusPill(
    status: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    studentId: Long,
    onClick: () -> Unit
) {
    val activeBg = when (status) {
        "present" -> MoalemYarColors.Emerald
        "absent" -> Color(0xFF9E2A2B)
        "late" -> MoalemYarColors.GoldDeep
        else -> MoalemYarColors.Forest
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) activeBg else MoalemYarColors.Ivory)
            .border(
                width = if (selected) 1.dp else 0.7.dp,
                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.MutedInk.copy(alpha = 0.25f),
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag("attendance_pill_${studentId}_$status"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else MoalemYarColors.MutedInk,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.size(3.dp))
        Text(
            text = persianAttendanceStatusLabel(status),
            color = if (selected) Color.White else MoalemYarColors.ForestDeep,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SpeedRollCallSpotlight(
    students: List<LocalStudent>,
    recordsMap: Map<Long, DailyAttendanceRecord>,
    absenceOrLateCounts: Map<Long, Int>,
    currentIndex: Int,
    isCompleted: Boolean,
    presentCount: Int,
    absentCount: Int,
    lateCount: Int,
    excusedCount: Int,
    onSelectStatus: (LocalStudent, String) -> Unit,
    onPrevStudent: () -> Unit,
    onSkipStudent: () -> Unit,
    onStartUnmarked: () -> Unit,
    onRestart: () -> Unit,
    onReviewAbsentInList: () -> Unit,
    onOpenShareReport: () -> Unit,
    onOpenStudentNote: (LocalStudent) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val unmarkedCount = (students.size - recordsMap.size).coerceAtLeast(0)

    if (isCompleted) {
        Card(
            modifier = Modifier.fillMaxWidth().testTag("speed_rollcall_complete_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, MoalemYarColors.Gold, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MoalemYarColors.Emerald)
                        .border(1.5.dp, MoalemYarColors.Gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "مرور اسامی به پایان رسید",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${recordsMap.size.toPersianDigits()} از ${students.size.toPersianDigits()} دانش‌آموز برای این تاریخ ثبت شده‌اند.",
                    color = MoalemYarColors.Ivory,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpeedSummaryPill("حاضر", presentCount, MoalemYarColors.Emerald, Modifier.weight(1f))
                    SpeedSummaryPill("غایب", absentCount, Color(0xFF9E2A2B), Modifier.weight(1f))
                    SpeedSummaryPill("تأخیر", lateCount, MoalemYarColors.GoldDeep, Modifier.weight(1f))
                    SpeedSummaryPill("موجه", excusedCount, MoalemYarColors.Forest, Modifier.weight(1f))
                }

                Button(
                    onClick = onOpenShareReport,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Gold,
                        contentColor = MoalemYarColors.ForestDeep
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("speed_share_report_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("گزارش آماده برای دفتر و اولیا", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (absentCount + lateCount > 0) {
                        OutlinedButton(
                            onClick = onReviewAbsentInList,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                        ) {
                            Text("مرور غایبین", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text("مرور از ابتدا", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    val student = students[currentIndex]
    val record = recordsMap[student.id]
    val priorAbsences = absenceOrLateCounts[student.id] ?: 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "نفر ${(currentIndex + 1).toPersianDigits()} از ${students.size.toPersianDigits()}",
                color = MoalemYarColors.GoldLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            if (unmarkedCount in 1 until students.size) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MoalemYarColors.ForestDeep)
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onStartUnmarked)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "پرش به ثبت‌نشده‌ها (${unmarkedCount.toPersianDigits()})",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        AnimatedContent(
            targetState = student,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "speed_student_transition"
        ) { targetStudent ->
            val targetRecord = recordsMap[targetStudent.id]
            val targetInitial = targetStudent.firstName.trim().firstOrNull()?.toString() ?: "د"

            Card(
                modifier = Modifier.fillMaxWidth().testTag("speed_spotlight_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, MoalemYarColors.Gold, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MoalemYarGradients.iconSurface)
                            .border(1.5.dp, MoalemYarColors.Gold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = targetInitial,
                            color = MoalemYarColors.GoldLight,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Text(
                        text = "${targetStudent.firstName} ${targetStudent.lastName}",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (targetRecord != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MoalemYarColors.Emerald)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "ثبت فعلی: ${persianAttendanceStatusLabel(targetRecord.status)}",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MoalemYarColors.Ivory)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (priorAbsences > 0) "${priorAbsences.toPersianDigits()} غیبت/تأخیر قبلی" else "سابقه منظم",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.08f))
                            .clickable { onOpenStudentNote(targetStudent) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("speed_note_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "یادداشت و تماس با ولی",
                            tint = MoalemYarColors.Emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = targetRecord?.note?.takeIf { it.isNotBlank() } ?: "افزودن یادداشت / تماس با ولی",
                            color = MoalemYarColors.Forest,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeedActionButton(
                                label = "حاضر",
                                icon = Icons.Default.Check,
                                bg = MoalemYarColors.Emerald,
                                modifier = Modifier.weight(1f).testTag("speed_btn_present"),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectStatus(targetStudent, "present")
                                }
                            )
                            SpeedActionButton(
                                label = "غایب",
                                icon = Icons.Default.Close,
                                bg = Color(0xFF9E2A2B),
                                modifier = Modifier.weight(1f).testTag("speed_btn_absent"),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectStatus(targetStudent, "absent")
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpeedActionButton(
                                label = "تأخیر",
                                icon = Icons.Default.AccessTime,
                                bg = MoalemYarColors.GoldDeep,
                                modifier = Modifier.weight(1f).testTag("speed_btn_late"),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectStatus(targetStudent, "late")
                                }
                            )
                            SpeedActionButton(
                                label = "موجه",
                                icon = Icons.Default.VerifiedUser,
                                bg = MoalemYarColors.Forest,
                                modifier = Modifier.weight(1f).testTag("speed_btn_excused"),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectStatus(targetStudent, "excused")
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPrevStudent,
                            enabled = currentIndex > 0,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.heightIn(min = 42.dp).testTag("speed_prev_btn")
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("قبلی", fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = onSkipStudent,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.heightIn(min = 42.dp).testTag("speed_skip_btn")
                        ) {
                            Text("رد شدن", fontSize = 11.5.sp)
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedActionButton(
    label: String,
    icon: ImageVector,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = Color.White),
        modifier = modifier.heightIn(min = 54.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SpeedSummaryPill(
    label: String,
    count: Int,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = count.toPersianDigits(),
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 10.sp
        )
    }
}

@Composable
private fun EmptyAttendanceCard(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                color = MoalemYarColors.GoldLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag(testTag)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
