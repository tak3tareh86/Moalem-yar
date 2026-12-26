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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DescriptiveFeedbackBank
import ir.moalemyar.app.data.local.DescriptiveFeedbackRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun DescriptiveFeedbackDialog(
    initialSubject: String = "همه دروس",
    initialLevel: String = "همه سطوح",
    classId: Long,
    classGrade: String,
    classSubjects: List<String>,
    onDismiss: () -> Unit,
    onSelectFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val bank = remember { DescriptiveFeedbackRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }
    var revision by remember { mutableIntStateOf(0) }
    var subjects by remember(classId, classSubjects) { mutableStateOf(classSubjects.distinct()) }
    val customItems = remember(revision) { bank.getFeedback() }
    val customLevels = remember(revision) { bank.getLevels() }
    val levels = (DescriptiveFeedbackBank.getLevels().filterNot { it == "همه سطوح" } + customLevels.map { it.title }).distinct()
    val subjectOptions = buildList {
        add("همه دروس")
        addAll(subjects)
        if (initialSubject == "شایستگی‌های عمومی" && "شایستگی‌های عمومی" !in this) add("شایستگی‌های عمومی")
    }.distinct()
    var selectedSubject by remember(classId, initialSubject, subjects) {
        mutableStateOf(if (initialSubject in subjectOptions) initialSubject else "همه دروس")
    }
    var selectedLevel by remember(initialLevel, levels) {
        mutableStateOf(if (initialLevel in levels) initialLevel else "همه سطوح")
    }
    var subjectExpanded by remember { mutableStateOf(false) }
    var levelExpanded by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var editSubject by remember { mutableStateOf("") }
    var editLevel by remember { mutableStateOf("") }
    var editText by remember { mutableStateOf("") }
    var levelManagerOpen by remember { mutableStateOf(false) }
    var levelEditorOpen by remember { mutableStateOf(false) }
    var editingLevelId by remember { mutableStateOf<Long?>(null) }
    var levelTitle by remember { mutableStateOf("") }
    var subjectEditorOpen by remember { mutableStateOf(false) }
    var newSubject by remember { mutableStateOf("") }
    var deletingFeedback by remember { mutableStateOf<Long?>(null) }
    var deletingLevel by remember { mutableStateOf<Long?>(null) }
    var notice by remember { mutableStateOf("") }

    val defaultItems = remember(selectedSubject, selectedLevel) {
        DescriptiveFeedbackBank.items.filter {
            val belongsToClass = it.subject in subjects || (initialSubject == "شایستگی‌های عمومی" && it.subject == "شایستگی‌های عمومی")
            belongsToClass && (selectedSubject == "همه دروس" || it.subject == selectedSubject) &&
                (selectedLevel == "همه سطوح" || it.level == selectedLevel)
        }
    }
    val customVisible = remember(selectedSubject, selectedLevel, customItems) {
        customItems.filter {
            val belongsToClass = it.subject in subjects || (initialSubject == "شایستگی‌های عمومی" && it.subject == "شایستگی‌های عمومی")
            belongsToClass && (selectedSubject == "همه دروس" || it.subject == selectedSubject) &&
                (selectedLevel == "همه سطوح" || it.level == selectedLevel)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, null, tint = MoalemYarColors.Gold, modifier = Modifier.size(22.dp))
                Column {
                    Text("بانک بازخوردهای توصیفی", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Text("بانک مشترک معلم • درس‌های کلاس جاری", color = MoalemYarColors.Ivory.copy(alpha = .78f), fontSize = 10.5.sp)
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("درس کلاس:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.weight(1f)) {
                        FilterThreeColumnDropdown(selectedSubject, subjectOptions, subjectExpanded, { subjectExpanded = it }, { selectedSubject = it }, MoalemYarColors.Gold)
                    }
                    IconButton(onClick = { newSubject = ""; subjectEditorOpen = true }) {
                        Icon(Icons.Default.Add, "افزودن درس", tint = MoalemYarColors.GoldLight)
                    }
                }
                Text("سطح عملکرد:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                FilterThreeColumnDropdown(selectedLevel, listOf("همه سطوح") + levels, levelExpanded, { levelExpanded = it }, { selectedLevel = it }, MoalemYarColors.Emerald)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            editingId = null
                            editSubject = if (selectedSubject == "همه دروس") subjects.firstOrNull().orEmpty() else selectedSubject
                            editLevel = if (selectedLevel == "همه سطوح") levels.firstOrNull().orEmpty() else selectedLevel
                            editText = ""
                            editorOpen = true
                        },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 6.dp)
                    ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp)); Text("افزودن بازخورد", fontSize = 10.sp) }
                    OutlinedButton(
                        onClick = { levelManagerOpen = true },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 6.dp)
                    ) { Text("مدیریت سطح‌ها", fontSize = 10.sp) }
                }
                Text("${(defaultItems.size + customVisible.size).toPersianDigits()} بازخورد:", color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 225.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(defaultItems) { item ->
                        FeedbackRow(item.subject, item.level, item.text, false, { onSelectFeedback(item.text) }, {})
                        // Default entries are protected and cannot be edited or deleted.
                    }
                    items(customVisible, key = { it.id }) { item ->
                        FeedbackRow(item.subject, item.level, item.text, true,
                            onSelect = { onSelectFeedback(item.text) },
                            onEdit = { editingId = item.id; editSubject = item.subject; editLevel = item.level; editText = item.text; editorOpen = true },
                            onDelete = { deletingFeedback = item.id }
                        )
                    }
                }
                if (notice.isNotBlank()) Text(notice, color = MoalemYarColors.GoldLight, fontSize = 10.sp)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.GoldLight) } }
    )

    if (editorOpen) {
        AlertDialog(
            onDismissRequest = { editorOpen = false },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text(if (editingId == null) "افزودن بازخورد شخصی" else "ویرایش بازخورد", color = MoalemYarColors.GoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(editSubject, { editSubject = it }, label = { Text("درس") }, singleLine = true)
                    OutlinedTextField(editLevel, { editLevel = it }, label = { Text("سطح عملکرد") }, singleLine = true)
                    Text("سطح‌های موجود: ${levels.joinToString("، ")}", color = MoalemYarColors.Ivory.copy(alpha = .75f), fontSize = 9.sp)
                    OutlinedTextField(editText, { editText = it }, label = { Text("متن بازخورد") }, minLines = 3, maxLines = 5)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editSubject.trim() !in subjects && !(initialSubject == "شایستگی‌های عمومی" && editSubject.trim() == "شایستگی‌های عمومی")) {
                        notice = "ابتدا این درس را به کلاس جاری اضافه کنید."
                    } else if (editLevel.trim() !in levels) {
                        notice = "ابتدا سطح عملکرد را از بخش مدیریت سطح‌ها اضافه کنید."
                    } else if (bank.saveFeedback(editingId, editSubject, editLevel, editText)) {
                        revision++
                        notice = "بازخورد ذخیره شد."
                        editorOpen = false
                    } else notice = "اطلاعات ناقص است یا بازخورد تکراری است."
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { editorOpen = false }) { Text("انصراف") } }
        )
    }

    if (levelManagerOpen) {
        AlertDialog(
            onDismissRequest = { levelManagerOpen = false },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("مدیریت سطح‌های عملکرد", color = MoalemYarColors.GoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("سطح‌های پیش‌فرض حفظ می‌شوند؛ سطح‌های سفارشی در همه کلاس‌ها مشترک‌اند.", color = MoalemYarColors.Ivory, fontSize = 10.sp)
                    OutlinedButton(onClick = { editingLevelId = null; levelTitle = ""; levelEditorOpen = true }) {
                        Icon(Icons.Default.Add, null); Text("افزودن سطح جدید")
                    }
                    customLevels.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, color = MoalemYarColors.Ivory, modifier = Modifier.weight(1f))
                            IconButton(onClick = { editingLevelId = item.id; levelTitle = item.title; levelEditorOpen = true }) { Icon(Icons.Default.Edit, null, tint = MoalemYarColors.GoldLight) }
                            IconButton(onClick = { deletingLevel = item.id }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFFF9A9A)) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { levelManagerOpen = false }) { Text("بستن") } }
        )
    }

    if (levelEditorOpen) {
        AlertDialog(
            onDismissRequest = { levelEditorOpen = false },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text(if (editingLevelId == null) "افزودن سطح" else "ویرایش سطح", color = MoalemYarColors.GoldLight) },
            text = { OutlinedTextField(levelTitle, { levelTitle = it }, label = { Text("عنوان سطح عملکرد") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (bank.saveLevel(editingLevelId, levelTitle)) { revision++; levelEditorOpen = false }
                    else notice = "عنوان خالی یا تکراری است."
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { levelEditorOpen = false }) { Text("انصراف") } }
        )
    }

    if (subjectEditorOpen) {
        AlertDialog(
            onDismissRequest = { subjectEditorOpen = false },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("افزودن درس به کلاس جاری", color = MoalemYarColors.GoldLight) },
            text = { OutlinedTextField(newSubject, { newSubject = it }, label = { Text("نام درس") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    val clean = newSubject.trim()
                    if (clean.isNotBlank()) {
                        teacherRepo.addClassSubject(classId, clean, isCustom = true)
                        subjects = (subjects + clean).distinct()
                        selectedSubject = clean
                        subjectEditorOpen = false
                    }
                }) { Text("ثبت درس") }
            },
            dismissButton = { TextButton(onClick = { subjectEditorOpen = false }) { Text("انصراف") } }
        )
    }

    deletingFeedback?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingFeedback = null },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("حذف بازخورد", color = MoalemYarColors.GoldLight) },
            text = { Text("این بازخورد شخصی از بانک مشترک تمام کلاس‌ها حذف شود؟", color = MoalemYarColors.Ivory) },
            confirmButton = { Button(onClick = { bank.deleteFeedback(id); deletingFeedback = null; revision++ }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { deletingFeedback = null }) { Text("انصراف") } }
        )
    }

    deletingLevel?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingLevel = null },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("حذف سطح عملکرد", color = MoalemYarColors.GoldLight) },
            text = { Text("سطح سفارشی حذف شود؟ بازخوردهای ثبت‌شده حذف نخواهند شد.", color = MoalemYarColors.Ivory) },
            confirmButton = { Button(onClick = { if (bank.deleteLevel(id)) { revision++; notice = "سطح عملکرد حذف شد." } else notice = "این سطح به بازخوردهای ذخیره‌شده متصل است؛ ابتدا آن بازخوردها را ویرایش یا حذف کنید."; deletingLevel = null }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { deletingLevel = null }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun FeedbackRow(
    subject: String,
    level: String,
    text: String,
    custom: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit = {}
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MoalemYarColors.IvoryLight)
            .clickable(onClick = onSelect).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(subject, color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(level, color = MoalemYarColors.ForestDeep, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            if (custom) {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "ویرایش", tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp)) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "حذف", tint = Color(0xFFB23A48), modifier = Modifier.size(16.dp)) }
            }
        }
        Text(text, color = MoalemYarColors.ForestDeep, fontSize = 11.sp, lineHeight = 17.sp)
        if (custom) Text("بازخورد شخصی معلم", color = MoalemYarColors.Emerald, fontSize = 9.sp)
    }
}

@Composable
private fun FilterThreeColumnDropdown(
    selected: String,
    options: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelected: (String) -> Unit,
    accent: Color
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MoalemYarColors.Forest)
                .border(.8.dp, accent.copy(alpha = .7f), RoundedCornerShape(10.dp))
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(selected, color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "تغییر فیلتر",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }
        }
        AnimatedVisibility(
            visible = expanded && options.isNotEmpty(),
            enter = expandVertically(animationSpec = tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(animationSpec = tween(140)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.ForestDeep)
                    .border(.8.dp, accent.copy(alpha = .55f), RoundedCornerShape(10.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                options.chunked(3).forEach { rowOpts ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        rowOpts.forEach { option ->
                            val picked = selected == option
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (picked) accent else MoalemYarColors.Forest)
                                    .border(.7.dp, accent.copy(alpha = .55f), RoundedCornerShape(8.dp))
                                    .clickable { onSelected(option); onExpandedChange(false) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    option,
                                    color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2
                                )
                            }
                        }
                        repeat(3 - rowOpts.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
