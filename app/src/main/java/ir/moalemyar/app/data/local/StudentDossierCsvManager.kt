package ir.moalemyar.app.data.local

import android.content.Context
import android.net.Uri
import ir.moalemyar.app.ui.theme.toAsciiDigits

/**
 * ابزار برون‌بری و درون‌ریزی آفلاین اطلاعات پرونده دانش‌آموزان در قالب CSV سازگار با اکسل (UTF-8 BOM).
 * اطلاعات سلامت محرمانه در خروجی استاندارد وجود ندارد مگر با تأیید صریح معلم در گزارش فردی.
 */
object StudentDossierCsvManager {

    data class CsvImportPreviewRow(
        val rowIndex: Int,
        val firstName: String,
        val lastName: String,
        val nationalId: String,
        val studentCode: String,
        val gender: String,
        val birthDate: String,
        val studentNumber: String,
        val guardianName: String,
        val guardianRelation: String,
        val guardianPhone: String,
        val address: String,
        val enrollmentStatus: String,
        val isDuplicate: Boolean,
        val duplicateStudentId: Long?,
        val warning: String
    )

    data class CsvImportPreviewResult(
        val rows: List<CsvImportPreviewRow>,
        val validNewCount: Int,
        val duplicateCount: Int,
        val invalidCount: Int
    )

    fun buildClassComprehensiveCsv(
        context: Context,
        localClass: LocalClass,
        students: List<LocalStudent>
    ): String {
        val dossierRepo = StudentDossierRepository(context)
        return buildString {
            append('\uFEFF')
            appendLine(
                listOf(
                    "کلاس", "پایه", "سال تحصیلی", "شماره دانش‌آموز", "کد دانش‌آموزی",
                    "نام", "نام خانوادگی", "کد ملی", "جنسیت", "تاریخ تولد",
                    "نام ولی اصلی", "نسبت", "تلفن ولی", "نشانی", "وضعیت ثبت‌نام",
                    "تعداد کل اولیا", "تعداد مدارک", "تعداد برنامه‌های حمایتی"
                ).joinToString(",") { escapeCsv(it) }
            )
            students.forEach { stu ->
                val id = dossierRepo.getStudentIdentity(stu.id)
                val guardians = dossierRepo.getGuardians(stu.id)
                val primary = guardians.firstOrNull { it.isPrimary } ?: guardians.firstOrNull()
                val docsCount = dossierRepo.getDocuments(stu.id).size
                val plansCount = dossierRepo.getSupportPlans(stu.id).size
                appendLine(
                    listOf(
                        localClass.title,
                        localClass.grade,
                        id?.academicYear?.ifBlank { localClass.schoolYear } ?: localClass.schoolYear,
                        id?.studentNumber.orEmpty(),
                        id?.studentCode.orEmpty(),
                        stu.firstName,
                        stu.lastName,
                        stu.nationalId,
                        id?.gender.orEmpty(),
                        stu.birthDate,
                        primary?.fullName ?: stu.parentName,
                        primary?.relationship.orEmpty(),
                        primary?.mobilePhone?.ifBlank { stu.parentPhone } ?: stu.parentPhone,
                        id?.homeAddress.orEmpty(),
                        id?.enrollmentStatus.orEmpty(),
                        guardians.size.toString(),
                        docsCount.toString(),
                        plansCount.toString()
                    ).joinToString(",") { escapeCsv(it) }
                )
            }
        }
    }

