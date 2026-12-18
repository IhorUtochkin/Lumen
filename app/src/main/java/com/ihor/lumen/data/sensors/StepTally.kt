package com.ihor.lumen.data.sensors

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

// The step sensor only gives "steps since reboot", so we save the last raw value and add the difference each time:
// - very first reading: just remember it, 0 steps so far
// - counter smaller than last time: the phone was rebooted and the counter started again from 0
// - new day: today starts with only the steps since the last reading (0 if that was days ago)
data class StepTally(val day: LocalDate, val steps: Int, val lastCounter: Long) {

    companion object {
        fun next(previous: StepTally?, counter: Long, today: LocalDate): StepTally {
            if (previous == null) return StepTally(today, 0, counter)
            val walked = if (counter >= previous.lastCounter) counter - previous.lastCounter else counter
            val steps = when (previous.day) {
                today -> previous.steps + walked
                today.minusDays(1) -> walked
                else -> 0L
            }
            return StepTally(today, steps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), counter)
        }
    }
}

interface StepStore {
    val tally: Flow<StepTally?>

    suspend fun record(counter: Long, today: LocalDate): StepTally
}

// Saved in DataStore so the count survives the app being closed
class DataStoreStepStore(private val dataStore: DataStore<Preferences>) : StepStore {

    override val tally: Flow<StepTally?> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toTally() }
        .distinctUntilChanged()

    override suspend fun record(counter: Long, today: LocalDate): StepTally {
        lateinit var recorded: StepTally
        dataStore.edit { preferences ->
            recorded = StepTally.next(preferences.toTally(), counter, today)
            preferences[DAY] = recorded.day.toEpochDay()
            preferences[STEPS] = recorded.steps
            preferences[LAST_COUNTER] = recorded.lastCounter
        }
        return recorded
    }

    private fun Preferences.toTally(): StepTally? {
        val day = this[DAY] ?: return null
        return StepTally(
            day = LocalDate.ofEpochDay(day),
            steps = this[STEPS] ?: 0,
            lastCounter = this[LAST_COUNTER] ?: 0L
        )
    }

    private companion object {
        val DAY = longPreferencesKey("day")
        val STEPS = intPreferencesKey("steps")
        val LAST_COUNTER = longPreferencesKey("last_counter")
    }
}
