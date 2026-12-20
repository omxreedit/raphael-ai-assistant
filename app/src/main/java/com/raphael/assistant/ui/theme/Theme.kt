package com.raphael.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RaphaelColorScheme = darkColorScheme(
    primary = RaphaelGold,
    onPrimary = Color.Black,
    primaryContainer = RaphaelGoldDeep,
    onPrimaryContainer = RaphaelIvory,
    secondary = RaphaelGoldDeep,
    onSecondary = RaphaelIvory,
    background = RaphaelBlack,
    onBackground = RaphaelText,
    surface = RaphaelSurface,
    onSurface = RaphaelText,
    surfaceVariant = RaphaelSurfaceAlt,
    onSurfaceVariant = RaphaelTextMuted,
    outline = RaphaelBorderStrong,
    error = RaphaelDanger,
    onError = Color.Black
)

@Composable
fun RaphaelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RaphaelColorScheme,
        typography = RaphaelTypography,
        content = content
    )
}
