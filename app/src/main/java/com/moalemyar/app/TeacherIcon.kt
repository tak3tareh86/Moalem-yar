package com.moalemyar.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The single icon renderer for the whole app.
 *
 * It renders the actual supplied vector silhouette as a glossy, extruded 3D
 * illustration. No glyph-name lookup, atlas substitution, flat fallback, or
 * default icon exists: every current and future ImageVector keeps its own
 * identity and automatically receives the same 3D treatment.
 */
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val painter = rememberVectorPainter(image = imageVector)
    val baseColor = if (tint == Color.Unspecified) Color(0xFF20BFFF) else tint
    val deep = Color(0xFF101A63)
    val middle = Color(0xFF1454C8)
    val bright = Color(0xFF42D8FF)

    Box(
        modifier = modifier.semantics {
            this.contentDescription = contentDescription ?: imageVector.name
        },
        contentAlignment = Alignment.Center
    ) {
        // Deep cast shadow and two extrusion layers create visible depth.
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().offset(x = 2.dp, y = 3.dp),
            colorFilter = ColorFilter.tint(deep)
        )
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().offset(x = 1.2.dp, y = 1.8.dp),
            colorFilter = ColorFilter.tint(middle)
        )
        // Main enamel body.
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().offset(x = 0.35.dp, y = 0.55.dp),
            colorFilter = ColorFilter.tint(baseColor)
        )
        // Glossy cyan top face, preserving the exact individual glyph shape.
        Image(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(bright.copy(alpha = 0.94f))
        )
        // Small specular glint ties every icon into one polished visual system.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxSize(0.23f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.04f))
                    )
                )
                .alpha(0.72f)
        )
    }
}
