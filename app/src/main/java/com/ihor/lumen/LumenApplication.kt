package com.ihor.lumen

import android.app.Application
import com.ihor.lumen.data.AppContainer
import com.ihor.lumen.data.DefaultAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Runs once when the app process starts, before any screen is shown.
// It builds the AppContainer (simple manual DI) so every ViewModel shares the same repositories.
class LumenApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val appContainer = DefaultAppContainer(this)
        container = appContainer
        // Android 8+ won't show notifications without a channel, so create it up front
        appContainer.reminderNotifier.createChannel()
        // Whenever the reminder switch or time changes in Settings, reschedule the daily WorkManager job.
        // distinctUntilChanged stops it rescheduling when some other setting (like the theme) changes.
        applicationScope.launch {
            appContainer.settingsRepository.settings
                .map { it.remindersEnabled to it.reminderTime }
                .distinctUntilChanged()
                .collect { (enabled, time) -> appContainer.reminderScheduler.schedule(enabled, time) }
        }
    }
}
