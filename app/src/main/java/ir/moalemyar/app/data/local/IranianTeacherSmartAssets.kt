package ir.moalemyar.app.data.local

/**
 * بانک هوشمند بازخوردهای توصیفی، قالب‌های ارتباط با اولیا و صدور کارت تشویق
 */
object DescriptiveFeedbackBank {

    data class FeedbackItem(
        val subject: String,
        val level: String,
        val text: String
    )

    val items: List<FeedbackItem> = listOf(
        // ریاضی
        FeedbackItem("ریاضی", "خیلی خوب", "مفاهیم ریاضی و حل مسئله را با دقت، استدلال منطقی و سرعت عمل بسیار بالا درک و پیاده می‌کند."),
        FeedbackItem("ریاضی", "خیلی خوب", "توانایی برجسته‌ای در تحلیل مسئله، محاسبات ذهنی و به کارگیری راه‌حل‌های خلاقانه دارد."),
        FeedbackItem("ریاضی", "خوب", "مفاهیم درسی ریاضی را به خوبی یاد گرفته است؛ با کمی تمرین در مسئله‌های چندمرحله‌ای به حد عالی می‌رسد."),
        FeedbackItem("ریاضی", "خوب", "محاسبات را دقیق انجام می‌دهد، نیاز به دقت بیشتر در بازخوانی صورت مسئله دارد."),
        FeedbackItem("ریاضی", "قابل قبول", "مفاهیم پایه‌ای ریاضی را فرا گرفته اما در حل مسائل کاربردی نیازمند راهنمایی آموزگار و تکرار بیشتر است."),
        FeedbackItem("ریاضی", "قابل قبول", "در انجام محاسبات اولیه موفق است ولی در درک عمیق مسائل نیاز به تمرین بیشتر در منزل دارد."),
        FeedbackItem("ریاضی", "نیاز به تلاش و آموزش بیشتر", "در درک مفاهیم اساسی درس ریاضی و انجام محاسبات نیازمند آموزش مجدد و تمرین هدفمند با همراهی اولیا است."),

        // فارسی (بخوانیم و بنویسیم)
        FeedbackItem("فارسی", "خیلی خوب", "در روان‌خوانی متن، درک پیام درس، رعایت علائم نگارشی و نگارش انشای خلاقانه بسیار عالی و مسلط است."),
        FeedbackItem("فارسی", "خیلی خوب", "دایره واژگان غنی دارد و در بیان شفاهی و نوشتاری ایده‌های خود فوق‌العاده عمل می‌کند."),
        FeedbackItem("فارسی", "خوب", "متن‌ها را روان می‌خواند و املا را با دقت می‌نویسد؛ در گسترش جملات انشا می‌تواند تمرین بیشتری داشته باشد."),
        FeedbackItem("فارسی", "خوب", "درک مطلب و روخوانی مناسبی دارد؛ نیازمند دقت بیشتر به تشدید، تنوین و نشانه‌های نگارشی است."),
        FeedbackItem("فارسی", "قابل قبول", "توانایی خواندن متن‌های ساده را دارد، اما در املا و درک عمیق مفاهیم به تکرار و تمرین بیشتری نیازمند است."),
        FeedbackItem("فارسی", "نیاز به تلاش و آموزش بیشتر", "در تشخیص حروف هم‌صدا، روان‌خوانی و نگارش صحیح کلمات نیاز به آموزش جبرانی و تمرین روزانه با کتاب داستان دارد."),

        // علوم تجربی
        FeedbackItem("علوم تجربی", "خیلی خوب", "روحیه کنجکاو، پژوهشگر و پرسشگری دارد و نتایج آزمایش‌ها را به درستی تحلیل و نتیجه‌گیری می‌کند."),
        FeedbackItem("علوم تجربی", "خیلی خوب", "در جمع‌آوری اطلاعات علمی، انجام آزمایش‌های کلاسی و مهارت‌های کاوشگری بسیار مشتاق و موفق است."),
        FeedbackItem("علوم تجربی", "خوب", "مفاهیم علمی را به درستی درک می‌کند؛ با مشارکت فعال‌تر در آزمایش‌های کلاسی مهارت‌هایش شکوفاتر می‌شود."),
        FeedbackItem("علوم تجربی", "قابل قبول", "مفاهیم کلی علوم را می‌داند ولی در ثبت مشاهدات و نتیجه‌گیری علمی نیاز به هدایت و تمرین دارد."),
        FeedbackItem("علوم تجربی", "نیاز به تلاش و آموزش بیشتر", "در درک پدیده‌های علمی و برقراری ارتباط بین آموخته‌ها نیازمند تقویت و همراهی بیشتر در منزل است."),

        // قرآن و هدیه‌های آسمان
        FeedbackItem("قرآن", "خیلی خوب", "آیات قرآنی را با لحن زیبا، رعایت مخارج حروف و پیام‌های قرآنی را با جان و دل یاد گرفته است."),
        FeedbackItem("قرآن", "خوب", "روخوانی سوره‌ها را به خوبی انجام می‌دهد؛ با استمرار در تلاوت روزانه تسلط کامل‌تری کسب خواهد کرد."),
        FeedbackItem("قرآن", "قابل قبول", "سوره‌های ساده را می‌خواند ولی در رعایت حرکات و اتصالات نیازمند تمرین بیشتر است."),
        FeedbackItem("قرآن", "نیاز به تلاش و آموزش بیشتر", "در روخوانی و روان‌خوانی آیات شریفه قرآن به آموزش اختصاصی و استماع فایل‌های صوتی نیاز دارد."),

        // شایستگی‌های عمومی و تربیتی
        FeedbackItem("شایستگی‌های عمومی", "خیلی خوب", "دارای انضباط مثال‌زدنی، روحیه مسئولیت‌پذیری بالا، احترام به معلمان و تعامل عالی با همکلاسی‌هاست."),
        FeedbackItem("شایستگی‌های عمومی", "خیلی خوب", "نظم فردی و بهداشت شخصی بسیار خوبی دارد و در فعالیت‌های گروهی نقش مثبت و پیشرو ایفا می‌کند."),
        FeedbackItem("شایستگی‌های عمومی", "خوب", "دانش‌آموزی منظم و باادب است؛ با افزایش اعتماد به نفس و مشارکت کلاسی به بالاترین سطح خواهد رسید."),
        FeedbackItem("شایستگی‌های عمومی", "قابل قبول", "قوانین کلاس را رعایت می‌کند اما گاهی نیازمند تذکر در تمرکز روی درس و مدیریت لوازم شخصی است."),
        FeedbackItem("شایستگی‌های عمومی", "نیاز به تلاش و آموزش بیشتر", "در رعایت نظم کلاسی، تعامل با همسالان و مسئولیت‌پذیری نیاز به گفت‌وگو و همکاری نزدیک اولیا و مدرسه دارد.")
    )

