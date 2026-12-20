package com.prumo.nivel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun Reading(deg: Float, unit: AngleUnit, color: Color) {
    val (num, suffix) = angleParts(deg, unit)
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            num,
            color = color,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 80.sp,
                fontWeight = FontWeight.Light,
                fontFeatureSettings = "tnum",
            ),
        )
        Text(
            suffix,
            color = color,
            modifier = Modifier.padding(start = 6.dp, bottom = 14.dp),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

@Composable
fun ActionRow(
    zeroed: Boolean,
    locked: Boolean,
    onZero: () -> Unit,
    onLock: () -> Unit,
    onSave: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onZero, Modifier.weight(1f)) { Text(if (zeroed) "Desfazer zero" else "Zerar", maxLines = 1) }
        FilledTonalButton(onLock, Modifier.weight(1f)) { Text(if (locked) "Liberar" else "Travar", maxLines = 1) }
        Button(onSave, Modifier.weight(1f)) { Text("Salvar", maxLines = 1) }
    }
}

/** Tubo horizontal, como o nível de pedreiro. */
@Composable
fun BarVial(dev: Float, leveled: Boolean, modifier: Modifier = Modifier) {
    val ex = LocalExtra.current
    Canvas(modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        val h = 120.dp.toPx()
        val top = (size.height - h) / 2
        val r = h / 2
        drawRoundRect(ex.vial, Offset(0f, top), Size(size.width, h), CornerRadius(r, r))
        drawRoundRect(ex.edge, Offset(0f, top), Size(size.width, h), CornerRadius(r, r), style = Stroke(4.dp.toPx()))
        val cx = size.width / 2
        val gap = h * 0.95f
        for (s in listOf(-1f, 1f)) {
            drawLine(ex.edge, Offset(cx + s * gap / 2, top + h * 0.16f), Offset(cx + s * gap / 2, top + h * 0.84f), 3.dp.toPx())
        }
        val travel = size.width / 2 - r * 1.25f
        val bx = cx + (dev / 8f).coerceIn(-1f, 1f) * travel
        val bh = h * 0.34f
        val tl = Offset(bx - bh * 1.7f, top + h / 2 - bh)
        drawOval(Color.White.copy(alpha = 0.6f), tl, Size(bh * 3.4f, bh * 2f))
        drawOval(if (leveled) ex.ok else ex.edge, tl, Size(bh * 3.4f, bh * 2f), style = Stroke(3.dp.toPx()))
    }
}

/** Tubo circular para mesas, pisos e bancadas. */
@Composable
fun RoundVial(bx: Float, by: Float, leveled: Boolean, modifier: Modifier = Modifier) {
    val ex = LocalExtra.current
    Canvas(modifier.fillMaxSize().padding(8.dp)) {
        val c = center
        val r = size.minDimension / 2
        drawCircle(ex.vial, r)
        drawCircle(ex.edge, r - 2.dp.toPx(), style = Stroke(4.dp.toPx()))
        drawLine(ex.edge.copy(alpha = 0.35f), Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.dp.toPx())
        drawLine(ex.edge.copy(alpha = 0.35f), Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.dp.toPx())
        drawCircle(ex.edge, r * 0.17f, style = Stroke(2.dp.toPx()))
        var v = Offset(bx / 8f, -by / 8f)
        if (v.getDistance() > 1f) v = v / v.getDistance()
        val br = r * 0.2f
        val p = c + v * (r - br * 1.4f)
        drawCircle(Color.White.copy(alpha = 0.6f), br, p)
        drawCircle(if (leveled) ex.ok else ex.edge, br, p, style = Stroke(3.dp.toPx()))
    }
}

/** Transferidor: linha base, braço medido e braço alvo tracejado. */
@Composable
fun AngleDial(deg: Float, target: Float?, leveled: Boolean, modifier: Modifier = Modifier) {
    val ex = LocalExtra.current
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxSize()) {
        val p = Offset(size.width * 0.08f, size.height / 2)
        val len = min(size.width * 0.84f, size.height * 0.46f).coerceAtLeast(10f)
        drawLine(ink.copy(alpha = 0.35f), p, Offset(p.x + len, p.y), 2.dp.toPx())
        val a = Math.toRadians(deg.toDouble())
        val end = Offset(p.x + len * cos(a).toFloat(), p.y - len * sin(a).toFloat())
        val rr = len * 0.28f
        drawArc(
            color = accent.copy(alpha = 0.35f), startAngle = 0f, sweepAngle = -deg, useCenter = false,
            topLeft = Offset(p.x - rr, p.y - rr), size = Size(rr * 2, rr * 2), style = Stroke(6.dp.toPx()),
        )
        if (target != null) {
            val t = Math.toRadians(target.toDouble())
            drawLine(
                accent, p, Offset(p.x + len * cos(t).toFloat(), p.y - len * sin(t).toFloat()), 3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f)),
            )
        }
        drawLine(if (leveled) ex.ok else ink, p, end, 6.dp.toPx())
        drawCircle(if (leveled) ex.ok else ink, 8.dp.toPx(), p)
    }
}
