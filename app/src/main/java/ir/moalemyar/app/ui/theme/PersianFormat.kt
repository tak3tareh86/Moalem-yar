package ir.moalemyar.app.ui.theme

import android.icu.util.Calendar

private val PERSIAN_MONTHS = listOf(
    "فروردین", "اردیبهشت", "خرداد",
    "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر",
    "دی", "بهمن", "اسفند"
)

fun String.toPersianDigits(): String = map { ch ->
    when (ch) {
        in '0'..'9' -> ('۰'.code + (ch.code - '0'.code)).toChar()
        else -> ch
    }
}.joinToString("")

fun Int.toPersianDigits(): String = toString().toPersianDigits()
fun Long.toPersianDigits(): String = toString().toPersianDigits()
fun Float.toPersianDigits(): String = toString().removeSuffix(".0").toPersianDigits()

fun Long.formatWithPersianThousands(): String {
    val isNegative = this < 0L
    val digits = kotlin.math.abs(this).toString()
    val grouped = digits.reversed().chunked(3).joinToString("٬").reversed()
    val prefix = if (isNegative) "-" else ""
    return (prefix + grouped).toPersianDigits()
}

fun String.toAsciiDigits(): String = map { ch ->
    when (ch) {
        in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
        in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
        else -> ch
    }
}.joinToString("")

fun formatNumericPersianDate(calendar: Calendar): String =
    calendar.get(Calendar.YEAR).toString() + "/" +
        (calendar.get(Calendar.MONTH) + 1).toString().padStart(2, '0') + "/" +
        calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')

fun parseNumericPersianDate(numericDate: String): Calendar {
    val cal = Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
    val parts = numericDate.trim().toAsciiDigits().split("/")
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null && m in 1..12 && d in 1..31) {
            cal.clear()
            cal.set(Calendar.YEAR, y)
            cal.set(Calendar.MONTH, m - 1)
            cal.set(Calendar.DAY_OF_MONTH, d)
        }
    }
    return cal
}

fun shiftNumericPersianDate(numericDate: String, deltaDays: Int): String {
    val cal = parseNumericPersianDate(numericDate)
    cal.add(Calendar.DAY_OF_MONTH, deltaDays)
    return formatNumericPersianDate(cal)
}

fun formatFullPersianDate(calendar: Calendar): String {
    val weekdayName = when (calendar.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> "شنبه"
        Calendar.SUNDAY -> "یکشنبه"
        Calendar.MONDAY -> "دوشنبه"
        Calendar.TUESDAY -> "سه‌شنبه"
        Calendar.WEDNESDAY -> "چهارشنبه"
        Calendar.THURSDAY -> "پنج‌شنبه"
        Calendar.FRIDAY -> "جمعه"
        else -> ""
    }
    val day = calendar.get(Calendar.DAY_OF_MONTH).toPersianDigits()
    val month = PERSIAN_MONTHS.getOrElse(calendar.get(Calendar.MONTH)) { "" }
    val year = calendar.get(Calendar.YEAR).toPersianDigits()
    return "$weekdayName $day $month $year"
}

fun formatShortPersianDate(calendar: Calendar): String {
    val day = calendar.get(Calendar.DAY_OF_MONTH).toPersianDigits()
    val month = PERSIAN_MONTHS.getOrElse(calendar.get(Calendar.MONTH)) { "" }
    return "$day $month"
}

fun persianAttendanceStatusLabel(status: String): String = when (status) {
    "present" -> "حاضر"
    "absent" -> "غایب"
    "late" -> "تأخیر"
    "excused" -> "موجه"
    else -> status
}

fun maxDaysInPersianMonth(year: Int, month: Int): Int {
    if (month in 1..6) return 31
    if (month in 7..11) return 30
    return runCatching {
        val cal = Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }.getOrDefault(29)
}

/**
 * Validates and normalizes a Shamsi date string (accepts Persian or ASCII digits).
 * Returns Pair(normalizedAsciiDate, errorMessage).
 */
fun validateAndNormalizePersianDate(raw: String, allowBlank: Boolean = false): Pair<String?, String?> {
    val trimmed = raw.trim().toAsciiDigits()
    if (trimmed.isBlank()) {
        return if (allowBlank) "" to null else null to "تاریخ را با قالب ۱۴۰۵/۰۹/۲۴ وارد کنید."
    }
    val parts = trimmed.split("/")
    if (parts.size != 3) return null to "قالب تاریخ معتبر نیست (مثال: ۱۴۰۵/۰۹/۲۴)."
    val year = parts[0].toIntOrNull()
    val month = parts[1].toIntOrNull()
    val day = parts[2].toIntOrNull()
    if (year == null || year !in 1300..1500 || month == null || month !in 1..12 || day == null) {
        return null to "لطفاً تاریخ شمسی معتبر وارد کنید."
    }
    val maxDay = maxDaysInPersianMonth(year, month)
    if (day !in 1..maxDay) {
        return null to "ماه انتخابی حداکثر ${maxDay.toPersianDigits()} روز دارد."
    }
    val normalized = year.toString().padStart(4, '0') + "/" +
        month.toString().padStart(2, '0') + "/" +
        day.toString().padStart(2, '0')
    return normalized to null
}

/**
 * Returns (target - base) in whole calendar days for valid numeric Shamsi dates, or null if invalid.
 */
fun daysBetweenPersianDates(baseAscii: String, targetAscii: String): Int? {
    val (normBase, errBase) = validateAndNormalizePersianDate(baseAscii)
    val (normTarget, errTarget) = validateAndNormalizePersianDate(targetAscii)
    if (normBase == null || errBase != null || normTarget == null || errTarget != null) return null
    val baseCal = parseNumericPersianDate(normBase).apply {
        set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val targetCal = parseNumericPersianDate(normTarget).apply {
        set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val diffMillis = targetCal.timeInMillis - baseCal.timeInMillis
    return kotlin.math.round(diffMillis / 86_400_000.0).toInt()
}

