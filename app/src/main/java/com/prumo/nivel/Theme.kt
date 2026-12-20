package com.prumo.nivel

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Materiais do instrumento: líquido do tubo, moldura metálica e estado "nivelado". */
data class Extra(
    val ok: Color,
    val vialHi: Color, val vial: Color, val vialLo: Color,
    val edge: Color,
    val bezelHi: Color, val bezelLo: Color,
)

private val LightExtra = Extra(
    Color(0xFF1F9D55),
    Color(0xFFE4F58A), Color(0xFFCDE66B), Color(0xFFA9C93C),
    Color(0xFF1B2730),
    Color(0xFFF4F6F7), Color(0xFF8F9AA1),
)
private val DarkExtra = Extra(
    Color(0xFF4CCB84),
    Color(0xFFD2EB78), Color(0xFFB4D14C), Color(0xFF7F9A2B),
    Color(0xFF0F1417),
    Color(0xFFC9D1D6), Color(0xFF56626A),
)
val LocalExtra = staticCompositionLocalOf { LightExtra }

private val Light = lightColorScheme(
    primary = Color(0xFFD9530D),
    onPrimary = Color.White,
    background = Color(0xFFE9ECEE),
    onBackground = Color(0xFF1B2730),
    surface = Color(0xFFF4F6F7),
    onSurface = Color(0xFF1B2730),
    surfaceContainer = Color(0xFFDCE1E4),
    secondaryContainer = Color(0xFFC9D1D6),
    onSecondaryContainer = Color(0xFF1B2730),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF8A3D),
    onPrimary = Color(0xFF1B1209),
    background = Color(0xFF0F1418),
    onBackground = Color(0xFFE8ECEE),
    surface = Color(0xFF171E24),
    onSurface = Color(0xFFE8ECEE),
    surfaceContainer = Color(0xFF171E24),
    secondaryContainer = Color(0xFF2A343B),
    onSecondaryContainer = Color(0xFFE8ECEE),
)

@Composable
fun PrumoTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalExtra provides if (dark) DarkExtra else LightExtra) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
    }
}
