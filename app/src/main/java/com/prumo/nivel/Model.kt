package com.prumo.nivel

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.math.tan

private const val RAD2DEG = 57.29578f
private const val DEG2RAD = 0.017453292f

enum class Mode { FLAT, EDGE }
enum class Style(val label: String) { AUTO("Auto"), BAR("Barra"), ROUND("Superfície") }
enum class AngleUnit(val label: String) { DEG("°"), PCT("%"), MMM("mm/m"), ROOF("x:12") }

/**
 * Inclinação em graus, já nos eixos da TELA (x = direita, y = topo da tela, z = para fora da tela).
 * FLAT: celular deitado (x, y mostram para onde a bolha corre).
 * EDGE: celular de pé ou apoiado na lateral (x = giro lateral; z = quanto a superfície "deita" da vertical).
 */
data class Tilt(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val mode: Mode = Mode.FLAT,
) {
    val bx: Float get() = x
    val by: Float get() = if (mode == Mode.FLAT) y else z
    val angle: Float get() = if (mode == Mode.FLAT) hypot(x, y) else abs(x)
}

/** Posição de "zero" separada por modo (deitado / de pé). */
data class Zero(val fx: Float = 0f, val fy: Float = 0f, val ex: Float = 0f, val ez: Float = 0f)

data class Settings(
    val style: Style = Style.AUTO,
    val unit: AngleUnit = AngleUnit.DEG,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val target: Float? = null,
    val inch: Boolean = false,
    val calib: Float = 1f,
)

data class Entry(val id: Long, val name: String, val value: String, val time: Long)

/**
 * g = aceleração nos eixos do aparelho; rotation = Surface.ROTATION_* da tela.
 * Converte para os eixos da tela, assim tudo funciona em retrato, paisagem e invertido.
 */
fun computeTilt(g: FloatArray, rotation: Int, prev: Mode): Tilt {
    val sx: Float
    val sy: Float
    when (rotation) {
        android.view.Surface.ROTATION_90 -> { sx = -g[1]; sy = g[0] }
        android.view.Surface.ROTATION_180 -> { sx = -g[0]; sy = -g[1] }
        android.view.Surface.ROTATION_270 -> { sx = g[1]; sy = -g[0] }
        else -> { sx = g[0]; sy = g[1] }
    }
    val sz = g[2]
    val n = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.001f)
    val ratio = abs(sz) / n
    val flat = if (prev == Mode.FLAT) ratio > 0.65f else ratio > 0.8f
    return Tilt(
        x = asin((sx / n).coerceIn(-1f, 1f)) * RAD2DEG,
        y = asin((sy / n).coerceIn(-1f, 1f)) * RAD2DEG,
        z = asin((sz / n).coerceIn(-1f, 1f)) * RAD2DEG,
        mode = if (flat) Mode.FLAT else Mode.EDGE,
    )
}

fun angleParts(deg: Float, u: AngleUnit): Pair<String, String> {
    val t = tan(deg * DEG2RAD)
    return when (u) {
        AngleUnit.DEG -> "%.1f".format(deg) to "°"
        AngleUnit.PCT -> "%.1f".format(t * 100) to "%"
        AngleUnit.MMM -> "%.1f".format(t * 1000) to "mm/m"
        AngleUnit.ROOF -> "%.1f".format(t * 12) to ": 12"
    }
}

fun angleText(deg: Float, u: AngleUnit): String {
    val (n, s) = angleParts(deg, u)
    return if (u == AngleUnit.DEG || u == AngleUnit.PCT) "$n$s" else "$n $s"
}

/** Valor com sinal, sem "-0,0" piscando perto do zero. */
fun sgn(v: Float): String = if (abs(v) < 0.05f) "0.0" else "%+.1f".format(v)
