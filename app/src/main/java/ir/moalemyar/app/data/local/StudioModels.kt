package ir.moalemyar.app.data.local

/**
 * مدل‌های جامع استودیو تولید محتوای آموزشی (کاملاً آفلاین و بدون هوش مصنوعی).
 */

enum class StudioEditorKind(val code: String, val persianLabel: String) {
    WORKSHEET("worksheet", "کاربرگ و تمرین"),
    MATH("math", "تمرین ریاضی"),
    READING("reading", "خواندن و درک مطلب"),
    DICTATION("dictation", "املا و نگارش"),
    FLASHCARD("flashcard", "فلش‌کارت"),
    POSTER("poster", "پوستر آموزشی"),
    ACTIVITY("activity", "فعالیت و بازی کلاسی"),
    TABLE("table", "جدول و نمودار");

    companion object {
        fun fromCode(code: String?): StudioEditorKind =
            entries.firstOrNull { it.code == code } ?: WORKSHEET
    }
}

enum class StudioContentCategory(
    val code: String,
    val persianTitle: String,
    val shortDescription: String,
    val defaultEditorKind: StudioEditorKind
) {
    WORKSHEET("worksheet", "کاربرگ", "طراحی کاربرگ‌های آموزشی استاندارد", StudioEditorKind.WORKSHEET),
    PRACTICE_SHEET("practice_sheet", "برگه تمرین", "تمرین کلاسی و تکلیف هدفمند", StudioEditorKind.WORKSHEET),
    FLASHCARD("flashcard", "فلش‌کارت", "کارت‌های آموزشی دوطرفه و چاپی", StudioEditorKind.FLASHCARD),
    POSTER("poster", "پوستر آموزشی", "طراحی پوستر و تابلوی کلاس", StudioEditorKind.POSTER),
    CLASSROOM_ACTIVITY("classroom_activity", "فعالیت کلاسی", "برنامه فعالیت فردی و گروهی", StudioEditorKind.ACTIVITY),
    DICTATION("dictation", "محتوای املا", "فهرست واژه، متن و تمرین املا", StudioEditorKind.DICTATION),
    READING("reading", "تمرین خواندن", "متن خوانداری، واژگان و درک مطلب", StudioEditorKind.READING),
    MATH("math", "تمرین ریاضی", "تولید و ویرایش کاربرگ ریاضی", StudioEditorKind.MATH),
    WRITING("writing", "تمرین نوشتاری", "انشا، جمله‌سازی و خط‌تحریری", StudioEditorKind.WORKSHEET),
    TABLE_CHART("table_chart", "جدول و نمودار", "جدول‌های آموزشی و ثبت پیشرفت", StudioEditorKind.TABLE),
    LESSON_PRESENTATION("lesson_presentation", "ارائه درس", "برگه خلاصه و مفاهیم تدریس", StudioEditorKind.WORKSHEET),
    CLASSROOM_GAME("classroom_game", "بازی کلاسی", "بازی و رقابت آموزشی ساختاریافته", StudioEditorKind.ACTIVITY),
    CHECKLIST("checklist", "چک‌لیست آموزشی", "چک‌لیست مهارت، ارزیابی و مشاهده", StudioEditorKind.TABLE),
    STUDENT_PRACTICE("student_practice", "مواد تمرینی دانش‌آموز", "بسته تمرین تقویتی یا جبرانی", StudioEditorKind.WORKSHEET),
    PRINTABLE_TEMPLATE("printable_template", "قالب قابل چاپ", "برگه خط‌دار، برچسب و فرم چاپی", StudioEditorKind.POSTER),
    CUSTOM_MATERIAL("custom_material", "محتوای سفارشی", "ساختار آزاد برای نیاز معلم", StudioEditorKind.WORKSHEET);

    companion object {
        fun fromCode(code: String?): StudioContentCategory =
            entries.firstOrNull { it.code == code } ?: WORKSHEET
    }
}

