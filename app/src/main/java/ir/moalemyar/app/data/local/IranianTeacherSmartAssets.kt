package ir.moalemyar.app.data.local

import android.content.Context
import android.net.Uri
import android.util.Xml
import ir.moalemyar.app.ui.theme.toPersianDigits
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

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
        val cleanStudent = studentName.trim()
        val cleanTeacher = teacherName.trim()
        val cleanSchool = schoolName.trim()
        val cleanDate = dateShamsi.trim().toPersianDigits()
        val cleanSubject = subject.trim().ifBlank { "دروس کلاسی" }

        var result = pattern
            .replace("{تاریخ}", cleanDate)
            .replace("{درس}", cleanSubject)
            .replace("{مدرسه}", cleanSchool.ifBlank { "آموزشگاه" })

        result = if (cleanStudent.isBlank()) {
            result
                .replace("دانش‌آموز عزیز و گل کلاسمان، {دانش‌آموز} جان", "دانش‌آموزان عزیز و گل کلاسمان")
                .replace("دانش‌آموز عزیز {دانش‌آموز}", "دانش‌آموزان عزیز کلاس")
                .replace("دانش‌آموز {دانش‌آموز}", "دانش‌آموزان کلاس")
                .replace("{دانش‌آموز}", "دانش‌آموز عزیز")
        } else {
            result.replace("{دانش‌آموز}", cleanStudent)
        }

        result = if (cleanTeacher.isBlank()) {
            result
                .replace("آموزگارت {معلم}", "آموزگار کلاس")
                .replace("آموزگار {معلم}", "آموزگار کلاس")
                .replace("{معلم}", "آموزگار کلاس")
        } else {
            result.replace("{معلم}", cleanTeacher)
        }
        return result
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

    fun parseUri(context: Context, uri: Uri): List<SidaStudentImportItem> {
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return emptyList()

        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() && bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) {
            // It's a standard Microsoft Excel .xlsx ZIP package
            return runCatching { parseXlsxBytes(bytes) }.getOrDefault(emptyList())
        }

        // Otherwise decode text (handles UTF-8, UTF-16, and Windows-1256 Persian)
        val text = decodeMultiCharsetText(bytes)
        return parse(text)
    }

    fun parse(content: String): List<SidaStudentImportItem> {
        val clean = content.trimStart('\uFEFF')
        val lines = clean.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()

        if (lines.isEmpty()) return emptyList()

        val rows = lines.map { line ->
            line.split(',', '،', ';', '\t').map { it.trim().trim('"', '\'', ' ') }
        }
        return parseRows(rows)
    }

    fun parseRows(rows: List<List<String>>): List<SidaStudentImportItem> {
        if (rows.isEmpty()) return emptyList()

        // 1. Detect header row in first 5 rows
        var headerRowIndex = -1
        var colFirstName = -1
        var colLastName = -1
        var colFullName = -1
        var colNationalId = -1
        var colParentName = -1
        var colParentPhone = -1
        var colBirthDate = -1

        for (i in 0 until minOf(5, rows.size)) {
            val row = rows[i]
            val rowStr = row.joinToString(" ").lowercase()
            if (rowStr.contains("نام") || rowStr.contains("کد ملی") || rowStr.contains("کدملی") || rowStr.contains("ردیف") || rowStr.contains("first")) {
                headerRowIndex = i
                row.forEachIndexed { colIdx, rawHeader ->
                    val h = rawHeader.trim().lowercase()
                        .replace("‌", " ")
                        .replace(Regex("\\s+"), " ")
                    when {
                        h.contains("نام و نام") || h == "نام و نام خانوادگی" || h == "نام کامل" -> colFullName = colIdx
                        h.contains("خانوادگی") || h.contains("فامیلی") || h.contains("شهرت") -> colLastName = colIdx
                        h == "نام" || h == "نام دانش آموز" || h == "نام کوچک" -> colFirstName = colIdx
                        h.contains("کد ملی") || h.contains("کدملی") || h.contains("کد دانش") || h.contains("کددانش") || h == "شناسه" -> colNationalId = colIdx
                        h.contains("پدر") || h.contains("ولی") || h.contains("سرپرست") -> colParentName = colIdx
                        h.contains("همراه") || h.contains("موبایل") || h.contains("تلفن") || h.contains("تماس") -> colParentPhone = colIdx
                        h.contains("تولد") -> colBirthDate = colIdx
                    }
                }
                break
            }
        }

        val results = mutableListOf<SidaStudentImportItem>()
        val startRow = if (headerRowIndex >= 0) headerRowIndex + 1 else 0

        for (r in startRow until rows.size) {
            val cols = rows[r].map { it.trim() }
            if (cols.all { it.isBlank() }) continue

            var firstName = ""
            var lastName = ""
            var nationalId = ""
            var parentName = ""
            var parentPhone = ""
            var birthDate = ""

            if (headerRowIndex >= 0 && (colFullName >= 0 || (colFirstName >= 0 && colLastName >= 0))) {
                if (colFullName >= 0 && colFullName < cols.size) {
                    val full = cols[colFullName]
                    val parts = full.split(Regex("\\s+")).filter { it.isNotBlank() }
                    if (parts.size >= 2) {
                        firstName = parts.first()
                        lastName = parts.drop(1).joinToString(" ")
                    } else if (parts.size == 1) {
                        firstName = parts[0]
                        lastName = "دانش‌آموز"
                    }
                } else {
                    if (colFirstName >= 0 && colFirstName < cols.size) firstName = cols[colFirstName]
                    if (colLastName >= 0 && colLastName < cols.size) lastName = cols[colLastName]
                }

                if (colNationalId >= 0 && colNationalId < cols.size) nationalId = cols[colNationalId]
                if (colParentName >= 0 && colParentName < cols.size) parentName = cols[colParentName]
                if (colParentPhone >= 0 && colParentPhone < cols.size) parentPhone = cols[colParentPhone]
                if (colBirthDate >= 0 && colBirthDate < cols.size) birthDate = cols[colBirthDate]
            } else {
                // Positional fallback for raw rows without headers
                val nonBlank = cols.filter { it.isNotBlank() }
                if (nonBlank.size >= 5 && nonBlank[0].all { it.isDigit() || it in '۰'..'۹' } && nonBlank[1].length in 8..11) {
                    nationalId = nonBlank[1]
                    firstName = nonBlank[2]
                    lastName = nonBlank[3]
                    parentName = nonBlank.getOrElse(4) { "" }
                    parentPhone = nonBlank.getOrElse(5) { "" }
                } else if (nonBlank.size >= 4 && nonBlank[0].all { it.isDigit() || it in '۰'..'۹' }) {
                    firstName = nonBlank[1]
                    lastName = nonBlank[2]
                    parentName = nonBlank.getOrElse(3) { "" }
                    parentPhone = nonBlank.getOrElse(4) { "" }
                } else if (nonBlank.size >= 2) {
                    firstName = nonBlank[0]
                    lastName = nonBlank[1]
                    val c2 = nonBlank.getOrElse(2) { "" }
                    val c3 = nonBlank.getOrElse(3) { "" }
                    if (c2.all { it.isDigit() || it in '۰'..'۹' } && c2.length in 8..11) {
                        nationalId = c2
                        parentName = c3
                    } else {
                        parentName = c2
                        parentPhone = c3
                    }
                }
            }

            nationalId = nationalId.filter { it.isDigit() || it in '۰'..'۹' }
            parentPhone = parentPhone.filter { it.isDigit() || it in '۰'..'۹' || it == '+' }

            if (firstName.isNotBlank() && lastName.isNotBlank() && firstName != "نام" && lastName != "نام خانوادگی") {
                results.add(
                    SidaStudentImportItem(
                        firstName = firstName,
                        lastName = lastName,
                        nationalId = nationalId,
                        parentName = parentName,
                        parentPhone = parentPhone,
                        birthDate = birthDate
                    )
                )
            }
        }

        return results
    }

    private fun parseXlsxBytes(bytes: ByteArray): List<SidaStudentImportItem> {
        val sharedStrings = mutableListOf<String>()
        var sheetBytes: ByteArray? = null

        // 1st pass: extract shared strings and worksheet XML
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                when {
                    entry.name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        val sstBytes = zip.readBytes()
                        sharedStrings.addAll(parseSharedStrings(sstBytes))
                    }
                    entry.name.matches(Regex("(?i)xl/worksheets/sheet[0-9]+\\.xml")) && sheetBytes == null -> {
                        sheetBytes = zip.readBytes()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val xml = sheetBytes ?: return emptyList()
        val rows = parseSheetRows(xml, sharedStrings)
        return parseRows(rows)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        val list = mutableListOf<String>()
        var inSi = false
        var inT = false
        val currentSiText = java.lang.StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            currentSiText.setLength(0)
                        }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) {
                        currentSiText.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inT = false
                        "si" -> {
                            inSi = false
                            list.add(currentSiText.toString().trim())
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return list
    }

    private fun parseSheetRows(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableMapOf<Int, String>()
        var currentCellCol = 0
        var currentCellType = ""
        var inV = false
        var inInlineT = false
        val currentCellVal = java.lang.StringBuilder()

        fun colRefToIndex(ref: String): Int {
            var col = 0
            for (ch in ref.uppercase()) {
                if (ch in 'A'..'Z') {
                    col = col * 26 + (ch - 'A' + 1)
                }
            }
            return (col - 1).coerceAtLeast(0)
        }

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow.clear()
                            currentCellCol = 0
                        }
                        "c" -> {
                            val rAttr = parser.getAttributeValue(null, "r")
                            currentCellCol = if (rAttr != null) colRefToIndex(rAttr) else currentCellCol
                            currentCellType = parser.getAttributeValue(null, "t") ?: ""
                            currentCellVal.setLength(0)
                        }
                        "v" -> inV = true
                        "t" -> if (currentCellType == "inlineStr") inInlineT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inV || inInlineT) {
                        currentCellVal.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inV = false
                        "t" -> inInlineT = false
                        "c" -> {
                            val rawStr = currentCellVal.toString().trim()
                            val finalStr = when (currentCellType) {
                                "s" -> {
                                    val sIndex = rawStr.toIntOrNull()
                                    if (sIndex != null && sIndex in sharedStrings.indices) {
                                        sharedStrings[sIndex]
                                    } else {
                                        rawStr
                                    }
                                }
                                else -> rawStr
                            }
                            currentRow[currentCellCol] = finalStr
                            currentCellCol++
                        }
                        "row" -> {
                            if (currentRow.isNotEmpty()) {
                                val maxCol = currentRow.keys.maxOrNull() ?: 0
                                val rowList = (0..maxCol).map { colIdx -> currentRow[colIdx].orEmpty() }
                                rows.add(rowList)
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    fun decodeMultiCharsetText(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8Str = String(bytes, Charsets.UTF_8)
        val hasReplacement = utf8Str.contains('\uFFFD')
        val hasHighBytes = bytes.any { (it.toInt() and 0xFF) in 0xC0..0xFE }
        if ((hasReplacement || !hasPersianLetters(utf8Str)) && hasHighBytes) {
            val win1256 = runCatching { Charset.forName("windows-1256") }.getOrNull()
            if (win1256 != null) {
                val winStr = String(bytes, win1256)
                if (hasPersianLetters(winStr)) {
                    return winStr
                }
            }
        }
        return utf8Str
    }

    private fun hasPersianLetters(str: String): Boolean {
        return str.any { it in '\u0600'..'\u06FF' || it in '\uFB50'..'\uFDFF' || it in '\uFE70'..'\uFEFF' }
    }
}
