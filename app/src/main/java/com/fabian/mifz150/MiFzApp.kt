package com.fabian.mifz150

import android.app.Application
import com.fabian.mifz150.notifications.NotificationHelper

class MiFzApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        container.reminderScheduler.scheduleDaily()
    }
}
