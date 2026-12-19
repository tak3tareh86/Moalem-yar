package ir.moalemyar.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object MoalemYarGradients {
    private val daylightBackground = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to MoalemYarColors.ForestDeep,
            0.30f to MoalemYarColors.Forest,
            0.62f to MoalemYarColors.Emerald,
            0.84f to MoalemYarColors.Turquoise,
            1.0f to MoalemYarColors.ForestDeep
        )
    )

    private val nocturnalBackground = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFF011212),
            0.35f to Color(0xFF042220),
            0.68f to Color(0xFF07312C),
            1.0f to Color(0xFF021615)
        )
    )

    // Deep petrol-teal base with a clear emerald-to-turquoise glow (adapts to night mode).
    val background: Brush
        @Composable
        get() = if (LocalMoalemYarDarkTheme.current) nocturnalBackground else daylightBackground

    val darkSurface = Brush.linearGradient(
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

    // Rich green medallion with a turquoise highlight.
    val iconSurface = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to MoalemYarColors.Turquoise,
            0.42f to MoalemYarColors.EmeraldLight,
            0.78f to MoalemYarColors.Emerald,
            1.0f to MoalemYarColors.ForestDeep
        )
    )

    val goldAccent = Brush.linearGradient(
        colors = listOf(
            MoalemYarColors.GoldLight,
            MoalemYarColors.Gold,
            MoalemYarColors.GoldDeep
        )
    )
}
