package ir.moalemyar.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.DocumentBrandingSettings
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.OfficialReportCardData
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.InputStream

data class ExamPdfSettings(
    val schoolName: String = "",
    val logoUri: String = "",
    val fontScale: Float = 1f,
    val grayscale: Boolean = false,
    val compactMargins: Boolean = false
)

object TeacherPdfAndShareUtils {

    fun sharePlainText(context: Context, subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری $subject"))
    }

    private fun decodeLogoBitmap(context: Context, rawUri: String): Bitmap? {
        if (rawUri.isBlank()) return null
        return runCatching {
            val openStream: () -> InputStream? = {
                val parsed = Uri.parse(rawUri)
                when {
                    rawUri.startsWith("/") -> File(rawUri).takeIf { it.exists() }?.inputStream()
                    parsed.scheme == "file" -> parsed.path?.let { File(it) }?.takeIf { it.exists() }?.inputStream()
                    else -> context.contentResolver.openInputStream(parsed)
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
            openStream()?.use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    }

    fun exportExamPdf(
        context: Context, destination: Uri, title: String, subject: String, classTitle: String,
        examDate: String, durationMinutes: Int, totalScore: Float, instructions: String,
        questions: List<ir.moalemyar.app.data.local.ExamQuestionDetailRecord>, includeAnswerKey: Boolean,
        settings: ExamPdfSettings = ExamPdfSettings(),
        outputStream: OutputStream? = null
    ) {
        val branding = DocumentBrandingRepository.load(context)
        val effectiveSettings = settings.copy(
            schoolName = settings.schoolName.ifBlank { branding.schoolName },
            logoUri = settings.logoUri.ifBlank { branding.logoImagePath }
        )
        val logoBitmap = decodeLogoBitmap(context, effectiveSettings.logoUri)
        try {
            OfficialExamPdfRenderer.render(
                context = context,
                destination = destination,
                title = title,
                subject = subject,
                classTitle = classTitle,
                examDate = examDate,
                durationMinutes = durationMinutes,
                totalScore = totalScore,
                instructions = instructions,
                questions = questions,
                includeAnswerKey = includeAnswerKey,
                settings = effectiveSettings,
                logoBitmap = logoBitmap,
                outputStream = outputStream
            )
        } finally {
            logoBitmap?.recycle()
        }
    }

    fun createExamPreviewFile(
        context: Context, title: String, subject: String, classTitle: String,
        examDate: String, durationMinutes: Int, totalScore: Float, instructions: String,
        questions: List<ir.moalemyar.app.data.local.ExamQuestionDetailRecord>,
        includeAnswerKey: Boolean, settings: ExamPdfSettings
    ): File {
        val dir = File(context.cacheDir, "exam_previews").apply { mkdirs() }
        val file = File.createTempFile("moalemyar_exam_preview_", ".pdf", dir)
        try {
            exportExamPdf(
                context, Uri.EMPTY, title, subject, classTitle, examDate, durationMinutes,
                totalScore, instructions, questions, includeAnswerKey, settings,
                FileOutputStream(file)
            )
            return file
        } catch (error: Throwable) {
            file.delete()
            throw error
        }
    }

    fun renderExamPreviewPage(file: File, pageIndex: Int, targetWidth: Int = 1080): Pair<Bitmap, Int> {
        require(file.exists() && file.length() > 0L) { "فایل پیش‌نمایش در دسترس نیست." }
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                require(renderer.pageCount > 0) { "فایل پیش‌نمایش صفحه‌ای ندارد." }
                val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                renderer.openPage(safeIndex).use { page ->
                    val width = targetWidth.coerceAtLeast(360)
                    val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap to renderer.pageCount
                }
            }
        }
    }

    fun printExamPdf(
        context: Context,
        pdfFile: File,
        jobName: String,
        pageWidthPt: Int = 595,
        pageHeightPt: Int = 842
    ) {
        require(pdfFile.exists() && pdfFile.length() > 0L) { "فایل PDF برای چاپ آماده نیست." }
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
            ?: error("سرویس چاپ روی این دستگاه در دسترس نیست.")
        val adapter = object : android.print.PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: android.print.PrintAttributes?,
                newAttributes: android.print.PrintAttributes?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: android.os.Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = android.print.PrintDocumentInfo.Builder(jobName.ifBlank { "document.pdf" })
                    .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(android.print.PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out android.print.PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: android.os.CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("مقصد چاپ در دسترس نیست.")
                    return
                }
                runCatching {
                    pdfFile.inputStream().use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onWriteCancelled()
                    } else {
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    }
                }.onFailure { err ->
                    callback?.onWriteFailed(err.message ?: "خطا در ارسال به چاپگر")
                }
            }
        }
        val safeW = pageWidthPt.coerceIn(250, 1600)
        val safeH = pageHeightPt.coerceIn(250, 2000)
        val isLandscape = safeW > safeH
        val baseMedia = when {
            maxOf(safeW, safeH) >= 1100 && minOf(safeW, safeH) >= 780 -> android.print.PrintAttributes.MediaSize.ISO_A3
            maxOf(safeW, safeH) in 800..880 && minOf(safeW, safeH) in 560..630 -> android.print.PrintAttributes.MediaSize.ISO_A4
            else -> {
                val wMils = (safeW * 1000f / 72f).toInt().coerceAtLeast(1000)
                val hMils = (safeH * 1000f / 72f).toInt().coerceAtLeast(1000)
                android.print.PrintAttributes.MediaSize("studio_custom_${wMils}x$hMils", "اندازه سفارشی استودیو", minOf(wMils, hMils), maxOf(wMils, hMils))
            }
        }
        val finalMedia = if (isLandscape) baseMedia.asLandscape() else baseMedia.asPortrait()
        val attrs = android.print.PrintAttributes.Builder()
            .setMediaSize(finalMedia)
            .build()
        printManager.print(jobName.ifBlank { "سند معلم‌یار" }, adapter, attrs)
    }

    fun exportStructuredPdf(
        context: Context,
        destination: Uri,
        title: String,
        subtitle: String,
        sections: List<Pair<String, String>>,
        schoolName: String = "",
        gradeLabel: String = "",
        classTitle: String = "",
        subjectLabel: String = "",
        dateShamsi: String = "",
        teacherName: String = "",
        documentTypeLabel: String = "",
        includeSignatureRow: Boolean = false
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 46f
        val contentBottom = pageHeight - 54f

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 10f
            this.typeface = boldTypeface
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 14.5f
            this.typeface = boldTypeface
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 9.5f
            this.typeface = typeface
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 8.8f
            this.typeface = boldTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24362E")
            textSize = 8.8f
            this.typeface = typeface
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 11f
            this.typeface = boldTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18211D")
            textSize = 10.2f
            this.typeface = typeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53")
            textSize = 8.4f
            this.typeface = typeface
        }
        val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 9f
            this.typeface = boldTypeface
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
                .setLineSpacing(3f, 1.16f)
                .build()

        val metaRows = buildList {
            if (gradeLabel.isNotBlank()) add("پایه: ${gradeLabel.trim()}")
            if (classTitle.isNotBlank() && classTitle.trim() != gradeLabel.trim()) {
                add("کلاس: ${classTitle.trim()}")
            }
            if (subjectLabel.isNotBlank()) add("درس: ${subjectLabel.trim()}")
            if (dateShamsi.isNotBlank()) add("تاریخ: ${dateShamsi.trim()}")
            if (teacherName.isNotBlank()) add("آموزگار: ${teacherName.trim()}")
        }
        val hasOfficialHeader = schoolName.isNotBlank() || metaRows.isNotEmpty() || documentTypeLabel.isNotBlank()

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

                    // کادر دوتایی رسمی دور صفحه
                    canvas!!.drawRoundRect(16f, 16f, pageWidth - 16f, pageHeight - 16f, 5f, 5f, outerFramePaint)
                    canvas!!.drawRoundRect(20f, 20f, pageWidth - 20f, pageHeight - 20f, 3f, 3f, innerFramePaint)

                    // نوار فوتر و شماره صفحه دقیق
                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val totalP = knownTotalPages.coerceAtLeast(pageNumber)
                    val pageLabel = "صفحه $pageNumber از $totalP".toPersianDigits()
                    val leftFooter = makeLayout(pageLabel, footerPaint, (contentWidth * 0.32f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightLabel = branding.formatFooter(title.ifBlank { "مستند آموزشی" }).toPersianDigits()
                    if (rightLabel.isNotBlank()) {
                        val rightFooter = makeLayout(rightLabel, footerPaint, (contentWidth * 0.65f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentWidth * 0.65f), footerLineY + 7f)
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

                if (hasOfficialHeader) {
                    val rightW = contentWidth * 0.27f
                    val leftW = contentWidth * 0.29f
                    val centerW = contentWidth - rightW - leftW
                    val rightLeft = contentRight - rightW
                    val leftRight = contentLeft + leftW

                    val docBadgeText = documentTypeLabel.ifBlank { "مستند آموزشی" }.toPersianDigits()
                    val schoolText = schoolName.trim().ifBlank { branding.resolvedSchoolLabel() }.toPersianDigits()
                    val badgeL = makeLayout(docBadgeText, metaBoldPaint, (rightW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val schoolL = makeLayout("آموزشگاه:\n$schoolText", metaPaint, (rightW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val rightH = badgeL.height + 5f + schoolL.height + 16f

                    val titleL = makeLayout(title.toPersianDigits(), titlePaint, (centerW - 14f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val subL = if (subtitle.isNotBlank()) {
                        makeLayout(subtitle.toPersianDigits(), subtitlePaint, (centerW - 14f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    } else null
                    val centerH = titleL.height + (subL?.height?.plus(4f) ?: 0f) + 16f

                    val effectiveMeta = metaRows.ifEmpty { listOf("وضعیت: نسخه چاپی") }
                    val metaLayouts = effectiveMeta.map {
                        makeLayout(it.toPersianDigits(), metaPaint, (leftW - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    }
                    val leftH = metaLayouts.sumOf { it.height.toDouble() + 2.5 }.toFloat() + 12f

                    val boxH = maxOf(rightH, centerH, leftH, 68f)
                    val boxBottom = boxTop + boxH

                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerFill)
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, strongBorderPaint)
                        canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, cardBorderPaint)
                        canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, cardBorderPaint)
                    }

                    // ناحیه راست: نوع برگه و نام مدرسه
                    val ry = boxTop + (boxH - (badgeL.height + 5f + schoolL.height)) / 2f
                    drawLayout(badgeL, rightLeft + 6f, ry)
                    drawLayout(schoolL, rightLeft + 6f, ry + badgeL.height + 5f)

                    // ناحیه وسط: عنوان
                    val cy = boxTop + (boxH - (titleL.height + (subL?.height?.plus(4f) ?: 0f))) / 2f
                    drawLayout(titleL, leftRight + 7f, cy)
                    subL?.let { drawLayout(it, leftRight + 7f, cy + titleL.height + 4f) }

                    // ناحیه چپ: پایه، کلاس، درس، تاریخ، آموزگار
                    val totalMetaH = metaLayouts.sumOf { it.height.toDouble() + 2.5 }.toFloat() - 2.5f
                    var ly = boxTop + (boxH - totalMetaH) / 2f
                    metaLayouts.forEach { ml ->
                        drawLayout(ml, contentLeft + 6f, ly)
                        ly += ml.height + 2.5f
                    }

                    y = boxBottom + 8f
                } else {
                    val titleL = makeLayout(title.toPersianDigits(), titlePaint, (contentWidth - 20f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val subL = if (subtitle.isNotBlank()) {
                        makeLayout(subtitle.toPersianDigits(), subtitlePaint, (contentWidth - 20f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    } else null
                    val boxH = titleL.height + (subL?.height?.plus(4f) ?: 0f) + 18f
                    val boxBottom = boxTop + boxH
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerFill)
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, strongBorderPaint)
                    }
                    val cy = boxTop + (boxH - (titleL.height + (subL?.height?.plus(4f) ?: 0f))) / 2f
                    drawLayout(titleL, contentLeft + 10f, cy)
                    subL?.let { drawLayout(it, contentLeft + 10f, cy + titleL.height + 4f) }
                    y = boxBottom + 8f
                }

                if (!dryRun && canvas != null) {
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                }
                y += 12f
                minBodyY = y
            }

            fun drawContinuationBanner() {
                val contText = ("ادامه — ${title.ifBlank { "مستند آموزشی" }}").toPersianDigits()
                val contL = makeLayout(contText, metaBoldPaint, (contentWidth - 14f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val contH = contL.height + 8f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + contH, headerFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + contH, cardBorderPaint)
                }
                drawLayout(contL, contentLeft + 7f, y + 4f)
                y += contH + 10f
                minBodyY = y
            }

            fun drawSectionCard(secTitle: String, secBody: String) {
                val cleanBody = secBody.trim().ifBlank { "—" }
                val innerTextW = (contentWidth - 20f).toInt().coerceAtLeast(1)
                val hdrText = secTitle.trim().ifBlank { "توضیحات" }.toPersianDigits()
                val hdrL = makeLayout(hdrText, sectionTitlePaint, innerTextW, Layout.Alignment.ALIGN_NORMAL)
                val hdrH = hdrL.height + 10f
                val bodyL = makeLayout(cleanBody.toPersianDigits(), bodyPaint, innerTextW, Layout.Alignment.ALIGN_NORMAL)
                val fullCardH = hdrH + bodyL.height + 16f

                // اگر کل کارت در یک صفحه جا می‌شود ولی در باقی‌مانده صفحه فعلی جا نمی‌شود، به صفحه جدید منتقل شود
                if (y + fullCardH > contentBottom && fullCardH <= (contentBottom - margin - 20f) && y > minBodyY + 4f) {
                    startNewPage()
                    drawContinuationBanner()
                }

                if (y + fullCardH <= contentBottom || y <= minBodyY + 4f && fullCardH <= (contentBottom - minBodyY)) {
                    val cardTop = y
                    val cardBottom = y + fullCardH
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRect(contentLeft, cardTop, contentRight, cardBottom, sectionBodyFill)
                        canvas!!.drawRect(contentLeft, cardTop, contentRight, cardTop + hdrH, sectionHeaderFill)
                        canvas!!.drawRect(contentRight - 3.5f, cardTop, contentRight, cardTop + hdrH, goldBarFill)
                        canvas!!.drawRect(contentLeft, cardTop, contentRight, cardBottom, cardBorderPaint)
                        canvas!!.drawLine(contentLeft, cardTop + hdrH, contentRight, cardTop + hdrH, cardBorderPaint)
                    }
                    drawLayout(hdrL, contentLeft + 10f, cardTop + 5f)
                    drawLayout(bodyL, contentLeft + 10f, cardTop + hdrH + 8f)
                    y = cardBottom + 10f
                } else {
                    // بخش بسیار طولانی: صفحه‌بندی خط‌به‌خط با سرعنوان تکراری
                    val lines = cleanBody.lines()
                    var lineIdx = 0
                    var firstChunk = true
                    while (lineIdx < lines.size) {
                        if (y + hdrH + 34f > contentBottom && y > minBodyY + 4f) {
                            startNewPage()
                            drawContinuationBanner()
                        }
                        val chunkTitle = if (firstChunk) hdrText else "ادامه: $hdrText"
                        val chunkHdrL = makeLayout(chunkTitle, sectionTitlePaint, innerTextW, Layout.Alignment.ALIGN_NORMAL)
                        val chunkHdrH = chunkHdrL.height + 10f
                        val chunkStartY = y
                        val availableH = (contentBottom - (y + chunkHdrH + 14f)).coerceAtLeast(24f)
                        val chunkBuilder = StringBuilder()
                        var usedH = 0
                        while (lineIdx < lines.size) {
                            val candidate = if (chunkBuilder.isEmpty()) lines[lineIdx] else "${chunkBuilder}\n${lines[lineIdx]}"
                            val candL = makeLayout(candidate.toPersianDigits(), bodyPaint, innerTextW, Layout.Alignment.ALIGN_NORMAL)
                            if (candL.height <= availableH || chunkBuilder.isEmpty()) {
                                chunkBuilder.clear()
                                chunkBuilder.append(candidate)
                                usedH = candL.height
                                lineIdx++
                            } else {
                                break
                            }
                        }
                        val chunkBodyL = makeLayout(chunkBuilder.toString().toPersianDigits(), bodyPaint, innerTextW, Layout.Alignment.ALIGN_NORMAL)
                        val finalBodyH = if (usedH > 0) usedH else chunkBodyL.height
                        val cardBottom = chunkStartY + chunkHdrH + finalBodyH + 16f
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRect(contentLeft, chunkStartY, contentRight, cardBottom, sectionBodyFill)
                            canvas!!.drawRect(contentLeft, chunkStartY, contentRight, chunkStartY + chunkHdrH, sectionHeaderFill)
                            canvas!!.drawRect(contentRight - 3.5f, chunkStartY, contentRight, chunkStartY + chunkHdrH, goldBarFill)
                            canvas!!.drawRect(contentLeft, chunkStartY, contentRight, cardBottom, cardBorderPaint)
                            canvas!!.drawLine(contentLeft, chunkStartY + chunkHdrH, contentRight, chunkStartY + chunkHdrH, cardBorderPaint)
                        }
                        drawLayout(chunkHdrL, contentLeft + 10f, chunkStartY + 5f)
                        drawLayout(chunkBodyL, contentLeft + 10f, chunkStartY + chunkHdrH + 8f)
                        y = cardBottom + 10f
                        firstChunk = false
                    }
                }
            }

            fun drawSignatureRow() {
                val sigH = 54f
                if (y + sigH > contentBottom) {
                    startNewPage()
                    drawContinuationBanner()
                }
                val colW = contentWidth / 3f
                val sigTop = y + 4f
                val sigBottom = sigTop + sigH
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, sigTop, contentRight, sigBottom, sectionBodyFill)
                    canvas!!.drawRect(contentLeft, sigTop, contentRight, sigBottom, cardBorderPaint)
                    canvas!!.drawLine(contentLeft + colW, sigTop, contentLeft + colW, sigBottom, cardBorderPaint)
                    canvas!!.drawLine(contentLeft + colW * 2f, sigTop, contentLeft + colW * 2f, sigBottom, cardBorderPaint)
                }
                val effTeacherName = teacherName.ifBlank { branding.teacherName }
                val rightLbl = makeLayout(
                    if (effTeacherName.isNotBlank()) "${branding.teacherSignLabel} ($effTeacherName)".toPersianDigits() else branding.teacherSignLabel,
                    sigLabelPaint, (colW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
                )
                val midLbl = makeLayout(
                    if (branding.showPrincipalSign) branding.principalSignLabel else "تاریخ بررسی",
                    sigLabelPaint, (colW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
                )
                val leftLbl = makeLayout("تاریخ بررسی / مهر مدرسه", sigLabelPaint, (colW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                drawLayout(rightLbl, contentLeft + colW * 2f + 5f, sigTop + 7f)
                drawLayout(midLbl, contentLeft + colW + 5f, sigTop + 7f)
                drawLayout(leftLbl, contentLeft + 5f, sigTop + 7f)
                y = sigBottom + 6f
            }

            startNewPage()
            drawHeader()
            sections.forEach { (secTitle, secBody) ->
                if (secTitle.isNotBlank() || secBody.isNotBlank()) {
                    drawSectionCard(secTitle, secBody)
                }
            }
            if (includeSignatureRow) {
                drawSignatureRow()
            }
            finishCurrentPage()
            return pageNumber
        }

        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)
        val doc = PdfDocument()
        try {
            runPass(doc = doc, dryRun = false, knownTotalPages = totalPages)
            context.contentResolver.openOutputStream(destination)?.use { out ->
                doc.writeTo(out)
            } ?: error("دسترسی به فایل خروجی برقرار نشد.")
        } finally {
            doc.close()
        }
    }

    fun exportFinanceLedgerPdf(
        context: Context,
        destination: Uri,
        items: List<ir.moalemyar.app.data.local.ClassFinanceItem>,
        summary: ir.moalemyar.app.data.local.ClassFinanceSummary,
        schoolName: String = "",
        gradeLabel: String = "",
        classTitle: String = "",
        dateShamsi: String = "",
        teacherName: String = ""
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 30f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 44f
        val contentBottom = pageHeight - 52f

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 9.5f; this.typeface = boldTypeface
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 13.5f; this.typeface = boldTypeface
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; textSize = 8.8f; this.typeface = typeface
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 8.4f; this.typeface = boldTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24362E"); textSize = 8.4f; this.typeface = typeface
        }
        val kpiLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#355246"); textSize = 8.2f; this.typeface = typeface
        }
        val kpiIncPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#005E4F"); textSize = 10.6f; this.typeface = boldTypeface
        }
        val kpiExpPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9E2A2B"); textSize = 10.6f; this.typeface = boldTypeface
        }
        val kpiBalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (summary.balance < 0L) Color.parseColor("#9E2A2B") else Color.parseColor("#004D40")
            textSize = 10.6f; this.typeface = boldTypeface
        }
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00382E"); textSize = 8.8f; this.typeface = boldTypeface
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18211D"); textSize = 8.4f; this.typeface = typeface
        }
        val cellIncPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#005E4F"); textSize = 8.4f; this.typeface = boldTypeface
        }
        val cellExpPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9E2A2B"); textSize = 8.4f; this.typeface = boldTypeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53"); textSize = 8.2f; this.typeface = typeface
        }
        val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3A5248"); textSize = 8.6f; this.typeface = boldTypeface
        }

        val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; style = Paint.Style.STROKE; strokeWidth = 1.15f
        }
        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.7f
        }
        val strongBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.9f
        }
        val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#738C82"); style = Paint.Style.STROKE; strokeWidth = 0.7f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor; style = Paint.Style.FILL
        }
        val tableHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor; style = Paint.Style.FILL
        }
        val deficitFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDECEC"); style = Paint.Style.FILL
        }
        val stripeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor; style = Paint.Style.FILL
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor; strokeWidth = 1.35f
        }

        fun makeLayout(
            text: String,
            paint: TextPaint,
            width: Int,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            isLtr: Boolean = false
        ): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
                .setAlignment(alignment)
                .setTextDirection(if (isLtr) TextDirectionHeuristics.LTR else TextDirectionHeuristics.RTL)
                .setLineSpacing(1.5f, 1.08f)
                .build()

        // ستون‌ها از راست به چپ: ردیف | تاریخ | عنوان | نوع | مبلغ (تومان) | توضیحات
        val wIdx = 30f
        val wDate = 68f
        val wTitle = 138f
        val wType = 56f
        val wAmount = 96f
        val wNote = (contentWidth - wIdx - wDate - wTitle - wType - wAmount).coerceAtLeast(70f)

        val xIdxL = contentRight - wIdx
        val xDateL = xIdxL - wDate
        val xTitleL = xDateL - wTitle
        val xTypeL = xTitleL - wType
        val xAmountL = xTypeL - wAmount
        val xNoteL = contentLeft

        val docTitle = ("گزارش مالی صندوق کلاس ${classTitle.trim()}").trim()
        val metaRows = buildList {
            if (gradeLabel.isNotBlank()) add("پایه: ${gradeLabel.trim()}")
            if (classTitle.isNotBlank() && classTitle.trim() != gradeLabel.trim()) add("کلاس: ${classTitle.trim()}")
            if (dateShamsi.isNotBlank()) add("تاریخ گزارش: ${dateShamsi.trim()}")
            if (teacherName.isNotBlank()) add("آموزگار: ${teacherName.trim()}")
            add("تعداد تراکنش: ${items.size.toPersianDigits()}")
        }

        fun formatGrouped(amount: Long): String {
            val isNeg = amount < 0L
            val grouped = kotlin.math.abs(amount).toString().reversed().chunked(3).joinToString("٬").reversed().toPersianDigits()
            return if (isNeg) "-$grouped" else grouped
        }

        fun runPass(doc: PdfDocument?, dryRun: Boolean, knownTotalPages: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNumber = 0
            var y = margin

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
                    canvas!!.drawRoundRect(15f, 15f, pageWidth - 15f, pageHeight - 15f, 5f, 5f, outerFramePaint)
                    canvas!!.drawRoundRect(19f, 19f, pageWidth - 19f, pageHeight - 19f, 3f, 3f, innerFramePaint)
                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val totalP = knownTotalPages.coerceAtLeast(pageNumber)
                    val leftFooter = makeLayout("صفحه $pageNumber از $totalP".toPersianDigits(), footerPaint, (contentWidth * 0.30f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightFooterText = branding.formatFooter(docTitle).toPersianDigits()
                    if (rightFooterText.isNotBlank()) {
                        val rightFooter = makeLayout(rightFooterText, footerPaint, (contentWidth * 0.66f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentWidth * 0.66f), footerLineY + 6f)
                    }
                    drawLayout(leftFooter, contentLeft, footerLineY + 6f)
                }
                y = margin
            }

            fun drawHeader(isFirstPage: Boolean) {
                if (isFirstPage) {
                    val bismillahText = branding.resolvedBismillah()
                    val boxTop = if (bismillahText.isNotBlank()) {
                        val bismillah = makeLayout(bismillahText, bismillahPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_CENTER)
                        drawLayout(bismillah, contentLeft, y)
                        y + bismillah.height + 2f
                    } else {
                        y
                    }

                    val rightW = contentWidth * 0.26f
                    val leftW = contentWidth * 0.29f
                    val centerW = contentWidth - rightW - leftW
                    val rightLeft = contentRight - rightW
                    val leftRight = contentLeft + leftW

                    val schoolText = schoolName.trim().ifBlank { branding.resolvedSchoolLabel() }.toPersianDigits()
                    val badgeL = makeLayout("دفتر مالی صندوق کلاس", metaBoldPaint, (rightW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val schoolL = makeLayout("آموزشگاه:\n$schoolText", metaPaint, (rightW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val rightH = badgeL.height + 4f + schoolL.height + 14f

                    val titleL = makeLayout(docTitle.toPersianDigits(), titlePaint, (centerW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val subL = makeLayout("صورت شفاف دریافتی‌ها، هزینه‌ها و مانده صندوق", subtitlePaint, (centerW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val centerH = titleL.height + 4f + subL.height + 14f

                    val metaLayouts = metaRows.map { makeLayout(it.toPersianDigits(), metaPaint, (leftW - 10f).toInt(), Layout.Alignment.ALIGN_NORMAL) }
                    val leftH = metaLayouts.sumOf { it.height.toDouble() + 2.0 }.toFloat() + 10f

                    val boxH = maxOf(rightH, centerH, leftH, 60f)
                    val boxBottom = boxTop + boxH
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerFill)
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, strongBorderPaint)
                        canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, gridBorderPaint)
                        canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, gridBorderPaint)
                    }
                    val ry = boxTop + (boxH - (badgeL.height + 4f + schoolL.height)) / 2f
                    drawLayout(badgeL, rightLeft + 5f, ry)
                    drawLayout(schoolL, rightLeft + 5f, ry + badgeL.height + 4f)
                    val cy = boxTop + (boxH - (titleL.height + 4f + subL.height)) / 2f
                    drawLayout(titleL, leftRight + 6f, cy)
                    drawLayout(subL, leftRight + 6f, cy + titleL.height + 4f)
                    val totalMetaH = metaLayouts.sumOf { it.height.toDouble() + 2.0 }.toFloat() - 2f
                    var ly = boxTop + (boxH - totalMetaH) / 2f
                    metaLayouts.forEach { ml -> drawLayout(ml, contentLeft + 5f, ly); ly += ml.height + 2f }

                    y = boxBottom + 7f
                    if (!dryRun && canvas != null) canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                    y += 8f

                    // نوار خلاصه سه شاخص مالی
                    val gap = 8f
                    val boxW = (contentWidth - gap * 2f) / 3f
                    val kpiH = 40f
                    val kpis = listOf(
                        Triple("جمع دریافتی (تومان)", formatGrouped(summary.totalIncome), kpiIncPaint),
                        Triple("جمع هزینه‌ها (تومان)", formatGrouped(summary.totalExpense), kpiExpPaint),
                        Triple(if (summary.balance < 0L) "کسری صندوق (تومان)" else "مانده صندوق (تومان)", formatGrouped(summary.balance), kpiBalPaint)
                    )
                    kpis.forEachIndexed { idx, (lbl, valTxt, valPaint) ->
                        val bxRight = contentRight - idx * (boxW + gap)
                        val bxLeft = bxRight - boxW
                        if (!dryRun && canvas != null) {
                            val bg = if (idx == 2 && summary.balance < 0L) deficitFill else stripeFill
                            canvas!!.drawRoundRect(bxLeft, y, bxRight, y + kpiH, 4f, 4f, bg)
                            canvas!!.drawRoundRect(bxLeft, y, bxRight, y + kpiH, 4f, 4f, gridBorderPaint)
                        }
                        val ll = makeLayout(lbl, kpiLabelPaint, (boxW - 8f).toInt(), Layout.Alignment.ALIGN_CENTER)
                        val vl = makeLayout(valTxt, valPaint, (boxW - 8f).toInt(), Layout.Alignment.ALIGN_CENTER, isLtr = true)
                        drawLayout(ll, bxLeft + 4f, y + 6f)
                        drawLayout(vl, bxLeft + 4f, y + 6f + ll.height + 2f)
                    }
                    y += kpiH + 10f
                } else {
                    val contL = makeLayout("ادامه — $docTitle".toPersianDigits(), metaBoldPaint, (contentWidth - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val contH = contL.height + 8f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRect(contentLeft, y, contentRight, y + contH, headerFill)
                        canvas!!.drawRect(contentLeft, y, contentRight, y + contH, gridBorderPaint)
                    }
                    drawLayout(contL, contentLeft + 6f, y + 4f)
                    y += contH + 6f
                }
            }

            fun drawTableHeader() {
                val hdrH = 26f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + hdrH, tableHeaderFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + hdrH, strongBorderPaint)
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                    listOf(xIdxL, xDateL, xTitleL, xTypeL, xAmountL).forEach { lx ->
                        canvas!!.drawLine(lx, y, lx, y + hdrH, gridBorderPaint)
                    }
                }
                val cols = listOf(
                    Triple("ردیف", xIdxL, wIdx),
                    Triple("تاریخ", xDateL, wDate),
                    Triple("عنوان تراکنش", xTitleL, wTitle),
                    Triple("نوع", xTypeL, wType),
                    Triple("مبلغ (تومان)", xAmountL, wAmount),
                    Triple("توضیحات", xNoteL, wNote)
                )
                cols.forEach { (txt, lx, w) ->
                    val l = makeLayout(txt, thPaint, (w - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    drawLayout(l, lx + 3f, y + (hdrH - l.height) / 2f)
                }
                y += hdrH
            }

            startNewPage()
            drawHeader(isFirstPage = true)
            drawTableHeader()

            if (items.isEmpty()) {
                val emptyH = 30f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + emptyH, stripeFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + emptyH, gridBorderPaint)
                }
                val el = makeLayout("تراکنشی ثبت نشده است.", cellPaint, (contentWidth - 16f).toInt(), Layout.Alignment.ALIGN_CENTER)
                drawLayout(el, contentLeft + 8f, y + (emptyH - el.height) / 2f)
                y += emptyH
            } else {
                items.forEachIndexed { idx, fin ->
                    val isInc = fin.direction == "income"
                    val numL = makeLayout((idx + 1).toPersianDigits(), cellPaint, (wIdx - 4f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val dateL = makeLayout(fin.dateShamsi.ifBlank { "—" }.toPersianDigits(), cellPaint, (wDate - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val titleTxt = if (classTitle.isNotBlank() && fin.classId == null) "${fin.title} (عمومی)" else fin.title
                    val titleL = makeLayout(titleTxt.toPersianDigits(), cellPaint, (wTitle - 8f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val typeL = makeLayout(if (isInc) "دریافتی" else "هزینه", if (isInc) cellIncPaint else cellExpPaint, (wType - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val amtTxt = "${if (isInc) "+" else "-"}${formatGrouped(fin.amount)}"
                    val amtL = makeLayout(amtTxt, if (isInc) cellIncPaint else cellExpPaint, (wAmount - 8f).toInt(), Layout.Alignment.ALIGN_CENTER, isLtr = true)
                    val noteL = makeLayout(fin.note.ifBlank { "—" }.toPersianDigits(), cellPaint, (wNote - 8f).toInt(), Layout.Alignment.ALIGN_NORMAL)

                    val rowH = maxOf(22f, titleL.height + 8f, noteL.height + 8f)
                    if (y + rowH > contentBottom) {
                        startNewPage()
                        drawHeader(isFirstPage = false)
                        drawTableHeader()
                    }
                    if (!dryRun && canvas != null) {
                        if (idx % 2 == 1) canvas!!.drawRect(contentLeft, y, contentRight, y + rowH, stripeFill)
                        canvas!!.drawRect(contentLeft, y, contentRight, y + rowH, gridBorderPaint)
                        listOf(xIdxL, xDateL, xTitleL, xTypeL, xAmountL).forEach { lx ->
                            canvas!!.drawLine(lx, y, lx, y + rowH, gridBorderPaint)
                        }
                    }
                    drawLayout(numL, xIdxL + 2f, y + (rowH - numL.height) / 2f)
                    drawLayout(dateL, xDateL + 3f, y + (rowH - dateL.height) / 2f)
                    drawLayout(titleL, xTitleL + 4f, y + (rowH - titleL.height) / 2f)
                    drawLayout(typeL, xTypeL + 3f, y + (rowH - typeL.height) / 2f)
                    drawLayout(amtL, xAmountL + 4f, y + (rowH - amtL.height) / 2f)
                    drawLayout(noteL, xNoteL + 4f, y + (rowH - noteL.height) / 2f)
                    y += rowH
                }
            }

            // ردیف جمع کل
            val totH = 26f
            if (y + totH > contentBottom) {
                startNewPage()
                drawHeader(isFirstPage = false)
            }
            if (!dryRun && canvas != null) {
                canvas!!.drawRect(contentLeft, y, contentRight, y + totH, if (summary.balance < 0L) deficitFill else tableHeaderFill)
                canvas!!.drawRect(contentLeft, y, contentRight, y + totH, strongBorderPaint)
                canvas!!.drawLine(xAmountL, y, xAmountL, y + totH, gridBorderPaint)
                canvas!!.drawLine(xTypeL, y, xTypeL, y + totH, gridBorderPaint)
            }
            val totLbl = makeLayout(
                if (summary.balance < 0L) "مانده نهایی صندوق (کسری):" else "مانده نهایی صندوق:",
                thPaint, (contentRight - xTypeL - 10f).toInt(), Layout.Alignment.ALIGN_NORMAL
            )
            val totVal = makeLayout(formatGrouped(summary.balance), kpiBalPaint, (wAmount - 8f).toInt(), Layout.Alignment.ALIGN_CENTER, isLtr = true)
            val totUnit = makeLayout("تومان", metaPaint, (wNote - 8f).toInt(), Layout.Alignment.ALIGN_CENTER)
            drawLayout(totLbl, xTypeL + 5f, y + (totH - totLbl.height) / 2f)
            drawLayout(totVal, xAmountL + 4f, y + (totH - totVal.height) / 2f)
            drawLayout(totUnit, xNoteL + 4f, y + (totH - totUnit.height) / 2f)
            y += totH + 10f

            // ردیف امضا
            val sigH = 44f
            if (y + sigH > contentBottom) {
                startNewPage()
                drawHeader(isFirstPage = false)
            }
            val halfW = contentWidth / 2f
            if (!dryRun && canvas != null) {
                canvas!!.drawRect(contentLeft, y, contentRight, y + sigH, stripeFill)
                canvas!!.drawRect(contentLeft, y, contentRight, y + sigH, gridBorderPaint)
                canvas!!.drawLine(contentLeft + halfW, y, contentLeft + halfW, y + sigH, gridBorderPaint)
            }
            val effTeacherName = teacherName.ifBlank { branding.teacherName }
            val rightLbl = makeLayout(
                if (effTeacherName.isNotBlank()) "${branding.teacherSignLabel} ($effTeacherName)".toPersianDigits() else branding.teacherSignLabel,
                sigLabelPaint, (halfW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
            )
            val leftLbl = makeLayout(
                if (branding.showPrincipalSign) branding.principalSignLabel else "بررسی و تأیید",
                sigLabelPaint, (halfW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
            )
            drawLayout(rightLbl, contentLeft + halfW + 5f, y + 7f)
            drawLayout(leftLbl, contentLeft + 5f, y + 7f)

            finishCurrentPage()
            return pageNumber
        }

        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)
        val doc = PdfDocument()
        try {
            runPass(doc = doc, dryRun = false, knownTotalPages = totalPages)
            context.contentResolver.openOutputStream(destination)?.use { out ->
                doc.writeTo(out)
            } ?: error("ذخیره گزارش صندوق ناموفق بود.")
        } finally {
            doc.close()
        }
    }

    fun exportCommunicationLogPdf(
        context: Context,
        destination: Uri,
        logs: List<ir.moalemyar.app.data.local.CommunicationLogItem>,
        schoolName: String = "",
        gradeLabel: String = "",
        classTitle: String = "",
        dateShamsi: String = "",
        teacherName: String = ""
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 30f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 44f
        val contentBottom = pageHeight - 52f

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 9.5f; this.typeface = boldTypeface
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 13.5f; this.typeface = boldTypeface
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; textSize = 8.8f; this.typeface = typeface
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 8.4f; this.typeface = boldTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24362E"); textSize = 8.4f; this.typeface = typeface
        }
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 8.6f; this.typeface = boldTypeface
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18211D"); textSize = 8.1f; this.typeface = typeface
        }
        val cellBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 8.1f; this.typeface = boldTypeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53"); textSize = 8.2f; this.typeface = typeface
        }
        val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; textSize = 8.6f; this.typeface = boldTypeface
        }

        val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; style = Paint.Style.STROKE; strokeWidth = 1.15f
        }
        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.7f
        }
        val strongBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.9f
        }
        val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#738C82"); style = Paint.Style.STROKE; strokeWidth = 0.7f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor; style = Paint.Style.FILL
        }
        val tableHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor; style = Paint.Style.FILL
        }
        val stripeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor; style = Paint.Style.FILL
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor; strokeWidth = 1.35f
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
                .setLineSpacing(1.5f, 1.08f)
                .build()

        fun formatMillisShamsi(millis: Long): String {
            if (millis <= 0L) return "—"
            return runCatching {
                val cal = android.icu.util.Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
                cal.timeInMillis = millis
                ir.moalemyar.app.ui.theme.formatNumericPersianDate(cal).toPersianDigits()
            }.getOrDefault("—")
        }

        // ستون‌ها از راست به چپ: ردیف | تاریخ ثبت | دانش‌آموز و ولی | روش | موضوع و شرح | پیگیری / وضعیت
        val wIdx = 28f
        val wDate = 60f
        val wWho = 104f
        val wMethod = 48f
        val wStatus = 84f
        val wSubject = (contentWidth - wIdx - wDate - wWho - wMethod - wStatus).coerceAtLeast(120f)

        val xIdxL = contentRight - wIdx
        val xDateL = xIdxL - wDate
        val xWhoL = xDateL - wWho
        val xMethodL = xWhoL - wMethod
        val xSubjectL = xMethodL - wSubject
        val xStatusL = contentLeft

        val docTitle = if (classTitle.isNotBlank()) "گزارش سوابق ارتباط با اولیا — کلاس ${classTitle.trim()}"
        else "گزارش سوابق ارتباط با اولیا"
        val followCount = logs.count { it.status == "follow_up" }
        val loggedCount = logs.count { it.status == "logged" }
        val resolvedCount = logs.count { it.status == "resolved" }
        val metaRows = buildList {
            if (gradeLabel.isNotBlank()) add("پایه: ${gradeLabel.trim()}")
            if (classTitle.isNotBlank() && classTitle.trim() != gradeLabel.trim()) add("کلاس: ${classTitle.trim()}")
            if (dateShamsi.isNotBlank()) add("تاریخ گزارش: ${dateShamsi.trim()}")
            if (teacherName.isNotBlank()) add("آموزگار: ${teacherName.trim()}")
            add("تعداد کل: ${logs.size.toPersianDigits()}")
        }

        fun runPass(doc: PdfDocument?, dryRun: Boolean, knownTotalPages: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNumber = 0
            var y = margin

            fun drawLayout(l: StaticLayout, x: Float, top: Float) {
                if (dryRun || canvas == null) return
                canvas!!.save(); canvas!!.translate(x, top); l.draw(canvas!!); canvas!!.restore()
            }

            fun finishCurrentPage() {
                if (!dryRun && page != null) { doc?.finishPage(page!!); page = null; canvas = null }
            }

            fun startNewPage() {
                finishCurrentPage()
                pageNumber++
                if (!dryRun && doc != null) {
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page!!.canvas
                    canvas!!.drawColor(Color.WHITE)
                    canvas!!.drawRoundRect(15f, 15f, pageWidth - 15f, pageHeight - 15f, 5f, 5f, outerFramePaint)
                    canvas!!.drawRoundRect(19f, 19f, pageWidth - 19f, pageHeight - 19f, 3f, 3f, innerFramePaint)
                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val totalP = knownTotalPages.coerceAtLeast(pageNumber)
                    val leftFooter = makeLayout("صفحه $pageNumber از $totalP".toPersianDigits(), footerPaint, (contentWidth * 0.30f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightFooterText = branding.formatFooter(docTitle).toPersianDigits()
                    if (rightFooterText.isNotBlank()) {
                        val rightFooter = makeLayout(rightFooterText, footerPaint, (contentWidth * 0.66f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentWidth * 0.66f), footerLineY + 6f)
                    }
                    drawLayout(leftFooter, contentLeft, footerLineY + 6f)
                }
                y = margin
            }

            fun drawHeader(isFirstPage: Boolean) {
                if (isFirstPage) {
                    val bismillahText = branding.resolvedBismillah()
                    val boxTop = if (bismillahText.isNotBlank()) {
                        val bismillah = makeLayout(bismillahText, bismillahPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_CENTER)
                        drawLayout(bismillah, contentLeft, y)
                        y + bismillah.height + 2f
                    } else {
                        y
                    }

                    val rightW = contentWidth * 0.25f
                    val leftW = contentWidth * 0.29f
                    val centerW = contentWidth - rightW - leftW
                    val rightLeft = contentRight - rightW
                    val leftRight = contentLeft + leftW

                    val schoolText = schoolName.trim().ifBlank { branding.resolvedSchoolLabel() }.toPersianDigits()
                    val badgeL = makeLayout("دفتر ارتباط با اولیا", metaBoldPaint, (rightW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val schoolL = makeLayout("آموزشگاه:\n$schoolText", metaPaint, (rightW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val rightH = badgeL.height + 4f + schoolL.height + 14f

                    val titleL = makeLayout(docTitle.toPersianDigits(), titlePaint, (centerW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val subL = makeLayout("خلاصه تماس‌ها، جلسات حضوری، پیام‌ها و پیگیری‌ها", subtitlePaint, (centerW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val centerH = titleL.height + 4f + subL.height + 14f

                    val metaLayouts = metaRows.map { makeLayout(it.toPersianDigits(), metaPaint, (leftW - 10f).toInt(), Layout.Alignment.ALIGN_NORMAL) }
                    val leftH = metaLayouts.sumOf { it.height.toDouble() + 2.0 }.toFloat() + 10f

                    val boxH = maxOf(rightH, centerH, leftH, 58f)
                    val boxBottom = boxTop + boxH
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerFill)
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, strongBorderPaint)
                        canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, gridBorderPaint)
                        canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, gridBorderPaint)
                    }
                    val ry = boxTop + (boxH - (badgeL.height + 4f + schoolL.height)) / 2f
                    drawLayout(badgeL, rightLeft + 5f, ry)
                    drawLayout(schoolL, rightLeft + 5f, ry + badgeL.height + 4f)
                    val cy = boxTop + (boxH - (titleL.height + 4f + subL.height)) / 2f
                    drawLayout(titleL, leftRight + 6f, cy)
                    drawLayout(subL, leftRight + 6f, cy + titleL.height + 4f)
                    val totalMetaH = metaLayouts.sumOf { it.height.toDouble() + 2.0 }.toFloat() - 2f
                    var ly = boxTop + (boxH - totalMetaH) / 2f
                    metaLayouts.forEach { ml -> drawLayout(ml, contentLeft + 5f, ly); ly += ml.height + 2f }

                    y = boxBottom + 7f
                    if (!dryRun && canvas != null) canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                    y += 8f

                    val kpiText = "کل ارتباط‌ها: ${logs.size.toPersianDigits()}   |   نیازمند پیگیری: ${followCount.toPersianDigits()}   |   ثبت‌شده: ${loggedCount.toPersianDigits()}   |   انجام‌شده: ${resolvedCount.toPersianDigits()}"
                    val kpiL = makeLayout(kpiText, metaBoldPaint, (contentWidth - 16f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val kpiH = kpiL.height + 10f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + kpiH, 4f, 4f, stripeFill)
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + kpiH, 4f, 4f, gridBorderPaint)
                    }
                    drawLayout(kpiL, contentLeft + 8f, y + 5f)
                    y += kpiH + 9f
                } else {
                    val contL = makeLayout("ادامه — $docTitle".toPersianDigits(), metaBoldPaint, (contentWidth - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val contH = contL.height + 8f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRect(contentLeft, y, contentRight, y + contH, headerFill)
                        canvas!!.drawRect(contentLeft, y, contentRight, y + contH, gridBorderPaint)
                    }
                    drawLayout(contL, contentLeft + 6f, y + 4f)
                    y += contH + 6f
                }
            }

            fun drawTableHeader() {
                val hdrH = 26f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + hdrH, tableHeaderFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + hdrH, strongBorderPaint)
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                    listOf(xIdxL, xDateL, xWhoL, xMethodL, xSubjectL).forEach { lx ->
                        canvas!!.drawLine(lx, y, lx, y + hdrH, gridBorderPaint)
                    }
                }
                val cols = listOf(
                    Triple("ردیف", xIdxL, wIdx),
                    Triple("تاریخ ثبت", xDateL, wDate),
                    Triple("دانش‌آموز / ولی", xWhoL, wWho),
                    Triple("روش", xMethodL, wMethod),
                    Triple("موضوع و شرح گفتگو", xSubjectL, wSubject),
                    Triple("پیگیری / وضعیت", xStatusL, wStatus)
                )
                cols.forEach { (txt, lx, w) ->
                    val l = makeLayout(txt, thPaint, (w - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    drawLayout(l, lx + 3f, y + (hdrH - l.height) / 2f)
                }
                y += hdrH
            }

            startNewPage()
            drawHeader(isFirstPage = true)
            drawTableHeader()

            if (logs.isEmpty()) {
                val emptyH = 30f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + emptyH, stripeFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + emptyH, gridBorderPaint)
                }
                val el = makeLayout("سابقه‌ای ثبت نشده است.", cellPaint, (contentWidth - 16f).toInt(), Layout.Alignment.ALIGN_CENTER)
                drawLayout(el, contentLeft + 8f, y + (emptyH - el.height) / 2f)
                y += emptyH
            } else {
                logs.forEachIndexed { idx, log ->
                    val methodTxt = when (log.method) {
                        "phone" -> "تلفنی"
                        "message", "پیامک/پیام‌رسان" -> "پیام"
                        else -> "حضوری"
                    }
                    val statusTxt = when (log.status) {
                        "follow_up" -> "نیازمند پیگیری"
                        "resolved" -> "انجام‌شده"
                        else -> "ثبت‌شده"
                    }
                    val whoParts = buildList {
                        add(log.studentName.ifBlank { "عمومی کلاس" })
                        if (log.contactName.isNotBlank()) add(log.contactName)
                        if (log.studentPhone.isNotBlank()) add(log.studentPhone.toPersianDigits())
                    }.joinToString("\n")
                    val subjText = buildString {
                        append(log.subject.toPersianDigits())
                        if (log.details.isNotBlank()) {
                            append("\n")
                            append(log.details.toPersianDigits())
                        }
                    }
                    val followTxt = buildString {
                        append(statusTxt)
                        if (log.followUpDateShamsi.isNotBlank()) {
                            append("\n")
                            append("موعد: ${log.followUpDateShamsi.toPersianDigits()}")
                        }
                    }

                    val numL = makeLayout((idx + 1).toPersianDigits(), cellPaint, (wIdx - 4f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val dateL = makeLayout(formatMillisShamsi(log.happenedAt), cellPaint, (wDate - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val whoL = makeLayout(whoParts, cellPaint, (wWho - 8f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val methodL = makeLayout(methodTxt, cellBoldPaint, (wMethod - 4f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val subjL = makeLayout(subjText, cellPaint, (wSubject - 8f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val statusL = makeLayout(followTxt, cellBoldPaint, (wStatus - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)

                    val rowH = maxOf(24f, whoL.height + 8f, subjL.height + 8f, statusL.height + 8f)
                    if (y + rowH > contentBottom) {
                        startNewPage()
                        drawHeader(isFirstPage = false)
                        drawTableHeader()
                    }
                    if (!dryRun && canvas != null) {
                        if (idx % 2 == 1) canvas!!.drawRect(contentLeft, y, contentRight, y + rowH, stripeFill)
                        canvas!!.drawRect(contentLeft, y, contentRight, y + rowH, gridBorderPaint)
                        listOf(xIdxL, xDateL, xWhoL, xMethodL, xSubjectL).forEach { lx ->
                            canvas!!.drawLine(lx, y, lx, y + rowH, gridBorderPaint)
                        }
                    }
                    drawLayout(numL, xIdxL + 2f, y + (rowH - numL.height) / 2f)
                    drawLayout(dateL, xDateL + 3f, y + (rowH - dateL.height) / 2f)
                    drawLayout(whoL, xWhoL + 4f, y + (rowH - whoL.height) / 2f)
                    drawLayout(methodL, xMethodL + 2f, y + (rowH - methodL.height) / 2f)
                    drawLayout(subjL, xSubjectL + 4f, y + (rowH - subjL.height) / 2f)
                    drawLayout(statusL, xStatusL + 3f, y + (rowH - statusL.height) / 2f)
                    y += rowH
                }
            }

            val sigH = 44f
            if (y + sigH + 10f > contentBottom) {
                startNewPage()
                drawHeader(isFirstPage = false)
            }
            val sigTop = y + 10f
            val halfW = contentWidth / 2f
            if (!dryRun && canvas != null) {
                canvas!!.drawRect(contentLeft, sigTop, contentRight, sigTop + sigH, stripeFill)
                canvas!!.drawRect(contentLeft, sigTop, contentRight, sigTop + sigH, gridBorderPaint)
                canvas!!.drawLine(contentLeft + halfW, sigTop, contentLeft + halfW, sigTop + sigH, gridBorderPaint)
            }
            val effTeacherName = teacherName.ifBlank { branding.teacherName }
            val rightLbl = makeLayout(
                if (effTeacherName.isNotBlank()) "${branding.teacherSignLabel} ($effTeacherName)".toPersianDigits() else branding.teacherSignLabel,
                sigLabelPaint, (halfW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
            )
            val leftLbl = makeLayout(
                if (branding.showPrincipalSign) branding.principalSignLabel else "بررسی و تأیید",
                sigLabelPaint, (halfW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
            )
            drawLayout(rightLbl, contentLeft + halfW + 5f, sigTop + 7f)
            drawLayout(leftLbl, contentLeft + 5f, sigTop + 7f)

            finishCurrentPage()
            return pageNumber
        }

        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)
        val doc = PdfDocument()
        try {
            runPass(doc = doc, dryRun = false, knownTotalPages = totalPages)
            context.contentResolver.openOutputStream(destination)?.use { out ->
                doc.writeTo(out)
            } ?: error("ذخیره گزارش ارتباط با اولیا ناموفق بود.")
        } finally {
            doc.close()
        }
    }

    fun exportTableChecklistPdf(
        context: Context,
        destination: Uri,
        title: String,
        subtitle: String,
        rowLabels: List<String>,
        columnHeaders: List<String>,
        schoolName: String = "",
        gradeLabel: String = "",
        classTitle: String = "",
        dateShamsi: String = "",
        teacherName: String = "",
        includeSignatureRow: Boolean = true
    ) {
        val cleanHeaders = columnHeaders.map { it.trim() }.filter { it.isNotBlank() }
            .ifEmpty { listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه") }
        val isLandscape = cleanHeaders.size > 6
        val pageWidth = if (isLandscape) 842 else 595
        val pageHeight = if (isLandscape) 595 else 842
        val margin = 30f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 44f
        val contentBottom = pageHeight - 52f

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 9.5f
            this.typeface = boldTypeface
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = if (isLandscape) 13.5f else 14f
            this.typeface = boldTypeface
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 9f
            this.typeface = typeface
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 8.4f
            this.typeface = boldTypeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24362E")
            textSize = 8.4f
            this.typeface = typeface
        }
        val colHeaderSize = when {
            cleanHeaders.size >= 8 -> 7.6f
            cleanHeaders.size >= 6 -> 8.2f
            else -> 9.2f
        }
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = colHeaderSize
            this.typeface = boldTypeface
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18211D")
            textSize = if (isLandscape) 8.6f else 9.2f
            this.typeface = typeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53")
            textSize = 8.2f
            this.typeface = typeface
        }
        val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 8.6f
            this.typeface = boldTypeface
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
        val strongBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E877E")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor
            style = Paint.Style.FILL
        }
        val tableHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor
            style = Paint.Style.FILL
        }
        val stripeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor
            style = Paint.Style.FILL
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 1.35f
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
                .setLineSpacing(1.5f, 1.08f)
                .build()

        val rowNumColW = 30f
        val nameColW = if (isLandscape) contentWidth * 0.25f else contentWidth * 0.34f
        val dataColW = (contentWidth - rowNumColW - nameColW) / cleanHeaders.size.coerceAtLeast(1)
        val rowNumLeft = contentRight - rowNumColW
        val nameColLeft = rowNumLeft - nameColW

        val colHeaderLayouts = cleanHeaders.map { hdr ->
            makeLayout(hdr.toPersianDigits(), tableHeaderPaint, (dataColW - 6f).toInt(), Layout.Alignment.ALIGN_CENTER)
        }
        val idxHdrLayout = makeLayout("ردیف", tableHeaderPaint, (rowNumColW - 4f).toInt(), Layout.Alignment.ALIGN_CENTER)
        val nameHdrLayout = makeLayout("نام و نام خانوادگی", tableHeaderPaint, (nameColW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
        val tableHeaderH = maxOf(
            28f,
            idxHdrLayout.height + 10f,
            nameHdrLayout.height + 10f,
            (colHeaderLayouts.maxOfOrNull { it.height } ?: 0) + 10f
        )
        val rowHeight = if (isLandscape) 21f else 23.5f

        val effectiveClass = classTitle.trim().ifBlank { subtitle.trim() }
        val metaRows = buildList {
            if (gradeLabel.isNotBlank()) add("پایه: ${gradeLabel.trim()}")
            if (effectiveClass.isNotBlank() && effectiveClass != gradeLabel.trim()) add("کلاس: $effectiveClass")
            if (dateShamsi.isNotBlank()) add("تاریخ: ${dateShamsi.trim()}")
            if (teacherName.isNotBlank()) add("آموزگار: ${teacherName.trim()}")
            add("تعداد ردیف: ${rowLabels.size.toPersianDigits()}")
        }

        fun runPass(doc: PdfDocument?, dryRun: Boolean, knownTotalPages: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNumber = 0
            var y = margin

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

                    canvas!!.drawRoundRect(15f, 15f, pageWidth - 15f, pageHeight - 15f, 5f, 5f, outerFramePaint)
                    canvas!!.drawRoundRect(19f, 19f, pageWidth - 19f, pageHeight - 19f, 3f, 3f, innerFramePaint)

                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val totalP = knownTotalPages.coerceAtLeast(pageNumber)
                    val pageLabel = "صفحه $pageNumber از $totalP".toPersianDigits()
                    val leftFooter = makeLayout(pageLabel, footerPaint, (contentWidth * 0.30f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightLabel = branding.formatFooter(title.ifBlank { "جدول کلاسی" }).toPersianDigits()
                    if (rightLabel.isNotBlank()) {
                        val rightFooter = makeLayout(rightLabel, footerPaint, (contentWidth * 0.66f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentWidth * 0.66f), footerLineY + 6f)
                    }
                    drawLayout(leftFooter, contentLeft, footerLineY + 6f)
                }
                y = margin
            }

            fun drawOfficialHeader(isFirstPage: Boolean) {
                if (isFirstPage) {
                    val bismillahText = branding.resolvedBismillah()
                    val boxTop = if (bismillahText.isNotBlank()) {
                        val bismillah = makeLayout(bismillahText, bismillahPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_CENTER)
                        drawLayout(bismillah, contentLeft, y)
                        y + bismillah.height + 2f
                    } else {
                        y
                    }

                    val rightW = contentWidth * 0.26f
                    val leftW = contentWidth * 0.27f
                    val centerW = contentWidth - rightW - leftW
                    val rightLeft = contentRight - rightW
                    val leftRight = contentLeft + leftW

                    val schoolText = schoolName.trim().ifBlank { branding.resolvedSchoolLabel() }.toPersianDigits()
                    val badgeL = makeLayout("فرم و چک‌لیست کلاسی", metaBoldPaint, (rightW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val schoolL = makeLayout("آموزشگاه:\n$schoolText", metaPaint, (rightW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val rightH = badgeL.height + 4f + schoolL.height + 14f

                    val titleL = makeLayout(title.ifBlank { "جدول کلاسی" }.toPersianDigits(), titlePaint, (centerW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val subL = if (subtitle.isNotBlank() && subtitle.trim() != effectiveClass) {
                        makeLayout(subtitle.toPersianDigits(), subtitlePaint, (centerW - 12f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    } else null
                    val centerH = titleL.height + (subL?.height?.plus(3f) ?: 0f) + 14f

                    val metaLayouts = metaRows.map {
                        makeLayout(it.toPersianDigits(), metaPaint, (leftW - 10f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    }
                    val leftH = metaLayouts.sumOf { it.height.toDouble() + 2.0 }.toFloat() + 10f

                    val boxH = maxOf(rightH, centerH, leftH, 58f)
                    val boxBottom = boxTop + boxH

                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerFill)
                        canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, strongBorderPaint)
                        canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, gridBorderPaint)
                        canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, gridBorderPaint)
                    }

                    val ry = boxTop + (boxH - (badgeL.height + 4f + schoolL.height)) / 2f
                    drawLayout(badgeL, rightLeft + 5f, ry)
                    drawLayout(schoolL, rightLeft + 5f, ry + badgeL.height + 4f)

                    val cy = boxTop + (boxH - (titleL.height + (subL?.height?.plus(3f) ?: 0f))) / 2f
                    drawLayout(titleL, leftRight + 6f, cy)
                    subL?.let { drawLayout(it, leftRight + 6f, cy + titleL.height + 3f) }

                    val totalMetaH = metaLayouts.sumOf { it.height.toDouble() + 2.0 }.toFloat() - 2f
                    var ly = boxTop + (boxH - totalMetaH) / 2f
                    metaLayouts.forEach { ml ->
                        drawLayout(ml, contentLeft + 5f, ly)
                        ly += ml.height + 2f
                    }

                    y = boxBottom + 7f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                    }
                    y += 8f
                } else {
                    val contText = "ادامه — ${title.ifBlank { "جدول کلاسی" }}".toPersianDigits()
                    val contL = makeLayout(contText, metaBoldPaint, (contentWidth - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val contH = contL.height + 8f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRect(contentLeft, y, contentRight, y + contH, headerFill)
                        canvas!!.drawRect(contentLeft, y, contentRight, y + contH, gridBorderPaint)
                    }
                    drawLayout(contL, contentLeft + 6f, y + 4f)
                    y += contH + 6f
                }
            }

            fun drawTableHeaderRow() {
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + tableHeaderH, tableHeaderFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + tableHeaderH, strongBorderPaint)
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                    canvas!!.drawLine(rowNumLeft, y, rowNumLeft, y + tableHeaderH, gridBorderPaint)
                    canvas!!.drawLine(nameColLeft, y, nameColLeft, y + tableHeaderH, gridBorderPaint)
                }
                drawLayout(idxHdrLayout, rowNumLeft + 2f, y + (tableHeaderH - idxHdrLayout.height) / 2f)
                drawLayout(nameHdrLayout, nameColLeft + 5f, y + (tableHeaderH - nameHdrLayout.height) / 2f)

                colHeaderLayouts.forEachIndexed { idx, hdrL ->
                    val colRight = nameColLeft - idx * dataColW
                    val colLeft = colRight - dataColW
                    if (!dryRun && canvas != null) {
                        canvas!!.drawLine(colLeft, y, colLeft, y + tableHeaderH, gridBorderPaint)
                    }
                    drawLayout(hdrL, colLeft + 3f, y + (tableHeaderH - hdrL.height) / 2f)
                }
                y += tableHeaderH
            }

            fun drawSignatureRow() {
                val sigH = 44f
                if (y + sigH + 8f > contentBottom) {
                    startNewPage()
                    drawOfficialHeader(isFirstPage = false)
                }
                val sigTop = y + 8f
                val sigBottom = sigTop + sigH
                val halfW = contentWidth / 2f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, sigTop, contentRight, sigBottom, stripeFill)
                    canvas!!.drawRect(contentLeft, sigTop, contentRight, sigBottom, gridBorderPaint)
                    canvas!!.drawLine(contentLeft + halfW, sigTop, contentLeft + halfW, sigBottom, gridBorderPaint)
                }
                val effTeacherName = teacherName.ifBlank { branding.teacherName }
                val rightLblText = if (effTeacherName.isNotBlank()) "${branding.teacherSignLabel} ($effTeacherName)" else branding.teacherSignLabel
                val rightLbl = makeLayout(rightLblText.toPersianDigits(), sigLabelPaint, (halfW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val leftLbl = makeLayout(
                    if (branding.showPrincipalSign) branding.principalSignLabel else "ملاحظات و بررسی",
                    sigLabelPaint, (halfW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER
                )
                drawLayout(rightLbl, contentLeft + halfW + 5f, sigTop + 7f)
                drawLayout(leftLbl, contentLeft + 5f, sigTop + 7f)
                y = sigBottom + 4f
            }

            startNewPage()
            drawOfficialHeader(isFirstPage = true)
            drawTableHeaderRow()

            rowLabels.forEachIndexed { index, rawLabel ->
                val cleanLabel = rawLabel.trim().toPersianDigits()
                val labelL = makeLayout(cleanLabel, cellPaint, (nameColW - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val effectiveRowH = maxOf(rowHeight, labelL.height + 6f)

                if (y + effectiveRowH > contentBottom) {
                    startNewPage()
                    drawOfficialHeader(isFirstPage = false)
                    drawTableHeaderRow()
                }
                if (!dryRun && canvas != null) {
                    if (index % 2 == 1) {
                        canvas!!.drawRect(contentLeft, y, contentRight, y + effectiveRowH, stripeFill)
                    }
                    canvas!!.drawRect(contentLeft, y, contentRight, y + effectiveRowH, gridBorderPaint)
                    canvas!!.drawLine(rowNumLeft, y, rowNumLeft, y + effectiveRowH, gridBorderPaint)
                    canvas!!.drawLine(nameColLeft, y, nameColLeft, y + effectiveRowH, gridBorderPaint)
                    for (c in 0 until cleanHeaders.size) {
                        val colLeft = nameColLeft - (c + 1) * dataColW
                        canvas!!.drawLine(colLeft, y, colLeft, y + effectiveRowH, gridBorderPaint)
                    }
                }
                val numL = makeLayout((index + 1).toPersianDigits(), cellPaint, (rowNumColW - 4f).toInt(), Layout.Alignment.ALIGN_CENTER)
                drawLayout(numL, rowNumLeft + 2f, y + (effectiveRowH - numL.height) / 2f)
                drawLayout(labelL, nameColLeft + 6f, y + (effectiveRowH - labelL.height) / 2f)
                y += effectiveRowH
            }

            if (includeSignatureRow) {
                drawSignatureRow()
            }
            finishCurrentPage()
            return pageNumber
        }

        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)
        val doc = PdfDocument()
        try {
            runPass(doc = doc, dryRun = false, knownTotalPages = totalPages)
            context.contentResolver.openOutputStream(destination)?.use { out ->
                doc.writeTo(out)
            } ?: error("ذخیره فایل PDF انجام نشد.")
        } finally {
            doc.close()
        }
    }

    fun exportImagesToPdf(
        context: Context,
        destination: Uri,
        imageUris: List<Uri>,
        docTitle: String,
        schoolName: String = "",
        classTitle: String = "",
        dateShamsi: String = ""
    ) {
        require(imageUris.isNotEmpty()) { "حداقل یک تصویر انتخاب کنید." }
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 40f

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val borderColor = Color.parseColor(preset.borderHex)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 11f
            this.typeface = boldTypeface
        }
        val headerMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 8.4f
            this.typeface = typeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53")
            textSize = 8.2f
            this.typeface = typeface
        }
        val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.65f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor
            style = Paint.Style.FILL
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 1.25f
        }
        val imageFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9FB5AC")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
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
                .build()

        val validEntries = imageUris.mapNotNull { uri ->
            decodeScaledBitmap(context, uri, 1200, 1600)?.let { uri to it }
        }
        if (validEntries.isEmpty()) {
            error("هیچ‌یک از تصاویر انتخاب‌شده قابل خواندن نبود.")
        }

        val totalPages = validEntries.size
        val cleanTitle = docTitle.trim().ifBlank { "مجموعه تصاویر کلاسی" }.toPersianDigits()
        val metaParts = buildList {
            if (schoolName.isNotBlank()) add(schoolName.trim())
            if (classTitle.isNotBlank()) add("کلاس ${classTitle.trim()}")
            if (dateShamsi.isNotBlank()) add(dateShamsi.trim())
        }.joinToString("  •  ").toPersianDigits()

        val doc = PdfDocument()
        try {
            validEntries.forEachIndexed { index, (_, bitmap) ->
                try {
                    val pageNum = index + 1
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    val canvas: Canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    // کادر دوتایی رسمی
                    canvas.drawRoundRect(15f, 15f, pageWidth - 15f, pageHeight - 15f, 5f, 5f, outerFramePaint)
                    canvas.drawRoundRect(19f, 19f, pageWidth - 19f, pageHeight - 19f, 3f, 3f, innerFramePaint)

                    // نوار سربرگ فشرده
                    val hdrTop = margin
                    val titleL = makeLayout(cleanTitle, headerTitlePaint, (contentWidth * 0.56f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                    val metaL = if (metaParts.isNotBlank()) {
                        makeLayout(metaParts, headerMetaPaint, (contentWidth * 0.40f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    } else null
                    val hdrH = maxOf(titleL.height, metaL?.height ?: 0) + 12f
                    canvas.drawRoundRect(contentLeft, hdrTop, contentRight, hdrTop + hdrH, 4f, 4f, headerFill)
                    canvas.drawRoundRect(contentLeft, hdrTop, contentRight, hdrTop + hdrH, 4f, 4f, imageFramePaint)

                    canvas.save()
                    canvas.translate(contentRight - (contentWidth * 0.56f) - 8f, hdrTop + (hdrH - titleL.height) / 2f)
                    titleL.draw(canvas)
                    canvas.restore()

                    metaL?.let { ml ->
                        canvas.save()
                        canvas.translate(contentLeft + 8f, hdrTop + (hdrH - ml.height) / 2f)
                        ml.draw(canvas)
                        canvas.restore()
                    }

                    val goldY = hdrTop + hdrH + 5f
                    canvas.drawLine(contentLeft, goldY, contentRight, goldY, goldLinePaint)

                    // فضای تصویر
                    val imgAreaTop = goldY + 10f
                    val imgAreaBottom = footerLineY - 12f
                    val availW = contentWidth
                    val availH = (imgAreaBottom - imgAreaTop).coerceAtLeast(100f)
                    val scale = minOf(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                    val drawW = bitmap.width * scale
                    val drawH = bitmap.height * scale
                    val left = (pageWidth - drawW) / 2f
                    val top = imgAreaTop + (availH - drawH) / 2f

                    val imgRect = RectF(left, top, left + drawW, top + drawH)
                    canvas.drawBitmap(bitmap, null, imgRect, null)
                    canvas.drawRect(imgRect, imageFramePaint)

                    // فوتر دوطرفه با شماره‌گذاری دقیق
                    canvas.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val rightFooterText = branding.formatFooter(cleanTitle).toPersianDigits()
                    if (rightFooterText.isNotBlank()) {
                        val rightFooter = makeLayout(rightFooterText, footerPaint, (contentWidth * 0.65f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        canvas.save()
                        canvas.translate(contentRight - (contentWidth * 0.65f), footerLineY + 6f)
                        rightFooter.draw(canvas)
                        canvas.restore()
                    }
                    val leftFooter = makeLayout("صفحه $pageNum از $totalPages".toPersianDigits(), footerPaint, (contentWidth * 0.30f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    canvas.save()
                    canvas.translate(contentLeft, footerLineY + 6f)
                    leftFooter.draw(canvas)
                    canvas.restore()

                    doc.finishPage(page)
                } finally {
                    bitmap.recycle()
                }
            }

            context.contentResolver.openOutputStream(destination)?.use { out ->
                doc.writeTo(out)
            } ?: error("امکان نوشتن فایل PDF وجود ندارد.")
        } finally {
            doc.close()
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxW: Int, maxH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (opts.outWidth / sample > maxW || opts.outHeight / sample > maxH) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return openUriStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    private fun openUriStream(context: Context, uri: Uri): InputStream? =
        runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()

    fun shareCachePdf(context: Context, fileName: String, generate: (Uri) -> Unit) {
        val shareDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".pdf", true)) it else "$it.pdf" }
        val target = File(shareDir, safeName)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        generate(uri)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ارسال فایل PDF"))
    }

    fun shareCacheCsv(context: Context, fileName: String, csvContent: String) {
        val shareDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".csv", true)) it else "$it.csv" }
        val target = File(shareDir, safeName)
        target.writeText(csvContent, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ارسال فایل اکسل (CSV)"))
    }

    fun exportTextToUri(context: Context, destination: Uri, content: String) {
        context.contentResolver.openOutputStream(destination)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("ذخیره فایل انجام نشد.")
    }

    fun buildMonthlyAttendanceCsv(
        classTitle: String,
        monthTitle: String,
        daysInMonth: Int,
        students: List<LocalStudent>,
        matrix: Map<Long, Map<Int, String>>
    ): String = buildString {
        append('\uFEFF')
        append("کلاس,$classTitle,ماه,$monthTitle\n")
        append("ردیف,نام و نام خانوادگی")
        for (d in 1..daysInMonth) append(",روز ${d.toPersianDigits()}")
        append(",حاضر,غایب,تأخیر,موجه\n")
        students.forEachIndexed { idx, stu ->
            val stMap = matrix[stu.id].orEmpty()
            var p = 0; var a = 0; var l = 0; var e = 0
            append("${(idx + 1).toPersianDigits()},\"${stu.firstName} ${stu.lastName}\"")
            for (d in 1..daysInMonth) {
                val code = when (stMap[d]) {
                    "present" -> { p++; "ح" }
                    "absent" -> { a++; "غ" }
                    "late" -> { l++; "ت" }
                    "excused" -> { e++; "م" }
                    else -> ""
                }
                append(",$code")
            }
            append(",${p.toPersianDigits()},${a.toPersianDigits()},${l.toPersianDigits()},${e.toPersianDigits()}\n")
        }
    }

    fun exportMonthlyAttendancePdf(
        context: Context,
        destination: Uri,
        classTitle: String,
        monthTitle: String,
        daysInMonth: Int,
        students: List<LocalStudent>,
        matrix: Map<Long, Map<Int, String>>
    ) {
        val pageWidth = 842
        val pageHeight = 595
        val margin = 24f
        val tableWidth = pageWidth - margin * 2
        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#004D40")
            textSize = 14f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 8.2f
            this.typeface = typeface
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#E6F2EF") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#526B5E")
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }

        val nameColW = 128f
        val summaryColW = 48f
        val dayColW = (tableWidth - nameColW - summaryColW) / daysInMonth.coerceAtLeast(29)
        val rowHeight = 20f

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var y = margin

        fun drawHeader() {
            val headerTxt = "دفتر حضور و غیاب ماهانه — کلاس $classTitle — $monthTitle (ح: حاضر، غ: غایب، ت: تأخیر، م: موجه)".toPersianDigits()
            val layout = StaticLayout.Builder.obtain(headerTxt, 0, headerTxt.length, titlePaint, tableWidth.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .build()
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 8f

            canvas.drawRect(margin, y, margin + tableWidth, y + rowHeight, headerBgPaint)
            canvas.drawRect(margin, y, margin + tableWidth, y + rowHeight, borderPaint)

            val nameLeft = margin + tableWidth - nameColW
            canvas.drawLine(nameLeft, y, nameLeft, y + rowHeight, borderPaint)
            canvas.drawText("نام دانش‌آموز", nameLeft + 26f, y + 13.5f, cellPaint)

            for (d in 1..daysInMonth) {
                val right = nameLeft - (d - 1) * dayColW
                val left = right - dayColW
                canvas.drawLine(left, y, left, y + rowHeight, borderPaint)
                canvas.drawText(d.toPersianDigits(), left + 3f, y + 13.5f, cellPaint)
            }
            val sumRight = nameLeft - daysInMonth * dayColW
            canvas.drawLine(sumRight, y, sumRight, y + rowHeight, borderPaint)
            canvas.drawText("ح/غ", margin + 12f, y + 13.5f, cellPaint)
            y += rowHeight
        }

        drawHeader()

        students.forEachIndexed { idx, stu ->
            if (y + rowHeight > pageHeight - margin) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                y = margin
                drawHeader()
            }
            canvas.drawRect(margin, y, margin + tableWidth, y + rowHeight, borderPaint)
            val nameLeft = margin + tableWidth - nameColW
            canvas.drawLine(nameLeft, y, nameLeft, y + rowHeight, borderPaint)
            val label = "${(idx + 1).toPersianDigits()}. ${stu.firstName} ${stu.lastName}".take(22)
            canvas.drawText(label, nameLeft + 5f, y + 13.5f, cellPaint)

            val stuDays = matrix[stu.id].orEmpty()
            var p = 0; var a = 0
            for (d in 1..daysInMonth) {
                val right = nameLeft - (d - 1) * dayColW
                val left = right - dayColW
                canvas.drawLine(left, y, left, y + rowHeight, borderPaint)
                val symbol = when (stuDays[d]) {
                    "present" -> { p++; "ح" }
                    "absent" -> { a++; "غ" }
                    "late" -> "ت"
                    "excused" -> "م"
                    else -> ""
                }
                if (symbol.isNotEmpty()) {
                    canvas.drawText(symbol, left + 4f, y + 13.5f, cellPaint)
                }
            }
            canvas.drawText("${p.toPersianDigits()}/${a.toPersianDigits()}", margin + 6f, y + 13.5f, cellPaint)
            y += rowHeight
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره دفتر حضوروغیاب انجام نشد.")
        doc.close()
    }

    fun exportOfficialReportCardPdf(
        context: Context,
        destination: Uri,
        data: OfficialReportCardData,
        termTitle: String,
        teacherName: String,
        schoolName: String,
        termMonth: String = ""
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 26f
        val contentW = pageWidth - margin * 2

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altRowBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)
        val effSchoolName = schoolName.trim().ifBlank { branding.schoolName.trim() }
        val effTeacherName = teacherName.trim().ifBlank { branding.teacherName.trim() }
        val effSchoolYear = data.schoolYear.trim().ifBlank { branding.schoolYear.trim() }
        val logoBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.logoImagePath, 220)
        val sigBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.signatureImagePath, 260)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 13.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 9.5f
            this.typeface = typeface
        }
        val boldCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53")
            textSize = 8f
            this.typeface = typeface
        }
        val headerBgPaint = Paint().apply { color = headerBgColor }
        val altRowBgPaint = Paint().apply { color = altRowBgColor }
        val borderPaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val outerBorderPaint = Paint().apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val accentLinePaint = Paint().apply {
            color = accentColor
            strokeWidth = 1.2f
        }

        val doc = PdfDocument()
        try {
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        fun drawRtlTextBox(text: String, paint: TextPaint, x: Float, yPos: Float, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): Float {
            val clean = text.toPersianDigits()
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.toInt().coerceAtLeast(20))
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(2f, 1.08f)
                .build()
            canvas.save()
            canvas.translate(x, yPos)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        fun drawFrame() {
            canvas.drawRect(margin - 6f, margin - 6f, pageWidth - margin + 6f, pageHeight - margin + 6f, outerBorderPaint)
            val footerStr = branding.formatFooter(branding.reportCardTitle.ifBlank { "کارنامه" })
            if (footerStr.isNotBlank()) {
                val fy = pageHeight - margin - 11f
                canvas.drawLine(margin, fy - 3f, margin + contentW, fy - 3f, accentLinePaint)
                drawRtlTextBox(footerStr, footerPaint, margin + 4f, fy, contentW - 8f, Layout.Alignment.ALIGN_CENTER)
            }
        }

        drawFrame()
        var y = margin + 4f

        // ۱. سربرگ رسمی (قابل شخصی‌سازی)
        val headerBoxH = 56f
        canvas.drawRect(margin, y, margin + contentW, y + headerBoxH, headerBgPaint)
        canvas.drawRect(margin, y, margin + contentW, y + headerBoxH, borderPaint)
        val logoSlotW = if (logoBitmap != null) 46f else 0f
        if (logoBitmap != null) {
            val maxW = 38f
            val maxH = 38f
            val ratio = minOf(maxW / logoBitmap.width.coerceAtLeast(1), maxH / logoBitmap.height.coerceAtLeast(1))
            val dw = logoBitmap.width * ratio
            val dh = logoBitmap.height * ratio
            val lx = margin + contentW - 8f - maxW + (maxW - dw) / 2f
            val ly = y + (headerBoxH - dh) / 2f
            canvas.drawBitmap(logoBitmap, null, RectF(lx, ly, lx + dw, ly + dh), null)
        }
        val periodLabel = ir.moalemyar.app.data.local.IranianElementaryCurriculum.periodLabelForGrade(data.grade)
        val orgTop = branding.resolvedTopOrgLine()
        val rcBaseTitle = branding.reportCardTitle.trim().ifBlank { "کارنامه توصیفی پیشرفت تحصیلی" }
        val headerText = buildString {
            if (orgTop.isNotBlank()) appendLine(orgTop)
            append("$rcBaseTitle $periodLabel ($termTitle${termMonth.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""})")
        }
        drawRtlTextBox(headerText, titlePaint, margin + 8f, y + 6f, contentW - 16f - logoSlotW, Layout.Alignment.ALIGN_CENTER)
        y += headerBoxH + 6f

        // ۲. کادر مشخصات دانش‌آموز + عکس پرسنلی اختیاری
        val infoBoxH = 88f
        canvas.drawRect(margin, y, margin + contentW, y + infoBoxH, borderPaint)
        val showPhoto = branding.reportCardShowPhoto
        val photoBoxW = 64f
        val photoBoxH = 76f
        val photoLeft = margin + 8f
        val photoTop = y + 6f
        if (showPhoto) {
            canvas.drawRect(photoLeft, photoTop, photoLeft + photoBoxW, photoTop + photoBoxH, borderPaint)
            val photoBitmap = StudentPhotoUtils.loadBitmap(data.student.photoPath)
            if (photoBitmap != null) {
                val scale = minOf(photoBoxW / photoBitmap.width.toFloat(), photoBoxH / photoBitmap.height.toFloat())
                val dw = photoBitmap.width * scale
                val dh = photoBitmap.height * scale
                val pl = photoLeft + (photoBoxW - dw) / 2f
                val pt = photoTop + (photoBoxH - dh) / 2f
                canvas.drawBitmap(photoBitmap, null, RectF(pl, pt, pl + dw, pt + dh), null)
                photoBitmap.recycle()
            } else {
                drawRtlTextBox("محل عکس\nدانش‌آموز", bodyPaint, photoLeft + 4f, photoTop + 24f, photoBoxW - 8f, Layout.Alignment.ALIGN_CENTER)
            }
        }

        val infoLeft = if (showPhoto) photoLeft + photoBoxW + 10f else margin + 10f
        val infoWidth = if (showPhoto) contentW - photoBoxW - 24f else contentW - 20f
        val studentFullName = "${data.student.firstName} ${data.student.lastName}"
        val infoSummary = buildString {
            appendLine("نام و نام خانوادگی: $studentFullName     |     نام ولی: ${data.student.parentName.ifBlank { "—" }}")
            appendLine("کلاس: ${data.classTitle}     |     پایه: ${data.grade.ifBlank { "ابتدایی" }}     |     سال تحصیلی: ${effSchoolYear.ifBlank { "—" }}")
            val idBirth = listOfNotNull(
                data.student.nationalId.takeIf { it.isNotBlank() }?.let { "کد ملی: $it" },
                data.student.birthDate.takeIf { it.isNotBlank() }?.let { "تولد: $it" }
            ).joinToString("     |     ")
            if (idBirth.isNotBlank()) appendLine(idBirth)
            append("آموزشگاه: ${effSchoolName.ifBlank { "—" }}     |     آموزگار: ${effTeacherName.ifBlank { "—" }}")
        }
        drawRtlTextBox(infoSummary, bodyPaint, infoLeft, y + 6f, infoWidth)
        y += infoBoxH + 10f

        // ۳. جدول رسمی دروس و مقیاس ارزشیابی توصیفی
        val rowNumW = 32f
        val subjectW = 122f
        val term1W = 82f
        val term2W = 82f
        val commentW = contentW - rowNumW - subjectW - term1W - term2W
        val tableHeaderH = 26f

        fun drawTableHeader() {
            canvas.drawRect(margin, y, margin + contentW, y + tableHeaderH, headerBgPaint)
            canvas.drawRect(margin, y, margin + contentW, y + tableHeaderH, borderPaint)

            val xRowNumLeft = margin + contentW - rowNumW
            val xSubjLeft = xRowNumLeft - subjectW
            val xTerm1Left = xSubjLeft - term1W
            val xTerm2Left = xTerm1Left - term2W

            canvas.drawLine(xRowNumLeft, y, xRowNumLeft, y + tableHeaderH, borderPaint)
            canvas.drawLine(xSubjLeft, y, xSubjLeft, y + tableHeaderH, borderPaint)
            canvas.drawLine(xTerm1Left, y, xTerm1Left, y + tableHeaderH, borderPaint)
            canvas.drawLine(xTerm2Left, y, xTerm2Left, y + tableHeaderH, borderPaint)

            drawRtlTextBox("ردیف", boldCellPaint, xRowNumLeft + 2f, y + 6f, rowNumW - 4f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox("نام درس", boldCellPaint, xSubjLeft + 4f, y + 6f, subjectW - 8f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox("نوبت اول", boldCellPaint, xTerm1Left + 2f, y + 6f, term1W - 4f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox("نوبت دوم", boldCellPaint, xTerm2Left + 2f, y + 6f, term2W - 4f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox("توصیه و شرح پیشرفت معلم", boldCellPaint, margin + 4f, y + 6f, commentW - 8f, Layout.Alignment.ALIGN_CENTER)
            y += tableHeaderH
        }

        drawTableHeader()

        val rowsToRender = if (data.iranianSubjectRows.isNotEmpty()) {
            data.iranianSubjectRows
        } else {
            data.subjectRows.map {
                ir.moalemyar.app.data.local.IranianReportCardSubjectRow(
                    subject = it.subject,
                    term1Level = if (termTitle == "نوبت اول") it.finalLevel else "",
                    term2Level = if (termTitle == "نوبت دوم") it.finalLevel else "",
                    evalCount = it.evalCount,
                    teacherComment = it.lastFeedback
                )
            }
        }

        rowsToRender.forEachIndexed { idx, row ->
            val commentStr = row.teacherComment.ifBlank { "—" }.toPersianDigits()
            val commentLayout = StaticLayout.Builder.obtain(
                commentStr, 0, commentStr.length, bodyPaint, (commentW - 10f).toInt().coerceAtLeast(24)
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .build()
            val rowH = maxOf(24f, commentLayout.height + 10f)

            if (y + rowH > pageHeight - margin - 130f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                drawFrame()
                y = margin + 4f
                drawTableHeader()
            }

            if (idx % 2 == 1) {
                canvas.drawRect(margin, y, margin + contentW, y + rowH, altRowBgPaint)
            }
            canvas.drawRect(margin, y, margin + contentW, y + rowH, borderPaint)

            val xRowNumLeft = margin + contentW - rowNumW
            val xSubjLeft = xRowNumLeft - subjectW
            val xTerm1Left = xSubjLeft - term1W
            val xTerm2Left = xTerm1Left - term2W

            canvas.drawLine(xRowNumLeft, y, xRowNumLeft, y + rowH, borderPaint)
            canvas.drawLine(xSubjLeft, y, xSubjLeft, y + rowH, borderPaint)
            canvas.drawLine(xTerm1Left, y, xTerm1Left, y + rowH, borderPaint)
            canvas.drawLine(xTerm2Left, y, xTerm2Left, y + rowH, borderPaint)

            drawRtlTextBox((idx + 1).toPersianDigits(), bodyPaint, xRowNumLeft + 2f, y + 5f, rowNumW - 4f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox(row.subject, boldCellPaint, xSubjLeft + 4f, y + 5f, subjectW - 8f)
            drawRtlTextBox(row.term1Level.ifBlank { "—" }, bodyPaint, xTerm1Left + 2f, y + 5f, term1W - 4f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox(row.term2Level.ifBlank { "—" }, bodyPaint, xTerm2Left + 2f, y + 5f, term2W - 4f, Layout.Alignment.ALIGN_CENTER)

            canvas.save()
            canvas.translate(margin + 5f, y + 5f)
            commentLayout.draw(canvas)
            canvas.restore()

            y += rowH
        }

        y += 10f
        if (y + 165f > pageHeight - margin) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            drawFrame()
            y = margin + 6f
        }

        // ۴. ارزشیابی اخلاقی، انضباطی و حضوروغیاب
        val behaviorText = buildString {
            append("ارزشیابی تربیتی و انضباطی:  انضباط: ${data.termRemarks.disciplineLevel}  |  همکاری: ${data.termRemarks.cooperationLevel}  |  بهداشت و نظم: ${data.termRemarks.hygieneLevel}")
            if (branding.reportCardShowAttendance) {
                appendLine()
                val wpmText = data.readingWpmLatest?.let { "  |  روان‌خوانی: ${it.toPersianDigits()} کلمه/دقیقه" } ?: ""
                append("حضور و غیاب:  حاضر ${data.presentCount.toPersianDigits()}  •  غیبت ${data.absentCount.toPersianDigits()}  •  تأخیر ${data.lateCount.toPersianDigits()}  •  موجه ${data.excusedCount.toPersianDigits()}  •  ستاره‌ها ${data.starCount.toPersianDigits()}$wpmText")
            }
        }
        val behaviorBoxH = if (branding.reportCardShowAttendance) 56f else 34f
        canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, headerBgPaint)
        canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, borderPaint)
        drawRtlTextBox(behaviorText, bodyPaint, margin + 8f, y + 8f, contentW - 16f)
        y += behaviorBoxH + 8f

        // ۵. نظر کلی آموزگار
        val generalComment = data.termRemarks.generalComment.ifBlank { data.student.notes }.ifBlank { "—" }
        val commentBoxText = "نظر و توصیه کلی آموزگار برای والدین: $generalComment"
        val commentBoxH = maxOf(46f, drawRtlTextBox(commentBoxText, bodyPaint, margin + 8f, y + 6f, contentW - 16f) + 14f)
        canvas.drawRect(margin, y, margin + contentW, y + commentBoxH, borderPaint)
        y += commentBoxH + 14f

        // ۶. امضاها (قابل شخصی‌سازی)
        val sigLabels = buildList {
            add(branding.teacherSignLabel.ifBlank { "امضای آموزگار" })
            if (branding.showPrincipalSign) add(branding.principalSignLabel.ifBlank { "مهر و امضای مدیر" })
            if (branding.showParentSign) add(branding.parentSignLabel.ifBlank { "رؤیت و امضای ولی" })
        }
        val sigColW = contentW / sigLabels.size.coerceAtLeast(1)
        sigLabels.forEachIndexed { i, lbl ->
            // چیدمان راست به چپ
            val colLeft = margin + contentW - sigColW * (i + 1)
            val isTeacherCol = i == 0
            if (isTeacherCol && sigBitmap != null) {
                val maxW = 86f
                val maxH = 32f
                val ratio = minOf(maxW / sigBitmap.width.coerceAtLeast(1), maxH / sigBitmap.height.coerceAtLeast(1))
                val dw = sigBitmap.width * ratio
                val dh = sigBitmap.height * ratio
                val sx = colLeft + (sigColW - dw) / 2f
                val sy = y + 2f
                canvas.drawBitmap(sigBitmap, null, RectF(sx, sy, sx + dw, sy + dh), null)
            }
            val textY = if (sigBitmap != null) y + 36f else y
            val subLine = if (isTeacherCol && effTeacherName.isNotBlank()) effTeacherName else "...................."
            drawRtlTextBox("$lbl:\n$subLine", subtitlePaint, colLeft + 4f, textY, sigColW - 8f, Layout.Alignment.ALIGN_CENTER)
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره کارنامه رسمی PDF انجام نشد.")
        } finally {
            logoBitmap?.recycle()
            sigBitmap?.recycle()
            doc.close()
        }
    }

    fun exportAllClassReportCardsPdf(
        context: Context,
        destination: Uri,
        allCards: List<OfficialReportCardData>,
        termTitle: String,
        teacherName: String,
        schoolName: String
    ) {
        require(allCards.isNotEmpty()) { "کلاسی برای صدور کارنامه انتخاب نشده است." }
        val pageWidth = 595
        val pageHeight = 842
        val margin = 26f
        val contentW = pageWidth - margin * 2

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altRowBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)
        val effSchoolName = schoolName.trim().ifBlank { branding.schoolName.trim() }
        val effTeacherName = teacherName.trim().ifBlank { branding.teacherName.trim() }
        val logoBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.logoImagePath, 220)
        val sigBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.signatureImagePath, 260)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 13.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 9.5f
            this.typeface = typeface
        }
        val boldCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53")
            textSize = 8f
            this.typeface = typeface
        }
        val headerBgPaint = Paint().apply { color = headerBgColor }
        val altRowBgPaint = Paint().apply { color = altRowBgColor }
        val borderPaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val outerBorderPaint = Paint().apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val accentLinePaint = Paint().apply {
            color = accentColor
            strokeWidth = 1.2f
        }

        val doc = PdfDocument()
        try {
        var globalPageNum = 1

        allCards.forEachIndexed { studentIdx, data ->
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, globalPageNum).create())
            var canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            fun drawRtlTextBox(text: String, paint: TextPaint, x: Float, yPos: Float, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): Float {
                val clean = text.toPersianDigits()
                val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.toInt().coerceAtLeast(20))
                    .setAlignment(align)
                    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                    .setLineSpacing(2f, 1.08f)
                    .build()
                canvas.save()
                canvas.translate(x, yPos)
                layout.draw(canvas)
                canvas.restore()
                return layout.height.toFloat()
            }

            fun drawFrame() {
                canvas.drawRect(margin - 6f, margin - 6f, pageWidth - margin + 6f, pageHeight - margin + 6f, outerBorderPaint)
                val footerStr = branding.formatFooter(branding.reportCardTitle.ifBlank { "کارنامه" })
                if (footerStr.isNotBlank()) {
                    val fy = pageHeight - margin - 11f
                    canvas.drawLine(margin, fy - 3f, margin + contentW, fy - 3f, accentLinePaint)
                    drawRtlTextBox(footerStr, footerPaint, margin + 4f, fy, contentW - 8f, Layout.Alignment.ALIGN_CENTER)
                }
            }

            drawFrame()
            var y = margin + 4f

            // ۱. سربرگ رسمی (قابل شخصی‌سازی)
            val headerBoxH = 56f
            canvas.drawRect(margin, y, margin + contentW, y + headerBoxH, headerBgPaint)
            canvas.drawRect(margin, y, margin + contentW, y + headerBoxH, borderPaint)
            val logoSlotW = if (logoBitmap != null) 46f else 0f
            if (logoBitmap != null) {
                val maxW = 38f
                val maxH = 38f
                val ratio = minOf(maxW / logoBitmap.width.coerceAtLeast(1), maxH / logoBitmap.height.coerceAtLeast(1))
                val dw = logoBitmap.width * ratio
                val dh = logoBitmap.height * ratio
                val lx = margin + contentW - 8f - maxW + (maxW - dw) / 2f
                val ly = y + (headerBoxH - dh) / 2f
                canvas.drawBitmap(logoBitmap, null, RectF(lx, ly, lx + dw, ly + dh), null)
            }
            val periodLabel = ir.moalemyar.app.data.local.IranianElementaryCurriculum.periodLabelForGrade(data.grade)
            val orgTop = branding.resolvedTopOrgLine()
            val rcBaseTitle = branding.reportCardTitle.trim().ifBlank { "کارنامه توصیفی پیشرفت تحصیلی" }
            val headerText = buildString {
                if (orgTop.isNotBlank()) appendLine(orgTop)
                append("$rcBaseTitle $periodLabel ($termTitle) — دانش‌آموز ${(studentIdx + 1).toPersianDigits()} از ${allCards.size.toPersianDigits()}")
            }
            drawRtlTextBox(headerText, titlePaint, margin + 8f, y + 6f, contentW - 16f - logoSlotW, Layout.Alignment.ALIGN_CENTER)
            y += headerBoxH + 6f

            // ۲. مشخصات و عکس اختیاری
            val infoBoxH = 88f
            canvas.drawRect(margin, y, margin + contentW, y + infoBoxH, borderPaint)
            val showPhoto = branding.reportCardShowPhoto
            val photoBoxW = 64f
            val photoBoxH = 76f
            val photoLeft = margin + 8f
            val photoTop = y + 6f
            if (showPhoto) {
                canvas.drawRect(photoLeft, photoTop, photoLeft + photoBoxW, photoTop + photoBoxH, borderPaint)
                val photoBitmap = StudentPhotoUtils.loadBitmap(data.student.photoPath)
                if (photoBitmap != null) {
                    val scale = minOf(photoBoxW / photoBitmap.width.toFloat(), photoBoxH / photoBitmap.height.toFloat())
                    val dw = photoBitmap.width * scale
                    val dh = photoBitmap.height * scale
                    val pl = photoLeft + (photoBoxW - dw) / 2f
                    val pt = photoTop + (photoBoxH - dh) / 2f
                    canvas.drawBitmap(photoBitmap, null, RectF(pl, pt, pl + dw, pt + dh), null)
                    photoBitmap.recycle()
                } else {
                    drawRtlTextBox("محل عکس\nدانش‌آموز", bodyPaint, photoLeft + 4f, photoTop + 24f, photoBoxW - 8f, Layout.Alignment.ALIGN_CENTER)
                }
            }

            val infoLeft = if (showPhoto) photoLeft + photoBoxW + 10f else margin + 10f
            val infoWidth = if (showPhoto) contentW - photoBoxW - 24f else contentW - 20f
            val studentFullName = "${data.student.firstName} ${data.student.lastName}"
            val effSchoolYear = data.schoolYear.trim().ifBlank { branding.schoolYear.trim() }
            val infoSummary = buildString {
                appendLine("نام و نام خانوادگی: $studentFullName     |     نام ولی: ${data.student.parentName.ifBlank { "—" }}")
                appendLine("کلاس: ${data.classTitle}     |     پایه: ${data.grade.ifBlank { "ابتدایی" }}     |     سال تحصیلی: ${effSchoolYear.ifBlank { "—" }}")
                val idBirth = listOfNotNull(
                    data.student.nationalId.takeIf { it.isNotBlank() }?.let { "کد ملی: $it" },
                    data.student.birthDate.takeIf { it.isNotBlank() }?.let { "تولد: $it" }
                ).joinToString("     |     ")
                if (idBirth.isNotBlank()) appendLine(idBirth)
                append("آموزشگاه: ${effSchoolName.ifBlank { "—" }}     |     آموزگار: ${effTeacherName.ifBlank { "—" }}")
            }
            drawRtlTextBox(infoSummary, bodyPaint, infoLeft, y + 6f, infoWidth)
            y += infoBoxH + 10f

            // ۳. جدول دروس
            val rowNumW = 32f
            val subjectW = 122f
            val term1W = 82f
            val term2W = 82f
            val commentW = contentW - rowNumW - subjectW - term1W - term2W
            val tableHeaderH = 26f

            fun drawTableHeader() {
                canvas.drawRect(margin, y, margin + contentW, y + tableHeaderH, headerBgPaint)
                canvas.drawRect(margin, y, margin + contentW, y + tableHeaderH, borderPaint)

                val xRowNumLeft = margin + contentW - rowNumW
                val xSubjLeft = xRowNumLeft - subjectW
                val xTerm1Left = xSubjLeft - term1W
                val xTerm2Left = xTerm1Left - term2W

                canvas.drawLine(xRowNumLeft, y, xRowNumLeft, y + tableHeaderH, borderPaint)
                canvas.drawLine(xSubjLeft, y, xSubjLeft, y + tableHeaderH, borderPaint)
                canvas.drawLine(xTerm1Left, y, xTerm1Left, y + tableHeaderH, borderPaint)
                canvas.drawLine(xTerm2Left, y, xTerm2Left, y + tableHeaderH, borderPaint)

                drawRtlTextBox("ردیف", boldCellPaint, xRowNumLeft + 2f, y + 6f, rowNumW - 4f, Layout.Alignment.ALIGN_CENTER)
                drawRtlTextBox("نام درس", boldCellPaint, xSubjLeft + 4f, y + 6f, subjectW - 8f, Layout.Alignment.ALIGN_CENTER)
                drawRtlTextBox("نوبت اول", boldCellPaint, xTerm1Left + 2f, y + 6f, term1W - 4f, Layout.Alignment.ALIGN_CENTER)
                drawRtlTextBox("نوبت دوم", boldCellPaint, xTerm2Left + 2f, y + 6f, term2W - 4f, Layout.Alignment.ALIGN_CENTER)
                drawRtlTextBox("توصیه و شرح پیشرفت معلم", boldCellPaint, margin + 4f, y + 6f, commentW - 8f, Layout.Alignment.ALIGN_CENTER)
                y += tableHeaderH
            }

            drawTableHeader()

            val rowsToRender = if (data.iranianSubjectRows.isNotEmpty()) {
                data.iranianSubjectRows
            } else {
                data.subjectRows.map {
                    ir.moalemyar.app.data.local.IranianReportCardSubjectRow(
                        subject = it.subject,
                        term1Level = if (termTitle == "نوبت اول") it.finalLevel else "",
                        term2Level = if (termTitle == "نوبت دوم") it.finalLevel else "",
                        evalCount = it.evalCount,
                        teacherComment = it.lastFeedback
                    )
                }
            }

            rowsToRender.forEachIndexed { idx, row ->
                val commentStr = row.teacherComment.ifBlank { "—" }.toPersianDigits()
                val commentLayout = StaticLayout.Builder.obtain(
                    commentStr, 0, commentStr.length, bodyPaint, (commentW - 10f).toInt().coerceAtLeast(24)
                )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                    .build()
                val rowH = maxOf(24f, commentLayout.height + 10f)

                if (y + rowH > pageHeight - margin - 130f) {
                    doc.finishPage(page)
                    globalPageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, globalPageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    drawFrame()
                    y = margin + 4f
                    drawTableHeader()
                }

                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, margin + contentW, y + rowH, altRowBgPaint)
                }
                canvas.drawRect(margin, y, margin + contentW, y + rowH, borderPaint)

                val xRowNumLeft = margin + contentW - rowNumW
                val xSubjLeft = xRowNumLeft - subjectW
                val xTerm1Left = xSubjLeft - term1W
                val xTerm2Left = xTerm1Left - term2W

                canvas.drawLine(xRowNumLeft, y, xRowNumLeft, y + rowH, borderPaint)
                canvas.drawLine(xSubjLeft, y, xSubjLeft, y + rowH, borderPaint)
                canvas.drawLine(xTerm1Left, y, xTerm1Left, y + rowH, borderPaint)
                canvas.drawLine(xTerm2Left, y, xTerm2Left, y + rowH, borderPaint)

                drawRtlTextBox((idx + 1).toPersianDigits(), bodyPaint, xRowNumLeft + 2f, y + 5f, rowNumW - 4f, Layout.Alignment.ALIGN_CENTER)
                drawRtlTextBox(row.subject, boldCellPaint, xSubjLeft + 4f, y + 5f, subjectW - 8f)
                drawRtlTextBox(row.term1Level.ifBlank { "—" }, bodyPaint, xTerm1Left + 2f, y + 5f, term1W - 4f, Layout.Alignment.ALIGN_CENTER)
                drawRtlTextBox(row.term2Level.ifBlank { "—" }, bodyPaint, xTerm2Left + 2f, y + 5f, term2W - 4f, Layout.Alignment.ALIGN_CENTER)

                canvas.save()
                canvas.translate(margin + 5f, y + 5f)
                commentLayout.draw(canvas)
                canvas.restore()

                y += rowH
            }

            y += 10f
            if (y + 165f > pageHeight - margin) {
                doc.finishPage(page)
                globalPageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, globalPageNum).create())
                canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                drawFrame()
                y = margin + 6f
            }

            // ۴. ارزشیابی تربیتی و حضوروغیاب
            val behaviorText = buildString {
                append("ارزشیابی تربیتی و انضباطی:  انضباط: ${data.termRemarks.disciplineLevel}  |  همکاری: ${data.termRemarks.cooperationLevel}  |  بهداشت و نظم: ${data.termRemarks.hygieneLevel}")
                if (branding.reportCardShowAttendance) {
                    appendLine()
                    val wpmText = data.readingWpmLatest?.let { "  |  روان‌خوانی: ${it.toPersianDigits()} کلمه/دقیقه" } ?: ""
                    append("حضور و غیاب:  حاضر ${data.presentCount.toPersianDigits()}  •  غیبت ${data.absentCount.toPersianDigits()}  •  تأخیر ${data.lateCount.toPersianDigits()}  •  موجه ${data.excusedCount.toPersianDigits()}  •  ستاره‌ها ${data.starCount.toPersianDigits()}$wpmText")
                }
            }
            val behaviorBoxH = if (branding.reportCardShowAttendance) 56f else 34f
            canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, headerBgPaint)
            canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, borderPaint)
            drawRtlTextBox(behaviorText, bodyPaint, margin + 8f, y + 8f, contentW - 16f)
            y += behaviorBoxH + 8f

            // ۵. نظر کلی آموزگار
            val generalComment = data.termRemarks.generalComment.ifBlank { data.student.notes }.ifBlank { "—" }
            val commentBoxText = "نظر و توصیه کلی آموزگار برای والدین: $generalComment"
            val commentBoxH = maxOf(46f, drawRtlTextBox(commentBoxText, bodyPaint, margin + 8f, y + 6f, contentW - 16f) + 14f)
            canvas.drawRect(margin, y, margin + contentW, y + commentBoxH, borderPaint)
            y += commentBoxH + 14f

            // ۶. امضاها (قابل شخصی‌سازی)
            val sigLabels = buildList {
                add(branding.teacherSignLabel.ifBlank { "امضای آموزگار" })
                if (branding.showPrincipalSign) add(branding.principalSignLabel.ifBlank { "مهر و امضای مدیر" })
                if (branding.showParentSign) add(branding.parentSignLabel.ifBlank { "رؤیت و امضای ولی" })
            }
            val sigColW = contentW / sigLabels.size.coerceAtLeast(1)
            sigLabels.forEachIndexed { i, lbl ->
                val colLeft = margin + contentW - sigColW * (i + 1)
                val isTeacherCol = i == 0
                if (isTeacherCol && sigBitmap != null) {
                    val maxW = 86f
                    val maxH = 32f
                    val ratio = minOf(maxW / sigBitmap.width.coerceAtLeast(1), maxH / sigBitmap.height.coerceAtLeast(1))
                    val dw = sigBitmap.width * ratio
                    val dh = sigBitmap.height * ratio
                    val sx = colLeft + (sigColW - dw) / 2f
                    val sy = y + 2f
                    canvas.drawBitmap(sigBitmap, null, RectF(sx, sy, sx + dw, sy + dh), null)
                }
                val textY = if (sigBitmap != null) y + 36f else y
                val subLine = if (isTeacherCol && effTeacherName.isNotBlank()) effTeacherName else "...................."
                drawRtlTextBox("$lbl:\n$subLine", subtitlePaint, colLeft + 4f, textY, sigColW - 8f, Layout.Alignment.ALIGN_CENTER)
            }

            doc.finishPage(page)
            globalPageNum++
        }

        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره کارنامه‌های کلاسی PDF انجام نشد.")
        } finally {
            logoBitmap?.recycle()
            sigBitmap?.recycle()
            doc.close()
        }
    }

    fun exportCertificatePdf(
        context: Context,
        destination: Uri,
        studentName: String,
        classTitle: String,
        awardTitle: String,
        description: String,
        dateShamsi: String,
        teacherName: String,
        schoolName: String
    ) {
        val pageWidth = 842 // Landscape A4
        val pageHeight = 595
        val margin = 34f
        val contentW = pageWidth - margin * 2

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val effSchoolName = schoolName.trim().ifBlank { branding.schoolName.trim() }
        val effTeacherName = teacherName.trim().ifBlank { branding.teacherName.trim() }
        val logoBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.logoImagePath, 240)
        val sigBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.signatureImagePath, 280)

        fun resolve(text: String): String = DocumentBrandingRepository.resolvePlaceholders(
            template = text,
            studentName = studentName,
            classTitle = classTitle,
            schoolName = effSchoolName,
            teacherName = effTeacherName,
            awardTitle = awardTitle,
            dateShamsi = dateShamsi
        )

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val doc = PdfDocument()
        try {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val outerGoldPaint = Paint().apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val innerEmeraldPaint = Paint().apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#526B5E")
            textSize = 12f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 23f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val hadithPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 10.5f
            this.typeface = typeface
        }
        val leadPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 13.5f
            this.typeface = typeface
        }
        val studentNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 25f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#526B5E")
            textSize = 13f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val awardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 16f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 12.5f
            this.typeface = typeface
        }
        val poemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 12f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val sigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 11.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }

        // Decorative borders
        canvas.drawRect(margin - 10f, margin - 10f, pageWidth - margin + 10f, pageHeight - margin + 10f, outerGoldPaint)
        canvas.drawRect(margin, margin, pageWidth - margin, pageHeight - margin, innerEmeraldPaint)

        // Corner decorative accents
        val cornerLen = 22f
        canvas.drawLine(margin + 6f, margin + 6f, margin + 6f + cornerLen, margin + 6f, outerGoldPaint)
        canvas.drawLine(margin + 6f, margin + 6f, margin + 6f, margin + 6f + cornerLen, outerGoldPaint)
        canvas.drawLine(pageWidth - margin - 6f, margin + 6f, pageWidth - margin - 6f - cornerLen, margin + 6f, outerGoldPaint)
        canvas.drawLine(pageWidth - margin - 6f, margin + 6f, pageWidth - margin - 6f, margin + 6f + cornerLen, outerGoldPaint)
        canvas.drawLine(margin + 6f, pageHeight - margin - 6f, margin + 6f + cornerLen, pageHeight - margin - 6f, outerGoldPaint)
        canvas.drawLine(margin + 6f, pageHeight - margin - 6f, margin + 6f, pageHeight - margin - 6f - cornerLen, outerGoldPaint)
        canvas.drawLine(pageWidth - margin - 6f, pageHeight - margin - 6f, pageWidth - margin - 6f - cornerLen, pageHeight - margin - 6f, outerGoldPaint)
        canvas.drawLine(pageWidth - margin - 6f, pageHeight - margin - 6f, pageWidth - margin - 6f, pageHeight - margin - 6f - cornerLen, outerGoldPaint)

        // Optional school logo in top-right corner
        if (logoBitmap != null) {
            val maxW = 54f
            val maxH = 54f
            val ratio = minOf(maxW / logoBitmap.width.coerceAtLeast(1), maxH / logoBitmap.height.coerceAtLeast(1))
            val dw = logoBitmap.width * ratio
            val dh = logoBitmap.height * ratio
            val lx = pageWidth - margin - 18f - maxW + (maxW - dw) / 2f
            val ly = margin + 16f + (maxH - dh) / 2f
            canvas.drawBitmap(logoBitmap, null, RectF(lx, ly, lx + dw, ly + dh), null)
        }

        fun drawRtlTextBox(text: String, paint: TextPaint, x: Float, yPos: Float, width: Float, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): Float {
            val clean = text.toPersianDigits()
            val layout = StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.toInt().coerceAtLeast(20))
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(2f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(x, yPos)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        var y = margin + 18f
        val certBismillah = branding.certificateBismillah.trim()
        if (certBismillah.isNotBlank()) {
            drawRtlTextBox(certBismillah, bismillahPaint, margin + 16f, y, contentW - 32f, Layout.Alignment.ALIGN_CENTER)
            y += 24f
        } else {
            y += 8f
        }

        val certTitle = branding.certificateTitle.trim().ifBlank { DocumentBrandingSettings.DEFAULT_CERT_TITLE }
        drawRtlTextBox(certTitle, titlePaint, margin + 16f, y, contentW - 32f, Layout.Alignment.ALIGN_CENTER)
        y += 34f

        val certSubtitle = branding.certificateSubtitle.trim()
        if (certSubtitle.isNotBlank()) {
            drawRtlTextBox(certSubtitle, hadithPaint, margin + 16f, y, contentW - 32f, Layout.Alignment.ALIGN_CENTER)
            y += 24f
        }

        // Separator line
        val sepLinePaint = Paint().apply {
            color = accentColor
            strokeWidth = 1.2f
        }
        canvas.drawLine(pageWidth / 2f - 140f, y, pageWidth / 2f + 140f, y, sepLinePaint)
        y += 18f

        val certLead = resolve(branding.certificateLead.trim().ifBlank { DocumentBrandingSettings.DEFAULT_CERT_LEAD })
        y += drawRtlTextBox(certLead, leadPaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER) + 8f

        // Student name in large prominent font
        drawRtlTextBox(studentName, studentNamePaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
        y += 36f

        val metaLine = buildList {
            if (classTitle.isNotBlank()) add("دانش‌آموز کوشای کلاس $classTitle")
            if (effSchoolName.isNotBlank()) add("آموزشگاه $effSchoolName")
        }.joinToString("  |  ")
        if (metaLine.isNotBlank()) {
            drawRtlTextBox(metaLine.toPersianDigits(), metaPaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
            y += 26f
        }

        drawRtlTextBox("« ${resolve(awardTitle)} »", awardTitlePaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
        y += 24f

        val rawDesc = description.ifBlank { branding.certificateDefaultBody }
            .ifBlank { DocumentBrandingSettings.DEFAULT_CERT_BODY }
        val finalDesc = resolve(rawDesc)
        y += drawRtlTextBox(finalDesc, descPaint, margin + 48f, y, contentW - 96f, Layout.Alignment.ALIGN_CENTER) + 12f

        val certPoem = resolve(branding.certificatePoem.trim())
        if (certPoem.isNotBlank()) {
            drawRtlTextBox(certPoem, poemPaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
        }

        // Bottom signatures row
        val sigY = pageHeight - margin - 48f
        val showPrincipal = branding.showPrincipalSign
        val colCount = if (showPrincipal) 3 else 2
        val colW = contentW / colCount
        val teacherColLeft = margin + colW * (colCount - 1)
        if (sigBitmap != null) {
            val maxW = 92f
            val maxH = 34f
            val ratio = minOf(maxW / sigBitmap.width.coerceAtLeast(1), maxH / sigBitmap.height.coerceAtLeast(1))
            val dw = sigBitmap.width * ratio
            val dh = sigBitmap.height * ratio
            val sx = teacherColLeft + (colW - dw) / 2f
            val sy = sigY - dh + 2f
            canvas.drawBitmap(sigBitmap, null, RectF(sx, sy, sx + dw, sy + dh), null)
        }

        drawRtlTextBox("${branding.teacherSignLabel.ifBlank { "امضای آموزگار محترم" }}:\n${effTeacherName.ifBlank { "...................." }}", sigPaint, teacherColLeft, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)
        if (showPrincipal) {
            drawRtlTextBox("تاریخ صدور:\n$dateShamsi".toPersianDigits(), sigPaint, margin + colW, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)
            drawRtlTextBox("${branding.principalSignLabel.ifBlank { "مهر و امضای مدیر آموزشگاه" }}:\n....................", sigPaint, margin, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)
        } else {
            drawRtlTextBox("تاریخ صدور:\n$dateShamsi".toPersianDigits(), sigPaint, margin, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره لوح تقدیر PDF انجام نشد.")
        } finally {
            logoBitmap?.recycle()
            sigBitmap?.recycle()
            doc.close()
        }
    }

    fun buildStudentsRosterCsv(students: List<LocalStudent>): String = buildString {
        append('\uFEFF')
        append("ردیف,نام,نام خانوادگی,نام ولی,تلفن ولی,یادداشت\n")
        students.forEachIndexed { idx, s ->
            append("${(idx + 1).toPersianDigits()},\"${s.firstName}\",\"${s.lastName}\",\"${s.parentName}\",\"${s.parentPhone}\",\"${s.notes.replace("\"", "'")}\"\n")
        }
    }

    fun parseStudentsCsvLines(context: Context, uri: Uri): String {
        val raw = openUriStream(context, uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        return raw.trimStart('\uFEFF')
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filterIndexed { index, line ->
                val lower = line.lowercase()
                !(index == 0 && (lower.contains("نام") || lower.contains("first") || lower.contains("ردیف")))
            }
            .mapNotNull { line ->
                val cols = line.split(',', '،', ';', '\t')
                    .map { it.trim().trim('"') }
                    .filter { it.isNotBlank() }
                when {
                    cols.isEmpty() -> null
                    cols.size >= 3 && cols[0].all { ch -> ch in '0'..'9' || ch in '۰'..'۹' } ->
                        "${cols[1]} ${cols[2]}"
                    cols.size >= 2 -> "${cols[0]} ${cols[1]}"
                    else -> cols[0]
                }
            }
            .joinToString("\n")
    }
}
