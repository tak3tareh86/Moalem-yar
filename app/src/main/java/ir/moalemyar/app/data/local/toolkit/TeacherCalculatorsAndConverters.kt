package ir.moalemyar.app.data.local.toolkit

import ir.moalemyar.app.ui.theme.daysBetweenPersianDates
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * توابع قطعی و دقیق محاسبات معلم، ماشین‌حساب آموزشی، تبدیل واحدهای کتب درسی و تبدیل عدد به حروف فارسی.
 * ۱۰۰٪ آفلاین، بدون هوش مصنوعی و با محاسبات ریاضی دقیق.
 */
object TeacherCalculatorsAndConverters {

    // ==========================================
    // ۱. تبدیل عدد به حروف فارسی (Number to Persian Words)
    // ==========================================

    private val ONES = arrayOf(
        "", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه",
        "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده"
    )

    private val TENS = arrayOf(
        "", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود"
    )

    private val HUNDREDS = arrayOf(
        "", "یکصد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد"
    )

    private val SCALES = arrayOf(
        "", "هزار", "میلیون", "میلیارد", "تریلیون"
    )

    fun numberToPersianWords(number: Long): String {
        if (number == 0L) return "صفر"
        if (number < 0L) return "منفی " + numberToPersianWords(abs(number))

        val parts = mutableListOf<String>()
        var n = number
        var scaleIdx = 0

        while (n > 0L && scaleIdx < SCALES.size) {
            val chunk = (n % 1000L).toInt()
            if (chunk > 0) {
                val chunkWords = convertChunk(chunk)
                val scale = SCALES[scaleIdx]
                val full = if (scale.isBlank()) chunkWords else "$chunkWords $scale"
                parts.add(0, full)
            }
            n /= 1000L
            scaleIdx++
        }

        return parts.joinToString(" و ")
    }

    private fun convertChunk(num: Int): String {
        val h = num / 100
        val rem = num % 100
        val t = rem / 10
        val o = rem % 10

        val words = mutableListOf<String>()
        if (h > 0) words.add(HUNDREDS[h])

        if (rem in 1..19) {
            words.add(ONES[rem])
        } else if (rem >= 20) {
            if (t > 0) words.add(TENS[t])
            if (o > 0) words.add(ONES[o])
        }

        return words.joinToString(" و ")
    }

    fun numberToPersianCurrency(amountToman: Long): String =
        "${numberToPersianWords(amountToman)} تومان"

    // ==========================================
    // ۲. محاسبات کسرها (Fractions Math)
    // ==========================================

    data class Fraction(val num: Long, val den: Long) {
        init {
            require(den != 0L) { "مخرج کسر نمی‌تواند صفر باشد." }
        }

        fun simplify(): Fraction {
            val g = gcd(abs(num), abs(den))
            val sign = if (den < 0) -1L else 1L
            return Fraction((num / g) * sign, (den / g) * sign)
        }

        operator fun plus(other: Fraction): Fraction {
            val commonDen = this.den * other.den
            val newNum = this.num * other.den + other.num * this.den
            return Fraction(newNum, commonDen).simplify()
        }

        operator fun minus(other: Fraction): Fraction {
            val commonDen = this.den * other.den
            val newNum = this.num * other.den - other.num * this.den
            return Fraction(newNum, commonDen).simplify()
        }

        operator fun times(other: Fraction): Fraction =
            Fraction(this.num * other.num, this.den * other.den).simplify()

        operator fun div(other: Fraction): Fraction {
            require(other.num != 0L) { "تقسیم بر کسر صفر مجاز نیست." }
            return Fraction(this.num * other.den, this.den * other.num).simplify()
        }

        fun toMixedString(): String {
            val s = simplify()
            val whole = s.num / s.den
            val rem = abs(s.num % s.den)
            return when {
                rem == 0L -> whole.toString().toPersianDigits()
                whole == 0L -> "${s.num.toPersianDigits()}/${s.den.toPersianDigits()}"
                else -> "${whole.toPersianDigits()} و ${rem.toPersianDigits()}/${s.den.toPersianDigits()}"
            }
        }

        companion object {
            private fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
        }
    }

    // ==========================================
    // ۳. محاسبات هندسه (محیط و مساحت اشکال پایه)
    // ==========================================

    data class GeometryResult(
        val shapeName: String,
        val perimeter: Double,
        val area: Double,
        val formulaPerimeter: String,
        val formulaArea: String
    )

