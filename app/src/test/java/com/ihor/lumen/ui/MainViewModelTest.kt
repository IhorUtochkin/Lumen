package com.ihor.lumen.ui

import com.ihor.lumen.data.settings.ThemeMode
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settingsRepository = FakeSettingsRepository()
    private val sensorRepository = FakeSensorRepository()

    @Test
    fun startsLoading() {
        val viewModel = MainViewModel(settingsRepository, sensorRepository)

        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun showsTheSavedTheme() = runTest {
        settingsRepository.setThemeMode(ThemeMode.DARK)
        settingsRepository.setOnboardingDone(true)

        val state = observedViewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertTrue(state.onboardingDone)
    }

    @Test
    fun lowLightIsOnlyUsedByAdaptive() = runTest {
        sensorRepository.lowLight.value = true
        val viewModel = observedViewModel()
        assertNull(viewModel.uiState.value.lowLight)

        settingsRepository.setThemeMode(ThemeMode.ADAPTIVE)
        assertEquals(true, viewModel.uiState.value.lowLight)
        assertTrue(ThemeMode.ADAPTIVE.isDark(systemDark = false, lowLight = viewModel.uiState.value.lowLight))

        sensorRepository.lowLight.value = false
        assertFalse(ThemeMode.ADAPTIVE.isDark(systemDark = true, lowLight = viewModel.uiState.value.lowLight))
    }

    @Test
    fun refreshesStepPermission() {
        val viewModel = MainViewModel(settingsRepository, sensorRepository)

        viewModel.refreshStepPermission()

        assertEquals(1, sensorRepository.refreshCount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.observedViewModel(): MainViewModel {
        val viewModel = MainViewModel(settingsRepository, sensorRepository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }
}
