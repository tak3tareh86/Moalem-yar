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
    val notes: String,
    val nationalId: String = "",
    val birthDate: String = "",
    val photoPath: String = ""
)

data class ClassSubjectRecord(
    val id: Long,
    val classId: Long,
    val title: String,
    val isCustom: Boolean,
    val position: Int
)

data class StudentAttendanceDayRecord(
    val dateShamsi: String,
    val status: String,
    val note: String
)

data class LocalLesson(val subject: String, val period: Int, val startTime: String, val endTime: String)

data class StudentEvaluationSummary(
    val id: Long,
    val criterion: String,
    val subject: String,
    val level: String,
    val dateShamsi: String
)

data class DailyAttendanceRecord(
    val status: String,
    val note: String
)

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

    fun addClass(title: String, grade: String = "", schoolYear: String = ""): Long {
        val classId = database.insert(
            "classes",
            LocalRecordFactory.values(
                "title" to title.trim(),
                "grade" to grade.trim(),
                "school_year" to schoolYear.trim(),
                "created_at" to System.currentTimeMillis()
            )
        )
        seedOfficialSubjectsIfEmpty(classId, grade)
        return classId
    }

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

    fun updateClass(id: Long, title: String, grade: String = "", schoolYear: String = ""): Boolean {
        require(title.isNotBlank()) { "نام کلاس الزامی است." }
        val updated = database.update(
            "classes",
            id,
            LocalRecordFactory.values(
                "title" to title.trim(),
                "grade" to grade.trim(),
                "school_year" to schoolYear.trim()
            )
        ) > 0
        if (updated) {
            seedOfficialSubjectsIfEmpty(id, grade)
        }
        return updated
    }

    fun deleteClass(id: Long): Boolean {
        val studentIds = getStudents(id).map { it.id }
        var deleted = false
        database.transaction { sqlDb ->
            sqlDb.delete("class_finance", "class_id = ?", arrayOf(id.toString()))
            deleted = sqlDb.delete("classes", "id = ?", arrayOf(id.toString())) > 0
        }
        if (deleted) {
            studentIds.forEach { sid ->
                StudentDossierAttachments.deleteAllForStudent(appContext, sid)
            }
        }
        return deleted
    }

    fun updateStudent(
        id: Long,
        firstName: String,
        lastName: String,
        parentName: String = "",
        parentPhone: String = "",
        notes: String = "",
        nationalId: String? = null,
        birthDate: String? = null,
        photoPath: String? = null
    ): Boolean {
        require(firstName.isNotBlank() && lastName.isNotBlank()) {
            "نام و نام خانوادگی دانش‌آموز الزامی است."
        }
        val entries = mutableListOf<Pair<String, Any?>>(
            "first_name" to firstName.trim(),
            "last_name" to lastName.trim(),
            "parent_name" to parentName.trim(),
            "parent_phone" to parentPhone.trim(),
            "notes" to notes.trim()
        )
        if (nationalId != null) entries.add("national_id" to nationalId.trim())
        if (birthDate != null) entries.add("birth_date" to birthDate.trim())
        if (photoPath != null) entries.add("photo_path" to photoPath.trim())
        return database.update("students", id, LocalRecordFactory.values(*entries.toTypedArray())) > 0
    }

    fun updateStudentPhoto(studentId: Long, photoPath: String): Boolean =
        database.update("students", studentId, LocalRecordFactory.values("photo_path" to photoPath.trim())) > 0

    fun getStudentById(studentId: Long): LocalStudent? =
        database.query("students", selection = "id = ?", selectionArgs = arrayOf(studentId.toString())).use { cursor ->
            if (cursor.moveToFirst()) readStudentRow(cursor) else null
        }

    fun deleteStudent(id: Long): Boolean {
        val deleted = database.delete("students", id) > 0
        if (deleted) {
            StudentDossierAttachments.deleteAllForStudent(appContext, id)
        }
        return deleted
    }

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

    fun getAttendanceForDate(classId: Long, shamsiDate: String): Map<Long, String> =
        database.readableDatabase.rawQuery(
            "SELECT student_id, status FROM attendance WHERE class_id = ? AND date_shamsi = ?",
            arrayOf(classId.toString(), shamsiDate)
        ).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(cursor.getLong(0), cursor.getString(1).orEmpty())
                }
            }
        }

    fun getAttendanceRecordsForDate(classId: Long, shamsiDate: String): Map<Long, DailyAttendanceRecord> =
        database.readableDatabase.rawQuery(
            "SELECT student_id, status, note FROM attendance WHERE class_id = ? AND date_shamsi = ?",
            arrayOf(classId.toString(), shamsiDate)
        ).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(
                        cursor.getLong(0),
                        DailyAttendanceRecord(
                            status = cursor.getString(1).orEmpty(),
                            note = cursor.getString(2).orEmpty()
                        )
                    )
                }
            }
        }

    fun getStudentAbsenceOrLateCounts(classId: Long): Map<Long, Int> =
        database.readableDatabase.rawQuery(
            "SELECT student_id, COUNT(*) FROM attendance WHERE class_id = ? AND status IN ('absent', 'late') GROUP BY student_id",
            arrayOf(classId.toString())
        ).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(cursor.getLong(0), cursor.getInt(1))
                }
            }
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
        notes: String = "",
        nationalId: String = "",
        birthDate: String = "",
        photoPath: String = ""
    ): Long {
        require(firstName.isNotBlank() && lastName.isNotBlank()) {
            "نام و نام خانوادگی دانش‌آموز الزامی است."
        }
        val cls = getClasses().firstOrNull { it.id == classId }
        val now = System.currentTimeMillis()
        var insertedId = -1L
        database.transaction {
            insertedId = database.insert(
                "students",
                LocalRecordFactory.values(
                    "class_id" to classId,
                    "first_name" to firstName.trim(),
                    "last_name" to lastName.trim(),
                    "national_id" to nationalId.trim(),
                    "birth_date" to birthDate.trim(),
                    "parent_name" to parentName.trim(),
                    "parent_phone" to parentPhone.trim(),
                    "notes" to notes.trim(),
                    "photo_path" to photoPath.trim(),
                    "academic_year" to (cls?.schoolYear.orEmpty()),
                    "enrollment_status" to "در حال تحصیل",
                    "created_at" to now
                )
            )
            database.insert(
                "student_enrollments",
                LocalRecordFactory.values(
                    "student_id" to insertedId,
                    "class_id" to classId,
                    "academic_year" to (cls?.schoolYear.orEmpty()),
                    "grade_level" to (cls?.grade.orEmpty()),
                    "class_title" to (cls?.title.orEmpty()),
                    "status" to "در حال تحصیل",
                    "is_current" to 1,
                    "created_at" to now
                )
            )
            if (parentName.isNotBlank() || parentPhone.isNotBlank()) {
                database.insert(
                    "student_guardians",
                    LocalRecordFactory.values(
                        "student_id" to insertedId,
                        "full_name" to parentName.trim().ifBlank { "ولی دانش‌آموز" },
                        "relationship" to "ولی",
                        "is_primary" to 1,
                        "mobile_phone" to parentPhone.trim(),
                        "preferred_contact_method" to "تلفن",
                        "is_emergency_contact" to 1,
                        "created_at" to now,
                        "updated_at" to now
                    )
                )
            }
        }
        return insertedId
    }

    fun addStudentsFromSida(classId: Long, items: List<SidaStudentImportItem>): Int {
        var count = 0
        items.forEach { item ->
            if (item.firstName.isNotBlank() && item.lastName.isNotBlank()) {
                val id = addStudent(
                    classId = classId,
                    firstName = item.firstName,
                    lastName = item.lastName,
                    parentName = item.parentName,
                    parentPhone = item.parentPhone,
                    notes = item.notes,
                    nationalId = item.nationalId,
                    birthDate = item.birthDate
                )
                if (id > 0) count++
            }
        }
        return count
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
                    add(readStudentRow(cursor))
                }
            }
        }

    private fun readStudentRow(cursor: Cursor): LocalStudent {
        val photoIdx = cursor.getColumnIndex("photo_path")
        val natIdx = cursor.getColumnIndex("national_id")
        val birthIdx = cursor.getColumnIndex("birth_date")
        return LocalStudent(
            id = cursor.getLong("id"),
            classId = cursor.getLong("class_id"),
            firstName = cursor.getString("first_name"),
            lastName = cursor.getString("last_name"),
            parentName = cursor.getString("parent_name"),
            parentPhone = cursor.getString("parent_phone"),
            notes = cursor.getString("notes"),
            nationalId = if (natIdx >= 0) cursor.getString(natIdx).orEmpty() else "",
            birthDate = if (birthIdx >= 0) cursor.getString(birthIdx).orEmpty() else "",
            photoPath = if (photoIdx >= 0) cursor.getString(photoIdx).orEmpty() else ""
        )
    }

    // --- دروس پایه طبق آموزش و پرورش + دروس دستی ---
    fun seedOfficialSubjectsIfEmpty(classId: Long, grade: String) {
        val existingCount = database.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM class_subjects WHERE class_id = ?",
            arrayOf(classId.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        if (existingCount > 0) return

        val subjects = IranianElementaryCurriculum.officialSubjectsForGrade(grade)
        val now = System.currentTimeMillis()
        database.transaction {
            subjects.forEachIndexed { idx, title ->
                database.insert(
                    "class_subjects",
                    LocalRecordFactory.values(
                        "class_id" to classId,
                        "title" to title,
                        "is_custom" to 0,
                        "position" to idx,
                        "created_at" to now
                    )
                )
            }
        }
    }

    fun getClassSubjects(classId: Long, fallbackGrade: String = ""): List<ClassSubjectRecord> {
        seedOfficialSubjectsIfEmpty(classId, fallbackGrade)
        return database.query(
            "class_subjects",
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "position ASC, id ASC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ClassSubjectRecord(
                            id = cursor.getLong("id"),
                            classId = cursor.getLong("class_id"),
                            title = cursor.getString("title"),
                            isCustom = cursor.getInt("is_custom") == 1,
                            position = cursor.getInt("position")
                        )
                    )
                }
            }
        }
    }

    fun addClassSubject(classId: Long, title: String, isCustom: Boolean = true): Long {
        val clean = title.trim()
        require(clean.isNotBlank()) { "عنوان درس الزامی است." }
        val existing = database.query(
            "class_subjects",
            arrayOf("id"),
            "class_id = ? AND title = ?",
            arrayOf(classId.toString(), clean),
            null
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
        if (existing != null) return existing
        val nextPos = database.readableDatabase.rawQuery(
            "SELECT COALESCE(MAX(position), -1) + 1 FROM class_subjects WHERE class_id = ?",
            arrayOf(classId.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        return database.insert(
            "class_subjects",
            LocalRecordFactory.values(
                "class_id" to classId,
                "title" to clean,
                "is_custom" to if (isCustom) 1 else 0,
                "position" to nextPos,
                "created_at" to System.currentTimeMillis()
            )
        )
    }

    fun deleteClassSubject(id: Long): Boolean = database.delete("class_subjects", id) > 0

    fun resetClassSubjectsToOfficial(classId: Long, grade: String, keepCustom: Boolean = true) {
        val now = System.currentTimeMillis()
        val official = IranianElementaryCurriculum.officialSubjectsForGrade(grade)
        database.transaction { db ->
            if (keepCustom) {
                db.delete("class_subjects", "class_id = ? AND is_custom = 0", arrayOf(classId.toString()))
            } else {
                db.delete("class_subjects", "class_id = ?", arrayOf(classId.toString()))
            }
            val existingTitles = mutableSetOf<String>()
            db.rawQuery(
                "SELECT title FROM class_subjects WHERE class_id = ?",
                arrayOf(classId.toString())
            ).use { c ->
                while (c.moveToNext()) existingTitles.add(c.getString(0).orEmpty())
            }
            official.forEachIndexed { idx, title ->
                if (title !in existingTitles) {
                    database.insert(
                        "class_subjects",
                        LocalRecordFactory.values(
                            "class_id" to classId,
                            "title" to title,
                            "is_custom" to 0,
                            "position" to idx,
                            "created_at" to now
                        )
                    )
                }
            }
        }
    }

    fun getStudentAttendanceHistory(studentId: Long, limit: Int = 30): List<StudentAttendanceDayRecord> =
        database.readableDatabase.rawQuery(
            "SELECT date_shamsi, status, note FROM attendance WHERE student_id = ? ORDER BY date_shamsi DESC LIMIT ?",
            arrayOf(studentId.toString(), limit.coerceIn(1, 100).toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        StudentAttendanceDayRecord(
                            dateShamsi = cursor.getString(0).orEmpty(),
                            status = cursor.getString(1).orEmpty(),
                            note = cursor.getString(2).orEmpty()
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

    fun markAllPresent(classId: Long, shamsiDate: String, note: String = "") {
        val students = getStudents(classId)
        database.transaction {
            students.forEach { student ->
                saveAttendance(student.id, classId, shamsiDate, "present", note)
            }
        }
    }

    fun markRemainingPresent(classId: Long, shamsiDate: String): Int {
        val students = getStudents(classId)
        val existing = getAttendanceForDate(classId, shamsiDate)
        val unmarked = students.filter { it.id !in existing.keys }
        if (unmarked.isNotEmpty()) {
            database.transaction {
                unmarked.forEach { student ->
                    saveAttendance(student.id, classId, shamsiDate, "present", "")
                }
            }
        }
        return unmarked.size
    }

    fun clearAttendanceForDate(classId: Long, shamsiDate: String): Int =
        database.writableDatabase.delete(
            "attendance",
            "class_id = ? AND date_shamsi = ?",
            arrayOf(classId.toString(), shamsiDate)
        )

    fun getStudentAttendanceSummary(studentId: Long): Map<String, Int> =
        database.readableDatabase.rawQuery(
            "SELECT status, COUNT(*) FROM attendance WHERE student_id = ? GROUP BY status",
            arrayOf(studentId.toString())
        ).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(cursor.getString(0).orEmpty(), cursor.getInt(1))
                }
            }
        }

    fun getStudentEvaluations(studentId: Long, limit: Int = 8): List<StudentEvaluationSummary> =
        database.readableDatabase.rawQuery(
            "SELECT id, criterion, subject, level, date_shamsi FROM evaluations WHERE student_id = ? ORDER BY id DESC LIMIT ?",
            arrayOf(studentId.toString(), limit.coerceIn(1, 30).toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        StudentEvaluationSummary(
                            id = cursor.getLong(0),
                            criterion = cursor.getString(1).orEmpty(),
                            subject = cursor.getString(2).orEmpty(),
                            level = cursor.getString(3).orEmpty(),
                            dateShamsi = cursor.getString(4).orEmpty()
                        )
                    )
                }
            }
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
        require(priority in setOf("low", "normal", "high", "urgent")) {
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

    fun deleteCompletedReminders(): Int {
        val completedIds = getReminders(includeCompleted = true).filter { it.completed }.map { it.id }
        var removed = 0
        completedIds.forEach { id ->
            ReminderScheduler.cancel(appContext, id)
            if (database.delete("reminders", id) > 0) removed++
        }
        return removed
    }

    fun updateReminder(
        id: Long,
        title: String,
        dueAt: Long,
        description: String = "",
        category: String = "عمومی",
        repeatRule: String = "none",
        priority: String = "normal"
    ): Boolean {
        require(title.isNotBlank()) { "عنوان یادآور الزامی است." }
        require(repeatRule in setOf("none", "daily", "weekly", "monthly")) {
            "الگوی تکرار نامعتبر است."
        }
        require(priority in setOf("low", "normal", "high", "urgent")) {
            "اولویت نامعتبر است."
        }
        val existing = getReminders(includeCompleted = true).firstOrNull { it.id == id }
        val updated = database.update(
            "reminders",
            id,
            LocalRecordFactory.values(
                "title" to title.trim(),
                "description" to description.trim(),
                "category" to category,
                "due_at" to dueAt,
                "repeat_rule" to repeatRule,
                "priority" to priority
            )
        ) > 0
        if (updated) {
            if (existing?.completed == true) {
                ReminderScheduler.cancel(appContext, id)
            } else {
                ReminderScheduler.schedule(appContext, id, title.trim(), description.trim(), dueAt)
            }
        }
        return updated
    }

    fun snoozeReminder(id: Long, addMinutes: Int): Long? {
        val current = getReminders(includeCompleted = true).firstOrNull { it.id == id } ?: return null
        val base = maxOf(System.currentTimeMillis(), current.dueAt)
        val nextDue = base + addMinutes.toLong() * 60_000L
        database.update(
            "reminders",
            id,
            LocalRecordFactory.values("due_at" to nextDue, "completed" to false)
        )
        ReminderScheduler.schedule(appContext, id, current.title, current.description, nextDue)
        return nextDue
    }

    fun setReminderCompleted(id: Long, completed: Boolean): Boolean {
        val existing = getReminders(includeCompleted = true).firstOrNull { it.id == id }
        val updated = database.update(
            "reminders",
            id,
            LocalRecordFactory.values("completed" to completed)
        ) > 0
        if (updated && completed) {
            ReminderScheduler.cancel(appContext, id)
            if (existing != null && !existing.completed && existing.repeatRule != "none") {
                val cal = android.icu.util.Calendar.getInstance(
                    android.icu.util.ULocale("fa_IR@calendar=persian")
                ).apply { timeInMillis = existing.dueAt }
                when (existing.repeatRule) {
                    "daily" -> cal.add(android.icu.util.Calendar.DAY_OF_MONTH, 1)
                    "weekly" -> cal.add(android.icu.util.Calendar.DAY_OF_MONTH, 7)
                    "monthly" -> cal.add(android.icu.util.Calendar.MONTH, 1)
                }
                addReminder(
                    title = existing.title,
                    dueAt = cal.timeInMillis,
                    description = existing.description,
                    category = existing.category,
                    repeatRule = existing.repeatRule,
                    priority = existing.priority
                )
            }
        } else if (updated && existing != null) {
            ReminderScheduler.schedule(
                appContext, existing.id, existing.title, existing.description, existing.dueAt
            )
        }
        return updated
    }
}

private fun Cursor.getLong(column: String): Long = getLong(getColumnIndexOrThrow(column))
private fun Cursor.getInt(column: String): Int = getInt(getColumnIndexOrThrow(column))
private fun Cursor.getString(column: String): String = getString(getColumnIndexOrThrow(column)) ?: ""
