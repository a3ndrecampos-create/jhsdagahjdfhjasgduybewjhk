package com.prumo.nivel

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Cores próprias do instrumento: líquido do tubo, contorno e "nivelado". */
data class Extra(val ok: Color, val vial: Color, val edge: Color)

private val LightExtra = Extra(Color(0xFF1F9D55), Color(0xFFCDE66B), Color(0xFF1B2730))
private val DarkExtra = Extra(Color(0xFF4CCB84), Color(0xFFB4D14C), Color(0xFF0F1417))
val LocalExtra = staticCompositionLocalOf { LightExtra }

private val Light = lightColorScheme(
    primary = Color(0xFFD9530D),
    onPrimary = Color.White,
    background = Color(0xFFECEFF0),
    onBackground = Color(0xFF1B2730),
    surface = Color(0xFFF7F8F8),
    onSurface = Color(0xFF1B2730),
    surfaceContainer = Color(0xFFE0E5E7),
    secondaryContainer = Color(0xFFCBD3D7),
    onSecondaryContainer = Color(0xFF1B2730),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF8A3D),
    onPrimary = Color(0xFF1B1209),
    background = Color(0xFF12171B),
    onBackground = Color(0xFFE8ECEE),
    surface = Color(0xFF1B2227),
    onSurface = Color(0xFFE8ECEE),
    surfaceContainer = Color(0xFF1B2227),
    secondaryContainer = Color(0xFF2C363D),
    onSecondaryContainer = Color(0xFFE8ECEE),
)

@Composable
fun PrumoTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalExtra provides if (dark) DarkExtra else LightExtra) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
    }
}
