package com.example.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.HabitEntity
import com.example.data.repository.HabitRepository
import com.example.livealerts.LiveAlertNotificationManager

/**
 * Pure event-driven AlarmManager scheduler (zero polling services or wake-lock abuse).
 * Uses setExactAndAllowWhileIdle when permitted, gracefully falling back to setAndAllowWhileIdle.
 */
class ReminderScheduler(
    private val context: Context,
    private val repository: HabitRepository
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleHabit(habit: HabitEntity) {
        val am = alarmManager ?: return
        val pi = alarmPendingIntent(habit.id)
        if (!habit.isEnabled || habit.nextTriggerEpochMs <= System.currentTimeMillis()) {
            am.cancel(pi)
            return
        }
        val triggerAt = habit.nextTriggerEpochMs
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } catch (_: Exception) { }
        }
    }

    fun cancelHabit(habitId: Long) {
        alarmManager?.cancel(alarmPendingIntent(habitId))
    }

    suspend fun rescheduleAll() {
        val updated = repository.recalculateAllSchedules()
        updated.forEach { scheduleHabit(it) }
    }

    private fun alarmPendingIntent(habitId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(LiveAlertNotificationManager.EXTRA_HABIT_ID, habitId)
        }
        val requestCode = 10000 + (habitId.toInt() and 0x7FFF)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
