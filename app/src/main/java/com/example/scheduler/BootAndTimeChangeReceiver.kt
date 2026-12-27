package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AuraHabitApplication
import com.example.widgets.AuraWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (action !in supported) return

        val pendingResult = goAsync()
        val app = context.applicationContext as AuraHabitApplication
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.scheduler.rescheduleAll()
                container.refreshShadeSummary()
                AuraWidgetUpdater.updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
