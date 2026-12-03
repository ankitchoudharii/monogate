package com.monogate.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.monogate.app.data.AppRepository
import com.monogate.app.data.GateSessionManager
import com.monogate.app.data.PreferencesRepository
import com.monogate.app.service.AppMonitorService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(application: Application) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val preferencesRepository = PreferencesRepository(application, applicationScope)
    val appRepository = AppRepository(application)
    val gateSessionManager = GateSessionManager()
}

class MonoGateApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            AppMonitorService.CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }
}
