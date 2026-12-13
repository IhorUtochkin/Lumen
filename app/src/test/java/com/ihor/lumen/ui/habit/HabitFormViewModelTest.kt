package com.ihor.lumen.ui.habit

import androidx.lifecycle.SavedStateHandle
import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

class HabitFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = LocalDateTime.of(2026, 3, 11, 9, 30)
    private val today = now.toLocalDate()
    private val clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val repository = FakeHabitRepository()

    @Test
    fun newHabitStartsWithDefaults() {
        val viewModel = newHabitViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertFalse(state.isLoading)
        assertEquals(HabitForm(), state.form)
        assertTrue(state.errors.isEmpty())
    }

    @Test
    fun reminderTimeComesFromSettings() {
        val reminderTimes = MutableStateFlow(LocalTime.of(7, 45))
        val viewModel = HabitFormViewModel(SavedStateHandle(), repository, clock, reminderTimes)
        assertEquals(LocalTime.of(7, 45), viewModel.uiState.value.reminderTime)

        reminderTimes.value = LocalTime.of(21, 30)

        assertEquals(LocalTime.of(21, 30), viewModel.uiState.value.reminderTime)
    }

    @Test
    fun savingBlankNameShowsErrorAndSavesNothing() = runTest {
        val viewModel = newHabitViewModel()

        viewModel.save()

        val state = viewModel.uiState.value
        assertEquals(setOf(FormError.NAME_REQUIRED), state.errors)
        assertFalse(state.isFinished)
        assertTrue(repository.habits.isEmpty())
    }

    @Test
    fun errorsClearAsTheFormIsFixed() {
        val viewModel = newHabitViewModel()
        viewModel.save()

        viewModel.updateName("Read")

        assertTrue(viewModel.uiState.value.errors.isEmpty())
    }

    @Test
    fun errorsStayHiddenUntilFirstSave() {
        val viewModel = newHabitViewModel()

        viewModel.updateTarget("0")

        assertTrue(viewModel.uiState.value.errors.isEmpty())
    }

    @Test
    fun targetKeepsDigitsOnly() {
        val viewModel = newHabitViewModel()

        viewModel.updateTarget("1a2-b")
        assertEquals("12", viewModel.uiState.value.form.target)

        viewModel.updateTarget("12345678")
        assertEquals("123456", viewModel.uiState.value.form.target)
    }

    @Test
    fun zeroOrEmptyTargetIsInvalid() {
        assertEquals(setOf(FormError.TARGET_INVALID), HabitForm(name = "Read", target = "0").validate())
        assertEquals(setOf(FormError.TARGET_INVALID), HabitForm(name = "Read", target = "").validate())
    }

    @Test
    fun habitNeedsAtLeastOneDay() {
        val viewModel = newHabitViewModel()
        viewModel.updateName("Read")
        DayOfWeek.entries.forEach(viewModel::toggleDay)

        viewModel.save()

        assertEquals(setOf(FormError.DAYS_REQUIRED), viewModel.uiState.value.errors)
    }

    @Test
    fun longNamesAreCut() {
        val viewModel = newHabitViewModel()

        viewModel.updateName("x".repeat(60))

        assertEquals(HabitForm.MAX_NAME_LENGTH, viewModel.uiState.value.form.name.length)
    }

    @Test
    fun saveAddsTrimmedHabitCreatedToday() = runTest {
        val viewModel = newHabitViewModel()
        viewModel.updateName("  Read 10 pages  ")
        viewModel.selectIcon(HabitIcon.READING)
        viewModel.selectCategory(HabitCategory.MIND)
        viewModel.updateTarget("10")
        viewModel.updateUnit(" pages ")
        viewModel.toggleDay(DayOfWeek.SUNDAY)
        viewModel.setReminder(false)

        viewModel.save()

        val habit = repository.habits.single()
        assertEquals("Read 10 pages", habit.name)
        assertEquals(HabitIcon.READING, habit.icon)
        assertEquals(HabitCategory.MIND, habit.category)
        assertEquals(10, habit.dailyTarget)
        assertEquals("pages", habit.unit)
        assertEquals(DayOfWeek.entries.toSet() - DayOfWeek.SUNDAY, habit.repeatDays)
        assertFalse(habit.reminderEnabled)
        assertEquals(today, habit.createdOn)
        assertTrue(viewModel.uiState.value.isFinished)
    }

    @Test
    fun editLoadsTheHabitIntoTheForm() = runTest {
        val id = repository.addHabit(walkHabit())

        val viewModel = editViewModel(id)

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertFalse(state.isLoading)
        assertEquals("Walk", state.form.name)
        assertEquals("8000", state.form.target)
        assertEquals(HabitIcon.WALK, state.form.icon)
    }

    @Test
    fun editUpdatesTheSameHabitAndKeepsItsHistory() = runTest {
        val id = repository.addHabit(walkHabit())
        val viewModel = editViewModel(id)

        viewModel.updateName("Evening walk")
        viewModel.updateTarget("6000")
        viewModel.save()

        val habit = repository.habits.single()
        assertEquals(id, habit.id)
        assertEquals("Evening walk", habit.name)
        assertEquals(6000, habit.dailyTarget)
        assertEquals(today.minusDays(40), habit.createdOn)
        assertEquals(HabitTracking.STEP_COUNTER, habit.tracking)
        assertTrue(viewModel.uiState.value.isFinished)
    }

    @Test
    fun editOfMissingHabitClosesTheForm() {
        val viewModel = editViewModel(99L)

        assertTrue(viewModel.uiState.value.isFinished)
    }

    @Test
    fun saveIsIgnoredOnceFinished() = runTest {
        val viewModel = newHabitViewModel()
        viewModel.updateName("Read")

        viewModel.save()
        viewModel.save()

        assertEquals(1, repository.habits.size)
    }

    private fun newHabitViewModel() = HabitFormViewModel(SavedStateHandle(), repository, clock)

    private fun editViewModel(id: Long) = HabitFormViewModel(
        SavedStateHandle(mapOf(HabitFormViewModel.HABIT_ID_KEY to id)),
        repository,
        clock
    )

    private fun walkHabit() = Habit(
        name = "Walk",
        icon = HabitIcon.WALK,
        category = HabitCategory.FITNESS,
        dailyTarget = 8000,
        unit = "steps",
        tracking = HabitTracking.STEP_COUNTER,
        createdOn = today.minusDays(40)
    )
}
