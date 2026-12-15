package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AssignmentRecord
import ir.moalemyar.app.data.local.EvaluationRecord
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.ReadingCheckRecord
import ir.moalemyar.app.data.local.StudentProgressRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.assignmentsTabItems(
    activeClass: LocalClass?,
    studentCount: Int,
    assignments: List<AssignmentRecord>,
    filterStatus: String,
    searchQuery: String,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onNewAssignment: () -> Unit,
    onTrackSubmission: (AssignmentRecord) -> Unit,
    onToggleStatus: (AssignmentRecord) -> Unit,
    onEditAssignment: (AssignmentRecord) -> Unit,
    onDeleteAssignment: (AssignmentRecord) -> Unit
) {
    if (activeClass == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس انتخاب یا ثبت کنید",
                description = "برای تعریف تکالیف و پیگیری تحویل دانش‌آموزان، از منوی «کلاس من» یک کلاس بسازید.",
                actionLabel = "بروزرسانی",
                onAction = onNewAssignment,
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

    item {
        ModernFilterChipRow(
            options = listOf("همه", "باز", "بسته‌شده"),
            selected = filterStatus,
            onSelect = onFilterChange
        )
    }

    val visible = assignments.filter { item ->
        val statusMatch = when (filterStatus) {
            "باز" -> item.status == "open"
            "بسته‌شده" -> item.status != "open"
            else -> true
        }
        val q = searchQuery.trim()
        val queryMatch = q.isBlank() || item.title.contains(q, true) || item.subject.contains(q, true) || item.description.contains(q, true)
        statusMatch && queryMatch
    }

    if (visible.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "تکلیفی در این بخش ثبت نشده است",
                description = "با دکمه «تکلیف جدید» تکلیف درسی بسازید و تحویل دانش‌آموزان را به‌صورت کلاسی تیک بزنید.",
                actionLabel = "ثبت اولین تکلیف",
                onAction = onNewAssignment,
                testTag = "edu_assignments_empty_add"
            )
        }
    } else {
        items(visible, key = { it.id }) { item ->
            val isOpen = item.status == "open"
            val progressRatio = if (studentCount > 0) (item.submittedCount.toFloat() / studentCount).coerceIn(0f, 1f) else 0f

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            val meta = listOfNotNull(
                                item.subject.ifBlank { null },
                                item.dueDateShamsi.takeIf { it.isNotBlank() }?.let { "موعد: ${it.toPersianDigits()}" }
                            ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isOpen) MoalemYarColors.Emerald else MoalemYarColors.MutedInk.copy(alpha = 0.22f))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isOpen) "باز" else "بسته‌شده",
                                color = if (isOpen) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (item.description.isNotBlank()) {
                        Text(item.description, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 12.sp)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("پیگیری تحویل کلاس", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                            Text(
                                "${item.submittedCount.toPersianDigits()} از ${studentCount.toPersianDigits()} نفر",
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressRatio },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                            color = MoalemYarColors.Emerald,
                            trackColor = MoalemYarColors.Cream
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onTrackSubmission(item) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("تیک تحویل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onToggleStatus(item) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(
                                imageVector = if (isOpen) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (isOpen) "بستن تکلیف" else "باز کردن تکلیف",
                                tint = MoalemYarColors.ForestDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.size(3.dp))
                            Text(if (isOpen) "بستن" else "بازگشایی", color = MoalemYarColors.ForestDeep, fontSize = 10.5.sp)
                        }

                        OutlinedButton(
                            onClick = { onEditAssignment(item) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش تکلیف", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                        }

                        OutlinedButton(
                            onClick = { onDeleteAssignment(item) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف تکلیف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.evaluationsAndProgressTabItems(
    activeClass: LocalClass?,
    subTab: Int,
    evaluations: List<EvaluationRecord>,
    progressList: List<StudentProgressRecord>,
    readingChecks: List<ReadingCheckRecord>,
    levelFilter: String,
    searchQuery: String,
    onSelectSubTab: (Int) -> Unit,
    onLevelFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onBatchEvalClick: () -> Unit,
    onSingleEvalClick: () -> Unit,
    onEditEvalClick: (EvaluationRecord) -> Unit,
    onDeleteEvalClick: (EvaluationRecord) -> Unit,
    onAddProgressClick: () -> Unit,
    onEditProgressClick: (StudentProgressRecord) -> Unit,
    onDeleteProgressClick: (StudentProgressRecord) -> Unit,
    onAddReadingCheck: () -> Unit,
    onDeleteReadingCheck: (ReadingCheckRecord) -> Unit
) {
    if (activeClass == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس انتخاب یا ثبت کنید",
                description = "ارزشیابی توصیفی و پیشرفت مهارتی بر اساس دانش‌آموزان کلاس فعال ثبت می‌شوند.",
                actionLabel = "ثبت ارزشیابی",
                onAction = onSingleEvalClick,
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
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("edu_batch_eval_button")
                ) {
                    Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ارزشیابی کل کلاس", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onSingleEvalClick,
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp).testTag("edu_single_eval_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ثبت تکی و بازخورد", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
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

        item {
            ModernFilterChipRow(
                options = listOf("همه") + DESCRIPTIVE_LEVELS,
                selected = levelFilter,
                onSelect = onLevelFilterChange
            )
        }

        val visibleEvals = evaluations.filter { ev ->
            val lvlMatch = levelFilter == "همه" || ev.level == levelFilter
            val q = searchQuery.trim()
            val qMatch = q.isBlank() || ev.studentName.contains(q, true) || ev.subject.contains(q, true) || ev.criterion.contains(q, true)
            lvlMatch && qMatch
        }

        if (visibleEvals.isEmpty()) {
            item {
                MyClassEmptyStateCard(
                    title = "ارزشیابی توصیفی ثبت نشده است",
                    description = "با «ارزشیابی کل کلاس» می‌توانید یک معیار درسی را هم‌زمان برای همه دانش‌آموزان ثبت کنید.",
                    actionLabel = "ثبت ارزشیابی کل کلاس",
                    onAction = onBatchEvalClick,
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
                    Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            OutlinedButton(onClick = { onEditEvalClick(ev) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onDeleteEvalClick(ev) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.sp)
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
                            OutlinedButton(onClick = { onEditProgressClick(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { onDeleteProgressClick(item) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                                Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.sp)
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
            onDeleteReadingCheck = onDeleteReadingCheck
        )
    }
}
