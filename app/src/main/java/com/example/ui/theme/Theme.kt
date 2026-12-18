package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StadiumDarkColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = OnElectricLime,
    primaryContainer = ElectricLimeContainer,
    onPrimaryContainer = ElectricLime,
    secondary = SkyCyan,
    onSecondary = OnSkyCyan,
    tertiary = CoralCrimson,
    onTertiary = OnCoralCrimson,
    background = StadiumNight,
    onBackground = ChalkWhite,
    surface = StadiumSurface,
    onSurface = ChalkWhite,
    surfaceVariant = StadiumSurfaceElevated,
    onSurfaceVariant = MutedMint,
    surfaceContainerHigh = StadiumSurfaceHigh,
    outline = OutlineSubtle,
    error = CoralCrimson,
    onError = OnCoralCrimson
)

val PitchClashShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PitchClashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StadiumDarkColorScheme,
        typography = Typography,
        shapes = PitchClashShapes,
        content = content
    )
}