enum class StudioPageSizePreset(
    val code: String,
    val persianLabel: String,
    val widthPt: Float,
    val heightPt: Float
) {
    A4("A4", "A4 استاندارد", 595f, 842f),
    A3("A3", "A3 بزرگ", 842f, 1191f),
    CUSTOM("CUSTOM", "ابعاد دلخواه", 595f, 842f);

    companion object {
        fun fromCode(code: String?): StudioPageSizePreset =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: A4
    }
}

enum class StudioPageOrientation(val code: String, val persianLabel: String) {
    PORTRAIT("PORTRAIT", "عمودی"),
    LANDSCAPE("LANDSCAPE", "افقی");

    companion object {
        fun fromCode(code: String?): StudioPageOrientation =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PORTRAIT
    }
}

enum class StudioVisualTheme(
    val code: String,
    val persianLabel: String,
    val description: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val headerBgHex: String,
    val cardBgHex: String,
    val calloutBgHex: String,
    val answerBgHex: String,
    val borderHex: String,
    val pattern: String // none | dots | grid | lined | stars
) {
    EMERALD_GOLD(
        code = "emerald_gold",
        persianLabel = "رسمی زمردی و طلایی",
        description = "مناسب کاربرگ‌های رسمی، آزمون‌ها و گزارش‌ها",
        primaryHex = "#004D40",
        secondaryHex = "#355246",
        accentHex = "#C9A23F",
        headerBgHex = "#ECF4F0",
        cardBgHex = "#FBFCFB",
        calloutBgHex = "#FFF7E0",
        answerBgHex = "#E6F4EE",
        borderHex = "#8CA69C",
        pattern = "none"
    ),
    PLAYFUL_KIDS(
        code = "playful_kids",
        persianLabel = "شاد کودکانه (ابتدایی)",
        description = "رنگ‌های گرم و انگیزه‌بخش با گوشه‌های پرستاره",
        primaryHex = "#D84315",
        secondaryHex = "#5D4037",
        accentHex = "#FFB300",
        headerBgHex = "#FFF3E0",
        cardBgHex = "#FFFDF9",
        calloutBgHex = "#FFF8E1",
        answerBgHex = "#E8F5E9",
        borderHex = "#FFAB91",
        pattern = "stars"
    ),
    OCEAN_SCIENCE(
        code = "ocean_science",
        persianLabel = "آبی علمی و پژوهش",
        description = "مناسب علوم تجربی، آزمایش و فعالیت گروهی",
        primaryHex = "#0277BD",
        secondaryHex = "#37474F",
        accentHex = "#00ACC1",
        headerBgHex = "#E1F5FE",
        cardBgHex = "#F8FCFF",
        calloutBgHex = "#E0F7FA",
        answerBgHex = "#E0F2F1",
        borderHex = "#81D4FA",
        pattern = "dots"
    ),
    WARM_LITERARY(
        code = "warm_literary",
        persianLabel = "ادبی و داستان‌خوانی",
        description = "فضای لطیف و کلاسیک برای فارسی، خواندن و املا",
        primaryHex = "#6A1B9A",
        secondaryHex = "#4A148C",
        accentHex = "#EC407A",
        headerBgHex = "#F3E5F5",
        cardBgHex = "#FDFBFE",
        calloutBgHex = "#FCE4EC",
        answerBgHex = "#EDE7F6",
        borderHex = "#CE93D8",
        pattern = "lined"
    ),
    MATH_GRAPH(
        code = "math_graph",
        persianLabel = "دفتر شطرنجی ریاضی",
        description = "پس‌زمینه چهارخانه ملایم برای محاسبات و هندسه",
        primaryHex = "#1B5E20",
        secondaryHex = "#2E7D32",
        accentHex = "#F9A825",
        headerBgHex = "#E8F5E9",
        cardBgHex = "#FAFDFA",
        calloutBgHex = "#FFFDE7",
        answerBgHex = "#E0F2F1",
        borderHex = "#A5D6A7",
        pattern = "grid"
    ),
    PASTEL_SKY(
        code = "pastel_sky",
        persianLabel = "آسمانی ملایم (کاردستی)",
        description = "رنگ‌پردازی آرام برای فلش‌کارت و بازی کلاسی",
        primaryHex = "#283593",
        secondaryHex = "#3949AB",
        accentHex = "#26A69A",
        headerBgHex = "#E8EAF6",
        cardBgHex = "#FAFBFF",
        calloutBgHex = "#E0F2F1",
        answerBgHex = "#E8F5E9",
        borderHex = "#9FA8DA",
        pattern = "dots"
    ),
    MINIMAL_PRINT(
        code = "minimal_print",
        persianLabel = "مینیمال اقتصادی (چاپ سریع)",
        description = "کم‌جوهر و شفاف مخصوص تکثیر پرتیراژ مدرسه",
        primaryHex = "#212121",
        secondaryHex = "#424242",
        accentHex = "#757575",
        headerBgHex = "#F5F5F5",
        cardBgHex = "#FFFFFF",
        calloutBgHex = "#FAFAFA",
        answerBgHex = "#EEEEEE",
        borderHex = "#9E9E9E",
        pattern = "none"
    );

    companion object {
        fun fromCode(code: String?): StudioVisualTheme =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EMERALD_GOLD
    }
}