    fun buildSingleStudentCsv(
        dossier: StudentComprehensiveDossier,
        includeHealthSensitive: Boolean = false
    ): String {
        val id = dossier.identity
        return buildString {
            append('\uFEFF')
            appendLine("بخش,عنوان,مقدار")
            fun row(sec: String, key: String, value: String) {
                appendLine("${escapeCsv(sec)},${escapeCsv(key)},${escapeCsv(value)}")
            }
            row("هویت", "نام و نام خانوادگی", "${id.firstName} ${id.lastName}")
            row("هویت", "کد ملی", id.nationalId)
            row("هویت", "شماره دانش‌آموزی", id.studentCode)
            row("هویت", "جنسیت", id.gender)
            row("هویت", "تاریخ تولد", id.birthDate)
            row("هویت", "محل تولد", id.birthPlace)
            row("هویت", "کلاس / پایه", "${dossier.currentClass.title} (${dossier.currentClass.grade})")
            row("هویت", "سال تحصیلی", id.academicYear.ifBlank { dossier.currentClass.schoolYear })
            row("هویت", "شماره دانش‌آموز در کلاس", id.studentNumber)
            row("هویت", "تاریخ ثبت‌نام", id.enrollmentDate)
            row("هویت", "مدرسه قبلی", id.previousSchool)
            row("هویت", "پایه قبلی", id.previousGrade)
            row("هویت", "وضعیت ثبت‌نام", id.enrollmentStatus)
            row("هویت", "نشانی", id.homeAddress)
            row("هویت", "کد پستی", id.postalCode)
            if (id.notes.isNotBlank()) row("هویت", "توضیحات فردی", id.notes)

            dossier.guardians.forEachIndexed { idx, g ->
                val phones = buildList {
                    if (g.mobilePhone.isNotBlank()) add("موبایل: ${g.mobilePhone}")
                    if (g.altPhone.isNotBlank()) add("جایگزین: ${g.altPhone}")
                    if (g.homeWorkPhone.isNotBlank()) add("منزل: ${g.homeWorkPhone}")
                }.joinToString(" | ").ifBlank { "بدون شماره" }
                row(
                    "اولیا",
                    "ولی ${idx + 1} (${g.relationship})",
                    "${g.fullName} | $phones | روش ترجیحی: ${g.preferredContactMethod}" +
                        if (g.isPrimary) " [اصلی]" else ""
                )
            }

            val lp = dossier.learningProfile
            if (lp.learningStrengths.isNotBlank()) row("پروفایل آموزشی", "نقاط قوت", lp.learningStrengths)
            if (lp.learningDifficulties.isNotBlank()) row("پروفایل آموزشی", "چالش‌های یادگیری", lp.learningDifficulties)
            if (lp.learningGoals.isNotBlank()) row("پروفایل آموزشی", "اهداف یادگیری", lp.learningGoals)

            row(
                "حضور و غیاب",
                "جمع‌بندی",
                "حاضر: ${dossier.attendanceAnalytics.presentCount} | غایب: ${dossier.attendanceAnalytics.absentCount} | تأخیر: ${dossier.attendanceAnalytics.lateCount} | موجه: ${dossier.attendanceAnalytics.excusedCount} | درصد حضور: ${dossier.attendanceAnalytics.attendancePercent}%"
            )

            dossier.subjectSkills.forEach { sk ->
                row("مهارت دروس", sk.subjectName, "${sk.skillLevel} (${sk.progressTrend}) — ${sk.observations}")
            }
            dossier.baseDossier.examResults.forEach { ex ->
                row("آزمون‌ها", ex.examTitle, "${ex.subject} — نمره: ${ex.score ?: ex.descriptiveLevel}")
            }
            dossier.behavioralRecords.forEach { b ->
                row("رفتاری", "${b.dateShamsi} • ${b.category}", "${b.description} | اقدام: ${b.actionTaken}")
            }
            dossier.supportPlans.forEach { sp ->
                row("برنامه حمایتی", sp.subjectOrArea, "${sp.status.persianLabel} | هدف: ${sp.targetObjective}")
            }
            dossier.baseDossier.communicationLogs.forEach { cl ->
                row("ارتباط با اولیا", "${cl.happenedDateShamsi} • ${cl.subject}", "${cl.contactName} — ${cl.details} | مصوبه: ${cl.agreement}")
            }
            dossier.achievements.forEach { ac ->
                row("افتخارات", ac.title, "${ac.category} (${ac.dateShamsi}) — ${ac.description}")
            }
            dossier.notes.filter { !it.isSensitive }.forEach { n ->
                row("یادداشت عمومی", "${n.dateShamsi} • ${n.title}", n.content)
            }

            if (includeHealthSensitive) {
                val h = dossier.healthProfile
                row("سلامت محرمانه", "حساسیت‌ها", h.allergies)
                row("سلامت محرمانه", "شرایط پزشکی", h.medicalConditions)
                row("سلامت محرمانه", "دستورالعمل دارویی اضطراری", h.medicationInstructions)
                row("سلامت محرمانه", "محدودیت فعالیت", h.physicalRestrictions)
                row("سلامت محرمانه", "اطلاعات اضطراری", h.emergencyInfo)
                row("سلامت محرمانه", "تماس اضطراری", h.emergencyContactDetails)
            }
        }
    }

