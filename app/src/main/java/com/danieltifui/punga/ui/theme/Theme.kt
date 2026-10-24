package com.danieltifui.punga.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

// Fără dynamicColor (Material You): identitatea teal + nisip trebuie să rămână stabilă.
@Composable
fun PungaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPunga provides if (dark) PungaExtraDark else PungaExtraLight) {
        MaterialTheme(
            colorScheme = if (dark) PungaDark else PungaLight,
            typography = PungaTypography,
            shapes = PungaShapes,
            content = content
        )
    }
}