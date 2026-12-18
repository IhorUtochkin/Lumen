package com.ihor.lumen.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.data.model.HabitWithStats
import com.ihor.lumen.ui.components.MascotMood
import com.ihor.lumen.ui.minuteTicks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

// The clock, the minute ticks and the sensor flows are constructor parameters so the unit tests
// can pass in a fixed time and fake data.
class TodayViewModel(
    private val repository: HabitRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    moments: Flow<LocalDateTime> = minuteTicks(clock),
    stepsToday: Flow<Int?> = flowOf(null),
    lowLight: Flow<Boolean?> = flowOf(null)
) : ViewModel() {

    // Every minute, work out today's date and part of day. Only when that changes (distinctUntilChanged)
    // are the habits loaded again for the new day, which is how the screen rolls over at midnight.
    // Habits, steps and light level are then combined into one state object for the UI.
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TodayUiState> = moments
        .map { Moment(it.toLocalDate(), PartOfDay.of(it.toLocalTime())) }
        .distinctUntilChanged()
        .flatMapLatest { moment ->
            combine(
                repository.observeHabitsWithStats(moment.date),
                stepsToday,
                lowLight
            ) { habits, steps, low -> buildState(moment, habits, steps, low == true) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = TodayUiState()
        )

    // The check-in that was just saved, so the screen can show "Check-in saved" with Undo
    private val _savedCheckIn = MutableStateFlow<CheckIn?>(null)
    val savedCheckIn: StateFlow<CheckIn?> = _savedCheckIn.asStateFlow()

    // One tap on the tick. Already done -> clear today's check-ins (un-tick).
    // Not done -> log whatever is left to reach the target (3 of 8 glasses done -> logs 5).
    fun toggleDone(item: HabitWithStats) {
        viewModelScope.launch {
            val today = LocalDate.now(clock)
            if (item.stats.doneToday) {
                _savedCheckIn.value = null
                repository.clearCheckIns(item.habit.id, today)
            } else {
                val checkIn = CheckIn(
                    habitId = item.habit.id,
                    date = today,
                    loggedAt = Instant.now(clock),
                    amount = (item.habit.dailyTarget - item.stats.todayAmount).coerceAtLeast(1)
                )
                val id = repository.addCheckIn(checkIn)
                _savedCheckIn.value = checkIn.copy(id = id)
            }
        }
    }

    fun undoCheckIn(checkIn: CheckIn) {
        _savedCheckIn.value = null
        viewModelScope.launch { repository.deleteCheckIn(checkIn) }
    }

    // Called once the snackbar has been shown, so it doesn't come back after a rotation
    fun savedCheckInShown() {
        _savedCheckIn.value = null
    }

    private fun buildState(
        moment: Moment,
        all: List<HabitWithStats>,
        steps: Int?,
        lowLight: Boolean
    ): TodayUiState {
        // Only habits scheduled for today (a Mon-Fri habit disappears at the weekend)
        val habits = all.filter { it.habit.isScheduledOn(moment.date) }
        val doneCount = habits.count { it.stats.doneToday }
        val allDone = habits.isNotEmpty() && doneCount == habits.size
        val streakDays = all.maxOfOrNull { it.stats.currentStreak } ?: 0
        val stepTarget = all.filter { it.habit.tracking == HabitTracking.STEP_COUNTER }
            .maxOfOrNull { it.habit.dailyTarget }
        return TodayUiState(
            isLoading = false,
            date = moment.date,
            partOfDay = moment.partOfDay,
            hasHabits = all.isNotEmpty(),
            habits = habits,
            doneCount = doneCount,
            streakDays = streakDays,
            // Lumi's face. Order matters: all done beats everything, then a dark room, then a long streak
            mood = when {
                allDone -> MascotMood.CHEERING
                lowLight && habits.isNotEmpty() -> MascotMood.SLEEPY
                streakDays >= GLOWING_STREAK_DAYS -> MascotMood.GLOWING
                else -> MascotMood.HAPPY
            },
            // What Lumi says in the speech bubble
            message = when {
                all.isEmpty() -> LumiMessage.NoHabits
                habits.isEmpty() -> LumiMessage.RestDay
                allDone -> LumiMessage.AllDone
                lowLight -> LumiMessage.WindDown(habits.size - doneCount)
                doneCount == 0 -> LumiMessage.LetsStart
                else -> LumiMessage.ToGo(habits.size - doneCount)
            },
            steps = steps?.let { StepsToday(steps = it, target = stepTarget) },
            lowLight = lowLight
        )
    }

    private data class Moment(val date: LocalDate, val partOfDay: PartOfDay)

    companion object {
        const val GLOWING_STREAK_DAYS = 7
        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
