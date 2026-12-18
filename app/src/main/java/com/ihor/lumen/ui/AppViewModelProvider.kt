package com.ihor.lumen.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ihor.lumen.LumenApplication
import com.ihor.lumen.ui.checkin.CheckInViewModel
import com.ihor.lumen.ui.habit.HabitDetailViewModel
import com.ihor.lumen.ui.habit.HabitFormViewModel
import com.ihor.lumen.ui.insights.InsightsViewModel
import com.ihor.lumen.ui.onboarding.OnboardingViewModel
import com.ihor.lumen.ui.settings.SettingsViewModel
import com.ihor.lumen.ui.today.TodayViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalTime

// One factory that knows how to build every ViewModel and hands it what it needs from the AppContainer.
// createSavedStateHandle() gives the ViewModel the route arguments plus anything it saved before (rotation, process death).
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            MainViewModel(
                settingsRepository = lumenApplication().container.settingsRepository,
                sensorRepository = lumenApplication().container.sensorRepository
            )
        }
        initializer {
            OnboardingViewModel(
                savedStateHandle = createSavedStateHandle(),
                settingsRepository = lumenApplication().container.settingsRepository,
                habitRepository = lumenApplication().container.habitRepository,
                sensorRepository = lumenApplication().container.sensorRepository
            )
        }
        initializer {
            TodayViewModel(
                repository = lumenApplication().container.habitRepository,
                stepsToday = lumenApplication().container.sensorRepository.stepsToday,
                lowLight = lumenApplication().container.sensorRepository.lowLight
            )
        }
        initializer {
            HabitFormViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = lumenApplication().container.habitRepository,
                reminderTimes = reminderTimes()
            )
        }
        initializer {
            HabitDetailViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = lumenApplication().container.habitRepository,
                reminderTimes = reminderTimes()
            )
        }
        initializer {
            SettingsViewModel(
                settingsRepository = lumenApplication().container.settingsRepository,
                habitRepository = lumenApplication().container.habitRepository,
                sensorRepository = lumenApplication().container.sensorRepository,
                reminderScheduler = lumenApplication().container.reminderScheduler,
                notificationPermission = lumenApplication().container.notificationPermission
            )
        }
        initializer {
            InsightsViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = lumenApplication().container.habitRepository
            )
        }
        initializer {
            CheckInViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = lumenApplication().container.habitRepository,
                photoStore = lumenApplication().container.photoStore
            )
        }
    }
}

fun CreationExtras.lumenApplication(): LumenApplication =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as LumenApplication

// The form and the detail screen show the reminder time, so they get it as a Flow from Settings
private fun CreationExtras.reminderTimes(): Flow<LocalTime> =
    lumenApplication().container.settingsRepository.settings
        .map { it.reminderTime }
        .distinctUntilChanged()
