package com.example.livealerts

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.AuraHabitApplication
import com.example.domain.ScheduleCalculator
import com.example.widgets.AuraWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as AuraHabitApplication
        val container = app.container
        val action = intent.action ?: run {
            pendingResult.finish()
            return
        }
        val habitId = intent.getLongExtra(LiveAlertNotificationManager.EXTRA_HABIT_ID, -1L)
        val notifId = intent.getIntExtra(LiveAlertNotificationManager.EXTRA_NOTIFICATION_ID, -1)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    LiveAlertNotificationManager.ACTION_DONE -> {
                        if (habitId > 0) {
                            val (count, updated) = container.repository.logCompletion(habitId, delta = 1)
                            container.haptics.habitCheckOff()
                            if (updated != null) {
                                container.scheduler.scheduleHabit(updated)
                                if (ScheduleCalculator.isCounterGoalMet(count, updated.dailyTarget)) {
                                    container.liveAlertManager.cancelHabitReminder(habitId)
                                }
                            }
                            if (notifId == LiveAlertNotificationManager.LIVE_SESSION_NOTIFICATION_ID) {
                                container.liveAlertManager.cancelLiveSessionAlert()
                            }
                        }
                    }

                    LiveAlertNotificationManager.ACTION_INCREMENT -> {
                        if (habitId > 0) {
                            val (count, updated) = container.repository.logCompletion(habitId, delta = 1)
                            container.haptics.habitCheckOff()
                            if (updated != null) {
                                container.scheduler.scheduleHabit(updated)
                                if (ScheduleCalculator.isCounterGoalMet(count, updated.dailyTarget)) {
                                    container.haptics.milestoneBurst()
                                    container.liveAlertManager.cancelHabitReminder(habitId)
                                } else {
                                    container.liveAlertManager.showHabitReminder(updated, count)
                                }
                            }
                        }
                    }

                    LiveAlertNotificationManager.ACTION_SNOOZE -> {
                        if (habitId > 0) {
                            val min = intent.getIntExtra(LiveAlertNotificationManager.EXTRA_SNOOZE_MIN, 10)
                            val updated = container.repository.snoozeHabit(habitId, min)
                            if (updated != null) container.scheduler.scheduleHabit(updated)
                            if (notifId == LiveAlertNotificationManager.LIVE_SESSION_NOTIFICATION_ID) {
                                val target = System.currentTimeMillis() + min * 60_000L
                                if (updated != null) {
                                    container.liveAlertManager.showLiveSessionAlert(updated, target)
                                }
                            } else {
                                container.liveAlertManager.cancelHabitReminder(habitId)
                            }
                        }
                    }

                    LiveAlertNotificationManager.ACTION_PAUSE_TODAY -> {
                        if (habitId > 0) {
                            val updated = container.repository.pauseHabitToday(habitId)
                            if (updated != null) container.scheduler.scheduleHabit(updated)
                            container.liveAlertManager.cancelHabitReminder(habitId)
                        }
                    }

                    LiveAlertNotificationManager.ACTION_START_TIMER -> {
                        if (habitId > 0) {
                            val habit = container.repository.getHabitById(habitId)
                            val durationSec = intent.getIntExtra(
                                LiveAlertNotificationManager.EXTRA_DURATION_SEC,
                                habit?.durationSeconds ?: 20
                            )
                            if (habit != null) {
                                container.liveAlertManager.cancelHabitReminder(habitId)
                                container.liveAlertManager.showLiveSessionAlert(
                                    habit = habit,
                                    targetEndEpochMs = System.currentTimeMillis() + durationSec * 1000L
                                )
                            }
                        }
                    }

                    LiveAlertNotificationManager.ACTION_STOP_LIVE -> {
                        container.liveAlertManager.cancelLiveSessionAlert()
                    }

                    LiveAlertNotificationManager.ACTION_LIVE_DISMISSED -> {
                        // Respect user dismissal and do not aggressively repost the Live Alert pill
                        container.preferences.setDismissedLiveAlertHabitId(habitId)
                    }

                    LiveAlertNotificationManager.ACTION_REMOTE_NOTE -> {
                        val replyBundle = RemoteInput.getResultsFromIntent(intent)
                        val note = replyBundle?.getCharSequence(LiveAlertNotificationManager.KEY_REMOTE_INPUT)?.toString()
                        if (habitId > 0 && !note.isNullOrBlank()) {
                            val numericDelta = note.filter { it.isDigit() }.toIntOrNull()?.let {
                                if (it >= 100) (it / 250).coerceAtLeast(1) else it.coerceIn(1, 10)
                            } ?: 1
                            val (count, updated) = container.repository.logCompletion(habitId, delta = numericDelta, note = note)
                            container.haptics.habitCheckOff()
                            if (updated != null) {
                                container.scheduler.scheduleHabit(updated)
                                if (ScheduleCalculator.isCounterGoalMet(count, updated.dailyTarget)) {
                                    container.liveAlertManager.cancelHabitReminder(habitId)
                                } else {
                                    container.liveAlertManager.showHabitReminder(updated, count)
                                }
                            }
                        }
                    }

                    LiveAlertNotificationManager.ACTION_DONE_NEXT -> {
                        val targetId = if (habitId > 0) habitId else container.repository.getAllHabits()
                            .filter { it.isEnabled && it.nextTriggerEpochMs > 0L }
                            .minByOrNull { it.nextTriggerEpochMs }?.id ?: -1L
                        if (targetId > 0) {
                            val (_, updated) = container.repository.logCompletion(targetId, delta = 1)
                            container.haptics.habitCheckOff()
                            updated?.let { container.scheduler.scheduleHabit(it) }
                        }
                    }

                    LiveAlertNotificationManager.ACTION_MUTE_1H -> {
                        val prefs = container.preferences.getSnapshot()
                        val now = System.currentTimeMillis()
                        val newMute = if (prefs.globalMuteUntilEpochMs > now) 0L else now + 3_600_000L
                        container.preferences.setGlobalMuteUntil(newMute)
                        container.scheduler.rescheduleAll()
                    }

                    LiveAlertNotificationManager.ACTION_QUICK_BREAK -> {
                        val breakHabit = container.repository.getAllHabits()
                            .firstOrNull { it.category == "EYE_CARE" || it.category == "MINDFUL" }
                            ?: container.repository.getAllHabits().firstOrNull()
                        if (breakHabit != null) {
                            val durationSec = breakHabit.durationSeconds.coerceIn(20, 60)
                            container.liveAlertManager.showLiveSessionAlert(
                                habit = breakHabit,
                                targetEndEpochMs = System.currentTimeMillis() + durationSec * 1000L
                            )
                        }
                    }
                }
                container.refreshShadeSummary()
                AuraWidgetUpdater.updateAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
