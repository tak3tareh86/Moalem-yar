package ir.moalemyar.app.data.local

import android.content.Context
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlin.math.abs
import kotlin.random.Random

/**
 * موتورهای قطعی تولید تمرین ریاضی (بدون هوش مصنوعی) و کنترل کیفیت پیش از چاپ/خروجی PDF.
 */
object StudioGeneratorsAndValidation {

    /**
     * تولیدگر قانون‌محور و شفاف تمرین‌های ریاضی ابتدایی در ۱۸ شاخه بدون تولید مسائل نامعتبر.
     */
    fun generateMathBlocks(config: MathGeneratorConfig): List<StudioBlock> {
        val safeCount = config.count.coerceIn(1, 30)
        val rawMin = minOf(config.minValue, config.maxValue).coerceAtLeast(0)
        val rawMax = maxOf(config.minValue, config.maxValue).coerceAtLeast(rawMin + 1)
        val denomMax = config.denominatorMax.coerceIn(2, 12)
        val opsCount = config.operandsCount.coerceIn(2, 4)
        val rng = Random(config.seed)

        val blocks = mutableListOf<StudioBlock>()
        val seenPrompts = mutableSetOf<String>()

        var attempts = 0
        while (blocks.size < safeCount && attempts < safeCount * 15) {
            attempts++
            val idx = blocks.size + 1
            val generated = generateSingleMathBlock(
                idx = idx,
                type = config.exerciseType,
                minVal = rawMin,
                maxVal = rawMax,
                operandsCount = opsCount,
                allowRemainder = config.allowRemainder,
                allowNegative = config.allowNegative,
                denomMax = denomMax,
                includeDiagram = config.includeVectorDiagram,
                rng = rng
            )
            if (seenPrompts.add(generated.text) || attempts > safeCount * 8) {
                blocks += generated
            }
        }
        return blocks
    }

    private fun nextIntRange(rng: Random, minV: Int, maxV: Int): Int {
        val lo = minOf(minV, maxV)
        val hi = maxOf(minV, maxV)
        return if (lo == hi) lo else rng.nextInt(lo, hi + 1)
    }

