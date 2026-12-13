package com.ihor.lumen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.ihor.lumen.data.local.LumenDatabase
import com.ihor.lumen.data.settings.DataStoreSettingsRepository
import com.ihor.lumen.data.settings.SettingsRepository

interface AppContainer {
    val habitRepository: HabitRepository
    val photoStore: PhotoStore
    val settingsRepository: SettingsRepository
}

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    private val database: LumenDatabase by lazy { LumenDatabase.getDatabase(appContext) }

    override val photoStore: PhotoStore by lazy { LocalPhotoStore(appContext) }

    override val habitRepository: HabitRepository by lazy {
        OfflineHabitRepository(database.habitDao(), database.checkInDao(), photoStore)
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext.settingsDataStore)
    }
}
