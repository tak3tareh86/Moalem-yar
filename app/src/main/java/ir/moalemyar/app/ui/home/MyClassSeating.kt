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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.SeatAssignment
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.seatingChartItems(
    activeClass: LocalClass,
    students: List<LocalStudent>,
    seats: List<SeatAssignment>,
    onGoStudentsTab: () -> Unit,
    onRandomizeSeating: () -> Unit,
    onRotateSeatingWeekly: () -> Unit,
    onClearAllSeating: () -> Unit,
    onTapSeat: (row: Int, col: Int) -> Unit
) {
    if (students.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = "دانش‌آموزی برای چینش صندلی نیست",
                description = "ابتدا دانش‌آموزان کلاس «${activeClass.title}» را ثبت کنید تا نقشه صندلی‌ها چیده شود.",
                actionLabel = "افزودن دانش‌آموز",
                onAction = onGoStudentsTab,
                testTag = "seating_empty_go_students"
            )
        }
        return
    }

    val cols = 4
    val studentById = students.associateBy { it.id }
    val activeSeats = seats.filter { it.studentId in studentById }
    val assignedIds = activeSeats.map { it.studentId }.toSet()
    val unassignedStudents = students.filter { it.id !in assignedIds }
    val minRows = (((students.size - 1) / cols) + 1).coerceAtLeast(3)
    val maxSeatRow = activeSeats.maxOfOrNull { it.row + 1 } ?: 0
    val totalRows = maxOf(minRows, maxSeatRow)
    val seatMap = activeSeats.associateBy { it.row to it.col }

    // کارت خلاصه وضعیت صندلی‌ها
    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MoalemYarColors.ForestDeep,
            border = BorderStroke(1.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoalemYarGradients.darkSurface)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SeatingStatPill(
                    value = "${assignedIds.size.toPersianDigits()} از ${students.size.toPersianDigits()}",
                    label = "نشسته‌شده",
                    valueColor = MoalemYarColors.GoldLight
                )
                Box(modifier = Modifier.width(1.dp).height(28.dp).background(MoalemYarColors.Gold.copy(alpha = 0.25f)))
                SeatingStatPill(
                    value = unassignedStudents.size.toPersianDigits(),
                    label = "بدون صندلی",
                    valueColor = if (unassignedStudents.isEmpty()) Color(0xFF8BE2B6) else Color(0xFFFFCF70)
                )
                Box(modifier = Modifier.width(1.dp).height(28.dp).background(MoalemYarColors.Gold.copy(alpha = 0.25f)))
                SeatingStatPill(
                    value = totalRows.toPersianDigits(),
                    label = "ردیف نیمکت",
                    valueColor = MoalemYarColors.Ivory
                )
            }
        }
    }

    // نوار ابزار مدرن چیدمان
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onRandomizeSeating,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("seating_randomize_btn")
            ) {
                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("چیدمان تصادفی", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onRotateSeatingWeekly,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MoalemYarColors.Gold.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("seating_rotate_btn")
            ) {
                Icon(Icons.Default.Autorenew, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("چرخش هفتگی", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (activeSeats.isNotEmpty()) {
                IconButton(
                    onClick = onClearAllSeating,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF9E2A2B).copy(alpha = 0.22f))
                        .border(0.9.dp, Color(0xFFFFB4AB).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .testTag("seating_clear_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "پاک کردن کل چیدمان صندلی‌ها",
                        tint = Color(0xFFFFB4AB),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // هشدار دانش‌آموزان بدون صندلی (در صورت وجود)
    if (unassignedStudents.isNotEmpty()) {
        item {
            val previewNames = unassignedStudents.take(4).joinToString("، ") { "${it.firstName} ${it.lastName}" }
            val extra = if (unassignedStudents.size > 4) " و ${(unassignedStudents.size - 4).toPersianDigits()} نفر دیگر" else ""
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF634817).copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventSeat,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${unassignedStudents.size.toPersianDigits()} نفر بدون صندلی: $previewNames$extra",
                        color = MoalemYarColors.Ivory,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // نقشه مدرن کلاس درس (تخته وایت‌برد + میز آموزگار + نیمکت‌های دونفره و راهروی میانی)
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // بخش جلوی کلاس: تخته وایت‌برد و میز آموزگار
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MoalemYarColors.ForestDeep, MoalemYarColors.Emerald, MoalemYarColors.ForestDeep)
                                )
                            )
                            .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "تخته وایت‌برد و میز آموزگار",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Text(
                        text = "برای انتخاب یا جابه‌جایی دانش‌آموز، روی هر صندلی بزنید",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.sp
                    )
                }

                // سرستون‌های نیمکت‌های دوگانه
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نیمکت سمت راست",
                        color = MoalemYarColors.Emerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(18.dp))
                    Text(
                        text = "نیمکت سمت چپ",
                        color = MoalemYarColors.Emerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }

                // ردیف‌های نیمکت دونفره
                for (r in 0 until totalRows) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (r == 0) MoalemYarColors.Gold.copy(alpha = 0.25f) else MoalemYarColors.Cream
                            ) {
                                Text(
                                    text = if (r == 0) "ردیف ۱ • جلو" else "ردیف ${(r + 1).toPersianDigits()}",
                                    color = if (r == 0) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                thickness = 0.6.dp,
                                color = MoalemYarColors.Gold.copy(alpha = 0.28f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // نیمکت اول (۲ صندلی)
                            for (c in 0 until 2) {
                                val assigned = seatMap[r to c]?.let { studentById[it.studentId] }
                                ModernSeatDeskTile(
                                    seatNumber = c + 1,
                                    student = assigned,
                                    isFrontRow = r == 0,
                                    onClick = { onTapSeat(r, c) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // راهروی میانی
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .background(MoalemYarColors.Gold.copy(alpha = 0.35f))
                                )
                            }
                            // نیمکت دوم (۲ صندلی)
                            for (c in 2 until cols) {
                                val assigned = seatMap[r to c]?.let { studentById[it.studentId] }
                                ModernSeatDeskTile(
                                    seatNumber = c + 1,
                                    student = assigned,
                                    isFrontRow = r == 0,
                                    onClick = { onTapSeat(r, c) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatingStatPill(
    value: String,
    label: String,
    valueColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = MoalemYarColors.Ivory.copy(alpha = 0.76f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ModernSeatDeskTile(
    seatNumber: Int,
    student: LocalStudent?,
    isFrontRow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOccupied = student != null
    val bgColor = if (isOccupied) {
        MoalemYarColors.Emerald.copy(alpha = if (isFrontRow) 0.14f else 0.09f)
    } else {
        MoalemYarColors.Cream.copy(alpha = 0.85f)
    }
    val borderColor = if (isOccupied) {
        if (isFrontRow) MoalemYarColors.GoldDeep.copy(alpha = 0.65f) else MoalemYarColors.Emerald.copy(alpha = 0.55f)
    } else {
        MoalemYarColors.Gold.copy(alpha = 0.35f)
    }

    Box(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(width = if (isOccupied) 1.dp else 0.8.dp, color = borderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        // نشان کوچک شماره صندلی
        Text(
            text = seatNumber.toPersianDigits(),
            color = if (isOccupied) MoalemYarColors.Emerald.copy(alpha = 0.65f) else MoalemYarColors.MutedInk.copy(alpha = 0.55f),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 2.dp)
        )

        if (student != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isFrontRow) MoalemYarColors.Gold.copy(alpha = 0.3f) else MoalemYarColors.Emerald.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = student.firstName.trim().firstOrNull()?.toString().orEmpty(),
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = student.firstName,
                    color = MoalemYarColors.ForestDeep,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = student.lastName,
                    color = MoalemYarColors.MutedInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "صندلی خالی",
                    tint = MoalemYarColors.MutedInk.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "خالی",
                    color = MoalemYarColors.MutedInk.copy(alpha = 0.8f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssignSeatStudentDialog(
    row: Int,
    col: Int,
    students: List<LocalStudent>,
    seats: List<SeatAssignment>,
    onDismiss: () -> Unit,
    onSelectStudent: (LocalStudent) -> Unit,
    onClearSeat: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val seatMap = remember(seats) { seats.associateBy { it.studentId } }
    val isOccupied = remember(seats, students, row, col) {
        seats.any { it.row == row && it.col == col && students.any { stu -> stu.id == it.studentId } }
    }

    // مرتب‌سازی هوشمند: ابتدا دانش‌آموزان بدون صندلی، سپس دانش‌آموز حاضر و بقیه
    val filteredStudents = remember(students, seatMap, searchQuery, row, col) {
        val q = searchQuery.trim().lowercase()
        students
            .filter { stu ->
                q.isEmpty() || "${stu.firstName} ${stu.lastName}".lowercase().contains(q)
            }
            .sortedWith(
                compareBy<LocalStudent> { stu ->
                    val s = seatMap[stu.id]
                    when {
                        s == null -> 0
                        s.row == row && s.col == col -> 1
                        else -> 2
                    }
                }.thenBy { it.lastName }.thenBy { it.firstName }
            )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MoalemYarColors.ForestDeep,
        contentColor = MoalemYarColors.Ivory,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 4.5.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Gold.copy(alpha = 0.5f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MoalemYarColors.Gold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.EventSeat, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = "ردیف ${(row + 1).toPersianDigits()} • صندلی ${(col + 1).toPersianDigits()}",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "اگر دانش‌آموز روی صندلی دیگری باشد، خودکار جابه‌جا می‌شود.",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                            fontSize = 10.5.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن", tint = MoalemYarColors.GoldLight)
                }
            }

            ModernSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "جستجوی نام دانش‌آموز...",
                modifier = Modifier.fillMaxWidth()
            )

            if (isOccupied) {
                OutlinedButton(
                    onClick = onClearSeat,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, Color(0xFFFFB4AB).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("clear_seat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EventSeat,
                        contentDescription = null,
                        tint = Color(0xFFFFB4AB),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "خالی کردن این صندلی",
                        color = Color(0xFFFFB4AB),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(filteredStudents, key = { it.id }) { stu ->
                    val currentSeat = seatMap[stu.id]
                    val isHere = currentSeat?.row == row && currentSeat.col == col
                    val isUnassigned = currentSeat == null
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = when {
                            isHere -> MoalemYarColors.Emerald
                            isUnassigned -> MoalemYarColors.Gold.copy(alpha = 0.14f)
                            else -> MoalemYarColors.Forest
                        },
                        border = BorderStroke(
                            width = if (isHere || isUnassigned) 1.dp else 0.7.dp,
                            color = if (isHere || isUnassigned) MoalemYarColors.Gold.copy(alpha = 0.6f) else MoalemYarColors.Gold.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { onSelectStudent(stu) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MoalemYarColors.Gold.copy(alpha = if (isHere) 0.35f else 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stu.firstName.trim().firstOrNull()?.toString().orEmpty(),
                                        color = MoalemYarColors.GoldLight,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = "${stu.firstName} ${stu.lastName}",
                                    color = MoalemYarColors.OnDark,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = when {
                                        isHere -> "همین صندلی"
                                        currentSeat != null -> "ردیف ${(currentSeat.row + 1).toPersianDigits()} • ص ${(currentSeat.col + 1).toPersianDigits()}"
                                        else -> "بدون صندلی"
                                    },
                                    color = if (isHere || isUnassigned) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.7f),
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isHere || isUnassigned) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isHere) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
