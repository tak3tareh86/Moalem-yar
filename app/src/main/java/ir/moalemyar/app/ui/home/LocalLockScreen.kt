package ir.moalemyar.app.ui.home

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import ir.moalemyar.app.data.local.AppLockMode
import ir.moalemyar.app.data.local.BiometricAuthHelper
import ir.moalemyar.app.data.local.BiometricAvailability
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LocalLockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lock = remember(context) { LocalAppLock(context) }
    val lockMode = remember(lock) { lock.getLockMode() }
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }

    fun triggerBiometric() {
        if (activity == null) {
            error = "امکان اجرای اثر انگشت در این صفحه وجود ندارد."
            return
        }
        val status = BiometricAuthHelper.checkAvailability(context)
        if (status != BiometricAvailability.READY) {
            error = "اثر انگشت در دستگاه ثبت یا فعال نشده است."
            return
        }
        error = ""
        BiometricAuthHelper.authenticate(
            activity = activity,
            title = "باز کردن معلم‌یار",
            subtitle = "برای ورود، انگشت خود را روی حسگر قرار دهید",
            onSuccess = onUnlocked,
            onError = { msg -> error = msg }
        )
    }

    LaunchedEffect(lockMode) {
        if (lockMode == AppLockMode.BIOMETRIC) {
            triggerBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Emerald)
                    .border(1.5.dp, MoalemYarColors.Gold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (lockMode) {
                        AppLockMode.BIOMETRIC -> Icons.Default.Fingerprint
                        AppLockMode.PATTERN -> Icons.Default.GridOn
                        else -> Icons.Default.Lock
                    },
                    contentDescription = "قفل امنیتی معلم‌یار",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(34.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "قفل امنیتی معلم‌یار",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = when (lockMode) {
                        AppLockMode.PATTERN -> "الگوی امنیتی خود را رسم کنید"
                        AppLockMode.BIOMETRIC -> "با اثر انگشت وارد برنامه شوید"
                        else -> "پین عددی ۴ تا ۱۲ رقمی خود را وارد کنید"
                    },
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )
            }

            when (lockMode) {
                AppLockMode.PIN -> {
                    // نمایشگر نقطه‌ای پین
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.72f))
                            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pin.isEmpty()) {
                            Text(
                                "رمز پین را با صفحه‌کلید زیر وارد کنید",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.55f),
                                fontSize = 11.5.sp
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                repeat(pin.length) {
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(MoalemYarColors.GoldLight)
                                    )
                                }
                            }
                        }
                    }

                    val submitPin: () -> Unit = {
                        if (pin.length in 4..12 && !isVerifying) {
                            isVerifying = true
                            val attempt = pin.toCharArray()
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { lock.verifyPin(attempt) }
                                attempt.fill('\u0000')
                                isVerifying = false
                                pin = ""
                                if (ok) onUnlocked() else error = "پین واردشده صحیح نیست."
                            }
                        }
                    }

                    val keypadRows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("BACK", "0", "OK")
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        keypadRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { key ->
                                    val isOk = key == "OK"
                                    val isBack = key == "BACK"
                                    val enabled = when {
                                        isOk -> pin.length in 4..12 && !isVerifying
                                        isBack -> pin.isNotEmpty() && !isVerifying
                                        else -> pin.length < 12 && !isVerifying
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
                                            .border(
                                                0.9.dp,
                                                MoalemYarColors.Gold.copy(alpha = if (enabled) 0.55f else 0.2f),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable(enabled = enabled) {
                                                error = ""
                                                when (key) {
                                                    "BACK" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                    "OK" -> submitPin()
                                                    else -> pin += key
                                                }
                                            }
                                            .testTag("lock_key_$key"),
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
                                                text = key.toPersianDigits(),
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

                AppLockMode.PATTERN -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 300.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.72f))
                            .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                            .padding(14.dp)
                    ) {
                        PatternLockPad(
                            isError = error.isNotBlank(),
                            enabled = !isVerifying,
                            onPatternStarted = { error = "" },
                            onPatternCompleted = { nodes ->
                                if (nodes.size < 4) {
                                    error = "الگو باید حداقل ۴ نقطه متصل داشته باشد."
                                } else {
                                    isVerifying = true
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { lock.verifyPattern(nodes) }
                                        isVerifying = false
                                        if (ok) onUnlocked() else error = "الگوی واردشده صحیح نیست."
                                    }
                                }
                            }
                        )
                    }
                }

                AppLockMode.BIOMETRIC -> {
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { triggerBiometric() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Gold,
                            contentColor = MoalemYarColors.ForestDeep
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("lock_biometric_retry_btn")
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("اسکن اثر انگشت و ورود", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                }

                AppLockMode.NONE -> LaunchedEffect(Unit) { onUnlocked() }
            }

            if (error.isNotBlank()) {
                Text(
                    text = error,
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
