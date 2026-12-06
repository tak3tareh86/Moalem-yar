package com.moalemyar.app

import com.moalemyar.MoalemIcon
import com.moalemyar.TeacherIcon
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.KeyGenerator
import java.security.SecureRandom
import kotlin.math.abs
import kotlin.math.hypot
import java.security.MessageDigest

internal object LocalAppSecurity {
    private const val PREFS = "moalem_yar_security"
    private const val KEY_ALIAS = "moalem_yar_local_security_v1"
    private const val PASSWORD = "password_credential"
    private const val PATTERN = "pattern_credential"
    private const val BIOMETRIC = "biometric_enabled"
    private const val ITERATIONS = 210_000
    private const val LEGACY_ITERATIONS = 150_000
    private const val FAILED_ATTEMPTS = "failed_attempts"
    private const val LOCKED_UNTIL = "locked_until"

    fun hasPassword(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(PASSWORD)
    fun hasPattern(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(PATTERN)
    fun hasAnyCredential(context: Context) = hasPassword(context) || hasPattern(context)
    fun lockoutUntil(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LOCKED_UNTIL, 0L)
    fun biometricEnabled(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(BIOMETRIC, false) && hasAnyCredential(context)

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(BIOMETRIC, enabled).apply()
    }

    fun savePassword(context: Context, value: String) = save(context, PASSWORD, value)
    fun savePattern(context: Context, value: String) = save(context, PATTERN, value)
    fun removePassword(context: Context) = remove(context, PASSWORD)
    fun removePattern(context: Context) = remove(context, PATTERN)

    fun verifyPassword(context: Context, value: String) = verify(context, PASSWORD, value)
    fun verifyPattern(context: Context, value: String) = verify(context, PATTERN, value)

    fun canUseBiometric(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    private fun save(context: Context, key: String, value: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val chars = value.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, 256)
        val hash = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
        val payload = ITERATIONS.toString() + ":" +
            Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(hash, Base64.NO_WRAP)
        hash.fill(0)
        // The payload contains only a salted, iterated PBKDF2 verifier (never the
        // original password). Keeping this verifier portable allows a restored backup
        // to retain the app lock on a replacement device without exporting Keystore keys.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key, payload).apply()
    }

    private fun verify(context: Context, key: String, value: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now < lockoutUntil(context)) return false
        val storedCredential = prefs.getString(key, null)
        var needsUpgrade = storedCredential?.matches(Regex("^\\d+:[A-Za-z0-9+/=]+:[A-Za-z0-9+/=]+$")) != true
        val success = runCatching {
            val payload = read(context, key) ?: return@runCatching false
            val parts = payload.split(":")
            val iterations: Int
            val saltPart: String
            val hashPart: String
            when (parts.size) {
                2 -> {
                    iterations = LEGACY_ITERATIONS
                    saltPart = parts[0]
                    hashPart = parts[1]
                    needsUpgrade = true
                }
                3 -> {
                    iterations = parts[0].toInt()
                    require(iterations in LEGACY_ITERATIONS..1_000_000)
                    saltPart = parts[1]
                    hashPart = parts[2]
                }
                else -> return@runCatching false
            }
            val salt = Base64.decode(saltPart, Base64.NO_WRAP)
            val expected = Base64.decode(hashPart, Base64.NO_WRAP)
            val chars = value.toCharArray()
            val spec = PBEKeySpec(chars, salt, iterations, expected.size * 8)
            val actual = try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
                chars.fill('\u0000')
            }
            val matches = MessageDigest.isEqual(actual, expected)
            actual.fill(0)
            expected.fill(0)
            matches
        }.getOrDefault(false)
        if (success) {
            if (needsUpgrade) save(context, key, value)
            else prefs.edit().putInt(FAILED_ATTEMPTS, 0).putLong(LOCKED_UNTIL, 0L).apply()
        } else {
            val attempts = prefs.getInt(FAILED_ATTEMPTS, 0) + 1
            val waitMs = when {
                attempts >= 10 -> 15 * 60_000L
                attempts >= 8 -> 2 * 60_000L
                attempts >= 5 -> 30_000L
                else -> 0L
            }
            prefs.edit().putInt(FAILED_ATTEMPTS, attempts)
                .putLong(LOCKED_UNTIL, if (waitMs > 0) now + waitMs else 0L).apply()
        }
        return success
    }

