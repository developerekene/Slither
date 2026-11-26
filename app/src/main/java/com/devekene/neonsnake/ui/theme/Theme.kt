package com.devekene.neonsnake.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SlitherLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = ArcadeTeal,
    onSecondary = Color.White,
    secondaryContainer = ArcadeTealContainer,
    onSecondaryContainer = ArcadeTealOnContainer,
    tertiary = ArcadeAmber,
    onTertiary = Color.White,
    tertiaryContainer = ArcadeAmberContainer,
    onTertiaryContainer = ArcadeAmberOnContainer,
    error = ArcadeCrimson,
    onError = Color.White,
    background = ArcadeWhite,
    onBackground = ArcadeTextPrimary,
    surface = ArcadeSurface,
    onSurface = ArcadeTextPrimary,
    surfaceVariant = ArcadeSurfaceVariant,
    onSurfaceVariant = ArcadeTextSecondary,
    outline = ArcadeBorder,
    outlineVariant = Color(0xFFDCECE0)
)

private val HighContrastLightColorScheme = lightColorScheme(
    primary = HcPrimary,
    onPrimary = HcOnPrimary,
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = HcTextPrimary,
    secondary = HcSecondary,
    onSecondary = HcOnPrimary,
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = HcTextPrimary,
    tertiary = HcTertiary,
    onTertiary = HcOnPrimary,
    error = HcTertiary,
    onError = HcOnPrimary,
    background = HcBackground,
    onBackground = HcTextPrimary,
    surface = HcSurface,
    onSurface = HcTextPrimary,
    surfaceVariant = HcSurfaceVariant,
    onSurfaceVariant = HcTextSecondary,
    outline = HcTextPrimary,
    outlineVariant = HcTextSecondary
)

val SlitherShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SlitherTheme(
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (highContrast) HighContrastLightColorScheme else SlitherLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SlitherTypography,
        shapes = SlitherShapes,
        content = content
    )
}
