package com.example.breadcrumbs.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val colorScheme =
    lightColorScheme(
        primary = sage,
        onPrimary = eggshell,
        secondary = whisperMint,
        onSecondary = deepGreen,
        background = eggshell,
        onBackground = burntBrown,
        surface = cream,
        onSurface = burntBrown,
        tertiary = white,
        surfaceTint = cream,
        surfaceContainer = cream,
        surfaceContainerHigh = cream,
        surfaceContainerHighest = cream,
        surfaceContainerLow = cream,
        surfaceContainerLowest = eggshell,
    )

@Composable
fun BreadcrumbsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BreadcrumbsTypography(),
        shapes = BreadcrumbsShapes,
        content = content,
    )
}
