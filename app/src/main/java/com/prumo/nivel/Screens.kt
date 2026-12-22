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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs

@Composable
private fun SoundToggles(vm: LevelViewModel, s: Settings) {
    IconToggle(
        if (s.sound) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
        s.sound, "Som",
    ) { vm.update { it.copy(sound = !it.sound) } }
    IconToggle(Icons.Rounded.Vibration, s.vibrate, "Vibração") { vm.update { it.copy(vibrate = !it.vibrate) } }
}

@Composable
private fun StandardDock(vm: LevelViewModel, locked: Boolean, zeroed: Boolean, onSave: () -> Unit) {
    Dock {
        DockButton(Icons.Rounded.RestartAlt, if (zeroed) "Desfazer" else "Zerar", vm::toggleZero, active = zeroed)
        DockButton(if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, if (locked) "Liberar" else "Travar", vm::toggleLock, active = locked)
        DockButton(Icons.Rounded.Save, "Salvar", onSave, primary = true)
    }
}

@Composable
fun LevelScreen(
    vm: LevelViewModel, tilt: Tilt, s: Settings, locked: Boolean, zeroed: Boolean, landscape: Boolean,
    onSave: (String) -> Unit,
) {
    val ex = LocalExtra.current
    val ink = MaterialTheme.colorScheme.onBackground
    val leveled = tilt.angle < 0.3f
    var cal by remember { mutableIntStateOf(0) }
    var calError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val bias by vm.calibration.collectAsStateWithLifecycle()
    val round = when (s.style) {
        Style.AUTO -> tilt.mode == Mode.FLAT
        Style.BAR -> false
        Style.ROUND -> true
    }
    Frame(
        landscape = landscape,
        title = "Nível",
        toggles = {
            IconToggle(Icons.Rounded.Tune, false, "Calibrar") { calError = null; cal = 1 }
            SoundToggles(vm, s)
        },
        info = {
            Reading(tilt.angle, s.unit, if (leveled) ex.ok else ink)
            StatusPill(
                when {
                    locked -> "Leitura travada"
                    leveled -> "Nivelado"
                    else -> "Fora de nível"
                },
                leveled,
            )
            Text(
                if (tilt.mode == Mode.FLAT) "Deitado   X ${sgn(tilt.x)}°   Y ${sgn(tilt.y)}°"
                else "De pé   Lateral ${sgn(tilt.x)}°   Parede ${sgn(tilt.z)}°",
                color = ink.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            )
            Pills(Style.entries, s.style, { it.label }, { st -> vm.update { it.copy(style = st) } })
        },
        dock = { StandardDock(vm, locked, zeroed) { onSave(angleText(tilt.angle, s.unit)) } },
        main = { if (round) RoundVial(tilt.bx, tilt.by, leveled) else BarVial(tilt.bx, leveled) },
    )

    if (cal > 0) {
        AlertDialog(
            onDismissRequest = { if (!busy) cal = 0 },
            title = { Text("Calibrar sensor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        when {
                            busy -> "Medindo… mantenha o celular bem parado."
                            cal == 1 -> "Passo 1 de 2. Deite o celular com a tela para CIMA numa superfície firme e plana, como uma mesa. Não precisa estar perfeitamente nivelada. Toque em Medir e não encoste nele por 2 segundos."
                            cal == 2 -> "Passo 2 de 2. Gire o celular 180° sobre a mesa, como um ponteiro de relógio, sem tirá-lo do lugar e mantendo a tela para CIMA. Toque em Medir."
                            else -> "Pronto. Desvio do sensor corrigido: X %.2f°, Y %.2f°. Fica salvo no aparelho."
                                .format(Math.toDegrees(Math.asin(bias.first.toDouble())), Math.toDegrees(Math.asin(bias.second.toDouble())))
                        },
                    )
                    calError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (cal == 1 && !busy) TextButton({ vm.calReset(); cal = 0 }) { Text("Restaurar padrão de fábrica") }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        if (cal == 3) {
                            cal = 0
                        } else {
                            scope.launch {
                                busy = true
                                val err = vm.calMeasure(cal)
                                busy = false
                                calError = err
                                if (err == null) cal += 1
                            }
                        }
                    },
                ) { Text(if (busy) "Medindo…" else if (cal == 3) "Ok" else "Medir") }
            },
            dismissButton = { if (cal < 3 && !busy) TextButton({ cal = 0 }) { Text("Cancelar") } },
        )
    }
}

