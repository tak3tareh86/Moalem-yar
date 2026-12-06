package com.moalemyar.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Raised, jewel-like icon treatment shared by all teacher workflows.
 * A deep lower extrusion, luminous face, bevel and top specular highlight
 * create visible depth instead of merely placing a flat glyph in a box.
 */
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val scheme = MaterialTheme.colorScheme
    val blue = scheme.primary
    val violet = scheme.tertiary
    val cyan = scheme.secondary
    val shape = RoundedCornerShape(13.dp)

    Box(
        modifier = modifier
            .drawBehind {
                // Soft colored cast shadow, offset downwards to lift the icon.
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(blue.copy(alpha = 0.30f), violet.copy(alpha = 0.34f)),
                        start = Offset(0f, size.height * 0.35f),
                        end = Offset(size.width, size.height)
                    ),
                    topLeft = Offset(0f, 4.dp.toPx()),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(15.dp.toPx())
                )
            }
            .shadow(7.dp, shape, clip = false, ambientColor = blue.copy(alpha = 0.28f), spotColor = violet.copy(alpha = 0.34f))
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFFFFFFF),
                        0.16f to Color(0xFFBCEBFF),
                        0.48f to Color(0xFF648BFF),
                        0.78f to Color(0xFF7654D8),
                        1.0f to Color(0xFF392A91)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
            .border(
                1.2.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.98f), cyan.copy(alpha = 0.92f), violet.copy(alpha = 0.95f))
                ),
                shape
            )
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        // Dark lower extrusion of the symbol gives it a visibly raised edge.
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = Color(0xFF27236F).copy(alpha = 0.82f),
            modifier = Modifier.fillMaxSize().padding(start = 1.4.dp, top = 2.8.dp)
        )
        // Bright face with a cool enamel finish.
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = if (tint == Color.Unspecified) Color(0xFFF8FCFF) else tint,
            modifier = Modifier.fillMaxSize().padding(end = 0.8.dp, bottom = 0.8.dp)
        )
        // Specular strip across the upper face, like polished resin.
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.36f),
                        0.34f to Color.White.copy(alpha = 0.10f),
                        0.52f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.12f)
                    )
                )
        )
    }
}
