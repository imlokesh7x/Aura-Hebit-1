package com.example.livealerts

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.example.MainActivity
import com.example.R
import com.example.data.local.HabitCategory
import com.example.data.local.HabitEntity
import com.example.data.local.HabitType
import com.example.domain.ScheduleCalculator

/**
 * Tier 1 + Tier 2 Notification Suite:
 * - Compliant Android 16 Promoted Live Updates (OxygenOS 16 Fluid Cloud / Live Alerts)
 *   using strict rules: NO customContentView, NO setGroupSummary(true), NO setColorized(true),
 *   IMPORTANCE_DEFAULT+, ongoing=true, setShortCriticalText(< 7 chars) or chronometer countdown.
 * - Rich interactive category reminders with inline actions & optional RemoteInput.
 */
class LiveAlertNotificationManager(private val context: Context) {

    companion object {
        const val LIVE_SESSION_NOTIFICATION_ID = 4201
        const val ACTION_DONE = "com.example.aurahabit.ACTION_DONE"
        const val ACTION_INCREMENT = "com.example.aurahabit.ACTION_INCREMENT"
        const val ACTION_SNOOZE = "com.example.aurahabit.ACTION_SNOOZE"
        const val ACTION_PAUSE_TODAY = "com.example.aurahabit.ACTION_PAUSE_TODAY"
        const val ACTION_START_TIMER = "com.example.aurahabit.ACTION_START_TIMER"
        const val ACTION_STOP_LIVE = "com.example.aurahabit.ACTION_STOP_LIVE"
        const val ACTION_LIVE_DISMISSED = "com.example.aurahabit.ACTION_LIVE_DISMISSED"
        const val ACTION_REMOTE_NOTE = "com.example.aurahabit.ACTION_REMOTE_NOTE"
        const val ACTION_DONE_NEXT = "com.example.aurahabit.ACTION_DONE_NEXT"
        const val ACTION_MUTE_1H = "com.example.aurahabit.ACTION_MUTE_1H"
        const val ACTION_QUICK_BREAK = "com.example.aurahabit.ACTION_QUICK_BREAK"

        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
        const val EXTRA_DURATION_SEC = "extra_duration_sec"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val KEY_REMOTE_INPUT = "key_remote_input_text"

        fun notificationIdForHabit(habitId: Long): Int = 5000 + (habitId.toInt() and 0x0FFF)
    }

    private val notificationManager: NotificationManager?
        get() = context.getSystemService(NotificationManager::class.java)

    /**
     * Posts a strict compliant Android 16 Promoted Live Update / Fluid Cloud capsule
     * for an active timed habit session (e.g., 20-20-20 Eye Break, 60s Box Breathing).
     */
    fun showLiveSessionAlert(
        habit: HabitEntity,
        targetEndEpochMs: Long,
        progressCurrent: Int = 0,
        progressTotal: Int = 1,
        isPreview: Boolean = false
    ) {
        val nm = notificationManager ?: return
        val remainingSec = ((targetEndEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
        val shortChip = ScheduleCalculator.formatTimerCriticalText(remainingSec)

        val contentIntent = PendingIntent.getActivity(
            context,
            LIVE_SESSION_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_HABIT_ID, habit.id)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deleteIntent = actionPendingIntent(
            requestCode = 9001,
            action = ACTION_LIVE_DISMISSED,
            habitId = habit.id,
            notifId = LIVE_SESSION_NOTIFICATION_ID
        )

        val doneAction = buildAction(
            icon = R.drawable.ic_stat_aura,
            title = "Done",
            requestCode = 9101,
            action = ACTION_DONE,
            habitId = habit.id,
            notifId = LIVE_SESSION_NOTIFICATION_ID
        )
        val snoozeAction = buildAction(
            icon = R.drawable.ic_stat_aura,
            title = "Snooze 10m",
            requestCode = 9102,
            action = ACTION_SNOOZE,
            habitId = habit.id,
            notifId = LIVE_SESSION_NOTIFICATION_ID,
            snoozeMin = 10
        )
        val stopAction = buildAction(
            icon = R.drawable.ic_stat_aura,
            title = "Stop",
            requestCode = 9103,
            action = ACTION_STOP_LIVE,
            habitId = habit.id,
            notifId = LIVE_SESSION_NOTIFICATION_ID
        )

        val title = if (isPreview) "Live Alert Preview • ${habit.title}" else habit.title
        val body = habit.cue.ifBlank { "Active gentle habit session running." }

        val notification: Notification = if (Build.VERSION.SDK_INT >= 36) {
            val builder = Notification.Builder(context, NotificationChannels.LIVE_ALERTS_ID)
                .setSmallIcon(R.drawable.ic_stat_aura)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false)
                .setWhen(targetEndEpochMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setContentIntent(contentIntent)
                .setDeleteIntent(deleteIntent)
                .setCategory(Notification.CATEGORY_STOPWATCH)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(shortChip)
                .setStyle(
                    Notification.BigTextStyle()
                        .setBigContentTitle(title)
                        .bigText("$body\nSession ends automatically when timer hits 00:00.")
                )
                .addAction(
                    Notification.Action.Builder(
                        null,
                        "Done",
                        doneAction.actionIntent
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        null,
                        "Snooze 10m",
                        snoozeAction.actionIntent
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        null,
                        "Stop",
                        stopAction.actionIntent
                    ).build()
                )
            builder.build()
        } else {
            val compat = NotificationCompat.Builder(context, NotificationChannels.LIVE_ALERTS_ID)
                .setSmallIcon(R.drawable.ic_stat_aura)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setWhen(targetEndEpochMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setContentIntent(contentIntent)
                .setDeleteIntent(deleteIntent)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(title)
                        .bigText("$body\nProgress today: $progressCurrent/$progressTotal")
                )
                .addAction(doneAction)
                .addAction(snoozeAction)
                .addAction(stopAction)
            compat.build()
        }

        try {
            nm.notify(LIVE_SESSION_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            Toast.makeText(context, "Grant notification permission in Settings", Toast.LENGTH_SHORT).show()
        }
    }

    fun cancelLiveSessionAlert() {
        notificationManager?.cancel(LIVE_SESSION_NOTIFICATION_ID)
    }

    /**
     * Posts a rich interactive reminder notification tailored to habit type:
     * CHECK, COUNTER (+1 without dismissing until goal met), or TIMED (Start Timer -> Live Alert).
     */
    fun showHabitReminder(
        habit: HabitEntity,
        currentCount: Int,
        isPreview: Boolean = false
    ) {
        val nm = notificationManager ?: return
        val category = HabitCategory.fromName(habit.category)
        val habitType = HabitType.fromName(habit.habitType)
        val notifId = notificationIdForHabit(habit.id)
        val channelId = NotificationChannels.channelIdForCategory(category)

        val contentIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_HABIT_ID, habit.id)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val titlePrefix = if (isPreview) "[Preview] " else ""
        val progressSuffix = if (habit.dailyTarget > 1) " ($currentCount/${habit.dailyTarget})" else ""
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_aura)
            .setContentTitle("$titlePrefix${habit.title}$progressSuffix")
            .setContentText(habit.cue.ifBlank { "Time for a gentle mindful check-in." })
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        buildString {
                            append(habit.cue.ifBlank { "Time for your habit." })
                            if (habit.dailyTarget > 1) {
                                append("\nToday: $currentCount of ${habit.dailyTarget} ${habit.counterStepLabel}s")
                            }
                        }
                    )
            )

