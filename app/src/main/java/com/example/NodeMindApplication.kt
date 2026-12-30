package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.notifications.ReminderNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NodeMindApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderNotificationHelper.ensureChannel(this)
        appScope.launch {
            val settings = container.settingsRepository.getSettingsOnce()
            container.reminderScheduler.syncSchedule(settings)
        }
    }
}
