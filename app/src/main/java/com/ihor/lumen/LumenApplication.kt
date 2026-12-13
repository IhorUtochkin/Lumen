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

class LumenApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val appContainer = DefaultAppContainer(this)
        container = appContainer
        appContainer.reminderNotifier.createChannel()
        applicationScope.launch {
            appContainer.settingsRepository.settings
                .map { it.remindersEnabled to it.reminderTime }
                .distinctUntilChanged()
                .collect { (enabled, time) -> appContainer.reminderScheduler.schedule(enabled, time) }
        }
    }
}
