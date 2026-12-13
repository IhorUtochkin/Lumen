package com.ihor.lumen.data.sensors

import com.ihor.lumen.data.model.Habit
import com.ihor.lumen.data.model.HabitCategory
import com.ihor.lumen.data.model.HabitIcon
import com.ihor.lumen.data.model.HabitTracking
import com.ihor.lumen.testing.FakeHabitRepository
import com.ihor.lumen.testing.FakeSettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.plus
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultSensorRepositoryTest {

    private val today = LocalDate.of(2026, 3, 11)
    private val clock = Clock.fixed(
        LocalDateTime.of(today, LocalTime.NOON).toInstant(ZoneOffset.UTC),
        ZoneOffset.UTC
    )
    private val lightSensor = FakeLightSensor()
    private val stepCounter = FakeStepCounter()
    private val stepStore = InMemoryStepStore()
    private val stepPermission = FakeStepPermission()
    private val settingsRepository = FakeSettingsRepository()
    private val habitRepository = FakeHabitRepository()

    @Test
    fun luxFollowsTheSensorWhileEnabled() = runTest {
        val repository = repository()
        val readings = mutableListOf<Float?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.lux.collect { readings += it }
        }

        lightSensor.emit(250f)
        settingsRepository.setLightSensorEnabled(false)

        assertEquals(listOf(250f, null), readings)
    }

    @Test
    fun lowLightUsesHysteresis() = runTest {
        val repository = repository()
        val states = mutableListOf<Boolean?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.lowLight.collect { states += it }
        }

        lightSensor.emit(5f)
        lightSensor.emit(30f)
        lightSensor.emit(80f)

        assertEquals(listOf(null, true, false), states)
    }

    @Test
    fun stepsAreNullWithoutPermission() = runTest {
        stepPermission.granted.value = false
        val repository = repository()

        assertNull(repository.stepsToday.first())
    }

    @Test
    fun trackingRecordsStepsAndSyncsHabits() = runTest {
        val habitId = habitRepository.addHabit(
            Habit(
                name = "Walk",
                icon = HabitIcon.WALK,
                category = HabitCategory.FITNESS,
                dailyTarget = 8000,
                unit = "steps",
                tracking = HabitTracking.STEP_COUNTER,
                createdOn = today
            )
        )
        val repository = repository()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.trackSteps() }

        stepCounter.emit(10_000)
        advanceTimeBy(SYNC_MILLIS + 1)
        stepCounter.emit(10_400)
        advanceTimeBy(SYNC_MILLIS + 1)

        assertEquals(400, repository.stepsToday.first())
        val checkIn = habitRepository.checkIns.single { it.habitId == habitId }
        assertEquals(400, checkIn.amount)
        assertEquals(today, checkIn.date)
    }

    @Test
    fun stepsAreNotTrackedWhenSwitchedOff() = runTest {
        settingsRepository.setStepCounterEnabled(false)
        val repository = repository()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.trackSteps() }

        stepCounter.emit(10_000)

        assertNull(stepStore.tally.first())
        assertNull(repository.stepsToday.first())
    }

    private fun TestScope.repository() = DefaultSensorRepository(
        lightSensor = lightSensor,
        stepCounter = stepCounter,
        stepStore = stepStore,
        stepPermission = stepPermission,
        settingsRepository = settingsRepository,
        habitRepository = habitRepository,
        scope = backgroundScope + UnconfinedTestDispatcher(testScheduler),
        clock = clock,
        syncIntervalMillis = SYNC_MILLIS
    )

    private class FakeLightSensor : LightSensor {
        private val values = MutableSharedFlow<Float>(replay = 1)
        override val isAvailable = true
        override fun readings(): Flow<Float> = values
        suspend fun emit(lux: Float) = values.emit(lux)
    }

    private class FakeStepCounter : StepCounter {
        private val values = MutableSharedFlow<Long>(replay = 1)
        override val isAvailable = true
        override fun counts(): Flow<Long> = values
        suspend fun emit(counter: Long) = values.emit(counter)
    }

    private class FakeStepPermission : PermissionStatus {
        override val granted = MutableStateFlow(true)
        override fun refresh() = Unit
    }

    private class InMemoryStepStore : StepStore {
        private val state = MutableStateFlow<StepTally?>(null)
        override val tally: StateFlow<StepTally?> = state
        override suspend fun record(counter: Long, today: LocalDate): StepTally =
            StepTally.next(state.value, counter, today).also { state.value = it }
    }

    private companion object {
        const val SYNC_MILLIS = 2_000L
    }
}
