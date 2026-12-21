package ir.moalemyar.app.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import ir.moalemyar.app.ui.home.PatternLockPad
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.vault.core.VaultAuthManager
import ir.moalemyar.app.vault.core.VaultAuthMethod
import ir.moalemyar.app.vault.core.VaultAutoLockTimeout
import ir.moalemyar.app.vault.core.VaultBiometricStatus
import ir.moalemyar.app.vault.core.VaultCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun VaultSetupScreen(
    authManager: VaultAuthManager,
    onBack: () -> Unit,
    onSetupCompleted: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var selectedMethod by remember { mutableStateOf(VaultAuthMethod.PIN) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var firstPattern by remember { mutableStateOf<List<Int>?>(null) }
    var enableBiometricAfter by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val biometricStatus = remember { authManager.checkBiometricStatus() }
    val biometricReady = biometricStatus == VaultBiometricStatus.STRONG_READY ||
        biometricStatus == VaultBiometricStatus.WEAK_READY

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت", tint = MoalemYarColors.GoldLight)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.ForestDeep)
                    .border(1.8.dp, MoalemYarColors.Gold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Shield, contentDescription = "گاوصندوق اسناد", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(36.dp))
            }

            Text(
                "راه‌اندازی گاوصندوق امن اسناد",
                color = MoalemYarColors.GoldLight,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "رمز گاوصندوق کاملاً مستقل از قفل اصلی برنامه معلم‌یار است. تغییر یا حذف قفل برنامه هیچ تأثیری بر امنیت و رمز این بخش ندارد. تمام اسناد با رمزنگاری AES-256-GCM روی دستگاه نگهداری می‌شوند.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.9f),
                    fontSize = 11.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VaultAuthMethodTile(
                    title = "پین مستقل",
                    icon = Icons.Default.Pin,
                    selected = selectedMethod == VaultAuthMethod.PIN,
                    onClick = { selectedMethod = VaultAuthMethod.PIN; errorMsg = null },
                    modifier = Modifier.weight(1f).testTag("vault_setup_pin_tab")
                )
                VaultAuthMethodTile(
                    title = "الگوی مستقل",
                    icon = Icons.Default.GridOn,
                    selected = selectedMethod == VaultAuthMethod.PATTERN,
                    onClick = { selectedMethod = VaultAuthMethod.PATTERN; firstPattern = null; errorMsg = null },
                    modifier = Modifier.weight(1f).testTag("vault_setup_pattern_tab")
                )
            }

            if (biometricReady) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.7f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable { enableBiometricAfter = !enableBiometricAfter }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MoalemYarColors.GoldLight)
                        Column {
                            Text("فعال‌سازی ورود با اثر انگشت", color = MoalemYarColors.Ivory, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("پین یا الگوی بالا به‌عنوان روش جایگزین می‌ماند", color = MoalemYarColors.Ivory.copy(alpha = 0.7f), fontSize = 10.sp)
                        }
                    }
                    Switch(checked = enableBiometricAfter, onCheckedChange = { enableBiometricAfter = it })
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (selectedMethod) {
                    VaultAuthMethod.PIN -> {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.toAsciiDigits().filter(Char::isDigit).take(12); errorMsg = null },
                            label = { Text("پین مستقل گاوصندوق (۴ تا ۱۲ رقم)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = myClassFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("vault_setup_pin_input")
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { confirmPin = it.toAsciiDigits().filter(Char::isDigit).take(12); errorMsg = null },
                            label = { Text("تکرار پین مستقل") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = myClassFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("vault_setup_pin_confirm")
                        )
                        Button(
                            onClick = {
                                when {
                                    newPin.length !in 4..12 -> errorMsg = "پین باید بین ۴ تا ۱۲ رقم باشد."
                                    newPin != confirmPin -> errorMsg = "پین و تکرار آن یکسان نیستند."
                                    else -> {
                                        isBusy = true
                                        val chars = newPin.toCharArray()
                                        scope.launch {
                                            val res = withContext(Dispatchers.IO) {
                                                runCatching { authManager.configurePin(chars, makePrimary = true) }
                                            }
                                            chars.fill('\u0000')
                                            isBusy = false
                                            res.onSuccess {
                                                if (enableBiometricAfter && activity != null) {
                                                    authManager.enrollBiometric(
                                                        activity = activity,
                                                        makePrimary = true,
                                                        onSuccess = onSetupCompleted,
                                                        onError = { onSetupCompleted() }
                                                    )
                                                } else {
                                                    onSetupCompleted()
                                                }
                                            }.onFailure { errorMsg = it.message ?: "خطا در ذخیره پین گاوصندوق." }
                                        }
                                    }
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("vault_setup_save_btn")
                        ) {
                            Text(if (isBusy) "در حال رمزنگاری..." else "ساخت گاوصندوق امن", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }

                    VaultAuthMethod.PATTERN -> {
                        val waitingConfirm = firstPattern != null
                        Text(
                            if (waitingConfirm) "برای تأیید، همان الگو را دوباره رسم کنید:"
                            else "الگوی مستقل گاوصندوق را با حداقل ۴ نقطه متصل رسم کنید:",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 280.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.82f))
                                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                .padding(12.dp)
                        ) {
                            PatternLockPad(
                                isError = errorMsg != null,
                                enabled = !isBusy,
                                onPatternStarted = { errorMsg = null },
                                onPatternCompleted = { nodes ->
                                    if (nodes.size < 4) {
                                        errorMsg = "الگو باید حداقل ۴ نقطه متصل داشته باشد."
                                    } else if (firstPattern == null) {
                                        firstPattern = nodes
                                    } else if (firstPattern != nodes) {
                                        errorMsg = "الگوی دوم با الگوی اول مطابقت ندارد."
                                        firstPattern = null
                                    } else {
                                        isBusy = true
                                        scope.launch {
                                            val res = withContext(Dispatchers.IO) {
                                                runCatching { authManager.configurePattern(nodes, makePrimary = true) }
                                            }
                                            isBusy = false
                                            res.onSuccess {
                                                if (enableBiometricAfter && activity != null) {
                                                    authManager.enrollBiometric(
                                                        activity = activity,
                                                        makePrimary = true,
                                                        onSuccess = onSetupCompleted,
                                                        onError = { onSetupCompleted() }
                                                    )
                                                } else {
                                                    onSetupCompleted()
                                                }
                                            }.onFailure { errorMsg = it.message ?: "خطا در ذخیره الگو." }
                                        }
                                    }
                                }
                            )
                        }
                        if (waitingConfirm) {
                            OutlinedButton(
                                onClick = { firstPattern = null; errorMsg = null },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("رسم مجدد الگو", color = MoalemYarColors.Ivory) }
                        }
                    }

                    else -> Unit
                }

                errorMsg?.let {
                    Text(it, color = Color(0xFFFFB4AB), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun VaultUnlockScreen(
    authManager: VaultAuthManager,
    onBack: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    val primaryMethod = remember { authManager.getPrimaryMethod() }
    val fallbackMethod = remember { authManager.getFallbackMethod() }
    val biometricEnabled = remember { authManager.isBiometricEnabled() }
    val hasPin = remember { authManager.hasPin() }
    val hasPattern = remember { authManager.hasPattern() }

    var activeMethod by remember(primaryMethod) { mutableStateOf(primaryMethod) }
    var pinInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var remainingLockoutSec by remember { mutableIntStateOf(authManager.getRemainingLockoutSeconds()) }

    LaunchedEffect(remainingLockoutSec) {
        if (remainingLockoutSec > 0) {
            delay(1000L)
            remainingLockoutSec = authManager.getRemainingLockoutSeconds()
        }
    }

    fun triggerBiometric() {
        if (activity == null) {
            errorMsg = "امکان اجرای اثر انگشت در این صفحه وجود ندارد."
            return
        }
        val fallbackLabel = if (fallbackMethod == VaultAuthMethod.PATTERN) "ورود با الگوی گاوصندوق" else "ورود با پین گاوصندوق"
        errorMsg = ""
        authManager.authenticateBiometric(
            activity = activity,
            fallbackLabel = fallbackLabel,
            onSuccess = onUnlocked,
            onFallbackRequested = {
                activeMethod = if (fallbackMethod != VaultAuthMethod.NONE) fallbackMethod else {
                    if (hasPin) VaultAuthMethod.PIN else VaultAuthMethod.PATTERN
                }
            },
            onError = { msg -> errorMsg = msg }
        )
    }

    LaunchedEffect(activeMethod, remainingLockoutSec) {
        if (activeMethod == VaultAuthMethod.BIOMETRIC && biometricEnabled && remainingLockoutSec == 0) {
            triggerBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت", tint = MoalemYarColors.GoldLight)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 400.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MoalemYarColors.ForestDeep)
                        .border(1.8.dp, MoalemYarColors.Gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (activeMethod) {
                            VaultAuthMethod.BIOMETRIC -> Icons.Default.Fingerprint
                            VaultAuthMethod.PATTERN -> Icons.Default.GridOn
                            else -> Icons.Default.Shield
                        },
                        contentDescription = "گاوصندوق اسناد",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("گاوصندوق امن اسناد", color = MoalemYarColors.GoldLight, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        when (activeMethod) {
                            VaultAuthMethod.BIOMETRIC -> "برای دسترسی، اثر انگشت خود را تأیید کنید"
                            VaultAuthMethod.PATTERN -> "الگوی مستقل گاوصندوق را رسم کنید"
                            else -> "پین مستقل گاوصندوق را وارد کنید"
                        },
                        color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                if (remainingLockoutSec > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF641E16).copy(alpha = 0.85f))
                            .border(1.dp, Color(0xFFFF8A80), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFFFCDD2))
                        Text(
                            "تلاش‌های ناموفق بیش از حد مجاز. لطفاً ${remainingLockoutSec.toPersianDigits()} ثانیه صبر کنید.",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val unlockedForAttempt = remainingLockoutSec == 0 && !isVerifying

                when (activeMethod) {
                    VaultAuthMethod.PIN -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.78f))
                                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (pinInput.isEmpty()) {
                                Text("رمز گاوصندوق را وارد کنید", color = MoalemYarColors.Ivory.copy(alpha = 0.55f), fontSize = 11.5.sp)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    repeat(pinInput.length) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(MoalemYarColors.GoldLight))
                                    }
                                }
                            }
                        }

                        val submitPin: () -> Unit = {
                            if (pinInput.length in 4..12 && unlockedForAttempt) {
                                isVerifying = true
                                val chars = pinInput.toCharArray()
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { authManager.verifyPin(chars) }
                                    chars.fill('\u0000')
                                    isVerifying = false
                                    pinInput = ""
                                    if (ok) {
                                        onUnlocked()
                                    } else {
                                        remainingLockoutSec = authManager.getRemainingLockoutSeconds()
                                        errorMsg = if (remainingLockoutSec > 0) {
                                            "پین اشتباه است؛ گاوصندوق موقتاً قفل شد."
                                        } else {
                                            "پین مستقل گاوصندوق صحیح نیست."
                                        }
                                    }
                                }
                            }
                        }

                        val keypadRows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("BACK", "0", "OK")
                        )
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            keypadRows.forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    row.forEach { key ->
                                        val isOk = key == "OK"
                                        val isBack = key == "BACK"
                                        val enabled = when {
                                            isOk -> pinInput.length in 4..12 && unlockedForAttempt
                                            isBack -> pinInput.isNotEmpty() && unlockedForAttempt
                                            else -> pinInput.length < 12 && unlockedForAttempt
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    when {
                                                        isOk && enabled -> MoalemYarColors.Gold
                                                        isOk -> MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
                                                        else -> MoalemYarColors.ForestDeep.copy(alpha = 0.85f)
                                                    }
                                                )
                                                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = if (enabled) 0.55f else 0.2f), RoundedCornerShape(16.dp))
                                                .clickable(enabled = enabled) {
                                                    errorMsg = ""
                                                    when (key) {
                                                        "BACK" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                        "OK" -> submitPin()
                                                        else -> pinInput += key
                                                    }
                                                }
                                                .testTag("vault_key_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            when {
                                                isBack -> Icon(
                                                    Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "پاک کردن رقم",
                                                    tint = MoalemYarColors.Ivory.copy(alpha = if (enabled) 1f else 0.4f)
                                                )
                                                isOk -> Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "تأیید پین",
                                                    tint = if (enabled) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory.copy(alpha = 0.4f)
                                                )
                                                else -> Text(
                                                    key.toPersianDigits(),
                                                    color = MoalemYarColors.GoldLight,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    VaultAuthMethod.PATTERN -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 290.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.82f))
                                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                .padding(12.dp)
                        ) {
                            PatternLockPad(
                                isError = errorMsg.isNotBlank(),
                                enabled = unlockedForAttempt,
                                onPatternStarted = { errorMsg = "" },
                                onPatternCompleted = { nodes ->
                                    if (nodes.size < 4) {
                                        errorMsg = "الگو باید حداقل ۴ نقطه متصل داشته باشد."
                                    } else {
                                        isVerifying = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { authManager.verifyPattern(nodes) }
                                            isVerifying = false
                                            if (ok) {
                                                onUnlocked()
                                            } else {
                                                remainingLockoutSec = authManager.getRemainingLockoutSeconds()
                                                errorMsg = if (remainingLockoutSec > 0) {
                                                    "الگو اشتباه است؛ گاوصندوق موقتاً قفل شد."
                                                } else {
                                                    "الگوی مستقل گاوصندوق صحیح نیست."
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }

                    VaultAuthMethod.BIOMETRIC -> {
                        Button(
                            onClick = { triggerBiometric() },
                            enabled = unlockedForAttempt,
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("vault_biometric_btn")
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("اسکن اثر انگشت گاوصندوق", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }

                    VaultAuthMethod.NONE -> Unit
                }

                // دکمه‌های سوییچ به روش‌های دیگر گاوصندوق (هرگز به قفل اصلی برنامه وصل نیستند)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    if (biometricEnabled && activeMethod != VaultAuthMethod.BIOMETRIC) {
                        TextButton(onClick = { activeMethod = VaultAuthMethod.BIOMETRIC; errorMsg = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("اثر انگشت", color = MoalemYarColors.GoldLight, fontSize = 12.sp)
                        }
                    }
                    if (hasPin && activeMethod != VaultAuthMethod.PIN) {
                        TextButton(onClick = { activeMethod = VaultAuthMethod.PIN; errorMsg = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Pin, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("پین گاوصندوق", color = MoalemYarColors.GoldLight, fontSize = 12.sp)
                        }
                    }
                    if (hasPattern && activeMethod != VaultAuthMethod.PATTERN) {
                        TextButton(onClick = { activeMethod = VaultAuthMethod.PATTERN; errorMsg = "" }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.GridOn, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("الگوی گاوصندوق", color = MoalemYarColors.GoldLight, fontSize = 12.sp)
                        }
                    }
                }

                if (errorMsg.isNotBlank()) {
                    Text(errorMsg, color = Color(0xFFFFB4AB), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun VaultSecuritySettingsDialog(
    authManager: VaultAuthManager,
    onOpenBackup: () -> Unit,
    onChanged: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var hasPin by remember { mutableStateOf(authManager.hasPin()) }
    var hasPattern by remember { mutableStateOf(authManager.hasPattern()) }
    var biometricEnabled by remember { mutableStateOf(authManager.isBiometricEnabled()) }
    var primaryMethod by remember { mutableStateOf(authManager.getPrimaryMethod()) }
    var timeout by remember { mutableStateOf(authManager.getAutoLockTimeout()) }
    var keystoreHealthy by remember { mutableStateOf(true) }

    var editingMode by remember { mutableStateOf<VaultAuthMethod?>(null) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var firstPattern by remember { mutableStateOf<List<Int>?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        keystoreHealthy = withContext(Dispatchers.IO) { VaultCryptoManager.isKeystoreMasterKeyHealthy() }
    }

    val biometricStatus = remember { authManager.checkBiometricStatus() }
    val bioReady = biometricStatus == VaultBiometricStatus.STRONG_READY || biometricStatus == VaultBiometricStatus.WEAK_READY

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = MoalemYarColors.GoldLight)
                Text("امنیت مستقل گاوصندوق", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (keystoreHealthy) MoalemYarColors.Emerald.copy(alpha = 0.45f) else Color(0xFF641E16))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (keystoreHealthy) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (keystoreHealthy) MoalemYarColors.GoldLight else Color(0xFFFFCDD2),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        if (keystoreHealthy) "کلید رمزنگاری سخت‌افزاری AES-256-GCM فعال و سالم است."
                        else "بررسی سلامت کلید Android Keystore با هشدار مواجه شد.",
                        color = MoalemYarColors.Ivory,
                        fontSize = 11.sp
                    )
                }

                when (editingMode) {
                    VaultAuthMethod.PIN -> {
                        Text("تنظیم یا تغییر پین مستقل گاوصندوق:", color = MoalemYarColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.toAsciiDigits().filter(Char::isDigit).take(12); statusMsg = null },
                            label = { Text("پین جدید (۴ تا ۱۲ رقم)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = myClassFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { confirmPin = it.toAsciiDigits().filter(Char::isDigit).take(12); statusMsg = null },
                            label = { Text("تکرار پین جدید") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = myClassFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (newPin.length !in 4..12 || newPin != confirmPin) {
                                        statusMsg = "پین‌ها باید ۴ تا ۱۲ رقم و یکسان باشند."; isError = true
                                    } else {
                                        val chars = newPin.toCharArray()
                                        scope.launch {
                                            withContext(Dispatchers.IO) { authManager.configurePin(chars, makePrimary = true) }
                                            chars.fill('\u0000')
                                            hasPin = authManager.hasPin()
                                            primaryMethod = authManager.getPrimaryMethod()
                                            newPin = ""; confirmPin = ""; editingMode = null
                                            statusMsg = "پین مستقل گاوصندوق ذخیره شد."; isError = false
                                            onChanged("پین مستقل گاوصندوق به‌روزرسانی شد.")
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("ذخیره پین", fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { editingMode = null; newPin = ""; confirmPin = "" },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("انصراف", color = MoalemYarColors.Ivory) }
                        }
                    }

                    VaultAuthMethod.PATTERN -> {
                        Text(
                            if (firstPattern == null) "الگوی جدید گاوصندوق را رسم کنید:"
                            else "الگو را مجدداً برای تأیید رسم کنید:",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 230.dp)
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MoalemYarColors.Forest)
                                .padding(10.dp)
                        ) {
                            PatternLockPad(
                                isError = isError,
                                onPatternStarted = { statusMsg = null; isError = false },
                                onPatternCompleted = { nodes ->
                                    if (nodes.size < 4) {
                                        statusMsg = "حداقل ۴ نقطه لازم است."; isError = true
                                    } else if (firstPattern == null) {
                                        firstPattern = nodes
                                    } else if (firstPattern != nodes) {
                                        statusMsg = "الگوها یکسان نیستند."; isError = true; firstPattern = null
                                    } else {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { authManager.configurePattern(nodes, makePrimary = true) }
                                            hasPattern = authManager.hasPattern()
                                            primaryMethod = authManager.getPrimaryMethod()
                                            firstPattern = null; editingMode = null
                                            statusMsg = "الگوی مستقل گاوصندوق ذخیره شد."; isError = false
                                            onChanged("الگوی مستقل گاوصندوق به‌روزرسانی شد.")
                                        }
                                    }
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = { editingMode = null; firstPattern = null },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("بازگشت", color = MoalemYarColors.Ivory) }
                    }

                    else -> {
                        // روش ورود پیش‌فرض
                        Text("روش‌های احراز هویت مستقل گاوصندوق:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = { editingMode = VaultAuthMethod.PIN; statusMsg = null },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Pin, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (hasPin) "تغییر پین مستقل گاوصندوق" else "افزودن پین مستقل", color = MoalemYarColors.Ivory, modifier = Modifier.weight(1f))
                            if (primaryMethod == VaultAuthMethod.PIN) Text("پیش‌فرض", color = MoalemYarColors.GoldLight, fontSize = 10.sp)
                        }
                        OutlinedButton(
                            onClick = { editingMode = VaultAuthMethod.PATTERN; firstPattern = null; statusMsg = null },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.GridOn, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (hasPattern) "تغییر الگوی مستقل گاوصندوق" else "افزودن الگوی مستقل", color = MoalemYarColors.Ivory, modifier = Modifier.weight(1f))
                            if (primaryMethod == VaultAuthMethod.PATTERN) Text("پیش‌فرض", color = MoalemYarColors.GoldLight, fontSize = 10.sp)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.Forest.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MoalemYarColors.GoldLight)
                                Column {
                                    Text("ورود با اثر انگشت / بیومتریک", color = MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (bioReady) "رمز گاوصندوق به‌عنوان پشتیبان محفوظ است" else "حسگر آماده نیست",
                                        color = MoalemYarColors.Ivory.copy(alpha = 0.7f),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Switch(
                                checked = biometricEnabled,
                                enabled = bioReady || biometricEnabled,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        authManager.disableBiometric()
                                        biometricEnabled = false
                                        primaryMethod = authManager.getPrimaryMethod()
                                        statusMsg = "ورود بیومتریک گاوصندوق غیرفعال شد."; isError = false
                                    } else if (activity != null) {
                                        authManager.enrollBiometric(
                                            activity = activity,
                                            makePrimary = true,
                                            onSuccess = {
                                                biometricEnabled = true
                                                primaryMethod = authManager.getPrimaryMethod()
                                                statusMsg = "اثر انگشت مستقل گاوصندوق فعال شد."; isError = false
                                                onChanged("اثر انگشت گاوصندوق فعال شد.")
                                            },
                                            onError = { msg -> statusMsg = msg; isError = true }
                                        )
                                    }
                                }
                            )
                        }

                        HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                            Text("زمان قفل خودکار:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            VaultAutoLockTimeout.entries.forEach { option ->
                                val selected = option == timeout
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest.copy(alpha = 0.5f))
                                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = if (selected) 0.9f else 0.25f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            timeout = option
                                            authManager.setAutoLockTimeout(option)
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(option.persianLabel, color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                    if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                        Button(
                            onClick = { onDismiss(); onOpenBackup() },
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vault_open_backup_btn")
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("پشتیبان‌گیری و بازیابی مستقل (.mvb)", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
                        }
                    }
                }

                statusMsg?.let {
                    Text(it, color = if (isError) Color(0xFFFFB4AB) else MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun VaultAuthMethodTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
            .border(
                width = if (selected) 1.5.dp else 0.8.dp,
                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = title, tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(title, color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 12.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium)
    }
}
