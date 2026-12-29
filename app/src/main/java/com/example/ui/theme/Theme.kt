package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ColorMixContainerHigh = androidx.compose.ui.graphics.Color(0xFFE6EEF9)

private val LightColors = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyTint,
    onPrimaryContainer = DeepNavy,
    secondary = BrightCobalt,
    onSecondary = PureWhite,
    secondaryContainer = SubtleSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = FeaturedAmber,
    onTertiary = PureWhite,
    tertiaryContainer = FeaturedAmberBg,
    onTertiaryContainer = InkPrimary,
    background = IceBlue,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = IceBlue,
    surfaceContainer = SubtleSurface,
    surfaceContainerHigh = ColorMixContainerHigh,
    surfaceContainerHighest = SoftBorder,
    outline = SoftBorder,
    outlineVariant = SubtleSurface,
    error = AlertCrimson,
    onError = PureWhite,
    errorContainer = AlertCrimsonBg,
    onErrorContainer = AlertCrimson,
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DeepNavy,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnSurface,
    secondary = BrightCobalt,
    onSecondary = PureWhite,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = FeaturedAmber,
    onTertiary = PureWhite,
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkBorder,
    surfaceContainerHighest = DarkBorder,
    outline = DarkBorder,
    outlineVariant = DarkSurfaceVariant,
    error = AlertCrimson,
    onError = PureWhite,
)

@Composable
fun BuySellIndiaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BuySellTypography,
        shapes = BuySellShapes,
        content = content,
    )
}
