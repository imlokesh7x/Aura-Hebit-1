package com.example.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AuraHabitApplication
import com.example.data.local.HabitType
import com.example.domain.DateTimeUtils
import com.example.domain.ScheduleCalculator
import com.example.livealerts.LiveAlertNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val habitId = intent.getLongExtra(LiveAlertNotificationManager.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) {
            pendingResult.finish()
            return
        }
        val app = context.applicationContext as AuraHabitApplication
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val habit = container.repository.getHabitById(habitId) ?: return@launch
                if (!habit.isEnabled) return@launch

                val prefs = container.preferences.getSnapshot()
                val now = System.currentTimeMillis()
                val today = DateTimeUtils.todayIso(now)

                // Respect global mute or daily pause
                val isMuted = prefs.globalMuteUntilEpochMs > now
                val isPausedToday = habit.pausedUntilDate == today
                val isQuiet = prefs.quietHoursEnabled && ScheduleCalculator.isWithinQuietHours(
                    DateTimeUtils.minuteOfDay(now),
                    prefs.quietStartMin,
                    prefs.quietEndMin
                )

                val progressMap = container.repository.getTodayProgressMap(today)
                val currentCount = progressMap[habit.id] ?: 0
                val alreadyMetGoal = ScheduleCalculator.isCounterGoalMet(currentCount, habit.dailyTarget)

                if (!isMuted && !isPausedToday && !isQuiet && !alreadyMetGoal) {
                    container.liveAlertManager.showHabitReminder(habit, currentCount)
                    val isTimed = HabitType.fromName(habit.habitType) == HabitType.TIMED
                    if (isTimed && habit.showInLiveAlerts && prefs.liveAlertsEnabled &&
                        prefs.dismissedLiveAlertHabitId != habit.id
                    ) {
                        // Also push imminent countdown capsule only when appropriate
                        container.liveAlertManager.showLiveSessionAlert(
                            habit = habit,
                            targetEndEpochMs = now + habit.durationSeconds.coerceAtLeast(20) * 1000L,
                            progressCurrent = currentCount,
                            progressTotal = habit.dailyTarget
                        )
                    }
                }

                // Clear snooze and schedule next occurrence
                val next = ScheduleCalculator.computeNextTriggerEpochMs(
                    habit = habit.copy(snoozedUntilEpochMs = 0L),
                    nowEpochMs = now + 2_000L,
                    quietHoursEnabled = prefs.quietHoursEnabled,
                    quietStartMin = prefs.quietStartMin,
                    quietEndMin = prefs.quietEndMin,
                    globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
                )
                val updated = habit.copy(snoozedUntilEpochMs = 0L, nextTriggerEpochMs = next)
                container.repository.saveHabit(updated)
                container.scheduler.scheduleHabit(updated)
                container.refreshShadeSummary()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
