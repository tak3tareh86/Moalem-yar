package ir.moalemyar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients

@Composable
fun IvoryGradientCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.20f),
                spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.30f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(MoalemYarGradients.ivoryCard)
            .border(
                width = 1.2.dp,
                color = MoalemYarColors.Gold.copy(alpha = 0.88f),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
fun EmeraldIconBadge(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(64.dp)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.30f),
                spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.32f)
            )
            .clip(CircleShape)
            .background(MoalemYarGradients.iconSurface)
            .border(
                width = 1.5.dp,
                color = MoalemYarColors.Gold.copy(alpha = 0.92f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun EmeraldGoldSection(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.22f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(MoalemYarGradients.darkSurface)
            .border(
                width = 1.3.dp,
                color = MoalemYarColors.Gold.copy(alpha = 0.90f),
                shape = RoundedCornerShape(28.dp)
            )
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
fun ThemePaletteStrip() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "رنگ‌های معلم‌یار",
            color = MoalemYarColors.OnDark,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val swatches = listOf(
                MoalemYarColors.ForestDeep,
                MoalemYarColors.Forest,
                MoalemYarColors.Emerald,
                MoalemYarColors.Turquoise,
                MoalemYarColors.Gold,
                MoalemYarColors.Ivory
            )
            swatches.forEach { color ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
    }
}
