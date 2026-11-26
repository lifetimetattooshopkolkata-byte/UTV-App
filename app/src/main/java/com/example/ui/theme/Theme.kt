package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val UtvDarkColorScheme = darkColorScheme(
    primary = UtvCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4B0C18),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = UtvCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF491E0B),
    onSecondaryContainer = Color(0xFFFFDBC9),
    tertiary = UtvCyan,
    onTertiary = Color(0xFF002029),
    tertiaryContainer = Color(0xFF003847),
    onTertiaryContainer = Color(0xFFB3F0FF),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    error = Color(0xFFFF6E6E),
    onError = Color(0xFF3A0000)
)

private val UtvLightColorScheme = lightColorScheme(
    primary = UtvCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E9),
    onPrimaryContainer = Color(0xFF5A0012),
    secondary = UtvCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEAE0),
    onSecondaryContainer = Color(0xFF521B00),
    tertiary = Color(0xFF007EA7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F4FF),
    onTertiaryContainer = Color(0xFF002D3D),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceElevated,
    outline = LightOutline,
    error = Color(0xFFD32F2F),
    onError = Color.White
)

val UtvShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UtvTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) UtvDarkColorScheme else UtvLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = UtvTypography,
        shapes = UtvShapes,
        content = content
    )
}
