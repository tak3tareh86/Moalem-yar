package ir.moalemyar.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor

data class LocalSearchResult(
    val section: String,
    val title: String,
    val detail: String,
    val recordId: Long
)

/**
 * عملیات داده‌ای ماژول‌های آموزشی و اداری؛ تمام ورودی‌ها به SQLite روی دستگاه محدودند.
 * جدول‌ها و ستون‌های این کلاس هیچ ارتباطی با بخش گاوصندوق ندارند.
 */
class LocalFeatureRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)

    private val writableTables = setOf(
        "assignments", "weekly_lessons", "questions", "events", "expenses",
        "teacher_notes", "lesson_plans", "learning_resources", "evaluations",
        "exams", "exam_questions", "student_tasks", "student_progress",
        "class_groups", "group_members", "communication_logs", "teacher_tasks",
        "worksheets", "class_finance"
    )

    fun create(table: String, fields: Map<String, Any?>): Long {
        require(table in writableTables) { "این بخش قابل ثبت نیست." }
        require(fields.isNotEmpty()) { "اطلاعاتی برای ثبت وارد نشده است." }
        return db.insert(table, toValues(fields))
    }

    fun update(table: String, id: Long, fields: Map<String, Any?>): Boolean {
        require(table in writableTables) { "این بخش قابل ویرایش نیست." }
        require(fields.isNotEmpty()) { "اطلاعاتی برای ویرایش وارد نشده است." }
        return db.update(table, id, toValues(fields)) > 0
    }

    fun delete(table: String, id: Long): Boolean {
        require(table in writableTables) { "این بخش قابل حذف نیست." }
        return db.delete(table, id) > 0
    }

    fun count(table: String, where: String? = null, args: Array<String>? = null): Int {
        require(table in writableTables + setOf("classes", "students", "attendance", "reminders"))
        val cursor = db.query(table, arrayOf("COUNT(*) AS total"), where, args, null)
        return cursor.use { if (it.moveToFirst()) it.getInt(0) else 0 }
    }

    fun countForClass(
        table: String,
        classId: Long,
        extraWhere: String? = null,
        extraArgs: Array<String> = emptyArray()
    ): Int {
        require(table in writableTables + setOf("students", "attendance"))
        val baseWhere = when (table) {
            "student_progress", "student_tasks" ->
                "student_id IN (SELECT id FROM students WHERE class_id = ?)"
            else -> "class_id = ?"
        }
        val fullWhere = if (extraWhere.isNullOrBlank()) baseWhere else "$baseWhere AND ($extraWhere)"
        val fullArgs = arrayOf(classId.toString()) + extraArgs
        return count(table, fullWhere, fullArgs)
    }

    fun recentRecords(table: String, limit: Int = 20): List<Pair<Long, String>> =
        recentRecordsForClass(table = table, classId = null, limit = limit)

    fun recentRecordsForClass(table: String, classId: Long?, limit: Int = 20): List<Pair<Long, String>> {
        require(table in writableTables + setOf("classes", "students", "reminders", "attendance"))
        val titleColumn = when (table) {
            "questions" -> "question"
            "students" -> "first_name || ' ' || last_name"
            "attendance" -> "date_shamsi || ' • ' || status"
            "evaluations" -> "criterion"
            "communication_logs" -> "subject"
            "student_progress" -> "skill"
            "student_tasks" -> "status"
            "reminders", "classes", "assignments", "teacher_notes", "lesson_plans",
            "learning_resources", "exams", "events", "expenses", "teacher_tasks",
            "worksheets", "class_groups", "class_finance" -> "title"
            else -> "subject"
        }
        val directClassTables = setOf(
            "students", "attendance", "assignments", "weekly_lessons",
            "evaluations", "class_groups", "lesson_plans", "exams", "class_finance"
        )
        val studentLinkedTables = setOf("student_progress", "student_tasks")
        val clampedLimit = limit.coerceIn(1, 100).toString()

        val (sql, args) = when {
            classId != null && table in directClassTables ->
                "SELECT id, $titleColumn AS display_title FROM $table WHERE class_id = ? ORDER BY id DESC LIMIT ?" to
                    arrayOf(classId.toString(), clampedLimit)
            classId != null && table in studentLinkedTables ->
                "SELECT id, $titleColumn AS display_title FROM $table WHERE student_id IN (SELECT id FROM students WHERE class_id = ?) ORDER BY id DESC LIMIT ?" to
                    arrayOf(classId.toString(), clampedLimit)
            else ->
                "SELECT id, $titleColumn AS display_title FROM $table ORDER BY id DESC LIMIT ?" to
                    arrayOf(clampedLimit)
        }

        return db.readableDatabase.rawQuery(sql, args).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1).orEmpty())
            }
        }
    }

    fun savePreference(key: String, value: String) {
        require(key.isNotBlank())
        db.writableDatabase.execSQL(
            "INSERT OR REPLACE INTO app_preferences(preference_key, preference_value) VALUES(?, ?)",
            arrayOf(key, value)
        )
    }

    fun getPreference(key: String, defaultValue: String = ""): String =
        db.readableDatabase.rawQuery(
            "SELECT preference_value FROM app_preferences WHERE preference_key = ?",
            arrayOf(key)
        ).use { if (it.moveToFirst()) it.getString(0) else defaultValue }

    fun searchLocal(query: String, limit: Int = 80): List<LocalSearchResult> {
        val needle = normalize(query)
        if (needle.length < 2) return emptyList()
        val sources = listOf(
            SearchSource("دانش‌آموزان", "students", "first_name || ' ' || last_name", "parent_name || ' • ' || notes"),
            SearchSource("کلاس‌ها", "classes", "title", "grade || ' • ' || school_year"),
            SearchSource("تکالیف", "assignments", "title", "description || ' • ' || due_date_shamsi"),
            SearchSource("آزمون‌ها", "exams", "title", "subject || ' • ' || exam_date_shamsi"),
            SearchSource("بانک سؤال", "questions", "question", "subject || ' • ' || grade"),
            SearchSource("روان‌خوانی", "reading_checks", "passage_title", "date_shamsi || ' • ' || errors_note"),
            SearchSource("ارتباط با اولیا", "communication_logs", "subject", "contact_name || ' • ' || details"),
            SearchSource("یادآورها", "reminders", "title", "description || ' • ' || category"),
            SearchSource("طرح درس", "lesson_plans", "title", "subject || ' • ' || objectives"),
            SearchSource("منابع آموزشی", "learning_resources", "title", "subject || ' • ' || description"),
            SearchSource("کاربرگ‌ها", "worksheets", "title", "subject || ' • ' || body"),
            SearchSource("رویدادها", "events", "title", "description || ' • ' || event_date_shamsi"),
            SearchSource("یادداشت‌ها", "teacher_notes", "title", "body"),
            SearchSource("کارهای معلم", "teacher_tasks", "title", "details"),
            SearchSource("صندوق کلاس", "class_finance", "title", "date_shamsi || ' • ' || note")
        )
        val perSourceCap = 12
        val results = mutableListOf<LocalSearchResult>()
        sources.forEach { source ->
            if (results.size >= limit) return@forEach
            var sourceCount = 0
            val sql = "SELECT id, ${source.titleExpression} AS title, ${source.detailExpression} AS detail FROM ${source.table} ORDER BY id DESC LIMIT 300"
            db.readableDatabase.rawQuery(sql, null).use { cursor ->
                while (cursor.moveToNext() && results.size < limit && sourceCount < perSourceCap) {
                    val title = cursor.getString(1).orEmpty()
                    val detail = cursor.getString(2).orEmpty()
                    if (normalize(title).contains(needle) || normalize(detail).contains(needle)) {
                        results += LocalSearchResult(source.label, title, detail, cursor.getLong(0))
                        sourceCount++
                    }
                }
            }
        }
        return results
    }

    fun answerOffline(question: String): String {
        val q = normalize(question)
        if (q.contains("چند") && (q.contains("دانش آموز") || q.contains("دانشآموز"))) {
            return "تعداد دانش‌آموزان ثبت‌شده: ${count("students")} نفر."
        }
        if (q.contains("چند") && q.contains("کلاس")) {
            return "تعداد کلاس‌های ثبت‌شده: ${count("classes")} کلاس."
        }
        if (q.contains("یادآور")) {
            return "یادآورهای فعال ثبت‌شده: ${db.query("reminders", selection = "completed = 0").use { it.count }} مورد."
        }
        val matches = searchLocal(question, 8)
        return if (matches.isEmpty()) {
            "در اطلاعات محلی برنامه موردی پیدا نشد. می‌توانید نام دانش‌آموز، کلاس، تکلیف یا موضوع را دقیق‌تر وارد کنید."
        } else {
            "موارد مرتبط در اطلاعات ذخیره‌شده روی همین دستگاه:\n" +
                matches.joinToString("\n") { "• ${it.section}: ${it.title}" }
        }
    }

    private fun toValues(fields: Map<String, Any?>) = ContentValues().apply {
        fields.forEach { (key, value) ->
            when (value) {
                null -> putNull(key)
                is String -> put(key, value)
                is Int -> put(key, value)
                is Long -> put(key, value)
                is Double -> put(key, value)
                is Float -> put(key, value)
                is Boolean -> put(key, if (value) 1 else 0)
                else -> put(key, value.toString())
            }
        }
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('‌', ' ')
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private data class SearchSource(
        val label: String,
        val table: String,
        val titleExpression: String,
        val detailExpression: String
    )
}
