package ir.moalemyar.app.vault.core

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class VaultBiometricStatus {
    STRONG_READY,
    WEAK_READY,
    NONE_ENROLLED,
    UNAVAILABLE
}

/**
 * سیستم احراز هویت کاملاً مستقل گاوصندوق اسناد.
 * هیچ ارتباطی با قفل اصلی برنامه (LocalAppLock) ندارد؛ تغییر، غیرفعال‌سازی یا بازنشانی قفل
 * اصلی برنامه هرگز اعتبارنامه گاوصندوق را تغییر نمی‌دهد.
 */
class VaultAuthManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    fun isConfigured(): Boolean = hasPin() || hasPattern()

    fun hasPin(): Boolean =
        !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun hasPattern(): Boolean =
        !prefs.getString(KEY_PATTERN_SALT, null).isNullOrBlank() &&
            !prefs.getString(KEY_PATTERN_HASH, null).isNullOrBlank()

    fun isBiometricEnabled(): Boolean =
        prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false) && isConfigured()

    fun getPrimaryMethod(): VaultAuthMethod {
        val raw = prefs.getString(KEY_PRIMARY_METHOD, null)
        val parsed = VaultAuthMethod.fromCode(raw)
        return when (parsed) {
            VaultAuthMethod.BIOMETRIC -> when {
                isBiometricEnabled() -> VaultAuthMethod.BIOMETRIC
                hasPin() -> VaultAuthMethod.PIN
                hasPattern() -> VaultAuthMethod.PATTERN
                else -> VaultAuthMethod.NONE
            }
            VaultAuthMethod.PIN -> if (hasPin()) VaultAuthMethod.PIN else if (hasPattern()) VaultAuthMethod.PATTERN else VaultAuthMethod.NONE
            VaultAuthMethod.PATTERN -> if (hasPattern()) VaultAuthMethod.PATTERN else if (hasPin()) VaultAuthMethod.PIN else VaultAuthMethod.NONE
            VaultAuthMethod.NONE -> when {
                hasPin() -> VaultAuthMethod.PIN
                hasPattern() -> VaultAuthMethod.PATTERN
                else -> VaultAuthMethod.NONE
            }
        }
    }

    /** روش جایگزین مستقل گاوصندوق (پین یا الگو) برای مواقعی که بیومتریک فعال است یا در دسترس نیست. */
    fun getFallbackMethod(): VaultAuthMethod {
        val saved = VaultAuthMethod.fromCode(prefs.getString(KEY_FALLBACK_METHOD, null))
        return when (saved) {
            VaultAuthMethod.PIN -> if (hasPin()) VaultAuthMethod.PIN else if (hasPattern()) VaultAuthMethod.PATTERN else VaultAuthMethod.NONE
            VaultAuthMethod.PATTERN -> if (hasPattern()) VaultAuthMethod.PATTERN else if (hasPin()) VaultAuthMethod.PIN else VaultAuthMethod.NONE
            else -> if (hasPin()) VaultAuthMethod.PIN else if (hasPattern()) VaultAuthMethod.PATTERN else VaultAuthMethod.NONE
        }
    }

    fun getAutoLockTimeout(): VaultAutoLockTimeout =
        VaultAutoLockTimeout.fromCode(prefs.getString(KEY_AUTO_LOCK_TIMEOUT, null))

    fun setAutoLockTimeout(timeout: VaultAutoLockTimeout) {
        prefs.edit().putString(KEY_AUTO_LOCK_TIMEOUT, timeout.code).apply()
    }

    fun setPrimaryMethod(method: VaultAuthMethod) {
        when (method) {
            VaultAuthMethod.PIN -> require(hasPin()) { "ابتدا پین مستقل گاوصندوق را تنظیم کنید." }
            VaultAuthMethod.PATTERN -> require(hasPattern()) { "ابتدا الگوی مستقل گاوصندوق را تنظیم کنید." }
            VaultAuthMethod.BIOMETRIC -> require(isBiometricEnabled()) { "ابتدا اثر انگشت گاوصندوق را فعال کنید." }
            VaultAuthMethod.NONE -> error("روش نامعتبر است.")
        }
        prefs.edit().putString(KEY_PRIMARY_METHOD, method.code).apply()
    }

    fun configurePin(pin: CharArray, makePrimary: Boolean = true) {
        val normalized = normalizePin(pin)
        try {
            require(normalized.size in 4..12 && normalized.all { it.isDigit() }) {
                "پین گاوصندوق باید بین ۴ تا ۱۲ رقم باشد."
            }
            val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
            val hash = deriveHash(normalized, salt)
            try {
                val editor = prefs.edit()
                    .putString(KEY_PIN_SALT, salt.toHex())
                    .putString(KEY_PIN_HASH, hash.toHex())
                if (makePrimary || !hasPattern()) {
                    editor.putString(KEY_PRIMARY_METHOD, VaultAuthMethod.PIN.code)
                }
                if (makePrimary || prefs.getString(KEY_FALLBACK_METHOD, null).isNullOrBlank()) {
                    editor.putString(KEY_FALLBACK_METHOD, VaultAuthMethod.PIN.code)
                }
                editor.apply()
            } finally {
                hash.fill(0)
            }
        } finally {
            normalized.fill('\u0000')
        }
    }

    fun configurePattern(nodes: List<Int>, makePrimary: Boolean = true) {
        require(nodes.size >= 4 && nodes.distinct().size == nodes.size && nodes.all { it in 0..8 }) {
            "الگوی گاوصندوق باید حداقل ۴ نقطه متمایز متصل داشته باشد."
        }
        val chars = nodes.joinToString("-").toCharArray()
        try {
            val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
            val hash = deriveHash(chars, salt)
            try {
                val editor = prefs.edit()
                    .putString(KEY_PATTERN_SALT, salt.toHex())
                    .putString(KEY_PATTERN_HASH, hash.toHex())
                if (makePrimary || !hasPin()) {
                    editor.putString(KEY_PRIMARY_METHOD, VaultAuthMethod.PATTERN.code)
                }
                if (makePrimary || prefs.getString(KEY_FALLBACK_METHOD, null).isNullOrBlank()) {
                    editor.putString(KEY_FALLBACK_METHOD, VaultAuthMethod.PATTERN.code)
                }
                editor.apply()
            } finally {
                hash.fill(0)
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    fun verifyPin(pin: CharArray): Boolean {
        if (isLockedOut()) {
            pin.fill('\u0000')
            return false
        }
        if (!hasPin()) {
            pin.fill('\u0000')
            return false
        }
        val normalized = normalizePin(pin)
        return try {
            val ok = verifyHash(
                secret = normalized,
                saltHex = prefs.getString(KEY_PIN_SALT, null),
                expectedHex = prefs.getString(KEY_PIN_HASH, null)
            )
            recordAttemptResult(ok)
            ok
        } finally {
            normalized.fill('\u0000')
        }
    }

    fun verifyPattern(nodes: List<Int>): Boolean {
        if (isLockedOut() || !hasPattern() || nodes.size < 4) return false
        val chars = nodes.joinToString("-").toCharArray()
        return try {
            val ok = verifyHash(
                secret = chars,
                saltHex = prefs.getString(KEY_PATTERN_SALT, null),
                expectedHex = prefs.getString(KEY_PATTERN_HASH, null)
            )
            recordAttemptResult(ok)
            ok
        } finally {
            chars.fill('\u0000')
        }
    }

    fun getRemainingLockoutSeconds(): Int {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        val diff = until - System.currentTimeMillis()
        return if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    fun isLockedOut(): Boolean = getRemainingLockoutSeconds() > 0

    fun getFailedAttempts(): Int = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)

    private fun recordAttemptResult(success: Boolean) {
        if (success) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
                .apply()
            return
        }
        val fails = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val cooldownMs = when {
            fails >= 11 -> 5 * 60_000L
            fails >= 8 -> 2 * 60_000L
            fails >= 5 -> 30_000L
            else -> 0L
        }
        val lockoutUntil = if (cooldownMs > 0L) System.currentTimeMillis() + cooldownMs else 0L
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, fails)
            .putLong(KEY_LOCKOUT_UNTIL_MS, lockoutUntil)
            .apply()
    }

    fun checkBiometricStatus(): VaultBiometricStatus {
        val manager = BiometricManager.from(appContext)
        return when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> VaultBiometricStatus.STRONG_READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> VaultBiometricStatus.NONE_ENROLLED
            else -> when (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
                BiometricManager.BIOMETRIC_SUCCESS -> VaultBiometricStatus.WEAK_READY
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> VaultBiometricStatus.NONE_ENROLLED
                else -> VaultBiometricStatus.UNAVAILABLE
            }
        }
    }

    /**
     * فعال‌سازی بیومتریک مستقل گاوصندوق با اجبار به وجود پین یا الگوی جایگزین مستقل گاوصندوق.
     * در دستگاه‌های دارای حسگر Class 3، یک توکن تصادفی با کلید Android Keystore وابسته به اثر انگشت
     * رمزنگاری می‌شود.
     */
    fun enrollBiometric(
        activity: FragmentActivity,
        makePrimary: Boolean = true,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isConfigured()) {
            onError("برای فعال‌سازی اثر انگشت، ابتدا پین یا الگوی مستقل گاوصندوق را تنظیم کنید.")
            return
        }
        val status = checkBiometricStatus()
        if (status == VaultBiometricStatus.NONE_ENROLLED) {
            onError("هنوز اثر انگشتی در تنظیمات گوشی ثبت نشده است.")
            return
        }
        if (status == VaultBiometricStatus.UNAVAILABLE) {
            onError("این دستگاه از احراز هویت بیومتریک پشتیبانی نمی‌کند.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        if (status == VaultBiometricStatus.STRONG_READY) {
            var (cipher, invalidated) = VaultCryptoManager.createBiometricEncryptCipher()
            if (invalidated) {
                VaultCryptoManager.getOrCreateBiometricKey(recreateIfInvalidated = true)
                cipher = VaultCryptoManager.createBiometricEncryptCipher().first
            }
            if (cipher != null) {
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            val authedCipher = result.cryptoObject?.cipher
                            if (authedCipher != null) {
                                runCatching {
                                    val token = ByteArray(32).also(secureRandom::nextBytes)
                                    val wrapped = authedCipher.doFinal(token)
                                    val iv = authedCipher.iv
                                    prefs.edit()
                                        .putBoolean(KEY_BIOMETRIC_ENABLED, true)
                                        .putBoolean(KEY_BIOMETRIC_USES_KEYSTORE, true)
                                        .putString(KEY_BIOMETRIC_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                                        .putString(KEY_BIOMETRIC_TOKEN, Base64.encodeToString(wrapped, Base64.NO_WRAP))
                                        .putString(KEY_BIOMETRIC_TOKEN_HASH, sha256Hex(token))
                                        .apply {
                                            if (makePrimary) putString(KEY_PRIMARY_METHOD, VaultAuthMethod.BIOMETRIC.code)
                                        }
                                        .apply()
                                    token.fill(0)
                                    onSuccess()
                                }.onFailure {
                                    onError("خطا در ذخیره کلید بیومتریک. دوباره تلاش کنید.")
                                }
                            } else {
                                onError("تأیید رمزنگاری بیومتریک انجام نشد.")
                            }
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                            if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                                errorCode != BiometricPrompt.ERROR_USER_CANCELED
                            ) {
                                onError(errString.toString().ifBlank { "احراز هویت بیومتریک ناموفق بود." })
                            }
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            onError("اثر انگشت شناسایی نشد. دوباره تلاش کنید.")
                        }
                    }
                )
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("فعال‌سازی اثر انگشت گاوصندوق")
                    .setSubtitle("این تایید مستقل از قفل اصلی معلم‌یار است")
                    .setNegativeButtonText("انصراف")
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    .build()
                prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
                return
            }
        }

        // Fallback compatible path for BIOMETRIC_WEAK devices
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    prefs.edit()
                        .putBoolean(KEY_BIOMETRIC_ENABLED, true)
                        .putBoolean(KEY_BIOMETRIC_USES_KEYSTORE, false)
                        .remove(KEY_BIOMETRIC_IV)
                        .remove(KEY_BIOMETRIC_TOKEN)
                        .remove(KEY_BIOMETRIC_TOKEN_HASH)
                        .apply {
                            if (makePrimary) putString(KEY_PRIMARY_METHOD, VaultAuthMethod.BIOMETRIC.code)
                        }
                        .apply()
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString().ifBlank { "احراز هویت بیومتریک ناموفق بود." })
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("اثر انگشت شناسایی نشد. دوباره تلاش کنید.")
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("فعال‌سازی اثر انگشت گاوصندوق")
            .setSubtitle("رمز گاوصندوق به‌عنوان روش جایگزین محفوظ می‌ماند")
            .setNegativeButtonText("انصراف")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }

    fun authenticateBiometric(
        activity: FragmentActivity,
        fallbackLabel: String,
        onSuccess: () -> Unit,
        onFallbackRequested: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isBiometricEnabled()) {
            onError("اثر انگشت برای گاوصندوق فعال نشده است.")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val usesKeystore = prefs.getBoolean(KEY_BIOMETRIC_USES_KEYSTORE, false)

        if (usesKeystore) {
            val ivB64 = prefs.getString(KEY_BIOMETRIC_IV, null)
            val wrappedB64 = prefs.getString(KEY_BIOMETRIC_TOKEN, null)
            val expectedHash = prefs.getString(KEY_BIOMETRIC_TOKEN_HASH, null)
            if (!ivB64.isNullOrBlank() && !wrappedB64.isNullOrBlank() && !expectedHash.isNullOrBlank()) {
                val iv = runCatching { Base64.decode(ivB64, Base64.NO_WRAP) }.getOrNull()
                val wrapped = runCatching { Base64.decode(wrappedB64, Base64.NO_WRAP) }.getOrNull()
                if (iv != null && wrapped != null) {
                    val (cipher, invalidated) = VaultCryptoManager.createBiometricDecryptCipher(iv)
                    if (invalidated) {
                        disableBiometric()
                        onError("اثر انگشت‌های گوشی تغییر کرده است؛ لطفاً با رمز گاوصندوق وارد شوید و اثر انگشت را دوباره فعال کنید.")
                        return
                    }
                    if (cipher != null) {
                        val prompt = BiometricPrompt(
                            activity,
                            executor,
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    super.onAuthenticationSucceeded(result)
                                    val authedCipher = result.cryptoObject?.cipher
                                    if (authedCipher != null) {
                                        runCatching {
                                            val token = authedCipher.doFinal(wrapped)
                                            val actualHash = sha256Hex(token)
                                            val ok = MessageDigest.isEqual(
                                                expectedHash.toByteArray(Charsets.UTF_8),
                                                actualHash.toByteArray(Charsets.UTF_8)
                                            )
                                            token.fill(0)
                                            if (ok) {
                                                recordAttemptResult(true)
                                                onSuccess()
                                            } else {
                                                onError("تأیید توکن امنیتی گاوصندوق ناموفق بود. با رمز گاوصندوق وارد شوید.")
                                            }
                                        }.onFailure {
                                            onError("اعتبارسنجی کلید بیومتریک ناموفق بود. با رمز گاوصندوق وارد شوید.")
                                        }
                                    } else {
                                        onError("پاسخ بیومتریک نامعتبر است.")
                                    }
                                }

                                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                    super.onAuthenticationError(errorCode, errString)
                                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                                        onFallbackRequested()
                                    } else if (errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                                        onError(errString.toString().ifBlank { "خطا در احراز هویت بیومتریک." })
                                    }
                                }

                                override fun onAuthenticationFailed() {
                                    super.onAuthenticationFailed()
                                    onError("اثر انگشت شناسایی نشد. دوباره تلاش کنید.")
                                }
                            }
                        )
                        val info = BiometricPrompt.PromptInfo.Builder()
                            .setTitle("باز کردن گاوصندوق اسناد")
                            .setSubtitle("برای دسترسی به اسناد محرمانه، اثر انگشت را تأیید کنید")
                            .setNegativeButtonText(fallbackLabel)
                            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                            .build()
                        prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
                        return
                    }
                }
            }
        }

        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    recordAttemptResult(true)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        onFallbackRequested()
                    } else if (errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                        onError(errString.toString().ifBlank { "احراز هویت بیومتریک ناموفق بود." })
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("اثر انگشت شناسایی نشد. دوباره تلاش کنید.")
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("باز کردن گاوصندوق اسناد")
            .setSubtitle("برای دسترسی به اسناد محرمانه، اثر انگشت را تأیید کنید")
            .setNegativeButtonText(fallbackLabel)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }

    fun disableBiometric() {
        VaultCryptoManager.deleteBiometricKey()
        val nextPrimary = when {
            hasPin() -> VaultAuthMethod.PIN
            hasPattern() -> VaultAuthMethod.PATTERN
            else -> VaultAuthMethod.NONE
        }
        prefs.edit()
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_USES_KEYSTORE, false)
            .remove(KEY_BIOMETRIC_IV)
            .remove(KEY_BIOMETRIC_TOKEN)
            .remove(KEY_BIOMETRIC_TOKEN_HASH)
            .apply {
                if (prefs.getString(KEY_PRIMARY_METHOD, null) == VaultAuthMethod.BIOMETRIC.code) {
                    putString(KEY_PRIMARY_METHOD, nextPrimary.code)
                }
            }
            .apply()
    }

    private fun normalizePin(pin: CharArray): CharArray {
        val out = CharArray(pin.size) { idx ->
            val ch = pin[idx]
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                else -> ch
            }
        }
        pin.fill('\u0000')
        return out
    }

    private fun verifyHash(secret: CharArray, saltHex: String?, expectedHex: String?): Boolean {
        if (saltHex.isNullOrBlank() || expectedHex.isNullOrBlank()) return false
        val salt = runCatching { saltHex.hexToBytes() }.getOrNull() ?: return false
        val expected = runCatching { expectedHex.hexToBytes() }.getOrNull() ?: return false
        val actual = deriveHash(secret, salt)
        return try {
            MessageDigest.isEqual(expected, actual)
        } finally {
            actual.fill(0)
            expected.fill(0)
        }
    }

    private fun deriveHash(secret: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret, salt, PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray =
        chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    companion object {
        private const val PREFS_NAME = "moalem_yar_vault_auth_v1"

        private const val KEY_PRIMARY_METHOD = "vault_primary_method"
        private const val KEY_FALLBACK_METHOD = "vault_fallback_method"
        private const val KEY_PIN_SALT = "vault_pin_salt"
        private const val KEY_PIN_HASH = "vault_pin_hash"
        private const val KEY_PATTERN_SALT = "vault_pattern_salt"
        private const val KEY_PATTERN_HASH = "vault_pattern_hash"
        private const val KEY_BIOMETRIC_ENABLED = "vault_biometric_enabled"
        private const val KEY_BIOMETRIC_USES_KEYSTORE = "vault_biometric_uses_keystore"
        private const val KEY_BIOMETRIC_IV = "vault_biometric_iv"
        private const val KEY_BIOMETRIC_TOKEN = "vault_biometric_token"
        private const val KEY_BIOMETRIC_TOKEN_HASH = "vault_biometric_token_hash"
        private const val KEY_AUTO_LOCK_TIMEOUT = "vault_auto_lock_timeout"
        private const val KEY_FAILED_ATTEMPTS = "vault_failed_attempts"
        private const val KEY_LOCKOUT_UNTIL_MS = "vault_lockout_until_ms"

        private const val SALT_BYTES = 16
        private const val PBKDF2_ITERATIONS = 200_000
        private const val KEY_BITS = 256
    }
}
