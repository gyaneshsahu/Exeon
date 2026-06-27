package com.exeon.factcheck.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ExeonColorScheme = lightColorScheme(
    primary = Color(0xFF1B5CFF),
    onPrimary = Color.White,
    secondary = Color(0xFF18B6A7),
    onSecondary = Color.White,
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF172033),
    surface = Color.White,
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFE9EEF7),
    onSurfaceVariant = Color(0xFF506078)
)

@Composable
fun ExeonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ExeonColorScheme,
        typography = Typography(),
        content = content
    )
}
