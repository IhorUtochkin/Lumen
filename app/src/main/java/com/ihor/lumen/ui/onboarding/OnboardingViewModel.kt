package com.ihor.lumen.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.sensors.SensorRepository
import com.ihor.lumen.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

data class OnboardingUiState(
    val picks: Set<StarterHabit> = StarterHabit.DEFAULT_PICKS,
    val hasStepCounter: Boolean = true,
    val stepPermissionGranted: Boolean = false,
    val isSaving: Boolean = false
)

// First launch: pick some starter habits. Saving them is the very first "Create" in the app.
class OnboardingViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val settingsRepository: SettingsRepository,
    private val habitRepository: HabitRepository,
    private val sensorRepository: SensorRepository,
    private val clock: Clock = Clock.systemDefaultZone()
) : ViewModel() {

    // Kept as an array of names in SavedStateHandle (plain strings are the safest thing to put in a Bundle)
    private val picks = savedStateHandle.getStateFlow(
        PICKS_KEY,
        StarterHabit.DEFAULT_PICKS.map { it.name }.toTypedArray()
    )
    private val isSaving = MutableStateFlow(false)

    val uiState: StateFlow<OnboardingUiState> = combine(
        picks,
        sensorRepository.stepPermissionGranted,
        isSaving
    ) { names, granted, saving ->
        OnboardingUiState(
            picks = names.mapNotNull { name -> StarterHabit.entries.find { it.name == name } }.toSet(),
            hasStepCounter = sensorRepository.hasStepCounter,
            stepPermissionGranted = granted,
            isSaving = saving
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = OnboardingUiState(
            hasStepCounter = sensorRepository.hasStepCounter,
            stepPermissionGranted = sensorRepository.stepPermissionGranted.value
        )
    )

    fun togglePick(habit: StarterHabit) {
        val current = picks.value.toSet()
        val updated = if (habit.name in current) current - habit.name else current + habit.name
        savedStateHandle[PICKS_KEY] = StarterHabit.entries.map { it.name }.filter { it in updated }.toTypedArray()
    }

    fun refreshStepPermission() = sensorRepository.refreshStepPermission()

    // text() comes from the screen so the habit names are in the phone's language. The ViewModel has no Context.
    fun getStarted(text: (Int) -> String) {
        val chosen = picks.value.toSet()
        finish {
            val today = LocalDate.now(clock)
            val habits = StarterHabit.entries
                .filter { it.name in chosen }
                .map { it.toHabit(text, today) }
            habitRepository.addHabits(habits)
        }
    }

    fun skip() = finish {}

    // Setting onboardingDone = true is what makes MainActivity crossfade over to the main app
    private fun finish(before: suspend () -> Unit) {
        if (isSaving.value) return
        isSaving.value = true
        viewModelScope.launch {
            before()
            settingsRepository.setOnboardingDone(true)
        }
    }

    private companion object {
        const val PICKS_KEY = "picks"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
