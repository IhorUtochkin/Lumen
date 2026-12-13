package com.ihor.lumen.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalTime
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStoreSettingsRepositoryTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File(context.cacheDir, "settings-${UUID.randomUUID()}.preferences_pb")
    private val jobs = mutableListOf<Job>()

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        file.delete()
    }

    @Test
    fun startsWithTheDefaults() = runTest {
        assertEquals(UserSettings(), repository().settings.first())
    }

    @Test
    fun savesEverySetting() = runTest {
        val repository = repository()

        repository.setOnboardingDone(true)
        repository.setThemeMode(ThemeMode.ADAPTIVE)
        repository.setRemindersEnabled(false)
        repository.setReminderTime(LocalTime.of(6, 45))
        repository.setStepCounterEnabled(false)
        repository.setLightSensorEnabled(false)

        assertEquals(
            UserSettings(
                onboardingDone = true,
                themeMode = ThemeMode.ADAPTIVE,
                remindersEnabled = false,
                reminderTime = LocalTime.of(6, 45),
                stepCounterEnabled = false,
                lightSensorEnabled = false
            ),
            repository.settings.first()
        )
    }

    @Test
    fun settingsSurviveARestart() = runTest {
        repository().apply {
            setThemeMode(ThemeMode.DARK)
            setReminderTime(LocalTime.of(21, 30))
        }
        jobs.removeAt(0).cancelAndJoin()

        val restored = repository().settings.first()

        assertEquals(ThemeMode.DARK, restored.themeMode)
        assertEquals(LocalTime.of(21, 30), restored.reminderTime)
    }

    private fun repository(): DataStoreSettingsRepository {
        val job = Job()
        jobs += job
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file }
        )
        return DataStoreSettingsRepository(dataStore)
    }
}
