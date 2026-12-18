package com.ihor.lumen.ui.habit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.model.HabitDetail
import com.ihor.lumen.data.settings.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

// Habit detail = the "Read" part of CRUD (plus Delete)
class HabitDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: HabitRepository,
    clock: Clock = Clock.systemDefaultZone(),
    reminderTimes: Flow<LocalTime> = flowOf(UserSettings.DEFAULT_REMINDER_TIME)
) : ViewModel() {

    private val habitId: Long = checkNotNull(savedStateHandle.get<Long>(HABIT_ID_KEY))
    private val today = LocalDate.now(clock)
    // Which month the calendar shows. Changing it makes the combine below run again
    private val requestedMonth = MutableStateFlow(YearMonth.from(today))

    val uiState: StateFlow<HabitDetailUiState> = combine(
        repository.observeHabitDetail(habitId, today),
        requestedMonth,
        reminderTimes
    ) { detail, month, reminderTime ->
        if (detail == null) {
            HabitDetailUiState(isLoading = false, isGone = true)
        } else {
            buildState(detail, month).copy(reminderTime = reminderTime)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HabitDetailUiState()
    )

    fun showPreviousMonth() {
        val calendar = uiState.value.calendar ?: return
        if (calendar.canGoBack) requestedMonth.value = calendar.month.minusMonths(1)
    }

    fun showNextMonth() {
        val calendar = uiState.value.calendar ?: return
        if (calendar.canGoForward) requestedMonth.value = calendar.month.plusMonths(1)
    }

    // After the delete, observeHabitDetail sends null, the state turns into isGone and the screen closes itself.
    // So there's no separate "go back" event needed here.
    fun deleteHabit() {
        val habit = uiState.value.habit ?: return
        viewModelScope.launch { repository.deleteHabit(habit) }
    }

    private fun buildState(detail: HabitDetail, month: YearMonth): HabitDetailUiState {
        val start = HabitCalendar.startDate(detail.habit, detail.checkIns)
        return HabitDetailUiState(
            isLoading = false,
            habit = detail.habit,
            stats = detail.stats,
            recentCheckIns = detail.checkIns.take(RECENT_CHECK_INS),
            today = today,
            calendar = HabitCalendar.month(month, today, detail.habit, detail.doneDates, start)
        )
    }

    companion object {
        const val HABIT_ID_KEY = "habitId"
        const val RECENT_CHECK_INS = 5
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
