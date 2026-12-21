package ir.moalemyar.app.data.local

import android.content.Context
import android.database.Cursor
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

/**
 * مخزن یکپارچه تقویم معلم‌یار:
 * تمام فعالیت‌های زمان‌بندی‌شده را بدون تکرار داده و مستقیم از جداول مرجع ماژول‌ها می‌خواند.
 * هیچ ارتباطی با گاوصندوق اسناد یا داده‌های حساس سلامت دانش‌آموز ندارد.
 */
class CalendarRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)
    private val teacherRepo = LocalTeacherRepository(appContext)
    private val opsRepo = LocalTeacherOpsRepository(appContext)
    private val eduRepo = LocalEducationRepository(appContext)
    private val planningRepo = CalendarPlanningRepository(appContext)

    // --- ۱. رویدادها و استثناهای تکرار ---
    fun getAllEvents(): List<CalendarEventRecord> =
        db.query("events", orderBy = "event_date_shamsi ASC, start_time ASC, id DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(cursorToEvent(c))
            }
        }

    fun getEventById(id: Long): CalendarEventRecord? =
        db.query("events", selection = "id = ?", selectionArgs = arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorToEvent(c) else null
        }

    fun getAllExceptionsByEvent(): Map<Long, List<CalendarEventExceptionRecord>> =
        db.query("calendar_event_exceptions", orderBy = "occurrence_date_shamsi ASC").use { c ->
            val map = mutableMapOf<Long, MutableList<CalendarEventExceptionRecord>>()
            while (c.moveToNext()) {
                val rec = CalendarEventExceptionRecord(
                    id = c.getLong(c.getColumnIndexOrThrow("id")),
                    eventId = c.getLong(c.getColumnIndexOrThrow("event_id")),
                    occurrenceDateShamsi = c.getString(c.getColumnIndexOrThrow("occurrence_date_shamsi")).orEmpty(),
                    exceptionType = c.getString(c.getColumnIndexOrThrow("exception_type")).orEmpty(),
                    overrideTitle = c.getString(c.getColumnIndexOrThrow("override_title")).orEmpty(),
                    overrideDateShamsi = c.getString(c.getColumnIndexOrThrow("override_date_shamsi")).orEmpty(),
                    overrideStartTime = c.getString(c.getColumnIndexOrThrow("override_start_time")).orEmpty(),
                    overrideEndTime = c.getString(c.getColumnIndexOrThrow("override_end_time")).orEmpty(),
                    overrideLocation = c.getString(c.getColumnIndexOrThrow("override_location")).orEmpty(),
                    overrideDescription = c.getString(c.getColumnIndexOrThrow("override_description")).orEmpty(),
                    overrideCompleted = c.getColumnIndexOrThrow("override_completed").let { idx ->
                        if (c.isNull(idx)) null else c.getInt(idx) == 1
                    },
                    overrideNotes = c.getString(c.getColumnIndexOrThrow("override_notes")).orEmpty()
                )
                map.getOrPut(rec.eventId) { mutableListOf() }.add(rec)
            }
            map
        }

    fun saveEvent(
        record: CalendarEventRecord,
        scope: RecurrenceEditScope = RecurrenceEditScope.ENTIRE_SERIES,
        occurrenceDateShamsi: String = record.startDateShamsi,
        reminderConfigs: List<CalendarReminderConfigRecord>? = null
    ): Long {
        require(record.title.isNotBlank()) { "عنوان رویداد الزامی است." }
        val rangeErr = PersianCalendarRecurrence.validateDateRange(record.startDateShamsi, record.endDateShamsi, allowBlankEnd = true)
        require(rangeErr == null) { rangeErr ?: "بازه تاریخ رویداد معتبر نیست." }
        val timeErr = PersianCalendarRecurrence.validateTimeRange(record.allDay, record.startTime, record.endTime)
        require(timeErr == null) { timeErr ?: "بازه ساعت نامعتبر است." }

        val normStart = validateAndNormalizePersianDate(record.startDateShamsi).first!!
        val normEnd = validateAndNormalizePersianDate(record.endDateShamsi, allowBlank = true).first.orEmpty()
        val normRecEnd = validateAndNormalizePersianDate(record.recurrenceEndDate, allowBlank = true).first.orEmpty()
        val normOcc = validateAndNormalizePersianDate(occurrenceDateShamsi, allowBlank = true).first?.ifBlank { normStart } ?: normStart
        val now = System.currentTimeMillis()

        val savedId: Long = if (record.id <= 0L || scope == RecurrenceEditScope.ENTIRE_SERIES || record.recurrenceType == CalendarRecurrenceType.NONE.code) {
            val values = eventContentValues(record, normStart, normEnd, normRecEnd, now, isCreate = record.id <= 0L)
            if (record.id <= 0L) {
                db.insert("events", values)
            } else {
                db.update("events", record.id, values)
                record.id
            }
        } else if (scope == RecurrenceEditScope.THIS_ONLY) {
            val values = LocalRecordFactory.values(
                "event_id" to record.id,
                "occurrence_date_shamsi" to normOcc,
                "exception_type" to "modified",
                "override_title" to record.title.trim(),
                "override_date_shamsi" to normStart,
                "override_start_time" to if (record.allDay) "" else record.startTime.trim().toAsciiDigits(),
                "override_end_time" to if (record.allDay) "" else record.endTime.trim().toAsciiDigits(),
                "override_location" to record.location.trim(),
                "override_description" to record.description.trim(),
                "override_completed" to record.completed,
                "override_notes" to record.notes.trim(),
                "created_at" to now
            )
            db.transaction { sqlDb ->
                sqlDb.delete(
                    "calendar_event_exceptions",
                    "event_id = ? AND occurrence_date_shamsi = ?",
                    arrayOf(record.id.toString(), normOcc)
                )
                db.insert("calendar_event_exceptions", values)
            }
            record.id
        } else {
            // THIS_AND_FUTURE: خاتمه سری قبلی در روز قبل + ایجاد رویداد سری جدید از تاریخ جاری
            val parent = getEventById(record.id)
            var newSeriesId = record.id
            db.transaction { sqlDb ->
                if (parent != null && normOcc > parent.startDateShamsi) {
                    val prevDay = shiftNumericPersianDate(normOcc, -1)
                    db.update(
                        "events",
                        parent.id,
                        LocalRecordFactory.values(
                            "recurrence_end_type" to CalendarRecurrenceEndType.UNTIL_DATE.code,
                            "recurrence_end_date" to prevDay,
                            "updated_at" to now
                        )
                    )
                    sqlDb.delete(
                        "calendar_event_exceptions",
                        "event_id = ? AND occurrence_date_shamsi >= ?",
                        arrayOf(parent.id.toString(), normOcc)
                    )
                    val newValues = eventContentValues(
                        record.copy(seriesParentId = parent.id),
                        normStart = normStart,
                        normEnd = normEnd,
                        normRecEnd = normRecEnd,
                        now = now,
                        isCreate = true
                    )
                    newSeriesId = db.insert("events", newValues)
                } else {
                    val values = eventContentValues(record, normStart, normEnd, normRecEnd, now, isCreate = false)
                    db.update("events", record.id, values)
                    newSeriesId = record.id
                }
            }
            newSeriesId
        }

        if (reminderConfigs != null) {
            planningRepo.replaceReminderConfigs(
                sourceType = "event",
                sourceId = savedId,
                configs = reminderConfigs,
                targetTitle = record.title.trim(),
                targetDateShamsi = normStart,
                targetStartTime = if (record.allDay) "08:00" else record.startTime.ifBlank { "08:00" }
            )
        }
        return savedId
    }

    fun skipOrDeleteEventOccurrence(
        eventId: Long,
        occurrenceDateShamsi: String,
        scope: RecurrenceEditScope
    ) {
        val event = getEventById(eventId) ?: return
        val normOcc = validateAndNormalizePersianDate(occurrenceDateShamsi).first ?: event.startDateShamsi
        if (event.recurrenceType == CalendarRecurrenceType.NONE.code || scope == RecurrenceEditScope.ENTIRE_SERIES) {
            deleteEventCompletely(eventId)
            return
        }
        if (scope == RecurrenceEditScope.THIS_ONLY) {
            val now = System.currentTimeMillis()
            db.transaction { sqlDb ->
                sqlDb.delete(
                    "calendar_event_exceptions",
                    "event_id = ? AND occurrence_date_shamsi = ?",
                    arrayOf(eventId.toString(), normOcc)
                )
                db.insert(
                    "calendar_event_exceptions",
                    LocalRecordFactory.values(
                        "event_id" to eventId,
                        "occurrence_date_shamsi" to normOcc,
                        "exception_type" to "skipped",
                        "created_at" to now
                    )
                )
            }
        } else if (scope == RecurrenceEditScope.THIS_AND_FUTURE) {
            if (normOcc <= event.startDateShamsi) {
                deleteEventCompletely(eventId)
            } else {
                val prevDay = shiftNumericPersianDate(normOcc, -1)
                db.transaction { sqlDb ->
                    db.update(
                        "events",
                        eventId,
                        LocalRecordFactory.values(
                            "recurrence_end_type" to CalendarRecurrenceEndType.UNTIL_DATE.code,
                            "recurrence_end_date" to prevDay,
                            "updated_at" to System.currentTimeMillis()
                        )
                    )
                    sqlDb.delete(
                        "calendar_event_exceptions",
                        "event_id = ? AND occurrence_date_shamsi >= ?",
                        arrayOf(eventId.toString(), normOcc)
                    )
                }
            }
        }
    }

    fun deleteEventCompletely(eventId: Long) {
        planningRepo.cancelAllConfigsForSource("event", eventId)
        CalendarAttachmentsManager.deleteAllForEvent(appContext, eventId)
        db.delete("events", eventId)
    }

    fun toggleEventCompleted(eventId: Long, occurrenceDateShamsi: String, completed: Boolean) {
        val event = getEventById(eventId) ?: return
        if (event.recurrenceType == CalendarRecurrenceType.NONE.code) {
            db.update("events", eventId, LocalRecordFactory.values("completed" to completed, "updated_at" to System.currentTimeMillis()))
            return
        }
        val normOcc = validateAndNormalizePersianDate(occurrenceDateShamsi).first ?: return
        val existingEx = getAllExceptionsByEvent()[eventId].orEmpty().firstOrNull { it.occurrenceDateShamsi == normOcc }
        if (existingEx != null) {
            db.update("calendar_event_exceptions", existingEx.id, LocalRecordFactory.values("override_completed" to completed))
        } else {
            db.insert(
                "calendar_event_exceptions",
                LocalRecordFactory.values(
                    "event_id" to eventId,
                    "occurrence_date_shamsi" to normOcc,
                    "exception_type" to "modified",
                    "override_completed" to completed,
                    "created_at" to System.currentTimeMillis()
                )
            )
        }
    }

    // --- ۲. پیوست‌های رویداد ---
    fun getAttachmentsForEvent(eventId: Long): List<CalendarAttachmentRecord> =
        db.query(
            "calendar_event_attachments",
            selection = "event_id = ?",
            selectionArgs = arrayOf(eventId.toString()),
            orderBy = "id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        CalendarAttachmentRecord(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            eventId = c.getLong(c.getColumnIndexOrThrow("event_id")),
                            fileName = c.getString(c.getColumnIndexOrThrow("file_name")).orEmpty(),
                            filePath = c.getString(c.getColumnIndexOrThrow("file_path")).orEmpty(),
                            mimeType = c.getString(c.getColumnIndexOrThrow("mime_type")).orEmpty(),
                            sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes")),
                            createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                        )
                    )
                }
            }
        }

    fun addAttachmentToEvent(eventId: Long, imported: ImportedAttachmentResult): Long =
        db.insert(
            "calendar_event_attachments",
            LocalRecordFactory.values(
                "event_id" to eventId,
                "file_name" to imported.displayName,
                "file_path" to imported.filePath,
                "mime_type" to imported.mimeType,
                "size_bytes" to imported.sizeBytes,
                "created_at" to System.currentTimeMillis()
            )
        )

    fun deleteAttachment(att: CalendarAttachmentRecord): Boolean {
        CalendarAttachmentsManager.deleteStoredFile(appContext, att.filePath)
        return db.delete("calendar_event_attachments", att.id) > 0
    }

    // --- ۳. خط زمانی یکپارچه تمام ماژول‌ها (بدون تکرار رکورد) ---
    fun getTimelineForRange(
        rangeStartShamsi: String,
        rangeEndShamsi: String,
        activeClassIdFilter: Long? = null,
        includeAllClasses: Boolean = true,
        filter: CalendarFilterState = CalendarFilterState()
    ): List<CalendarTimelineEntry> {
        val normStart = validateAndNormalizePersianDate(rangeStartShamsi).first ?: return emptyList()
        val normEnd = validateAndNormalizePersianDate(rangeEndShamsi).first ?: return emptyList()
        val today = PersianCalendarRecurrence.todayShamsi()
        val nowMs = System.currentTimeMillis()

        val classesMap = teacherRepo.getClasses().associateBy { it.id }
        val studentsMap = loadMinimalStudentNamesMap()
        val catColors = planningRepo.getCategoryColorMap()
        val result = mutableListOf<CalendarTimelineEntry>()

        // A. رویدادهای تقویم + تکرار + استثناها
        val exceptionsByEvent = getAllExceptionsByEvent()
        getAllEvents().forEach { ev ->
            val expanded = PersianCalendarRecurrence.expandEventOccurrences(
                event = ev,
                rangeStartShamsi = normStart,
                rangeEndShamsi = normEnd,
                exceptions = exceptionsByEvent[ev.id].orEmpty()
            )
            expanded.forEach { occ ->
                val clsTitle = ev.classId?.let { classesMap[it]?.title }.orEmpty()
                val stuLabel = ev.studentId?.let { studentsMap[it] }.orEmpty()
                val color = ev.colorHex.ifBlank { catColors[ev.category] ?: "#00897B" }
                val isOverdue = !occ.completed && occ.effectiveDate < today
                result += CalendarTimelineEntry(
                    uniqueKey = "event_${ev.id}_${occ.originalOccurrenceDate}",
                    sourceModule = CalendarSourceModule.EVENT,
                    sourceId = ev.id,
                    title = occ.title,
                    subtitle = occ.description,
                    category = ev.category.ifBlank { "رویداد مدرسه" },
                    colorHex = color,
                    dateShamsi = occ.effectiveDate,
                    originalOccurrenceDateShamsi = occ.originalOccurrenceDate,
                    endDateShamsi = ev.endDateShamsi,
                    startTime = if (ev.allDay) "" else occ.startTime,
                    endTime = if (ev.allDay) "" else occ.endTime,
                    allDay = ev.allDay,
                    location = occ.location,
                    priority = CalendarPriority.fromCode(ev.priority),
                    classId = ev.classId,
                    classTitle = clsTitle,
                    subject = ev.subject,
                    studentId = ev.studentId,
                    studentLabel = stuLabel,
                    completed = occ.completed,
                    isRecurring = occ.isRecurring,
                    isOverdue = isOverdue,
                    canToggleComplete = true,
                    notes = occ.notes
                )
            }
        }

        // B. یادآورها (authoritative: جدول reminders)
        teacherRepo.getReminders(includeCompleted = true).forEach { rem ->
            val dStr = PersianCalendarRecurrence.shamsiFromMillis(rem.dueAt)
            if (dStr in normStart..normEnd) {
                val clock = PersianCalendarRecurrence.clockFromMillis(rem.dueAt)
                val cat = rem.category.ifBlank { "عمومی" }
                result += CalendarTimelineEntry(
                    uniqueKey = "rem_${rem.id}",
                    sourceModule = CalendarSourceModule.REMINDER,
                    sourceId = rem.id,
                    title = rem.title,
                    subtitle = rem.description,
                    category = cat,
                    colorHex = catColors[cat] ?: "#C9A23F",
                    dateShamsi = dStr,
                    startTime = clock,
                    allDay = false,
                    priority = CalendarPriority.fromCode(rem.priority),
                    completed = rem.completed,
                    isRecurring = rem.repeatRule != "none",
                    isOverdue = !rem.completed && rem.dueAt < nowMs,
                    canToggleComplete = true
                )
            }
        }

        // C. وظایف معلم (authoritative: جدول teacher_tasks)
        readExtendedTasks().forEach { task ->
            val dStr = task.dueDateShamsi
            if (dStr.isNotBlank() && dStr in normStart..normEnd) {
                val clsTitle = task.classId?.let { classesMap[it]?.title }.orEmpty()
                result += CalendarTimelineEntry(
                    uniqueKey = "task_${task.id}",
                    sourceModule = CalendarSourceModule.TASK,
                    sourceId = task.id,
                    title = task.title,
                    subtitle = task.details,
                    category = task.category.ifBlank { "کار شخصی" },
                    colorHex = catColors[task.category] ?: "#8D6E63",
                    dateShamsi = dStr,
                    startTime = task.dueTime,
                    allDay = task.dueTime.isBlank(),
                    priority = CalendarPriority.fromCode(task.priority),
                    classId = task.classId,
                    classTitle = clsTitle,
                    subject = task.subject,
                    completed = task.completed,
                    isOverdue = !task.completed && dStr < today,
                    canToggleComplete = true,
                    notes = task.notes
                )
            }
        }

        // D. برنامه هفتگی کلاس‌ها (authoritative: جدول weekly_lessons)
        val rangeDates = PersianCalendarRecurrence.listDatesInRange(normStart, normEnd, maxDays = 90)
        if (rangeDates.isNotEmpty()) {
            val allLessons = loadAllWeeklyLessons()
            val filteredLessons = if (!includeAllClasses && activeClassIdFilter != null) {
                allLessons.filter { it.classId == activeClassIdFilter }
            } else allLessons

            val lessonsByWeekday = filteredLessons.groupBy { it.weekday }
            rangeDates.forEach { dStr ->
                val wd = PersianCalendarRecurrence.persianWeekdayOneBased(dStr)
                lessonsByWeekday[wd]?.forEach { les ->
                    val clsTitle = classesMap[les.classId]?.title.orEmpty()
                    val subDetails = buildList {
                        if (les.period > 0) add("زنگ ${les.period}")
                        if (clsTitle.isNotBlank()) add(clsTitle)
                        if (les.note.isNotBlank()) add(les.note)
                    }.joinToString(" • ")
                    result += CalendarTimelineEntry(
                        uniqueKey = "lesson_${les.id}_$dStr",
                        sourceModule = CalendarSourceModule.WEEKLY_LESSON,
                        sourceId = les.id,
                        title = les.subject,
                        subtitle = subDetails,
                        category = "تدریس",
                        colorHex = catColors["تدریس"] ?: "#006B58",
                        dateShamsi = dStr,
                        startTime = les.startTime,
                        endTime = les.endTime,
                        allDay = les.startTime.isBlank(),
                        location = les.room,
                        priority = CalendarPriority.NORMAL,
                        classId = les.classId,
                        classTitle = clsTitle,
                        subject = les.subject,
                        isRecurring = true,
                        notes = les.note
                    )
                }
            }
        }

        // E. آزمون‌ها (authoritative: جدول exams)
        eduRepo.getExams(if (!includeAllClasses) activeClassIdFilter else null).forEach { ex ->
            val dStr = validateAndNormalizePersianDate(ex.examDateShamsi, allowBlank = true).first.orEmpty()
            if (dStr.isNotBlank() && dStr in normStart..normEnd) {
                val clsTitle = ex.classId?.let { classesMap[it]?.title }.orEmpty()
                val durText = if (ex.durationMinutes > 0) "مدت ${ex.durationMinutes} دقیقه" else ""
                result += CalendarTimelineEntry(
                    uniqueKey = "exam_${ex.id}",
                    sourceModule = CalendarSourceModule.EXAM,
                    sourceId = ex.id,
                    title = ex.title,
                    subtitle = listOf(ex.subject, clsTitle, durText).filter { it.isNotBlank() }.joinToString(" • "),
                    category = "آزمون",
                    colorHex = catColors["آزمون"] ?: "#C62828",
                    dateShamsi = dStr,
                    allDay = true,
                    priority = CalendarPriority.HIGH,
                    classId = ex.classId,
                    classTitle = clsTitle,
                    subject = ex.subject,
                    isOverdue = false
                )
            }
        }

        // F. تکالیف (authoritative: جدول assignments)
        val assignmentClasses = if (!includeAllClasses && activeClassIdFilter != null) {
            listOfNotNull(classesMap[activeClassIdFilter])
        } else classesMap.values.toList()
        assignmentClasses.forEach { cls ->
            eduRepo.getAssignments(cls.id).forEach { asg ->
                val dStr = validateAndNormalizePersianDate(asg.dueDateShamsi, allowBlank = true).first.orEmpty()
                if (dStr.isNotBlank() && dStr in normStart..normEnd) {
                    val done = asg.status == "closed" || asg.status == "done"
                    result += CalendarTimelineEntry(
                        uniqueKey = "assign_${asg.id}",
                        sourceModule = CalendarSourceModule.ASSIGNMENT,
                        sourceId = asg.id,
                        title = asg.title,
                        subtitle = listOf(asg.subject, cls.title).filter { it.isNotBlank() }.joinToString(" • "),
                        category = "تکلیف",
                        colorHex = catColors["تکلیف"] ?: "#D97706",
                        dateShamsi = dStr,
                        allDay = true,
                        priority = CalendarPriority.NORMAL,
                        classId = cls.id,
                        classTitle = cls.title,
                        subject = asg.subject,
                        completed = done,
                        isOverdue = !done && dStr < today,
                        canToggleComplete = true
                    )
                }
            }
        }

        // G. طرح درس‌ها (authoritative: جدول lesson_plans)
        eduRepo.getLessonPlans(if (!includeAllClasses) activeClassIdFilter else null).forEach { lp ->
            val dStr = validateAndNormalizePersianDate(lp.lessonDateShamsi, allowBlank = true).first.orEmpty()
            if (dStr.isNotBlank() && dStr in normStart..normEnd) {
                val clsTitle = lp.classId?.let { classesMap[it]?.title }.orEmpty()
                result += CalendarTimelineEntry(
                    uniqueKey = "lp_${lp.id}",
                    sourceModule = CalendarSourceModule.LESSON_PLAN,
                    sourceId = lp.id,
                    title = lp.title,
                    subtitle = listOf(lp.subject, clsTitle).filter { it.isNotBlank() }.joinToString(" • "),
                    category = "فعالیت آموزشی",
                    colorHex = catColors["فعالیت آموزشی"] ?: "#2E7D32",
                    dateShamsi = dStr,
                    allDay = true,
                    classId = lp.classId,
                    classTitle = clsTitle,
                    subject = lp.subject
                )
            }
        }

        // H. پیگیری و جلسات اولیا (authoritative: communication_logs — خلاصه امن بدون افشای شماره تماس)
        opsRepo.getCommunicationLogs(if (!includeAllClasses) activeClassIdFilter else null).forEach { log ->
            val followDate = validateAndNormalizePersianDate(log.followUpDateShamsi, allowBlank = true).first.orEmpty()
            val happenedDate = validateAndNormalizePersianDate(log.happenedDateShamsi, allowBlank = true).first.orEmpty()
            val targetDate = if (followDate.isNotBlank()) followDate else happenedDate
            if (targetDate.isNotBlank() && targetDate in normStart..normEnd) {
                val prefix = if (followDate.isNotBlank()) "پیگیری اولیا: " else "ارتباط اولیا: "
                val isFollowPending = log.status == "follow_up"
                val done = log.status == "resolved" || log.status == "closed"
                result += CalendarTimelineEntry(
                    uniqueKey = "comm_${log.id}",
                    sourceModule = CalendarSourceModule.PARENT_COMMUNICATION,
                    sourceId = log.id,
                    title = "$prefix${log.subject}",
                    subtitle = log.studentName.ifBlank { log.contactName },
                    category = "جلسه اولیا",
                    colorHex = catColors["جلسه اولیا"] ?: "#0277BD",
                    dateShamsi = targetDate,
                    allDay = true,
                    priority = if (isFollowPending) CalendarPriority.HIGH else CalendarPriority.NORMAL,
                    studentId = log.studentId,
                    studentLabel = log.studentName,
                    completed = done,
                    isOverdue = isFollowPending && !done && targetDate < today
                )
            }
        }

        // I. تاریخ بازبینی برنامه‌های حمایتی دانش‌آموز (حریم‌خصوصی محفوظ)
        loadSupportPlanDatesInRange(normStart, normEnd, if (!includeAllClasses) activeClassIdFilter else null, studentsMap).forEach { sp ->
            result += CalendarTimelineEntry(
                uniqueKey = "support_${sp.id}",
                sourceModule = CalendarSourceModule.SUPPORT_PLAN,
                sourceId = sp.id,
                title = "بازبینی برنامه حمایتی: ${sp.subjectOrArea}",
                subtitle = sp.studentName,
                category = "فعالیت آموزشی",
                colorHex = catColors["فعالیت آموزشی"] ?: "#2E7D32",
                dateShamsi = sp.reviewDate,
                allDay = true,
                priority = CalendarPriority.HIGH,
                classId = sp.classId,
                classTitle = sp.classId?.let { classesMap[it]?.title }.orEmpty(),
                subject = sp.subjectOrArea,
                studentId = sp.studentId,
                studentLabel = sp.studentName,
                completed = sp.status == "completed",
                isOverdue = sp.status != "completed" && sp.reviewDate < today
            )
        }

        // J. نقاط عطف برنامه‌ریزی سالانه/ماهانه
        planningRepo.getAcademicMilestones().forEach { ms ->
            val dStr = ms.targetDateShamsi
            if (dStr.isNotBlank() && dStr in normStart..normEnd) {
                result += CalendarTimelineEntry(
                    uniqueKey = "milestone_${ms.id}",
                    sourceModule = CalendarSourceModule.MILESTONE,
                    sourceId = ms.id,
                    title = ms.title,
                    subtitle = ms.termTitle.ifBlank { ms.category },
                    category = "تاریخ مهم",
                    colorHex = catColors["تاریخ مهم"] ?: "#C9A23F",
                    dateShamsi = dStr,
                    endDateShamsi = ms.endDateShamsi,
                    allDay = true,
                    completed = ms.completed,
                    isOverdue = !ms.completed && dStr < today,
                    canToggleComplete = true,
                    notes = ms.notes
                )
            }
        }

        // K. تعطیلات و تاریخ‌های مهم سفارشی
        planningRepo.getCustomHolidays().filter { !it.isHiddenOfficial }.forEach { hol ->
            val hStart = hol.dateShamsi.toAsciiDigits()
            val hEnd = hol.endDateShamsi.toAsciiDigits().ifBlank { hStart }
            if (hStart <= normEnd && hEnd >= normStart) {
                val displayDate = if (hStart >= normStart) hStart else normStart
                val cat = if (hol.holidayType == "important" || hol.holidayType == "celebration") "تاریخ مهم" else "تعطیلی"
                result += CalendarTimelineEntry(
                    uniqueKey = "holiday_${hol.id}",
                    sourceModule = CalendarSourceModule.HOLIDAY,
                    sourceId = hol.id,
                    title = hol.title,
                    subtitle = hol.description,
                    category = cat,
                    colorHex = catColors[cat] ?: "#B71C1C",
                    dateShamsi = displayDate,
                    endDateShamsi = hol.endDateShamsi,
                    allDay = true
                )
            }
        }

        val filtered = applyFilter(result, filter)
        return filtered.sortedWith(
            compareBy<CalendarTimelineEntry>(
                { it.dateShamsi },
                { it.allDay }, // timed entries first when not all-day? false < true, so timed first
                { it.startTime.ifBlank { "99:99" } },
                { -priorityWeight(it.priority) },
                { it.title }
            )
        )
    }

    fun applyFilter(items: List<CalendarTimelineEntry>, filter: CalendarFilterState): List<CalendarTimelineEntry> {
        if (!filter.isActive) return items
        val q = normalizeSearch(filter.query)
        val normFrom = validateAndNormalizePersianDate(filter.dateFromShamsi, allowBlank = true).first.orEmpty()
        val normTo = validateAndNormalizePersianDate(filter.dateToShamsi, allowBlank = true).first.orEmpty()

        return items.filter { entry ->
            val qOk = q.isBlank() ||
                normalizeSearch(entry.title).contains(q) ||
                normalizeSearch(entry.subtitle).contains(q) ||
                normalizeSearch(entry.category).contains(q) ||
                normalizeSearch(entry.classTitle).contains(q) ||
                normalizeSearch(entry.subject).contains(q) ||
                normalizeSearch(entry.location).contains(q) ||
                normalizeSearch(entry.dateShamsi).contains(q) ||
                normalizeSearch(entry.studentLabel).contains(q)

            val catOk = filter.category == "همه" || entry.category == filter.category
            val prioOk = filter.priority == "همه" || entry.priority.code == filter.priority
            val clsOk = filter.classId == null || entry.classId == filter.classId
            val subjOk = filter.subject.isBlank() || entry.subject.contains(filter.subject, ignoreCase = true)
            val statusOk = when (filter.statusFilter) {
                "باز" -> !entry.completed
                "انجام‌شده" -> entry.completed
                "عقب‌افتاده" -> entry.isOverdue
                "بدون_زمان" -> entry.allDay && entry.startTime.isBlank()
                else -> true
            }
            val fromOk = normFrom.isBlank() || entry.dateShamsi >= normFrom
            val toOk = normTo.isBlank() || entry.dateShamsi <= normTo
            qOk && catOk && prioOk && clsOk && subjOk && statusOk && fromOk && toOk
        }
    }

    fun getExtendedTasks(): List<ExtendedTeacherTask> = readExtendedTasks()

    fun duplicatePreviousWeek(targetWeekStartShamsi: String): Int {
        val prevWeekStart = shiftNumericPersianDate(targetWeekStartShamsi, -7)
        val prevWeekEnd = shiftNumericPersianDate(prevWeekStart, 6)
        val prevItems = getTimelineForRange(prevWeekStart, prevWeekEnd, includeAllClasses = true).filter {
            it.sourceModule == CalendarSourceModule.EVENT || it.sourceModule == CalendarSourceModule.TASK
        }
        var copied = 0
        val now = System.currentTimeMillis()
        db.transaction {
            prevItems.forEach { item ->
                val newDate = shiftNumericPersianDate(item.dateShamsi, 7)
                if (item.sourceModule == CalendarSourceModule.EVENT) {
                    db.insert(
                        "events",
                        LocalRecordFactory.values(
                            "title" to item.title,
                            "event_date_shamsi" to newDate,
                            "start_time" to item.startTime,
                            "end_time" to item.endTime,
                            "all_day" to if (item.allDay) 1 else 0,
                            "description" to item.subtitle,
                            "category" to item.category,
                            "location" to item.location,
                            "priority" to item.priority.code,
                            "class_id" to item.classId,
                            "subject" to item.subject,
                            "created_at" to now,
                            "updated_at" to now
                        )
                    )
                    copied++
                } else if (item.sourceModule == CalendarSourceModule.TASK) {
                    val dueAt = PersianCalendarRecurrence.toEpochMillis(newDate, item.startTime.ifBlank { "12:00" })
                    db.insert(
                        "teacher_tasks",
                        LocalRecordFactory.values(
                            "title" to item.title,
                            "details" to item.subtitle,
                            "priority" to item.priority.code,
                            "due_at" to dueAt,
                            "due_time" to item.startTime,
                            "category" to item.category,
                            "class_id" to item.classId,
                            "subject" to item.subject,
                            "completed" to false,
                            "created_at" to now
                        )
                    )
                    copied++
                }
            }
        }
        return copied
    }

    fun computeMonthlyReview(year: Int, monthOneBased: Int, activeClassId: Long? = null): CalendarMonthlyReviewSummary {
        val (mStart, mEnd) = PersianCalendarRecurrence.monthBounds(year, monthOneBased)
        val today = PersianCalendarRecurrence.todayShamsi()
        val entries = getTimelineForRange(mStart, mEnd, activeClassIdFilter = activeClassId, includeAllClasses = true)
            .filter { it.sourceModule != CalendarSourceModule.WEEKLY_LESSON && it.sourceModule != CalendarSourceModule.HOLIDAY }
        val completed = entries.count { it.completed }
        val unfinished = entries.count { !it.completed }
        val postponedCount = readExtendedTasks().count {
            it.postponedFromDate.isNotBlank() && (it.dueDateShamsi in mStart..mEnd || it.postponedFromDate in mStart..mEnd)
        }
        val activeYear = planningRepo.ensureDefaultAcademicYear(year)
        val monthGoals = planningRepo.getAcademicMilestones(activeYear.id).filter {
            it.goalType == "monthly" && (it.monthIndex == monthOneBased || it.targetDateShamsi in mStart..mEnd)
        }
        val upcoming = entries.filter { !it.completed && it.dateShamsi >= today }.take(5)
        return CalendarMonthlyReviewSummary(
            year = year,
            monthOneBased = monthOneBased,
            totalScheduled = entries.size,
            completedCount = completed,
            unfinishedCount = unfinished,
            postponedTasksCount = postponedCount,
            goalsTotal = monthGoals.size,
            goalsCompleted = monthGoals.count { it.completed },
            upcomingDeadlines = upcoming
        )
    }

    fun getHomeSummary(activeClassId: Long?): CalendarHomeSummary {
        val today = PersianCalendarRecurrence.todayShamsi()
        val weekLater = shiftNumericPersianDate(today, 7)
        val entries = getTimelineForRange(today, weekLater, activeClassIdFilter = activeClassId, includeAllClasses = true)
        val todayEntries = entries.filter {
            it.dateShamsi == today && it.sourceModule != CalendarSourceModule.WEEKLY_LESSON && it.sourceModule != CalendarSourceModule.HOLIDAY
        }
        val nextImportant = entries.firstOrNull {
            !it.completed &&
                it.sourceModule != CalendarSourceModule.WEEKLY_LESSON &&
                it.sourceModule != CalendarSourceModule.HOLIDAY
        }
        val tasks = readExtendedTasks()
        val pendingTasks = tasks.count { !it.completed }
        val overdueTasks = tasks.count { !it.completed && it.dueDateShamsi.isNotBlank() && it.dueDateShamsi < today }
        val pendingReminders = teacherRepo.getReminders(includeCompleted = false).size
        val overdueReminders = teacherRepo.getReminders(includeCompleted = false).count { it.dueAt < System.currentTimeMillis() }
        val deadlines = entries.count {
            !it.completed && (it.sourceModule == CalendarSourceModule.EXAM ||
                it.sourceModule == CalendarSourceModule.ASSIGNMENT ||
                it.sourceModule == CalendarSourceModule.TASK)
        }
        return CalendarHomeSummary(
            todayShamsi = today,
            todayFullLabel = formatFullPersianDate(parseNumericPersianDate(today)),
            nextImportantEntry = nextImportant,
            upcomingRemindersCount = pendingReminders,
            pendingTasksCount = pendingTasks,
            overdueCount = overdueTasks + overdueReminders,
            todayEventsCount = todayEntries.size,
            upcomingDeadlinesCount = deadlines
        )
    }

    fun checkEventConflicts(
        eventId: Long?,
        dateShamsi: String,
        startTime: String,
        endTime: String,
        allDay: Boolean
    ): List<CalendarConflict> {
        if (allDay || startTime.isBlank()) return emptyList()
        val normDate = validateAndNormalizePersianDate(dateShamsi).first ?: return emptyList()
        val existingOnDate = getTimelineForRange(normDate, normDate, includeAllClasses = true)
        val excludeKey = eventId?.let { "event_${it}_$normDate" }
        return PersianCalendarRecurrence.detectConflicts(
            candidateDateShamsi = normDate,
            candidateStartTime = startTime,
            candidateEndTime = endTime,
            candidateAllDay = allDay,
            excludeKey = excludeKey,
            existingEntriesOnDate = existingOnDate
        )
    }

    fun toggleTimelineCompletion(entry: CalendarTimelineEntry, completed: Boolean) {
        when (entry.sourceModule) {
            CalendarSourceModule.EVENT -> toggleEventCompleted(entry.sourceId, entry.originalOccurrenceDateShamsi, completed)
            CalendarSourceModule.REMINDER -> teacherRepo.setReminderCompleted(entry.sourceId, completed)
            CalendarSourceModule.TASK -> opsRepo.setTeacherTaskCompleted(entry.sourceId, completed)
            CalendarSourceModule.ASSIGNMENT -> eduRepo.setAssignmentStatus(entry.sourceId, if (completed) "closed" else "open")
            CalendarSourceModule.MILESTONE -> planningRepo.toggleMilestoneCompleted(entry.sourceId, completed)
            else -> Unit
        }
    }

    // --- کمکی‌های داخلی ---
    private fun eventContentValues(
        record: CalendarEventRecord,
        normStart: String,
        normEnd: String,
        normRecEnd: String,
        now: Long,
        isCreate: Boolean
    ) = LocalRecordFactory.values(
        "title" to record.title.trim(),
        "event_date_shamsi" to normStart,
        "end_date_shamsi" to normEnd,
        "start_time" to if (record.allDay) "" else record.startTime.trim().toAsciiDigits(),
        "end_time" to if (record.allDay) "" else record.endTime.trim().toAsciiDigits(),
        "all_day" to if (record.allDay) 1 else 0,
        "description" to record.description.trim(),
        "category" to record.category.ifBlank { "رویداد مدرسه" },
        "location" to record.location.trim(),
        "priority" to record.priority.ifBlank { CalendarPriority.NORMAL.code },
        "color_hex" to record.colorHex.trim(),
        "class_id" to record.classId,
        "subject" to record.subject.trim(),
        "student_id" to record.studentId,
        "completed" to if (record.completed) 1 else 0,
        "notes" to record.notes.trim(),
        "recurrence_type" to record.recurrenceType.ifBlank { CalendarRecurrenceType.NONE.code },
        "recurrence_interval" to record.recurrenceInterval.coerceAtLeast(1),
        "recurrence_days" to record.recurrenceDays.filter { it in 1..7 }.distinct().sorted().joinToString(","),
        "recurrence_end_type" to record.recurrenceEndType.ifBlank { CalendarRecurrenceEndType.NEVER.code },
        "recurrence_end_date" to normRecEnd,
        "recurrence_count" to record.recurrenceCount.coerceAtLeast(0),
        "academic_year" to record.academicYear.trim(),
        "series_parent_id" to record.seriesParentId,
        "updated_at" to now
    ).apply {
        if (isCreate) put("created_at", now)
    }

    private fun cursorToEvent(c: Cursor): CalendarEventRecord {
        val classIdx = c.getColumnIndex("class_id")
        val studentIdx = c.getColumnIndex("student_id")
        val parentIdx = c.getColumnIndex("series_parent_id")
        val daysRaw = c.getStringSafe("recurrence_days")
        val daysList = daysRaw.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }
        return CalendarEventRecord(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            title = c.getStringSafe("title"),
            startDateShamsi = c.getStringSafe("event_date_shamsi"),
            endDateShamsi = c.getStringSafe("end_date_shamsi"),
            startTime = c.getStringSafe("start_time"),
            endTime = c.getStringSafe("end_time"),
            allDay = c.getIntSafe("all_day", 1) == 1,
            description = c.getStringSafe("description"),
            category = c.getStringSafe("category").ifBlank { "رویداد مدرسه" },
            location = c.getStringSafe("location"),
            priority = c.getStringSafe("priority").ifBlank { CalendarPriority.NORMAL.code },
            colorHex = c.getStringSafe("color_hex"),
            classId = if (classIdx >= 0 && !c.isNull(classIdx)) c.getLong(classIdx) else null,
            subject = c.getStringSafe("subject"),
            studentId = if (studentIdx >= 0 && !c.isNull(studentIdx)) c.getLong(studentIdx) else null,
            completed = c.getIntSafe("completed", 0) == 1,
            notes = c.getStringSafe("notes"),
            recurrenceType = c.getStringSafe("recurrence_type").ifBlank { CalendarRecurrenceType.NONE.code },
            recurrenceInterval = c.getIntSafe("recurrence_interval", 1).coerceAtLeast(1),
            recurrenceDays = daysList,
            recurrenceEndType = c.getStringSafe("recurrence_end_type").ifBlank { CalendarRecurrenceEndType.NEVER.code },
            recurrenceEndDate = c.getStringSafe("recurrence_end_date"),
            recurrenceCount = c.getIntSafe("recurrence_count", 0),
            academicYear = c.getStringSafe("academic_year"),
            seriesParentId = if (parentIdx >= 0 && !c.isNull(parentIdx)) c.getLong(parentIdx) else null,
            createdAt = c.getLongSafe("created_at"),
            updatedAt = c.getLongSafe("updated_at")
        )
    }

    private fun readExtendedTasks(): List<ExtendedTeacherTask> =
        db.query("teacher_tasks", orderBy = "completed ASC, sort_order ASC, id DESC").use { c ->
            buildList {
                val dueIdx = c.getColumnIndexOrThrow("due_at")
                val clsIdx = c.getColumnIndex("class_id")
                while (c.moveToNext()) {
                    val dueAt = if (c.isNull(dueIdx)) null else c.getLong(dueIdx)
                    add(
                        ExtendedTeacherTask(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            title = c.getStringSafe("title"),
                            details = c.getStringSafe("details"),
                            priority = c.getStringSafe("priority").ifBlank { "normal" },
                            completed = c.getIntSafe("completed", 0) == 1,
                            dueAt = dueAt,
                            dueDateShamsi = dueAt?.let { PersianCalendarRecurrence.shamsiFromMillis(it) }.orEmpty(),
                            dueTime = c.getStringSafe("due_time"),
                            category = c.getStringSafe("category").ifBlank { "کار شخصی" },
                            classId = if (clsIdx >= 0 && !c.isNull(clsIdx)) c.getLong(clsIdx) else null,
                            subject = c.getStringSafe("subject"),
                            sortOrder = c.getIntSafe("sort_order", 0),
                            postponedFromDate = c.getStringSafe("postponed_from_date"),
                            notes = c.getStringSafe("notes")
                        )
                    )
                }
            }
        }

    private fun loadAllWeeklyLessons(): List<WeeklyLessonExtended> =
        db.query("weekly_lessons", orderBy = "weekday ASC, period ASC, start_time ASC").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        WeeklyLessonExtended(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            classId = c.getLong(c.getColumnIndexOrThrow("class_id")),
                            weekday = c.getIntSafe("weekday", 1),
                            period = c.getIntSafe("period", 1),
                            subject = c.getStringSafe("subject"),
                            startTime = c.getStringSafe("start_time"),
                            endTime = c.getStringSafe("end_time"),
                            room = c.getStringSafe("room"),
                            note = c.getStringSafe("note")
                        )
                    )
                }
            }
        }

    private fun loadMinimalStudentNamesMap(): Map<Long, String> =
        db.readableDatabase.rawQuery(
            "SELECT id, first_name || ' ' || last_name FROM students",
            null
        ).use { c ->
            buildMap {
                while (c.moveToNext()) put(c.getLong(0), c.getString(1).orEmpty().trim())
            }
        }

    private fun loadSupportPlanDatesInRange(
        normStart: String,
        normEnd: String,
        classIdFilter: Long?,
        studentsMap: Map<Long, String>
    ): List<SupportPlanCalendarItem> {
        val sql = if (classIdFilter != null) {
            """
            SELECT sp.id, sp.student_id, s.class_id, sp.subject_or_area, sp.review_date, sp.status
            FROM student_support_plans sp
            INNER JOIN students s ON s.id = sp.student_id
            WHERE sp.review_date <> '' AND s.class_id = ?
            """.trimIndent()
        } else {
            """
            SELECT sp.id, sp.student_id, s.class_id, sp.subject_or_area, sp.review_date, sp.status
            FROM student_support_plans sp
            INNER JOIN students s ON s.id = sp.student_id
            WHERE sp.review_date <> ''
            """.trimIndent()
        }
        val args = classIdFilter?.let { arrayOf(it.toString()) }
        return db.readableDatabase.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val normDate = validateAndNormalizePersianDate(c.getString(4).orEmpty(), allowBlank = true).first.orEmpty()
                    if (normDate.isNotBlank() && normDate in normStart..normEnd) {
                        val stuId = c.getLong(1)
                        add(
                            SupportPlanCalendarItem(
                                id = c.getLong(0),
                                studentId = stuId,
                                studentName = studentsMap[stuId].orEmpty(),
                                classId = if (c.isNull(2)) null else c.getLong(2),
                                subjectOrArea = c.getString(3).orEmpty(),
                                reviewDate = normDate,
                                status = c.getString(5).orEmpty()
                            )
                        )
                    }
                }
            }
        }
    }

    private fun priorityWeight(p: CalendarPriority): Int = when (p) {
        CalendarPriority.URGENT -> 4
        CalendarPriority.HIGH -> 3
        CalendarPriority.NORMAL -> 2
        CalendarPriority.LOW -> 1
    }

    private fun normalizeSearch(v: String): String =
        v.lowercase().replace('ي', 'ی').replace('ك', 'ک').replace('‌', ' ').toAsciiDigits().trim()

    private fun Cursor.getStringSafe(col: String): String {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getString(idx).orEmpty() else ""
    }

    private fun Cursor.getIntSafe(col: String, fallback: Int): Int {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getInt(idx) else fallback
    }

    private fun Cursor.getLongSafe(col: String): Long {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else 0L
    }
}

data class ExtendedTeacherTask(
    val id: Long,
    val title: String,
    val details: String,
    val priority: String,
    val completed: Boolean,
    val dueAt: Long?,
    val dueDateShamsi: String,
    val dueTime: String,
    val category: String,
    val classId: Long?,
    val subject: String,
    val sortOrder: Int,
    val postponedFromDate: String,
    val notes: String
)

private data class WeeklyLessonExtended(
    val id: Long,
    val classId: Long,
    val weekday: Int,
    val period: Int,
    val subject: String,
    val startTime: String,
    val endTime: String,
    val room: String,
    val note: String
)

private data class SupportPlanCalendarItem(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val classId: Long?,
    val subjectOrArea: String,
    val reviewDate: String,
    val status: String
)
