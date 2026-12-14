package com.king.hotelmanagement.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HotelColors = lightColorScheme(
    primary = Color(0xFF176B4D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F1DF),
    onPrimaryContainer = Color(0xFF092C1D),
    secondary = Color(0xFFAA6417),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDDB8),
    onSecondaryContainer = Color(0xFF351900),
    background = Color(0xFFF6F7F2),
    onBackground = Color(0xFF171D19),
    surface = Color.White,
    onSurface = Color(0xFF171D19),
    surfaceVariant = Color(0xFFE7ECE6),
    onSurfaceVariant = Color(0xFF414943),
    error = Color(0xFFBA1A1A)
)

@Composable
internal fun HotelTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HotelColors, content = content)
}
