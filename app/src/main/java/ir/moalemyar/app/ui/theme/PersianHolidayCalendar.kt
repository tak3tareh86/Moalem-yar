package ir.moalemyar.app.ui.theme

import android.icu.util.Calendar
import android.icu.util.ULocale

data class PersianDayCalendarMeta(
    val isFriday: Boolean,
    val isOfficialHoliday: Boolean,
    val holidayTitles: List<String>,
    val schoolOccasionTitles: List<String>,
    val hijriLabel: String
) {
    val isRedDay: Boolean get() = isFriday || isOfficialHoliday
}

object PersianHolidayCalendar {

    private val HIJRI_MONTH_NAMES = listOf(
        "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی",
        "جمادی‌الاول", "جمادی‌الثانی", "رجب", "شعبان",
        "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"
    )

    // تعطیلات رسمی ثابت تقویم شمسی ایران (ماه ۱..۱۲ -> روز ۱..۳۱)
    private val fixedShamsiHolidays: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 1) to "آغاز عید نوروز",
        (1 to 2) to "عید نوروز",
        (1 to 3) to "عید نوروز",
        (1 to 4) to "عید نوروز",
        (1 to 12) to "روز جمهوری اسلامی ایران",
        (1 to 13) to "روز طبیعت (سیزده‌به‌در)",
        (3 to 14) to "رحلت حضرت امام خمینی (ره)",
        (3 to 15) to "قیام ۱۵ خرداد",
        (11 to 22) to "پیروزی انقلاب اسلامی",
        (12 to 29) to "روز ملی شدن صنعت نفت ایران"
    )

    // مناسبت‌های آموزشی و مدرسه (غیرتعطیل رسمی)
    private val schoolOccasions: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 1) to "آغاز سال نو",
        (2 to 12) to "روز معلم (بزرگداشت استاد مطهری)",
        (7 to 1) to "آغاز سال تحصیلی و بازگشایی مدارس",
        (7 to 8) to "روز جهانی ناشنوایان و بزرگداشت مولوی",
        (7 to 16) to "روز جهانی کودک",
        (8 to 13) to "روز دانش‌آموز",
        (8 to 24) to "روز کتاب و کتاب‌خوانی",
        (9 to 16) to "روز دانشجو",
        (9 to 25) to "روز پژوهش",
        (9 to 30) to "شب یلدا",
        (12 to 15) to "روز درختکاری"
    )

    fun getDayMeta(shamsiYear: Int, shamsiMonthOneBased: Int, shamsiDay: Int): PersianDayCalendarMeta {
        val shamsiCal = Calendar.getInstance(ULocale("fa_IR@calendar=persian")).apply {
            clear()
            set(Calendar.YEAR, shamsiYear)
            set(Calendar.MONTH, shamsiMonthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, shamsiDay)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val isFriday = shamsiCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

        val hijriCal = Calendar.getInstance(ULocale("fa_IR@calendar=islamic-umalqura")).apply {
            timeInMillis = shamsiCal.timeInMillis
        }
        val hMonth = hijriCal.get(Calendar.MONTH) // 0 = محرم .. 11 = ذی‌الحجه
        val hDay = hijriCal.get(Calendar.DAY_OF_MONTH)
        val hYear = hijriCal.get(Calendar.YEAR)
        val safarMaxDay = hijriCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val hijriMonthName = HIJRI_MONTH_NAMES.getOrElse(hMonth) { "" }
        val hijriLabel = "${hDay.toPersianDigits()} $hijriMonthName ${hYear.toPersianDigits()}"

        val holidays = mutableListOf<String>()
        fixedShamsiHolidays[shamsiMonthOneBased to shamsiDay]?.let { holidays.add(it) }

        val hijriHoliday = when (hMonth) {
            0 -> when (hDay) { // محرم
                9 -> "تاسوعای حسینی"
                10 -> "عاشورای حسینی"
                else -> null
            }
            1 -> when (hDay) { // صفر
                20 -> "اربعین حسینی"
                28 -> "رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)"
                safarMaxDay -> "شهادت امام رضا (ع)"
                else -> null
            }
            2 -> when (hDay) { // ربیع‌الاول
                8 -> "شهادت امام حسن عسکری (ع) و آغاز امامت حضرت ولی‌عصر (عج)"
                17 -> "میلاد حضرت رسول اکرم (ص) و امام جعفر صادق (ع)"
                else -> null
            }
            5 -> if (hDay == 3) "شهادت حضرت فاطمه زهرا (س)" else null // جمادی‌الثانی
            6 -> when (hDay) { // رجب
                13 -> "ولادت امام علی (ع) و روز پدر"
                27 -> "مبعث حضرت رسول اکرم (ص)"
                else -> null
            }
            7 -> if (hDay == 15) "ولادت حضرت قائم (عج) و نیمه شعبان" else null // شعبان
            8 -> if (hDay == 21) "شهادت حضرت علی (ع)" else null // رمضان
            9 -> when (hDay) { // شوال
                1 -> "عید سعید فطر"
                2 -> "تعطیل به مناسبت عید سعید فطر"
                25 -> "شهادت امام جعفر صادق (ع)"
                else -> null
            }
            11 -> when (hDay) { // ذی‌الحجه
                10 -> "عید سعید قربان"
                18 -> "عید سعید غدیر خم"
                else -> null
            }
            else -> null
        }
        if (hijriHoliday != null) {
            holidays.add(hijriHoliday)
        }

        val occasions = mutableListOf<String>()
        schoolOccasions[shamsiMonthOneBased to shamsiDay]?.let { occasions.add(it) }

        return PersianDayCalendarMeta(
            isFriday = isFriday,
            isOfficialHoliday = holidays.isNotEmpty(),
            holidayTitles = holidays,
            schoolOccasionTitles = occasions,
            hijriLabel = hijriLabel
        )
    }

    fun getSeasonInfo(shamsiMonthOneBased: Int): Pair<String, String> = when (shamsiMonthOneBased) {
        in 1..3 -> "بهار" to "فصل شکوفایی"
        in 4..6 -> "تابستان" to "فصل گرما و آماده‌سازی"
        in 7..9 -> "پاییز" to "نیم‌سال اول تحصیلی"
        else -> "زمستان" to "نیم‌سال دوم تحصیلی"
    }
}
