package com.moalemyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

private val LightTeacherColors = lightColorScheme(
    primary = Color(0xFF2456C5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF102B68),
    secondary = Color(0xFF7652D6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9DFFF),
    onSecondaryContainer = Color(0xFF32166F),
    tertiary = Color(0xFF00A6D6),
    background = Color(0xFFF2F5FF),
    surface = Color(0xFFFCFCFF),
    surfaceVariant = Color(0xFFE7ECFA),
    onSurface = Color(0xFF17264B),
    onSurfaceVariant = Color(0xFF566487),
    outline = Color(0xFFB8C5E5)
)

private val DarkTeacherColors = darkColorScheme(
    primary = Color(0xFF9BB8FF),
    onPrimary = Color(0xFF102B68),
    primaryContainer = Color(0xFF24458F),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFFC5AEFF),
    onSecondary = Color(0xFF32166F),
    secondaryContainer = Color(0xFF513A91),
    onSecondaryContainer = Color(0xFFE9DFFF),
    tertiary = Color(0xFF72D8F5),
    background = Color(0xFF080F28),
    surface = Color(0xFF111B3B),
    surfaceVariant = Color(0xFF202C50),
    onSurface = Color(0xFFEAF0FF),
    onSurfaceVariant = Color(0xFFB7C4E8),
    outline = Color(0xFF53638D)
)

@Composable
fun subtleNeonCardBorder(): Brush {
    val colors = MaterialTheme.colorScheme
    return Brush.linearGradient(
        listOf(
            colors.primary.copy(alpha = 0.48f),
            colors.secondary.copy(alpha = 0.34f),
            colors.tertiary.copy(alpha = 0.42f),
            colors.primary.copy(alpha = 0.48f)
        )
    )
}

@Composable
fun MoalemYarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkTeacherColors else LightTeacherColors,
        content = content
    )
}
