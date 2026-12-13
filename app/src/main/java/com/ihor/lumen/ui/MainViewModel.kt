package com.ihor.lumen.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.settings.SettingsRepository
import com.ihor.lumen.data.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MainUiState(
    val isLoading: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingDone: Boolean = false
)

class MainViewModel(settingsRepository: SettingsRepository) : ViewModel() {

    val uiState: StateFlow<MainUiState> = settingsRepository.settings
        .map { settings ->
            MainUiState(
                isLoading = false,
                themeMode = settings.themeMode,
                onboardingDone = settings.onboardingDone
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = MainUiState()
        )
}
