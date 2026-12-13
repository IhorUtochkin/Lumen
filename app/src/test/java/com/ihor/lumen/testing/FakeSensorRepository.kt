package com.ihor.lumen.testing

import com.ihor.lumen.data.sensors.SensorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeSensorRepository(
    override val hasLightSensor: Boolean = true,
    override val hasStepCounter: Boolean = true
) : SensorRepository {

    override val lux = MutableStateFlow<Float?>(null)
    override val lowLight = MutableStateFlow<Boolean?>(null)
    override val stepsToday = MutableStateFlow<Int?>(null)

    private val permission = MutableStateFlow(true)
    override val stepPermissionGranted: StateFlow<Boolean> = permission

    var permissionOnRefresh: Boolean = true
    var refreshCount = 0
        private set

    override fun refreshStepPermission() {
        refreshCount++
        permission.value = permissionOnRefresh
    }

    fun setPermission(granted: Boolean) {
        permission.value = granted
    }

    override suspend fun trackSteps() = Unit
}
