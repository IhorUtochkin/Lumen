package com.ihor.lumen.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.FakeSensorRepository
import com.ihor.lumen.testing.FakeSettingsRepository
import com.ihor.lumen.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset

class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 3, 11)
    private val clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val savedStateHandle = SavedStateHandle()
    private val settingsRepository = FakeSettingsRepository()
    private val habitRepository = FakeHabitRepository()
    private val sensorRepository = FakeSensorRepository()

    @Test
    fun startsWithTheDefaultPicks() = runTest {
        val state = observedViewModel().uiState.value

        assertEquals(StarterHabit.DEFAULT_PICKS, state.picks)
        assertTrue(state.hasStepCounter)
    }

    @Test
    fun togglingAddsAndRemovesPicks() = runTest {
        val viewModel = observedViewModel()

        viewModel.togglePick(StarterHabit.DRINK_WATER)
        viewModel.togglePick(StarterHabit.MEDITATE)

        assertEquals(
            setOf(StarterHabit.WALK, StarterHabit.READ, StarterHabit.MEDITATE),
            viewModel.uiState.value.picks
        )
    }

    @Test
    fun picksSurviveProcessDeath() = runTest {
        observedViewModel().togglePick(StarterHabit.STRETCH)

        val restored = observedViewModel()

        assertTrue(StarterHabit.STRETCH in restored.uiState.value.picks)
    }

    @Test
    fun getStartedAddsThePickedHabitsAndFinishes() = runTest {
        val viewModel = observedViewModel()

        viewModel.getStarted { res -> "text-$res" }

        val habits = habitRepository.habits
        assertEquals(3, habits.size)
        val walk = habits.single { it.icon == StarterHabit.WALK.icon }
        assertEquals(HabitTracking.STEP_COUNTER, walk.tracking)
        assertEquals(8_000, walk.dailyTarget)
        assertEquals(today, walk.createdOn)
        assertEquals("text-${StarterHabit.WALK.nameRes}", walk.name)
        assertTrue(settingsRepository.settings.first().onboardingDone)
        assertTrue(viewModel.uiState.value.isSaving)
    }

    @Test
    fun skipFinishesWithoutHabits() = runTest {
        val viewModel = observedViewModel()

        viewModel.skip()

        assertTrue(habitRepository.habits.isEmpty())
        assertTrue(settingsRepository.settings.first().onboardingDone)
    }

    @Test
    fun secondTapIsIgnored() = runTest {
        val viewModel = observedViewModel()

        viewModel.getStarted { "x" }
        viewModel.getStarted { "x" }

        assertEquals(3, habitRepository.habits.size)
    }

    @Test
    fun allowingStepsRefreshesThePermission() = runTest {
        sensorRepository.setPermission(false)
        val viewModel = observedViewModel()
        assertFalse(viewModel.uiState.value.stepPermissionGranted)

        viewModel.refreshStepPermission()

        assertTrue(viewModel.uiState.value.stepPermissionGranted)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.observedViewModel(): OnboardingViewModel {
        val viewModel = OnboardingViewModel(
            savedStateHandle = savedStateHandle,
            settingsRepository = settingsRepository,
            habitRepository = habitRepository,
            sensorRepository = sensorRepository,
            clock = clock
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }
}