    private fun generateSingleMathBlock(
        idx: Int,
        type: MathExerciseType,
        minVal: Int,
        maxVal: Int,
        operandsCount: Int,
        allowRemainder: Boolean,
        allowNegative: Boolean,
        denomMax: Int,
        includeDiagram: Boolean,
        rng: Random
    ): StudioBlock {
        val id = "math_${type.code}_${idx}_${rng.nextInt(10000, 99999)}"
        val fmtLtrMath = StudioBlockFormat(
            fontSizeSp = 12f,
            bold = false,
            align = StudioTextAlign.RIGHT,
            direction = StudioTextDirection.RTL
        )

        return when (type) {
            MathExerciseType.ADDITION -> {
                val nums = List(operandsCount) { nextIntRange(rng, minVal, maxVal) }
                val expr = nums.joinToString(" + ") { it.toPersianDigits() }
                val sum = nums.sum()
                StudioBlock(
                    id = id,
                    type = StudioBlockType.MATH_EXPRESSION,
                    text = "حاصل جمع را به دست آورید:   \u2066$expr = ......\u2069",
                    answerKey = sum.toPersianDigits(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.SUBTRACTION -> {
                var a = nextIntRange(rng, minVal, maxVal)
                var b = nextIntRange(rng, minVal, maxVal)
                if (!allowNegative && a < b) {
                    val tmp = a; a = b; b = tmp
                }
                val diff = a - b
                StudioBlock(
                    id = id,
                    type = StudioBlockType.MATH_EXPRESSION,
                    text = "حاصل تفریق را بنویسید:   \u2066${a.toPersianDigits()} − ${b.toPersianDigits()} = ......\u2069",
                    answerKey = diff.toPersianDigits(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.MULTIPLICATION -> {
                val hi = maxVal.coerceIn(2, 99)
                val lo = minVal.coerceIn(1, hi)
                val a = nextIntRange(rng, lo, hi)
                val b = nextIntRange(rng, lo, hi)
                val prod = a * b
                StudioBlock(
                    id = id,
                    type = StudioBlockType.MATH_EXPRESSION,
                    text = "حاصل ضرب را حساب کنید:   \u2066${a.toPersianDigits()} × ${b.toPersianDigits()} = ......\u2069",
                    answerKey = prod.toPersianDigits(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.DIVISION -> {
                val divisor = nextIntRange(rng, maxOf(2, minVal.coerceAtMost(9)), maxOf(3, minOf(12, maxVal)))
                val quotient = nextIntRange(rng, 1, maxOf(2, (maxVal / divisor).coerceAtLeast(2).coerceAtMost(25)))
                val rem = if (allowRemainder) nextIntRange(rng, 0, divisor - 1) else 0
                val dividend = divisor * quotient + rem
                val ans = if (rem == 0) {
                    "خارج‌قسمت: ${quotient.toPersianDigits()}"
                } else {
                    "خارج‌قسمت: ${quotient.toPersianDigits()}  |  باقی‌مانده: ${rem.toPersianDigits()}"
                }
                StudioBlock(
                    id = id,
                    type = StudioBlockType.MATH_EXPRESSION,
                    text = "تقسیم را انجام دهید:   \u2066${dividend.toPersianDigits()} ÷ ${divisor.toPersianDigits()} = ......\u2069",
                    answerKey = ans,
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.PLACE_VALUE -> {
                val lo = maxOf(10, minVal).coerceAtMost(maxOf(99, maxVal))
                val hi = maxOf(lo + 1, minOf(9999, maxVal.coerceAtLeast(99)))
                val n = nextIntRange(rng, lo, hi)
                val hundreds = (n / 100) % 10
                val tens = (n / 10) % 10
                val ones = n % 10
                val thousands = n / 1000
                val ans = buildList {
                    if (thousands > 0) add("${thousands.toPersianDigits()} هزارگان")
                    if (hundreds > 0 || thousands > 0) add("${hundreds.toPersianDigits()} صدگان")
                    add("${tens.toPersianDigits()} ده‌گان")
                    add("${ones.toPersianDigits()} یکان")
                }.joinToString(" + ")
                StudioBlock(
                    id = id,
                    type = StudioBlockType.SHORT_ANSWER,
                    text = "عدد ${n.toPersianDigits()} را بر اساس ارزش مکانی (گسترده) بنویسید:",
                    answerKey = ans,
                    numberGridRows = if (includeDiagram) 2 else 0,
                    numberGridCols = if (includeDiagram) if (n >= 1000) 4 else 3 else 0,
                    numberGridValues = if (includeDiagram) {
                        if (n >= 1000) listOf("هزارگان", "صدگان", "ده‌گان", "یکان", "", "", "", "")
                        else listOf("صدگان", "ده‌گان", "یکان", "", "", "")
                    } else emptyList(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.COMPARISON -> {
                val a = nextIntRange(rng, minVal, maxVal)
                val b = nextIntRange(rng, minVal, maxVal)
                val symbol = when {
                    a > b -> ">"
                    a < b -> "<"
                    else -> "="
                }
                StudioBlock(
                    id = id,
                    type = StudioBlockType.FILL_IN_BLANK,
                    text = "بین دو عدد علامت مناسب (< ، > ، =) بگذارید:   \u2066${a.toPersianDigits()}  ⬜  ${b.toPersianDigits()}\u2069",
                    answerKey = "${a.toPersianDigits()} $symbol ${b.toPersianDigits()}",
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.ORDERING -> {
                val list = List(4) { nextIntRange(rng, minVal, maxVal) }
                val ascending = idx % 2 == 1
                val sorted = if (ascending) list.sorted() else list.sortedDescending()
                val dirLabel = if (ascending) "کوچک به بزرگ" else "بزرگ به کوچک"
                StudioBlock(
                    id = id,
                    type = StudioBlockType.SHORT_ANSWER,
                    text = "عددهای زیر را از $dirLabel مرتب کنید:  ${list.joinToString(" ، ") { it.toPersianDigits() }}",
                    answerKey = sorted.joinToString(" ، ") { it.toPersianDigits() },
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.FRACTIONS -> {
                val den = nextIntRange(rng, 2, denomMax)
                val num1 = nextIntRange(rng, 1, den - 1)
                val isAddition = idx % 2 == 0 && (den - num1) >= 1
                val num2 = if (isAddition) nextIntRange(rng, 1, den - num1) else 0
                val text = if (isAddition) {
                    "حاصل جمع دو کسر با مخرج برابر را بنویسید:   ${num1.toPersianDigits()}/${den.toPersianDigits()} + ${num2.toPersianDigits()}/${den.toPersianDigits()} = ......"
                } else {
                    "چه کسری از شکل زیر رنگ شده است؟ (کل شکل به ${den.toPersianDigits()} قسمت مساوی تقسیم شده است)"
                }
                val ans = if (isAddition) {
                    "${(num1 + num2).toPersianDigits()}/${den.toPersianDigits()}"
                } else {
                    "${num1.toPersianDigits()}/${den.toPersianDigits()}"
                }
                StudioBlock(
                    id = id,
                    type = StudioBlockType.MATH_EXPRESSION,
                    text = text,
                    answerKey = ans,
                    shapeKind = if (includeDiagram) "fraction_bar" else "",
                    shapeParam1 = if (isAddition) "$num1+$num2" else num1.toString(),
                    shapeParam2 = den.toString(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.GEOMETRY -> {
                val shapes = listOf("rectangle", "square", "triangle")
                val chosen = shapes[idx % shapes.size]
                when (chosen) {
                    "square" -> {
                        val side = nextIntRange(rng, 3, 15)
                        StudioBlock(
                            id = id,
                            type = StudioBlockType.SHORT_ANSWER,
                            text = "محیط و مساحت مربعی به ضلع ${side.toPersianDigits()} سانتی‌متر را حساب کنید.",
                            answerKey = "محیط = ${(side * 4).toPersianDigits()} سانتی‌متر | مساحت = ${(side * side).toPersianDigits()} سانتی‌متر مربع",
                            shapeKind = if (includeDiagram) "square" else "",
                            shapeParam1 = side.toString(),
                            writingLines = 2,
                            format = fmtLtrMath
                        )
                    }
                    "triangle" -> {
                        val a = nextIntRange(rng, 4, 14)
                        val b = nextIntRange(rng, 4, 14)
                        val c = nextIntRange(rng, abs(a - b) + 1, a + b - 1)
                        StudioBlock(
                            id = id,
                            type = StudioBlockType.SHORT_ANSWER,
                            text = "محیط مثلثی با اضلاع ${a.toPersianDigits()}، ${b.toPersianDigits()} و ${c.toPersianDigits()} سانتی‌متر چند سانتی‌متر است؟",
                            answerKey = "${(a + b + c).toPersianDigits()} سانتی‌متر",
                            shapeKind = if (includeDiagram) "triangle" else "",
                            shapeParam1 = "$a,$b,$c",
                            writingLines = 2,
                            format = fmtLtrMath
                        )
                    }
                    else -> {
                        val w = nextIntRange(rng, 4, 18)
                        val h = nextIntRange(rng, 2, w - 1)
                        StudioBlock(
                            id = id,
                            type = StudioBlockType.SHORT_ANSWER,
                            text = "محیط و مساحت مستطیلی به طول ${w.toPersianDigits()} و عرض ${h.toPersianDigits()} سانتی‌متر را بنویسید.",
                            answerKey = "محیط = ${(2 * (w + h)).toPersianDigits()} | مساحت = ${(w * h).toPersianDigits()}",
                            shapeKind = if (includeDiagram) "rectangle" else "",
                            shapeParam1 = w.toString(),
                            shapeParam2 = h.toString(),
                            writingLines = 2,
                            format = fmtLtrMath
                        )
                    }
                }
            }

            MathExerciseType.MEASUREMENT -> {
                val variant = idx % 3
                when (variant) {
                    0 -> {
                        val m = nextIntRange(rng, 2, 15)
                        StudioBlock(
                            id = id,
                            type = StudioBlockType.FILL_IN_BLANK,
                            text = "تبدیل واحد طول:  ${m.toPersianDigits()} متر برابر است با ...... سانتی‌متر.",
                            answerKey = "${(m * 100).toPersianDigits()} سانتی‌متر",
                            writingLines = 1,
                            format = fmtLtrMath
                        )
                    }
                    1 -> {
                        val kg = nextIntRange(rng, 1, 9)
                        val g = nextIntRange(rng, 1, 9) * 100
                        StudioBlock(
                            id = id,
                            type = StudioBlockType.FILL_IN_BLANK,
                            text = "تبدیل جرم:  ${kg.toPersianDigits()} کیلوگرم و ${g.toPersianDigits()} گرم جمعاً چند گرم است؟",
                            answerKey = "${(kg * 1000 + g).toPersianDigits()} گرم",
                            writingLines = 1,
                            format = fmtLtrMath
                        )
                    }
                    else -> {
                        val cm = nextIntRange(rng, 12, 95)
                        StudioBlock(
                            id = id,
                            type = StudioBlockType.FILL_IN_BLANK,
                            text = "تبدیل میلی‌متر:  ${cm.toPersianDigits()} سانتی‌متر چند میلی‌متر است؟",
                            answerKey = "${(cm * 10).toPersianDigits()} میلی‌متر",
                            writingLines = 1,
                            format = fmtLtrMath
                        )
                    }
                }
            }

            MathExerciseType.TIME -> {
                val h = nextIntRange(rng, 7, 11)
                val m = listOf(0, 15, 30, 45)[rng.nextInt(4)]
                val addMins = listOf(15, 30, 45, 60)[rng.nextInt(4)]
                val totalM = h * 60 + m + addMins
                val endH = totalM / 60
                val endM = totalM % 60
                val startStr = "%02d:%02d".format(h, m).toPersianDigits()
                val endStr = "%02d:%02d".format(endH, endM).toPersianDigits()
                StudioBlock(
                    id = id,
                    type = StudioBlockType.SHORT_ANSWER,
                    text = "ساعت از $startStr شروع شده و ${addMins.toPersianDigits()} دقیقه می‌گذرد. ساعت جدید چند است؟",
                    answerKey = endStr,
                    shapeKind = if (includeDiagram) "clock" else "",
                    shapeParam1 = h.toString(),
                    shapeParam2 = m.toString(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.MONEY -> {
                val unitPrice = nextIntRange(rng, 2, 15) * 1000
                val qty = nextIntRange(rng, 2, 5)
                val total = unitPrice * qty
                val paid = ((total / 10000) + 1) * 10000
                val change = paid - total
                StudioBlock(
                    id = id,
                    type = StudioBlockType.SHORT_ANSWER,
                    text = "قیمت هر دفتر ${unitPrice.toPersianDigits()} تومان است. برای خرید ${qty.toPersianDigits()} دفتر با یک اسکناس ${paid.toPersianDigits()} تومانی چقدر پول پس می‌گیریم؟",
                    answerKey = "${change.toPersianDigits()} تومان",
                    writingLines = 2,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.WORD_PROBLEMS -> {
                val a = nextIntRange(rng, maxOf(10, minVal), maxOf(25, maxVal.coerceAtMost(200)))
                val b = nextIntRange(rng, 4, maxOf(8, a / 2))
                if (idx % 2 == 1) {
                    StudioBlock(
                        id = id,
                        type = StudioBlockType.LONG_ANSWER,
                        text = "در کتابخانه کلاس ${a.toPersianDigits()} کتاب داستان و ${b.toPersianDigits()} کتاب علمی وجود دارد. جمع کل کتاب‌های کتابخانه کلاس چند جلد است؟",
                        answerKey = "${(a + b).toPersianDigits()} جلد کتاب",
                        writingLines = 2,
                        format = fmtLtrMath
                    )
                } else {
                    StudioBlock(
                        id = id,
                        type = StudioBlockType.LONG_ANSWER,
                        text = "امین ${a.toPersianDigits()} مهره داشت و ${b.toPersianDigits()} مهره به دوستش هدیه داد. اکنون چند مهره برای امین باقی مانده است؟",
                        answerKey = "${(a - b).toPersianDigits()} مهره",
                        writingLines = 2,
                        format = fmtLtrMath
                    )
                }
            }

            MathExerciseType.PATTERNS -> {
                val step = nextIntRange(rng, 2, 9)
                val start = nextIntRange(rng, minVal.coerceAtMost(30), maxOf(minVal + 5, minOf(40, maxVal)))
                val seq = List(4) { start + it * step }
                val next1 = start + 4 * step
                val next2 = start + 5 * step
                StudioBlock(
                    id = id,
                    type = StudioBlockType.FILL_IN_BLANK,
                    text = "الگوی زیر را کشف کنید و دو عدد بعدی را بنویسید:  ${seq.joinToString(" ، ") { it.toPersianDigits() }} ، ...... ، ......",
                    answerKey = "${next1.toPersianDigits()} ، ${next2.toPersianDigits()} (هر مرحله +${step.toPersianDigits()})",
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.REASONING -> {
                val a = nextIntRange(rng, 4, 20)
                val b = nextIntRange(rng, 2, 9)
                StudioBlock(
                    id = id,
                    type = StudioBlockType.LONG_ANSWER,
                    text = "مجموع دو عدد برابر با ${(a + b).toPersianDigits()} و اختلاف آن‌ها برابر با ${abs(a - b).toPersianDigits()} است. آن دو عدد را با توضیح پیدا کنید.",
                    answerKey = "${maxOf(a, b).toPersianDigits()} و ${minOf(a, b).toPersianDigits()}",
                    writingLines = 3,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.MISSING_NUMBER -> {
                val x = nextIntRange(rng, minVal.coerceAtLeast(1), maxVal.coerceAtMost(80))
                val a = nextIntRange(rng, 2, maxVal.coerceAtMost(60))
                val sum = x + a
                StudioBlock(
                    id = id,
                    type = StudioBlockType.FILL_IN_BLANK,
                    text = "عدد جای خالی را بیابید:   \u2066${a.toPersianDigits()} + ⬜ = ${sum.toPersianDigits()}\u2069",
                    answerKey = x.toPersianDigits(),
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.SEQUENCES -> {
                val start = nextIntRange(rng, 1, 10)
                val ratio = nextIntRange(rng, 2, 3)
                val seq = listOf(start, start * ratio, start * ratio * ratio)
                val next = seq.last() * ratio
                StudioBlock(
                    id = id,
                    type = StudioBlockType.FILL_IN_BLANK,
                    text = "دنباله ضربی را ادامه دهید:   ${seq.joinToString(" ، ") { it.toPersianDigits() }} ، ......",
                    answerKey = "${next.toPersianDigits()} (ضرب در ${ratio.toPersianDigits()})",
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }

            MathExerciseType.SIMPLE_EQUATIONS -> {
                val k = nextIntRange(rng, 2, 6)
                val x = nextIntRange(rng, 2, 15)
                val rhs = k * x
                StudioBlock(
                    id = id,
                    type = StudioBlockType.SHORT_ANSWER,
                    text = "تساوی ساده زیر را حل کنید (مقدار ⬜ چند است؟):   \u2066${k.toPersianDigits()} × ⬜ = ${rhs.toPersianDigits()}\u2069",
                    answerKey = "⬜ = ${x.toPersianDigits()}",
                    writingLines = 1,
                    format = fmtLtrMath
                )
            }
        }
    }

    /**
     * کنترل کیفیت قطعی پیش از چاپ یا خروجی PDF؛ بدون تغییر خودکار متن معلم.
     */
    fun validateProject(project: StudioProjectRecord, context: Context? = null): List<StudioQualityIssue> {
        val issues = mutableListOf<StudioQualityIssue>()
        if (project.title.isBlank() || project.metadata.title.isBlank()) {
            issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "title", "عنوان سند نباید خالی باشد.")
        }

        val (pageW, pageH) = project.pageSettings.resolvedDimensionsPt()
        val usableW = pageW - project.pageSettings.marginStartPt - project.pageSettings.marginEndPt
        val usableH = pageH - project.pageSettings.marginTopPt - project.pageSettings.marginBottomPt
        if (usableW < 140f || usableH < 180f) {
            issues += StudioQualityIssue(
                StudioQualitySeverity.ERROR,
                "page",
                "حاشیه‌ها نسبت به ابعاد صفحه بسیار بزرگ است و فضای چاپ کافی باقی نمی‌ماند."
            )
        }

        when (val p = project.payload) {
            is StudioPayload.WorksheetPayload -> {
                val nonEmpty = p.blocks.filter {
                    it.type == StudioBlockType.DIVIDER ||
                        it.type == StudioBlockType.PAGE_BREAK ||
                        it.type == StudioBlockType.WRITING_AREA ||
                        it.text.isNotBlank() ||
                        it.imagePath.isNotBlank() ||
                        it.tableData != null
                }
                if (nonEmpty.isEmpty()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "blocks", "حداقل یک بخش یا تمرین برای کاربرگ ثبت کنید.")
                }
                p.blocks.forEachIndexed { idx, b ->
                    val posLabel = "بخش ${(idx + 1).toPersianDigits()}"
                    when (b.type) {
                        StudioBlockType.QUESTION,
                        StudioBlockType.SHORT_ANSWER,
                        StudioBlockType.LONG_ANSWER,
                        StudioBlockType.FILL_IN_BLANK,
                        StudioBlockType.TRUE_FALSE,
                        StudioBlockType.MATH_EXPRESSION -> {
                            if (b.text.isBlank()) {
                                issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "block_$idx", "$posLabel: متن سؤال یا تمرین خالی است.")
                            }
                        }
                        StudioBlockType.MULTIPLE_CHOICE -> {
                            if (b.text.isBlank()) {
                                issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "block_$idx", "$posLabel: صورت سؤال چهارگزینه‌ای خالی است.")
                            }
                            if (b.options.count { it.isNotBlank() } < 2) {
                                issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "block_$idx", "$posLabel: سؤال چهارگزینه‌ای باید حداقل ۲ گزینه داشته باشد.")
                            }
                        }
                        StudioBlockType.MATCHING -> {
                            if (b.matchingPairs.count { it.first.isNotBlank() && it.second.isNotBlank() } < 2) {
                                issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "block_$idx", "$posLabel: بهتر است حداقل ۲ جفت برای تمرین وصل‌کردنی ثبت شود.")
                            }
                        }
                        StudioBlockType.IMAGE -> {
                            if (b.imagePath.isBlank()) {
                                issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "block_$idx", "$posLabel: تصویری برای این بلوک انتخاب نشده است.")
                            } else if (context != null && StudioAssetsManager.resolveStoredFile(context, b.imagePath) == null) {
                                issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "block_$idx", "$posLabel: فایل تصویر پیوست‌شده در حافظه پیدا نشد.")
                            }
                        }
                        StudioBlockType.TABLE -> {
                            b.tableData?.let { tbl ->
                                if (tbl.cols > 7 && usableW < 620f) {
                                    issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "block_$idx", "$posLabel: جدول بیش از ۷ ستون دارد؛ در حالت افقی یا A3 خواناتر چاپ می‌شود.")
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                if (project.editorKind == StudioEditorKind.MATH && p.mathConfig.minValue > p.mathConfig.maxValue) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "math", "حداقل بازه عدد در تنظیمات ریاضی از حداکثر بیشتر است.")
                }
                val qBlocks = p.blocks.filter {
                    it.type in setOf(
                        StudioBlockType.QUESTION,
                        StudioBlockType.SHORT_ANSWER,
                        StudioBlockType.LONG_ANSWER,
                        StudioBlockType.MULTIPLE_CHOICE,
                        StudioBlockType.TRUE_FALSE,
                        StudioBlockType.FILL_IN_BLANK,
                        StudioBlockType.MATCHING,
                        StudioBlockType.MATH_EXPRESSION
                    )
                }
                if (project.pageSettings.showAnswerPoints && qBlocks.isNotEmpty() && qBlocks.sumOf { it.points.toDouble() } <= 0.0) {
                    issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "points", "نمایش امتیاز فعال است ولی جمع بارم سؤالات صفر است.")
                }
            }

            is StudioPayload.ReadingPayload -> {
                if (p.reading.passageTitle.isBlank()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "reading_title", "عنوان متن خوانداری خالی است.")
                }
                if (p.reading.passageText.isBlank()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "passage", "متن خوانداری نباید خالی باشد.")
                }
                if (p.reading.comprehensionQuestions.isEmpty()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "questions", "سؤالی برای درک مطلب ثبت نشده است.")
                } else {
                    val emptyQ = p.reading.comprehensionQuestions.count { it.text.isBlank() }
                    if (emptyQ > 0) {
                        issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "reading_q", "${emptyQ.toPersianDigits()} سؤال درک مطلب متن خالی دارد.")
                    }
                }
            }

            is StudioPayload.DictationPayload -> {
                val d = p.dictation
                val activeModeOk = when (d.mode) {
                    "word_list" -> d.wordList.any { it.isNotBlank() }
                    "sentence_list" -> d.sentences.any { it.isNotBlank() }
                    "passage" -> d.passage.isNotBlank()
                    "missing_letter" -> d.missingLetterItems.any { it.partialWord.isNotBlank() }
                    "correct_word" -> d.correctWordItems.any { it.options.any { o -> o.isNotBlank() } }
                    "classification" -> d.classificationGroups.any { it.groupTitle.isNotBlank() && it.words.isNotEmpty() }
                    else -> false
                }
                if (!activeModeOk) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "dictation", "محتوای حالت فعال املا هنوز تکمیل نشده است.")
                }
                if (d.mode == "classification" && d.classificationGroups.isNotEmpty() && d.classificationGroups.all { it.words.isEmpty() }) {
                    issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "dictation_bank", "واژه‌ای برای بانک واژگان دسته‌بندی وارد نشده است.")
                }
            }

            is StudioPayload.FlashcardPayload -> {
                val cards = p.flashcardSet.cards
                if (cards.isEmpty()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "cards", "هیچ فلش‌کارتی در این مجموعه ثبت نشده است.")
                } else {
                    if (cards.any { it.frontText.isBlank() && it.imagePath.isBlank() }) {
                        issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "cards", "برخی کارت‌ها روی کارت خالی دارند.")
                    }
                    if (cards.any { it.backText.isBlank() }) {
                        issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "cards_back", "برخی کارت‌ها پشت کارت (پاسخ/معنی) خالی دارند.")
                    }
                    val normalizedFronts = cards.map { it.frontText.trim() }.filter { it.isNotBlank() }
                    val dupCount = normalizedFronts.size - normalizedFronts.distinct().size
                    if (dupCount > 0) {
                        issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "cards_dup", "${dupCount.toPersianDigits()} کارت دارای متن رویی تکراری است.")
                    }
                }
            }

            is StudioPayload.PosterPayload -> {
                if (p.poster.elements.isEmpty()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "poster", "هیچ عنصری روی بوم پوستر قرار داده نشده است.")
                }
                p.poster.elements.forEachIndexed { idx, el ->
                    if (el.kind == PosterElementKind.IMAGE && (el.imagePath.isBlank() || (context != null && StudioAssetsManager.resolveStoredFile(context, el.imagePath) == null))) {
                        issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "poster_img_$idx", "عنصر تصویر ${(idx + 1).toPersianDigits()} بدون فایل معتبر است.")
                    }
                    if (el.xFrac + el.widthFrac > 1.03f || el.yFrac + el.heightFrac > 1.03f) {
                        issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "poster_bounds_$idx", "عنصر ${(idx + 1).toPersianDigits()} ممکن است از لبه صفحه بیرون بزند.")
                    }
                }
            }

            is StudioPayload.ActivityPayload -> {
                if (p.activity.objective.isBlank() && p.activity.steps.isEmpty() && p.activity.instructions.isBlank()) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "activity", "هدف یا مراحل اجرای فعالیت کلاسی هنوز نوشته نشده است.")
                }
            }

            is StudioPayload.TablePayload -> {
                if (p.table.rows < 1 || p.table.cols < 1) {
                    issues += StudioQualityIssue(StudioQualitySeverity.ERROR, "table", "تعداد ردیف و ستون جدول معتبر نیست.")
                }
                if (p.table.cols > 8 && usableW < 640f) {
                    issues += StudioQualityIssue(StudioQualitySeverity.WARNING, "table", "جدول ${p.table.cols.toPersianDigits()} ستون دارد؛ پیشنهاد می‌شود صفحه را افقی یا A3 انتخاب کنید.")
                }
            }
        }
        return issues
    }
}
