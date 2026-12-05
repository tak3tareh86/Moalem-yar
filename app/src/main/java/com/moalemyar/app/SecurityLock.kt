package com.moalemyar.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import java.security.MessageDigest

internal object LocalAppSecurity {
    private const val PREFS = "moalem_yar_security"
    private const val KEY_ALIAS = "moalem_yar_local_security_v1"
    private const val PASSWORD = "password_credential"
    private const val PATTERN = "pattern_credential"
    private const val BIOMETRIC = "biometric_enabled"
    private const val ITERATIONS = 150_000

    fun hasPassword(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(PASSWORD)
    fun hasPattern(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(PATTERN)
    fun hasAnyCredential(context: Context) = hasPassword(context) || hasPattern(context)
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
        val spec = PBEKeySpec(value.toCharArray(), salt, ITERATIONS, 256)
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val payload = Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(hash, Base64.NO_WRAP)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key, encrypt(payload)).apply()
    }

    private fun verify(context: Context, key: String, value: String): Boolean {
        val payload = read(context, key) ?: return false
        val parts = payload.split(":")
        if (parts.size != 2) return false
        return runCatching {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expected = Base64.decode(parts[1], Base64.NO_WRAP)
            val spec = PBEKeySpec(value.toCharArray(), salt, ITERATIONS, expected.size * 8)
            val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            spec.clearPassword()
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun read(context: Context, key: String): String? {
        val encrypted = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null) ?: return null
        return runCatching { decrypt(encrypted) }.getOrNull()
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
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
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
                Icon(Icons.Rounded.Lock, null, tint = Color(0xFF087F68), modifier = Modifier.size(34.dp))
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                        Button(onClick = {
                            if (LocalAppSecurity.verifyPassword(context, password)) onUnlocked() else error = true
                        }, modifier = Modifier.fillMaxWidth()) { Text("باز کردن قفل") }
                    }
                } else if (selected == "pattern" && hasPattern) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PatternPad(pattern) { pattern = it; error = false }
                        Text("نقاط را به ترتیب الگوی خود انتخاب کنید", fontSize = 11.sp, color = Color(0xFF64756D))
                        Button(onClick = {
                            if (LocalAppSecurity.verifyPattern(context, pattern.joinToString(","))) onUnlocked()
                            else { error = true; pattern = emptyList() }
                        }, enabled = pattern.size >= 4, modifier = Modifier.fillMaxWidth()) { Text("تأیید الگو") }
                    }
                }
            }
            if (error) Text("رمز یا الگو صحیح نیست؛ دوباره تلاش کنید.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            if (biometric) OutlinedButton(onClick = { unlockWithBiometric() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Fingerprint, null)
                Spacer(Modifier.width(8.dp))
                Text("ورود با اثر انگشت")
            }
        }
    }
}

@Composable
internal fun PatternPad(value: List<Int>, onChange: (List<Int>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        (0..2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                (0..2).forEach { col ->
                    val index = row * 3 + col
                    val selected = index in value
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(if (selected) Color(0xFF087F68) else Color(0xFFE5EEE9))
                            .border(2.dp, if (selected) Color(0xFFBDEBD4) else Color(0xFFB9CFC3), CircleShape)
                            .clickable {
                                if (index !in value) onChange(value + index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (selected) "${value.indexOf(index) + 1}" else "", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        TextButton(onClick = { onChange(emptyList()) }) { Text("پاک کردن الگو") }
    }
}
