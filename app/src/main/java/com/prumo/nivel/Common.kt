package com.prumo.nivel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ───────────────────────── Estrutura adaptativa (em pé / deitado) ─────────────────────────

@Composable
fun Frame(
    landscape: Boolean,
    title: String,
    toggles: @Composable () -> Unit,
    info: @Composable ColumnScope.() -> Unit,
    dock: @Composable () -> Unit,
    main: @Composable BoxScope.() -> Unit,
) {
    if (landscape) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(Modifier.weight(0.42f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TitleRow(title, toggles)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = info,
                )
                dock()
            }
            Panel(Modifier.weight(0.58f).fillMaxHeight(), main)
        }
    } else {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TitleRow(title, toggles)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = info)
            Panel(Modifier.weight(1f).fillMaxWidth(), main)
            dock()
        }
    }
}

/** "Janela" do instrumento: dá base e contraste ao tubo. */
@Composable
private fun Panel(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun TitleRow(title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { trailing() }
    }
}

// ───────────────────────── Componentes ─────────────────────────

@Composable
fun Reading(deg: Float, unit: AngleUnit, color: Color) {
    val (num, suffix) = angleParts(deg, unit)
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            num,
            color = color,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 84.sp,
                fontWeight = FontWeight.ExtraLight,
                fontFeatureSettings = "tnum",
                letterSpacing = (-2).sp,
            ),
        )
        Text(
            suffix,
            color = color.copy(alpha = 0.8f),
            modifier = Modifier.padding(start = 6.dp, bottom = 16.dp),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

@Composable
fun StatusPill(text: String, good: Boolean) {
    val c = if (good) LocalExtra.current.ok else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
    Text(
        text,
        color = c,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

@Composable
fun <T> Pills(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(cs.surfaceContainer).padding(4.dp)) {
        options.forEach { o ->
            val sel = o == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50))
                    .background(if (sel) cs.primary else Color.Transparent)
                    .clickable { onSelect(o) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(o),
                    color = if (sel) cs.onPrimary else cs.onBackground.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun IconToggle(icon: ImageVector, on: Boolean, description: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .background(if (on) cs.primary.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (on) cs.primary else cs.onBackground.copy(alpha = 0.4f))
    }
}

@Composable
fun DockButton(icon: ImageVector, label: String, onClick: () -> Unit, active: Boolean = false, primary: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val bg = when {
        primary -> cs.primary
        active -> cs.secondaryContainer
        else -> cs.surfaceContainer
    }
    val fg = if (primary) cs.onPrimary else cs.onBackground
    Column(Modifier.clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = fg)
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
    }
}

@Composable
fun Dock(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, content = content)
}

// ───────────────────────── Instrumentos ─────────────────────────

/** Tubo horizontal de vidro com moldura metálica, como um nível de pedreiro. */
@Composable
fun BarVial(devRaw: Float, leveled: Boolean, modifier: Modifier = Modifier) {
    val ex = LocalExtra.current
    val dev by animateFloatAsState(devRaw, spring(0.8f, 300f), label = "bar")
    Canvas(modifier.fillMaxWidth().height(132.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            Brush.verticalGradient(listOf(ex.bezelHi, ex.bezelLo, ex.bezelHi)),
            Offset.Zero, size, CornerRadius(h / 2, h / 2),
        )
        val ins = 8.dp.toPx()
        val iw = w - 2 * ins
        val ih = h - 2 * ins
        val ir = ih / 2
        drawRoundRect(
            Brush.verticalGradient(listOf(ex.vialHi, ex.vial, ex.vialLo), startY = ins, endY = ins + ih),
            Offset(ins, ins), Size(iw, ih), CornerRadius(ir, ir),
        )
        drawRoundRect(
            Color.White.copy(alpha = 0.30f),
            Offset(ins + ir, ins + ih * 0.10f), Size(iw - ir * 2, ih * 0.16f), CornerRadius(ih * 0.08f, ih * 0.08f),
        )
        val cx = w / 2
        val travel = iw / 2 - ir * 1.1f
        for (d in -6..6) {
            if (d == 0) continue
            val x = cx + d / 8f * travel
            drawLine(ex.edge.copy(alpha = 0.28f), Offset(x, ins + ih * 0.80f), Offset(x, ins + ih * 0.92f), 1.5.dp.toPx())
        }
        val mark = if (leveled) ex.ok else ex.edge
        val gap = ih * 0.95f
        for (s in listOf(-1f, 1f)) {
            drawLine(mark, Offset(cx + s * gap / 2, ins + ih * 0.12f), Offset(cx + s * gap / 2, ins + ih * 0.88f), 3.dp.toPx())
        }
        val bx = cx + (dev / 8f).coerceIn(-1f, 1f) * travel
        val bs = Size(gap * 0.96f, ih * 0.62f)
        val tl = Offset(bx - bs.width / 2, h / 2 - bs.height / 2)
        drawOval(
            Brush.radialGradient(
                listOf(Color.White.copy(0.95f), Color.White.copy(0.5f), Color.White.copy(0.2f)),
                center = Offset(bx - bs.width * 0.15f, h / 2 - bs.height * 0.2f),
                radius = bs.width * 0.7f,
            ),
            tl, bs,
        )
        drawOval(mark.copy(alpha = 0.9f), tl, bs, style = Stroke(2.5.dp.toPx()))
    }
}

/** Tubo circular para mesas, pisos e bancadas; também mostra a prumada quando o celular está de pé. */
@Composable
fun RoundVial(bxRaw: Float, byRaw: Float, leveled: Boolean, modifier: Modifier = Modifier) {
    val ex = LocalExtra.current
    val px by animateFloatAsState(bxRaw, spring(0.8f, 300f), label = "rx")
    val py by animateFloatAsState(byRaw, spring(0.8f, 300f), label = "ry")
    Canvas(modifier.fillMaxSize().padding(8.dp)) {
        val c = center
        val r = size.minDimension / 2
        drawCircle(
            Brush.linearGradient(listOf(ex.bezelHi, ex.bezelLo), start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r)),
            r, c,
        )
        val ri = r - 10.dp.toPx()
        drawCircle(Brush.radialGradient(listOf(ex.vialHi, ex.vial, ex.vialLo), center = c, radius = ri), ri, c)
        val mark = if (leveled) ex.ok else ex.edge
        drawCircle(ex.edge.copy(alpha = 0.18f), ri * 0.5f, c, style = Stroke(1.5.dp.toPx()))
        drawLine(ex.edge.copy(alpha = 0.3f), Offset(c.x - ri, c.y), Offset(c.x + ri, c.y), 1.dp.toPx())
        drawLine(ex.edge.copy(alpha = 0.3f), Offset(c.x, c.y - ri), Offset(c.x, c.y + ri), 1.dp.toPx())
        drawCircle(mark, ri * 0.19f, c, style = Stroke(2.5.dp.toPx()))
        var v = Offset(px / 8f, -py / 8f)
        if (v.getDistance() > 1f) v = v / v.getDistance()
        val br = ri * 0.19f
        val p = c + v * (ri - br * 1.3f)
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White.copy(0.95f), Color.White.copy(0.5f), Color.White.copy(0.2f)),
                center = Offset(p.x - br * 0.3f, p.y - br * 0.3f), radius = br * 1.4f,
            ),
            br, p,
        )
        drawCircle(mark.copy(alpha = 0.9f), br, p, style = Stroke(2.5.dp.toPx()))
    }
}

