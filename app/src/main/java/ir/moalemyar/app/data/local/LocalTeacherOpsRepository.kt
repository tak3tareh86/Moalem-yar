package ir.moalemyar.app.data.local

import android.content.Context

data class TeacherTaskItem(
    val id: Long,
    val title: String,
    val details: String,
    val priority: String,
    val completed: Boolean,
    val dueAt: Long? = null
)

data class TeacherNoteItem(
    val id: Long,
    val title: String,
    val body: String,
    val updatedAt: Long
)

data class ClassEventItem(
    val id: Long,
    val title: String,
    val eventDateShamsi: String,
    val description: String,
    val category: String
)

data class ClassFinanceItem(
    val id: Long,
    val classId: Long?,
    val title: String,
    val amount: Long,
    val direction: String,
    val dateShamsi: String,
    val note: String
)

data class ClassFinanceSummary(
    val totalIncome: Long,
    val totalExpense: Long,
    val balance: Long
)

data class CommunicationLogItem(
    val id: Long,
    val studentId: Long?,
    val studentName: String,
    val studentPhone: String = "",
    val contactName: String,
    val method: String,
    val subject: String,
    val details: String,
    val followUpDateShamsi: String,
    val status: String,
    val happenedAt: Long = 0L,
    val guardianId: Long? = null,
    val happenedDateShamsi: String = "",
    val agreement: String = ""
)

data class ClassAnalyticsReport(
    val studentCount: Int,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val excusedCount: Int,
    val assignmentsTotal: Int,
    val assignmentsOpen: Int,
    val evaluationLevels: Map<String, Int>,
    val totalStars: Int,
    val groupsCount: Int,
    val financeBalance: Long
)

data class StudentPortfolioReport(
    val student: LocalStudent,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val excusedCount: Int,
    val starCount: Int,
    val evaluations: List<StudentEvaluationSummary>,
    val pendingTasksCount: Int,
    val submittedTasksCount: Int,
    val averageProgress: Int?
)

data class OfficialSubjectReportRow(
    val subject: String,
    val finalLevel: String,
    val evalCount: Int,
    val lastFeedback: String
)

data class IranianReportCardSubjectRow(
    val subject: String,
    val term1Level: String,
    val term2Level: String,
    val evalCount: Int,
    val teacherComment: String
)

data class StudentTermRemarks(
    val disciplineLevel: String = "خیلی خوب",
    val cooperationLevel: String = "خیلی خوب",
    val hygieneLevel: String = "خیلی خوب",
    val generalComment: String = ""
)

data class StudentExamHistoryItem(
    val examTitle: String,
    val subject: String,
    val examDateShamsi: String,
    val score: Float?,
    val totalScore: Float,
    val descriptiveLevel: String,
    val note: String
)

data class StudentAssignmentHistoryItem(
    val assignmentTitle: String,
    val subject: String,
    val dueDateShamsi: String,
    val status: String,
    val teacherFeedback: String
)

data class StudentReadingHistoryItem(
    val passageTitle: String,
    val dateShamsi: String,
    val wordsCount: Int,
    val durationSeconds: Int,
    val wpm: Int,
    val errorsNote: String
)

data class StudentFullDossierData(
    val student: LocalStudent,
    val localClass: LocalClass,
    val seatLabel: String,
    val groupTitle: String,
    val starCount: Int,
    val attendanceSummary: Map<String, Int>,
    val attendanceHistory: List<StudentAttendanceDayRecord>,
    val assignments: List<StudentAssignmentHistoryItem>,
    val examResults: List<StudentExamHistoryItem>,
    val readingChecks: List<StudentReadingHistoryItem>,
    val evaluations: List<StudentEvaluationSummary>,
    val communicationLogs: List<CommunicationLogItem>,
    val reportCard: OfficialReportCardData
)

data class OfficialReportCardData(
    val student: LocalStudent,
    val classTitle: String,
    val grade: String,
    val schoolYear: String,
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val excusedCount: Int,
    val starCount: Int,
    val subjectRows: List<OfficialSubjectReportRow>,
    val readingWpmLatest: Int?,
    val iranianSubjectRows: List<IranianReportCardSubjectRow> = emptyList(),
    val termRemarks: StudentTermRemarks = StudentTermRemarks(),
    val classSubjects: List<String> = emptyList()
)

class LocalTeacherOpsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)

    // --- کارهای روزانه معلم ---
    fun getTeacherTasks(): List<TeacherTaskItem> =
        db.query(
            "teacher_tasks",
            orderBy = """
                completed ASC,
                CASE priority WHEN 'urgent' THEN 0 WHEN 'high' THEN 1 WHEN 'normal' THEN 2 ELSE 3 END ASC,
                CASE WHEN due_at IS NULL THEN 1 ELSE 0 END ASC,
                due_at ASC,
                id DESC
            """.trimIndent()
        ).use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val detIdx = c.getColumnIndexOrThrow("details")
                val prioIdx = c.getColumnIndexOrThrow("priority")
                val compIdx = c.getColumnIndexOrThrow("completed")
                val dueIdx = c.getColumnIndexOrThrow("due_at")
                while (c.moveToNext()) {
                    add(
                        TeacherTaskItem(
                            id = c.getLong(idIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            details = c.getString(detIdx).orEmpty(),
                            priority = c.getString(prioIdx).orEmpty().ifBlank { "normal" },
                            completed = c.getInt(compIdx) == 1,
                            dueAt = if (c.isNull(dueIdx)) null else c.getLong(dueIdx)
                        )
                    )
                }
            }
        }

    fun saveTeacherTask(id: Long?, title: String, details: String, priority: String, dueAt: Long? = null): Long {
        require(title.isNotBlank()) { "عنوان کار الزامی است." }
        return if (id == null) {
            val values = LocalRecordFactory.values(
                "title" to title.trim(),
                "details" to details.trim(),
                "priority" to priority,
                "due_at" to dueAt,
                "completed" to false,
                "created_at" to System.currentTimeMillis()
            )
            db.insert("teacher_tasks", values)
        } else {
            db.update(
                "teacher_tasks",
                id,
                LocalRecordFactory.values(
                    "title" to title.trim(),
                    "details" to details.trim(),
                    "priority" to priority,
                    "due_at" to dueAt
                )
            )
            id
        }
    }

    fun setTeacherTaskCompleted(id: Long, completed: Boolean): Boolean =
        db.update("teacher_tasks", id, LocalRecordFactory.values("completed" to completed)) > 0

    fun deleteTeacherTask(id: Long): Boolean = db.delete("teacher_tasks", id) > 0

    fun deleteCompletedTeacherTasks(): Int =
        db.writableDatabase.delete("teacher_tasks", "completed = 1", null)

    // --- یادداشت‌ها ---
    fun getTeacherNotes(): List<TeacherNoteItem> =
        db.query("teacher_notes", orderBy = "updated_at DESC, id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val bodyIdx = c.getColumnIndexOrThrow("body")
                val updIdx = c.getColumnIndexOrThrow("updated_at")
                while (c.moveToNext()) {
                    add(
                        TeacherNoteItem(
                            id = c.getLong(idIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            body = c.getString(bodyIdx).orEmpty(),
                            updatedAt = c.getLong(updIdx)
                        )
                    )
                }
            }
        }

    fun saveTeacherNote(id: Long?, title: String, body: String): Long {
        require(title.isNotBlank()) { "عنوان یادداشت الزامی است." }
        val values = LocalRecordFactory.values(
            "title" to title.trim(),
            "body" to body.trim(),
            "updated_at" to System.currentTimeMillis()
        )
        return if (id == null) db.insert("teacher_notes", values)
        else {
            db.update("teacher_notes", id, values)
            id
        }
    }

    fun deleteTeacherNote(id: Long): Boolean = db.delete("teacher_notes", id) > 0

    // --- رویدادها و مناسبت‌ها ---
    fun getEvents(): List<ClassEventItem> {
        val raw = db.query("events", orderBy = "id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val dateIdx = c.getColumnIndexOrThrow("event_date_shamsi")
                val descIdx = c.getColumnIndexOrThrow("description")
                val catIdx = c.getColumnIndexOrThrow("category")
                while (c.moveToNext()) {
                    add(
                        ClassEventItem(
                            id = c.getLong(idIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            eventDateShamsi = c.getString(dateIdx).orEmpty(),
                            description = c.getString(descIdx).orEmpty(),
                            category = c.getString(catIdx).orEmpty().ifBlank { "کلاسی" }
                        )
                    )
                }
            }
        }
        val today = ir.moalemyar.app.ui.theme.formatNumericPersianDate(
            android.icu.util.Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
        )
        return raw.sortedWith(
            compareBy<ClassEventItem>(
                { ev ->
                    val diff = ir.moalemyar.app.ui.theme.daysBetweenPersianDates(today, ev.eventDateShamsi)
                    when {
                        diff == null -> 2
                        diff >= 0 -> 0
                        else -> 1
                    }
                },
                { ev ->
                    val diff = ir.moalemyar.app.ui.theme.daysBetweenPersianDates(today, ev.eventDateShamsi)
                    when {
                        diff == null -> Int.MAX_VALUE
                        diff >= 0 -> diff
                        else -> -diff
                    }
                },
                { -it.id }
            )
        )
    }

    fun saveEvent(id: Long?, title: String, dateShamsi: String, description: String, category: String): Long {
        require(title.isNotBlank()) { "عنوان رویداد الزامی است." }
        val normalizedDate = dateShamsi.trim().map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                else -> ch
            }
        }.joinToString("")
        val values = LocalRecordFactory.values(
            "title" to title.trim(),
            "event_date_shamsi" to normalizedDate,
            "description" to description.trim(),
            "category" to category.ifBlank { "کلاسی" }
        )
        return if (id == null) db.insert("events", values)
        else {
            db.update("events", id, values)
            id
        }
    }

    fun deleteEvent(id: Long): Boolean = db.delete("events", id) > 0

    // --- صندوق و مالی کلاس ---
    fun getClassFinance(classId: Long?): List<ClassFinanceItem> {
        val (sel, args) = if (classId != null) "(class_id = ? OR class_id IS NULL)" to arrayOf(classId.toString()) else null to null
        return db.query("class_finance", selection = sel, selectionArgs = args, orderBy = "date_shamsi DESC, id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val clsIdx = c.getColumnIndexOrThrow("class_id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val amtIdx = c.getColumnIndexOrThrow("amount")
                val dirIdx = c.getColumnIndexOrThrow("direction")
                val dateIdx = c.getColumnIndexOrThrow("date_shamsi")
                val noteIdx = c.getColumnIndexOrThrow("note")
                while (c.moveToNext()) {
                    add(
                        ClassFinanceItem(
                            id = c.getLong(idIdx),
                            classId = if (c.isNull(clsIdx)) null else c.getLong(clsIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            amount = c.getLong(amtIdx),
                            direction = c.getString(dirIdx).orEmpty().ifBlank { "expense" },
                            dateShamsi = c.getString(dateIdx).orEmpty(),
                            note = c.getString(noteIdx).orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun getFinanceSummary(classId: Long?): ClassFinanceSummary {
        val items = getClassFinance(classId)
        val income = items.filter { it.direction == "income" }.sumOf { it.amount }
        val expense = items.filter { it.direction != "income" }.sumOf { it.amount }
        return ClassFinanceSummary(income, expense, income - expense)
    }

    private fun normalizeDigits(raw: String): String = raw.trim().map { ch ->
        when (ch) {
            in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
            in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
            else -> ch
        }
    }.joinToString("")

    fun addClassFinance(classId: Long?, title: String, amount: Long, direction: String, dateShamsi: String, note: String): Long {
        require(title.isNotBlank()) { "عنوان تراکنش الزامی است." }
        require(amount in 1L..MAX_FINANCE_AMOUNT) { "مبلغ باید بین ۱ تا ۹٬۹۹۹٬۹۹۹٬۹۹۹٬۹۹۹ تومان باشد." }
        return db.insert(
            "class_finance",
            LocalRecordFactory.values(
                "class_id" to classId,
                "title" to title.trim(),
                "amount" to amount,
                "direction" to direction,
                "date_shamsi" to normalizeDigits(dateShamsi),
                "note" to note.trim()
            )
        )
    }

    fun updateClassFinance(id: Long, title: String, amount: Long, direction: String, dateShamsi: String, note: String): Boolean {
        require(title.isNotBlank()) { "عنوان تراکنش الزامی است." }
        require(amount in 1L..MAX_FINANCE_AMOUNT) { "مبلغ باید بین ۱ تا ۹٬۹۹۹٬۹۹۹٬۹۹۹٬۹۹۹ تومان باشد." }
        return db.update(
            "class_finance",
            id,
            LocalRecordFactory.values(
                "title" to title.trim(),
                "amount" to amount,
                "direction" to direction,
                "date_shamsi" to normalizeDigits(dateShamsi),
                "note" to note.trim()
            )
        ) > 0
    }

    fun deleteClassFinance(id: Long): Boolean = db.delete("class_finance", id) > 0

    // --- ارتباط با اولیا ---
    fun getCommunicationLogs(classId: Long?): List<CommunicationLogItem> {
        val sql = if (classId != null) {
            """
            SELECT cl.id, cl.student_id, COALESCE(s.first_name || ' ' || s.last_name, '') AS student_name,
                   COALESCE(NULLIF(sg.mobile_phone, ''), s.parent_phone, '') AS student_phone,
                   cl.contact_name, cl.method, cl.subject, cl.details, cl.follow_up_date_shamsi, cl.status,
                   COALESCE(cl.happened_at, 0) AS happened_at,
                   cl.guardian_id, COALESCE(cl.happened_date_shamsi, ''), COALESCE(cl.agreement, '')
            FROM communication_logs cl
            LEFT JOIN students s ON s.id = cl.student_id
            LEFT JOIN student_guardians sg ON sg.id = cl.guardian_id
            WHERE cl.student_id IS NULL OR s.class_id = ?
            ORDER BY cl.id DESC
            LIMIT 200
            """.trimIndent()
        } else {
            """
            SELECT cl.id, cl.student_id, COALESCE(s.first_name || ' ' || s.last_name, '') AS student_name,
                   COALESCE(NULLIF(sg.mobile_phone, ''), s.parent_phone, '') AS student_phone,
                   cl.contact_name, cl.method, cl.subject, cl.details, cl.follow_up_date_shamsi, cl.status,
                   COALESCE(cl.happened_at, 0) AS happened_at,
                   cl.guardian_id, COALESCE(cl.happened_date_shamsi, ''), COALESCE(cl.agreement, '')
            FROM communication_logs cl
            LEFT JOIN students s ON s.id = cl.student_id
            LEFT JOIN student_guardians sg ON sg.id = cl.guardian_id
            ORDER BY cl.id DESC
            LIMIT 200
            """.trimIndent()
        }
        val args = classId?.let { arrayOf(it.toString()) }
        val raw = db.readableDatabase.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        CommunicationLogItem(
                            id = c.getLong(0),
                            studentId = if (c.isNull(1)) null else c.getLong(1),
                            studentName = c.getString(2).orEmpty(),
                            studentPhone = c.getString(3).orEmpty(),
                            contactName = c.getString(4).orEmpty(),
                            method = c.getString(5).orEmpty().ifBlank { "in_person" },
                            subject = c.getString(6).orEmpty(),
                            details = c.getString(7).orEmpty(),
                            followUpDateShamsi = c.getString(8).orEmpty(),
                            status = c.getString(9).orEmpty().ifBlank { "logged" },
                            happenedAt = c.getLong(10),
                            guardianId = if (c.isNull(11)) null else c.getLong(11),
                            happenedDateShamsi = c.getString(12).orEmpty(),
                            agreement = c.getString(13).orEmpty()
                        )
                    )
                }
            }
        }
        return raw.sortedWith(
            compareBy<CommunicationLogItem>(
                { log ->
                    when (log.status) {
                        "follow_up" -> 0
                        "logged" -> 1
                        else -> 2
                    }
                },
                { log ->
                    if (log.status == "follow_up" && log.followUpDateShamsi.isNotBlank()) log.followUpDateShamsi
                    else "9999/99/99"
                },
                { -it.id }
            )
        )
    }

    fun saveCommunicationLog(
        id: Long?,
        studentId: Long?,
        contactName: String,
        method: String,
        subject: String,
        details: String,
        followUpDateShamsi: String,
        status: String,
        guardianId: Long? = null,
        happenedDateShamsi: String = "",
        agreement: String = ""
    ): Long {
        require(subject.isNotBlank()) { "موضوع ارتباط الزامی است." }
        return if (id == null) {
            val values = LocalRecordFactory.values(
                "student_id" to studentId,
                "guardian_id" to guardianId,
                "contact_name" to contactName.trim(),
                "contact_type" to "guardian",
                "method" to method,
                "subject" to subject.trim(),
                "details" to details.trim(),
                "agreement" to agreement.trim(),
                "happened_at" to System.currentTimeMillis(),
                "happened_date_shamsi" to normalizeDigits(happenedDateShamsi),
                "follow_up_date_shamsi" to normalizeDigits(followUpDateShamsi),
                "status" to status
            )
            db.insert("communication_logs", values)
        } else {
            val values = LocalRecordFactory.values(
                "student_id" to studentId,
                "guardian_id" to guardianId,
                "contact_name" to contactName.trim(),
                "method" to method,
                "subject" to subject.trim(),
                "details" to details.trim(),
                "agreement" to agreement.trim(),
                "happened_date_shamsi" to normalizeDigits(happenedDateShamsi),
                "follow_up_date_shamsi" to normalizeDigits(followUpDateShamsi),
                "status" to status
            )
            db.update("communication_logs", id, values)
            id
        }
    }

    fun setCommunicationStatus(id: Long, status: String): Boolean =
        db.update("communication_logs", id, LocalRecordFactory.values("status" to status)) > 0

    fun deleteCommunicationLog(id: Long): Boolean = db.delete("communication_logs", id) > 0

    // --- گزارش تحلیلی زنده کلاس و پرونده دانش‌آموز ---
    fun getClassAnalyticsReport(classId: Long): ClassAnalyticsReport {
        val studentCount = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM students WHERE class_id = ?", arrayOf(classId.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        var present = 0; var absent = 0; var late = 0; var excused = 0
        db.readableDatabase.rawQuery(
            "SELECT status, COUNT(*) FROM attendance WHERE class_id = ? GROUP BY status",
            arrayOf(classId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                when (c.getString(0)) {
                    "present" -> present = c.getInt(1)
                    "absent" -> absent = c.getInt(1)
                    "late" -> late = c.getInt(1)
                    "excused" -> excused = c.getInt(1)
                }
            }
        }

        var assignmentsTotal = 0; var assignmentsOpen = 0
        db.readableDatabase.rawQuery(
            "SELECT COUNT(*), SUM(CASE WHEN status = 'open' THEN 1 ELSE 0 END) FROM assignments WHERE class_id = ?",
            arrayOf(classId.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                assignmentsTotal = c.getInt(0)
                assignmentsOpen = c.getInt(1)
            }
        }

        val evalMap = mutableMapOf<String, Int>()
        db.readableDatabase.rawQuery(
            "SELECT level, COUNT(*) FROM evaluations WHERE class_id = ? GROUP BY level",
            arrayOf(classId.toString())
        ).use { c ->
            while (c.moveToNext()) evalMap[c.getString(0).orEmpty()] = c.getInt(1)
        }

        val stars = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM student_stars WHERE class_id = ?", arrayOf(classId.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        val groups = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM class_groups WHERE class_id = ?", arrayOf(classId.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        val finance = getFinanceSummary(classId).balance

        return ClassAnalyticsReport(
            studentCount = studentCount,
            presentCount = present,
            absentCount = absent,
            lateCount = late,
            excusedCount = excused,
            assignmentsTotal = assignmentsTotal,
            assignmentsOpen = assignmentsOpen,
            evaluationLevels = evalMap,
            totalStars = stars,
            groupsCount = groups,
            financeBalance = finance
        )
    }

    fun getStudentPortfolio(student: LocalStudent, teacherRepo: LocalTeacherRepository): StudentPortfolioReport {
        val att = teacherRepo.getStudentAttendanceSummary(student.id)
        val evals = teacherRepo.getStudentEvaluations(student.id, 20)
        val stars = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM student_stars WHERE student_id = ?", arrayOf(student.id.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        var pending = 0; var submitted = 0
        db.readableDatabase.rawQuery(
            "SELECT status, COUNT(*) FROM student_tasks WHERE student_id = ? GROUP BY status",
            arrayOf(student.id.toString())
        ).use { c ->
            while (c.moveToNext()) {
                when (c.getString(0)) {
                    "pending" -> pending += c.getInt(1)
                    "submitted", "checked" -> submitted += c.getInt(1)
                }
            }
        }

        val avgProgress = db.readableDatabase.rawQuery(
            "SELECT AVG(progress_value), COUNT(*) FROM student_progress WHERE student_id = ?",
            arrayOf(student.id.toString())
        ).use { c ->
            if (c.moveToFirst() && c.getInt(1) > 0) c.getFloat(0).toInt() else null
        }

        return StudentPortfolioReport(
            student = student,
            presentCount = att["present"] ?: 0,
            absentCount = att["absent"] ?: 0,
            lateCount = att["late"] ?: 0,
            excusedCount = att["excused"] ?: 0,
            starCount = stars,
            evaluations = evals,
            pendingTasksCount = pending,
            submittedTasksCount = submitted,
            averageProgress = avgProgress
        )
    }

    fun getMonthlyAttendanceMatrix(classId: Long, shamsiYearMonth: String): Map<Long, Map<Int, String>> {
        val result = mutableMapOf<Long, MutableMap<Int, String>>()
        val prefix = shamsiYearMonth.trim().trimEnd('/')
        db.readableDatabase.rawQuery(
            "SELECT student_id, date_shamsi, status FROM attendance WHERE class_id = ? AND date_shamsi LIKE ?",
            arrayOf(classId.toString(), "$prefix/%")
        ).use { c ->
            while (c.moveToNext()) {
                val studentId = c.getLong(0)
                val dateStr = c.getString(1).orEmpty()
                val status = c.getString(2).orEmpty()
                val dayPart = dateStr.substringAfterLast('/').map { ch ->
                    when (ch) {
                        in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                        else -> ch
                    }
                }.joinToString("").toIntOrNull()
                if (dayPart != null && dayPart in 1..31) {
                    result.getOrPut(studentId) { mutableMapOf() }[dayPart] = status
                }
            }
        }
        return result
    }

    fun saveReportCardEntry(
        studentId: Long,
        classId: Long,
        termTitle: String,
        subject: String,
        descriptiveLevel: String,
        teacherComment: String
    ) {
        val now = System.currentTimeMillis()
        val values = LocalRecordFactory.values(
            "student_id" to studentId,
            "class_id" to classId,
            "term_title" to termTitle,
            "subject" to subject.trim(),
            "descriptive_level" to descriptiveLevel.trim(),
            "teacher_comment" to teacherComment.trim(),
            "updated_at" to now
        )
        val existingId = db.query(
            "report_card_entries",
            arrayOf("id"),
            "student_id = ? AND term_title = ? AND subject = ?",
            arrayOf(studentId.toString(), termTitle, subject.trim()),
            null
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
        if (existingId == null) db.insert("report_card_entries", values)
        else db.update("report_card_entries", existingId, values)
    }

    fun getStudentTermRemarks(studentId: Long, termTitle: String): StudentTermRemarks =
        db.query(
            "student_term_remarks",
            selection = "student_id = ? AND term_title = ?",
            selectionArgs = arrayOf(studentId.toString(), termTitle),
            orderBy = null
        ).use { c ->
            if (c.moveToFirst()) {
                StudentTermRemarks(
                    disciplineLevel = c.getString(c.getColumnIndexOrThrow("discipline_level")).orEmpty().ifBlank { "خیلی خوب" },
                    cooperationLevel = c.getString(c.getColumnIndexOrThrow("cooperation_level")).orEmpty().ifBlank { "خیلی خوب" },
                    hygieneLevel = c.getString(c.getColumnIndexOrThrow("hygiene_level")).orEmpty().ifBlank { "خیلی خوب" },
                    generalComment = c.getString(c.getColumnIndexOrThrow("general_comment")).orEmpty()
                )
            } else {
                StudentTermRemarks()
            }
        }

    fun saveStudentTermRemarks(
        studentId: Long,
        classId: Long,
        termTitle: String,
        disciplineLevel: String,
        cooperationLevel: String,
        hygieneLevel: String,
        generalComment: String
    ) {
        val values = LocalRecordFactory.values(
            "student_id" to studentId,
            "class_id" to classId,
            "term_title" to termTitle,
            "discipline_level" to disciplineLevel.ifBlank { "خیلی خوب" },
            "cooperation_level" to cooperationLevel.ifBlank { "خیلی خوب" },
            "hygiene_level" to hygieneLevel.ifBlank { "خیلی خوب" },
            "general_comment" to generalComment.trim(),
            "updated_at" to System.currentTimeMillis()
        )
        val existingId = db.query(
            "student_term_remarks",
            arrayOf("id"),
            "student_id = ? AND term_title = ?",
            arrayOf(studentId.toString(), termTitle),
            null
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
        if (existingId == null) db.insert("student_term_remarks", values)
        else db.update("student_term_remarks", existingId, values)
    }

    fun getOfficialReportCardData(
        student: LocalStudent,
        localClass: LocalClass,
        teacherRepo: LocalTeacherRepository,
        termTitle: String = "نوبت اول"
    ): OfficialReportCardData {
        val att = teacherRepo.getStudentAttendanceSummary(student.id)
        val stars = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM student_stars WHERE student_id = ?", arrayOf(student.id.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        val evalsBySubject = mutableMapOf<String, MutableList<Pair<String, String>>>()
        db.readableDatabase.rawQuery(
            "SELECT subject, level, feedback FROM evaluations WHERE student_id = ? ORDER BY id DESC",
            arrayOf(student.id.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val subj = c.getString(0).orEmpty().ifBlank { "سایر دروس" }
                val level = c.getString(1).orEmpty().ifBlank { "خوب" }
                val fb = c.getString(2).orEmpty()
                evalsBySubject.getOrPut(subj) { mutableListOf() }.add(level to fb)
            }
        }

        val term1Entries = mutableMapOf<String, Pair<String, String>>()
        val term2Entries = mutableMapOf<String, Pair<String, String>>()
        db.readableDatabase.rawQuery(
            "SELECT term_title, subject, descriptive_level, teacher_comment FROM report_card_entries WHERE student_id = ?",
            arrayOf(student.id.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val term = c.getString(0).orEmpty()
                val subj = c.getString(1).orEmpty()
                val lvl = c.getString(2).orEmpty()
                val comment = c.getString(3).orEmpty()
                when (term) {
                    "نوبت اول" -> term1Entries[subj] = lvl to comment
                    "نوبت دوم" -> term2Entries[subj] = lvl to comment
                }
            }
        }

        val classSubjects = teacherRepo.getClassSubjects(localClass.id, localClass.grade).map { it.title }
        val allSubjects = LinkedHashSet<String>().apply {
            addAll(classSubjects)
            addAll(evalsBySubject.keys)
            addAll(term1Entries.keys)
            addAll(term2Entries.keys)
        }

        val iranianRows = allSubjects.map { subj ->
            val evalList = evalsBySubject[subj].orEmpty()
            val fallbackEvalLevel = evalList.firstOrNull()?.first.orEmpty()
            val fallbackFeedback = evalList.firstOrNull { it.second.isNotBlank() }?.second.orEmpty()

            val t1 = term1Entries[subj]
            val t2 = term2Entries[subj]
            val t1Level = t1?.first?.takeIf { it.isNotBlank() } ?: if (termTitle == "نوبت اول") fallbackEvalLevel else ""
            val t2Level = t2?.first?.takeIf { it.isNotBlank() } ?: if (termTitle == "نوبت دوم") fallbackEvalLevel else ""
            val activeComment = when (termTitle) {
                "نوبت دوم" -> t2?.second?.takeIf { it.isNotBlank() } ?: t1?.second?.takeIf { it.isNotBlank() } ?: fallbackFeedback
                else -> t1?.second?.takeIf { it.isNotBlank() } ?: fallbackFeedback
            }
            IranianReportCardSubjectRow(
                subject = subj,
                term1Level = t1Level,
                term2Level = t2Level,
                evalCount = evalList.size,
                teacherComment = activeComment
            )
        }

        val subjectRows = iranianRows.mapNotNull { row ->
            val activeLevel = if (termTitle == "نوبت دوم") {
                row.term2Level.ifBlank { row.term1Level }
            } else {
                row.term1Level
            }
            if (activeLevel.isBlank() && row.evalCount == 0 && row.teacherComment.isBlank()) null
            else OfficialSubjectReportRow(
                subject = row.subject,
                finalLevel = activeLevel.ifBlank { "ثبت‌نشده" },
                evalCount = row.evalCount,
                lastFeedback = row.teacherComment
            )
        }

        val latestWpm = db.readableDatabase.rawQuery(
            "SELECT wpm FROM reading_checks WHERE student_id = ? ORDER BY id DESC LIMIT 1",
            arrayOf(student.id.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else null }

        return OfficialReportCardData(
            student = student,
            classTitle = localClass.title,
            grade = localClass.grade,
            schoolYear = localClass.schoolYear,
            presentCount = att["present"] ?: 0,
            absentCount = att["absent"] ?: 0,
            lateCount = att["late"] ?: 0,
            excusedCount = att["excused"] ?: 0,
            starCount = stars,
            subjectRows = subjectRows,
            readingWpmLatest = latestWpm,
            iranianSubjectRows = iranianRows,
            termRemarks = getStudentTermRemarks(student.id, termTitle),
            classSubjects = classSubjects
        )
    }

    fun getStudentFullDossier(
        student: LocalStudent,
        localClass: LocalClass,
        teacherRepo: LocalTeacherRepository,
        termTitle: String = "نوبت اول"
    ): StudentFullDossierData {
        val freshStudent = teacherRepo.getStudentById(student.id) ?: student
        val seatLabel = db.readableDatabase.rawQuery(
            "SELECT seat_row, seat_col FROM class_seating WHERE class_id = ? AND student_id = ? LIMIT 1",
            arrayOf(localClass.id.toString(), freshStudent.id.toString())
        ).use { c ->
            if (c.moveToFirst()) "ردیف ${c.getInt(0) + 1} • صندلی ${c.getInt(1) + 1}" else ""
        }

        val groupTitle = db.readableDatabase.rawQuery(
            """
            SELECT cg.title FROM class_groups cg
            INNER JOIN group_members gm ON gm.group_id = cg.id
            WHERE cg.class_id = ? AND gm.student_id = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(localClass.id.toString(), freshStudent.id.toString())
        ).use { c -> if (c.moveToFirst()) c.getString(0).orEmpty() else "" }

        val stars = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM student_stars WHERE student_id = ?",
            arrayOf(freshStudent.id.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        val assignments = db.readableDatabase.rawQuery(
            """
            SELECT a.title, a.subject, a.due_date_shamsi, COALESCE(st.status, 'pending'), COALESCE(st.teacher_feedback, '')
            FROM assignments a
            LEFT JOIN student_tasks st ON st.assignment_id = a.id AND st.student_id = ?
            WHERE a.class_id = ?
            ORDER BY a.id DESC
            """.trimIndent(),
            arrayOf(freshStudent.id.toString(), localClass.id.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentAssignmentHistoryItem(
                            assignmentTitle = c.getString(0).orEmpty(),
                            subject = c.getString(1).orEmpty(),
                            dueDateShamsi = c.getString(2).orEmpty(),
                            status = c.getString(3).orEmpty(),
                            teacherFeedback = c.getString(4).orEmpty()
                        )
                    )
                }
            }
        }

        val examResults = db.readableDatabase.rawQuery(
            """
            SELECT e.title, e.subject, e.exam_date_shamsi, er.score, e.total_score, er.descriptive_level, er.note
            FROM exam_results er
            INNER JOIN exams e ON e.id = er.exam_id
            WHERE er.student_id = ?
            ORDER BY er.recorded_at DESC
            """.trimIndent(),
            arrayOf(freshStudent.id.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentExamHistoryItem(
                            examTitle = c.getString(0).orEmpty(),
                            subject = c.getString(1).orEmpty(),
                            examDateShamsi = c.getString(2).orEmpty(),
                            score = if (c.isNull(3)) null else c.getFloat(3),
                            totalScore = c.getFloat(4),
                            descriptiveLevel = c.getString(5).orEmpty(),
                            note = c.getString(6).orEmpty()
                        )
                    )
                }
            }
        }

        val readingChecks = db.readableDatabase.rawQuery(
            """
            SELECT passage_title, date_shamsi, words_count, duration_seconds, wpm, errors_note
            FROM reading_checks
            WHERE student_id = ?
            ORDER BY id DESC
            """.trimIndent(),
            arrayOf(freshStudent.id.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentReadingHistoryItem(
                            passageTitle = c.getString(0).orEmpty(),
                            dateShamsi = c.getString(1).orEmpty(),
                            wordsCount = c.getInt(2),
                            durationSeconds = c.getInt(3),
                            wpm = c.getInt(4),
                            errorsNote = c.getString(5).orEmpty()
                        )
                    )
                }
            }
        }

        val commLogs = getCommunicationLogs(localClass.id).filter { it.studentId == freshStudent.id }
        val reportCard = getOfficialReportCardData(freshStudent, localClass, teacherRepo, termTitle)

        return StudentFullDossierData(
            student = freshStudent,
            localClass = localClass,
            seatLabel = seatLabel,
            groupTitle = groupTitle,
            starCount = stars,
            attendanceSummary = teacherRepo.getStudentAttendanceSummary(freshStudent.id),
            attendanceHistory = teacherRepo.getStudentAttendanceHistory(freshStudent.id),
            assignments = assignments,
            examResults = examResults,
            readingChecks = readingChecks,
            evaluations = teacherRepo.getStudentEvaluations(freshStudent.id, 30),
            communicationLogs = commLogs,
            reportCard = reportCard
        )
    }

    fun loadDemoClassSample(
        teacherRepo: LocalTeacherRepository,
        eduRepo: LocalEducationRepository,
        toolsRepo: LocalClassToolsRepository,
        todayShamsi: String
    ): Long {
        val existing = teacherRepo.getClasses().firstOrNull { it.title == "پنجم الف — نمونه" }
        if (existing != null) return existing.id

        val classId = teacherRepo.addClass("پنجم الف — نمونه", "پنجم", "۱۴۰۵-۱۴۰۶")
        val demoStudents = listOf(
            listOf("امیرعلی", "رضایی", "رضا رضایی", "۰۹۱۲۳۴۵۶۷۰۱", "علاقه‌مند به ریاضی و حل مسئله"),
            listOf("سارا", "محمدی", "مریم کریمی", "۰۹۱۲۳۴۵۶۷۰۲", "مشارکت فعال در کار گروهی"),
            listOf("یاسین", "احمدی", "علی احمدی", "۰۹۱۲۳۴۵۶۷۰۳", "نیاز به تمرین بیشتر در املای تقریری"),
            listOf("فاطمه", "حسینی", "زهرا موسوی", "۰۹۱۲۳۴۵۶۷۰۴", "دقیق و منظم در تحویل تکالیف"),
            listOf("پارسا", "کاظمی", "حمید کاظمی", "۰۹۱۲۳۴۵۶۷۰۵", ""),
            listOf("نرگس", "باقری", "سعید باقری", "۰۹۱۲۳۴۵۶۷۰۶", "روان‌خوانی عالی"),
            listOf("متین", "نوری", "مجید نوری", "۰۹۱۲۳۴۵۶۷۰۷", ""),
            listOf("مهسا", "صادقی", "لیلا اکبری", "۰۹۱۲۳۴۵۶۷۰۸", "")
        )
        val studentIds = demoStudents.map { row ->
            teacherRepo.addStudent(classId, row[0], row[1], row[2], row[3], row[4])
        }

        // حضور و غیاب امروز
        studentIds.forEachIndexed { idx, sid ->
            val st = when (idx) {
                2 -> "late"
                6 -> "absent"
                else -> "present"
            }
            teacherRepo.saveAttendance(sid, classId, todayShamsi, st, if (st == "late") "تأخیر ۱۰ دقیقه‌ای" else "")
        }

        // برنامه هفتگی نمونه
        toolsRepo.addWeeklyLesson(classId, 1, 1, "قرآن و هدیه‌ها", "۰۸:۰۰", "۰۸:۴۵")
        toolsRepo.addWeeklyLesson(classId, 1, 2, "ریاضی", "۰۹:۰۰", "۰۹:۴۵")
        toolsRepo.addWeeklyLesson(classId, 1, 3, "فارسی و نگارش", "۱۰:۰۰", "۱۰:۴۵")
        toolsRepo.addWeeklyLesson(classId, 2, 1, "علوم تجربی", "۰۸:۰۰", "۰۸:۴۵")
        toolsRepo.addWeeklyLesson(classId, 2, 2, "مطالعات اجتماعی", "۰۹:۰۰", "۰۹:۴۵")

        // چینش صندلی و گروه‌بندی
        val createdStudents = teacherRepo.getStudents(classId)
        toolsRepo.randomizeSeating(classId, createdStudents, cols = 4)
        toolsRepo.createBalancedRandomGroups(classId, createdStudents, 2, "گروه")

        // ستاره‌ها و روان‌خوانی
        toolsRepo.awardStar(studentIds[0], classId, "مشارکت کلاسی", todayShamsi, "حل خلاقانه تمرین")
        toolsRepo.awardStar(studentIds[1], classId, "همکاری گروهی", todayShamsi, "راهنمایی هم‌گروهی‌ها")
        toolsRepo.awardStar(studentIds[5], classId, "نظم و ادب", todayShamsi, "")

        eduRepo.addReadingCheck(classId, studentIds[1], todayShamsi, "درس سوم فارسی: رازی و ساخت بیمارستان", 110, 62, "بدون غلط، لحن مناسب")
        eduRepo.addReadingCheck(classId, studentIds[2], todayShamsi, "درس سوم فارسی: رازی و ساخت بیمارستان", 95, 78, "نیاز به تمرین تشدید و نقطه‌گذاری")

        // تکلیف و ارزشیابی
        val a1 = eduRepo.addAssignment(classId, "تمرین صفحه ۲۴ کسرها", "ریاضی", "حل مسائل ۱ تا ۵ در دفتر ریاضی", todayShamsi)
        eduRepo.upsertStudentTask(studentIds[0], a1, "checked", "عالی و مرتب")
        eduRepo.upsertStudentTask(studentIds[1], a1, "submitted", "")
        eduRepo.upsertStudentTask(studentIds[3], a1, "checked", "پاسخ‌ها دقیق بود")

        eduRepo.addEvaluation(studentIds[0], classId, todayShamsi, "ریاضی", "حل مسئله کسرها", "خیلی خوب", "تسلط کامل بر روش مخرج مشترک")
        eduRepo.addEvaluation(studentIds[1], classId, todayShamsi, "فارسی", "روان‌خوانی و درک مطلب", "خیلی خوب", "بیان شیوا و دقیق")
        eduRepo.addEvaluation(studentIds[2], classId, todayShamsi, "فارسی", "املای تقریری", "قابل قبول", "مرور کلمات هم‌آوا")

        // طرح درس، بانک سؤال و آزمون نمونه
        eduRepo.saveLessonPlan(
            null, classId, "مقایسه و جمع کسرهای با مخرج نامساوی", "ریاضی", todayShamsi,
            "درک مفهوم کسرهای مساوی و پیدا کردن مخرج مشترک",
            "۱. مرور مفهوم کسر با شکل\n۲. فعالیت گروهی با نوار کاغذی\n۳. جمع‌بندی و تمرین",
            "تخته وایت‌برد، نوارهای کاغذی رنگی، کتاب درسی"
        )
        val q1Id = eduRepo.saveQuestion(null, "ریاضی", "پنجم", "حاصل جمع ۱/۲ + ۱/۴ کدام است؟", "mcq", "الف) ۲/۶   ب) ۳/۴   ج) ۱/۶   د) ۲/۴", "ب) ۳/۴", 2f)
        val q2Id = eduRepo.saveQuestion(null, "ریاضی", "پنجم", "دو کسر مساوی با ۲/۳ بنویسید.", "short", "", "۴/۶ و ۶/۹", 3f)
        val qs = eduRepo.getQuestions().filter { it.id == q1Id || it.id == q2Id }
        val examId = eduRepo.saveExamWithQuestions(null, classId, "آزمونک فصل دوم ریاضی", "ریاضی", todayShamsi, 20, "پاسخ‌ها را با راه‌حل بنویسید.", qs)
        eduRepo.upsertExamResult(examId, studentIds[0], 5f, "خیلی خوب", "کامل")
        eduRepo.upsertExamResult(examId, studentIds[1], 4.5f, "خیلی خوب", "")

        // کار معلم، یادداشت، رویداد، ارتباط با اولیا و یادآور
        saveTeacherTask(null, "بررسی دفتر مشق فارسی گروه اول", "بررسی صفحه ۱۸ تا ۲۰", "high")
        saveTeacherNote(null, "یادداشت جلسه شورای معلمان", "هماهنگی برای برگزاری نمایشگاه دست‌ساخته‌های علوم")
        saveEvent(null, "بازدید علمی یا آزمایشگاه مدرسه", todayShamsi, "آماده‌سازی ابزار آزمایش تغییر حالت مواد", "کلاسی")
        saveCommunicationLog(null, studentIds[2], "آقای احمدی", "phone", "پیگیری پیشرفت املا", "پیشنهاد تمرین ۱۰ دقیقه‌ای روزانه در منزل", todayShamsi, "follow_up")
        addClassFinance(classId, "جمع‌آوری هزینه کپی کاربرگ", 400000, "income", todayShamsi, "مشارکت اولیا")
        addClassFinance(classId, "خرید مقوا و ماژیک برای کار گروهی", 150000, "expense", todayShamsi, "")

        val oneHourLater = System.currentTimeMillis() + 3_600_000L
        teacherRepo.addReminder("ارسال گزارش تکالیف هفته به اولیا", oneHourLater, "بررسی دانش‌آموزان نیازمند پیگیری", "کلاسی", "weekly", "high")

        return classId
    }

    fun hasDemoClassSample(teacherRepo: LocalTeacherRepository): Boolean =
        teacherRepo.getClasses().any { it.title == DEMO_CLASS_TITLE }

    fun removeDemoClassSample(teacherRepo: LocalTeacherRepository): Boolean {
        val demoClasses = teacherRepo.getClasses().filter { it.title == DEMO_CLASS_TITLE }
        if (demoClasses.isEmpty()) return false

        val demoIds = demoClasses.map { it.id }
        demoClasses.forEach { cls ->
            teacherRepo.getStudents(cls.id).forEach { student ->
                ir.moalemyar.app.util.StudentPhotoUtils.deletePhotoFile(student.photoPath)
            }
        }

        // لغو یادآور نمونه و حذف آن از پایگاه داده
        teacherRepo.getReminders(includeCompleted = true)
            .filter { it.title == DEMO_REMINDER_TITLE }
            .forEach { teacherRepo.deleteReminder(it.id) }

        db.transaction { sqlDb ->
            demoIds.forEach { cid ->
                val cidArg = arrayOf(cid.toString())
                sqlDb.delete(
                    "communication_logs",
                    "student_id IN (SELECT id FROM students WHERE class_id = ?)",
                    cidArg
                )
                sqlDb.delete("lesson_plans", "class_id = ?", cidArg)
                sqlDb.delete("exams", "class_id = ?", cidArg)
                sqlDb.delete("class_finance", "class_id = ?", cidArg)
            }
            sqlDb.delete("teacher_tasks", "title = ?", arrayOf(DEMO_TASK_TITLE))
            sqlDb.delete("teacher_notes", "title = ?", arrayOf(DEMO_NOTE_TITLE))
            sqlDb.delete("events", "title = ?", arrayOf(DEMO_EVENT_TITLE))
            sqlDb.delete(
                "questions",
                "question IN (?, ?)",
                arrayOf(DEMO_QUESTION_1, DEMO_QUESTION_2)
            )
        }

        demoIds.forEach { cid ->
            teacherRepo.deleteClass(cid)
        }

        val featureRepo = LocalFeatureRepository(appContext)
        val savedSelected = featureRepo.getPreference("selected_class_id").toLongOrNull()
        if (savedSelected != null && savedSelected in demoIds) {
            val nextClassId = teacherRepo.getClasses().firstOrNull()?.id
            featureRepo.savePreference("selected_class_id", nextClassId?.toString().orEmpty())
        }
        return true
    }

    companion object {
        const val MAX_FINANCE_AMOUNT = 9_999_999_999_999L
        const val MAX_FINANCE_DIGITS = 13
        private const val DEMO_CLASS_TITLE = "پنجم الف — نمونه"
        private const val DEMO_TASK_TITLE = "بررسی دفتر مشق فارسی گروه اول"
        private const val DEMO_NOTE_TITLE = "یادداشت جلسه شورای معلمان"
        private const val DEMO_EVENT_TITLE = "بازدید علمی یا آزمایشگاه مدرسه"
        private const val DEMO_QUESTION_1 = "حاصل جمع ۱/۲ + ۱/۴ کدام است؟"
        private const val DEMO_QUESTION_2 = "دو کسر مساوی با ۲/۳ بنویسید."
        private const val DEMO_REMINDER_TITLE = "ارسال گزارش تکالیف هفته به اولیا"
    }
}
