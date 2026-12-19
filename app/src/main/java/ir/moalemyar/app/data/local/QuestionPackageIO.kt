package ir.moalemyar.app.data.local

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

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
    val score: Float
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
            )
        }
        root.put("questions", items)
        return root.toString(2)
    }

    fun csvTemplate(): String = buildString {
        append('\uFEFF')
        appendLine("subject,grade,question,type,options,answer,score")
        appendLine("\"ریاضی\",\"سوم\",\"حاصل ۳ × ۴ چیست؟\",\"mcq\",\"۱۲|۱۴|۱۶|۱۸\",\"۱۲\",\"۱\"")
    }

    private fun parseItem(
        subject: String,
        grade: String,
        question: String,
        type: String,
        options: String,
        answer: String,
        score: String,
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
        return QuestionPackageItem(
            subject = subject.trim().take(100),
            grade = grade.trim().take(40),
            question = q,
            questionType = normalizedType,
            optionsText = options.trim(),
            answer = answer.trim(),
            score = normalizedScore
        )
    }

    private fun optionsToText(value: Any?): String = when (value) {
        is JSONArray -> (0 until value.length()).joinToString("|") { value.optString(it) }
        is String -> value
        else -> ""
    }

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
    private fun parseCsvRows(source: String): List<List<String>> {
        val delimiter = detectDelimiter(source)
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
