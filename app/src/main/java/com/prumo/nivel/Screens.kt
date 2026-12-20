package com.prumo.nivel

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

@Composable
private fun Header(title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        trailing()
    }
}

@Composable
fun LevelScreen(
    vm: LevelViewModel, tilt: Tilt, s: Settings, locked: Boolean, zeroed: Boolean, onSave: (String) -> Unit,
) {
    val ex = LocalExtra.current
    val ink = MaterialTheme.colorScheme.onBackground
    val leveled = tilt.angle < 0.3f
    val round = when (s.style) {
        Style.AUTO -> tilt.mode == Mode.FLAT
        Style.BAR -> false
        Style.ROUND -> true
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header("Nível") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(s.sound, { vm.update { it.copy(sound = !it.sound) } }, { Text("Som") })
                FilterChip(s.vibrate, { vm.update { it.copy(vibrate = !it.vibrate) } }, { Text("Vibração") })
            }
        }
        Column {
            Reading(tilt.angle, s.unit, if (leveled) ex.ok else ink)
            Text(
                when {
                    leveled -> "Nivelado"
                    locked -> "Leitura travada"
                    else -> "Ajuste até chegar a zero"
                },
                color = if (leveled) ex.ok else ink.copy(alpha = 0.7f),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (round) RoundVial(tilt.bx, tilt.by, leveled) else BarVial(tilt.bx, leveled)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            Style.entries.forEachIndexed { i, st ->
                SegmentedButton(
                    selected = s.style == st,
                    onClick = { vm.update { it.copy(style = st) } },
                    shape = SegmentedButtonDefaults.itemShape(i, Style.entries.size),
                ) { Text(st.label) }
            }
        }
        ActionRow(zeroed, locked, vm::toggleZero, vm::toggleLock) { onSave(angleText(tilt.angle, s.unit)) }
    }
}

@Composable
fun AngleScreen(
    vm: LevelViewModel, tilt: Tilt, s: Settings, locked: Boolean, zeroed: Boolean, onSave: (String) -> Unit,
) {
    val ex = LocalExtra.current
    val ink = MaterialTheme.colorScheme.onBackground
    val target = s.target
    val onTarget = target != null && abs(tilt.angle - target) < 0.3f
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header("Ângulo e inclinação")
        Reading(tilt.angle, s.unit, if (onTarget) ex.ok else ink)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            AngleUnit.entries.forEachIndexed { i, u ->
                SegmentedButton(
                    selected = s.unit == u,
                    onClick = { vm.update { it.copy(unit = u) } },
                    shape = SegmentedButtonDefaults.itemShape(i, AngleUnit.entries.size),
                ) { Text(u.label, maxLines = 1) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { AngleDial(tilt.bx, target, onTarget) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Ângulo alvo", style = MaterialTheme.typography.titleMedium)
                if (target != null) {
                    Text(
                        if (onTarget) "No ângulo alvo" else "Faltam %.1f°".format(abs(tilt.angle - target)),
                        color = if (onTarget) ex.ok else ink.copy(alpha = 0.7f),
                    )
                }
            }
            Switch(target != null, { on -> vm.update { it.copy(target = if (on) 45f else null) } })
        }
        if (target != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                for (d in listOf(-5f, -1f)) TextButton({ vm.update { it.copy(target = (target + d).coerceIn(0f, 90f)) } }) { Text("%.0f".format(d)) }
                Text("%.0f°".format(target), style = MaterialTheme.typography.headlineSmall)
                for (d in listOf(1f, 5f)) TextButton({ vm.update { it.copy(target = (target + d).coerceIn(0f, 90f)) } }) { Text("+%.0f".format(d)) }
            }
        }
        ActionRow(zeroed, locked, vm::toggleZero, vm::toggleLock) { onSave(angleText(tilt.angle, s.unit)) }
    }
}

