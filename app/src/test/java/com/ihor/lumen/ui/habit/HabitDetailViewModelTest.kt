package com.ihor.lumen.ui.habit

import androidx.lifecycle.SavedStateHandle
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset

class HabitDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = LocalDateTime.of(2026, 3, 11, 9, 30)
    private val today = now.toLocalDate()
    private val clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val repository = FakeHabitRepository()

    @Test
    fun loadsHabitWithStats() = runTest {
        val id = repository.addHabit(habit())
        for (daysAgo in 1L..3L) checkIn(id, today.minusDays(daysAgo))
        val viewModel = observedViewModel(id)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isGone)
        assertEquals("Drink water", state.habit?.name)
        assertEquals(3, state.stats.currentStreak)
        assertEquals(today, state.today)
    }

    @Test
    fun recentCheckInsAreTheNewestFive() = runTest {
        val id = repository.addHabit(habit())
        for (daysAgo in 0L..7L) checkIn(id, today.minusDays(daysAgo))
        val viewModel = observedViewModel(id)

        val dates = viewModel.uiState.value.recentCheckIns.map { it.date }
        assertEquals((0L..4L).map { today.minusDays(it) }, dates)
    }

    @Test
    fun missingHabitIsGone() = runTest {
        val viewModel = observedViewModel(42L)

        val state = viewModel.uiState.value
        assertTrue(state.isGone)
        assertNull(state.habit)
    }

    @Test
    fun calendarShowsThisMonthWithDayStatuses() = runTest {
        val id = repository.addHabit(habit(repeatDays = DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY))
        checkIn(id, LocalDate.of(2026, 3, 10))
        val viewModel = observedViewModel(id)

        val calendar = viewModel.uiState.value.calendar!!
        assertEquals(YearMonth.of(2026, 3), calendar.month)
        assertEquals(31, calendar.days.size)
        assertEquals(DayStatus.DONE, calendar.days[LocalDate.of(2026, 3, 10)])
        assertEquals(DayStatus.MISSED, calendar.days[LocalDate.of(2026, 3, 9)])
        assertEquals(DayStatus.OFF, calendar.days[LocalDate.of(2026, 3, 8)])
        assertEquals(DayStatus.TODAY, calendar.days[today])
        assertEquals(DayStatus.UPCOMING, calendar.days[LocalDate.of(2026, 3, 12)])
        assertTrue(calendar.canGoBack)
        assertFalse(calendar.canGoForward)
    }

    @Test
    fun monthsCanBeBrowsedWithinTheHabitsLife() = runTest {
        val id = repository.addHabit(habit(createdOn = LocalDate.of(2026, 2, 20)))
        val viewModel = observedViewModel(id)

        viewModel.showPreviousMonth()
        val february = viewModel.uiState.value.calendar!!
        assertEquals(YearMonth.of(2026, 2), february.month)
        assertFalse(february.canGoBack)
        assertTrue(february.canGoForward)
        assertEquals(DayStatus.OFF, february.days[LocalDate.of(2026, 2, 19)])
        assertEquals(DayStatus.MISSED, february.days[LocalDate.of(2026, 2, 20)])

        viewModel.showPreviousMonth()
        assertEquals(YearMonth.of(2026, 2), viewModel.uiState.value.calendar!!.month)

        viewModel.showNextMonth()
        viewModel.showNextMonth()
        assertEquals(YearMonth.of(2026, 3), viewModel.uiState.value.calendar!!.month)
    }

    @Test
    fun deleteRemovesTheHabitAndItsCheckIns() = runTest {
        val id = repository.addHabit(habit())
        val other = repository.addHabit(habit(name = "Read"))
        checkIn(id, today)
        checkIn(other, today)
        val viewModel = observedViewModel(id)

        viewModel.deleteHabit()

        assertTrue(viewModel.uiState.value.isGone)
        assertEquals(listOf("Read"), repository.habits.map { it.name })
        assertEquals(listOf(other), repository.checkIns.map { it.habitId })
    }

    @Test
    fun calendarStartsAtAnEarlierCheckIn() {
        val habit = habit(createdOn = LocalDate.of(2026, 3, 1))
        val early = CheckIn(
            habitId = 1,
            date = LocalDate.of(2026, 2, 27),
            loggedAt = clock.instant(),
            amount = 1
        )

        assertEquals(LocalDate.of(2026, 2, 27), HabitCalendar.startDate(habit, listOf(early)))
        assertEquals(LocalDate.of(2026, 3, 1), HabitCalendar.startDate(habit, emptyList()))
    }

    @Test
    fun reminderTimeFollowsSettings() = runTest {
        val id = repository.addHabit(habit())
        val reminderTimes = MutableStateFlow(LocalTime.of(20, 0))
        val viewModel = observedViewModel(id, reminderTimes)
        assertEquals(LocalTime.of(20, 0), viewModel.uiState.value.reminderTime)

        reminderTimes.value = LocalTime.of(7, 45)

        assertEquals(LocalTime.of(7, 45), viewModel.uiState.value.reminderTime)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.observedViewModel(
        habitId: Long,
        reminderTimes: Flow<LocalTime> = flowOf(LocalTime.of(20, 0))
    ): HabitDetailViewModel {
        val viewModel = HabitDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(HabitDetailViewModel.HABIT_ID_KEY to habitId)),
            repository = repository,
            clock = clock,
            reminderTimes = reminderTimes
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }

    private fun habit(
        name: String = "Drink water",
        repeatDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
        createdOn: LocalDate = LocalDate.of(2026, 1, 20)
    ) = Habit(
        name = name,
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = 1,
        unit = "",
        repeatDays = repeatDays,
        createdOn = createdOn
    )

    private suspend fun checkIn(habitId: Long, date: LocalDate) {
        repository.addCheckIn(
            CheckIn(
                habitId = habitId,
                date = date,
                loggedAt = date.atTime(20, 0).toInstant(ZoneOffset.UTC),
                amount = 1
            )
        )
    }
}