        val baseCode = notifId * 10
        when (habitType) {
            HabitType.CHECK -> {
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, "Done", baseCode + 1, ACTION_DONE, habit.id, notifId)
                )
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, "Snooze 10m", baseCode + 2, ACTION_SNOOZE, habit.id, notifId, snoozeMin = 10)
                )
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, "Pause Today", baseCode + 3, ACTION_PAUSE_TODAY, habit.id, notifId)
                )
            }
            HabitType.COUNTER -> {
                val label = "+1 ${habit.counterStepLabel.replaceFirstChar { it.uppercase() }}"
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, label, baseCode + 1, ACTION_INCREMENT, habit.id, notifId)
                )
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, "Snooze 10m", baseCode + 2, ACTION_SNOOZE, habit.id, notifId, snoozeMin = 10)
                )
            }
            HabitType.TIMED -> {
                builder.addAction(
                    buildAction(
                        R.drawable.ic_stat_aura,
                        "Start Timer",
                        baseCode + 1,
                        ACTION_START_TIMER,
                        habit.id,
                        notifId,
                        durationSec = habit.durationSeconds
                    )
                )
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, "Done", baseCode + 2, ACTION_DONE, habit.id, notifId)
                )
                builder.addAction(
                    buildAction(R.drawable.ic_stat_aura, "Snooze 5m", baseCode + 3, ACTION_SNOOZE, habit.id, notifId, snoozeMin = 5)
                )
            }
        }

        // Optional Direct Input / Quick Note via RemoteInput (FLAG_MUTABLE required exclusively here)
        if (habit.allowRemoteInput) {
            val remoteInput = RemoteInput.Builder(KEY_REMOTE_INPUT)
                .setLabel("Add quick note or ml...")
                .build()
            val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_REMOTE_NOTE
                putExtra(EXTRA_HABIT_ID, habit.id)
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
            }
            val mutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                baseCode + 9,
                replyIntent,
                mutableFlags
            )
            val replyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_stat_aura,
                "Quick Note",
                replyPendingIntent
            ).addRemoteInput(remoteInput).build()
            builder.addAction(replyAction)
        }

        try {
            nm.notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Silently ignore if POST_NOTIFICATIONS denied
        }
    }

    fun cancelHabitReminder(habitId: Long) {
        notificationManager?.cancel(notificationIdForHabit(habitId))
    }

    private fun buildAction(
        icon: Int,
        title: String,
        requestCode: Int,
        action: String,
        habitId: Long,
        notifId: Int,
        snoozeMin: Int = 10,
        durationSec: Int = 60
    ): NotificationCompat.Action {
        val pi = actionPendingIntent(requestCode, action, habitId, notifId, snoozeMin, durationSec)
        return NotificationCompat.Action.Builder(icon, title, pi).build()
    }

    private fun actionPendingIntent(
        requestCode: Int,
        action: String,
        habitId: Long,
        notifId: Int,
        snoozeMin: Int = 10,
        durationSec: Int = 60
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
            putExtra(EXTRA_SNOOZE_MIN, snoozeMin)
            putExtra(EXTRA_DURATION_SEC, durationSec)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
