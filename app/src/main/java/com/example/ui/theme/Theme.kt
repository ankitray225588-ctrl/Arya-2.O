package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AryaLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = CrispWhite,
    primaryContainer = SkyTint,
    onPrimaryContainer = RoyalBlueDeep,
    secondary = AcademicPurple,
    onSecondary = CrispWhite,
    secondaryContainer = LavenderTint,
    onSecondaryContainer = AcademicPurple,
    tertiary = RoyalBlueBright,
    onTertiary = CrispWhite,
    background = CloudSurface,
    onBackground = SlateInk,
    surface = CrispWhite,
    onSurface = SlateInk,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SlateMuted,
    outline = OutlineSubtle,
    error = CrimsonAlert,
    onError = CrispWhite,
    errorContainer = CrimsonTint,
    onErrorContainer = CrimsonAlert
)

private val AryaDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = RoyalBlueDeep,
    onPrimaryContainer = SkyTint,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = AcademicPurple,
    onSecondaryContainer = LavenderTint,
    tertiary = RoyalBlueBright,
    onTertiary = CrispWhite,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkTextMuted,
    error = CrimsonAlert,
    onError = CrispWhite
)

val AryaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AryaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AryaDarkColorScheme else AryaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AryaTypography,
        shapes = AryaShapes,
        content = content
    )
}
