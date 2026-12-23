package ir.moalemyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalMoalemYarDarkTheme = staticCompositionLocalOf { false }

@Composable
fun MoalemYarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val appTheme = MoalemYarColors.currentAppTheme
    val cardTheme = MoalemYarColors.currentCardTheme
    val activeScheme = remember(darkTheme, appTheme, cardTheme) {
        if (darkTheme) {
            darkColorScheme(
                primary = appTheme.turquoiseLight,
                onPrimary = appTheme.forestDeep,
                secondary = appTheme.gold,
                onSecondary = appTheme.forestDeep,
                tertiary = appTheme.jade,
                onTertiary = Color.White,
                background = appTheme.forestDeep,
                onBackground = appTheme.onDark,
                surface = appTheme.emerald,
                onSurface = appTheme.onDark,
                surfaceVariant = appTheme.forest,
                onSurfaceVariant = appTheme.goldLight,
                outline = appTheme.goldDeep
            )
        } else {
            lightColorScheme(
                primary = appTheme.emerald,
                onPrimary = appTheme.onDark,
                secondary = appTheme.goldDeep,
                onSecondary = appTheme.forestDeep,
                tertiary = appTheme.turquoise,
                onTertiary = Color.White,
                background = cardTheme.mid,
                onBackground = appTheme.ink,
                surface = cardTheme.primary,
                onSurface = appTheme.ink,
                surfaceVariant = appTheme.goldLight,
                onSurfaceVariant = appTheme.mutedInk,
                outline = appTheme.gold
            )
        }
    }
    CompositionLocalProvider(LocalMoalemYarDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = activeScheme,
            typography = MoalemYarTypography,
            shapes = MoalemYarShapes,
            content = content
        )
    }
}
