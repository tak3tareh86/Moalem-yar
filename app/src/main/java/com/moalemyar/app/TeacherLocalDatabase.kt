package com.moalemyar.app

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "students")
data class StudentRecord(
    @PrimaryKey val id: String,
    val fullName: String,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val archivedAt: Long? = null
)

@Entity(
    tableName = "enrollments",
    indices = [Index("studentId"), Index(value = ["schoolYear", "grade", "classCode"])]
)
data class EnrollmentRecord(
    @PrimaryKey val id: String,
    val studentId: String,
    val schoolYear: String,
    val grade: Int,
    val classCode: String,
    val startedAt: Long,
    val endedAt: Long? = null
)

@Entity(
    tableName = "attendance",
    indices = [Index("studentId"), Index(value = ["schoolYear", "grade", "classCode", "dateKey"])]
)
data class AttendanceRecord(
    @PrimaryKey val id: String,
    val studentId: String,
    val schoolYear: String,
    val grade: Int,
    val classCode: String,
    val dateKey: String,
    val status: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val finalized: Boolean = false
)


@Entity(tableName = "teaching_sessions", indices = [Index(value = ["schoolYear", "grade", "classCode", "startedAt"])])
data class TeachingSessionRecord(
    @PrimaryKey val id: String,
    val schoolYear: String,
    val grade: Int,
    val classCode: String,
    val subject: String,
    val topic: String,
    val objectives: String,
    val lessonPlan: String,
    val stage: String,
    val activityNotes: String,
    @ColumnInfo(defaultValue = "''") val groupPath: String = "",
    val teacherNotes: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val outcome: String = "در حال اجرا",
    @ColumnInfo(defaultValue = "0") val stageStartedAt: Long = startedAt,
    @ColumnInfo(defaultValue = "'{}'") val stageDurations: String = "{}"
)


