package ir.moalemyar.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ir.moalemyar.app.data.local.AcademicMilestoneRecord
import ir.moalemyar.app.data.local.AcademicYearRecord
import ir.moalemyar.app.data.local.CalendarAttachmentsManager
import ir.moalemyar.app.data.local.CalendarEventRecord
import ir.moalemyar.app.data.local.CalendarFilterState
import ir.moalemyar.app.data.local.CalendarHolidayRecord
import ir.moalemyar.app.data.local.CalendarPlanningRepository
import ir.moalemyar.app.data.local.CalendarPriority
import ir.moalemyar.app.data.local.CalendarRecurrenceEndType
import ir.moalemyar.app.data.local.CalendarRecurrenceType
import ir.moalemyar.app.data.local.CalendarReminderConfigRecord
import ir.moalemyar.app.data.local.CalendarRepository
import ir.moalemyar.app.data.local.CalendarSourceModule
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.data.local.LocalBackupAndSecurity
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalRecordFactory
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.MoalemYarDatabase
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.data.local.RecurrenceEditScope
import ir.moalemyar.app.data.local.ReminderScheduler
import ir.moalemyar.app.data.local.StudentDossierRepository
import ir.moalemyar.app.data.local.StudentSupportPlanRecord
import ir.moalemyar.app.data.local.SupportPlanStatus
import ir.moalemyar.app.ui.theme.validateAndNormalizePersianDate
import ir.moalemyar.app.util.CalendarPdfAndCsvExporter
import ir.moalemyar.app.util.CalendarPdfReportType
import java.io.ByteArrayOutputStream
import java.io.File
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

@Implements(PdfDocument::class)
class ShadowTestPdfDocument {
    private var closed = false
    private val pageInfos = mutableListOf<PdfDocument.PageInfo>()