@Composable
fun CameraScreen(tilt: Tilt) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    if (!granted) {
        Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center) {
            Text("Nível pela câmera", style = MaterialTheme.typography.titleLarge)
            Text(
                "Aponte para quadros, cortinas ou muros e alinhe a linha branca com a linha laranja. A câmera só é usada para mostrar a imagem.",
                modifier = Modifier.padding(vertical = 16.dp),
            )
            Button({ launcher.launch(Manifest.permission.CAMERA) }) { Text("Permitir câmera") }
        }
        return
    }
    val ok = LocalExtra.current.ok
    val accent = MaterialTheme.colorScheme.primary
    val aligned = abs(tilt.dev) < 0.5f
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                PreviewView(c).also { pv ->
                    val future = ProcessCameraProvider.getInstance(c)
                    future.addListener({
                        val provider = future.get()
                        val preview = Preview.Builder().build().also { it.surfaceProvider = pv.surfaceProvider }
                        provider.unbindAll()
                        provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                    }, ContextCompat.getMainExecutor(c))
                }
            },
        )
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2
            val a = Offset(size.width * 0.08f, y)
            val b = Offset(size.width * 0.92f, y)
            drawLine(Color.White.copy(alpha = 0.85f), a, b, 3.dp.toPx())
            rotate(degrees = -tilt.dev, pivot = center) {
                drawLine(if (aligned) ok else accent, a, b, 4.dp.toPx())
            }
        }
        Text(
            "%.1f°".format(tilt.dev),
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.TopStart).padding(24.dp),
        )
    }
}

@Composable
fun RulerScreen(vm: LevelViewModel, s: Settings) {
    val dm = LocalContext.current.resources.displayMetrics
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    val pxPerMm = dm.ydpi / 25.4f * s.calib
    val pxPerIn = dm.ydpi * s.calib
    val label = TextStyle(color = ink, fontSize = 14.sp)
    Row(Modifier.fillMaxSize()) {
        Canvas(Modifier.width(120.dp).fillMaxHeight()) {
            if (!s.inch) {
                for (mm in 0..(size.height / pxPerMm).toInt()) {
                    val y = mm * pxPerMm
                    val len = when { mm % 10 == 0 -> 44.dp.toPx(); mm % 5 == 0 -> 30.dp.toPx(); else -> 18.dp.toPx() }
                    drawLine(ink, Offset(0f, y), Offset(len, y), if (mm % 10 == 0) 2.dp.toPx() else 1.dp.toPx())
                    if (mm % 10 == 0 && mm > 0) drawText(measurer, "${mm / 10}", Offset(len + 6.dp.toPx(), y - 10.dp.toPx()), label)
                }
                val card = 85.6f * pxPerMm
                drawLine(accent, Offset(0f, card), Offset(size.width, card), 3.dp.toPx())
            } else {
                for (i in 0..(size.height / (pxPerIn / 16f)).toInt()) {
                    val y = i * pxPerIn / 16f
                    val len = when { i % 16 == 0 -> 44.dp.toPx(); i % 8 == 0 -> 36.dp.toPx(); i % 4 == 0 -> 28.dp.toPx(); i % 2 == 0 -> 22.dp.toPx(); else -> 14.dp.toPx() }
                    drawLine(ink, Offset(0f, y), Offset(len, y), if (i % 16 == 0) 2.dp.toPx() else 1.dp.toPx())
                    if (i % 16 == 0 && i > 0) drawText(measurer, "${i / 16}", Offset(len + 6.dp.toPx(), y - 10.dp.toPx()), label)
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(end = 24.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Header("Régua")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("cm", "pol").forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = (i == 1) == s.inch,
                        onClick = { vm.update { it.copy(inch = i == 1) } },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(t) }
                }
            }
            if (!s.inch) {
                Text("Para calibrar, encoste um cartão de banco (8,56 cm) na régua e ajuste até a borda tocar a linha laranja.")
            } else {
                Text("Ajuste a calibração se as medidas não baterem com uma régua real.")
            }
            Slider(s.calib, { v -> vm.update { it.copy(calib = v) } }, valueRange = 0.85f..1.15f)
            Text("Calibração: %.0f%%".format(s.calib * 100), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun HistoryScreen(vm: LevelViewModel, entries: List<Entry>) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Header("Histórico")
        if (entries.isEmpty()) {
            Text(
                "Nenhuma medida salva. Na aba Nível ou Ângulo, toque em Salvar para guardar uma leitura.",
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyColumn(Modifier.padding(top = 8.dp)) {
                items(entries, key = { it.id }) { e ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text(e.name) },
                        supportingContent = {
                            Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(e.time)))
                        },
                        overlineContent = { Text(e.value, style = MaterialTheme.typography.titleLarge) },
                        trailingContent = {
                            Row {
                                IconButton({ share(ctx, "${e.name}: ${e.value}") }) { Icon(Icons.Rounded.Share, "Compartilhar") }
                                IconButton({ vm.removeEntry(e.id) }) { Icon(Icons.Rounded.Delete, "Excluir") }
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun share(ctx: Context, text: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    ctx.startActivity(Intent.createChooser(i, null))
}
