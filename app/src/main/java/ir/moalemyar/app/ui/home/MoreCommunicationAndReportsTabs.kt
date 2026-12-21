package ir.moalemyar.app.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.icu.util.Calendar
import android.icu.util.ULocale
import ir.moalemyar.app.data.local.ClassAnalyticsReport
import ir.moalemyar.app.data.local.CommunicationLogItem
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.ParentMessageTemplates
import ir.moalemyar.app.data.local.StudentPortfolioReport
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.formatWithPersianThousands
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits

internal fun LazyListScope.moreCommunicationTabItems(
    logs: List<CommunicationLogItem>,
    todayShamsi: String,
    filterStatus: String,
    searchQuery: String,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddLog: () -> Unit,
    onToggleResolved: (CommunicationLogItem) -> Unit,
    onEditLog: (CommunicationLogItem) -> Unit,
    onRequestDeleteLog: (CommunicationLogItem) -> Unit,
    onCallParent: (String) -> Unit,
    onSmsParent: (log: CommunicationLogItem) -> Unit,
    onOpenTemplateById: (String) -> Unit,
    onOpenTemplatesDialog: () -> Unit,
    onExportCommPdf: () -> Unit
) {
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "ارتباط مؤثر با اولیا و پیگیری‌ها",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            "مدیریت تماس‌ها، جلسات حضوری و پیام‌های تربیتی",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Emerald)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            "${logs.size.toPersianDigits()} مورد",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAddLog,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("more_comm_add_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ثبت جلسه / ارتباط", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                    }

                    Button(
                        onClick = onOpenTemplatesDialog,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Emerald,
                            contentColor = MoalemYarColors.GoldLight
                        ),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("more_comm_templates_btn")
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("قالب‌های پیام", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }

                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                Text("شروع سریع با قالب هوشمند:", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ParentMessageTemplates.templates.forEach { tpl ->
                        OutlinedButton(
                            onClick = { onOpenTemplateById(tpl.id) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(tpl.title, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (logs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onExportCommPdf,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, MoalemYarColors.Ivory.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("more_comm_export_pdf_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.Ivory, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("خروجی PDF رسمی سوابق ارتباط با اولیا", color = MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    item {
        ModernSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = "جستجو در نام دانش‌آموز، ولی، شماره تماس یا موضوع..."
        )
    }

    val followUpCount = logs.count { it.status == "follow_up" }
    val loggedCount = logs.count { it.status == "logged" }
    val resolvedCount = logs.count { it.status == "resolved" }
    val chipAll = "همه (${logs.size.toPersianDigits()})"
    val chipFollow = "نیازمند پیگیری (${followUpCount.toPersianDigits()})"
    val chipLogged = "ثبت‌شده (${loggedCount.toPersianDigits()})"
    val chipResolved = "انجام‌شده (${resolvedCount.toPersianDigits()})"
    val currentChip = when (filterStatus) {
        "نیازمند پیگیری" -> chipFollow
        "ثبت‌شده" -> chipLogged
        "انجام‌شده" -> chipResolved
        else -> chipAll
    }

    item {
        ModernFilterChipRow(
            options = listOf(chipAll, chipFollow, chipLogged, chipResolved),
            selected = currentChip,
            onSelect = { picked ->
                onFilterChange(
                    when {
                        picked.startsWith("نیازمند") -> "نیازمند پیگیری"
                        picked.startsWith("ثبت") -> "ثبت‌شده"
                        picked.startsWith("انجام") -> "انجام‌شده"
                        else -> "همه"
                    }
                )
            }
        )
    }

    val statusCode = when (filterStatus) {
        "نیازمند پیگیری" -> "follow_up"
        "انجام‌شده" -> "resolved"
        "ثبت‌شده" -> "logged"
        else -> null
    }
    val needle = searchQuery.trim().lowercase()
    val needleAscii = needle.toAsciiDigits()
    val visible = logs.filter { log ->
        val matchesStatus = statusCode == null || log.status == statusCode
        val matchesSearch = needle.isEmpty() ||
            log.subject.lowercase().contains(needle) ||
            log.studentName.lowercase().contains(needle) ||
            log.contactName.lowercase().contains(needle) ||
            log.details.lowercase().contains(needle) ||
            log.studentPhone.toAsciiDigits().contains(needleAscii) ||
            log.followUpDateShamsi.contains(needleAscii)
        matchesStatus && matchesSearch
    }

    if (visible.isEmpty()) {
        item {
            MyClassEmptyStateCard(
                title = if (logs.isEmpty()) "سابقه ارتباطی ثبت نشده است" else "موردی مطابق فیلتر پیدا نشد",
                description = if (logs.isEmpty()) "تماس‌ها، جلسات حضوری و پیگیری‌های اولیا را برای هر دانش‌آموز ثبت کنید تا سوابق دقیق بمانند."
                else "فیلتر وضعیت یا عبارت جستجو را تغییر دهید.",
                actionLabel = "ثبت اولین ارتباط",
                onAction = onAddLog,
                testTag = "more_comm_empty"
            )
        }
    } else {
        items(visible, key = { it.id }) { log ->
            val methodLabel = when (log.method) {
                "phone" -> "تلفنی"
                "message", "پیامک/پیام‌رسان" -> "پیامک / پیام‌رسان"
                else -> "حضوری"
            }
            val (statusLabel, statusBg) = when (log.status) {
                "follow_up" -> "نیازمند پیگیری" to MoalemYarColors.GoldDeep
                "resolved" -> "انجام‌شده" to MoalemYarColors.Emerald
                else -> "ثبت‌شده" to MoalemYarColors.Turquoise
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(log.subject, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            val who = listOfNotNull(
                                log.studentName.ifBlank { "عمومی کلاس" },
                                log.contactName.ifBlank { null },
                                methodLabel
                            ).joinToString(" • ")
                            Text(who, color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                            val dateText = if (log.happenedDateShamsi.isNotBlank()) {
                                log.happenedDateShamsi
                            } else if (log.happenedAt > 0L) {
                                val loggedCal = Calendar.getInstance(ULocale("fa_IR@calendar=persian")).apply {
                                    timeInMillis = log.happenedAt
                                }
                                formatNumericPersianDate(loggedCal)
                            } else ""
                            if (dateText.isNotBlank()) {
                                Text(
                                    "تاریخ ارتباط: ${dateText.toPersianDigits()}",
                                    color = MoalemYarColors.MutedInk.copy(alpha = 0.85f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(statusBg)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(statusLabel, color = MoalemYarColors.OnDark, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (log.details.isNotBlank()) {
                        Text(log.details, color = MoalemYarColors.Ink.copy(alpha = 0.88f), fontSize = 12.sp)
                    }
                    if (log.agreement.isNotBlank()) {
                        Text(
                            "توافق و پیگیری مورد توافق: ${log.agreement}",
                            color = MoalemYarColors.Emerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (log.followUpDateShamsi.isNotBlank()) {
                        val diff = daysBetweenPersianDates(todayShamsi, log.followUpDateShamsi)
                        val isOverdue = log.status != "resolved" && diff != null && diff < 0
                        val followLabel = when {
                            isOverdue -> "پیگیری عقب‌افتاده: ${log.followUpDateShamsi.toPersianDigits()}"
                            log.status != "resolved" && diff == 0 -> "موعد پیگیری امروز: ${log.followUpDateShamsi.toPersianDigits()}"
                            else -> "موعد پیگیری: ${log.followUpDateShamsi.toPersianDigits()}"
                        }
                        Text(
                            followLabel,
                            color = if (isOverdue) Color(0xFF9E2A2B) else MoalemYarColors.Emerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (log.studentPhone.isNotBlank()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onCallParent(log.studentPhone) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("تماس با ولی", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSmsParent(log) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Sms, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("پیامک سریع", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (log.studentId != null) {
                        Text(
                            "شماره تماس ولی برای این دانش‌آموز ثبت نشده است.",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.5.sp
                        )
                    }
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onToggleResolved(log) },
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(0.8.dp, MoalemYarColors.Emerald),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text(
                                if (log.status == "resolved") "بازگشایی پرونده" else "تکمیل پیگیری",
                                color = MoalemYarColors.Emerald,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { onEditLog(log) }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش ارتباط", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onRequestDeleteLog(log) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف ارتباط", tint = Color(0xFF9E2A2B), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.moreReportsTabItems(
    activeClass: LocalClass?,
    classReport: ClassAnalyticsReport?,
    students: List<LocalStudent>,
    studentSearchQuery: String,
    onStudentSearchChange: (String) -> Unit,
    selectedStudent: LocalStudent?,
    portfolio: StudentPortfolioReport?,
    reportMonthTitle: String,
    reportTermTitle: String,
    onSelectTermTitle: (String) -> Unit,
    onPrevReportMonth: () -> Unit,
    onNextReportMonth: () -> Unit,
    onSelectStudent: (LocalStudent) -> Unit,
    onOpenMyClass: () -> Unit,
    onExportClassPdf: () -> Unit,
    onShareClassReport: () -> Unit,
    onExportMonthlyAttendancePdf: () -> Unit,
    onShareMonthlyAttendancePdf: () -> Unit,
    onExportMonthlyAttendanceCsv: () -> Unit,
    onExportStudentCsvRoster: () -> Unit,
    onExportOfficialReportCardPdf: () -> Unit,
    onShareOfficialReportCardPdf: () -> Unit,
    onShareStudentPortfolio: () -> Unit,
    onExportAllClassReportCardsPdf: () -> Unit,
    onShareAllClassReportCardsPdf: () -> Unit,
    onOpenCertificateDialog: () -> Unit
) {
    if (activeClass == null || classReport == null) {
        item {
            MyClassEmptyStateCard(
                title = "ابتدا یک کلاس انتخاب یا ثبت کنید",
                description = "گزارش‌های تحلیلی حضور، تکالیف، ارزشیابی و کارنامه رسمی دانش‌آموزان برای کلاس فعال تهیه می‌شوند.",
                actionLabel = "ثبت یا انتخاب کلاس",
                onAction = onOpenMyClass,
                testTag = "more_reports_no_class"
            )
        }
        return
    }

    // ۱. گزارش زنده کلاس
    item {
        val totalAttRaw = classReport.presentCount + classReport.absentCount + classReport.lateCount + classReport.excusedCount
        val presentPct = if (totalAttRaw > 0) ((classReport.presentCount.toFloat() / totalAttRaw) * 100f).toInt() else 0
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("تحلیل عملکرد کلاس ${activeClass.title}", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                        Text("آمار واقعی حضوروغیاب، تکالیف، صندوق و ارزشیابی", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Emerald)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text("${classReport.studentCount.toPersianDigits()} دانش‌آموز", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }

                if (totalAttRaw == 0) {
                    Text(
                        "هنوز حضوروغیابی برای این کلاس ثبت نشده است.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 11.5.sp
                    )
                } else {
                    Text(
                        "حضور: ${classReport.presentCount.toPersianDigits()} (${presentPct.toPersianDigits()}٪) • غیبت: ${classReport.absentCount.toPersianDigits()} • تأخیر: ${classReport.lateCount.toPersianDigits()} • موجه: ${classReport.excusedCount.toPersianDigits()}",
                        color = MoalemYarColors.Ink,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { (presentPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(6.dp)),
                        color = MoalemYarColors.Emerald,
                        trackColor = MoalemYarColors.Cream
                    )
                }

                Text(
                    "تکالیف کل: ${classReport.assignmentsTotal.toPersianDigits()} (${classReport.assignmentsOpen.toPersianDigits()} باز) • ستاره‌ها: ${classReport.totalStars.toPersianDigits()} • گروه‌ها: ${classReport.groupsCount.toPersianDigits()}",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(MoalemYarColors.Cream)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("موجودی صندوق کلاس:", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${classReport.financeBalance.formatWithPersianThousands()} تومان",
                        color = if (classReport.financeBalance >= 0) MoalemYarColors.Emerald else Color(0xFF9E2A2B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                val evalTotal = classReport.evaluationLevels.values.sum().coerceAtLeast(1)
                if (classReport.evaluationLevels.isNotEmpty()) {
                    HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    Text("توزیع سطوح ارزشیابی توصیفی:", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    DESCRIPTIVE_LEVELS.forEach { lvl ->
                        val cnt = classReport.evaluationLevels[lvl] ?: 0
                        val barColor = when (lvl) {
                            "خیلی خوب" -> MoalemYarColors.Emerald
                            "خوب" -> MoalemYarColors.Turquoise
                            "قابل قبول" -> MoalemYarColors.GoldDeep
                            else -> Color(0xFF9E2A2B)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(lvl, color = MoalemYarColors.Ink, fontSize = 11.sp, modifier = Modifier.weight(0.36f))
                            LinearProgressIndicator(
                                progress = { (cnt.toFloat() / evalTotal).coerceIn(0f, 1f) },
                                modifier = Modifier.weight(0.5f).height(8.dp).clip(RoundedCornerShape(5.dp)),
                                color = barColor,
                                trackColor = MoalemYarColors.Cream
                            )
                            Text(cnt.toPersianDigits(), color = barColor, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportClassPdf,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("PDF گزارش کلاس", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShareClassReport,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("اشتراک", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // ۲. دفتر حضور و غیاب ماهانه و لیست کلاس
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("دفتر حضور و غیاب ماهانه و لیست کلاس", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MoalemYarColors.Cream).padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevReportMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل", tint = MoalemYarColors.ForestDeep)
                    }
                    Text(reportMonthTitle, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                    IconButton(onClick = onNextReportMonth) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد", tint = MoalemYarColors.ForestDeep)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportMonthlyAttendancePdf,
                        enabled = students.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("PDF دفتر ماهانه", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShareMonthlyAttendancePdf,
                        enabled = students.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.95f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("ارسال PDF", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportMonthlyAttendanceCsv,
                        enabled = students.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("اکسل CSV ماهانه", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onExportStudentCsvRoster,
                        enabled = students.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("لیست کلاس CSV", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // ۳. کارنامه رسمی توصیفی دانش‌آموز
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("کارنامه رسمی توصیفی (نوبت اول / دوم)", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("نوبت اول", "نوبت دوم").forEach { term ->
                        val picked = reportTermTitle == term
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                                .clickable { onSelectTermTitle(term) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(term, color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (students.isEmpty()) {
                    Text("هنوز دانش‌آموزی در این کلاس ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 12.sp)
                } else {
                    if (students.size > 5) {
                        OutlinedTextField(
                            value = studentSearchQuery,
                            onValueChange = onStudentSearchChange,
                            label = { Text("جستجوی دانش‌آموز") },
                            singleLine = true,
                            colors = lightCardFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filteredStudents = students.filter { stu ->
                        val q = studentSearchQuery.trim().lowercase()
                        q.isEmpty() || "${stu.firstName} ${stu.lastName}".lowercase().contains(q)
                    }
                    if (filteredStudents.isEmpty()) {
                        Text("دانش‌آموزی با این نام پیدا نشد.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filteredStudents, key = { it.id }) { stu ->
                                val picked = selectedStudent?.id == stu.id
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.Cream)
                                        .clickable { onSelectStudent(stu) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${stu.firstName} ${stu.lastName}",
                                        color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (portfolio != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MoalemYarColors.ForestDeep.copy(alpha = 0.06f)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${portfolio.student.firstName} ${portfolio.student.lastName}", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                Text(reportTermTitle, color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "حاضر: ${portfolio.presentCount.toPersianDigits()} • غایب: ${portfolio.absentCount.toPersianDigits()} • تأخیر: ${portfolio.lateCount.toPersianDigits()} • ستاره‌ها: ${portfolio.starCount.toPersianDigits()}",
                                color = MoalemYarColors.Ink,
                                fontSize = 11.5.sp
                            )
                            Text(
                                "تکالیف تحویلی: ${portfolio.submittedTasksCount.toPersianDigits()} • در انتظار: ${portfolio.pendingTasksCount.toPersianDigits()}" +
                                    (portfolio.averageProgress?.let { " • میانگین مهارت: ${it.toPersianDigits()}٪" } ?: ""),
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onExportOfficialReportCardPdf,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("کارنامه فردی PDF", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onShareOfficialReportCardPdf,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ارسال فردی", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = onShareStudentPortfolio,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("ارسال خلاصه متنی وضعیت دانش‌آموز", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onExportAllClassReportCardsPdf,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.weight(1.1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("کارنامه کل کلاس (${students.size.toPersianDigits()} نفر)", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onShareAllClassReportCardsPdf,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.8f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("ارسال کل کلاس", color = MoalemYarColors.Emerald, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = onOpenCertificateDialog,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("صدور لوح تقدیر و تشویق دیجیتال", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