    fun getSubjects(): List<String> = listOf(
        "همه دروس", "ریاضی", "فارسی", "علوم تجربی", "قرآن", "شایستگی‌های عمومی"
    )

    fun getLevels(): List<String> = listOf(
        "همه سطوح", "خیلی خوب", "خوب", "قابل قبول", "نیاز به تلاش و آموزش بیشتر"
    )

    fun filter(subject: String, level: String): List<FeedbackItem> {
        return items.filter { item ->
            (subject == "همه دروس" || item.subject == subject || (subject == "قرآن" && item.subject == "قرآن")) &&
            (level == "همه سطوح" || item.level == level)
        }
    }
}

/**
 * قالب‌های پیامک و پیام‌رسان‌های ایرانی (شاد، ایتا، بله) برای ارتباط با اولیا
 */
object ParentMessageTemplates {

    data class Template(
        val id: String,
        val title: String,
        val category: String,
        val textPattern: String
    )

    val templates: List<Template> = listOf(
        Template(
            id = "absence",
            title = "اطلاع‌رسانی غیبت دانش‌آموز",
            category = "حضوروغیاب",
            textPattern = "اولیاء گرامی دانش‌آموز {دانش‌آموز}،\nبا سلام و احترام،\nفرزند شما امروز مورخ {تاریخ} در کلاس درس حضور نداشته است. لطفاً جهت اطلاع از سلامت ایشان و هماهنگی دریافت تکالیف روز با آموزگار یا مدرسه در ارتباط باشید.\nبا احترام، آموزگار {معلم} — {مدرسه}"
        ),
        Template(
            id = "appreciation",
            title = "تشویق و تقدیر از پیشرفت",
            category = "تشویقی",
            textPattern = "اولیاء محترم دانش‌آموز عزیز {دانش‌آموز}،\nبا سلام و احترام،\nفرزند گرانقدر شما در درس {درس} عملکردی بسیار درخشان و ارزشمند داشته است. این پیشرفت ستودنی حاصل تلاش‌های زیبای او و همراهی دلسوزانه شماست. صمیمانه تبریک می‌گویم.\nبا سپاس، آموزگار {معلم} — {مدرسه}"
        ),
        Template(
            id = "study_reminder",
            title = "نیاز به تمرین و تلاش در منزل",
            category = "آموزشی",
            textPattern = "اولیاء گرامی دانش‌آموز {دانش‌آموز}،\nبا سلام و احترام،\nفرزند عزیزمان در مبحث {درس} نیازمند تمرین و تکرار بیشتری در منزل است تا یادگیری ایشان تثبیت شود. لطفاً در روزهای آینده نظارت ویژه‌ای بر مرور این مبحث داشته باشید.\nبا تشکر از همکاری شما، آموزگار {معلم}"
        ),
        Template(
            id = "parent_meeting",
            title = "دعوت به جلسه اولیا و مربیان",
            category = "اطلاعیه",
            textPattern = "اولیاء گرامی دانش‌آموز {دانش‌آموز}،\nبا سلام و احترام،\nبدین‌وسیله از جنابعالی دعوت می‌شود در جلسه دیدار اولیا و آموزگار در تاریخ {تاریخ} در محل آموزشگاه حضور به هم رسانید تا در خصوص روند رشد تحصیلی و تربیتی فرزندمان هم‌اندیشی نماییم.\nبا احترام، آموزگار {معلم} — {مدرسه}"
        ),
        Template(
            id = "homework_missing",
            title = "یادآوری تکالیف و فعالیت کلاسی",
            category = "تکالیف",
            textPattern = "اولیاء محترم دانش‌آموز {دانش‌آموز}،\nبا سلام و احترام،\nبه استحضار می‌رساند تکالیف مربوط به درس {درس} توسط فرزند عزیزمان تحویل داده نشده است. خواهشمند است پیگیری لازم را مبذول فرمایید.\nبا احترام، آموزگار {معلم}"
        ),
        Template(
            id = "birthday",
            title = "تبریک صمیمانه زادروز دانش‌آموز",
            category = "مناسبت",
            textPattern = "دانش‌آموز عزیز و گل کلاسمان، {دانش‌آموز} جان،\nزادروز شکفتنت را صمیمانه تبریک می‌گویم. آرزومندم در سایه مهر پروردگار و حمایت والدین گرامیت، همواره در مسیر دانایی، شادابی و موفقیت گام برداری.\nدوستدار تو، آموزگارت {معلم}"
        )
    )

