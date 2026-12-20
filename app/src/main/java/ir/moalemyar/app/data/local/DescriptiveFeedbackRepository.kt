package ir.moalemyar.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException

data class CustomDescriptiveFeedback(
    val id: Long,
    val subject: String,
    val level: String,
    val text: String
)

data class CustomDescriptiveLevel(
    val id: Long,
    val title: String,
    val position: Int
)

/** Shared, offline-only storage for teacher-created descriptive feedback and levels. */
class DescriptiveFeedbackRepository(appContext: Context) {
    private val appContext = appContext.applicationContext
    private val db get() = MoalemYarDatabase.getInstance(appContext)

    fun getFeedback(): List<CustomDescriptiveFeedback> =
        db.query("descriptive_feedback_custom", orderBy = "subject ASC, level ASC, id DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(
                    CustomDescriptiveFeedback(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        subject = c.getString(c.getColumnIndexOrThrow("subject")).orEmpty(),
                        level = c.getString(c.getColumnIndexOrThrow("level")).orEmpty(),
                        text = c.getString(c.getColumnIndexOrThrow("feedback_text")).orEmpty()
                    )
                )
            }
        }

    fun getLevels(): List<CustomDescriptiveLevel> =
        db.query("descriptive_feedback_levels", orderBy = "position ASC, id ASC").use { c ->
            buildList {
                while (c.moveToNext()) add(
                    CustomDescriptiveLevel(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        title = c.getString(c.getColumnIndexOrThrow("title")).orEmpty(),
                        position = c.getInt(c.getColumnIndexOrThrow("position"))
                    )
                )
            }
        }

    fun saveFeedback(id: Long?, subject: String, level: String, text: String): Boolean {
        val cleanSubject = subject.trim()
        val cleanLevel = level.trim()
        val cleanText = text.trim()
        if (cleanSubject.isBlank() || cleanLevel.isBlank() || cleanText.isBlank()) return false
        val now = System.currentTimeMillis()
        val values = LocalRecordFactory.values(
            "subject" to cleanSubject,
            "level" to cleanLevel,
            "feedback_text" to cleanText,
            "created_at" to now,
            "updated_at" to now
        )
        return try {
            if (id == null) db.insert("descriptive_feedback_custom", values) > 0
            else {
                values.remove("created_at")
                db.update("descriptive_feedback_custom", id, values) > 0
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun deleteFeedback(id: Long): Boolean =
        db.delete("descriptive_feedback_custom", id) > 0

    fun saveLevel(id: Long?, title: String): Boolean {
        val clean = title.trim()
        if (clean.isBlank()) return false
        val now = System.currentTimeMillis()
        val values = LocalRecordFactory.values(
            "title" to clean,
            "position" to (getLevels().maxOfOrNull { it.position }?.plus(1) ?: 0),
            "created_at" to now
        )
        return try {
            if (id == null) db.insert("descriptive_feedback_levels", values) > 0
            else {
                val previousTitle = getLevels().firstOrNull { it.id == id }?.title.orEmpty()
                db.transaction { sqlDb ->
                    val changed = sqlDb.update("descriptive_feedback_levels", values, "id = ?", arrayOf(id.toString()))
                    if (changed > 0 && previousTitle.isNotBlank() && previousTitle != clean) {
                        val feedbackValues = LocalRecordFactory.values("level" to clean, "updated_at" to now)
                        sqlDb.update("descriptive_feedback_custom", feedbackValues, "level = ?", arrayOf(previousTitle))
                    }
                    changed > 0
                }
            }
        } catch (_: SQLiteConstraintException) {
            false
        }
    }

    fun deleteLevel(id: Long): Boolean {
        val title = getLevels().firstOrNull { it.id == id }?.title ?: return false
        val inUse = db.query(
            "descriptive_feedback_custom",
            arrayOf("id"),
            "level = ?",
            arrayOf(title),
            null
        ).use { it.moveToFirst() }
        if (inUse) return false
        return db.delete("descriptive_feedback_levels", id) > 0
    }
}
