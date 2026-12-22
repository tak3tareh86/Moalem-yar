package ir.moalemyar.app.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.EvaluationRecord
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.ReadingCheckRecord
import ir.moalemyar.app.data.local.StudentProgressRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.toPersianDigits

private fun subjectAccentColor(subject: String): Color = when {
    subject.contains("ریاضی") -> Color(0xFF1E6091)
    subject.contains("فارسی") || subject.contains("املا") || subject.contains("نگارش") -> Color(0xFF00695C)
    subject.contains("علوم") -> Color(0xFF2D6A4F)
    subject.contains("قرآن") || subject.contains("هدیه") -> Color(0xFF8C621B)
    subject.contains("اجتماعی") -> Color(0xFF6C4F77)
    subject.contains("هنر") -> Color(0xFF9C3D54)
    else -> MoalemYarColors.Emerald
}

internal fun LazyListScope.assignmentsTabItems(
    activeClass: LocalClass?,
    todayShamsi: String,
    studentCount: Int,
    canDuplicateToOtherClass: Boolean,
    assignments: List<AssignmentRecord>,
    filterStatus: String,
    subjectFilter: String,
    searchQuery: String,
    onFilterChange: (String) -> Unit,
    onSubjectFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenMyClass: () -> Unit,
    onNewAssignment: () -> Unit,
    onTrackSubmission: (AssignmentRecord) -> Unit,
    onShareAssignment: (AssignmentRecord) -> Unit,
    onDuplicateAssignment: (AssignmentRecord) -> Unit,
    onToggleStatus: (AssignmentRecord) -> Unit,
    onEditAssignment: (AssignmentRecord) -> Unit,
    onDeleteAssignment: (AssignmentRecord) -> Unit
) {
    if (activeClass == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس انتخاب یا ثبت کنید",
                description = "برای تعریف تکالیف و پیگیری تحویل دانش‌آموزان، از منوی «کلاس من» یک کلاس بسازید.",
                actionLabel = "رفتن به «کلاس من»",
                onAction = onOpenMyClass,
                testTag = "edu_assignments_no_class"
            )
        }
        return
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModernSearchField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = "جستجو در تکالیف...",
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onNewAssignment,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 52.dp).testTag("edu_add_assignment")
            ) {
                Icon(Icons.Default.Add, contentDescription = "تکلیف جدید", modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text("تکلیف جدید", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    val overdueCount = assignments.count { item ->
        item.status == "open" && item.dueDateShamsi.isNotBlank() &&
            (daysBetweenPersianDates(todayShamsi, item.dueDateShamsi) ?: 0) < 0
    }
    val openCount = assignments.count { it.status == "open" }
    val closedCount = assignments.count { it.status != "open" }

    item {
        ModernFilterChipRow(
            options = listOf("همه", "باز", "عقب‌افتاده", "بسته‌شده"),
            selected = filterStatus,
            onSelect = onFilterChange
        )
    }

    val distinctSubjects = assignments.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct()
    if (distinctSubjects.size > 1) {
        item {
            ModernFilterChipRow(
                options = listOf("همه دروس") + distinctSubjects,
                selected = subjectFilter,
                onSelect = onSubjectFilterChange
            )
        }
    }

    val visible = assignments.filter { item ->
        val dayDiff = if (item.dueDateShamsi.isNotBlank()) daysBetweenPersianDates(todayShamsi, item.dueDateShamsi) else null
        val isOverdue = item.status == "open" && dayDiff != null && dayDiff < 0
        val statusMatch = when (filterStatus) {
            "باز" -> item.status == "open"
            "عقب‌افتاده" -> isOverdue
            "بسته‌شده" -> item.status != "open"
            else -> true
        }
        val subjMatch = subjectFilter == "همه دروس" || item.subject.trim() == subjectFilter
        val q = searchQuery.trim()
        val queryMatch = q.isBlank() || item.title.contains(q, true) || item.subject.contains(q, true) || item.description.contains(q, true)
        statusMatch && subjMatch && queryMatch
    }

    if (assignments.isNotEmpty()) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "باز: ${openCount.toPersianDigits()} • بسته‌شده: ${closedCount.toPersianDigits()}" +
                        if (overdueCount > 0) " • عقب‌افتاده: ${overdueCount.toPersianDigits()}" else "",
                    color = if (overdueCount > 0) Color(0xFFFFD6A5) else MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (visible.isEmpty()) {
        item {
            val isFiltered = filterStatus != "همه" || subjectFilter != "همه دروس" || searchQuery.isNotBlank()
            MyClassEmptyStateCard(
                title = if (isFiltered) "تکلیفی با این فیلتر پیدا نشد" else "تکلیفی در این بخش ثبت نشده است",
                description = if (isFiltered) {
                    "فیلتر یا عبارت جستجو را تغییر دهید تا تکالیف نمایش داده شوند."
                } else {
                    "با دکمه «تکلیف جدید» تکلیف درسی بسازید و تحویل دانش‌آموزان را به‌صورت کلاسی پیگیری کنید."
                },
                actionLabel = if (isFiltered) "پاک کردن فیلترها" else "ثبت اولین تکلیف",
                onAction = {
                    if (isFiltered) {
                        onFilterChange("همه")
                        onSubjectFilterChange("همه دروس")
                        onSearchChange("")
                    } else onNewAssignment()
                },
                testTag = "edu_assignments_empty_add"
            )
        }
    } else {
        items(visible, key = { it.id }) { item ->
            AssignmentWorldClassCard(
                item = item,
                todayShamsi = todayShamsi,
                studentCount = studentCount,
                canDuplicateToOtherClass = canDuplicateToOtherClass,
                onTrackSubmission = { onTrackSubmission(item) },
                onShareAssignment = { onShareAssignment(item) },
                onDuplicateAssignment = { onDuplicateAssignment(item) },
                onToggleStatus = { onToggleStatus(item) },
                onEditAssignment = { onEditAssignment(item) },
                onDeleteAssignment = { onDeleteAssignment(item) }
            )
        }
    }
}

@Composable
private fun AssignmentWorldClassCard(
    item: AssignmentRecord,
    todayShamsi: String,
    studentCount: Int,
    canDuplicateToOtherClass: Boolean,
    onTrackSubmission: () -> Unit,
    onShareAssignment: () -> Unit,
    onDuplicateAssignment: () -> Unit,
    onToggleStatus: () -> Unit,
    onEditAssignment: () -> Unit,
    onDeleteAssignment: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val isOpen = item.status == "open"
    val dayDiff = remember(todayShamsi, item.dueDateShamsi) {
        if (item.dueDateShamsi.isNotBlank()) daysBetweenPersianDates(todayShamsi, item.dueDateShamsi) else null
    }
    val isOverdue = isOpen && dayDiff != null && dayDiff < 0
    val isDueToday = isOpen && dayDiff == 0

    val deliveredCount = item.submittedCount.coerceAtLeast(0)
    val checkedCount = item.checkedCount.coerceAtLeast(0)
    val pendingCount = (studentCount - deliveredCount).coerceAtLeast(0)
    val progressRatio = if (studentCount > 0) (deliveredCount.toFloat() / studentCount).coerceIn(0f, 1f) else 0f

    val progressColor = when {
        studentCount == 0 -> MoalemYarColors.MutedInk
        progressRatio >= 0.8f -> MoalemYarColors.Emerald
        progressRatio >= 0.45f -> MoalemYarColors.Turquoise
        progressRatio > 0f -> MoalemYarColors.GoldDeep
        else -> Color(0xFF9E2A2B)
    }

    val statusBg = when {
        !isOpen -> MoalemYarColors.MutedInk.copy(alpha = 0.2f)
        isOverdue -> Color(0xFF9E2A2B)
        isDueToday -> MoalemYarColors.GoldDeep
        else -> MoalemYarColors.Emerald
    }
    val statusTextColor = if (!isOpen) MoalemYarColors.ForestDeep else MoalemYarColors.OnDark
    val statusLabel = when {
        !isOpen -> "بسته‌شده"
        isOverdue -> "عقب‌افتاده (${kotlin.math.abs(dayDiff!!).toPersianDigits()} روز)"
        isDueToday -> "موعد امروز"
        dayDiff == 1 -> "موعد فردا"
        dayDiff != null && dayDiff in 2..7 -> "${dayDiff.toPersianDigits()} روز مانده"
        else -> "باز"
    }

    val accent = subjectAccentColor(item.subject)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isOverdue) 1.2.dp else 0.7.dp,
                color = if (isOverdue) Color(0xFF9E2A2B).copy(alpha = 0.55f) else MoalemYarColors.Gold.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoalemYarGradients.ivoryCard)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // ردیف بالا: برچسب درس + بج وضعیت/سررسید + منوی سه‌نقطه
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (item.subject.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(accent.copy(alpha = 0.13f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Book, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                            Text(
                                text = item.subject,
                                color = accent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(statusBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isOverdue) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = statusTextColor, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = statusLabel,
                            color = statusTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("assignment_more_btn_${item.id}")
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "گزینه‌های تکلیف",
                            tint = MoalemYarColors.ForestDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier
                            .background(MoalemYarColors.ForestDeep)
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("ویرایش تکلیف", color = MoalemYarColors.Ivory, fontSize = 12.5.sp) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onEditAssignment() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        DropdownMenuItem(
                            text = { Text(if (isOpen) "بستن تکلیف" else "بازگشایی تکلیف", color = MoalemYarColors.Ivory, fontSize = 12.5.sp) },
                            leadingIcon = {
                                Icon(
                                    if (isOpen) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { menuExpanded = false; onToggleStatus() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        if (canDuplicateToOtherClass) {
                            DropdownMenuItem(
                                text = { Text("کپی به کلاس دیگر", color = MoalemYarColors.Ivory, fontSize = 12.5.sp) },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp)) },
                                onClick = { menuExpanded = false; onDuplicateAssignment() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.2f))
                        DropdownMenuItem(
                            text = { Text("حذف تکلیف", color = Color(0xFFFFB4AB), fontSize = 12.5.sp, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp)) },
                            onClick = { menuExpanded = false; onDeleteAssignment() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // عنوان و تاریخ موعد
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
                if (item.dueDateShamsi.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isOverdue) Color(0xFF9E2A2B) else MoalemYarColors.MutedInk,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "موعد تحویل: ${item.dueDateShamsi.toPersianDigits()}",
                            color = if (isOverdue) Color(0xFF9E2A2B) else MoalemYarColors.MutedInk,
                            fontSize = 11.sp,
                            fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (item.description.isNotBlank()) {
                Text(
                    text = item.description,
                    color = MoalemYarColors.Ink.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // بخش آمار سه‌وضعیتی تحویل
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.Cream.copy(alpha = 0.65f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (studentCount == 0) {
                    Text(
                        text = "هنوز دانش‌آموزی در این کلاس ثبت نشده است.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 11.sp
                    )
                } else {
                    val pct = (progressRatio * 100).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "پیشرفت تحویل کلاس",
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${pct.toPersianDigits()}٪ (${deliveredCount.toPersianDigits()} از ${studentCount.toPersianDigits()})",
                            color = progressColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                        color = progressColor,
                        trackColor = MoalemYarColors.IvoryLight
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStatusDotStat(color = MoalemYarColors.Emerald, label = "تحویل: ${deliveredCount.toPersianDigits()}")
                        MiniStatusDotStat(color = MoalemYarColors.Turquoise, label = "بررسی‌شده: ${checkedCount.toPersianDigits()}")
                        MiniStatusDotStat(
                            color = if (pendingCount > 0 && isOverdue) Color(0xFF9E2A2B) else MoalemYarColors.GoldDeep,
                            label = "در انتظار: ${pendingCount.toPersianDigits()}"
                        )
                    }
                }
            }

            // ردیف اکشن‌های اصلی (خلوت و دارای حداقل ارتفاع ۴۸dp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onTrackSubmission,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    modifier = Modifier.weight(1.35f).heightIn(min = 48.dp).testTag("assignment_track_btn_${item.id}")
                ) {
                    Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("پیگیری تحویل", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onShareAssignment,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("assignment_share_btn_${item.id}")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("ارسال به اولیا", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MiniStatusDotStat(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text = label, color = MoalemYarColors.ForestDeep, fontSize = 10.2.sp, fontWeight = FontWeight.Medium)
    }
}

internal fun LazyListScope.evaluationsAndProgressTabItems(
    activeClass: LocalClass?,
    subTab: Int,
    evaluations: List<EvaluationRecord>,
    progressList: List<StudentProgressRecord>,
    readingChecks: List<ReadingCheckRecord>,
    levelFilter: String,
    subjectFilter: String,
    searchQuery: String,
    onSelectSubTab: (Int) -> Unit,
    onLevelFilterChange: (String) -> Unit,
    onSubjectFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenMyClass: () -> Unit,
    onBatchEvalClick: () -> Unit,
    onSingleEvalClick: () -> Unit,
    onEditEvalClick: (EvaluationRecord) -> Unit,
    onDeleteEvalClick: (EvaluationRecord) -> Unit,
    onAddProgressClick: () -> Unit,
    onEditProgressClick: (StudentProgressRecord) -> Unit,
    onDeleteProgressClick: (StudentProgressRecord) -> Unit,
    onAddReadingCheck: () -> Unit,
    onEditReadingCheck: (ReadingCheckRecord) -> Unit,
    onDeleteReadingCheck: (ReadingCheckRecord) -> Unit
) {
    if (activeClass == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس انتخاب یا ثبت کنید",
                description = "ارزشیابی توصیفی و پیشرفت مهارتی بر اساس دانش‌آموزان کلاس فعال ثبت می‌شوند.",
                actionLabel = "رفتن به «کلاس من»",
                onAction = onOpenMyClass,
                testTag = "edu_eval_no_class"
            )
        }
        return
    }

    item {
        ModernSubSegmentedToggle(
            options = listOf(
                "توصیفی (${evaluations.size.toPersianDigits()})",
                "مهارت (${progressList.size.toPersianDigits()})",
                "روان‌خوانی (${readingChecks.size.toPersianDigits()})"
            ),
            selectedIndex = subTab,
            onSelect = onSelectSubTab
        )
    }

    if (subTab == 0) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onBatchEvalClick,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("edu_batch_eval_button")
                ) {
                    Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ارزشیابی کل کلاس", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onSingleEvalClick,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("edu_single_eval_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ثبت تکی و بازخورد", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (evaluations.isNotEmpty()) {
            item {
                EvaluationDistributionCard(evaluations = evaluations)
            }
        }

        item {
            ModernSearchField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = "جستجو نام دانش‌آموز، درس یا معیار...",
                modifier = Modifier.fillMaxWidth()
            )
        }

        val evalSubjects = evaluations.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct()
        item {
            EvaluationFilterPanel(
                evaluations = evaluations,
                selectedLevel = levelFilter,
                evalSubjects = evalSubjects,
                selectedSubject = subjectFilter,
                hasSearchQuery = searchQuery.isNotBlank(),
                onSelectLevel = onLevelFilterChange,
                onSelectSubject = onSubjectFilterChange,
                onClearAll = {
                    onLevelFilterChange("همه")
                    onSubjectFilterChange("همه دروس")
                    onSearchChange("")
                }
            )
        }

        val visibleEvals = evaluations.filter { ev ->
            val lvlMatch = levelFilter == "همه" || ev.level == levelFilter
            val subjMatch = subjectFilter == "همه دروس" || ev.subject.trim() == subjectFilter
            val q = searchQuery.trim()
            val qMatch = q.isBlank() || ev.studentName.contains(q, true) || ev.subject.contains(q, true) || ev.criterion.contains(q, true)
            lvlMatch && subjMatch && qMatch
        }

        if (visibleEvals.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = if (evaluations.isEmpty()) "ارزشیابی توصیفی ثبت نشده است" else "ارزشیابی با این فیلتر پیدا نشد",
                    description = "با «ارزشیابی کل کلاس» می‌توانید یک معیار درسی را هم‌زمان برای همه دانش‌آموزان ثبت کنید.",
                    actionLabel = if (evaluations.isEmpty()) "ثبت ارزشیابی کل کلاس" else "پاک کردن فیلترها",
                    onAction = {
                        if (evaluations.isEmpty()) onBatchEvalClick()
                        else {
                            onLevelFilterChange("همه")
                            onSubjectFilterChange("همه دروس")
                            onSearchChange("")
                        }
                    },
                    testTag = "edu_eval_empty"
                )
            }
        } else {
            items(visibleEvals, key = { it.id }) { ev ->
                val levelBg = when (ev.level) {
                    "خیلی خوب" -> MoalemYarColors.Emerald
                    "خوب" -> MoalemYarColors.Turquoise
                    "قابل قبول" -> MoalemYarColors.GoldDeep
                    else -> Color(0xFF9E2A2B)
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.studentName, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                Text(
                                    listOfNotNull(ev.subject.ifBlank { null }, ev.criterion, ev.dateShamsi.toPersianDigits().ifBlank { null }).joinToString(" • "),
                                    color = MoalemYarColors.MutedInk,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(levelBg).padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(ev.level, color = MoalemYarColors.OnDark, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (ev.feedback.isNotBlank()) {
                            Text("بازخورد: ${ev.feedback}", color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onEditEvalClick(ev) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                            }
                            OutlinedButton(onClick = { onDeleteEvalClick(ev) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    } else if (subTab == 1) {
        item {
            Button(
                onClick = onAddProgressClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(5.dp))
                Text("ثبت مهارت و درصد پیشرفت", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
        if (progressList.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "روند پیشرفت مهارتی ثبت نشده است",
                    description = "میزان تسلط دانش‌آموزان روی مهارت‌هایی مثل روان‌خوانی، جمع و تفریق یا املا را با نوار درصد ثبت کنید.",
                    actionLabel = "ثبت اولین مهارت",
                    onAction = onAddProgressClick,
                    testTag = "edu_progress_empty"
                )
            }
        } else {
            items(progressList, key = { it.id }) { item ->
                val pct = item.progressValue.toInt().coerceIn(0, 100)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.studentName, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                Text(listOfNotNull(item.subject.ifBlank { null }, item.skill).joinToString(" • "), color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                            }
                            Text("${pct.toPersianDigits()}٪", color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                            color = if (pct >= 75) MoalemYarColors.Emerald else if (pct >= 50) MoalemYarColors.GoldDeep else Color(0xFF9E2A2B),
                            trackColor = MoalemYarColors.Cream
                        )
                        if (item.note.isNotBlank()) {
                            Text(item.note, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onEditProgressClick(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                            }
                            OutlinedButton(onClick = { onDeleteProgressClick(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    } else {
        readingChecksTabItems(
            checks = readingChecks,
            onAddReadingCheck = onAddReadingCheck,
            onEditReadingCheck = onEditReadingCheck,
            onDeleteReadingCheck = onDeleteReadingCheck
        )
    }
}

@Composable
private fun EvaluationFilterPanel(
    evaluations: List<EvaluationRecord>,
    selectedLevel: String,
    evalSubjects: List<String>,
    selectedSubject: String,
    hasSearchQuery: Boolean,
    onSelectLevel: (String) -> Unit,
    onSelectSubject: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val hasActiveFilter = selectedLevel != "همه" || selectedSubject != "همه دروس" || hasSearchQuery
    val totalCount = evaluations.size
    val veryGoodCount = evaluations.count { it.level == "خیلی خوب" }
    val goodCount = evaluations.count { it.level == "خوب" }
    val acceptableCount = evaluations.count { it.level == "قابل قبول" }
    val needsEffortCount = evaluations.count { it.level == "نیاز به تلاش بیشتر" }

    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.80f))
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "فیلتر سطح عملکرد",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (hasActiveFilter) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF9E2A2B).copy(alpha = 0.28f))
                        .border(0.8.dp, Color(0xFFFFB4AB).copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                        .clickable { onClearAll() }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("eval_filter_clear_all"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "پاک کردن فیلترها",
                            tint = Color(0xFFFFD6D1),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "پاک کردن",
                            color = Color(0xFFFFD6D1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ردیف اول: ۳ گزینه اصلی متوازن بدون اسکرول افقی
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EvaluationLevelFilterChip(
                label = "همه",
                count = totalCount,
                dotColor = MoalemYarColors.GoldLight,
                selected = selectedLevel == "همه",
                onClick = { onSelectLevel("همه") },
                modifier = Modifier.weight(0.9f).testTag("eval_filter_all")
            )
            EvaluationLevelFilterChip(
                label = "خیلی خوب",
                count = veryGoodCount,
                dotColor = MoalemYarColors.Emerald,
                selected = selectedLevel == "خیلی خوب",
                onClick = { onSelectLevel("خیلی خوب") },
                modifier = Modifier.weight(1.22f).testTag("eval_filter_very_good")
            )
            EvaluationLevelFilterChip(
                label = "خوب",
                count = goodCount,
                dotColor = MoalemYarColors.Turquoise,
                selected = selectedLevel == "خوب",
                onClick = { onSelectLevel("خوب") },
                modifier = Modifier.weight(0.88f).testTag("eval_filter_good")
            )
        }

        // ردیف دوم: ۲ گزینه با فضای کافی برای نمایش کامل متن فارسی
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EvaluationLevelFilterChip(
                label = "قابل قبول",
                count = acceptableCount,
                dotColor = MoalemYarColors.GoldDeep,
                selected = selectedLevel == "قابل قبول",
                onClick = { onSelectLevel("قابل قبول") },
                modifier = Modifier.weight(1f).testTag("eval_filter_acceptable")
            )
            EvaluationLevelFilterChip(
                label = "نیاز به تلاش بیشتر",
                count = needsEffortCount,
                dotColor = Color(0xFFD65A5A),
                selected = selectedLevel == "نیاز به تلاش بیشتر",
                onClick = { onSelectLevel("نیاز به تلاش بیشتر") },
                modifier = Modifier.weight(1.25f).testTag("eval_filter_needs_effort")
            )
        }

        if (evalSubjects.size > 1) {
            HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.2f))
            val subjectOptions = remember(evalSubjects) { listOf("همه دروس") + evalSubjects }
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { subjectMenuExpanded = !subjectMenuExpanded },
                    shape = RoundedCornerShape(11.dp),
                    color = if (selectedSubject != "همه دروس") {
                        MoalemYarColors.Emerald.copy(alpha = 0.85f)
                    } else {
                        MoalemYarColors.Forest.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        width = if (selectedSubject != "همه دروس") 1.dp else 0.8.dp,
                        color = if (selectedSubject != "همه دروس") MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onSizeChanged { triggerWidthPx = it.width }
                        .testTag("eval_subject_filter_trigger")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "فیلتر درس:",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = selectedSubject,
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "انتخاب درس",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(if (subjectMenuExpanded) 180f else 0f)
                        )
                    }
                }

                val menuWidthMod = if (triggerWidthPx > 0) {
                    Modifier.width(with(density) { triggerWidthPx.toDp() })
                } else {
                    Modifier.widthIn(min = 280.dp)
                }

                DropdownMenu(
                    expanded = subjectMenuExpanded,
                    onDismissRequest = { subjectMenuExpanded = false },
                    modifier = menuWidthMod
                        .heightIn(max = 280.dp)
                        .background(MoalemYarColors.ForestDeep)
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjectOptions.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { subj ->
                                    val picked = selectedSubject == subj
                                    Surface(
                                        onClick = {
                                            onSelectSubject(subj)
                                            subjectMenuExpanded = false
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (picked) MoalemYarColors.Gold else MoalemYarColors.Emerald.copy(alpha = 0.24f),
                                        border = BorderStroke(
                                            width = if (picked) 1.2.dp else 0.75.dp,
                                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 5.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = subj,
                                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                                fontSize = 11.sp,
                                                fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                maxLines = 2,
                                                lineHeight = 14.sp,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvaluationLevelFilterChip(
    label: String,
    count: Int,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Forest.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.25f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.5.dp)
                    .clip(CircleShape)
                    .background(if (selected && label == "همه") MoalemYarColors.ForestDeep else dotColor)
                    .then(
                        if (selected) {
                            Modifier.border(0.8.dp, MoalemYarColors.ForestDeep.copy(alpha = 0.45f), CircleShape)
                        } else {
                            Modifier
                        }
                    )
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                fontSize = 10.2.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (selected) MoalemYarColors.ForestDeep.copy(alpha = 0.16f)
                        else MoalemYarColors.ForestDeep.copy(alpha = 0.65f)
                    )
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toPersianDigits(),
                    color = if (selected) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EvaluationDistributionCard(evaluations: List<EvaluationRecord>) {
    val total = evaluations.size.coerceAtLeast(1)
    val c1 = evaluations.count { it.level == "خیلی خوب" }
    val c2 = evaluations.count { it.level == "خوب" }
    val c3 = evaluations.count { it.level == "قابل قبول" }
    val c4 = evaluations.count { it.level == "نیاز به تلاش بیشتر" }

    val segments = listOf(
        Triple("خیلی خوب", c1, MoalemYarColors.Emerald),
        Triple("خوب", c2, MoalemYarColors.Turquoise),
        Triple("قابل قبول", c3, MoalemYarColors.GoldDeep),
        Triple("تلاش بیشتر", c4, Color(0xFF9E2A2B))
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Forest.copy(alpha = 0.88f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("توزیع سطوح ارزشیابی کلاس", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text("${evaluations.size.toPersianDigits()} مورد", color = MoalemYarColors.Ivory.copy(alpha = 0.85f), fontSize = 11.sp)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MoalemYarColors.ForestDeep)
            ) {
                segments.forEach { (_, count, color) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat() / total)
                                .height(10.dp)
                                .background(color)
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                segments.forEach { (label, count, color) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
                        Text(
                            "$label: ${count.toPersianDigits()}",
                            color = MoalemYarColors.Ivory,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
