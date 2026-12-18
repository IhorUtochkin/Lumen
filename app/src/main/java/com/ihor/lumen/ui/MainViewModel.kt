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

// Activity-level state: theme, whether onboarding is done, and the light sensor for Adaptive mode
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    settingsRepository: SettingsRepository,
    private val sensorRepository: SensorRepository
) : ViewModel() {

    // Only listen to the light sensor when the theme is Adaptive, no point otherwise
    private val lowLight = settingsRepository.settings
        .map { it.themeMode == ThemeMode.ADAPTIVE }
        .distinctUntilChanged()
        .flatMapLatest { adaptive -> if (adaptive) sensorRepository.lowLight else flowOf(null) }

    // stateIn turns the Flow into a StateFlow for Compose. WhileSubscribed(5s) keeps it alive through a rotation
    // (the UI disappears for a moment) but stops it if the app stays in the background.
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
