package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AccentViolet,
    onPrimary = DarkOnPrimary,
    primaryContainer = AccentVioletContainer,
    onPrimaryContainer = AccentVioletBright,
    secondary = AccentCyan,
    onSecondary = DarkBackground,
    secondaryContainer = Color(0xFF193245),
    onSecondaryContainer = AccentCyan,
    tertiary = AccentEmerald,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorderSubtle,
    error = AccentRose,
    onError = DarkBackground,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightPrimary,
    secondary = LightPrimary,
    onSecondary = LightSurface,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorderSubtle,
    error = androidx.compose.ui.graphics.Color(0xFFDC2626),
    onError = LightSurface,
)

private val CodeStudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

val LocalCodeStudioPalette = staticCompositionLocalOf { DarkStudioPalette }

object CodeStudioThemeTokens {
    val palette: CodeStudioPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCodeStudioPalette.current
}

@Composable
fun CodeStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val palette = if (darkTheme) DarkStudioPalette else LightStudioPalette

    CompositionLocalProvider(LocalCodeStudioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CodeStudioTypography,
            shapes = CodeStudioShapes,
            content = content,
        )
    }
}

private fun Color(argb: Long) = androidx.compose.ui.graphics.Color(argb)