    fun calculateSquare(side: Double): GeometryResult =
        GeometryResult(
            shapeName = "مربع",
            perimeter = side * 4.0,
            area = side * side,
            formulaPerimeter = "ضلع × ۴",
            formulaArea = "یک ضلع × خودش"
        )

    fun calculateRectangle(length: Double, width: Double): GeometryResult =
        GeometryResult(
            shapeName = "مستطیل",
            perimeter = 2.0 * (length + width),
            area = length * width,
            formulaPerimeter = "(طول + عرض) × ۲",
            formulaArea = "طول × عرض"
        )

    fun calculateTriangle(base: Double, height: Double, sideA: Double = base, sideB: Double = base): GeometryResult =
        GeometryResult(
            shapeName = "مثلث",
            perimeter = base + sideA + sideB,
            area = (base * height) / 2.0,
            formulaPerimeter = "مجموع سه ضلع",
            formulaArea = "(قاعده × ارتفاع) ÷ ۲"
        )

    fun calculateCircle(radius: Double): GeometryResult {
        val p = 2.0 * 3.14 * radius
        val a = 3.14 * radius * radius
        return GeometryResult(
            shapeName = "دایره",
            perimeter = p,
            area = a,
            formulaPerimeter = "قطر × ۳٫۱۴",
            formulaArea = "شعاع × شعاع × ۳٫۱۴"
        )
    }

    fun calculateParallelogram(base: Double, side: Double, height: Double): GeometryResult =
        GeometryResult(
            shapeName = "متوازی‌الأضلاع",
            perimeter = 2.0 * (base + side),
            area = base * height,
            formulaPerimeter = "(قاعده + ساق) × ۲",
            formulaArea = "قاعده × ارتفاع"
        )

    fun calculateRhombus(side: Double, diag1: Double, diag2: Double): GeometryResult =
        GeometryResult(
            shapeName = "لوزی",
            perimeter = side * 4.0,
            area = (diag1 * diag2) / 2.0,
            formulaPerimeter = "یک ضلع × ۴",
            formulaArea = "(قطر بزرگ × قطر کوچک) ÷ ۲"
        )

    fun calculateTrapezoid(base1: Double, base2: Double, side1: Double, side2: Double, height: Double): GeometryResult =
        GeometryResult(
            shapeName = "ذوزنقه",
            perimeter = base1 + base2 + side1 + side2,
            area = ((base1 + base2) * height) / 2.0,
            formulaPerimeter = "مجموع چهار ضلع",
            formulaArea = "((مجموع دو قاعده) × ارتفاع) ÷ ۲"
        )

    // ==========================================
    // ۴. محاسبات زمان و تاریخ شمسی
    // ==========================================

    data class TimeDifferenceResult(
        val hours: Int,
        val minutes: Int,
        val totalMinutes: Int,
        val formatted: String
    )

    fun timeDifference(startHHmm: String, endHHmm: String): TimeDifferenceResult {
        val sMin = parseTimeToMinutes(startHHmm)
        val eMin = parseTimeToMinutes(endHHmm)
        val diff = if (eMin >= sMin) eMin - sMin else (1440 - sMin) + eMin
        val h = diff / 60
        val m = diff % 60
        val text = when {
            h > 0 && m > 0 -> "${h.toPersianDigits()} ساعت و ${m.toPersianDigits()} دقیقه"
            h > 0 -> "${h.toPersianDigits()} ساعت"
            else -> "${m.toPersianDigits()} دقیقه"
        }
        return TimeDifferenceResult(h, m, diff, text)
    }

    fun addMinutesToTime(startHHmm: String, addedMinutes: Int): String {
        val base = parseTimeToMinutes(startHHmm)
        val total = (base + addedMinutes) % 1440
        val pos = if (total < 0) total + 1440 else total
        val h = pos / 60
        val m = pos % 60
        return "%02d:%02d".format(h, m)
    }

    fun daysBetweenJalali(date1Shamsi: String, date2Shamsi: String): Int? =
        daysBetweenPersianDates(date1Shamsi, date2Shamsi)

    private fun parseTimeToMinutes(timeStr: String): Int {
        val clean = timeStr.toAsciiDigits().trim()
        val parts = clean.split(':', '：')
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return (h * 60 + m).coerceIn(0, 1439)
    }

    // ==========================================
    // ۵. تبدیل واحدهای کتب درسی ابتدایی
    // ==========================================

    enum class UnitCategory(val label: String) {
        LENGTH("طول"),
        WEIGHT("وزن و جرم"),
        VOLUME("حجم و گنجایش"),
        AREA("مساحت"),
        TEMPERATURE("دما")
    }

