package com.ihor.lumen.data.sensors

import com.ihor.lumen.data.HabitRepository
import com.ihor.lumen.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.shareIn
import java.time.Clock
import java.time.LocalDate

interface SensorRepository {
    val hasLightSensor: Boolean
    val hasStepCounter: Boolean
    val lux: Flow<Float?>
    val lowLight: Flow<Boolean?>
    val stepPermissionGranted: StateFlow<Boolean>
    val stepsToday: Flow<Int?>

    fun refreshStepPermission()

    suspend fun trackSteps()
}

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultSensorRepository(
    private val lightSensor: LightSensor,
    private val stepCounter: StepCounter,
    private val stepStore: StepStore,
    private val stepPermission: PermissionStatus,
    settingsRepository: SettingsRepository,
    private val habitRepository: HabitRepository,
    scope: CoroutineScope,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val syncIntervalMillis: Long = SYNC_INTERVAL_MILLIS
) : SensorRepository {

    override val hasLightSensor: Boolean get() = lightSensor.isAvailable

    override val hasStepCounter: Boolean get() = stepCounter.isAvailable

    override val stepPermissionGranted: StateFlow<Boolean> = stepPermission.granted

    override val lux: Flow<Float?> = settingsRepository.settings
        .map { it.lightSensorEnabled && lightSensor.isAvailable }
        .distinctUntilChanged()
        .flatMapLatest { active -> if (active) lightSensor.readings() else flowOf(null) }
        .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)

    override val lowLight: Flow<Boolean?> = lux
        .scan(null as Boolean?) { wasLow, reading -> reading?.let { LightLevel.isLow(wasLow, it) } }
        .distinctUntilChanged()

    private val stepTracking: Flow<Boolean> = combine(
        settingsRepository.settings.map { it.stepCounterEnabled },
        stepPermission.granted
    ) { enabled, granted -> enabled && granted && stepCounter.isAvailable }
        .distinctUntilChanged()

    override val stepsToday: Flow<Int?> = combine(stepTracking, stepStore.tally) { tracking, tally ->
        if (tracking) tally?.takeIf { it.day == LocalDate.now(clock) }?.steps ?: 0 else null
    }.distinctUntilChanged()

    override fun refreshStepPermission() = stepPermission.refresh()

    override suspend fun trackSteps() {
        stepTracking
            .flatMapLatest { active -> if (active) stepCounter.counts() else emptyFlow() }
            .conflate()
            .collect { counter ->
                val tally = stepStore.record(counter, LocalDate.now(clock))
                habitRepository.syncSteps(tally.day, tally.steps, clock.instant())
                delay(syncIntervalMillis)
            }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val SYNC_INTERVAL_MILLIS = 2_000L
    }
}
