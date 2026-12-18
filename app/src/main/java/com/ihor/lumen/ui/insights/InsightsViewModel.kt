package com.ihor.lumen.ui.insights

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.ui.minuteTicks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale

class InsightsViewModel(
    private val savedStateHandle: SavedStateHandle,
    repository: HabitRepository,
    clock: Clock = Clock.systemDefaultZone(),
    dates: Flow<LocalDate> = minuteTicks(clock).map { it.toLocalDate() },
    private val firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek
) : ViewModel() {

    // The selected tab (Week / Month / All time) is kept in SavedStateHandle so it survives rotation
    private val period = savedStateHandle.getStateFlow(PERIOD_KEY, InsightsPeriod.WEEK.name)
        .map { name -> InsightsPeriod.entries.firstOrNull { it.name == name } ?: InsightsPeriod.WEEK }

    // Recalculated when the date changes, when another tab is picked, or when any habit/check-in changes
    val uiState: StateFlow<InsightsUiState> = combine(
        dates.distinctUntilChanged(),
        period,
        repository.observeHabitHistories()
    ) { today, period, histories ->
        InsightsCalculator.calculate(histories, period, today, firstDayOfWeek)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = InsightsUiState()
    )

    fun selectPeriod(period: InsightsPeriod) {
        savedStateHandle[PERIOD_KEY] = period.name
    }

    private companion object {
        const val PERIOD_KEY = "period"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
