package com.ihor.lumen.data

import android.content.Context
import com.ihor.lumen.data.local.LumenDatabase

interface AppContainer {
    val habitRepository: HabitRepository
}

class DefaultAppContainer(context: Context) : AppContainer {

    private val database: LumenDatabase by lazy { LumenDatabase.getDatabase(context) }

    override val habitRepository: HabitRepository by lazy {
        OfflineHabitRepository(database.habitDao(), database.checkInDao())
    }
}
