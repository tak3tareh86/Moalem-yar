package ir.moalemyar.app.ui.theme

import androidx.compose.ui.graphics.Brush

object MoalemYarGradients {
    val background = Brush.linearGradient(
        colors = listOf(
            MoalemYarColors.ForestDeep,
            MoalemYarColors.Emerald,
            MoalemYarColors.Turquoise,
            MoalemYarColors.Forest
        )
    )

    val darkSurface = Brush.linearGradient(
        colors = listOf(
            MoalemYarColors.ForestDeep,
            MoalemYarColors.Emerald,
            MoalemYarColors.Forest
        )
    )

    val ivoryCard = Brush.linearGradient(
        colors = listOf(
            MoalemYarColors.IvoryLight,
            MoalemYarColors.Ivory,
            MoalemYarColors.Cream
        )
    )

    val iconSurface = Brush.linearGradient(
        colors = listOf(
            MoalemYarColors.TurquoiseLight,
            MoalemYarColors.Turquoise,
            MoalemYarColors.Emerald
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
