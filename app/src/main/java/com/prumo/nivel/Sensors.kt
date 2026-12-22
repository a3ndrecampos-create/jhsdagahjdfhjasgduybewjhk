package com.prumo.nivel

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.min

/** Gravidade suavizada (filtro passa-baixa) a partir do acelerômetro. */
fun gravityFlow(context: Context): Flow<FloatArray> = callbackFlow {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val smooth = FloatArray(3)
    var first = true
    val listener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            if (first) {
                e.values.copyInto(smooth, 0, 0, 3)
                first = false
            } else {
                for (i in 0..2) {
                    val d = e.values[i] - smooth[i]
                    // Parado: filtro forte (sem tremor). Em movimento: acompanha rápido.
                    val a = 0.04f + 0.46f * min(1f, abs(d) / 0.8f)
                    smooth[i] += a * d
                }
            }
            trySend(smooth.copyOf())
        }

        override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
    }
    if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
    awaitClose { sm.unregisterListener(listener) }
}

class Feedback(context: Context) {
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val tone by lazy { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70) }.getOrNull() }

    fun fire(sound: Boolean, vibrate: Boolean) {
        if (vibrate) runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE)) }
        if (sound) runCatching { tone?.startTone(ToneGenerator.TONE_PROP_ACK, 150) }
    }
}
