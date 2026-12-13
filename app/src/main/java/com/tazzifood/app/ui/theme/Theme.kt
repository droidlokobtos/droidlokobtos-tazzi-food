package com.tazzifood.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TazziDarkColorScheme = darkColorScheme(
    primary = TazziAccent,
    onPrimary = TazziWhite,
    primaryContainer = TazziNavy,
    onPrimaryContainer = TazziWhite,
    secondary = TazziNavy,
    onSecondary = TazziWhite,
    secondaryContainer = TazziSurfaceInteractive,
    onSecondaryContainer = TazziTextSecondary,
    tertiary = TazziAccentSoft,
    onTertiary = TazziBackground,
    background = TazziBackground,
    onBackground = TazziTextPrimary,
    surface = TazziBackground,
    onSurface = TazziTextPrimary,
    surfaceVariant = TazziSurfaceCard,
    onSurfaceVariant = TazziTextSecondary,
    surfaceContainerLowest = TazziBackground,
    surfaceContainerLow = TazziSurfaceElevated,
    surfaceContainer = TazziSurfaceCard,
    surfaceContainerHigh = TazziSurfaceInteractive,
    outline = TazziBorderSubtle,
    outlineVariant = TazziBorderHighlight,
)

val TazziShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TazziFoodTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TazziDarkColorScheme,
        typography = TazziTypography,
        shapes = TazziShapes,
        content = content,
    )
}
