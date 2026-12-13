package com.pujakarya.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Light = lightColorScheme(
    primary = Slate,
    onPrimary = Color.White,
    primaryContainer = SkyPale,
    onPrimaryContainer = SlateDeep,
    secondary = Steel,
    onSecondary = Color.White,
    secondaryContainer = SkySoft,
    onSecondaryContainer = Ink,
    tertiary = Stone,
    onTertiary = Color.White,
    tertiaryContainer = PaperDeep,
    onTertiaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperDeep,
    onSurfaceVariant = Mist,
    surfaceTint = Sky,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PaperLight,
    surfaceContainer = PaperLight,
    surfaceContainerHigh = Color(0xFFEDEBE6),
    surfaceContainerHighest = PaperDeep,
    outline = Color(0xFFA7B2BA),
    outlineVariant = Color(0xFFD6D8D7),
    error = Rose,
    onError = Color.White,
)

private val Dark = darkColorScheme(
    primary = Sky,
    onPrimary = SlateDeep,
    primaryContainer = Slate,
    onPrimaryContainer = SkyPale,
    secondary = SkySoft,
    onSecondary = Ink,
    secondaryContainer = SlateDeep,
    onSecondaryContainer = SkyPale,
    tertiary = Color(0xFFCFC6B8),
    background = NightBg,
    onBackground = Paper,
    surface = NightBg,
    onSurface = Paper,
    surfaceVariant = NightHigh,
    onSurfaceVariant = Color(0xFFB7C2CA),
    surfaceContainerLowest = Color(0xFF151C21),
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightHigh,
    surfaceContainerHighest = Color(0xFF36444F),
    outline = Color(0xFF6E7C86),
    error = Color(0xFFE59A92),
)

private val PujakaryaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PujakaryaTheme(
    theme: String = "light",
    systemFont: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (theme) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = typographyFor(systemFont),
        shapes = PujakaryaShapes,
        content = content,
    )
}
