package com.example.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.AuraHabitApplication
import com.example.domain.DateTimeUtils
import com.example.widgets.AuraWidgetUpdater
import java.util.concurrent.TimeUnit

class DailyRolloverWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AuraHabitApplication ?: return Result.success()
        val container = app.container
        return try {
            val today = DateTimeUtils.todayIso()
            val yesterday = DateTimeUtils.dateIsoOffsetDays(-1)
            container.repository.recalculateDailySnapshot(yesterday)
            container.repository.recalculateDailySnapshot(today)
            container.preferences.setLastRolloverDate(today)
            container.scheduler.rescheduleAll()
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_NAME = "aurahabit_daily_rollover"

        fun enqueuePeriodic(context: Context) {
            try {
                val request = PeriodicWorkRequestBuilder<DailyRolloverWorker>(6, TimeUnit.HOURS)
                    .build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    UNIQUE_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } catch (_: IllegalStateException) {
                // Safe guard for unit test environments where WorkManager isn't initialized
            }
        }
    }
}
