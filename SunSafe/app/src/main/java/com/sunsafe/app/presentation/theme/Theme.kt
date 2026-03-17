package com.sunsafe.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ============================================================
// SunSafe Color Palette — warm sun-inspired oranges and golds
// ============================================================

val SunOrange = Color(0xFFFF9800)
val SunOrangeLight = Color(0xFFFFB74D)
val SunOrangeDark = Color(0xFFE65100)
val SunYellow = Color(0xFFFFD54F)
val SunYellowLight = Color(0xFFFFF9C4)
val SkyBlue = Color(0xFF03A9F4)
val SkyBlueLight = Color(0xFFB3E5FC)
val ShadowGrey = Color(0xFF757575)

// UV Category Colors
val UvLowColor = Color(0xFF4CAF50)
val UvModerateColor = Color(0xFFFFC107)
val UvHighColor = Color(0xFFFF9800)
val UvVeryHighColor = Color(0xFFF44336)
val UvExtremeColor = Color(0xFF9C27B0)

// Backgrounds
val BackgroundLight = Color(0xFFFFFBF5)
val SurfaceLight = Color(0xFFFFFFFF)
val BackgroundDark = Color(0xFF1A1200)
val SurfaceDark = Color(0xFF2C1F00)

private val LightColorScheme = lightColorScheme(
    primary = SunOrange,
    onPrimary = Color.White,
    primaryContainer = SunYellowLight,
    onPrimaryContainer = SunOrangeDark,
    secondary = SkyBlue,
    onSecondary = Color.White,
    secondaryContainer = SkyBlueLight,
    onSecondaryContainer = Color(0xFF003B4A),
    background = BackgroundLight,
    onBackground = Color(0xFF1C1B1F),
    surface = SurfaceLight,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFFFF3E0),
    onSurfaceVariant = Color(0xFF4A4640),
    error = Color(0xFFB00020),
    onError = Color.White,
    outline = Color(0xFF7A7675)
)

private val DarkColorScheme = darkColorScheme(
    primary = SunOrangeLight,
    onPrimary = Color(0xFF4A2000),
    primaryContainer = SunOrangeDark,
    onPrimaryContainer = SunYellowLight,
    secondary = SkyBlueLight,
    onSecondary = Color(0xFF003B4A),
    background = BackgroundDark,
    onBackground = Color(0xFFEDE1D5),
    surface = SurfaceDark,
    onSurface = Color(0xFFEDE1D5),
    surfaceVariant = Color(0xFF3D2C00),
    onSurfaceVariant = Color(0xFFCCC5BC),
    error = Color(0xFFCF6679),
    onError = Color(0xFF640015),
    outline = Color(0xFF958F89)
)

@Composable
fun SunSafeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SunSafeTypography,
        shapes = SunSafeShapes,
        content = content
    )
}
