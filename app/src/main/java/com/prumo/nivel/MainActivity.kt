package com.prumo.nivel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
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
fun PrumoApp(vm: LevelViewModel = viewModel()) {
    val ctx = LocalContext.current
    val tilt by vm.tilt.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val locked by vm.locked.collectAsStateWithLifecycle()
    val offset by vm.offset.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    val zeroed = offset != Triple(0f, 0f, 0f)
    val feedback = remember { Feedback(ctx) }

    // Mantém a tela ligada durante a medição.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Som e vibração ao chegar no zero (aba Nível) ou no ângulo alvo (aba Ângulo).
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

    Scaffold(
        bottomBar = {
            NavigationBar {
                Screen.entries.forEachIndexed { i, sc ->
                    NavigationBarItem(
                        selected = screen == i,
                        onClick = { screen = i },
                        icon = { Icon(sc.icon, null) },
                        label = { Text(sc.label, maxLines = 1) },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (Screen.entries[screen]) {
                Screen.LEVEL -> LevelScreen(vm, tilt, s, locked, zeroed, save)
                Screen.ANGLE -> AngleScreen(vm, tilt, s, locked, zeroed, save)
                Screen.CAMERA -> CameraScreen(tilt)
                Screen.RULER -> RulerScreen(vm, s)
                Screen.HISTORY -> HistoryScreen(vm, history)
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
