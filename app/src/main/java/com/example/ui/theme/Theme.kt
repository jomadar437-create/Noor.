package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NoorDarkColorScheme = darkColorScheme(
    primary = NoorLavender,
    onPrimary = NoorDeepPurple,
    primaryContainer = NoorPrimaryPurple,
    onPrimaryContainer = NoorLightLavender,
    secondary = NoorElectricViolet,
    onSecondary = NoorWhite,
    secondaryContainer = NoorSurfaceVariantDark,
    onSecondaryContainer = NoorLightLavender,
    tertiary = NoorSuccess,
    onTertiary = NoorDeepPurple,
    background = NoorDeepPurple,
    onBackground = NoorWhite,
    surface = NoorSurfaceDark,
    onSurface = NoorWhite,
    surfaceVariant = NoorSurfaceVariantDark,
    onSurfaceVariant = NoorLightLavender,
    outline = NoorCardHighlightDark,
    error = NoorDanger,
    onError = NoorDeepPurple
)

private val NoorLightColorScheme = lightColorScheme(
    primary = NoorPrimaryPurple,
    onPrimary = NoorWhite,
    primaryContainer = NoorLightLavender,
    onPrimaryContainer = NoorDeepPurple,
    secondary = NoorElectricViolet,
    onSecondary = NoorWhite,
    secondaryContainer = NoorSurfaceVariantLight,
    onSecondaryContainer = NoorPrimaryPurple,
    tertiary = NoorSuccess,
    onTertiary = NoorDeepPurple,
    background = NoorBackgroundLight,
    onBackground = NoorDeepPurple,
    surface = NoorSurfaceLight,
    onSurface = NoorDeepPurple,
    surfaceVariant = NoorSurfaceVariantLight,
    onSurfaceVariant = NoorPrimaryPurple,
    outline = NoorBorderLight,
    error = NoorDanger,
    onError = NoorWhite
)

private val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NoorTheme(
    themeMode: String = "system",
    isBengali: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colors = if (darkTheme) NoorDarkColorScheme else NoorLightColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = buildNoorTypography(isBengali),
        shapes = NoorShapes,
        content = content
    )
}
