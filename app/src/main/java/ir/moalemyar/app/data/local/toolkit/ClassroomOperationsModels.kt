package ir.moalemyar.app.data.local.toolkit

/**
 * مدل‌های داده‌ای جامع عملیات کلاس درس، ابزارهای معلم، اسناد اداری، انبارداری و محاسبات آموزشی (فاز ۵).
 * کاملاً آفلاین، بدون وابستگی خارجی و بدون هوش مصنوعی.
 */

data class ClassroomRoleItem(
    val id: Long = 0L,
    val classId: Long,
    val studentId: Long,
    val studentName: String = "",
    val roleName: String, // مبصر، بهداشت‌یار، سرگروه، کتابدار، مسئول وسایل، نماینده و...
    val description: String = "",
    val assignedDateShamsi: String = "",
    val status: String = "active", // active | completed
    val updatedAt: Long = System.currentTimeMillis()
)

data class ClassroomRuleItem(
    val id: Long = 0L,
    val classId: Long,
    val ruleText: String,
    val category: String = "general", // general | ethics | order | study
    val orderIndex: Int = 0,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ClassroomRoutineItem(
    val id: Long = 0L,
    val classId: Long,
    val title: String,
    val stage: String = "beginning", // beginning | during | end | transition
    val stepsText: String = "",
    val orderIndex: Int = 0,
    val isActive: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ClassroomAnnouncementItem(
    val id: Long = 0L,
    val classId: Long,
    val title: String,
    val body: String,
    val targetAudience: String = "both", // students | parents | both
    val importance: String = "normal", // normal | important | urgent
    val dateShamsi: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ClassroomInventoryItem(
    val id: Long = 0L,
    val classId: Long? = null,
    val name: String,
    val category: String = "stationery", // stationery | teaching_materials | equipment | furniture | books | art | sports | technology | other
    val quantity: Int = 1,
    val unit: String = "عدد", // عدد | بسته | جلد | دست | ست | متر
    val condition: String = "good", // good | needs_repair | damaged | missing
    val storageLocation: String = "",
    val acquisitionDateShamsi: String = "",
    val costToman: Long = 0L,
    val lowStockThreshold: Int = 2,
    val maintenanceNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class InventoryTransactionItem(
    val id: Long = 0L,
    val itemId: Long,
    val itemName: String = "",
    val transactionType: String, // in | out | adjustment | damaged | consumed
    val quantity: Int,
    val dateShamsi: String,
    val reason: String = "",
    val personName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ClassroomChecklistTemplate(
    val id: Long = 0L,
    val title: String,
    val category: String = "daily", // daily | weekly | monthly | prep | exam | meeting | admin | custom
    val periodicity: String = "daily",
    val isBuiltIn: Boolean = false,
    val items: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ClassroomChecklistEntry(
    val id: Long = 0L,
    val classId: Long? = null,
    val templateId: Long,
    val title: String,
    val dateShamsi: String,
    val itemsState: Map<String, Boolean> = emptyMap(),
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class AdminDocumentItem(
    val id: Long = 0L,
    val classId: Long? = null,
    val docType: String, // activity_report | observation | parent_meeting | incident | referral | resource_request | minutes | teacher_daily | substitute_handover | improvement_plan | official_letter | custom
    val title: String,
    val dateShamsi: String,
    val schoolName: String = "",
    val teacherName: String = "",
    val fields: Map<String, String> = emptyMap(),
    val status: String = "final", // draft | final
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SubstituteHandoverData(
    val classId: Long,
    val className: String,
    val grade: String,
    val academicYear: String,
    val teacherName: String,
    val schoolName: String,
    val dateShamsi: String,
    val substituteTeacherName: String = "",
    val scheduleLessons: List<Pair<String, String>> = emptyList(), // period to subject/room
    val currentLessonsProgress: List<Pair<String, String>> = emptyList(), // subject to page/topic
    val plannedActivities: List<String> = emptyList(),
    val homeworkDetails: String = "",
    val attendanceNotes: String = "",
    val studentRoles: List<Pair<String, String>> = emptyList(), // student name to role
    val requiredMaterials: List<String> = emptyList(),
    val generalNotes: String = "",
    val emergencyContact: String = ""
)

data class TeacherGoalItem(
    val id: Long = 0L,
    val title: String,
    val category: String = "educational", // educational | pedagogical | administrative | self_development
    val targetDateShamsi: String = "",
    val status: String = "in_progress", // in_progress | completed | postponed
    val progressPercent: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class TeacherTextSnippet(
    val id: Long = 0L,
    val title: String,
    val category: String = "parent_message", // parent_message | feedback | administrative | general
    val content: String,
    val usageCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

data class SeatingPlanItem(
    val id: Long = 0L,
    val classId: Long,
    val title: String, // چیدمان عادی، چیدمان امتحانی، چیدمان کار گروهی، نعلی
    val layoutType: String = "standard", // standard | exam | u_shape | pods
    val rowsCount: Int = 5,
    val colsCount: Int = 6,
    val isActive: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SeatingAssignmentItem(
    val id: Long = 0L,
    val planId: Long,
    val studentId: Long,
    val studentName: String = "",
    val seatRow: Int,
    val seatCol: Int,
    val deskLabel: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class StudentGroupingConfig(
    val classId: Long,
    val titlePrefix: String = "گروه",
    val groupingMode: String = "by_group_count", // by_group_count | by_members_per_group
    val groupCount: Int = 4,
    val membersPerGroup: Int = 5,
    val balanceCriteria: String = "random", // random | mixed_abilities | alphabetical | gender_separated
    val allowGenderSeparation: Boolean = false,
    val groupType: String = "permanent", // permanent | temporary | subject_specific | project
    val subject: String = "",
    val colorTags: List<String> = listOf("gold", "emerald", "turquoise", "indigo", "coral", "forest")
)

data class CalculatorHistoryItem(
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)
