package com.alice.api.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Paleta fija de Alice: fondo dorado-naranja y superficies beige.
private val AliceColorScheme = lightColorScheme(
    primary = Gold,
    onPrimary = Brown,
    background = Gold,
    onBackground = Brown,
    surface = Beige,
    onSurface = Brown,
    surfaceVariant = Beige,
    onSurfaceVariant = BrownSoft
)

@Composable
fun AliceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AliceColorScheme,
        typography = AliceTypography,
        content = content
    )
}
