package com.prumo.nivel

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

private const val RAD2DEG = 57.29578f
private const val DEG2RAD = 0.017453292f

enum class Mode { FLAT, EDGE }
enum class Style(val label: String) { AUTO("Auto"), BAR("Barra"), ROUND("Superfície") }
enum class AngleUnit(val label: String) { DEG("°"), PCT("%"), MMM("mm/m"), ROOF("x:12") }

/** Inclinação em graus. FLAT = celular deitado; EDGE = celular de pé / apoiado na lateral. */
data class Tilt(
    val x: Float = 0f,
    val y: Float = 0f,
    val dev: Float = 0f,
    val mode: Mode = Mode.FLAT,
) {
    val bx: Float get() = if (mode == Mode.FLAT) x else dev
    val by: Float get() = if (mode == Mode.FLAT) y else 0f
    val angle: Float get() = if (mode == Mode.FLAT) hypot(x, y) else abs(dev)
}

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

fun computeTilt(g: FloatArray): Tilt {
    val ax = g[0]
    val ay = g[1]
    val az = g[2]
    val n = sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(0.001f)
    val flat = abs(az) / n > 0.75f
    val phi = atan2(ax, ay) * RAD2DEG
    val dev = phi - 90f * (phi / 90f).roundToInt()
    return Tilt(
        x = asin((ax / n).coerceIn(-1f, 1f)) * RAD2DEG,
        y = asin((ay / n).coerceIn(-1f, 1f)) * RAD2DEG,
        dev = dev,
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
