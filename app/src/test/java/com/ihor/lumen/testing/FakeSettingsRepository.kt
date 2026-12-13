package com.ihor.lumen.testing

import com.ihor.lumen.data.settings.ReminderCheckResult
import com.ihor.lumen.data.settings.SettingsRepository
import com.ihor.lumen.data.settings.ThemeMode
import com.ihor.lumen.data.settings.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalTime

class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {

    private val state = MutableStateFlow(initial)

    override val settings: StateFlow<UserSettings> = state

    val current: UserSettings get() = state.value

    override suspend fun setOnboardingDone(done: Boolean) = state.update { it.copy(onboardingDone = done) }

    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }

    override suspend fun setRemindersEnabled(enabled: Boolean) = state.update { it.copy(remindersEnabled = enabled) }

    override suspend fun setReminderTime(time: LocalTime) = state.update { it.copy(reminderTime = time) }

    override suspend fun setStepCounterEnabled(enabled: Boolean) =
        state.update { it.copy(stepCounterEnabled = enabled) }

    override suspend fun setLightSensorEnabled(enabled: Boolean) =
        state.update { it.copy(lightSensorEnabled = enabled) }

    override suspend fun setLastReminderCheck(result: ReminderCheckResult) =
        state.update { it.copy(lastReminderCheck = result) }
}