    private fun read(context: Context, key: String): String? {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null) ?: return null
        if (stored.matches(Regex("^\\d+:[A-Za-z0-9+/=]+:[A-Za-z0-9+/=]+$"))) return stored
        // Backward compatibility: decrypt credentials created by older app versions.
        return runCatching { decrypt(stored) }.getOrNull()
    }

    private fun remove(context: Context, key: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(key).apply()
        if (!hasAnyCredential(context)) setBiometricEnabled(context, false)
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val plainBytes = value.toByteArray(Charsets.UTF_8)
        val encrypted = try { cipher.doFinal(plainBytes) } finally { plainBytes.fill(0) }
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val packed = Base64.decode(value, Base64.NO_WRAP)
        val iv = packed.copyOfRange(0, 12)
        val encrypted = packed.copyOfRange(12, packed.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }
}

@Composable
fun AppLockScreen(activity: FragmentActivity, onUnlocked: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val hasPassword = remember { LocalAppSecurity.hasPassword(context) }
    val hasPattern = remember { LocalAppSecurity.hasPattern(context) }
    val biometric = remember { LocalAppSecurity.biometricEnabled(context) && LocalAppSecurity.canUseBiometric(context) }
    var mode by remember { mutableStateOf(if (hasPattern) "pattern" else "password") }
    var password by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf(listOf<Int>()) }
    var error by remember { mutableStateOf(false) }
    var lockedUntil by remember { mutableLongStateOf(LocalAppSecurity.lockoutUntil(context)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val remainingMs = (lockedUntil - now).coerceAtLeast(0L)

    LaunchedEffect(lockedUntil) {
        while (lockedUntil > System.currentTimeMillis()) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
        now = System.currentTimeMillis()
    }

    fun unlockWithBiometric() {
        val prompt = BiometricPrompt(
            activity,
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("ورود امن به معلم‌یار")
            .setSubtitle("هویت خود را با اثر انگشت تأیید کنید")
            .setNegativeButtonText("استفاده از رمز")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        prompt.authenticate(info)
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF062F32), Color(0xFF087F68), Color(0xFF0B4B45)))
        ).padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
                .background(Color(0xFFF9FCF9)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Box(Modifier.size(68.dp).clip(CircleShape).background(Color(0xFFDDF2E7)), contentAlignment = Alignment.Center) {
                TeacherIcon(MoalemIcon.PRIVACY_LOCK, null, tint = Color(0xFF087F68), modifier = Modifier.size(38.dp))
            }
            Text("معلم‌یار", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF073B35))
            Text("برای ادامه، قفل برنامه را باز کنید", fontSize = 13.sp, color = Color(0xFF64756D))
            if (hasPassword && hasPattern) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = mode == "pattern", onClick = { mode = "pattern"; error = false }, label = { Text("الگو") })
                    FilterChip(selected = mode == "password", onClick = { mode = "password"; error = false }, label = { Text("رمز عبور") })
                }
            }
            AnimatedContent(targetState = mode, label = "lock-mode") { selected ->
                if (selected == "password" && hasPassword) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = password, onValueChange = { password = it; error = false },
                            label = { Text("رمز عبور") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            enabled = remainingMs == 0L
                        )
                        Button(onClick = {
                            if (LocalAppSecurity.verifyPassword(context, password)) onUnlocked() else {
                                error = true
                                lockedUntil = LocalAppSecurity.lockoutUntil(context)
                                now = System.currentTimeMillis()
                            }
                        }, enabled = remainingMs == 0L && password.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("باز کردن قفل") }
                    }
                } else if (selected == "pattern" && hasPattern) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PatternPad(pattern) { pattern = it; error = false }
                        TextButton(onClick = { pattern = emptyList(); error = false }) { Text("پاک کردن الگو") }
                        Text("الگو را با کشیدن پیوستهٔ انگشت رسم کنید", fontSize = 11.sp, color = Color(0xFF64756D))
                        Button(onClick = {
                            if (LocalAppSecurity.verifyPattern(context, pattern.joinToString(","))) onUnlocked()
                            else {
                                error = true
                                pattern = emptyList()
                                lockedUntil = LocalAppSecurity.lockoutUntil(context)
                                now = System.currentTimeMillis()
                            }
                        }, enabled = remainingMs == 0L && pattern.size >= 4, modifier = Modifier.fillMaxWidth()) { Text("تأیید الگو") }
                    }
                }
            }
            if (remainingMs > 0L) {
                val seconds = (remainingMs + 999L) / 1_000L
                val timeText = (seconds / 60).toString() + ":" + (seconds % 60).toString().padStart(2, '0')
                Text("برای تلاش دوباره " + timeText + " صبر کنید.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            } else if (error) Text("رمز یا الگو صحیح نیست؛ دوباره تلاش کنید.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            if (biometric) OutlinedButton(onClick = { unlockWithBiometric() }, modifier = Modifier.fillMaxWidth()) {
                TeacherIcon(MoalemIcon.BIOMETRIC_FINGERPRINT, null)
                Spacer(Modifier.width(8.dp))
                Text("ورود با اثر انگشت")
            }
        }
    }
}

