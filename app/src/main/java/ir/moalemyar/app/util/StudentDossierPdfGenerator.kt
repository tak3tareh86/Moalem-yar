package ir.moalemyar.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.DossierReportOptions
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * مولد رسمی PDF چندصفحه‌ای پرونده دانش‌آموز با چیدمان راست‌به‌چپ، فونت وزیرمتن، کادر دوتایی معلم‌یار،
 * فیلترهای سال/درس/بازه تاریخ و شماره‌گذاری دقیق «صفحه X از Y».
 * اطلاعات سلامت محرمانه به صورت پیش‌فرض در خروجی حذف می‌شود مگر با تأیید صریح آموزگار.
 */
object StudentDossierPdfGenerator {

    fun exportDossierPdf(
        context: Context,
        destination: Uri,
        dossier: StudentComprehensiveDossier,
        options: DossierReportOptions,
        teacherName: String,
        schoolName: String,
        dateShamsi: String,
        outputStream: OutputStream? = null
    ) {
        val sections = buildReportSections(dossier, options)
        val branding = DocumentBrandingRepository.load(context)
        val photo = StudentPhotoUtils.loadBitmap(dossier.identity.photoPath)
        val logoBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.logoImagePath, 220)
        val sigBitmap = DocumentBrandingRepository.loadBrandingBitmap(branding.signatureImagePath, 260)
        try {
            renderPdf(
                context = context,
                destination = destination,
                dossier = dossier,
                options = options,
                sections = sections,
                branding = branding,
                studentPhoto = photo,
                logoBitmap = logoBitmap,
                sigBitmap = sigBitmap,
                teacherName = teacherName,
                schoolName = schoolName,
                dateShamsi = dateShamsi,
                outputStream = outputStream
            )
        } finally {
            photo?.recycle()
            logoBitmap?.recycle()
            sigBitmap?.recycle()
        }
    }

    fun createTempDossierPdfFile(
        context: Context,
        dossier: StudentComprehensiveDossier,
        options: DossierReportOptions,
        teacherName: String,
        schoolName: String,
        dateShamsi: String
    ): File {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "dossier_${dossier.identity.studentId}_${System.currentTimeMillis()}.pdf")
        try {
            FileOutputStream(file).use { out ->
                exportDossierPdf(
                    context = context,
                    destination = Uri.EMPTY,
                    dossier = dossier,
                    options = options,
                    teacherName = teacherName,
                    schoolName = schoolName,
                    dateShamsi = dateShamsi,
                    outputStream = out
                )
            }
            return file
        } catch (t: Throwable) {
            runCatching { file.delete() }
            throw t
        }
    }

    fun shareDossierPdf(
        context: Context,
        dossier: StudentComprehensiveDossier,
        options: DossierReportOptions,
        teacherName: String,
        schoolName: String,
        dateShamsi: String
    ) {
        val file = createTempDossierPdfFile(context, dossier, options, teacherName, schoolName, dateShamsi)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val fullName = "${dossier.identity.firstName} ${dossier.identity.lastName}".trim()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "گزارش پرونده دانش‌آموز: $fullName")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ارسال گزارش PDF پرونده دانش‌آموز"))
    }

    fun printDossierPdf(
        context: Context,
        dossier: StudentComprehensiveDossier,
        options: DossierReportOptions,
        teacherName: String,
        schoolName: String,
        dateShamsi: String
    ) {
        val file = createTempDossierPdfFile(context, dossier, options, teacherName, schoolName, dateShamsi)
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("سرویس چاپ در این دستگاه در دسترس نیست.")
        val fullName = "${dossier.identity.firstName} ${dossier.identity.lastName}".trim()
        val jobName = "پرونده_$fullName"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("dossier_${dossier.identity.studentId}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                val pfd = destination ?: run {
                    callback?.onWriteFailed("مقصد چاپ در دسترس نیست.")
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(pfd.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onWriteCancelled()
                    } else {
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    }
                } catch (t: Throwable) {
                    callback?.onWriteFailed(t.message ?: "خطا در آماده‌سازی چاپ")
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun buildReportSections(
        dossier: StudentComprehensiveDossier,
        options: DossierReportOptions
    ): List<Pair<String, String>> {
        val id = dossier.identity
        val yearFilter = options.academicYearFilter.toAsciiDigits().trim()
        val subjFilter = options.subjectFilter.trim()
        val fromDate = options.fromDateShamsi.toAsciiDigits().trim()
        val toDate = options.toDateShamsi.toAsciiDigits().trim()

        fun matchesDate(dateStr: String): Boolean {
            val d = dateStr.toAsciiDigits().trim()
            if (d.isBlank()) return fromDate.isBlank() && toDate.isBlank()
            if (fromDate.isNotBlank() && d < fromDate) return false
            if (toDate.isNotBlank() && d > toDate) return false
            return true
        }

        fun matchesSubj(text: String): Boolean =
            subjFilter.isBlank() || text.contains(subjFilter, ignoreCase = true)

        val list = mutableListOf<Pair<String, String>>()

        if (options.includeIdentity) {
            val lines = buildList {
                add("نام و نام خانوادگی: ${id.firstName} ${id.lastName}")
                if (id.gender.isNotBlank()) add("جنسیت: ${id.gender}")
                if (id.birthDate.isNotBlank()) add("تاریخ تولد: ${id.birthDate.toPersianDigits()}")
                if (id.birthPlace.isNotBlank()) add("محل تولد: ${id.birthPlace}")
                if (id.nationalId.isNotBlank()) add("کد ملی: ${id.nationalId.toPersianDigits()}")
                if (id.studentCode.isNotBlank()) add("شناسه دانش‌آموزی: ${id.studentCode.toPersianDigits()}")
                add("کلاس و پایه فعلی: ${dossier.currentClass.title} — ${dossier.currentClass.grade} (سال ${id.academicYear.ifBlank { dossier.currentClass.schoolYear }.toPersianDigits()})")
                if (id.studentNumber.isNotBlank()) add("شماره دانش‌آموز در کلاس: ${id.studentNumber.toPersianDigits()}")
                if (id.enrollmentDate.isNotBlank()) add("تاریخ ثبت‌نام: ${id.enrollmentDate.toPersianDigits()}")
                add("وضعیت تحصیلی: ${id.enrollmentStatus}")
                if (id.previousSchool.isNotBlank() || id.previousGrade.isNotBlank()) {
                    add("مدرسه/پایه قبلی: ${id.previousSchool.ifBlank { "—" }} (${id.previousGrade.ifBlank { "—" }})")
                }
                if (id.homeAddress.isNotBlank()) add("نشانی منزل: ${id.homeAddress} ${if (id.postalCode.isNotBlank()) "• کد پستی: ${id.postalCode.toPersianDigits()}" else ""}")
                if (id.notes.isNotBlank()) add("توضیحات فردی: ${id.notes}")
                val filteredEnrollments = dossier.enrollments.filter {
                    yearFilter.isBlank() || it.academicYear.toAsciiDigits() == yearFilter
                }
                if (filteredEnrollments.isNotEmpty()) {
                    add("سابقه دوره‌های ثبت‌نام:")
                    filteredEnrollments.forEach { e ->
                        add("  • ${e.academicYear.toPersianDigits()} — کلاس ${e.classTitle} (${e.gradeLevel}) | ${e.status}" +
                            if (e.transferDate.isNotBlank()) " | انتقال: ${e.transferDate.toPersianDigits()}" else "")
                    }
                }
            }
            list += "۱. مشخصات هویتی و سوابق ثبت‌نام" to lines.joinToString("\n")
        }

        if (options.includeGuardians) {
            val body = if (dossier.guardians.isEmpty()) {
                "ولی یا سرپرستی برای این دانش‌آموز ثبت نشده است."
            } else {
                dossier.guardians.mapIndexed { idx, g ->
                    val flags = buildList {
                        if (g.isPrimary) add("ولی اصلی")
                        if (g.isEmergencyContact) add("تماس اضطراری")
                    }.joinToString(" • ")
                    buildString {
                        append("${(idx + 1).toPersianDigits()}. ${g.fullName} (${g.relationship})")
                        if (flags.isNotBlank()) append(" [$flags]")
                        if (g.mobilePhone.isNotBlank()) append("\n   همراه: ${g.mobilePhone.toPersianDigits()}")
                        if (g.altPhone.isNotBlank()) append(" | جایگزین: ${g.altPhone.toPersianDigits()}")
                        if (g.homeWorkPhone.isNotBlank()) append(" | ثابت: ${g.homeWorkPhone.toPersianDigits()}")
                        if (g.occupation.isNotBlank()) append("\n   شغل: ${g.occupation}")
                        if (g.preferredContactMethod.isNotBlank()) append(" • روش ترجیحی: ${g.preferredContactMethod}")
                        if (g.address.isNotBlank()) append("\n   نشانی: ${g.address}")
                        if (g.notes.isNotBlank()) append("\n   توضیحات: ${g.notes}")
                    }
                }.joinToString("\n\n")
            }
            list += "۲. اطلاعات اولیا و سرپرستان" to body
        }

        if (options.includeLearningAndSkills) {
            val lp = dossier.learningProfile
            val skills = dossier.subjectSkills.filter {
                (yearFilter.isBlank() || it.academicYear.toAsciiDigits() == yearFilter) && matchesSubj(it.subjectName)
            }
            val lines = buildList {
                if (lp.learningStrengths.isNotBlank()) add("نقاط قوت یادگیری: ${lp.learningStrengths}")
                if (lp.learningDifficulties.isNotBlank()) add("نیازها و دشواری‌های یادگیری: ${lp.learningDifficulties}")
                if (lp.preferredActivities.isNotBlank()) add("فعالیت‌های مورد علاقه: ${lp.preferredActivities}")
                if (lp.practiceAreas.isNotBlank()) add("زمینه‌های نیازمند تمرین: ${lp.practiceAreas}")
                if (lp.specialInterests.isNotBlank()) add("علایق و استعدادهای ویژه: ${lp.specialInterests}")
                if (lp.participationNotes.isNotBlank()) add("مشارکت کلاسی: ${lp.participationNotes}")
                if (lp.engagementNotes.isNotBlank()) add("توجه و پیگیری: ${lp.engagementNotes}")
                if (lp.learningGoals.isNotBlank()) add("اهداف کوتاه‌مدت یادگیری: ${lp.learningGoals}")
                if (skills.isNotEmpty()) {
                    add("\nمهارت‌های دروس:")
                    skills.forEach { sk ->
                        add("• ${sk.subjectName}: سطح «${sk.skillLevel}» (${sk.progressTrend})" +
                            (if (sk.observations.isNotBlank()) " — ${sk.observations}" else "") +
                            (if (sk.followUpDate.isNotBlank()) " [پیگیری: ${sk.followUpDate.toPersianDigits()}]" else ""))
                    }
                }
            }
            list += "۳. پروفایل آموزشی و مهارت دروس" to
                if (lines.isEmpty()) "اطلاعاتی مطابق فیلتر انتخابی ثبت نشده است." else lines.joinToString("\n")
        }

        if (options.includeAcademicsAndReportCard) {
            val base = dossier.baseDossier
            val evals = base.evaluations.filter { matchesSubj(it.subject) && matchesDate(it.dateShamsi) }
            val exams = base.examResults.filter { matchesSubj(it.subject) && matchesDate(it.examDateShamsi) }
            val tasks = base.assignments.filter { matchesSubj(it.subject) && matchesDate(it.dueDateShamsi) }
            val reads = base.readingChecks.filter { matchesDate(it.dateShamsi) }
            val lines = buildList {
                add("خلاصه کارنامه رسمی:")
                base.reportCard.iranianSubjectRows
                    .filter { matchesSubj(it.subject) }
                    .forEach { row ->
                        add("  • ${row.subject}: نوبت اول [${row.term1Level.ifBlank { "—" }}] | نوبت دوم [${row.term2Level.ifBlank { "—" }}]" +
                            if (row.teacherComment.isNotBlank()) " — ${row.teacherComment}" else "")
                    }
                if (exams.isNotEmpty()) {
                    add("\nنتایج آزمون‌ها:")
                    exams.forEach { ex ->
                        val res = ex.score?.let { "$it از ${ex.totalScore}".toPersianDigits() } ?: ex.descriptiveLevel
                        add("  • ${ex.examTitle} (${ex.subject}) [${ex.examDateShamsi.toPersianDigits()}]: $res")
                    }
                }
                if (evals.isNotEmpty()) {
                    add("\nارزشیابی‌های توصیفی:")
                    val evalLimit = 50
                    evals.take(evalLimit).forEach { ev ->
                        add("  • ${ev.subject} — ${ev.criterion}: ${ev.level} (${ev.dateShamsi.toPersianDigits()})")
                    }
                    if (evals.size > evalLimit) {
                        add("  ... و ${(evals.size - evalLimit).toPersianDigits()} مورد دیگر در پرونده ثبت شده است.")
                    }
                }
                if (tasks.isNotEmpty()) {
                    add("\nتکالیف (${tasks.size.toPersianDigits()} مورد):")
                    val taskLimit = 50
                    tasks.take(taskLimit).forEach { t ->
                        val st = when (t.status) {
                            "done" -> "انجام‌شده"
                            "late" -> "با تأخیر"
                            else -> "در انتظار"
                        }
                        add("  • ${t.assignmentTitle} (${t.subject}): $st" +
                            if (t.teacherFeedback.isNotBlank()) " — ${t.teacherFeedback}" else "")
                    }
                    if (tasks.size > taskLimit) {
                        add("  ... و ${(tasks.size - taskLimit).toPersianDigits()} تکلیف دیگر در پرونده ثبت شده است.")
                    }
                }
                if (reads.isNotEmpty()) {
                    add("\nسنجش روان‌خوانی:")
                    val readLimit = 30
                    reads.take(readLimit).forEach { rc ->
                        add("  • ${rc.passageTitle} (${rc.dateShamsi.toPersianDigits()}): ${rc.wpm.toPersianDigits()} کلمه در دقیقه")
                    }
                    if (reads.size > readLimit) {
                        add("  ... و ${(reads.size - readLimit).toPersianDigits()} مورد دیگر در پرونده ثبت شده است.")
                    }
                }
            }
            list += "۴. عملکرد تحصیلی و کارنامه توصیفی" to lines.joinToString("\n")
        }

        if (options.includeAttendance) {
            val attHistory = dossier.baseDossier.attendanceHistory.filter { matchesDate(it.dateShamsi) }
            val p = attHistory.count { it.status == "present" }
            val a = attHistory.count { it.status == "absent" }
            val l = attHistory.count { it.status == "late" }
            val e = attHistory.count { it.status == "excused" }
            val total = p + a + l + e
            val pct = if (total > 0) (((p + e + l * 0.5f) / total) * 100f).toInt().coerceIn(0, 100) else 100
            val lines = buildList {
                add("خلاصه آمار (بازه انتخابی): مجموع $total روز ثبت‌شده • درصد حضور: $pct٪".toPersianDigits())
                add("حاضر: $p | غیبت غیرموجه: $a | تأخیر: $l | غیبت موجه: $e".toPersianDigits())
                if (dossier.attendanceAnalytics.consecutiveAbsences >= 2 && fromDate.isBlank() && toDate.isBlank()) {
                    add("توجه: ${dossier.attendanceAnalytics.consecutiveAbsences.toPersianDigits()} غیبت متوالی اخیر ثبت شده است.")
                }
                val nonPresent = attHistory.filter { it.status != "present" }
                if (nonPresent.isNotEmpty()) {
                    add("\nفهرست غیبت‌ها و تأخیرها:")
                    val attLimit = 60
                    nonPresent.take(attLimit).forEach { item ->
                        val label = when (item.status) {
                            "absent" -> "غیبت"
                            "late" -> "تأخیر"
                            "excused" -> "موجه"
                            else -> item.status
                        }
                        add("  • ${item.dateShamsi.toPersianDigits()}: $label" + if (item.note.isNotBlank()) " (${item.note})" else "")
                    }
                    if (nonPresent.size > attLimit) {
                        add("  ... و ${(nonPresent.size - attLimit).toPersianDigits()} مورد دیگر در پرونده ثبت شده است.")
                    }
                }
            }
            list += "۵. گزارش حضور و غیاب" to lines.joinToString("\n")
        }

        if (options.includeBehavior) {
            val filtered = dossier.behavioralRecords.filter { matchesDate(it.dateShamsi) }
            val body = if (filtered.isEmpty()) {
                "مشاهده رفتاری در این بازه ثبت نشده است."
            } else {
                filtered.joinToString("\n\n") { b ->
                    val typeLabel = if (b.observationType == "concern") "مورد نیازمند پیگیری" else "نکته مثبت و رشد"
                    buildString {
                        append("• [$typeLabel] ${b.category} (${b.dateShamsi.toPersianDigits()})")
                        append("\n  شرح: ${b.description}")
                        if (b.context.isNotBlank()) append("\n  موقعیت: ${b.context}")
                        if (b.actionTaken.isNotBlank()) append("\n  اقدام معلم: ${b.actionTaken}")
                        if (b.outcome.isNotBlank()) append("\n  نتیجه: ${b.outcome}")
                        if (b.followUpDate.isNotBlank()) append(" | پیگیری: ${b.followUpDate.toPersianDigits()}")
                    }
                }
            }
            list += "۶. مشاهدات رفتاری و رشدی" to body
        }

        if (options.includeSupportPlans) {
            val filtered = dossier.supportPlans.filter {
                matchesSubj(it.subjectOrArea) && matchesDate(it.startDate)
            }
            val body = if (filtered.isEmpty()) {
                "برنامه حمایتی مطابق فیلتر انتخابی ثبت نشده است."
            } else {
                filtered.joinToString("\n\n") { sp ->
                    buildString {
                        append("• ${sp.subjectOrArea} — وضعیت: ${sp.status.persianLabel}")
                        if (sp.learningNeed.isNotBlank()) append("\n  نیاز: ${sp.learningNeed}")
                        if (sp.targetObjective.isNotBlank()) append("\n  هدف: ${sp.targetObjective}")
                        if (sp.plannedActivities.isNotBlank()) append("\n  فعالیت‌ها: ${sp.plannedActivities}")
                        if (sp.beforeMetric.isNotBlank() || sp.afterMetric.isNotBlank()) {
                            append("\n  مقایسه قبل/بعد: «${sp.beforeMetric.ifBlank { "—" }}» ← «${sp.afterMetric.ifBlank { "—" }}»")
                        }
                        if (sp.actualOutcome.isNotBlank()) append("\n  نتیجه واقعی: ${sp.actualOutcome}")
                    }
                }
            }
            list += "۷. برنامه‌های حمایتی و مداخله آموزشی" to body
        }

        if (options.includeCommunications) {
            val filtered = dossier.baseDossier.communicationLogs.filter {
                matchesDate(it.happenedDateShamsi.ifBlank { it.followUpDateShamsi })
            }
            val body = if (filtered.isEmpty()) {
                "سابقه ارتباطی با اولیا ثبت نشده است."
            } else {
                filtered.joinToString("\n\n") { cl ->
                    buildString {
                        append("• ${cl.subject} — مخاطب: ${cl.contactName.ifBlank { "ولی" }}")
                        if (cl.happenedDateShamsi.isNotBlank()) append(" (${cl.happenedDateShamsi.toPersianDigits()})")
                        if (cl.details.isNotBlank()) append("\n  شرح: ${cl.details}")
                        if (cl.agreement.isNotBlank()) append("\n  توافق و مصوبه: ${cl.agreement}")
                        if (cl.followUpDateShamsi.isNotBlank()) append("\n  موعد پیگیری: ${cl.followUpDateShamsi.toPersianDigits()}")
                    }
                }
            }
            list += "۸. سوابق ارتباط با اولیا" to body
        }

        if (options.includeAchievements) {
            val filtered = dossier.achievements.filter { matchesDate(it.dateShamsi) }
            val lines = buildList {
                add("ستاره‌های تشویقی ثبت‌شده: ${dossier.starCount.toPersianDigits()} ستاره")
                if (dossier.groupTitle.isNotBlank()) add("گروه کلاسی: ${dossier.groupTitle}")
                if (dossier.seatLabel.isNotBlank()) add("جایگاه نشستن: ${dossier.seatLabel}")
                filtered.forEach { ac ->
                    add("• ${ac.title} (${ac.category} — ${ac.dateShamsi.toPersianDigits()})" +
                        if (ac.description.isNotBlank()) ": ${ac.description}" else "")
                }
            }
            list += "۹. افتخارات، ستاره‌ها و نقش‌های کلاسی" to lines.joinToString("\n")
        }

        if (options.includeNonSensitiveNotes) {
            val publicNotes = dossier.notes.filter { !it.isSensitive && matchesDate(it.dateShamsi) }
            if (publicNotes.isNotEmpty()) {
                val body = publicNotes.joinToString("\n\n") { n ->
                    "• ${n.title} (${n.category} — ${n.dateShamsi.toPersianDigits()})\n  ${n.content}"
                }
                list += "۱۰. یادداشت‌های عمومی معلم" to body
            }
        }

        if (options.includeHealthEmergency) {
            val h = dossier.healthProfile
            val body = buildString {
                appendLine("هشدار محرمانه: این بخش بنا به تأیید صریح آموزگار در گزارش درج شده است (اطلاعات ایمنی مدرسه؛ بدون تشخیص پزشکی).")
                if (h.allergies.isNotBlank()) appendLine("• حساسیت‌ها: ${h.allergies}")
                if (h.medicalConditions.isNotBlank()) appendLine("• شرایط پزشکی مرتبط با مدرسه: ${h.medicalConditions}")
                if (h.medicationInstructions.isNotBlank()) appendLine("• دستورالعمل دارویی اضطراری: ${h.medicationInstructions}")
                if (h.physicalRestrictions.isNotBlank()) appendLine("• محدودیت‌های فعالیت بدنی/کلاسی: ${h.physicalRestrictions}")
                if (h.emergencyInfo.isNotBlank()) appendLine("• اطلاعات حیاتی اضطراری: ${h.emergencyInfo}")
                if (h.emergencyContactDetails.isNotBlank()) appendLine("• تماس اضطراری: ${h.emergencyContactDetails}")
                if (h.healthNotes.isNotBlank()) appendLine("• یادداشت‌های سلامت: ${h.healthNotes}")
                if (!h.hasAnyData) appendLine("اطلاعات سلامت برای این دانش‌آموز ثبت نشده است.")
            }
            list += "بخش محرمانه: اطلاعات سلامت و ایمنی اضطراری" to body.trim()
        }

        return list
    }

    private fun renderPdf(
        context: Context,
        destination: Uri,
        dossier: StudentComprehensiveDossier,
        options: DossierReportOptions,
        sections: List<Pair<String, String>>,
        branding: ir.moalemyar.app.data.local.DocumentBrandingSettings,
        studentPhoto: Bitmap?,
        logoBitmap: Bitmap?,
        sigBitmap: Bitmap?,
        teacherName: String,
        schoolName: String,
        dateShamsi: String,
        outputStream: OutputStream?
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 32f
        val contentLeft = margin
        val contentRight = pageWidth - margin
        val contentWidth = pageWidth - margin * 2f
        val footerLineY = pageHeight - 46f
        val contentBottom = pageHeight - 54f

        val preset = branding.visualPreset
        val primaryColor = Color.parseColor(preset.primaryHex)
        val accentColor = Color.parseColor(preset.accentHex)
        val headerBgColor = Color.parseColor(preset.headerBgHex)
        val altBgColor = Color.parseColor(preset.altRowHex)
        val borderColor = Color.parseColor(preset.borderHex)
        val effSchoolName = schoolName.trim().ifBlank { branding.schoolName.trim() }
        val effTeacherName = teacherName.trim().ifBlank { branding.teacherName.trim() }

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
            ?: Typeface.DEFAULT
        val boldTypeface = runCatching { Typeface.create(typeface, Typeface.BOLD) }.getOrNull() ?: typeface

        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 10f; this.typeface = boldTypeface
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 14f; this.typeface = boldTypeface
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; textSize = 9.2f; this.typeface = typeface
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24362E"); textSize = 8.6f; this.typeface = typeface
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 8.8f; this.typeface = boldTypeface
        }
        val secHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; textSize = 10.6f; this.typeface = boldTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18211D"); textSize = 9.8f; this.typeface = typeface
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475B53"); textSize = 8.4f; this.typeface = typeface
        }
        val sensitiveSecHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B1E24"); textSize = 10.6f; this.typeface = boldTypeface
        }

        val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor; style = Paint.Style.STROKE; strokeWidth = 1.15f
        }
        val innerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.7f
        }
        val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor; style = Paint.Style.FILL
        }
        val secHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerBgColor; style = Paint.Style.FILL
        }
        val secBodyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = altBgColor; style = Paint.Style.FILL
        }
        val sensitiveHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDECEC"); style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9FB5AC"); style = Paint.Style.STROKE; strokeWidth = 0.8f
        }
        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor; strokeWidth = 1.35f
        }

        fun makeLayout(text: String, paint: TextPaint, width: Int, alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
                .setAlignment(alignment)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2.8f, 1.15f)
                .build()

        val fullName = "${dossier.identity.firstName} ${dossier.identity.lastName}".trim()
        val filterNotes = buildList {
            if (options.academicYearFilter.isNotBlank()) add("سال: ${options.academicYearFilter.toPersianDigits()}")
            if (options.subjectFilter.isNotBlank()) add("درس: ${options.subjectFilter}")
            if (options.fromDateShamsi.isNotBlank() || options.toDateShamsi.isNotBlank()) {
                add("بازه: ${options.fromDateShamsi.ifBlank { "..." }.toPersianDigits()} تا ${options.toDateShamsi.ifBlank { "..." }.toPersianDigits()}")
            }
        }.joinToString(" • ")

        fun runPass(doc: PdfDocument?, dryRun: Boolean, knownTotalPages: Int): Int {
            var page: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var pageNumber = 0
            var y = margin
            var minBodyY = margin

            fun drawLayout(l: StaticLayout, x: Float, top: Float) {
                if (dryRun || canvas == null) return
                canvas!!.save()
                canvas!!.translate(x, top)
                l.draw(canvas!!)
                canvas!!.restore()
            }

            fun finishCurrentPage() {
                if (!dryRun && page != null) {
                    doc?.finishPage(page!!)
                    page = null
                    canvas = null
                }
            }

            fun startNewPage() {
                finishCurrentPage()
                pageNumber++
                if (!dryRun && doc != null) {
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page!!.canvas
                    canvas!!.drawColor(Color.WHITE)
                    canvas!!.drawRoundRect(16f, 16f, pageWidth - 16f, pageHeight - 16f, 5f, 5f, outerFramePaint)
                    canvas!!.drawRoundRect(20f, 20f, pageWidth - 20f, pageHeight - 20f, 3f, 3f, innerFramePaint)
                    canvas!!.drawLine(contentLeft, footerLineY, contentRight, footerLineY, goldLinePaint)

                    val totalP = knownTotalPages.coerceAtLeast(pageNumber)
                    val pageLabel = "صفحه $pageNumber از $totalP".toPersianDigits()
                    val leftFooter = makeLayout(pageLabel, footerPaint, (contentWidth * 0.3f).toInt(), Layout.Alignment.ALIGN_OPPOSITE)
                    val rightLabel = branding.formatFooter("پرونده جامع دانش‌آموز: $fullName").toPersianDigits()
                    if (rightLabel.isNotBlank()) {
                        val rightFooter = makeLayout(rightLabel, footerPaint, (contentWidth * 0.68f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                        drawLayout(rightFooter, contentRight - (contentWidth * 0.68f), footerLineY + 7f)
                    }
                    drawLayout(leftFooter, contentLeft, footerLineY + 7f)
                }
                y = margin
                minBodyY = margin
            }

            fun drawFirstHeader() {
                val bismillahText = branding.resolvedBismillah()
                val boxTop = if (bismillahText.isNotBlank()) {
                    val bismillah = makeLayout(bismillahText, bismillahPaint, contentWidth.toInt(), Layout.Alignment.ALIGN_CENTER)
                    drawLayout(bismillah, contentLeft, y)
                    y + bismillah.height + 3f
                } else {
                    y
                }

                val photoBoxSize = if (studentPhoto != null) 54f else 0f
                val logoBoxSize = if (logoBitmap != null) 46f else 0f
                val leftInset = if (studentPhoto != null) photoBoxSize + 18f else 12f
                val rightInset = if (logoBitmap != null) logoBoxSize + 18f else 12f
                val textWidth = (contentWidth - leftInset - rightInset).toInt().coerceAtLeast(120)
                val orgTop = branding.resolvedTopOrgLine()
                val titleText = "پرونده رسمی دانش‌آموز: $fullName".toPersianDigits()
                val subText = buildList {
                    if (effSchoolName.isNotBlank()) add("آموزشگاه: $effSchoolName")
                    add("کلاس: ${dossier.currentClass.title} (${dossier.currentClass.grade})")
                    if (effTeacherName.isNotBlank()) add("آموزگار: $effTeacherName")
                    if (dateShamsi.isNotBlank()) add("تاریخ گزارش: ${dateShamsi.toPersianDigits()}")
                }.joinToString(" • ").toPersianDigits()

                val orgL = if (orgTop.isNotBlank()) {
                    makeLayout(orgTop.toPersianDigits(), metaBoldPaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
                } else null
                val titleL = makeLayout(titleText, titlePaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
                val subL = makeLayout(subText, subtitlePaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
                val filterL = if (filterNotes.isNotBlank()) {
                    makeLayout("فیلترها: $filterNotes", metaBoldPaint, textWidth, Layout.Alignment.ALIGN_NORMAL)
                } else null

                val textBlockH = (orgL?.height?.plus(2f) ?: 0f) +
                    titleL.height + 4f + subL.height + (filterL?.height?.plus(4f) ?: 0f)
                val boxH = maxOf(textBlockH + 18f, if (studentPhoto != null || logoBitmap != null) 70f else 56f)
                val boxBottom = boxTop + boxH

                if (!dryRun && canvas != null) {
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 6f, 6f, headerFill)
                    canvas!!.drawRoundRect(contentLeft, boxTop, contentRight, boxBottom, 6f, 6f, outerFramePaint)
                    if (studentPhoto != null) {
                        val imgLeft = contentLeft + 10f
                        val imgTop = boxTop + (boxH - photoBoxSize) / 2f
                        val dst = RectF(imgLeft, imgTop, imgLeft + photoBoxSize, imgTop + photoBoxSize)
                        canvas!!.drawBitmap(studentPhoto, null, dst, null)
                        canvas!!.drawRect(dst, cardBorderPaint)
                    }
                    if (logoBitmap != null) {
                        val maxL = logoBoxSize
                        val ratio = minOf(maxL / logoBitmap.width.coerceAtLeast(1), maxL / logoBitmap.height.coerceAtLeast(1))
                        val dw = logoBitmap.width * ratio
                        val dh = logoBitmap.height * ratio
                        val lx = contentRight - 10f - maxL + (maxL - dw) / 2f
                        val ly = boxTop + (boxH - dh) / 2f
                        canvas!!.drawBitmap(logoBitmap, null, RectF(lx, ly, lx + dw, ly + dh), null)
                    }
                }
                val textStart = contentLeft + leftInset
                var ty = boxTop + (boxH - textBlockH) / 2f
                if (orgL != null) {
                    drawLayout(orgL, textStart, ty)
                    ty += orgL.height + 2f
                }
                drawLayout(titleL, textStart, ty)
                ty += titleL.height + 4f
                drawLayout(subL, textStart, ty)
                if (filterL != null) {
                    ty += subL.height + 4f
                    drawLayout(filterL, textStart, ty)
                }
                y = boxBottom + 8f
                if (!dryRun && canvas != null) {
                    canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
                }
                y += 10f
                minBodyY = y
            }

            fun drawContinuationBanner() {
                val contL = makeLayout("ادامه پرونده: $fullName".toPersianDigits(), metaBoldPaint, (contentWidth - 14f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val contH = contL.height + 8f
                if (!dryRun && canvas != null) {
                    canvas!!.drawRect(contentLeft, y, contentRight, y + contH, headerFill)
                    canvas!!.drawRect(contentLeft, y, contentRight, y + contH, cardBorderPaint)
                }
                drawLayout(contL, contentLeft + 7f, y + 4f)
                y += contH + 10f
                minBodyY = y
            }

            startNewPage()
            drawFirstHeader()

            sections.forEach { (secTitle, secBody) ->
                val isSensitive = secTitle.contains("محرمانه")
                val headPaint = if (isSensitive) sensitiveSecHeaderPaint else secHeaderPaint
                val headFill = if (isSensitive) sensitiveHeaderFill else secHeaderFill
                val headLayout = makeLayout(secTitle.toPersianDigits(), headPaint, (contentWidth - 18f).toInt(), Layout.Alignment.ALIGN_NORMAL)
                val headH = headLayout.height + 10f

                val rawParagraphs = secBody.ifBlank { "—" }.split('\n')
                val bodyW = (contentWidth - 20f).toInt()
                val lineLayouts = rawParagraphs.map { makeLayout(it.ifBlank { " " }.toPersianDigits(), bodyPaint, bodyW) }

                var lineIdx = 0
                var isFirstSlice = true
                while (lineIdx < lineLayouts.size) {
                    val avail = contentBottom - y
                    val headerSpace = headH + 10f
                    val firstChunkH = lineLayouts[lineIdx].height.toFloat()
                    if (avail < headerSpace + firstChunkH + 16f && y > minBodyY + 4f) {
                        startNewPage()
                        drawContinuationBanner()
                    }
                    val cardTop = y
                    val sliceHeaderH = headH
                    val sliceTitle = if (isFirstSlice) secTitle else "$secTitle (ادامه)"
                    val sliceHeadL = makeLayout(sliceTitle.toPersianDigits(), headPaint, (contentWidth - 18f).toInt(), Layout.Alignment.ALIGN_NORMAL)

                    var sliceBodyH = 0f
                    val sliceStart = lineIdx
                    while (lineIdx < lineLayouts.size) {
                        val lh = lineLayouts[lineIdx].height.toFloat() + 2f
                        if (lineIdx > sliceStart && y + sliceHeaderH + 8f + sliceBodyH + lh + 10f > contentBottom) {
                            break
                        }
                        sliceBodyH += lh
                        lineIdx++
                    }
                    val cardBottom = y + sliceHeaderH + 8f + sliceBodyH + 8f
                    if (!dryRun && canvas != null) {
                        canvas!!.drawRoundRect(contentLeft, cardTop, contentRight, cardBottom, 5f, 5f, secBodyFill)
                        canvas!!.drawRoundRect(contentLeft, cardTop, contentRight, cardTop + sliceHeaderH, 5f, 5f, headFill)
                        canvas!!.drawLine(contentLeft, cardTop + sliceHeaderH, contentRight, cardTop + sliceHeaderH, cardBorderPaint)
                        canvas!!.drawRoundRect(contentLeft, cardTop, contentRight, cardBottom, 5f, 5f, cardBorderPaint)
                    }
                    drawLayout(sliceHeadL, contentLeft + 9f, cardTop + 5f)
                    var lineY = cardTop + sliceHeaderH + 7f
                    for (i in sliceStart until lineIdx) {
                        drawLayout(lineLayouts[i], contentLeft + 10f, lineY)
                        lineY += lineLayouts[i].height + 2f
                    }
                    y = cardBottom + 10f
                    isFirstSlice = false
                }
            }

            // بخش پایانی امضاهای رسمی (چیدمان راست‌به‌چپ)
            val sigLabels = buildList {
                add(branding.teacherSignLabel.ifBlank { "امضای آموزگار" })
                if (branding.showPrincipalSign) add(branding.principalSignLabel.ifBlank { "مهر و امضای مدیر" })
                if (branding.showParentSign) add(branding.parentSignLabel.ifBlank { "رؤیت و امضای ولی" })
            }
            val sigBlockH = if (sigBitmap != null) 78f else 48f
            if (y + sigBlockH + 8f > contentBottom && y > minBodyY + 4f) {
                startNewPage()
                drawContinuationBanner()
            }
            y += 6f
            if (!dryRun && canvas != null) {
                canvas!!.drawLine(contentLeft, y, contentRight, y, goldLinePaint)
            }
            y += 8f
            val sigColW = contentWidth / sigLabels.size.coerceAtLeast(1)
            sigLabels.forEachIndexed { i, lbl ->
                val colLeft = contentRight - sigColW * (i + 1)
                val isTeacherCol = i == 0
                if (isTeacherCol && sigBitmap != null && !dryRun && canvas != null) {
                    val maxW = 86f
                    val maxH = 30f
                    val ratio = minOf(maxW / sigBitmap.width.coerceAtLeast(1), maxH / sigBitmap.height.coerceAtLeast(1))
                    val dw = sigBitmap.width * ratio
                    val dh = sigBitmap.height * ratio
                    val sx = colLeft + (sigColW - dw) / 2f
                    val sy = y + 2f
                    canvas!!.drawBitmap(sigBitmap, null, RectF(sx, sy, sx + dw, sy + dh), null)
                }
                val textY = if (sigBitmap != null) y + 34f else y + 4f
                val subLine = if (isTeacherCol && effTeacherName.isNotBlank()) effTeacherName else "...................."
                val sigL = makeLayout("$lbl:\n$subLine".toPersianDigits(), metaBoldPaint, (sigColW - 8f).toInt(), Layout.Alignment.ALIGN_CENTER)
                drawLayout(sigL, colLeft + 4f, textY)
            }
            y += sigBlockH

            finishCurrentPage()
            return pageNumber
        }

        val totalPages = runPass(doc = null, dryRun = true, knownTotalPages = 1).coerceAtLeast(1)
        val doc = PdfDocument()
        try {
            runPass(doc = doc, dryRun = false, knownTotalPages = totalPages)
            if (outputStream != null) {
                doc.writeTo(outputStream)
            } else {
                context.contentResolver.openOutputStream(destination)?.use { out ->
                    doc.writeTo(out)
                } ?: error("امکان ذخیره‌سازی فایل PDF وجود ندارد.")
            }
        } finally {
            doc.close()
        }
    }
}
