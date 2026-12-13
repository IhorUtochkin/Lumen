package com.ihor.lumen.ui.settings

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.settings.ThemeMode
import com.ihor.lumen.data.settings.UserSettings
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.FakePermissionStatus
import com.ihor.lumen.testing.FakeReminderScheduler
import com.ihor.lumen.testing.FakeSensorRepository
import com.ihor.lumen.testing.FakeSettingsRepository
import com.ihor.lumen.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.LocalDate
import java.time.LocalTime

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settingsRepository = FakeSettingsRepository()
    private val habitRepository = FakeHabitRepository()
    private val sensorRepository = FakeSensorRepository()
    private val reminderScheduler = FakeReminderScheduler()
    private val notificationPermission = FakePermissionStatus()

    @Test
    fun startsInLoadingState() {
        val viewModel = SettingsViewModel(
            settingsRepository,
            habitRepository,
            sensorRepository,
            reminderScheduler,
            notificationPermission
        )

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun showsTheSavedSettings() = runTest {
        val viewModel = observedViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(UserSettings(), state.settings)
        assertEquals(ThemeMode.SYSTEM, state.settings.themeMode)
        assertEquals(LocalTime.of(20, 0), state.settings.reminderTime)
    }

    @Test
    fun changesAreSavedAndShown() = runTest {
        val viewModel = observedViewModel()

        viewModel.setThemeMode(ThemeMode.ADAPTIVE)
        viewModel.setRemindersEnabled(false)
        viewModel.setReminderTime(LocalTime.of(7, 30))
        viewModel.setStepCounterEnabled(false)
        viewModel.setLightSensorEnabled(false)

        val expected = UserSettings(
            themeMode = ThemeMode.ADAPTIVE,
            remindersEnabled = false,
            reminderTime = LocalTime.of(7, 30),
            stepCounterEnabled = false,
            lightSensorEnabled = false
        )
        assertEquals(expected, settingsRepository.current)
        assertEquals(expected, viewModel.uiState.value.settings)
    }

    @Test
    fun deletingAllDataEmptiesTheRepositoryAndReportsIt() = runTest {
        habitRepository.addHabit(
            Habit(
                name = "Read",
                icon = HabitIcon.READING,
                category = HabitCategory.MIND,
                dailyTarget = 1,
                unit = "",
                repeatDays = DayOfWeek.entries.toSet(),
                createdOn = LocalDate.of(2026, 12, 1)
            )
        )
        val viewModel = observedViewModel()

        viewModel.deleteAllData()

        assertTrue(habitRepository.habits.isEmpty())
        assertTrue(viewModel.uiState.value.dataDeleted)

        viewModel.dataDeletedShown()

        assertFalse(viewModel.uiState.value.dataDeleted)
    }

    @Test
    fun showsLiveSensorReadings() = runTest {
        val viewModel = observedViewModel()

        sensorRepository.lux.value = 12f
        sensorRepository.stepsToday.value = 6240

        val state = viewModel.uiState.value
        assertEquals(12f, state.lux)
        assertEquals(6240, state.stepsToday)
        assertTrue(state.hasLightSensor)
        assertTrue(state.stepPermissionGranted)
    }

    @Test
    fun permissionRefreshIsShown() = runTest {
        val viewModel = observedViewModel()
        sensorRepository.setPermission(false)
        assertFalse(viewModel.uiState.value.stepPermissionGranted)

        sensorRepository.permissionOnRefresh = true
        viewModel.refreshStepPermission()

        assertEquals(1, sensorRepository.refreshCount)
        assertTrue(viewModel.uiState.value.stepPermissionGranted)
    }

    @Test
    fun runNowAsksTheScheduler() = runTest {
        val viewModel = observedViewModel()

        viewModel.runReminderCheckNow()

        assertEquals(1, reminderScheduler.runNowCount)
    }

    @Test
    fun notificationPermissionIsShownAndRefreshed() = runTest {
        notificationPermission.granted.value = false
        val viewModel = observedViewModel()
        assertFalse(viewModel.uiState.value.notificationsGranted)

        notificationPermission.grantOnRefresh = true
        viewModel.refreshNotificationPermission()

        assertTrue(viewModel.uiState.value.notificationsGranted)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.observedViewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(
            settingsRepository,
            habitRepository,
            sensorRepository,
            reminderScheduler,
            notificationPermission
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }
}