@Composable
internal fun PatternPad(value: List<Int>, onChange: (List<Int>) -> Unit) {
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onChange)
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val selected = latestValue.toMutableList()
                    fun appendAt(position: androidx.compose.ui.geometry.Offset) {
                        val cellW = size.width / 3f
                        val cellH = size.height / 3f
                        val hitRadius = minOf(cellW, cellH) * 0.43f
                        var nearest = -1
                        var distance = Float.MAX_VALUE
                        for (index in 0..8) {
                            val center = androidx.compose.ui.geometry.Offset(
                                cellW * (index % 3 + 0.5f), cellH * (index / 3 + 0.5f)
                            )
                            val d = hypot(position.x - center.x, position.y - center.y)
                            if (d < distance) { distance = d; nearest = index }
                        }
                        if (distance > hitRadius || nearest in selected) return
                        if (selected.isNotEmpty()) {
                            val previous = selected.last()
                            val dx = nearest % 3 - previous % 3
                            val dy = nearest / 3 - previous / 3
                            val steps = gcd(abs(dx), abs(dy))
                            if (steps > 1) {
                                for (step in 1 until steps) {
                                    val middle = (previous / 3 + dy / steps * step) * 3 +
                                        (previous % 3 + dx / steps * step)
                                    if (middle !in selected) selected.add(middle)
                                }
                            }
                        }
                        selected.add(nearest)
                        latestOnChange(selected.toList())
                    }
                    appendAt(down.position)
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            appendAt(change.position)
                            change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        val cellW = size.width / 3f
        val cellH = size.height / 3f
        val centers = (0..8).map { index ->
            androidx.compose.ui.geometry.Offset(cellW * (index % 3 + 0.5f), cellH * (index / 3 + 0.5f))
        }
        value.zipWithNext().forEach { (from, to) ->
            drawLine(Color(0xFF087F68), centers[from], centers[to], strokeWidth = 7.dp.toPx())
        }
        centers.forEachIndexed { index, center ->
            val selected = index in value
            drawCircle(
                color = if (selected) Color(0xFF087F68) else Color(0xFFB9CFC3),
                radius = if (selected) 17.dp.toPx() else 14.dp.toPx(),
                center = center
            )
            if (selected) drawCircle(Color(0xFFBDEBD4), radius = 5.dp.toPx(), center = center)
        }
    }
}

private fun gcd(a: Int, b: Int): Int {
    var x = a
    var y = b
    while (y != 0) { val t = y; y = x % y; x = t }
    return x
}