@Composable
fun AngleScreen(
    vm: LevelViewModel, tilt: Tilt, s: Settings, locked: Boolean, zeroed: Boolean, landscape: Boolean,
    onSave: (String) -> Unit,
) {
    val ex = LocalExtra.current
    val ink = MaterialTheme.colorScheme.onBackground
    val target = s.target
    val onTarget = target != null && abs(tilt.angle - target) < 0.3f
    Frame(
        landscape = landscape,
        title = "Ângulo",
        toggles = { SoundToggles(vm, s) },
        info = {
            Reading(tilt.angle, s.unit, if (onTarget) ex.ok else ink)
            Pills(AngleUnit.entries, s.unit, { it.label }, { u -> vm.update { it.copy(unit = u) } })
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Ângulo alvo", style = MaterialTheme.typography.titleMedium)
                    if (target != null) {
                        Text(
                            if (onTarget) "No ângulo alvo" else "Faltam %.1f°".format(abs(tilt.angle - target)),
                            color = if (onTarget) ex.ok else ink.copy(alpha = 0.65f),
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
        },
        dock = { StandardDock(vm, locked, zeroed) { onSave(angleText(tilt.angle, s.unit)) } },
        main = { AngleDial(tilt.bx, target, onTarget) },
    )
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
            Text("Nível pela câmera", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Aponte para quadros, cortinas ou muros e alinhe a linha laranja com a linha branca. A câmera só mostra a imagem; nada é gravado.",
                modifier = Modifier.padding(vertical = 16.dp),
            )
            Button({ launcher.launch(Manifest.permission.CAMERA) }) { Text("Permitir câmera") }
        }
        return
    }
    val camera = remember { ProcessCameraProvider.getInstance(ctx) }
    val preview = remember { Preview.Builder().build() }
    var closed by remember { mutableStateOf(false) }
    // Desliga a câmera ao sair da aba.
    DisposableEffect(Unit) {
        closed = false
        onDispose {
            closed = true
            camera.addListener({ runCatching { camera.get().unbind(preview) } }, ContextCompat.getMainExecutor(ctx))
        }
    }
    val standing = tilt.mode == Mode.EDGE
    val ok = LocalExtra.current.ok
    val accent = MaterialTheme.colorScheme.primary
    val roll = if (tilt.mode == Mode.EDGE) tilt.x else 0f
    val aligned = standing && abs(roll) < 0.5f
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                PreviewView(c).also { pv ->
                    camera.addListener({
                        runCatching {
                            if (closed) return@runCatching
                            val provider = camera.get()
                            preview.surfaceProvider = pv.surfaceProvider
                            provider.unbindAll()
                            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                        }
                    }, ContextCompat.getMainExecutor(c))
                }
            },
        )
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2
            val a = Offset(size.width * 0.08f, y)
            val b = Offset(size.width * 0.92f, y)
            drawLine(Color.White.copy(alpha = 0.85f), a, b, 3.dp.toPx())
            rotate(degrees = roll, pivot = center) {
                drawLine(if (aligned) ok else accent, a, b, 4.dp.toPx())
            }
        }
        Text(
            if (standing) "${sgn(roll)}°" else "Coloque o celular de pé",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.TopStart).padding(24.dp),
        )
    }
}

