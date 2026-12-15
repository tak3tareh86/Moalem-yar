package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassGroupSummary
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.SeatAssignment
import ir.moalemyar.app.data.local.WeeklyLessonRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

private val WEEKDAY_ITEMS = listOf(
    1 to "شنبه",
    2 to "یکشنبه",
    3 to "دوشنبه",
    4 to "سه‌شنبه",
    5 to "چهارشنبه",
    6 to "پنج‌شنبه"
)

internal fun weekdayPersianName(weekday: Int): String =
    WEEKDAY_ITEMS.firstOrNull { it.first == weekday }?.second ?: "شنبه"

private fun groupAccentColor(tag: String): Color = when (tag) {
    "gold" -> MoalemYarColors.GoldDeep
    "turquoise" -> MoalemYarColors.Turquoise
    "forest" -> MoalemYarColors.Forest
    "coral" -> Color(0xFF9E2A2B)
    "indigo" -> Color(0xFF3949AB)
    else -> MoalemYarColors.Emerald
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.groupsAndScheduleTabItems(
    activeClass: LocalClass?,
    students: List<LocalStudent>,
    groups: List<ClassGroupSummary>,
    weeklyLessons: List<WeeklyLessonRecord>,
    seats: List<SeatAssignment>,
    subTab: Int,
    selectedWeekday: Int,
    onSelectSubTab: (Int) -> Unit,
    onSelectWeekday: (Int) -> Unit,
    onAddClassClick: () -> Unit,
    onGoStudentsTab: () -> Unit,
    onOpenManualGroup: () -> Unit,
    onOpenRandomGrouping: () -> Unit,
    onDeleteGroup: (ClassGroupSummary) -> Unit,
    onOpenAddLesson: () -> Unit,
    onDeleteLesson: (WeeklyLessonRecord) -> Unit,
    onRandomizeSeating: () -> Unit,
    onRotateSeatingWeekly: () -> Unit,
    onTapSeat: (row: Int, col: Int) -> Unit
) {
    if (activeClass == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس بسازید",
                description = "برای گروه‌بندی دانش‌آموزان، چینش صندلی و برنامه هفتگی، ابتدا یک کلاس تعریف کنید.",
                actionLabel = "ثبت کلاس جدید",
                onAction = onAddClassClick,
                testTag = "groups_empty_add_class"
            )
        }
        return
    }

    item {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SubToolTabPill(
                label = "گروه‌ها (${groups.size.toPersianDigits()})",
                icon = Icons.Default.Groups,
                selected = subTab == 0,
                modifier = Modifier.weight(1f).testTag("subtab_groups"),
                onClick = { onSelectSubTab(0) }
            )
            SubToolTabPill(
                label = "برنامه (${weeklyLessons.size.toPersianDigits()})",
                icon = Icons.Default.CalendarMonth,
                selected = subTab == 1,
                modifier = Modifier.weight(1f).testTag("subtab_schedule"),
                onClick = { onSelectSubTab(1) }
            )
            SubToolTabPill(
                label = "صندلی‌ها",
                icon = Icons.Default.EventSeat,
                selected = subTab == 2,
                modifier = Modifier.weight(1f).testTag("subtab_seating"),
                onClick = { onSelectSubTab(2) }
            )
        }
    }

    if (subTab == 0) {
        if (students.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "دانش‌آموزی برای گروه‌بندی نیست",
                    description = "ابتدا دانش‌آموزان کلاس «${activeClass.title}» را اضافه کنید تا بتوانید آن‌ها را گروه‌بندی کنید.",
                    actionLabel = "افزودن دانش‌آموز",
                    onAction = onGoStudentsTab,
                    testTag = "groups_empty_go_students"
                )
            }
            return
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenRandomGrouping,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Gold,
                        contentColor = MoalemYarColors.ForestDeep
                    ),
                    modifier = Modifier.weight(1.1f).heightIn(min = 48.dp).testTag("random_grouping_button")
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("گروه‌بندی تصادفی", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onOpenManualGroup,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_manual_group_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("گروه دستی", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (groups.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "هنوز گروهی در کلاس «${activeClass.title}» نساخته‌اید",
                    description = "دانش‌آموزان را به‌صورت تصادفی متعادل یا دستی به گروه‌های همیاری تقسیم کنید.",
                    actionLabel = "ساخت گروه تصادفی",
                    onAction = onOpenRandomGrouping,
                    testTag = "groups_empty_create_random"
                )
            }
        } else {
            val studentLookup = students.associateBy { it.id }
            items(groups, key = { "grp_${it.id}" }) { group ->
                val accent = groupAccentColor(group.colorTag)
                val memberStudents = group.memberIds.mapNotNull { studentLookup[it] }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("class_group_card_${group.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = group.title,
                                    color = MoalemYarColors.ForestDeep,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${memberStudents.size.toPersianDigits()} نفر",
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onDeleteGroup(group) },
                                modifier = Modifier.size(36.dp).testTag("delete_group_button_${group.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "حذف گروه",
                                    tint = Color(0xFF9E2A2B),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        if (memberStudents.isEmpty()) {
                            Text(
                                text = "عضوی در این گروه ثبت نشده است.",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 11.sp
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                memberStudents.forEach { member ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MoalemYarColors.Ivory)
                                            .border(0.7.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${member.firstName} ${member.lastName}",
                                            color = MoalemYarColors.ForestDeep,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (subTab == 1) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(WEEKDAY_ITEMS, key = { it.first }) { (dayInt, dayName) ->
                    val count = weeklyLessons.count { it.weekday == dayInt }
                    val selected = selectedWeekday == dayInt
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep)
                            .border(
                                width = if (selected) 1.1.dp else 0.7.dp,
                                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectWeekday(dayInt) }
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                            .testTag("schedule_weekday_$dayInt"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = dayName,
                            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MoalemYarColors.Gold)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = count.toPersianDigits(),
                                    color = MoalemYarColors.ForestDeep,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "زنگ‌های ${weekdayPersianName(selectedWeekday)} (${activeClass.title})",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onOpenAddLesson,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoalemYarColors.Gold,
                        contentColor = MoalemYarColors.ForestDeep
                    ),
                    modifier = Modifier.heightIn(min = 46.dp).testTag("add_weekly_lesson_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("افزودن زنگ", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        val dayLessons = weeklyLessons.filter { it.weekday == selectedWeekday }.sortedBy { it.period }
        if (dayLessons.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "درسی برای ${weekdayPersianName(selectedWeekday)} ثبت نشده",
                    description = "با ثبت برنامه هفتگی این کلاس، زنگ‌های همان روز خودکار در صفحه خانه هم نمایش داده می‌شوند.",
                    actionLabel = "ثبت زنگ درس",
                    onAction = onOpenAddLesson,
                    testTag = "schedule_empty_add_lesson"
                )
            }
        } else {
            items(dayLessons, key = { "les_${it.id}" }) { lesson ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Emerald)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "زنگ ${lesson.period.toPersianDigits()}",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.subject,
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            val timeText = listOf(lesson.startTime, lesson.endTime)
                                .filter { it.isNotBlank() }
                                .joinToString(" تا ")
                                .toPersianDigits()
                            if (timeText.isNotBlank()) {
                                Text(
                                    text = "ساعت $timeText",
                                    color = MoalemYarColors.MutedInk,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteLesson(lesson) },
                            modifier = Modifier.size(36.dp).testTag("delete_lesson_button_${lesson.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف زنگ درس",
                                tint = Color(0xFF9E2A2B),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        seatingChartItems(
            activeClass = activeClass,
            students = students,
            seats = seats,
            onGoStudentsTab = onGoStudentsTab,
            onRandomizeSeating = onRandomizeSeating,
            onRotateSeatingWeekly = onRotateSeatingWeekly,
            onTapSeat = onTapSeat
        )
    }
}

@Composable
private fun SubToolTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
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
            contentDescription = label,
            tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.78f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.size(5.dp))
        Text(
            text = label,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
internal fun ManualGroupDialog(
    students: List<LocalStudent>,
    onDismiss: () -> Unit,
    onSave: (title: String, colorTag: String, memberIds: List<Long>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("emerald") }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val colorTags = listOf("emerald", "gold", "turquoise", "forest", "coral", "indigo")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ایجاد گروه کلاسی جدید", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text("نام گروه (مثلاً کوشا یا میز ۱)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("manual_group_title_input")
                )

                Text("رنگ گروه:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colorTags.forEach { tag ->
                        val active = selectedColor == tag
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(groupAccentColor(tag))
                                .border(if (active) 2.2.dp else 0.8.dp, if (active) MoalemYarColors.GoldLight else Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable { selectedColor = tag },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Text(
                    text = "انتخاب اعضای گروه (${selectedIds.size.toPersianDigits()} نفر):",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    students.forEach { student ->
                        val checked = student.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (checked) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.7.dp, if (checked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedIds = if (checked) selectedIds - student.id else selectedIds + student.id
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${student.firstName} ${student.lastName}",
                                color = if (checked) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 12.sp,
                                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal
                            )
                            if (checked) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (errorText != null) {
                    Text(errorText.orEmpty(), color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) errorText = "لطفاً نام گروه را وارد کنید."
                    else onSave(title.trim(), selectedColor, selectedIds.toList())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                modifier = Modifier.testTag("save_manual_group_button")
            ) {
                Text("ثبت گروه", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun RandomGroupingDialog(
    studentCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (groupCount: Int, baseName: String) -> Unit
) {
    val maxGroups = studentCount.coerceIn(2, 8)
    var groupCount by remember { mutableIntStateOf(3.coerceAtMost(maxGroups)) }
    var baseName by remember { mutableStateOf("گروه") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("گروه‌بندی تصادفی هوشمند", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "تمام ${studentCount.toPersianDigits()} دانش‌آموز کلاس به‌صورت متعادل و تصادفی بین گروه‌ها تقسیم می‌شوند (گروه‌های قبلی جایگزین می‌شوند).",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                    fontSize = 11.5.sp
                )
                Text("تعداد گروه‌ها:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (2..maxGroups).forEach { count ->
                        val active = groupCount == count
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { groupCount = count }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${count.toPersianDigits()} گروه",
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = baseName,
                    onValueChange = { baseName = it },
                    label = { Text("پیشوند نام گروه‌ها (مثلاً گروه یا میز)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(groupCount, baseName.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.testTag("confirm_random_grouping_button")
            ) {
                Text("تقسیم تصادفی", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun WeeklyLessonAddDialog(
    weekdayLabel: String,
    nextPeriod: Int,
    subjectSuggestions: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (period: Int, subject: String, startTime: String, endTime: String) -> Unit
) {
    var period by remember(nextPeriod) { mutableIntStateOf(nextPeriod.coerceIn(1, 6)) }
    var subject by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val quickSubjects = subjectSuggestions.ifEmpty {
        listOf("فارسی", "ریاضی", "علوم تجربی", "هدیه‌های آسمان", "قرآن", "مطالعات اجتماعی", "فرهنگ و هنر", "تربیت بدنی")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("افزودن زنگ درس ($weekdayLabel)", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("شماره زنگ:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..6).forEach { p ->
                        val active = period == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { period = p }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.toPersianDigits(),
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Text("انتخاب سریع درس:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSubjects.forEach { preset ->
                        val active = subject == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { subject = preset; errorText = null }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = preset,
                                color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errorText = null },
                    label = { Text("نام درس *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("weekly_lesson_subject_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("شروع (مثلاً ۰۸:۰۰)") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("پایان (مثلاً ۰۸:۴۵)") },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorText != null) {
                    Text(errorText.orEmpty(), color = MoalemYarColors.GoldLight, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (subject.isBlank()) errorText = "لطفاً نام درس را وارد یا انتخاب کنید."
                    else onSave(period, subject.trim(), startTime.trim(), endTime.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                modifier = Modifier.testTag("save_weekly_lesson_button")
            ) {
                Text("ثبت زنگ درس", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
