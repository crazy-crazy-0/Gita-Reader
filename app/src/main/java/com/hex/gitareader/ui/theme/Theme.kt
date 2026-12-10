package com.hex.gitareader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private val Saffron = Color(0xFF8C4A16)
private val SaffronLight = Color(0xFFE8C39E)
private val Ink = Color(0xFF2A211A)
private val Parchment = Color(0xFFFDF7EE)

private val LightColors = lightColorScheme(
    primary = Saffron,
    onPrimary = Color.White,
    primaryContainer = SaffronLight,
    onPrimaryContainer = Color(0xFF331A00),
    secondary = Color(0xFF6B5A48),
    background = Parchment,
    onBackground = Ink,
    surface = Color(0xFFFFFBF5),
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0E5D6),
    onSurfaceVariant = Color(0xFF4F4436),
    outline = Color(0xFFB3A08B)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE9B478),
    onPrimary = Color(0xFF3A1F00),
    primaryContainer = Color(0xFF5A3410),
    onPrimaryContainer = Color(0xFFFFDCBB),
    secondary = Color(0xFFD5C3AE),
    background = Color(0xFF14100C),
    onBackground = Color(0xFFEDE3D7),
    surface = Color(0xFF1C1712),
    onSurface = Color(0xFFEDE3D7),
    surfaceVariant = Color(0xFF2A231B),
    onSurfaceVariant = Color(0xFFCFC2B2),
    outline = Color(0xFF7A6B59)
)

/**
 * [textScale] is applied through the font scale of the local density, so every
 * sp-based size in the tree grows together and layout stays proportional.
 */
@Composable
fun GitaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    textScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * textScale)
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography(),
            content = content
        )
    }
}