enum class StudioHeaderStyle(val code: String, val persianLabel: String, val description: String) {
    AUTO("auto", "هوشمند (متناسب با نوع برگه)", "سربرگ متناسب با نوع محتوا به‌صورت خودکار انتخاب می‌شود"),
    SCHOOL_FORMAL("school_formal", "مدرسه‌ای کامل", "کادر سه‌بخشی شامل آموزشگاه، عنوان، پایه، کلاس، درس، تاریخ و آموزگار"),
    LITERACY_COMPACT("literacy_compact", "سبک خواندن و املا", "سربرگ خلوت با عنوان، پایه، تاریخ و جای نام دانش‌آموز"),
    ACTIVITY_CARD("activity_card", "فعالیت و بازی کلاسی", "نوار رنگی غیررسمی مناسب فعالیت گروهی، بازی و مسابقه"),
    TABLE_COMPACT("table_compact", "فشرده جدولی و چک‌لیست", "نوار تک‌خطی فشرده برای بیشترین فضای جدول و ردیف‌ها"),
    MINIMAL_TITLE("minimal_title", "ساده (فقط عنوان)", "فقط عنوان و زیرتیتر بدون کادر اداری"),
    NONE("none", "بدون سربرگ", "شروع مستقیم محتوا از بالای صفحه");

    fun resolveFor(category: StudioContentCategory): StudioHeaderStyle {
        if (this != AUTO) return this
        return when (category) {
            StudioContentCategory.WORKSHEET,
            StudioContentCategory.PRACTICE_SHEET,
            StudioContentCategory.MATH,
            StudioContentCategory.WRITING,
            StudioContentCategory.STUDENT_PRACTICE,
            StudioContentCategory.LESSON_PRESENTATION -> SCHOOL_FORMAL

            StudioContentCategory.READING,
            StudioContentCategory.DICTATION -> LITERACY_COMPACT

            StudioContentCategory.CLASSROOM_ACTIVITY,
            StudioContentCategory.CLASSROOM_GAME -> ACTIVITY_CARD

            StudioContentCategory.TABLE_CHART,
            StudioContentCategory.CHECKLIST -> TABLE_COMPACT

            StudioContentCategory.FLASHCARD,
            StudioContentCategory.POSTER,
            StudioContentCategory.PRINTABLE_TEMPLATE -> NONE

            StudioContentCategory.CUSTOM_MATERIAL -> MINIMAL_TITLE
        }
    }