@Entity(tableName = "learning_groups", indices = [Index(value = ["schoolYear", "grade", "classCode"])])
data class LearningGroupRecord(
    @PrimaryKey val id: String,
    val schoolYear: String,
    val grade: Int,
    val classCode: String,
    val name: String,
    val strategy: String,
    val leaderStudentId: String? = null,
    @ColumnInfo(defaultValue = "''") val activityTitle: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_group_members", indices = [Index("groupId"), Index("studentId")])
data class LearningGroupMemberRecord(
    @PrimaryKey val id: String,
    val groupId: String,
    val studentId: String,
    val assignedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_profiles", primaryKeys = ["studentId", "schoolYear", "grade", "classCode"])
data class LearningProfileRecord(
    val studentId: String,
    val schoolYear: String,
    val grade: Int,
    val classCode: String,
    val skillLevel: Int = 2,
    val strengths: String = "",
    val learningNeeds: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders", indices = [Index(value = ["dueAt", "completed"])])
data class ReminderRecord(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val notes: String = "",
    val dueAt: Long,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_messages", indices = [Index(value = ["conversationId", "createdAt"])])
data class AssistantMessageRecord(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface TeacherDao {
    @Query("SELECT * FROM reminders ORDER BY completed ASC, dueAt ASC")
    suspend fun allReminders(): List<ReminderRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putReminder(reminder: ReminderRecord)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    @Query("UPDATE reminders SET completed = :completed WHERE id = :id")
    suspend fun setReminderCompleted(id: String, completed: Boolean)

    @Query("SELECT * FROM assistant_messages WHERE conversationId = :conversationId ORDER BY createdAt")
    suspend fun assistantMessages(conversationId: String): List<AssistantMessageRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAssistantMessage(message: AssistantMessageRecord)

    @Query("DELETE FROM assistant_messages WHERE conversationId = :conversationId")
    suspend fun clearAssistantMessages(conversationId: String)

    @Query("SELECT * FROM students WHERE archivedAt IS NULL ORDER BY fullName")
    suspend fun activeStudents(): List<StudentRecord>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun student(id: String): StudentRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putStudent(student: StudentRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putStudents(students: List<StudentRecord>)

    @Query("UPDATE students SET archivedAt = :at WHERE id = :id")
    suspend fun archiveStudent(id: String, at: Long = System.currentTimeMillis())

    @Query("SELECT * FROM enrollments WHERE endedAt IS NULL AND schoolYear = :year AND grade = :grade AND classCode = :code")
    suspend fun currentClass(year: String, grade: Int, code: String): List<EnrollmentRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putEnrollment(enrollment: EnrollmentRecord)

    @Query("UPDATE enrollments SET endedAt = :at WHERE id = :id AND endedAt IS NULL")
    suspend fun closeEnrollment(id: String, at: Long)

    @Query("SELECT * FROM attendance WHERE schoolYear = :year AND grade = :grade AND classCode = :code AND dateKey = :date")
    suspend fun attendanceForClass(year: String, grade: Int, code: String, date: String): List<AttendanceRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAttendance(records: List<AttendanceRecord>)

    @Query("UPDATE attendance SET finalized = :finalized, updatedAt = :at WHERE schoolYear = :year AND grade = :grade AND classCode = :code AND dateKey = :date")
    suspend fun finalizeAttendance(year: String, grade: Int, code: String, date: String, finalized: Boolean, at: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTeachingSession(session: TeachingSessionRecord)

    @Query("SELECT * FROM teaching_sessions WHERE schoolYear = :year AND grade = :grade AND classCode = :code ORDER BY startedAt DESC")
    suspend fun teachingSessions(year: String, grade: Int, code: String): List<TeachingSessionRecord>

    @Query("SELECT * FROM teaching_sessions WHERE id = :id LIMIT 1")
    suspend fun teachingSession(id: String): TeachingSessionRecord?

    @Query("UPDATE teaching_sessions SET subject = :subject, topic = :topic, objectives = :objectives, lessonPlan = :lessonPlan, stage = :stage, activityNotes = :activityNotes, groupPath = :groupPath, teacherNotes = :teacherNotes, stageStartedAt = :stageStartedAt, stageDurations = :stageDurations WHERE id = :id AND endedAt IS NULL")
    suspend fun updateTeachingSessionDraft(id: String, subject: String, topic: String, objectives: String, lessonPlan: String, stage: String, activityNotes: String, groupPath: String, teacherNotes: String, stageStartedAt: Long, stageDurations: String)

    @Query("UPDATE teaching_sessions SET endedAt = :endedAt, outcome = :outcome, teacherNotes = :notes, stageStartedAt = :stageStartedAt, stageDurations = :stageDurations WHERE id = :id AND endedAt IS NULL")
    suspend fun finishTeachingSession(id: String, endedAt: Long, outcome: String, notes: String, stageStartedAt: Long, stageDurations: String)

    @Query("SELECT COUNT(*) FROM students")
    suspend fun studentCount(): Int
    @Query("SELECT COUNT(*) FROM (SELECT e.schoolYear, e.grade, e.classCode FROM enrollments e INNER JOIN students s ON s.id = e.studentId WHERE e.endedAt IS NULL AND s.archivedAt IS NULL GROUP BY e.schoolYear, e.grade, e.classCode)")
    suspend fun activeClassCount(): Int

    @Query("SELECT COUNT(*) FROM enrollments")
    suspend fun enrollmentCount(): Int

    @Query("SELECT * FROM learning_groups WHERE schoolYear = :year AND grade = :grade AND classCode = :code ORDER BY createdAt")
    suspend fun learningGroups(year: String, grade: Int, code: String): List<LearningGroupRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLearningGroup(group: LearningGroupRecord)

    @Query("UPDATE learning_groups SET leaderStudentId = :studentId WHERE id = :groupId")
    suspend fun updateLearningGroupLeader(groupId: String, studentId: String)

    @Query("UPDATE learning_groups SET activityTitle = :activityTitle WHERE id = :groupId")
    suspend fun updateLearningGroupActivity(groupId: String, activityTitle: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLearningGroupMembers(members: List<LearningGroupMemberRecord>)

    @Query("SELECT * FROM learning_group_members WHERE groupId = :groupId")
    suspend fun membersOfLearningGroup(groupId: String): List<LearningGroupMemberRecord>

    @Query("DELETE FROM learning_group_members WHERE groupId IN (SELECT id FROM learning_groups WHERE schoolYear = :year AND grade = :grade AND classCode = :code)")
    suspend fun clearLearningGroupMembers(year: String, grade: Int, code: String)

    @Query("DELETE FROM learning_groups WHERE schoolYear = :year AND grade = :grade AND classCode = :code")
    suspend fun clearLearningGroups(year: String, grade: Int, code: String)

    @Query("SELECT * FROM learning_profiles WHERE schoolYear = :year AND grade = :grade AND classCode = :code")
    suspend fun learningProfiles(year: String, grade: Int, code: String): List<LearningProfileRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLearningProfile(profile: LearningProfileRecord)

    @Query("SELECT * FROM attendance WHERE schoolYear = :year AND grade = :grade AND classCode = :code AND dateKey BETWEEN :fromDate AND :toDate ORDER BY dateKey")
    suspend fun attendanceRange(year: String, grade: Int, code: String, fromDate: String, toDate: String): List<AttendanceRecord>

    @Query("SELECT * FROM teaching_sessions WHERE schoolYear = :year AND grade = :grade AND classCode = :code AND startedAt BETWEEN :fromAt AND :toAt ORDER BY startedAt DESC")
    suspend fun teachingSessionsRange(year: String, grade: Int, code: String, fromAt: Long, toAt: Long): List<TeachingSessionRecord>

}

@Database(
    entities = [StudentRecord::class, EnrollmentRecord::class, AttendanceRecord::class, TeachingSessionRecord::class, LearningGroupRecord::class, LearningGroupMemberRecord::class, LearningProfileRecord::class, AssistantMessageRecord::class, ReminderRecord::class],
    version = 8,
    exportSchema = true
)
abstract class TeacherLocalDatabase : RoomDatabase() {
    abstract fun teacherDao(): TeacherDao

    companion object {
        @Volatile private var INSTANCE: TeacherLocalDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS teaching_sessions (id TEXT NOT NULL PRIMARY KEY, schoolYear TEXT NOT NULL, grade INTEGER NOT NULL, classCode TEXT NOT NULL, subject TEXT NOT NULL, topic TEXT NOT NULL, objectives TEXT NOT NULL, lessonPlan TEXT NOT NULL, stage TEXT NOT NULL, activityNotes TEXT NOT NULL, teacherNotes TEXT NOT NULL, startedAt INTEGER NOT NULL, endedAt INTEGER, outcome TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_teaching_sessions_schoolYear_grade_classCode_startedAt ON teaching_sessions(schoolYear, grade, classCode, startedAt)")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE teaching_sessions ADD COLUMN stageStartedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE teaching_sessions ADD COLUMN stageDurations TEXT NOT NULL DEFAULT '{}'")
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE teaching_sessions ADD COLUMN groupPath TEXT NOT NULL DEFAULT ''")
                val marker = "مسیر گروه‌های چندپایه: "
                db.execSQL("UPDATE teaching_sessions SET groupPath = CASE WHEN instr(activityNotes, char(10) || '" + marker + "') > 0 THEN substr(activityNotes, instr(activityNotes, char(10) || '" + marker + "') + length(char(10) || '" + marker + "')) ELSE '' END, activityNotes = CASE WHEN instr(activityNotes, char(10) || '" + marker + "') > 0 THEN trim(replace(substr(activityNotes, 1, instr(activityNotes, char(10) || '" + marker + "') - 1), 'فعالیت‌ها: ', '')) ELSE activityNotes END")
            }
        }


        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS learning_groups (id TEXT NOT NULL PRIMARY KEY, schoolYear TEXT NOT NULL, grade INTEGER NOT NULL, classCode TEXT NOT NULL, name TEXT NOT NULL, strategy TEXT NOT NULL, leaderStudentId TEXT, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_learning_groups_schoolYear_grade_classCode ON learning_groups(schoolYear, grade, classCode)")
                db.execSQL("CREATE TABLE IF NOT EXISTS learning_group_members (id TEXT NOT NULL PRIMARY KEY, groupId TEXT NOT NULL, studentId TEXT NOT NULL, assignedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_learning_group_members_groupId ON learning_group_members(groupId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_learning_group_members_studentId ON learning_group_members(studentId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS learning_profiles (studentId TEXT NOT NULL, schoolYear TEXT NOT NULL, grade INTEGER NOT NULL, classCode TEXT NOT NULL, skillLevel INTEGER NOT NULL, strengths TEXT NOT NULL, learningNeeds TEXT NOT NULL, updatedAt INTEGER NOT NULL, PRIMARY KEY(studentId, schoolYear, grade, classCode))")
            }
        }

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE learning_groups ADD COLUMN activityTitle TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS assistant_messages (id TEXT NOT NULL PRIMARY KEY, conversationId TEXT NOT NULL, role TEXT NOT NULL, content TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_assistant_messages_conversationId_createdAt ON assistant_messages(conversationId, createdAt)")
            }
        }

        private val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS reminders (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, category TEXT NOT NULL, notes TEXT NOT NULL, dueAt INTEGER NOT NULL, completed INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reminders_dueAt_completed ON reminders(dueAt, completed)")
            }
        }

        fun closeForRestore() { synchronized(this) { INSTANCE?.close(); INSTANCE = null } }

        fun get(context: Context): TeacherLocalDatabase =
            INSTANCE?.takeIf { it.isOpen } ?: synchronized(this) {
                INSTANCE?.takeIf { it.isOpen } ?: Room.databaseBuilder(
                    context.applicationContext,
                    TeacherLocalDatabase::class.java,
                    "moalem_yar_local.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8).build().also { INSTANCE = it }
            }
    }
}

/**
 * One-time, idempotent import of the previous SharedPreferences/JSON store.
 * Existing preference values are deliberately retained as a recovery copy.
 * schoolYear is explicitly marked as legacy/unknown rather than guessed.
 */
suspend fun importLegacyTeacherData(context: Context, db: TeacherLocalDatabase) = withContext(Dispatchers.IO) {
    val dao = db.teacherDao()
    val prefs = context.getSharedPreferences("moalem_yar_students", Context.MODE_PRIVATE)
    val attendancePrefs = context.getSharedPreferences("moalem_yar_attendance", Context.MODE_PRIVATE)
    val enrollmentPrefs = context.getSharedPreferences("moalem_yar_enrollments", Context.MODE_PRIVATE)
    val marker = context.getSharedPreferences("moalem_yar_migrations", Context.MODE_PRIVATE)
    if (marker.getBoolean("room_v1_imported", false)) return@withContext

    db.withTransactionCompat {
        val rawStudents = JSONArray(prefs.getString("roster", "[]"))
        val students = (0 until rawStudents.length()).map { i ->
            val item = rawStudents.getJSONObject(i)
            StudentRecord(
                id = item.getString("id"),
                fullName = item.getString("name"),
                photoPath = item.optString("photo").takeIf { it.isNotBlank() }
            )
        }
        dao.putStudents(students)

        val legacyYear = "legacy-unknown"
        val enrollmentRows = mutableListOf<EnrollmentRecord>()
        enrollmentPrefs.all.forEach { (classIdentity, value) ->
            if (value is String && classIdentity.matches(Regex("[1-6]_.+"))) {
                val parts = classIdentity.split("_", limit = 2)
                val grade = parts[0].toIntOrNull() ?: return@forEach
                val ids = runCatching { JSONArray(value) }.getOrNull() ?: return@forEach
                for (i in 0 until ids.length()) {
                    val studentId = ids.optString(i)
                    enrollmentRows += EnrollmentRecord(
                        id = "${legacyYear}_${grade}_${parts[1]}_${studentId}",
                        studentId = studentId,
                        schoolYear = legacyYear,
                        grade = grade,
                        classCode = parts[1],
                        startedAt = 0L
                    )
                }
            }
        }
        if (enrollmentRows.isNotEmpty()) dao.putEnrollmentRows(enrollmentRows)

        val attendanceRows = mutableListOf<AttendanceRecord>()
        attendancePrefs.all.forEach { (key, value) ->
            if (key.startsWith("finalized_") || value !is String || !key.matches(Regex("[1-6]_.+_\\d{4}-\\d{2}-\\d{2}"))) return@forEach
            val parts = key.split("_")
            if (parts.size < 3) return@forEach
            val grade = parts.first().toIntOrNull() ?: return@forEach
            val date = parts.last()
            val code = parts.subList(1, parts.size - 1).joinToString("_")
            val marks = runCatching { JSONObject(value) }.getOrNull() ?: return@forEach
            val finalized = attendancePrefs.getBoolean("finalized_$key", false)
            marks.keys().forEach { studentId ->
                attendanceRows += AttendanceRecord(
                    id = "${legacyYear}_${grade}_${code}_${date}_${studentId}",
                    studentId = studentId,
                    schoolYear = legacyYear,
                    grade = grade,
                    classCode = code,
                    dateKey = date,
                    status = marks.optString(studentId, "UNKNOWN"),
                    finalized = finalized
                )
            }
        }
        if (attendanceRows.isNotEmpty()) dao.putAttendance(attendanceRows)
    }
    marker.edit().putBoolean("room_v1_imported", true).apply()
}

private suspend fun TeacherDao.putEnrollmentRows(rows: List<EnrollmentRecord>) {
    rows.forEach { putEnrollment(it) }
}

private suspend fun TeacherLocalDatabase.withTransactionCompat(block: suspend () -> Unit) {
    withTransaction { block() }
}
