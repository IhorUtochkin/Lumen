package com.ihor.lumen.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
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
    val dataDeleted: Boolean = false
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val habitRepository: HabitRepository
) : ViewModel() {

    private val dataDeleted = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        dataDeleted
    ) { settings, deleted ->
        SettingsUiState(isLoading = false, settings = settings, dataDeleted = deleted)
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
