package ir.moalemyar.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import ir.moalemyar.app.data.local.PosterElement
import ir.moalemyar.app.data.local.PosterElementKind
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioPageSettings
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioTextAlign
import ir.moalemyar.app.data.local.StudioTextDirection
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.cos
import kotlin.math.sin

/**
 * موتور کامل تولید، پیش‌نمایش، چاپ و اشتراک‌گذاری PDF برای تمامی بخش‌های استودیو.
 * پشتیبانی کامل از فارسی RTL، A4/A3/سفارشی، عمودی/افقی، حاشیه‌ها، شکست صفحه، نسخه دانش‌آموز و نسخه معلم.
 */
object StudioPdfExporter {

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
        val safeBase = project.title.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF._-]"), "_")
            .trim('_').ifBlank { "studio_doc" }.take(36)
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

    fun printProjectPdf(context: Context, file: File, jobTitle: String) {
        TeacherPdfAndShareUtils.printExamPdf(context, file, jobTitle)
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

        fun paintStroke(colorHex: String, width: Float, dashed: Boolean = false): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = parseColorSafe(colorHex, Color.DKGRAY)
                style = Paint.Style.STROKE
                strokeWidth = width
                if (dashed) pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
                if (grayFilter != null) colorFilter = grayFilter
            }

        fun paintFill(colorHex: String): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = parseColorSafe(colorHex, Color.WHITE)
                style = Paint.Style.FILL
                if (grayFilter != null) colorFilter = grayFilter
            }

        val titlePaint = tp("#00382E", 14.5f, bold = true)
        val subtitlePaint = tp("#355246", 9.6f)
        val metaPaint = tp("#24362E", 8.6f)
        val metaBoldPaint = tp("#004D40", 8.8f, bold = true)
        val sectionHeaderPaint = tp("#004D40", 11.2f, bold = true)
        val bodyPaint = tp("#18211D", 10.2f)
        val answerPaint = tp("#00695C", 9.6f, bold = true)
        val mutedPaint = tp("#4B665D", 8.8f)
        val footerPaint = tp("#475B53", 8.2f)

        val outerBorderPaint = paintStroke("#004D40", 1.1f)
        val innerBorderPaint = paintStroke("#95ACA3", 0.65f)
        val cardBorderPaint = paintStroke("#8CA69C", 0.8f)
        val goldLinePaint = paintStroke("#C9A23F", 1.3f)
        val dashedLinePaint = paintStroke("#7A8E86", 0.8f, dashed = true)
        val headerBgPaint = paintFill("#ECF4F0")
        val cardBgPaint = paintFill("#FBFCFB")
        val answerBgPaint = paintFill("#E6F4EE")
        val goldBgPaint = paintFill("#FFF7E0")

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

        // برای جلوگیری از بازگشایی چندباره تصاویر در دو پاس، مسیرهای آماده را اینجا نگه می‌داریم
        val decodedBitmaps = mutableMapOf<String, Bitmap?>()
        fun getBitmap(path: String): Bitmap? {
            if (path.isBlank()) return null
            return decodedBitmaps.getOrPut(path) {
                StudioAssetsManager.loadAssetBitmap(context, path, maxSidePx = 1280)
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
                        if (ps.showBorderFrame) {
                            canvas!!.drawRoundRect(14f, 14f, pageWidth - 14f, pageHeight - 14f, 5f, 5f, outerBorderPaint)
                            canvas!!.drawRoundRect(18f, 18f, pageWidth - 18f, pageHeight - 18f, 3f, 3f, innerBorderPaint)
                        }
                        if (ps.showFooter || ps.showPageNumbers) {
                            canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                            if (ps.showPageNumbers) {
                                val pgLabel = "صفحه $pageNum از ${totalPagesKnown.coerceAtLeast(pageNum)}".toPersianDigits()
                                val l = makeLayout(pgLabel, footerPaint, (contentWidth * 0.34f).toInt(), StudioTextAlign.LEFT)
                                drawLayout(l, contentLeft, footerLineY + 5f)
                            }
                            if (ps.showFooter) {
                                val fText = ps.footerText.ifBlank {
                                    project.metadata.footerNote.ifBlank { "معلم‌یار • ${project.metadata.title.ifBlank { project.title }}" }
                                }
                                val r = makeLayout(fText, footerPaint, (contentWidth * 0.64f).toInt(), StudioTextAlign.RIGHT)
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
                val meta = project.metadata
                val effectiveTitle = meta.title.ifBlank { project.title }
                val badge = ps.headerText.ifBlank { project.category.persianTitle } +
                    if (includeAnswers) " (نسخه معلم)" else ""
                val bismillah = makeLayout("باسمه تعالی", metaBoldPaint, contentWidth.toInt(), StudioTextAlign.CENTER)
                drawLayout(bismillah, contentLeft, y)
                y += bismillah.height + 3f

                val rightW = contentWidth * 0.27f
                val leftW = contentWidth * 0.29f
                val centerW = contentWidth - rightW - leftW
                val rightLeft = contentRight - rightW
                val leftRight = contentLeft + leftW

                val schoolLine = meta.schoolName.trim().ifBlank { "آموزش و پرورش" }
                val badgeL = makeLayout(badge, metaBoldPaint, (rightW - 10f).toInt(), StudioTextAlign.CENTER)
                val schoolL = makeLayout("آموزشگاه: $schoolLine", metaPaint, (rightW - 10f).toInt(), StudioTextAlign.CENTER)
                val rightH = badgeL.height + schoolL.height + 16f

                val titleL = makeLayout(effectiveTitle, titlePaint, (centerW - 12f).toInt(), StudioTextAlign.CENTER)
                val subText = listOfNotNull(
                    meta.subtitle.takeIf { it.isNotBlank() },
                    meta.topic.takeIf { it.isNotBlank() }?.let { "موضوع: $it" }
                ).joinToString(" • ")
                val subL = if (subText.isNotBlank()) makeLayout(subText, subtitlePaint, (centerW - 12f).toInt(), StudioTextAlign.CENTER) else null
                val centerH = titleL.height + (subL?.height?.plus(3f) ?: 0f) + 16f

                val metaRows = buildList {
                    if (meta.grade.isNotBlank()) add("پایه: ${meta.grade}")
                    if (meta.className.isNotBlank()) add("کلاس: ${meta.className}")
                    if (meta.subject.isNotBlank()) add("درس: ${meta.subject}")
                    if (meta.dateShamsi.isNotBlank()) add("تاریخ: ${meta.dateShamsi}")
                    if (meta.teacherName.isNotBlank()) add("آموزگار: ${meta.teacherName}")
                }.ifEmpty { listOf("نسخه چاپی استودیو") }
                val metaLs = metaRows.map { makeLayout(it, metaPaint, (leftW - 10f).toInt(), StudioTextAlign.RIGHT) }
                val leftH = metaLs.sumOf { it.height.toDouble() + 2.0 }.toFloat() + 12f

                val boxH = maxOf(rightH, centerH, leftH, 60f)
                val boxTop = y
                val boxBottom = boxTop + boxH
                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, headerBgPaint)
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 5f, 5f, outerBorderPaint)
                    canvas!!.drawLine(rightLeft, boxTop, rightLeft, boxBottom, cardBorderPaint)
                    canvas!!.drawLine(leftRight, boxTop, leftRight, boxBottom, cardBorderPaint)
                }
                val ry = boxTop + (boxH - (badgeL.height + 4f + schoolL.height)) / 2f
                drawLayout(badgeL, rightLeft + 5f, ry)
                drawLayout(schoolL, rightLeft + 5f, ry + badgeL.height + 4f)

                val cy = boxTop + (boxH - (titleL.height + (subL?.height?.plus(3f) ?: 0f))) / 2f
                drawLayout(titleL, leftRight + 6f, cy)
                subL?.let { drawLayout(it, leftRight + 6f, cy + titleL.height + 3f) }

                val totMetaH = metaLs.sumOf { it.height.toDouble() + 2.0 }.toFloat() - 2f
                var ly = boxTop + (boxH - totMetaH) / 2f
                metaLs.forEach { ml -> drawLayout(ml, contentLeft + 5f, ly); ly += ml.height + 2f }

                y = boxBottom + 6f
                if (meta.includeStudentNameField || meta.includeStudentNumberField) {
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

                if (meta.objective.isNotBlank() || meta.instructions.isNotBlank()) {
                    val note = buildList {
                        if (meta.objective.isNotBlank()) add("هدف آموزشی: ${meta.objective}")
                        if (meta.instructions.isNotBlank()) add("توضیح و راهنما: ${meta.instructions}")
                    }.joinToString("\n")
                    val nl = makeLayout(note, mutedPaint, (contentWidth - 14f).toInt(), StudioTextAlign.RIGHT)
                    val nh = nl.height + 10f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + nh, 4f, 4f, goldBgPaint)
                        canvas!!.drawRoundRect(contentLeft, y, contentRight, y + nh, 4f, 4f, cardBorderPaint)
                    }
                    drawLayout(nl, contentLeft + 7f, y + 5f)
                    y += nh + 6f
                }

                if (!dryRun && canvas != null) {
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                }
                y += 10f
            }

            fun drawSectionTitle(title: String) {
                val l = makeLayout(title, sectionHeaderPaint, (contentWidth - 14f).toInt(), StudioTextAlign.RIGHT)
                val h = l.height + 8f
                ensureSpace(h + 24f)
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + h, headerBgPaint)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + h, cardBorderPaint)
                }
                drawLayout(l, contentLeft + 7f, y + 4f)
                y += h + 6f
            }

            fun drawTable(tbl: EducationalTableData, startYOverride: Float? = null, targetLeft: Float = contentLeft, targetWidth: Float = contentWidth, paginate: Boolean = true) {
                val safeCols = tbl.cols.coerceIn(1, 12)
                val safeRows = tbl.rows.coerceIn(1, 40)
                val weights = if (tbl.columnWeights.size == safeCols) tbl.columnWeights else List(safeCols) { 1f }
                val totalW = weights.sum().coerceAtLeast(0.1f)
                val colWidths = weights.map { targetWidth * (it / totalW) }

                // در چیدمان RTL ستون ۰ در سمت راست قرار می‌گیرد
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

                if (tbl.caption.isNotBlank()) {
                    val capL = makeLayout(tbl.caption, metaBoldPaint, targetWidth.toInt(), StudioTextAlign.RIGHT)
                    if (paginate) ensureSpace(capL.height + 24f)
                    drawLayout(capL, targetLeft, startYOverride ?: y)
                    y = (startYOverride ?: y) + capL.height + 4f
                } else if (startYOverride != null) {
                    y = startYOverride
                }

                val tBorder = paintStroke(tbl.borderColorHex, tbl.borderWidthPt)
                val occupied = Array(safeRows) { BooleanArray(safeCols) }

                for (r in 0 until safeRows) {
                    val baseRowH = tbl.rowHeightsPt.getOrNull(r)?.coerceIn(20f, 120f) ?: 28f
                    var neededH = baseRowH
                    val rowCells = mutableListOf<Triple<Int, ir.moalemyar.app.data.local.TableCellData, StaticLayout>>()
                    for (c in 0 until safeCols) {
                        if (occupied[r][c]) continue
                        val cell = tbl.cellAt(r, c) ?: ir.moalemyar.app.data.local.TableCellData(r, c)
                        val rSpan = cell.rowSpan.coerceIn(1, safeRows - r)
                        val cSpan = cell.colSpan.coerceIn(1, safeCols - c)
                        for (rr in r until r + rSpan) {
                            for (cc in c until c + cSpan) occupied[rr][cc] = true
                        }
                        val cw = colSpanWidth(c, cSpan)
                        val p = tp(
                            colorHex = cell.textColorHex.ifBlank { "#10221E" },
                            sizeSp = if (cell.isHeader) 9.4f else 9.0f,
                            bold = cell.bold || cell.isHeader
                        )
                        val l = makeLayout(
                            cell.text.ifBlank { " " },
                            p,
                            (cw - 8f).toInt().coerceAtLeast(10),
                            cell.align,
                            if (tbl.rtlLayout) StudioTextDirection.RTL else StudioTextDirection.AUTO
                        )
                        if (rSpan == 1) {
                            neededH = maxOf(neededH, l.height + 10f)
                        }
                        rowCells += Triple(c, cell.copy(rowSpan = rSpan, colSpan = cSpan), l)
                    }
                    if (paginate && y + neededH > contentBottom && y > mTop + 20f) {
                        startNewPage()
                    }
                    val rowTop = y
                    rowCells.forEach { (c, cell, layout) ->
                        val cLeft = colLeft(c, cell.colSpan)
                        val cW = colSpanWidth(c, cell.colSpan)
                        val spanH = if (cell.rowSpan == 1) {
                            neededH
                        } else {
                            neededH + ((r + 1) until (r + cell.rowSpan)).sumOf { rr ->
                                (tbl.rowHeightsPt.getOrNull(rr) ?: 28f).toDouble()
                            }.toFloat()
                        }
                        if (!dryRun && canvas != null) {
                            val bgHex = cell.bgColorHex.ifBlank { if (cell.isHeader) "#DCEDE6" else "" }
                            if (bgHex.isNotBlank()) {
                                canvas!!.drawRect(cLeft, rowTop, cLeft + cW, rowTop + spanH, paintFill(bgHex))
                            }
                            canvas!!.drawRect(cLeft, rowTop, cLeft + cW, rowTop + spanH, tBorder)
                        }
                        drawLayout(layout, cLeft + 4f, rowTop + (spanH - layout.height) / 2f)
                    }
                    y += neededH
                }
                y += 6f
            }

            fun drawVectorMathShape(kind: String, p1: String, p2: String, xRight: Float, top: Float): Float {
                if (kind.isBlank()) return 0f
                val shapeW = 110f
                val shapeH = 60f
                val left = xRight - shapeW
                if (!dryRun && canvas != null) {
                    val stroke = paintStroke("#004D40", 1.3f)
                    val fill = paintFill("#ECF4F0")
                    when (kind) {
                        "square" -> {
                            val box = RectF(left + 25f, top + 4f, left + 77f, top + 56f)
                            canvas!!.drawRect(box, fill); canvas!!.drawRect(box, stroke)
                        }
                        "rectangle" -> {
                            val box = RectF(left + 10f, top + 8f, left + 100f, top + 52f)
                            canvas!!.drawRect(box, fill); canvas!!.drawRect(box, stroke)
                        }
                        "triangle" -> {
                            val path = Path().apply {
                                moveTo(left + 55f, top + 5f)
                                lineTo(left + 15f, top + 55f)
                                lineTo(left + 95f, top + 55f)
                                close()
                            }
                            canvas!!.drawPath(path, fill); canvas!!.drawPath(path, stroke)
                        }
                        "circle" -> {
                            canvas!!.drawCircle(left + 55f, top + 30f, 25f, fill)
                            canvas!!.drawCircle(left + 55f, top + 30f, 25f, stroke)
                        }
                        "fraction_bar" -> {
                            val num = p1.toIntOrNull()?.coerceAtLeast(0) ?: 1
                            val den = p2.toIntOrNull()?.coerceIn(2, 12) ?: 4
                            val barLeft = left + 5f
                            val barW = shapeW - 10f
                            val segW = barW / den.toFloat()
                            for (i in 0 until den) {
                                val r = RectF(barLeft + i * segW, top + 16f, barLeft + (i + 1) * segW, top + 44f)
                                if (i < num) canvas!!.drawRect(r, paintFill("#C9A23F"))
                                canvas!!.drawRect(r, stroke)
                            }
                        }
                        "clock" -> {
                            val cx = left + 55f; val cy = top + 30f; val rad = 25f
                            canvas!!.drawCircle(cx, cy, rad, fill)
                            canvas!!.drawCircle(cx, cy, rad, stroke)
                            val hr = (p1.toIntOrNull() ?: 3) % 12
                            val mn = (p2.toIntOrNull() ?: 0) % 60
                            val hAng = Math.toRadians(((hr + mn / 60.0) * 30.0) - 90.0)
                            val mAng = Math.toRadians((mn * 6.0) - 90.0)
                            canvas!!.drawLine(cx, cy, cx + (13f * cos(hAng)).toFloat(), cy + (13f * sin(hAng)).toFloat(), stroke)
                            canvas!!.drawLine(cx, cy, cx + (20f * cos(mAng)).toFloat(), cy + (20f * sin(mAng)).toFloat(), stroke)
                        }
                    }
                }
                return shapeH + 4f
            }

            fun drawWorksheetBlocks(blocks: List<StudioBlock>, numberOffset: Int = 0) {
                var qCounter = numberOffset
                blocks.forEach { b ->
                    if (b.type == StudioBlockType.PAGE_BREAK) {
                        startNewPage()
                        return@forEach
                    }
                    if (b.type == StudioBlockType.DIVIDER) {
                        ensureSpace(16f)
                        if (!dryRun && canvas != null) {
                            canvas!!.drawLine(contentLeft, y + 6f, contentRight, y + 6f, goldLinePaint)
                        }
                        y += 14f
                        return@forEach
                    }

                    y += b.format.spacingBeforeDp.coerceIn(0, 24)
                    val isQuestion = b.type in setOf(
                        StudioBlockType.QUESTION, StudioBlockType.MULTIPLE_CHOICE,
                        StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER,
                        StudioBlockType.FILL_IN_BLANK, StudioBlockType.MATCHING,
                        StudioBlockType.TRUE_FALSE, StudioBlockType.MATH_EXPRESSION
                    )
                    if (isQuestion) qCounter++

                    when (b.type) {
                        StudioBlockType.HEADING -> {
                            val p = tp("#00382E", b.format.fontSizeSp.coerceAtLeast(12f), bold = true, italic = b.format.italic)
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
                                canvas!!.drawRoundRect(contentLeft, y, contentRight, y + h, 5f, 5f, goldBgPaint)
                                canvas!!.drawRoundRect(contentLeft, y, contentRight, y + h, 5f, 5f, cardBorderPaint)
                            }
                            drawLayout(l, contentLeft + pad, y + if (b.type == StudioBlockType.INSTRUCTION_BOX) 7f else 0f)
                            y += h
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
                        }

                        StudioBlockType.IMAGE -> {
                            val bmp = getBitmap(b.imagePath)
                            if (bmp != null) {
                                val targetW = (contentWidth * b.imageWidthFraction.coerceIn(0.25f, 1f))
                                val ratio = bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat()
                                val targetH = (targetW * ratio).coerceAtMost(320f)
                                val capL = if (b.text.isNotBlank()) makeLayout(b.text, mutedPaint, contentWidth.toInt(), StudioTextAlign.CENTER) else null
                                ensureSpace(targetH + (capL?.height ?: 0) + 12f)
                                if (!dryRun && canvas != null) {
                                    val drawLeft = contentLeft + (contentWidth - targetW) / 2f
                                    val dst = RectF(drawLeft, y, drawLeft + targetW, y + targetH)
                                    canvas!!.drawBitmap(bmp, null, dst, bitmapPaint)
                                }
                                y += targetH + 4f
                                capL?.let {
                                    drawLayout(it, contentLeft, y)
                                    y += it.height + 4f
                                }
                            }
                        }

                        StudioBlockType.TABLE -> {
                            b.tableData?.let { drawTable(it) }
                        }

                        else -> {
                            // تمام بلوک‌های سؤالی و تمرین ریاضی
                            val qPaint = tp("#10221E", b.format.fontSizeSp, b.format.bold, b.format.italic)
                            val prefix = if (isQuestion) "${qCounter.toPersianDigits()}. " else ""
                            val qText = "$prefix${b.text}"
                            val qL = makeLayout(qText, qPaint, (contentWidth - 16f).toInt(), b.format.align, b.format.direction)

                            var blockEstimate = qL.height + 14f
                            if (b.type == StudioBlockType.MULTIPLE_CHOICE) blockEstimate += b.options.size * 20f
                            if (b.type == StudioBlockType.TRUE_FALSE) blockEstimate += 24f
                            if (b.type == StudioBlockType.MATCHING) blockEstimate += b.matchingPairs.size * 24f
                            if (b.type in setOf(StudioBlockType.QUESTION, StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER)) {
                                blockEstimate += b.writingLines.coerceIn(1, 6) * 20f
                            }
                            if (b.shapeKind.isNotBlank()) blockEstimate += 64f
                            if (b.numberGridRows > 0 && b.numberGridCols > 0) blockEstimate += b.numberGridRows * 24f + 8f
                            if (includeAnswers && b.answerKey.isNotBlank()) blockEstimate += 24f

                            ensureSpace(minOf(blockEstimate, contentBottom - mTop - 20f))
                            drawLayout(qL, contentLeft + 8f, y)
                            y += qL.height + 5f

                            if (b.shapeKind.isNotBlank()) {
                                val sh = drawVectorMathShape(b.shapeKind, b.shapeParam1, b.shapeParam2, contentRight - 10f, y)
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
                                                add(ir.moalemyar.app.data.local.TableCellData(rr, cc, text = txt, isHeader = rr == 0 && txt.isNotBlank()))
                                            }
                                        }
                                    }
                                )
                                drawTable(gridTable, targetLeft = contentRight - minOf(contentWidth, b.numberGridCols * 68f), targetWidth = minOf(contentWidth, b.numberGridCols * 68f), paginate = false)
                            }

                            when (b.type) {
                                StudioBlockType.MULTIPLE_CHOICE -> {
                                    val letters = listOf("الف", "ب", "ج", "د", "هـ", "و")
                                    b.options.forEachIndexed { oIdx, opt ->
                                        val lbl = "${letters.getOrElse(oIdx) { (oIdx + 1).toPersianDigits() }}) $opt"
                                        val ol = makeLayout(lbl, bodyPaint, (contentWidth - 28f).toInt(), StudioTextAlign.RIGHT)
                                        ensureSpace(ol.height + 6f)
                                        drawLayout(ol, contentLeft + 14f, y)
                                        y += ol.height + 4f
                                    }
                                }
                                StudioBlockType.TRUE_FALSE -> {
                                    val tf = makeLayout("◯ درست          ◯ نادرست", bodyPaint, (contentWidth - 24f).toInt(), StudioTextAlign.RIGHT)
                                    drawLayout(tf, contentLeft + 12f, y)
                                    y += tf.height + 6f
                                }
                                StudioBlockType.MATCHING -> {
                                    val pairs = b.matchingPairs
                                    if (pairs.isNotEmpty()) {
                                        val rightItems = pairs.map { it.first }
                                        val leftItems = if (includeAnswers) pairs.map { it.second } else pairs.map { it.second }.reversed()
                                        pairs.forEachIndexed { pIdx, _ ->
                                            ensureSpace(24f)
                                            val rL = makeLayout("${(pIdx + 1).toPersianDigits()}. ${rightItems[pIdx]}", bodyPaint, (contentWidth * 0.42f).toInt())
                                            val lL = makeLayout("☐ ${leftItems[pIdx]}", bodyPaint, (contentWidth * 0.42f).toInt(), StudioTextAlign.LEFT)
                                            drawLayout(rL, contentRight - contentWidth * 0.44f, y)
                                            drawLayout(lL, contentLeft + 8f, y)
                                            y += maxOf(rL.height, lL.height) + 6f
                                        }
                                    }
                                }
                                StudioBlockType.QUESTION, StudioBlockType.SHORT_ANSWER, StudioBlockType.LONG_ANSWER -> {
                                    val linesN = b.writingLines.coerceIn(1, 8)
                                    for (li in 0 until linesN) {
                                        ensureSpace(20f)
                                        if (!dryRun && canvas != null) {
                                            canvas!!.drawLine(contentLeft + 14f, y + 14f, contentRight - 14f, y + 14f, dashedLinePaint)
                                        }
                                        y += 20f
                                    }
                                }
                                else -> Unit
                            }

                            // کلید پاسخ و یادداشت معلم فقط در نسخه معلم نمایش داده می‌شود!
                            if (includeAnswers && (b.answerKey.isNotBlank() || b.teacherNote.isNotBlank())) {
                                val ansText = buildList {
                                    if (b.answerKey.isNotBlank()) add("پاسخ: ${b.answerKey}")
                                    if (b.teacherNote.isNotBlank()) add("نکته آموزگار: ${b.teacherNote}")
                                }.joinToString("  |  ")
                                val al = makeLayout(ansText, answerPaint, (contentWidth - 20f).toInt())
                                val ah = al.height + 10f
                                ensureSpace(ah)
                                if (!dryRun && canvas != null) {
                                    canvas!!.drawRoundRect(contentLeft + 6f, y, contentRight - 6f, y + ah, 4f, 4f, answerBgPaint)
                                    canvas!!.drawRoundRect(contentLeft + 6f, y, contentRight - 6f, y + ah, 4f, 4f, cardBorderPaint)
                                }
                                drawLayout(al, contentLeft + 12f, y + 5f)
                                y += ah + 4f
                            }
                        }
                    }
                    y += b.format.spacingAfterDp.coerceIn(2, 20)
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
                val passageL = makeLayout(r.passageText.ifBlank { "—" }, bodyPaint, (contentWidth - 20f).toInt())
                val pBoxH = passageL.height + 16f
                ensureSpace(minOf(pBoxH, contentBottom - mTop - 20f))
                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + pBoxH, 5f, 5f, cardBgPaint)
                    canvas!!.drawRoundRect(contentLeft, y, contentRight, y + pBoxH, 5f, 5f, cardBorderPaint)
                }
                drawLayout(passageL, contentLeft + 10f, y + 8f)
                y += pBoxH + 10f

                if (r.vocabItems.isNotEmpty()) {
                    drawSectionTitle("واژگان و معنی")
                    val vocabTable = EducationalTableData(
                        rows = r.vocabItems.size + 1,
                        cols = 3,
                        columnWeights = listOf(1f, 1.8f, 1.8f),
                        rowHeightsPt = List(r.vocabItems.size + 1) { 26f },
                        cells = buildList {
                            add(ir.moalemyar.app.data.local.TableCellData(0, 0, text = "واژه", isHeader = true))
                            add(ir.moalemyar.app.data.local.TableCellData(0, 1, text = "معنی", isHeader = true))
                            add(ir.moalemyar.app.data.local.TableCellData(0, 2, text = "مثال", isHeader = true))
                            r.vocabItems.forEachIndexed { idx, v ->
                                add(ir.moalemyar.app.data.local.TableCellData(idx + 1, 0, text = v.word, bold = true))
                                add(ir.moalemyar.app.data.local.TableCellData(idx + 1, 1, text = v.meaning))
                                add(ir.moalemyar.app.data.local.TableCellData(idx + 1, 2, text = v.example))
                            }
                        }
                    )
                    drawTable(vocabTable)
                }

                if (r.sentenceOrderItems.isNotEmpty()) {
                    drawSectionTitle("مرتب‌سازی جمله‌ها")
                    val shown = if (includeAnswers) r.sentenceOrderItems else r.sentenceOrderItems.reversed()
                    shown.forEachIndexed { idx, s ->
                        val sl = makeLayout("☐  $s", bodyPaint, (contentWidth - 16f).toInt())
                        ensureSpace(sl.height + 8f)
                        drawLayout(sl, contentLeft + 8f, y)
                        y += sl.height + 5f
                        if (includeAnswers) {
                            val orderHint = makeLayout("ترتیب صحیح: ردیف ${(r.sentenceOrderItems.indexOf(s) + 1).toPersianDigits()}", answerPaint, (contentWidth - 20f).toInt())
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

                if (d.wordList.isNotEmpty()) {
                    drawSectionTitle("فهرست واژگان املا")
                    val cols = 3
                    val rows = (d.wordList.size + cols - 1) / cols
                    val wordTbl = EducationalTableData(
                        rows = rows,
                        cols = cols,
                        columnWeights = List(cols) { 1f },
                        rowHeightsPt = List(rows) { 26f },
                        cells = buildList {
                            for (r in 0 until rows) {
                                for (c in 0 until cols) {
                                    val w = d.wordList.getOrNull(r * cols + c).orEmpty()
                                    val display = if (w.isNotBlank()) "${(r * cols + c + 1).toPersianDigits()}. $w" else ""
                                    add(ir.moalemyar.app.data.local.TableCellData(r, c, text = display, bold = true))
                                }
                            }
                        }
                    )
                    drawTable(wordTbl)
                }

                if (d.missingLetterItems.isNotEmpty()) {
                    drawSectionTitle("کامل کردن حروف جاافتاده")
                    d.missingLetterItems.forEachIndexed { idx, item ->
                        val text = if (includeAnswers) {
                            "${(idx + 1).toPersianDigits()}. ${item.partialWord}   ←   پاسخ: ${item.fullWord}"
                        } else {
                            "${(idx + 1).toPersianDigits()}. ${item.partialWord}     (................)"
                        }
                        val l = makeLayout(text, if (includeAnswers) answerPaint else bodyPaint, (contentWidth - 12f).toInt())
                        ensureSpace(l.height + 8f)
                        drawLayout(l, contentLeft + 6f, y)
                        y += l.height + 6f
                    }
                }

                if (d.correctWordItems.isNotEmpty()) {
                    drawSectionTitle("انتخاب املای درست")
                    d.correctWordItems.forEachIndexed { idx, item ->
                        val opts = item.options.joinToString("   |   ") { "◯ $it" }
                        val prompt = "${(idx + 1).toPersianDigits()}. ${item.prompt}   $opts"
                        val l = makeLayout(prompt, bodyPaint, (contentWidth - 12f).toInt())
                        ensureSpace(l.height + 10f)
                        drawLayout(l, contentLeft + 6f, y)
                        y += l.height + 4f
                        if (includeAnswers && item.correctWord.isNotBlank()) {
                            val al = makeLayout("واژه درست: ${item.correctWord}", answerPaint, (contentWidth - 16f).toInt())
                            drawLayout(al, contentLeft + 8f, y)
                            y += al.height + 4f
                        }
                    }
                }

                if (d.classificationGroups.isNotEmpty()) {
                    drawSectionTitle("دسته‌بندی واژگان هم‌نشانه")
                    d.classificationGroups.forEach { g ->
                        val text = if (includeAnswers) {
                            "${g.groupTitle}: ${g.words.joinToString(" ، ")}"
                        } else {
                            "${g.groupTitle}: ..................................................................."
                        }
                        val l = makeLayout(text, bodyPaint, (contentWidth - 14f).toInt())
                        ensureSpace(l.height + 10f)
                        drawLayout(l, contentLeft + 7f, y)
                        y += l.height + 6f
                    }
                }

                if (d.sentences.isNotEmpty()) {
                    drawSectionTitle(if (includeAnswers) "جملات املا (نسخه معلم)" else "بخش جمله‌سازی و رونویسی")
                    d.sentences.forEachIndexed { idx, s ->
                        val shown = if (includeAnswers || d.mode == "sentence_list") "${(idx + 1).toPersianDigits()}. $s" else "${(idx + 1).toPersianDigits()}. ................................................"
                        val l = makeLayout(shown, bodyPaint, (contentWidth - 14f).toInt())
                        ensureSpace(l.height + 18f)
                        drawLayout(l, contentLeft + 7f, y)
                        y += l.height + 6f
                    }
                }

                if (d.passage.isNotBlank()) {
                    drawSectionTitle("متن املا")
                    val textShown = if (includeAnswers) {
                        d.passage
                    } else {
                        "فضای نوشتن متن املای دانش‌آموز:"
                    }
                    val pl = makeLayout(textShown, bodyPaint, (contentWidth - 14f).toInt())
                    ensureSpace(pl.height + 16f)
                    drawLayout(pl, contentLeft + 7f, y)
                    y += pl.height + 8f
                    if (!includeAnswers) {
                        for (i in 0 until 6) {
                            ensureSpace(22f)
                            if (!dryRun && canvas != null) {
                                canvas!!.drawLine(contentLeft + 8f, y + 14f, contentRight - 8f, y + 14f, dashedLinePaint)
                            }
                            y += 22f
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
                val (cols, rows) = when (ps.flashcardGrid) {
                    "3x3" -> 3 to 3
                    "2x3" -> 2 to 3
                    else -> 2 to 4
                }
                val perPage = cols * rows
                val gap = 10f
                val cardW = (contentWidth - gap * (cols - 1)) / cols.toFloat()

                fun drawCardGrid(slice: List<FlashcardItem>, isBackPage: Boolean) {
                    val availH = (contentBottom - y).coerceAtLeast(180f)
                    val cardH = ((availH - gap * (rows - 1)) / rows.toFloat()).coerceAtLeast(70f)
                    slice.forEachIndexed { idx, item ->
                        val r = idx / cols
                        val rawCol = idx % cols
                        // برای چاپ پشت‌ورو دقیق، ستون صفحه پشت معکوس می‌شود
                        val col = if (isBackPage) (cols - 1 - rawCol) else rawCol
                        val left = contentRight - (col + 1) * cardW - col * gap
                        val top = y + r * (cardH + gap)
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRoundRect(left, top, left + cardW, top + cardH, 6f, 6f, cardBgPaint)
                            canvas!!.drawRoundRect(
                                left, top, left + cardW, top + cardH, 6f, 6f,
                                if (fc.showCutGuides) dashedLinePaint else cardBorderPaint
                            )
                            val catBadge = item.category.ifBlank { if (isBackPage) "پشت کارت" else "روی کارت" }
                            val bl = makeLayout(catBadge, mutedPaint, (cardW - 14f).toInt(), StudioTextAlign.CENTER)
                            drawLayout(bl, left + 7f, top + 6f)

                            val mainText = if (isBackPage) {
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
                            val mainP = tp(if (isBackPage) "#004D40" else "#10221E", 11.5f, bold = true)
                            val ml = makeLayout(mainText, mainP, (cardW - 16f).toInt(), StudioTextAlign.CENTER)
                            val bmp = if (!isBackPage) getBitmap(item.imagePath) else null
                            if (bmp != null) {
                                val imgH = (cardH * 0.42f).coerceAtMost(64f)
                                val imgW = (imgH * bmp.width / bmp.height.coerceAtLeast(1)).coerceAtMost(cardW - 20f)
                                val imgLeft = left + (cardW - imgW) / 2f
                                canvas!!.drawBitmap(bmp, null, RectF(imgLeft, top + 22f, imgLeft + imgW, top + 22f + imgH), bitmapPaint)
                                drawLayout(ml, left + 8f, top + 26f + imgH)
                            } else {
                                val centerY = top + ((cardH - ml.height) / 2f).coerceAtLeast(22f)
                                drawLayout(ml, left + 8f, centerY)
                            }
                        }
                    }
                }

                cards.chunked(perPage).forEachIndexed { batchIdx, slice ->
                    if (batchIdx > 0) startNewPage()
                    drawCardGrid(slice, isBackPage = false)
                    if (fc.includeFrontAndBackInPdf) {
                        startNewPage()
                        drawCardGrid(slice, isBackPage = true)
                    }
                }
            }

            fun renderPosterPayload(p: StudioPayload.PosterPayload) {
                val poster = p.poster
                startNewPage(drawStandardDecor = false)
                if (!dryRun && canvas != null) {
                    canvas!!.drawColor(parseColorSafe(poster.backgroundColorHex, Color.WHITE))
                    if (poster.frameStyle == "emerald_gold") {
                        canvas!!.drawRect(14f, 14f, pageWidth - 14f, pageHeight - 14f, paintStroke("#C9A23F", 2.8f))
                        canvas!!.drawRect(22f, 22f, pageWidth - 22f, pageHeight - 22f, paintStroke("#004D40", 1.3f))
                    } else if (poster.frameStyle == "clean_border") {
                        canvas!!.drawRoundRect(18f, 18f, pageWidth - 18f, pageHeight - 18f, 8f, 8f, paintStroke("#3D6053", 1.5f))
                    } else if (poster.frameStyle == "pastel_grid") {
                        val gp = paintStroke("#DCE8E3", 0.7f)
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
                                    val txtL = makeLayout(el.text, tp(el.textColorHex, el.fontSizeSp, el.bold), (elW - 12f).toInt(), el.align)
                                    drawLayout(txtL, elLeft + 6f, elTop + (elH - txtL.height) / 2f)
                                }
                            }
                            PosterElementKind.IMAGE -> {
                                val bmp = getBitmap(el.imagePath)
                                if (bmp != null) {
                                    canvas!!.drawBitmap(bmp, null, rect, bitmapPaint)
                                } else {
                                    canvas!!.drawRoundRect(rect, 6f, 6f, strokeP)
                                }
                            }
                            PosterElementKind.TABLE -> {
                                el.tableData?.let { drawTable(it, startYOverride = elTop, targetLeft = elLeft, targetWidth = elW, paginate = false) }
                            }
                            PosterElementKind.NUMBERED_LIST -> {
                                canvas!!.drawRoundRect(rect, 10f, 10f, fillP)
                                canvas!!.drawRoundRect(rect, 10f, 10f, strokeP)
                                var curY = elTop + 10f
                                if (el.text.isNotBlank()) {
                                    val headL = makeLayout(el.text, tp("#004D40", el.fontSizeSp + 1f, bold = true), (elW - 18f).toInt(), StudioTextAlign.CENTER)
                                    drawLayout(headL, elLeft + 9f, curY)
                                    curY += headL.height + 8f
                                }
                                val itemP = tp(el.textColorHex, el.fontSizeSp, el.bold)
                                el.listItems.forEachIndexed { idx, line ->
                                    val l = makeLayout("${(idx + 1).toPersianDigits()}. $line", itemP, (elW - 22f).toInt(), el.align)
                                    drawLayout(l, elLeft + 11f, curY)
                                    curY += l.height + 6f
                                }
                            }
                            PosterElementKind.ICON -> {
                                canvas!!.drawCircle(rect.centerX(), rect.centerY(), minOf(elW, elH) / 2.2f, fillP)
                                canvas!!.drawCircle(rect.centerX(), rect.centerY(), minOf(elW, elH) / 2.2f, strokeP)
                                val sym = when (el.iconName) {
                                    "star" -> "★"
                                    "check" -> "✓"
                                    "heart" -> "♥"
                                    "trophy" -> "◆"
                                    else -> "✦"
                                }
                                val il = makeLayout(sym, tp(el.textColorHex, el.fontSizeSp.coerceAtLeast(18f), bold = true), elW.toInt(), StudioTextAlign.CENTER)
                                drawLayout(il, elLeft, elTop + (elH - il.height) / 2f)
                            }
                            else -> {
                                if (el.kind == PosterElementKind.TITLE || el.kind == PosterElementKind.LABEL) {
                                    canvas!!.drawRoundRect(rect, 10f, 10f, fillP)
                                    canvas!!.drawRoundRect(rect, 10f, 10f, strokeP)
                                }
                                val l = makeLayout(el.text, tp(el.textColorHex, el.fontSizeSp, el.bold), (elW - 14f).toInt(), el.align)
                                drawLayout(l, elLeft + 7f, elTop + (elH - l.height) / 2f)
                            }
                        }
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
                    drawSectionTitle("معیارهای ارزیابی")
                    a.evaluationCriteria.forEach { crit ->
                        val l = makeLayout("☐  $crit", bodyPaint, (contentWidth - 14f).toInt())
                        ensureSpace(l.height + 8f)
                        drawLayout(l, contentLeft + 7f, y)
                        y += l.height + 5f
                    }
                    y += 4f
                }
                if (a.gameItems.isNotEmpty()) {
                    drawSectionTitle("کارت‌ها و بخش‌های بازی")
                    a.gameItems.forEachIndexed { idx, item ->
                        val l = makeLayout("${(idx + 1).toPersianDigits()}) $item", bodyPaint, (contentWidth - 14f).toInt())
                        ensureSpace(l.height + 8f)
                        drawLayout(l, contentLeft + 7f, y)
                        y += l.height + 4f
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
                is StudioPayload.PosterPayload -> {
                    renderPosterPayload(payload)
                }
                is StudioPayload.FlashcardPayload -> {
                    startNewPage()
                    drawDocumentHeader()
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

    private fun parseColorSafe(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
}
