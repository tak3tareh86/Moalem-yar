package ir.moalemyar.app.data.local

/**
 * مدل‌ها، شمارنده‌ها و مقادیر پیش‌فرض بخش پرونده جامع دانش‌آموز.
 * تمام داده‌ها کاملاً آفلاین روی حافظه داخلی دستگاه نگهداری می‌شوند و هیچ ارتباطی با گاوصندوق اسناد ندارند.
 */

enum class DossierSection(
    val index: Int,
    val title: String,
    val shortTitle: String,
    val isSensitive: Boolean = false
) {
    OVERVIEW(0, "نمای کلی پرونده", "نمای کلی"),
    IDENTITY(1, "مشخصات فردی و ثبت‌نام", "هویت و ثبت‌نام"),
    GUARDIANS(2, "اولیا و سرپرستان", "اولیا"),
    HEALTH(3, "سلامت و اطلاعات اضطراری", "سلامت", isSensitive = true),
    EDUCATION(4, "پروفایل آموزشی و مهارت دروس", "پروفایل آموزشی"),
    ACADEMICS(5, "عملکرد تحصیلی و کارنامه", "عملکرد و کارنامه"),
    ATTENDANCE(6, "حضور و غیاب و غیبت‌ها", "حضور و غیاب"),
    BEHAVIOR(7, "مشاهدات رفتاری و رشدی", "رفتاری"),
    SUPPORT(8, "برنامه حمایتی و مداخله", "حمایتی"),
    DOCUMENTS(9, "اسناد و مدارک دانش‌آموز", "اسناد و مدارک", isSensitive = true),
    COMMUNICATION(10, "سوابق ارتباط با اولیا", "ارتباط اولیا"),
    ACHIEVEMENTS(11, "افتخارات، ستاره‌ها و مسئولیت‌ها", "افتخارات"),
    TIMELINE(12, "خط زمانی یکپارچه", "خط زمانی"),
    NOTES(13, "یادداشت‌ها و پیگیری معلم", "یادداشت‌ها"),
    REPORTS(14, "گزارش PDF، چاپ و داده‌ها", "گزارش و خروجی")
}

data class StudentIdentityProfile(
    val studentId: Long,
    val classId: Long,
    val firstName: String,
    val lastName: String,
    val nationalId: String = "",
    val birthDate: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val notes: String = "",
    val photoPath: String = "",
    val gender: String = "",
    val studentCode: String = "",
    val birthPlace: String = "",
    val nationality: String = "",
    val homeAddress: String = "",
    val postalCode: String = "",
    val academicYear: String = "",
    val studentNumber: String = "",
    val enrollmentDate: String = "",
    val previousSchool: String = "",
    val previousGrade: String = "",
    val enrollmentStatus: String = "در حال تحصیل",
    val createdAt: Long = 0L
)

data class StudentEnrollmentRecord(
    val id: Long,
    val studentId: Long,
    val classId: Long?,
    val academicYear: String,
    val gradeLevel: String,
    val classTitle: String,
    val studentNumber: String,
    val enrollmentDate: String,
    val previousSchool: String,
    val previousGrade: String,
    val status: String,
    val transferDate: String,
    val transferReason: String,
    val departureInfo: String,
    val isCurrent: Boolean,
    val createdAt: Long
)

