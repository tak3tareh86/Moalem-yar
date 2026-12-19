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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassEventItem
import ir.moalemyar.app.data.local.ClassFinanceItem
import ir.moalemyar.app.data.local.ClassFinanceSummary
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.TeacherNoteItem
import ir.moalemyar.app.data.local.TeacherTaskItem
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.formatWithPersianThousands
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import kotlin.math.abs

internal sealed interface PendingToolsDelete {
    val title: String
    val message: String

    data class Task(val item: TeacherTaskItem) : PendingToolsDelete {
        override val title = "حذف کار"
        override val message = "آیا از حذف «${item.title}» مطمئن هستید؟"
    }

    data object CompletedTasks : PendingToolsDelete {
        override val title = "پاکسازی کارهای انجام‌شده"
        override val message = "تمام کارهای انجام‌شده برای همیشه حذف شوند؟"
    }

    data class Note(val item: TeacherNoteItem) : PendingToolsDelete {
        override val title = "حذف یادداشت"
        override val message = "آیا از حذف یادداشت «${item.title}» مطمئن هستید؟"
    }

    data class Event(val item: ClassEventItem) : PendingToolsDelete {
        override val title = "حذف رویداد"
        override val message = "آیا از حذف رویداد «${item.title}» مطمئن هستید؟"
    }

    data class Finance(val item: ClassFinanceItem) : PendingToolsDelete {
        override val title = "حذف تراکنش مالی"
        override val message = "آیا از حذف «${item.title}» به مبلغ ${item.amount.formatWithPersianThousands()} تومان مطمئن هستید؟"
    }
}

