package com.moalemyar.app

import com.moalemyar.TeacherIcon
import com.moalemyar.app.ui.theme.subtleNeonCardBorder
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch


@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSecurityChanged: () -> Unit,
    themeMode: String,
    onThemeChange: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("moalem_yar_preferences", Context.MODE_PRIVATE) }
    var teacherName by remember { mutableStateOf(prefs.getString("teacher_name", "") ?: "") }
    var schoolName by remember { mutableStateOf(prefs.getString("school_name", "") ?: "") }
    var saved by remember { mutableStateOf(false) }
    var refreshSecurity by remember { mutableIntStateOf(0) }
    var passwordDialog by remember { mutableStateOf(false) }
    var patternDialog by remember { mutableStateOf(false) }
    var removeDialog by remember { mutableStateOf<String?>(null) }
    var gateMethod by remember { mutableStateOf<String?>(null) }
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var biometricError by remember { mutableStateOf(false) }

    val hasPassword = remember(refreshSecurity) { LocalAppSecurity.hasPassword(context) }
    val hasPattern = remember(refreshSecurity) { LocalAppSecurity.hasPattern(context) }
    val biometric = remember(refreshSecurity) { LocalAppSecurity.biometricEnabled(context) }
    val canBiometric = remember(refreshSecurity) { LocalAppSecurity.canUseBiometric(context) }

    fun requestSecureAction(action: String) {
        if (hasPassword || hasPattern) {
            pendingAction = action
            gateMethod = if (hasPassword) "password" else "pattern"
        } else {
            when (action) {
                "set_password" -> passwordDialog = true
                "set_pattern" -> patternDialog = true
                "disable_biometric" -> {
                    LocalAppSecurity.setBiometricEnabled(context, false)
                    refreshSecurity++
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                TeacherIcon(Icons.Rounded.ArrowForward, contentDescription = "بازگشت", tint = MaterialTheme.colorScheme.onSurface)
            }
            Column(Modifier.weight(1f)) {
                Text("مرکز تنظیمات", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                Text("فضای شخصی و امنیت معلم‌یار", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                TeacherIcon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)))
                .padding(19.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeacherIcon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                    Text("همه‌چیز در کنترل توست", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Text("اطلاعات شخصی، امنیت ورود و تنظیمات دستگاه را از یک جای مشخص مدیریت کن.", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f), fontSize = 11.sp, lineHeight = 18.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StatusPill("ذخیره‌سازی محلی", Icons.Rounded.PhoneAndroid)
                    StatusPill("بدون فضای ابری", Icons.Rounded.CloudOff)
                }
            }
        }

        SettingsSection("نمایش و ظاهر", "تم دلخواه برنامه را انتخاب کن؛ انتخابت روی همین دستگاه ذخیره می‌شود", Icons.Rounded.Palette) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("light" to "روشن", "dark" to "تیره", "system" to "سیستم").forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeChange(mode) },
                        label = { Text(label, fontSize = 11.sp) },
                        leadingIcon = {
                            TeacherIcon(
                                when (mode) {
                                    "light" -> Icons.Rounded.LightMode
                                    "dark" -> Icons.Rounded.DarkMode
                                    else -> Icons.Rounded.SettingsBrightness
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text("در حالت سیستم، ظاهر برنامه با تنظیم روشنایی گوشی هماهنگ می‌شود.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }

        SettingsSection("پروفایل معلم", "اطلاعاتی که در تجربه شخصی برنامه استفاده می‌شود", Icons.Rounded.Person) {
            OutlinedTextField(
                value = teacherName, onValueChange = { teacherName = it; saved = false },
                modifier = Modifier.fillMaxWidth(), label = { Text("نام و نام خانوادگی") },
                leadingIcon = { TeacherIcon(Icons.Rounded.Badge, null) }, singleLine = true,
                shape = RoundedCornerShape(15.dp)
            )
            OutlinedTextField(
                value = schoolName, onValueChange = { schoolName = it; saved = false },
                modifier = Modifier.fillMaxWidth(), label = { Text("نام مدرسه") },
                leadingIcon = { TeacherIcon(Icons.Rounded.School, null) }, singleLine = true,
                shape = RoundedCornerShape(15.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(saved) {
                    Text("ذخیره شد", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Button(onClick = {
                    prefs.edit().putString("teacher_name", teacherName.trim())
                        .putString("school_name", schoolName.trim()).apply()
                    saved = true
                }, shape = RoundedCornerShape(13.dp)) {
                    TeacherIcon(Icons.Rounded.Save, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ذخیره اطلاعات")
                }
            }
        }

        SettingsSection("امنیت و حریم خصوصی", "برای ورود به برنامه، روش‌های امن دلخواهت را فعال کن", Icons.Rounded.Shield) {
            SecurityMethodRow(
                icon = Icons.Rounded.Lock,
                title = "رمز عبور",
                subtitle = if (hasPassword) "رمز عبور تنظیم شده است" else "ورود با رمز شخصی",
                active = hasPassword,
                action = if (hasPassword) "تغییر رمز" else "تنظیم رمز"
            ) { requestSecureAction("set_password") }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            SecurityMethodRow(
                icon = Icons.Rounded.Gesture,
                title = "الگوی ترسیمی",
                subtitle = if (hasPattern) "الگوی ورود تنظیم شده است" else "یک الگوی اختصاصی روی شبکه ۳×۳ رسم کن",
                active = hasPattern,
                action = if (hasPattern) "تغییر الگو" else "تنظیم الگو"
            ) { requestSecureAction("set_pattern") }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    TeacherIcon(Icons.Rounded.Fingerprint, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(23.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("ورود با اثر انگشت", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        when {
                            !canBiometric -> "حسگر اثر انگشت سازگار در دستگاه در دسترس نیست"
                            !hasPassword && !hasPattern -> "ابتدا رمز عبور یا الگو را تنظیم کن"
                            else -> "تأیید هویت با Biometric قوی دستگاه"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 15.sp
                    )
                }
                Switch(
                    checked = biometric,
                    enabled = canBiometric && (hasPassword || hasPattern),
                    onCheckedChange = { enable ->
                        biometricError = false
                        if (!enable) {
                            requestSecureAction("disable_biometric")
                        } else {
                            val host = context as? FragmentActivity
                            if (host != null) {
                                val prompt = BiometricPrompt(
                                    host,
                                    host.mainExecutor,
                                    object : BiometricPrompt.AuthenticationCallback() {
                                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                            LocalAppSecurity.setBiometricEnabled(context, true)
                                            refreshSecurity++
                                        }
                                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                            biometricError = true
                                        }
                                    }
                                )
                                val info = BiometricPrompt.PromptInfo.Builder()
                                    .setTitle("فعال‌سازی ورود با اثر انگشت")
                                    .setSubtitle("برای تأیید، اثر انگشت خود را اسکن کنید")
                                    .setNegativeButtonText("انصراف")
                                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                                    .build()
                                prompt.authenticate(info)
                            } else biometricError = true
                        }
                    }
                )
            }
            if (biometricError) {
                Text("تأیید اثر انگشت انجام نشد؛ تنظیم قبلی تغییری نکرد.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
            }
            if (hasPassword || hasPattern) {
                TextButton(
                    onClick = { requestSecureAction(if (hasPassword) "remove_password" else "remove_pattern") },
                    modifier = Modifier.align(Alignment.End)
                ) { Text("حذف روش ورود", color = MaterialTheme.colorScheme.error, fontSize = 11.sp) }
            }
            Text(
                "رمزها به‌صورت هش مقاوم ذخیره می‌شوند و داده اعتبارنامه با کلید اختصاصی Android Keystore رمزنگاری می‌شود. قفل از ورود بعدی برنامه اعمال می‌شود.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 16.sp
            )
        }

        BackupManagementSection()

        SettingsSection("مدیریت داده‌ها", "کنترل اطلاعات روی همین دستگاه", Icons.Rounded.Storage) {
            SettingsInfoRow(Icons.Rounded.PhoneAndroid, "محل نگهداری", "اطلاعات کلاس و دانش‌آموز روی دستگاه ذخیره می‌شود")
            SettingsInfoRow(Icons.Rounded.CloudOff, "همگام‌سازی ابری", "برای داده‌های آموزشی فعال نیست")
            SettingsInfoRow(Icons.Rounded.Key, "کلید دستیار هوشمند", "در بخش دستیار و با Android Keystore مدیریت می‌شود")
        }

        SettingsSection("درباره معلم‌یار", "نسخه و اطلاعات برنامه", Icons.Rounded.Info) {
            SettingsInfoRow(Icons.Rounded.Spa, "معلم‌یار", "همراه هوشمند معلمان ابتدایی")
            SettingsInfoRow(Icons.Rounded.Verified, "نسخه برنامه", "۰٫۱٫۰")
            Text("ساخته‌شده برای تجربه‌ای امن، منظم و دلنشین در کلاس درس.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Spacer(Modifier.height(10.dp))
    }

    if (passwordDialog) {
        CredentialPasswordDialog(
            onDismiss = { passwordDialog = false },
            onSave = {
                LocalAppSecurity.savePassword(context, it)
                refreshSecurity++
                passwordDialog = false
                onSecurityChanged()
            }
        )
    }
    if (patternDialog) {
        CredentialPatternDialog(
            onDismiss = { patternDialog = false },
            onSave = {
                LocalAppSecurity.savePattern(context, it)
                refreshSecurity++
                patternDialog = false
                onSecurityChanged()
            }
        )
    }
    if (gateMethod != null) {
        CredentialGateDialog(
            method = gateMethod!!,
            hasPassword = hasPassword,
            hasPattern = hasPattern,
            onMethodChange = { gateMethod = it },
            onDismiss = { gateMethod = null; pendingAction = null },
            onVerified = {
                val action = pendingAction
                gateMethod = null
                pendingAction = null
                when (action) {
                    "set_password" -> passwordDialog = true
                    "set_pattern" -> patternDialog = true
                    "remove_password" -> removeDialog = "password"
                    "remove_pattern" -> removeDialog = "pattern"
                    "disable_biometric" -> {
                        LocalAppSecurity.setBiometricEnabled(context, false)
                        refreshSecurity++
                    }
                }
            }
        )
    }
    if (removeDialog != null) {
        AlertDialog(
            onDismissRequest = { removeDialog = null },
            title = { Text("حذف روش ورود؟") },
            text = { Text("این روش از دستگاه حذف می‌شود. اگر روش دیگری باقی نماند، قفل برنامه نیز غیرفعال خواهد شد.") },
            confirmButton = {
                TextButton(onClick = {
                    if (removeDialog == "password") LocalAppSecurity.removePassword(context)
                    else LocalAppSecurity.removePattern(context)
                    removeDialog = null
                    refreshSecurity++
                    onSecurityChanged()
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { removeDialog = null }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun CredentialGateDialog(
    method: String,
    hasPassword: Boolean,
    hasPattern: Boolean,
    onMethodChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    val context = LocalContext.current
    var password by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf(listOf<Int>()) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأیید هویت") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("برای تغییر تنظیمات امنیتی، یکی از روش‌های ورود فعلی را تأیید کن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hasPassword && hasPattern) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = method == "password", onClick = { onMethodChange("password"); error = false }, label = { Text("رمز عبور") })
                        FilterChip(selected = method == "pattern", onClick = { onMethodChange("pattern"); error = false }, label = { Text("الگو") })
                    }
                }
                if (method == "password") {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; error = false },
                        label = { Text("رمز فعلی") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                } else {
                    PatternPad(pattern) { pattern = it; error = false }
                    TextButton(onClick = { pattern = emptyList(); error = false }) { Text("پاک کردن الگو") }
                    Text("الگوی فعلی را رسم کن", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (error) Text("تأیید انجام نشد. اطلاعات را بررسی کن.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val valid = if (method == "password") {
                        LocalAppSecurity.verifyPassword(context, password)
                    } else {
                        LocalAppSecurity.verifyPattern(context, pattern.joinToString(","))
                    }
                    if (valid) onVerified() else error = true
                },
                enabled = if (method == "password") password.isNotEmpty() else pattern.size >= 4
            ) { Text("تأیید") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun StatusPill(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        Modifier.clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(13.dp))
        Text(label, color = MaterialTheme.colorScheme.onPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingsSection(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "section-arrow")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, subtleNeonCardBorder(), RoundedCornerShape(22.dp))
            .animateContentSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            TeacherIcon(Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.rotate(rotation))
        }
        AnimatedVisibility(expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp), content = content)
        }
    }
}

@Composable
private fun SecurityMethodRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    action: String,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            TeacherIcon(icon, null, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        TextButton(onClick = onClick) { Text(action, fontSize = 10.sp) }
    }
}

@Composable
private fun SettingsInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TeacherIcon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun CredentialPasswordDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val valid = password.length >= 6 && password == repeat
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تنظیم رمز عبور") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("رمز عبور باید حداقل ۶ نویسه داشته باشد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("رمز عبور جدید") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                OutlinedTextField(
                    value = repeat, onValueChange = { repeat = it },
                    label = { Text("تکرار رمز عبور") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                if (repeat.isNotEmpty() && password != repeat) Text("دو رمز یکسان نیستند.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(password) }, enabled = valid) { Text("ثبت رمز") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun CredentialPatternDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var first by remember { mutableStateOf(listOf<Int>()) }
    var second by remember { mutableStateOf(listOf<Int>()) }
    var confirming by remember { mutableStateOf(false) }
    var mismatch by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (confirming) "تکرار الگو" else "ساخت الگوی ورود") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (confirming) "همان الگو را یک‌بار دیگر وارد کن" else "حداقل چهار نقطه را به ترتیب انتخاب کن",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center
                )
                PatternPad(if (confirming) second else first) {
                    if (confirming) second = it else first = it
                    mismatch = false
                }
                TextButton(onClick = {
                    if (confirming) second = emptyList() else first = emptyList()
                    mismatch = false
                }) { Text("پاک کردن الگو") }
                if (mismatch) Text("الگوها مطابقت ندارند؛ دوباره تلاش کن.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!confirming) {
                    confirming = true
                    second = emptyList()
                } else if (first == second) {
                    onSave(first.joinToString(","))
                } else {
                    second = emptyList()
                    mismatch = true
                }
            }, enabled = (if (confirming) second.size >= 4 else first.size >= 4)) {
                Text(if (confirming) "ثبت الگو" else "ادامه")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}


@Composable
private fun BackupManagementSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var folder by remember { mutableStateOf(LocalBackupManager.folder(context)) }
    var daily by remember { mutableStateOf(LocalBackupManager.dailyEnabled(context)) }
    var weekly by remember { mutableStateOf(LocalBackupManager.weeklyEnabled(context)) }
    var backups by remember { mutableStateOf(LocalBackupManager.list(context)) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var restoreTarget by remember { mutableStateOf<android.net.Uri?>(null) }
    var manualPasswordDialog by remember { mutableStateOf(false) }
    var restorePasswordDialog by remember { mutableStateOf(false) }
    var manualPassword by remember { mutableStateOf("") }
    var manualPasswordRepeat by remember { mutableStateOf("") }
    var restorePassword by remember { mutableStateOf("") }
    var restoreNeedsPassword by remember { mutableStateOf(false) }
    var autoPasswordDialog by remember { mutableStateOf(false) }
    var autoPassword by remember { mutableStateOf("") }
    var autoPasswordRepeat by remember { mutableStateOf("") }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { LocalBackupManager.setFolder(context, uri) }
                .onSuccess { folder = uri; backups = LocalBackupManager.list(context); message = "پوشه پشتیبان انتخاب شد" }
                .onFailure { message = it.message ?: "دسترسی به پوشه برقرار نشد" }
        }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            restoreTarget = uri
            restoreNeedsPassword = LocalBackupManager.isPasswordProtectedBackup(context, uri)
            restorePassword = ""
            restorePasswordDialog = true
        }
    }

    SettingsSection("پشتیبان‌گیری و بازیابی", "نسخه‌های رمزنگاری‌شده روی پوشه‌ای که خودت انتخاب می‌کنی؛ بدون فضای ابری", Icons.Rounded.Backup) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text("محل ذخیره نسخه‌ها", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(if (folder == null) "هنوز پوشه‌ای انتخاب نشده" else "پوشه انتخاب‌شده و آماده استفاده است", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            OutlinedButton(onClick = { folderPicker.launch(folder) }, shape = RoundedCornerShape(13.dp)) {
                TeacherIcon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(if (folder == null) "انتخاب پوشه" else "تغییر پوشه", fontSize = 11.sp)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("بکاپ خودکار روزانه (۱ نسخه)", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("هر بار همان فایل روزانه به‌روزرسانی می‌شود", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Switch(checked = daily, enabled = folder != null && LocalBackupManager.hasAutoBackupPassword(context), onCheckedChange = {
                daily = it; LocalBackupManager.setDaily(context, it)
            })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("بکاپ خودکار هفتگی (۱ نسخه)", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("فقط یک فایل هفتگی نگهداری و جایگزین می‌شود", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Switch(checked = weekly, enabled = folder != null && LocalBackupManager.hasAutoBackupPassword(context), onCheckedChange = {
                weekly = it; LocalBackupManager.setWeekly(context, it)
            })
        }
        OutlinedButton(
            onClick = { autoPassword = ""; autoPasswordRepeat = ""; autoPasswordDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            enabled = !busy
        ) {
            TeacherIcon(Icons.Rounded.Key, null)
            Spacer(Modifier.width(7.dp))
            Text(if (LocalBackupManager.hasAutoBackupPassword(context)) "تغییر رمز بازیابی بکاپ خودکار" else "تنظیم رمز بازیابی بکاپ خودکار")
        }
        Button(
            onClick = { manualPassword = ""; manualPasswordRepeat = ""; manualPasswordDialog = true },
            enabled = folder != null && !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else TeacherIcon(Icons.Rounded.CloudUpload, null)
            Spacer(Modifier.width(8.dp))
            Text("ایجاد فایل پشتیبان جدید")
        }
        OutlinedButton(
            onClick = { restorePicker.launch(arrayOf("application/octet-stream", "*/*")) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            enabled = !busy
        ) {
            TeacherIcon(Icons.Rounded.Restore, null)
            Spacer(Modifier.width(7.dp))
            Text("انتخاب فایل برای بازیابی")
        }
        if (backups.isNotEmpty()) {
            Text("نسخه‌های موجود در پوشه", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            backups.forEach { (name, uri) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    TeacherIcon(Icons.Rounded.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary)
                    Text(name, Modifier.weight(1f).padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp, maxLines = 2)
                    TextButton(onClick = {
                        restoreTarget = uri
                        restoreNeedsPassword = LocalBackupManager.isPasswordProtectedBackup(context, uri)
                        restorePassword = ""
                        restorePasswordDialog = true
                    }) { Text("بازیابی", fontSize = 10.sp) }
                }
            }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp) }
        Text("بکاپ‌های روزانه و هفتگی با رمز بازیابی مستقل و قابل‌انتقال رمزنگاری می‌شوند؛ این رمز را خارج از گوشی نگه دار. رمز بکاپ دستی همچنان ۶ نویسه‌ای است. بازیابی، اطلاعات فعلی برنامه را جایگزین می‌کند.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, lineHeight = 16.sp)
    }

    if (autoPasswordDialog) {
        AlertDialog(
            onDismissRequest = { autoPasswordDialog = false },
            title = { Text("رمز بازیابی بکاپ خودکار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("این رمز برای بازیابی بکاپ‌های روزانه و هفتگی روی گوشی جدید لازم است. دقیقاً ۶ نویسه شامل حداقل یک عدد، یک حرف کوچک و یک حرف بزرگ انگلیسی انتخاب کن و آن را جداگانه نگه دار؛ فراموش شدنش به معنی غیرقابل‌بازیابی شدن بکاپ‌هاست.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = autoPassword, onValueChange = { autoPassword = it }, label = { Text("رمز بازیابی (دقیقاً ۶ نویسه)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                    OutlinedTextField(value = autoPasswordRepeat, onValueChange = { autoPasswordRepeat = it }, label = { Text("تکرار رمز بازیابی") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                    if (autoPasswordRepeat.isNotEmpty() && autoPassword != autoPasswordRepeat) Text("رمزها یکسان نیستند.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = autoPassword.matches(Regex("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])[A-Za-z0-9]{6}$")) && autoPassword == autoPasswordRepeat && !busy,
                    onClick = {
                        runCatching { LocalBackupManager.setAutoBackupPassword(context, autoPassword) }
                            .onSuccess { message = "رمز بازیابی ذخیره شد؛ از این پس بکاپ‌های جدید روزانه و هفتگی قابل‌انتقال هستند"; autoPasswordDialog = false; autoPassword = ""; autoPasswordRepeat = "" }
                            .onFailure { message = it.message ?: "ذخیره رمز ناموفق بود" }
                    }
                ) { Text("ذخیره رمز") }
            },
            dismissButton = { TextButton(onClick = { autoPasswordDialog = false }) { Text("انصراف") } }
        )
    }

    if (manualPasswordDialog) {
        AlertDialog(
            onDismissRequest = { manualPasswordDialog = false },
            title = { Text("رمزگذاری پشتیبان دستی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("رمز دقیقاً ۶ نویسه باشد و حداقل یک عدد، یک حرف کوچک و یک حرف بزرگ انگلیسی داشته باشد. آن را برای بازیابی نگه دار.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = manualPassword, onValueChange = { manualPassword = it }, label = { Text("رمز ۶ نویسه‌ای") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), isError = manualPassword.isNotEmpty() && !manualPassword.matches(Regex("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])[A-Za-z0-9]{6}$")))
                    OutlinedTextField(value = manualPasswordRepeat, onValueChange = { manualPasswordRepeat = it }, label = { Text("تکرار رمز") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                    if (manualPasswordRepeat.isNotEmpty() && manualPassword != manualPasswordRepeat) Text("رمزها یکسان نیستند.", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(enabled = manualPassword.matches(Regex("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])[A-Za-z0-9]{6}$")) && manualPassword == manualPasswordRepeat && !busy, onClick = {
                    val pass = manualPassword
                    manualPasswordDialog = false
                    busy = true
                    scope.launch {
                        LocalBackupManager.create(context, "manual", pass).fold({ message = "پشتیبان دستی رمزگذاری و ذخیره شد"; backups = LocalBackupManager.list(context) }, { message = it.message ?: "ساخت پشتیبان ناموفق بود" })
                        manualPassword = ""; manualPasswordRepeat = ""; busy = false
                    }
                }) { Text("ساخت پشتیبان") }
            },
            dismissButton = { TextButton(onClick = { manualPasswordDialog = false }) { Text("انصراف") } }
        )
    }

    if (restorePasswordDialog && restoreTarget != null) {
        AlertDialog(
            onDismissRequest = { restorePasswordDialog = false; restoreTarget = null },
            title = { Text(if (restoreNeedsPassword) "رمز بازیابی پشتیبان" else "تأیید بازیابی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (restoreNeedsPassword) "رمز بازیابی‌ای را که هنگام ساخت این نسخه تعیین کردی وارد کن." else "اطلاعات فعلی برنامه با این نسخه جایگزین می‌شود.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (restoreNeedsPassword) OutlinedTextField(value = restorePassword, onValueChange = { restorePassword = it }, label = { Text("رمز پشتیبان") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                }
            },
            confirmButton = {
                TextButton(enabled = !busy && (!restoreNeedsPassword || restorePassword.isNotBlank()), onClick = {
                    val target = restoreTarget!!
                    val pass = if (restoreNeedsPassword) restorePassword else null
                    restorePasswordDialog = false; restoreTarget = null; busy = true
                    scope.launch {
                        LocalBackupManager.restore(context, target, pass).fold({ message = if (LocalBackupManager.hasAutoBackupPassword(context)) "بازیابی انجام شد؛ برای بارگذاری کامل اطلاعات، برنامه را دوباره باز کن" else "بازیابی انجام شد؛ برای فعال‌سازی بکاپ خودکار روی این گوشی، رمز بازیابی بکاپ خودکار را دوباره تنظیم کن"; backups = LocalBackupManager.list(context) }, { message = it.message ?: "بازیابی انجام نشد" })
                        restorePassword = ""; busy = false
                    }
                }) { Text("بازیابی و جایگزینی") }
            },
            dismissButton = { TextButton(onClick = { restorePasswordDialog = false; restoreTarget = null }) { Text("انصراف") } }
        )
    }
}
