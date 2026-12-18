package com.ihor.lumen.data.settings

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalTime

// ADAPTIVE is the light sensor one: dark when the room is dark
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ADAPTIVE;

    fun isDark(systemDark: Boolean, lowLight: Boolean?): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
        // No light reading yet (or no sensor)? Then just follow the phone's own setting
        ADAPTIVE -> lowLight ?: systemDark
    }
}

data class UserSettings(
    val onboardingDone: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val remindersEnabled: Boolean = true,
    val reminderTime: LocalTime = DEFAULT_REMINDER_TIME,
    val stepCounterEnabled: Boolean = true,
    val lightSensorEnabled: Boolean = true,
    val lastReminderCheck: ReminderCheckResult? = null
) {
    companion object {
        // 8pm by default, late enough in the day to catch anything you haven't done yet
        val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(20, 0)
    }
}

data class ReminderCheckResult(val checkedAt: Instant, val openHabits: Int)

interface SettingsRepository {
    val settings: Flow<UserSettings>

    suspend fun setOnboardingDone(done: Boolean)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setRemindersEnabled(enabled: Boolean)

    suspend fun setReminderTime(time: LocalTime)

    suspend fun setStepCounterEnabled(enabled: Boolean)

    suspend fun setLightSensorEnabled(enabled: Boolean)

    suspend fun setLastReminderCheck(result: ReminderCheckResult)
}
