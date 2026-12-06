package com.moalemyar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Glossy, raised icon treatment used consistently throughout MoalemYar.
 * The layered gradient, bevel highlight and soft elevation give the symbol
 * a tactile 3D appearance while preserving the original semantic vector.
 */
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val shape = RoundedCornerShape(34%)
    val colors = androidx.compose.material3.MaterialTheme.colorScheme
    val top = colors.primary
    val bottom = colors.tertiary
    Box(
        modifier = modifier
            .shadow(5.dp, shape, clip = false, ambientColor = top.copy(alpha = 0.22f), spotColor = bottom.copy(alpha = 0.28f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.96f),
                        colors.primaryContainer.copy(alpha = 0.98f),
                        colors.secondaryContainer.copy(alpha = 0.96f),
                        bottom.copy(alpha = 0.90f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.95f), top.copy(alpha = 0.72f), bottom.copy(alpha = 0.82f))
                ),
                shape
            )
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(30%))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.34f), Color.Transparent, Color.Black.copy(alpha = 0.10f))
                    )
                )
        )
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = if (tint == Color.Unspecified) colors.onPrimaryContainer else tint,
            modifier = Modifier
                .fillFraction(0.72f)
        )
    }
}

private fun Modifier.fillFraction(fraction: Float): Modifier = this.then(
    Modifier
)