    companion object {
        fun fromCode(code: String?): StudioHeaderStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AUTO
    }
}

data class StudioPageSettings(
    val pageSize: StudioPageSizePreset = StudioPageSizePreset.A4,
    val customWidthPt: Float = 595f,
    val customHeightPt: Float = 842f,
    val orientation: StudioPageOrientation = StudioPageOrientation.PORTRAIT,
    val marginTopPt: Float = 32f,
    val marginBottomPt: Float = 44f,
    val marginStartPt: Float = 30f,
    val marginEndPt: Float = 30f,
    val showHeader: Boolean = true,
    val showFooter: Boolean = true,
    val showPageNumbers: Boolean = true,
    val showBorderFrame: Boolean = true,
    val headerText: String = "",
    val footerText: String = "",
    val grayscale: Boolean = false,
    val fontScale: Float = 1f,
    val flashcardGrid: String = "2x4", // 2x4, 3x3, 2x3
    val visualTheme: StudioVisualTheme = StudioVisualTheme.EMERALD_GOLD,
    val backgroundAssetPath: String = "",
    val backgroundAssetOpacity: Float = 0.22f,
    val backgroundAssetMode: String = "watermark", // watermark | letterhead | full_page
    val showAnswerPoints: Boolean = true,
    val flashcardShowHeader: Boolean = false,
    val headerStyle: StudioHeaderStyle = StudioHeaderStyle.AUTO,
    val showBismillah: Boolean = true,
    val questionSpacingPt: Float = 12f,
    val questionStyle: String = "clean", // clean | divider | card
    val showAppBrandingInFooter: Boolean = false,
    val flashcardPrintMode: String = "duplex", // duplex | foldable | single
    val flashcardDuplexFlip: String = "long_edge" // long_edge | short_edge
) {
    fun resolvedDimensionsPt(): Pair<Int, Int> {
        val (baseW, baseH) = when (pageSize) {
            StudioPageSizePreset.A4 -> 595f to 842f
            StudioPageSizePreset.A3 -> 842f to 1191f
            StudioPageSizePreset.CUSTOM ->
                customWidthPt.coerceIn(300f, 1400f) to customHeightPt.coerceIn(300f, 1800f)
        }
        return if (orientation == StudioPageOrientation.LANDSCAPE) {
            maxOf(baseW, baseH).toInt() to minOf(baseW, baseH).toInt()
        } else {
            minOf(baseW, baseH).toInt() to maxOf(baseW, baseH).toInt()
        }
    }
}

data class StudioDocumentMetadata(
    val title: String = "",
    val subtitle: String = "",
    val subject: String = "",
    val grade: String = "",
    val classId: Long? = null,
    val className: String = "",
    val academicYearId: Long? = null,
    val academicYearTitle: String = "",
    val linkedLessonPlanId: Long? = null,
    val linkedLessonPlanTitle: String = "",
    val topic: String = "",
    val objective: String = "",
    val teacherName: String = "",
    val schoolName: String = "",
    val dateShamsi: String = "",
    val includeStudentNameField: Boolean = true,
    val includeStudentNumberField: Boolean = false,
    val instructions: String = "",
    val footerNote: String = ""
)

enum class StudioTextAlign(val code: String, val persianLabel: String) {
    RIGHT("RIGHT", "راست‌چین"),
    CENTER("CENTER", "وسط‌چین"),
    LEFT("LEFT", "چپ‌چین");

    companion object {
        fun fromCode(code: String?): StudioTextAlign =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RIGHT
    }
}

enum class StudioTextDirection(val code: String, val persianLabel: String) {
    RTL("RTL", "راست‌به‌چپ (فارسی)"),
    LTR("LTR", "چپ‌به‌راست (ریاضی/عدد)"),
    AUTO("AUTO", "خودکار");

