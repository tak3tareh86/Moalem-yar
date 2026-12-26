package ir.moalemyar.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.EducationalTableData
import ir.moalemyar.app.data.local.FlashcardItem
import ir.moalemyar.app.data.local.PosterElementKind
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioHeaderStyle
import ir.moalemyar.app.data.local.StudioPageOrientation
import ir.moalemyar.app.data.local.StudioPageSettings
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioTextAlign
import ir.moalemyar.app.data.local.StudioTextDirection
import ir.moalemyar.app.data.local.StudioVisualTheme
import ir.moalemyar.app.data.local.TableCellData
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.cos
import kotlin.math.sin

/**
 * موتور کامل تولید، پیش‌نمایش، چاپ و اشتراک‌گذاری PDF برای تمامی بخش‌های استودیو.
 * پشتیبانی کامل از فارسی RTL، تم‌های بصری متنوع، پس‌زمینه دلخواه (تصویر یا PDF)،
 * A4/A3/سفارشی، عمودی/افقی، حاشیه‌ها، امتیاز سؤال، چرخش تصویر، هم‌ترازی دقیق پشت‌ورو فلش‌کارت،
 * نسخه دانش‌آموز و نسخه معلم.
 */
object StudioPdfExporter {

    fun sanitizeFileName(raw: String, fallback: String = "studio_doc"): String =
        raw.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.', ' ')
            .ifBlank { fallback }
            .take(48)

    fun createPreviewFile(
        context: Context,
        project: StudioProjectRecord,
        version: StudioExportVersion = StudioExportVersion.STUDENT
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { old ->
            if (old.name.startsWith("studio_preview_") && System.currentTimeMillis() - old.lastModified() > 6 * 3600 * 1000L) {
                runCatching { old.delete() }
            }
        }
        val file = File.createTempFile("studio_preview_", ".pdf", dir)
        try {
            exportProjectPdf(
                context = context,
                destination = null,
                project = project,
                version = version,
                outputStream = FileOutputStream(file)
            )
            return file
        } catch (err: Throwable) {
            file.delete()
            throw err
        }
    }

    fun exportToShareCacheFile(
        context: Context,
        project: StudioProjectRecord,
        version: StudioExportVersion
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeBase = sanitizeFileName(project.title).take(36)
        val suffix = if (version == StudioExportVersion.TEACHER) "teacher" else "student"
        val file = File(dir, "moalemyar_studio_${safeBase}_$suffix.pdf")
        exportProjectPdf(
            context = context,
            destination = null,
            project = project,
            version = version,
            outputStream = FileOutputStream(file)
        )
        return file
    }

    fun renderPreviewPage(file: File, pageIndex: Int, targetWidth: Int = 1080): Pair<Bitmap, Int> =
        TeacherPdfAndShareUtils.renderExamPreviewPage(file, pageIndex, targetWidth)

    fun printProjectPdf(
        context: Context,
        file: File,
        jobTitle: String,
        pageSettings: StudioPageSettings = StudioPageSettings()
    ) {
        val (wPt, hPt) = pageSettings.resolvedDimensionsPt()
        printProjectPdf(context, file, jobTitle, wPt, hPt)
    }

    fun printProjectPdf(
        context: Context,
        file: File,
        jobTitle: String,
        pageWidthPt: Int,
        pageHeightPt: Int
    ) {
        TeacherPdfAndShareUtils.printExamPdf(
            context = context,
            pdfFile = file,
            jobName = jobTitle.ifBlank { "خروجی استودیو معلم‌یار" },
            pageWidthPt = pageWidthPt,
            pageHeightPt = pageHeightPt
        )
    }

    fun shareProjectPdf(context: Context, file: File, subject: String) {
        CalendarPdfAndCsvExporter.shareCachePdfFile(context, file, subject)
    }

