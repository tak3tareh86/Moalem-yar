package ir.moalemyar.app.ui.calendar

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.CalendarAttachmentRecord
import ir.moalemyar.app.data.local.CalendarPriority
import ir.moalemyar.app.data.local.CalendarSourceModule
import ir.moalemyar.app.data.local.CalendarTimelineEntry
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun parseCalendarHexColor(hex: String, fallback: Color = MoalemYarColors.Emerald): Color {
    if (hex.isBlank()) return fallback
    return runCatching { Color(AndroidColor.parseColor(hex.trim())) }.getOrElse { fallback }
}

internal fun priorityBadgeColor(priority: CalendarPriority): Color = when (priority) {
    CalendarPriority.URGENT -> Color(0xFFC62828)
    CalendarPriority.HIGH -> Color(0xFFD97706)
    CalendarPriority.NORMAL -> MoalemYarColors.Emerald
    CalendarPriority.LOW -> MoalemYarColors.MutedInk
}

internal fun formatTimelineClock(entry: CalendarTimelineEntry): String {
    if (entry.allDay && entry.startTime.isBlank()) return "تمام‌روز"
    if (entry.startTime.isNotBlank() && entry.endTime.isNotBlank()) {
        return "${entry.startTime} تا ${entry.endTime}".toPersianDigits()
    }
    if (entry.startTime.isNotBlank()) {
        return "ساعت ${entry.startTime}".toPersianDigits()
    }
    return "بدون ساعت"
}

