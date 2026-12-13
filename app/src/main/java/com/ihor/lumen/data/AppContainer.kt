package com.ihor.lumen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.ihor.lumen.data.local.LumenDatabase
import com.ihor.lumen.data.sensors.ActivityPermission
import com.ihor.lumen.data.sensors.AndroidLightSensor
import com.ihor.lumen.data.sensors.AndroidStepCounter
import com.ihor.lumen.data.sensors.DataStoreStepStore
import com.ihor.lumen.data.sensors.DefaultSensorRepository
import com.ihor.lumen.data.sensors.SensorRepository
import com.ihor.lumen.data.settings.DataStoreSettingsRepository
import com.ihor.lumen.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

interface AppContainer {
    val habitRepository: HabitRepository
    val photoStore: PhotoStore
    val settingsRepository: SettingsRepository
    val sensorRepository: SensorRepository
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private val Context.stepsDataStore: DataStore<Preferences> by preferencesDataStore(name = "steps")

class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: LumenDatabase by lazy { LumenDatabase.getDatabase(appContext) }

    override val photoStore: PhotoStore by lazy { LocalPhotoStore(appContext) }

    override val habitRepository: HabitRepository by lazy {
        OfflineHabitRepository(database.habitDao(), database.checkInDao(), photoStore)
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext.settingsDataStore)
    }

    override val sensorRepository: SensorRepository by lazy {
        DefaultSensorRepository(
            lightSensor = AndroidLightSensor(appContext),
            stepCounter = AndroidStepCounter(appContext),
            stepStore = DataStoreStepStore(appContext.stepsDataStore),
            stepPermission = ActivityPermission(appContext),
            settingsRepository = settingsRepository,
            habitRepository = habitRepository,
            scope = applicationScope
        )
    }
}
