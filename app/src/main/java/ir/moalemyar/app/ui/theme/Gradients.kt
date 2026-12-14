package ir.moalemyar.app.ui.theme

import androidx.compose.ui.graphics.Brush

object MoalemYarGradients {
    // Deep petrol-teal base with a clear emerald-to-turquoise glow.
    val background = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to MoalemYarColors.ForestDeep,
            0.30f to MoalemYarColors.Forest,
            0.62f to MoalemYarColors.Emerald,
            0.84f to MoalemYarColors.Turquoise,
            1.0f to MoalemYarColors.ForestDeep
        )
    )

    val darkSurface = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to MoalemYarColors.ForestDeep,
            0.48f to MoalemYarColors.Forest,
            0.78f to MoalemYarColors.Emerald,
            1.0f to MoalemYarColors.ForestDeep
        )
    )

    // Warm ivory/cream, not white or grey.
    val ivoryCard = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to MoalemYarColors.IvoryLight,
            0.52f to MoalemYarColors.Ivory,
            0.82f to MoalemYarColors.Cream,
            1.0f to MoalemYarColors.IvoryLight
        )
    )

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
