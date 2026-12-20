package ir.moalemyar.app.data.local

import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale
import java.util.TreeMap
import java.util.zip.ZipInputStream

/**
 * قالب آفلاین بسته سؤال معلم‌یار.
 * فایل JSON قالب اصلی و CSV/XLSX قالب جدولی قابل ویرایش در صفحه‌گسترده‌هاست.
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

    private val KEY_QUESTION = setOf("سوال", "سؤال", "متن سوال", "متن سؤال", "question")
    private val KEY_SUBJECT = setOf("درس", "subject")
    private val KEY_GRADE = setOf("پایه", "پایه تحصیلی", "grade")
    private val KEY_TYPE = setOf("نوع", "نوع سوال", "نوع سؤال", "type", "questiontype")
    private val KEY_OPTIONS = setOf("گزینه", "گزینه ها", "گزینه های", "options")
    private val KEY_ANSWER = setOf("پاسخ", "پاسخ صحیح", "answer")
    private val KEY_SCORE = setOf("بارم", "نمره", "score")
    private val KEY_DIFFICULTY = setOf("سطح دشواری", "دشواری", "difficulty")
    private val KEY_TOPIC = setOf("مبحث", "فصل", "موضوع", "topic")

    private val STRUCTURED_FIELD_KEYS: Set<String> =
        KEY_QUESTION + KEY_SUBJECT + KEY_GRADE + KEY_TYPE + KEY_OPTIONS +
            KEY_ANSWER + KEY_SCORE + KEY_DIFFICULTY + KEY_TOPIC

    fun questionTypeLabel(code: String): String = when (code.trim().lowercase(Locale.ROOT)) {
        "mcq" -> "تستی"
        "essay" -> "تشریحی"
        else -> "کوتاه‌پاسخ"
    }

    fun difficultyLabel(code: String): String = when (code.trim().lowercase(Locale.ROOT)) {
        "easy" -> "آسان"
        "hard" -> "دشوار"
        else -> "متوسط"
    }

    /**
     * رمزگشایی ایمن فایل‌های CSV:
     * ابتدا UTF-8 سخت‌گیرانه بررسی می‌شود و در صورت نامعتبر بودن بایت‌ها
     * (مثلاً فایل‌های Save As CSV معمولی اکسل ویندوز)، به Windows-1256 بازمی‌گردد.
     */
    fun decodeCsvBytes(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val withoutBom = if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            bytes.copyOfRange(3, bytes.size)
        } else {
            bytes
        }
        return try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(withoutBom))
                .toString()
        } catch (_: Exception) {
            runCatching {
                String(withoutBom, Charset.forName("windows-1256"))
            }.getOrElse {
                String(withoutBom, Charsets.UTF_8)
            }
        }
    }

    fun parseJson(source: String, fallbackTitle: String = "بسته واردشده"): QuestionPackageParseResult {
        return try {
            val root = JSONObject(source.removePrefix("\uFEFF"))
            val format = safeOptString(root, "format", "moalem-yar-question-package")
            if (format != "moalem-yar-question-package") {
                return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "این فایل، بسته سؤال معلم‌یار نیست.")))
            }
            val version = if (root.has("formatVersion") && !root.isNull("formatVersion")) {
                root.optInt("formatVersion", FORMAT_VERSION)
            } else {
                FORMAT_VERSION
            }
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
            val rootSubject = safeOptString(root, "subject")
            val rootGrade = safeOptString(root, "grade")
            val issues = mutableListOf<QuestionPackageIssue>()
            val questions = buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index)
                    if (item == null) {
                        issues += QuestionPackageIssue(index + 1, "ساختار سؤال معتبر نیست.")
                        continue
                    }
                    val optionsRaw = when {
                        item.has("options") && !item.isNull("options") -> item.opt("options")
                        item.has("optionsText") && !item.isNull("optionsText") -> item.opt("optionsText")
                        else -> null
                    }
                    val itemType = safeOptString(item, "type").ifBlank {
                        safeOptString(item, "questionType", "short")
                    }
                    val parsed = parseItem(
                        subject = safeOptString(item, "subject").ifBlank { rootSubject },
                        grade = safeOptString(item, "grade").ifBlank { rootGrade },
                        question = safeOptString(item, "question"),
                        type = itemType,
                        options = optionsToText(optionsRaw),
                        answer = safeOptString(item, "answer"),
                        score = safeOptString(item, "score", "1").ifBlank { "1" },
                        difficulty = safeOptString(item, "difficulty", "medium").ifBlank { "medium" },
                        topic = safeOptString(item, "topic"),
                        row = index + 1,
                        issues = issues
                    )
                    if (parsed != null) add(parsed)
                }
            }
            if (issues.isNotEmpty()) QuestionPackageParseResult(null, issues)
            else QuestionPackageParseResult(
                QuestionPackageDocument(
                    title = safeOptString(root, "title").trim().ifBlank { fallbackTitle },
                    subject = rootSubject.trim(),
                    grade = rootGrade.trim(),
                    questions = questions
                ),
                emptyList()
            )
        } catch (_: Exception) {
            QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "فایل JSON خراب یا با قالب معلم‌یار ناسازگار است.")))
        }
    }

    fun parseCsv(
        source: String,
        fallbackTitle: String = "بسته واردشده",
        defaultSubject: String = "",
        defaultGrade: String = ""
    ): QuestionPackageParseResult {
        return try {
            val rows = parseCsvRowsWithLineNumbers(source.removePrefix("\uFEFF"))
            parseTableRows(rows, fallbackTitle, defaultSubject, defaultGrade, "فایل CSV")
        } catch (_: Exception) {
            QuestionPackageParseResult(
                null,
                listOf(QuestionPackageIssue(0, "ساختار CSV قابل خواندن نیست. فایل را با UTF-8 یا قالب نمونه ذخیره کنید."))
            )
        }
    }

    /**
     * واردکردن مستقیم فایل Excel با قالب XLSX (اولین برگه فایل).
     * فقط محتوای لازم workbook خوانده می‌شود و اندازه داده بازشده نیز محدود است.
     */
    fun parseXlsx(
        source: ByteArray,
        fallbackTitle: String = "بسته واردشده",
        defaultSubject: String = "",
        defaultGrade: String = ""
    ): QuestionPackageParseResult {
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
                    val lowerName = entry.name.lowercase(Locale.ROOT)
                    val relevant = lowerName == "xl/sharedstrings.xml" ||
                        lowerName == "xl/workbook.xml" ||
                        lowerName == "xl/_rels/workbook.xml.rels" ||
                        lowerName.matches(Regex("xl/worksheets/[^/]+\\.xml"))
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
                            lowerName == "xl/sharedstrings.xml" -> sharedStrings = parseXlsxSharedStrings(output.toByteArray())
                            lowerName == "xl/workbook.xml" -> workbookBytes = output.toByteArray()
                            lowerName == "xl/_rels/workbook.xml.rels" -> relationshipsBytes = output.toByteArray()
                            lowerName.startsWith("xl/worksheets/") -> worksheetBytes[lowerName] = output.toByteArray()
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
                parseXlsxFirstSheetPath(workbookBytes!!, relationshipsBytes!!)?.lowercase(Locale.ROOT)
            } else null
            val worksheet = firstSheetPath?.let(worksheetBytes::get)
                ?: worksheetBytes["xl/worksheets/sheet1.xml"]
                ?: worksheetBytes.values.firstOrNull()
                ?: return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "برگه اول فایل Excel پیدا نشد.")))
            val rows = parseXlsxWorksheet(worksheet, sharedStrings)
            if (rows.isEmpty()) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "در برگه اول فایل Excel داده‌ای پیدا نشد.")))
            parseTableRows(rows, fallbackTitle, defaultSubject, defaultGrade, "فایل Excel")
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
            if (headers.any { it in KEY_QUESTION }) {
                val rows = parseCsvRowsWithLineNumbers(normalized, '\t')
                return parseTableRows(rows, fallbackTitle, defaultSubject, defaultGrade, "جدول چسبانده‌شده")
            }
        }

        val rawBlocks = normalized.split(Regex("\\n\\s*\\n+"))
        val hasStructuredLabels = normalized.lineSequence().any { line ->
            val separator = line.indexOf(':').takeIf { it > 0 } ?: line.indexOf('：').takeIf { it > 0 }
            separator != null && normalizeHeader(line.substring(0, separator)) in STRUCTURED_FIELD_KEYS
        }
        val blocks = if (rawBlocks.size == 1 && !hasStructuredLabels) {
            normalized.lines().map { it.trim() }.filter { it.isNotBlank() }
        } else {
            rawBlocks.map { it.trim() }.filter { it.isNotBlank() }
        }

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
                    if (key in STRUCTURED_FIELD_KEYS) {
                        fields[key] = value
                    } else {
                        freeLines += line
                    }
                } else {
                    freeLines += line
                }
            }
            fun field(keys: Set<String>) = fields.entries.firstOrNull { it.key in keys }?.value.orEmpty()
            val question = field(KEY_QUESTION).ifBlank {
                freeLines.joinToString("\n")
                    .replace(Regex("^\\s*(?:سؤال?|سوال)\\s*[0-9۰-۹٠-٩]+\\s*[:：.)、-]\\s*"), "")
                    .replace(Regex("^\\s*[0-9۰-۹٠-٩]+[.)、-]\\s*"), "")
            }
            val item = parseItem(
                subject = field(KEY_SUBJECT).ifBlank { defaultSubject },
                grade = field(KEY_GRADE).ifBlank { defaultGrade },
                question = question,
                type = field(KEY_TYPE).ifBlank { "short" },
                options = field(KEY_OPTIONS),
                answer = field(KEY_ANSWER),
                score = field(KEY_SCORE).ifBlank { "1" },
                difficulty = field(KEY_DIFFICULTY).ifBlank { "medium" },
                topic = field(KEY_TOPIC),
                row = index + 1,
                issues = issues
            )
            if (item != null) questions += item
        }
        if (issues.isNotEmpty()) return QuestionPackageParseResult(null, issues)
        if (questions.isEmpty()) return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "هیچ سؤال معتبری در متن پیدا نشد.")))
        return QuestionPackageParseResult(
            QuestionPackageDocument(
                title = fallbackTitle,
                subject = defaultSubject.trim().ifBlank {
                    questions.map { it.subject }.filter { it.isNotBlank() }.distinct().singleOrNull().orEmpty()
                },
                grade = defaultGrade.trim().ifBlank {
                    questions.map { it.grade }.filter { it.isNotBlank() }.distinct().singleOrNull().orEmpty()
                },
                questions = questions
            ),
            emptyList()
        )
    }

    private fun parseTableRows(
        rows: List<Pair<Int, List<String>>>,
        fallbackTitle: String,
        defaultSubject: String,
        defaultGrade: String,
        sourceLabel: String
    ): QuestionPackageParseResult {
        if (rows.size < 2) {
            return QuestionPackageParseResult(
                null,
                listOf(QuestionPackageIssue(0, "$sourceLabel باید یک ردیف عنوان ستون و دست‌کم یک سؤال داشته باشد."))
            )
        }
        val header = rows.first().second.map { normalizeHeader(it) }
        val questionIndex = header.indexOfFirst { it in KEY_QUESTION }
        if (questionIndex < 0) {
            return QuestionPackageParseResult(
                null,
                listOf(QuestionPackageIssue(rows.first().first, "ستون question یا سؤال در ردیف عنوان پیدا نشد."))
            )
        }
        fun col(keys: Set<String>) = header.indexOfFirst { it in keys }
        val subjectIndex = col(KEY_SUBJECT)
        val gradeIndex = col(KEY_GRADE)
        val typeIndex = col(KEY_TYPE)
        val optionsIndex = col(KEY_OPTIONS)
        val answerIndex = col(KEY_ANSWER)
        val scoreIndex = col(KEY_SCORE)
        val difficultyIndex = col(KEY_DIFFICULTY)
        val topicIndex = col(KEY_TOPIC)

        val dataRows = rows.drop(1)
        if (dataRows.size > MAX_QUESTIONS) {
            return QuestionPackageParseResult(null, listOf(QuestionPackageIssue(0, "حداکثر $MAX_QUESTIONS سؤال در هر بسته مجاز است.")))
        }
        val issues = mutableListOf<QuestionPackageIssue>()
        val questions = buildList {
            dataRows.forEach { (rowNum, cells) ->
                if (cells.all { it.isBlank() }) return@forEach
                fun value(at: Int, default: String = "") = if (at >= 0) cells.getOrNull(at).orEmpty() else default
                val item = parseItem(
                    subject = value(subjectIndex).ifBlank { defaultSubject },
                    grade = value(gradeIndex).ifBlank { defaultGrade },
                    question = value(questionIndex),
                    type = value(typeIndex, "short"),
                    options = value(optionsIndex),
                    answer = value(answerIndex),
                    score = value(scoreIndex, "1").ifBlank { "1" },
                    difficulty = value(difficultyIndex, "medium").ifBlank { "medium" },
                    topic = value(topicIndex),
                    row = rowNum,
                    issues = issues
                )
                if (item != null) add(item)
            }
        }
        return if (questions.isEmpty() || issues.isNotEmpty()) {
            QuestionPackageParseResult(
                null,
                issues.ifEmpty { listOf(QuestionPackageIssue(0, "هیچ سؤال معتبری در $sourceLabel پیدا نشد.")) }
            )
        } else {
            QuestionPackageParseResult(
                QuestionPackageDocument(
                    title = fallbackTitle,
                    subject = defaultSubject.trim().ifBlank {
                        questions.map { it.subject }.filter { it.isNotBlank() }.distinct().singleOrNull().orEmpty()
                    },
                    grade = defaultGrade.trim().ifBlank {
                        questions.map { it.grade }.filter { it.isNotBlank() }.distinct().singleOrNull().orEmpty()
                    },
                    questions = questions
                ),
                emptyList()
            )
        }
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
        return normalizeZipPath(target ?: return null)
    }

    private fun normalizeZipPath(target: String): String {
        val raw = target.replace('\\', '/').trim()
        val combined = if (raw.startsWith("/")) raw.removePrefix("/") else "xl/$raw"
        val segments = ArrayDeque<String>()
        combined.split('/').forEach { segment ->
            when (segment) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeLast()
                else -> segments.addLast(segment)
            }
        }
        return segments.joinToString("/")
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

    private fun parseXlsxWorksheet(xml: ByteArray, sharedStrings: List<String>): List<Pair<Int, List<String>>> {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val rows = mutableListOf<Pair<Int, List<String>>>()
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
                        rowNumber = parser.getAttributeValue(null, "r")?.toIntOrNull() ?: (rowNumber + 1)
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
                            val values = (0..lastColumn).map { rowCells[it].orEmpty() }
                            if (values.any { it.isNotBlank() }) {
                                rows += rowNumber to values
                            }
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

    /** خروجی CSV سازگار با Excel (دارای UTF-8 BOM و سرستون فارسی). */
    fun toCsv(document: QuestionPackageDocument): String = buildString {
        append('\uFEFF')
        appendLine("درس,پایه,سؤال,نوع سؤال,گزینه‌ها,پاسخ,بارم,دشواری,مبحث")
        document.questions.forEach { q ->
            val scoreText = if (q.score % 1f == 0f) q.score.toInt().toString() else q.score.toString()
            appendLine(
                listOf(
                    csvCell(q.subject),
                    csvCell(q.grade),
                    csvCell(q.question),
                    csvCell(questionTypeLabel(q.questionType)),
                    csvCell(q.optionsText),
                    csvCell(q.answer),
                    csvCell(scoreText),
                    csvCell(difficultyLabel(q.difficulty)),
                    csvCell(q.topic)
                ).joinToString(",")
            )
        }
    }

    fun csvTemplate(): String = buildString {
        append('\uFEFF')
        appendLine("درس,پایه,سؤال,نوع سؤال,گزینه‌ها,پاسخ,بارم,دشواری,مبحث")
        appendLine("\"ریاضی\",\"سوم\",\"حاصل ۳ × ۴ چیست؟\",\"تستی\",\"۱۲|۱۴|۱۶|۱۸\",\"۱۲\",\"1\",\"متوسط\",\"اعداد و ضرب\"")
        appendLine("\"فارسی\",\"سوم\",\"مترادف واژه «شجاع» چیست؟\",\"کوتاه‌پاسخ\",\"\",\"دلیر\",\"1\",\"آسان\",\"واژه‌آموزی\"")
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
        val rawType = normalizeHeader(type).ifBlank { "short" }
        val normalizedType = when (rawType) {
            "mcq", "multiple choice", "تستی", "چهارگزینه ای", "چهار گزینه ای" -> "mcq"
            "short", "short answer", "کوتاه پاسخ" -> "short"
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
        val normalizedScore = normalizeDigits(score.trim()).replace(',', '.').replace('٫', '.').toFloatOrNull()
        if (normalizedScore == null || !normalizedScore.isFinite() || normalizedScore !in 0.25f..1000f) {
            issues += QuestionPackageIssue(row, "بارم باید عددی بین ۰٫۲۵ تا ۱۰۰۰ باشد.")
            return null
        }
        val normalizedDifficulty = when (normalizeHeader(difficulty)) {
            "easy", "آسان", "اسان" -> "easy"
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

    private fun safeOptString(obj: JSONObject, key: String, default: String = ""): String =
        if (!obj.has(key) || obj.isNull(key)) default else obj.optString(key, default)

    private fun optionsToText(value: Any?): String = when (value) {
        is JSONArray -> (0 until value.length()).joinToString("|") {
            if (value.isNull(it)) "" else value.optString(it)
        }.trim('|')
        is String -> value
        else -> ""
    }

    private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

    internal fun normalizePersianText(value: String): String = value
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200c', ' ')
        .replace('\u200f', ' ')
        .replace('\u200e', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun normalizeHeader(value: String): String =
        normalizePersianText(value.lowercase(Locale.ROOT).replace("_", "").replace("-", ""))

    internal fun normalizeDigits(value: String): String = buildString(value.length) {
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

    /** CSV/TSV parser with escaped quotes, embedded newlines, and accurate source row numbers. */
    private fun parseCsvRowsWithLineNumbers(source: String, forcedDelimiter: Char? = null): List<Pair<Int, List<String>>> {
        val delimiter = forcedDelimiter ?: detectDelimiter(source)
        val rows = mutableListOf<Pair<Int, List<String>>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var currentLine = 1
        var rowStartLine = 1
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
                    if (row.any { it.isNotBlank() }) rows += rowStartLine to row
                    row = mutableListOf()
                    if (ch == '\r' && i + 1 < source.length && source[i + 1] == '\n') i++
                    currentLine++
                    rowStartLine = currentLine
                }
                else -> {
                    if (ch == '\n') currentLine++
                    else if (ch == '\r') {
                        if (i + 1 < source.length && source[i + 1] == '\n') {
                            cell.append('\n'); i++
                        } else {
                            cell.append('\n')
                        }
                        currentLine++
                        i++
                        continue
                    }
                    cell.append(ch)
                }
            }
            i++
        }
        if (quoted) throw IllegalArgumentException("Unclosed quoted CSV field")
        row += cell.toString()
        if (row.any { it.isNotBlank() }) rows += rowStartLine to row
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
