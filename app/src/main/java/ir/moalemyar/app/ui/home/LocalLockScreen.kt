package ir.moalemyar.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.ui.theme.MoalemYarColors

@Composable
fun LocalLockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val lock = remember(context) { LocalAppLock(context) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("قفل امنیتی معلم‌یار", color = MoalemYarColors.GoldLight, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("برای مشاهده اطلاعات محلی، رمز خود را وارد کنید.", color = MoalemYarColors.Ivory)
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(12); error = "" },
            label = { Text("رمز عددی") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                if (lock.verify(pin.toCharArray())) onUnlocked()
                else error = "رمز واردشده صحیح نیست."
                pin = ""
            },
            enabled = pin.length in 4..12,
            modifier = Modifier.fillMaxWidth()
        ) { Text("باز کردن برنامه") }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    }
}
