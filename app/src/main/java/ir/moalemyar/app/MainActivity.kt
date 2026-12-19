package ir.moalemyar.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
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
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val featureRepo = remember { LocalFeatureRepository(this@MainActivity) }
            remember {
                MoalemYarColors.setCardThemeByCode(featureRepo.getPreference("card_color_theme"))
                true
            }
            var isDarkTheme by remember { mutableStateOf(featureRepo.getPreference("dark_theme") == "1") }
            MoalemYarTheme(darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val lock = remember { LocalAppLock(this@MainActivity) }
                    var unlocked by remember { mutableStateOf(!lock.isConfigured()) }
                    if (unlocked) {
                        MoalemYarHomeScreen(
                            isDarkTheme = isDarkTheme,
                            onToggleDarkTheme = { enabled ->
                                isDarkTheme = enabled
                                featureRepo.savePreference("dark_theme", if (enabled) "1" else "0")
                            }
                        )
                    } else {
                        LocalLockScreen { unlocked = true }
                    }
                }
            }
        }
    }
}
