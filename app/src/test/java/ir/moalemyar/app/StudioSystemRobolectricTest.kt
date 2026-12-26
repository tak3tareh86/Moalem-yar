package ir.moalemyar.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ir.moalemyar.app.data.local.ClassroomActivityData
import ir.moalemyar.app.data.local.DictationMaterialData
import ir.moalemyar.app.data.local.EducationalTableData
import ir.moalemyar.app.data.local.FlashcardItem
import ir.moalemyar.app.data.local.FlashcardSetData
import ir.moalemyar.app.data.local.MathExerciseType
import ir.moalemyar.app.data.local.MathGeneratorConfig
import ir.moalemyar.app.data.local.MoalemYarDatabase
import ir.moalemyar.app.data.local.PosterDesignData
import ir.moalemyar.app.data.local.PosterElement
import ir.moalemyar.app.data.local.PosterElementKind
import ir.moalemyar.app.data.local.ReadingMaterialData
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioContentCategory
import ir.moalemyar.app.data.local.StudioDocumentMetadata
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioGeneratorsAndValidation
import ir.moalemyar.app.data.local.StudioJsonCodec
import ir.moalemyar.app.data.local.StudioPageOrientation
import ir.moalemyar.app.data.local.StudioPageSettings
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioQualitySeverity
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.data.local.TableCellData
import ir.moalemyar.app.util.StudioPdfExporter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [ShadowTestPdfDocument::class])
class StudioSystemRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: MoalemYarDatabase
    private lateinit var studioRepo: StudioRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
        db = MoalemYarDatabase.getInstance(context)
        studioRepo = StudioRepository(context)
    }

    @After
    fun tearDown() {
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
    }

    @Test
    fun testStudioDatabaseSeedingAndTemplates() {
        val templates = studioRepo.getTemplates(null)
        assertTrue("Built-in templates should be seeded", templates.isNotEmpty())

        val template = templates.first()
        val createdId = studioRepo.createProjectFromTemplate(template, "پروژه تستی")
        assertTrue(createdId > 0)

        val projects = studioRepo.getProjects()
        assertTrue("Projects list should contain created project", projects.isNotEmpty())

        val sampleProj = projects.first()
        assertNotNull(sampleProj.title)
        assertEquals(template.editorKind, sampleProj.editorKind)
    }

    @Test
    fun testStudioJsonCodecSerialization() {
        val blocks = listOf(
            StudioBlock(id = "b1", type = StudioBlockType.HEADING, text = "عنوان تستی آزمون ریاضی"),
            StudioBlock(id = "b2", type = StudioBlockType.PARAGRAPH, text = "لطفاً به دقت به سؤالات پاسخ دهید."),
            StudioBlock(id = "b3", type = StudioBlockType.QUESTION, text = "حاصل جمع ۲۳ و ۴۵ چقدر است؟", points = 3.5f),
            StudioBlock(id = "b4", type = StudioBlockType.MULTIPLE_CHOICE, text = "پایتخت ایران کدام شهر است؟", options = listOf("اصفهان", "تهران", "شیراز", "مشهد"))
        )
        val payload = StudioPayload.WorksheetPayload(blocks = blocks)
        val jsonString = StudioJsonCodec.encodePayload(payload)
        assertNotNull(jsonString)
        assertTrue(jsonString.contains("عنوان تستی آزمون ریاضی"))

        val decoded = StudioJsonCodec.decodePayload(jsonString, StudioEditorKind.WORKSHEET) as StudioPayload.WorksheetPayload
        assertEquals(4, decoded.blocks.size)
        assertEquals("عنوان تستی آزمون ریاضی", decoded.blocks[0].text)
        assertEquals(StudioBlockType.QUESTION, decoded.blocks[2].type)
        assertEquals(3.5f, decoded.blocks[2].points)
    }

    @Test
    fun testMathExerciseGeneratorsAllDomains() {
        val exerciseTypes = listOf(
            MathExerciseType.ADDITION,
            MathExerciseType.SUBTRACTION,
            MathExerciseType.MULTIPLICATION,
            MathExerciseType.DIVISION,
            MathExerciseType.FRACTIONS,
            MathExerciseType.GEOMETRY,
            MathExerciseType.MEASUREMENT,
            MathExerciseType.TIME,
            MathExerciseType.MONEY,
            MathExerciseType.WORD_PROBLEMS,
            MathExerciseType.PATTERNS,
            MathExerciseType.MISSING_NUMBER
        )

        for (exType in exerciseTypes) {
            val config = MathGeneratorConfig(exerciseType = exType, count = 5, minValue = 1, maxValue = 50, operandsCount = 2)
            val blocks = StudioGeneratorsAndValidation.generateMathBlocks(config)
            assertEquals("Exercise type $exType should generate requested count", 5, blocks.size)
            for (b in blocks) {
                assertNotNull("Block text must not be null", b.text)
                assertTrue("Block text must not be blank", b.text.isNotBlank())
            }
        }
    }

    @Test
    fun testQualityControlValidator() {
        // Valid project record
        val validProj = StudioProjectRecord(
            id = 1L,
            title = "کاربرگ استاندارد ریاضی چهارم",
            category = StudioContentCategory.WORKSHEET,
            editorKind = StudioEditorKind.WORKSHEET,
            payload = StudioPayload.WorksheetPayload(
                blocks = listOf(StudioBlock(id = "b1", type = StudioBlockType.QUESTION, text = "۱+۱=؟", points = 2.0f))
            ),
            pageSettings = StudioPageSettings(),
            metadata = StudioDocumentMetadata(title = "کاربرگ استاندارد ریاضی چهارم", subject = "ریاضی"),
            isFavorite = false,
            status = "completed",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        val reportValid = StudioGeneratorsAndValidation.validateProject(validProj)
        assertTrue("Valid project should have no critical errors", reportValid.none { it.severity == StudioQualitySeverity.ERROR })

        // Invalid project record (empty title, no blocks)
        val invalidProj = validProj.copy(
            id = 2L,
            title = "",
            metadata = StudioDocumentMetadata(title = ""),
            payload = StudioPayload.WorksheetPayload(blocks = emptyList())
        )
        val reportInvalid = StudioGeneratorsAndValidation.validateProject(invalidProj)
        assertTrue("Invalid project should report errors", reportInvalid.any { it.severity == StudioQualitySeverity.ERROR })
    }

    @Test
    fun testStudioPdfExporterExecution() {
        val templates = studioRepo.getTemplates(null)
        assertTrue(templates.isNotEmpty())
        val template = templates.first()
        val projId = studioRepo.createProjectFromTemplate(template, "کاربرگ تست پی‌دی‌اف")
        val proj = studioRepo.getProjectById(projId)
        assertNotNull(proj)

        val pdfFile = StudioPdfExporter.createPreviewFile(
            context = context,
            project = proj!!,
            version = StudioExportVersion.TEACHER
        )
        assertNotNull("Preview file must not be null", pdfFile)
        assertTrue("PDF file should exist", pdfFile.exists())
        assertTrue("PDF file should not be empty", pdfFile.length() > 0)
    }

    @Test
    fun testFlashcardPrintModesAndJsonRoundTrip() {
        val settings = StudioPageSettings(
            orientation = StudioPageOrientation.LANDSCAPE,
            flashcardGrid = "3x3",
            flashcardPrintMode = "foldable",
            flashcardDuplexFlip = "short_edge"
        )
        val encoded = StudioJsonCodec.encodePageSettings(settings)
        val decoded = StudioJsonCodec.decodePageSettings(encoded)
        assertEquals("foldable", decoded.flashcardPrintMode)
        assertEquals("short_edge", decoded.flashcardDuplexFlip)
        assertEquals("3x3", decoded.flashcardGrid)

        val longText = "این یک متن بسیار طولانی برای بررسی کوچک‌سازی خودکار اندازه قلم درون کادر فلش‌کارت است تا هیچ نوشته‌ای از مرز کارت بیرون نزند."
        val cards = (1..10).map { idx ->
            FlashcardItem(
                id = "c$idx",
                frontText = if (idx == 1) longText else "پرسش $idx",
                backText = if (idx == 1) longText else "پاسخ $idx",
                hint = "راهنما $idx",
                example = "مثال کاربردی $idx",
                category = "فصل ${idx % 3 + 1}"
            )
        }
        val fcPayload = StudioPayload.FlashcardPayload(
            FlashcardSetData(
                collectionTopic = "مجموعه تستی",
                includeFrontAndBackInPdf = true,
                showCutGuides = true,
                cards = cards
            )
        )
        val baseProj = StudioProjectRecord(
            id = 99L,
            title = "فلش‌کارت تستی",
            category = StudioContentCategory.FLASHCARD,
            editorKind = StudioEditorKind.FLASHCARD,
            payload = fcPayload,
            pageSettings = settings,
            metadata = StudioDocumentMetadata(title = "فلش‌کارت تستی")
        )

        val modes = listOf(
            "foldable" to StudioPageOrientation.PORTRAIT,
            "single" to StudioPageOrientation.PORTRAIT,
            "duplex" to StudioPageOrientation.PORTRAIT,
            "duplex" to StudioPageOrientation.LANDSCAPE
        )
        for ((mode, orient) in modes) {
            val variant = baseProj.copy(
                pageSettings = baseProj.pageSettings.copy(
                    flashcardPrintMode = mode,
                    orientation = orient,
                    flashcardDuplexFlip = if (orient == StudioPageOrientation.LANDSCAPE) "long_edge" else "short_edge"
                )
            )
            val file = StudioPdfExporter.createPreviewFile(context, variant, StudioExportVersion.TEACHER)
            assertNotNull("PDF must be created for $mode / $orient", file)
            assertTrue("PDF must exist and be non-empty for $mode / $orient", file.exists() && file.length() > 0)
        }
    }

    @Test
    fun testStage1To4ModelsCodecAndValidation() {
        // 1. Dictation examHideWords round-trip & strict active-mode validation
        val dictPayload = StudioPayload.DictationPayload(
            DictationMaterialData(
                mode = "passage",
                passage = "",
                wordList = listOf("سیب"),
                examHideWords = true
            )
        )
        val dictDecoded = StudioJsonCodec.decodePayload(
            StudioJsonCodec.encodePayload(dictPayload),
            StudioEditorKind.DICTATION
        ) as StudioPayload.DictationPayload
        assertTrue("examHideWords must persist", dictDecoded.dictation.examHideWords)

        val dictIssues = StudioGeneratorsAndValidation.validateProject(
            StudioProjectRecord(
                id = 10L,
                title = "املای آزمایشی",
                category = StudioContentCategory.DICTATION,
                editorKind = StudioEditorKind.DICTATION,
                payload = dictDecoded,
                pageSettings = StudioPageSettings(),
                metadata = StudioDocumentMetadata(title = "املای آزمایشی")
            ),
            context
        )
        assertTrue("Empty active dictation mode must fail validation", dictIssues.any { it.severity == StudioQualitySeverity.ERROR && it.field == "dictation" })

        // 2. Poster locked & rotationDeg round-trip & missing image + bounds validation
        val posterPayload = StudioPayload.PosterPayload(
            PosterDesignData(
                elements = listOf(
                    PosterElement(
                        id = "img1",
                        kind = PosterElementKind.IMAGE,
                        imagePath = "",
                        xFrac = 0.7f,
                        yFrac = 0.1f,
                        widthFrac = 0.5f,
                        heightFrac = 0.3f,
                        locked = true,
                        rotationDeg = 15f
                    )
                )
            )
        )
        val posterDecoded = StudioJsonCodec.decodePayload(
            StudioJsonCodec.encodePayload(posterPayload),
            StudioEditorKind.POSTER
        ) as StudioPayload.PosterPayload
        val el = posterDecoded.poster.elements.first()
        assertTrue("locked must persist", el.locked)
        assertEquals(15f, el.rotationDeg, 0.01f)

        val posterIssues = StudioGeneratorsAndValidation.validateProject(
            StudioProjectRecord(
                id = 11L,
                title = "پوستر آزمایشی",
                category = StudioContentCategory.POSTER,
                editorKind = StudioEditorKind.POSTER,
                payload = posterDecoded,
                pageSettings = StudioPageSettings(),
                metadata = StudioDocumentMetadata(title = "پوستر آزمایشی")
            ),
            context
        )
        assertTrue("Missing poster image must report error", posterIssues.any { it.field == "poster_img_0" && it.severity == StudioQualitySeverity.ERROR })
        assertTrue("Out-of-bounds poster element must report warning", posterIssues.any { it.field == "poster_bounds_0" && it.severity == StudioQualitySeverity.WARNING })

        // 3. Flashcard empty back & duplicate front validation
        val fcIssues = StudioGeneratorsAndValidation.validateProject(
            StudioProjectRecord(
                id = 12L,
                title = "فلش‌کارت آزمایشی",
                category = StudioContentCategory.FLASHCARD,
                editorKind = StudioEditorKind.FLASHCARD,
                payload = StudioPayload.FlashcardPayload(
                    FlashcardSetData(
                        cards = listOf(
                            FlashcardItem(id = "a", frontText = "واژه", backText = ""),
                            FlashcardItem(id = "b", frontText = "واژه", backText = "معنی")
                        )
                    )
                ),
                pageSettings = StudioPageSettings(),
                metadata = StudioDocumentMetadata(title = "فلش‌کارت آزمایشی")
            ),
            context
        )
        assertTrue("Should warn on empty back text", fcIssues.any { it.field == "cards_back" })
        assertTrue("Should warn on duplicate front text", fcIssues.any { it.field == "cards_dup" })

        // 4. Fractions dual-color addition & uncapped Multiplication
        val fractions = StudioGeneratorsAndValidation.generateMathBlocks(
            MathGeneratorConfig(exerciseType = MathExerciseType.FRACTIONS, count = 4, denominatorMax = 8, seed = 42L)
        )
        assertFalse("First fraction exercise (1-based idx=1) should be visual identification without +", fractions[0].shapeParam1.contains("+"))
        assertTrue("Second fraction exercise (1-based idx=2) should use dual-color param1 with +", fractions[1].shapeParam1.contains("+"))

        val mult = StudioGeneratorsAndValidation.generateMathBlocks(
            MathGeneratorConfig(exerciseType = MathExerciseType.MULTIPLICATION, count = 5, minValue = 15, maxValue = 25, seed = 7L)
        )
        assertEquals(5, mult.size)
        val asciiDigits: (String) -> Int = { s ->
            s.map { ch ->
                when (ch) {
                    in '۰'..'۹' -> ('0' + (ch - '۰'))
                    in '٠'..'٩' -> ('0' + (ch - '٠'))
                    else -> ch
                }
            }.joinToString("").toIntOrNull() ?: 0
        }
        assertTrue("Multiplication should respect minValue=15 for both factors", mult.all { asciiDigits(it.answerKey) in 225..625 })
    }

    @Test
    fun testStudioAllEditorsPdfExportSmoke() {
        val cases = listOf(
            StudioEditorKind.READING to StudioPayload.ReadingPayload(
                ReadingMaterialData(
                    passageTitle = "داستان بهار",
                    passageText = List(40) { "کلمه" }.joinToString(" "),
                    sentenceOrderItems = listOf("اول", "دوم", "سوم")
                )
            ),
            StudioEditorKind.DICTATION to StudioPayload.DictationPayload(
                DictationMaterialData(mode = "word_list", wordList = listOf("کتاب", "دفتر", "مداد"), examHideWords = true)
            ),
            StudioEditorKind.POSTER to StudioPayload.PosterPayload(
                PosterDesignData(
                    elements = listOf(
                        PosterElement(id = "t1", kind = PosterElementKind.TITLE, text = "عنوان پوستر", rotationDeg = -15f),
                        PosterElement(id = "n1", kind = PosterElementKind.NUMBERED_LIST, listItems = listOf("نکته ۱", "نکته ۲")),
                        PosterElement(
                            id = "tbl1",
                            kind = PosterElementKind.TABLE,
                            xFrac = 0.08f,
                            yFrac = 0.55f,
                            widthFrac = 0.84f,
                            heightFrac = 0.22f,
                            tableData = EducationalTableData(
                                caption = "جدول داخل پوستر",
                                rows = 5,
                                cols = 3,
                                cells = (0 until 5).flatMap { r ->
                                    (0 until 3).map { c ->
                                        TableCellData(r, c, text = "مقدار طولانی برای تست فشرده‌سازی جدول $r-$c", isHeader = r == 0)
                                    }
                                }
                            )
                        )
                    )
                )
            ),
            StudioEditorKind.ACTIVITY to StudioPayload.ActivityPayload(
                ClassroomActivityData(
                    objective = "همکاری گروهی",
                    steps = listOf("گام اول", "گام دوم"),
                    gameItems = listOf("کارت الف", "کارت ب", "کارت پ"),
                    evaluationCriteria = listOf("دقت", "مشارکت")
                )
            ),
            StudioEditorKind.TABLE to StudioPayload.TablePayload(
                EducationalTableData(
                    caption = "جدول آزمایشی",
                    rows = 4,
                    cols = 3,
                    columnWeights = listOf(1.2f, 1f, 0.8f),
                    rowHeightsPt = listOf(30f, 28f, 28f, 40f),
                    cells = listOf(
                        TableCellData(0, 0, text = "سرستون ۱", isHeader = true, bold = true),
                        TableCellData(0, 1, text = "سرستون ۲", isHeader = true, bold = true, colSpan = 2),
                        TableCellData(1, 0, text = "ادغام عمودی طولانی برای تست ارتفاع واقعی", rowSpan = 3),
                        TableCellData(1, 1, text = "متن چندخطی خیلی طولانی برای بررسی افزایش ارتفاع ردیف اول ادغام‌شده در جدول آموزشی"),
                        TableCellData(2, 1, text = "متن چندخطی خیلی طولانی برای بررسی افزایش ارتفاع ردیف دوم ادغام‌شده در جدول آموزشی")
                    )
                )
            )
        )

        for ((kind, payload) in cases) {
            val proj = StudioProjectRecord(
                id = 500L + kind.ordinal,
                title = "تست ${kind.persianLabel}",
                category = StudioContentCategory.WORKSHEET,
                editorKind = kind,
                payload = payload,
                pageSettings = StudioPageSettings(),
                metadata = StudioDocumentMetadata(title = "تست ${kind.persianLabel}")
            )
            val file = StudioPdfExporter.createPreviewFile(context, proj, StudioExportVersion.TEACHER)
            assertTrue("PDF must exist and be non-empty for $kind", file.exists() && file.length() > 0)
        }
    }
}
