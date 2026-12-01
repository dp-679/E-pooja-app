package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EpjLightColorScheme = lightColorScheme(
    primary = VermilionPrimary,
    onPrimary = OnVermilion,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = OnVermilionContainer,
    secondary = BrassSecondary,
    onSecondary = OnBrass,
    secondaryContainer = BrassContainer,
    onSecondaryContainer = OnBrassContainer,
    tertiary = TulsiTertiary,
    onTertiary = OnTulsi,
    tertiaryContainer = TulsiContainer,
    onTertiaryContainer = OnTulsiContainer,
    background = ParchmentBackground,
    onBackground = OnParchment,
    surface = ParchmentSurface,
    onSurface = OnParchment,
    surfaceVariant = AlabasterSurfaceVariant,
    onSurfaceVariant = OnAlabasterVariant,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
    error = ErrorCrimson,
    onError = OnErrorCrimson,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val EpjDarkColorScheme = darkColorScheme(
    primary = VermilionDark,
    onPrimary = OnVermilionDark,
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = OnVermilionContainerDark,
    secondary = BrassDark,
    onSecondary = OnBrassDark,
    secondaryContainer = BrassContainerDark,
    onSecondaryContainer = OnBrassContainerDark,
    tertiary = TulsiDark,
    onTertiary = OnTulsiDark,
    tertiaryContainer = TulsiContainerDark,
    onTertiaryContainer = OnTulsiContainerDark,
    background = ObsidianBackground,
    onBackground = OnObsidian,
    surface = ObsidianBackground,
    onSurface = OnObsidian,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = OnObsidianVariant,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineWarmDark,
    outlineVariant = OutlineSubtleDark
)

val EpjShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EpjTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EpjDarkColorScheme else EpjLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = EpjTypography,
        shapes = EpjShapes,
        content = content
    )
}
