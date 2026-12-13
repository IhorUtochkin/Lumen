package com.ihor.lumen.ui.today

import com.ihor.lumen.data.model.CheckIn
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.MainDispatcherRule
import com.ihor.lumen.ui.components.MascotMood
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import java.time.ZoneOffset

class TodayViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = LocalDateTime.of(2026, 3, 11, 9, 30)
    private val today = now.toLocalDate()
    private val clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val moments = MutableStateFlow(now)
    private val repository = FakeHabitRepository()
    private val stepsToday = MutableStateFlow<Int?>(null)
    private val lowLight = MutableStateFlow<Boolean?>(null)

    @Test
    fun startsInLoadingState() {
        val viewModel = TodayViewModel(repository, clock, moments)

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun noHabitsShowsWelcome() = runTest {
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.hasHabits)
        assertEquals(today, state.date)
        assertEquals(PartOfDay.MORNING, state.partOfDay)
        assertEquals(LumiMessage.NoHabits, state.message)
    }

    @Test
    fun listsOnlyHabitsScheduledToday() = runTest {
        repository.addHabit(habit("Water"))
        repository.addHabit(habit("Gym", repeatDays = setOf(today.dayOfWeek.plus(1))))
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertTrue(state.hasHabits)
        assertEquals(listOf("Water"), state.habits.map { it.habit.name })
    }

    @Test
    fun restDayWhenNothingIsScheduledToday() = runTest {
        repository.addHabit(habit("Gym", repeatDays = setOf(today.dayOfWeek.plus(1))))
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertTrue(state.hasHabits)
        assertEquals(0, state.totalCount)
        assertEquals(LumiMessage.RestDay, state.message)
    }

    @Test
    fun countsDoneHabitsAndHowManyAreLeft() = runTest {
        val water = repository.addHabit(habit("Water", target = 8))
        repository.addHabit(habit("Read"))
        repository.addHabit(habit("Walk"))
        checkIn(water, amount = 8)
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertEquals(1, state.doneCount)
        assertEquals(3, state.totalCount)
        assertEquals(LumiMessage.ToGo(2), state.message)
        assertEquals(MascotMood.HAPPY, state.mood)
    }

    @Test
    fun partialProgressIsNotDone() = runTest {
        val water = repository.addHabit(habit("Water", target = 8))
        checkIn(water, amount = 5)
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertEquals(0, state.doneCount)
        assertEquals(5, state.habits.single().stats.todayAmount)
        assertEquals(LumiMessage.LetsStart, state.message)
    }

    @Test
    fun allDoneMakesLumiCheer() = runTest {
        val water = repository.addHabit(habit("Water"))
        val read = repository.addHabit(habit("Read"))
        checkIn(water)
        checkIn(read)
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertEquals(LumiMessage.AllDone, state.message)
        assertEquals(MascotMood.CHEERING, state.mood)
    }

    @Test
    fun weekLongStreakMakesLumiGlow() = runTest {
        val read = repository.addHabit(habit("Read"))
        repository.addHabit(habit("Walk"))
        for (daysAgo in 1L..7L) checkIn(read, date = today.minusDays(daysAgo))
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertEquals(7, state.streakDays)
        assertEquals(MascotMood.GLOWING, state.mood)
    }

    @Test
    fun toggleDoneLogsWhatIsLeftOfTheTarget() = runTest {
        val water = repository.addHabit(habit("Water", target = 8))
        checkIn(water, amount = 6)
        val viewModel = observedViewModel()

        viewModel.toggleDone(viewModel.uiState.value.habits.single())

        val saved = viewModel.savedCheckIn.value
        assertEquals(2, saved?.amount)
        assertEquals(today, saved?.date)
        val stats = viewModel.uiState.value.habits.single().stats
        assertTrue(stats.doneToday)
        assertEquals(8, stats.todayAmount)
    }

    @Test
    fun toggleDoneOnFinishedHabitClearsOnlyToday() = runTest {
        val read = repository.addHabit(habit("Read"))
        checkIn(read, date = today.minusDays(1))
        checkIn(read)
        val viewModel = observedViewModel()

        viewModel.toggleDone(viewModel.uiState.value.habits.single())

        val stats = viewModel.uiState.value.habits.single().stats
        assertFalse(stats.doneToday)
        assertEquals(0, stats.todayAmount)
        assertEquals(1, stats.currentStreak)
        assertNull(viewModel.savedCheckIn.value)
    }

    @Test
    fun undoRemovesTheSavedCheckIn() = runTest {
        repository.addHabit(habit("Read"))
        val viewModel = observedViewModel()
        viewModel.toggleDone(viewModel.uiState.value.habits.single())

        viewModel.undoCheckIn(viewModel.savedCheckIn.value!!)

        assertFalse(viewModel.uiState.value.habits.single().stats.doneToday)
        assertTrue(repository.checkIns.isEmpty())
        assertNull(viewModel.savedCheckIn.value)
    }

    @Test
    fun followsTheClockIntoANewDay() = runTest {
        val read = repository.addHabit(habit("Read"))
        checkIn(read)
        val viewModel = observedViewModel()
        assertEquals(1, viewModel.uiState.value.doneCount)

        moments.value = now.plusDays(1).withHour(20)

        val state = viewModel.uiState.value
        assertEquals(today.plusDays(1), state.date)
        assertEquals(PartOfDay.EVENING, state.partOfDay)
        assertEquals(0, state.doneCount)
        assertEquals(1, state.streakDays)
    }

    @Test
    fun stepsCardUsesTheStepHabitTarget() = runTest {
        repository.addHabit(habit("Walk", target = 8000).copy(tracking = HabitTracking.STEP_COUNTER))
        val viewModel = observedViewModel()
        assertNull(viewModel.uiState.value.steps)

        stepsToday.value = 6240

        assertEquals(StepsToday(steps = 6240, target = 8000), viewModel.uiState.value.steps)
    }

    @Test
    fun stepsCardWithoutStepHabitHasNoTarget() = runTest {
        repository.addHabit(habit("Water"))
        stepsToday.value = 120

        val viewModel = observedViewModel()

        assertEquals(StepsToday(steps = 120, target = null), viewModel.uiState.value.steps)
    }

    @Test
    fun lowLightMakesLumiSleepy() = runTest {
        repository.addHabit(habit("Water"))
        repository.addHabit(habit("Read"))
        val viewModel = observedViewModel()

        lowLight.value = true

        val state = viewModel.uiState.value
        assertTrue(state.lowLight)
        assertEquals(MascotMood.SLEEPY, state.mood)
        assertEquals(LumiMessage.WindDown(2), state.message)

        lowLight.value = false

        assertEquals(MascotMood.HAPPY, viewModel.uiState.value.mood)
        assertEquals(LumiMessage.LetsStart, viewModel.uiState.value.message)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.observedViewModel(): TodayViewModel {
        val viewModel = TodayViewModel(repository, clock, moments, stepsToday, lowLight)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }

    private fun habit(
        name: String,
        target: Int = 1,
        repeatDays: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    ) = Habit(
        name = name,
        icon = HabitIcon.WATER,
        category = HabitCategory.HEALTH,
        dailyTarget = target,
        unit = "times",
        repeatDays = repeatDays,
        createdOn = today.minusDays(30)
    )

    private suspend fun checkIn(habitId: Long, date: LocalDate = today, amount: Int = 1) {
        repository.addCheckIn(
            CheckIn(habitId = habitId, date = date, loggedAt = clock.instant(), amount = amount)
        )
    }
}
