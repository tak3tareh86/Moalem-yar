package ir.moalemyar.app.data.local

import android.content.Context

data class ClassGroupSummary(
    val id: Long,
    val classId: Long,
    val title: String,
    val colorTag: String,
    val memberIds: List<Long>
)

data class StudentStarRecord(
    val id: Long,
    val studentId: Long,
    val category: String,
    val dateShamsi: String,
    val note: String
)

data class WeeklyLessonRecord(
    val id: Long,
    val classId: Long,
    val weekday: Int,
    val period: Int,
    val subject: String,
    val startTime: String,
    val endTime: String,
    val room: String = "",
    val note: String = ""
)

data class SeatAssignment(
    val studentId: Long,
    val row: Int,
    val col: Int
)

/**
 * ابزارهای مکمل مدیریت کلاس: ورود گروهی دانش‌آموزان، گروه‌بندی، ستاره‌های تشویقی و برنامه هفتگی کلاس.
 */
class LocalClassToolsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database get() = MoalemYarDatabase.getInstance(appContext)

    fun addStudentsBulk(classId: Long, rawLines: String): Int {
        val parsed = rawLines
            .lineSequence()
            .map { line ->
                line.trim()
                    .replace(Regex("^[۰-۹0-9]+[.)\\-\\s]+"), "")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .map { cleaned ->
                val commaParts = cleaned.split('،', ',', '-', '؛')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                if (commaParts.size >= 2) {
                    commaParts.first() to commaParts.drop(1).joinToString(" ")
                } else {
                    val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
                    if (words.size >= 2) {
                        words.first() to words.drop(1).joinToString(" ")
                    } else {
                        words.first() to "دانش‌آموز"
                    }
                }
            }
            .toList()

        if (parsed.isEmpty()) return 0
        val now = System.currentTimeMillis()
        database.transaction {
            parsed.forEach { (firstName, lastName) ->
                database.insert(
                    "students",
                    LocalRecordFactory.values(
                        "class_id" to classId,
                        "first_name" to firstName,
                        "last_name" to lastName,
                        "parent_name" to "",
                        "parent_phone" to "",
                        "notes" to "",
                        "created_at" to now
                    )
                )
            }
        }
        return parsed.size
    }

    fun addStudentsFromSidaList(classId: Long, items: List<SidaStudentImportItem>): Int {
        if (items.isEmpty()) return 0
        val now = System.currentTimeMillis()
        var count = 0
        database.transaction {
            items.forEach { item ->
                if (item.firstName.isNotBlank() && item.lastName.isNotBlank()) {
                    val id = database.insert(
                        "students",
                        LocalRecordFactory.values(
                            "class_id" to classId,
                            "first_name" to item.firstName,
                            "last_name" to item.lastName,
                            "national_id" to item.nationalId,
                            "birth_date" to item.birthDate,
                            "parent_name" to item.parentName,
                            "parent_phone" to item.parentPhone,
                            "notes" to item.notes,
                            "photo_path" to "",
                            "created_at" to now
                        )
                    )
                    if (id > 0) count++
                }
            }
        }
        return count
    }

    fun getClassGroups(classId: Long): List<ClassGroupSummary> {
        val membersByGroup = mutableMapOf<Long, MutableList<Long>>()
        database.readableDatabase.rawQuery(
            "SELECT gm.group_id, gm.student_id FROM group_members gm INNER JOIN class_groups cg ON cg.id = gm.group_id WHERE cg.class_id = ?",
            arrayOf(classId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                membersByGroup.getOrPut(cursor.getLong(0)) { mutableListOf() }.add(cursor.getLong(1))
            }
        }

        return database.query(
            table = "class_groups",
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "id ASC"
        ).use { cursor ->
            buildList {
                val idIdx = cursor.getColumnIndexOrThrow("id")
                val titleIdx = cursor.getColumnIndexOrThrow("title")
                val colorIdx = cursor.getColumnIndexOrThrow("color_tag")
                while (cursor.moveToNext()) {
                    val groupId = cursor.getLong(idIdx)
                    add(
                        ClassGroupSummary(
                            id = groupId,
                            classId = classId,
                            title = cursor.getString(titleIdx).orEmpty(),
                            colorTag = cursor.getString(colorIdx).orEmpty(),
                            memberIds = membersByGroup[groupId].orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun getStudentGroupMap(classId: Long): Map<Long, String> =
        database.readableDatabase.rawQuery(
            "SELECT gm.student_id, cg.title FROM group_members gm INNER JOIN class_groups cg ON cg.id = gm.group_id WHERE cg.class_id = ?",
            arrayOf(classId.toString())
        ).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(cursor.getLong(0), cursor.getString(1).orEmpty())
                }
            }
        }

    fun saveClassGroup(
        classId: Long,
        title: String,
        colorTag: String,
        memberIds: List<Long>
    ): Long {
        require(title.isNotBlank()) { "نام گروه الزامی است." }
        return database.transaction {
            val groupId = database.insert(
                "class_groups",
                LocalRecordFactory.values(
                    "class_id" to classId,
                    "title" to title.trim(),
                    "color_tag" to colorTag,
                    "created_at" to System.currentTimeMillis()
                )
            )
            memberIds.distinct().forEach { studentId ->
                database.writableDatabase.delete(
                    "group_members",
                    "student_id = ? AND group_id IN (SELECT id FROM class_groups WHERE class_id = ?)",
                    arrayOf(studentId.toString(), classId.toString())
                )
                database.insert(
                    "group_members",
                    LocalRecordFactory.values("group_id" to groupId, "student_id" to studentId)
                )
            }
            groupId
        }
    }

    fun createBalancedRandomGroups(
        classId: Long,
        students: List<LocalStudent>,
        groupCount: Int,
        baseName: String = "گروه",
        replaceExisting: Boolean = true
    ): Int {
        if (students.isEmpty()) return 0
        val count = groupCount.coerceIn(2, students.size.coerceAtLeast(2))
        val colors = listOf("emerald", "gold", "turquoise", "forest", "coral", "indigo")
        val shuffled = students.shuffled()
        val buckets = List(count) { mutableListOf<Long>() }
        shuffled.forEachIndexed { idx, student ->
            buckets[idx % count].add(student.id)
        }

        database.transaction {
            if (replaceExisting) {
                database.writableDatabase.delete(
                    "class_groups",
                    "class_id = ?",
                    arrayOf(classId.toString())
                )
            }
            buckets.forEachIndexed { index, memberIds ->
                if (memberIds.isNotEmpty()) {
                    val persianNumber = (index + 1).toString().map { ch ->
                        if (ch in '0'..'9') ('۰'.code + (ch.code - '0'.code)).toChar() else ch
                    }.joinToString("")
                    val groupId = database.insert(
                        "class_groups",
                        LocalRecordFactory.values(
                            "class_id" to classId,
                            "title" to "${baseName.trim().ifBlank { "گروه" }} $persianNumber",
                            "color_tag" to colors[index % colors.size],
                            "created_at" to System.currentTimeMillis()
                        )
                    )
                    memberIds.forEach { studentId ->
                        database.insert(
                            "group_members",
                            LocalRecordFactory.values("group_id" to groupId, "student_id" to studentId)
                        )
                    }
                }
            }
        }
        return buckets.count { it.isNotEmpty() }
    }

    fun updateClassGroup(
        groupId: Long,
        title: String,
        colorTag: String,
        memberIds: List<Long>
    ): Boolean {
        require(title.isNotBlank()) { "نام گروه الزامی است." }
        var updated = false
        database.transaction {
            updated = database.update(
                "class_groups",
                groupId,
                LocalRecordFactory.values(
                    "title" to title.trim(),
                    "color_tag" to colorTag.trim().ifBlank { "emerald" }
                )
            ) > 0
            database.writableDatabase.delete(
                "group_members",
                "group_id = ?",
                arrayOf(groupId.toString())
            )
            memberIds.distinct().forEach { studentId ->
                database.insert(
                    "group_members",
                    LocalRecordFactory.values("group_id" to groupId, "student_id" to studentId)
                )
            }
        }
        return updated
    }

    fun deleteClassGroup(groupId: Long): Boolean = database.delete("class_groups", groupId) > 0

    fun awardStar(
        studentId: Long,
        classId: Long,
        category: String,
        shamsiDate: String,
        note: String = ""
    ): Long = database.insert(
        "student_stars",
        LocalRecordFactory.values(
            "student_id" to studentId,
            "class_id" to classId,
            "category" to category.trim().ifBlank { "مشارکت کلاسی" },
            "date_shamsi" to shamsiDate,
            "note" to note.trim(),
            "created_at" to System.currentTimeMillis()
        )
    )

    fun getClassStarCounts(classId: Long): Map<Long, Int> =
        database.readableDatabase.rawQuery(
            "SELECT student_id, COUNT(*) FROM student_stars WHERE class_id = ? GROUP BY student_id",
            arrayOf(classId.toString())
        ).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    put(cursor.getLong(0), cursor.getInt(1))
                }
            }
        }

    fun getStudentStars(studentId: Long, limit: Int = 10): List<StudentStarRecord> =
        database.readableDatabase.rawQuery(
            "SELECT id, student_id, category, date_shamsi, note FROM student_stars WHERE student_id = ? ORDER BY id DESC LIMIT ?",
            arrayOf(studentId.toString(), limit.coerceIn(1, 30).toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        StudentStarRecord(
                            id = cursor.getLong(0),
                            studentId = cursor.getLong(1),
                            category = cursor.getString(2).orEmpty(),
                            dateShamsi = cursor.getString(3).orEmpty(),
                            note = cursor.getString(4).orEmpty()
                        )
                    )
                }
            }
        }

    fun getAllWeeklyLessons(classId: Long): List<WeeklyLessonRecord> =
        database.query(
            table = "weekly_lessons",
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "weekday ASC, period ASC"
        ).use { cursor ->
            buildList {
                val idIdx = cursor.getColumnIndexOrThrow("id")
                val weekdayIdx = cursor.getColumnIndexOrThrow("weekday")
                val periodIdx = cursor.getColumnIndexOrThrow("period")
                val subjectIdx = cursor.getColumnIndexOrThrow("subject")
                val startIdx = cursor.getColumnIndexOrThrow("start_time")
                val endIdx = cursor.getColumnIndexOrThrow("end_time")
                val roomIdx = cursor.getColumnIndex("room")
                val noteIdx = cursor.getColumnIndex("note")
                while (cursor.moveToNext()) {
                    add(
                        WeeklyLessonRecord(
                            id = cursor.getLong(idIdx),
                            classId = classId,
                            weekday = cursor.getInt(weekdayIdx),
                            period = cursor.getInt(periodIdx),
                            subject = cursor.getString(subjectIdx).orEmpty(),
                            startTime = cursor.getString(startIdx).orEmpty(),
                            endTime = cursor.getString(endIdx).orEmpty(),
                            room = if (roomIdx >= 0 && !cursor.isNull(roomIdx)) cursor.getString(roomIdx).orEmpty() else "",
                            note = if (noteIdx >= 0 && !cursor.isNull(noteIdx)) cursor.getString(noteIdx).orEmpty() else ""
                        )
                    )
                }
            }
        }

    fun addWeeklyLesson(
        classId: Long,
        weekday: Int,
        period: Int,
        subject: String,
        startTime: String = "",
        endTime: String = "",
        room: String = "",
        note: String = ""
    ): Long {
        require(subject.isNotBlank()) { "نام درس الزامی است." }
        return database.insert(
            "weekly_lessons",
            LocalRecordFactory.values(
                "class_id" to classId,
                "weekday" to weekday.coerceIn(1, 7),
                "period" to period.coerceIn(1, 8),
                "subject" to subject.trim(),
                "start_time" to startTime.trim(),
                "end_time" to endTime.trim(),
                "room" to room.trim(),
                "note" to note.trim()
            )
        )
    }

    fun updateWeeklyLesson(
        id: Long,
        period: Int,
        subject: String,
        startTime: String = "",
        endTime: String = "",
        room: String = "",
        note: String = ""
    ): Boolean {
        require(subject.isNotBlank()) { "نام درس الزامی است." }
        return database.update(
            "weekly_lessons",
            id,
            LocalRecordFactory.values(
                "period" to period.coerceIn(1, 8),
                "subject" to subject.trim(),
                "start_time" to startTime.trim(),
                "end_time" to endTime.trim(),
                "room" to room.trim(),
                "note" to note.trim()
            )
        ) > 0
    }

    fun deleteWeeklyLesson(id: Long): Boolean = database.delete("weekly_lessons", id) > 0

    // --- چینش صندلی کلاس ---
    fun getClassSeating(classId: Long): List<SeatAssignment> =
        database.query(
            table = "class_seating",
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "seat_row ASC, seat_col ASC"
        ).use { c ->
            buildList {
                val stuIdx = c.getColumnIndexOrThrow("student_id")
                val rowIdx = c.getColumnIndexOrThrow("seat_row")
                val colIdx = c.getColumnIndexOrThrow("seat_col")
                while (c.moveToNext()) {
                    add(SeatAssignment(c.getLong(stuIdx), c.getInt(rowIdx), c.getInt(colIdx)))
                }
            }
        }

    fun assignSeat(classId: Long, studentId: Long, row: Int, col: Int) {
        val now = System.currentTimeMillis()
        database.transaction {
            val currentForStudent = database.query(
                table = "class_seating",
                columns = arrayOf("seat_row", "seat_col"),
                selection = "class_id = ? AND student_id = ?",
                selectionArgs = arrayOf(classId.toString(), studentId.toString())
            ).use { if (it.moveToFirst()) it.getInt(0) to it.getInt(1) else null }

            val currentOccupant = database.query(
                table = "class_seating",
                columns = arrayOf("student_id"),
                selection = "class_id = ? AND seat_row = ? AND seat_col = ?",
                selectionArgs = arrayOf(classId.toString(), row.toString(), col.toString())
            ).use { if (it.moveToFirst()) it.getLong(0) else null }

            if (currentOccupant != null && currentOccupant != studentId) {
                if (currentForStudent != null) {
                    database.writableDatabase.update(
                        "class_seating",
                        LocalRecordFactory.values(
                            "seat_row" to currentForStudent.first,
                            "seat_col" to currentForStudent.second,
                            "updated_at" to now
                        ),
                        "class_id = ? AND student_id = ?",
                        arrayOf(classId.toString(), currentOccupant.toString())
                    )
                } else {
                    database.writableDatabase.delete(
                        "class_seating",
                        "class_id = ? AND student_id = ?",
                        arrayOf(classId.toString(), currentOccupant.toString())
                    )
                }
            }

            if (currentForStudent != null) {
                database.writableDatabase.update(
                    "class_seating",
                    LocalRecordFactory.values(
                        "seat_row" to row,
                        "seat_col" to col,
                        "updated_at" to now
                    ),
                    "class_id = ? AND student_id = ?",
                    arrayOf(classId.toString(), studentId.toString())
                )
            } else {
                database.insert(
                    "class_seating",
                    LocalRecordFactory.values(
                        "class_id" to classId,
                        "student_id" to studentId,
                        "seat_row" to row,
                        "seat_col" to col,
                        "updated_at" to now
                    )
                )
            }
        }
    }

    fun randomizeSeating(classId: Long, students: List<LocalStudent>, cols: Int = 4): Int {
        if (students.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val shuffled = students.shuffled()
        database.transaction {
            database.writableDatabase.delete("class_seating", "class_id = ?", arrayOf(classId.toString()))
            shuffled.forEachIndexed { index, student ->
                val row = index / cols
                val col = index % cols
                database.insert(
                    "class_seating",
                    LocalRecordFactory.values(
                        "class_id" to classId,
                        "student_id" to student.id,
                        "seat_row" to row,
                        "seat_col" to col,
                        "updated_at" to now
                    )
                )
            }
        }
        return shuffled.size
    }

    fun clearSeat(classId: Long, row: Int, col: Int): Boolean =
        database.writableDatabase.delete(
            "class_seating",
            "class_id = ? AND seat_row = ? AND seat_col = ?",
            arrayOf(classId.toString(), row.toString(), col.toString())
        ) > 0

    fun rotateSeatingWeekly(classId: Long, students: List<LocalStudent>, cols: Int = 4): Int {
        if (students.isEmpty()) return 0
        val existing = getClassSeating(classId)
        if (existing.isEmpty()) return randomizeSeating(classId, students, cols)
        val validStudentIds = students.map { it.id }.toSet()
        val activeSeats = existing.filter { it.studentId in validStudentIds }
        if (activeSeats.isEmpty()) return randomizeSeating(classId, students, cols)

        val minGridRows = (((students.size - 1) / cols) + 1).coerceAtLeast(3)
        val maxOccupiedRow = activeSeats.maxOf { it.row } + 1
        val totalRows = maxOf(minGridRows, maxOccupiedRow)
        val now = System.currentTimeMillis()
        val occupiedAfterRotate = mutableSetOf<Pair<Int, Int>>()
        val mappedIds = activeSeats.map { it.studentId }.toSet()
        val missing = students.filter { it.id !in mappedIds }

        database.transaction {
            activeSeats.forEach { seat ->
                val nextRow = if (totalRows > 1) (seat.row - 1 + totalRows) % totalRows else 0
                occupiedAfterRotate.add(nextRow to seat.col)
                database.writableDatabase.update(
                    "class_seating",
                    LocalRecordFactory.values("seat_row" to nextRow, "updated_at" to now),
                    "class_id = ? AND student_id = ?",
                    arrayOf(classId.toString(), seat.studentId.toString())
                )
            }
            var nextIndex = 0
            missing.forEach { stu ->
                var row: Int
                var col: Int
                do {
                    row = nextIndex / cols
                    col = nextIndex % cols
                    nextIndex++
                } while ((row to col) in occupiedAfterRotate)
                occupiedAfterRotate.add(row to col)
                database.insert(
                    "class_seating",
                    LocalRecordFactory.values(
                        "class_id" to classId,
                        "student_id" to stu.id,
                        "seat_row" to row,
                        "seat_col" to col,
                        "updated_at" to now
                    )
                )
            }
        }
        return students.size
    }

    fun clearSeating(classId: Long) {
        database.writableDatabase.delete("class_seating", "class_id = ?", arrayOf(classId.toString()))
    }
}
