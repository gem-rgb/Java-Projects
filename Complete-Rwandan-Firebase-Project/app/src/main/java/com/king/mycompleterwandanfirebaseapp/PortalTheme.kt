package com.king.mycompleterwandanfirebaseapp

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PortalColors = lightColorScheme(
    primary = Color(0xFF176B4D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1F1DE),
    onPrimaryContainer = Color(0xFF062C1C),
    secondary = Color(0xFFB36B19),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDDB8),
    onSecondaryContainer = Color(0xFF351900),
    background = Color(0xFFF7F8F3),
    onBackground = Color(0xFF171D19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171D19),
    surfaceVariant = Color(0xFFE9EEE8),
    onSurfaceVariant = Color(0xFF424943),
    error = Color(0xFFBA1A1A)
)

@Composable
internal fun RwandanPortalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PortalColors,
        content = content
    )
}
