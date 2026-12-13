package com.ihor.lumen.data.sensors

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LightLevelTest {

    @Test
    fun darkRoomIsLowLight() {
        assertTrue(LightLevel.isLow(wasLow = null, lux = 5f))
        assertFalse(LightLevel.isLow(wasLow = null, lux = 300f))
    }

    @Test
    fun staysDarkUntilClearlyBrighter() {
        assertTrue(LightLevel.isLow(wasLow = true, lux = 30f))
        assertFalse(LightLevel.isLow(wasLow = true, lux = 45f))
    }

    @Test
    fun staysLightUntilClearlyDarker() {
        assertFalse(LightLevel.isLow(wasLow = false, lux = 30f))
        assertTrue(LightLevel.isLow(wasLow = false, lux = 15f))
    }
}
