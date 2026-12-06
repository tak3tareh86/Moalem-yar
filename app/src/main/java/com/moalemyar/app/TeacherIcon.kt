package com.moalemyar.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Uses original, transparent 3D educational illustrations for the main app
 * destinations and teacher workflows. Unmapped utility glyphs retain the
 * raised enamel fallback so every icon remains visually consistent.
 */
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val assetIndex = when (imageVector.name) {
        "Home" -> 0
        "School", "CastForEducation" -> 1
        "Groups", "Person", "PersonAdd", "PersonAddAlt" -> 2
        "MenuBook" -> 3
        "CalendarMonth", "EditCalendar" -> 4
        "GridView", "Build", "Tune" -> 5
        "AutoAwesome" -> 6
        "NotificationsActive", "Schedule" -> 7
        "FactCheck", "AssignmentTurnedIn", "CheckCircle", "Verified" -> 8
        "Assessment", "Star" -> 9
        "EditNote", "Save" -> 10
        "Quiz" -> 11
        "EmojiEvents" -> 12
        "Settings" -> 13
        "TeachingStudio", "CastForEducation" -> 14
        "Timer", "PlayArrow", "StopCircle" -> 15
        else -> -1
    }

    if (assetIndex >= 0) {
        val atlas: ImageBitmap = ImageBitmap.imageResource(R.drawable.teacher_icon_atlas)
        Canvas(
            modifier = modifier.semantics {
                this.contentDescription = contentDescription ?: imageVector.name
            }
        ) {
            val cell = 32
            val column = assetIndex % 4
            val row = assetIndex / 4
            drawImage(
                image = atlas,
                srcOffset = IntOffset(column * cell, row * cell),
                srcSize = IntSize(cell, cell),
                dstOffset = Offset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                alpha = 1f
            )
        }
    } else {
        RaisedGlyphFallback(imageVector, contentDescription, modifier, tint)
    }
}

@Composable
private fun RaisedGlyphFallback(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier,
    tint: Color
) {
    val scheme = MaterialTheme.colorScheme
    val blue = scheme.primary
    val violet = scheme.tertiary
    val cyan = scheme.secondary
    val shape = RoundedCornerShape(13.dp)

    Box(
        modifier = modifier
            .drawBehind {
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
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = Color(0xFF27236F).copy(alpha = 0.82f),
            modifier = Modifier.fillMaxSize().padding(start = 1.4.dp, top = 2.8.dp)
        )
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = if (tint == Color.Unspecified) Color(0xFFF8FCFF) else tint,
            modifier = Modifier.fillMaxSize().padding(end = 0.8.dp, bottom = 0.8.dp)
        )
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