data class StudentGuardianRecord(
    val id: Long,
    val studentId: Long,
    val fullName: String,
    val relationship: String,
    val isPrimary: Boolean,
    val mobilePhone: String,
    val altPhone: String,
    val homeWorkPhone: String,
    val occupation: String,
    val address: String,
    val preferredContactMethod: String,
    val isEmergencyContact: Boolean,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class StudentHealthProfile(
    val studentId: Long,
    val isRestricted: Boolean = true,
    val allergies: String = "",
    val medicalConditions: String = "",
    val medicationInstructions: String = "",
    val physicalRestrictions: String = "",
    val emergencyInfo: String = "",
    val emergencyContactDetails: String = "",
    val healthNotes: String = "",
    val documentRefs: String = "",
    val updatedAt: Long = 0L
) {
    val hasEmergencyAlert: Boolean
        get() = allergies.isNotBlank() ||
            medicalConditions.isNotBlank() ||
            medicationInstructions.isNotBlank() ||
            emergencyInfo.isNotBlank()

    val hasAnyData: Boolean
        get() = hasEmergencyAlert ||
            physicalRestrictions.isNotBlank() ||
            emergencyContactDetails.isNotBlank() ||
            healthNotes.isNotBlank() ||
            documentRefs.isNotBlank()
}

data class StudentLearningProfile(
    val studentId: Long,
    val learningStrengths: String = "",
    val learningDifficulties: String = "",
    val preferredActivities: String = "",
    val practiceAreas: String = "",
    val specialInterests: String = "",
    val participationNotes: String = "",
    val engagementNotes: String = "",
    val learningGoals: String = "",
    val updatedAt: Long = 0L
)

data class StudentSubjectSkillRecord(
    val id: Long,
    val studentId: Long,
    val academicYear: String,
    val subjectName: String,
    val skillLevel: String,
    val observations: String,
    val progressTrend: String,
    val improvementAreas: String,
    val evidence: String,
    val followUpDate: String,
    val updatedAt: Long
)

data class StudentBehavioralRecord(
    val id: Long,
    val studentId: Long,
    val observationType: String, // "positive" | "concern"
    val dateShamsi: String,
    val category: String,
    val description: String,
    val context: String,
    val teacherNotes: String,
    val actionTaken: String,
    val followUpDate: String,
    val outcome: String,
    val historyLog: String,
    val createdAt: Long,
    val updatedAt: Long
)

enum class SupportPlanStatus(val code: String, val persianLabel: String) {
    NOT_STARTED("not_started", "شروع‌نشده"),
    IN_PROGRESS("in_progress", "در حال اجرا"),
    NEEDS_REVIEW("needs_review", "نیازمند بازنگری"),
    COMPLETED("completed", "تکمیل‌شده"),
    DISCONTINUED("discontinued", "متوقف‌شده");

    companion object {
        fun fromCode(code: String): SupportPlanStatus =
            entries.firstOrNull { it.code == code } ?: IN_PROGRESS
    }
}

data class StudentSupportPlanRecord(
    val id: Long,
    val studentId: Long,
    val subjectOrArea: String,
    val learningNeed: String,
    val initialObservation: String,
    val targetObjective: String,
    val plannedActivities: String,
    val startDate: String,
    val reviewDate: String,
    val expectedOutcome: String,
    val actualOutcome: String,
    val teacherNotes: String,
    val status: SupportPlanStatus,
    val beforeMetric: String,
    val afterMetric: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class StudentDocumentRecord(
    val id: Long,
    val studentId: Long,
    val title: String,
    val category: String,
    val description: String,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long
)

data class StudentAchievementRecord(
    val id: Long,
    val studentId: Long,
    val title: String,
    val category: String,
    val dateShamsi: String,
    val description: String,
    val issuingOrg: String,
    val attachmentDocId: Long?,
    val teacherNotes: String,
    val createdAt: Long
)

data class StudentDossierNoteRecord(
    val id: Long,
    val studentId: Long,
    val title: String,
    val content: String,
    val dateShamsi: String,
    val category: String,
    val priority: String, // "low" | "normal" | "high"
    val followUpDate: String,
    val isSensitive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class StudentAttendanceAnalytics(
    val presentCount: Int,
    val absentCount: Int,
    val lateCount: Int,
    val excusedCount: Int,
    val totalRecordedDays: Int,
    val attendancePercent: Int,
    val consecutiveAbsences: Int,
    val monthlyBreakdown: List<Pair<String, Map<String, Int>>>
)

data class StudentTimelineEntry(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val dateShamsi: String,
    val sortTimestamp: Long,
    val badge: String
)

data class DossierReportOptions(
    val includeIdentity: Boolean = true,
    val includeGuardians: Boolean = true,
    val includeLearningAndSkills: Boolean = true,
    val includeAcademicsAndReportCard: Boolean = true,
    val includeAttendance: Boolean = true,
    val includeBehavior: Boolean = true,
    val includeSupportPlans: Boolean = true,
    val includeCommunications: Boolean = true,
    val includeAchievements: Boolean = true,
    val includeNonSensitiveNotes: Boolean = false,
    val includeHealthEmergency: Boolean = false, // پیش‌فرض همیشه خاموش
    val academicYearFilter: String = "",
    val subjectFilter: String = "",
    val fromDateShamsi: String = "",
    val toDateShamsi: String = ""
)

data class StudentComprehensiveDossier(
    val identity: StudentIdentityProfile,
    val currentClass: LocalClass,
    val seatLabel: String,
    val groupTitle: String,
    val enrollments: List<StudentEnrollmentRecord>,
    val guardians: List<StudentGuardianRecord>,
    val healthProfile: StudentHealthProfile,
    val learningProfile: StudentLearningProfile,
    val subjectSkills: List<StudentSubjectSkillRecord>,
    val behavioralRecords: List<StudentBehavioralRecord>,
    val supportPlans: List<StudentSupportPlanRecord>,
    val documents: List<StudentDocumentRecord>,
    val achievements: List<StudentAchievementRecord>,
    val notes: List<StudentDossierNoteRecord>,
    val attendanceAnalytics: StudentAttendanceAnalytics,
    val baseDossier: StudentFullDossierData,
    val starCount: Int,
    val timeline: List<StudentTimelineEntry>
)

object StudentDossierPresets {
    val genders = listOf("دختر", "پسر")
    val enrollmentStatuses = listOf("در حال تحصیل", "انتقالی", "فارغ‌التحصیل", "مرخصی / غیبت موجه", "خروج از کلاس")
    val guardianRelationships = listOf("پدر", "مادر", "قیم قانونی", "پدربزرگ / مادربزرگ", "خواهر / برادر بزرگ‌تر", "سایر")
    val contactMethods = listOf("تلفن", "پیامک", "حضوری", "پیام‌رسان")
    val elementarySubjects = listOf(
        "فارسی (خواندن و درک مطلب)",
        "نگارش و املا",
        "ریاضی",
        "علوم تجربی",
        "قرآن",
        "هدیه‌های آسمان",
        "مطالعات اجتماعی",
        "هنر",
        "تربیت بدنی",
        "مهارت‌های زندگی",
        "کار و فناوری"
    )
    val skillTrends = listOf("رو به رشد", "پایدار", "نیازمند توجه")
    val behaviorCategories = listOf(
        "مسئولیت‌پذیری",
        "همکاری و کار گروهی",
        "نظم و انضباط",
        "ادب و احترام",
        "تمرکز و پیگیری",
        "تعامل با همکلاسی‌ها",
        "مدیریت هیجان",
        "سایر"
    )
    val documentCategories = listOf(
        "فرم ثبت‌نام",
        "شناسنامه و هویتی",
        "کارنامه دوره‌های قبل",
        "گواهی‌نامه و تشویق",
        "رضایت‌نامه و مجوز",
        "مدرک سلامت و پزشکی",
        "نمونه‌کار و کاربرگ",
        "سایر"
    )
    val achievementCategories = listOf(
        "درسی و علمی",
        "قرآنی و دینی",
        "فرهنگی و هنری",
        "ورزشی",
        "نظم و انضباط",
        "مسئولیت کلاسی",
        "کار گروهی",
        "مسابقات و جشنواره‌ها"
    )
    val noteCategories = listOf("کلی", "آموزشی", "تربیتی", "پیگیری اولیا", "مسئولیت کلاسی", "اداری")
}
