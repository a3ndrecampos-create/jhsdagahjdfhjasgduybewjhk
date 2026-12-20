package com.prumo.nivel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import org.json.JSONArray
import org.json.JSONObject

class LevelViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("prumo", Context.MODE_PRIVATE)
    private var raw = Tilt()
    private var last = Tilt()

    val offset = MutableStateFlow(Triple(0f, 0f, 0f))
    val locked = MutableStateFlow(false)
    val settings = MutableStateFlow(loadSettings())
    val history = MutableStateFlow(loadHistory())

    val tilt: StateFlow<Tilt> = combine(
        gravityFlow(app).map { computeTilt(it) }.onEach { raw = it },
        offset,
        locked,
    ) { t, o, lock ->
        if (lock) last
        else Tilt(t.x - o.first, t.y - o.second, t.dev - o.third, t.mode).also { last = it }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Tilt())

    fun toggleLock() { locked.value = !locked.value }

    fun toggleZero() {
        val o = offset.value
        offset.value = when {
            o != Triple(0f, 0f, 0f) -> Triple(0f, 0f, 0f)
            raw.mode == Mode.FLAT -> Triple(raw.x, raw.y, o.third)
            else -> Triple(o.first, o.second, raw.dev)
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
