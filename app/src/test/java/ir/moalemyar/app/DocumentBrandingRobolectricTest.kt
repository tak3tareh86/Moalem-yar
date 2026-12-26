package ir.moalemyar.app

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.DocumentBrandingSettings
import ir.moalemyar.app.data.local.DocumentVisualPreset
import ir.moalemyar.app.data.local.IranianReportCardSubjectRow
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.MoalemYarDatabase
import ir.moalemyar.app.data.local.OfficialReportCardData
import ir.moalemyar.app.data.local.PersonalDocTemplateKind
import ir.moalemyar.app.data.local.StudentTermRemarks
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [ShadowTestPdfDocument::class])
class DocumentBrandingRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("moalemyar_doc_branding", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("exam_pdf_settings", Context.MODE_PRIVATE).edit().clear().commit()
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("moalemyar_doc_branding", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("exam_pdf_settings", Context.MODE_PRIVATE).edit().clear().commit()
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
    }

    @Test
    fun testSaveAndLoadRoundTrip() {
        val custom = DocumentBrandingSettings(
            schoolName = "دبستان شهید فهمیده",
            districtName = "ناحیه ۲",
            schoolYear = "۱۴۰۵-۱۴۰۶",
            teacherName = "زهرا رضایی",
            topOrgLine = "سربرگ اختصاصی",
            bismillahText = "به نام یگانه دانا",
            showBismillah = true,
            footerText = "چاپ اختصاصی کلاس سوم",
            showAppBrandingInFooter = true,
            teacherSignLabel = "امضای معلم راهنما",
            principalSignLabel = "تأیید مدیریت",
            parentSignLabel = "امضای اولیای گرامی",
            showPrincipalSign = false,
            showParentSign = true,
            reportCardTitle = "گزارش پیشرفت توصیفی",
            reportCardShowPhoto = false,
            reportCardShowAttendance = false,
            certificateBismillah = "به نام خدا",
            certificateTitle = "تقدیرنامه ویژه",
            certificateSubtitle = "با احترام",
            certificateLead = "تقدیم به دانش‌آموز برتر:",
            certificateDefaultBody = "سپاس از تلاش {نام_دانش_آموز} در {کلاس}",
            certificatePoem = "دانش تواناست",
            visualPreset = DocumentVisualPreset.MODERN_BLUE
        )
        DocumentBrandingRepository.save(context, custom)
        val loaded = DocumentBrandingRepository.load(context)
        assertEquals(custom, loaded)
    }

    @Test
    fun testProfileFallbackSchoolAndTeacher() {
        val feat = LocalFeatureRepository(context)
        feat.savePreference("teacher_school", "دبستان طلوع")
        feat.savePreference("teacher_name", "علی کریمی")
        val loaded = DocumentBrandingRepository.load(context)
        assertEquals("دبستان طلوع", loaded.schoolName)
        assertEquals("علی کریمی", loaded.teacherName)
    }

    @Test
    fun testPersonalTemplateSaveLoadDelete() {
        val s1 = DocumentBrandingSettings(
            schoolName = "مدرسه الف",
            visualPreset = DocumentVisualPreset.MINIMAL_BW
        )
        val s2 = DocumentBrandingSettings(
            schoolName = "مدرسه ب",
            visualPreset = DocumentVisualPreset.PRIMARY_WARM,
            certificateTitle = "لوح ستاره کلاس"
        )
        val t1 = DocumentBrandingRepository.saveTemplate(context, "چاپ سیاه‌وسفید", PersonalDocTemplateKind.EXAM, s1)
        val t2 = DocumentBrandingRepository.saveTemplate(context, "لوح دبستانی", PersonalDocTemplateKind.CERTIFICATE, s2)

        val list = DocumentBrandingRepository.loadTemplates(context)
        assertEquals(2, list.size)
        assertTrue(list.any { it.id == t1.id && it.settings.visualPreset == DocumentVisualPreset.MINIMAL_BW })
        assertTrue(list.any { it.id == t2.id && it.settings.certificateTitle == "لوح ستاره کلاس" })

        DocumentBrandingRepository.deleteTemplate(context, t1.id)
        val afterDelete = DocumentBrandingRepository.loadTemplates(context)
        assertEquals(1, afterDelete.size)
        assertEquals(t2.id, afterDelete.first().id)
    }

    @Test
    fun testFormatFooterAndPlaceholders() {
        val noBranding = DocumentBrandingSettings(
            schoolName = "",
            footerText = "",
            showAppBrandingInFooter = false
        )
        assertEquals("کارنامه", noBranding.formatFooter("کارنامه"))
        assertEquals("", noBranding.formatFooter(""))

        val customFooter = DocumentBrandingSettings(
            schoolName = "مدرسه نمونه",
            footerText = "واحد آموزش",
            showAppBrandingInFooter = false
        )
        assertEquals("واحد آموزش  •  گزارش", customFooter.formatFooter("گزارش"))
        assertFalse(customFooter.formatFooter("گزارش").contains("معلم‌یار"))

        val withApp = customFooter.copy(showAppBrandingInFooter = true)
        assertTrue(withApp.formatFooter("گزارش").contains("معلم‌یار"))

        val resolved = DocumentBrandingRepository.resolvePlaceholders(
            template = "تبریک به {نام_دانش_آموز} از {کلاس} ({پایه}) در {آموزشگاه} با تشکر {آموزگار} - {عنوان_تقدیر} - {تاریخ}",
            studentName = "سارا احمدی",
            classTitle = "سوم ب",
            grade = "سوم",
            schoolName = "نرجس",
            teacherName = "خانم مرادی",
            awardTitle = "اخلاق نمونه",
            dateShamsi = "۱۴۰۵/۱۰/۰۵"
        )
        assertEquals("تبریک به سارا احمدی از سوم ب (سوم) در نرجس با تشکر خانم مرادی - اخلاق نمونه - ۱۴۰۵/۱۰/۰۵", resolved)
    }

    @Test
    fun testReportCardAndCertificatePdfSmokeWithCustomBranding() {
        DocumentBrandingRepository.save(
            context,
            DocumentBrandingSettings(
                schoolName = "دبستان مهر",
                teacherName = "فاطمه حسینی",
                visualPreset = DocumentVisualPreset.PRIMARY_WARM,
                showBismillah = false,
                showPrincipalSign = false,
                showParentSign = false,
                reportCardShowPhoto = false,
                reportCardShowAttendance = false,
                footerText = "گزارش ویژه مدرسه مهر",
                showAppBrandingInFooter = false,
                certificateDefaultBody = "سپاس ویژه از {نام_دانش_آموز} بابت {عنوان_تقدیر}"
            )
        )

        val student = LocalStudent(
            id = 1L,
            classId = 1L,
            firstName = "امیر",
            lastName = "محمدی",
            parentName = "رضا محمدی",
            parentPhone = "09120000000",
            notes = "بسیار کوشا"
        )
        val card = OfficialReportCardData(
            student = student,
            classTitle = "چهارم الف",
            grade = "چهارم",
            schoolYear = "",
            presentCount = 18,
            absentCount = 1,
            lateCount = 0,
            excusedCount = 0,
            starCount = 5,
            subjectRows = emptyList(),
            readingWpmLatest = 110,
            iranianSubjectRows = listOf(
                IranianReportCardSubjectRow("ریاضی", "خیلی خوب", "خیلی خوب", 4, "تسلط عالی")
            ),
            termRemarks = StudentTermRemarks(generalComment = "پیشرفت چشمگیر")
        )

        val rcFile = File(context.cacheDir, "test_rc.pdf")
        TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
            context = context,
            destination = Uri.fromFile(rcFile),
            data = card,
            termTitle = "نوبت اول",
            teacherName = "",
            schoolName = ""
        )
        assertTrue(rcFile.exists() && rcFile.length() > 0)

        val batchFile = File(context.cacheDir, "test_rc_batch.pdf")
        TeacherPdfAndShareUtils.exportAllClassReportCardsPdf(
            context = context,
            destination = Uri.fromFile(batchFile),
            allCards = listOf(card),
            termTitle = "نوبت اول",
            teacherName = "",
            schoolName = ""
        )
        assertTrue(batchFile.exists() && batchFile.length() > 0)

        val certFile = File(context.cacheDir, "test_cert.pdf")
        TeacherPdfAndShareUtils.exportCertificatePdf(
            context = context,
            destination = Uri.fromFile(certFile),
            studentName = "امیر محمدی",
            classTitle = "چهارم الف",
            awardTitle = "پیشرفت ریاضی",
            description = "",
            dateShamsi = "۱۴۰۵/۱۰/۰۵",
            teacherName = "",
            schoolName = ""
        )
        assertTrue(certFile.exists() && certFile.length() > 0)
    }
}
