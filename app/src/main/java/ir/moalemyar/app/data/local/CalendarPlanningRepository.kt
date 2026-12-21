package ir.moalemyar.app.data.local

import android.content.Context
import android.database.Cursor
import ir.moalemyar.app.ui.theme.PersianHolidayCalendar
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

/**
 * مخزن مدیریت دسته‌بندی‌ها، تعطیلات سفارشی، سال تحصیلی، اهداف، الگوهای هفتگی، یادآورهای چندگانه و وظایف روزانه.
 */
class CalendarPlanningRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)
    private val featureRepo = LocalFeatureRepository(appContext)

    // --- ۱. دسته‌بندی‌ها و رنگ‌ها ---
    fun getCategories(): List<CalendarCategoryRecord> =
        db.query("calendar_custom_categories", orderBy = "sort_order ASC, id ASC").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        CalendarCategoryRecord(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
                            colorHex = c.getString(c.getColumnIndexOrThrow("color_hex")).orEmpty().ifBlank { "#006B58" },
                            iconName = c.getString(c.getColumnIndexOrThrow("icon_name")).orEmpty(),
                            isDefault = c.getInt(c.getColumnIndexOrThrow("is_default")) == 1,
                            sortOrder = c.getInt(c.getColumnIndexOrThrow("sort_order"))
                        )
                    )
                }
            }
        }

    fun getCategoryColorMap(): Map<String, String> =
        getCategories().associate { it.title to it.colorHex }

    fun saveCategory(id: Long?, title: String, colorHex: String, iconName: String = "event"): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotBlank()) { "عنوان دسته‌بندی الزامی است." }
        val safeColor = if (colorHex.startsWith("#") && (colorHex.length == 7 || colorHex.length == 9)) colorHex else "#006B58"
        val values = LocalRecordFactory.values(
            "title" to cleanTitle,
            "color_hex" to safeColor,
            "icon_name" to iconName.ifBlank { "event" }
        )
        return if (id == null || id <= 0L) {
            values.put("is_default", 0)
            values.put("sort_order", 100)
            values.put("created_at", System.currentTimeMillis())
            db.insert("calendar_custom_categories", values)
        } else {
            db.update("calendar_custom_categories", id, values)
            id
        }
    }

    fun updateCategoryColor(id: Long, colorHex: String): Boolean {
        val safeColor = if (colorHex.startsWith("#") && (colorHex.length == 7 || colorHex.length == 9)) colorHex else return false
        return db.update("calendar_custom_categories", id, LocalRecordFactory.values("color_hex" to safeColor)) > 0
    }

    fun deleteCategory(id: Long): Boolean {
        val cat = getCategories().firstOrNull { it.id == id } ?: return false
        if (cat.isDefault) return false
        return db.delete("calendar_custom_categories", id) > 0
    }

    // --- ۲. تعطیلات سفارشی و تاریخ‌های مهم ---
    fun getCustomHolidays(): List<CalendarHolidayRecord> =
        db.query("calendar_holidays", orderBy = "date_shamsi ASC, id DESC").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(cursorToHoliday(c))
                }
            }
        }

    fun saveCustomHoliday(record: CalendarHolidayRecord): Long {
        require(record.title.isNotBlank()) { "عنوان تعطیلی یا تاریخ مهم الزامی است." }
        val (normStart, err) = validateAndNormalizePersianDate(record.dateShamsi)
        require(normStart != null && err == null) { err ?: "تاریخ معتبر نیست." }
        val rangeErr = PersianCalendarRecurrence.validateDateRange(normStart, record.endDateShamsi, allowBlankEnd = true)
        require(rangeErr == null) { rangeErr ?: "بازه تاریخ معتبر نیست." }
        val normEnd = if (record.endDateShamsi.isBlank()) "" else validateAndNormalizePersianDate(record.endDateShamsi).first.orEmpty()
        val values = LocalRecordFactory.values(
            "title" to record.title.trim(),
            "date_shamsi" to normStart,
            "end_date_shamsi" to normEnd,
            "holiday_type" to record.holidayType.ifBlank { "school" },
            "description" to record.description.trim(),
            "is_hidden_official" to record.isHiddenOfficial,
            "academic_year" to record.academicYear.trim()
        )
        return if (record.id <= 0L) {
            values.put("created_at", System.currentTimeMillis())
            db.insert("calendar_holidays", values)
        } else {
            db.update("calendar_holidays", record.id, values)
            record.id
        }
    }

    fun toggleHideOfficialHoliday(dateShamsi: String, officialTitle: String, hide: Boolean) {
        val norm = validateAndNormalizePersianDate(dateShamsi).first ?: return
        val existing = getCustomHolidays().firstOrNull {
            it.date_shamsiMatches(norm) && it.holidayType == "official" && it.title == officialTitle
        }
        if (hide) {
            if (existing == null) {
                db.insert(
                    "calendar_holidays",
                    LocalRecordFactory.values(
                        "title" to officialTitle,
                        "date_shamsi" to norm,
                        "end_date_shamsi" to "",
                        "holiday_type" to "official",
                        "description" to "مخفی‌شده توسط کاربر در تقویم محلی",
                        "is_hidden_official" to 1,
                        "academic_year" to "",
                        "created_at" to System.currentTimeMillis()
                    )
                )
            } else {
                db.update("calendar_holidays", existing.id, LocalRecordFactory.values("is_hidden_official" to 1))
            }
        } else if (existing != null) {
            db.delete("calendar_holidays", existing.id)
        }
    }

    private fun CalendarHolidayRecord.date_shamsiMatches(norm: String): Boolean =
        dateShamsi.toAsciiDigits() == norm

    fun deleteCustomHoliday(id: Long): Boolean = db.delete("calendar_holidays", id) > 0

    fun getDayHolidaysSummary(dateShamsiAscii: String, allCustom: List<CalendarHolidayRecord>? = null): CalendarDayHolidaysSummary {
        val norm = validateAndNormalizePersianDate(dateShamsiAscii).first ?: dateShamsiAscii.toAsciiDigits()
        val parts = norm.split("/")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 1405
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val officialMeta = PersianHolidayCalendar.getDayMeta(y, m, d)
        val customs = (allCustom ?: getCustomHolidays()).filter { h ->
            val hStart = h.dateShamsi.toAsciiDigits()
            val hEnd = h.endDateShamsi.toAsciiDigits().ifBlank { hStart }
            norm in hStart..hEnd
        }
        val hiddenOfficialTitles = customs.filter { it.isHiddenOfficial && it.holidayType == "official" }.map { it.title }.toSet()
        val visibleOfficialTitles = officialMeta.holidayTitles.filterNot { it in hiddenOfficialTitles }
        return CalendarDayHolidaysSummary(
            dateShamsi = norm,
            isFriday = officialMeta.isFriday,
            isOfficialHoliday = visibleOfficialTitles.isNotEmpty(),
            officialHolidayTitles = visibleOfficialTitles,
            schoolOccasionTitles = officialMeta.schoolOccasionTitles,
            customHolidays = customs.filterNot { it.isHiddenOfficial },
            hijriLabel = officialMeta.hijriLabel
        )
    }

    // --- ۳. سال تحصیلی و اهداف/نقاط عطف ---
    fun ensureDefaultAcademicYear(currentPersianYear: Int): AcademicYearRecord {
        val existing = getAcademicYears()
        existing.firstOrNull { it.isActive }?.let { return it }
        existing.firstOrNull()?.let { first ->
            setActiveAcademicYear(first.id)
            return first.copy(isActive = true)
        }
        val calYear = currentPersianYear
        val startYear = if (PersianCalendarRecurrence.todayShamsi().split("/").getOrNull(1)?.toIntOrNull() in 1..6) calYear - 1 else calYear
        val title = "$startYear-${startYear + 1}"
        val id = saveAcademicYear(
            AcademicYearRecord(
                title = title,
                startDateShamsi = "${startYear.toString().padStart(4, '0')}/07/01",
                endDateShamsi = "${(startYear + 1).toString().padStart(4, '0')}/03/31",
                isActive = true,
                notes = "سال تحصیلی جاری"
            )
        )
        return getAcademicYears().first { it.id == id }
    }

    fun getAcademicYears(): List<AcademicYearRecord> =
        db.query("calendar_academic_years", orderBy = "is_active DESC, start_date_shamsi DESC, id DESC").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        AcademicYearRecord(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
                            startDateShamsi = c.getString(c.getColumnIndexOrThrow("start_date_shamsi")).orEmpty(),
                            endDateShamsi = c.getString(c.getColumnIndexOrThrow("end_date_shamsi")).orEmpty(),
                            isActive = c.getInt(c.getColumnIndexOrThrow("is_active")) == 1,
                            notes = c.getString(c.getColumnIndexOrThrow("notes")).orEmpty()
                        )
                    )
                }
            }
        }

    fun saveAcademicYear(record: AcademicYearRecord): Long {
        require(record.title.isNotBlank()) { "عنوان سال تحصیلی الزامی است." }
        val rangeErr = PersianCalendarRecurrence.validateDateRange(record.startDateShamsi, record.endDateShamsi, allowBlankEnd = false)
        require(rangeErr == null) { rangeErr ?: "بازه سال تحصیلی معتبر نیست." }
        val normStart = validateAndNormalizePersianDate(record.startDateShamsi).first!!
        val normEnd = validateAndNormalizePersianDate(record.endDateShamsi).first!!
        var savedId = record.id
        db.transaction { sqlDb ->
            if (record.isActive) {
                sqlDb.execSQL("UPDATE calendar_academic_years SET is_active = 0")
            }
            val values = LocalRecordFactory.values(
                "title" to record.title.trim().toAsciiDigits(),
                "start_date_shamsi" to normStart,
                "end_date_shamsi" to normEnd,
                "is_active" to record.isActive,
                "notes" to record.notes.trim()
            )
            if (record.id <= 0L) {
                values.put("created_at", System.currentTimeMillis())
                savedId = db.insert("calendar_academic_years", values)
            } else {
                db.update("calendar_academic_years", record.id, values)
            }
        }
        return savedId
    }

    fun setActiveAcademicYear(id: Long) {
        db.transaction { sqlDb ->
            sqlDb.execSQL("UPDATE calendar_academic_years SET is_active = 0")
            sqlDb.execSQL("UPDATE calendar_academic_years SET is_active = 1 WHERE id = ?", arrayOf(id.toString()))
        }
    }

    fun deleteAcademicYear(id: Long): Boolean = db.delete("calendar_academic_years", id) > 0

    fun getAcademicMilestones(academicYearId: Long? = null, goalType: String? = null): List<AcademicMilestoneRecord> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (academicYearId != null) {
            clauses += "academic_year_id = ?"
            args += academicYearId.toString()
        }
        if (!goalType.isNullOrBlank()) {
            clauses += "goal_type = ?"
            args += goalType
        }
        val sel = if (clauses.isEmpty()) null else clauses.joinToString(" AND ")
        return db.query(
            "calendar_academic_milestones",
            selection = sel,
            selectionArgs = if (args.isEmpty()) null else args.toTypedArray(),
            orderBy = "completed ASC, target_date_shamsi ASC, id DESC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        AcademicMilestoneRecord(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            academicYearId = c.getLong(c.getColumnIndexOrThrow("academic_year_id")),
                            termTitle = c.getString(c.getColumnIndexOrThrow("term_title")).orEmpty(),
                            monthIndex = c.getInt(c.getColumnIndexOrThrow("month_index")),
                            goalType = c.getString(c.getColumnIndexOrThrow("goal_type")).orEmpty(),
                            title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
                            targetDateShamsi = c.getString(c.getColumnIndexOrThrow("target_date_shamsi")).orEmpty(),
                            endDateShamsi = c.getString(c.getColumnIndexOrThrow("end_date_shamsi")).orEmpty(),
                            category = c.getString(c.getColumnIndexOrThrow("category")).orEmpty(),
                            status = c.getString(c.getColumnIndexOrThrow("status")).orEmpty(),
                            notes = c.getString(c.getColumnIndexOrThrow("notes")).orEmpty(),
                            weekStartShamsi = c.getString(c.getColumnIndexOrThrow("week_start_shamsi")).orEmpty(),
                            completed = c.getInt(c.getColumnIndexOrThrow("completed")) == 1
                        )
                    )
                }
            }
        }
    }

    fun saveAcademicMilestone(record: AcademicMilestoneRecord): Long {
        require(record.title.isNotBlank()) { "عنوان هدف یا نقطه عطف الزامی است." }
        if (record.targetDateShamsi.isNotBlank() && record.endDateShamsi.isNotBlank()) {
            val rangeErr = PersianCalendarRecurrence.validateDateRange(record.targetDateShamsi, record.endDateShamsi, allowBlankEnd = true)
            require(rangeErr == null) { rangeErr ?: "بازه تاریخ نامعتبر است." }
        }
        val normTarget = validateAndNormalizePersianDate(record.targetDateShamsi, allowBlank = true).first.orEmpty()
        val normEnd = validateAndNormalizePersianDate(record.endDateShamsi, allowBlank = true).first.orEmpty()
        val values = LocalRecordFactory.values(
            "academic_year_id" to record.academicYearId,
            "term_title" to record.termTitle.trim(),
            "month_index" to record.monthIndex,
            "goal_type" to record.goalType.ifBlank { "annual" },
            "title" to record.title.trim(),
            "target_date_shamsi" to normTarget,
            "end_date_shamsi" to normEnd,
            "category" to record.category.ifBlank { "برنامه سالانه" },
            "status" to if (record.completed) "done" else record.status.ifBlank { "planned" },
            "notes" to record.notes.trim(),
            "week_start_shamsi" to validateAndNormalizePersianDate(record.weekStartShamsi, allowBlank = true).first.orEmpty(),
            "completed" to record.completed
        )
        return if (record.id <= 0L) {
            values.put("created_at", System.currentTimeMillis())
            db.insert("calendar_academic_milestones", values)
        } else {
            db.update("calendar_academic_milestones", record.id, values)
            record.id
        }
    }

    fun toggleMilestoneCompleted(id: Long, completed: Boolean): Boolean =
        db.update(
            "calendar_academic_milestones",
            id,
            LocalRecordFactory.values(
                "completed" to completed,
                "status" to if (completed) "done" else "planned"
            )
        ) > 0

    fun deleteMilestone(id: Long): Boolean = db.delete("calendar_academic_milestones", id) > 0

    // --- ۴. وظایف معلم (توسعه جدول teacher_tasks بدون تکرار) ---
    fun saveExtendedTask(
        id: Long?,
        title: String,
        details: String,
        priority: String,
        dueDateShamsi: String,
        dueTime: String,
        category: String,
        classId: Long? = null,
        subject: String = "",
        notes: String = ""
    ): Long {
        require(title.isNotBlank()) { "عنوان کار الزامی است." }
        val safePriority = if (priority in setOf("low", "normal", "high", "urgent")) priority else "normal"
        val dueAt = if (dueDateShamsi.isBlank()) null else {
            PersianCalendarRecurrence.toEpochMillis(dueDateShamsi, dueTime.ifBlank { "12:00" })
        }
        val cleanTime = if (dueTime.isNotBlank() && PersianCalendarRecurrence.parseTimeToPair(dueTime) != null) {
            dueTime.trim().toAsciiDigits()
        } else ""

        val values = LocalRecordFactory.values(
            "title" to title.trim(),
            "details" to details.trim(),
            "priority" to safePriority,
            "due_at" to dueAt,
            "due_time" to cleanTime,
            "category" to category.ifBlank { "کار شخصی" },
            "class_id" to classId,
            "subject" to subject.trim(),
            "notes" to notes.trim()
        )
        return if (id == null || id <= 0L) {
            values.put("completed", false)
            values.put("sort_order", (System.currentTimeMillis() / 1000L).toInt())
            values.put("postponed_from_date", "")
            values.put("created_at", System.currentTimeMillis())
            db.insert("teacher_tasks", values)
        } else {
            db.update("teacher_tasks", id, values)
            id
        }
    }

    fun postponeTaskToDate(taskId: Long, newDateShamsi: String): Boolean {
        val (norm, err) = validateAndNormalizePersianDate(newDateShamsi)
        require(norm != null && err == null) { err ?: "تاریخ جدید معتبر نیست." }
        var origDate = ""
        var dueTime = ""
        db.query("teacher_tasks", selection = "id = ?", selectionArgs = arrayOf(taskId.toString())).use { c ->
            if (!c.moveToFirst()) return false
            val dueIdx = c.getColumnIndexOrThrow("due_at")
            if (!c.isNull(dueIdx)) {
                origDate = PersianCalendarRecurrence.shamsiFromMillis(c.getLong(dueIdx))
            }
            dueTime = c.getString(c.getColumnIndexOrThrow("due_time")).orEmpty()
        }
        val newDueAt = PersianCalendarRecurrence.toEpochMillis(norm, dueTime.ifBlank { "12:00" })
        return db.update(
            "teacher_tasks",
            taskId,
            LocalRecordFactory.values(
                "due_at" to newDueAt,
                "postponed_from_date" to origDate,
                "completed" to false
            )
        ) > 0
    }

    fun updateTaskPriority(taskId: Long, priority: String): Boolean {
        val safe = if (priority in setOf("low", "normal", "high", "urgent")) priority else "normal"
        return db.update("teacher_tasks", taskId, LocalRecordFactory.values("priority" to safe)) > 0
    }

    fun swapTaskOrder(taskIdA: Long, orderA: Int, taskIdB: Long, orderB: Int) {
        db.transaction {
            db.update("teacher_tasks", taskIdA, LocalRecordFactory.values("sort_order" to orderB))
            db.update("teacher_tasks", taskIdB, LocalRecordFactory.values("sort_order" to orderA))
        }
    }

    // --- ۵. الگوهای برنامه‌ریزی هفتگی ---
    fun getWeeklyTemplates(): List<WeeklyTemplateRecord> {
        val templates = db.query("calendar_weekly_templates", orderBy = "id DESC").use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        WeeklyTemplateRecord(
                            id = c.getLong(c.getColumnIndexOrThrow("id")),
                            title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
                            description = c.getString(c.getColumnIndexOrThrow("description")).orEmpty()
                        )
                    )
                }
            }
        }
        val itemsByTpl = db.query("calendar_weekly_template_items", orderBy = "weekday_offset ASC, start_time ASC, id ASC").use { c ->
            val map = mutableMapOf<Long, MutableList<WeeklyTemplateItemRecord>>()
            while (c.moveToNext()) {
                val tplId = c.getLong(c.getColumnIndexOrThrow("template_id"))
                map.getOrPut(tplId) { mutableListOf() }.add(
                    WeeklyTemplateItemRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        templateId = tplId,
                        weekdayOffset = c.getInt(c.getColumnIndexOrThrow("weekday_offset")),
                        title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
                        category = c.getString(c.getColumnIndexOrThrow("category")).orEmpty(),
                        startTime = c.getString(c.getColumnIndexOrThrow("start_time")).orEmpty(),
                        endTime = c.getString(c.getColumnIndexOrThrow("end_time")).orEmpty(),
                        priority = c.getString(c.getColumnIndexOrThrow("priority")).orEmpty(),
                        details = c.getString(c.getColumnIndexOrThrow("details")).orEmpty()
                    )
                )
            }
            map
        }
        return templates.map { it.copy(items = itemsByTpl[it.id].orEmpty()) }
    }

    fun saveWeeklyTemplateFromEntries(
        title: String,
        description: String,
        weekStartShamsi: String,
        entries: List<CalendarTimelineEntry>
    ): Long {
        require(title.isNotBlank()) { "عنوان الگو الزامی است." }
        val eligible = entries.filter {
            it.sourceModule == CalendarSourceModule.EVENT || it.sourceModule == CalendarSourceModule.TASK
        }
        require(eligible.isNotEmpty()) { "در این هفته رویداد یا کار قابل ذخیره‌ای برای ساخت الگو وجود ندارد." }
        var tplId = 0L
        db.transaction {
            tplId = db.insert(
                "calendar_weekly_templates",
                LocalRecordFactory.values(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "created_at" to System.currentTimeMillis()
                )
            )
            eligible.forEach { entry ->
                val offset = (ir.moalemyar.app.ui.theme.daysBetweenPersianDates(weekStartShamsi, entry.dateShamsi) ?: 0).coerceIn(0, 6)
                db.insert(
                    "calendar_weekly_template_items",
                    LocalRecordFactory.values(
                        "template_id" to tplId,
                        "weekday_offset" to offset,
                        "title" to entry.title,
                        "category" to entry.category,
                        "start_time" to entry.startTime,
                        "end_time" to entry.endTime,
                        "priority" to entry.priority.code,
                        "details" to entry.subtitle
                    )
                )
            }
        }
        return tplId
    }

    fun applyWeeklyTemplateToWeek(templateId: Long, targetWeekStartShamsi: String): Int {
        val tpl = getWeeklyTemplates().firstOrNull { it.id == templateId } ?: return 0
        var count = 0
        val now = System.currentTimeMillis()
        db.transaction {
            tpl.items.forEach { item ->
                val targetDate = shiftNumericPersianDate(targetWeekStartShamsi, item.weekdayOffset.coerceIn(0, 6))
                val isTimed = item.startTime.isNotBlank()
                db.insert(
                    "events",
                    LocalRecordFactory.values(
                        "title" to item.title,
                        "event_date_shamsi" to targetDate,
                        "end_date_shamsi" to "",
                        "start_time" to item.startTime,
                        "end_time" to item.endTime,
                        "all_day" to if (isTimed) 0 else 1,
                        "description" to item.details,
                        "category" to item.category.ifBlank { "فعالیت آموزشی" },
                        "priority" to item.priority.ifBlank { "normal" },
                        "created_at" to now,
                        "updated_at" to now
                    )
                )
                count++
            }
        }
        return count
    }

    fun deleteWeeklyTemplate(id: Long): Boolean = db.delete("calendar_weekly_templates", id) > 0

    // --- ۶. یادآورهای چندگانه متصل به رویدادها و اقلام تقویم ---
    fun getReminderConfigs(sourceType: String, sourceId: Long): List<CalendarReminderConfigRecord> =
        db.query(
            "calendar_event_reminders",
            selection = "source_type = ? AND source_id = ?",
            selectionArgs = arrayOf(sourceType, sourceId.toString()),
            orderBy = "offset_minutes ASC, id ASC"
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(cursorToReminderConfig(c))
                }
            }
        }

    fun getAllActiveReminderConfigs(): List<CalendarReminderConfigRecord> =
        db.query("calendar_event_reminders", selection = "active = 1", orderBy = "id ASC").use { c ->
            buildList {
                while (c.moveToNext()) add(cursorToReminderConfig(c))
            }
        }

    fun replaceReminderConfigs(
        sourceType: String,
        sourceId: Long,
        configs: List<CalendarReminderConfigRecord>,
        targetTitle: String,
        targetDateShamsi: String,
        targetStartTime: String
    ) {
        val existingIds = getReminderConfigs(sourceType, sourceId).map { it.id }
        existingIds.forEach { ReminderScheduler.cancelCalendarConfig(appContext, it) }

        val now = System.currentTimeMillis()
        val inserted = mutableListOf<CalendarReminderConfigRecord>()
        db.transaction { sqlDb ->
            sqlDb.delete(
                "calendar_event_reminders",
                "source_type = ? AND source_id = ?",
                arrayOf(sourceType, sourceId.toString())
            )
            configs.forEach { cfg ->
                val newId = db.insert(
                    "calendar_event_reminders",
                    LocalRecordFactory.values(
                        "source_type" to sourceType,
                        "source_id" to sourceId,
                        "offset_minutes" to cfg.offsetMinutes,
                        "custom_trigger_at" to cfg.customTriggerAt,
                        "label" to cfg.label,
                        "repeat_rule" to cfg.repeatRule.ifBlank { "none" },
                        "active" to cfg.active,
                        "last_fired_at" to 0L,
                        "created_at" to now
                    )
                )
                if (cfg.active) {
                    inserted += cfg.copy(id = newId, sourceType = sourceType, sourceId = sourceId)
                }
            }
        }
        inserted.forEach { cfg ->
            ReminderScheduler.scheduleCalendarConfig(appContext, cfg, targetTitle, targetDateShamsi, targetStartTime)
        }
    }

    fun cancelAllConfigsForSource(sourceType: String, sourceId: Long) {
        val existingIds = getReminderConfigs(sourceType, sourceId).map { it.id }
        existingIds.forEach { ReminderScheduler.cancelCalendarConfig(appContext, it) }
        db.writableDatabase.delete(
            "calendar_event_reminders",
            "source_type = ? AND source_id = ?",
            arrayOf(sourceType, sourceId.toString())
        )
    }

    // --- ۷. تنظیمات شخصی‌سازی تقویم ---
    fun getPersonalizationPrefs(): CalendarPersonalizationPrefs =
        CalendarPersonalizationPrefs(
            defaultView = CalendarViewMode.fromCode(featureRepo.getPreference("cal_default_view", "monthly")),
            showWeekends = featureRepo.getPreference("cal_show_weekends", "1") == "1",
            showOfficialHolidays = featureRepo.getPreference("cal_show_holidays", "1") == "1",
            compactLayout = featureRepo.getPreference("cal_compact_layout", "0") == "1",
            hideSensitiveNotificationDetails = featureRepo.getPreference("cal_notif_private", "1") == "1"
        )

    fun savePersonalizationPrefs(prefs: CalendarPersonalizationPrefs) {
        featureRepo.savePreference("cal_default_view", prefs.defaultView.code)
        featureRepo.savePreference("cal_show_weekends", if (prefs.showWeekends) "1" else "0")
        featureRepo.savePreference("cal_show_holidays", if (prefs.showOfficialHolidays) "1" else "0")
        featureRepo.savePreference("cal_compact_layout", if (prefs.compactLayout) "1" else "0")
        featureRepo.savePreference("cal_notif_private", if (prefs.hideSensitiveNotificationDetails) "1" else "0")
    }

    private fun cursorToHoliday(c: Cursor): CalendarHolidayRecord = CalendarHolidayRecord(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
        dateShamsi = c.getString(c.getColumnIndexOrThrow("date_shamsi")).orEmpty(),
        endDateShamsi = c.getString(c.getColumnIndexOrThrow("end_date_shamsi")).orEmpty(),
        holidayType = c.getString(c.getColumnIndexOrThrow("holiday_type")).orEmpty().ifBlank { "school" },
        description = c.getString(c.getColumnIndexOrThrow("description")).orEmpty(),
        isHiddenOfficial = c.getInt(c.getColumnIndexOrThrow("is_hidden_official")) == 1,
        academicYear = c.getString(c.getColumnIndexOrThrow("academic_year")).orEmpty(),
        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
    )

    private fun cursorToReminderConfig(c: Cursor): CalendarReminderConfigRecord {
        val customIdx = c.getColumnIndexOrThrow("custom_trigger_at")
        return CalendarReminderConfigRecord(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            sourceType = c.getString(c.getColumnIndexOrThrow("source_type")).orEmpty(),
            sourceId = c.getLong(c.getColumnIndexOrThrow("source_id")),
            offsetMinutes = c.getInt(c.getColumnIndexOrThrow("offset_minutes")),
            customTriggerAt = if (c.isNull(customIdx)) null else c.getLong(customIdx),
            label = c.getString(c.getColumnIndexOrThrow("label")).orEmpty(),
            repeatRule = c.getString(c.getColumnIndexOrThrow("repeat_rule")).orEmpty().ifBlank { "none" },
            active = c.getInt(c.getColumnIndexOrThrow("active")) == 1,
            lastFiredAt = c.getLong(c.getColumnIndexOrThrow("last_fired_at"))
        )
    }
}
