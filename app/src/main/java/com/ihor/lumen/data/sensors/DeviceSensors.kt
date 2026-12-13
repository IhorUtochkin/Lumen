package com.ihor.lumen.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emptyFlow

interface LightSensor {
    val isAvailable: Boolean

    fun readings(): Flow<Float>
}

interface StepCounter {
    val isAvailable: Boolean

    fun counts(): Flow<Long>
}

class AndroidLightSensor(context: Context) : LightSensor {

    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    override val isAvailable: Boolean get() = sensor != null

    override fun readings(): Flow<Float> = sensorValues(sensorManager, sensor) { it.values[0] }
}

class AndroidStepCounter(context: Context) : StepCounter {

    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    override val isAvailable: Boolean get() = sensor != null

    override fun counts(): Flow<Long> = sensorValues(sensorManager, sensor) { it.values[0].toLong() }
}

private fun <T> sensorValues(
    sensorManager: SensorManager?,
    sensor: Sensor?,
    read: (SensorEvent) -> T
): Flow<T> {
    if (sensorManager == null || sensor == null) return emptyFlow()
    return callbackFlow {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(read(event))
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { sensorManager.unregisterListener(listener) }
    }.conflate()
}