    companion object {
        fun fromCode(code: String?): StudioTextDirection =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RTL
    }
}

data class StudioBlockFormat(
    val fontSizeSp: Float = 11.5f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val align: StudioTextAlign = StudioTextAlign.RIGHT,
    val direction: StudioTextDirection = StudioTextDirection.RTL,
    val spacingBeforeDp: Int = 4,
    val spacingAfterDp: Int = 6
)

enum class StudioBlockType(val code: String, val persianLabel: String) {
    HEADING("heading", "سرتیتر"),
    PARAGRAPH("paragraph", "متن و توضیح"),
    QUESTION("question", "سؤال تشریحی"),
    MULTIPLE_CHOICE("mcq", "سؤال چهارگزینه‌ای"),
    SHORT_ANSWER("short_answer", "کوتاه‌پاسخ"),
    LONG_ANSWER("long_answer", "پاسخ بلند"),
    FILL_IN_BLANK("fill_blank", "جای‌خالی"),
    MATCHING("matching", "وصل‌کردنی"),
    TRUE_FALSE("true_false", "درست / نادرست"),
    IMAGE("image", "تصویر"),
    TABLE("table", "جدول"),
    DIVIDER("divider", "خط جداکننده"),
    WRITING_AREA("writing_area", "فضای نوشتن"),
    MATH_EXPRESSION("math_expr", "عبارت ریاضی"),
    INSTRUCTION_BOX("instruction_box", "کادر راهنما"),
    PAGE_BREAK("page_break", "شکست صفحه");

    companion object {
        fun fromCode(code: String?): StudioBlockType =
            entries.firstOrNull { it.code == code } ?: PARAGRAPH
    }
}

data class StudioBlock(
    val id: String,
    val type: StudioBlockType,
    val text: String = "",
    val secondaryText: String = "",
    val answerKey: String = "",
    val teacherNote: String = "",
    val options: List<String> = emptyList(),
    val matchingPairs: List<Pair<String, String>> = emptyList(),
    val tableData: EducationalTableData? = null,
    val imageAssetId: Long? = null,
    val imagePath: String = "",
    val imageWidthFraction: Float = 0.65f,
    val imageRotation: Int = 0,
    val writingLines: Int = 3,
    val numberGridRows: Int = 0,
    val numberGridCols: Int = 0,
    val numberGridValues: List<String> = emptyList(),
    val shapeKind: String = "", // "", "triangle", "rectangle", "square", "circle", "clock", "fraction_bar", "number_line"
    val shapeParam1: String = "",
    val shapeParam2: String = "",
    val sourceQuestionId: Long? = null,
    val points: Float = 1f,
    val format: StudioBlockFormat = StudioBlockFormat()
)

enum class MathExerciseType(val code: String, val persianLabel: String) {
    ADDITION("addition", "جمع"),
    SUBTRACTION("subtraction", "تفریق"),
    MULTIPLICATION("multiplication", "ضرب"),
    DIVISION("division", "تقسیم"),
    PLACE_VALUE("place_value", "ارزش مکانی"),
    COMPARISON("comparison", "مقایسه عددها"),
    ORDERING("ordering", "مرتب‌سازی"),
    FRACTIONS("fractions", "کسرها"),
    GEOMETRY("geometry", "هندسه"),
    MEASUREMENT("measurement", "اندازه‌گیری"),
    TIME("time", "زمان و ساعت"),
    MONEY("money", "پول و مبادله"),
    WORD_PROBLEMS("word_problems", "مسئله کلامی"),
    PATTERNS("patterns", "الگویابی"),
    REASONING("reasoning", "استدلال و حل مسئله"),
    MISSING_NUMBER("missing_number", "جای خالی عددی"),
    SEQUENCES("sequences", "دنباله‌ها"),
    SIMPLE_EQUATIONS("simple_equations", "معادله ساده");