@Composable
fun RulerScreen(vm: LevelViewModel, s: Settings, landscape: Boolean) {
    val dm = LocalContext.current.resources.displayMetrics
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = MaterialTheme.colorScheme.primary
    val dpi = if (landscape) dm.xdpi else dm.ydpi
    val pxPerMm = dpi / 25.4f * s.calib
    val pxPerIn = dpi * s.calib
    val label = TextStyle(color = ink, fontSize = 14.sp)

    val ruler: @Composable (Modifier) -> Unit = { mod ->
        Canvas(mod) {
            val along = if (landscape) size.width else size.height
            fun pt(pos: Float, across: Float) = if (landscape) Offset(pos, across) else Offset(across, pos)
            fun tick(pos: Float, len: Float, strong: Boolean, text: String?) {
                drawLine(ink, pt(pos, 0f), pt(pos, len), if (strong) 2.dp.toPx() else 1.dp.toPx())
                if (text != null) {
                    val at = if (landscape) pt(pos + 4.dp.toPx(), len + 2.dp.toPx()) else pt(pos - 10.dp.toPx(), len + 6.dp.toPx())
                    drawText(measurer, text, at, label)
                }
            }
            if (!s.inch) {
                for (mm in 0..(along / pxPerMm).toInt()) {
                    val len = when { mm % 10 == 0 -> 44.dp.toPx(); mm % 5 == 0 -> 30.dp.toPx(); else -> 18.dp.toPx() }
                    tick(mm * pxPerMm, len, mm % 10 == 0, if (mm % 10 == 0 && mm > 0) "${mm / 10}" else null)
                }
                val card = 85.6f * pxPerMm
                drawLine(accent, pt(card, 0f), pt(card, 64.dp.toPx()), 3.dp.toPx())
            } else {
                val step = pxPerIn / 16f
                for (i in 0..(along / step).toInt()) {
                    val len = when { i % 16 == 0 -> 44.dp.toPx(); i % 8 == 0 -> 36.dp.toPx(); i % 4 == 0 -> 28.dp.toPx(); i % 2 == 0 -> 22.dp.toPx(); else -> 14.dp.toPx() }
                    tick(i * step, len, i % 16 == 0, if (i % 16 == 0 && i > 0) "${i / 16}" else null)
                }
            }
        }
    }
    val controls: @Composable (Modifier) -> Unit = { mod ->
        Column(mod, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Régua", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Pills(listOf(false, true), s.inch, { if (it) "pol" else "cm" }, { v -> vm.update { it.copy(inch = v) } })
            Text(
                if (!s.inch) "Para calibrar, encoste um cartão de banco (8,56 cm) no início da régua e ajuste até a borda tocar a marca laranja."
                else "Se as medidas não baterem com uma régua real, ajuste a calibração.",
                color = ink.copy(alpha = 0.75f),
            )
            Slider(s.calib, { v -> vm.update { it.copy(calib = v) } }, valueRange = 0.85f..1.15f)
            Text("Calibração %.0f%%".format(s.calib * 100), style = MaterialTheme.typography.labelLarge)
        }
    }
    if (landscape) {
        Column(Modifier.fillMaxSize()) {
            ruler(Modifier.fillMaxWidth().height(110.dp))
            controls(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp))
        }
    } else {
        Row(Modifier.fillMaxSize()) {
            ruler(Modifier.width(120.dp).fillMaxHeight())
            controls(Modifier.fillMaxSize().padding(end = 24.dp, top = 12.dp, bottom = 12.dp))
        }
    }
}

@Composable
fun HistoryScreen(vm: LevelViewModel, entries: List<Entry>) {
    val ctx = LocalContext.current
    var toDelete by remember { mutableStateOf<Entry?>(null) }
    toDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Excluir medida?") },
            text = { Text("${e.name}: ${e.value}") },
            confirmButton = { TextButton({ vm.removeEntry(e.id); toDelete = null }) { Text("Excluir") } },
            dismissButton = { TextButton({ toDelete = null }) { Text("Cancelar") } },
        )
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        TitleRow("Histórico")
        if (entries.isEmpty()) {
            Text(
                "Nenhuma medida salva. Nas abas Nível ou Ângulo, toque em Salvar para guardar uma leitura.",
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyColumn(Modifier.padding(top = 8.dp)) {
                items(entries, key = { it.id }) { e ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        overlineContent = { Text(e.value, style = MaterialTheme.typography.titleLarge) },
                        headlineContent = { Text(e.name) },
                        supportingContent = {
                            Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(e.time)))
                        },
                        trailingContent = {
                            Row {
                                IconButton({ share(ctx, "${e.name}: ${e.value}") }) { Icon(Icons.Rounded.Share, "Compartilhar") }
                                IconButton({ toDelete = e }) { Icon(Icons.Rounded.Delete, "Excluir") }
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
