package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import ir.moalemyar.app.data.local.AppLockMode
import ir.moalemyar.app.data.local.BiometricAuthHelper
import ir.moalemyar.app.data.local.BiometricAvailability
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.ui.theme.AppColorTheme
import ir.moalemyar.app.ui.theme.CardColorTheme
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun AppLockSetupDialog(
    appLock: LocalAppLock,
    currentMode: AppLockMode,
    onDismiss: () -> Unit,
    onCompleted: (newMode: AppLockMode, message: String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var verifiedCurrent by remember(currentMode) { mutableStateOf(currentMode == AppLockMode.NONE) }
    var selectedTargetMode by remember(currentMode) {
        mutableStateOf(if (currentMode == AppLockMode.NONE) AppLockMode.PIN else currentMode)
    }
    var verifyPinInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newPinConfirm by remember { mutableStateOf("") }
    var firstPattern by remember { mutableStateOf<List<Int>?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val biometricAvailability = remember { BiometricAuthHelper.checkAvailability(context) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
                Text(
                    if (!verifiedCurrent) "تأیید قفل فعلی" else "انتخاب نوع قفل برنامه",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!verifiedCurrent) {
                    Text(
                        "برای تغییر یا حذف قفل برنامه، ابتدا قفل فعلی (${currentMode.persianLabel}) را تأیید کنید.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                        fontSize = 12.sp
                    )
                    when (currentMode) {
                        AppLockMode.PIN -> {
                            OutlinedTextField(
                                value = verifyPinInput,
                                onValueChange = { verifyPinInput = it.toAsciiDigits().filter(Char::isDigit).take(12); errorMsg = null },
                                label = { Text("پین فعلی") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    isBusy = true
                                    val chars = verifyPinInput.toCharArray()
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { appLock.verifyPin(chars) }
                                        chars.fill('\u0000')
                                        isBusy = false
                                        if (ok) {
                                            verifiedCurrent = true
                                            verifyPinInput = ""
                                            errorMsg = null
                                        } else {
                                            errorMsg = "پین فعلی صحیح نیست."
                                        }
                                    }
                                },
                                enabled = !isBusy && verifyPinInput.length in 4..12,
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("تأیید و ادامه", fontWeight = FontWeight.Bold) }
                        }

                        AppLockMode.PATTERN -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 240.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MoalemYarColors.Forest)
                                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .padding(10.dp)
                            ) {
                                PatternLockPad(
                                    isError = errorMsg != null,
                                    enabled = !isBusy,
                                    onPatternStarted = { errorMsg = null },
                                    onPatternCompleted = { nodes ->
                                        isBusy = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { appLock.verifyPattern(nodes) }
                                            isBusy = false
                                            if (ok) {
                                                verifiedCurrent = true
                                                errorMsg = null
                                            } else {
                                                errorMsg = "الگوی فعلی صحیح نیست."
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        AppLockMode.BIOMETRIC -> {
                            Button(
                                onClick = {
                                    if (activity == null) {
                                        errorMsg = "امکان اجرای اثر انگشت وجود ندارد."
                                    } else {
                                        BiometricAuthHelper.authenticate(
                                            activity = activity,
                                            title = "تأیید هویت",
                                            subtitle = "برای تغییر یا حذف قفل، اثر انگشت خود را اسکن کنید",
                                            onSuccess = {
                                                verifiedCurrent = true
                                                errorMsg = null
                                            },
                                            onError = { errorMsg = it }
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("اسکن اثر انگشت فعلی", fontWeight = FontWeight.Bold)
                            }
                        }

                        AppLockMode.NONE -> Unit
                    }
                } else {
                    Text(
                        "یکی از سه روش امنیتی زیر را انتخاب کنید:",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                        fontSize = 11.5.sp
                    )
                    // انتخاب‌گر سه حالته مثل اندروید: الگو، پین، اثر انگشت
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LockModeChoiceTile(
                            title = "الگو",
                            icon = Icons.Default.GridOn,
                            selected = selectedTargetMode == AppLockMode.PATTERN,
                            onClick = {
                                selectedTargetMode = AppLockMode.PATTERN
                                firstPattern = null
                                errorMsg = null
                            },
                            modifier = Modifier.weight(1f).testTag("lock_mode_pattern")
                        )
                        LockModeChoiceTile(
                            title = "پین",
                            icon = Icons.Default.Pin,
                            selected = selectedTargetMode == AppLockMode.PIN,
                            onClick = {
                                selectedTargetMode = AppLockMode.PIN
                                errorMsg = null
                            },
                            modifier = Modifier.weight(1f).testTag("lock_mode_pin")
                        )
                        LockModeChoiceTile(
                            title = "اثر انگشت",
                            icon = Icons.Default.Fingerprint,
                            selected = selectedTargetMode == AppLockMode.BIOMETRIC,
                            onClick = {
                                selectedTargetMode = AppLockMode.BIOMETRIC
                                errorMsg = null
                            },
                            modifier = Modifier.weight(1f).testTag("lock_mode_biometric")
                        )
                    }

                    when (selectedTargetMode) {
                        AppLockMode.PIN -> {
                            OutlinedTextField(
                                value = newPin,
                                onValueChange = { newPin = it.toAsciiDigits().filter(Char::isDigit).take(12); errorMsg = null },
                                label = { Text("پین عددی (۴ تا ۱۲ رقم)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newPinConfirm,
                                onValueChange = { newPinConfirm = it.toAsciiDigits().filter(Char::isDigit).take(12); errorMsg = null },
                                label = { Text("تکرار پین عددی") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (newPin != newPinConfirm) {
                                        errorMsg = "پین و تکرار آن یکسان نیستند."
                                    } else {
                                        isBusy = true
                                        val chars = newPin.toCharArray()
                                        scope.launch {
                                            val res = withContext(Dispatchers.IO) { runCatching { appLock.configurePin(chars) } }
                                            chars.fill('\u0000')
                                            isBusy = false
                                            res.onSuccess {
                                                onCompleted(AppLockMode.PIN, "قفل پین عددی با موفقیت فعال شد.")
                                            }.onFailure { errorMsg = it.message ?: "خطا در ثبت پین." }
                                        }
                                    }
                                },
                                enabled = !isBusy && newPin.length in 4..12 && newPinConfirm.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("ذخیره قفل پین", fontWeight = FontWeight.ExtraBold) }
                        }

                        AppLockMode.PATTERN -> {
                            val waitingConfirm = firstPattern != null
                            Text(
                                text = if (waitingConfirm) "برای تأیید، همان الگو را دوباره رسم کنید:" else "الگوی جدید خود را با اتصال حداقل ۴ نقطه رسم کنید:",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 240.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MoalemYarColors.Forest)
                                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .padding(10.dp)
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
                                            errorMsg = "الگوی دوم با اولی مطابقت ندارد. دوباره تلاش کنید."
                                            firstPattern = null
                                        } else {
                                            isBusy = true
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) { runCatching { appLock.configurePattern(nodes) } }
                                                isBusy = false
                                                res.onSuccess {
                                                    onCompleted(AppLockMode.PATTERN, "قفل الگوی برنامه با موفقیت فعال شد.")
                                                }.onFailure { errorMsg = it.message ?: "خطا در ثبت الگو." }
                                            }
                                        }
                                    }
                                )
                            }
                            if (waitingConfirm) {
                                OutlinedButton(
                                    onClick = { firstPattern = null; errorMsg = null },
                                    shape = RoundedCornerShape(11.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("رسم مجدد الگو", color = MoalemYarColors.Ivory) }
                            }
                        }

                        AppLockMode.BIOMETRIC -> {
                            when (biometricAvailability) {
                                BiometricAvailability.READY -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MoalemYarColors.Emerald.copy(alpha = 0.45f))
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(18.dp))
                                        Text("حسگر اثر انگشت گوشی آماده است. برای فعال‌سازی یک بار اثر انگشت خود را تأیید کنید.", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                                    }
                                    Button(
                                        onClick = {
                                            if (activity == null) {
                                                errorMsg = "امکان اجرای اثر انگشت وجود ندارد."
                                            } else {
                                                BiometricAuthHelper.authenticate(
                                                    activity = activity,
                                                    title = "فعال‌سازی قفل اثر انگشت",
                                                    subtitle = "برای قفل کردن معلم‌یار، اثر انگشت خود را اسکن کنید",
                                                    onSuccess = {
                                                        appLock.configureBiometric()
                                                        onCompleted(AppLockMode.BIOMETRIC, "قفل اثر انگشت معلم‌یار فعال شد.")
                                                    },
                                                    onError = { errorMsg = it }
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("تأیید و فعال‌سازی اثر انگشت", fontWeight = FontWeight.ExtraBold)
                                    }
                                }

                                BiometricAvailability.NONE_ENROLLED -> {
                                    Text(
                                        "هنوز اثر انگشتی در تنظیمات این گوشی ثبت نشده است. ابتدا در بخش امنیت گوشی اثر انگشت ثبت کنید یا از پین / الگو استفاده نمایید.",
                                        color = Color(0xFFFFB4AB),
                                        fontSize = 11.5.sp
                                    )
                                }

                                BiometricAvailability.UNAVAILABLE -> {
                                    Text(
                                        "این دستگاه از حسگر اثر انگشت پشتیبانی نمی‌کند. می‌توانید قفل «الگو» یا «پین» را انتخاب کنید.",
                                        color = Color(0xFFFFB4AB),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }

                        AppLockMode.NONE -> Unit
                    }

                    if (currentMode != AppLockMode.NONE) {
                        OutlinedButton(
                            onClick = {
                                appLock.removeLock()
                                onCompleted(AppLockMode.NONE, "قفل برنامه غیرفعال شد.")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("حذف کامل قفل برنامه", color = Color(0xFFFFB4AB), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                errorMsg?.let { err ->
                    Text(err, color = Color(0xFFFFB4AB), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun LockModeChoiceTile(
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
            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest)
            .border(
                width = if (selected) 1.3.dp else 0.7.dp,
                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = title,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun EncryptedBackupDialog(
    selectedFolderLabel: String,
    hasSelectedFolder: Boolean,
    backupFileNamePreview: String,
    passphrase: String,
    passphraseConfirm: String,
    lastBackupShamsi: String,
    isSecurityBusy: Boolean,
    estimatedSizeLabel: String = "",
    backupStatusText: String = "",
    backupProgressFraction: Float? = null,
    onPickBackupFolder: () -> Unit,
    onPassphraseChange: (String) -> Unit,
    onPassphraseConfirmChange: (String) -> Unit,
    onExportBackup: () -> Unit,
    onRequestRestoreBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    var showPassphrase by remember { mutableStateOf(false) }
    val passMismatch = passphraseConfirm.isNotEmpty() && passphrase != passphraseConfirm
    val canExport = !isSecurityBusy && hasSelectedFolder && passphrase.length >= 8 && passphrase == passphraseConfirm

    AlertDialog(
        onDismissRequest = { if (!isSecurityBusy) onDismiss() },
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("پشتیبان‌گیری و بازیابی رمزگذاری‌شده", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "فایل پشتیبان با رمزنگاری تکه‌ای و جریان‌محور AES-256-GCM ساخته می‌شود تا بدون محدودیت حجم، تمام کلاس‌ها، نمرات، اسناد، عکس‌ها و تنظیمات سربرگ را ۱۰۰٪ آفلاین و ایمن نگه دارد.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.5.sp
                )
                if (estimatedSizeLabel.isNotBlank()) {
                    Text(
                        "حجم تقریبی اطلاعات فعلی: $estimatedSizeLabel",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.9f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (lastBackupShamsi.isNotBlank()) {
                    Text(
                        "آخرین پشتیبان‌گیری ثبت‌شده: ${lastBackupShamsi.toPersianDigits()}",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (hasSelectedFolder) MoalemYarColors.Forest.copy(alpha = 0.6f)
                            else Color(0xFF4A2B12).copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (hasSelectedFolder) MoalemYarColors.Gold.copy(alpha = 0.45f)
                            else Color(0xFFFFB74D).copy(alpha = 0.7f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasSelectedFolder) Icons.Default.FolderOpen else Icons.Default.CreateNewFolder,
                            contentDescription = "پوشه پشتیبان",
                            tint = if (hasSelectedFolder) MoalemYarColors.GoldLight else Color(0xFFFFD180),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "۱. پوشه ذخیره‌سازی پشتیبان",
                            color = MoalemYarColors.Ivory,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = if (hasSelectedFolder) {
                            "مسیر انتخاب‌شده: $selectedFolderLabel"
                        } else {
                            "ابتدا یک پوشه از گوشی انتخاب کنید. تا پوشه انتخاب نشود امکان تهیه پشتیبان وجود ندارد."
                        },
                        color = if (hasSelectedFolder) MoalemYarColors.GoldLight else Color(0xFFFFD180),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "نام فایل خروجی: ${backupFileNamePreview.toPersianDigits()}",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    OutlinedButton(
                        onClick = onPickBackupFolder,
                        enabled = !isSecurityBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("backup_pick_folder_btn")
                    ) {
                        Text(
                            text = if (hasSelectedFolder) "تغییر پوشه پشتیبان" else "انتخاب پوشه از گوشی",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = onPassphraseChange,
                    label = { Text("عبارت عبور (حداقل ۸ نویسه)") },
                    singleLine = true,
                    visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassphrase = !showPassphrase }) {
                            Icon(
                                if (showPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassphrase) "مخفی کردن رمز" else "نمایش رمز",
                                tint = MoalemYarColors.GoldLight
                            )
                        }
                    },
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passphraseConfirm,
                    onValueChange = onPassphraseConfirmChange,
                    label = { Text("تکرار عبارت عبور (برای تهیه پشتیبان)") },
                    isError = passMismatch,
                    singleLine = true,
                    visualTransformation = if (showPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (passMismatch) {
                    Text("عبارت عبور و تکرار آن یکسان نیستند.", color = Color(0xFFFFB4AB), fontSize = 11.sp)
                }
                if (!hasSelectedFolder) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "هشدار انتخاب پوشه",
                            tint = Color(0xFFFFD180),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "برای فعال شدن دکمه «تهیه پشتیبان»، ابتدا پوشه مقصد را انتخاب کنید.",
                            color = Color(0xFFFFD180),
                            fontSize = 10.5.sp
                        )
                    }
                }
                if (isSecurityBusy) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Forest.copy(alpha = 0.55f))
                            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val pctText = backupProgressFraction?.let {
                            " (${(it * 100f).toInt().coerceIn(0, 100).toString().toPersianDigits()}٪)"
                        }.orEmpty()
                        Text(
                            text = (backupStatusText.ifBlank { "در حال پردازش ایمن..." }) + pctText,
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (backupProgressFraction != null && backupProgressFraction > 0f) {
                            LinearProgressIndicator(
                                progress = { backupProgressFraction.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                                color = MoalemYarColors.Gold,
                                trackColor = MoalemYarColors.ForestDeep
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                                color = MoalemYarColors.Gold,
                                trackColor = MoalemYarColors.ForestDeep
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportBackup,
                        enabled = canExport,
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("backup_export_btn")
                    ) { Text(if (isSecurityBusy) "در حال پردازش..." else "تهیه پشتیبان", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp) }
                    OutlinedButton(
                        onClick = onRequestRestoreBackup,
                        enabled = !isSecurityBusy && passphrase.length >= 8,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("بازیابی فایل", color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold, fontSize = 11.5.sp) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSecurityBusy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun FactoryResetDialog(
    appLock: LocalAppLock,
    currentLockMode: AppLockMode,
    isResetBusy: Boolean,
    onOpenBackupInstead: () -> Unit,
    onConfirmFactoryReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var verifiedCurrent by remember(currentLockMode) { mutableStateOf(currentLockMode == AppLockMode.NONE) }
    var verifyPinInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var acknowledgedIrreversible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isResetBusy && !isVerifying) onDismiss() },
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = Color(0xFFFFB4AB),
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(22.dp))
                Text(
                    if (!verifiedCurrent) "تأیید هویت پیش از بازنشانی" else "بازگشت به حالت خام و اولیه",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!verifiedCurrent) {
                    Text(
                        "برای محافظت از اطلاعات شما، پیش از پاک‌سازی کامل برنامه ابتدا قفل فعلی (${currentLockMode.persianLabel}) را تأیید کنید.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.9f),
                        fontSize = 12.sp
                    )
                    when (currentLockMode) {
                        AppLockMode.PIN -> {
                            OutlinedTextField(
                                value = verifyPinInput,
                                onValueChange = { verifyPinInput = it.toAsciiDigits().filter(Char::isDigit).take(12); errorMsg = null },
                                label = { Text("پین فعلی") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                colors = myClassFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    isVerifying = true
                                    val chars = verifyPinInput.toCharArray()
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { appLock.verifyPin(chars) }
                                        chars.fill('\u0000')
                                        isVerifying = false
                                        if (ok) {
                                            verifiedCurrent = true
                                            verifyPinInput = ""
                                            errorMsg = null
                                        } else {
                                            errorMsg = "پین فعلی صحیح نیست."
                                        }
                                    }
                                },
                                enabled = !isVerifying && verifyPinInput.length in 4..12,
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("تأیید و ادامه", fontWeight = FontWeight.Bold) }
                        }

                        AppLockMode.PATTERN -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 240.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MoalemYarColors.Forest)
                                    .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .padding(10.dp)
                            ) {
                                PatternLockPad(
                                    isError = errorMsg != null,
                                    enabled = !isVerifying,
                                    onPatternStarted = { errorMsg = null },
                                    onPatternCompleted = { nodes ->
                                        isVerifying = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { appLock.verifyPattern(nodes) }
                                            isVerifying = false
                                            if (ok) {
                                                verifiedCurrent = true
                                                errorMsg = null
                                            } else {
                                                errorMsg = "الگوی فعلی صحیح نیست."
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        AppLockMode.BIOMETRIC -> {
                            Button(
                                onClick = {
                                    if (activity == null) {
                                        errorMsg = "امکان اجرای اثر انگشت وجود ندارد."
                                    } else {
                                        BiometricAuthHelper.authenticate(
                                            activity = activity,
                                            title = "تأیید بازنشانی برنامه",
                                            subtitle = "برای بازگشت برنامه به حالت خام، اثر انگشت خود را اسکن کنید",
                                            onSuccess = {
                                                verifiedCurrent = true
                                                errorMsg = null
                                            },
                                            onError = { errorMsg = it }
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("اسکن اثر انگشت فعلی", fontWeight = FontWeight.Bold)
                            }
                        }

                        AppLockMode.NONE -> Unit
                    }
                    errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.5.sp) }
                } else {
                    Text(
                        "با انجام این کار تمام اطلاعات زیر به‌طور کامل و دائمی پاک می‌شوند و برنامه دقیقاً به وضعیت روز اول برمی‌گردد:",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.92f),
                        fontSize = 12.sp
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF4A1818).copy(alpha = 0.55f))
                            .border(1.dp, Color(0xFFFF8A80).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("• تمام کلاس‌ها، دانش‌آموزان، نمرات و حضوروغیاب", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                        Text("• تمام طرح درس‌ها، آزمون‌ها، کاربرگ‌ها و یادداشت‌ها", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                        Text("• عکس‌های ذخیره‌شده، یادآورهای زمان‌بندی‌شده، قفل و تنظیمات", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                    }

                    OutlinedButton(
                        onClick = onOpenBackupInstead,
                        enabled = !isResetBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("ابتدا یک فایل پشتیبان بگیرم", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isResetBusy) { acknowledgedIrreversible = !acknowledgedIrreversible }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = acknowledgedIrreversible,
                            onCheckedChange = { acknowledgedIrreversible = it },
                            enabled = !isResetBusy,
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color(0xFFD32F2F),
                                uncheckedColor = MoalemYarColors.GoldLight,
                                checkmarkColor = Color.White
                            )
                        )
                        Text(
                            "مطمئنم؛ تمام اطلاعات فعلی پاک شود و برنامه به حالت خام برگردد.",
                            color = Color(0xFFFFD6D6),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = onConfirmFactoryReset,
                        enabled = !isResetBusy && acknowledgedIrreversible,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("confirm_factory_reset_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (isResetBusy) "در حال پاک‌سازی..." else "پاک‌سازی کامل و بازگشت به حالت خام",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isResetBusy && !isVerifying, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun CardThemePickerDialog(
    selectedTheme: CardColorTheme,
    onSelectTheme: (CardColorTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(21.dp))
                Text("انتخاب رنگ کادرهای برنامه", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "رنگ کادرهای تمام صفحات برنامه را مطابق سلیقه خود انتخاب کنید تا درجا اعمال شود:",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.86f),
                    fontSize = 11.5.sp
                )
                val activeAppTheme = MoalemYarColors.currentAppTheme
                CardColorTheme.entries.forEach { theme ->
                    val isSelected = theme == selectedTheme
                    val pairedApp = theme.matchingAppTheme()
                    val matchesCurrentApp = pairedApp == activeAppTheme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 62.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) MoalemYarColors.Emerald.copy(alpha = 0.48f)
                                else MoalemYarColors.Forest.copy(alpha = 0.68f)
                            )
                            .border(
                                width = if (isSelected) 1.6.dp else 0.8.dp,
                                color = if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.32f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectTheme(theme) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("card_theme_option_${theme.code}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(pairedApp.emerald)
                                .border(1.4.dp, pairedApp.gold, CircleShape)
                                .padding(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(theme.primary, theme.secondary, theme.previewSwatch)
                                        )
                                    )
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = theme.persianTitle,
                                    color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (matchesCurrentApp) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MoalemYarColors.Gold.copy(alpha = 0.2f))
                                            .border(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "هماهنگ با تم فعلی",
                                            color = MoalemYarColors.GoldLight,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = theme.description,
                                color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "انتخاب‌شده",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("تأیید و بستن", fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
internal fun AppThemePickerDialog(
    selectedTheme: AppColorTheme,
    onSelectTheme: (AppColorTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "انتخاب تم اصلی برنامه",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "با انتخاب هر تم، رنگ کل صفحات، نوارها و دکمه‌های برنامه بلافاصله تغییر می‌کند:",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.86f),
                    fontSize = 11.5.sp
                )
                AppColorTheme.entries.forEach { theme ->
                    val isSelected = theme == selectedTheme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) theme.emerald.copy(alpha = 0.62f)
                                else theme.forest.copy(alpha = 0.72f)
                            )
                            .border(
                                width = if (isSelected) 1.8.dp else 0.9.dp,
                                color = if (isSelected) theme.gold else theme.gold.copy(alpha = 0.34f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectTheme(theme) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("app_theme_option_${theme.code}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.3.dp, theme.gold, RoundedCornerShape(10.dp))
                        ) {
                            theme.swatchColors.forEach { swatch ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 12.dp, height = 38.dp)
                                        .background(swatch)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = theme.persianTitle,
                                color = if (isSelected) theme.goldLight else theme.ivory,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = theme.description,
                                color = theme.ivory.copy(alpha = 0.80f),
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "انتخاب‌شده",
                                tint = theme.goldLight,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("تأیید و بستن", fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}