    fun convertLength(value: Double, fromUnit: String, toUnit: String): Double {
        val inMeters = when (fromUnit) {
            "میلی‌متر" -> value / 1000.0
            "سانتی‌متر" -> value / 100.0
            "دسی‌متر" -> value / 10.0
            "متر" -> value
            "کیلومتر" -> value * 1000.0
            "اینچ" -> value * 0.0254
            "فوت" -> value * 0.3048
            else -> value
        }
        return when (toUnit) {
            "میلی‌متر" -> inMeters * 1000.0
            "سانتی‌متر" -> inMeters * 100.0
            "دسی‌متر" -> inMeters * 10.0
            "متر" -> inMeters
            "کیلومتر" -> inMeters / 1000.0
            "اینچ" -> inMeters / 0.0254
            "فوت" -> inMeters / 0.3048
            else -> inMeters
        }
    }

    fun convertWeight(value: Double, fromUnit: String, toUnit: String): Double {
        val inGrams = when (fromUnit) {
            "میلی‌گرم" -> value / 1000.0
            "گرم" -> value
            "کیلوگرم" -> value * 1000.0
            "تن" -> value * 1000000.0
            "مثقال" -> value * 4.608
            "من تبریز" -> value * 3000.0
            else -> value
        }
        return when (toUnit) {
            "میلی‌گرم" -> inGrams * 1000.0
            "گرم" -> inGrams
            "کیلوگرم" -> inGrams / 1000.0
            "تن" -> inGrams / 1000000.0
            "مثقال" -> inGrams / 4.608
            "من تبریز" -> inGrams / 3000.0
            else -> inGrams
        }
    }

    fun convertVolume(value: Double, fromUnit: String, toUnit: String): Double {
        val inMl = when (fromUnit) {
            "سی‌سی / میلی‌لیتر" -> value
            "لیتر" -> value * 1000.0
            "متر مکعب" -> value * 1000000.0
            "لیوان معمولی" -> value * 250.0
            else -> value
        }
        return when (toUnit) {
            "سی‌سی / میلی‌لیتر" -> inMl
            "لیتر" -> inMl / 1000.0
            "متر مکعب" -> inMl / 1000000.0
            "لیوان معمولی" -> inMl / 250.0
            else -> inMl
        }
    }

    fun convertArea(value: Double, fromUnit: String, toUnit: String): Double {
        val inSqMeters = when (fromUnit) {
            "سانتی‌متر مربع" -> value / 10000.0
            "متر مربع" -> value
            "هکتار" -> value * 10000.0
            "کیلومتر مربع" -> value * 1000000.0
            else -> value
        }
        return when (toUnit) {
            "سانتی‌متر مربع" -> inSqMeters * 10000.0
            "متر مربع" -> inSqMeters
            "هکتار" -> inSqMeters / 10000.0
            "کیلومتر مربع" -> inSqMeters / 1000000.0
            else -> inSqMeters
        }
    }

    fun convertTemperature(value: Double, fromUnit: String, toUnit: String): Double {
        val inCelsius = when (fromUnit) {
            "سلسیوس (سانتی‌گراد)" -> value
            "فارنهایت" -> (value - 32.0) * 5.0 / 9.0
            else -> value
        }
        return when (toUnit) {
            "سلسیوس (سانتی‌گراد)" -> inCelsius
            "فارنهایت" -> (inCelsius * 9.0 / 5.0) + 32.0
            else -> inCelsius
        }
    }

    // ==========================================
    // ۶. محاسبه میانگین و معدل وزنی
    // ==========================================

    data class WeightedScoreResult(
        val weightedAverage: Double,
        val totalWeights: Double,
        val percentage: Double,
        val descriptiveLevel: String
    )

    fun calculateWeightedAverage(scoresWithWeights: List<Pair<Double, Double>>): WeightedScoreResult {
        if (scoresWithWeights.isEmpty()) {
            return WeightedScoreResult(0.0, 0.0, 0.0, "نامشخص")
        }
        val sumWeighted = scoresWithWeights.sumOf { it.first * it.second }
        val sumWeight = scoresWithWeights.sumOf { it.second }.coerceAtLeast(0.001)
        val avg = sumWeighted / sumWeight
        val percent = (avg / 20.0 * 100.0).coerceIn(0.0, 100.0)

        val desc = when {
            avg >= 17.0 -> "خیلی خوب"
            avg >= 14.0 -> "خوب"
            avg >= 10.0 -> "قابل قبول"
            else -> "نیاز به تلاش و آموزش بیشتر"
        }
        return WeightedScoreResult(avg, sumWeight, percent, desc)
    }
}
