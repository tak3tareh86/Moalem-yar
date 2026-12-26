package ir.moalemyar.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.CalendarDayHolidaysSummary
import ir.moalemyar.app.data.local.CalendarMonthlyReviewSummary
import ir.moalemyar.app.data.local.CalendarPriority
import ir.moalemyar.app.data.local.CalendarSourceModule
import ir.moalemyar.app.data.local.CalendarTimelineEntry
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

enum class CalendarPdfReportType(val label: String, val docBadge: String) {
    DAILY("برنامه روزانه", "برنامه روزانه معلم"),
    WEEKLY("برنامه هفتگی", "برنامه هفتگی معلم"),
    MONTHLY("برنامه ماهانه", "گزارش ماهانه تقویم"),
    DATE_RANGE("رویدادهای بازه انتخابی", "گزارش بازه تقویم"),
    TASKS_LIST("فهرست کارهای معلم", "فهرست کارها و پیگیری")
}

object CalendarPdfAndCsvExporter {

    private data class DaySectionBlock(
        val headerTitle: String,
        val headerBadge: String,
        val holidayLine: String,
        val lines: List<String>
    )

    fun exportSchedulePdf(
        context: Context,
        destination: Uri?,
        reportType: CalendarPdfReportType,
        title: String,
        subtitle: String,
        rangeStartShamsi: String,
        rangeEndShamsi: String,
        entries: List<CalendarTimelineEntry>,
        holidaysByDate: Map<String, CalendarDayHolidaysSummary> = emptyMap(),
        monthlyReview: CalendarMonthlyReviewSummary? = null,
        schoolName: String = "",
        teacherName: String = "",
        academicYearTitle: String = "",
        outputStream: OutputStream? = null
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 46f
        val contentBottom = pageHeight - 56f

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)
        val effSchoolName = schoolName.trim().ifBlank { branding.schoolName.trim() }
        val effTeacherName = teacherName.trim().ifBlank { branding.teacherName.trim() }

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 9.8f
            this.typeface = boldTypeface
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 13.8f
            this.typeface = boldTypeface
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 9.2f
            this.typeface = typeface
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 8.6f
            this.typeface = boldTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24362E")
            textSize = 8.5f
            this.typeface = typeface
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 10.6f
            this.typeface = boldTypeface
        }
        val holidayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9E2A2B")
            textSize = 9.2f
            this.typeface = boldTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18211D")
            textSize = 9.6f
            this.typeface = typeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53")
            textSize = 8.3f
            this.typeface = typeface
        }

        val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
        }
        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9FB5AC")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val strongBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor
            style = Paint.Style.FILL
        }
        val sectionHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor
            style = Paint.Style.FILL
        }
        val sectionBodyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor
            style = Paint.Style.FILL
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 1.35f
        }
        val goldBarFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }

        fun makeLayout(
            text: String,
            paint: TextPaint,
            width: Int,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
        ): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
                .setAlignment(alignment)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2.5f, 1.15f)
                .build()

        val blocks = buildReportBlocks(
            reportType = reportType,
            rangeStartShamsi = rangeStartShamsi,
            rangeEndShamsi = rangeEndShamsi,
            entries = entries,
            holidaysByDate = holidaysByDate,
            monthlyReview = monthlyReview
        )

        val todayPrint = PersianCalendarRecurrence.todayShamsi()
        val metaRows = buildList {
            if (academicYearTitle.isNotBlank()) add("سال تحصیلی: $academicYearTitle")
            if (effTeacherName.isNotBlank()) add("آموزگار: $effTeacherName")
            add("بازه: $rangeStartShamsi تا $rangeEndShamsi")
            add("تاریخ چاپ: $todayPrint")
        }

        fun runPass(doc: PdfDocument?, dryRun: Boolean, knownTotalPages: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNumber = 0
            var y = margin
            var minBodyY = margin

            fun drawLayout(l: StaticLayout, x: Float, top: Float) {
                if (dryRun || canvas == null) return
                canvas!!.save()
                canvas!!.translate(x, top)
                l.draw(canvas!!)
                canvas!!.restore()
            }

            fun finishCurrentPage() {
                if (!dryRun && page != null) {
                    doc?.finishPage(page!!)
                    page = null
                    canvas = null
                }
            }

            fun startNewPage() {
                finishCurrentPage()
                pageNumber++
                if (!dryRun && doc != null) {
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page!!.canvas
                    canvas!!.drawColor(Color.WHITE)

                    canvas!!.drawRoundRect(16f, 16f, pageWidth - 16f, pageHeight - 16f, 5f, 5f, outerFramePaint)
                    canvas!!.drawRoundRect(20f, 20f, pageWidth - 20f, pageHeight - 20f, 3f, 3f, innerFramePaint)

                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val totalP = knownTotalPages.coerceAtLeast(pageNumber)
                    val pageLabel = "صفحه $pageNumber از $totalP".toPersianDigits()
                    val leftFooter = makeLayout(pageLabel, footerPaint, (contentWidth * 0.30f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightLabel = branding.formatFooter(title.ifBlank { reportType.label }).toPersianDigits()
                    if (rightLabel.isNotBlank()) {
                        val rightFooter = makeLayout(rightLabel, footerPaint, (contentWidth * 0.68f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentWidth * 0.68f), footerLineY + 7f)
                    }
                    drawLayout(leftFooter, contentLeft, footerLineY + 7f)
                }
                y = margin
                minBodyY = margin
            }

            fun drawHeader() {
                val bismillahText = branding.resolvedBismillah()
                val boxTop = if (bismillahText.isNotBlank()) {
                    val bismillah = makeLayout(bismillahText, bismillahPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_CENTER)
                    drawLayout(bismillah, contentLeft, y)
                    y + bismillah.height + 3f
                } else {
                    y
                }

                val rightW = contentWidth * 0.27f
                val leftW = contentWidth * 0.30f
                val centerW = contentWidth - rightW - leftW
                val rightLeft = contentRight - rightW
                val leftRight = contentLeft + leftW

                val docBadge = reportType.docBadge.toPersianDigits()
                val schoolLabel = effSchoolName.ifBlank { "دفتر برنامه‌ریزی معلم" }.toPersianDigits()
                val badgeL = makeLayout(docBadge, metaBoldPaint, (rightW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val schoolL = makeLayout(schoolLabel, metaPaint, (rightW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val rightH = badgeL.height + 5f + schoolL.height + 16f

                val titleL = makeLayout(title.toPersianDigits(), titlePaint, (centerW - 14f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val subL = if (subtitle.isNotBlank()) {
                    makeLayout(subtitle.toPersianDigits(), subtitlePaint, (centerW - 14f).toInt(), Layout.Alignment.ALIGN_CENTER)
                } else null
                val centerH = titleL.height + (subL?.height?.plus(4f) ?: 0f) + 16f

                val metaLayouts = metaRows.map {
                    makeLayout(it.toPersianDigits(), metaPaint, (leftW - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                }
                val leftH = metaLayouts.sumOf { it.height.toDouble() + 2.2 }.toFloat() + 12f

                val boxH = maxOf(rightH, centerH, leftH, 68f)
                val boxBottom = boxTop + boxH

                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerFill)
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, strongBorderPaint)
                    canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, cardBorderPaint)
                    canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, cardBorderPaint)
                }

                val ry = boxTop + (boxH - (badgeL.height + 5f + schoolL.height)) / 2f
                drawLayout(badgeL, rightLeft + 6f, ry)
                drawLayout(schoolL, rightLeft + 6f, ry + badgeL.height + 5f)

                val cy = boxTop + (boxH - (titleL.height + (subL?.height?.plus(4f) ?: 0f))) / 2f
                drawLayout(titleL, leftRight + 7f, cy)
                subL?.let { drawLayout(it, leftRight + 7f, cy + titleL.height + 4f) }

                val totalMetaH = metaLayouts.sumOf { it.height.toDouble() + 2.2 }.toFloat() - 2.2f
                var ly = boxTop + (boxH - totalMetaH) / 2f
                metaLayouts.forEach { ml ->
                    drawLayout(ml, contentLeft + 6f, ly)
                    ly += ml.height + 2.2f
                }

                y = boxBottom + 8f
                if (!dryRun && canvas != null) {
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                }
                y += 10f
                minBodyY = y
            }

            fun drawContinuationBanner() {
                val contText = ("ادامه — ${title.ifBlank { reportType.label }}").toPersianDigits()
                val contL = makeLayout(contText, metaBoldPaint, (contentWidth - 14f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val barH = contL.height + 10f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + barH, 4f, 4f, headerFill)
                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + barH, 4f, 4f, cardBorderPaint)
                }
                drawLayout(contL, contentLeft + 7f, y + 5f)
                y += barH + 10f
                minBodyY = y
            }

            startNewPage()
            drawHeader()

            blocks.forEach { block ->
                val headerText = if (block.headerBadge.isNotBlank()) {
                    "${block.headerTitle}  (${block.headerBadge})"
                } else block.headerTitle
                val secHeaderL = makeLayout(headerText.toPersianDigits(), sectionTitlePaint, (contentWidth - 22f).toInt())
                val secHeaderH = secHeaderL.height + 11f
                val holLayout = if (block.holidayLine.isNotBlank()) {
                    makeLayout(block.holidayLine.toPersianDigits(), holidayPaint, (contentWidth - 22f).toInt())
                } else null
                val bodyText = block.lines.joinToString("\n").ifBlank { "موردی ثبت نشده است." }.toPersianDigits()
                val bodyL = makeLayout(bodyText, bodyPaint, (contentWidth - 22f).toInt())

                val holExtra = holLayout?.let { it.height + 6f } ?: 0f
                val neededHeight = secHeaderH + holExtra + bodyL.height + 16f

                if (y + neededHeight > contentBottom && y > minBodyY + 12f) {
                    startNewPage()
                    drawContinuationBanner()
                }

                // اگر یک بلوک بزرگتر از یک صفحه بود، صفحه را سرریز نکنیم؛ اگر جا شد کادر کامل می‌کشیم
                val cardTop = y
                val cardBottom = (y + neededHeight).coerceAtMost(contentBottom)
                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, cardTop, contentRight, cardBottom, 5f, 5f, sectionBodyFill)
                    canvas!!.drawRoundRect(contentLeft, cardTop, contentRight, cardTop + secHeaderH, 5f, 5f, sectionHeaderFill)
                    canvas!!.drawRect(contentRight - 3.8f, cardTop, contentRight, cardTop + secHeaderH, goldBarFill)
                    canvas!!.drawRoundRect(contentLeft, cardTop, contentRight, cardBottom, 5f, 5f, cardBorderPaint)
                    canvas!!.drawLine(contentLeft, cardTop + secHeaderH, contentRight, cardTop + secHeaderH, cardBorderPaint)
                }

                drawLayout(secHeaderL, contentLeft + 10f, cardTop + 5.5f)
                var innerY = cardTop + secHeaderH + 7f
                if (holLayout != null && innerY + holLayout.height <= contentBottom - 4f) {
                    drawLayout(holLayout, contentLeft + 10f, innerY)
                    innerY += holLayout.height + 5f
                }

                var currentBoxBottom = cardBottom
                // رسم خط‌به‌خط بدنه‌ی StaticLayout با مدیریت چندصفحه‌ای تمیز در صورت طولانی‌بودن بلوک
                var lineIdx = 0
                while (lineIdx < bodyL.lineCount) {
                    val lineH = bodyL.getLineBottom(lineIdx) - bodyL.getLineTop(lineIdx)
                    if (innerY + lineH > contentBottom - 4f) {
                        startNewPage()
                        drawContinuationBanner()
                        val contBoxTop = y
                        val remainingH = bodyL.getLineBottom(bodyL.lineCount - 1) - bodyL.getLineTop(lineIdx) + 16f
                        val contBoxBottom = (contBoxTop + remainingH).coerceAtMost(contentBottom)
                        currentBoxBottom = contBoxBottom
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(contentLeft, contBoxTop, contentRight, contBoxBottom, 5f, 5f, sectionBodyFill)
                            canvas!!.drawRoundRect(contentLeft, contBoxTop, contentRight, contBoxBottom, 5f, 5f, cardBorderPaint)
                        }
                        innerY = contBoxTop + 8f
                    }
                    if (!dryRun && canvas != null) {
                        val lineTop = bodyL.getLineTop(lineIdx)
                        val lineBottom = bodyL.getLineBottom(lineIdx)
                        canvas!!.save()
                        canvas!!.clipRect(contentLeft + 8f, innerY, contentRight - 8f, innerY + (lineBottom - lineTop) + 2f)
                        canvas!!.translate(contentLeft + 10f, innerY - lineTop)
                        bodyL.draw(canvas!!)
                        canvas!!.restore()
                    }
                    innerY += lineH
                    lineIdx++
                }
                y = (innerY + 12f).coerceAtLeast(currentBoxBottom + 8f)
            }

            finishCurrentPage()
            return pageNumber
        }

        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)
        val document = PdfDocument()
        try {
            runPass(doc = document, dryRun = false, knownTotalPages = totalPages)
            val stream = outputStream ?: destination?.let { context.contentResolver.openOutputStream(it) }
                ?: error("مسیر ذخیره‌سازی PDF در دسترس نیست.")
            stream.use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }

    fun createPreviewPdfFile(
        context: Context,
        reportType: CalendarPdfReportType,
        title: String,
        subtitle: String,
        rangeStartShamsi: String,
        rangeEndShamsi: String,
        entries: List<CalendarTimelineEntry>,
        holidaysByDate: Map<String, CalendarDayHolidaysSummary> = emptyMap(),
        monthlyReview: CalendarMonthlyReviewSummary? = null,
        schoolName: String = "",
        teacherName: String = "",
        academicYearTitle: String = ""
    ): File {
        val dir = File(context.cacheDir, "calendar_previews").apply { mkdirs() }
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                runCatching { old.delete() }
            }
        }
        val file = File.createTempFile("moalemyar_cal_", ".pdf", dir)
        try {
            exportSchedulePdf(
                context = context,
                destination = null,
                reportType = reportType,
                title = title,
                subtitle = subtitle,
                rangeStartShamsi = rangeStartShamsi,
                rangeEndShamsi = rangeEndShamsi,
                entries = entries,
                holidaysByDate = holidaysByDate,
                monthlyReview = monthlyReview,
                schoolName = schoolName,
                teacherName = teacherName,
                academicYearTitle = academicYearTitle,
                outputStream = FileOutputStream(file)
            )
            return file
        } catch (err: Throwable) {
            file.delete()
            throw err
        }
    }

    fun shareCachePdfFile(context: Context, file: File, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری $subject"))
    }

    fun buildTimelineCsvString(entries: List<CalendarTimelineEntry>): String {
        return buildString {
            append('\uFEFF')
            appendLine(
                listOf(
                    "تاریخ شمسی",
                    "روز هفته",
                    "ساعت شروع",
                    "ساعت پایان",
                    "تمام‌روز",
                    "عنوان",
                    "دسته‌بندی",
                    "ماژول مبدأ",
                    "اولویت",
                    "کلاس",
                    "درس",
                    "مکان",
                    "وضعیت",
                    "یادداشت"
                ).joinToString(",") { escapeCsv(it) }
            )
            entries.forEach { e ->
                val wd = runCatching {
                    PersianCalendarRecurrence.weekdayName(PersianCalendarRecurrence.persianWeekdayOneBased(e.dateShamsi))
                }.getOrDefault("")
                val statusText = when {
                    e.completed -> "انجام‌شده"
                    e.isOverdue -> "عقب‌افتاده"
                    else -> "فعال / باز"
                }
                val safeNote = listOf(e.subtitle, e.notes).filter { it.isNotBlank() }.joinToString(" | ")
                appendLine(
                    listOf(
                        e.dateShamsi,
                        wd,
                        e.startTime,
                        e.endTime,
                        if (e.allDay) "بله" else "خیر",
                        e.title,
                        e.category,
                        e.sourceModule.persianLabel,
                        e.priority.persianLabel,
                        e.classTitle,
                        e.subject,
                        e.location,
                        statusText,
                        safeNote
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
        }
    }

    fun exportTimelineCsv(
        context: Context,
        destination: Uri?,
        entries: List<CalendarTimelineEntry>,
        outputStream: OutputStream? = null
    ) {
        val csv = buildTimelineCsvString(entries)
        val stream = outputStream ?: destination?.let { context.contentResolver.openOutputStream(it) }
            ?: error("مسیر ذخیره فایل CSV در دسترس نیست.")
        stream.use { out ->
            out.write(csv.toByteArray(Charsets.UTF_8))
        }
    }

    private fun buildReportBlocks(
        reportType: CalendarPdfReportType,
        rangeStartShamsi: String,
        rangeEndShamsi: String,
        entries: List<CalendarTimelineEntry>,
        holidaysByDate: Map<String, CalendarDayHolidaysSummary>,
        monthlyReview: CalendarMonthlyReviewSummary?
    ): List<DaySectionBlock> {
        val blocks = mutableListOf<DaySectionBlock>()

        if (monthlyReview != null) {
            val rate = if (monthlyReview.totalScheduled > 0) {
                (monthlyReview.completedCount * 100 / monthlyReview.totalScheduled)
            } else 0
            blocks += DaySectionBlock(
                headerTitle = "خلاصه بازبینی ماهانه",
                headerBadge = "نرخ تکمیل ${rate.toPersianDigits()}٪",
                holidayLine = "",
                lines = listOf(
                    "کل برنامه‌های زمان‌بندی‌شده: ${monthlyReview.totalScheduled.toPersianDigits()} مورد",
                    "انجام‌شده: ${monthlyReview.completedCount.toPersianDigits()}  •  باز/ناتمام: ${monthlyReview.unfinishedCount.toPersianDigits()}  •  معوق‌شده: ${monthlyReview.postponedTasksCount.toPersianDigits()}",
                    "اهداف ماهانه: ${monthlyReview.goalsCompleted.toPersianDigits()} از ${monthlyReview.goalsTotal.toPersianDigits()} هدف محقق‌شده"
                )
            )
        } else {
            val done = entries.count { it.completed }
            val overdue = entries.count { it.isOverdue }
            blocks += DaySectionBlock(
                headerTitle = "خلاصه آماری گزارش",
                headerBadge = "${entries.size.toPersianDigits()} مورد",
                holidayLine = "",
                lines = listOf(
                    "کل اقلام در بازه: ${entries.size.toPersianDigits()}  •  انجام‌شده: ${done.toPersianDigits()}  •  عقب‌افتاده: ${overdue.toPersianDigits()}"
                )
            )
        }

        if (reportType == CalendarPdfReportType.TASKS_LIST) {
            val tasks = entries.filter { it.sourceModule == CalendarSourceModule.TASK || it.sourceModule == CalendarSourceModule.REMINDER || it.sourceModule == CalendarSourceModule.EVENT }
            val openTasks = tasks.filter { !it.completed }
            val doneTasks = tasks.filter { it.completed }
            blocks += DaySectionBlock(
                headerTitle = "کارها و پیگیری‌های باز",
                headerBadge = "${openTasks.size.toPersianDigits()} مورد",
                holidayLine = "",
                lines = openTasks.mapIndexed { idx, e -> formatEntryLine(idx + 1, e, includeDate = true) }
                    .ifEmpty { listOf("کار بازی در این بازه وجود ندارد.") }
            )
            if (doneTasks.isNotEmpty()) {
                blocks += DaySectionBlock(
                    headerTitle = "موارد انجام‌شده",
                    headerBadge = "${doneTasks.size.toPersianDigits()} مورد",
                    holidayLine = "",
                    lines = doneTasks.mapIndexed { idx, e -> formatEntryLine(idx + 1, e, includeDate = true) }
                )
            }
            return blocks
        }

        val datesToRender = when (reportType) {
            CalendarPdfReportType.DAILY -> listOf(rangeStartShamsi)
            CalendarPdfReportType.WEEKLY -> PersianCalendarRecurrence.listDatesInRange(rangeStartShamsi, rangeEndShamsi, maxDays = 7)
            CalendarPdfReportType.MONTHLY,
            CalendarPdfReportType.DATE_RANGE -> {
                val eventDates = entries.map { it.dateShamsi }
                val holDates = holidaysByDate.filterValues { it.isOfficialHoliday || it.customHolidays.isNotEmpty() }.keys
                (eventDates + holDates).distinct().sorted()
            }
            CalendarPdfReportType.TASKS_LIST -> emptyList()
        }

        val byDate = entries.groupBy { it.dateShamsi }
        if (datesToRender.isEmpty()) {
            blocks += DaySectionBlock(
                headerTitle = "وضعیت بازه انتخابی",
                headerBadge = "خالی",
                holidayLine = "",
                lines = listOf("در بازه $rangeStartShamsi تا $rangeEndShamsi رویداد یا مورد زمان‌بندی‌شده‌ای ثبت نشده است.")
            )
            return blocks
        }

        datesToRender.forEach { dStr ->
            val cal = runCatching { parseNumericPersianDate(dStr) }.getOrNull()
            val title = cal?.let { formatFullPersianDate(it) } ?: dStr
            val dayEntries = byDate[dStr].orEmpty()
            val hol = holidaysByDate[dStr]
            val holText = buildList {
                if (hol?.isOfficialHoliday == true) add("تعطیل رسمی: ${hol.officialHolidayTitles.joinToString("، ")}")
                hol?.customHolidays?.forEach { ch ->
                    val prefix = if (ch.holidayType == "school" || ch.holidayType == "official") "تعطیلی: " else "تاریخ مهم: "
                    add("$prefix${ch.title}")
                }
                if (hol?.schoolOccasionTitles?.isNotEmpty() == true) {
                    add("مناسبت آموزشی: ${hol.schoolOccasionTitles.joinToString("، ")}")
                }
            }.joinToString("  |  ")

            val lines = if (dayEntries.isEmpty()) {
                listOf("برنامه‌ای برای این روز ثبت نشده است.")
            } else {
                dayEntries.mapIndexed { idx, e -> formatEntryLine(idx + 1, e, includeDate = false) }
            }
            blocks += DaySectionBlock(
                headerTitle = title,
                headerBadge = if (dayEntries.isEmpty()) "بدون برنامه" else "${dayEntries.size.toPersianDigits()} مورد",
                holidayLine = holText,
                lines = lines
            )
        }

        return blocks
    }

    private fun formatEntryLine(index: Int, e: CalendarTimelineEntry, includeDate: Boolean): String {
        val timePart = when {
            e.allDay && e.startTime.isBlank() -> "تمام‌روز"
            e.endTime.isNotBlank() -> "${e.startTime} تا ${e.endTime}"
            e.startTime.isNotBlank() -> "ساعت ${e.startTime}"
            else -> "بدون ساعت"
        }
        val statusMark = when {
            e.completed -> "[انجام‌شده] "
            e.isOverdue -> "[عقب‌افتاده] "
            else -> ""
        }
        val prioPart = if (e.priority == CalendarPriority.HIGH || e.priority == CalendarPriority.URGENT) {
            " • اولویت: ${e.priority.persianLabel}"
        } else ""
        val meta = listOfNotNull(
            if (includeDate) e.dateShamsi else null,
            e.category,
            e.classTitle.takeIf { it.isNotBlank() },
            e.subject.takeIf { it.isNotBlank() && it != e.title },
            e.location.takeIf { it.isNotBlank() }?.let { "مکان: $it" }
        ).joinToString(" | ")
        val detailLine = if (meta.isNotBlank()) " ($meta)" else ""
        return "${index.toPersianDigits()}. $statusMark$timePart — ${e.title}$detailLine$prioPart"
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else clean
    }
}