    fun exportProjectPdf(
        context: Context,
        destination: Uri?,
        project: StudioProjectRecord,
        version: StudioExportVersion = StudioExportVersion.STUDENT,
        outputStream: OutputStream? = null
    ) {
        val includeAnswers = version == StudioExportVersion.TEACHER
        val ps = project.pageSettings
        val theme = ps.visualTheme
        val (pageWidth, pageHeight) = ps.resolvedDimensionsPt()
        val fontScale = ps.fontScale.coerceIn(0.8f, 1.4f)
        val mTop = ps.marginTopPt.coerceIn(16f, 110f)
        val mBottom = ps.marginBottomPt.coerceIn(22f, 110f)
        val mStart = ps.marginStartPt.coerceIn(16f, 110f)
        val mEnd = ps.marginEndPt.coerceIn(16f, 110f)
        val contentLeft = mEnd // در PDF چپ و راست فیزیکی صفحه
        val contentRight = (pageWidth - mStart).coerceAtLeast(contentLeft + 120f)
        val contentWidth = (contentRight - contentLeft).coerceAtLeast(120f)
        val footerLineY = pageHeight - mBottom + 10f
        val contentBottom = (footerLineY - 8f).coerceAtLeast(mTop + 120f)

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface
        val italicTypeface = runCatching { Typeface.create(typeface, Typeface.ITALIC) }.getOrNull() ?: typeface
        val boldItalicTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD_ITALIC) }.getOrNull() ?: boldTypeface

        val grayFilter = if (ps.grayscale) {
            ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        } else null

        fun tp(colorHex: String, sizeSp: Float, bold: Boolean = false, italic: Boolean = false): TextPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = parseColorSafe(colorHex, Color.BLACK)
                textSize = sizeSp * fontScale
                this.typeface = when {
                    bold && italic -> boldItalicTypeface
                    bold -> boldTypeface
                    italic -> italicTypeface
                    else -> typeface
                }
                if (grayFilter != null) colorFilter = grayFilter
            }

        fun paintStroke(colorHex: String, width: Float, dashed: Boolean = false, alpha: Int = 255): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = parseColorSafe(colorHex, Color.DKGRAY)
                this.alpha = alpha.coerceIn(0, 255)
                style = Paint.Style.STROKE
                strokeWidth = width
                if (dashed) pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
                if (grayFilter != null) colorFilter = grayFilter
            }

        fun paintFill(colorHex: String, alpha: Int = 255): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = parseColorSafe(colorHex, Color.WHITE)
                this.alpha = alpha.coerceIn(0, 255)
                style = Paint.Style.FILL
                if (grayFilter != null) colorFilter = grayFilter
            }

        val titlePaint = tp(theme.primaryHex, 14.5f, bold = true)
        val subtitlePaint = tp(theme.secondaryHex, 9.6f)
        val metaPaint = tp("#24362E", 8.6f)
        val metaBoldPaint = tp(theme.primaryHex, 8.8f, bold = true)
        val sectionHeaderPaint = tp(theme.primaryHex, 11.2f, bold = true)
        val bodyPaint = tp("#18211D", 10.2f)
        val answerPaint = tp(theme.primaryHex, 9.6f, bold = true)
        val pointsBadgePaint = tp("#FFFFFF", 8.2f, bold = true)
        val mutedPaint = tp(theme.secondaryHex, 8.8f)
        val footerPaint = tp("#475B53", 8.2f)

        val outerBorderPaint = paintStroke(theme.primaryHex, 1.2f)
        val innerBorderPaint = paintStroke(theme.borderHex, 0.7f)
        val cardBorderPaint = paintStroke(theme.borderHex, 0.85f)
        val accentLinePaint = paintStroke(theme.accentHex, 1.4f)
        val dashedLinePaint = paintStroke(theme.secondaryHex, 0.8f, dashed = true, alpha = 190)
        val headerBgPaint = paintFill(theme.headerBgHex)
        val cardBgPaint = paintFill(theme.cardBgHex)
        val answerBgPaint = paintFill(theme.answerBgHex)
        val calloutBgPaint = paintFill(theme.calloutBgHex)
        val accentFillPaint = paintFill(theme.accentHex)
        val primaryFillPaint = paintFill(theme.primaryHex)
        val patternStrokePaint = paintStroke(theme.borderHex, 0.5f, alpha = 75)
        val patternFillPaint = paintFill(theme.accentHex, alpha = 68)
        val patternDotPaint = paintFill(theme.borderHex, alpha = 85)

        fun makeLayout(
            text: String,
            paint: TextPaint,
            width: Int,
            align: StudioTextAlign = StudioTextAlign.RIGHT,
            direction: StudioTextDirection = StudioTextDirection.RTL
        ): StaticLayout {
            val clean = text.toPersianDigits()
            val layoutAlign = when (align) {
                StudioTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                StudioTextAlign.LEFT -> if (direction == StudioTextDirection.LTR) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_OPPOSITE
                StudioTextAlign.RIGHT -> if (direction == StudioTextDirection.LTR) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
            }
            val dirHeuristic = when (direction) {
                StudioTextDirection.LTR -> TextDirectionHeuristics.LTR
                StudioTextDirection.RTL -> TextDirectionHeuristics.RTL
                StudioTextDirection.AUTO -> TextDirectionHeuristics.FIRSTSTRONG_RTL
            }
            return StaticLayout.Builder.obtain(clean, 0, clean.length, paint, width.coerceAtLeast(16))
                .setAlignment(layoutAlign)
                .setTextDirection(dirHeuristic)
                .setLineSpacing(2.5f, 1.15f)
                .build()
        }

        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (grayFilter != null) colorFilter = grayFilter
        }
        val bgBitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (ps.backgroundAssetOpacity.coerceIn(0.05f, 1f) * 255f).toInt()
            if (grayFilter != null) colorFilter = grayFilter
        }

        // برای جلوگیری از بازگشایی چندباره تصاویر در دو پاس، مسیرهای آماده را اینجا نگه می‌داریم
        val decodedBitmaps = mutableMapOf<String, Bitmap?>()
        fun getBitmap(path: String): Bitmap? {
            if (path.isBlank()) return null
            return decodedBitmaps.getOrPut(path) {
                if (path.endsWith(".pdf", ignoreCase = true)) {
                    StudioAssetsManager.renderPdfPageToBitmap(context, path, pageIndex = 0, maxSidePx = 1400)
                } else {
                    StudioAssetsManager.loadAssetBitmap(context, path, maxSidePx = 1280)
                }
            }
        }

        fun drawPaperPattern(c: Canvas) {
            if (theme == StudioVisualTheme.MINIMAL_PRINT || theme.pattern == "none") return
            val left = 22f
            val top = 22f
            val right = pageWidth - 22f
            val bottom = pageHeight - 22f
            when (theme.pattern) {
                "dots" -> {
                    var gx = left + 8f
                    while (gx < right - 4f) {
                        var gy = top + 8f
                        while (gy < bottom - 4f) {
                            c.drawCircle(gx, gy, 1.0f, patternDotPaint)
                            gy += 20f
                        }
                        gx += 20f
                    }
                }
                "grid" -> {
                    var gx = left
                    while (gx <= right) {
                        c.drawLine(gx, top, gx, bottom, patternStrokePaint)
                        gx += 22f
                    }
                    var gy = top
                    while (gy <= bottom) {
                        c.drawLine(left, gy, right, gy, patternStrokePaint)
                        gy += 22f
                    }
                }
                "lined" -> {
                    var gy = top + 24f
                    while (gy < bottom - 8f) {
                        c.drawLine(left + 6f, gy, right - 6f, gy, patternStrokePaint)
                        gy += 24f
                    }
                }
                "stars" -> {
                    val corners = listOf(
                        left + 12f to top + 12f,
                        right - 12f to top + 12f,
                        left + 12f to bottom - 12f,
                        right - 12f to bottom - 12f,
                        left + 32f to top + 16f,
                        right - 32f to top + 16f
                    )
                    corners.forEachIndexed { idx, (cx, cy) ->
                        drawMiniStar(c, cx, cy, if (idx < 4) 6f else 4f, patternFillPaint)
                    }
                }
            }
        }

        fun drawCustomBackground(c: Canvas) {
            if (ps.backgroundAssetPath.isBlank()) return
            val bg = getBitmap(ps.backgroundAssetPath) ?: return
            val bw = bg.width.coerceAtLeast(1).toFloat()
            val bh = bg.height.coerceAtLeast(1).toFloat()
            when (ps.backgroundAssetMode) {
                "full_page" -> {
                    val dst = RectF(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat())
                    c.drawBitmap(bg, null, dst, bgBitmapPaint)
                }
                "letterhead" -> {
                    val targetW = pageWidth.toFloat()
                    val scale = targetW / bw
                    val targetH = (bh * scale).coerceAtMost(pageHeight * 0.24f)
                    val dst = RectF(0f, 0f, targetW, targetH)
                    c.drawBitmap(bg, null, dst, bgBitmapPaint)
                }
                else -> { // watermark centered
                    val maxW = pageWidth * 0.78f
                    val maxH = pageHeight * 0.78f
                    val scale = minOf(maxW / bw, maxH / bh)
                    val dw = bw * scale
                    val dh = bh * scale
                    val left = (pageWidth - dw) / 2f
                    val top = (pageHeight - dh) / 2f
                    c.drawBitmap(bg, null, RectF(left, top, left + dw, top + dh), bgBitmapPaint)
                }
            }
        }

        fun runPass(doc: PdfDocument?, dryRun: Boolean, totalPagesKnown: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNum = 0
            var y = mTop

            fun finishPage() {
                if (!dryRun && page != null) {
                    doc?.finishPage(page!!)
                    page = null
                    canvas = null
                }
            }

            fun drawLayout(l: StaticLayout, x: Float, top: Float) {
                if (dryRun || canvas == null) return
                canvas!!.save()
                canvas!!.translate(x, top)
                l.draw(canvas!!)
                canvas!!.restore()
            }

            fun startNewPage(drawStandardDecor: Boolean = true) {
                finishPage()
                pageNum++
                if (!dryRun && doc != null) {
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page!!.canvas
                    canvas!!.drawColor(Color.WHITE)

                    if (drawStandardDecor) {
                        drawPaperPattern(canvas!!)
                        drawCustomBackground(canvas!!)
                        if (ps.showBorderFrame) {
                            canvas!!.drawRoundRect(14f, 14f, pageWidth - 14f, pageHeight - 14f, 6f, 6f, outerBorderPaint)
                            canvas!!.drawRoundRect(18f, 18f, pageWidth - 18f, pageHeight - 18f, 4f, 4f, innerBorderPaint)
                        }
                        val resolvedFooterText = if (ps.showFooter) {
                            ps.footerText.ifBlank {
                                project.metadata.footerNote.ifBlank {
                                    if (ps.showAppBrandingInFooter) {
                                        "معلم‌یار • ${project.metadata.title.ifBlank { project.title }}"
                                    } else ""
                                }
                            }
                        } else ""
                        if (ps.showPageNumbers || resolvedFooterText.isNotBlank()) {
                            canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, accentLinePaint)
                            if (ps.showPageNumbers) {
                                val pgLabel = "صفحه $pageNum از ${totalPagesKnown.coerceAtLeast(pageNum)}".toPersianDigits()
                                val l = makeLayout(pgLabel, footerPaint, (contentWidth * 0.34f).toInt(), StudioTextAlign.LEFT)
                                drawLayout(l, contentLeft, footerLineY + 5f)
                            }
                            if (resolvedFooterText.isNotBlank()) {
                                val r = makeLayout(resolvedFooterText, footerPaint, (contentWidth * 0.64f).toInt(), StudioTextAlign.RIGHT)
                                drawLayout(r, contentRight - (contentWidth * 0.64f), footerLineY + 5f)
                            }
                        }
                    }
                }
                y = mTop
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > contentBottom && y > mTop + 20f) {
                    startNewPage()
                }
            }

            fun drawDocumentHeader() {
                if (!ps.showHeader) return
                val resolvedStyle = ps.headerStyle.resolveFor(project.category)
                if (resolvedStyle == StudioHeaderStyle.NONE) return

                val meta = project.metadata
                val effectiveTitle = meta.title.ifBlank { project.title }
                val badge = ps.headerText.ifBlank { project.category.persianTitle } +
                    if (includeAnswers) " (نسخه معلم)" else ""
                val schoolClean = meta.schoolName.trim()
                val subText = listOfNotNull(
                    meta.subtitle.takeIf { it.isNotBlank() },
                    meta.topic.takeIf { it.isNotBlank() }?.let { "موضوع: $it" }
                ).joinToString(" • ")
                val metaRows = buildList {
                    if (meta.grade.isNotBlank()) add("پایه: ${meta.grade}")
                    if (meta.className.isNotBlank()) add("کلاس: ${meta.className}")
                    if (meta.subject.isNotBlank()) add("درس: ${meta.subject}")
                    if (meta.dateShamsi.isNotBlank()) add("تاریخ: ${meta.dateShamsi}")
                    if (meta.teacherName.isNotBlank()) add("آموزگار: ${meta.teacherName}")
                }

                fun drawStudentRowIfEnabled() {
                    if (!(meta.includeStudentNameField || meta.includeStudentNumberField)) return
                    val rowStr = buildList {
                        if (meta.includeStudentNameField) add("نام و نام خانوادگی دانش‌آموز: ..................................................")
                        if (meta.includeStudentNumberField) add("شماره کلاسی: ............")
                    }.joinToString("     ")
                    val stuL = makeLayout(rowStr, metaBoldPaint, (contentWidth - 14f).toInt(), StudioTextAlign.RIGHT)
                    val stuH = stuL.height + 10f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + stuH, 4f, 4f, cardBgPaint)
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + stuH, 4f, 4f, cardBorderPaint)
                    }
                    drawLayout(stuL, contentLeft + 7f, y + 5f)
                    y += stuH + 6f
                }

                fun drawNoteBoxIfPresent() {
                    if (meta.objective.isBlank() && meta.instructions.isBlank()) return
                    val note = buildList {
                        if (meta.objective.isNotBlank()) add("هدف آموزشی: ${meta.objective}")
                        if (meta.instructions.isNotBlank()) add("توضیح و راهنما: ${meta.instructions}")
                    }.joinToString("\n")
                    val nl = makeLayout(note, mutedPaint, (contentWidth - 14f).toInt(), StudioTextAlign.RIGHT)
                    val nh = nl.height + 10f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + nh, 4f, 4f, calloutBgPaint)
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + nh, 4f, 4f, cardBorderPaint)
                    }
                    drawLayout(nl, contentLeft + 7f, y + 5f)
                    y += nh + 6f
                }

                when (resolvedStyle) {
                    StudioHeaderStyle.MINIMAL_TITLE -> {
                        val titleL = makeLayout(effectiveTitle, titlePaint, contentWidth.toInt(), StudioTextAlign.CENTER)
                        drawLayout(titleL, contentLeft, y)
                        y += titleL.height + 3f
                        if (subText.isNotBlank()) {
                            val subL = makeLayout(subText, subtitlePaint, contentWidth.toInt(), StudioTextAlign.CENTER)
                            drawLayout(subL, contentLeft, y)
                            y += subL.height + 4f
                        }
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + 2.5f, 1.5f, 1.5f, accentFillPaint)
                        }
                        y += 8f
                        drawStudentRowIfEnabled()
                    }

                    StudioHeaderStyle.TABLE_COMPACT -> {
                        val rightW = contentWidth * 0.58f
                        val leftW = contentWidth - rightW
                        val titleL = makeLayout(effectiveTitle, sectionHeaderPaint, (rightW - 10f).toInt(), StudioTextAlign.RIGHT)
                        val infoParts = buildList {
                            if (schoolClean.isNotBlank()) add(schoolClean)
                            if (meta.grade.isNotBlank()) add("پایه ${meta.grade}")
                            if (meta.className.isNotBlank()) add("کلاس ${meta.className}")
                            if (meta.dateShamsi.isNotBlank()) add(meta.dateShamsi)
                        }.joinToString(" • ")
                        val infoL = if (infoParts.isNotBlank()) makeLayout(infoParts, metaPaint, (leftW - 10f).toInt(), StudioTextAlign.LEFT) else null
                        val boxH = maxOf(titleL.height.toFloat(), infoL?.height?.toFloat() ?: 0f, 24f) + 12f
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + boxH, 5f, 5f, headerBgPaint)
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + boxH, 5f, 5f, cardBorderPaint)
                            canvas!!.drawRoundRect(contentRight - 4f, y + 3f, contentRight - 1f, y + boxH - 3f, 2f, 2f, accentFillPaint)
                        }
                        drawLayout(titleL, contentLeft + leftW + 4f, y + (boxH - titleL.height) / 2f)
                        infoL?.let { drawLayout(it, contentLeft + 6f, y + (boxH - it.height) / 2f) }
                        y += boxH + 8f
                        if (meta.includeStudentNameField) drawStudentRowIfEnabled()
                    }

                    StudioHeaderStyle.ACTIVITY_CARD -> {
                        val badgeL = makeLayout(badge, metaBoldPaint, (contentWidth - 20f).toInt(), StudioTextAlign.RIGHT)
                        val titleL = makeLayout(effectiveTitle, titlePaint, (contentWidth - 20f).toInt(), StudioTextAlign.RIGHT)
                        val subL = if (subText.isNotBlank()) makeLayout(subText, subtitlePaint, (contentWidth - 20f).toInt(), StudioTextAlign.RIGHT) else null
                        val metaLine = metaRows.joinToString("  •  ")
                        val metaLineL = if (metaLine.isNotBlank()) makeLayout(metaLine, metaPaint, (contentWidth - 20f).toInt(), StudioTextAlign.RIGHT) else null
                        val boxH = badgeL.height + titleL.height + (subL?.height?.plus(3f) ?: 0f) + (metaLineL?.height?.plus(4f) ?: 0f) + 20f
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + boxH, 8f, 8f, headerBgPaint)
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + boxH, 8f, 8f, outerBorderPaint)
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + 4.5f, 3f, 3f, accentFillPaint)
                        }
                        var cy = y + 9f
                        drawLayout(badgeL, contentLeft + 10f, cy); cy += badgeL.height + 2f
                        drawLayout(titleL, contentLeft + 10f, cy); cy += titleL.height + 3f
                        subL?.let { drawLayout(it, contentLeft + 10f, cy); cy += it.height + 3f }
                        metaLineL?.let { drawLayout(it, contentLeft + 10f, cy) }
                        y += boxH + 10f
                    }

                    StudioHeaderStyle.LITERACY_COMPACT -> {
                        if (ps.showBismillah) {
                            val bismillah = makeLayout("باسمه تعالی", metaBoldPaint, contentWidth.toInt(), StudioTextAlign.CENTER)
                            drawLayout(bismillah, contentLeft, y)
                            y += bismillah.height + 3f
                        }
                        val rightW = contentWidth * 0.62f
                        val leftW = contentWidth - rightW
                        val titleL = makeLayout(effectiveTitle, titlePaint, (rightW - 14f).toInt(), StudioTextAlign.RIGHT)
                        val badgeLine = listOfNotNull(
                            badge.takeIf { it.isNotBlank() },
                            schoolClean.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        val badgeL = makeLayout(badgeLine, metaPaint, (rightW - 14f).toInt(), StudioTextAlign.RIGHT)
                        val rightH = titleL.height + badgeL.height + 16f
                        val compactMeta = buildList {
                            if (meta.grade.isNotBlank()) add("پایه: ${meta.grade}")
                            if (meta.className.isNotBlank()) add("کلاس: ${meta.className}")
                            if (meta.dateShamsi.isNotBlank()) add("تاریخ: ${meta.dateShamsi}")
                        }
                        val metaLs = compactMeta.map { makeLayout(it, metaPaint, (leftW - 12f).toInt(), StudioTextAlign.LEFT) }
                        val leftH = metaLs.sumOf { it.height.toDouble() + 2.0 }.toFloat() + 12f
                        val boxH = maxOf(rightH, leftH, 42f)
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + boxH, 6f, 6f, headerBgPaint)
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + boxH, 6f, 6f, cardBorderPaint)
                            canvas!!.drawRoundRect(contentLeft, y, contentRight, y + 3f, 2f, 2f, accentFillPaint)
                        }
                        val ry = y + (boxH - (titleL.height + 2f + badgeL.height)) / 2f
                        drawLayout(titleL, contentLeft + leftW + 6f, ry)
                        drawLayout(badgeL, contentLeft + leftW + 6f, ry + titleL.height + 2f)
                        if (metaLs.isNotEmpty()) {
                            val totMetaH = metaLs.sumOf { it.height.toDouble() + 2.0 }.toFloat() - 2f
                            var ly = y + (boxH - totMetaH) / 2f
                            metaLs.forEach { ml -> drawLayout(ml, contentLeft + 6f, ly); ly += ml.height + 2f }
                        }
                        y += boxH + 6f
                        drawStudentRowIfEnabled()
                        drawNoteBoxIfPresent()
                        if (!dryRun && canvas != null) {
                            canvas!!.drawLine(contentLeft, y, contentRight, y, accentLinePaint)
                        }
                        y += 10f
                    }

                    else -> {
                        // SCHOOL_FORMAL — هیچ متن هاردکد اضافه‌ای مثل «نسخه چاپی استودیو» یا «آموزش و پرورش» چاپ نمی‌شود
                        if (ps.showBismillah) {
                            val bismillah = makeLayout("باسمه تعالی", metaBoldPaint, contentWidth.toInt(), StudioTextAlign.CENTER)
                            drawLayout(bismillah, contentLeft, y)
                            y += bismillah.height + 3f
                        }

                        val hasLeftMeta = metaRows.isNotEmpty()
                        val rightW = contentWidth * 0.27f
                        val leftW = if (hasLeftMeta) contentWidth * 0.29f else 0f
                        val centerW = contentWidth - rightW - leftW
                        val rightLeft = contentRight - rightW
                        val leftRight = contentLeft + leftW

                        val badgeL = makeLayout(badge, metaBoldPaint, (rightW - 10f).toInt(), StudioTextAlign.CENTER)
                        val schoolL = if (schoolClean.isNotBlank()) {
                            makeLayout("آموزشگاه: $schoolClean", metaPaint, (rightW - 10f).toInt(), StudioTextAlign.CENTER)
                        } else null
                        val rightH = badgeL.height + (schoolL?.height?.plus(4f) ?: 0f) + 14f

                        val titleL = makeLayout(effectiveTitle, titlePaint, (centerW - 12f).toInt(), StudioTextAlign.CENTER)
                        val subL = if (subText.isNotBlank()) makeLayout(subText, subtitlePaint, (centerW - 12f).toInt(), StudioTextAlign.CENTER) else null
                        val centerH = titleL.height + (subL?.height?.plus(3f) ?: 0f) + 16f

                        val metaLs = metaRows.map { makeLayout(it, metaPaint, (leftW - 10f).toInt().coerceAtLeast(40), StudioTextAlign.RIGHT) }
                        val leftH = if (hasLeftMeta) metaLs.sumOf { it.height.toDouble() + 2.0 }.toFloat() + 12f else 0f

                        val boxH = maxOf(rightH, centerH, leftH, 54f)
                        val boxTop = y
                        val boxBottom = boxTop + boxH
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 6f, 6f, headerBgPaint)
                            canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 6f, 6f, outerBorderPaint)
                            canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxTop + 3.5f, 2f, 2f, accentFillPaint)
                            canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, cardBorderPaint)
                            if (hasLeftMeta) {
                                canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, cardBorderPaint)
                            }
                        }
                        val rightInnerH = badgeL.height + (schoolL?.height?.plus(4f) ?: 0f)
                        val ry = boxTop + (boxH - rightInnerH) / 2f
                        drawLayout(badgeL, rightLeft + 5f, ry)
                        schoolL?.let { drawLayout(it, rightLeft + 5f, ry + badgeL.height + 4f) }

                        val cy = boxTop + (boxH - (titleL.height + (subL?.height?.plus(3f) ?: 0f))) / 2f
                        drawLayout(titleL, leftRight + 6f, cy)
                        subL?.let { drawLayout(it, leftRight + 6f, cy + titleL.height + 3f) }

                        if (hasLeftMeta) {
                            val totMetaH = metaLs.sumOf { it.height.toDouble() + 2.0 }.toFloat() - 2f
                            var ly = boxTop + (boxH - totMetaH) / 2f
                            metaLs.forEach { ml -> drawLayout(ml, contentLeft + 5f, ly); ly += ml.height + 2f }
                        }

                        y = boxBottom + 6f
                        drawStudentRowIfEnabled()
                        drawNoteBoxIfPresent()
                        if (!dryRun && canvas != null) {
                            canvas!!.drawLine(contentLeft, y, contentRight, y, accentLinePaint)
                        }
                        y += 10f
                    }
                }
            }

            fun drawSectionTitle(title: String) {
                val l = makeLayout(title, sectionHeaderPaint, (contentWidth - 20f).toInt(), StudioTextAlign.RIGHT)
                val h = l.height + 8f
                ensureSpace(h + 24f)
                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + h, 4f, 4f, headerBgPaint)
                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + h, 4f, 4f, cardBorderPaint)
                    // نوار تأکید عمودی سمت راست
                    canvas!!.drawRoundRect(contentRight - 4f, y, contentRight, y + h, 2f, 2f, primaryFillPaint)
                }
                drawLayout(l, contentLeft + 7f, y + 4f)
                y += h + 6f
            }

            fun drawTable(
                tbl: EducationalTableData,
                startYOverride: Float? = null,
                targetLeft: Float = contentLeft,
                targetWidth: Float = contentWidth,
                paginate: Boolean = true,
                maxHeight: Float? = null
            ) {
                val safeCols = tbl.cols.coerceIn(1, 12)
                val safeRows = tbl.rows.coerceIn(1, 40)
                val weights = if (tbl.columnWeights.size == safeCols) tbl.columnWeights else List(safeCols) { 1f }
                val totalW = weights.sum().coerceAtLeast(0.1f)
                val colWidths = weights.map { targetWidth * (it / totalW) }
                val savedGlobalY = y

                fun colLeft(colIdx: Int, span: Int): Float {
                    val safeSpan = span.coerceIn(1, safeCols - colIdx)
                    return if (tbl.rtlLayout) {
                        val rightOffset = (0 until colIdx).sumOf { colWidths[it].toDouble() }.toFloat()
                        val spanW = (colIdx until colIdx + safeSpan).sumOf { colWidths[it].toDouble() }.toFloat()
                        (targetLeft + targetWidth) - rightOffset - spanW
                    } else {
                        val leftOffset = (0 until colIdx).sumOf { colWidths[it].toDouble() }.toFloat()
                        targetLeft + leftOffset
                    }
                }

                fun colSpanWidth(colIdx: Int, span: Int): Float {
                    val safeSpan = span.coerceIn(1, safeCols - colIdx)
                    return (colIdx until colIdx + safeSpan).sumOf { colWidths[it].toDouble() }.toFloat()
                }

                data class BuiltCell(val row: Int, val col: Int, val cell: TableCellData, val layout: StaticLayout)

                fun buildTableMetrics(fontScale: Float): Pair<FloatArray, List<List<BuiltCell>>> {
                    val rowHeights = FloatArray(safeRows) { r ->
                        val raw = tbl.rowHeightsPt.getOrNull(r)?.coerceIn(20f, 120f) ?: 28f
                        if (maxHeight != null) (raw * fontScale).coerceAtLeast(14f) else raw
                    }
                    val occupied = Array(safeRows) { BooleanArray(safeCols) }
                    val allRows = MutableList(safeRows) { mutableListOf<BuiltCell>() }
                    val multiRowSpans = mutableListOf<BuiltCell>()

                    for (r in 0 until safeRows) {
                        for (c in 0 until safeCols) {
                            if (occupied[r][c]) continue
                            val cell = tbl.cellAt(r, c) ?: TableCellData(r, c)
                            val rSpan = cell.rowSpan.coerceIn(1, safeRows - r)
                            val cSpan = cell.colSpan.coerceIn(1, safeCols - c)
                            for (rr in r until r + rSpan) {
                                for (cc in c until c + cSpan) occupied[rr][cc] = true
                            }
                            val cw = colSpanWidth(c, cSpan)
                            val p = tp(
                                colorHex = cell.textColorHex.ifBlank { if (cell.isHeader) theme.primaryHex else "#10221E" },
                                sizeSp = (if (cell.isHeader) 9.4f else 9.0f) * fontScale,
                                bold = cell.bold || cell.isHeader
                            )
                            val padX = if (fontScale < 0.85f) 4f else 8f
                            val padY = if (fontScale < 0.85f) 5f else 10f
                            val l = makeLayout(
                                cell.text.ifBlank { " " },
                                p,
                                (cw - padX).toInt().coerceAtLeast(10),
                                cell.align,
                                if (tbl.rtlLayout) StudioTextDirection.RTL else StudioTextDirection.AUTO
                            )
                            val built = BuiltCell(r, c, cell.copy(rowSpan = rSpan, colSpan = cSpan), l)
                            allRows[r] += built
                            if (rSpan == 1) {
                                rowHeights[r] = maxOf(rowHeights[r], l.height + padY)
                            } else {
                                multiRowSpans += built
                            }
                        }
                    }

                    // Ensure spanned rows collectively hold tall multi-row cell content
                    val padY = if (fontScale < 0.85f) 5f else 10f
                    multiRowSpans.forEach { b ->
                        val start = b.row
                        val end = start + b.cell.rowSpan
                        var currentSum = 0f
                        for (rr in start until end) currentSum += rowHeights[rr]
                        val required = b.layout.height + padY
                        if (required > currentSum) {
                            val extraEach = (required - currentSum) / b.cell.rowSpan.toFloat()
                            for (rr in start until end) rowHeights[rr] += extraEach
                        }
                    }
                    return rowHeights to allRows
                }

                val captionHeightFor = { scale: Float ->
                    if (tbl.caption.isBlank()) 0f
                    else makeLayout(tbl.caption, tp(theme.primaryHex, 9.6f * scale, bold = true), targetWidth.toInt().coerceAtLeast(20), StudioTextAlign.RIGHT).height + 4f
                }

                var chosenScale = 1f
                var rowHeightsAndCells = buildTableMetrics(1f)
                if (maxHeight != null) {
                    val candidates = listOf(1f, 0.85f, 0.72f, 0.60f)
                    for (sc in candidates) {
                        val metrics = buildTableMetrics(sc)
                        val totalH = captionHeightFor(sc) + metrics.first.sum()
                        chosenScale = sc
                        rowHeightsAndCells = metrics
                        if (totalH <= maxHeight) break
                    }
                }

                val (rowHeights, rowsBuilt) = rowHeightsAndCells
                val tableTopY = startYOverride ?: y
                val shouldClip = maxHeight != null && !dryRun && canvas != null
                if (shouldClip) {
                    canvas!!.save()
                    canvas!!.clipRect(targetLeft, tableTopY, targetLeft + targetWidth, tableTopY + maxHeight!!)
                }

                if (tbl.caption.isNotBlank()) {
                    val capPaint = if (maxHeight != null) tp(theme.primaryHex, 9.6f * chosenScale, bold = true) else metaBoldPaint
                    val capL = makeLayout(tbl.caption, capPaint, targetWidth.toInt().coerceAtLeast(20), StudioTextAlign.RIGHT)
                    if (paginate) ensureSpace(capL.height + 24f)
                    val capY = if (startYOverride != null) startYOverride else y
                    drawLayout(capL, targetLeft, capY)
                    y = capY + capL.height + 4f
                } else if (startYOverride != null) {
                    y = startYOverride
                }

                val tBorder = paintStroke(tbl.borderColorHex.ifBlank { theme.borderHex }, tbl.borderWidthPt)

                for (r in 0 until safeRows) {
                    val rowCells = rowsBuilt[r]
                    val neededH = rowHeights[r]
                    // Compute tallest span starting on this row so pagination never splits a merged rowSpan cell
                    val maxSpanH = rowCells.maxOfOrNull { b ->
                        var sum = 0f
                        for (rr in r until r + b.cell.rowSpan) sum += rowHeights[rr]
                        sum
                    } ?: neededH

                    if (paginate && y + maxSpanH > contentBottom && y > mTop + 20f) {
                        startNewPage()
                    }
                    val rowTop = y
                    rowCells.forEach { b ->
                        val c = b.col
                        val cell = b.cell
                        val layout = b.layout
                        val cLeft = colLeft(c, cell.colSpan)
                        val cW = colSpanWidth(c, cell.colSpan)
                        var spanH = 0f
                        for (rr in r until r + cell.rowSpan) spanH += rowHeights[rr]
                        if (!dryRun && canvas != null) {
                            val bgHex = cell.bgColorHex.ifBlank { if (cell.isHeader) theme.headerBgHex else "" }
                            if (bgHex.isNotBlank()) {
                                canvas!!.drawRect(cLeft, rowTop, cLeft + cW, rowTop + spanH, paintFill(bgHex))
                            }
                            canvas!!.drawRect(cLeft, rowTop, cLeft + cW, rowTop + spanH, tBorder)
                        }
                        val padLeft = if (chosenScale < 0.85f) 2f else 4f
                        drawLayout(layout, cLeft + padLeft, rowTop + (spanH - layout.height) / 2f)
                    }
                    y += neededH
                }

                if (shouldClip) {
                    canvas!!.restore()
                }
                if (startYOverride != null) {
                    y = savedGlobalY
                } else {
                    y += 6f
                }
            }

            fun drawVectorMathShape(kind: String, p1: String, p2: String, xRight: Float, top: Float): Float {
                if (kind.isBlank()) return 0f
                val shapeW = 136f
                val shapeH = 74f
                val left = xRight - shapeW
                if (!dryRun && canvas != null) {
                    val stroke = paintStroke(theme.primaryHex, 1.3f)
                    val fill = paintFill(theme.headerBgHex)
                    val dimPaint = tp(theme.primaryHex, 8.5f, bold = true)
                    when (kind) {
                        "square" -> {
                            val box = RectF(left + 38f, top + 6f, left + 90f, top + 58f)
                            canvas!!.drawRect(box, fill); canvas!!.drawRect(box, stroke)
                            if (p1.isNotBlank()) {
                                val lbl = makeLayout(p1.toPersianDigits(), dimPaint, 48, StudioTextAlign.CENTER)
                                drawLayout(lbl, box.centerX() - 24f, box.bottom + 2f)
                                val lblSide = makeLayout(p1.toPersianDigits(), dimPaint, 34, StudioTextAlign.LEFT)
                                drawLayout(lblSide, box.left - 36f, box.centerY() - lblSide.height / 2f)
                            }
                        }
                        "rectangle" -> {
                            val box = RectF(left + 22f, top + 12f, left + 114f, top + 56f)
                            canvas!!.drawRect(box, fill); canvas!!.drawRect(box, stroke)
                            if (p1.isNotBlank()) {
                                val lblW = makeLayout(p1.toPersianDigits(), dimPaint, 72, StudioTextAlign.CENTER)
                                drawLayout(lblW, box.centerX() - 36f, box.bottom + 2f)
                            }
                            if (p2.isNotBlank()) {
                                val lblH = makeLayout(p2.toPersianDigits(), dimPaint, 32, StudioTextAlign.LEFT)
                                drawLayout(lblH, box.left - 34f, box.centerY() - lblH.height / 2f)
                            }
                        }
                        "triangle" -> {
                            val path = Path().apply {
                                moveTo(left + 68f, top + 6f)
                                lineTo(left + 26f, top + 58f)
                                lineTo(left + 110f, top + 58f)
                                close()
                            }
                            canvas!!.drawPath(path, fill); canvas!!.drawPath(path, stroke)
                            if (p1.isNotBlank()) {
                                val lblBase = makeLayout("قاعده: ${p1.toPersianDigits()}", dimPaint, 84, StudioTextAlign.CENTER)
                                drawLayout(lblBase, left + 26f, top + 60f)
                            }
                            if (p2.isNotBlank()) {
                                val lblAlt = makeLayout("ارتفاع: ${p2.toPersianDigits()}", dimPaint, 48, StudioTextAlign.LEFT)
                                drawLayout(lblAlt, left - 20f, top + 24f)
                            }
                        }
                        "circle" -> {
                            val cx = left + 68f; val cy = top + 34f; val rad = 26f
                            canvas!!.drawCircle(cx, cy, rad, fill)
                            canvas!!.drawCircle(cx, cy, rad, stroke)
                            if (p1.isNotBlank()) {
                                val rLinePaint = paintStroke(theme.accentHex, 1.1f, dashed = true)
                                canvas!!.drawLine(cx, cy, cx + rad, cy, rLinePaint)
                                canvas!!.drawCircle(cx, cy, 2f, paintFill(theme.primaryHex))
                                val lblR = makeLayout("شعاع: ${p1.toPersianDigits()}", dimPaint, 56, StudioTextAlign.CENTER)
                                drawLayout(lblR, cx - 28f, cy + rad + 2f)
                            }
                        }
                        "fraction_bar" -> {
                            // Supports single numerator ("2") or addition ("2+1") for dual-color bars
                            val parts = p1.split("+").mapNotNull { it.trim().toIntOrNull()?.coerceAtLeast(0) }
                            val num1 = parts.getOrElse(0) { 1 }
                            val num2 = parts.getOrElse(1) { 0 }
                            val den = p2.toIntOrNull()?.coerceIn(2, 12) ?: 4
                            val barLeft = left + 10f
                            val barW = shapeW - 20f
                            val segW = barW / den.toFloat()
                            val secondFill = paintFill(theme.primaryHex)
                            for (i in 0 until den) {
                                val r = RectF(barLeft + i * segW, top + 20f, barLeft + (i + 1) * segW, top + 50f)
                                if (i < num1) {
                                    canvas!!.drawRect(r, accentFillPaint)
                                } else if (i < num1 + num2) {
                                    canvas!!.drawRect(r, secondFill)
                                }
                                canvas!!.drawRect(r, stroke)
                            }
                        }
                        "clock" -> {
                            val cx = left + 68f; val cy = top + 36f; val rad = 31f
                            canvas!!.drawCircle(cx, cy, rad, fill)
                            canvas!!.drawCircle(cx, cy, rad, stroke)
                            val tickPaint = paintStroke(theme.primaryHex, 1.0f)
                            for (h in 0 until 12) {
                                val ang = Math.toRadians((h * 30.0) - 90.0)
                                val innerR = if (h % 3 == 0) rad - 6.5f else rad - 4f
                                canvas!!.drawLine(
                                    cx + (innerR * cos(ang)).toFloat(),
                                    cy + (innerR * sin(ang)).toFloat(),
                                    cx + ((rad - 1.5f) * cos(ang)).toFloat(),
                                    cy + ((rad - 1.5f) * sin(ang)).toFloat(),
                                    tickPaint
                                )
                            }
                            val numP = tp(theme.primaryHex, 7.2f, bold = true)
                            listOf(12 to 0, 3 to 3, 6 to 6, 9 to 9).forEach { (labelNum, slot) ->
                                val ang = Math.toRadians((slot * 30.0) - 90.0)
                                val nr = rad - 11.5f
                                val nx = cx + (nr * cos(ang)).toFloat()
                                val ny = cy + (nr * sin(ang)).toFloat()
                                val nl = makeLayout(labelNum.toPersianDigits(), numP, 18, StudioTextAlign.CENTER)
                                drawLayout(nl, nx - 9f, ny - nl.height / 2f)
                            }
                            val hr = (p1.toIntOrNull() ?: 3) % 12
                            val mn = (p2.toIntOrNull() ?: 0) % 60
                            val hAng = Math.toRadians(((hr + mn / 60.0) * 30.0) - 90.0)
                            val mAng = Math.toRadians((mn * 6.0) - 90.0)
                            val hPaint = paintStroke(theme.primaryHex, 2.0f)
                            val mPaint = paintStroke(theme.accentHex, 1.3f)
                            canvas!!.drawLine(cx, cy, cx + (13f * cos(hAng)).toFloat(), cy + (13f * sin(hAng)).toFloat(), hPaint)
                            canvas!!.drawLine(cx, cy, cx + (19f * cos(mAng)).toFloat(), cy + (19f * sin(mAng)).toFloat(), mPaint)
                            canvas!!.drawCircle(cx, cy, 2.1f, paintFill(theme.primaryHex))
                        }
                    }
                }
                return shapeH + 4f
            }

            fun drawPointsPill(pts: Float, top: Float): Float {
                if (!ps.showAnswerPoints || pts <= 0f) return 0f
                val numStr = if (pts % 1f == 0f) pts.toInt().toString() else String.format(java.util.Locale.US, "%.1f", pts).replace('.', '٫')
                val label = "$numStr امتیاز".toPersianDigits()
                val pillW = 54f
                val pillH = 16f
                if (!dryRun && canvas != null) {
                    val left = contentLeft + 6f
                    canvas!!.drawRoundRect(left, top, left + pillW, top + pillH, 8f, 8f, primaryFillPaint)
                    val pl = makeLayout(label, pointsBadgePaint, (pillW - 4f).toInt(), StudioTextAlign.CENTER)
                    drawLayout(pl, left + 2f, top + (pillH - pl.height) / 2f)
                }
                return pillW + 10f
            }

            fun drawWorksheetBlocks(blocks: List<StudioBlock>, numberOffset: Int = 0) {
                var qCounter = numberOffset
                val globalGap = ps.questionSpacingPt.coerceIn(4f, 32f)
                val qStyle = ps.questionStyle.ifBlank { "clean" }
                val cardPad = if (qStyle == "card") 9f else 0f

                blocks.forEachIndexed { bIdx, b ->
                    if (b.type == StudioBlockType.PAGE_BREAK) {
                        startNewPage()
                        return@forEachIndexed
                    }
                    if (b.type == StudioBlockType.DIVIDER) {
                        ensureSpace(16f)
                        if (!dryRun && canvas != null) {
                            canvas!!.drawLine(contentLeft, y + 6f, contentRight, y + 6f, accentLinePaint)
                        }
                        y += 14f
                        return@forEachIndexed
                    }

                    val isQuestion = b.type in setOf(
                        StudioBlockType.QUESTION, StudioBlockType.MULTIPLE_CHOICE,
                        StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER,
                        StudioBlockType.FILL_IN_BLANK, StudioBlockType.MATCHING,
                        StudioBlockType.TRUE_FALSE, StudioBlockType.MATH_EXPRESSION
                    )
                    if (isQuestion) qCounter++

                    when (b.type) {
                        StudioBlockType.HEADING -> {
                            y += (b.format.spacingBeforeDp.coerceIn(0, 24)).toFloat()
                            val p = tp(theme.primaryHex, b.format.fontSizeSp.coerceAtLeast(12f), bold = true, italic = b.format.italic)
                            val l = makeLayout(b.text, p, contentWidth.toInt(), b.format.align, b.format.direction)
                            ensureSpace(l.height + 10f)
                            drawLayout(l, contentLeft, y)
                            y += l.height + 6f
                        }

                        StudioBlockType.PARAGRAPH, StudioBlockType.INSTRUCTION_BOX -> {
                            val p = tp("#18211D", b.format.fontSizeSp, b.format.bold, b.format.italic)
                            val pad = if (b.type == StudioBlockType.INSTRUCTION_BOX) 14f else 0f
                            val l = makeLayout(b.text, p, (contentWidth - pad * 2).toInt(), b.format.align, b.format.direction)
                            val h = l.height + if (b.type == StudioBlockType.INSTRUCTION_BOX) 14f else 4f
                            ensureSpace(h)
                            if (b.type == StudioBlockType.INSTRUCTION_BOX && !dryRun && canvas != null) {
                                canvas!!.drawRoundRect(contentLeft, y, contentRight, y + h, 5f, 5f, calloutBgPaint)
                                canvas!!.drawRoundRect(contentLeft, y, contentRight, y + h, 5f, 5f, cardBorderPaint)
                            }
                            drawLayout(l, contentLeft + pad, y + if (b.type == StudioBlockType.INSTRUCTION_BOX) 7f else 0f)
                            y += h + (globalGap * 0.5f)
                        }

                        StudioBlockType.WRITING_AREA -> {
                            val linesCount = b.writingLines.coerceIn(1, 12)
                            val headerL = if (b.text.isNotBlank()) makeLayout(b.text, mutedPaint, contentWidth.toInt()) else null
                            val totH = (headerL?.height ?: 0) + linesCount * 22f + 10f
                            ensureSpace(totH)
                            headerL?.let {
                                drawLayout(it, contentLeft, y)
                                y += it.height + 6f
                            }
                            for (i in 0 until linesCount) {
                                if (!dryRun && canvas != null) {
                                    canvas!!.drawLine(contentLeft + 8f, y + 14f, contentRight - 8f, y + 14f, dashedLinePaint)
                                }
                                y += 22f
                            }
                            y += globalGap * 0.5f
                        }

                        StudioBlockType.IMAGE -> {
                            val bmp = getBitmap(b.imagePath)
                            if (bmp != null) {
                                val rot = ((b.imageRotation % 360) + 360) % 360
                                val rotatedW = if (rot == 90 || rot == 270) bmp.height else bmp.width
                                val rotatedH = if (rot == 90 || rot == 270) bmp.width else bmp.height
                                val targetW = contentWidth * b.imageWidthFraction.coerceIn(0.2f, 1f)
                                val ratio = rotatedH.toFloat() / rotatedW.coerceAtLeast(1).toFloat()
                                val targetH = (targetW * ratio).coerceAtMost(320f)
                                val drawW = if (targetH >= 320f) targetH / ratio.coerceAtLeast(0.1f) else targetW
                                val capL = if (b.text.isNotBlank()) makeLayout(b.text, mutedPaint, contentWidth.toInt(), StudioTextAlign.CENTER) else null
                                ensureSpace(targetH + (capL?.height ?: 0) + 12f)
                                if (!dryRun && canvas != null) {
                                    val drawLeft = contentLeft + (contentWidth - drawW) / 2f
                                    val cx = drawLeft + drawW / 2f
                                    val cy = y + targetH / 2f
                                    val m = Matrix().apply {
                                        postTranslate(-bmp.width / 2f, -bmp.height / 2f)
                                        if (rot != 0) postRotate(rot.toFloat())
                                        val sx = drawW / rotatedW.coerceAtLeast(1).toFloat()
                                        val sy = targetH / rotatedH.coerceAtLeast(1).toFloat()
                                        postScale(sx, sy)
                                        postTranslate(cx, cy)
                                    }
                                    canvas!!.drawBitmap(bmp, m, bitmapPaint)
                                }
                                y += targetH + 4f
                                capL?.let {
                                    drawLayout(it, contentLeft, y)
                                    y += it.height + 4f
                                }
                                y += globalGap * 0.5f
                            }
                        }

                        StudioBlockType.TABLE -> {
                            b.tableData?.let { drawTable(it) }
                            y += globalGap * 0.5f
                        }

                        else -> {
                            val showPts = ps.showAnswerPoints && b.points > 0f && isQuestion
                            val reservedLeft = if (showPts) 66f else 0f
                            val innerLeft = contentLeft + cardPad
                            val innerRight = contentRight - cardPad
                            val innerW = (innerRight - innerLeft).coerceAtLeast(80f)
                            val qPaint = tp("#10221E", b.format.fontSizeSp, b.format.bold, b.format.italic)
                            val prefix = if (isQuestion) "${qCounter.toPersianDigits()}. " else ""
                            val qText = "$prefix${b.text}"
                            val qL = makeLayout(qText, qPaint, (innerW - 8f - reservedLeft).toInt(), b.format.align, b.format.direction)

                            val letters = listOf("الف", "ب", "ج", "د", "هـ", "و")
                            val optionLayouts = if (b.type == StudioBlockType.MULTIPLE_CHOICE) {
                                b.options.mapIndexed { oIdx, opt ->
                                    val lbl = "${letters.getOrElse(oIdx) { (oIdx + 1).toPersianDigits() }}) $opt"
                                    makeLayout(lbl, bodyPaint, (innerW - 22f).toInt(), StudioTextAlign.RIGHT)
                                }
                            } else emptyList()

                            val tfLayout = if (b.type == StudioBlockType.TRUE_FALSE) {
                                makeLayout("◯ درست          ◯ نادرست", bodyPaint, (innerW - 18f).toInt(), StudioTextAlign.RIGHT)
                            } else null

                            val matchingLayouts = if (b.type == StudioBlockType.MATCHING && b.matchingPairs.isNotEmpty()) {
                                val rightItems = b.matchingPairs.map { it.first }
                                val leftRaw = b.matchingPairs.map { it.second }
                                val leftItems = if (includeAnswers) leftRaw else studioDeterministicDerange(leftRaw)
                                b.matchingPairs.indices.map { pIdx ->
                                    makeLayout("${(pIdx + 1).toPersianDigits()}. ${rightItems[pIdx]}", bodyPaint, (innerW * 0.42f).toInt()) to
                                        makeLayout("☐ ${leftItems[pIdx]}", bodyPaint, (innerW * 0.42f).toInt(), StudioTextAlign.LEFT)
                                }
                            } else emptyList()

                            val answerLayout = if (includeAnswers && (b.answerKey.isNotBlank() || b.teacherNote.isNotBlank())) {
                                val ansText = buildList {
                                    if (b.answerKey.isNotBlank()) add("پاسخ: ${b.answerKey}")
                                    if (b.teacherNote.isNotBlank()) add("نکته آموزگار: ${b.teacherNote}")
                                }.joinToString("  |  ")
                                makeLayout(ansText, answerPaint, (innerW - 18f).toInt())
                            } else null

                            val writingLineCount = when (b.type) {
                                StudioBlockType.QUESTION, StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER -> b.writingLines.coerceIn(0, 8)
                                StudioBlockType.MATH_EXPRESSION -> b.writingLines.coerceIn(0, 6)
                                else -> 0
                            }

                            var blockEstimate = (cardPad * 2f) + maxOf(qL.height.toFloat(), if (showPts) 18f else 0f) + 6f
                            if (b.shapeKind.isNotBlank()) blockEstimate += 78f
                            if (b.numberGridRows > 0 && b.numberGridCols > 0) blockEstimate += b.numberGridRows * 24f + 8f
                            blockEstimate += optionLayouts.sumOf { (it.height + 4f).toDouble() }.toFloat()
                            tfLayout?.let { blockEstimate += it.height + 6f }
                            blockEstimate += matchingLayouts.sumOf { (maxOf(it.first.height, it.second.height) + 6f).toDouble() }.toFloat()
                            blockEstimate += writingLineCount * 20f
                            answerLayout?.let { blockEstimate += it.height + 14f }

                            ensureSpace(minOf(blockEstimate, contentBottom - mTop - 20f))

                            val cardStartY = y
                            if (qStyle == "card") {
                                if (!dryRun && canvas != null) {
                                    val drawH = blockEstimate.coerceAtMost(contentBottom - cardStartY)
                                    canvas!!.drawRoundRect(contentLeft, cardStartY, contentRight, cardStartY + drawH, 6f, 6f, cardBgPaint)
                                    canvas!!.drawRoundRect(contentLeft, cardStartY, contentRight, cardStartY + drawH, 6f, 6f, cardBorderPaint)
                                }
                                y += cardPad
                            }

                            if (showPts) {
                                drawPointsPill(b.points, y + 1f)
                            }
                            drawLayout(qL, innerLeft + 4f + reservedLeft, y)
                            y += maxOf(qL.height.toFloat(), if (showPts) 18f else 0f) + 5f

                            if (b.shapeKind.isNotBlank()) {
                                val sh = drawVectorMathShape(b.shapeKind, b.shapeParam1, b.shapeParam2, innerRight - 6f, y)
                                y += sh
                            }

                            if (b.numberGridRows > 0 && b.numberGridCols > 0) {
                                val gridTable = EducationalTableData(
                                    rows = b.numberGridRows,
                                    cols = b.numberGridCols,
                                    columnWeights = List(b.numberGridCols) { 1f },
                                    rowHeightsPt = List(b.numberGridRows) { 24f },
                                    cells = buildList {
                                        for (rr in 0 until b.numberGridRows) {
                                            for (cc in 0 until b.numberGridCols) {
                                                val vIdx = rr * b.numberGridCols + cc
                                                val txt = b.numberGridValues.getOrNull(vIdx).orEmpty()
                                                add(TableCellData(rr, cc, text = txt, isHeader = rr == 0 && txt.isNotBlank()))
                                            }
                                        }
                                    }
                                )
                                drawTable(
                                    gridTable,
                                    targetLeft = innerRight - minOf(innerW, b.numberGridCols * 68f),
                                    targetWidth = minOf(innerW, b.numberGridCols * 68f),
                                    paginate = false
                                )
                            }

                            optionLayouts.forEach { ol ->
                                ensureSpace(ol.height + 6f)
                                drawLayout(ol, innerLeft + 10f, y)
                                y += ol.height + 4f
                            }
                            tfLayout?.let { tf ->
                                drawLayout(tf, innerLeft + 10f, y)
                                y += tf.height + 6f
                            }
                            matchingLayouts.forEach { (rL, lL) ->
                                val rowH = maxOf(rL.height, lL.height) + 6f
                                ensureSpace(rowH)
                                drawLayout(rL, innerRight - innerW * 0.44f, y)
                                drawLayout(lL, innerLeft + 6f, y)
                                y += rowH
                            }
                            for (li in 0 until writingLineCount) {
                                ensureSpace(20f)
                                if (!dryRun && canvas != null) {
                                    canvas!!.drawLine(innerLeft + 10f, y + 14f, innerRight - 10f, y + 14f, dashedLinePaint)
                                }
                                y += 20f
                            }

                            answerLayout?.let { al ->
                                val ah = al.height + 10f
                                ensureSpace(ah)
                                if (!dryRun && canvas != null) {
                                    canvas!!.drawRoundRect(innerLeft + 4f, y, innerRight - 4f, y + ah, 4f, 4f, answerBgPaint)
                                    canvas!!.drawRoundRect(innerLeft + 4f, y, innerRight - 4f, y + ah, 4f, 4f, cardBorderPaint)
                                }
                                drawLayout(al, innerLeft + 10f, y + 5f)
                                y += ah + 4f
                            }

                            if (qStyle == "card") {
                                y += cardPad
                            }

                            val extraAfter = (b.format.spacingAfterDp - 6).coerceAtLeast(0).toFloat()
                            val gap = globalGap + extraAfter
                            val hasNextBlock = bIdx < blocks.lastIndex && blocks[bIdx + 1].type != StudioBlockType.PAGE_BREAK
                            if (qStyle == "divider" && hasNextBlock && !dryRun && canvas != null) {
                                val lineY = y + (gap / 2f)
                                if (lineY < contentBottom) {
                                    canvas!!.drawLine(contentLeft + 12f, lineY, contentRight - 12f, lineY, cardBorderPaint)
                                }
                            }
                            y += gap
                        }
                    }
                }
            }

            fun renderReadingPayload(p: StudioPayload.ReadingPayload) {
                val r = p.reading
                drawSectionTitle(r.passageTitle.ifBlank { "متن خوانداری" })
                val metaBadge = listOfNotNull(
                    r.passageType.takeIf { it.isNotBlank() },
                    r.readingLevel.takeIf { it.isNotBlank() },
                    r.fluencyTargetWpm.takeIf { it > 0 }?.let { "هدف روان‌خوانی: ${it.toPersianDigits()} کلمه/دقیقه" }
                ).joinToString(" • ")
                if (metaBadge.isNotBlank()) {
                    val ml = makeLayout(metaBadge, mutedPaint, contentWidth.toInt())
                    drawLayout(ml, contentLeft, y)
                    y += ml.height + 6f
                }
                val rawPassage = r.passageText.ifBlank { "—" }
                val passageLines = rawPassage.lines().ifEmpty { listOf("—") }
                // Split long passage cleanly across pages instead of overflowing a single rounded box
                val availFirst = (contentBottom - y - 24f).coerceAtLeast(0f)
                val fullPassageL = makeLayout(rawPassage, bodyPaint, (contentWidth - 20f).toInt())
                val fullBoxH = fullPassageL.height + 16f
                if (fullBoxH <= availFirst || fullBoxH <= (contentBottom - mTop - 24f)) {
                    ensureSpace(minOf(fullBoxH, contentBottom - mTop - 20f))
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + fullBoxH, 5f, 5f, cardBgPaint)
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + fullBoxH, 5f, 5f, cardBorderPaint)
                    }
                    drawLayout(fullPassageL, contentLeft + 10f, y + 8f)
                    y += fullBoxH + 10f
                } else {
                    passageLines.forEach { para ->
                        val textChunk = para.ifEmpty { " " }
                        val chunkL = makeLayout(textChunk, bodyPaint, (contentWidth - 20f).toInt())
                        val ch = chunkL.height + 12f
                        ensureSpace(minOf(ch, contentBottom - mTop - 20f))
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRect(contentLeft, y, contentRight, y + ch, cardBgPaint)
                            canvas!!.drawRect(contentLeft, y, contentRight, y + ch, cardBorderPaint)
                        }
                        drawLayout(chunkL, contentLeft + 10f, y + 6f)
                        y += ch
                    }
                    y += 10f
                }

                if (r.vocabItems.isNotEmpty()) {
                    drawSectionTitle("واژگان و معنی")
                    val vocabTable = EducationalTableData(
                        rows = r.vocabItems.size + 1,
                        cols = 3,
                        columnWeights = listOf(1f, 1.8f, 1.8f),
                        rowHeightsPt = List(r.vocabItems.size + 1) { 26f },
                        cells = buildList {
                            add(TableCellData(0, 0, text = "واژه", isHeader = true))
                            add(TableCellData(0, 1, text = "معنی", isHeader = true))
                            add(TableCellData(0, 2, text = "مثال", isHeader = true))
                            r.vocabItems.forEachIndexed { idx, v ->
                                add(TableCellData(idx + 1, 0, text = v.word, bold = true))
                                add(TableCellData(idx + 1, 1, text = v.meaning))
                                add(TableCellData(idx + 1, 2, text = v.example))
                            }
                        }
                    )
                    drawTable(vocabTable)
                }

                if (r.sentenceOrderItems.isNotEmpty()) {
                    drawSectionTitle("مرتب‌سازی جمله‌ها")
                    val indexed = r.sentenceOrderItems.mapIndexed { i, s -> i to s }
                    val shown = if (includeAnswers) indexed else studioDeterministicDerange(indexed)
                    shown.forEach { (origIdx, s) ->
                        val sl = makeLayout("☐  $s", bodyPaint, (contentWidth - 16f).toInt())
                        ensureSpace(sl.height + if (includeAnswers) 20f else 8f)
                        drawLayout(sl, contentLeft + 8f, y)
                        y += sl.height + 5f
                        if (includeAnswers) {
                            val orderHint = makeLayout("ترتیب صحیح: ردیف ${(origIdx + 1).toPersianDigits()}", answerPaint, (contentWidth - 20f).toInt())
                            drawLayout(orderHint, contentLeft + 12f, y)
                            y += orderHint.height + 4f
                        }
                    }
                    y += 4f
                }

                if (r.mainIdeaPrompt.isNotBlank()) {
                    drawSectionTitle("درک پیام اصلی متن")
                    val pl = makeLayout(r.mainIdeaPrompt, bodyPaint, (contentWidth - 12f).toInt())
                    drawLayout(pl, contentLeft + 6f, y)
                    y += pl.height + 6f
                    if (r.showWritingLines) {
                        for (i in 0..1) {
                            ensureSpace(20f)
                            if (!dryRun && canvas != null) {
                                canvas!!.drawLine(contentLeft + 10f, y + 14f, contentRight - 10f, y + 14f, dashedLinePaint)
                            }
                            y += 20f
                        }
                    }
                    if (includeAnswers && r.mainIdeaAnswer.isNotBlank()) {
                        val al = makeLayout("پاسخ نمونه: ${r.mainIdeaAnswer}", answerPaint, (contentWidth - 16f).toInt())
                        ensureSpace(al.height + 10f)
                        drawLayout(al, contentLeft + 8f, y)
                        y += al.height + 6f
                    }
                }

                if (r.comprehensionQuestions.isNotEmpty()) {
                    drawSectionTitle("پرسش‌های درک مطلب")
                    drawWorksheetBlocks(r.comprehensionQuestions)
                }

                if (includeAnswers && r.teacherInstructions.isNotBlank()) {
                    drawSectionTitle("راهنمای تدریس آموزگار")
                    val tl = makeLayout(r.teacherInstructions, answerPaint, (contentWidth - 16f).toInt())
                    ensureSpace(tl.height + 10f)
                    drawLayout(tl, contentLeft + 8f, y)
                    y += tl.height + 8f
                }
            }

            fun renderDictationPayload(p: StudioPayload.DictationPayload) {
                val d = p.dictation
                val info = listOfNotNull(
                    d.lessonTitle.takeIf { it.isNotBlank() }?.let { "درس: $it" },
                    d.chapter.takeIf { it.isNotBlank() }?.let { "فصل: $it" },
                    d.difficulty.takeIf { it.isNotBlank() }?.let { "سطح: $it" }
                ).joinToString(" • ")
                if (info.isNotBlank()) {
                    val il = makeLayout(info, metaBoldPaint, contentWidth.toInt())
                    drawLayout(il, contentLeft, y)
                    y += il.height + 8f
                }

                when (d.mode) {
                    "word_list" -> {
                        val words = d.wordList.filter { it.isNotBlank() }
                        if (words.isNotEmpty()) {
                            drawSectionTitle(if (d.examHideWords && !includeAnswers) "برگه آزمون واژگان املا" else "فهرست واژگان املا")
                            val cols = 3
                            val rows = (words.size + cols - 1) / cols
                            val wordTbl = EducationalTableData(
                                rows = rows,
                                cols = cols,
                                columnWeights = List(cols) { 1f },
                                rowHeightsPt = List(rows) { if (d.examHideWords && !includeAnswers) 34f else 26f },
                                cells = buildList {
                                    for (r in 0 until rows) {
                                        for (c in 0 until cols) {
                                            val idx = r * cols + c
                                            val w = words.getOrNull(idx).orEmpty()
                                            val display = when {
                                                w.isBlank() -> ""
                                                d.examHideWords && !includeAnswers -> "${(idx + 1).toPersianDigits()}.  .................."
                                                else -> "${(idx + 1).toPersianDigits()}. $w"
                                            }
                                            add(TableCellData(r, c, text = display, bold = !d.examHideWords || includeAnswers))
                                        }
                                    }
                                }
                            )
                            drawTable(wordTbl)
                        }
                    }

                    "missing_letter" -> {
                        if (d.missingLetterItems.isNotEmpty()) {
                            drawSectionTitle("کامل کردن حروف جاافتاده")
                            d.missingLetterItems.forEachIndexed { idx, item ->
                                val text = if (includeAnswers) {
                                    "${(idx + 1).toPersianDigits()}. ${item.partialWord}   ←   پاسخ: ${item.fullWord}"
                                } else {
                                    "${(idx + 1).toPersianDigits()}. ${item.partialWord}     (................)"
                                }
                                val l = makeLayout(text, if (includeAnswers) answerPaint else bodyPaint, (contentWidth - 12f).toInt())
                                val hintL = if (item.hint.isNotBlank()) {
                                    makeLayout("راهنما: ${item.hint}", mutedPaint, (contentWidth - 24f).toInt())
                                } else null
                                ensureSpace(l.height + (hintL?.height ?: 0) + 12f)
                                drawLayout(l, contentLeft + 6f, y)
                                y += l.height + 3f
                                hintL?.let { hl ->
                                    drawLayout(hl, contentLeft + 14f, y)
                                    y += hl.height + 3f
                                }
                                y += 4f
                            }
                        }
                    }

                    "correct_word" -> {
                        if (d.correctWordItems.isNotEmpty()) {
                            drawSectionTitle("انتخاب املای درست")
                            d.correctWordItems.forEachIndexed { idx, item ->
                                val opts = item.options.filter { it.isNotBlank() }.joinToString("   |   ") { "◯ $it" }
                                val prompt = "${(idx + 1).toPersianDigits()}. ${item.prompt}   $opts"
                                val l = makeLayout(prompt, bodyPaint, (contentWidth - 12f).toInt())
                                ensureSpace(l.height + if (includeAnswers) 24f else 10f)
                                drawLayout(l, contentLeft + 6f, y)
                                y += l.height + 4f
                                if (includeAnswers && item.correctWord.isNotBlank()) {
                                    val al = makeLayout("واژه درست: ${item.correctWord}", answerPaint, (contentWidth - 16f).toInt())
                                    drawLayout(al, contentLeft + 8f, y)
                                    y += al.height + 4f
                                }
                            }
                        }
                    }

                    "classification" -> {
                        if (d.classificationGroups.isNotEmpty()) {
                            drawSectionTitle("دسته‌بندی واژگان هم‌نشانه")
                            val allWords = d.classificationGroups.flatMap { it.words }.filter { it.isNotBlank() }
                            if (!includeAnswers && allWords.isNotEmpty()) {
                                val shuffledBank = studioDeterministicDerange(allWords)
                                val bankL = makeLayout(
                                    "بانک واژگان:  " + shuffledBank.joinToString("  •  "),
                                    metaBoldPaint,
                                    (contentWidth - 20f).toInt()
                                )
                                val bankH = bankL.height + 16f
                                ensureSpace(bankH + 8f)
                                if (!dryRun && canvas != null) {
                                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + bankH, 5f, 5f, cardBgPaint)
                                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + bankH, 5f, 5f, cardBorderPaint)
                                }
                                drawLayout(bankL, contentLeft + 10f, y + 8f)
                                y += bankH + 10f
                            }
                            d.classificationGroups.forEach { g ->
                                val text = if (includeAnswers) {
                                    "${g.groupTitle}: ${g.words.joinToString(" ، ")}"
                                } else {
                                    "${g.groupTitle}: ..................................................................."
                                }
                                val l = makeLayout(text, bodyPaint, (contentWidth - 14f).toInt())
                                ensureSpace(l.height + 16f)
                                drawLayout(l, contentLeft + 7f, y)
                                y += l.height + if (includeAnswers) 6f else 12f
                            }
                        }
                    }

                    "sentence_list" -> {
                        val sents = d.sentences.filter { it.isNotBlank() }
                        if (sents.isNotEmpty()) {
                            drawSectionTitle(if (includeAnswers) "جملات املا (نسخه معلم)" else if (d.examHideWords) "آزمون جملات املا" else "بخش جمله‌سازی و رونویسی")
                            sents.forEachIndexed { idx, s ->
                                val shown = if (includeAnswers || !d.examHideWords) "${(idx + 1).toPersianDigits()}. $s" else "${(idx + 1).toPersianDigits()}."
                                val l = makeLayout(shown, bodyPaint, (contentWidth - 14f).toInt())
                                ensureSpace(l.height + if (includeAnswers) 10f else 30f)
                                drawLayout(l, contentLeft + 7f, y)
                                y += l.height + 4f
                                if (!includeAnswers) {
                                    if (!dryRun && canvas != null) {
                                        canvas!!.drawLine(contentLeft + 14f, y + 14f, contentRight - 10f, y + 14f, dashedLinePaint)
                                    }
                                    y += 22f
                                } else {
                                    y += 4f
                                }
                            }
                        }
                    }

                    "passage" -> {
                        if (d.passage.isNotBlank()) {
                            drawSectionTitle("متن املا")
                            val textShown = if (includeAnswers) d.passage else "فضای نوشتن متن املای دانش‌آموز:"
                            val pl = makeLayout(textShown, bodyPaint, (contentWidth - 14f).toInt())
                            ensureSpace(pl.height + 16f)
                            drawLayout(pl, contentLeft + 7f, y)
                            y += pl.height + 8f
                            if (!includeAnswers) {
                                val wordCount = d.passage.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                                val lineCount = (wordCount / 7).coerceIn(5, 16)
                                for (i in 0 until lineCount) {
                                    ensureSpace(22f)
                                    if (!dryRun && canvas != null) {
                                        canvas!!.drawLine(contentLeft + 8f, y + 14f, contentRight - 8f, y + 14f, dashedLinePaint)
                                    }
                                    y += 22f
                                }
                            }
                        }
                    }
                }

                if (includeAnswers && d.teacherReferenceNote.isNotBlank()) {
                    drawSectionTitle("توصیه و کلید آموزگار")
                    val nl = makeLayout(d.teacherReferenceNote, answerPaint, (contentWidth - 14f).toInt())
                    ensureSpace(nl.height + 10f)
                    drawLayout(nl, contentLeft + 7f, y)
                    y += nl.height + 6f
                }
            }

            fun renderFlashcardsPayload(p: StudioPayload.FlashcardPayload) {
                val fc = p.flashcardSet
                val cards = fc.cards
                if (cards.isEmpty()) return

                val effectiveMode = when {
                    ps.flashcardPrintMode == "foldable" -> "foldable"
                    !fc.includeFrontAndBackInPdf || ps.flashcardPrintMode == "single" -> "single"
                    else -> "duplex"
                }

                fun fitCardTextLayout(
                    text: String,
                    colorHex: String,
                    maxW: Float,
                    maxH: Float,
                    maxSp: Float = 11.8f,
                    minSp: Float = 6.8f,
                    bold: Boolean = true
                ): StaticLayout {
                    val safeW = maxW.toInt().coerceAtLeast(24)
                    val safeH = maxH.coerceAtLeast(18f)
                    var size = maxSp
                    var best = makeLayout(text, tp(colorHex, size, bold = bold), safeW, StudioTextAlign.CENTER)
                    while (best.height > safeH && size > minSp) {
                        size = (size - 0.6f).coerceAtLeast(minSp)
                        best = makeLayout(text, tp(colorHex, size, bold = bold), safeW, StudioTextAlign.CENTER)
                    }
                    return best
                }

                fun drawCardFaceContent(
                    item: FlashcardItem,
                    isBack: Boolean,
                    left: Float,
                    top: Float,
                    cardW: Float,
                    cardH: Float,
                    drawOuterCardBox: Boolean
                ) {
                    if (dryRun || canvas == null) return
                    val c = canvas!!
                    if (drawOuterCardBox) {
                        c.drawRoundRect(left, top, left + cardW, top + cardH, 8f, 8f, cardBgPaint)
                        c.drawRoundRect(
                            left, top, left + cardW, top + 6f, 4f, 4f,
                            if (isBack) accentFillPaint else primaryFillPaint
                        )
                        c.drawRoundRect(
                            left, top, left + cardW, top + cardH, 8f, 8f,
                            if (fc.showCutGuides) dashedLinePaint else cardBorderPaint
                        )
                    } else {
                        c.drawRect(left + 1f, top + 1f, left + cardW - 1f, top + cardH - 1f, cardBgPaint)
                        c.drawRect(
                            left + 1f, top + 1f, left + cardW - 1f, top + 5.5f,
                            if (isBack) accentFillPaint else primaryFillPaint
                        )
                    }

                    c.save()
                    c.clipRect(left + 3f, top + 6f, left + cardW - 3f, top + cardH - 3f)

                    val defaultBadge = if (isBack) "پشت کارت" else "روی کارت"
                    val catBadge = if (item.category.isNotBlank()) {
                        if (effectiveMode == "foldable") "${item.category} • ${if (isBack) "پاسخ" else "پرسش"}" else item.category
                    } else defaultBadge
                    val badgePaint = tp("#5A6E69", 7.2f, bold = false)
                    val bl = makeLayout(catBadge, badgePaint, (cardW - 12f).toInt().coerceAtLeast(24), StudioTextAlign.CENTER)
                    val badgeTop = top + 8f
                    drawLayout(bl, left + 6f, badgeTop)
                    val contentStartY = (badgeTop + bl.height + 3f).coerceAtMost(top + cardH * 0.34f)
                    val bottomPad = 6f

                    val mainText = if (isBack) {
                        buildList {
                            add(item.backText)
                            if (item.example.isNotBlank()) add("مثال: ${item.example}")
                            if (includeAnswers && item.teacherNote.isNotBlank()) add("نکته معلم: ${item.teacherNote}")
                        }.joinToString("\n")
                    } else {
                        buildList {
                            add(item.frontText)
                            if (item.hint.isNotBlank()) add("راهنما: ${item.hint}")
                        }.joinToString("\n")
                    }

                    val textColorHex = if (isBack) theme.primaryHex else "#10221E"
                    val bmp = if (!isBack) getBitmap(item.imagePath) else null
                    val totalInnerH = (top + cardH - bottomPad - contentStartY).coerceAtLeast(22f)
                    if (bmp != null) {
                        val reserveForText = if (mainText.isBlank()) 0f else (totalInnerH * 0.42f).coerceIn(26f, 52f)
                        val maxImgH = (totalInnerH - reserveForText - 4f).coerceAtLeast(20f).coerceAtMost(64f)
                        val imgW = (maxImgH * bmp.width / bmp.height.coerceAtLeast(1)).coerceAtMost(cardW - 18f)
                        val imgLeft = left + (cardW - imgW) / 2f
                        c.drawBitmap(bmp, null, RectF(imgLeft, contentStartY, imgLeft + imgW, contentStartY + maxImgH), bitmapPaint)
                        if (mainText.isNotBlank()) {
                            val textTop = contentStartY + maxImgH + 3f
                            val availTextH = (top + cardH - bottomPad - textTop).coerceAtLeast(16f)
                            val ml = fitCardTextLayout(mainText, textColorHex, cardW - 14f, availTextH, maxSp = 10.6f, minSp = 6.5f)
                            val centeredY = textTop + ((availTextH - ml.height) / 2f).coerceAtLeast(0f)
                            drawLayout(ml, left + 7f, centeredY)
                        }
                    } else {
                        val maxSp = if (cardH >= 130f) 12.2f else 10.8f
                        val ml = fitCardTextLayout(mainText, textColorHex, cardW - 14f, totalInnerH, maxSp = maxSp, minSp = 6.5f)
                        val centeredY = contentStartY + ((totalInnerH - ml.height) / 2f).coerceAtLeast(0f)
                        drawLayout(ml, left + 7f, centeredY)
                    }

                    c.restore()
                }

                if (effectiveMode == "foldable") {
                    val rowsPerPage = when (ps.flashcardGrid) {
                        "3x3" -> 5
                        "2x3" -> 3
                        else -> 4
                    }
                    val rowGap = 10f
                    val foldTipH = if (ps.flashcardShowHeader) 18f else 0f
                    if (ps.flashcardShowHeader && !dryRun && canvas != null) {
                        val tip = makeLayout(
                            "حالت تاکردنی یک‌رو: دور هر مستطیل را ببرید، از خط‌چین وسط تا بزنید و بچسبانید.",
                            tp("#5A6E69", 8.2f, bold = false),
                            contentWidth.toInt(),
                            StudioTextAlign.CENTER
                        )
                        drawLayout(tip, contentLeft, y)
                    }
                    val fixedTopY = y + foldTipH
                    val availH = (contentBottom - fixedTopY).coerceAtLeast(180f)
                    val pairH = ((availH - rowGap * (rowsPerPage - 1)) / rowsPerPage.toFloat()).coerceAtLeast(62f)
                    val halfW = contentWidth / 2f
                    val foldX = contentLeft + halfW

                    cards.chunked(rowsPerPage).forEachIndexed { batchIdx, slice ->
                        if (batchIdx > 0) {
                            startNewPage()
                            if (ps.flashcardShowHeader) drawDocumentHeader()
                        }
                        slice.forEachIndexed { r, item ->
                            val top = fixedTopY + r * (pairH + rowGap)
                            // سمت راست: روی کارت | سمت چپ: پشت کارت (با تا زدن وسط دقیقاً روی هم می‌افتند)
                            drawCardFaceContent(item, isBack = false, left = foldX, top = top, cardW = halfW, cardH = pairH, drawOuterCardBox = false)
                            drawCardFaceContent(item, isBack = true, left = contentLeft, top = top, cardW = halfW, cardH = pairH, drawOuterCardBox = false)
                            if (!dryRun && canvas != null) {
                                val c = canvas!!
                                c.drawRect(
                                    contentLeft, top, contentRight, top + pairH,
                                    if (fc.showCutGuides) dashedLinePaint else cardBorderPaint
                                )
                                c.drawLine(foldX, top, foldX, top + pairH, dashedLinePaint)
                                if (fc.showCutGuides) {
                                    val foldTag = makeLayout("خط تا", tp("#5A6E69", 6.2f, bold = false), 36, StudioTextAlign.CENTER)
                                    drawLayout(foldTag, foldX - 18f, top + pairH - foldTag.height - 2f)
                                }
                            }
                        }
                    }
                    return
                }

                val (cols, rows) = when (ps.flashcardGrid) {
                    "3x3" -> 3 to 3
                    "2x3" -> 2 to 3
                    else -> 2 to 4
                }
                val perPage = cols * rows
                val gap = 10f
                val cardW = (contentWidth - gap * (cols - 1)) / cols.toFloat()

                // ثبت دقیق مختصات بالای شبکه تا روی کارت و پشت کارت در چاپ پشت‌ورو دقیقاً روی هم قرار بگیرند!
                val fixedGridTopY = y
                val gridAvailH = (contentBottom - fixedGridTopY).coerceAtLeast(180f)
                val cardH = ((gridAvailH - gap * (rows - 1)) / rows.toFloat()).coerceAtLeast(64f)

                val isLandscape = ps.orientation == StudioPageOrientation.LANDSCAPE
                val flipShortEdge = ps.flashcardDuplexFlip == "short_edge"
                // در حالت عمودی+لبه بلند یا افقی+لبه کوتاه، ستون‌ها آینه‌ای می‌شوند؛ در غیر این صورت ردیف‌ها آینه‌ای می‌شوند.
                val mirrorColumns = (!isLandscape && !flipShortEdge) || (isLandscape && flipShortEdge)
                val mirrorRows = !mirrorColumns
                val flipHintLabel = if (flipShortEdge) "برگرداندن روی لبه کوتاه" else "برگرداندن روی لبه بلند"

                fun drawCardGrid(slice: List<FlashcardItem>, isBackPage: Boolean, batchIdx: Int) {
                    if (isBackPage && ps.flashcardShowHeader && !dryRun && canvas != null && (fixedGridTopY - mTop) >= 22f) {
                        val backTag = makeLayout(
                            "پشت کارت‌ها (دسته ${(batchIdx + 1).toPersianDigits()} — چاپ پشت‌ورو، $flipHintLabel)",
                            mutedPaint,
                            contentWidth.toInt(),
                            StudioTextAlign.CENTER
                        )
                        drawLayout(backTag, contentLeft, mTop + 6f)
                    }
                    slice.forEachIndexed { idx, item ->
                        val rawRow = idx / cols
                        val rawCol = idx % cols
                        val r = if (isBackPage && mirrorRows) (rows - 1 - rawRow) else rawRow
                        val col = if (isBackPage && mirrorColumns) (cols - 1 - rawCol) else rawCol
                        val left = contentRight - (col + 1) * cardW - col * gap
                        val top = fixedGridTopY + r * (cardH + gap)
                        drawCardFaceContent(item, isBack = isBackPage, left = left, top = top, cardW = cardW, cardH = cardH, drawOuterCardBox = true)
                    }
                }

                cards.chunked(perPage).forEachIndexed { batchIdx, slice ->
                    if (batchIdx > 0) {
                        startNewPage()
                        if (ps.flashcardShowHeader) drawDocumentHeader()
                    }
                    drawCardGrid(slice, isBackPage = false, batchIdx = batchIdx)
                    if (effectiveMode == "duplex") {
                        startNewPage()
                        drawCardGrid(slice, isBackPage = true, batchIdx = batchIdx)
                    }
                }
            }

            fun renderPosterPayload(p: StudioPayload.PosterPayload) {
                val poster = p.poster
                startNewPage(drawStandardDecor = false)
                if (!dryRun && canvas != null) {
                    canvas!!.drawColor(parseColorSafe(poster.backgroundColorHex, Color.WHITE))
                    if (ps.backgroundAssetPath.isNotBlank()) {
                        drawCustomBackground(canvas!!)
                    }
                    when (poster.frameStyle) {
                        "emerald_gold" -> {
                            canvas!!.drawRect(14f, 14f, pageWidth - 14f, pageHeight - 14f, paintStroke(theme.accentHex, 2.8f))
                            canvas!!.drawRect(22f, 22f, pageWidth - 22f, pageHeight - 22f, paintStroke(theme.primaryHex, 1.4f))
                        }
                        "clean_border" -> {
                            canvas!!.drawRoundRect(18f, 18f, pageWidth - 18f, pageHeight - 18f, 8f, 8f, paintStroke(theme.primaryHex, 1.6f))
                        }
                        "pastel_grid" -> {
                            val gp = paintStroke(theme.borderHex, 0.7f, alpha = 150)
                            var gx = 24f
                            while (gx < pageWidth - 24f) {
                                canvas!!.drawLine(gx, 24f, gx, pageHeight - 24f, gp)
                                gx += 28f
                            }
                            var gy = 24f
                            while (gy < pageHeight - 24f) {
                                canvas!!.drawLine(24f, gy, pageWidth - 24f, gy, gp)
                                gy += 28f
                            }
                        }
                        "playful_stars" -> {
                            canvas!!.drawRoundRect(16f, 16f, pageWidth - 16f, pageHeight - 16f, 14f, 14f, paintStroke(theme.accentHex, 2.4f, dashed = true))
                            val sPaint = paintFill(theme.accentHex)
                            drawMiniStar(canvas!!, 26f, 26f, 8f, sPaint)
                            drawMiniStar(canvas!!, pageWidth - 26f, 26f, 8f, sPaint)
                            drawMiniStar(canvas!!, 26f, pageHeight - 26f, 8f, sPaint)
                            drawMiniStar(canvas!!, pageWidth - 26f, pageHeight - 26f, 8f, sPaint)
                        }
                    }

                    val canvasLeft = mEnd
                    val canvasTop = mTop
                    val canvasW = pageWidth - mStart - mEnd
                    val canvasH = pageHeight - mTop - mBottom

                    poster.elements.sortedBy { it.zIndex }.forEach { el ->
                        val elLeft = canvasLeft + el.xFrac * canvasW
                        val elTop = canvasTop + el.yFrac * canvasH
                        val elW = (el.widthFrac * canvasW).coerceAtLeast(24f)
                        val elH = (el.heightFrac * canvasH).coerceAtLeast(16f)
                        val rect = RectF(elLeft, elTop, elLeft + elW, elTop + elH)
                        val strokeP = paintStroke(el.borderColorHex, 1.4f)
                        val fillP = paintFill(el.bgColorHex)

                        fun drawFittedPosterText(text: String, maxW: Float, maxH: Float, baseSize: Float, colorHex: String, bold: Boolean, align: StudioTextAlign): Pair<StaticLayout, Float> {
                            var size = baseSize.coerceAtLeast(7f)
                            var layout = makeLayout(text, tp(colorHex, size, bold), maxW.toInt().coerceAtLeast(16), align)
                            while (layout.height > maxH && size > 6.5f) {
                                size = (size - 1f).coerceAtLeast(6.5f)
                                layout = makeLayout(text, tp(colorHex, size, bold), maxW.toInt().coerceAtLeast(16), align)
                            }
                            return layout to size
                        }

                        canvas!!.save()
                        if (kotlin.math.abs(el.rotationDeg) > 0.1f) {
                            canvas!!.rotate(el.rotationDeg, rect.centerX(), rect.centerY())
                        }
                        when (el.kind) {
                            PosterElementKind.LINE -> {
                                canvas!!.drawLine(elLeft, elTop + elH / 2f, elLeft + elW, elTop + elH / 2f, strokeP)
                            }
                            PosterElementKind.BORDER_FRAME -> {
                                canvas!!.drawRoundRect(rect, 10f, 10f, strokeP)
                            }
                            PosterElementKind.SHAPE -> {
                                when (el.shapeType) {
                                    "circle" -> {
                                        val rad = minOf(elW, elH) / 2f
                                        canvas!!.drawCircle(rect.centerX(), rect.centerY(), rad, fillP)
                                        canvas!!.drawCircle(rect.centerX(), rect.centerY(), rad, strokeP)
                                    }
                                    "rect" -> {
                                        canvas!!.drawRect(rect, fillP); canvas!!.drawRect(rect, strokeP)
                                    }
                                    else -> {
                                        canvas!!.drawRoundRect(rect, 10f, 10f, fillP)
                                        canvas!!.drawRoundRect(rect, 10f, 10f, strokeP)
                                    }
                                }
                                if (el.text.isNotBlank()) {
                                    canvas!!.save()
                                    canvas!!.clipRect(elLeft + 4f, elTop + 4f, elLeft + elW - 4f, elTop + elH - 4f)
                                    val (txtL, _) = drawFittedPosterText(el.text, elW - 12f, elH - 8f, el.fontSizeSp, el.textColorHex, el.bold, el.align)
                                    drawLayout(txtL, elLeft + 6f, elTop + (elH - txtL.height).coerceAtLeast(0f) / 2f)
                                    canvas!!.restore()
                                }
                            }
                            PosterElementKind.IMAGE -> {
                                val bmp = getBitmap(el.imagePath)
                                if (bmp != null) {
                                    // Fit inside rect preserving natural aspect ratio
                                    val scale = minOf(elW / bmp.width.toFloat().coerceAtLeast(1f), elH / bmp.height.toFloat().coerceAtLeast(1f))
                                    val drawW = bmp.width * scale
                                    val drawH = bmp.height * scale
                                    val dLeft = elLeft + (elW - drawW) / 2f
                                    val dTop = elTop + (elH - drawH) / 2f
                                    canvas!!.drawBitmap(bmp, null, RectF(dLeft, dTop, dLeft + drawW, dTop + drawH), bitmapPaint)
                                } else {
                                    canvas!!.drawRoundRect(rect, 6f, 6f, strokeP)
                                }
                            }
                            PosterElementKind.TABLE -> {
                                el.tableData?.let { drawTable(it, startYOverride = elTop, targetLeft = elLeft, targetWidth = elW, paginate = false, maxHeight = elH) }
                            }
                            PosterElementKind.NUMBERED_LIST -> {
                                canvas!!.drawRoundRect(rect, 10f, 10f, fillP)
                                canvas!!.drawRoundRect(rect, 10f, 10f, strokeP)
                                canvas!!.save()
                                canvas!!.clipRect(elLeft + 4f, elTop + 4f, elLeft + elW - 4f, elTop + elH - 4f)
                                var curY = elTop + 8f
                                val fullLines = buildList {
                                    if (el.text.isNotBlank()) add(el.text)
                                    el.listItems.forEachIndexed { idx, line -> add("${(idx + 1).toPersianDigits()}. $line") }
                                }
                                var listFont = el.fontSizeSp.coerceAtLeast(7f)
                                var totalH = 0f
                                while (listFont >= 6.5f) {
                                    totalH = 0f
                                    fullLines.forEachIndexed { li, txt ->
                                        val p = tp(if (li == 0 && el.text.isNotBlank()) theme.primaryHex else el.textColorHex, if (li == 0 && el.text.isNotBlank()) listFont + 1f else listFont, el.bold || (li == 0 && el.text.isNotBlank()))
                                        totalH += makeLayout(txt, p, (elW - 22f).toInt().coerceAtLeast(20), if (li == 0 && el.text.isNotBlank()) StudioTextAlign.CENTER else el.align).height + 5f
                                    }
                                    if (totalH <= elH - 14f || listFont <= 6.5f) break
                                    listFont -= 1f
                                }
                                if (el.text.isNotBlank()) {
                                    val headL = makeLayout(el.text, tp(theme.primaryHex, listFont + 1f, bold = true), (elW - 18f).toInt().coerceAtLeast(20), StudioTextAlign.CENTER)
                                    drawLayout(headL, elLeft + 9f, curY)
                                    curY += headL.height + 6f
                                }
                                val itemP = tp(el.textColorHex, listFont, el.bold)
                                el.listItems.forEachIndexed { idx, line ->
                                    val l = makeLayout("${(idx + 1).toPersianDigits()}. $line", itemP, (elW - 22f).toInt().coerceAtLeast(20), el.align)
                                    drawLayout(l, elLeft + 11f, curY)
                                    curY += l.height + 4f
                                }
                                canvas!!.restore()
                            }
                            PosterElementKind.ICON -> {
                                val rad = minOf(elW, elH) / 2.2f
                                canvas!!.drawCircle(rect.centerX(), rect.centerY(), rad, fillP)
                                canvas!!.drawCircle(rect.centerX(), rect.centerY(), rad, strokeP)
                                val iconPaint = paintFill(el.textColorHex)
                                when (el.iconName) {
                                    "trophy" -> drawVectorTrophy(canvas!!, rect.centerX(), rect.centerY(), rad * 0.56f, iconPaint)
                                    "star" -> drawMiniStar(canvas!!, rect.centerX(), rect.centerY(), rad * 0.52f, iconPaint)
                                    else -> {
                                        val sym = when (el.iconName) {
                                            "check" -> "✓"
                                            "heart" -> "♥"
                                            "spark" -> "✦"
                                            else -> "★"
                                        }
                                        val il = makeLayout(sym, tp(el.textColorHex, el.fontSizeSp.coerceAtLeast(18f), bold = true), elW.toInt().coerceAtLeast(16), StudioTextAlign.CENTER)
                                        drawLayout(il, elLeft, elTop + (elH - il.height) / 2f)
                                    }
                                }
                            }
                            else -> {
                                if (el.kind == PosterElementKind.TITLE || el.kind == PosterElementKind.LABEL) {
                                    canvas!!.drawRoundRect(rect, 10f, 10f, fillP)
                                    canvas!!.drawRoundRect(rect, 10f, 10f, strokeP)
                                }
                                canvas!!.save()
                                canvas!!.clipRect(elLeft + 4f, elTop + 3f, elLeft + elW - 4f, elTop + elH - 3f)
                                val (l, _) = drawFittedPosterText(el.text, elW - 14f, elH - 8f, el.fontSizeSp, el.textColorHex, el.bold, el.align)
                                drawLayout(l, elLeft + 7f, elTop + (elH - l.height).coerceAtLeast(0f) / 2f)
                                canvas!!.restore()
                            }
                        }
                        canvas!!.restore()
                    }
                }
            }

            fun renderActivityPayload(p: StudioPayload.ActivityPayload) {
                val a = p.activity
                val summary = "قالب فعالیت: ${a.format.persianLabel}  •  شیوه اجرا: ${a.participationMode}  •  مدت زمان: ${a.durationMinutes.toPersianDigits()} دقیقه"
                val sl = makeLayout(summary, metaBoldPaint, contentWidth.toInt())
                drawLayout(sl, contentLeft, y)
                y += sl.height + 8f

                if (a.objective.isNotBlank()) {
                    drawSectionTitle("هدف آموزشی فعالیت")
                    val l = makeLayout(a.objective, bodyPaint, (contentWidth - 12f).toInt())
                    ensureSpace(l.height + 10f)
                    drawLayout(l, contentLeft + 6f, y)
                    y += l.height + 8f
                }
                if (a.materialsNeeded.isNotBlank()) {
                    drawSectionTitle("وسایل و امکانات مورد نیاز")
                    val l = makeLayout(a.materialsNeeded, bodyPaint, (contentWidth - 12f).toInt())
                    ensureSpace(l.height + 10f)
                    drawLayout(l, contentLeft + 6f, y)
                    y += l.height + 8f
                }
                if (a.instructions.isNotBlank()) {
                    drawSectionTitle("دستورالعمل اجرا")
                    val l = makeLayout(a.instructions, bodyPaint, (contentWidth - 12f).toInt())
                    ensureSpace(l.height + 10f)
                    drawLayout(l, contentLeft + 6f, y)
                    y += l.height + 8f
                }
                if (a.steps.isNotEmpty()) {
                    drawSectionTitle("مراحل گام‌به‌گام")
                    a.steps.forEachIndexed { idx, step ->
                        val l = makeLayout("${(idx + 1).toPersianDigits()}. $step", bodyPaint, (contentWidth - 14f).toInt())
                        ensureSpace(l.height + 8f)
                        drawLayout(l, contentLeft + 7f, y)
                        y += l.height + 5f
                    }
                    y += 4f
                }
                if (a.evaluationCriteria.isNotEmpty()) {
                    drawSectionTitle("معیارهای ارزیابی و ثبت امتیاز")
                    val evalTable = EducationalTableData(
                        rows = a.evaluationCriteria.size + 1,
                        cols = 3,
                        columnWeights = listOf(3.2f, 1f, 1.2f),
                        rowHeightsPt = List(a.evaluationCriteria.size + 1) { 26f },
                        cells = buildList {
                            add(TableCellData(0, 0, text = "معیار ارزیابی", isHeader = true, bold = true))
                            add(TableCellData(0, 1, text = "انجام شد", isHeader = true, bold = true))
                            add(TableCellData(0, 2, text = "امتیاز / نظر", isHeader = true, bold = true))
                            a.evaluationCriteria.forEachIndexed { idx, crit ->
                                add(TableCellData(idx + 1, 0, text = crit, align = StudioTextAlign.RIGHT))
                                add(TableCellData(idx + 1, 1, text = "☐"))
                                add(TableCellData(idx + 1, 2, text = ""))
                            }
                        }
                    )
                    drawTable(evalTable)
                    y += 4f
                }
                if (a.gameItems.isNotEmpty()) {
                    drawSectionTitle("کارت‌های برش‌پذیر بازی (از روی خط‌چین برش دهید)")
                    val cols = 2
                    val gap = 10f
                    val cardW = (contentWidth - gap) / cols
                    val cutBorder = paintStroke(theme.accentHex, 1.1f, dashed = true)
                    a.gameItems.chunked(cols).forEachIndexed { rowIdx, pair ->
                        val layouts = pair.mapIndexed { colOffset, item ->
                            val num = rowIdx * cols + colOffset + 1
                            makeLayout("✂ کارت ${num.toPersianDigits()}\n$item", bodyPaint, (cardW - 18f).toInt(), StudioTextAlign.CENTER)
                        }
                        val cardH = (layouts.maxOf { it.height } + 24f).coerceAtLeast(58f)
                        ensureSpace(cardH + gap)
                        layouts.forEachIndexed { colOffset, l ->
                            val left = contentRight - (colOffset + 1) * cardW - colOffset * gap
                            if (!dryRun && canvas != null) {
                                canvas!!.drawRoundRect(left, y, left + cardW, y + cardH, 6f, 6f, cardBgPaint)
                                canvas!!.drawRoundRect(left, y, left + cardW, y + cardH, 6f, 6f, cutBorder)
                            }
                            drawLayout(l, left + 9f, y + (cardH - l.height) / 2f)
                        }
                        y += cardH + gap
                    }
                }
                if (includeAnswers && a.teacherNotes.isNotBlank()) {
                    drawSectionTitle("نکات ویژه آموزگار (نسخه معلم)")
                    val l = makeLayout(a.teacherNotes, answerPaint, (contentWidth - 14f).toInt())
                    ensureSpace(l.height + 10f)
                    drawLayout(l, contentLeft + 7f, y)
                    y += l.height + 6f
                }
            }

            when (val payload = project.payload) {
                is StudioPayload.PosterPayload -> renderPosterPayload(payload)
                is StudioPayload.FlashcardPayload -> {
                    startNewPage()
                    if (ps.flashcardShowHeader) drawDocumentHeader()
                    renderFlashcardsPayload(payload)
                }
                is StudioPayload.WorksheetPayload -> {
                    startNewPage()
                    drawDocumentHeader()
                    drawWorksheetBlocks(payload.blocks)
                }
                is StudioPayload.ReadingPayload -> {
                    startNewPage()
                    drawDocumentHeader()
                    renderReadingPayload(payload)
                }
                is StudioPayload.DictationPayload -> {
                    startNewPage()
                    drawDocumentHeader()
                    renderDictationPayload(payload)
                }
                is StudioPayload.ActivityPayload -> {
                    startNewPage()
                    drawDocumentHeader()
                    renderActivityPayload(payload)
                }
                is StudioPayload.TablePayload -> {
                    startNewPage()
                    drawDocumentHeader()
                    drawTable(payload.table)
                }
            }

            finishPage()
            return pageNum.coerceAtLeast(1)
        }

        try {
            val totalPages = runPass(doc = null, dryRun = true, totalPagesKnown = 1)
            val doc = PdfDocument()
            try {
                runPass(doc = doc, dryRun = false, totalPagesKnown = totalPages)
                val out = outputStream
                    ?: destination?.let { context.contentResolver.openOutputStream(it) }
                    ?: error("دسترسی به مسیر ذخیره فایل PDF وجود ندارد.")
                out.use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
        } finally {
            decodedBitmaps.values.forEach { bmp ->
                if (bmp != null && !bmp.isRecycled) bmp.recycle()
            }
            decodedBitmaps.clear()
        }
    }

    private fun drawMiniStar(c: Canvas, cx: Float, cy: Float, outerR: Float, paint: Paint) {
        val innerR = outerR * 0.45f
        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = Math.toRadians((i * 36.0) - 90.0)
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        c.drawPath(path, paint)
    }

    private fun drawVectorTrophy(c: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val cup = Path().apply {
            moveTo(cx - r * 0.72f, cy - r * 0.72f)
            lineTo(cx + r * 0.72f, cy - r * 0.72f)
            quadTo(cx + r * 0.65f, cy + r * 0.25f, cx, cy + r * 0.28f)
            quadTo(cx - r * 0.65f, cy + r * 0.25f, cx - r * 0.72f, cy - r * 0.72f)
            close()
        }
        c.drawPath(cup, paint)
        c.drawRect(cx - r * 0.14f, cy + r * 0.24f, cx + r * 0.14f, cy + r * 0.66f, paint)
        c.drawRoundRect(cx - r * 0.48f, cy + r * 0.62f, cx + r * 0.48f, cy + r * 0.88f, 3f, 3f, paint)
        val handlePaint = Paint(paint).apply {
            style = Paint.Style.STROKE
            strokeWidth = (r * 0.16f).coerceAtLeast(1.5f)
        }
        c.drawArc(RectF(cx - r * 1.05f, cy - r * 0.58f, cx - r * 0.48f, cy - r * 0.02f), 90f, 180f, false, handlePaint)
        c.drawArc(RectF(cx + r * 0.48f, cy - r * 0.58f, cx + r * 1.05f, cy - r * 0.02f), -90f, 180f, false, handlePaint)
    }

    private fun parseColorSafe(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    /**
     * Deterministic derangement shuffle so Matching and Sentence Ordering never leave items in the original slot.
     */
    private fun <T> studioDeterministicDerange(items: List<T>): List<T> {
        val n = items.size
        if (n <= 1) return items
        if (n == 2) return listOf(items[1], items[0])
        val shift = (n / 2).coerceAtLeast(1)
        val rotated = List(n) { i -> items[(i + shift) % n] }
        return if (rotated == items) {
            List(n) { i -> items[(i + 1) % n] }
        } else rotated
    }
}
