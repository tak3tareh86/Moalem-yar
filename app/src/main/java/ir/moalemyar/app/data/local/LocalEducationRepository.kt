package ir.moalemyar.app.data.local

import android.content.Context
import ir.moalemyar.app.ui.theme.toAsciiDigits

data class AssignmentRecord(
    val id: Long,
    val classId: Long,
    val title: String,
    val subject: String,
    val description: String,
    val dueDateShamsi: String,
    val status: String,
    val submittedCount: Int,
    val checkedCount: Int
)

data class StudentAssignmentTaskRecord(
    val id: Long,
    val studentId: Long,
    val assignmentId: Long,
    val status: String,
    val teacherFeedback: String,
    val score: Float? = null
)

data class EvaluationRecord(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val classId: Long,
    val dateShamsi: String,
    val subject: String,
    val criterion: String,
    val level: String,
    val feedback: String
)

data class StudentProgressRecord(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val subject: String,
    val skill: String,
    val progressValue: Float,
    val note: String
)

data class LessonPlanRecord(
    val id: Long,
    val classId: Long?,
    val title: String,
    val subject: String,
    val lessonDateShamsi: String,
    val objectives: String,
    val steps: String,
    val materials: String
)

data class QuestionRecord(
    val id: Long,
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

data class QuestionPackageRecord(
    val id: Long,
    val title: String,
    val subject: String,
    val grade: String,
    val sourceFile: String,
    val importedAt: Long,
    val questionCount: Int
)

data class QuestionPackageImportSummary(
    val packageId: Long,
    val addedQuestions: Int,
    val linkedExistingQuestions: Int,
    val duplicateInFile: Int = 0,
    val totalQuestions: Int
)

data class ExamRecord(
    val id: Long,
    val classId: Long?,
    val title: String,
    val subject: String,
    val examDateShamsi: String,
    val durationMinutes: Int,
    val totalScore: Float,
    val instructions: String,
    val questionCount: Int
)

data class ExamQuestionLinkRecord(
    val id: Long,
    val examId: Long,
    val questionId: Long?,
    val questionText: String,
    val score: Float,
    val position: Int
)

data class ExamQuestionDetailRecord(
    val id: Long,
    val examId: Long,
    val questionId: Long?,
    val questionText: String,
    val answerText: String,
    val questionType: String,
    val optionsText: String,
    val score: Float,
    val position: Int
)

data class ExamResultRecord(
    val id: Long,
    val examId: Long,
    val studentId: Long,
    val score: Float?,
    val descriptiveLevel: String,
    val note: String
)

data class ReadingCheckRecord(
    val id: Long,
    val classId: Long,
    val studentId: Long,
    val studentName: String,
    val dateShamsi: String,
    val passageTitle: String,
    val wordsCount: Int,
    val durationSeconds: Int,
    val wpm: Int,
    val errorsNote: String
)

data class LearningResourceRecord(
    val id: Long,
    val title: String,
    val subject: String,
    val grade: String,
    val resourceType: String,
    val uri: String,
    val description: String
)

data class WorksheetRecord(
    val id: Long,
    val title: String,
    val subject: String,
    val grade: String,
    val body: String
)

class LocalEducationRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)

    // --- تکالیف و پیگیری تحویل ---
    fun getAssignments(classId: Long): List<AssignmentRecord> {
        val countsByAssignment = mutableMapOf<Long, Pair<Int, Int>>()
        db.readableDatabase.rawQuery(
            """
            SELECT st.assignment_id,
                   SUM(CASE WHEN st.status IN ('submitted', 'checked') THEN 1 ELSE 0 END) AS submitted_cnt,
                   SUM(CASE WHEN st.status = 'checked' THEN 1 ELSE 0 END) AS checked_cnt
            FROM student_tasks st
            INNER JOIN assignments a ON a.id = st.assignment_id
            WHERE a.class_id = ?
            GROUP BY st.assignment_id
            """.trimIndent(),
            arrayOf(classId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                countsByAssignment[c.getLong(0)] = c.getInt(1) to c.getInt(2)
            }
        }

        return db.query(
            table = "assignments",
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "CASE WHEN status = 'open' THEN 0 ELSE 1 END, id DESC"
        ).use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val subjectIdx = c.getColumnIndex("subject")
                val descIdx = c.getColumnIndexOrThrow("description")
                val dueIdx = c.getColumnIndexOrThrow("due_date_shamsi")
                val statusIdx = c.getColumnIndexOrThrow("status")
                while (c.moveToNext()) {
                    val id = c.getLong(idIdx)
                    val counts = countsByAssignment[id] ?: (0 to 0)
                    add(
                        AssignmentRecord(
                            id = id,
                            classId = classId,
                            title = c.getString(titleIdx).orEmpty(),
                            subject = if (subjectIdx >= 0) c.getString(subjectIdx).orEmpty() else "",
                            description = c.getString(descIdx).orEmpty(),
                            dueDateShamsi = c.getString(dueIdx).orEmpty(),
                            status = c.getString(statusIdx).orEmpty().ifBlank { "open" },
                            submittedCount = counts.first,
                            checkedCount = counts.second
                        )
                    )
                }
            }
        }
    }

    fun addAssignment(classId: Long, title: String, subject: String, description: String, dueDateShamsi: String): Long {
        require(title.isNotBlank()) { "عنوان تکلیف الزامی است." }
        return db.insert(
            "assignments",
            LocalRecordFactory.values(
                "class_id" to classId,
                "title" to title.trim(),
                "subject" to subject.trim(),
                "description" to description.trim(),
                "due_date_shamsi" to dueDateShamsi.trim().toAsciiDigits(),
                "status" to "open",
                "created_at" to System.currentTimeMillis()
            )
        )
    }

    fun updateAssignment(id: Long, title: String, subject: String, description: String, dueDateShamsi: String, status: String): Boolean {
        require(title.isNotBlank()) { "عنوان تکلیف الزامی است." }
        return db.update(
            "assignments",
            id,
            LocalRecordFactory.values(
                "title" to title.trim(),
                "subject" to subject.trim(),
                "description" to description.trim(),
                "due_date_shamsi" to dueDateShamsi.trim().toAsciiDigits(),
                "status" to status
            )
        ) > 0
    }

    fun duplicateAssignmentToClass(assignment: AssignmentRecord, targetClassId: Long): Long =
        addAssignment(
            classId = targetClassId,
            title = assignment.title,
            subject = assignment.subject,
            description = assignment.description,
            dueDateShamsi = assignment.dueDateShamsi
        )

    fun setAssignmentStatus(id: Long, status: String): Boolean =
        db.update("assignments", id, LocalRecordFactory.values("status" to status)) > 0

    fun deleteAssignment(id: Long): Boolean = db.delete("assignments", id) > 0

    fun getStudentTasksForAssignment(assignmentId: Long): Map<Long, StudentAssignmentTaskRecord> =
        db.query(
            table = "student_tasks",
            selection = "assignment_id = ?",
            selectionArgs = arrayOf(assignmentId.toString()),
            orderBy = "id DESC"
        ).use { c ->
            buildMap {
                val idIdx = c.getColumnIndexOrThrow("id")
                val stuIdx = c.getColumnIndexOrThrow("student_id")
                val statusIdx = c.getColumnIndexOrThrow("status")
                val fbIdx = c.getColumnIndexOrThrow("teacher_feedback")
                val scoreIdx = c.getColumnIndex("score")
                while (c.moveToNext()) {
                    val studentId = c.getLong(stuIdx)
                    if (!containsKey(studentId)) {
                        val scoreVal = if (scoreIdx >= 0 && !c.isNull(scoreIdx)) c.getFloat(scoreIdx) else null
                        put(
                            studentId,
                            StudentAssignmentTaskRecord(
                                id = c.getLong(idIdx),
                                studentId = studentId,
                                assignmentId = assignmentId,
                                status = c.getString(statusIdx).orEmpty().ifBlank { "pending" },
                                teacherFeedback = c.getString(fbIdx).orEmpty(),
                                score = scoreVal
                            )
                        )
                    }
                }
            }
        }

    fun upsertStudentTask(
        studentId: Long,
        assignmentId: Long,
        status: String,
        feedback: String? = null,
        score: Float? = null,
        updateMeta: Boolean = false
    ) {
        val existing = db.query(
            table = "student_tasks",
            columns = arrayOf("id", "teacher_feedback", "score"),
            selection = "student_id = ? AND assignment_id = ?",
            selectionArgs = arrayOf(studentId.toString(), assignmentId.toString()),
            orderBy = "id DESC"
        ).use { c ->
            if (c.moveToFirst()) {
                Triple(
                    c.getLong(0),
                    c.getString(1).orEmpty(),
                    if (!c.isNull(2)) c.getFloat(2) else null
                )
            } else null
        }

        val finalFeedback = if (updateMeta) feedback.orEmpty().trim() else existing?.second.orEmpty()
        val finalScore = if (updateMeta) score else existing?.third

        val values = LocalRecordFactory.values(
            "student_id" to studentId,
            "assignment_id" to assignmentId,
            "status" to status,
            "teacher_feedback" to finalFeedback,
            "score" to finalScore,
            "submitted_at" to if (status != "pending") System.currentTimeMillis() else null
        )
        if (existing == null) db.insert("student_tasks", values)
        else db.update("student_tasks", existing.first, values)
    }

    fun markAllStudentsTaskStatus(classId: Long, assignmentId: Long, status: String) {
        val studentIds = db.query(
            table = "students",
            columns = arrayOf("id"),
            selection = "class_id = ?",
            selectionArgs = arrayOf(classId.toString()),
            orderBy = "id ASC"
        ).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }

        db.transaction {
            studentIds.forEach { stuId ->
                upsertStudentTask(stuId, assignmentId, status)
            }
        }
    }

    // --- ارزشیابی توصیفی و پیشرفت ---
    fun getEvaluations(classId: Long): List<EvaluationRecord> =
        db.readableDatabase.rawQuery(
            """
            SELECT e.id, e.student_id, s.first_name || ' ' || s.last_name AS student_name,
                   e.class_id, e.date_shamsi, e.subject, e.criterion, e.level, e.feedback
            FROM evaluations e
            INNER JOIN students s ON s.id = e.student_id
            WHERE e.class_id = ?
            ORDER BY e.id DESC
            LIMIT 250
            """.trimIndent(),
            arrayOf(classId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        EvaluationRecord(
                            id = c.getLong(0),
                            studentId = c.getLong(1),
                            studentName = c.getString(2).orEmpty(),
                            classId = c.getLong(3),
                            dateShamsi = c.getString(4).orEmpty(),
                            subject = c.getString(5).orEmpty(),
                            criterion = c.getString(6).orEmpty(),
                            level = c.getString(7).orEmpty(),
                            feedback = c.getString(8).orEmpty()
                        )
                    )
                }
            }
        }

    fun addEvaluation(
        studentId: Long,
        classId: Long,
        dateShamsi: String,
        subject: String,
        criterion: String,
        level: String,
        feedback: String
    ): Long {
        require(criterion.isNotBlank()) { "معیار ارزشیابی الزامی است." }
        return db.insert(
            "evaluations",
            LocalRecordFactory.values(
                "student_id" to studentId,
                "class_id" to classId,
                "date_shamsi" to dateShamsi.trim().toAsciiDigits(),
                "subject" to subject.trim(),
                "criterion" to criterion.trim(),
                "level" to level.ifBlank { "خوب" },
                "feedback" to feedback.trim()
            )
        )
    }

    fun addBatchEvaluations(
        classId: Long,
        dateShamsi: String,
        subject: String,
        criterion: String,
        studentLevels: Map<Long, String>
    ): Int {
        require(criterion.isNotBlank()) { "معیار ارزشیابی الزامی است." }
        if (studentLevels.isEmpty()) return 0
        val normDate = dateShamsi.trim().toAsciiDigits()
        db.transaction {
            studentLevels.forEach { (studentId, level) ->
                db.insert(
                    "evaluations",
                    LocalRecordFactory.values(
                        "student_id" to studentId,
                        "class_id" to classId,
                        "date_shamsi" to normDate,
                        "subject" to subject.trim(),
                        "criterion" to criterion.trim(),
                        "level" to level,
                        "feedback" to ""
                    )
                )
            }
        }
        return studentLevels.size
    }

    fun updateEvaluation(
        id: Long,
        dateShamsi: String,
        subject: String,
        criterion: String,
        level: String,
        feedback: String
    ): Boolean {
        require(criterion.isNotBlank()) { "معیار ارزشیابی الزامی است." }
        return db.update(
            "evaluations",
            id,
            LocalRecordFactory.values(
                "date_shamsi" to dateShamsi.trim().toAsciiDigits(),
                "subject" to subject.trim(),
                "criterion" to criterion.trim(),
                "level" to level.ifBlank { "خوب" },
                "feedback" to feedback.trim()
            )
        ) > 0
    }

    fun deleteEvaluation(id: Long): Boolean = db.delete("evaluations", id) > 0

    fun getStudentProgress(classId: Long): List<StudentProgressRecord> =
        db.readableDatabase.rawQuery(
            """
            SELECT sp.id, sp.student_id, s.first_name || ' ' || s.last_name AS student_name,
                   sp.subject, sp.skill, sp.progress_value, sp.note
            FROM student_progress sp
            INNER JOIN students s ON s.id = sp.student_id
            WHERE s.class_id = ?
            ORDER BY sp.updated_at DESC, sp.id DESC
            """.trimIndent(),
            arrayOf(classId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentProgressRecord(
                            id = c.getLong(0),
                            studentId = c.getLong(1),
                            studentName = c.getString(2).orEmpty(),
                            subject = c.getString(3).orEmpty(),
                            skill = c.getString(4).orEmpty(),
                            progressValue = c.getFloat(5).coerceIn(0f, 100f),
                            note = c.getString(6).orEmpty()
                        )
                    )
                }
            }
        }

    fun saveStudentProgress(
        id: Long?,
        studentId: Long,
        subject: String,
        skill: String,
        progressValue: Float,
        note: String
    ): Long {
        require(skill.isNotBlank()) { "عنوان مهارت یا نشانه یادگیری الزامی است." }
        val values = LocalRecordFactory.values(
            "student_id" to studentId,
            "subject" to subject.trim(),
            "skill" to skill.trim(),
            "progress_value" to progressValue.coerceIn(0f, 100f),
            "note" to note.trim(),
            "updated_at" to System.currentTimeMillis()
        )
        return if (id == null) db.insert("student_progress", values)
        else {
            db.update("student_progress", id, values)
            id
        }
    }

    fun deleteStudentProgress(id: Long): Boolean = db.delete("student_progress", id) > 0

    // --- طرح درس ---
    fun getLessonPlans(classId: Long?): List<LessonPlanRecord> {
        val (sel, args) = if (classId != null) {
            "(class_id = ? OR class_id IS NULL)" to arrayOf(classId.toString())
        } else null to null
        return db.query("lesson_plans", selection = sel, selectionArgs = args, orderBy = "id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val clsIdx = c.getColumnIndexOrThrow("class_id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val subjIdx = c.getColumnIndexOrThrow("subject")
                val dateIdx = c.getColumnIndexOrThrow("lesson_date_shamsi")
                val objIdx = c.getColumnIndexOrThrow("objectives")
                val stepsIdx = c.getColumnIndexOrThrow("steps")
                val matIdx = c.getColumnIndexOrThrow("materials")
                while (c.moveToNext()) {
                    add(
                        LessonPlanRecord(
                            id = c.getLong(idIdx),
                            classId = if (c.isNull(clsIdx)) null else c.getLong(clsIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            subject = c.getString(subjIdx).orEmpty(),
                            lessonDateShamsi = c.getString(dateIdx).orEmpty(),
                            objectives = c.getString(objIdx).orEmpty(),
                            steps = c.getString(stepsIdx).orEmpty(),
                            materials = c.getString(matIdx).orEmpty()
                        )
                    )
                }
            }
        }
    }

    fun saveLessonPlan(
        id: Long?,
        classId: Long?,
        title: String,
        subject: String,
        dateShamsi: String,
        objectives: String,
        steps: String,
        materials: String
    ): Long {
        require(title.isNotBlank()) { "عنوان طرح درس الزامی است." }
        val values = LocalRecordFactory.values(
            "class_id" to classId,
            "title" to title.trim(),
            "subject" to subject.trim(),
            "lesson_date_shamsi" to dateShamsi.trim().toAsciiDigits(),
            "objectives" to objectives.trim(),
            "steps" to steps.trim(),
            "materials" to materials.trim(),
            "created_at" to System.currentTimeMillis()
        )
        return if (id == null) db.insert("lesson_plans", values)
        else {
            db.update("lesson_plans", id, values)
            id
        }
    }

    fun duplicateLessonPlanToClass(plan: LessonPlanRecord, targetClassId: Long): Long =
        saveLessonPlan(
            id = null,
            classId = targetClassId,
            title = plan.title,
            subject = plan.subject,
            dateShamsi = plan.lessonDateShamsi,
            objectives = plan.objectives,
            steps = plan.steps,
            materials = plan.materials
        )

    fun deleteLessonPlan(id: Long): Boolean = db.delete("lesson_plans", id) > 0

    // --- بانک سؤال و آزمون‌ساز ---
    fun getQuestions(): List<QuestionRecord> =
        db.query("questions", orderBy = "id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val subjIdx = c.getColumnIndexOrThrow("subject")
                val gradeIdx = c.getColumnIndexOrThrow("grade")
                val qIdx = c.getColumnIndexOrThrow("question")
                val typeIdx = c.getColumnIndexOrThrow("question_type")
                val optIdx = c.getColumnIndexOrThrow("options_json")
                val ansIdx = c.getColumnIndexOrThrow("answer")
                val scoreIdx = c.getColumnIndexOrThrow("score")
                val difficultyIdx = c.getColumnIndexOrThrow("difficulty")
                val topicIdx = c.getColumnIndexOrThrow("topic")
                while (c.moveToNext()) {
                    add(
                        QuestionRecord(
                            id = c.getLong(idIdx),
                            subject = c.getString(subjIdx).orEmpty(),
                            grade = c.getString(gradeIdx).orEmpty(),
                            question = c.getString(qIdx).orEmpty(),
                            questionType = c.getString(typeIdx).orEmpty().ifBlank { "short" },
                            optionsText = c.getString(optIdx).orEmpty(),
                            answer = c.getString(ansIdx).orEmpty(),
                            score = c.getFloat(scoreIdx).coerceAtLeast(0.25f),
                            difficulty = c.getString(difficultyIdx).orEmpty().ifBlank { "medium" },
                            topic = c.getString(topicIdx).orEmpty()
                        )
                    )
                }
            }
        }

    fun saveQuestion(
        id: Long?,
        subject: String,
        grade: String,
        question: String,
        questionType: String,
        optionsText: String,
        answer: String,
        score: Float,
        difficulty: String = "medium",
        topic: String = ""
    ): Long {
        require(question.isNotBlank()) { "متن سؤال الزامی است." }
        val values = LocalRecordFactory.values(
            "subject" to subject.trim(),
            "grade" to grade.trim(),
            "question" to question.trim(),
            "question_type" to questionType,
            "options_json" to optionsText.trim(),
            "answer" to answer.trim(),
            "score" to score.coerceAtLeast(0.25f),
            "difficulty" to (difficulty.takeIf { it in setOf("easy", "medium", "hard") } ?: "medium"),
            "topic" to topic.trim().take(100)
        )
        return if (id == null) db.insert("questions", values)
        else {
            db.update("questions", id, values)
            id
        }
    }

    fun deleteQuestion(id: Long): Boolean = db.delete("questions", id) > 0

    fun importQuestionPackage(
        document: QuestionPackageDocument,
        sourceFile: String = ""
    ): QuestionPackageImportSummary {
        require(document.title.isNotBlank()) { "نام بسته سؤال الزامی است." }
        require(document.questions.isNotEmpty()) { "بسته سؤال خالی است." }
        require(document.questions.size <= QuestionPackageIO.MAX_QUESTIONS) { "تعداد سؤال‌های بسته بیش از حد مجاز است." }

        return db.transaction { writable ->
            val packageId = writable.insertOrThrow(
                "question_packages",
                null,
                LocalRecordFactory.values(
                    "title" to document.title.trim().take(120),
                    "subject" to document.subject.trim().take(100),
                    "grade" to document.grade.trim().take(40),
                    "source_file" to sourceFile.substringAfterLast('/').substringAfterLast('\\').take(180),
                    "imported_at" to System.currentTimeMillis()
                )
            )

            val existingQuestions = getQuestions()
            val known = existingQuestions.associateBy { questionFingerprint(it.subject, it.grade, it.question, it.questionType, it.optionsText, it.answer, it.topic) }.toMutableMap()
            var added = 0
            var linkedExisting = 0
            var duplicateInFile = 0
            val linkedIds = mutableSetOf<Long>()

            document.questions.forEach { item ->
                val key = questionFingerprint(item.subject, item.grade, item.question, item.questionType, item.optionsText, item.answer, item.topic)
                val existing = known[key]
                val isNewInsert = existing == null
                val questionId = if (existing != null) {
                    existing.id
                } else {
                    val id = writable.insertOrThrow(
                        "questions",
                        null,
                        LocalRecordFactory.values(
                            "subject" to item.subject.trim(),
                            "grade" to item.grade.trim(),
                            "question" to item.question.trim(),
                            "question_type" to item.questionType.trim().ifBlank { "short" },
                            "options_json" to item.optionsText.trim(),
                            "answer" to item.answer.trim(),
                            "score" to item.score.coerceAtLeast(0.25f),
                            "difficulty" to item.difficulty,
                            "topic" to item.topic
                        )
                    )
                    added++
                    val created = QuestionRecord(
                        id = id,
                        subject = item.subject,
                        grade = item.grade,
                        question = item.question,
                        questionType = item.questionType,
                        optionsText = item.optionsText,
                        answer = item.answer,
                        score = item.score.coerceAtLeast(0.25f),
                        difficulty = item.difficulty,
                        topic = item.topic
                    )
                    known[key] = created
                    id
                }
                if (linkedIds.add(questionId)) {
                    if (!isNewInsert) {
                        linkedExisting++
                    }
                    writable.insertOrThrow(
                        "question_package_items",
                        null,
                        LocalRecordFactory.values("package_id" to packageId, "question_id" to questionId)
                    )
                } else {
                    duplicateInFile++
                }
            }

            QuestionPackageImportSummary(
                packageId = packageId,
                addedQuestions = added,
                linkedExistingQuestions = linkedExisting,
                duplicateInFile = duplicateInFile,
                totalQuestions = linkedIds.size
            )
        }
    }

    fun getQuestionPackages(): List<QuestionPackageRecord> =
        db.readableDatabase.rawQuery(
            """
            SELECT p.id, p.title, p.subject, p.grade, p.source_file, p.imported_at,
                   COUNT(i.question_id) AS question_count
            FROM question_packages p
            LEFT JOIN question_package_items i ON i.package_id = p.id
            GROUP BY p.id
            ORDER BY p.imported_at DESC, p.id DESC
            """.trimIndent(),
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        QuestionPackageRecord(
                            id = cursor.getLong(0),
                            title = cursor.getString(1).orEmpty(),
                            subject = cursor.getString(2).orEmpty(),
                            grade = cursor.getString(3).orEmpty(),
                            sourceFile = cursor.getString(4).orEmpty(),
                            importedAt = cursor.getLong(5),
                            questionCount = cursor.getInt(6)
                        )
                    )
                }
            }
        }

    fun getQuestionsForPackage(packageId: Long): List<QuestionRecord> {
        val ids = db.readableDatabase.rawQuery(
            "SELECT question_id FROM question_package_items WHERE package_id = ? ORDER BY rowid ASC",
            arrayOf(packageId.toString())
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) } }
        if (ids.isEmpty()) return emptyList()
        val byId = getQuestions().associateBy { it.id }
        return ids.mapNotNull(byId::get)
    }

    fun exportQuestionPackageJson(packageId: Long): String? =
        buildPackageDocument(packageId)?.let(QuestionPackageIO::toJson)

    fun exportQuestionPackageCsv(packageId: Long): String? =
        buildPackageDocument(packageId)?.let(QuestionPackageIO::toCsv)

    fun exportQuestionPackageXlsx(packageId: Long): ByteArray? =
        buildPackageDocument(packageId)?.let(QuestionPackageIO::toXlsxBytes)

    private fun buildPackageDocument(packageId: Long): QuestionPackageDocument? {
        val packageInfo = getQuestionPackages().firstOrNull { it.id == packageId } ?: return null
        val questions = getQuestionsForPackage(packageId)
        if (questions.isEmpty()) return null
        return QuestionPackageDocument(
            title = packageInfo.title,
            subject = packageInfo.subject,
            grade = packageInfo.grade,
            questions = questions.map {
                QuestionPackageItem(
                    subject = it.subject,
                    grade = it.grade,
                    question = it.question,
                    questionType = it.questionType,
                    optionsText = it.optionsText,
                    answer = it.answer,
                    score = it.score,
                    difficulty = it.difficulty,
                    topic = it.topic
                )
            }
        )
    }

    fun renameQuestionPackage(
        packageId: Long,
        title: String,
        subject: String,
        grade: String
    ): Boolean {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return false
        val values = android.content.ContentValues().apply {
            put("title", cleanTitle.take(120))
            put("subject", subject.trim().take(100))
            put("grade", grade.trim().take(40))
        }
        return db.update("question_packages", packageId, values) > 0
    }

    fun deleteQuestionPackage(packageId: Long): Boolean =
        db.delete("question_packages", packageId) > 0

    /**
     * حذف بسته همراه با سؤال‌هایی که فقط متعلق به همین بسته هستند.
     * سؤال‌های مشترک با سایر بسته‌ها برای حفظ سلامت داده‌ها دست‌نخورده باقی می‌مانند.
     */
    fun deleteQuestionPackageWithQuestions(packageId: Long): Int {
        val sqlDb = db.writableDatabase
        var deletedQuestions = 0
        sqlDb.beginTransaction()
        try {
            val exclusiveQuestionIds = sqlDb.rawQuery(
                """
                SELECT qpi.question_id
                FROM question_package_items qpi
                WHERE qpi.package_id = ?
                  AND NOT EXISTS (
                      SELECT 1
                      FROM question_package_items other
                      WHERE other.question_id = qpi.question_id
                        AND other.package_id != ?
                  )
                """.trimIndent(),
                arrayOf(packageId.toString(), packageId.toString())
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(cursor.getLong(0))
                }
            }
            sqlDb.delete("question_packages", "id = ?", arrayOf(packageId.toString()))
            exclusiveQuestionIds.forEach { qId ->
                deletedQuestions += sqlDb.delete("questions", "id = ?", arrayOf(qId.toString()))
            }
            sqlDb.setTransactionSuccessful()
        } finally {
            sqlDb.endTransaction()
        }
        return deletedQuestions
    }

    private fun questionFingerprint(
        subject: String,
        grade: String,
        question: String,
        type: String,
        options: String,
        answer: String,
        topic: String
    ): String = listOf(subject, grade, question, type, options, answer, topic).joinToString("|") {
        QuestionPackageIO.normalizePersianText(QuestionPackageIO.normalizeDigits(it.lowercase()))
    }

    fun getExams(classId: Long?): List<ExamRecord> {
        val countsByExam = mutableMapOf<Long, Int>()
        db.readableDatabase.rawQuery(
            "SELECT exam_id, COUNT(*) FROM exam_questions GROUP BY exam_id",
            null
        ).use { c -> while (c.moveToNext()) countsByExam[c.getLong(0)] = c.getInt(1) }

        val (sel, args) = if (classId != null) {
            "(class_id = ? OR class_id IS NULL)" to arrayOf(classId.toString())
        } else null to null

        return db.query("exams", selection = sel, selectionArgs = args, orderBy = "id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val clsIdx = c.getColumnIndexOrThrow("class_id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val subjIdx = c.getColumnIndexOrThrow("subject")
                val dateIdx = c.getColumnIndexOrThrow("exam_date_shamsi")
                val durIdx = c.getColumnIndexOrThrow("duration_minutes")
                val scoreIdx = c.getColumnIndexOrThrow("total_score")
                val instIdx = c.getColumnIndexOrThrow("instructions")
                while (c.moveToNext()) {
                    val id = c.getLong(idIdx)
                    add(
                        ExamRecord(
                            id = id,
                            classId = if (c.isNull(clsIdx)) null else c.getLong(clsIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            subject = c.getString(subjIdx).orEmpty(),
                            examDateShamsi = c.getString(dateIdx).orEmpty(),
                            durationMinutes = c.getInt(durIdx),
                            totalScore = c.getFloat(scoreIdx),
                            instructions = c.getString(instIdx).orEmpty(),
                            questionCount = countsByExam[id] ?: 0
                        )
                    )
                }
            }
        }
    }

    fun getExamQuestionIds(examId: Long): List<Long> =
        db.query(
            table = "exam_questions",
            columns = arrayOf("question_id"),
            selection = "exam_id = ? AND question_id IS NOT NULL",
            selectionArgs = arrayOf(examId.toString()),
            orderBy = "position ASC, id ASC"
        ).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }

    fun getExamQuestions(examId: Long): List<ExamQuestionLinkRecord> =
        db.query(
            table = "exam_questions",
            selection = "exam_id = ?",
            selectionArgs = arrayOf(examId.toString()),
            orderBy = "position ASC, id ASC"
        ).use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val qIdIdx = c.getColumnIndexOrThrow("question_id")
                val textIdx = c.getColumnIndexOrThrow("question_text")
                val scoreIdx = c.getColumnIndexOrThrow("score")
                val posIdx = c.getColumnIndexOrThrow("position")
                while (c.moveToNext()) {
                    add(
                        ExamQuestionLinkRecord(
                            id = c.getLong(idIdx),
                            examId = examId,
                            questionId = if (c.isNull(qIdIdx)) null else c.getLong(qIdIdx),
                            questionText = c.getString(textIdx).orEmpty(),
                            score = c.getFloat(scoreIdx),
                            position = c.getInt(posIdx)
                        )
                    )
                }
            }
        }

    fun saveExamWithQuestions(
        id: Long?,
        classId: Long?,
        title: String,
        subject: String,
        dateShamsi: String,
        durationMinutes: Int,
        instructions: String,
        selectedQuestions: List<QuestionRecord>,
        manualTotalScore: Float? = null
    ): Long {
        require(title.isNotBlank()) { "عنوان آزمون الزامی است." }
        val computedTotal = if (selectedQuestions.isNotEmpty()) {
            selectedQuestions.sumOf { it.score.toDouble() }.toFloat()
        } else {
            manualTotalScore ?: 20f
        }
        return db.transaction {
            val values = LocalRecordFactory.values(
                "class_id" to classId,
                "title" to title.trim(),
                "subject" to subject.trim(),
                "exam_date_shamsi" to dateShamsi.trim().toAsciiDigits(),
                "duration_minutes" to durationMinutes.coerceAtLeast(0),
                "total_score" to computedTotal,
                "instructions" to instructions.trim(),
                "created_at" to System.currentTimeMillis()
            )
            val examId = if (id == null) db.insert("exams", values) else {
                db.update("exams", id, values)
                id
            }
            db.writableDatabase.delete("exam_questions", "exam_id = ?", arrayOf(examId.toString()))
            selectedQuestions.forEachIndexed { idx, q ->
                val fullText = if (q.questionType == "mcq" && q.optionsText.isNotBlank()) {
                    "${q.question}\n${q.optionsText}"
                } else q.question
                db.insert(
                    "exam_questions",
                    LocalRecordFactory.values(
                        "exam_id" to examId,
                        "question_id" to q.id,
                        "question_text" to fullText,
                        "score" to q.score,
                        "position" to idx + 1
                    )
                )
            }
            examId
        }
    }

    fun duplicateExamToClass(exam: ExamRecord, targetClassId: Long): Long {
        val links = getExamQuestions(exam.id)
        return db.transaction {
            val newExamId = db.insert(
                "exams",
                LocalRecordFactory.values(
                    "class_id" to targetClassId,
                    "title" to exam.title,
                    "subject" to exam.subject,
                    "exam_date_shamsi" to exam.examDateShamsi,
                    "duration_minutes" to exam.durationMinutes,
                    "total_score" to exam.totalScore,
                    "instructions" to exam.instructions,
                    "created_at" to System.currentTimeMillis()
                )
            )
            links.forEachIndexed { idx, q ->
                db.insert(
                    "exam_questions",
                    LocalRecordFactory.values(
                        "exam_id" to newExamId,
                        "question_id" to q.questionId,
                        "question_text" to q.questionText,
                        "score" to q.score,
                        "position" to idx + 1
                    )
                )
            }
            newExamId
        }
    }

    fun deleteExam(id: Long): Boolean = db.delete("exams", id) > 0

    fun getExamQuestionDetails(examId: Long): List<ExamQuestionDetailRecord> =
        db.readableDatabase.rawQuery(
            """
            SELECT eq.id, eq.exam_id, eq.question_id, eq.question_text,
                   COALESCE(q.answer, ''), COALESCE(q.question_type, 'short'),
                   COALESCE(q.options_json, ''), eq.score, eq.position
            FROM exam_questions eq
            LEFT JOIN questions q ON q.id = eq.question_id
            WHERE eq.exam_id = ?
            ORDER BY eq.position ASC, eq.id ASC
            """.trimIndent(),
            arrayOf(examId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        ExamQuestionDetailRecord(
                            id = c.getLong(0),
                            examId = c.getLong(1),
                            questionId = if (c.isNull(2)) null else c.getLong(2),
                            questionText = c.getString(3).orEmpty(),
                            answerText = c.getString(4).orEmpty(),
                            questionType = c.getString(5).orEmpty(),
                            optionsText = c.getString(6).orEmpty(),
                            score = c.getFloat(7),
                            position = c.getInt(8)
                        )
                    )
                }
            }
        }

    fun getExamResults(examId: Long): Map<Long, ExamResultRecord> =
        db.query(
            table = "exam_results",
            selection = "exam_id = ?",
            selectionArgs = arrayOf(examId.toString()),
            orderBy = "id DESC"
        ).use { c ->
            buildMap {
                val idIdx = c.getColumnIndexOrThrow("id")
                val stuIdx = c.getColumnIndexOrThrow("student_id")
                val scoreIdx = c.getColumnIndexOrThrow("score")
                val levelIdx = c.getColumnIndexOrThrow("descriptive_level")
                val noteIdx = c.getColumnIndexOrThrow("note")
                while (c.moveToNext()) {
                    val studentId = c.getLong(stuIdx)
                    put(
                        studentId,
                        ExamResultRecord(
                            id = c.getLong(idIdx),
                            examId = examId,
                            studentId = studentId,
                            score = if (c.isNull(scoreIdx)) null else c.getFloat(scoreIdx),
                            descriptiveLevel = c.getString(levelIdx).orEmpty(),
                            note = c.getString(noteIdx).orEmpty()
                        )
                    )
                }
            }
        }

    fun upsertExamResult(
        examId: Long,
        studentId: Long,
        score: Float?,
        descriptiveLevel: String,
        note: String = ""
    ) {
        val existingId = db.query(
            table = "exam_results",
            columns = arrayOf("id"),
            selection = "exam_id = ? AND student_id = ?",
            selectionArgs = arrayOf(examId.toString(), studentId.toString()),
            orderBy = "id DESC"
        ).use { if (it.moveToFirst()) it.getLong(0) else null }

        val values = LocalRecordFactory.values(
            "exam_id" to examId,
            "student_id" to studentId,
            "score" to score,
            "descriptive_level" to descriptiveLevel.trim(),
            "note" to note.trim(),
            "recorded_at" to System.currentTimeMillis()
        )
        if (existingId == null) db.insert("exam_results", values)
        else db.update("exam_results", existingId, values)
    }

    // --- سنجش روان‌خوانی و املا ---
    fun getReadingChecks(classId: Long): List<ReadingCheckRecord> =
        db.readableDatabase.rawQuery(
            """
            SELECT rc.id, rc.class_id, rc.student_id,
                   s.first_name || ' ' || s.last_name AS student_name,
                   rc.date_shamsi, rc.passage_title, rc.words_count,
                   rc.duration_seconds, rc.wpm, rc.errors_note
            FROM reading_checks rc
            INNER JOIN students s ON s.id = rc.student_id
            WHERE rc.class_id = ?
            ORDER BY rc.id DESC
            LIMIT 200
            """.trimIndent(),
            arrayOf(classId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        ReadingCheckRecord(
                            id = c.getLong(0),
                            classId = c.getLong(1),
                            studentId = c.getLong(2),
                            studentName = c.getString(3).orEmpty(),
                            dateShamsi = c.getString(4).orEmpty(),
                            passageTitle = c.getString(5).orEmpty(),
                            wordsCount = c.getInt(6),
                            durationSeconds = c.getInt(7),
                            wpm = c.getInt(8),
                            errorsNote = c.getString(9).orEmpty()
                        )
                    )
                }
            }
        }

    fun addReadingCheck(
        classId: Long,
        studentId: Long,
        dateShamsi: String,
        passageTitle: String,
        wordsCount: Int,
        durationSeconds: Int,
        errorsNote: String = ""
    ): Long {
        require(passageTitle.isNotBlank()) { "عنوان متن یا درس الزامی است." }
        require(wordsCount > 0 && durationSeconds > 0) { "تعداد کلمه و زمان قرائت باید بیشتر از صفر باشد." }
        val wpm = kotlin.math.round(wordsCount * 60.0 / durationSeconds).toInt().coerceAtLeast(1)
        return db.insert(
            "reading_checks",
            LocalRecordFactory.values(
                "class_id" to classId,
                "student_id" to studentId,
                "date_shamsi" to dateShamsi.trim().toAsciiDigits(),
                "passage_title" to passageTitle.trim(),
                "words_count" to wordsCount,
                "duration_seconds" to durationSeconds,
                "wpm" to wpm,
                "errors_note" to errorsNote.trim(),
                "created_at" to System.currentTimeMillis()
            )
        )
    }

    fun updateReadingCheck(
        id: Long,
        studentId: Long,
        dateShamsi: String,
        passageTitle: String,
        wordsCount: Int,
        durationSeconds: Int,
        errorsNote: String = ""
    ): Boolean {
        require(passageTitle.isNotBlank()) { "عنوان متن یا درس الزامی است." }
        require(wordsCount > 0 && durationSeconds > 0) { "تعداد کلمه و زمان قرائت باید بیشتر از صفر باشد." }
        val wpm = kotlin.math.round(wordsCount * 60.0 / durationSeconds).toInt().coerceAtLeast(1)
        return db.update(
            "reading_checks",
            id,
            LocalRecordFactory.values(
                "student_id" to studentId,
                "date_shamsi" to dateShamsi.trim().toAsciiDigits(),
                "passage_title" to passageTitle.trim(),
                "words_count" to wordsCount,
                "duration_seconds" to durationSeconds,
                "wpm" to wpm,
                "errors_note" to errorsNote.trim()
            )
        ) > 0
    }

    fun deleteReadingCheck(id: Long): Boolean = db.delete("reading_checks", id) > 0

    // --- منابع آموزشی و کاربرگ‌ساز ---
    fun getLearningResources(): List<LearningResourceRecord> =
        db.query("learning_resources", orderBy = "id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val subjIdx = c.getColumnIndexOrThrow("subject")
                val gradeIdx = c.getColumnIndexOrThrow("grade")
                val typeIdx = c.getColumnIndexOrThrow("resource_type")
                val uriIdx = c.getColumnIndexOrThrow("uri")
                val descIdx = c.getColumnIndexOrThrow("description")
                while (c.moveToNext()) {
                    add(
                        LearningResourceRecord(
                            id = c.getLong(idIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            subject = c.getString(subjIdx).orEmpty(),
                            grade = c.getString(gradeIdx).orEmpty(),
                            resourceType = c.getString(typeIdx).orEmpty().ifBlank { "note" },
                            uri = c.getString(uriIdx).orEmpty(),
                            description = c.getString(descIdx).orEmpty()
                        )
                    )
                }
            }
        }

    fun saveLearningResource(
        id: Long?,
        title: String,
        subject: String,
        grade: String,
        resourceType: String,
        uri: String,
        description: String
    ): Long {
        require(title.isNotBlank()) { "عنوان منبع آموزشی الزامی است." }
        val values = LocalRecordFactory.values(
            "title" to title.trim(),
            "subject" to subject.trim(),
            "grade" to grade.trim(),
            "resource_type" to resourceType,
            "uri" to uri.trim(),
            "description" to description.trim()
        )
        return if (id == null) {
            values.put("created_at", System.currentTimeMillis())
            db.insert("learning_resources", values)
        } else {
            db.update("learning_resources", id, values)
            id
        }
    }

    fun deleteLearningResource(id: Long): Boolean = db.delete("learning_resources", id) > 0

    fun getWorksheets(): List<WorksheetRecord> =
        db.query("worksheets", orderBy = "id DESC").use { c ->
            buildList {
                val idIdx = c.getColumnIndexOrThrow("id")
                val titleIdx = c.getColumnIndexOrThrow("title")
                val subjIdx = c.getColumnIndexOrThrow("subject")
                val gradeIdx = c.getColumnIndexOrThrow("grade")
                val bodyIdx = c.getColumnIndexOrThrow("body")
                while (c.moveToNext()) {
                    add(
                        WorksheetRecord(
                            id = c.getLong(idIdx),
                            title = c.getString(titleIdx).orEmpty(),
                            subject = c.getString(subjIdx).orEmpty(),
                            grade = c.getString(gradeIdx).orEmpty(),
                            body = c.getString(bodyIdx).orEmpty()
                        )
                    )
                }
            }
        }

    fun saveWorksheet(id: Long?, title: String, subject: String, grade: String, body: String): Long {
        require(title.isNotBlank()) { "عنوان کاربرگ الزامی است." }
        val values = LocalRecordFactory.values(
            "title" to title.trim(),
            "subject" to subject.trim(),
            "grade" to grade.trim(),
            "body" to body.trim()
        )
        return if (id == null) {
            values.put("created_at", System.currentTimeMillis())
            db.insert("worksheets", values)
        } else {
            db.update("worksheets", id, values)
            id
        }
    }

    fun deleteWorksheet(id: Long): Boolean = db.delete("worksheets", id) > 0
}
