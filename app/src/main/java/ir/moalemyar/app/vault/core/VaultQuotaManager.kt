package ir.moalemyar.app.vault.core

import android.content.ContentValues
import android.content.Context
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File
import java.util.Locale

/**
 * مدیر متمرکز سهمیه ذخیره‌سازی گاوصندوق اسناد.
 * سهمیه اولیه ۲۰۰ مگابایت به‌صورت نسخه‌دار در جدول vault_config ذخیره می‌شود تا در
 * نسخه‌های بعدی برنامه بدون تغییر منطق مدیریت اسناد یا از بین رفتن فایل‌ها قابل افزایش باشد.
 */
class VaultQuotaManager(private val context: Context) {

    fun getQuotaConfig(): VaultStorageQuotaConfig {
        val db = VaultDatabase.getInstance(context).readableDatabase
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM vault_config", null).use { cursor ->
            while (cursor.moveToNext()) {
                map[cursor.getString(0)] = cursor.getString(1)
            }
        }
        val storedVersion = map[VaultDatabase.KEY_QUOTA_SCHEMA_VERSION]?.toIntOrNull() ?: 0
        val storedMaxBytes = map[VaultDatabase.KEY_QUOTA_MAX_BYTES]?.toLongOrNull()
            ?: VaultStorageQuotaConfig.DEFAULT_INITIAL_CAPACITY_BYTES
        val storedWarning = map[VaultDatabase.KEY_QUOTA_WARNING_PERCENT]?.toIntOrNull()
            ?: VaultStorageQuotaConfig.DEFAULT_WARNING_THRESHOLD_PERCENT

        // اگر در نسخه جدید برنامه ظرفیت پیش‌فرض افزایش یافت، بدون حذف داده‌ها به‌صورت صعودی ارتقا می‌یابد.
        val resolvedMaxBytes = if (storedVersion < VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION) {
            maxOf(storedMaxBytes, VaultStorageQuotaConfig.DEFAULT_INITIAL_CAPACITY_BYTES).also { upgraded ->
                persistQuotaConfig(
                    VaultStorageQuotaConfig(
                        schemaVersion = VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION,
                        maxCapacityBytes = upgraded,
                        warningThresholdPercent = storedWarning.coerceIn(50, 98),
                        maxSingleFileBytes = upgraded
                    )
                )
            }
        } else {
            storedMaxBytes.coerceAtLeast(VaultStorageQuotaConfig.BYTES_PER_MB)
        }