    companion object {
        fun fromCode(code: String?): MathExerciseType =
            entries.firstOrNull { it.code == code } ?: ADDITION
    }
}

data class MathGeneratorConfig(
    val exerciseType: MathExerciseType = MathExerciseType.ADDITION,
    val count: Int = 8,
    val minValue: Int = 1,
    val maxValue: Int = 99,
    val operandsCount: Int = 2,
    val allowRemainder: Boolean = false,
    val allowNegative: Boolean = false,
    val denominatorMax: Int = 8,
    val includeVectorDiagram: Boolean = true,
    val seed: Long = 1001L
)

data class VocabItem(
    val word: String,
    val meaning: String = "",
    val example: String = ""
)

data class ReadingMaterialData(
    val passageTitle: String = "",
    val passageText: String = "",
    val passageType: String = "داستان کوتاه",
    val readingLevel: String = "مناسب پایه",
    val vocabItems: List<VocabItem> = emptyList(),
    val sentenceOrderItems: List<String> = emptyList(),
    val mainIdeaPrompt: String = "پیام یا موضوع اصلی متن را در یک خط بنویسید.",
    val mainIdeaAnswer: String = "",
    val comprehensionQuestions: List<StudioBlock> = emptyList(),
    val fluencyTargetWpm: Int = 0,
    val teacherInstructions: String = "",
    val showWritingLines: Boolean = true
)

data class DictationMissingItem(
    val partialWord: String,
    val fullWord: String,
    val hint: String = ""
)

data class DictationChoiceItem(
    val prompt: String,
    val options: List<String>,
    val correctWord: String
)

data class DictationGroupItem(
    val groupTitle: String,
    val words: List<String>
)

data class DictationMaterialData(
    val mode: String = "word_list", // word_list, sentence_list, passage, missing_letter, correct_word, classification
    val lessonTitle: String = "",
    val chapter: String = "",
    val difficulty: String = "متوسط",
    val wordList: List<String> = emptyList(),
    val sentences: List<String> = emptyList(),
    val passage: String = "",
    val missingLetterItems: List<DictationMissingItem> = emptyList(),
    val correctWordItems: List<DictationChoiceItem> = emptyList(),
    val classificationGroups: List<DictationGroupItem> = emptyList(),
    val vocabNotes: List<VocabItem> = emptyList(),
    val teacherReferenceNote: String = "",
    val examHideWords: Boolean = false
)

data class FlashcardItem(
    val id: String,
    val frontText: String,
    val backText: String,
    val hint: String = "",
    val example: String = "",
    val category: String = "",
    val teacherNote: String = "",
    val imageAssetId: Long? = null,
    val imagePath: String = ""
)

data class FlashcardSetData(
    val collectionTopic: String = "",
    val cards: List<FlashcardItem> = emptyList(),
    val includeFrontAndBackInPdf: Boolean = true,
    val showCutGuides: Boolean = true
)

enum class PosterElementKind(val code: String, val persianLabel: String) {
    TITLE("title", "تیتر اصلی"),
    TEXT("text", "متن"),
    SHAPE("shape", "شکل هندسی"),
    LINE("line", "خط"),
    BORDER_FRAME("border_frame", "کادر تزئینی"),
    IMAGE("image", "تصویر"),
    ICON("icon", "نشان/آیکون"),
    TABLE("table", "جدول"),
    NUMBERED_LIST("numbered_list", "فهرست شماره‌دار"),
    LABEL("label", "برچسب");

    companion object {
        fun fromCode(code: String?): PosterElementKind =
            entries.firstOrNull { it.code == code } ?: TEXT
    }
}