    fun previewCsvImport(
        context: Context,
        uri: Uri,
        existingStudents: List<LocalStudent>
    ): CsvImportPreviewResult {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("امکان خواندن فایل CSV وجود ندارد.")
        val cleaned = raw.removePrefix("\uFEFF")
        val lines = parseCsvLines(cleaned).filter { row -> row.any { it.isNotBlank() } }
        if (lines.isEmpty()) error("فایل CSV خالی است.")

        val headerRow = lines.first().map { it.trim().lowercase() }
        val hasHeader = headerRow.any {
            it.contains("نام") || it.contains("first") || it.contains("کد ملی") || it.contains("ولی")
        }
        val dataRows = if (hasHeader) lines.drop(1) else lines

        fun colIndex(vararg keys: String): Int? {
            if (!hasHeader) return null
            return headerRow.indexOfFirst { h -> keys.any { k -> h.contains(k) } }.takeIf { it >= 0 }
        }

        val iFullName = colIndex("نام و نام خانوادگی", "full_name", "fullname")
        val iLast = colIndex("نام خانوادگی", "فامیلی", "last")
        val iFirst = if (hasHeader) {
            headerRow.indexOfFirst { h ->
                h == "نام" || h.contains("first") || (
                    h.contains("نام") &&
                        !h.contains("خانوادگی") &&
                        !h.contains("ولی") &&
                        !h.contains("سرپرست") &&
                        !h.contains("پدر") &&
                        !h.contains("مادر")
                    )
            }.takeIf { it >= 0 }
        } else null
        val iNat = colIndex("کد ملی", "national")
        val iCode = colIndex("کد دانش", "student_code")
        val iGender = colIndex("جنسیت", "gender")
        val iBirth = colIndex("تولد", "birth")
        val iNum = colIndex("شماره دانش‌آموز", "ردیف", "شماره کلاس")
        val iParent = colIndex("نام ولی", "ولی", "سرپرست")
        val iRelation = colIndex("نسبت")
        val iPhone = colIndex("تلفن", "موبایل", "شماره تماس", "phone")
        val iAddress = colIndex("نشانی", "آدرس", "address")
        val iStatus = colIndex("وضعیت")

        val previewRows = dataRows.mapIndexed { idx, cols ->
            fun cell(pos: Int?, fallbackIdx: Int): String {
                val realIdx = pos ?: fallbackIdx
                return cols.getOrNull(realIdx)?.trim().orEmpty()
            }

            var firstName: String
            var lastName: String
            if (hasHeader && iFirst != null && iLast != null && iFirst != iLast) {
                firstName = cell(iFirst, 0)
                lastName = cell(iLast, 1)
            } else if (hasHeader && iFullName != null) {
                val full = cell(iFullName, 0)
                firstName = full.substringBefore(' ').trim()
                lastName = full.substringAfter(' ', "").trim()
            } else {
                firstName = cols.getOrNull(0)?.trim().orEmpty()
                lastName = cols.getOrNull(1)?.trim().orEmpty()
                if (lastName.isBlank() && firstName.contains(' ')) {
                    lastName = firstName.substringAfter(' ').trim()
                    firstName = firstName.substringBefore(' ').trim()
                }
            }

            val nationalId = cell(iNat, 2).toAsciiDigits()
            val studentCode = cell(iCode, 3).toAsciiDigits()
            val gender = cell(iGender, 4)
            val birthDate = cell(iBirth, 5).toAsciiDigits()
            val stuNum = cell(iNum, 6).toAsciiDigits()
            val parentName = cell(iParent, 7)
            val relation = cell(iRelation, 8).ifBlank { "ولی" }
            val phone = cell(iPhone, 9).toAsciiDigits()
            val address = cell(iAddress, 10)
            val status = cell(iStatus, 11).ifBlank { "در حال تحصیل" }

            val duplicateMatch = existingStudents.firstOrNull { ex ->
                (nationalId.isNotBlank() && ex.nationalId.toAsciiDigits() == nationalId) ||
                    (ex.firstName.trim() == firstName && ex.lastName.trim() == lastName && firstName.isNotBlank())
            }

            val warning = when {
                firstName.isBlank() || lastName.isBlank() -> "نام یا نام خانوادگی ناقص است (ردیف نادیده گرفته می‌شود)"
                duplicateMatch != null -> "احتمال تکراری بودن با «${duplicateMatch.firstName} ${duplicateMatch.lastName}»"
                parentName.isBlank() && phone.isBlank() -> "اطلاعات ولی در ردیف موجود نیست"
                else -> ""
            }

            CsvImportPreviewRow(
                rowIndex = idx + 1,
                firstName = firstName,
                lastName = lastName,
                nationalId = nationalId,
                studentCode = studentCode,
                gender = gender,
                birthDate = birthDate,
                studentNumber = stuNum,
                guardianName = parentName,
                guardianRelation = relation,
                guardianPhone = phone,
                address = address,
                enrollmentStatus = status,
                isDuplicate = duplicateMatch != null,
                duplicateStudentId = duplicateMatch?.id,
                warning = warning
            )
        }

        val invalid = previewRows.count { it.firstName.isBlank() || it.lastName.isBlank() }
        val dup = previewRows.count { it.firstName.isNotBlank() && it.lastName.isNotBlank() && it.isDuplicate }
        val validNew = previewRows.size - invalid - dup
        return CsvImportPreviewResult(previewRows, validNew, dup, invalid)
    }

