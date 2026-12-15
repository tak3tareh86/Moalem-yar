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

fun persianAttendanceStatusLabel(status: String): String = when (status) {
    "present" -> "حاضر"
    "absent" -> "غایب"
    "late" -> "تأخیر"
    "excused" -> "موجه"
    else -> status
}
