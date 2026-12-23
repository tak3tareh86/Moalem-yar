package ir.moalemyar.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush

object MoalemYarGradients {
    private val daylightBackground: Brush
        get() = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to MoalemYarColors.ForestDeep,
                0.30f to MoalemYarColors.Forest,
                0.62f to MoalemYarColors.Emerald,
                0.84f to MoalemYarColors.Turquoise,
                1.0f to MoalemYarColors.ForestDeep
            )
        )

    private val nocturnalBackground: Brush
        get() {
            val stops = MoalemYarColors.currentAppTheme.nocturnalStops
            return Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to stops[0],
                    0.35f to stops[1],
                    0.68f to stops[2],
                    1.0f to stops[3]
                )
            )
        }

    // Main app backdrop adapting to both selected AppColorTheme and night mode.
    val background: Brush
        @Composable
        get() = if (LocalMoalemYarDarkTheme.current) nocturnalBackground else daylightBackground

    val darkSurface: Brush
        get() = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to MoalemYarColors.ForestDeep,
                0.48f to MoalemYarColors.Forest,
                0.78f to MoalemYarColors.Emerald,
                1.0f to MoalemYarColors.ForestDeep
            )
        )

    // Reactive card surface gradient driven by user's selected CardColorTheme.
    val ivoryCard: Brush
        get() {
            val theme = MoalemYarColors.currentCardTheme
            return Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to theme.primary,
                    0.52f to theme.mid,
                    0.85f to theme.secondary,
                    1.0f to theme.primary
                )
            )
        }

    // Primary medallion with a luminous accent highlight.
    val iconSurface: Brush
        get() = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to MoalemYarColors.Turquoise,
                0.42f to MoalemYarColors.EmeraldLight,
                0.78f to MoalemYarColors.Emerald,
                1.0f to MoalemYarColors.ForestDeep
            )
        )

    val goldAccent: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                MoalemYarColors.GoldLight,
                MoalemYarColors.Gold,
                MoalemYarColors.GoldDeep
            )
        )
}
