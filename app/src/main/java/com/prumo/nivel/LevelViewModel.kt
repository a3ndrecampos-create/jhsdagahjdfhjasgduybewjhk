package com.prumo.nivel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.delay
import kotlin.math.sqrt
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject

class LevelViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("prumo", Context.MODE_PRIVATE)
    private var raw = Tilt()
    private var last = Tilt()
    private var mode = Mode.FLAT
    private var lastRot = 0

    /** A tela informa a rotação atual (0, 90, 180, 270) por aqui. */
    var rotationProvider: () -> Int = { 0 }

    // Desvio de fábrica do acelerômetro (frações de g, eixos do aparelho).
    val calibration = MutableStateFlow(prefs.getFloat("cal_x", 0f) to prefs.getFloat("cal_y", 0f))
    private var rawX = 0f
    private var rawY = 0f
    private var rawZ = 1f
    private var cal1: Pair<Float, Float>? = null

    val hasSensor = (app.getSystemService(Context.SENSOR_SERVICE) as SensorManager)
        .getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    val zero = MutableStateFlow(Zero())
    val locked = MutableStateFlow(false)
    val settings = MutableStateFlow(loadSettings())
    val history = MutableStateFlow(loadHistory())

    val tilt: StateFlow<Tilt> = combine(
        gravityFlow(app).map { g ->
            val rot = rotationProvider()
            if (rot != lastRot) {
                lastRot = rot
                zero.value = Zero()
            }
            val n = sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]).coerceAtLeast(0.001f)
            rawX = g[0] / n
            rawY = g[1] / n
            rawZ = g[2] / n
            val (cx, cy) = calibration.value
            val corrected = floatArrayOf(g[0] - cx * n, g[1] - cy * n, g[2])
            computeTilt(corrected, rot, mode).also { mode = it.mode; raw = it }
        },
        zero,
        locked,
    ) { t, z, lock ->
        if (lock) last
        else stabilize(
            last,
            if (t.mode == Mode.FLAT) t.copy(x = t.x - z.fx, y = t.y - z.fy)
            else t.copy(x = t.x - z.ex, z = t.z - z.ez),
        ).also { last = it }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Tilt())

    /**
     * Mede uma posição de calibração (passo 1 ou 2). Espera o sensor assentar, tira a média de ~1 s
     * e rejeita se o celular estiver torto, virado para baixo ou se mexer. Devolve mensagem de erro ou null.
     */
    suspend fun calMeasure(step: Int): String? {
        val notFlat = "Deixe o celular deitado, com a tela para CIMA, numa superfície plana e firme. Não vire de cabeça para baixo."
        if (rawZ < 0.999f) return notFlat
        delay(800)
        val xs = ArrayList<Float>()
        val ys = ArrayList<Float>()
        repeat(30) {
            if (rawZ < 0.999f) return notFlat
            xs.add(rawX)
            ys.add(rawY)
            delay(30)
        }
        val range = max(xs.max() - xs.min(), ys.max() - ys.min())
        if (range > 0.0015f) return "O celular se mexeu durante a medida. Mantenha bem parado e tente de novo."
        val mx = xs.average().toFloat()
        val my = ys.average().toFloat()
        if (step == 1) {
            cal1 = mx to my
            return null
        }
        val c1 = cal1 ?: return "Refaça a primeira medida."
        val b = ((c1.first + mx) / 2f) to ((c1.second + my) / 2f)
        if (abs(b.first) > 0.026f || abs(b.second) > 0.026f) {
            return "O resultado ficou fora do normal. Gire o celular exatamente 180° sobre a mesa, sem tirá-lo do lugar, e refaça."
        }
        calibration.value = b
        prefs.edit().putFloat("cal_x", b.first).putFloat("cal_y", b.second).apply()
        zero.value = Zero()
        cal1 = null
        return null
    }

    fun calReset() {
        calibration.value = 0f to 0f
        prefs.edit().putFloat("cal_x", 0f).putFloat("cal_y", 0f).apply()
        zero.value = Zero()
    }

    /** Zona morta de 0,07°: o número só muda quando a variação é real, não ruído do sensor. */
    private fun stabilize(prev: Tilt, t: Tilt): Tilt =
        if (prev.mode != t.mode) t
        else t.copy(x = hold(prev.x, t.x), y = hold(prev.y, t.y), z = hold(prev.z, t.z))

    private fun hold(p: Float, n: Float) = if (abs(n - p) < 0.07f) p else n

    fun toggleLock() { locked.value = !locked.value }

    fun toggleZero() {
        val z = zero.value
        zero.value = if (raw.mode == Mode.FLAT) {
            if (z.fx != 0f || z.fy != 0f) z.copy(fx = 0f, fy = 0f) else z.copy(fx = raw.x, fy = raw.y)
        } else {
            if (z.ex != 0f || z.ez != 0f) z.copy(ex = 0f, ez = 0f) else z.copy(ex = raw.x, ez = raw.z)
        }
    }

    fun update(f: (Settings) -> Settings) {
        val n = f(settings.value)
        settings.value = n
        prefs.edit()
            .putString("style", n.style.name)
            .putString("unit", n.unit.name)
            .putBoolean("sound", n.sound)
            .putBoolean("vibrate", n.vibrate)
            .putBoolean("inch", n.inch)
            .putFloat("calib", n.calib)
            .apply()
    }

    fun addEntry(name: String, value: String) {
        val now = System.currentTimeMillis()
        val list = listOf(Entry(now, name.ifBlank { "Medida" }, value, now)) + history.value
        history.value = list
        saveHistory(list)
    }

    fun removeEntry(id: Long) {
        val list = history.value.filter { it.id != id }
        history.value = list
        saveHistory(list)
    }

    private fun loadSettings() = Settings(
        style = runCatching { Style.valueOf(prefs.getString("style", "AUTO")!!) }.getOrDefault(Style.AUTO),
        unit = runCatching { AngleUnit.valueOf(prefs.getString("unit", "DEG")!!) }.getOrDefault(AngleUnit.DEG),
        sound = prefs.getBoolean("sound", true),
        vibrate = prefs.getBoolean("vibrate", true),
        inch = prefs.getBoolean("inch", false),
        calib = prefs.getFloat("calib", 1f),
    )

    private fun loadHistory(): List<Entry> = runCatching {
        val arr = JSONArray(prefs.getString("history", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Entry(o.getLong("id"), o.getString("name"), o.getString("value"), o.getLong("time"))
        }
    }.getOrDefault(emptyList())

    private fun saveHistory(list: List<Entry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("value", it.value).put("time", it.time))
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }
}
