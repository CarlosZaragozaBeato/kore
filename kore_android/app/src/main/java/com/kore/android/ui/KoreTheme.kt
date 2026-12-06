package com.kore.android.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF0066FF),
    onPrimary = Color.White,
    secondary = Color(0xFFFF4F21),
    onSecondary = Color.White,
    tertiary = Color(0xFF00D2FF),
    onTertiary = Color(0xFF0F172A),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF267FFF),
    onPrimary = Color.White,
    secondary = Color(0xFFFF5A2B),
    onSecondary = Color(0xFF0A0F1D),
    tertiary = Color(0xFF00E5FF),
    onTertiary = Color(0xFF0A0F1D),
    background = Color(0xFF0A0F1D),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF162038),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E2A44),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFF334155),
)

private val KoreShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun KoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = KoreShapes,
        content = content,
    )
}