/** Transferidor com marcas a cada 5°, braço medido e braço alvo tracejado. */
@Composable
fun AngleDial(degRaw: Float, target: Float?, leveled: Boolean, modifier: Modifier = Modifier) {
    val ex = LocalExtra.current
    val deg by animateFloatAsState(degRaw, spring(0.85f, 350f), label = "dial")
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxSize()) {
        val len = min(size.width * 0.84f, size.height * 0.46f).coerceAtLeast(10f)
        val p = Offset((size.width - len) / 2, size.height / 2)
        fun at(r: Float, a: Float) = Offset(p.x + r * cos(Math.toRadians(a.toDouble())).toFloat(), p.y - r * sin(Math.toRadians(a.toDouble())).toFloat())
        for (a in -90..90 step 5) {
            val major = a % 15 == 0
            drawLine(ink.copy(alpha = if (major) 0.5f else 0.25f), at(len - (if (major) 14.dp else 7.dp).toPx(), a.toFloat()), at(len, a.toFloat()), 1.5.dp.toPx())
        }
        drawLine(ink.copy(alpha = 0.35f), p, Offset(p.x + len, p.y), 2.dp.toPx())
        val rr = len * 0.3f
        drawArc(
            accent.copy(alpha = 0.35f), 0f, -deg, false,
            Offset(p.x - rr, p.y - rr), Size(rr * 2, rr * 2), style = Stroke(6.dp.toPx()),
        )
        if (target != null) {
            drawLine(accent, p, at(len, target), 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f)))
        }
        val c = if (leveled) ex.ok else ink
        drawLine(c, p, at(len * 0.94f, deg), 6.dp.toPx())
        drawCircle(c, 9.dp.toPx(), p)
    }
}