    @Implementation
    fun __constructor__() {
        closed = false
    }

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        check(!closed) { "document is closed!" }
        pageInfos += pageInfo
        val bmp = Bitmap.createBitmap(pageInfo.pageWidth.coerceAtLeast(1), pageInfo.pageHeight.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        return ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ClassParameter.from(Canvas::class.java, canvas),
            ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo)
        )
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        check(!closed) { "document is closed!" }
    }

    @Implementation
    fun getPages(): List<PdfDocument.PageInfo> = pageInfos.toList()

    @Implementation
    fun writeTo(out: OutputStream) {
        check(!closed) { "document is closed!" }
        val payload = "%PDF-1.4\n% Moalem-Yar Robolectric PDF Test Stream (${pageInfos.size} pages)\n%%EOF\n" +
            " ".repeat(600)
        out.write(payload.toByteArray(Charsets.US_ASCII))
    }

    @Implementation
    fun close() {
        closed = true
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [ShadowTestPdfDocument::class])
class CalendarSystemRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: MoalemYarDatabase
    private lateinit var calendarRepo: CalendarRepository
    private lateinit var planningRepo: CalendarPlanningRepository
    private lateinit var teacherRepo: LocalTeacherRepository
    private lateinit var opsRepo: LocalTeacherOpsRepository
    private lateinit var eduRepo: LocalEducationRepository
    private lateinit var toolsRepo: LocalClassToolsRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
        db = MoalemYarDatabase.getInstance(context)
        calendarRepo = CalendarRepository(context)
        planningRepo = CalendarPlanningRepository(context)
        teacherRepo = LocalTeacherRepository(context)
        opsRepo = LocalTeacherOpsRepository(context)
        eduRepo = LocalEducationRepository(context)
        toolsRepo = LocalClassToolsRepository(context)
    }

    @After
    fun tearDown() {
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
        CalendarAttachmentsManager.deleteAllForAppReset(context)
    }

    @Test
    fun testPersianLeapYearAndDateValidation() {
        // ۱۴۰۳ کبیسه است (اسفند ۳۰ روزه) و ۱۴۰۴ غیرکبیسه (اسفند ۲۹ روزه)
        assertTrue(PersianCalendarRecurrence.isPersianLeapYear(1403))
        assertFalse(PersianCalendarRecurrence.isPersianLeapYear(1404))

        val (validLeap, errLeap) = validateAndNormalizePersianDate("1403/12/30")
        assertEquals("1403/12/30", validLeap)
        assertNull(errLeap)

        val (invalidNonLeap, errNonLeap) = validateAndNormalizePersianDate("1404/12/30")
        assertNull(invalidNonLeap)
        assertNotNull(errNonLeap)

        // اعتبارسنجی بازه تاریخ و بازه ساعت
        assertNull(PersianCalendarRecurrence.validateDateRange("1405/07/01", "1405/07/10"))
        assertNotNull(PersianCalendarRecurrence.validateDateRange("1405/07/10", "1405/07/01"))
        assertNull(PersianCalendarRecurrence.validateTimeRange(false, "08:30", "09:15"))
        assertNotNull(PersianCalendarRecurrence.validateTimeRange(false, "10:00", "09:30"))
        assertNull(PersianCalendarRecurrence.validateTimeRange(true, "", ""))
    }

    @Test
    fun testRecurrenceEngineAndOccurrenceExceptions() {
        // ۱. ماهانه با روز ۳۱ -> در نیمه دوم سال به ۳۰ و اسفند غیرکبیسه به ۲۹ برش می‌خورد
        val monthlyEv = CalendarEventRecord(
            title = "جلسه ماهانه شورای آموزگاران",
            startDateShamsi = "1404/06/31",
            recurrenceType = CalendarRecurrenceType.MONTHLY.code,
            recurrenceEndType = CalendarRecurrenceEndType.COUNT.code,
            recurrenceCount = 8
        )
        val monthlyId = calendarRepo.saveEvent(monthlyEv)
        val savedMonthly = calendarRepo.getEventById(monthlyId)!!
        val monthlyOccs = PersianCalendarRecurrence.expandEventOccurrences(
            savedMonthly, "1404/06/01", "1404/12/29", emptyList()
        ).map { it.effectiveDate }
        assertTrue(monthlyOccs.contains("1404/06/31"))
        assertTrue(monthlyOccs.contains("1404/07/30"))
        assertTrue(monthlyOccs.contains("1404/12/29"))

        // ۲. سالانه از کبیسه ۱۴۰۳/۱۲/۳۰ به غیرکبیسه ۱۴۰۴/۱۲/۲۹
        val leapYearly = CalendarEventRecord(
            title = "بزرگداشت پایان سال",
            startDateShamsi = "1403/12/30",
            recurrenceType = CalendarRecurrenceType.YEARLY.code,
            recurrenceEndType = CalendarRecurrenceEndType.COUNT.code,
            recurrenceCount = 2
        )
        val leapOccs = PersianCalendarRecurrence.expandEventOccurrences(
            leapYearly, "1403/12/01", "1405/01/15", emptyList()
        ).map { it.effectiveDate }
        assertEquals(listOf("1403/12/30", "1404/12/29"), leapOccs)

        // ۳. روزهای منتخب هفته + THIS_ONLY skip + THIS_ONLY modify + THIS_AND_FUTURE split
        assertEquals(1, PersianCalendarRecurrence.persianWeekdayOneBased("1405/07/04")) // شنبه
        assertEquals(3, PersianCalendarRecurrence.persianWeekdayOneBased("1405/07/06")) // دوشنبه
        val wdEvent = CalendarEventRecord(
            title = "کارگاه ریاضی",
            startDateShamsi = "1405/07/04", // شنبه
            startTime = "10:00",
            endTime = "11:00",
            allDay = false,
            recurrenceType = CalendarRecurrenceType.SELECTED_WEEKDAYS.code,
            recurrenceDays = listOf(1, 3), // شنبه و دوشنبه
            recurrenceEndType = CalendarRecurrenceEndType.UNTIL_DATE.code,
            recurrenceEndDate = "1405/07/30"
        )
        val wdId = calendarRepo.saveEvent(wdEvent)
        // حذف فقط رخداد دوم (دوشنبه 1405/07/06)
        calendarRepo.skipOrDeleteEventOccurrence(wdId, "1405/07/06", RecurrenceEditScope.THIS_ONLY)
        // ویرایش فقط رخداد سوم (شنبه 1405/07/11)
        val fetched = calendarRepo.getEventById(wdId)!!
        calendarRepo.saveEvent(
            fetched.copy(title = "کارگاه ویژه ریاضی", startDateShamsi = "1405/07/11"),
            scope = RecurrenceEditScope.THIS_ONLY,
            occurrenceDateShamsi = "1405/07/11"
        )
        val rangeBeforeSplit = calendarRepo.getTimelineForRange("1405/07/01", "1405/07/15")
            .filter { it.sourceModule == CalendarSourceModule.EVENT && it.sourceId == wdId }
        assertFalse(rangeBeforeSplit.any { it.dateShamsi == "1405/07/06" })
        assertTrue(rangeBeforeSplit.any { it.dateShamsi == "1405/07/11" && it.title == "کارگاه ویژه ریاضی" })

        // تقسیم سری از شنبه 1405/07/18 به بعد
        val newSeriesId = calendarRepo.saveEvent(
            fetched.copy(title = "کارگاه ریاضی مرحله دوم", startDateShamsi = "1405/07/18"),
            scope = RecurrenceEditScope.THIS_AND_FUTURE,
            occurrenceDateShamsi = "1405/07/18"
        )
        assertTrue(newSeriesId != wdId)
        val afterSplit = calendarRepo.getTimelineForRange("1405/07/01", "1405/07/25")
            .filter { it.sourceModule == CalendarSourceModule.EVENT }
        assertTrue(afterSplit.any { it.sourceId == wdId && it.dateShamsi == "1405/07/04" })
        assertTrue(afterSplit.any { it.sourceId == newSeriesId && it.dateShamsi >= "1405/07/18" && it.title == "کارگاه ریاضی مرحله دوم" })

        // حذف کل سری جدید
        calendarRepo.skipOrDeleteEventOccurrence(newSeriesId, "1405/07/18", RecurrenceEditScope.ENTIRE_SERIES)
        assertNull(calendarRepo.getEventById(newSeriesId))
    }

    @Test
    fun testConflictDetectionLogic() {
        val c1 = CalendarEventRecord(
            title = "کلاس جبرانی",
            startDateShamsi = "1405/08/05",
            startTime = "09:00",
            endTime = "10:00",
            allDay = false
        )
        calendarRepo.saveEvent(c1)

        // هم‌پوشانی جزئی
        val partial = calendarRepo.checkEventConflicts(null, "1405/08/05", "09:30", "10:30", false)
        assertEquals(1, partial.size)

        // هم‌پوشانی دقیق
        val exact = calendarRepo.checkEventConflicts(null, "1405/08/05", "09:00", "10:00", false)
        assertEquals(1, exact.size)

        // مجاورت بدون هم‌پوشانی (۱۰:۰۰ تا ۱۱:۰۰)
        val adjacent = calendarRepo.checkEventConflicts(null, "1405/08/05", "10:00", "11:00", false)
        assertTrue(adjacent.isEmpty())

        // تمام‌روز بدون ساعت -> بدون هشدار تداخل ساعتی
        val allDay = calendarRepo.checkEventConflicts(null, "1405/08/05", "", "", true)
        assertTrue(allDay.isEmpty())
    }

    @Test
    fun testDatabaseSchemaAndSeededCategories() {
        val tables = db.readableDatabase.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table'", null
        ).use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }
        val expected = listOf(
            "calendar_custom_categories", "calendar_event_exceptions",
            "calendar_event_reminders", "calendar_event_attachments",
            "calendar_holidays", "calendar_academic_years", "calendar_academic_milestones",
            "calendar_weekly_templates", "calendar_weekly_template_items"
        )
        expected.forEach { assertTrue("Missing table $it", it in tables) }

        val cats = planningRepo.getCategories()
        assertTrue("Expected at least 11 seeded categories", cats.size >= 11)
        assertTrue(cats.any { it.title == "تدریس" && it.isDefault })
    }

    @Test
    fun testUnifiedTimelineReadsAllModulesWithoutPrivacyLeaks() {
        val classId = teacherRepo.addClass("پنجم الف", "پنجم", "1405-1406")
        val stuId = teacherRepo.addStudent(
            classId = classId,
            firstName = "پارسا",
            lastName = "محمدی",
            parentName = "حسین محمدی",
            parentPhone = "09123456789"
        )
        // ثبت پرونده سلامت حساس که هرگز نباید در تقویم ظاهر شود
        db.insert(
            "student_health_profiles",
            LocalRecordFactory.values(
                "student_id" to stuId,
                "medical_conditions" to "SECRET_HEALTH_DIAGNOSIS_DO_NOT_LEAK",
                "emergency_info" to "SECRET_EMERGENCY_CLINICAL",
                "health_notes" to "CONFIDENTIAL_CLINICAL_NOTE",
                "updated_at" to System.currentTimeMillis()
            )
        )

        // ۱. زنگ هفتگی (شنبه = روز ۱ هفته = 1405/07/04)
        toolsRepo.addWeeklyLesson(classId, 1, 1, "ریاضی", "08:00", "08:45", "کلاس ۱۰۲", "تمرین فصل اول")
        // ۲. آزمون
        eduRepo.saveExamWithQuestions(null, classId, "آزمون فصل ۲ ریاضی", "ریاضی", "1405/07/04", 45, "", emptyList())
        // ۳. تکلیف
        eduRepo.addAssignment(classId, "حل تمرین صفحه ۱۴", "ریاضی", "تکلیف هفتگی", "1405/07/04")
        // ۴. طرح درس
        eduRepo.saveLessonPlan(null, classId, "طرح درس کسرها", "ریاضی", "1405/07/04", "درک کسر", "", "")
        // ۵. ارتباط با اولیا (با موضوع و پیگیری)
        opsRepo.saveCommunicationLog(null, stuId, "حسین محمدی", "تلفن", "بررسی پیشرفت ریاضی", "جزئیات تماس", "1405/07/04", "follow_up")
        // ۶. برنامه حمایتی دانش‌آموز
        StudentDossierRepository(context).saveSupportPlan(
            StudentSupportPlanRecord(
                id = 0L, studentId = stuId, subjectOrArea = "تقویت خواندن",
                learningNeed = "", initialObservation = "", targetObjective = "",
                plannedActivities = "", startDate = "1405/07/01", reviewDate = "1405/07/04",
                expectedOutcome = "", actualOutcome = "", teacherNotes = "",
                status = SupportPlanStatus.IN_PROGRESS, beforeMetric = "", afterMetric = "",
                createdAt = 0L, updatedAt = 0L
            )
        )
        // ۷. یادآور
        val remMillis = PersianCalendarRecurrence.toEpochMillis("1405/07/04", "13:00")!!
        teacherRepo.addReminder("یادآور جلسه اولیا", remMillis, "آماده‌سازی پرونده", "جلسات", "none", "high")
        // ۸. کار معلم
        planningRepo.saveExtendedTask(null, "تصحیح برگه‌های املا", "", CalendarPriority.URGENT.code, "1405/07/04", "15:00", "تصحیح", classId, "فارسی", "")
        // ۹. رویداد تقویم
        calendarRepo.saveEvent(CalendarEventRecord(title = "گردهمایی اولیا", startDateShamsi = "1405/07/04", startTime = "16:30", endTime = "17:30", allDay = false, classId = classId))
        // ۱۰. تعطیلی سفارشی و ۱۱. نقطه عطف
        planningRepo.saveCustomHoliday(CalendarHolidayRecord(title = "اردوی پاییزی", dateShamsi = "1405/07/04", holidayType = "important"))
        val ay = planningRepo.ensureDefaultAcademicYear(1405)
        planningRepo.saveAcademicMilestone(AcademicMilestoneRecord(academicYearId = ay.id, goalType = "annual", title = "آغاز نیمسال اول", targetDateShamsi = "1405/07/04"))

        val dayEntries = calendarRepo.getTimelineForRange("1405/07/04", "1405/07/04", activeClassIdFilter = classId, includeAllClasses = true)
        val presentModules = dayEntries.map { it.sourceModule }.toSet()

        assertTrue(CalendarSourceModule.WEEKLY_LESSON in presentModules)
        assertTrue(CalendarSourceModule.EXAM in presentModules)
        assertTrue(CalendarSourceModule.ASSIGNMENT in presentModules)
        assertTrue(CalendarSourceModule.LESSON_PLAN in presentModules)
        assertTrue(CalendarSourceModule.PARENT_COMMUNICATION in presentModules)
        assertTrue(CalendarSourceModule.SUPPORT_PLAN in presentModules)
        assertTrue(CalendarSourceModule.REMINDER in presentModules)
        assertTrue(CalendarSourceModule.TASK in presentModules)
        assertTrue(CalendarSourceModule.EVENT in presentModules)
        assertTrue(CalendarSourceModule.HOLIDAY in presentModules)
        assertTrue(CalendarSourceModule.MILESTONE in presentModules)

        // بررسی عدم نشت اطلاعات حساس سلامت یا شماره تلفن اولیا
        val dumpedText = dayEntries.joinToString("\n") { "${it.title} ${it.subtitle} ${it.notes}" }
        assertFalse(dumpedText.contains("SECRET_HEALTH_DIAGNOSIS"))
        assertFalse(dumpedText.contains("SECRET_EMERGENCY_CLINICAL"))
        assertFalse(dumpedText.contains("09123456789"))

        // جستجو و فیلتر
        val urgentOnly = calendarRepo.getTimelineForRange(
            "1405/07/04", "1405/07/04",
            filter = CalendarFilterState(priority = CalendarPriority.URGENT.code)
        )
        assertEquals(1, urgentOnly.size)
        assertEquals("تصحیح برگه‌های املا", urgentOnly.first().title)
    }

    @Test
    fun testPlanningTemplatesPostponeAndHolidays() {
        val ay1 = planningRepo.saveAcademicYear(AcademicYearRecord(title = "1405-1406", startDateShamsi = "1405/07/01", endDateShamsi = "1406/03/31", isActive = true))
        val ay2 = planningRepo.saveAcademicYear(AcademicYearRecord(title = "1406-1407", startDateShamsi = "1406/07/01", endDateShamsi = "1407/03/31", isActive = false))
        assertTrue(planningRepo.getAcademicYears().size >= 2)
        planningRepo.setActiveAcademicYear(ay2)
        assertEquals(ay2, planningRepo.getAcademicYears().first { it.isActive }.id)
        planningRepo.setActiveAcademicYear(ay1)

        // الگوهای هفتگی و کپی هفته قبل
        calendarRepo.saveEvent(CalendarEventRecord(title = "شورای صبحگاهی", startDateShamsi = "1405/07/03", startTime = "07:45", endTime = "08:00", allDay = false))
        val weekEntries = calendarRepo.getTimelineForRange("1405/07/03", "1405/07/09")
        val tplId = planningRepo.saveWeeklyTemplateFromEntries("الگوی استاندارد مهر", "", "1405/07/03", weekEntries)
        val applied = planningRepo.applyWeeklyTemplateToWeek(tplId, "1405/07/17")
        assertTrue(applied >= 1)
        val duplicated = calendarRepo.duplicatePreviousWeek("1405/07/10")
        assertTrue(duplicated >= 1)

        // تعویق کار و ثبت postpone_from_date
        val tId = planningRepo.saveExtendedTask(null, "چاپ کاربرگ", "", "high", "1405/07/04", "", "کار شخصی")
        assertTrue(planningRepo.postponeTaskToDate(tId, "1405/07/08"))
        val task = calendarRepo.getExtendedTasks().first { it.id == tId }
        assertEquals("1405/07/08", task.dueDateShamsi)
        assertEquals("1405/07/04", task.postponedFromDate)

        // مخفی‌سازی تعطیلی رسمی در تقویم محلی (01/01 آغاز عید نوروز)
        planningRepo.toggleHideOfficialHoliday("1405/01/01", "آغاز عید نوروز", true)
        val holSummaryHidden = planningRepo.getDayHolidaysSummary("1405/01/01")
        assertFalse("آغاز عید نوروز" in holSummaryHidden.officialHolidayTitles)
        planningRepo.toggleHideOfficialHoliday("1405/01/01", "آغاز عید نوروز", false)
        val holSummaryVisible = planningRepo.getDayHolidaysSummary("1405/01/01")
        assertTrue("آغاز عید نوروز" in holSummaryVisible.officialHolidayTitles)
    }

    @Test
    fun testPdfCsvExportsAndReminderTriggerMath() {
        val evId = calendarRepo.saveEvent(
            CalendarEventRecord(
                title = "جلسه ارزشیابی توصیفی",
                startDateShamsi = "1405/08/10",
                startTime = "10:30",
                endTime = "11:30",
                allDay = false,
                location = "دفتر دبستان"
            ),
            reminderConfigs = listOf(
                CalendarReminderConfigRecord(offsetMinutes = 30, label = "۳۰ دقیقه قبل"),
                CalendarReminderConfigRecord(offsetMinutes = 1440, label = "۱ روز قبل")
            )
        )
        val configs = planningRepo.getReminderConfigs("event", evId)
        assertEquals(2, configs.size)

        val expectedEventStart = PersianCalendarRecurrence.toEpochMillis("1405/08/10", "10:30")!!
        val computed30Min = ReminderScheduler.computeTriggerMillis(configs.first { it.offsetMinutes == 30 }, "1405/08/10", "10:30")!!
        assertEquals(expectedEventStart - 30 * 60_000L, computed30Min)

        val entries = calendarRepo.getTimelineForRange("1405/08/01", "1405/08/30")
        val rev = calendarRepo.computeMonthlyReview(1405, 8)
        val pdfOut = ByteArrayOutputStream()
        CalendarPdfAndCsvExporter.exportSchedulePdf(
            context = context,
            destination = null,
            reportType = CalendarPdfReportType.MONTHLY,
            title = "گزارش آبان",
            subtitle = "۱ مورد",
            rangeStartShamsi = "1405/08/01",
            rangeEndShamsi = "1405/08/30",
            entries = entries,
            monthlyReview = rev,
            schoolName = "دبستان نمونه",
            teacherName = "خانم کریمی",
            academicYearTitle = "1405-1406",
            outputStream = pdfOut
        )
        val pdfBytes = pdfOut.toByteArray()
        assertTrue(pdfBytes.size > 500)
        assertEquals("%PDF", String(pdfBytes, 0, 4))

        val csvOut = ByteArrayOutputStream()
        CalendarPdfAndCsvExporter.exportTimelineCsv(context, null, entries, outputStream = csvOut)
        val csvText = csvOut.toString("UTF-8")
        assertTrue(csvText.startsWith("\uFEFF"))
        assertTrue(csvText.contains("جلسه ارزشیابی توصیفی"))
    }

    @Test
    fun testFactoryResetAndDocumentVaultIsolation() {
        val vaultMarkerFile = File(File(context.filesDir, "secure_vault").apply { mkdirs() }, "keep_vault.bin")
        vaultMarkerFile.writeText("vault_data")

        val evId = calendarRepo.saveEvent(CalendarEventRecord(title = "رویداد موقت", startDateShamsi = "1405/07/05"))
        val calDocDir = File(CalendarAttachmentsManager.rootDir(context), "event_$evId").apply { mkdirs() }
        File(calDocDir, "sample.txt").writeText("attachment")

        LocalBackupAndSecurity(context).resetAppToFactoryState(LocalAppLock(context))

        // فایل‌های پیوست تقویم پاک شده‌اند، ولی گاوصندوق مستقل دست‌نخورده باقی می‌ماند
        assertFalse(calDocDir.exists())
        assertTrue(vaultMarkerFile.exists())
        vaultMarkerFile.delete()
    }
}
