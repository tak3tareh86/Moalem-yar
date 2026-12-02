package com.moalemyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TeacherColors = lightColorScheme(
    primary = Color(0xFF285B70),
    onPrimary = Color.White,
    secondary = Color(0xFF45B8A0),
    onSecondary = Color(0xFF102E2A),
    tertiary = Color(0xFFF4B860),
    background = Color(0xFFF5F1E9),
    surface = Color.White,
    onSurface = Color(0xFF26383D)
)

@Composable
fun MoalemYarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TeacherColors, content = content)
}
