package com.ihor.lumen.data.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {

    @Test
    fun systemFollowsThePhone() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true, lowLight = false))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false, lowLight = true))
    }

    @Test
    fun lightAndDarkIgnoreThePhoneAndTheSensor() {
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true, lowLight = true))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false, lowLight = false))
    }

    @Test
    fun adaptiveFollowsTheLightSensor() {
        assertTrue(ThemeMode.ADAPTIVE.isDark(systemDark = false, lowLight = true))
        assertFalse(ThemeMode.ADAPTIVE.isDark(systemDark = true, lowLight = false))
    }

    @Test
    fun adaptiveFallsBackToThePhoneWithoutAReading() {
        assertTrue(ThemeMode.ADAPTIVE.isDark(systemDark = true, lowLight = null))
        assertFalse(ThemeMode.ADAPTIVE.isDark(systemDark = false, lowLight = null))
    }
}
