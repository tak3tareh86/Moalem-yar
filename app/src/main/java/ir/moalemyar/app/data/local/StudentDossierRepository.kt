package ir.moalemyar.app.data.local

import android.content.Context
import android.database.Cursor

/**
 * مخزن جامع پرونده دانش‌آموز (کاملاً آفلاین و ایزوله از گاوصندوق اسناد).
 * سوابق آموزشی، حضوروغیاب، کارنامه و ارتباط با اولیا را بدون تکرار از جداول موجود می‌خواند و با داده‌های هویتی،
 * سرپرستی، سلامت، رفتاری، حمایتی، مدارک و افتخارات یکپارچه می‌سازد.
 */
class StudentDossierRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)
    private val teacherRepo = LocalTeacherRepository(appContext)
    private val opsRepo = LocalTeacherOpsRepository(appContext)

    fun loadComprehensiveDossier(
        studentId: Long,
        fallbackClass: LocalClass,
        termTitle: String = "نوبت اول"
    ): StudentComprehensiveDossier? {
        val identity = getStudentIdentity(studentId) ?: return null
        val classes = teacherRepo.getClasses()
        val currentClass = classes.firstOrNull { it.id == identity.classId } ?: fallbackClass
        val studentObj = LocalStudent(
            id = identity.studentId,
            classId = identity.classId,
            firstName = identity.firstName,
            lastName = identity.lastName,
            parentName = identity.parentName,
            parentPhone = identity.parentPhone,
            notes = identity.notes,
            nationalId = identity.nationalId,
            birthDate = identity.birthDate,
            photoPath = identity.photoPath
        )

        val base = opsRepo.getStudentFullDossier(studentObj, currentClass, teacherRepo, termTitle)
        val enrollments = getEnrollments(studentId)
        val guardians = getGuardians(studentId)
        val health = getHealthProfile(studentId)
        val learning = getLearningProfile(studentId)
        val skills = getSubjectSkills(studentId)
        val behaviors = getBehavioralRecords(studentId)
        val plans = getSupportPlans(studentId)
        val documents = getDocuments(studentId)
        val achievements = getAchievements(studentId)
        val notes = getDossierNotes(studentId)
        val attendanceAnalytics = computeAttendanceAnalytics(studentId)
        val timeline = buildUnifiedTimeline(
            enrollments = enrollments,
            base = base,
            behaviors = behaviors,
            plans = plans,
            documents = documents,
            achievements = achievements,
            notes = notes
        )

        return StudentComprehensiveDossier(
            identity = identity,
            currentClass = currentClass,
            seatLabel = base.seatLabel,
            groupTitle = base.groupTitle,
            enrollments = enrollments,
            guardians = guardians,
            healthProfile = health,
            learningProfile = learning,
            subjectSkills = skills,
            behavioralRecords = behaviors,
            supportPlans = plans,
            documents = documents,
            achievements = achievements,
            notes = notes,
            attendanceAnalytics = attendanceAnalytics,
            baseDossier = base,
            starCount = base.starCount,
            timeline = timeline
        )
    }

    // --- ۱. هویت و ثبت‌نام ---
    fun getStudentIdentity(studentId: Long): StudentIdentityProfile? {
        return db.readableDatabase.rawQuery(
            """
            SELECT id, class_id, first_name, last_name, national_id, birth_date, parent_name, parent_phone,
                   notes, photo_path, gender, student_code, birth_place, nationality, home_address,
                   postal_code, academic_year, student_number, enrollment_date, previous_school,
                   previous_grade, enrollment_status, created_at
            FROM students WHERE id = ? LIMIT 1
            """.trimIndent(),
            arrayOf(studentId.toString())
        ).use { c ->
            if (!c.moveToFirst()) null else StudentIdentityProfile(
                studentId = c.getLong(0),
                classId = c.getLong(1),
                firstName = c.getString(2).orEmpty(),
                lastName = c.getString(3).orEmpty(),
                nationalId = c.getString(4).orEmpty(),
                birthDate = c.getString(5).orEmpty(),
                parentName = c.getString(6).orEmpty(),
                parentPhone = c.getString(7).orEmpty(),
                notes = c.getString(8).orEmpty(),
                photoPath = c.getString(9).orEmpty(),
                gender = c.getString(10).orEmpty(),
                studentCode = c.getString(11).orEmpty(),
                birthPlace = c.getString(12).orEmpty(),
                nationality = c.getString(13).orEmpty(),
                homeAddress = c.getString(14).orEmpty(),
                postalCode = c.getString(15).orEmpty(),
                academicYear = c.getString(16).orEmpty(),
                studentNumber = c.getString(17).orEmpty(),
                enrollmentDate = c.getString(18).orEmpty(),
                previousSchool = c.getString(19).orEmpty(),
                previousGrade = c.getString(20).orEmpty(),
                enrollmentStatus = c.getString(21).orEmpty().ifBlank { "در حال تحصیل" },
                createdAt = c.getLong(22)
            )
        }
    }

    fun updateStudentIdentity(profile: StudentIdentityProfile) {
        require(profile.firstName.isNotBlank() && profile.lastName.isNotBlank()) {
            "نام و نام خانوادگی دانش‌آموز الزامی است."
        }
        db.transaction {
            db.update(
                "students",
                profile.studentId,
                LocalRecordFactory.values(
                    "first_name" to profile.firstName.trim(),
                    "last_name" to profile.lastName.trim(),
                    "national_id" to normalizeDigits(profile.nationalId),
                    "birth_date" to normalizeDigits(profile.birthDate),
                    "notes" to profile.notes.trim(),
                    "gender" to profile.gender.trim(),
                    "student_code" to normalizeDigits(profile.studentCode),
                    "birth_place" to profile.birthPlace.trim(),
                    "nationality" to profile.nationality.trim(),
                    "home_address" to profile.homeAddress.trim(),
                    "postal_code" to normalizeDigits(profile.postalCode),
                    "academic_year" to normalizeDigits(profile.academicYear),
                    "student_number" to normalizeDigits(profile.studentNumber),
                    "enrollment_date" to normalizeDigits(profile.enrollmentDate),
                    "previous_school" to profile.previousSchool.trim(),
                    "previous_grade" to profile.previousGrade.trim(),
                    "enrollment_status" to profile.enrollmentStatus.ifBlank { "در حال تحصیل" }
                )
            )
            // همگام‌سازی ثبت‌نام جاری
            val currentEnrollId = db.readableDatabase.rawQuery(
                "SELECT id FROM student_enrollments WHERE student_id = ? AND is_current = 1 ORDER BY id DESC LIMIT 1",
                arrayOf(profile.studentId.toString())
            ).use { if (it.moveToFirst()) it.getLong(0) else null }
            val cls = teacherRepo.getClasses().firstOrNull { it.id == profile.classId }
            if (currentEnrollId != null) {
                db.update(
                    "student_enrollments",
                    currentEnrollId,
                    LocalRecordFactory.values(
                        "academic_year" to profile.academicYear.ifBlank { cls?.schoolYear.orEmpty() },
                        "grade_level" to (cls?.grade.orEmpty()),
                        "class_title" to (cls?.title.orEmpty()),
                        "student_number" to normalizeDigits(profile.studentNumber),
                        "enrollment_date" to normalizeDigits(profile.enrollmentDate),
                        "previous_school" to profile.previousSchool.trim(),
                        "previous_grade" to profile.previousGrade.trim(),
                        "status" to profile.enrollmentStatus.ifBlank { "در حال تحصیل" }
                    )
                )
            } else {
                db.insert(
                    "student_enrollments",
                    LocalRecordFactory.values(
                        "student_id" to profile.studentId,
                        "class_id" to profile.classId,
                        "academic_year" to profile.academicYear.ifBlank { cls?.schoolYear.orEmpty() },
                        "grade_level" to (cls?.grade.orEmpty()),
                        "class_title" to (cls?.title.orEmpty()),
                        "student_number" to normalizeDigits(profile.studentNumber),
                        "enrollment_date" to normalizeDigits(profile.enrollmentDate),
                        "previous_school" to profile.previousSchool.trim(),
                        "previous_grade" to profile.previousGrade.trim(),
                        "status" to profile.enrollmentStatus.ifBlank { "در حال تحصیل" },
                        "is_current" to 1,
                        "created_at" to System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun getEnrollments(studentId: Long): List<StudentEnrollmentRecord> =
        db.query(
            "student_enrollments",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "is_current DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentEnrollmentRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            classId = if (c.isNull(c.getColumnIndexOrThrow("class_id"))) null else c.getLong("class_id"),
                            academicYear = c.getString("academic_year"),
                            gradeLevel = c.getString("grade_level"),
                            classTitle = c.getString("class_title"),
                            studentNumber = c.getString("student_number"),
                            enrollmentDate = c.getString("enrollment_date"),
                            previousSchool = c.getString("previous_school"),
                            previousGrade = c.getString("previous_grade"),
                            status = c.getString("status"),
                            transferDate = c.getString("transfer_date"),
                            transferReason = c.getString("transfer_reason"),
                            departureInfo = c.getString("departure_info"),
                            isCurrent = c.getInt("is_current") == 1,
                            createdAt = c.getLong("created_at")
                        )
                    )
                }
            }
        }

    /**
     * انتقال دانش‌آموز به کلاس یا سال تحصیلی جدید بدون حذف یا بازنویسی سوابق تاریخی (حضور، آزمون‌ها، ارزشیابی‌ها، کارنامه).
     */
    fun transferOrAdvanceStudent(
        studentId: Long,
        targetClass: LocalClass,
        newAcademicYear: String,
        newStudentNumber: String,
        transferDateShamsi: String,
        transferReason: String,
        newStatus: String = "در حال تحصیل"
    ) {
        val now = System.currentTimeMillis()
        db.transaction { sqlDb ->
            val current = getStudentIdentity(studentId)
            sqlDb.execSQL(
                """
                UPDATE student_enrollments
                SET is_current = 0,
                    transfer_date = CASE WHEN transfer_date = '' THEN ? ELSE transfer_date END,
                    transfer_reason = CASE WHEN transfer_reason = '' THEN ? ELSE transfer_reason END,
                    status = CASE WHEN status = 'در حال تحصیل' THEN 'انتقال / دوره قبل' ELSE status END
                WHERE student_id = ? AND is_current = 1
                """.trimIndent(),
                arrayOf(normalizeDigits(transferDateShamsi), transferReason.trim(), studentId.toString())
            )
            // ثبت سابقه دوره جدید
            db.insert(
                "student_enrollments",
                LocalRecordFactory.values(
                    "student_id" to studentId,
                    "class_id" to targetClass.id,
                    "academic_year" to newAcademicYear.ifBlank { targetClass.schoolYear },
                    "grade_level" to targetClass.grade,
                    "class_title" to targetClass.title,
                    "student_number" to normalizeDigits(newStudentNumber),
                    "enrollment_date" to normalizeDigits(transferDateShamsi),
                    "previous_school" to (current?.previousSchool.orEmpty()),
                    "previous_grade" to (getEnrollments(studentId).firstOrNull()?.gradeLevel.orEmpty()),
                    "status" to newStatus.ifBlank { "در حال تحصیل" },
                    "is_current" to 1,
                    "created_at" to now
                )
            )
            // انتقال دانش‌آموز به کلاس جدید در جدول اصلی (سوابق قبلی با student_id دست‌نخورده می‌مانند)
            db.update(
                "students",
                studentId,
                LocalRecordFactory.values(
                    "class_id" to targetClass.id,
                    "academic_year" to newAcademicYear.ifBlank { targetClass.schoolYear },
                    "student_number" to normalizeDigits(newStudentNumber),
                    "enrollment_status" to newStatus.ifBlank { "در حال تحصیل" }
                )
            )
            // حذف عضویت گروه/چینش صندلی کلاس قبلی تا کلاس جدید تمیز بماند
            if (current != null && current.classId != targetClass.id) {
                sqlDb.delete(
                    "class_seating",
                    "student_id = ? AND class_id = ?",
                    arrayOf(studentId.toString(), current.classId.toString())
                )
                sqlDb.delete(
                    "group_members",
                    "student_id = ? AND group_id IN (SELECT id FROM class_groups WHERE class_id = ?)",
                    arrayOf(studentId.toString(), current.classId.toString())
                )
            }
        }
    }

    // --- ۲. اولیا و سرپرستان ---
    fun getGuardians(studentId: Long): List<StudentGuardianRecord> =
        db.query(
            "student_guardians",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "is_primary DESC, is_emergency_contact DESC, id ASC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentGuardianRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            fullName = c.getString("full_name"),
                            relationship = c.getString("relationship"),
                            isPrimary = c.getInt("is_primary") == 1,
                            mobilePhone = c.getString("mobile_phone"),
                            altPhone = c.getString("alt_phone"),
                            homeWorkPhone = c.getString("home_work_phone"),
                            occupation = c.getString("occupation"),
                            address = c.getString("address"),
                            preferredContactMethod = c.getString("preferred_contact_method"),
                            isEmergencyContact = c.getInt("is_emergency_contact") == 1,
                            notes = c.getString("notes"),
                            createdAt = c.getLong("created_at"),
                            updatedAt = c.getLong("updated_at")
                        )
                    )
                }
            }
        }

    fun saveGuardian(
        id: Long?,
        studentId: Long,
        fullName: String,
        relationship: String,
        isPrimary: Boolean,
        mobilePhone: String,
        altPhone: String,
        homeWorkPhone: String,
        occupation: String,
        address: String,
        preferredContactMethod: String,
        isEmergencyContact: Boolean,
        notes: String
    ): Long {
        require(fullName.isNotBlank()) { "نام ولی یا سرپرست الزامی است." }
        val now = System.currentTimeMillis()
        var savedId = id ?: 0L
        db.transaction { sqlDb ->
            val existing = getGuardians(studentId)
            val effectivePrimary = isPrimary || existing.isEmpty() || (existing.size == 1 && existing[0].id == id)
            if (effectivePrimary) {
                sqlDb.execSQL(
                    "UPDATE student_guardians SET is_primary = 0 WHERE student_id = ?",
                    arrayOf(studentId.toString())
                )
            }
            val values = LocalRecordFactory.values(
                "student_id" to studentId,
                "full_name" to fullName.trim(),
                "relationship" to relationship.ifBlank { "ولی" },
                "is_primary" to effectivePrimary,
                "mobile_phone" to normalizeDigits(mobilePhone),
                "alt_phone" to normalizeDigits(altPhone),
                "home_work_phone" to normalizeDigits(homeWorkPhone),
                "occupation" to occupation.trim(),
                "address" to address.trim(),
                "preferred_contact_method" to preferredContactMethod.ifBlank { "تلفن" },
                "is_emergency_contact" to isEmergencyContact,
                "notes" to notes.trim(),
                "updated_at" to now
            )
            if (id == null) {
                values.put("created_at", now)
                savedId = db.insert("student_guardians", values)
            } else {
                db.update("student_guardians", id, values)
                savedId = id
            }
            syncPrimaryGuardianToStudentRow(studentId)
        }
        return savedId
    }

    fun deleteGuardian(studentId: Long, guardianId: Long) {
        db.transaction { sqlDb ->
            sqlDb.execSQL(
                "UPDATE communication_logs SET guardian_id = NULL WHERE guardian_id = ?",
                arrayOf(guardianId.toString())
            )
            db.delete("student_guardians", guardianId)
            val remaining = getGuardians(studentId)
            if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
                db.update("student_guardians", remaining.first().id, LocalRecordFactory.values("is_primary" to true))
            }
            syncPrimaryGuardianToStudentRow(studentId)
        }
    }

    fun syncPrimaryGuardianToStudentRow(studentId: Long) {
        val guardians = getGuardians(studentId)
        val primary = guardians.firstOrNull { it.isPrimary } ?: guardians.firstOrNull()
        val name = primary?.fullName.orEmpty()
        val phone = primary?.mobilePhone?.ifBlank { primary.altPhone.ifBlank { primary.homeWorkPhone } }.orEmpty()
        db.update(
            "students",
            studentId,
            LocalRecordFactory.values("parent_name" to name, "parent_phone" to phone)
        )
    }

    // --- ۳. سلامت و ایمنی (حساس و محرمانه) ---
    fun getHealthProfile(studentId: Long): StudentHealthProfile =
        db.query(
            "student_health_profiles",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = null
        ).use { c ->
            if (!c.moveToFirst()) StudentHealthProfile(studentId = studentId) else StudentHealthProfile(
                studentId = studentId,
                isRestricted = c.getInt("is_restricted") == 1,
                allergies = c.getString("allergies"),
                medicalConditions = c.getString("medical_conditions"),
                medicationInstructions = c.getString("medication_instructions"),
                physicalRestrictions = c.getString("physical_restrictions"),
                emergencyInfo = c.getString("emergency_info"),
                emergencyContactDetails = c.getString("emergency_contact_details"),
                healthNotes = c.getString("health_notes"),
                documentRefs = c.getString("document_refs"),
                updatedAt = c.getLong("updated_at")
            )
        }

    fun saveHealthProfile(profile: StudentHealthProfile) {
        db.writableDatabase.execSQL(
            """
            INSERT OR REPLACE INTO student_health_profiles (
                student_id, is_restricted, allergies, medical_conditions, medication_instructions,
                physical_restrictions, emergency_info, emergency_contact_details, health_notes,
                document_refs, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(
                profile.studentId,
                if (profile.isRestricted) 1 else 0,
                profile.allergies.trim(),
                profile.medicalConditions.trim(),
                profile.medicationInstructions.trim(),
                profile.physicalRestrictions.trim(),
                profile.emergencyInfo.trim(),
                profile.emergencyContactDetails.trim(),
                profile.healthNotes.trim(),
                profile.documentRefs.trim(),
                System.currentTimeMillis()
            )
        )
    }

    // --- ۴. پروفایل آموزشی و مهارت دروس ---
    fun getLearningProfile(studentId: Long): StudentLearningProfile =
        db.query(
            "student_learning_profiles",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = null
        ).use { c ->
            if (!c.moveToFirst()) StudentLearningProfile(studentId = studentId) else StudentLearningProfile(
                studentId = studentId,
                learningStrengths = c.getString("learning_strengths"),
                learningDifficulties = c.getString("learning_difficulties"),
                preferredActivities = c.getString("preferred_activities"),
                practiceAreas = c.getString("practice_areas"),
                specialInterests = c.getString("special_interests"),
                participationNotes = c.getString("participation_notes"),
                engagementNotes = c.getString("engagement_notes"),
                learningGoals = c.getString("learning_goals"),
                updatedAt = c.getLong("updated_at")
            )
        }

    fun saveLearningProfile(profile: StudentLearningProfile) {
        db.writableDatabase.execSQL(
            """
            INSERT OR REPLACE INTO student_learning_profiles (
                student_id, learning_strengths, learning_difficulties, preferred_activities,
                practice_areas, special_interests, participation_notes, engagement_notes,
                learning_goals, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(
                profile.studentId,
                profile.learningStrengths.trim(),
                profile.learningDifficulties.trim(),
                profile.preferredActivities.trim(),
                profile.practiceAreas.trim(),
                profile.specialInterests.trim(),
                profile.participationNotes.trim(),
                profile.engagementNotes.trim(),
                profile.learningGoals.trim(),
                System.currentTimeMillis()
            )
        )
    }

    fun getSubjectSkills(studentId: Long): List<StudentSubjectSkillRecord> =
        db.query(
            "student_subject_skills",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "updated_at DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentSubjectSkillRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            academicYear = c.getString("academic_year"),
                            subjectName = c.getString("subject_name"),
                            skillLevel = c.getString("skill_level"),
                            observations = c.getString("observations"),
                            progressTrend = c.getString("progress_trend"),
                            improvementAreas = c.getString("improvement_areas"),
                            evidence = c.getString("evidence"),
                            followUpDate = c.getString("follow_up_date"),
                            updatedAt = c.getLong("updated_at")
                        )
                    )
                }
            }
        }

    fun saveSubjectSkill(record: StudentSubjectSkillRecord): Long {
        require(record.subjectName.isNotBlank()) { "نام درس الزامی است." }
        val values = LocalRecordFactory.values(
            "student_id" to record.studentId,
            "academic_year" to normalizeDigits(record.academicYear),
            "subject_name" to record.subjectName.trim(),
            "skill_level" to record.skillLevel.ifBlank { "خوب" },
            "observations" to record.observations.trim(),
            "progress_trend" to record.progressTrend.ifBlank { "پایدار" },
            "improvement_areas" to record.improvementAreas.trim(),
            "evidence" to record.evidence.trim(),
            "follow_up_date" to normalizeDigits(record.followUpDate),
            "updated_at" to System.currentTimeMillis()
        )
        return if (record.id <= 0L) db.insert("student_subject_skills", values)
        else {
            db.update("student_subject_skills", record.id, values)
            record.id
        }
    }

    fun deleteSubjectSkill(id: Long): Boolean = db.delete("student_subject_skills", id) > 0

    // --- ۵. حضور و غیاب و تحلیل غیبت‌های متوالی ---
    fun computeAttendanceAnalytics(studentId: Long): StudentAttendanceAnalytics {
        val all = db.readableDatabase.rawQuery(
            "SELECT date_shamsi, status FROM attendance WHERE student_id = ? ORDER BY date_shamsi ASC",
            arrayOf(studentId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(c.getString(0).orEmpty() to c.getString(1).orEmpty())
                }
            }
        }
        var p = 0; var a = 0; var l = 0; var e = 0
        val monthMap = linkedMapOf<String, MutableMap<String, Int>>()
        all.forEach { (dateStr, status) ->
            when (status) {
                "present" -> p++
                "absent" -> a++
                "late" -> l++
                "excused" -> e++
            }
            val ym = dateStr.split('/').take(2).joinToString("/")
            if (ym.isNotBlank()) {
                val counts = monthMap.getOrPut(ym) { mutableMapOf() }
                counts[status] = (counts[status] ?: 0) + 1
            }
        }
        var streak = 0
        for (i in all.indices.reversed()) {
            if (all[i].second == "absent") streak++ else break
        }
        val total = p + a + l + e
        val percent = if (total > 0) (((p + e + l * 0.5f) / total) * 100f).toInt().coerceIn(0, 100) else 100
        return StudentAttendanceAnalytics(
            presentCount = p,
            absentCount = a,
            lateCount = l,
            excusedCount = e,
            totalRecordedDays = total,
            attendancePercent = percent,
            consecutiveAbsences = streak,
            monthlyBreakdown = monthMap.entries.map { it.key to it.value.toMap() }.reversed()
        )
    }

    // --- ۶. مشاهدات رفتاری و تاریخچه تغییرات ---
    fun getBehavioralRecords(studentId: Long): List<StudentBehavioralRecord> =
        db.query(
            "student_behavioral_records",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "date_shamsi DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentBehavioralRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            observationType = c.getString("observation_type"),
                            dateShamsi = c.getString("date_shamsi"),
                            category = c.getString("category"),
                            description = c.getString("description"),
                            context = c.getString("context"),
                            teacherNotes = c.getString("teacher_notes"),
                            actionTaken = c.getString("action_taken"),
                            followUpDate = c.getString("follow_up_date"),
                            outcome = c.getString("outcome"),
                            historyLog = c.getString("history_log"),
                            createdAt = c.getLong("created_at"),
                            updatedAt = c.getLong("updated_at")
                        )
                    )
                }
            }
        }

    fun saveBehavioralRecord(record: StudentBehavioralRecord, editDateShamsi: String): Long {
        require(record.description.isNotBlank()) { "شرح مشاهده رفتاری الزامی است." }
        val now = System.currentTimeMillis()
        val prevHistory = if (record.id > 0L) {
            getBehavioralRecords(record.studentId).firstOrNull { it.id == record.id }?.historyLog.orEmpty()
        } else ""
        val logEntry = if (record.id > 0L) {
            val stamp = normalizeDigits(editDateShamsi).ifBlank { "ویرایش" }
            val line = "$stamp: به‌روزرسانی (${record.outcome.ifBlank { record.actionTaken.ifBlank { "تغییر متن" } }})"
            listOf(prevHistory, line).filter { it.isNotBlank() }.joinToString("\n")
        } else {
            val stamp = normalizeDigits(record.dateShamsi).ifBlank { editDateShamsi }
            "$stamp: ثبت اولیه مشاهده"
        }

        val values = LocalRecordFactory.values(
            "student_id" to record.studentId,
            "observation_type" to if (record.observationType == "concern") "concern" else "positive",
            "date_shamsi" to normalizeDigits(record.dateShamsi),
            "category" to record.category.ifBlank { "عمومی" },
            "description" to record.description.trim(),
            "context" to record.context.trim(),
            "teacher_notes" to record.teacherNotes.trim(),
            "action_taken" to record.actionTaken.trim(),
            "follow_up_date" to normalizeDigits(record.followUpDate),
            "outcome" to record.outcome.trim(),
            "history_log" to logEntry,
            "updated_at" to now
        )
        return if (record.id <= 0L) {
            values.put("created_at", now)
            db.insert("student_behavioral_records", values)
        } else {
            db.update("student_behavioral_records", record.id, values)
            record.id
        }
    }

    fun deleteBehavioralRecord(id: Long): Boolean = db.delete("student_behavioral_records", id) > 0

    // --- ۷. برنامه‌های حمایتی و مداخله ---
    fun getSupportPlans(studentId: Long): List<StudentSupportPlanRecord> =
        db.query(
            "student_support_plans",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "updated_at DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentSupportPlanRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            subjectOrArea = c.getString("subject_or_area"),
                            learningNeed = c.getString("learning_need"),
                            initialObservation = c.getString("initial_observation"),
                            targetObjective = c.getString("target_objective"),
                            plannedActivities = c.getString("planned_activities"),
                            startDate = c.getString("start_date"),
                            reviewDate = c.getString("review_date"),
                            expectedOutcome = c.getString("expected_outcome"),
                            actualOutcome = c.getString("actual_outcome"),
                            teacherNotes = c.getString("teacher_notes"),
                            status = SupportPlanStatus.fromCode(c.getString("status")),
                            beforeMetric = c.getString("before_metric"),
                            afterMetric = c.getString("after_metric"),
                            createdAt = c.getLong("created_at"),
                            updatedAt = c.getLong("updated_at")
                        )
                    )
                }
            }
        }

    fun saveSupportPlan(plan: StudentSupportPlanRecord): Long {
        require(plan.subjectOrArea.isNotBlank()) { "حوزه یا درس هدف الزامی است." }
        val now = System.currentTimeMillis()
        val values = LocalRecordFactory.values(
            "student_id" to plan.studentId,
            "subject_or_area" to plan.subjectOrArea.trim(),
            "learning_need" to plan.learningNeed.trim(),
            "initial_observation" to plan.initialObservation.trim(),
            "target_objective" to plan.targetObjective.trim(),
            "planned_activities" to plan.plannedActivities.trim(),
            "start_date" to normalizeDigits(plan.startDate),
            "review_date" to normalizeDigits(plan.reviewDate),
            "expected_outcome" to plan.expectedOutcome.trim(),
            "actual_outcome" to plan.actualOutcome.trim(),
            "teacher_notes" to plan.teacherNotes.trim(),
            "status" to plan.status.code,
            "before_metric" to plan.beforeMetric.trim(),
            "after_metric" to plan.afterMetric.trim(),
            "updated_at" to now
        )
        return if (plan.id <= 0L) {
            values.put("created_at", now)
            db.insert("student_support_plans", values)
        } else {
            db.update("student_support_plans", plan.id, values)
            plan.id
        }
    }

    fun deleteSupportPlan(id: Long): Boolean = db.delete("student_support_plans", id) > 0

    // --- ۸. اسناد و مدارک دانش‌آموز (کاملاً جدا از گاوصندوق) ---
    fun getDocuments(studentId: Long): List<StudentDocumentRecord> =
        db.query(
            "student_documents",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "created_at DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentDocumentRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            title = c.getString("title"),
                            category = c.getString("category"),
                            description = c.getString("description"),
                            fileName = c.getString("file_name"),
                            filePath = c.getString("file_path"),
                            mimeType = c.getString("mime_type"),
                            sizeBytes = c.getLong("size_bytes"),
                            createdAt = c.getLong("created_at")
                        )
                    )
                }
            }
        }

    fun addDocument(
        studentId: Long,
        title: String,
        category: String,
        description: String,
        imported: ImportedAttachmentResult
    ): Long {
        require(title.isNotBlank()) { "عنوان مدرک الزامی است." }
        return db.insert(
            "student_documents",
            LocalRecordFactory.values(
                "student_id" to studentId,
                "title" to title.trim(),
                "category" to category.ifBlank { "سایر" },
                "description" to description.trim(),
                "file_name" to imported.displayName,
                "file_path" to imported.filePath,
                "mime_type" to imported.mimeType,
                "size_bytes" to imported.sizeBytes,
                "created_at" to System.currentTimeMillis()
            )
        )
    }

    fun deleteDocument(doc: StudentDocumentRecord): Boolean {
        StudentDossierAttachments.deleteStoredFile(appContext, doc.filePath)
        return db.delete("student_documents", doc.id) > 0
    }

    // --- ۹. افتخارات و دستاوردها ---
    fun getAchievements(studentId: Long): List<StudentAchievementRecord> =
        db.query(
            "student_achievements",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "date_shamsi DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val attIdx = c.getColumnIndexOrThrow("attachment_doc_id")
                    add(
                        StudentAchievementRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            title = c.getString("title"),
                            category = c.getString("category"),
                            dateShamsi = c.getString("date_shamsi"),
                            description = c.getString("description"),
                            issuingOrg = c.getString("issuing_org"),
                            attachmentDocId = if (c.isNull(attIdx)) null else c.getLong(attIdx),
                            teacherNotes = c.getString("teacher_notes"),
                            createdAt = c.getLong("created_at")
                        )
                    )
                }
            }
        }

    fun saveAchievement(record: StudentAchievementRecord): Long {
        require(record.title.isNotBlank()) { "عنوان دستاورد یا افتخار الزامی است." }
        val values = LocalRecordFactory.values(
            "student_id" to record.studentId,
            "title" to record.title.trim(),
            "category" to record.category.ifBlank { "درسی و علمی" },
            "date_shamsi" to normalizeDigits(record.dateShamsi),
            "description" to record.description.trim(),
            "issuing_org" to record.issuingOrg.trim(),
            "attachment_doc_id" to record.attachmentDocId,
            "teacher_notes" to record.teacherNotes.trim()
        )
        return if (record.id <= 0L) {
            values.put("created_at", System.currentTimeMillis())
            db.insert("student_achievements", values)
        } else {
            db.update("student_achievements", record.id, values)
            record.id
        }
    }

    fun deleteAchievement(id: Long): Boolean = db.delete("student_achievements", id) > 0

    // --- ۱۰. یادداشت‌های معلم و پیگیری ---
    fun getDossierNotes(studentId: Long): List<StudentDossierNoteRecord> =
        db.query(
            "student_dossier_notes",
            selection = "student_id = ?",
            selectionArgs = arrayOf(studentId.toString()),
            orderBy = "updated_at DESC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        StudentDossierNoteRecord(
                            id = c.getLong("id"),
                            studentId = c.getLong("student_id"),
                            title = c.getString("title"),
                            content = c.getString("content"),
                            dateShamsi = c.getString("date_shamsi"),
                            category = c.getString("category"),
                            priority = c.getString("priority"),
                            followUpDate = c.getString("follow_up_date"),
                            isSensitive = c.getInt("is_sensitive") == 1,
                            createdAt = c.getLong("created_at"),
                            updatedAt = c.getLong("updated_at")
                        )
                    )
                }
            }
        }

    fun saveDossierNote(note: StudentDossierNoteRecord): Long {
        require(note.title.isNotBlank()) { "عنوان یادداشت الزامی است." }
        val now = System.currentTimeMillis()
        val values = LocalRecordFactory.values(
            "student_id" to note.studentId,
            "title" to note.title.trim(),
            "content" to note.content.trim(),
            "date_shamsi" to normalizeDigits(note.dateShamsi),
            "category" to note.category.ifBlank { "کلی" },
            "priority" to note.priority.ifBlank { "normal" },
            "follow_up_date" to normalizeDigits(note.followUpDate),
            "is_sensitive" to note.isSensitive,
            "updated_at" to now
        )
        return if (note.id <= 0L) {
            values.put("created_at", now)
            db.insert("student_dossier_notes", values)
        } else {
            db.update("student_dossier_notes", note.id, values)
            note.id
        }
    }

    fun deleteDossierNote(id: Long): Boolean = db.delete("student_dossier_notes", id) > 0

    // --- ۱۱. خط زمانی یکپارچه (بدون افشای اطلاعات سلامت حساس و کاملاً مجزا از گاوصندوق) ---
    private fun buildUnifiedTimeline(
        enrollments: List<StudentEnrollmentRecord>,
        base: StudentFullDossierData,
        behaviors: List<StudentBehavioralRecord>,
        plans: List<StudentSupportPlanRecord>,
        documents: List<StudentDocumentRecord>,
        achievements: List<StudentAchievementRecord>,
        notes: List<StudentDossierNoteRecord>
    ): List<StudentTimelineEntry> {
        val list = mutableListOf<StudentTimelineEntry>()

        enrollments.forEach { e ->
            list += StudentTimelineEntry(
                id = "enroll_${e.id}",
                category = "ثبت‌نام",
                title = "ثبت‌نام در کلاس ${e.classTitle.ifBlank { "—" }} (${e.academicYear.ifBlank { "سال جاری" }})",
                subtitle = "وضعیت: ${e.status}" + if (e.transferReason.isNotBlank()) " • ${e.transferReason}" else "",
                dateShamsi = e.enrollmentDate,
                sortTimestamp = dateKeyOrTimestamp(e.enrollmentDate, e.createdAt),
                badge = if (e.isCurrent) "فعال" else "پیشین"
            )
        }
        base.attendanceHistory.filter { it.status != "present" }.forEachIndexed { idx, att ->
            val st = when (att.status) {
                "absent" -> "غیبت"
                "late" -> "تأخیر"
                "excused" -> "غیبت موجه"
                else -> att.status
            }
            list += StudentTimelineEntry(
                id = "att_${att.dateShamsi}_$idx",
                category = "حضور و غیاب",
                title = "ثبت وضعیت: $st",
                subtitle = att.note,
                dateShamsi = att.dateShamsi,
                sortTimestamp = dateKeyOrTimestamp(att.dateShamsi, 0L),
                badge = st
            )
        }
        base.evaluations.forEach { ev ->
            list += StudentTimelineEntry(
                id = "eval_${ev.id}",
                category = "ارزشیابی",
                title = "${ev.subject.ifBlank { "ارزشیابی" }} — ${ev.criterion}",
                subtitle = "",
                dateShamsi = ev.dateShamsi,
                sortTimestamp = dateKeyOrTimestamp(ev.dateShamsi, ev.id),
                badge = ev.level
            )
        }
        base.examResults.forEachIndexed { idx, ex ->
            list += StudentTimelineEntry(
                id = "exam_$idx",
                category = "آزمون",
                title = "${ex.examTitle} (${ex.subject.ifBlank { "کلاسی" }})",
                subtitle = ex.note,
                dateShamsi = ex.examDateShamsi,
                sortTimestamp = dateKeyOrTimestamp(ex.examDateShamsi, idx.toLong()),
                badge = ex.score?.let { "$it از ${ex.totalScore}" } ?: ex.descriptiveLevel.ifBlank { "ثبت شد" }
            )
        }
        base.readingChecks.forEachIndexed { idx, rc ->
            list += StudentTimelineEntry(
                id = "read_$idx",
                category = "روان‌خوانی",
                title = rc.passageTitle,
                subtitle = rc.errorsNote,
                dateShamsi = rc.dateShamsi,
                sortTimestamp = dateKeyOrTimestamp(rc.dateShamsi, idx.toLong()),
                badge = "${rc.wpm} کلمه/دقیقه"
            )
        }
        behaviors.forEach { b ->
            list += StudentTimelineEntry(
                id = "beh_${b.id}",
                category = "رفتاری",
                title = "${b.category}: ${b.description.take(65)}",
                subtitle = b.actionTaken,
                dateShamsi = b.dateShamsi,
                sortTimestamp = dateKeyOrTimestamp(b.dateShamsi, b.createdAt),
                badge = if (b.observationType == "concern") "نیازمند توجه" else "نکته مثبت"
            )
        }
        plans.forEach { p ->
            list += StudentTimelineEntry(
                id = "plan_${p.id}",
                category = "حمایتی",
                title = "برنامه حمایتی: ${p.subjectOrArea}",
                subtitle = p.targetObjective,
                dateShamsi = p.startDate,
                sortTimestamp = dateKeyOrTimestamp(p.startDate, p.createdAt),
                badge = p.status.persianLabel
            )
        }
        base.communicationLogs.forEach { cl ->
            val commDate = cl.happenedDateShamsi.ifBlank { cl.followUpDateShamsi }
            list += StudentTimelineEntry(
                id = "comm_${cl.id}",
                category = "ارتباط اولیا",
                title = cl.subject,
                subtitle = "${cl.contactName} — ${cl.details.take(60)}",
                dateShamsi = commDate,
                sortTimestamp = dateKeyOrTimestamp(commDate, cl.happenedAt),
                badge = if (cl.status == "resolved") "انجام شد" else "ثبت‌شده"
            )
        }
        achievements.forEach { ac ->
            list += StudentTimelineEntry(
                id = "ach_${ac.id}",
                category = "افتخار",
                title = ac.title,
                subtitle = ac.description,
                dateShamsi = ac.dateShamsi,
                sortTimestamp = dateKeyOrTimestamp(ac.dateShamsi, ac.createdAt),
                badge = ac.category
            )
        }
        documents.forEach { doc ->
            list += StudentTimelineEntry(
                id = "doc_${doc.id}",
                category = "مدرک",
                title = doc.title,
                subtitle = "${doc.category} • ${StudentDossierAttachments.formatReadableSize(doc.sizeBytes)}",
                dateShamsi = "",
                sortTimestamp = doc.createdAt,
                badge = doc.category
            )
        }
        notes.filter { !it.isSensitive }.forEach { n ->
            list += StudentTimelineEntry(
                id = "note_${n.id}",
                category = "یادداشت",
                title = n.title,
                subtitle = n.content.take(70),
                dateShamsi = n.dateShamsi,
                sortTimestamp = dateKeyOrTimestamp(n.dateShamsi, n.createdAt),
                badge = n.category
            )
        }

        return list.sortedWith(
            compareByDescending<StudentTimelineEntry> { it.dateShamsi.ifBlank { "0000/00/00" } }
                .thenByDescending { it.sortTimestamp }
        )
    }

    private fun dateKeyOrTimestamp(dateShamsi: String, fallback: Long): Long {
        val clean = normalizeDigits(dateShamsi).replace("/", "").toLongOrNull()
        return clean ?: fallback
    }

    private fun normalizeDigits(raw: String): String = raw.trim().map { ch ->
        when (ch) {
            in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
            in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
            else -> ch
        }
    }.joinToString("")
}

private fun Cursor.getLong(column: String): Long = getLong(getColumnIndexOrThrow(column))
private fun Cursor.getInt(column: String): Int = getInt(getColumnIndexOrThrow(column))
private fun Cursor.getString(column: String): String = getString(getColumnIndexOrThrow(column)) ?: ""
