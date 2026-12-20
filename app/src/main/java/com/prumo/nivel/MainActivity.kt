package com.prumo.nivel

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PrumoTheme { PrumoApp() } }
    }
}

enum class Screen(val label: String, val icon: ImageVector) {
    LEVEL("Nível", Icons.Rounded.Straighten),
    ANGLE("Ângulo", Icons.Rounded.SquareFoot),
    CAMERA("Câmera", Icons.Rounded.CameraAlt),
    RULER("Régua", Icons.Rounded.Height),
    HISTORY("Histórico", Icons.Rounded.History),
}

@Composable
private fun NavItem(sc: Screen, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val c = if (selected) accent else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
    Column(
        modifier.clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(50))
                .background(if (selected) accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                .padding(horizontal = 18.dp, vertical = 4.dp),
        ) { Icon(sc.icon, sc.label, tint = c) }
        Text(sc.label, color = c, fontSize = 11.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun BottomNav(selected: Int, onSelect: (Int) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
        ) {
            Screen.entries.forEachIndexed { i, sc -> NavItem(sc, i == selected, { onSelect(i) }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun SideNav(selected: Int, onSelect: (Int) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier.fillMaxHeight().width(88.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)),
            verticalArrangement = Arrangement.Center,
        ) {
            Screen.entries.forEachIndexed { i, sc -> NavItem(sc, i == selected, { onSelect(i) }, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
fun PrumoApp(vm: LevelViewModel = viewModel()) {
    val ctx = LocalContext.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val tilt by vm.tilt.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val locked by vm.locked.collectAsStateWithLifecycle()
    val zero by vm.zero.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    val zeroed = if (tilt.mode == Mode.FLAT) zero.fx != 0f || zero.fy != 0f else zero.ex != 0f || zero.ez != 0f
    val feedback = remember { Feedback(ctx) }

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        vm.rotationProvider = { view.display?.rotation ?: 0 }
        onDispose {
            view.keepScreenOn = false
            vm.rotationProvider = { 0 }
        }
    }

    // Som e vibração ao chegar no zero (Nível) ou no ângulo alvo (Ângulo).
    val goal: Float? = when (Screen.entries[screen]) {
        Screen.LEVEL -> 0f
        Screen.ANGLE -> s.target
        else -> null
    }
    val onGoal = goal != null && abs(tilt.angle - goal) < 0.3f
    LaunchedEffect(onGoal, screen) {
        if (onGoal && !locked) feedback.fire(s.sound, s.vibrate)
    }

    val save: (String) -> Unit = { value -> name = ""; pending = value }
    val content: @Composable () -> Unit = {
        when (Screen.entries[screen]) {
            Screen.LEVEL -> LevelScreen(vm, tilt, s, locked, zeroed, landscape, save)
            Screen.ANGLE -> AngleScreen(vm, tilt, s, locked, zeroed, landscape, save)
            Screen.CAMERA -> CameraScreen(tilt)
            Screen.RULER -> RulerScreen(vm, s, landscape)
            Screen.HISTORY -> HistoryScreen(vm, history)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                SideNav(screen) { screen = it }
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)),
                ) { content() }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                ) { content() }
                BottomNav(screen) { screen = it }
            }
        }
    }

    pending?.let { value ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Salvar medida") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(value, style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton({ vm.addEntry(name, value); pending = null }) { Text("Salvar") }
            },
            dismissButton = { TextButton({ pending = null }) { Text("Cancelar") } },
        )
    }
}
