package ir.moalemyar.app.vault.core

import androidx.annotation.Keep

/**
 * پیکربندی متمرکز و نسخه‌دار سهمیه فضای گاوصندوق اسناد.
 * برای افزایش ظرفیت در نسخه‌های آینده برنامه، تنها کافی است مقادیر این کلاس یا
 * جدول vault_config به‌روزرسانی شوند؛ هیچ محدودیت ثابتی در توابع مدیریت اسناد وجود ندارد.
 */
@Keep
data class VaultStorageQuotaConfig(
    val schemaVersion: Int = CURRENT_QUOTA_VERSION,
    val maxCapacityBytes: Long = DEFAULT_INITIAL_CAPACITY_BYTES,
    val warningThresholdPercent: Int = DEFAULT_WARNING_THRESHOLD_PERCENT,
    val maxSingleFileBytes: Long = maxCapacityBytes
) {
    val maxCapacityMb: Double
        get() = maxCapacityBytes.toDouble() / BYTES_PER_MB.toDouble()

    companion object {
        const val CURRENT_QUOTA_VERSION = 1
        const val BYTES_PER_MB = 1024L * 1024L
        const val DEFAULT_INITIAL_CAPACITY_MB = 200L
        const val DEFAULT_INITIAL_CAPACITY_BYTES = DEFAULT_INITIAL_CAPACITY_MB * BYTES_PER_MB
        const val DEFAULT_WARNING_THRESHOLD_PERCENT = 85
    }
}

enum class VaultAuthMethod(val code: String, val persianLabel: String) {
    NONE("none", "تنظیم‌نشده"),
    PIN("pin", "پین مستقل"),
    PATTERN("pattern", "الگوی مستقل"),
    BIOMETRIC("biometric", "اثر انگشت / بیومتریک");

    companion object {
        fun fromCode(code: String?): VaultAuthMethod =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class VaultAutoLockTimeout(
    val code: String,
    val persianLabel: String,
    val durationMillis: Long
) {
    IMMEDIATE("immediate", "فوری با خروج از برنامه", 0L),
    ONE_MINUTE("1m", "۱ دقیقه عدم فعالیت", 60_000L),
    FIVE_MINUTES("5m", "۵ دقیقه عدم فعالیت", 5 * 60_000L),
    FIFTEEN_MINUTES("15m", "۱۵ دقیقه عدم فعالیت", 15 * 60_000L);

    companion object {
        fun fromCode(code: String?): VaultAutoLockTimeout =
            entries.firstOrNull { it.code == code } ?: IMMEDIATE
    }
}

enum class VaultCategory(
    val code: String,
    val persianTitle: String,
    val shortTitle: String
) {
    PERSONAL("personal", "اسناد شخصی", "شخصی"),
    IDENTITY("identity", "مدارک هویتی", "هویتی"),
    EDUCATIONAL("educational", "مدارک تحصیلی", "تحصیلی"),
    EMPLOYMENT("employment", "اسناد استخدامی و اداری", "اداری"),
    SCHOOL("school", "اسناد مدرسه", "مدرسه"),
    CERTIFICATES("certificates", "گواهی‌ها و تقدیرنامه‌ها", "گواهی‌ها"),
    FINANCIAL("financial", "اسناد مالی", "مالی"),
    MEDICAL("medical", "اسناد پزشکی", "پزشکی"),
    LETTERS("letters", "نامه‌های مهم", "نامه‌ها"),
    OTHER("other", "سایر اسناد", "سایر");

    companion object {
        fun fromCode(code: String?): VaultCategory =
            entries.firstOrNull { it.code == code } ?: OTHER
    }
}

enum class VaultSortOption(val code: String, val persianLabel: String) {
    DATE_DESC("date_desc", "جدیدترین"),
    DATE_ASC("date_asc", "قدیمی‌ترین"),
    NAME_ASC("name_asc", "نام (الف-ی)"),
    NAME_DESC("name_desc", "نام (ی-الف)"),
    SIZE_DESC("size_desc", "حجیم‌ترین"),
    SIZE_ASC("size_asc", "کم‌حجم‌ترین"),
    CATEGORY("category", "دسته‌بندی")
}

data class VaultFolder(
    val id: Long,
    val name: String,
    val categoryCode: String,
    val createdAt: Long,
    val updatedAt: Long,
    val documentCount: Int = 0
) {
    val category: VaultCategory
        get() = VaultCategory.fromCode(categoryCode)
}

data class VaultDocument(
    val id: Long,
    val title: String,
    val originalFileName: String,
    val categoryCode: String,
    val folderId: Long?,
    val folderName: String?,
    val notes: String,
    val encryptedFileName: String,
    val storedEncryptedSizeBytes: Long,
    val originalPlainSizeBytes: Long,
    val pageCount: Int,
    val defaultRotationDegrees: Int,
    val sha256Hex: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastViewedAt: Long,
    val isTrashed: Boolean,
    val trashedAt: Long
) {
    val category: VaultCategory
        get() = VaultCategory.fromCode(categoryCode)
}

data class VaultStorageSnapshot(
    val quotaConfig: VaultStorageQuotaConfig,
    val activeBytes: Long,
    val trashedBytes: Long,
    val diskMeasuredBytes: Long,
    val documentCount: Int,
    val trashedCount: Int,
    val folderCount: Int
) {
    val usedBytes: Long
        get() = maxOf(activeBytes + trashedBytes, diskMeasuredBytes)

    val availableBytes: Long
        get() = (quotaConfig.maxCapacityBytes - usedBytes).coerceAtLeast(0L)

    val usageFraction: Float
        get() = if (quotaConfig.maxCapacityBytes <= 0L) 1f
        else (usedBytes.toFloat() / quotaConfig.maxCapacityBytes.toFloat()).coerceIn(0f, 1f)

    val usagePercent: Int
        get() = (usageFraction * 100f).toInt().coerceIn(0, 100)

    val isWarning: Boolean
        get() = usagePercent >= quotaConfig.warningThresholdPercent

    val isFull: Boolean
        get() = usedBytes >= quotaConfig.maxCapacityBytes
}

data class VaultBackupSummary(
    val schemaVersion: Int,
    val documentCount: Int,
    val folderCount: Int,
    val totalPlainBytes: Long,
    val createdAt: Long
)

class VaultLockedException(message: String = "گاوصندوق اسناد قفل است. ابتدا احراز هویت کنید.") :
    SecurityException(message)

class VaultQuotaExceededException(
    val requiredBytes: Long,
    val availableBytes: Long,
    val maxCapacityBytes: Long,
    message: String
) : IllegalStateException(message)

class VaultCorruptionException(message: String, cause: Throwable? = null) :
    IllegalStateException(message, cause)

class VaultInvalidPdfException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)
