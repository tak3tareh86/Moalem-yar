package com.moalemyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TeacherColors = darkColorScheme(
    primary = Color(0xFF75F0C3),
    onPrimary = Color(0xFF06382F),
    secondary = Color(0xFF32C99B),
    onSecondary = Color(0xFF062F2B),
    tertiary = Color(0xFFFFC85C),
    background = Color(0xFF061F25),
    surface = Color(0xFF0B3933),
    onSurface = Color(0xFFE7FFF5)
)

@Composable
fun MoalemYarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TeacherColors, content = content)
}
