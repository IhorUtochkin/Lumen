package com.ihor.lumen.ui.insights

import androidx.lifecycle.SavedStateHandle
import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class InsightsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 12)
    private val dates = MutableStateFlow(today)
    private val repository = FakeHabitRepository()

    @Test
    fun startsInLoadingState() {
        val viewModel = viewModel(SavedStateHandle())

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun showsTheWeekByDefault() = runTest {
        val id = repository.addHabit(habit("Read"))
        checkIn(id, today.minusDays(1))
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.hasHabits)
        assertEquals(InsightsPeriod.WEEK, state.period)
        assertEquals(7, (state.chart as InsightsChart.Days).days.size)
        assertEquals(1, state.checkIns)
        assertEquals(listOf("Read"), state.habits.map { it.habit.name })
    }

    @Test
    fun selectingAPeriodRecalculatesAndIsSaved() = runTest {
        repository.addHabit(habit("Read"))
        val handle = SavedStateHandle()
        val viewModel = observedViewModel(handle)

        viewModel.selectPeriod(InsightsPeriod.MONTH)

        val state = viewModel.uiState.value
        assertEquals(InsightsPeriod.MONTH, state.period)
        assertEquals(31, (state.chart as InsightsChart.Days).days.size)
        assertEquals(InsightsPeriod.MONTH.name, handle.get<String>("period"))
    }

    @Test
    fun restoresTheSavedPeriod() = runTest {
        repository.addHabit(habit("Read"))
        val viewModel = observedViewModel(SavedStateHandle(mapOf("period" to InsightsPeriod.ALL_TIME.name)))

        val state = viewModel.uiState.value
        assertEquals(InsightsPeriod.ALL_TIME, state.period)
        assertTrue(state.chart is InsightsChart.Months)
    }

    @Test
    fun newCheckInsUpdateTheInsights() = runTest {
        val id = repository.addHabit(habit("Read"))
        val viewModel = observedViewModel()
        assertEquals(0, viewModel.uiState.value.checkIns)

        checkIn(id, today)

        val state = viewModel.uiState.value
        assertEquals(1, state.checkIns)
        assertEquals(1, (state.chart as InsightsChart.Days).days.single { it.isToday }.done)
    }

    @Test
    fun aNewDayMovesTheWeek() = runTest {
        repository.addHabit(habit("Read"))
        val viewModel = observedViewModel()

        dates.value = today.plusDays(2)

        val days = (viewModel.uiState.value.chart as InsightsChart.Days).days
        assertEquals(today.plusDays(2), days.first().date)
        assertTrue(days.first().isToday)
    }

    private fun viewModel(handle: SavedStateHandle) = InsightsViewModel(
        savedStateHandle = handle,
        repository = repository,
        dates = dates,
        firstDayOfWeek = DayOfWeek.MONDAY
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.observedViewModel(handle: SavedStateHandle = SavedStateHandle()): InsightsViewModel {
        val viewModel = viewModel(handle)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }

    private fun habit(name: String) = Habit(
        name = name,
        icon = HabitIcon.READING,
        category = HabitCategory.MIND,
        dailyTarget = 1,
        unit = "times",
        createdOn = today.minusDays(30)
    )

    private suspend fun checkIn(habitId: Long, date: LocalDate) {
        repository.addCheckIn(
            CheckIn(habitId = habitId, date = date, loggedAt = Instant.EPOCH, amount = 1)
        )
    }
}