data class PosterElement(
    val id: String,
    val kind: PosterElementKind,
    val xFrac: Float = 0.08f,
    val yFrac: Float = 0.1f,
    val widthFrac: Float = 0.84f,
    val heightFrac: Float = 0.12f,
    val text: String = "",
    val fontSizeSp: Float = 15f,
    val bold: Boolean = true,
    val align: StudioTextAlign = StudioTextAlign.CENTER,
    val bgColorHex: String = "#FFFFFF",
    val textColorHex: String = "#003D33",
    val borderColorHex: String = "#C9A23F",
    val shapeType: String = "rounded_rect", // rect, rounded_rect, circle, banner
    val iconName: String = "star", // star, school, book, check, trophy, heart, light
    val imageAssetId: Long? = null,
    val imagePath: String = "",
    val tableData: EducationalTableData? = null,
    val listItems: List<String> = emptyList(),
    val zIndex: Int = 0,
    val locked: Boolean = false,
    val rotationDeg: Float = 0f
)

data class PosterDesignData(
    val backgroundColorHex: String = "#FAFDFB",
    val frameStyle: String = "emerald_gold", // emerald_gold, clean_border, pastel_grid, none
    val elements: List<PosterElement> = emptyList()
)

enum class ClassroomActivityFormat(val code: String, val persianLabel: String) {
    GROUP_WORK("group_work", "کار گروهی"),
    MATCHING("matching", "تطبیق و جفت‌سازی"),
    CLASSIFICATION("classification", "دسته‌بندی و طبقه‌بندی"),
    QA_GAME("qa_game", "پرسش و پاسخ"),
    MEMORY("memory", "تقویت حافظه"),
    PUZZLE("puzzle", "معما و جدول فکری"),
    COMPETITION("competition", "مسابقه کلاسی"),
    PROBLEM_SOLVING("problem_solving", "حل مسئله"),
    ROLE_PLAY("role_play", "ایفای نقش"),
    PRACTICAL("practical", "فعالیت عملی و کاردستی");

    companion object {
        fun fromCode(code: String?): ClassroomActivityFormat =
            entries.firstOrNull { it.code == code } ?: GROUP_WORK
    }
}

data class ClassroomActivityData(
    val format: ClassroomActivityFormat = ClassroomActivityFormat.GROUP_WORK,
    val participationMode: String = "گروهی",
    val durationMinutes: Int = 20,
    val objective: String = "",
    val materialsNeeded: String = "",
    val instructions: String = "",
    val steps: List<String> = emptyList(),
    val evaluationCriteria: List<String> = emptyList(),
    val teacherNotes: String = "",
    val gameItems: List<String> = emptyList()
)

enum class EducationalTableType(val code: String, val persianLabel: String) {
    BLANK("blank", "جدول خام"),
    COMPARISON("comparison", "جدول مقایسه"),
    TIMETABLE("timetable", "جدول زمان‌بندی"),
    CLASSIFICATION("classification", "جدول طبقه‌بندی"),
    NUMBER_CHART("number_chart", "جدول اعداد"),
    VOCABULARY("vocabulary", "جدول واژگان"),
    PROGRESS("progress", "جدول پیشرفت"),
    READING_TRACKING("reading_tracking", "جدول پیگیری خواندن"),
    STUDENT_PRACTICE("student_practice", "جدول تمرین دانش‌آموز"),
    EVALUATION_CHART("evaluation_chart", "جدول ارزشیابی");

    companion object {
        fun fromCode(code: String?): EducationalTableType =
            entries.firstOrNull { it.code == code } ?: COMPARISON
    }
}

data class TableCellData(
    val row: Int,
    val col: Int,
    val rowSpan: Int = 1,
    val colSpan: Int = 1,
    val text: String = "",
    val isHeader: Boolean = false,
    val bgColorHex: String = "",
    val textColorHex: String = "#10221E",
    val align: StudioTextAlign = StudioTextAlign.CENTER,
    val bold: Boolean = false
)

