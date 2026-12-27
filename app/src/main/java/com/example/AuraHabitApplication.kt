package com.example

import android.app.Application
import com.example.livealerts.NotificationChannels
import com.example.scheduler.DailyRolloverWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AuraHabitApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensureAllChannels(this, container.chimeSynthesizer)
        DailyRolloverWorker.enqueuePeriodic(this)
        appScope.launch {
            val prefs = container.preferences.getSnapshot()
            container.haptics.level = prefs.hapticLevel
            container.refreshShadeSummary()
        }
    }
}
