package ir.moalemyar.app.vault.core

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

/**
 * پایگاه داده کاملاً مجزا و ایزوله گاوصندوق اسناد.
 * این پایگاه داده هیچ ارتباطی با moalem_yar_local.db یا جستجوی سراسری برنامه ندارد
 * و در مسیر noBackupFilesDir/secure_vault/meta ذخیره می‌شود تا توسط پشتیبان سیستمی اندروید یا
 * سایر بخش‌های برنامه دیده نشود.
 */
class VaultDatabase private constructor(
    context: Context,
    dbFilePath: String
) : SQLiteOpenHelper(context.applicationContext, dbFilePath, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        runCatching { db.enableWriteAheadLogging() }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE vault_config (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE vault_folders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                category_code TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_vault_folders_cat ON vault_folders(category_code)")

        db.execSQL(
            """
            CREATE TABLE vault_documents (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                original_file_name TEXT NOT NULL,
                category_code TEXT NOT NULL,
                folder_id INTEGER,
                notes TEXT NOT NULL DEFAULT '',
                encrypted_file_name TEXT NOT NULL UNIQUE,
                stored_encrypted_size INTEGER NOT NULL,
                original_plain_size INTEGER NOT NULL,
                page_count INTEGER NOT NULL DEFAULT 0,
                default_rotation INTEGER NOT NULL DEFAULT 0,
                sha256_hex TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                last_viewed_at INTEGER NOT NULL DEFAULT 0,
                is_trashed INTEGER NOT NULL DEFAULT 0,
                trashed_at INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(folder_id) REFERENCES vault_folders(id) ON DELETE SET NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_vault_docs_cat ON vault_documents(category_code)")
        db.execSQL("CREATE INDEX idx_vault_docs_folder ON vault_documents(folder_id)")
        db.execSQL("CREATE INDEX idx_vault_docs_trashed ON vault_documents(is_trashed)")
        db.execSQL("CREATE INDEX idx_vault_docs_created ON vault_documents(created_at)")

        val now = System.currentTimeMillis()
        db.execSQL(
            "INSERT OR IGNORE INTO vault_config(key, value, updated_at) VALUES (?, ?, ?)",
            arrayOf<Any>(KEY_QUOTA_SCHEMA_VERSION, VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION.toString(), now)
        )
        db.execSQL(
            "INSERT OR IGNORE INTO vault_config(key, value, updated_at) VALUES (?, ?, ?)",
            arrayOf<Any>(KEY_QUOTA_MAX_BYTES, VaultStorageQuotaConfig.DEFAULT_INITIAL_CAPACITY_BYTES.toString(), now)
        )
        db.execSQL(
            "INSERT OR IGNORE INTO vault_config(key, value, updated_at) VALUES (?, ?, ?)",
            arrayOf<Any>(KEY_QUOTA_WARNING_PERCENT, VaultStorageQuotaConfig.DEFAULT_WARNING_THRESHOLD_PERCENT.toString(), now)
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // معماری مهاجرت نسخه‌دار: برای افزایش ظرفیت یا افزودن ستون‌ها در نسخه‌های بعدی
        // می‌توانید بدون از بین رفتن داده‌های موجود، مراحل مهاجرت را اینجا اضافه کنید.
        if (oldVersion < 1) {
            onCreate(db)
        }
    }

    companion object {
        const val DATABASE_FILE_NAME = "moalem_yar_vault.db"
        const val DATABASE_VERSION = 1

        const val KEY_QUOTA_SCHEMA_VERSION = "quota_schema_version"
        const val KEY_QUOTA_MAX_BYTES = "quota_max_bytes"
        const val KEY_QUOTA_WARNING_PERCENT = "quota_warning_percent"

        @Volatile
        private var instance: VaultDatabase? = null

        fun getVaultRootDir(context: Context): File {
            val base = context.noBackupFilesDir ?: context.filesDir
            return File(base, "secure_vault").apply { mkdirs() }
        }

        fun getVaultMetaDir(context: Context): File =
            File(getVaultRootDir(context), "meta").apply { mkdirs() }

        fun getVaultBlobsDir(context: Context): File =
            File(getVaultRootDir(context), "blobs").apply { mkdirs() }

        fun getDatabaseFile(context: Context): File =
            File(getVaultMetaDir(context), DATABASE_FILE_NAME)

        fun getInstance(context: Context): VaultDatabase {
            return instance ?: synchronized(this) {
                instance ?: VaultDatabase(
                    context.applicationContext,
                    getDatabaseFile(context.applicationContext).absolutePath
                ).also { instance = it }
            }
        }

        @Synchronized
        fun closeInstance() {
            runCatching { instance?.close() }
            instance = null
        }

        fun validateDatabaseFile(file: File) {
            val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            try {
                db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    require(cursor.moveToFirst() && cursor.getString(0) == "ok") {
                        "ساختار پایگاه داده گاوصندوق آسیب دیده است."
                    }
                }
                val tables = mutableSetOf<String>()
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
                    while (cursor.moveToNext()) tables += cursor.getString(0)
                }
                require(
                    "vault_config" in tables &&
                        "vault_folders" in tables &&
                        "vault_documents" in tables
                ) {
                    "این فایل متعلق به پایگاه داده گاوصندوق معلم‌یار نیست."
                }
            } finally {
                db.close()
            }
        }
    }
}
