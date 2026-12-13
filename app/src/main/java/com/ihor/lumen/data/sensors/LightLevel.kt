package com.ihor.lumen.data.sensors

object LightLevel {
    const val DARK_BELOW_LUX = 20
    const val LIGHT_ABOVE_LUX = 40

    fun isLow(wasLow: Boolean?, lux: Float): Boolean =
        if (wasLow == true) lux < LIGHT_ABOVE_LUX else lux < DARK_BELOW_LUX
}