    fun fillTemplate(
        pattern: String,
        studentName: String,
        teacherName: String,
        schoolName: String,
        dateShamsi: String,
        subject: String
    ): String {
        return pattern
            .replace("{دانش‌آموز}", studentName.ifBlank { "دانش‌آموز عزیز" })
            .replace("{معلم}", teacherName.ifBlank { "مربوطه" })
            .replace("{مدرسه}", schoolName.ifBlank { "دبستان" })
            .replace("{تاریخ}", dateShamsi)
            .replace("{درس}", subject.ifBlank { "دروس کلاسی" })
    }
}

/**
 * مدل استخراج و ورود دانش‌آموزان از فایل اکسل یا CSV خروجی سامانه سیدا
 */
data class SidaStudentImportItem(
    val firstName: String,
    val lastName: String,
    val nationalId: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val birthDate: String = "",
    val notes: String = ""
)

object SidaExcelParser {

    fun parse(content: String): List<SidaStudentImportItem> {
        val clean = content.trimStart('\uFEFF')
        val lines = clean.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()

        if (lines.isEmpty()) return emptyList()

        val results = mutableListOf<SidaStudentImportItem>()

        lines.forEachIndexed { index, line ->
            // Skip typical header rows in SIDA or Excel exports
            val lower = line.lowercase()
            if (index == 0 && (lower.contains("نام") || lower.contains("کد ملی") || lower.contains("ردیف") || lower.contains("first"))) {
                return@forEachIndexed
            }

            val cols = line.split(',', '،', ';', '\t')
                .map { it.trim().trim('"', '\'', ' ') }

            if (cols.size < 2) return@forEachIndexed

            // Case A: SIDA format (e.g., ردیف, کد ملی/دانش‌آموزی, نام, نام خانوادگی, نام پدر, همراه)
            // Or standard 2 to 6 columns
            val item = when {
                cols.size >= 5 && cols[0].all { it.isDigit() || it in '۰'..'۹' } && cols[1].length in 8..11 -> {
                    // SIDA format: row, nationalId, firstName, lastName, parentName, phone...
                    SidaStudentImportItem(
                        firstName = cols[2],
                        lastName = cols[3],
                        nationalId = cols[1],
                        parentName = cols.getOrNull(4).orEmpty(),
                        parentPhone = cols.getOrNull(5).orEmpty()
                    )
                }
                cols.size >= 4 && cols[0].all { it.isDigit() || it in '۰'..'۹' } -> {
                    // row, firstName, lastName, parent...
                    SidaStudentImportItem(
                        firstName = cols[1],
                        lastName = cols[2],
                        parentName = cols.getOrNull(3).orEmpty(),
                        parentPhone = cols.getOrNull(4).orEmpty()
                    )
                }
                cols.size >= 2 -> {
                    // Simple: firstName, lastName, [nationalId/parent], [phone]
                    val fn = cols[0]
                    val ln = cols[1]
                    val c2 = cols.getOrNull(2).orEmpty()
                    val c3 = cols.getOrNull(3).orEmpty()
                    val c4 = cols.getOrNull(4).orEmpty()
                    val (nid, parent) = if (c2.all { it.isDigit() || it in '۰'..'۹' } && c2.length in 8..11) {
                        c2 to c3
                    } else {
                        "" to c2
                    }
                    val phone = if (c3.startsWith("09") || c3.startsWith("۰۹")) c3 else c4
                    SidaStudentImportItem(
                        firstName = fn,
                        lastName = ln,
                        nationalId = nid,
                        parentName = parent,
                        parentPhone = phone
                    )
                }
                else -> null
            }

            if (item != null && item.firstName.isNotBlank() && item.lastName.isNotBlank()) {
                results.add(item)
            }
        }

        return results
    }
}
