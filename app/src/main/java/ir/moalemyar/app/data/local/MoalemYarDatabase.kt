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
                photo_path TEXT NOT NULL DEFAULT '',
                gender TEXT NOT NULL DEFAULT '',
                student_code TEXT NOT NULL DEFAULT '',
                birth_place TEXT NOT NULL DEFAULT '',
                nationality TEXT NOT NULL DEFAULT '',
                home_address TEXT NOT NULL DEFAULT '',
                postal_code TEXT NOT NULL DEFAULT '',
                academic_year TEXT NOT NULL DEFAULT '',
                student_number TEXT NOT NULL DEFAULT '',
                enrollment_date TEXT NOT NULL DEFAULT '',
                previous_school TEXT NOT NULL DEFAULT '',
                previous_grade TEXT NOT NULL DEFAULT '',
                enrollment_status TEXT NOT NULL DEFAULT 'در حال تحصیل',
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
                subject TEXT NOT NULL DEFAULT '',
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
                room TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT '',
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
                score REAL NOT NULL DEFAULT 1,
                difficulty TEXT NOT NULL DEFAULT 'medium',
                topic TEXT NOT NULL DEFAULT ''
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE question_packages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                subject TEXT NOT NULL DEFAULT '',
                grade TEXT NOT NULL DEFAULT '',
                source_file TEXT NOT NULL DEFAULT '',
                imported_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE question_package_items (
                package_id INTEGER NOT NULL,
                question_id INTEGER NOT NULL,
                PRIMARY KEY(package_id, question_id),
                FOREIGN KEY(package_id) REFERENCES question_packages(id) ON DELETE CASCADE,
                FOREIGN KEY(question_id) REFERENCES questions(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX idx_question_package_items_question ON question_package_items(question_id)")
        db.execSQL("""
            CREATE TABLE events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                event_date_shamsi TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'عمومی',
                end_date_shamsi TEXT NOT NULL DEFAULT '',
                start_time TEXT NOT NULL DEFAULT '',
                end_time TEXT NOT NULL DEFAULT '',
                all_day INTEGER NOT NULL DEFAULT 1,
                location TEXT NOT NULL DEFAULT '',
                priority TEXT NOT NULL DEFAULT 'normal',
                color_hex TEXT NOT NULL DEFAULT '',
                class_id INTEGER,
                subject TEXT NOT NULL DEFAULT '',
                student_id INTEGER,
                completed INTEGER NOT NULL DEFAULT 0,
                notes TEXT NOT NULL DEFAULT '',
                recurrence_type TEXT NOT NULL DEFAULT 'none',
                recurrence_interval INTEGER NOT NULL DEFAULT 1,
                recurrence_days TEXT NOT NULL DEFAULT '',
                recurrence_end_type TEXT NOT NULL DEFAULT 'never',
                recurrence_end_date TEXT NOT NULL DEFAULT '',
                recurrence_count INTEGER NOT NULL DEFAULT 0,
                academic_year TEXT NOT NULL DEFAULT '',
                series_parent_id INTEGER,
                created_at INTEGER NOT NULL DEFAULT 0,
                updated_at INTEGER NOT NULL DEFAULT 0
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
        db.execSQL("CREATE TABLE IF NOT EXISTS lesson_plans (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', lesson_date_shamsi TEXT NOT NULL DEFAULT '', objectives TEXT NOT NULL DEFAULT '', steps TEXT NOT NULL DEFAULT '', materials TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS learning_resources (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', grade TEXT NOT NULL DEFAULT '', resource_type TEXT NOT NULL DEFAULT 'note', uri TEXT NOT NULL DEFAULT '', description TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS evaluations (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, date_shamsi TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', criterion TEXT NOT NULL, level TEXT NOT NULL DEFAULT '', feedback TEXT NOT NULL DEFAULT '', FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS exams (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', exam_date_shamsi TEXT NOT NULL DEFAULT '', duration_minutes INTEGER NOT NULL DEFAULT 0, total_score REAL NOT NULL DEFAULT 0, instructions TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS exam_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, exam_id INTEGER NOT NULL, question_id INTEGER, question_text TEXT NOT NULL, score REAL NOT NULL DEFAULT 1, position INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(exam_id) REFERENCES exams(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS student_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, assignment_id INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'pending', submitted_at INTEGER, teacher_feedback TEXT NOT NULL DEFAULT '', score REAL, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(assignment_id) REFERENCES assignments(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS student_progress (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, subject TEXT NOT NULL, skill TEXT NOT NULL, progress_value REAL NOT NULL DEFAULT 0, note TEXT NOT NULL DEFAULT '', updated_at INTEGER NOT NULL, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS class_groups (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, title TEXT NOT NULL, color_tag TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS group_members (group_id INTEGER NOT NULL, student_id INTEGER NOT NULL, PRIMARY KEY(group_id, student_id), FOREIGN KEY(group_id) REFERENCES class_groups(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS communication_logs (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER, guardian_id INTEGER, contact_name TEXT NOT NULL DEFAULT '', contact_type TEXT NOT NULL DEFAULT 'guardian', method TEXT NOT NULL DEFAULT 'in_person', subject TEXT NOT NULL, details TEXT NOT NULL DEFAULT '', agreement TEXT NOT NULL DEFAULT '', happened_at INTEGER NOT NULL, happened_date_shamsi TEXT NOT NULL DEFAULT '', follow_up_date_shamsi TEXT NOT NULL DEFAULT '', status TEXT NOT NULL DEFAULT 'logged', FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE SET NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS teacher_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, details TEXT NOT NULL DEFAULT '', due_at INTEGER, priority TEXT NOT NULL DEFAULT 'normal', completed INTEGER NOT NULL DEFAULT 0, due_time TEXT NOT NULL DEFAULT '', category TEXT NOT NULL DEFAULT 'کار شخصی', class_id INTEGER, subject TEXT NOT NULL DEFAULT '', sort_order INTEGER NOT NULL DEFAULT 0, postponed_from_date TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS worksheets (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', grade TEXT NOT NULL DEFAULT '', body TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS class_finance (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER, title TEXT NOT NULL, amount INTEGER NOT NULL, direction TEXT NOT NULL, date_shamsi TEXT NOT NULL, note TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE IF NOT EXISTS app_preferences (preference_key TEXT PRIMARY KEY, preference_value TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS student_stars (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, category TEXT NOT NULL, date_shamsi TEXT NOT NULL, note TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS exam_results (id INTEGER PRIMARY KEY AUTOINCREMENT, exam_id INTEGER NOT NULL, student_id INTEGER NOT NULL, score REAL, descriptive_level TEXT NOT NULL DEFAULT '', note TEXT NOT NULL DEFAULT '', recorded_at INTEGER NOT NULL, UNIQUE(exam_id, student_id), FOREIGN KEY(exam_id) REFERENCES exams(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS class_seating (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, student_id INTEGER NOT NULL, seat_row INTEGER NOT NULL, seat_col INTEGER NOT NULL, updated_at INTEGER NOT NULL, UNIQUE(class_id, student_id), FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS reading_checks (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, student_id INTEGER NOT NULL, date_shamsi TEXT NOT NULL, passage_title TEXT NOT NULL, words_count INTEGER NOT NULL, duration_seconds INTEGER NOT NULL, wpm INTEGER NOT NULL, errors_note TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS class_subjects (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, title TEXT NOT NULL, is_custom INTEGER NOT NULL DEFAULT 0, position INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL, UNIQUE(class_id, title), FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS report_card_entries (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, term_title TEXT NOT NULL, subject TEXT NOT NULL, descriptive_level TEXT NOT NULL DEFAULT '', teacher_comment TEXT NOT NULL DEFAULT '', updated_at INTEGER NOT NULL, UNIQUE(student_id, term_title, subject), FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS student_term_remarks (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, term_title TEXT NOT NULL, discipline_level TEXT NOT NULL DEFAULT 'خیلی خوب', cooperation_level TEXT NOT NULL DEFAULT 'خیلی خوب', hygiene_level TEXT NOT NULL DEFAULT 'خیلی خوب', general_comment TEXT NOT NULL DEFAULT '', updated_at INTEGER NOT NULL, UNIQUE(student_id, term_title), FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS descriptive_feedback_custom (id INTEGER PRIMARY KEY AUTOINCREMENT, subject TEXT NOT NULL, level TEXT NOT NULL, feedback_text TEXT NOT NULL, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, UNIQUE(subject, level, feedback_text))")
        db.execSQL("CREATE TABLE IF NOT EXISTS descriptive_feedback_levels (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL UNIQUE, position INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)")
        createDossierTables(db)
        createCalendarTables(db)
        seedDefaultCalendarCategories(db)
        createStudioTables(db)
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reminders_due ON reminders(due_at, completed)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_evaluations_student ON evaluations(student_id, date_shamsi)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_tasks_assignment ON student_tasks(assignment_id, status)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_communication_student ON communication_logs(student_id, happened_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_stars_class ON student_stars(class_id, student_id, date_shamsi)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_exam_results_exam ON exam_results(exam_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_class_seating_class ON class_seating(class_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reading_checks_class ON reading_checks(class_id, created_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_class_subjects_class ON class_subjects(class_id, position)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_report_card_student ON report_card_entries(student_id, term_title)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // نسخه‌بندی مهاجرت‌ها عمداً بدون حذف داده‌ها انجام می‌شود.
        if (oldVersion < 2) {
        db.execSQL("CREATE TABLE IF NOT EXISTS lesson_plans (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', lesson_date_shamsi TEXT NOT NULL DEFAULT '', objectives TEXT NOT NULL DEFAULT '', steps TEXT NOT NULL DEFAULT '', materials TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS learning_resources (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', grade TEXT NOT NULL DEFAULT '', resource_type TEXT NOT NULL DEFAULT 'note', uri TEXT NOT NULL DEFAULT '', description TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS evaluations (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, date_shamsi TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', criterion TEXT NOT NULL, level TEXT NOT NULL DEFAULT '', feedback TEXT NOT NULL DEFAULT '', FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS exams (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', exam_date_shamsi TEXT NOT NULL DEFAULT '', duration_minutes INTEGER NOT NULL DEFAULT 0, total_score REAL NOT NULL DEFAULT 0, instructions TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS exam_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, exam_id INTEGER NOT NULL, question_id INTEGER, question_text TEXT NOT NULL, score REAL NOT NULL DEFAULT 1, position INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(exam_id) REFERENCES exams(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS student_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, assignment_id INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'pending', submitted_at INTEGER, teacher_feedback TEXT NOT NULL DEFAULT '', score REAL, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(assignment_id) REFERENCES assignments(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS student_progress (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, subject TEXT NOT NULL, skill TEXT NOT NULL, progress_value REAL NOT NULL DEFAULT 0, note TEXT NOT NULL DEFAULT '', updated_at INTEGER NOT NULL, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS class_groups (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, title TEXT NOT NULL, color_tag TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS group_members (group_id INTEGER NOT NULL, student_id INTEGER NOT NULL, PRIMARY KEY(group_id, student_id), FOREIGN KEY(group_id) REFERENCES class_groups(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS communication_logs (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER, contact_name TEXT NOT NULL DEFAULT '', contact_type TEXT NOT NULL DEFAULT 'guardian', method TEXT NOT NULL DEFAULT 'in_person', subject TEXT NOT NULL, details TEXT NOT NULL DEFAULT '', happened_at INTEGER NOT NULL, follow_up_date_shamsi TEXT NOT NULL DEFAULT '', status TEXT NOT NULL DEFAULT 'logged', FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE SET NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS teacher_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, details TEXT NOT NULL DEFAULT '', due_at INTEGER, priority TEXT NOT NULL DEFAULT 'normal', completed INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS worksheets (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', grade TEXT NOT NULL DEFAULT '', body TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS class_finance (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER, title TEXT NOT NULL, amount INTEGER NOT NULL, direction TEXT NOT NULL, date_shamsi TEXT NOT NULL, note TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE IF NOT EXISTS app_preferences (preference_key TEXT PRIMARY KEY, preference_value TEXT NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reminders_due ON reminders(due_at, completed)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_evaluations_student ON evaluations(student_id, date_shamsi)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_tasks_assignment ON student_tasks(assignment_id, status)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_communication_student ON communication_logs(student_id, happened_at)")
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS student_stars (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, category TEXT NOT NULL, date_shamsi TEXT NOT NULL, note TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_stars_class ON student_stars(class_id, student_id, date_shamsi)")
        }
        if (oldVersion < 4) {
            val hasSubject = db.rawQuery("PRAGMA table_info(assignments)", null).use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                var found = false
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == "subject") {
                        found = true
                        break
                    }
                }
                found
            }
            if (!hasSubject) {
                db.execSQL("ALTER TABLE assignments ADD COLUMN subject TEXT NOT NULL DEFAULT ''")
            }
        }
        if (oldVersion < 5) {
            db.execSQL("CREATE TABLE IF NOT EXISTS exam_results (id INTEGER PRIMARY KEY AUTOINCREMENT, exam_id INTEGER NOT NULL, student_id INTEGER NOT NULL, score REAL, descriptive_level TEXT NOT NULL DEFAULT '', note TEXT NOT NULL DEFAULT '', recorded_at INTEGER NOT NULL, UNIQUE(exam_id, student_id), FOREIGN KEY(exam_id) REFERENCES exams(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
            db.execSQL("CREATE TABLE IF NOT EXISTS class_seating (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, student_id INTEGER NOT NULL, seat_row INTEGER NOT NULL, seat_col INTEGER NOT NULL, updated_at INTEGER NOT NULL, UNIQUE(class_id, student_id), FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
            db.execSQL("CREATE TABLE IF NOT EXISTS reading_checks (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, student_id INTEGER NOT NULL, date_shamsi TEXT NOT NULL, passage_title TEXT NOT NULL, words_count INTEGER NOT NULL, duration_seconds INTEGER NOT NULL, wpm INTEGER NOT NULL, errors_note TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE, FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_exam_results_exam ON exam_results(exam_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_class_seating_class ON class_seating(class_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_reading_checks_class ON reading_checks(class_id, created_at)")
        }
        if (oldVersion < 6) {
            val hasPhotoPath = db.rawQuery("PRAGMA table_info(students)", null).use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                var found = false
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0 && cursor.getString(nameIdx) == "photo_path") {
                        found = true
                        break
                    }
                }
                found
            }
            if (!hasPhotoPath) {
                db.execSQL("ALTER TABLE students ADD COLUMN photo_path TEXT NOT NULL DEFAULT ''")
            }
            db.execSQL("CREATE TABLE IF NOT EXISTS class_subjects (id INTEGER PRIMARY KEY AUTOINCREMENT, class_id INTEGER NOT NULL, title TEXT NOT NULL, is_custom INTEGER NOT NULL DEFAULT 0, position INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL, UNIQUE(class_id, title), FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
            db.execSQL("CREATE TABLE IF NOT EXISTS report_card_entries (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, term_title TEXT NOT NULL, subject TEXT NOT NULL, descriptive_level TEXT NOT NULL DEFAULT '', teacher_comment TEXT NOT NULL DEFAULT '', updated_at INTEGER NOT NULL, UNIQUE(student_id, term_title, subject), FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
            db.execSQL("CREATE TABLE IF NOT EXISTS student_term_remarks (id INTEGER PRIMARY KEY AUTOINCREMENT, student_id INTEGER NOT NULL, class_id INTEGER NOT NULL, term_title TEXT NOT NULL, discipline_level TEXT NOT NULL DEFAULT 'خیلی خوب', cooperation_level TEXT NOT NULL DEFAULT 'خیلی خوب', hygiene_level TEXT NOT NULL DEFAULT 'خیلی خوب', general_comment TEXT NOT NULL DEFAULT '', updated_at INTEGER NOT NULL, UNIQUE(student_id, term_title), FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE, FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_class_subjects_class ON class_subjects(class_id, position)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_report_card_student ON report_card_entries(student_id, term_title)")
        }
        if (oldVersion < 7) {
            db.execSQL("CREATE TABLE IF NOT EXISTS descriptive_feedback_custom (id INTEGER PRIMARY KEY AUTOINCREMENT, subject TEXT NOT NULL, level TEXT NOT NULL, feedback_text TEXT NOT NULL, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, UNIQUE(subject, level, feedback_text))")
            db.execSQL("CREATE TABLE IF NOT EXISTS descriptive_feedback_levels (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL UNIQUE, position INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)")
        }
        if (oldVersion < 10) {
            ensureColumnExists(db, "questions", "topic", "TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 9) {
            ensureColumnExists(db, "questions", "difficulty", "TEXT NOT NULL DEFAULT 'medium'")
        }
        if (oldVersion < 8) {
            db.execSQL("CREATE TABLE IF NOT EXISTS question_packages (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', grade TEXT NOT NULL DEFAULT '', source_file TEXT NOT NULL DEFAULT '', imported_at INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS question_package_items (package_id INTEGER NOT NULL, question_id INTEGER NOT NULL, PRIMARY KEY(package_id, question_id), FOREIGN KEY(package_id) REFERENCES question_packages(id) ON DELETE CASCADE, FOREIGN KEY(question_id) REFERENCES questions(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_question_package_items_question ON question_package_items(question_id)")
        }
        if (oldVersion < 11) {
            ensureColumnExists(db, "students", "gender", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "student_code", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "birth_place", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "nationality", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "home_address", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "postal_code", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "academic_year", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "student_number", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "enrollment_date", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "previous_school", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "previous_grade", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "students", "enrollment_status", "TEXT NOT NULL DEFAULT 'در حال تحصیل'")

            ensureColumnExists(db, "communication_logs", "guardian_id", "INTEGER")
            ensureColumnExists(db, "communication_logs", "happened_date_shamsi", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "communication_logs", "agreement", "TEXT NOT NULL DEFAULT ''")

            createDossierTables(db)
            backfillExistingStudentsDossier(db)
        }
        if (oldVersion < 12) {
            ensureColumnExists(db, "events", "end_date_shamsi", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "start_time", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "end_time", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "all_day", "INTEGER NOT NULL DEFAULT 1")
            ensureColumnExists(db, "events", "location", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "priority", "TEXT NOT NULL DEFAULT 'normal'")
            ensureColumnExists(db, "events", "color_hex", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "class_id", "INTEGER")
            ensureColumnExists(db, "events", "subject", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "student_id", "INTEGER")
            ensureColumnExists(db, "events", "completed", "INTEGER NOT NULL DEFAULT 0")
            ensureColumnExists(db, "events", "notes", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "recurrence_type", "TEXT NOT NULL DEFAULT 'none'")
            ensureColumnExists(db, "events", "recurrence_interval", "INTEGER NOT NULL DEFAULT 1")
            ensureColumnExists(db, "events", "recurrence_days", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "recurrence_end_type", "TEXT NOT NULL DEFAULT 'never'")
            ensureColumnExists(db, "events", "recurrence_end_date", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "recurrence_count", "INTEGER NOT NULL DEFAULT 0")
            ensureColumnExists(db, "events", "academic_year", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "events", "series_parent_id", "INTEGER")
            ensureColumnExists(db, "events", "created_at", "INTEGER NOT NULL DEFAULT 0")
            ensureColumnExists(db, "events", "updated_at", "INTEGER NOT NULL DEFAULT 0")

            ensureColumnExists(db, "teacher_tasks", "due_time", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "teacher_tasks", "category", "TEXT NOT NULL DEFAULT 'کار شخصی'")
            ensureColumnExists(db, "teacher_tasks", "class_id", "INTEGER")
            ensureColumnExists(db, "teacher_tasks", "subject", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "teacher_tasks", "sort_order", "INTEGER NOT NULL DEFAULT 0")
            ensureColumnExists(db, "teacher_tasks", "postponed_from_date", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "teacher_tasks", "notes", "TEXT NOT NULL DEFAULT ''")

            ensureColumnExists(db, "weekly_lessons", "room", "TEXT NOT NULL DEFAULT ''")
            ensureColumnExists(db, "weekly_lessons", "note", "TEXT NOT NULL DEFAULT ''")

            createCalendarTables(db)
            seedDefaultCalendarCategories(db)
        }
        if (oldVersion < 13) {
            createStudioTables(db)
        }
    }

    private fun ensureColumnExists(db: SQLiteDatabase, table: String, column: String, definition: String) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            var found = false
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == column) {
                    found = true
                    break
                }
            }
            found
        }
        if (!exists) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
        }
    }

    private fun createDossierTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_enrollments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                class_id INTEGER,
                academic_year TEXT NOT NULL DEFAULT '',
                grade_level TEXT NOT NULL DEFAULT '',
                class_title TEXT NOT NULL DEFAULT '',
                student_number TEXT NOT NULL DEFAULT '',
                enrollment_date TEXT NOT NULL DEFAULT '',
                previous_school TEXT NOT NULL DEFAULT '',
                previous_grade TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'در حال تحصیل',
                transfer_date TEXT NOT NULL DEFAULT '',
                transfer_reason TEXT NOT NULL DEFAULT '',
                departure_info TEXT NOT NULL DEFAULT '',
                is_current INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE SET NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_enrollments_student ON student_enrollments(student_id, is_current)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_guardians (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                full_name TEXT NOT NULL,
                relationship TEXT NOT NULL DEFAULT 'پدر',
                is_primary INTEGER NOT NULL DEFAULT 0,
                mobile_phone TEXT NOT NULL DEFAULT '',
                alt_phone TEXT NOT NULL DEFAULT '',
                home_work_phone TEXT NOT NULL DEFAULT '',
                occupation TEXT NOT NULL DEFAULT '',
                address TEXT NOT NULL DEFAULT '',
                preferred_contact_method TEXT NOT NULL DEFAULT 'تلفن',
                is_emergency_contact INTEGER NOT NULL DEFAULT 0,
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_guardians_student ON student_guardians(student_id, is_primary)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_health_profiles (
                student_id INTEGER PRIMARY KEY,
                is_restricted INTEGER NOT NULL DEFAULT 1,
                allergies TEXT NOT NULL DEFAULT '',
                medical_conditions TEXT NOT NULL DEFAULT '',
                medication_instructions TEXT NOT NULL DEFAULT '',
                physical_restrictions TEXT NOT NULL DEFAULT '',
                emergency_info TEXT NOT NULL DEFAULT '',
                emergency_contact_details TEXT NOT NULL DEFAULT '',
                health_notes TEXT NOT NULL DEFAULT '',
                document_refs TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_learning_profiles (
                student_id INTEGER PRIMARY KEY,
                learning_strengths TEXT NOT NULL DEFAULT '',
                learning_difficulties TEXT NOT NULL DEFAULT '',
                preferred_activities TEXT NOT NULL DEFAULT '',
                practice_areas TEXT NOT NULL DEFAULT '',
                special_interests TEXT NOT NULL DEFAULT '',
                participation_notes TEXT NOT NULL DEFAULT '',
                engagement_notes TEXT NOT NULL DEFAULT '',
                learning_goals TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_subject_skills (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                academic_year TEXT NOT NULL DEFAULT '',
                subject_name TEXT NOT NULL,
                skill_level TEXT NOT NULL DEFAULT 'خوب',
                observations TEXT NOT NULL DEFAULT '',
                progress_trend TEXT NOT NULL DEFAULT 'پایدار',
                improvement_areas TEXT NOT NULL DEFAULT '',
                evidence TEXT NOT NULL DEFAULT '',
                follow_up_date TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_subject_skills_student ON student_subject_skills(student_id, subject_name)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_behavioral_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                observation_type TEXT NOT NULL DEFAULT 'positive',
                date_shamsi TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'عمومی',
                description TEXT NOT NULL,
                context TEXT NOT NULL DEFAULT '',
                teacher_notes TEXT NOT NULL DEFAULT '',
                action_taken TEXT NOT NULL DEFAULT '',
                follow_up_date TEXT NOT NULL DEFAULT '',
                outcome TEXT NOT NULL DEFAULT '',
                history_log TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_behavioral_student ON student_behavioral_records(student_id, date_shamsi)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_support_plans (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                subject_or_area TEXT NOT NULL,
                learning_need TEXT NOT NULL DEFAULT '',
                initial_observation TEXT NOT NULL DEFAULT '',
                target_objective TEXT NOT NULL DEFAULT '',
                planned_activities TEXT NOT NULL DEFAULT '',
                start_date TEXT NOT NULL DEFAULT '',
                review_date TEXT NOT NULL DEFAULT '',
                expected_outcome TEXT NOT NULL DEFAULT '',
                actual_outcome TEXT NOT NULL DEFAULT '',
                teacher_notes TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'in_progress',
                before_metric TEXT NOT NULL DEFAULT '',
                after_metric TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_support_plans_student ON student_support_plans(student_id, status)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_documents (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'سایر',
                description TEXT NOT NULL DEFAULT '',
                file_name TEXT NOT NULL,
                file_path TEXT NOT NULL,
                mime_type TEXT NOT NULL DEFAULT 'application/pdf',
                size_bytes INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_student_documents_student ON student_documents(student_id, category)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_achievements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'درسی',
                date_shamsi TEXT NOT NULL DEFAULT '',
                description TEXT NOT NULL DEFAULT '',
                issuing_org TEXT NOT NULL DEFAULT '',
                attachment_doc_id INTEGER,
                teacher_notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY(attachment_doc_id) REFERENCES student_documents(id) ON DELETE SET NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_achievements_student ON student_achievements(student_id, date_shamsi)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS student_dossier_notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL,
                title TEXT NOT NULL,
                content TEXT NOT NULL DEFAULT '',
                date_shamsi TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'کلی',
                priority TEXT NOT NULL DEFAULT 'normal',
                follow_up_date TEXT NOT NULL DEFAULT '',
                is_sensitive INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_dossier_notes_student ON student_dossier_notes(student_id, is_sensitive)")
    }

    private fun backfillExistingStudentsDossier(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.execSQL("""
            INSERT INTO student_enrollments (
                student_id, class_id, academic_year, grade_level, class_title,
                student_number, enrollment_date, previous_school, previous_grade,
                status, transfer_date, transfer_reason, departure_info, is_current, created_at
            )
            SELECT s.id, s.class_id, COALESCE(c.school_year, ''), COALESCE(c.grade, ''),
                   COALESCE(c.title, ''), '', '', '', '', 'در حال تحصیل', '', '', '', 1, $now
            FROM students s
            LEFT JOIN classes c ON c.id = s.class_id
            WHERE NOT EXISTS (SELECT 1 FROM student_enrollments se WHERE se.student_id = s.id)
        """.trimIndent())

        db.execSQL("""
            UPDATE students
            SET academic_year = COALESCE(
                (SELECT c.school_year FROM classes c WHERE c.id = students.class_id), ''
            )
            WHERE academic_year = ''
        """.trimIndent())

        db.execSQL("""
            INSERT INTO student_guardians (
                student_id, full_name, relationship, is_primary, mobile_phone,
                alt_phone, home_work_phone, occupation, address, preferred_contact_method,
                is_emergency_contact, notes, created_at, updated_at
            )
            SELECT s.id,
                   CASE WHEN TRIM(s.parent_name) <> '' THEN TRIM(s.parent_name) ELSE 'ولی دانش‌آموز' END,
                   'ولی', 1, TRIM(s.parent_phone), '', '', '', '', 'تلفن', 1, '', $now, $now
            FROM students s
            WHERE (TRIM(s.parent_name) <> '' OR TRIM(s.parent_phone) <> '')
              AND NOT EXISTS (SELECT 1 FROM student_guardians sg WHERE sg.student_id = s.id)
        """.trimIndent())
    }

    private fun createCalendarTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_custom_categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL UNIQUE,
                color_hex TEXT NOT NULL DEFAULT '#006B58',
                icon_name TEXT NOT NULL DEFAULT 'event',
                is_default INTEGER NOT NULL DEFAULT 0,
                sort_order INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_event_exceptions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_id INTEGER NOT NULL,
                occurrence_date_shamsi TEXT NOT NULL,
                exception_type TEXT NOT NULL DEFAULT 'skipped',
                override_title TEXT NOT NULL DEFAULT '',
                override_date_shamsi TEXT NOT NULL DEFAULT '',
                override_start_time TEXT NOT NULL DEFAULT '',
                override_end_time TEXT NOT NULL DEFAULT '',
                override_location TEXT NOT NULL DEFAULT '',
                override_description TEXT NOT NULL DEFAULT '',
                override_completed INTEGER,
                override_notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                UNIQUE(event_id, occurrence_date_shamsi),
                FOREIGN KEY(event_id) REFERENCES events(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cal_exceptions_event ON calendar_event_exceptions(event_id, occurrence_date_shamsi)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_event_reminders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                source_type TEXT NOT NULL DEFAULT 'event',
                source_id INTEGER NOT NULL,
                offset_minutes INTEGER NOT NULL DEFAULT 0,
                custom_trigger_at INTEGER,
                label TEXT NOT NULL DEFAULT '',
                repeat_rule TEXT NOT NULL DEFAULT 'none',
                active INTEGER NOT NULL DEFAULT 1,
                last_fired_at INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cal_reminders_source ON calendar_event_reminders(source_type, source_id, active)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_event_attachments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_id INTEGER NOT NULL,
                file_name TEXT NOT NULL,
                file_path TEXT NOT NULL,
                mime_type TEXT NOT NULL DEFAULT 'application/pdf',
                size_bytes INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(event_id) REFERENCES events(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cal_attachments_event ON calendar_event_attachments(event_id)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_holidays (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                date_shamsi TEXT NOT NULL,
                end_date_shamsi TEXT NOT NULL DEFAULT '',
                holiday_type TEXT NOT NULL DEFAULT 'school',
                description TEXT NOT NULL DEFAULT '',
                is_hidden_official INTEGER NOT NULL DEFAULT 0,
                academic_year TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cal_holidays_date ON calendar_holidays(date_shamsi)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_academic_years (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL UNIQUE,
                start_date_shamsi TEXT NOT NULL,
                end_date_shamsi TEXT NOT NULL,
                is_active INTEGER NOT NULL DEFAULT 0,
                notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_academic_milestones (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                academic_year_id INTEGER NOT NULL,
                term_title TEXT NOT NULL DEFAULT '',
                month_index INTEGER NOT NULL DEFAULT 0,
                goal_type TEXT NOT NULL DEFAULT 'annual',
                title TEXT NOT NULL,
                target_date_shamsi TEXT NOT NULL DEFAULT '',
                end_date_shamsi TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'برنامه سالانه',
                status TEXT NOT NULL DEFAULT 'planned',
                notes TEXT NOT NULL DEFAULT '',
                week_start_shamsi TEXT NOT NULL DEFAULT '',
                completed INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(academic_year_id) REFERENCES calendar_academic_years(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cal_milestones_year ON calendar_academic_milestones(academic_year_id, goal_type, target_date_shamsi)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_weekly_templates (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS calendar_weekly_template_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                template_id INTEGER NOT NULL,
                weekday_offset INTEGER NOT NULL DEFAULT 0,
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'کار شخصی',
                start_time TEXT NOT NULL DEFAULT '',
                end_time TEXT NOT NULL DEFAULT '',
                priority TEXT NOT NULL DEFAULT 'normal',
                details TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(template_id) REFERENCES calendar_weekly_templates(id) ON DELETE CASCADE
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_cal_template_items_tpl ON calendar_weekly_template_items(template_id)")
    }

    private fun seedDefaultCalendarCategories(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val defaults = listOf(
            Triple("تدریس", "#006B58", "school"),
            Triple("آزمون", "#C62828", "quiz"),
            Triple("تکلیف", "#D97706", "assignment"),
            Triple("جلسه اولیا", "#0277BD", "groups"),
            Triple("جلسه مدرسه", "#5E35B1", "meeting"),
            Triple("اداری", "#455A64", "work"),
            Triple("رویداد مدرسه", "#00897B", "event"),
            Triple("فعالیت آموزشی", "#2E7D32", "menu_book"),
            Triple("کار شخصی", "#8D6E63", "task"),
            Triple("تعطیلی", "#B71C1C", "celebration"),
            Triple("تاریخ مهم", "#C9A23F", "star")
        )
        defaults.forEachIndexed { idx, (title, colorHex, iconName) ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO calendar_custom_categories(title, color_hex, icon_name, is_default, sort_order, created_at)
                VALUES (?, ?, ?, 1, ?, ?)
                """.trimIndent(),
                arrayOf<Any>(title, colorHex, iconName, idx, now)
            )
        }
    }

    private fun createStudioTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS studio_projects (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL DEFAULT 'worksheet',
                editor_kind TEXT NOT NULL DEFAULT 'worksheet',
                status TEXT NOT NULL DEFAULT 'draft',
                is_favorite INTEGER NOT NULL DEFAULT 0,
                subject TEXT NOT NULL DEFAULT '',
                grade TEXT NOT NULL DEFAULT '',
                class_id INTEGER,
                academic_year_id INTEGER,
                lesson_plan_id INTEGER,
                tags_json TEXT NOT NULL DEFAULT '[]',
                metadata_json TEXT NOT NULL DEFAULT '{}',
                page_settings_json TEXT NOT NULL DEFAULT '{}',
                payload_json TEXT NOT NULL DEFAULT '{}',
                attachment_ids_json TEXT NOT NULL DEFAULT '[]',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(class_id) REFERENCES classes(id) ON DELETE SET NULL,
                FOREIGN KEY(academic_year_id) REFERENCES calendar_academic_years(id) ON DELETE SET NULL,
                FOREIGN KEY(lesson_plan_id) REFERENCES lesson_plans(id) ON DELETE SET NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_studio_projects_cat ON studio_projects(category, status, updated_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_studio_projects_fav ON studio_projects(is_favorite, updated_at)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS studio_templates (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT 'worksheet',
                editor_kind TEXT NOT NULL DEFAULT 'worksheet',
                is_built_in INTEGER NOT NULL DEFAULT 0,
                grade_hint TEXT NOT NULL DEFAULT '',
                subject_hint TEXT NOT NULL DEFAULT '',
                metadata_json TEXT NOT NULL DEFAULT '{}',
                page_settings_json TEXT NOT NULL DEFAULT '{}',
                payload_json TEXT NOT NULL DEFAULT '{}',
                attachment_ids_json TEXT NOT NULL DEFAULT '[]',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_studio_templates_cat ON studio_templates(category, is_built_in)")

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS studio_assets (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                display_name TEXT NOT NULL,
                asset_type TEXT NOT NULL DEFAULT 'image',
                mime_type TEXT NOT NULL DEFAULT 'image/png',
                file_path TEXT NOT NULL,
                sha256 TEXT NOT NULL DEFAULT '',
                size_bytes INTEGER NOT NULL DEFAULT 0,
                width_px INTEGER NOT NULL DEFAULT 0,
                height_px INTEGER NOT NULL DEFAULT 0,
                rotation_degrees INTEGER NOT NULL DEFAULT 0,
                ref_count INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_studio_assets_hash ON studio_assets(sha256, asset_type)")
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
        private const val DATABASE_VERSION = 13
        private val ALLOWED_TABLES = setOf(
            "classes", "students", "attendance", "assignments", "reminders",
            "weekly_lessons", "questions", "events", "expenses", "teacher_notes",
            "lesson_plans", "learning_resources", "evaluations", "exams", "exam_questions",
            "student_tasks", "student_progress", "class_groups", "group_members",
            "communication_logs", "teacher_tasks", "worksheets", "class_finance",
            "app_preferences", "student_stars",
            "exam_results", "class_seating", "reading_checks",
            "class_subjects", "report_card_entries", "student_term_remarks",
            "descriptive_feedback_custom", "descriptive_feedback_levels",
            "question_packages", "question_package_items",
            "student_enrollments", "student_guardians", "student_health_profiles",
            "student_learning_profiles", "student_subject_skills", "student_behavioral_records",
            "student_support_plans", "student_documents", "student_achievements",
            "student_dossier_notes",
            "calendar_custom_categories", "calendar_event_exceptions",
            "calendar_event_reminders", "calendar_event_attachments",
            "calendar_holidays", "calendar_academic_years", "calendar_academic_milestones",
            "calendar_weekly_templates", "calendar_weekly_template_items",
            "studio_projects", "studio_templates", "studio_assets"
        )

        @Volatile private var instance: MoalemYarDatabase? = null

        fun getInstance(context: Context): MoalemYarDatabase =
            instance ?: synchronized(this) {
                instance ?: MoalemYarDatabase(context).also { instance = it }
            }

        fun closeInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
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
