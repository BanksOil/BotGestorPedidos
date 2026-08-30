package com.pedidosagua.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B3C5D),
    secondary = Color(0xFF4F86C6),
    tertiary = Color(0xFF2E7D32),
    background = Color(0xFFF7F9FC),
    surface = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4F86C6),
    secondary = Color(0xFF90CAF9),
    tertiary = Color(0xFF66BB6A)
)

@Composable
fun PedidosTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}

