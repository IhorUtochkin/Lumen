package com.ihor.lumen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.WorkManager
import com.ihor.lumen.data.local.LumenDatabase
import com.ihor.lumen.data.reminders.AndroidReminderNotifier
import com.ihor.lumen.data.reminders.ReminderCheck
import com.ihor.lumen.data.reminders.ReminderScheduler
import com.ihor.lumen.data.reminders.WorkManagerReminderScheduler
import com.ihor.lumen.data.sensors.AndroidLightSensor
import com.ihor.lumen.data.sensors.AndroidStepCounter
import com.ihor.lumen.data.sensors.AppPermission
import com.ihor.lumen.data.sensors.DataStoreStepStore
import com.ihor.lumen.data.sensors.DefaultSensorRepository
import com.ihor.lumen.data.sensors.PermissionStatus
import com.ihor.lumen.data.sensors.SensorRepository
import com.ihor.lumen.data.sensors.activityRecognitionPermission
import com.ihor.lumen.data.sensors.postNotificationsPermission
import com.ihor.lumen.data.settings.DataStoreSettingsRepository
import com.ihor.lumen.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

// Manual dependency injection (same idea as in the Android codelabs).
// Everything is created here once and the ViewModels get it through AppViewModelProvider.
// ViewModels only see the interfaces, so the tests can swap in fakes.
interface AppContainer {
    val habitRepository: HabitRepository
    val photoStore: PhotoStore
    val settingsRepository: SettingsRepository
    val sensorRepository: SensorRepository
    val notificationPermission: PermissionStatus
    val reminderScheduler: ReminderScheduler
    val reminderCheck: ReminderCheck
}

// Two separate DataStore files: one for user settings, one for the step counter's daily tally
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private val Context.stepsDataStore: DataStore<Preferences> by preferencesDataStore(name = "steps")

class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // `by lazy` = nothing gets created until something actually asks for it
    private val database: LumenDatabase by lazy { LumenDatabase.getDatabase(appContext) }

    override val photoStore: PhotoStore by lazy { LocalPhotoStore(appContext) }

    override val habitRepository: HabitRepository by lazy {
        OfflineHabitRepository(database.habitDao(), database.checkInDao(), photoStore)
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext.settingsDataStore)
    }

    override val notificationPermission: PermissionStatus by lazy {
        AppPermission(appContext, postNotificationsPermission())
    }

    val reminderNotifier: AndroidReminderNotifier by lazy { AndroidReminderNotifier(appContext) }

    override val reminderScheduler: ReminderScheduler by lazy {
        WorkManagerReminderScheduler(WorkManager.getInstance(appContext))
    }

    override val reminderCheck: ReminderCheck by lazy {
        ReminderCheck(habitRepository, settingsRepository, reminderNotifier)
    }

    override val sensorRepository: SensorRepository by lazy {
        DefaultSensorRepository(
            lightSensor = AndroidLightSensor(appContext),
            stepCounter = AndroidStepCounter(appContext),
            stepStore = DataStoreStepStore(appContext.stepsDataStore),
            stepPermission = AppPermission(appContext, activityRecognitionPermission()),
            settingsRepository = settingsRepository,
            habitRepository = habitRepository,
            scope = applicationScope
        )
    }
}
