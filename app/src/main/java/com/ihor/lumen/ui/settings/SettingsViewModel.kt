package com.ihor.lumen.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.sensors.SensorRepository
import com.ihor.lumen.data.settings.SettingsRepository
import com.ihor.lumen.data.settings.ThemeMode
import com.ihor.lumen.data.settings.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime

data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val dataDeleted: Boolean = false,
    val hasLightSensor: Boolean = true,
    val hasStepCounter: Boolean = true,
    val stepPermissionGranted: Boolean = true,
    val lux: Float? = null,
    val stepsToday: Int? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val habitRepository: HabitRepository,
    private val sensorRepository: SensorRepository
) : ViewModel() {

    private val dataDeleted = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        dataDeleted,
        sensorRepository.lux,
        sensorRepository.stepsToday,
        sensorRepository.stepPermissionGranted
    ) { settings, deleted, lux, steps, stepPermission ->
        SettingsUiState(
            isLoading = false,
            settings = settings,
            dataDeleted = deleted,
            hasLightSensor = sensorRepository.hasLightSensor,
            hasStepCounter = sensorRepository.hasStepCounter,
            stepPermissionGranted = stepPermission,
            lux = lux,
            stepsToday = steps
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) = update { settingsRepository.setThemeMode(mode) }

    fun setRemindersEnabled(enabled: Boolean) = update { settingsRepository.setRemindersEnabled(enabled) }

    fun setReminderTime(time: LocalTime) = update { settingsRepository.setReminderTime(time) }

    fun setStepCounterEnabled(enabled: Boolean) = update { settingsRepository.setStepCounterEnabled(enabled) }

    fun setLightSensorEnabled(enabled: Boolean) = update { settingsRepository.setLightSensorEnabled(enabled) }

    fun deleteAllData() {
        viewModelScope.launch {
            habitRepository.deleteAllData()
            dataDeleted.value = true
        }
    }

    fun refreshStepPermission() = sensorRepository.refreshStepPermission()

    fun dataDeletedShown() {
        dataDeleted.value = false
    }

    private fun update(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
