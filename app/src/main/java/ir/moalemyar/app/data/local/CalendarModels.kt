package ir.moalemyar.app.data.local

enum class CalendarViewMode(val code: String, val label: String) {
    DAILY("daily", "روزانه"),
    WEEKLY("weekly", "هفتگی"),
    MONTHLY("monthly", "ماهانه"),
    YEARLY("yearly", "سالانه");

    companion object {
        fun fromCode(code: String): CalendarViewMode =
            entries.firstOrNull { it.code == code } ?: MONTHLY
    }
}

enum class CalendarPriority(val code: String, val persianLabel: String, val colorHex: String) {
    LOW("low", "کم", "#607D8B"),
    NORMAL("normal", "عادی", "#006B58"),
    HIGH("high", "زیاد", "#D97706"),
    URGENT("urgent", "فوری", "#C62828");

    companion object {
        fun fromCode(code: String): CalendarPriority =
            entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

enum class CalendarRecurrenceType(val code: String, val label: String) {
    NONE("none", "بدون تکرار"),
    DAILY("daily", "روزانه"),
    WEEKLY("weekly", "هفتگی"),
    SELECTED_WEEKDAYS("selected_weekdays", "روزهای منتخب هفته"),
    MONTHLY("monthly", "ماهانه"),
    YEARLY("yearly", "سالانه"),
    CUSTOM_DAYS("custom_days", "هر چند روز یک‌بار");

    companion object {
        fun fromCode(code: String): CalendarRecurrenceType =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class CalendarRecurrenceEndType(val code: String, val label: String) {
    NEVER("never", "بدون پایان"),
    UNTIL_DATE("until_date", "تا تاریخ مشخص"),
    COUNT("count", "تعداد دفعات");

    companion object {
        fun fromCode(code: String): CalendarRecurrenceEndType =
            entries.firstOrNull { it.code == code } ?: NEVER
    }
}

enum class RecurrenceEditScope {
    THIS_ONLY,
    THIS_AND_FUTURE,
    ENTIRE_SERIES
}

enum class CalendarSourceModule(
    val code: String,
    val persianLabel: String,
    val targetMenuIndex: Int,
    val targetModuleTable: String?
) {
    EVENT("event", "رویداد تقویم", 5, null),
    REMINDER("reminder", "یادآور", 5, null),
    TASK("task", "کار معلم", 3, "teacher_tasks"),
    WEEKLY_LESSON("weekly_lesson", "برنامه هفتگی کلاس", 1, "weekly_lessons"),
    EXAM("exam", "آزمون", 2, "exams"),
    ASSIGNMENT("assignment", "تکلیف", 2, "assignments"),
    LESSON_PLAN("lesson_plan", "طرح درس", 2, "lesson_plans"),
    PARENT_COMMUNICATION("comm", "ارتباط با اولیا", 4, "communication_logs"),
    SUPPORT_PLAN("support_plan", "برنامه حمایتی دانش‌آموز", 1, "students"),
    HOLIDAY("holiday", "تعطیلی / تاریخ مهم", 5, null),
    MILESTONE("milestone", "هدف و نقطه عطف", 5, null);
}

data class CalendarCategoryRecord(
    val id: Long,
    val title: String,
    val colorHex: String,
    val iconName: String,
    val isDefault: Boolean,
    val sortOrder: Int
)

data class CalendarEventRecord(
    val id: Long = 0L,
    val title: String,
    val startDateShamsi: String,
    val endDateShamsi: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val allDay: Boolean = true,
    val description: String = "",
    val category: String = "رویداد مدرسه",
    val location: String = "",
    val priority: String = CalendarPriority.NORMAL.code,
    val colorHex: String = "",
    val classId: Long? = null,
    val subject: String = "",
    val studentId: Long? = null,
    val completed: Boolean = false,
    val notes: String = "",
    val recurrenceType: String = CalendarRecurrenceType.NONE.code,
    val recurrenceInterval: Int = 1,
    val recurrenceDays: List<Int> = emptyList(),
    val recurrenceEndType: String = CalendarRecurrenceEndType.NEVER.code,
    val recurrenceEndDate: String = "",
    val recurrenceCount: Int = 0,
    val academicYear: String = "",
    val seriesParentId: Long? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class CalendarEventExceptionRecord(
    val id: Long = 0L,
    val eventId: Long,
    val occurrenceDateShamsi: String,
    val exceptionType: String, // skipped | modified
    val overrideTitle: String = "",
    val overrideDateShamsi: String = "",
    val overrideStartTime: String = "",
    val overrideEndTime: String = "",
    val overrideLocation: String = "",
    val overrideDescription: String = "",
    val overrideCompleted: Boolean? = null,
    val overrideNotes: String = ""
)

data class CalendarReminderConfigRecord(
    val id: Long = 0L,
    val sourceType: String = "event",
    val sourceId: Long = 0L,
    val offsetMinutes: Int = 0,
    val customTriggerAt: Long? = null,
    val label: String = "",
    val repeatRule: String = "none",
    val active: Boolean = true,
    val lastFiredAt: Long = 0L
)

data class CalendarAttachmentRecord(
    val id: Long,
    val eventId: Long,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long
)

data class CalendarHolidayRecord(
    val id: Long = 0L,
    val title: String,
    val dateShamsi: String,
    val endDateShamsi: String = "",
    val holidayType: String = "school", // official | school | teacher | important | celebration
    val description: String = "",
    val isHiddenOfficial: Boolean = false,
    val academicYear: String = "",
    val createdAt: Long = 0L
)

data class AcademicYearRecord(
    val id: Long = 0L,
    val title: String,
    val startDateShamsi: String,
    val endDateShamsi: String,
    val isActive: Boolean = false,
    val notes: String = ""
)

data class AcademicMilestoneRecord(
    val id: Long = 0L,
    val academicYearId: Long,
    val termTitle: String = "",
    val monthIndex: Int = 0, // 0..11 Persian month or 0 if not month-bound
    val goalType: String = "annual", // annual | term | monthly | weekly | curriculum
    val title: String,
    val targetDateShamsi: String = "",
    val endDateShamsi: String = "",
    val category: String = "برنامه سالانه",
    val status: String = "planned", // planned | in_progress | done | postponed
    val notes: String = "",
    val weekStartShamsi: String = "",
    val completed: Boolean = false
)

data class WeeklyTemplateRecord(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val items: List<WeeklyTemplateItemRecord> = emptyList()
)

data class WeeklyTemplateItemRecord(
    val id: Long = 0L,
    val templateId: Long = 0L,
    val weekdayOffset: Int = 0, // 0 = شنبه .. 6 = جمعه
    val title: String,
    val category: String = "کار شخصی",
    val startTime: String = "",
    val endTime: String = "",
    val priority: String = CalendarPriority.NORMAL.code,
    val details: String = ""
)

data class CalendarTimelineEntry(
    val uniqueKey: String,
    val sourceModule: CalendarSourceModule,
    val sourceId: Long,
    val title: String,
    val subtitle: String = "",
    val category: String,
    val colorHex: String,
    val dateShamsi: String,
    val originalOccurrenceDateShamsi: String = dateShamsi,
    val endDateShamsi: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val allDay: Boolean = true,
    val location: String = "",
    val priority: CalendarPriority = CalendarPriority.NORMAL,
    val classId: Long? = null,
    val classTitle: String = "",
    val subject: String = "",
    val studentId: Long? = null,
    val studentLabel: String = "",
    val completed: Boolean = false,
    val isRecurring: Boolean = false,
    val isOverdue: Boolean = false,
    val canToggleComplete: Boolean = false,
    val notes: String = ""
)

data class CalendarDayHolidaysSummary(
    val dateShamsi: String,
    val isFriday: Boolean,
    val isOfficialHoliday: Boolean,
    val officialHolidayTitles: List<String>,
    val schoolOccasionTitles: List<String>,
    val customHolidays: List<CalendarHolidayRecord>,
    val hijriLabel: String
) {
    val isRedDay: Boolean
        get() = isFriday || isOfficialHoliday || customHolidays.any {
            !it.isHiddenOfficial && (it.holidayType == "official" || it.holidayType == "school")
        }
}

data class CalendarConflict(
    val confirmedOverlap: Boolean,
    val otherTitle: String,
    val otherTimeRange: String,
    val otherSourceLabel: String,
    val otherDateShamsi: String
)

data class CalendarPersonalizationPrefs(
    val defaultView: CalendarViewMode = CalendarViewMode.MONTHLY,
    val showWeekends: Boolean = true,
    val showOfficialHolidays: Boolean = true,
    val compactLayout: Boolean = false,
    val hideSensitiveNotificationDetails: Boolean = true
)

data class CalendarFilterState(
    val query: String = "",
    val category: String = "همه",
    val priority: String = "همه",
    val classId: Long? = null,
    val subject: String = "",
    val statusFilter: String = "همه", // همه | باز | انجام‌شده | عقب‌افتاده | بدون_زمان
    val dateFromShamsi: String = "",
    val dateToShamsi: String = ""
) {
    val isActive: Boolean
        get() = query.isNotBlank() || category != "همه" || priority != "همه" ||
            classId != null || subject.isNotBlank() || statusFilter != "همه" ||
            dateFromShamsi.isNotBlank() || dateToShamsi.isNotBlank()
}

data class CalendarMonthlyReviewSummary(
    val year: Int,
    val monthOneBased: Int,
    val totalScheduled: Int,
    val completedCount: Int,
    val unfinishedCount: Int,
    val postponedTasksCount: Int,
    val goalsTotal: Int,
    val goalsCompleted: Int,
    val upcomingDeadlines: List<CalendarTimelineEntry>
)

data class CalendarHomeSummary(
    val todayShamsi: String,
    val todayFullLabel: String,
    val nextImportantEntry: CalendarTimelineEntry?,
    val upcomingRemindersCount: Int,
    val pendingTasksCount: Int,
    val overdueCount: Int,
    val todayEventsCount: Int,
    val upcomingDeadlinesCount: Int
)
