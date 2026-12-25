package com.jobpilot.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    primaryContainer = Color(0xFF312E81),
    secondary = Color(0xFF22D3EE),
    secondaryContainer = Color(0xFF155E75),
    tertiary = Color(0xFF34D399),
    tertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFF334155),
    onPrimary = Color.White,
    onPrimaryContainer = Color(0xFFE0E7FF),
    onSecondary = Color.White,
    onSecondaryContainer = Color(0xFFCFFAFE),
    onTertiary = Color.White,
    onTertiaryContainer = Color(0xFFD1FAE5),
    onError = Color.White,
    onErrorContainer = Color(0xFFFEE2E2),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF334155)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    primaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF06B6D4),
    secondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFF10B981),
    tertiaryContainer = Color(0xFFD1FAE5),
    error = Color(0xFFEF4444),
    errorContainer = Color(0xFFFEE2E2),
    background = Color(0xFFFAFAFA),
    surface = Color.White,
    surfaceVariant = Color(0xFFF4F4F5),
    onPrimary = Color.White,
    onPrimaryContainer = Color(0xFF1E1B4B),
    onSecondary = Color.White,
    onSecondaryContainer = Color(0xFF164E63),
    onTertiary = Color.White,
    onTertiaryContainer = Color(0xFF064E3B),
    onError = Color.White,
    onErrorContainer = Color(0xFF7F1D1D),
    onBackground = Color(0xFF18181B),
    onSurface = Color(0xFF18181B),
    onSurfaceVariant = Color(0xFF3F3F46),
    outline = Color(0xFFD4D4D8),
    outlineVariant = Color(0xFFE4E4E7)
)

@Composable
fun JobPilotAITheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

val AppTypography = Typography()

val AppShapes = Shapes()