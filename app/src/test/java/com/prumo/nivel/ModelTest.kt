package com.prumo.nivel

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelTest {
    private fun num(deg: Float, u: AngleUnit) = angleParts(deg, u).first.replace(',', '.').toFloat()

    @Test fun converteUnidades() {
        assertEquals(100f, num(45f, AngleUnit.PCT), 0.1f)
        assertEquals(1000f, num(45f, AngleUnit.MMM), 0.1f)
        assertEquals(12f, num(45f, AngleUnit.ROOF), 0.1f)
    }

    @Test fun deitadoEDePe() {
        val flat = computeTilt(floatArrayOf(0f, 0f, 9.8f), 0, Mode.FLAT)
        assertEquals(Mode.FLAT, flat.mode)
        assertEquals(0f, flat.angle, 0.1f)
        assertEquals(Mode.EDGE, computeTilt(floatArrayOf(0f, 9.8f, 0f), 0, Mode.FLAT).mode)
    }
}