data class EducationalTableData(
    val tableType: EducationalTableType = EducationalTableType.COMPARISON,
    val caption: String = "",
    val rows: Int = 4,
    val cols: Int = 3,
    val columnWeights: List<Float> = List(3) { 1f },
    val rowHeightsPt: List<Float> = List(4) { 30f },
    val borderColorHex: String = "#3D6053",
    val borderWidthPt: Float = 0.85f,
    val rtlLayout: Boolean = true,
    val cells: List<TableCellData> = emptyList()
) {
    fun cellAt(r: Int, c: Int): TableCellData? =
        cells.firstOrNull { it.row == r && it.col == c }

    fun coveringCell(r: Int, c: Int): TableCellData? =
        cells.firstOrNull { cell ->
            r in cell.row until (cell.row + cell.rowSpan.coerceAtLeast(1)) &&
                c in cell.col until (cell.col + cell.colSpan.coerceAtLeast(1))
        }
}

sealed class StudioPayload {
    data class WorksheetPayload(
        val blocks: List<StudioBlock> = emptyList(),
        val mathConfig: MathGeneratorConfig = MathGeneratorConfig()
    ) : StudioPayload()

    data class ReadingPayload(val reading: ReadingMaterialData = ReadingMaterialData()) : StudioPayload()
    data class DictationPayload(val dictation: DictationMaterialData = DictationMaterialData()) : StudioPayload()
    data class FlashcardPayload(val flashcardSet: FlashcardSetData = FlashcardSetData()) : StudioPayload()
    data class PosterPayload(val poster: PosterDesignData = PosterDesignData()) : StudioPayload()
    data class ActivityPayload(val activity: ClassroomActivityData = ClassroomActivityData()) : StudioPayload()
    data class TablePayload(val table: EducationalTableData = EducationalTableData()) : StudioPayload()
}

data class StudioProjectRecord(
    val id: Long = 0L,
    val title: String,
    val category: StudioContentCategory = StudioContentCategory.WORKSHEET,
    val editorKind: StudioEditorKind = category.defaultEditorKind,
    val status: String = "draft", // draft | completed
    val isFavorite: Boolean = false,
    val tags: List<String> = emptyList(),
    val metadata: StudioDocumentMetadata = StudioDocumentMetadata(title = title),
    val pageSettings: StudioPageSettings = StudioPageSettings(),
    val payload: StudioPayload = StudioPayload.WorksheetPayload(),
    val attachmentAssetIds: List<Long> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class StudioTemplateRecord(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: StudioContentCategory = StudioContentCategory.WORKSHEET,
    val editorKind: StudioEditorKind = category.defaultEditorKind,
    val isBuiltIn: Boolean = false,
    val gradeHint: String = "",
    val subjectHint: String = "",
    val metadata: StudioDocumentMetadata = StudioDocumentMetadata(title = title),
    val pageSettings: StudioPageSettings = StudioPageSettings(),
    val payloadJson: String = "{}",
    val attachmentAssetIds: List<Long> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class StudioAssetRecord(
    val id: Long = 0L,
    val displayName: String,
    val assetType: String, // "image" | "pdf_reference"
    val mimeType: String,
    val filePath: String,
    val sha256: String,
    val sizeBytes: Long,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val rotationDegrees: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

enum class StudioQualitySeverity { ERROR, WARNING }

data class StudioQualityIssue(
    val severity: StudioQualitySeverity,
    val field: String,
    val message: String
)

enum class StudioExportVersion(val code: String, val persianLabel: String) {
    STUDENT("student", "نسخه دانش‌آموز (بدون پاسخ‌نامه و یادداشت معلم)"),
    TEACHER("teacher", "نسخه معلم (همراه با پاسخ‌نامه و راهنما)")
}

data class StudioUndoHistory<T>(
    private val maxStates: Int = 40
) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun pushSnapshot(current: T) {
        if (undoStack.lastOrNull() == current) return
        undoStack.addLast(current)
        while (undoStack.size > maxStates) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(current: T): T? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeLast()
        redoStack.addLast(current)
        return prev
    }

    fun redo(current: T): T? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
