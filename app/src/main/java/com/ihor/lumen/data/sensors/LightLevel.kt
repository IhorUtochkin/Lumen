package com.ihor.lumen.data.sensors

// Decides if the room counts as "dark" for the Adaptive theme.
// Two thresholds on purpose: it goes dark below 20 lux but only goes back to light above 40.
// With a single cut-off the theme would flicker back and forth when the light is right around it.
object LightLevel {
    const val DARK_BELOW_LUX = 20
    const val LIGHT_ABOVE_LUX = 40

    fun isLow(wasLow: Boolean?, lux: Float): Boolean =
        if (wasLow == true) lux < LIGHT_ABOVE_LUX else lux < DARK_BELOW_LUX
}
