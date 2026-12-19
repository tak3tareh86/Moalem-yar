package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.seatingChartItems(
    activeClass: LocalClass,
    students: List<LocalStudent>,
    seats: List<SeatAssignment>,
    onGoStudentsTab: () -> Unit,
    onRandomizeSeating: () -> Unit,
    onRotateSeatingWeekly: () -> Unit,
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

    item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRandomizeSeating,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seating_randomize_btn")
            ) {
                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("چیدمان تصادفی", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = onRotateSeatingWeekly,
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seating_rotate_btn")
            ) {
                Icon(Icons.Default.Autorenew, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("چرخش هفتگی", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    item {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MoalemYarColors.Emerald)
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "تخته وایت‌برد و میز آموزگار (برای جابه‌جایی روی هر صندلی بزنید)",
                color = MoalemYarColors.GoldLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    val cols = 4
    val studentById = students.associateBy { it.id }
    val activeSeats = seats.filter { it.studentId in studentById }
    val minRows = (((students.size - 1) / cols) + 1).coerceAtLeast(3)
    val maxSeatRow = activeSeats.maxOfOrNull { it.row + 1 } ?: 0
    val totalRows = maxOf(minRows, maxSeatRow)
    val seatMap = activeSeats.associateBy { it.row to it.col }

    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until totalRows) {
                    Text(
                        text = "ردیف ${(r + 1).toPersianDigits()}",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until cols) {
                            if (c == 2) Spacer(Modifier.size(4.dp))
                            val assigned = seatMap[r to c]?.let { studentById[it.studentId] }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (assigned != null) MoalemYarColors.Emerald.copy(alpha = 0.14f) else MoalemYarColors.Cream)
                                    .border(
                                        width = 0.9.dp,
                                        color = if (assigned != null) MoalemYarColors.Emerald else MoalemYarColors.Gold.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(11.dp)
                                    )
                                    .clickable { onTapSeat(r, c) }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = assigned?.let { "${it.firstName}\n${it.lastName}" } ?: "صندلی خالی",
                                    color = if (assigned != null) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk,
                                    fontSize = 10.sp,
                                    fontWeight = if (assigned != null) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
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
internal fun AssignSeatStudentDialog(
    row: Int,
    col: Int,
    students: List<LocalStudent>,
    seats: List<SeatAssignment>,
    onDismiss: () -> Unit,
    onSelectStudent: (LocalStudent) -> Unit,
    onClearSeat: () -> Unit
) {
    val seatMap = seats.associateBy { it.studentId }
    val isOccupied = seats.any { it.row == row && it.col == col && students.any { stu -> stu.id == it.studentId } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text(
                "انتخاب دانش‌آموز برای ردیف ${(row + 1).toPersianDigits()} - صندلی ${(col + 1).toPersianDigits()}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "اگر دانش‌آموز انتخابی روی صندلی دیگری نشسته باشد، جایش به‌صورت خودکار جابه‌جا می‌شود.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
                if (isOccupied) {
                    OutlinedButton(
                        onClick = onClearSeat,
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clear_seat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventSeat,
                            contentDescription = "خالی کردن صندلی",
                            tint = androidx.compose.ui.graphics.Color(0xFFFFB4A9),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(5.dp))
                        Text(
                            text = "خالی کردن این صندلی",
                            color = androidx.compose.ui.graphics.Color(0xFFFFB4A9),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                students.forEach { stu ->
                    val currentSeat = seatMap[stu.id]
                    val isHere = currentSeat?.row == row && currentSeat.col == col
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isHere) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .clickable { onSelectStudent(stu) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${stu.firstName} ${stu.lastName}", color = MoalemYarColors.OnDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            currentSeat?.let { "ردیف ${(it.row + 1).toPersianDigits()}" } ?: "بدون صندلی",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.GoldLight) }
        }
    )
}
