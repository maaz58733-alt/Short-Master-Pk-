package com.shortsmaster.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldGreen,
    onPrimary = Color(0xFF003919),
    primaryContainer = EmeraldGreen,
    onPrimaryContainer = Color(0xFF007139),
    secondary = Secondary,
    onSecondary = Color(0xFF303030),
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = Color(0xFFB5B5B5),
    background = PitchBlack,
    onBackground = OnSurface,
    surface = Surface,
    onSurface = OnSurface,
    onSurfaceVariant = OnSurfaceVariant,
    outline = Outline,
    outlineVariant = OutlineVariant,
    error = ErrorColor,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainer,
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceVariant = SurfaceVariant,
)

@Composable
fun ShortsMasterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = ShortsMasterTypography,
        content = content
    )
}
