package ir.moalemyar.app.ui.theme

import android.icu.util.Calendar
import android.icu.util.TimeZone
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

    private val TEHRAN_TZ: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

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

    /**
     * غره (روز اول) ماه‌های هجری قمری طبق تقویم رسمی ایران
     * (مرکز تقویم مؤسسه ژئوفیزیک دانشگاه تهران) برای سال‌های ۱۴۰۴، ۱۴۰۵ و ۱۴۰۶ شمسی.
     * دلیل: تقویم پیش‌فرض اندروید (islamic-umalqura) متعلق به عربستان است و اغلب
     * یک روز با تقویم رسمی ایران اختلاف دارد (برای نمونه ۱۳ رجب ۱۴۴۸ در ایران ۲ دی ۱۴۰۵ است نه ۱ دی).
     */
    private data class OfficialHijriMonthStart(
        val shamsiYear: Int,
        val shamsiMonth: Int,
        val shamsiDay: Int,
        val hijriYear: Int,
        val hijriMonthZeroBased: Int // 0 = محرم .. 11 = ذی‌الحجه
    ) {
        val ordinalDay: Int = shamsiDayOrdinal(shamsiYear, shamsiMonth, shamsiDay)
    }

    private val officialHijriAnchors: List<OfficialHijriMonthStart> = listOf(
        // سال ۱۴۰۴ شمسی (۱۴۴۶ و ۱۴۴۷ قمری)
        OfficialHijriMonthStart(1404, 1, 11, 1446, 9),   // ۱ شوال ۱۴۴۶
        OfficialHijriMonthStart(1404, 2, 9, 1446, 10),   // ۱ ذی‌القعده ۱۴۴۶
        OfficialHijriMonthStart(1404, 3, 7, 1446, 11),   // ۱ ذی‌الحجه ۱۴۴۶
        OfficialHijriMonthStart(1404, 4, 6, 1447, 0),    // ۱ محرم ۱۴۴۷
        OfficialHijriMonthStart(1404, 5, 4, 1447, 1),    // ۱ صفر ۱۴۴۷
        OfficialHijriMonthStart(1404, 6, 3, 1447, 2),    // ۱ ربیع‌الاول ۱۴۴۷
        OfficialHijriMonthStart(1404, 7, 2, 1447, 3),    // ۱ ربیع‌الثانی ۱۴۴۷
        OfficialHijriMonthStart(1404, 8, 2, 1447, 4),    // ۱ جمادی‌الاول ۱۴۴۷
        OfficialHijriMonthStart(1404, 9, 1, 1447, 5),    // ۱ جمادی‌الثانی ۱۴۴۷
        OfficialHijriMonthStart(1404, 10, 1, 1447, 6),   // ۱ رجب ۱۴۴۷
        OfficialHijriMonthStart(1404, 11, 1, 1447, 7),   // ۱ شعبان ۱۴۴۷
        OfficialHijriMonthStart(1404, 11, 30, 1447, 8),  // ۱ رمضان ۱۴۴۷
        // سال ۱۴۰۵ شمسی (۱۴۴۷ و ۱۴۴۸ قمری)
        OfficialHijriMonthStart(1405, 1, 1, 1447, 9),    // ۱ شوال ۱۴۴۷
        OfficialHijriMonthStart(1405, 1, 30, 1447, 10),  // ۱ ذی‌القعده ۱۴۴۷
        OfficialHijriMonthStart(1405, 2, 28, 1447, 11),  // ۱ ذی‌الحجه ۱۴۴۷
        OfficialHijriMonthStart(1405, 3, 26, 1448, 0),   // ۱ محرم ۱۴۴۸
        OfficialHijriMonthStart(1405, 4, 25, 1448, 1),   // ۱ صفر ۱۴۴۸
        OfficialHijriMonthStart(1405, 5, 23, 1448, 2),   // ۱ ربیع‌الاول ۱۴۴۸
        OfficialHijriMonthStart(1405, 6, 22, 1448, 3),   // ۱ ربیع‌الثانی ۱۴۴۸
        OfficialHijriMonthStart(1405, 7, 21, 1448, 4),   // ۱ جمادی‌الاول ۱۴۴۸
        OfficialHijriMonthStart(1405, 8, 20, 1448, 5),   // ۱ جمادی‌الثانی ۱۴۴۸
        OfficialHijriMonthStart(1405, 9, 20, 1448, 6),   // ۱ رجب ۱۴۴۸ (۲ دی = ۱۳ رجب)
        OfficialHijriMonthStart(1405, 10, 20, 1448, 7),  // ۱ شعبان ۱۴۴۸
        OfficialHijriMonthStart(1405, 11, 19, 1448, 8),  // ۱ رمضان ۱۴۴۸
        OfficialHijriMonthStart(1405, 12, 19, 1448, 9),  // ۱ شوال ۱۴۴۸
        // سال ۱۴۰۶ شمسی (۱۴۴۸ و ۱۴۴۹ قمری)
        OfficialHijriMonthStart(1406, 1, 19, 1448, 10),  // ۱ ذی‌القعده ۱۴۴۸
        OfficialHijriMonthStart(1406, 2, 18, 1448, 11),  // ۱ ذی‌الحجه ۱۴۴۸
        OfficialHijriMonthStart(1406, 3, 16, 1449, 0),   // ۱ محرم ۱۴۴۹
        OfficialHijriMonthStart(1406, 4, 15, 1449, 1),   // ۱ صفر ۱۴۴۹
        OfficialHijriMonthStart(1406, 5, 13, 1449, 2),   // ۱ ربیع‌الاول ۱۴۴۹
        OfficialHijriMonthStart(1406, 6, 12, 1449, 3),   // ۱ ربیع‌الثانی ۱۴۴۹
        OfficialHijriMonthStart(1406, 7, 10, 1449, 4),   // ۱ جمادی‌الاول ۱۴۴۹
        OfficialHijriMonthStart(1406, 8, 9, 1449, 5),    // ۱ جمادی‌الثانی ۱۴۴۹
        OfficialHijriMonthStart(1406, 9, 9, 1449, 6),    // ۱ رجب ۱۴۴۹
        OfficialHijriMonthStart(1406, 10, 9, 1449, 7),   // ۱ شعبان ۱۴۴۹
        OfficialHijriMonthStart(1406, 11, 8, 1449, 8),   // ۱ رمضان ۱۴۴۹
        OfficialHijriMonthStart(1406, 12, 8, 1449, 9)    // ۱ شوال ۱۴۴۹
    )

    private val OFFICIAL_END_ORDINAL: Int = shamsiDayOrdinal(1406, 12, 29)

    private fun shamsiDayOrdinal(year: Int, monthOneBased: Int, day: Int): Int {
        // سال‌های ۱۴۰۴، ۱۴۰۵ و ۱۴۰۶ همگی عادی (۳۶۵ روزه) هستند
        var total = (year - 1404) * 365
        for (m in 1 until monthOneBased) {
            total += when {
                m <= 6 -> 31
                m <= 11 -> 30
                else -> 29
            }
        }
        return total + (day - 1)
    }

    private data class ResolvedHijriDate(
        val year: Int,
        val monthZeroBased: Int,
        val day: Int,
        val monthLengthDays: Int
    )

    private fun resolveHijriDate(
        shamsiCal: Calendar,
        shamsiYear: Int,
        shamsiMonthOneBased: Int,
        shamsiDay: Int
    ): ResolvedHijriDate {
        // ۱۰ روز اول فروردین ۱۴۰۴ (رمضان ۱۴۴۶ دارای ۲۹ روز بوده است)
        if (shamsiYear == 1404 && shamsiMonthOneBased == 1 && shamsiDay in 1..10) {
            return ResolvedHijriDate(year = 1446, monthZeroBased = 8, day = 19 + shamsiDay, monthLengthDays = 29)
        }

        if (shamsiYear in 1404..1406) {
            val targetOrd = shamsiDayOrdinal(shamsiYear, shamsiMonthOneBased, shamsiDay)
            if (targetOrd <= OFFICIAL_END_ORDINAL) {
                var matchedIdx = -1
                for (i in officialHijriAnchors.indices) {
                    if (officialHijriAnchors[i].ordinalDay <= targetOrd) {
                        matchedIdx = i
                    } else {
                        break
                    }
                }
                if (matchedIdx >= 0) {
                    val anchor = officialHijriAnchors[matchedIdx]
                    val monthLen = if (matchedIdx + 1 < officialHijriAnchors.size) {
                        officialHijriAnchors[matchedIdx + 1].ordinalDay - anchor.ordinalDay
                    } else {
                        29 // شوال ۱۴۴۹ حداقل ۲۹ روز دارد و تنها ۲۲ روز آن داخل سال ۱۴۰۶ است
                    }
                    return ResolvedHijriDate(
                        year = anchor.hijriYear,
                        monthZeroBased = anchor.hijriMonthZeroBased,
                        day = (targetOrd - anchor.ordinalDay) + 1,
                        monthLengthDays = monthLen
                    )
                }
            }
        }

        // پشتیبان برای سال‌های خارج از جدول رسمی (۱۴۰۳ و قبل یا ۱۴۰۷ و بعد)
        val hijriCal = Calendar.getInstance(TEHRAN_TZ, ULocale("fa_IR@calendar=islamic-umalqura")).apply {
            timeInMillis = shamsiCal.timeInMillis
        }
        return ResolvedHijriDate(
            year = hijriCal.get(Calendar.YEAR),
            monthZeroBased = hijriCal.get(Calendar.MONTH),
            day = hijriCal.get(Calendar.DAY_OF_MONTH),
            monthLengthDays = hijriCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        )
    }

    fun getDayMeta(shamsiYear: Int, shamsiMonthOneBased: Int, shamsiDay: Int): PersianDayCalendarMeta {
        val shamsiCal = Calendar.getInstance(TEHRAN_TZ, ULocale("fa_IR@calendar=persian")).apply {
            clear()
            set(Calendar.YEAR, shamsiYear)
            set(Calendar.MONTH, shamsiMonthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, shamsiDay)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        val isFriday = shamsiCal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

        val hijri = resolveHijriDate(shamsiCal, shamsiYear, shamsiMonthOneBased, shamsiDay)
        val hMonth = hijri.monthZeroBased
        val hDay = hijri.day
        val hYear = hijri.year
        val safarLastDay = if (hMonth == 1) hijri.monthLengthDays else 29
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
                safarLastDay -> "شهادت امام رضا (ع)"
                else -> null
            }
            2 -> when (hDay) { // ربیع‌الاول
                8 -> "شهادت امام حسن عسکری (ع)"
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
