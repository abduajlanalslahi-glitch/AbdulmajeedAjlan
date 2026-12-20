package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AbuDarghamDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = VoidBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldLight,
    secondary = AccentBlue,
    onSecondary = PureWhite,
    secondaryContainer = AccentBlueContainerDark,
    onSecondaryContainer = AccentBlue,
    tertiary = StatusSuccess,
    onTertiary = PureWhite,
    background = VoidBlack,
    onBackground = PureWhite,
    surface = ObsidianBlack,
    onSurface = PureWhite,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianBlack,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalSurfaceHigh,
    surfaceContainerHighest = SlateBorderDark,
    outline = SlateBorderDark,
    outlineVariant = CharcoalSurfaceHigh,
    error = StatusDanger,
    onError = PureWhite
)

private val AbuDarghamLightColorScheme = lightColorScheme(
    primary = GoldDark,
    onPrimary = PureWhite,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = VoidBlack,
    secondary = AccentBlue,
    onSecondary = PureWhite,
    secondaryContainer = AccentBlueContainerLight,
    onSecondaryContainer = AccentBlue,
    tertiary = StatusSuccess,
    onTertiary = PureWhite,
    background = IvoryBackground,
    onBackground = ObsidianBlack,
    surface = PureWhite,
    onSurface = ObsidianBlack,
    surfaceVariant = WarmSurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = IvoryBackground,
    surfaceContainer = WarmSurfaceLight,
    surfaceContainerHigh = BorderLight,
    surfaceContainerHighest = BorderLight,
    outline = BorderLight,
    outlineVariant = WarmSurfaceLight,
    error = StatusDanger,
    onError = PureWhite
)

private val AbuDarghamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AbuDarghamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AbuDarghamDarkColorScheme else AbuDarghamLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AbuDarghamShapes,
        content = content
    )
}
