package com.timer.ashora

import android.app.Application
import com.timer.ashora.notifications.Notifications

class AshoraApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.ensureChannels(this)
    }
}
