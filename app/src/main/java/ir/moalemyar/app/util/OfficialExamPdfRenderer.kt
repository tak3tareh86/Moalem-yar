package ir.moalemyar.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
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
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.ExamQuestionDetailRecord
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.OutputStream
import java.util.Locale
import kotlin.math.ceil

/**
 * Generates A4 exam PDFs aligned with the official Iranian Ministry of Education
 * (وزارت آموزش و پرورش) paper layout:
 * - Two-pass pagination for exact "صفحه X از Y" footer numbering
 * - Framed 3-zone official header ("باسمه تعالی", school/logo, exam title, metadata grid)
 * - Structured student identification & grading table (name, class, number, numeric/word score, signature)
 * - RTL 3-column question table: ردیف | متن سؤال و گزینه‌ها | بارم
 * - Smart 2-column (الف، ب / ج، د) or 1-column MCQ layout with vector circles
 * - Ready-to-mark True/False (صحیح / غلط) choices
 * - Generous dashed writing lines for short & descriptive questions
 * - Optional separate teacher answer-key & grading guide page
 */
internal object OfficialExamPdfRenderer {

    private const val PAGE_W = 595
    private const val PAGE_H = 842

    private const val COL_INDEX_W = 34f
    private const val COL_SCORE_W = 46f

    private val OPTION_LABELS = listOf("الف", "ب", "ج", "د", "هـ", "و", "ز", "ح")
    private val EXISTING_PREFIX_REGEX = Regex("^([الفبجدهوزح]|\\d+|[۰-۹]+|[a-hA-H])[).\\-:\\s]\\s*")

    private fun formatScoreFa(score: Float): String {
        val text = if (score % 1f == 0f) {
            score.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", score)
                .trimEnd('0')
                .trimEnd('.')
                .replace('.', '٫')
        }
        return text.toPersianDigits()
    }

