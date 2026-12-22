package com.ozemsync.watch

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

/** Los mismos colores que src/theme.ts en la app del móvil; el fondo es negro para ahorrar batería. */
private val colors = ColorScheme(
    primary = Color(0xFF3DDC97),
    primaryDim = Color(0xFF3DDC97),
    onPrimary = Color(0xFF06281A),
    surfaceContainerLow = Color(0xFF15191E),
    surfaceContainer = Color(0xFF20262D),
    surfaceContainerHigh = Color(0xFF2B333C),
    onSurface = Color(0xFFF4F6F8),
    onSurfaceVariant = Color(0xFFA3ADB8),
    background = Color.Black,
    onBackground = Color(0xFFF4F6F8),
    outlineVariant = Color(0xFF2B333C),
    error = Color(0xFFFF7A7A),
)

@Composable
fun OzemSyncTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, content = content)