    fun commitCsvImport(
        context: Context,
        classItem: LocalClass,
        rows: List<CsvImportPreviewRow>,
        updateDuplicates: Boolean
    ): Pair<Int, Int> {
        val teacherRepo = LocalTeacherRepository(context)
        val dossierRepo = StudentDossierRepository(context)
        val db = MoalemYarDatabase.getInstance(context)
        var added = 0
        var updated = 0

        db.transaction {
            rows.forEach { row ->
                if (row.firstName.isBlank() || row.lastName.isBlank()) return@forEach
                if (row.isDuplicate && row.duplicateStudentId != null) {
                    if (updateDuplicates) {
                        val existing = dossierRepo.getStudentIdentity(row.duplicateStudentId)
                        if (existing != null) {
                            dossierRepo.updateStudentIdentity(
                                existing.copy(
                                    nationalId = row.nationalId.ifBlank { existing.nationalId },
                                    studentCode = row.studentCode.ifBlank { existing.studentCode },
                                    gender = row.gender.ifBlank { existing.gender },
                                    birthDate = row.birthDate.ifBlank { existing.birthDate },
                                    studentNumber = row.studentNumber.ifBlank { existing.studentNumber },
                                    homeAddress = row.address.ifBlank { existing.homeAddress },
                                    enrollmentStatus = row.enrollmentStatus.ifBlank { existing.enrollmentStatus }
                                )
                            )
                            if (row.guardianName.isNotBlank() || row.guardianPhone.isNotBlank()) {
                                val existingGuardians = dossierRepo.getGuardians(existing.studentId)
                                val primary = existingGuardians.firstOrNull { it.isPrimary }
                                if (primary == null) {
                                    dossierRepo.saveGuardian(
                                        id = null,
                                        studentId = existing.studentId,
                                        fullName = row.guardianName.ifBlank { "ولی دانش‌آموز" },
                                        relationship = row.guardianRelation,
                                        isPrimary = true,
                                        mobilePhone = row.guardianPhone,
                                        altPhone = "",
                                        homeWorkPhone = "",
                                        occupation = "",
                                        address = row.address,
                                        preferredContactMethod = "تلفن",
                                        isEmergencyContact = true,
                                        notes = ""
                                    )
                                }
                            }
                            updated++
                        }
                    }
                } else {
                    val newId = teacherRepo.addStudent(
                        classId = classItem.id,
                        firstName = row.firstName,
                        lastName = row.lastName,
                        parentName = row.guardianName,
                        parentPhone = row.guardianPhone,
                        notes = "",
                        nationalId = row.nationalId,
                        birthDate = row.birthDate
                    )
                    dossierRepo.getStudentIdentity(newId)?.let { created ->
                        dossierRepo.updateStudentIdentity(
                            created.copy(
                                studentCode = row.studentCode,
                                gender = row.gender,
                                studentNumber = row.studentNumber,
                                academicYear = classItem.schoolYear,
                                homeAddress = row.address,
                                enrollmentStatus = row.enrollmentStatus
                            )
                        )
                    }
                    if (row.guardianName.isNotBlank() || row.guardianPhone.isNotBlank()) {
                        dossierRepo.saveGuardian(
                            id = null,
                            studentId = newId,
                            fullName = row.guardianName.ifBlank { "ولی دانش‌آموز" },
                            relationship = row.guardianRelation,
                            isPrimary = true,
                            mobilePhone = row.guardianPhone,
                            altPhone = "",
                            homeWorkPhone = "",
                            occupation = "",
                            address = row.address,
                            preferredContactMethod = "تلفن",
                            isEmergencyContact = true,
                            notes = ""
                        )
                    }
                    added++
                }
            }
        }
        return added to updated
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace('\n', ' ').trim()
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun parseCsvLines(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow += cell.toString()
                    cell.setLength(0)
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow += cell.toString()
                    cell.setLength(0)
                    rows += currentRow.toList()
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += cell.toString()
            rows += currentRow.toList()
        }
        return rows
    }
}
