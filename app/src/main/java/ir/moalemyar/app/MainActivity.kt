package ir.moalemyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import ir.moalemyar.app.ui.home.MoalemYarHomeScreen
import ir.moalemyar.app.ui.home.LocalLockScreen
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.ui.theme.MoalemYarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MoalemYarTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val lock = remember { LocalAppLock(this@MainActivity) }
                    var unlocked by remember { mutableStateOf(!lock.isConfigured()) }
                    if (unlocked) MoalemYarHomeScreen() else LocalLockScreen { unlocked = true }
                }
            }
        }
    }
}
