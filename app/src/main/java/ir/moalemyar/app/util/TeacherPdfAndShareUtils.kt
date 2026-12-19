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

    fun exportExamPdf(
        context: Context, destination: Uri, title: String, subject: String, classTitle: String,
        examDate: String, durationMinutes: Int, totalScore: Float, instructions: String,
        questions: List<ir.moalemyar.app.data.local.ExamQuestionDetailRecord>, includeAnswerKey: Boolean,
        settings: ExamPdfSettings = ExamPdfSettings(),
        outputStream: OutputStream? = null
    ) {
        require(questions.isNotEmpty()) { "این آزمون هنوز سؤالی ندارد." }
        val w = 595
        val h = 842
        val margin = if (settings.compactMargins) 27f else 38f
        val contentW = (w - margin * 2).toInt()
        val scale = settings.fontScale.coerceIn(0.9f, 1.2f)
        fun printColor(color: Int): Int = if (!settings.grayscale) color else {
            val gray = (Color.red(color) * 0.299 + Color.green(color) * 0.587 + Color.blue(color) * 0.114).toInt()
            Color.rgb(gray, gray, gray)
        }
        val font = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull() ?: Typeface.DEFAULT
        val heading = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = printColor(Color.rgb(0,61,51)); textSize = 17f * scale; typeface = Typeface.create(font, Typeface.BOLD) }
        val meta = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = printColor(Color.rgb(65,82,73)); textSize = 10f * scale; typeface = font }
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = printColor(Color.rgb(25,30,27)); textSize = 11.5f * scale; typeface = font }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = printColor(Color.rgb(190,202,196)); style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = printColor(Color.rgb(194,157,69)); strokeWidth = 1.2f }
        val logoBitmap = settings.logoUri.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching {
                val logoUri = Uri.parse(raw)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(logoUri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
                context.contentResolver.openInputStream(logoUri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
        val doc = PdfDocument()
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var pageNo = 0
        var y = margin
        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w,h,pageNo).create())
            canvas = page!!.canvas
            canvas!!.drawColor(Color.WHITE)
            canvas!!.drawRoundRect(20f,20f,w-20f,h-20f,5f,5f,border)
            canvas!!.drawLine(margin,h-35f,w-margin,h-35f,gold)
            canvas!!.drawText("معلم‌یار  •  " + pageNo.toPersianDigits(), margin, h-23f, meta)
            y = margin
        }
        fun layout(text: String, paint: TextPaint): StaticLayout =
            StaticLayout.Builder.obtain(text,0,text.length,paint,contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(3f,1.12f).build()
        fun draw(text: String, paint: TextPaint, gap: Float = 6f) {
            if (text.isBlank()) return
            val l = layout(text.toPersianDigits(),paint)
            if (y + l.height > h-48f) newPage()
            canvas!!.save(); canvas!!.translate(margin,y); l.draw(canvas!!); canvas!!.restore()
            y += l.height + gap
        }
        fun header() {
            if (logoBitmap != null) {
                val ratio = minOf(52f / logoBitmap.width.coerceAtLeast(1), 42f / logoBitmap.height.coerceAtLeast(1))
                val logoW = logoBitmap.width * ratio
                val logoH = logoBitmap.height * ratio
                val left = (w - logoW) / 2f
                val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    if (settings.grayscale) colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                canvas!!.drawBitmap(logoBitmap, null, RectF(left, y, left + logoW, y + logoH), logoPaint)
                y += logoH + 5f
            }
            if (settings.schoolName.isNotBlank()) draw(settings.schoolName,meta,3f)
            draw(title,heading,4f)
            draw("درس: " + subject.ifBlank { "عمومی" } + "   |   کلاس: " + classTitle + "   |   تاریخ: " + examDate,meta,3f)
            draw("مدت: " + durationMinutes.toPersianDigits() + " دقیقه   |   بارم کل: " + totalScore.toString().removeSuffix(".0").toPersianDigits(),meta,8f)
            canvas!!.drawLine(margin,y,w-margin,y,gold); y += 12f
        }
        try {
            newPage()
            header()
            val info = "نام و نام خانوادگی: ........................................     شماره: ................"
            val infoLayout = layout(info,body)
            if (y + infoLayout.height + 12f > h-48f) newPage()
            canvas!!.drawRoundRect(margin,y,w-margin,y+infoLayout.height+12f,6f,6f,border)
            canvas!!.save(); canvas!!.translate(margin+7f,y+5f); infoLayout.draw(canvas!!); canvas!!.restore()
            y += infoLayout.height + 20f
            if (instructions.isNotBlank()) { draw("دستورالعمل آزمون",heading,3f); draw(instructions,body,10f) }
            questions.forEachIndexed { index,q ->
                val opts = q.optionsText.split(Regex("[\\n|]+")).map { it.trim() }.filter { it.isNotBlank() }
                val stem = q.questionText.substringBefore("\n").ifBlank { q.questionText }
                val question = (index+1).toPersianDigits() + ". " + stem + "  (" + q.score.toString().removeSuffix(".0").toPersianDigits() + " نمره)"
                val qLayout = layout(question,heading)
                val optLayouts = opts.map { layout("◯  " + it,body) }
                val writing = if (q.questionType == "essay") 55f else if (q.questionType == "short") 35f else 0f
                val needed = qLayout.height + optLayouts.sumOf { it.height.toDouble() }.toFloat() + writing + 22f
                if (y + needed > h-48f && y > margin+80f) newPage()
                canvas!!.save(); canvas!!.translate(margin,y); qLayout.draw(canvas!!); canvas!!.restore()
                y += qLayout.height + 5f
                optLayouts.forEach { l -> canvas!!.save(); canvas!!.translate(margin+12f,y); l.draw(canvas!!); canvas!!.restore(); y += l.height+2f }
                if (writing > 0f) {
                    draw("پاسخ:",meta,2f)
                    canvas!!.drawLine(margin+8f,y+17f,w-margin-8f,y+17f,border)
                    if (writing > 40f) canvas!!.drawLine(margin+8f,y+38f,w-margin-8f,y+38f,border)
                    y += writing
                }
                y += 10f
            }
            if (includeAnswerKey && questions.any { it.answerText.isNotBlank() }) {
                newPage(); header(); draw("پاسخ‌نامه ویژه آموزگار",heading,12f)
                questions.forEachIndexed { index,q ->
                    if (q.answerText.isNotBlank()) draw("سؤال " + (index+1).toPersianDigits() + ": " + q.answerText,body,9f)
                }
            }
            page?.let { doc.finishPage(it) }
            if (outputStream != null) outputStream.use { doc.writeTo(it) }
            else context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
                ?: error("امکان ذخیره فایل PDF وجود ندارد.")
        } finally {
            doc.close()
            logoBitmap?.recycle()
        }
    }


    fun createExamPreviewFile(
        context: Context, title: String, subject: String, classTitle: String,
        examDate: String, durationMinutes: Int, totalScore: Float, instructions: String,
        questions: List<ir.moalemyar.app.data.local.ExamQuestionDetailRecord>,
        includeAnswerKey: Boolean, settings: ExamPdfSettings
    ): File {
        val file = File.createTempFile("moalemyar_exam_preview_", ".pdf", context.cacheDir)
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

    fun renderExamPreviewPage(file: File, pageIndex: Int, targetWidth: Int = 900): Pair<Bitmap, Int> {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                require(renderer.pageCount > 0) { "فایل پیش‌نمایش صفحه‌ای ندارد." }
                val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                renderer.openPage(safeIndex).use { page ->
                    val width = targetWidth.coerceAtLeast(320)
                    val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap to renderer.pageCount
                }
            }
        }
    }

    fun exportStructuredPdf(
        context: Context,
        destination: Uri,
        title: String,
        subtitle: String,
        sections: List<Pair<String, String>>
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#004D40")
            textSize = 18f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#526B5E")
            textSize = 11.5f
            this.typeface = typeface
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00695C")
            textSize = 13f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 11.5f
            this.typeface = typeface
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#C9A23F")
            strokeWidth = 1.5f
        }

        val doc = PdfDocument()
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var y = margin

        fun newPage() {
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            y = margin
        }

        fun drawRtlText(text: String, paint: TextPaint, extraSpacing: Float = 8f) {
            if (text.isBlank()) return
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .setLineSpacing(4f, 1.15f)
                .build()
            if (y + layout.height > pageHeight - margin) {
                newPage()
            }
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + extraSpacing
        }

        drawRtlText(title.toPersianDigits(), titlePaint, 4f)
        if (subtitle.isNotBlank()) {
            drawRtlText(subtitle.toPersianDigits(), subtitlePaint, 8f)
        }
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 14f

        sections.forEach { (secTitle, secBody) ->
            if (secTitle.isNotBlank()) {
                drawRtlText(secTitle.toPersianDigits(), sectionTitlePaint, 4f)
            }
            secBody.lines().forEach { line ->
                if (line.isBlank()) {
                    y += 6f
                } else {
                    drawRtlText(line.toPersianDigits(), bodyPaint, 3f)
                }
            }
            y += 8f
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { out ->
            doc.writeTo(out)
        } ?: error("دسترسی به فایل خروجی برقرار نشد.")
        doc.close()
    }

    fun exportTableChecklistPdf(
        context: Context,
        destination: Uri,
        title: String,
        subtitle: String,
        rowLabels: List<String>,
        columnHeaders: List<String>
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val tableWidth = pageWidth - margin * 2

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#004D40")
            textSize = 16f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 10.5f
            this.typeface = typeface
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#E6F2EF") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#526B5E")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }

        val cols = columnHeaders.size.coerceAtLeast(1)
        val nameColWidth = tableWidth * 0.36f
        val dataColWidth = (tableWidth - nameColWidth) / cols
        val rowHeight = 26f

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var y = margin

        fun drawHeader() {
            val headerText = "${title.toPersianDigits()}\n${subtitle.toPersianDigits()}"
            val headerLayout = StaticLayout.Builder.obtain(
                headerText,
                0,
                headerText.length,
                titlePaint,
                tableWidth.toInt()
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
                .build()
            canvas.save()
            canvas.translate(margin, y)
            headerLayout.draw(canvas)
            canvas.restore()
            y += headerLayout.height + 12f

            canvas.drawRect(margin, y, margin + tableWidth, y + rowHeight, headerBgPaint)
            canvas.drawRect(margin, y, margin + tableWidth, y + rowHeight, borderPaint)

            // Rightmost column is student/row label in RTL
            val labelLeft = margin + tableWidth - nameColWidth
            canvas.drawLine(labelLeft, y, labelLeft, y + rowHeight, borderPaint)
            canvas.drawText("نام / ردیف", labelLeft + nameColWidth - 60f, y + 17f, cellPaint)

            columnHeaders.forEachIndexed { idx, header ->
                val right = labelLeft - idx * dataColWidth
                val left = right - dataColWidth
                canvas.drawLine(left, y, left, y + rowHeight, borderPaint)
                canvas.drawText(header.take(8).toPersianDigits(), left + 6f, y + 17f, cellPaint)
            }
            y += rowHeight
        }

        drawHeader()

        rowLabels.forEachIndexed { index, rowLabel ->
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
            val labelLeft = margin + tableWidth - nameColWidth
            canvas.drawLine(labelLeft, y, labelLeft, y + rowHeight, borderPaint)
            val numbered = "${(index + 1).toPersianDigits()}. $rowLabel"
            canvas.drawText(numbered.take(26).toPersianDigits(), labelLeft + 8f, y + 17f, cellPaint)
            for (c in 0 until cols) {
                val left = labelLeft - (c + 1) * dataColWidth
                canvas.drawLine(left, y, left, y + rowHeight, borderPaint)
            }
            y += rowHeight
        }

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { out ->
            doc.writeTo(out)
        } ?: error("ذخیره فایل PDF انجام نشد.")
        doc.close()
    }

    fun exportImagesToPdf(context: Context, destination: Uri, imageUris: List<Uri>, docTitle: String) {
        require(imageUris.isNotEmpty()) { "حداقل یک تصویر انتخاب کنید." }
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f
        val doc = PdfDocument()

        imageUris.forEachIndexed { index, uri ->
            val bitmap = decodeScaledBitmap(context, uri, 1200, 1600) ?: return@forEachIndexed
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create())
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val availW = pageWidth - margin * 2
            val availH = pageHeight - margin * 2 - 20f
            val scale = minOf(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val left = (pageWidth - drawW) / 2f
            val top = margin + (availH - drawH) / 2f

            canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), null)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                textSize = 10f
            }
            val footer = "${docTitle.ifBlank { "معلم‌یار" }} • صفحه ${(index + 1).toPersianDigits()}"
            canvas.drawText(footer, margin, pageHeight - 12f, footerPaint)

            doc.finishPage(page)
            bitmap.recycle()
        }

        context.contentResolver.openOutputStream(destination)?.use { out ->
            doc.writeTo(out)
        } ?: error("امکان نوشتن فایل PDF وجود ندارد.")
        doc.close()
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

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#003D33")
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
            color = Color.parseColor("#004D40")
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#E3F1ED") }
        val altRowBgPaint = Paint().apply { color = Color.parseColor("#FAF7EE") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#355E52")
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val outerBorderPaint = Paint().apply {
            color = Color.parseColor("#004D40")
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }

        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        fun drawFrame() {
            canvas.drawRect(margin - 6f, margin - 6f, pageWidth - margin + 6f, pageHeight - margin + 6f, outerBorderPaint)
        }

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

        drawFrame()
        var y = margin + 4f

        // ۱. سربرگ رسمی آموزش و پرورش ایران
        canvas.drawRect(margin, y, margin + contentW, y + 54f, headerBgPaint)
        canvas.drawRect(margin, y, margin + contentW, y + 54f, borderPaint)
        val periodLabel = ir.moalemyar.app.data.local.IranianElementaryCurriculum.periodLabelForGrade(data.grade)
        val headerText = buildString {
            appendLine("جمهوری اسلامی ایران — وزارت آموزش و پرورش")
            append("کارنامه توصیفی پیشرفت تحصیلی $periodLabel ($termTitle${termMonth.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""})")
        }
        drawRtlTextBox(headerText, titlePaint, margin + 8f, y + 6f, contentW - 16f, Layout.Alignment.ALIGN_CENTER)
        y += 60f

        // ۲. کادر مشخصات دانش‌آموز + عکس پرسنلی
        val infoBoxH = 88f
        canvas.drawRect(margin, y, margin + contentW, y + infoBoxH, borderPaint)
        val photoBoxW = 64f
        val photoBoxH = 76f
        val photoLeft = margin + 8f
        val photoTop = y + 6f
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

        val infoLeft = photoLeft + photoBoxW + 10f
        val infoWidth = contentW - photoBoxW - 24f
        val studentFullName = "${data.student.firstName} ${data.student.lastName}"
        val infoSummary = buildString {
            appendLine("نام و نام خانوادگی: $studentFullName     |     نام ولی: ${data.student.parentName.ifBlank { "—" }}")
            appendLine("کلاس: ${data.classTitle}     |     پایه: ${data.grade.ifBlank { "ابتدایی" }}     |     سال تحصیلی: ${data.schoolYear.ifBlank { "—" }}")
            val idBirth = listOfNotNull(
                data.student.nationalId.takeIf { it.isNotBlank() }?.let { "کد ملی: $it" },
                data.student.birthDate.takeIf { it.isNotBlank() }?.let { "تولد: $it" }
            ).joinToString("     |     ")
            if (idBirth.isNotBlank()) appendLine(idBirth)
            append("آموزشگاه: ${schoolName.ifBlank { "—" }}     |     آموزگار: ${teacherName.ifBlank { "—" }}")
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
        val behaviorBoxH = 56f
        canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, headerBgPaint)
        canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, borderPaint)
        val behaviorText = buildString {
            appendLine("ارزشیابی تربیتی و انضباطی:  انضباط: ${data.termRemarks.disciplineLevel}  |  همکاری: ${data.termRemarks.cooperationLevel}  |  بهداشت و نظم: ${data.termRemarks.hygieneLevel}")
            val wpmText = data.readingWpmLatest?.let { "  |  روان‌خوانی: ${it.toPersianDigits()} کلمه/دقیقه" } ?: ""
            append("حضور و غیاب:  حاضر ${data.presentCount.toPersianDigits()}  •  غیبت ${data.absentCount.toPersianDigits()}  •  تأخیر ${data.lateCount.toPersianDigits()}  •  موجه ${data.excusedCount.toPersianDigits()}  •  ستاره‌ها ${data.starCount.toPersianDigits()}$wpmText")
        }
        drawRtlTextBox(behaviorText, bodyPaint, margin + 8f, y + 8f, contentW - 16f)
        y += behaviorBoxH + 8f

        // ۵. نظر کلی آموزگار
        val generalComment = data.termRemarks.generalComment.ifBlank { data.student.notes }.ifBlank { "—" }
        val commentBoxText = "نظر و توصیه کلی آموزگار برای والدین: $generalComment"
        val commentBoxH = maxOf(46f, drawRtlTextBox(commentBoxText, bodyPaint, margin + 8f, y + 6f, contentW - 16f) + 14f)
        canvas.drawRect(margin, y, margin + contentW, y + commentBoxH, borderPaint)
        y += commentBoxH + 14f

        // ۶. امضاها
        val sigText = "امضای آموزگار مربوطه: ....................       مهر و امضای مدیر آموزشگاه: ....................       رؤیت و امضای ولی: ...................."
        drawRtlTextBox(sigText, subtitlePaint, margin + 8f, y, contentW - 16f, Layout.Alignment.ALIGN_CENTER)

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره کارنامه رسمی PDF انجام نشد.")
        doc.close()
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

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#003D33")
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
            color = Color.parseColor("#004D40")
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#E3F1ED") }
        val altRowBgPaint = Paint().apply { color = Color.parseColor("#FAF7EE") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#355E52")
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val outerBorderPaint = Paint().apply {
            color = Color.parseColor("#004D40")
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }

        val doc = PdfDocument()
        var globalPageNum = 1

        allCards.forEachIndexed { studentIdx, data ->
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, globalPageNum).create())
            var canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            fun drawFrame() {
                canvas.drawRect(margin - 6f, margin - 6f, pageWidth - margin + 6f, pageHeight - margin + 6f, outerBorderPaint)
            }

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

            drawFrame()
            var y = margin + 4f

            // ۱. سربرگ رسمی
            canvas.drawRect(margin, y, margin + contentW, y + 54f, headerBgPaint)
            canvas.drawRect(margin, y, margin + contentW, y + 54f, borderPaint)
            val periodLabel = ir.moalemyar.app.data.local.IranianElementaryCurriculum.periodLabelForGrade(data.grade)
            val headerText = buildString {
                appendLine("جمهوری اسلامی ایران — وزارت آموزش و پرورش")
                append("کارنامه توصیفی پیشرفت تحصیلی $periodLabel ($termTitle) — دانش‌آموز ${(studentIdx + 1).toPersianDigits()} از ${allCards.size.toPersianDigits()}")
            }
            drawRtlTextBox(headerText, titlePaint, margin + 8f, y + 6f, contentW - 16f, Layout.Alignment.ALIGN_CENTER)
            y += 60f

            // ۲. مشخصات و عکس
            val infoBoxH = 88f
            canvas.drawRect(margin, y, margin + contentW, y + infoBoxH, borderPaint)
            val photoBoxW = 64f
            val photoBoxH = 76f
            val photoLeft = margin + 8f
            val photoTop = y + 6f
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

            val infoLeft = photoLeft + photoBoxW + 10f
            val infoWidth = contentW - photoBoxW - 24f
            val studentFullName = "${data.student.firstName} ${data.student.lastName}"
            val infoSummary = buildString {
                appendLine("نام و نام خانوادگی: $studentFullName     |     نام ولی: ${data.student.parentName.ifBlank { "—" }}")
                appendLine("کلاس: ${data.classTitle}     |     پایه: ${data.grade.ifBlank { "ابتدایی" }}     |     سال تحصیلی: ${data.schoolYear.ifBlank { "—" }}")
                val idBirth = listOfNotNull(
                    data.student.nationalId.takeIf { it.isNotBlank() }?.let { "کد ملی: $it" },
                    data.student.birthDate.takeIf { it.isNotBlank() }?.let { "تولد: $it" }
                ).joinToString("     |     ")
                if (idBirth.isNotBlank()) appendLine(idBirth)
                append("آموزشگاه: ${schoolName.ifBlank { "—" }}     |     آموزگار: ${teacherName.ifBlank { "—" }}")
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
            val behaviorBoxH = 56f
            canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, headerBgPaint)
            canvas.drawRect(margin, y, margin + contentW, y + behaviorBoxH, borderPaint)
            val behaviorText = buildString {
                appendLine("ارزشیابی تربیتی و انضباطی:  انضباط: ${data.termRemarks.disciplineLevel}  |  همکاری: ${data.termRemarks.cooperationLevel}  |  بهداشت و نظم: ${data.termRemarks.hygieneLevel}")
                val wpmText = data.readingWpmLatest?.let { "  |  روان‌خوانی: ${it.toPersianDigits()} کلمه/دقیقه" } ?: ""
                append("حضور و غیاب:  حاضر ${data.presentCount.toPersianDigits()}  •  غیبت ${data.absentCount.toPersianDigits()}  •  تأخیر ${data.lateCount.toPersianDigits()}  •  موجه ${data.excusedCount.toPersianDigits()}  •  ستاره‌ها ${data.starCount.toPersianDigits()}$wpmText")
            }
            drawRtlTextBox(behaviorText, bodyPaint, margin + 8f, y + 8f, contentW - 16f)
            y += behaviorBoxH + 8f

            // ۵. نظر کلی آموزگار
            val generalComment = data.termRemarks.generalComment.ifBlank { data.student.notes }.ifBlank { "—" }
            val commentBoxText = "نظر و توصیه کلی آموزگار برای والدین: $generalComment"
            val commentBoxH = maxOf(46f, drawRtlTextBox(commentBoxText, bodyPaint, margin + 8f, y + 6f, contentW - 16f) + 14f)
            canvas.drawRect(margin, y, margin + contentW, y + commentBoxH, borderPaint)
            y += commentBoxH + 14f

            // ۶. امضاها
            val sigText = "امضای آموزگار مربوطه: ....................       مهر و امضای مدیر آموزشگاه: ....................       رؤیت و امضای ولی: ...................."
            drawRtlTextBox(sigText, subtitlePaint, margin + 8f, y, contentW - 16f, Layout.Alignment.ALIGN_CENTER)

            doc.finishPage(page)
            globalPageNum++
        }

        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره کارنامه‌های کلاسی PDF انجام نشد.")
        doc.close()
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

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val outerGoldPaint = Paint().apply {
            color = Color.parseColor("#C9A23F")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val innerEmeraldPaint = Paint().apply {
            color = Color.parseColor("#004D40")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#526B5E")
            textSize = 12f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#003D33")
            textSize = 23f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val hadithPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9A23F")
            textSize = 10.5f
            this.typeface = typeface
        }
        val leadPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 13.5f
            this.typeface = typeface
        }
        val studentNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#004D40")
            textSize = 25f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#526B5E")
            textSize = 13f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val awardTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9A23F")
            textSize = 16f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#171D19")
            textSize = 12.5f
            this.typeface = typeface
        }
        val poemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#004D40")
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
        drawRtlTextBox("« به نام خداوند لوح و قلم »", bismillahPaint, margin + 16f, y, contentW - 32f, Layout.Alignment.ALIGN_CENTER)
        y += 24f

        drawRtlTextBox("لـوح تـقـدیـر و تـشـویـق دانـش‌آمـوزی", titlePaint, margin + 16f, y, contentW - 32f, Layout.Alignment.ALIGN_CENTER)
        y += 34f

        drawRtlTextBox("« مَن لَم یَشکُرِ المَخلوقَ لَم یَشکُرِ الخالِق »", hadithPaint, margin + 16f, y, contentW - 32f, Layout.Alignment.ALIGN_CENTER)
        y += 24f

        // Separator line
        val sepLinePaint = Paint().apply {
            color = Color.parseColor("#C9A23F")
            strokeWidth = 1.2f
        }
        canvas.drawLine(pageWidth / 2f - 140f, y, pageWidth / 2f + 140f, y, sepLinePaint)
        y += 18f

        drawRtlTextBox(
            "به پاس قدردانی از تلاش‌های صادقانه، ادب، انضباط و شایستگی‌های تحصیلی، این لوح تقدیر تقدیم می‌شود به:",
            leadPaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER
        )
        y += 28f

        // Student name in large prominent font
        drawRtlTextBox(studentName, studentNamePaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
        y += 36f

        drawRtlTextBox(
            "دانش‌آموز کوشای کلاس $classTitle  |  آموزشگاه $schoolName".toPersianDigits(),
            metaPaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER
        )
        y += 26f

        drawRtlTextBox("« $awardTitle »", awardTitlePaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
        y += 24f

        val finalDesc = description.ifBlank {
            "با آرزوی درخشش مستمر و پیمودن پله‌های بلند پیروزی و موفقیت در تمامی مراحل زندگی."
        }
        drawRtlTextBox(finalDesc, descPaint, margin + 48f, y, contentW - 96f, Layout.Alignment.ALIGN_CENTER)
        y += 36f

        drawRtlTextBox("« توانـا بود هر که دانـا بود • ز دانـش دل پیـر برنـا بود »", poemPaint, margin + 24f, y, contentW - 48f, Layout.Alignment.ALIGN_CENTER)
        y += 40f

        // Bottom signatures row
        val sigY = pageHeight - margin - 46f
        val colW = contentW / 3f

        drawRtlTextBox("امضای آموزگار محترم:\n${teacherName.ifBlank { "...................." }}", sigPaint, margin + colW * 2, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)
        drawRtlTextBox("تاریخ صدور:\n$dateShamsi".toPersianDigits(), sigPaint, margin + colW, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)
        drawRtlTextBox("مهر و امضای مدیر آموزشگاه:\n....................", sigPaint, margin, sigY, colW - 10f, Layout.Alignment.ALIGN_CENTER)

        doc.finishPage(page)
        context.contentResolver.openOutputStream(destination)?.use { doc.writeTo(it) }
            ?: error("ذخیره لوح تقدیر PDF انجام نشد.")
        doc.close()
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
