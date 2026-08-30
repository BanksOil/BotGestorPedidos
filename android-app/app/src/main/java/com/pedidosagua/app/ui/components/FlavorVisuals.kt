package com.pedidosagua.app.ui.components

import android.graphics.Color.parseColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

data class FlavorVisualStyle(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val contentColor: Color
)

@Composable
fun FlavorAvatar(
    flavorName: String,
    colorHex: String? = null,
    seasonal: Boolean = false,
    modifier: Modifier = Modifier,
    size: Int = 44
) {
    val style = rememberFlavorVisualStyle(flavorName, colorHex, seasonal)

    Box(modifier = modifier.size(size.dp)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(style.backgroundTop, style.backgroundBottom)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = style.contentColor,
                    modifier = Modifier.size((size * 0.46f).dp)
                )
            }
        }
    }
}

@Composable
fun FlavorSeasonBadge(
    colorHex: String? = null,
    seasonal: Boolean = false,
    modifier: Modifier = Modifier
) {
    // La logica visual de temporada fue deshabilitada.
}

fun rememberFlavorVisualStyle(
    flavorName: String,
    colorHex: String? = null,
    seasonal: Boolean = false
): FlavorVisualStyle {
    val overrideColor = colorHex.toComposeColorOrNull()
    if (overrideColor != null) {
        return FlavorVisualStyle(
            backgroundTop = lerp(overrideColor, Color.White, 0.42f),
            backgroundBottom = lerp(overrideColor, Color.Black, 0.10f),
            contentColor = if (overrideColor.luminance() > 0.58f) Color(0xFF1A1A1A) else Color.White
        )
    }

    val fallbackColor = Color(0xFF0F66F4)
    return FlavorVisualStyle(
        backgroundTop = lerp(fallbackColor, Color.White, 0.42f),
        backgroundBottom = lerp(fallbackColor, Color.Black, 0.10f),
        contentColor = Color.White
    )
}

private fun String?.toComposeColorOrNull(): Color? {
    if (this.isNullOrBlank()) return null
    return runCatching { Color(parseColor(this)) }.getOrNull()
}