internal fun LazyListScope.toolsProductivityItems(
    subTab: Int,
    todayShamsi: String,
    searchQuery: String,
    taskFilter: String,
    eventCategoryFilter: String,
    tasks: List<TeacherTaskItem>,
    notes: List<TeacherNoteItem>,
    events: List<ClassEventItem>,
    financeItems: List<ClassFinanceItem>,
    financeSummary: ClassFinanceSummary,
    onSelectSubTab: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onTaskFilterChange: (String) -> Unit,
    onEventCategoryFilterChange: (String) -> Unit,
    onAddTask: () -> Unit,
    onToggleTask: (TeacherTaskItem) -> Unit,
    onEditTask: (TeacherTaskItem) -> Unit,
    onRequestDeleteTask: (TeacherTaskItem) -> Unit,
    onRequestClearCompletedTasks: () -> Unit,
    onAddNote: () -> Unit,
    onEditNote: (TeacherNoteItem) -> Unit,
    onShareNote: (TeacherNoteItem) -> Unit,
    onRequestDeleteNote: (TeacherNoteItem) -> Unit,
    onAddEvent: () -> Unit,
    onEditEvent: (ClassEventItem) -> Unit,
    onRequestDeleteEvent: (ClassEventItem) -> Unit,
    onAddFinance: () -> Unit,
    onEditFinance: (ClassFinanceItem) -> Unit,
    onRequestDeleteFinance: (ClassFinanceItem) -> Unit,
    onExportFinancePdf: () -> Unit,
    onShareFinanceReport: () -> Unit
) {
    item {
        ModernSubSegmentedToggle(
            options = listOf("کارها", "یادداشت", "رویدادها", "صندوق"),
            selectedIndex = subTab,
            onSelect = onSelectSubTab
        )
    }
    item {
        val btnText = when (subTab) {
            0 -> "افزودن کار جدید"
            1 -> "یادداشت جدید"
            2 -> "ثبت رویداد جدید"
            else -> "ثبت درآمد / هزینه"
        }
        Button(
            onClick = {
                when (subTab) {
                    0 -> onAddTask()
                    1 -> onAddNote()
                    2 -> onAddEvent()
                    else -> onAddFinance()
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MoalemYarColors.Gold,
                contentColor = MoalemYarColors.ForestDeep
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("tools_prod_add_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(4.dp))
            Text(btnText, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
        }
    }
    item {
        val placeholder = when (subTab) {
            0 -> "جستجو در کارهای روزانه..."
            1 -> "جستجو در یادداشت‌ها..."
            2 -> "جستجو در رویدادها..."
            else -> "جستجو در تراکنش‌های صندوق..."
        }
        ModernSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = placeholder
        )
    }

    val needle = searchQuery.trim().lowercase()

    when (subTab) {
        0 -> {
            val openCount = tasks.count { !it.completed }
            val doneCount = tasks.count { it.completed }
            val chipAll = "همه (${tasks.size})"
            val chipOpen = "باز ($openCount)"
            val chipDone = "انجام‌شده ($doneCount)"
            val currentChip = when (taskFilter) {
                "باز" -> chipOpen
                "انجام‌شده" -> chipDone
                else -> chipAll
            }
            item {
                ModernFilterChipRow(
                    options = listOf(chipAll, chipOpen, chipDone),
                    selected = currentChip,
                    onSelect = { picked ->
                        onTaskFilterChange(
                            when {
                                picked.startsWith("باز") -> "باز"
                                picked.startsWith("انجام") -> "انجام‌شده"
                                else -> "همه"
                            }
                        )
                    }
                )
            }
            if (doneCount > 0) {
                item {
                    OutlinedButton(
                        onClick = onRequestClearCompletedTasks,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tools_tasks_clear_done")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("پاکسازی ${doneCount.toPersianDigits()} کار انجام‌شده", color = MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            val filteredTasks = tasks.filter { task ->
                val matchesFilter = when (taskFilter) {
                    "باز" -> !task.completed
                    "انجام‌شده" -> task.completed
                    else -> true
                }
                val matchesSearch = needle.isEmpty() ||
                    task.title.lowercase().contains(needle) ||
                    task.details.lowercase().contains(needle)
                matchesFilter && matchesSearch
            }
            if (filteredTasks.isEmpty()) {
                item {
                    MyClassEmptyStateCard(
                        title = if (tasks.isEmpty()) "فهرست کارهای روزانه خالی است" else "موردی مطابق فیلتر پیدا نشد",
                        description = if (tasks.isEmpty()) "کارهای مهم کلاسی، پیگیری‌ها و هماهنگی‌ها را اینجا ثبت و اولویت‌بندی کنید."
                        else "فیلتر یا عبارت جستجو را تغییر دهید تا کارها نمایش داده شوند.",
                        actionLabel = "افزودن کار جدید",
                        onAction = onAddTask,
                        testTag = "tools_tasks_empty_add"
                    )
                }
            }
            items(filteredTasks, key = { it.id }) { task ->
                val (prioLabel, prioColor) = when (task.priority) {
                    "high" -> "فوری" to Color(0xFF9E2A2B)
                    "low" -> "کم" to MoalemYarColors.MutedInk
                    else -> "عادی" to MoalemYarColors.Emerald
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (task.completed) 0.72f else 1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = { onToggleTask(task) }) {
                            Icon(
                                if (task.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = if (task.completed) "برگرداندن به باز" else "تکمیل کار",
                                tint = MoalemYarColors.Emerald
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(prioColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(prioLabel, color = prioColor, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(
                                    task.title,
                                    color = MoalemYarColors.ForestDeep,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (task.details.isNotBlank()) {
                                Text(
                                    task.details,
                                    color = MoalemYarColors.MutedInk,
                                    fontSize = 11.sp,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        }
                        IconButton(onClick = { onEditTask(task) }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش کار", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRequestDeleteTask(task) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف کار", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        1 -> {
            val filteredNotes = notes.filter { note ->
                needle.isEmpty() ||
                    note.title.lowercase().contains(needle) ||
                    note.body.lowercase().contains(needle)
            }
            if (filteredNotes.isEmpty()) {
                item {
                    MyClassEmptyStateCard(
                        title = if (notes.isEmpty()) "یادداشتی ثبت نشده است" else "یادداشتی مطابق جستجو پیدا نشد",
                        description = if (notes.isEmpty()) "نکات مهم جلسات، ایده‌های تدریس و یادآوری‌های شخصی را بدون نیاز به اینترنت ذخیره کنید."
                        else "عبارت جستجو را پاک کنید یا تغییر دهید.",
                        actionLabel = "یادداشت جدید",
                        onAction = onAddNote,
                        testTag = "tools_notes_empty_add"
                    )
                }
            }
            items(filteredNotes, key = { it.id }) { note ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(note.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        if (note.body.isNotBlank()) {
                            Text(note.body, color = MoalemYarColors.Ink.copy(alpha = 0.85f), fontSize = 11.5.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onShareNote(note) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("اشتراک", color = MoalemYarColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onEditNote(note) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onRequestDeleteNote(note) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف یادداشت", tint = Color(0xFF9E2A2B), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        2 -> {
            val allCategories = (listOf("همه") + events.map { it.category }.distinct()).distinct()
            if (allCategories.size > 1) {
                item {
                    ModernFilterChipRow(
                        options = allCategories,
                        selected = if (eventCategoryFilter in allCategories) eventCategoryFilter else "همه",
                        onSelect = onEventCategoryFilterChange
                    )
                }
            }
            val filteredEvents = events.filter { ev ->
                val matchesCat = eventCategoryFilter == "همه" || ev.category == eventCategoryFilter
                val matchesSearch = needle.isEmpty() ||
                    ev.title.lowercase().contains(needle) ||
                    ev.description.lowercase().contains(needle) ||
                    ev.category.lowercase().contains(needle)
                matchesCat && matchesSearch
            }
            if (filteredEvents.isEmpty()) {
                item {
                    MyClassEmptyStateCard(
                        title = if (events.isEmpty()) "رویداد یا مناسبتی ثبت نشده است" else "رویدادی مطابق فیلتر پیدا نشد",
                        description = if (events.isEmpty()) "اردوها، جلسات اولیا، جشن‌ها و مناسبت‌های مدرسه را همراه با تاریخ شمسی ثبت کنید."
                        else "دسته‌بندی یا عبارت جستجو را تغییر دهید.",
                        actionLabel = "ثبت رویداد جدید",
                        onAction = onAddEvent,
                        testTag = "tools_events_empty_add"
                    )
                }
            }
            items(filteredEvents, key = { it.id }) { ev ->
                val daysDiff = remember(ev.eventDateShamsi, todayShamsi) {
                    daysBetweenPersianDates(todayShamsi, ev.eventDateShamsi)
                }
                val countdownBadge = when {
                    daysDiff == null -> null
                    daysDiff == 0 -> "امروز" to MoalemYarColors.Gold
                    daysDiff > 0 -> "${daysDiff.toPersianDigits()} روز مانده" to MoalemYarColors.Emerald
                    else -> "${abs(daysDiff).toPersianDigits()} روز گذشته" to MoalemYarColors.MutedInk
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 13.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(ev.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ev.category} • ${ev.eventDateShamsi.toPersianDigits()}", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                countdownBadge?.let { (label, bg) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg.copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(label, color = if (bg == MoalemYarColors.Gold) MoalemYarColors.GoldDeep else bg, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (ev.description.isNotBlank()) Text(ev.description, color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onEditEvent(ev) }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش رویداد", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRequestDeleteEvent(ev) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف رویداد", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        else -> {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MoalemYarColors.Emerald)
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FinanceSummaryCol("دریافتی", financeSummary.totalIncome, MoalemYarColors.GoldLight, Modifier.weight(1f))
                        FinanceSummaryCol("هزینه", financeSummary.totalExpense, MoalemYarColors.OnDark, Modifier.weight(1f))
                        FinanceSummaryCol("مانده", financeSummary.balance, MoalemYarColors.GoldLight, Modifier.weight(1f))
                    }
                    if (financeItems.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onExportFinancePdf,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("گزارش PDF", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onShareFinanceReport,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.OnDark, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ارسال گزارش", color = MoalemYarColors.OnDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            val filteredFinance = financeItems.filter { fin ->
                needle.isEmpty() ||
                    fin.title.lowercase().contains(needle) ||
                    fin.note.lowercase().contains(needle) ||
                    fin.dateShamsi.contains(needle.toAsciiDigits())
            }
            if (filteredFinance.isEmpty()) {
                item {
                    MyClassEmptyStateCard(
                        title = if (financeItems.isEmpty()) "تراکنشی در صندوق کلاس نیست" else "تراکنشی مطابق جستجو پیدا نشد",
                        description = if (financeItems.isEmpty()) "دریافتی‌ها و هزینه‌های کلاس را ثبت کنید تا گزارش شفاف PDF برای اولیا آماده شود."
                        else "عبارت جستجو را تغییر دهید.",
                        actionLabel = "ثبت درآمد / هزینه",
                        onAction = onAddFinance,
                        testTag = "tools_finance_empty_add"
                    )
                }
            }
            items(filteredFinance, key = { it.id }) { fin ->
                val isInc = fin.direction == "income"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 13.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(fin.title, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "${if (isInc) "دریافتی" else "هزینه"} • ${fin.dateShamsi.toPersianDigits()}",
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.5.sp
                            )
                            if (fin.note.isNotBlank()) {
                                Text(fin.note, color = MoalemYarColors.Ink.copy(alpha = 0.78f), fontSize = 10.5.sp)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 2.dp)) {
                            Text(
                                "${if (isInc) "+" else "-"}${fin.amount.formatWithPersianThousands()}",
                                color = if (isInc) MoalemYarColors.Emerald else Color(0xFF9E2A2B),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                            Text("تومان", color = MoalemYarColors.MutedInk, fontSize = 9.sp)
                        }
                        IconButton(onClick = { onEditFinance(fin) }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش تراکنش", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRequestDeleteFinance(fin) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف تراکنش", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceSummaryCol(label: String, amount: Long, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.45f))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 10.sp)
        Text(
            amount.formatWithPersianThousands(),
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text("تومان", color = MoalemYarColors.Ivory.copy(alpha = 0.65f), fontSize = 8.5.sp)
    }
}

@Composable
internal fun SimpleTaskDialog(existing: TeacherTaskItem?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var details by remember(existing) { mutableStateOf(existing?.details.orEmpty()) }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "normal") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "کار جدید" else "ویرایش کار", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("عنوان کار") },
                    isError = errorMsg != null,
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("توضیحات") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                ModernSubSegmentedToggle(
                    listOf("فوری", "عادی", "کم"),
                    when (priority) { "high" -> 0; "low" -> 2; else -> 1 }
                ) {
                    priority = when (it) { 0 -> "high"; 2 -> "low"; else -> "normal" }
                }
                errorMsg?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) errorMsg = "لطفاً عنوان کار را وارد کنید."
                    else onSave(title.trim(), details.trim(), priority)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun SimpleNoteDialog(existing: TeacherNoteItem?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var body by remember(existing) { mutableStateOf(existing?.body.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "یادداشت جدید" else "ویرایش یادداشت", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = "عنوان",
                    options = FieldPresetOptions.noteTitlePresets,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("متن یادداشت") },
                    minLines = 4,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) errorMsg = "لطفاً عنوان یادداشت را وارد کنید."
                    else onSave(title.trim(), body.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun SimpleEventDialog(
    existing: ClassEventItem?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var date by remember(existing) { mutableStateOf(existing?.eventDateShamsi.orEmpty().ifBlank { defaultDate }) }
    var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var cat by remember(existing) { mutableStateOf(existing?.category ?: "کلاسی") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت رویداد" else "ویرایش رویداد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = "عنوان رویداد / مناسبت",
                    options = FieldPresetOptions.eventTitlePresets,
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDateQuickInput(
                    value = date,
                    onValueChange = { date = it; errorMsg = null },
                    label = "تاریخ (شمسی)",
                    todayShamsi = defaultDate,
                    showFuturePresets = true
                )
                EditableDropdownField(
                    value = cat,
                    onValueChange = { cat = it },
                    label = "دسته‌بندی",
                    options = listOf("کلاسی", "مناسبت", "اردو", "جلسه", "آزمون", "اداری"),
                    placeholder = "مناسبت، اردو، جلسه",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("توضیحات") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val (normDate, dateErr) = validateAndNormalizePersianDate(date)
                    when {
                        title.isBlank() -> errorMsg = "لطفاً عنوان رویداد را وارد کنید."
                        normDate == null || dateErr != null -> errorMsg = dateErr ?: "تاریخ معتبر نیست."
                        else -> onSave(title.trim(), normDate, desc.trim(), cat.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}

@Composable
internal fun SimpleFinanceDialog(
    existing: ClassFinanceItem?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String, String) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var amountStr by remember(existing) { mutableStateOf(existing?.amount?.toString().orEmpty()) }
    var dir by remember(existing) { mutableStateOf(existing?.direction ?: "expense") }
    var date by remember(existing) { mutableStateOf(existing?.dateShamsi.orEmpty().ifBlank { defaultDate }) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text(
                if (existing == null) "ثبت تراکنش صندوق کلاس" else "ویرایش تراکنش مالی",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSubSegmentedToggle(
                    listOf("هزینه", "دریافتی"),
                    if (dir == "expense") 0 else 1
                ) { dir = if (it == 0) "expense" else "income" }
                EditableDropdownField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = "عنوان",
                    options = if (dir == "expense") FieldPresetOptions.expenseCategoryPresets
                    else listOf("مشارکت اولیا", "شارژ صندوق کلاس", "کمک مدرسه", "سایر دریافتی‌ها"),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountStr.toPersianDigits(),
                    onValueChange = { amountStr = it.toAsciiDigits().filter(Char::isDigit); errorMsg = null },
                    label = { Text("مبلغ (تومان)") },
                    supportingText = {
                        val parsed = amountStr.toLongOrNull()
                        if (parsed != null && parsed > 0) {
                            Text("${parsed.formatWithPersianThousands()} تومان", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDateQuickInput(
                    value = date,
                    onValueChange = { date = it; errorMsg = null },
                    label = "تاریخ (شمسی)",
                    todayShamsi = defaultDate,
                    showFuturePresets = false
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toAsciiDigits().toLongOrNull() ?: 0L
                    val (normDate, dateErr) = validateAndNormalizePersianDate(date)
                    when {
                        title.isBlank() -> errorMsg = "لطفاً عنوان تراکنش را وارد کنید."
                        amt <= 0L -> errorMsg = "مبلغ باید عددی بزرگ‌تر از صفر باشد."
                        normDate == null || dateErr != null -> errorMsg = dateErr ?: "تاریخ معتبر نیست."
                        else -> onSave(title.trim(), amt, dir, normDate, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text(if (existing == null) "ثبت" else "ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) } }
    )
}
