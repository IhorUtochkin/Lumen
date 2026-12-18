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

// Small interfaces over the real sensors so tests can feed in fake readings
// (the emulator doesn't even have a step counter)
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

    // TYPE_STEP_COUNTER gives the total steps since the phone was last rebooted, not today's steps.
    // StepTally turns that into "steps today".
    override fun counts(): Flow<Long> = sensorValues(sensorManager, sensor) { it.values[0].toLong() }
}

// Turns the old callback-style SensorEventListener into a Flow (callbackFlow).
// The listener is only registered while something collects the Flow, and awaitClose unregisters it
// when they stop, so the sensor isn't left on draining the battery.
// conflate() at the end = if readings come in faster than we use them, just keep the newest.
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
