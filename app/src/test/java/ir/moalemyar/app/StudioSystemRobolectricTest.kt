package ir.moalemyar.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ir.moalemyar.app.data.local.MathExerciseType
import ir.moalemyar.app.data.local.MathGeneratorConfig
import ir.moalemyar.app.data.local.MoalemYarDatabase
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioContentCategory
import ir.moalemyar.app.data.local.StudioDocumentMetadata
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioGeneratorsAndValidation
import ir.moalemyar.app.data.local.StudioJsonCodec
import ir.moalemyar.app.data.local.StudioPageSettings
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioQualitySeverity
import ir.moalemyar.app.data.local.StudioRepository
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
}