        return VaultStorageQuotaConfig(
            schemaVersion = maxOf(storedVersion, VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION),
            maxCapacityBytes = resolvedMaxBytes,
            warningThresholdPercent = storedWarning.coerceIn(50, 98),
            maxSingleFileBytes = resolvedMaxBytes
        )
    }

    /** امکان ارتقای سهمیه توسط نسخه‌های بعدی یا تنظیمات مدیریتی در آینده. */
    fun updateQuotaLimit(newMaxCapacityBytes: Long, newVersion: Int = VaultStorageQuotaConfig.CURRENT_QUOTA_VERSION) {
        val current = getQuotaConfig()
        require(newMaxCapacityBytes >= current.maxCapacityBytes) {
            "کاهش سهمیه به کمتر از مقدار فعلی مجاز نیست."
        }
        persistQuotaConfig(
            current.copy(
                schemaVersion = maxOf(current.schemaVersion, newVersion),
                maxCapacityBytes = newMaxCapacityBytes,
                maxSingleFileBytes = newMaxCapacityBytes
            )
        )
    }

    private fun persistQuotaConfig(config: VaultStorageQuotaConfig) {
        val db = VaultDatabase.getInstance(context).writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            upsertConfig(db, VaultDatabase.KEY_QUOTA_SCHEMA_VERSION, config.schemaVersion.toString(), now)
            upsertConfig(db, VaultDatabase.KEY_QUOTA_MAX_BYTES, config.maxCapacityBytes.toString(), now)
            upsertConfig(db, VaultDatabase.KEY_QUOTA_WARNING_PERCENT, config.warningThresholdPercent.toString(), now)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun upsertConfig(db: android.database.sqlite.SQLiteDatabase, key: String, value: String, now: Long) {
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
            put("updated_at", now)
        }
        db.insertWithOnConflict("vault_config", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun measureDiskBlobBytes(): Long {
        val blobsDir = VaultDatabase.getVaultBlobsDir(context)
        if (!blobsDir.exists() || !blobsDir.isDirectory) return 0L
        return blobsDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".tmp") }
            ?.sumOf { it.length() }
            ?: 0L
    }

    fun getSnapshot(): VaultStorageSnapshot {
        val config = getQuotaConfig()
        val db = VaultDatabase.getInstance(context).readableDatabase

        var activeBytes = 0L
        var trashedBytes = 0L
        var activeCount = 0
        var trashedCount = 0

        db.rawQuery(
            """
            SELECT is_trashed, COUNT(*), COALESCE(SUM(stored_encrypted_size), 0)
            FROM vault_documents
            GROUP BY is_trashed
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val isTrashed = cursor.getInt(0) == 1
                val count = cursor.getInt(1)
                val bytes = cursor.getLong(2)
                if (isTrashed) {
                    trashedCount = count
                    trashedBytes = bytes
                } else {
                    activeCount = count
                    activeBytes = bytes
                }
            }
        }

        var folderCount = 0
        db.rawQuery("SELECT COUNT(*) FROM vault_folders", null).use { cursor ->
            if (cursor.moveToFirst()) folderCount = cursor.getInt(0)
        }

        val diskBytes = measureDiskBlobBytes()
        return VaultStorageSnapshot(
            quotaConfig = config,
            activeBytes = activeBytes,
            trashedBytes = trashedBytes,
            diskMeasuredBytes = diskBytes,
            documentCount = activeCount,
            trashedCount = trashedCount,
            folderCount = folderCount
        )
    }

    fun canFit(additionalBytes: Long): Boolean {
        if (additionalBytes <= 0L) return true
        val snapshot = getSnapshot()
        return snapshot.usedBytes + additionalBytes <= snapshot.quotaConfig.maxCapacityBytes
    }

    fun requireCapacity(additionalBytes: Long, replacingBytes: Long = 0L) {
        if (additionalBytes <= 0L) return
        val snapshot = getSnapshot()
        val effectiveUsed = (snapshot.usedBytes - replacingBytes).coerceAtLeast(0L)
        val effectiveAvailable = (snapshot.quotaConfig.maxCapacityBytes - effectiveUsed).coerceAtLeast(0L)
        if (additionalBytes > effectiveAvailable) {
            throw VaultQuotaExceededException(
                requiredBytes = additionalBytes,
                availableBytes = effectiveAvailable,
                maxCapacityBytes = snapshot.quotaConfig.maxCapacityBytes,
                message = "فضای آزاد گاوصندوق کافی نیست. حجم مورد نیاز: ${formatBytesPersian(additionalBytes)} • فضای باقی‌مانده: ${formatBytesPersian(effectiveAvailable)} (سقف کل: ${formatBytesPersian(snapshot.quotaConfig.maxCapacityBytes)}). برای آزادسازی فضا، اسناد غیرضروری یا سطل بازیافت را پاک کنید."
            )
        }
    }

    fun cleanupTempFiles(blobsDir: File = VaultDatabase.getVaultBlobsDir(context)) {
        if (!blobsDir.exists()) return
        blobsDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".tmp")) {
                runCatching { file.delete() }
            }
        }
    }

    companion object {
        fun formatBytesPersian(bytes: Long): String {
            val safe = bytes.coerceAtLeast(0L)
            return when {
                safe < 1024L -> "${safe.toString().toPersianDigits()} بایت"
                safe < 1024L * 1024L -> {
                    val kb = safe / 1024.0
                    String.format(Locale.US, "%.1f", kb).replace(".", "٫").toPersianDigits() + " کیلوبایت"
                }
                else -> {
                    val mb = safe / (1024.0 * 1024.0)
                    val formatted = if (mb >= 100.0 || mb % 1.0 < 0.05) {
                        String.format(Locale.US, "%.0f", mb)
                    } else {
                        String.format(Locale.US, "%.1f", mb).replace(".", "٫")
                    }
                    formatted.toPersianDigits() + " مگابایت"
                }
            }
        }
    }
}
