package com.ihor.lumen

import android.app.Application
import com.ihor.lumen.data.AppContainer
import com.ihor.lumen.data.DefaultAppContainer

class LumenApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
