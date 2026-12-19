package ir.moalemyar.app.data.local

import org.json.JSONArray
import org.json.JSONObject
import android.util.Xml
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.TreeMap
import java.util.zip.ZipInputStream

/**
 * قالب آفلاین بسته سؤال معلم‌یار.
 * فایل JSON قالب اصلی و CSV قالب جدولی قابل ویرایش در صفحه‌گسترده‌هاست.
 */
data class QuestionPackageDocument(
    val title: String,
    val subject: String,
    val grade: String,
    val questions: List<QuestionPackageItem>
)

data class QuestionPackageItem(
    val subject: String,
    val grade: String,
    val question: String,
    val questionType: String,
    val optionsText: String,
    val answer: String,
    val score: Float,
    val difficulty: String = "medium",
    val topic: String = ""
)

data class QuestionPackageIssue(
    val row: Int,
    val message: String
)

data class QuestionPackageParseResult(
    val document: QuestionPackageDocument?,
    val issues: List<QuestionPackageIssue>
) {
    val isValid: Boolean get() = document != null && issues.isEmpty()
}

object QuestionPackageIO {
    const val FORMAT_VERSION = 1
    const val MAX_QUESTIONS = 5000
    private const val MAX_TEXT_LENGTH = 12000

    fun parseJson(source: String, fallbackTitle: String = "بسته واردشده"): QuestionPackageParseResult {
        return try {
            val root = JSONObject(source)
            val format = root.optString("format", "moalem-yar-question-package")
            if (format != "moalem-yar-question-package") {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "این فایل، بسته سؤال معلم‌یار نیست.")))
            }
            val version = root.optInt("formatVersion", FORMAT_VERSION)
            if (version != FORMAT_VERSION) {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "نسخه قالب فایل پشتیبانی نمی‌شود.")))
            }
            val array = root.optJSONArray("questions")
                ?: return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "فهرست سؤال‌ها در فایل پیدا نشد.")))
            if (array.length() == 0) {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "بسته هیچ سؤالی ندارد.")))
            }
            if (array.length() > MAX_QUESTIONS) {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "حداکثر $MAX_QUESTIONS سؤال در هر بسته مجاز است.")))
            }
            val issues = mutableListOf<QuestionPackageIssue>()
            val questions = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index)
                    if (item == null) {
                        issues += QuestionPackageIssue(index + 1, "ساختار سؤال معتبر نیست.")
                        continue
                    }
                    val parsed = parseItem(
                        subject = item.optString("subject", root.optString("subject")),
                        grade = item.optString("grade", root.optString("grade")),
                        question = item.optString("question"),
                        type = item.optString("type", item.optString("questionType", "short")),
                        options = optionsToText(item.opt("options") ?: item.opt("optionsText")),
                        answer = item.optString("answer"),
                        score = item.optString("score", "1"),
                        difficulty = item.optString("difficulty", "medium"),
                        topic = item.optString("topic", ""),
                        row = index + 1,
                        issues = issues
                    )
                    if (parsed != null) add(parsed)
                }
            }
            if (issues.isNotEmpty()) QuestionPackageParseResult(null, issues)
            else QuestionPackageParseResult(
                QuestionPackageDocument(
                    title = root.optString("title").trim().ifBlank { fallbackTitle },
                    subject = root.optString("subject").trim(),
                    grade = root.optString("grade").trim(),
                    questions = questions
                ),
                emptyList()
            )
        } catch (_: Exception) {
            QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "فایل JSON خراب یا با قالب معلم‌یار ناسازگار است.")))
        }
    }

    fun parseCsv(source: String, fallbackTitle: String = "بسته واردشده"): QuestionPackageParseResult {
        return try {
            val rows = parseCsvRows(source.removePrefix("\uFEFF"))
            if (rows.size < 2) {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "فایل CSV باید یک ردیف عنوان ستون و دست‌کم یک سؤال داشته باشد.")))
            }
            val header = rows.first().map { normalizeHeader(it) }
            val questionIndex = header.indexOfFirst { it in setOf("question", "سوال", "سؤال", "متن سوال", "متن سؤال") }
            if (questionIndex < 0) {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(1, "ستون question یا سؤال در ردیف اول پیدا نشد.")))
            }
            fun col(vararg names: String) = header.indexOfFirst { it in names.toSet() }
            val subjectIndex = col("subject", "درس")
            val gradeIndex = col("grade", "پایه", "پایه تحصیلی")
            val typeIndex = col("type", "questiontype", "نوع", "نوع سوال", "نوع سؤال")
            val optionsIndex = col("options", "گزینه ها", "گزینه‌ها")
            val answerIndex = col("answer", "پاسخ", "پاسخ صحیح")
            val scoreIndex = col("score", "بارم", "نمره")
            val difficultyIndex = col("difficulty", "سطح دشواری", "دشواری")
            val topicIndex = col("topic", "مبحث", "فصل", "موضوع")
            if (rows.size - 1 > MAX_QUESTIONS) {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "حداکثر $MAX_QUESTIONS سؤال در هر بسته مجاز است.")))
            }
            val issues = mutableListOf<QuestionPackageIssue>()
            val questions = buildList {
                rows.drop(1).forEachIndexed { index, cells ->
                    if (cells.all { it.isBlank() }) return@forEachIndexed
                    fun value(at: Int, default: String = "") = if (at >= 0) cells.getOrNull(at).orEmpty() else default
                    val item = parseItem(
                        subject = value(subjectIndex),
                        grade = value(gradeIndex),
                        question = value(questionIndex),
                        type = value(typeIndex, "short"),
                        options = value(optionsIndex),
                        answer = value(answerIndex),
                        score = value(scoreIndex, "1").ifBlank { "1" },
                        difficulty = value(difficultyIndex, "medium").ifBlank { "medium" },
                        topic = value(topicIndex),
                        row = index + 2,
                        issues = issues
                    )
                    if (item != null) add(item)
                }
            }
            if (questions.isEmpty() || issues.isNotEmpty()) QuestionPackageParseResult(null, issues.ifEmpty {
                listOf(QuestionPackageIssue(0, "هیچ سؤال معتبری در فایل پیدا نشد."))
            }) else QuestionPackageParseResult(
                QuestionPackageDocument(
                    fallbackTitle,
                    questions.map { it.subject }.filter { it.isNotBlank() }.distinct().singleOrNull().orEmpty(),
                    questions.map { it.grade }.filter { it.isNotBlank() }.distinct().singleOrNull().orEmpty(),
                    questions
                ),
                emptyList()
            )
        } catch (_: Exception) {
            QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "ساختار CSV قابل خواندن نیست. فایل را با UTF-8 و قالب نمونه ذخیره کنید.")))
        }
    }


    /**
     * واردکردن مستقیم فایل Excel با قالب XLSX (اولین برگه فایل).
     * فقط محتوای لازم workbook خوانده می‌شود و اندازه داده بازشده نیز محدود است.
     */
    fun parseXlsx(source: ByteArray, fallbackTitle: String = "بسته واردشده"): QuestionPackageParseResult {
        if (source.isEmpty()) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "فایل Excel خالی است.")))
        if (source.size > 8 * 1024 * 1024) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "حجم فایل نباید بیشتر از ۸ مگابایت باشد.")))
        return try {
            var sharedStrings = emptyList<String>()
            var workbookBytes: ByteArray? = null
            var relationshipsBytes: ByteArray? = null
            val worksheetBytes = linkedMapOf<String, ByteArray>()
            var expandedBytes = 0
            ZipInputStream(ByteArrayInputStream(source)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val relevant = entry.name == "xl/sharedStrings.xml" ||
                        entry.name == "xl/workbook.xml" ||
                        entry.name == "xl/_rels/workbook.xml.rels" ||
                        entry.name.matches(Regex("xl/worksheets/[^/]+\\.xml"))
                    if (relevant) {
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            expandedBytes += count
                            require(expandedBytes <= 24 * 1024 * 1024) { "محتوای بازشده فایل Excel بیش از حد مجاز است." }
                            output.write(buffer, 0, count)
                        }
                        when {
                            entry.name == "xl/sharedStrings.xml" -> sharedStrings = parseXlsxSharedStrings(output.toByteArray())
                            entry.name == "xl/workbook.xml" -> workbookBytes = output.toByteArray()
                            entry.name == "xl/_rels/workbook.xml.rels" -> relationshipsBytes = output.toByteArray()
                            entry.name.startsWith("xl/worksheets/") -> worksheetBytes[entry.name] = output.toByteArray()
                        }
                    } else {
                        val discardBuffer = ByteArray(8192)
                        while (true) {
                            val count = zip.read(discardBuffer)
                            if (count < 0) break
                            expandedBytes += count
                            require(expandedBytes <= 24 * 1024 * 1024) { "محتوای بازشده فایل Excel بیش از حد مجاز است." }
                        }
                    }
                    zip.closeEntry()
                }
            }
            val firstSheetPath = if (workbookBytes != null && relationshipsBytes != null) {
                parseXlsxFirstSheetPath(workbookBytes!!, relationshipsBytes!!)
            } else null
            val worksheet = firstSheetPath?.let(worksheetBytes::get)
                ?: worksheetBytes["xl/worksheets/sheet1.xml"]
                ?: worksheetBytes.values.firstOrNull()
                ?: return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "برگه اول فایل Excel پیدا نشد.")))
            val rows = parseXlsxWorksheet(worksheet, sharedStrings)
            if (rows.isEmpty()) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "در برگه اول فایل Excel داده‌ای پیدا نشد.")))
            val csv = rows.joinToString("\n") { row ->
                row.joinToString(",") { value ->
                    csvCell(value)
                }
            }
            parseCsv(csv, fallbackTitle)
        } catch (_: Exception) {
            QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "فایل Excel خراب است یا ساختار XLSX آن پشتیبانی نمی‌شود. فایل را با فرمت .xlsx ذخیره کنید.")))
        }
    }

    /**
     * ورود گروهی از متن چسبانده‌شده:
     * - جدول کپی‌شده از Excel/Sheets با سرستون
     * - هر خط به‌عنوان یک سؤال کوتاه
     * - بلوک‌های جداشده با خط خالی با فیلدهای برچسب‌دار
     */
    fun parseBulkText(
        source: String,
        fallbackTitle: String = "سؤال‌های واردشده",
        defaultSubject: String = "",
        defaultGrade: String = ""
    ): QuestionPackageParseResult {
        val normalized = source.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isBlank()) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "متنی برای تبدیل به سؤال وارد نشده است.")))
        if (normalized.length > 8 * 1024 * 1024) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "متن واردشده بیش از ۸ مگابایت است.")))
        val firstLine = normalized.lineSequence().firstOrNull().orEmpty()
        if ('\t' in firstLine) {
            val headers = firstLine.split('\t').map(::normalizeHeader)
            if (headers.any { it in setOf("question", "سوال", "سؤال", "متن سوال", "متن سؤال") }) {
                val rows = parseCsvRows(normalized, '\t')
                val csv = rows.joinToString("\n") { row ->
                    row.joinToString(",") { value -> csvCell(value) }
                }
                return parseCsv(csv, fallbackTitle)
            }
        }

        val rawBlocks = normalized.split(Regex("\\n\\s*\\n+"))
        val structuredLabels = setOf(
            "سوال", "سؤال", "متن سوال", "متن سؤال", "question", "درس", "subject",
            "پایه", "پایه تحصیلی", "grade", "نوع", "نوع سوال", "نوع سؤال", "type",
            "گزینه", "گزینه ها", "گزینه های", "گزینه‌های", "options", "پاسخ",
            "پاسخ صحیح", "answer", "بارم", "نمره", "score", "سطح دشواری", "دشواری", "difficulty", "مبحث", "فصل", "موضوع", "topic"
        )
        val hasStructuredLabels = normalized.lineSequence().any { line ->
            val separator = line.indexOf(':').takeIf { it > 0 } ?: line.indexOf('：').takeIf { it > 0 }
            separator != null && normalizeHeader(line.substring(0, separator)) in structuredLabels
        }
        val blocks = if (rawBlocks.size == 1 && !hasStructuredLabels) {
            normalized.lines().map { it.trim() }.filter { it.isNotBlank() }
        } else rawBlocks.map { it.trim() }.filter { it.isNotBlank() }

        if (blocks.size > MAX_QUESTIONS) {
            return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "حداکثر $MAX_QUESTIONS سؤال در هر بار ورود مجاز است.")))
        }

        val issues = mutableListOf<QuestionPackageIssue>()
        val questions = mutableListOf<QuestionPackageItem>()
        blocks.forEachIndexed { index, block ->
            val fields = linkedMapOf<String, String>()
            val freeLines = mutableListOf<String>()
            block.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
                val separator = line.indexOf(':').takeIf { it > 0 } ?: line.indexOf('：').takeIf { it > 0 }
                if (separator != null) {
                    val key = normalizeHeader(line.substring(0, separator))
                    val value = line.substring(separator + 1).trim()
                    if (key in setOf("سوال", "سؤال", "متن سوال", "متن سؤال", "question", "درس", "subject", "پایه", "پایه تحصیلی", "grade", "نوع", "نوع سوال", "نوع سؤال", "type", "گزینه", "گزینه ها", "گزینه های", "گزینه‌های", "options", "پاسخ", "پاسخ صحیح", "answer", "بارم", "نمره", "score", "سطح دشواری", "دشواری", "difficulty")) {
                        fields[key] = value
                    } else freeLines += line
                } else {
                    freeLines += line
                }
            }
            val question = fields.entries.firstOrNull { it.key in setOf("سوال", "سؤال", "متن سوال", "متن سؤال", "question") }?.value
                ?: freeLines.joinToString("\n").replace(Regex("^\\s*(?:سؤال?\\s*)?[0-9۰-۹٠-٩]+[.)、-]\\s*"), "")
            fun field(vararg keys: String) = fields.entries.firstOrNull { it.key in keys.toSet() }?.value.orEmpty()
            val item = parseItem(
                subject = field("درس", "subject").ifBlank { defaultSubject },
                grade = field("پایه", "پایه تحصیلی", "grade").ifBlank { defaultGrade },
                question = question,
                type = field("نوع", "نوع سوال", "نوع سؤال", "type").ifBlank { "short" },
                options = field("گزینه", "گزینه ها", "گزینه‌های", "options"),
                answer = field("پاسخ", "پاسخ صحیح", "answer"),
                score = field("بارم", "نمره", "score").ifBlank { "1" },
                difficulty = field("سطح دشواری", "دشواری", "difficulty").ifBlank { "medium" },
                topic = field("مبحث", "فصل", "موضوع", "topic"),
                row = index + 1,
                issues = issues
            )
            if (item != null) questions += item
        }
        if (issues.isNotEmpty()) return QuestionPackageParseResult(null, issues)
        if (questions.isEmpty()) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "هیچ سؤال معتبری در متن پیدا نشد.")))
        return QuestionPackageParseResult(
            QuestionPackageDocument(fallbackTitle, defaultSubject, defaultGrade, questions),
            emptyList()
        )
    }

    private fun parseXlsxFirstSheetPath(workbookXml: ByteArray, relationshipsXml: ByteArray): String? {
        val workbookParser = Xml.newPullParser()
        workbookParser.setInput(ByteArrayInputStream(workbookXml), "UTF-8")
        var firstRelationshipId: String? = null
        var event = workbookParser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG && workbookParser.name == "sheet") {
                firstRelationshipId =
                    workbookParser.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                        ?: workbookParser.getAttributeValue(null, "r:id")
                if (!firstRelationshipId.isNullOrBlank()) break
            }
            event = workbookParser.next()
        }
        if (firstRelationshipId.isNullOrBlank()) return null

        val relationshipParser = Xml.newPullParser()
        relationshipParser.setInput(ByteArrayInputStream(relationshipsXml), "UTF-8")
        var target: String? = null
        event = relationshipParser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG && relationshipParser.name == "Relationship") {
                val id = relationshipParser.getAttributeValue(null, "Id")
                if (id == firstRelationshipId) {
                    target = relationshipParser.getAttributeValue(null, "Target")
                    break
                }
            }
            event = relationshipParser.next()
        }
        val value = target?.replace('\\', '/')?.removePrefix("/") ?: return null
        return if (value.startsWith("xl/")) value else "xl/" + value
    }

    private fun parseXlsxSharedStrings(xml: ByteArray): List<String> {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val values = mutableListOf<String>()
        var insideString = false
        var current = StringBuilder()
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { insideString = true; current = StringBuilder() }
                    "t" -> if (insideString) current.append(parser.nextText())
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> if (parser.name == "si" && insideString) {
                    values += current.toString()
                    insideString = false
                }
            }
            event = parser.next()
        }
        return values
    }

    private fun parseXlsxWorksheet(xml: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val rows = mutableListOf<List<String>>()
        var rowCells = TreeMap<Int, String>()
        var cellReference = ""
        var cellType = ""
        var cellValue = StringBuilder()
        var insideCell = false
        var rowNumber = 0
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            when (event) {
                org.xmlpull.v1.XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> {
                        rowCells = TreeMap()
                        rowNumber = parser.getAttributeValue(null, "r")?.toIntOrNull() ?: (rows.size + 1)
                    }
                    "c" -> {
                        insideCell = true
                        cellReference = parser.getAttributeValue(null, "r").orEmpty()
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        cellValue = StringBuilder()
                    }
                    "v", "t" -> if (insideCell) cellValue.append(parser.nextText())
                }
                org.xmlpull.v1.XmlPullParser.END_TAG -> when (parser.name) {
                    "c" -> {
                        val column = xlsxColumnIndex(cellReference)
                        if (column >= 0) {
                            val raw = cellValue.toString()
                            val value = if (cellType == "s") sharedStrings.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
                            rowCells[column] = value
                        }
                        insideCell = false
                    }
                    "row" -> {
                        if (rowCells.isNotEmpty()) {
                            val lastColumn = rowCells.lastKey()
                            rows += (0..lastColumn).map { rowCells[it].orEmpty() }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun xlsxColumnIndex(reference: String): Int {
        var result = 0
        var found = false
        for (char in reference) {
            if (char.isLetter()) {
                found = true
                result = result * 26 + (char.uppercaseChar() - 'A' + 1)
            } else break
        }
        return if (found) result - 1 else -1
    }

    fun toJson(document: QuestionPackageDocument): String {
        val root = JSONObject()
            .put("format", "moalem-yar-question-package")
            .put("formatVersion", FORMAT_VERSION)
            .put("title", document.title)
            .put("subject", document.subject)
            .put("grade", document.grade)
        val items = JSONArray()
        document.questions.forEach { q ->
            items.put(
                JSONObject()
                    .put("subject", q.subject)
                    .put("grade", q.grade)
                    .put("question", q.question)
                    .put("type", q.questionType)
                    .put("options", q.optionsText)
                    .put("answer", q.answer)
                    .put("score", q.score.toDouble())
                    .put("difficulty", q.difficulty)
                    .put("topic", q.topic)
            )
        }
        root.put("questions", items)
        return root.toString(2)
    }

    fun csvTemplate(): String = buildString {
        append('\uFEFF')
        appendLine("subject,grade,question,type,options,answer,score,difficulty,topic")
        appendLine("\"ریاضی\",\"سوم\",\"حاصل ۳ × ۴ چیست؟\",\"mcq\",\"۱۲|۱۴|۱۶|۱۸\",\"۱۲\",\"۱\",\"medium\",\"اعداد\"")
    }

    private fun parseItem(
        subject: String,
        grade: String,
        question: String,
        type: String,
        options: String,
        answer: String,
        score: String,
        difficulty: String = "medium",
        topic: String = "",
        row: Int,
        issues: MutableList<QuestionPackageIssue>
    ): QuestionPackageItem? {
        val q = question.trim()
        if (q.isBlank()) {
            issues += QuestionPackageIssue(row, "متن سؤال خالی است.")
            return null
        }
        if (q.length > MAX_TEXT_LENGTH || options.length > MAX_TEXT_LENGTH || answer.length > 2000) {
            issues += QuestionPackageIssue(row, "طول یکی از فیلدهای سؤال بیش از حد مجاز است.")
            return null
        }
        val rawType = type.trim().ifBlank { "short" }
        val normalizedType = when (rawType.lowercase(Locale.ROOT).replace("‌", " ").replace(Regex("\\s+"), " ")) {
            "mcq", "multiple choice", "تستی", "چهارگزینه ای", "چهارگزینه‌ای" -> "mcq"
            "short", "short answer", "کوتاه پاسخ", "کوتاه‌پاسخ" -> "short"
            "essay", "descriptive", "تشریحی" -> "essay"
            else -> ""
        }
        if (normalizedType.isBlank()) {
            issues += QuestionPackageIssue(row, "نوع سؤال باید یکی از تستی، کوتاه‌پاسخ یا تشریحی باشد.")
            return null
        }
        if (normalizedType == "mcq" && options.isBlank()) {
            issues += QuestionPackageIssue(row, "برای سؤال تستی، گزینه‌ها را وارد کنید.")
            return null
        }
        val normalizedScore = normalizeDigits(score.trim()).replace(',', '.').toFloatOrNull()
        if (normalizedScore == null || !normalizedScore.isFinite() || normalizedScore !in 0.25f..1000f) {
            issues += QuestionPackageIssue(row, "بارم باید عددی بین ۰٫۲۵ تا ۱۰۰۰ باشد.")
            return null
        }
        val normalizedDifficulty = when (difficulty.trim().lowercase(Locale.ROOT)) {
            "easy", "آسان" -> "easy"
            "hard", "دشوار", "سخت" -> "hard"
            "medium", "متوسط", "" -> "medium"
            else -> {
                issues += QuestionPackageIssue(row, "سطح دشواری باید آسان، متوسط یا دشوار باشد.")
                return null
            }
        }
        return QuestionPackageItem(
            subject = subject.trim().take(100),
            grade = grade.trim().take(40),
            question = q,
            questionType = normalizedType,
            optionsText = options.trim(),
            answer = answer.trim(),
            score = normalizedScore,
            difficulty = normalizedDifficulty,
            topic = topic.trim().take(100)
        )
    }

    private fun optionsToText(value: Any?): String = when (value) {
        is JSONArray -> (0 until value.length()).joinToString("|") { value.optString(it) }
        is String -> value
        else -> ""
    }

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
    private fun normalizeHeader(value: String): String =
        value.trim().lowercase(Locale.ROOT).replace("_", "").replace("-", "").replace("‌", " ").replace(Regex("\\s+"), " ")

    private fun normalizeDigits(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            append(
                when (ch) {
                    in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                    in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                    else -> ch
                }
            )
        }
    }

    /** CSV parser with escaped quotes and embedded newlines. */
    private fun parseCsvRows(source: String, forcedDelimiter: Char? = null): List<List<String>> {
        val delimiter = forcedDelimiter ?: detectDelimiter(source)
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < source.length) {
            val ch = source[i]
            when {
                ch == '"' && quoted && i + 1 < source.length && source[i + 1] == '"' -> {
                    cell.append('"'); i++
                }
                ch == '"' -> quoted = !quoted
                ch == delimiter && !quoted -> {
                    row += cell.toString(); cell.setLength(0)
                }
                (ch == '\n' || ch == '\r') && !quoted -> {
                    row += cell.toString(); cell.setLength(0)
                    if (row.any { it.isNotBlank() }) rows += row
                    row = mutableListOf()
                    if (ch == '\r' && i + 1 < source.length && source[i + 1] == '\n') i++
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (quoted) throw IllegalArgumentException("Unclosed quoted CSV field")
        row += cell.toString()
        if (row.any { it.isNotBlank() }) rows += row
        return rows
    }

    private fun detectDelimiter(source: String): Char {
        var quoted = false
        var commas = 0
        var semicolons = 0
        for (ch in source.takeWhile { it != '\n' && it != '\r' }) {
            if (ch == '"') quoted = !quoted
            else if (!quoted && ch == ',') commas++
            else if (!quoted && ch == ';') semicolons++
        }
        return if (semicolons > commas) ';' else ','
    }
}
