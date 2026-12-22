package ir.moalemyar.app.ui.home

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.persianAttendanceStatusLabel
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar

internal fun LazyListScope.studentsTabItems(
    activeClass: LocalClass?,
    students: List<LocalStudent>,
    totalStudentCount: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    studentFilter: String,
    onSelectStudentFilter: (String) -> Unit,
    incompleteCount: Int,
    todayAbsentLateCount: Int,
    ungroupedCount: Int,
    todayAttendance: Map<Long, String>,
    studentGroupMap: Map<Long, String>,
    studentStarCounts: Map<Long, Int>,
    onAddClassClick: () -> Unit,
    onAddStudentClick: () -> Unit,
    onBulkImportClick: () -> Unit,
    onRandomPickerClick: () -> Unit,
    onAwardStarClick: (LocalStudent) -> Unit,
    onStudentClick: (LocalStudent) -> Unit
) {
    if (activeClass == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس انتخاب یا ثبت کنید",
                description = "برای مشاهده و مدیریت پرونده دانش‌آموزان، لازم است ابتدا یک کلاس ایجاد شود.",
                actionLabel = "ثبت کلاس جدید",
                onAction = onAddClassClick,
                testTag = "students_empty_add_class"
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("جستجو نام دانش‌آموز یا ولی...", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "جستجو",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "پاک کردن جستجو",
                                tint = MoalemYarColors.Ivory,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(15.dp),
                colors = myClassFieldColors(),
                modifier = Modifier.weight(1f).testTag("student_search_input")
            )

            Button(
                onClick = onAddStudentClick,
                shape = RoundedCornerShape(15.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("add_student_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "افزودن دانش‌آموز",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(4.dp))
                Text("افزودن", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onBulkImportClick)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("bulk_import_students_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GroupAdd,
                    contentDescription = "افزودن گروهی دانش‌آموزان",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.size(5.dp))
                Text(
                    text = "افزودن گروهی اسامی",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.Emerald)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable(enabled = totalStudentCount > 0, onClick = onRandomPickerClick)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("random_student_picker_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = "قرعه‌کشی کلاسی",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.size(5.dp))
                Text(
                    text = "قرعه‌کشی کلاسی",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (totalStudentCount > 0) {
        item {
            val studentFilters = listOf(
                "all" to "همه (${totalStudentCount.toPersianDigits()})",
                "incomplete" to "پرونده ناقص (${incompleteCount.toPersianDigits()})",
                "absent_late" to "غایب/تأخیر امروز (${todayAbsentLateCount.toPersianDigits()})",
                "ungrouped" to "بدون گروه (${ungroupedCount.toPersianDigits()})"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(studentFilters, key = { it.first }) { (key, label) ->
                    val selected = studentFilter == key
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
                            .border(
                                width = if (selected) 1.dp else 0.7.dp,
                                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { onSelectStudentFilter(key) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("student_filter_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (students.isEmpty()) {
        item {
            if (totalStudentCount == 0) {
                MyClassEmptyStateCard(
                    title = "فهرست کلاس «${activeClass.title}» خالی است",
                    description = "دانش‌آموزان این کلاس را تکی یا یک‌جا اضافه کنید تا حضور و غیاب و سوابق آموزشی آن‌ها مدیریت شود.",
                    actionLabel = "ثبت اولین دانش‌آموز",
                    onAction = onAddStudentClick,
                    testTag = "students_empty_add_student"
                )
            } else {
                MyClassEmptyStateCard(
                    title = "نتیجه‌ای یافت نشد",
                    description = if (searchQuery.isNotBlank()) {
                        "دانش‌آموزی مطابق با «$searchQuery» در این فیلتر پیدا نشد."
                    } else {
                        "دانش‌آموزی در فیلتر انتخاب‌شده وجود ندارد."
                    },
                    actionLabel = "نمایش همه دانش‌آموزان",
                    onAction = {
                        onSearchChange("")
                        onSelectStudentFilter("all")
                    },
                    testTag = "students_clear_search_button"
                )
            }
        }
    } else {
        items(students, key = { it.id }) { student ->
            StudentDirectoryCard(
                student = student,
                todayStatus = todayAttendance[student.id],
                groupTitle = studentGroupMap[student.id],
                starCount = studentStarCounts[student.id] ?: 0,
                onAwardStar = { onAwardStarClick(student) },
                onClick = { onStudentClick(student) }
            )
        }
    }
}

@Composable
private fun StudentDirectoryCard(
    student: LocalStudent,
    todayStatus: String?,
    groupTitle: String?,
    starCount: Int,
    onAwardStar: () -> Unit,
    onClick: () -> Unit
) {
    val profileIncomplete = student.parentName.isBlank() || student.parentPhone.isBlank()

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_card_${student.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudentAvatar(
                    photoPath = student.photoPath,
                    firstName = student.firstName,
                    size = 44.dp,
                    borderColor = MoalemYarColors.Gold,
                    fontSizeSp = 15
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${student.firstName} ${student.lastName}",
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!groupTitle.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(MoalemYarColors.Forest.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
                            ) {
                                Text(
                                    text = groupTitle,
                                    color = MoalemYarColors.Forest,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (student.parentName.isNotBlank()) {
                        Text(
                            text = "ولی: ${student.parentName}",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (profileIncomplete) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "پرونده ناقص",
                                tint = MoalemYarColors.GoldDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "نیازمند تکمیل مشخصات ولی",
                                color = MoalemYarColors.GoldDeep,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (student.notes.isNotBlank()) {
                        Text(
                            text = student.notes,
                            color = MoalemYarColors.MutedInk.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AttendanceStatusBadge(status = todayStatus)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MoalemYarColors.Gold.copy(alpha = 0.25f))
                                .border(0.7.dp, MoalemYarColors.GoldDeep.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable(onClick = onAwardStar)
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                .testTag("student_star_badge_${student.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "اعطای ستاره تشویقی",
                                tint = MoalemYarColors.GoldDeep,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (starCount > 0) starCount.toPersianDigits() else "+",
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "باز کردن پرونده دانش‌آموز",
                            tint = MoalemYarColors.Emerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.Gold.copy(alpha = 0.12f))
                    .border(0.6.dp, MoalemYarColors.GoldDeep.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "شماره تلفن ولی",
                        tint = MoalemYarColors.ForestDeep,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (student.parentPhone.isNotBlank()) {
                            "شماره تلفن: ${student.parentPhone.toPersianDigits()}"
                        } else {
                            "شماره تلفن: ثبت‌نشده"
                        },
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatusBadge(status: String?) {
    val (bg, fg, label) = when (status) {
        "present" -> Triple(MoalemYarColors.Emerald, MoalemYarColors.GoldLight, "حاضر")
        "absent" -> Triple(Color(0xFF9E2A2B), Color(0xFFFFECEA), "غایب")
        "late" -> Triple(MoalemYarColors.GoldDeep, Color.White, "تأخیر")
        "excused" -> Triple(MoalemYarColors.Forest, MoalemYarColors.Ivory, "موجه")
        else -> Triple(MoalemYarColors.Ivory, MoalemYarColors.MutedInk, "ثبت‌نشده")
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}


internal fun LazyListScope.classesTabItems(
    classes: List<LocalClass>,
    activeClass: LocalClass?,
    classStudentCounts: Map<Long, Int>,
    onAddClassClick: () -> Unit,
    onSelectClass: (LocalClass) -> Unit,
    onManageSubjects: (LocalClass) -> Unit,
    onEditClass: (LocalClass) -> Unit,
    onDeleteClass: (LocalClass) -> Unit
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "فهرست کلاس‌های ثبت‌شده",
                color = MoalemYarColors.GoldLight,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onAddClassClick,
                shape = RoundedCornerShape(13.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("classes_tab_add_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "ثبت کلاس جدید",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(4.dp))
                Text("ثبت کلاس جدید", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    if (classes.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "هنوز کلاسی نساخته‌اید",
                description = "با ثبت کلاس‌های مختلف می‌توانید اطلاعات هر کلاس را به‌صورت جداگانه مدیریت کنید.",
                actionLabel = "ثبت اولین کلاس",
                onAction = onAddClassClick,
                testTag = "classes_empty_add_button"
            )
        }
    } else {
        items(classes, key = { "cls_${it.id}" }) { cls ->
            val isActive = cls.id == activeClass?.id
            val studentCount = classStudentCounts[cls.id] ?: 0
            val subtitle = listOf(
                cls.grade.takeIf { it.isNotBlank() }?.let { "پایه $it" },
                cls.schoolYear.takeIf { it.isNotBlank() }?.let { "سال ${it.toPersianDigits()}" }
            ).filterNotNull().joinToString(" • ")

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("class_manage_card_${cls.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isActive) 1.5.dp else 0.8.dp,
                            color = if (isActive) MoalemYarColors.Emerald else MoalemYarColors.Gold.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = cls.title,
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = subtitle.ifBlank { "پایه و سال تحصیلی ثبت نشده" },
                                color = MoalemYarColors.MutedInk,
                                fontSize = 11.sp
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isActive) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MoalemYarColors.Emerald)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "کلاس فعال",
                                        tint = MoalemYarColors.GoldLight,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "فعال",
                                        color = MoalemYarColors.GoldLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "${studentCount.toPersianDigits()} دانش‌آموز",
                                color = MoalemYarColors.Forest,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isActive) {
                            Button(
                                onClick = { onSelectClass(cls) },
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoalemYarColors.Emerald,
                                    contentColor = MoalemYarColors.GoldLight
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("select_class_button_${cls.id}")
                            ) {
                                Text("انتخاب به‌عنوان فعال", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onManageSubjects(cls) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("manage_subjects_button_${cls.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "دروس پایه",
                                tint = MoalemYarColors.Emerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("دروس پایه", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onEditClass(cls) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_class_button_${cls.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "ویرایش کلاس",
                                tint = MoalemYarColors.ForestDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("ویرایش", color = MoalemYarColors.ForestDeep, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { onDeleteClass(cls) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("delete_class_button_${cls.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف کلاس",
                                tint = Color(0xFF9E2A2B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("حذف", color = Color(0xFF9E2A2B), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MyClassEmptyStateCard(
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
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                fontSize = 11.5.sp
            )
            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
