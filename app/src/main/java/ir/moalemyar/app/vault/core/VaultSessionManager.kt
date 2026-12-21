package ir.moalemyar.app.vault.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * مدیریت وضعیت نشست قفل/باز بودن گاوصندوق در حافظه موقت (RAM).
 * با بسته شدن برنامه یا رفتن به پس‌زمینه (بسته به زمان قفل خودکار)، نشست فوراً قفل
 * می‌شود و تمام فایل‌های موقت رمزگشایی‌شده پاک‌سازی می‌شوند.
 */
object VaultSessionManager {
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    @Volatile
    private var lastActivityElapsedMs: Long = 0L

    @Volatile
    private var backgroundedAtMs: Long = 0L

    @Volatile
    private var activeShareTimestampMs: Long = 0L

    @Volatile
    private var systemPickerTimestampMs: Long = 0L

    fun markUnlocked() {
        val now = System.currentTimeMillis()
        lastActivityElapsedMs = now
        backgroundedAtMs = 0L
        systemPickerTimestampMs = 0L
        _isUnlocked.value = true
    }

    fun recordUserActivity() {
        if (_isUnlocked.value) {
            lastActivityElapsedMs = System.currentTimeMillis()
        }
    }

    /**
     * قبل از باز کردن برگه اشتراک‌گذاری اندروید فراخوانی می‌شود تا برنامه مقصد فرصت خواندن
     * فایل PDF موقت را داشته باشد (حداکثر ۱۲۰ ثانیه).
     */
    fun markExternalShareLaunched() {
        activeShareTimestampMs = System.currentTimeMillis()
    }

    /**
     * قبل از باز کردن انتخابگر فایل PDF، Photo Picker یا صفحه چاپ اندروید فراخوانی می‌شود
     * تا باز شدن موقت Activity سیستمی باعث قفل شدن ناخواسته گاوصندوق نشود.
     */
    fun markSystemPickerLaunched() {
        systemPickerTimestampMs = System.currentTimeMillis()
    }

    fun clearSystemPickerFlag() {
        systemPickerTimestampMs = 0L
        recordUserActivity()
    }

    private fun isWithinSystemPickerGrace(now: Long): Boolean =
        systemPickerTimestampMs > 0L && (now - systemPickerTimestampMs) < SYSTEM_PICKER_GRACE_MS

    fun lock(context: Context, wipeShareFiles: Boolean = true) {
        _isUnlocked.value = false
        lastActivityElapsedMs = 0L
        backgroundedAtMs = 0L
        systemPickerTimestampMs = 0L
        cleanupViewCache(context)
        cleanupStagingCache(context)
        if (wipeShareFiles) {
            val withinShareGrace = activeShareTimestampMs > 0L &&
                (System.currentTimeMillis() - activeShareTimestampMs) < SHARE_GRACE_WINDOW_MS
            if (!withinShareGrace) {
                cleanupShareCache(context, maxAgeMs = 0L)
            } else {
                cleanupShareCache(context, maxAgeMs = SHARE_GRACE_WINDOW_MS)
            }
        }
    }

    fun onAppBackgrounded(context: Context, timeout: VaultAutoLockTimeout) {
        if (!_isUnlocked.value) return
        val now = System.currentTimeMillis()
        val withinShareGrace = activeShareTimestampMs > 0L &&
            (now - activeShareTimestampMs) < 15_000L
        val withinPickerGrace = isWithinSystemPickerGrace(now)
        if (timeout == VaultAutoLockTimeout.IMMEDIATE && !withinShareGrace && !withinPickerGrace) {
            lock(context, wipeShareFiles = true)
        } else {
            backgroundedAtMs = now
        }
    }

    fun onAppForegrounded(context: Context, timeout: VaultAutoLockTimeout) {
        if (!_isUnlocked.value) {
            cleanupViewCache(context)
            cleanupShareCache(context, maxAgeMs = SHARE_GRACE_WINDOW_MS)
            return
        }
        val now = System.currentTimeMillis()
        val withinPickerGrace = isWithinSystemPickerGrace(now)
        val withinShareGrace = activeShareTimestampMs > 0L &&
            (now - activeShareTimestampMs) < SHARE_GRACE_WINDOW_MS
        if (withinPickerGrace) {
            systemPickerTimestampMs = 0L
            backgroundedAtMs = 0L
            lastActivityElapsedMs = now
            cleanupShareCache(context, maxAgeMs = SHARE_GRACE_WINDOW_MS)
            return
        }
        val elapsedSinceBg = if (backgroundedAtMs > 0L) now - backgroundedAtMs else 0L
        val elapsedSinceIdle = if (lastActivityElapsedMs > 0L) now - lastActivityElapsedMs else 0L
        val maxIdle = timeout.durationMillis

        val shouldLock = when (timeout) {
            VaultAutoLockTimeout.IMMEDIATE -> backgroundedAtMs > 0L && !withinShareGrace
            else -> elapsedSinceBg >= maxIdle || elapsedSinceIdle >= maxIdle
        }
        if (shouldLock) {
            lock(context, wipeShareFiles = true)
        } else {
            backgroundedAtMs = 0L
            lastActivityElapsedMs = now
            cleanupShareCache(context, maxAgeMs = SHARE_GRACE_WINDOW_MS)
        }
    }

    fun checkInactivityTimeout(context: Context, timeout: VaultAutoLockTimeout): Boolean {
        if (!_isUnlocked.value) return false
        if (timeout == VaultAutoLockTimeout.IMMEDIATE) return false
        val elapsed = System.currentTimeMillis() - lastActivityElapsedMs
        if (lastActivityElapsedMs > 0L && elapsed >= timeout.durationMillis) {
            lock(context, wipeShareFiles = true)
            return true
        }
        return false
    }

    fun getViewCacheDir(context: Context): File =
        File(context.cacheDir, "vault_view").apply { mkdirs() }

    fun getStagingCacheDir(context: Context): File =
        File(context.cacheDir, "vault_staging").apply { mkdirs() }

    fun getShareCacheDir(context: Context): File =
        File(context.cacheDir, "vault_share").apply { mkdirs() }

    fun cleanupViewCache(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "vault_view")
            if (dir.exists()) {
                dir.listFiles()?.forEach { VaultCryptoManager.secureDelete(it) }
            }
        }
    }

    fun cleanupStagingCache(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "vault_staging")
            if (dir.exists()) {
                dir.listFiles()?.forEach { VaultCryptoManager.secureDelete(it) }
            }
        }
    }

    fun cleanupShareCache(context: Context, maxAgeMs: Long = SHARE_GRACE_WINDOW_MS) {
        runCatching {
            val dir = File(context.cacheDir, "vault_share")
            if (!dir.exists()) return@runCatching
            val now = System.currentTimeMillis()
            dir.listFiles()?.forEach { file ->
                if (maxAgeMs <= 0L || (now - file.lastModified()) >= maxAgeMs) {
                    VaultCryptoManager.secureDelete(file)
                }
            }
        }
    }

    fun requireUnlocked() {
        if (!_isUnlocked.value) {
            throw VaultLockedException()
        }
    }

    private const val SHARE_GRACE_WINDOW_MS = 120_000L
    private const val SYSTEM_PICKER_GRACE_MS = 180_000L
}
