package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Material 3 Light Color Scheme built directly on the Indian National Tricolour brand palette:
 * - Primary: #FF9933 (Saffron) with #000080 (Navy Blue) high-contrast ink
 * - Secondary: #138808 (India Green) with #FFFFFF (White) ink
 * - Tertiary: #000080 (Navy Blue) with #FFFFFF (White) ink
 * - Background / Surface: #FFFFFF (White)
 */
val TricolourLightColorScheme = lightColorScheme(
    primary = BrandSaffron,
    onPrimary = BrandNavyBlue,
    primaryContainer = SaffronContainerLight,
    onPrimaryContainer = BrandNavyBlue,
    secondary = BrandIndiaGreen,
    onSecondary = BrandWhite,
    secondaryContainer = IndiaGreenContainerLight,
    onSecondaryContainer = OnIndiaGreenContainerLight,
    tertiary = BrandNavyBlue,
    onTertiary = BrandWhite,
    tertiaryContainer = NavyBlueContainerLight,
    onTertiaryContainer = BrandNavyBlue,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = BrandWhite,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    inversePrimary = BrandNavyBlue,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRedLight,
    onError = BrandWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410E0B)
)

/**
 * Material 3 Dark Color Scheme pairing #FF9933 (Saffron), #138808 (India Green),
 * #000080 (Navy Blue), and #FFFFFF (White) against deep navy atelier surfaces.
 */
val TricolourDarkColorScheme = darkColorScheme(
    primary = BrandSaffron,
    onPrimary = BrandNavyBlue,
    primaryContainer = SaffronContainerDark,
    onPrimaryContainer = BrandWhite,
    secondary = BrandIndiaGreenDark,
    onSecondary = OnIndiaGreenDark,
    secondaryContainer = BrandIndiaGreen,
    onSecondaryContainer = BrandWhite,
    tertiary = NavyBlueLightTint,
    onTertiary = BrandNavyBlue,
    tertiaryContainer = BrandNavyBlue,
    onTertiaryContainer = BrandWhite,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    inversePrimary = BrandNavyBlue,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF601410),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFF9DEDC)
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TricolourStudioTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) TricolourDarkColorScheme else TricolourLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content
    )
}
