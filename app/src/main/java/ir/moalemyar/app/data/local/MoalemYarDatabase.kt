package ir.moalemyar.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * پایگاه داده کاملاً محلی معلم‌یار.
 * هیچ اتصال شبکه‌ای در این لایه وجود ندارد.
 */
class MoalemYarDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE classes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                grade TEXT NOT NULL DEFAULT '',
                school_year TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                class_id INTEGER NOT NULL,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL,
                national_id TEXT NOT NULL DEFAULT '',
                birth_date TEXT NOT NULL DEFAULT '',
                parent_name TEXT NOT NULL DEFAULT '',
                parent_phone TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_students_class ON students(class_id)")
        db.execSQL("""
            CREATE TABLE attendance (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                class_id INTEGER NOT NULL,
                date_shamsi TEXT NOT NULL,
                status TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                UNIQUE(student_id, date_shamsi),
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE assignments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                class_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                due_date_shamsi TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'open',
                created_at INTEGER NOT NULL,
                FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE reminders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'عمومی',
                due_at INTEGER NOT NULL,
                repeat_rule TEXT NOT NULL DEFAULT 'none',
                priority TEXT NOT NULL DEFAULT 'normal',
                completed INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE weekly_lessons (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                class_id INTEGER NOT NULL,
                weekday INTEGER NOT NULL,
                period INTEGER NOT NULL,
                subject TEXT NOT NULL,
                start_time TEXT NOT NULL DEFAULT '',
                end_time TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE questions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                subject TEXT NOT NULL,
                grade TEXT NOT NULL DEFAULT '',
                question TEXT NOT NULL,
                question_type TEXT NOT NULL,
                options_json TEXT NOT NULL DEFAULT '',
                answer TEXT NOT NULL DEFAULT '',
                score REAL NOT NULL DEFAULT 1
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                event_date_shamsi TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'عمومی'
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                amount INTEGER NOT NULL,
                expense_date_shamsi TEXT NOT NULL,
                note TEXT NOT NULL DEFAULT ''
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE teacher_notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                body TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // نسخه‌بندی مهاجرت‌ها عمداً بدون حذف داده‌ها انجام می‌شود.
        if (oldVersion < 2) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_reminders_due ON reminders(due_at, completed)")
        }
    }

    fun insert(table: String, values: ContentValues): Long =
        writableDatabase.insertOrThrow(requireAllowedTable(table), null, values)

    fun update(table: String, id: Long, values: ContentValues): Int =
        writableDatabase.update(requireAllowedTable(table), values, "id = ?", arrayOf(id.toString()))

    fun delete(table: String, id: Long): Int =
        writableDatabase.delete(requireAllowedTable(table), "id = ?", arrayOf(id.toString()))

    fun query(
        table: String,
        columns: Array<String> = arrayOf("*"),
        selection: String? = null,
        selectionArgs: Array<String>? = null,
        orderBy: String? = "id DESC"
    ) = readableDatabase.query(
        requireAllowedTable(table), columns, selection, selectionArgs, null, null, orderBy
    )

    fun <T> transaction(block: (SQLiteDatabase) -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val result = block(db)
            db.setTransactionSuccessful()
            result
        } finally {
            db.endTransaction()
        }
    }

    private fun requireAllowedTable(table: String): String {
        require(table in ALLOWED_TABLES) { "Unsupported local table" }
        return table
    }

    companion object {
        private const val DATABASE_NAME = "moalem_yar_local.db"
        private const val DATABASE_VERSION = 1
        private val ALLOWED_TABLES = setOf(
            "classes", "students", "attendance", "assignments", "reminders",
            "weekly_lessons", "questions", "events", "expenses", "teacher_notes"
        )

        @Volatile private var instance: MoalemYarDatabase? = null

        fun getInstance(context: Context): MoalemYarDatabase =
            instance ?: synchronized(this) {
                instance ?: MoalemYarDatabase(context).also { instance = it }
            }
    }
}

object LocalRecordFactory {
    fun values(vararg entries: Pair<String, Any?>): ContentValues =
        ContentValues().apply {
            entries.forEach { (key, value) ->
                when (value) {
                    null -> putNull(key)
                    is String -> put(key, value)
                    is Int -> put(key, value)
                    is Long -> put(key, value)
                    is Double -> put(key, value)
                    is Float -> put(key, value)
                    is Boolean -> put(key, if (value) 1 else 0)
                    else -> put(key, value.toString())
                }
            }
        }
}
