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
import com.ihor.lumen.ui.today.TodayViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            TodayViewModel(lumenApplication().container.habitRepository)
        }
        initializer {
            HabitFormViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = lumenApplication().container.habitRepository
            )
        }
        initializer {
            HabitDetailViewModel(
                savedStateHandle = createSavedStateHandle(),
                repository = lumenApplication().container.habitRepository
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
