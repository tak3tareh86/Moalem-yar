package ir.moalemyar.app.data.local

import android.icu.util.Calendar
import android.icu.util.ULocale
import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.maxDaysInPersianMonth
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate

/**
 * موتور قطعی تاریخ شمسی، بسط رویدادهای تکرارشونده، اعتبارسنجی بازه تاریخ و تشخیص تداخل زمانی.
 * کاملاً آفلاین و بر پایه تقویم رسمی هجری شمسی (ICU4J).
 */
object PersianCalendarRecurrence {

    private fun persianCal(): Calendar = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

    /**
     * روز هفته در سیستم داخلی معلم‌یار: ۱=شنبه، ۲=یکشنبه، ...، ۷=جمعه
     */
    fun persianWeekdayOneBased(dateShamsiAscii: String): Int {
        val cal = parseNumericPersianDate(dateShamsiAscii)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 1
            Calendar.SUNDAY -> 2
            Calendar.MONDAY -> 3
            Calendar.TUESDAY -> 4
            Calendar.WEDNESDAY -> 5
            Calendar.THURSDAY -> 6
            Calendar.FRIDAY -> 7
            else -> 1
        }
    }

    fun weekdayName(weekdayOneBased: Int): String = when (weekdayOneBased) {
        1 -> "شنبه"
        2 -> "یکشنبه"
        3 -> "دوشنبه"
        4 -> "سه‌شنبه"
        5 -> "چهارشنبه"
        6 -> "پنج‌شنبه"
        7 -> "جمعه"
        else -> "شنبه"
    }

    fun monthName(monthOneBased: Int): String = when (monthOneBased) {
        1 -> "فروردین"
        2 -> "اردیبهشت"
        3 -> "خرداد"
        4 -> "تیر"
        5 -> "مرداد"
        6 -> "شهریور"
        7 -> "مهر"
        8 -> "آبان"
        9 -> "آذر"
        10 -> "دی"
        11 -> "بهمن"
        12 -> "اسفند"
        else -> ""
    }

    fun isPersianLeapYear(year: Int): Boolean = maxDaysInPersianMonth(year, 12) == 30

    fun todayShamsi(): String = formatNumericPersianDate(persianCal())

    fun shamsiFromMillis(millis: Long): String {
        val cal = persianCal().apply { timeInMillis = millis }
        return formatNumericPersianDate(cal)
    }

    fun clockFromMillis(millis: Long): String {
        val cal = persianCal().apply { timeInMillis = millis }
        return "${cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${cal.get(Calendar.MINUTE).toString().padStart(2, '0')}"
    }

    fun toEpochMillis(dateShamsi: String, timeHm: String = "08:00"): Long? {
        val (normDate, err) = validateAndNormalizePersianDate(dateShamsi)
        if (normDate == null || err != null) return null
        val (h, m) = parseTimeToPair(timeHm) ?: (8 to 0)
        return parseNumericPersianDate(normDate).apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun parseTimeToMinutes(raw: String): Int? {
        val (h, m) = parseTimeToPair(raw) ?: return null
        return h * 60 + m
    }

    fun parseTimeToPair(raw: String): Pair<Int, Int>? {
        val clean = raw.trim().toAsciiDigits()
        if (clean.isBlank()) return null
        val parts = clean.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    fun validateTimeRange(allDay: Boolean, startTime: String, endTime: String): String? {
        if (allDay) return null
        val startMin = parseTimeToMinutes(startTime)
            ?: return "ساعت شروع معتبر نیست (مثال: ۰۸:۳۰)."
        if (endTime.isBlank()) return null
        val endMin = parseTimeToMinutes(endTime)
            ?: return "ساعت پایان معتبر نیست."
        if (endMin <= startMin) {
            return "ساعت پایان باید بعد از ساعت شروع باشد."
        }
        return null
    }

    fun validateDateRange(startShamsi: String, endShamsi: String, allowBlankEnd: Boolean = true): String? {
        val (normStart, errStart) = validateAndNormalizePersianDate(startShamsi)
        if (normStart == null || errStart != null) return errStart ?: "تاریخ شروع معتبر نیست."
        if (endShamsi.isBlank() && allowBlankEnd) return null
        val (normEnd, errEnd) = validateAndNormalizePersianDate(endShamsi, allowBlank = allowBlankEnd)
        if (normEnd == null || errEnd != null) return errEnd ?: "تاریخ پایان معتبر نیست."
        if (normEnd.isNotBlank()) {
            val delta = daysBetweenPersianDates(normStart, normEnd)
                ?: return "مقایسه تاریخ شروع و پایان ممکن نشد."
            if (delta < 0) return "تاریخ پایان نمی‌تواند قبل از تاریخ شروع باشد."
        }
        return null
    }

    fun weekBoundsForDate(dateShamsiAscii: String): Pair<String, String> {
        val (norm, err) = validateAndNormalizePersianDate(dateShamsiAscii)
        val anchor = if (norm != null && err == null) norm else todayShamsi()
        val wd = persianWeekdayOneBased(anchor) // 1=Saturday .. 7=Friday
        val saturday = shiftNumericPersianDate(anchor, -(wd - 1))
        val friday = shiftNumericPersianDate(saturday, 6)
        return saturday to friday
    }

    fun monthBounds(year: Int, monthOneBased: Int): Pair<String, String> {
        val m = monthOneBased.coerceIn(1, 12)
        val maxD = maxDaysInPersianMonth(year, m)
        val yStr = year.toString().padStart(4, '0')
        val mStr = m.toString().padStart(2, '0')
        return "$yStr/$mStr/01" to "$yStr/$mStr/${maxD.toString().padStart(2, '0')}"
    }

    fun yearBounds(year: Int): Pair<String, String> {
        val lastDay = maxDaysInPersianMonth(year, 12)
        val yStr = year.toString().padStart(4, '0')
        return "$yStr/01/01" to "$yStr/12/${lastDay.toString().padStart(2, '0')}"
    }

    fun listDatesInRange(startShamsi: String, endShamsi: String, maxDays: Int = 400): List<String> {
        val (ns, e1) = validateAndNormalizePersianDate(startShamsi)
        val (ne, e2) = validateAndNormalizePersianDate(endShamsi)
        if (ns == null || e1 != null || ne == null || e2 != null) return emptyList()
        val span = daysBetweenPersianDates(ns, ne) ?: return emptyList()
        if (span < 0) return emptyList()
        val capped = span.coerceAtMost(maxDays - 1)
        return (0..capped).map { offset -> shiftNumericPersianDate(ns, offset) }
    }

    /**
     * بسط قطعی رخدادهای یک رویداد در بازه [rangeStart, rangeEnd] با پشتیبانی از:
     * - رویداد یک‌باره یا چندروزه (endDateShamsi)
     * - تکرار روزانه، هفتگی، روزهای منتخب هفته، ماهانه (با کنترل کبیسه و ۲۹/۳۰/۳۱)، سالانه، هر N روز
     * - شرط پایان (never / until_date / count)
     * - استثناها (skipped / modified)
     */
    fun expandEventOccurrences(
        event: CalendarEventRecord,
        rangeStartShamsi: String,
        rangeEndShamsi: String,
        exceptions: List<CalendarEventExceptionRecord>
    ): List<ExpandedEventOccurrence> {
        val (normStart, errStart) = validateAndNormalizePersianDate(event.startDateShamsi)
        if (normStart == null || errStart != null) return emptyList()

        val (normRangeStart, errRS) = validateAndNormalizePersianDate(rangeStartShamsi)
        val (normRangeEnd, errRE) = validateAndNormalizePersianDate(rangeEndShamsi)
        if (normRangeStart == null || errRS != null || normRangeEnd == null || errRE != null) return emptyList()

        val exByOrigDate = exceptions.associateBy { it.occurrenceDateShamsi.toAsciiDigits() }
        val recType = CalendarRecurrenceType.fromCode(event.recurrenceType)
        val recEndType = CalendarRecurrenceEndType.fromCode(event.recurrenceEndType)
        val interval = event.recurrenceInterval.coerceAtLeast(1)
        val maxOccurrences = if (recEndType == CalendarRecurrenceEndType.COUNT) {
            event.recurrenceCount.coerceIn(1, 500)
        } else Int.MAX_VALUE
        val untilDate = if (recEndType == CalendarRecurrenceEndType.UNTIL_DATE) {
            validateAndNormalizePersianDate(event.recurrenceEndDate).first
        } else null

        val results = mutableListOf<ExpandedEventOccurrence>()

        if (recType == CalendarRecurrenceType.NONE) {
            // پشتیبانی از رویداد چندروزه
            val endNorm = validateAndNormalizePersianDate(event.endDateShamsi, allowBlank = true)
                .first?.takeIf { it.isNotBlank() && it >= normStart } ?: normStart
            val span = (daysBetweenPersianDates(normStart, endNorm) ?: 0).coerceIn(0, 60)
            for (dOffset in 0..span) {
                val occDate = shiftNumericPersianDate(normStart, dOffset)
                val ex = exByOrigDate[occDate]
                if (ex?.exceptionType == "skipped") continue
                val effectiveDate = ex?.overrideDateShamsi?.takeIf { it.isNotBlank() } ?: occDate
                if (effectiveDate in normRangeStart..normRangeEnd) {
                    results += buildExpanded(event, occDate, effectiveDate, ex, isRecurring = false)
                }
            }
            // استثنای جابه‌جا شده از خارج بازه به داخل بازه (تک‌روزه)
            if (span == 0) {
                exByOrigDate.values.forEach { ex ->
                    if (ex.exceptionType == "modified" &&
                        ex.overrideDateShamsi.isNotBlank() &&
                        ex.overrideDateShamsi != ex.occurrenceDateShamsi &&
                        ex.overrideDateShamsi in normRangeStart..normRangeEnd &&
                        results.none { it.originalOccurrenceDate == ex.occurrenceDateShamsi }
                    ) {
                        results += buildExpanded(event, ex.occurrenceDateShamsi, ex.overrideDateShamsi, ex, isRecurring = false)
                    }
                }
            }
            return results
        }

        // رویداد تکرارشونده: تولید ایمن تمام نمونه‌ها تا حداکثر rangeEnd (یا untilDate / count)
        val hardCapEnd = if (untilDate != null && untilDate < normRangeEnd) untilDate else normRangeEnd
        if (normStart > hardCapEnd) {
            // ممکن است استثنای جابه‌جاشده از قبل از range وجود داشته باشد که روی این بازه افتاده
            exByOrigDate.values.forEach { ex ->
                if (ex.exceptionType == "modified" && ex.overrideDateShamsi in normRangeStart..normRangeEnd) {
                    results += buildExpanded(event, ex.occurrenceDateShamsi, ex.overrideDateShamsi, ex, isRecurring = true)
                }
            }
            return results
        }

        val anchorParts = normStart.split("/")
        val anchorYear = anchorParts[0].toInt()
        val anchorMonth = anchorParts[1].toInt()
        val anchorDay = anchorParts[2].toInt()
        val selectedWeekdays = if (event.recurrenceDays.isNotEmpty()) {
            event.recurrenceDays.filter { it in 1..7 }.toSet()
        } else {
            setOf(persianWeekdayOneBased(normStart))
        }

        val startWeekSat = weekBoundsForDate(normStart).first
        var producedCount = 0
        var step = 0
        val safetyMaxSteps = 1200

        while (step < safetyMaxSteps && producedCount < maxOccurrences) {
            val candidateDate: String? = when (recType) {
                CalendarRecurrenceType.DAILY -> shiftNumericPersianDate(normStart, step * interval)
                CalendarRecurrenceType.CUSTOM_DAYS -> shiftNumericPersianDate(normStart, step * interval)
                CalendarRecurrenceType.WEEKLY -> shiftNumericPersianDate(normStart, step * 7 * interval)
                CalendarRecurrenceType.SELECTED_WEEKDAYS -> {
                    val d = shiftNumericPersianDate(normStart, step)
                    if (d > hardCapEnd) {
                        null
                    } else {
                        val daysSinceStartWeek = daysBetweenPersianDates(startWeekSat, d) ?: 0
                        val weekIndex = daysSinceStartWeek / 7
                        val wd = persianWeekdayOneBased(d)
                        if (weekIndex % interval == 0 && wd in selectedWeekdays) d else {
                            step++
                            continue
                        }
                    }
                }
                CalendarRecurrenceType.MONTHLY -> {
                    val totalMonths = (anchorMonth - 1) + step * interval
                    val targetYear = anchorYear + totalMonths / 12
                    val targetMonth = (totalMonths % 12) + 1
                    val maxD = maxDaysInPersianMonth(targetYear, targetMonth)
                    val targetDay = anchorDay.coerceAtMost(maxD)
                    "${targetYear.toString().padStart(4, '0')}/${targetMonth.toString().padStart(2, '0')}/${targetDay.toString().padStart(2, '0')}"
                }
                CalendarRecurrenceType.YEARLY -> {
                    val targetYear = anchorYear + step * interval
                    val maxD = maxDaysInPersianMonth(targetYear, anchorMonth)
                    val targetDay = anchorDay.coerceAtMost(maxD)
                    "${targetYear.toString().padStart(4, '0')}/${anchorMonth.toString().padStart(2, '0')}/${targetDay.toString().padStart(2, '0')}"
                }
                CalendarRecurrenceType.NONE -> null
            }

            if (candidateDate == null || candidateDate > hardCapEnd) break
            producedCount++
            step++

            val ex = exByOrigDate[candidateDate]
            if (ex?.exceptionType == "skipped") continue
            val effectiveDate = ex?.overrideDateShamsi?.takeIf { it.isNotBlank() } ?: candidateDate
            if (effectiveDate in normRangeStart..normRangeEnd) {
                results += buildExpanded(event, candidateDate, effectiveDate, ex, isRecurring = true)
            }
        }

        // استثناهای جابه‌جا شده از خارج بازه به داخل بازه
        exByOrigDate.values.forEach { ex ->
            if (ex.exceptionType == "modified" &&
                ex.overrideDateShamsi.isNotBlank() &&
                ex.overrideDateShamsi in normRangeStart..normRangeEnd &&
                results.none { it.originalOccurrenceDate == ex.occurrenceDateShamsi }
            ) {
                results += buildExpanded(event, ex.occurrenceDateShamsi, ex.overrideDateShamsi, ex, isRecurring = true)
            }
        }

        return results.sortedWith(compareBy({ it.effectiveDate }, { it.startTime }))
    }

    private fun buildExpanded(
        event: CalendarEventRecord,
        origDate: String,
        effectiveDate: String,
        ex: CalendarEventExceptionRecord?,
        isRecurring: Boolean
    ): ExpandedEventOccurrence {
        return ExpandedEventOccurrence(
            event = event,
            originalOccurrenceDate = origDate,
            effectiveDate = effectiveDate,
            title = ex?.overrideTitle?.takeIf { it.isNotBlank() } ?: event.title,
            startTime = ex?.overrideStartTime?.takeIf { it.isNotBlank() } ?: event.startTime,
            endTime = ex?.overrideEndTime?.takeIf { it.isNotBlank() } ?: event.endTime,
            location = ex?.overrideLocation?.takeIf { it.isNotBlank() } ?: event.location,
            description = ex?.overrideDescription?.takeIf { it.isNotBlank() } ?: event.description,
            completed = ex?.overrideCompleted ?: event.completed,
            notes = ex?.overrideNotes?.takeIf { it.isNotBlank() } ?: event.notes,
            isRecurring = isRecurring
        )
    }

    /**
     * تشخیص قطعی و بدون حدس تداخل زمانی برای یک بازه در تاریخ مشخص.
     */
    fun detectConflicts(
        candidateDateShamsi: String,
        candidateStartTime: String,
        candidateEndTime: String,
        candidateAllDay: Boolean,
        excludeKey: String? = null,
        existingEntriesOnDate: List<CalendarTimelineEntry>
    ): List<CalendarConflict> {
        if (candidateAllDay) return emptyList()
        val candStart = parseTimeToMinutes(candidateStartTime) ?: return emptyList()
        val candEnd = parseTimeToMinutes(candidateEndTime) ?: (candStart + 45)
        if (candEnd <= candStart) return emptyList()

        return existingEntriesOnDate.mapNotNull { entry ->
            if (excludeKey != null && entry.uniqueKey == excludeKey) return@mapNotNull null
            if (entry.dateShamsi != candidateDateShamsi) return@mapNotNull null
            if (entry.completed) return@mapNotNull null

            val otherStart = parseTimeToMinutes(entry.startTime)
            if (otherStart == null) {
                // آزمون یا جلسه بدون ساعت دقیق -> هشدار بالقوه فقط برای آزمون‌ها
                if (entry.sourceModule == CalendarSourceModule.EXAM) {
                    return@mapNotNull CalendarConflict(
                        confirmedOverlap = false,
                        otherTitle = entry.title,
                        otherTimeRange = "ساعت ثبت‌نشده (همان روز)",
                        otherSourceLabel = entry.sourceModule.persianLabel,
                        otherDateShamsi = entry.dateShamsi
                    )
                }
                return@mapNotNull null
            }

            val otherEnd = parseTimeToMinutes(entry.endTime) ?: (otherStart + 45)
            val overlaps = candStart < otherEnd && otherStart < candEnd
            if (!overlaps) return@mapNotNull null

            val rangeText = if (entry.endTime.isNotBlank()) {
                "${entry.startTime} تا ${entry.endTime}"
            } else {
                "از ${entry.startTime}"
            }
            CalendarConflict(
                confirmedOverlap = true,
                otherTitle = entry.title,
                otherTimeRange = rangeText,
                otherSourceLabel = entry.sourceModule.persianLabel,
                otherDateShamsi = entry.dateShamsi
            )
        }
    }
}

data class ExpandedEventOccurrence(
    val event: CalendarEventRecord,
    val originalOccurrenceDate: String,
    val effectiveDate: String,
    val title: String,
    val startTime: String,
    val endTime: String,
    val location: String,
    val description: String,
    val completed: Boolean,
    val notes: String,
    val isRecurring: Boolean
)
