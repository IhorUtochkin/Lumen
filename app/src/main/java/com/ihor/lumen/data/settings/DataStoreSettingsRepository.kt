package com.ihor.lumen.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Instant
import java.time.LocalTime

// Settings saved with Preferences DataStore (a small key-value file). Room would be overkill for a few switches.
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val settings: Flow<UserSettings> = dataStore.data
        // If the file can't be read, fall back to the defaults instead of crashing
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }
        .distinctUntilChanged()

    override suspend fun setOnboardingDone(done: Boolean) = edit { it[ONBOARDING_DONE] = done }

    override suspend fun setThemeMode(mode: ThemeMode) = edit { it[THEME_MODE] = mode.name }

    override suspend fun setRemindersEnabled(enabled: Boolean) = edit { it[REMINDERS_ENABLED] = enabled }

    // Stored as minutes since midnight (20:00 = 1200), simpler than saving a time string
    override suspend fun setReminderTime(time: LocalTime) = edit {
        it[REMINDER_MINUTE_OF_DAY] = time.hour * MINUTES_PER_HOUR + time.minute
    }

    override suspend fun setStepCounterEnabled(enabled: Boolean) = edit { it[STEP_COUNTER_ENABLED] = enabled }

    override suspend fun setLightSensorEnabled(enabled: Boolean) = edit { it[LIGHT_SENSOR_ENABLED] = enabled }

    override suspend fun setLastReminderCheck(result: ReminderCheckResult) = edit {
        it[LAST_CHECK_AT] = result.checkedAt.toEpochMilli()
        it[LAST_CHECK_OPEN] = result.openHabits
    }

    private suspend fun edit(transform: (MutablePreferences) -> Unit) {
        dataStore.edit { transform(it) }
    }

    private fun Preferences.toSettings(): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            onboardingDone = this[ONBOARDING_DONE] ?: defaults.onboardingDone,
            themeMode = this[THEME_MODE]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: defaults.themeMode,
            remindersEnabled = this[REMINDERS_ENABLED] ?: defaults.remindersEnabled,
            reminderTime = this[REMINDER_MINUTE_OF_DAY]
                ?.takeIf { it in 0 until MINUTES_PER_DAY }
                ?.let { LocalTime.of(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) }
                ?: defaults.reminderTime,
            stepCounterEnabled = this[STEP_COUNTER_ENABLED] ?: defaults.stepCounterEnabled,
            lightSensorEnabled = this[LIGHT_SENSOR_ENABLED] ?: defaults.lightSensorEnabled,
            lastReminderCheck = this[LAST_CHECK_AT]?.let { at ->
                ReminderCheckResult(Instant.ofEpochMilli(at), this[LAST_CHECK_OPEN] ?: 0)
            }
        )
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
        const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_MINUTE_OF_DAY = intPreferencesKey("reminder_minute_of_day")
        val STEP_COUNTER_ENABLED = booleanPreferencesKey("step_counter_enabled")
        val LIGHT_SENSOR_ENABLED = booleanPreferencesKey("light_sensor_enabled")
        val LAST_CHECK_AT = longPreferencesKey("last_reminder_check_at")
        val LAST_CHECK_OPEN = intPreferencesKey("last_reminder_check_open")
    }
}
