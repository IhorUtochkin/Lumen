package com.ihor.lumen.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.reminders.ReminderScheduler
import com.ihor.lumen.data.sensors.PermissionStatus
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
    val stepsToday: Int? = null,
    val notificationsGranted: Boolean = true
)

// Every switch writes straight to DataStore, and the screen updates from the settings Flow,
// so DataStore is the one source of truth.
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val habitRepository: HabitRepository,
    private val sensorRepository: SensorRepository,
    private val reminderScheduler: ReminderScheduler,
    private val notificationPermission: PermissionStatus
) : ViewModel() {

    private val dataDeleted = MutableStateFlow(false)

    // combine() only takes up to 5 flows (with types), so the two permissions are joined into a pair first
    private val permissions = combine(
        sensorRepository.stepPermissionGranted,
        notificationPermission.granted
    ) { steps, notifications -> steps to notifications }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        dataDeleted,
        sensorRepository.lux,
        sensorRepository.stepsToday,
        permissions
    ) { settings, deleted, lux, steps, (stepPermission, notifications) ->
        SettingsUiState(
            isLoading = false,
            settings = settings,
            dataDeleted = deleted,
            hasLightSensor = sensorRepository.hasLightSensor,
            hasStepCounter = sensorRepository.hasStepCounter,
            stepPermissionGranted = stepPermission,
            lux = lux,
            stepsToday = steps,
            notificationsGranted = notifications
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

    // dataDeleted flips to true so the screen can show "Data deleted" once
    fun deleteAllData() {
        viewModelScope.launch {
            habitRepository.deleteAllData()
            dataDeleted.value = true
        }
    }

    fun refreshStepPermission() = sensorRepository.refreshStepPermission()

    fun refreshNotificationPermission() = notificationPermission.refresh()

    // The "Run now" button: one-off WorkManager job, same check as the daily one
    fun runReminderCheckNow() = reminderScheduler.runNow()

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