@Composable
internal fun CalendarTimelineCard(
    entry: CalendarTimelineEntry,
    compact: Boolean = false,
    showDate: Boolean = false,
    showReorderControls: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onToggleComplete: () -> Unit = {},
    onClick: () -> Unit = {},
    onPostpone: (() -> Unit)? = null,
    onOpenSource: (() -> Unit)? = null
) {
    val accent = parseCalendarHexColor(entry.colorHex)
    val prioColor = priorityBadgeColor(entry.priority)
    val padV = if (compact) 8.dp else 11.dp
    val padH = if (compact) 10.dp else 12.dp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (entry.completed) 0.72f else 1f)
            .then(
                if (entry.isOverdue) {
                    Modifier.border(1.1.dp, Color(0xFFC62828).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                } else {
                    Modifier.border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                }
            )
            .clickable(onClick = onClick)
            .testTag("cal_entry_${entry.uniqueKey}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = padH, vertical = padV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // نوار رنگی دسته‌بندی
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .heightIn(min = if (compact) 36.dp else 46.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )

            if (entry.canToggleComplete) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("cal_toggle_${entry.uniqueKey}")
                ) {
                    Icon(
                        imageVector = if (entry.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = if (entry.completed) "لغو انجام" else "تکمیل مورد",
                        tint = if (entry.completed) MoalemYarColors.Emerald else accent
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.title,
                        color = if (entry.completed) MoalemYarColors.MutedInk else MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        textDecoration = if (entry.completed) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.isRecurring) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "تکرارشونده",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // زمان و تاریخ
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (entry.isOverdue) Color(0xFFC62828) else MoalemYarColors.MutedInk,
                        modifier = Modifier.size(13.dp)
                    )
                    val timeAndDate = buildList {
                        if (showDate) add(entry.dateShamsi.toPersianDigits())
                        add(formatTimelineClock(entry))
                        if (entry.classTitle.isNotBlank()) add(entry.classTitle)
                        if (entry.subject.isNotBlank() && entry.subject != entry.title) add(entry.subject)
                    }.joinToString(" • ")
                    Text(
                        text = timeAndDate,
                        color = if (entry.isOverdue) Color(0xFFC62828) else MoalemYarColors.MutedInk,
                        fontSize = 10.5.sp,
                        fontWeight = if (entry.isOverdue) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!compact && entry.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(13.dp))
                        Text(entry.location, color = MoalemYarColors.Ink.copy(alpha = 0.8f), fontSize = 10.5.sp, maxLines = 1)
                    }
                }

                // برچسب‌ها
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalendarSmallBadge(
                        text = entry.category,
                        bg = accent.copy(alpha = 0.14f),
                        fg = accent
                    )
                    CalendarSmallBadge(
                        text = entry.sourceModule.persianLabel,
                        bg = MoalemYarColors.Cream,
                        fg = MoalemYarColors.ForestDeep
                    )
                    if (entry.priority == CalendarPriority.HIGH || entry.priority == CalendarPriority.URGENT) {
                        CalendarSmallBadge(
                            text = "اولویت: ${entry.priority.persianLabel}",
                            bg = prioColor.copy(alpha = 0.14f),
                            fg = prioColor
                        )
                    }
                    if (entry.isOverdue) {
                        CalendarSmallBadge(
                            text = "عقب‌افتاده",
                            bg = Color(0xFFFDECEC),
                            fg = Color(0xFFC62828)
                        )
                    }
                    if (entry.studentLabel.isNotBlank()) {
                        CalendarSmallBadge(
                            text = entry.studentLabel,
                            bg = MoalemYarColors.Emerald.copy(alpha = 0.12f),
                            fg = MoalemYarColors.Emerald
                        )
                    }
                }
            }

            if (showReorderControls) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "انتقال به بالا",
                            tint = if (canMoveUp) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "انتقال به پایین",
                            tint = if (canMoveDown) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk.copy(alpha = 0.35f)
                        )
                    }
                }
            } else {
                if (onPostpone != null && !entry.completed) {
                    IconButton(onClick = onPostpone) {
                        Icon(
                            Icons.Default.Snooze,
                            contentDescription = "انتقال به تاریخ دیگر",
                            tint = MoalemYarColors.GoldDeep
                        )
                    }
                }
                if (onOpenSource != null && entry.sourceModule !in setOf(CalendarSourceModule.EVENT, CalendarSourceModule.HOLIDAY, CalendarSourceModule.MILESTONE)) {
                    IconButton(onClick = onOpenSource) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "باز کردن در بخش اصلی",
                            tint = MoalemYarColors.Emerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CalendarSmallBadge(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
internal fun CalendarEntryDetailDialog(
    entry: CalendarTimelineEntry,
    attachments: List<CalendarAttachmentRecord>,
    onDismiss: () -> Unit,
    onToggleComplete: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onPostpone: (() -> Unit)?,
    onOpenOriginalModule: (() -> Unit)?,
    onShareAttachment: (CalendarAttachmentRecord) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                Text(
                    "${entry.sourceModule.persianLabel} • ${entry.category}",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                    fontSize = 11.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailInfoLine("تاریخ", entry.dateShamsi.toPersianDigits())
                DetailInfoLine("زمان", formatTimelineClock(entry))
                if (entry.endDateShamsi.isNotBlank() && entry.endDateShamsi != entry.dateShamsi) {
                    DetailInfoLine("تا تاریخ", entry.endDateShamsi.toPersianDigits())
                }
                DetailInfoLine("اولویت", entry.priority.persianLabel)
                if (entry.classTitle.isNotBlank()) DetailInfoLine("کلاس", entry.classTitle)
                if (entry.subject.isNotBlank()) DetailInfoLine("درس", entry.subject)
                if (entry.studentLabel.isNotBlank()) DetailInfoLine("دانش‌آموز", entry.studentLabel)
                if (entry.location.isNotBlank()) DetailInfoLine("مکان", entry.location)
                if (entry.subtitle.isNotBlank()) DetailInfoLine("شرح", entry.subtitle)
                if (entry.notes.isNotBlank()) DetailInfoLine("یادداشت", entry.notes)
                DetailInfoLine("وضعیت", if (entry.completed) "انجام‌شده" else if (entry.isOverdue) "عقب‌افتاده" else "در انتظار / فعال")

                if (attachments.isNotEmpty()) {
                    Text("پیوست‌ها (${attachments.size.toPersianDigits()}):", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    attachments.forEach { att ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Forest)
                                .clickable { onShareAttachment(att) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                            Text(att.fileName, color = MoalemYarColors.Ivory, fontSize = 11.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("بازکردن", color = MoalemYarColors.Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (entry.canToggleComplete) {
                    OutlinedButton(
                        onClick = onToggleComplete,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(
                            if (entry.completed) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = MoalemYarColors.GoldLight
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (entry.completed) "برگرداندن به حالت باز" else "علامت‌گذاری به‌عنوان انجام‌شده",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onPostpone != null && !entry.completed) {
                    OutlinedButton(
                        onClick = onPostpone,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, tint = MoalemYarColors.Gold)
                        Spacer(Modifier.width(6.dp))
                        Text("تعویق به تاریخ دیگر", color = MoalemYarColors.Ivory, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (onOpenOriginalModule != null) {
                    Button(
                        onClick = onOpenOriginalModule,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cal_detail_open_source")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("باز کردن در ${entry.sourceModule.persianLabel}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onEdit != null) {
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cal_detail_edit")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ویرایش", fontWeight = FontWeight.Bold)
                    }
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("cal_detail_delete")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFFFFB4AB), modifier = Modifier.size(16.dp))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun DetailInfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$label:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        Text(value, color = MoalemYarColors.Ivory, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun CategoryDot(hex: String, sizeDp: Int = 10) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(parseCalendarHexColor(hex))
    )
}