    private fun parseMcqOptions(raw: String): List<String> =
        raw.split(Regex("[\\n|]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

    private fun optionDisplayText(rawOption: String, idx: Int): String {
        if (EXISTING_PREFIX_REGEX.containsMatchIn(rawOption)) {
            return rawOption.toPersianDigits()
        }
        val label = OPTION_LABELS.getOrElse(idx) { (idx + 1).toString() }
        return "$label) $rawOption".toPersianDigits()
    }

    fun render(
        context: Context,
        destination: Uri,
        title: String,
        subject: String,
        classTitle: String,
        examDate: String,
        durationMinutes: Int,
        totalScore: Float,
        instructions: String,
        questions: List<ExamQuestionDetailRecord>,
        includeAnswerKey: Boolean,
        settings: ExamPdfSettings,
        logoBitmap: Bitmap?,
        outputStream: OutputStream?
    ) {
        require(questions.isNotEmpty()) { "این آزمون هنوز سؤالی ندارد." }

        val scale = settings.fontScale.coerceIn(0.9f, 1.2f)
        val compact = settings.compactMargins
        val margin = if (compact) 24f else 32f
        val contentW = PAGE_W - margin * 2f
        val contentLeft = margin
        val contentRight = PAGE_W - margin

        // RTL 3-column table geometry (from right to left: ردیف | سؤال | بارم)
        val scoreColLeft = contentLeft
        val scoreColRight = contentLeft + COL_SCORE_W
        val indexColLeft = contentRight - COL_INDEX_W
        val indexColRight = contentRight
        val bodyColLeft = scoreColRight
        val bodyColRight = indexColLeft
        val bodyColW = (bodyColRight - bodyColLeft).toInt()
        val cellPadH = 7f
        val cellPadV = if (compact) 5.5f else 7.5f
        val writingLineStep = if (compact) 18f else 21f
        val footerLineY = PAGE_H - 46f
        val contentBottom = PAGE_H - 54f

        fun printColor(color: Int): Int = if (!settings.grayscale) color else {
            val gray = (Color.red(color) * 0.299 + Color.green(color) * 0.587 + Color.blue(color) * 0.114).toInt()
            Color.rgb(gray, gray, gray)
        }

        val branding = DocumentBrandingRepository.load(context)
        val preset = branding.visualPreset
        val primaryColor = printColor(Color.parseColor(preset.primaryHex))
        val accentColor = printColor(Color.parseColor(preset.accentHex))
        val headerBgColor = printColor(Color.parseColor(preset.headerBgHex))
        val altBgColor = printColor(Color.parseColor(preset.altRowHex))
        val borderColor = printColor(Color.parseColor(preset.borderHex))
        val fallbackLogoBitmap = if (logoBitmap == null) {
            DocumentBrandingRepository.loadBrandingBitmap(branding.logoImagePath, 260)
        } else null
        val effectiveLogoBitmap = logoBitmap ?: fallbackLogoBitmap

        val font = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull() ?: Typeface.DEFAULT
        val boldFont = runCatching { Typeface.create(font, Typeface.BOLD) }.getOrNull() ?: font

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 10f
            typeface = boldFont
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 14.5f * scale.coerceAtMost(1.12f)
            typeface = boldFont
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            textSize = 9.5f * scale.coerceAtMost(1.1f)
            typeface = font
        }
        val headerMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(28, 44, 39))
            textSize = 8.8f
            typeface = font
        }
        val headerMetaBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 8.8f
            typeface = boldFont
        }
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 9.5f
            typeface = boldFont
        }
        val qStemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(18, 30, 26))
            textSize = 10.6f * scale
            typeface = boldFont
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(28, 36, 33))
            textSize = 10.1f * scale
            typeface = font
        }
        val smallLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(80, 96, 90))
            textSize = 8.3f
            typeface = boldFont
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(112, 124, 120))
            textSize = 9.2f * scale.coerceAtMost(1.1f)
            typeface = font
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(70, 84, 79))
            textSize = 8.4f
            typeface = font
        }
        val endBannerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 10f
            typeface = boldFont
        }

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 1.1f
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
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
        val tableHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor
            style = Paint.Style.FILL
        }
        val altRowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor
            style = Paint.Style.FILL
        }
        val noteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor
            style = Paint.Style.FILL
        }
        val accentBarFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 1.3f
        }
        val optionCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 0.95f
        }
        val dashedLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = printColor(Color.rgb(152, 166, 160))
            style = Paint.Style.STROKE
            strokeWidth = 0.75f
            pathEffect = DashPathEffect(floatArrayOf(3.5f, 3.5f), 0f)
        }
        val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (settings.grayscale) {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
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
                .setLineSpacing(2.5f, 1.12f)
                .build()

        val computedTotalScore = rememberComputedTotal(questions, totalScore)
        val hasAnyAnswer = includeAnswerKey && questions.any { it.answerText.isNotBlank() }

        fun runPass(doc: PdfDocument?, dryRun: Boolean, knownTotalPages: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNo = 0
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
                pageNo++
                if (!dryRun && doc != null) {
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
                    canvas = page!!.canvas
                    canvas!!.drawColor(Color.WHITE)

                    // کادر بیرونی رسمی و حاشیه ظریف داخلی
                    canvas!!.drawRoundRect(16f, 16f, PAGE_W - 16f, PAGE_H - 16f, 4f, 4f, framePaint)
                    canvas!!.drawRoundRect(19f, 19f, PAGE_W - 19f, PAGE_H - 19f, 2.5f, 2.5f, innerBorderPaint)

                    // خط جداکننده و فوتر استاندارد در پایین صفحه (با فاصله امن برای قلم ۱۲۰٪)
                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)
                    val totalPagesText = knownTotalPages.coerceAtLeast(pageNo)
                    val pageLabel = "صفحه ${pageNo.toString()} از ${totalPagesText.toString()}".toPersianDigits()
                    val leftFooter = makeLayout(pageLabel, footerPaint, (contentW * 0.35f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightText = branding.formatFooter(title.ifBlank { "برگه آزمون" }).toPersianDigits()
                    if (rightText.isNotBlank()) {
                        val rightFooter = makeLayout(rightText, footerPaint, (contentW * 0.62f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentW * 0.62f), footerLineY + 7f)
                    }
                    drawLayout(leftFooter, contentLeft, footerLineY + 7f)
                }
                y = margin
                minBodyY = margin
            }

            fun drawOfficialHeader(isAnswerKeyPage: Boolean) {
                val topY = y
                // عبارت «باسمه تعالی» در بالای سربرگ (قابل شخصی‌سازی)
                val bismillahStr = branding.resolvedBismillah()
                val boxTop = if (bismillahStr.isNotBlank()) {
                    val bismillah = makeLayout(bismillahStr, bismillahPaint, contentW.toInt(), Layout.Alignment.ALIGN_CENTER)
                    drawLayout(bismillah, contentLeft, topY)
                    topY + bismillah.height + 3f
                } else {
                    topY
                }

                val rightZoneW = contentW * 0.27f
                val leftZoneW = contentW * 0.27f
                val centerZoneW = contentW - rightZoneW - leftZoneW

                val rightZoneLeft = contentRight - rightZoneW
                val leftZoneRight = contentLeft + leftZoneW

                // محتوای ناحیه راست: لوگو و نام مدرسه
                val schoolLabel = settings.schoolName.trim().ifBlank { branding.resolvedSchoolLabel() }.toPersianDigits()
                val schoolLayout = makeLayout(schoolLabel, headerMetaBold, (rightZoneW - 10f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val logoMaxH = 34f
                val logoMaxW = rightZoneW - 16f
                var drawnLogoW = 0f
                var drawnLogoH = 0f
                if (effectiveLogoBitmap != null) {
                    val ratio = minOf(
                        logoMaxW / effectiveLogoBitmap.width.coerceAtLeast(1),
                        logoMaxH / effectiveLogoBitmap.height.coerceAtLeast(1)
                    )
                    drawnLogoW = effectiveLogoBitmap.width * ratio
                    drawnLogoH = effectiveLogoBitmap.height * ratio
                }
                val rightContentH = (if (drawnLogoH > 0f) drawnLogoH + 4f else 0f) + schoolLayout.height + 12f

                // محتوای ناحیه وسط: عنوان آزمون + درس + پایه/کلاس
                val headingText = (if (isAnswerKeyPage) "پاسخ‌نامه ویژه آموزگار" else title.ifBlank { "برگه ارزشیابی" }).toPersianDigits()
                val subLine = if (isAnswerKeyPage) {
                    title.ifBlank { "برگه آزمون" }.toPersianDigits()
                } else {
                    listOfNotNull(
                        "درس: ${subject.ifBlank { "عمومی" }}",
                        classTitle.takeIf { it.isNotBlank() }?.let { "کلاس: $it" }
                    ).joinToString("  •  ").toPersianDigits()
                }
                val titleL = makeLayout(headingText, titlePaint, (centerZoneW - 14f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val subL = makeLayout(subLine, subtitlePaint, (centerZoneW - 14f).toInt(), Layout.Alignment.ALIGN_CENTER)
                val centerContentH = titleL.height + 4f + subL.height + 14f

                // محتوای ناحیه چپ: تاریخ، مدت، بارم کل، تعداد سؤال
                val metaLines = listOfNotNull(
                    "تاریخ: ${examDate.ifBlank { "— — / — — / — —" }}",
                    "مدت: ${durationMinutes.takeIf { it > 0 }?.let { "$it دقیقه" } ?: "—"}",
                    "بارم کل: ${formatScoreFa(computedTotalScore)} نمره",
                    "تعداد سؤال: ${questions.size}"
                ).map { it.toPersianDigits() }
                val metaLayouts = metaLines.map {
                    makeLayout(it, headerMetaPaint, (leftZoneW - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                }
                val leftContentH = metaLayouts.sumOf { it.height.toDouble() + 2.5 }.toFloat() + 10f

                val boxH = maxOf(rightContentH, centerContentH, leftContentH, 66f)
                val boxBottom = boxTop + boxH

                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 4f, 4f, headerFill)
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 4f, 4f, strongBorderPaint)
                    // خطوط عمودی جداکننده سه بخش سربرگ
                    canvas!!.drawLine(rightZoneLeft, boxTop, rightZoneLeft, boxBottom, innerBorderPaint)
                    canvas!!.drawLine(leftZoneRight, boxTop, leftZoneRight, boxBottom, innerBorderPaint)
                }

                // رسم ناحیه راست (لوگو + نام مدرسه)
                var ry = boxTop + (boxH - (if (drawnLogoH > 0f) drawnLogoH + 4f else 0f) - schoolLayout.height) / 2f
                if (!dryRun && canvas != null && effectiveLogoBitmap != null && drawnLogoH > 0f) {
                    val logoLeft = rightZoneLeft + (rightZoneW - drawnLogoW) / 2f
                    canvas!!.drawBitmap(effectiveLogoBitmap, null, RectF(logoLeft, ry, logoLeft + drawnLogoW, ry + drawnLogoH), logoPaint)
                }
                if (drawnLogoH > 0f) ry += drawnLogoH + 4f
                drawLayout(schoolLayout, rightZoneLeft + 5f, ry)

                // رسم ناحیه وسط (عنوان + درس/کلاس)
                val cy = boxTop + (boxH - (titleL.height + 4f + subL.height)) / 2f
                drawLayout(titleL, leftZoneRight + 7f, cy)
                drawLayout(subL, leftZoneRight + 7f, cy + titleL.height + 4f)

                // رسم ناحیه چپ (تاریخ/مدت/بارم/تعداد سؤال)
                var ly = boxTop + (boxH - metaLayouts.sumOf { it.height.toDouble() + 2.5 }.toFloat() + 2.5f) / 2f
                metaLayouts.forEach { ml ->
                    drawLayout(ml, contentLeft + 6f, ly)
                    ly += ml.height + 2.5f
                }

                y = boxBottom + 6f

                // جدول رسمی مشخصات دانش‌آموز و ثبت نمره (فقط صفحه اول برگه دانش‌آموز)
                if (!isAnswerKeyPage) {
                    val row1H = 27f
                    val row2H = 27f
                    val idBottom = y + row1H + row2H

                    // ستون‌های ردیف اول (راست به چپ): نام و نام خانوادگی (48%) | کلاس/پایه (26%) | شماره (26%)
                    val nameRight = contentRight
                    val nameLeft = contentRight - contentW * 0.48f
                    val clsRight = nameLeft
                    val clsLeft = clsRight - contentW * 0.26f
                    val numRight = clsLeft
                    val numLeft = contentLeft

                    // ستون‌های ردیف دوم (راست به چپ): نام آموزگار (42%) | نمره به عدد (16%) | نمره به حروف (26%) | امضا (16%)
                    val teacherRight = contentRight
                    val teacherLeft = contentRight - contentW * 0.42f
                    val numScoreRight = teacherLeft
                    val numScoreLeft = numScoreRight - contentW * 0.16f
                    val wordScoreRight = numScoreLeft
                    val wordScoreLeft = wordScoreRight - contentW * 0.26f
                    val sigRight = wordScoreLeft
                    val sigLeft = contentLeft

                    if (!dryRun && canvas != null) {
                        canvas!!.drawRect(contentLeft, y, contentRight, idBottom, strongBorderPaint)
                        canvas!!.drawLine(contentLeft, y + row1H, contentRight, y + row1H, innerBorderPaint)
                        // جداکننده‌های ردیف ۱
                        canvas!!.drawLine(nameLeft, y, nameLeft, y + row1H, innerBorderPaint)
                        canvas!!.drawLine(clsLeft, y, clsLeft, y + row1H, innerBorderPaint)
                        // جداکننده‌های ردیف ۲
                        canvas!!.drawLine(teacherLeft, y + row1H, teacherLeft, idBottom, innerBorderPaint)
                        canvas!!.drawLine(numScoreLeft, y + row1H, numScoreLeft, idBottom, innerBorderPaint)
                        canvas!!.drawLine(wordScoreLeft, y + row1H, wordScoreLeft, idBottom, innerBorderPaint)
                    }

                    fun cellLabel(text: String, left: Float, right: Float, top: Float) {
                        val l = makeLayout(text, smallLabelPaint, (right - left - 10f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(l, left + 5f, top + 3.5f)
                    }
                    cellLabel("نام و نام خانوادگی:", nameLeft, nameRight, y)
                    cellLabel("کلاس / پایه:", clsLeft, clsRight, y)
                    cellLabel("شماره دانش‌آموزی:", numLeft, numRight, y)

                    cellLabel("نام آموزگار:", teacherLeft, teacherRight, y + row1H)
                    cellLabel("نمره به عدد:", numScoreLeft, numScoreRight, y + row1H)
                    cellLabel("نمره به حروف:", wordScoreLeft, wordScoreRight, y + row1H)
                    cellLabel("${branding.teacherSignLabel.ifBlank { "امضای آموزگار" }}:", sigLeft, sigRight, y + row1H)

                    y = idBottom + 7f

                    // کادر دستورالعمل آزمون
                    if (instructions.isNotBlank()) {
                        val instText = "توجه: ${instructions.trim()}".toPersianDigits()
                        val instL = makeLayout(instText, subtitlePaint, (contentW - 18f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        val instH = instL.height + 10f
                        if (!dryRun && canvas != null) {
                            canvas!!.drawRect(contentLeft, y, contentRight, y + instH, noteFill)
                            canvas!!.drawRect(contentLeft, y, contentRight, y + instH, innerBorderPaint)
                            canvas!!.drawRect(contentRight - 3.5f, y, contentRight, y + instH, accentBarFill)
                        }
                        drawLayout(instL, contentLeft + 7f, y + 5f)
                        y += instH + 7f
                    }
                } else {
                    val keyBannerText = "راهنمای تصحیح و بارم‌بندی سؤالات — مخصوص آموزگار".toPersianDigits()
                    val kbL = makeLayout(keyBannerText, headerMetaBold, (contentW - 16f).toInt(), Layout.Alignment.ALIGN_CENTER)
                    val kbH = kbL.height + 10f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRect(contentLeft, y, contentRight, y + kbH, noteFill)
                        canvas!!.drawRect(contentLeft, y, contentRight, y + kbH, innerBorderPaint)
                    }
                    drawLayout(kbL, contentLeft + 8f, y + 5f)
                    y += kbH + 7f
                }

                minBodyY = y
            }

            fun drawContinuationHeader(label: String) {
                val contL = makeLayout(label.toPersianDigits(), headerMetaBold, (contentW - 12f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val contH = contL.height + 8f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + contH, headerFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + contH, innerBorderPaint)
                }
                drawLayout(contL, contentLeft + 6f, y + 4f)
                y += contH + 6f
                minBodyY = y
            }

            fun drawTableHeader(middleLabel: String) {
                val hdrH = 22f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + hdrH, tableHeaderFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + hdrH, strongBorderPaint)
                    canvas!!.drawLine(scoreColRight, y, scoreColRight, y + hdrH, innerBorderPaint)
                    canvas!!.drawLine(indexColLeft, y, indexColLeft, y + hdrH, innerBorderPaint)
                }
                val idxH = makeLayout("ردیف", tableHeaderPaint, COL_INDEX_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)
                val midH = makeLayout(middleLabel, tableHeaderPaint, bodyColW - 12, Layout.Alignment.ALIGN_NORMAL)
                val scrH = makeLayout("بارم", tableHeaderPaint, COL_SCORE_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)

                drawLayout(idxH, indexColLeft + 2f, y + (hdrH - idxH.height) / 2f)
                drawLayout(midH, bodyColLeft + 6f, y + (hdrH - midH.height) / 2f)
                drawLayout(scrH, scoreColLeft + 2f, y + (hdrH - scrH.height) / 2f)
                y += hdrH
                minBodyY = y
            }

            fun drawScoreTotalRow() {
                val rowH = 23f
                if (y + rowH > contentBottom) {
                    startNewPage()
                    drawContinuationHeader("ادامه سؤالات — $title")
                    drawTableHeader("متن سؤال و گزینه‌ها")
                }
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + rowH, tableHeaderFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + rowH, strongBorderPaint)
                    canvas!!.drawLine(scoreColRight, y, scoreColRight, y + rowH, innerBorderPaint)
                }
                val totalLabel = makeLayout("جمع بارم کل آزمون", tableHeaderPaint, (contentRight - scoreColRight - 14f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val totalVal = makeLayout(formatScoreFa(computedTotalScore), tableHeaderPaint, COL_SCORE_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)
                drawLayout(totalLabel, scoreColRight + 7f, y + (rowH - totalLabel.height) / 2f)
                drawLayout(totalVal, scoreColLeft + 2f, y + (rowH - totalVal.height) / 2f)
                y += rowH
            }

            // ---------- بخش ۱: برگه دانش‌آموز ----------
            startNewPage()
            drawOfficialHeader(isAnswerKeyPage = false)
            drawTableHeader("متن سؤال و گزینه‌ها")

            questions.forEachIndexed { idx, q ->
                val isMcq = q.questionType == "mcq"
                val isTrueFalse = q.questionType == "true_false"
                val opts = if (isMcq) parseMcqOptions(q.optionsText) else emptyList()
                val stemText = q.questionText.trim().ifBlank { "—" }.toPersianDigits()
                val innerW = (bodyColW - cellPadH * 2).toInt().coerceAtLeast(1)
                val stemLayout = makeLayout(stemText, qStemPaint, innerW, Layout.Alignment.ALIGN_NORMAL)

                // تصمیم هوشمند برای چیدمان ۲ستونه یا تک‌ستونه گزینه‌های تستی
                val formattedOpts = opts.mapIndexed { oIdx, rawOpt -> optionDisplayText(rawOpt, oIdx) }
                val colGap = 12f
                val halfInnerW = ((innerW - colGap) / 2f).toInt().coerceAtLeast(1)
                val optCircleReserve = 15f
                val useTwoCols = isMcq && formattedOpts.size >= 2 && formattedOpts.all { text ->
                    bodyPaint.measureText(text) <= (halfInnerW - optCircleReserve)
                }

                val singleOptLayouts = if (isMcq && !useTwoCols) {
                    formattedOpts.map { makeLayout(it, bodyPaint, (innerW - optCircleReserve).toInt().coerceAtLeast(1)) }
                } else emptyList()

                val twoColPairs = if (useTwoCols) {
                    formattedOpts.chunked(2).map { pair ->
                        val rightL = makeLayout(pair[0], bodyPaint, (halfInnerW - optCircleReserve).toInt().coerceAtLeast(1))
                        val leftL = pair.getOrNull(1)?.let {
                            makeLayout(it, bodyPaint, (halfInnerW - optCircleReserve).toInt().coerceAtLeast(1))
                        }
                        rightL to leftL
                    }
                } else emptyList()

                val optsHeight = when {
                    useTwoCols -> 5f + twoColPairs.sumOf { (r, l) ->
                        (maxOf(r.height, l?.height ?: 0) + 5).toDouble()
                    }.toFloat()
                    singleOptLayouts.isNotEmpty() -> 5f + singleOptLayouts.sumOf { (it.height + 4).toDouble() }.toFloat()
                    else -> 0f
                }

                val tfRowH = if (isTrueFalse) 24f else 0f
                val writingLines = when {
                    q.questionType == "essay" -> 4
                    q.questionType == "short" -> 2
                    !isMcq && !isTrueFalse -> 2
                    else -> 0
                }
                val writingH = if (writingLines > 0) 14f + writingLines * writingLineStep else 0f

                val rowContentH = stemLayout.height + optsHeight + tfRowH + writingH
                val rowH = rowContentH + cellPadV * 2

                if (y + rowH > contentBottom && y > minBodyY + 10f) {
                    startNewPage()
                    drawContinuationHeader("ادامه سؤالات — $title")
                    drawTableHeader("متن سؤال و گزینه‌ها")
                }

                val rowTop = y
                val rowBottom = y + rowH

                if (!dryRun && canvas != null) {
                    if (idx % 2 == 1) {
                        canvas!!.drawRect(contentLeft, rowTop, contentRight, rowBottom, altRowFill)
                    }
                    canvas!!.drawRect(contentLeft, rowTop, contentRight, rowBottom, innerBorderPaint)
                    canvas!!.drawLine(scoreColRight, rowTop, scoreColRight, rowBottom, innerBorderPaint)
                    canvas!!.drawLine(indexColLeft, rowTop, indexColLeft, rowBottom, innerBorderPaint)
                }

                // شماره سؤال (ردیف)
                val idxL = makeLayout((idx + 1).toPersianDigits(), qStemPaint, COL_INDEX_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)
                drawLayout(idxL, indexColLeft + 2f, rowTop + cellPadV)

                // بارم سؤال (ستون چپ)
                val scoreL = makeLayout(formatScoreFa(q.score), qStemPaint, COL_SCORE_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)
                drawLayout(scoreL, scoreColLeft + 2f, rowTop + cellPadV)

                // متن سؤال
                var curY = rowTop + cellPadV
                val bodyRightX = bodyColRight - cellPadH
                drawLayout(stemLayout, bodyColLeft + cellPadH, curY)
                curY += stemLayout.height

                // گزینه‌های تستی
                if (useTwoCols) {
                    curY += 5f
                    twoColPairs.forEach { (rightL, leftL) ->
                        val rowMaxH = maxOf(rightL.height, leftL?.height ?: 0)
                        // گزینه ستون راست
                        val rightCircleCx = bodyRightX - 5.5f
                        val rightCircleCy = curY + 7.5f
                        if (!dryRun && canvas != null) {
                            canvas!!.drawCircle(rightCircleCx, rightCircleCy, 4.2f, optionCirclePaint)
                        }
                        val rightTextW = (halfInnerW - optCircleReserve).toInt().coerceAtLeast(1)
                        drawLayout(rightL, bodyRightX - optCircleReserve - rightTextW, curY)

                        // گزینه ستون چپ
                        if (leftL != null) {
                            val leftBlockRight = bodyRightX - halfInnerW - colGap
                            val leftCircleCx = leftBlockRight - 5.5f
                            val leftCircleCy = curY + 7.5f
                            if (!dryRun && canvas != null) {
                                canvas!!.drawCircle(leftCircleCx, leftCircleCy, 4.2f, optionCirclePaint)
                            }
                            val leftTextW = (halfInnerW - optCircleReserve).toInt().coerceAtLeast(1)
                            drawLayout(leftL, leftBlockRight - optCircleReserve - leftTextW, curY)
                        }
                        curY += rowMaxH + 5f
                    }
                } else if (singleOptLayouts.isNotEmpty()) {
                    curY += 5f
                    singleOptLayouts.forEach { optL ->
                        val circleCx = bodyRightX - 5.5f
                        val circleCy = curY + 7.5f
                        if (!dryRun && canvas != null) {
                            canvas!!.drawCircle(circleCx, circleCy, 4.2f, optionCirclePaint)
                        }
                        val optTextW = (innerW - optCircleReserve).toInt().coerceAtLeast(1)
                        drawLayout(optL, bodyRightX - optCircleReserve - optTextW, curY)
                        curY += optL.height + 4f
                    }
                }

                // گزینه‌های آماده علامت‌گذاری صحیح / غلط
                if (isTrueFalse) {
                    curY += 6f
                    val correctL = makeLayout("صحیح", bodyPaint, 48, Layout.Alignment.ALIGN_NORMAL)
                    val wrongL = makeLayout("غلط", bodyPaint, 48, Layout.Alignment.ALIGN_NORMAL)
                    val cCx = bodyRightX - 6f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawCircle(cCx, curY + 7.5f, 4.5f, optionCirclePaint)
                    }
                    drawLayout(correctL, cCx - 10f - 48f, curY)

                    val wCx = bodyRightX - 96f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawCircle(wCx, curY + 7.5f, 4.5f, optionCirclePaint)
                    }
                    drawLayout(wrongL, wCx - 10f - 48f, curY)
                    curY += 18f
                }

                // خطوط پاسخ‌نویسی برای سؤالات کوتاه‌پاسخ و تشریحی
                if (writingLines > 0) {
                    curY += 4f
                    val ansLabel = makeLayout("پاسخ:", smallLabelPaint, 46, Layout.Alignment.ALIGN_NORMAL)
                    drawLayout(ansLabel, bodyRightX - 46f, curY)
                    curY += 10f
                    repeat(writingLines) {
                        if (!dryRun && canvas != null) {
                            val lineY = curY + writingLineStep - 6f
                            canvas!!.drawLine(bodyColLeft + cellPadH, lineY, bodyRightX, lineY, dashedLinePaint)
                        }
                        curY += writingLineStep
                    }
                }

                y = rowBottom
            }

            drawScoreTotalRow()

            // پیام پایانی رسمی برگه دانش‌آموز
            val endText = "✦  پایان آزمون  —  موفق و پیروز باشید  ✦"
            val endL = makeLayout(endText, endBannerPaint, contentW.toInt(), Layout.Alignment.ALIGN_CENTER)
            val endH = endL.height + 10f
            if (y + endH + 8f <= contentBottom) {
                y += 10f
                drawLayout(endL, contentLeft, y)
                y += endH
            }

            // ---------- بخش ۲: پاسخ‌نامه ویژه آموزگار ----------
            if (hasAnyAnswer) {
                startNewPage()
                drawOfficialHeader(isAnswerKeyPage = true)
                drawTableHeader("کلید و راهنمای تصحیح")

                questions.forEachIndexed { idx, q ->
                    val ansRaw = q.answerText.trim()
                    val ansText = if (ansRaw.isNotBlank()) ansRaw.toPersianDigits() else "پاسخ ثبت نشده است."
                    val ansPaint = if (ansRaw.isNotBlank()) bodyPaint else mutedPaint
                    val innerW = (bodyColW - cellPadH * 2).toInt().coerceAtLeast(1)
                    val ansL = makeLayout(ansText, ansPaint, innerW, Layout.Alignment.ALIGN_NORMAL)
                    val rowH = ansL.height + cellPadV * 2

                    if (y + rowH > contentBottom && y > minBodyY + 10f) {
                        startNewPage()
                        drawContinuationHeader("ادامه پاسخ‌نامه آموزگار — $title")
                        drawTableHeader("کلید و راهنمای تصحیح")
                    }

                    val rowTop = y
                    val rowBottom = y + rowH
                    if (!dryRun && canvas != null) {
                        if (idx % 2 == 1) {
                            canvas!!.drawRect(contentLeft, rowTop, contentRight, rowBottom, altRowFill)
                        }
                        canvas!!.drawRect(contentLeft, rowTop, contentRight, rowBottom, innerBorderPaint)
                        canvas!!.drawLine(scoreColRight, rowTop, scoreColRight, rowBottom, innerBorderPaint)
                        canvas!!.drawLine(indexColLeft, rowTop, indexColLeft, rowBottom, innerBorderPaint)
                    }
                    val idxL = makeLayout((idx + 1).toPersianDigits(), qStemPaint, COL_INDEX_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)
                    val scoreL = makeLayout(formatScoreFa(q.score), qStemPaint, COL_SCORE_W.toInt() - 4, Layout.Alignment.ALIGN_CENTER)
                    drawLayout(idxL, indexColLeft + 2f, rowTop + cellPadV)
                    drawLayout(scoreL, scoreColLeft + 2f, rowTop + cellPadV)
                    drawLayout(ansL, bodyColLeft + cellPadH, rowTop + cellPadV)
                    y = rowBottom
                }
                drawScoreTotalRow()
            }

            finishCurrentPage()
            return pageNo
        }

        // گذر اول: شمارش دقیق تعداد کل صفحات برای «صفحه X از Y»
        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)

        // گذر دوم: رسم نهایی فایل PDF
        val doc = PdfDocument()
        try {
            runPass(doc = doc, dryRun = false, knownTotalPages = totalPages)
            if (outputStream != null) {
                outputStream.use { doc.writeTo(it) }
            } else {
                context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
                    ?: error("امکان ذخیره فایل PDF وجود ندارد.")
            }
        } finally {
            fallbackLogoBitmap?.recycle()
            doc.close()
        }
    }

    private fun rememberComputedTotal(
        questions: List<ExamQuestionDetailRecord>,
        declaredTotal: Float
    ): Float {
        val sum = questions.sumOf { it.score.toDouble() }.toFloat()
        return if (declaredTotal > 0f) declaredTotal else sum
    }
}
