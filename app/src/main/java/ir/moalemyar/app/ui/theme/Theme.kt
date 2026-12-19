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

private val LightColors = lightColorScheme(
    primary = MoalemYarColors.Emerald,
    onPrimary = MoalemYarColors.OnDark,
    secondary = MoalemYarColors.GoldDeep,
    onSecondary = MoalemYarColors.ForestDeep,
    tertiary = MoalemYarColors.Turquoise,
    onTertiary = Color.White,
    background = MoalemYarColors.Ivory,
    onBackground = MoalemYarColors.Ink,
    surface = MoalemYarColors.IvoryLight,
    onSurface = MoalemYarColors.Ink,
    surfaceVariant = MoalemYarColors.GoldLight,
    onSurfaceVariant = MoalemYarColors.MutedInk,
    outline = MoalemYarColors.Gold
)

private val DarkColors = darkColorScheme(
    primary = MoalemYarColors.TurquoiseLight,
    onPrimary = MoalemYarColors.ForestDeep,
    secondary = MoalemYarColors.Gold,
    onSecondary = MoalemYarColors.ForestDeep,
    tertiary = MoalemYarColors.Jade,
    onTertiary = Color.White,
    background = MoalemYarColors.ForestDeep,
    onBackground = MoalemYarColors.OnDark,
    surface = MoalemYarColors.Emerald,
    onSurface = MoalemYarColors.OnDark,
    surfaceVariant = MoalemYarColors.Forest,
    onSurfaceVariant = MoalemYarColors.GoldLight,
    outline = MoalemYarColors.GoldDeep
)

@Composable
fun MoalemYarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val cardTheme = MoalemYarColors.currentCardTheme
    val activeScheme = remember(darkTheme, cardTheme) {
        if (darkTheme) {
            DarkColors
        } else {
            LightColors.copy(
                background = cardTheme.mid,
                surface = cardTheme.primary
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
