package com.aegis.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AegisColorScheme = darkColorScheme(
    primary = AegisCrimson,
    onPrimary = AegisSilver,
    secondary = AegisSilver,
    onSecondary = AegisBackground,
    background = AegisBackground,
    onBackground = AegisSilver,
    surface = AegisSurface,
    onSurface = AegisSilver,
    surfaceVariant = AegisSurfaceRaised,
    onSurfaceVariant = AegisMuted,
    outline = AegisBorder
)

@Composable
fun AegisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AegisColorScheme,
        typography = AegisTypography,
        content = content
    )
}
