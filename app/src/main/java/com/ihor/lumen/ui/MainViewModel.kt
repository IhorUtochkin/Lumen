package com.ihor.lumen.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.sensors.SensorRepository
import com.ihor.lumen.data.settings.SettingsRepository
import com.ihor.lumen.data.settings.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MainUiState(
    val isLoading: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingDone: Boolean = false,
    val lowLight: Boolean? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    settingsRepository: SettingsRepository,
    private val sensorRepository: SensorRepository
) : ViewModel() {

    private val lowLight = settingsRepository.settings
        .map { it.themeMode == ThemeMode.ADAPTIVE }
        .distinctUntilChanged()
        .flatMapLatest { adaptive -> if (adaptive) sensorRepository.lowLight else flowOf(null) }

    val uiState: StateFlow<MainUiState> = combine(settingsRepository.settings, lowLight) { settings, low ->
        MainUiState(
            isLoading = false,
            themeMode = settings.themeMode,
            onboardingDone = settings.onboardingDone,
            lowLight = low
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MainUiState()
    )

    fun refreshStepPermission() = sensorRepository.refreshStepPermission()

    suspend fun trackSteps() = sensorRepository.trackSteps()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
