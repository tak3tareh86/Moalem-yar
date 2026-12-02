package com.moalemyar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TeacherColors = lightColorScheme(
    primary = Color(0xFF087F68),
    onPrimary = Color.White,
    secondary = Color(0xFF65E6B5),
    onSecondary = Color(0xFF073B35),
    tertiary = Color(0xFFFFC85C),
    background = Color(0xFFEAF3FF),
    surface = Color(0xFFFDFBFF),
    onSurface = Color(0xFF17233C)
)

@Composable
fun MoalemYarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TeacherColors, content = content)
}
