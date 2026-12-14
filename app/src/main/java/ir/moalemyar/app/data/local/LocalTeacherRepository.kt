package ir.moalemyar.app.data.local

import android.content.Context
import android.database.Cursor

data class LocalClass(
    val id: Long,
    val title: String,
    val grade: String,
    val schoolYear: String
)

data class LocalStudent(
    val id: Long,
    val classId: Long,
    val firstName: String,
    val lastName: String,
    val parentName: String,
    val parentPhone: String,
    val notes: String
)

data class LocalLesson(val subject: String, val period: Int, val startTime: String, val endTime: String)

data class LocalReminder(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
    val dueAt: Long,
    val repeatRule: String,
    val priority: String,
    val completed: Boolean
)

/**
 * API ساده و مستقل از UI برای اطلاعاتی که فقط روی دستگاه معلم نگهداری می‌شوند.
 * این Repository هیچ مجوز یا وابستگی شبکه‌ای ندارد.
 */
class LocalTeacherRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database get() = MoalemYarDatabase.getInstance(appContext)

    fun addClass(title: String, grade: String = "", schoolYear: String = ""): Long =
        database.insert(
            "classes",
            LocalRecordFactory.values(
                "title" to title.trim(),
                "grade" to grade.trim(),
                "school_year" to schoolYear.trim(),
                "created_at" to System.currentTimeMillis()
            )
        )

    fun getClasses(): List<LocalClass> =
        database.query("classes", orderBy = "title COLLATE LOCALIZED ASC").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        LocalClass(
                            id = cursor.getLong("id"),
                            title = cursor.getString("title"),
                            grade = cursor.getString("grade"),
                            schoolYear = cursor.getString("school_year")
                        )
                    )
                }
            }
        }

    fun deleteClass(id: Long): Boolean = database.delete("classes", id) > 0

    fun deleteStudent(id: Long): Boolean = database.delete("students", id) > 0

    fun deleteAttendance(id: Long): Boolean = database.delete("attendance", id) > 0

    fun getWeeklyLessons(classId: Long, weekday: Int): List<LocalLesson> =
        database.query(
            "weekly_lessons",
            columns = arrayOf("subject", "period", "start_time", "end_time"),
            selection = "class_id = ? AND weekday = ?",
            selectionArgs = arrayOf(classId.toString(), weekday.toString()),
            orderBy = "period ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(
                    LocalLesson(cursor.getString(0), cursor.getInt(1), cursor.getString(2), cursor.getString(3))
                )
            }
        }

    fun getAttendanceCounts(classId: Long, shamsiDate: String): Pair<Int, Int> {
        var present = 0
        var absent = 0
        database.readableDatabase.rawQuery(
            "SELECT status, COUNT(*) FROM attendance WHERE class_id = ? AND date_shamsi = ? GROUP BY status",
            arrayOf(classId.toString(), shamsiDate)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                when (cursor.getString(0)) {
                    "present" -> present = cursor.getInt(1)
                    "absent" -> absent = cursor.getInt(1)
                }
            }
        }
        return present to absent
    }

    fun getIncompleteProfileCount(classId: Long): Int =
        database.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM students WHERE class_id = ? AND (parent_name = '' OR parent_phone = '')",
            arrayOf(classId.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }

    fun addStudent(
        classId: Long,
        firstName: String,
        lastName: String,
        parentName: String = "",
        parentPhone: String = "",
        notes: String = ""
    ): Long {
        require(firstName.isNotBlank() && lastName.isNotBlank()) {
            "نام و نام خانوادگی دانش‌آموز الزامی است."
        }
        return database.insert(
            "students",
            LocalRecordFactory.values(
                "class_id" to classId,
                "first_name" to firstName.trim(),
                "last_name" to lastName.trim(),
                "parent_name" to parentName.trim(),
                "parent_phone" to parentPhone.trim(),
                "notes" to notes.trim(),
                "created_at" to System.currentTimeMillis()
            )
        )
    }

    fun getStudents(classId: Long): List<LocalStudent> =
        database.query(
            "students",
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "last_name COLLATE LOCALIZED ASC, first_name COLLATE LOCALIZED ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        LocalStudent(
                            id = cursor.getLong("id"),
                            classId = cursor.getLong("class_id"),
                            firstName = cursor.getString("first_name"),
                            lastName = cursor.getString("last_name"),
                            parentName = cursor.getString("parent_name"),
                            parentPhone = cursor.getString("parent_phone"),
                            notes = cursor.getString("notes")
                        )
                    )
                }
            }
        }

    fun saveAttendance(
        studentId: Long,
        classId: Long,
        shamsiDate: String,
        status: String,
        note: String = ""
    ) {
        require(status in setOf("present", "absent", "late", "excused")) {
            "وضعیت حضور و غیاب نامعتبر است."
        }
        val values = LocalRecordFactory.values(
            "student_id" to studentId, "class_id" to classId,
            "date_shamsi" to shamsiDate, "status" to status, "note" to note
        )
        val existingId = database.query(
            "attendance", arrayOf("id"), "student_id = ? AND date_shamsi = ?",
            arrayOf(studentId.toString(), shamsiDate), null
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
        if (existingId == null) database.insert("attendance", values)
        else database.update("attendance", existingId, values)
    }

    fun addReminder(
        title: String,
        dueAt: Long,
        description: String = "",
        category: String = "عمومی",
        repeatRule: String = "none",
        priority: String = "normal"
    ): Long {
        require(title.isNotBlank()) { "عنوان یادآور الزامی است." }
        require(repeatRule in setOf("none", "daily", "weekly", "monthly")) {
            "الگوی تکرار نامعتبر است."
        }
        require(priority in setOf("low", "normal", "high")) {
            "اولویت نامعتبر است."
        }
        val id = database.insert(
            "reminders",
            LocalRecordFactory.values(
                "title" to title.trim(),
                "description" to description.trim(),
                "category" to category,
                "due_at" to dueAt,
                "repeat_rule" to repeatRule,
                "priority" to priority,
                "completed" to false,
                "created_at" to System.currentTimeMillis()
            )
        )
        ReminderScheduler.schedule(appContext, id, title.trim(), description.trim(), dueAt)
        return id
    }

    fun getReminders(includeCompleted: Boolean = true): List<LocalReminder> {
        val selection = if (includeCompleted) null else "completed = 0"
        return database.query("reminders", selection = selection, orderBy = "due_at ASC")
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            LocalReminder(
                                id = cursor.getLong("id"),
                                title = cursor.getString("title"),
                                description = cursor.getString("description"),
                                category = cursor.getString("category"),
                                dueAt = cursor.getLong("due_at"),
                                repeatRule = cursor.getString("repeat_rule"),
                                priority = cursor.getString("priority"),
                                completed = cursor.getInt("completed") == 1
                            )
                        )
                    }
                }
            }
    }

    fun deleteReminder(id: Long): Boolean {
        ReminderScheduler.cancel(appContext, id)
        return database.delete("reminders", id) > 0
    }

    fun setReminderCompleted(id: Long, completed: Boolean): Boolean {
        val updated = database.update(
            "reminders",
            id,
            LocalRecordFactory.values("completed" to completed)
        ) > 0
        if (updated && completed) {
            ReminderScheduler.cancel(appContext, id)
        } else if (updated) {
            getReminders().firstOrNull { it.id == id }?.let {
                ReminderScheduler.schedule(appContext, it.id, it.title, it.description, it.dueAt)
            }
        }
        return updated
    }
}

private fun Cursor.getLong(column: String): Long = getLong(getColumnIndexOrThrow(column))
private fun Cursor.getInt(column: String): Int = getInt(getColumnIndexOrThrow(column))
private fun Cursor.getString(column: String): String = getString(getColumnIndexOrThrow(column)) ?: ""
