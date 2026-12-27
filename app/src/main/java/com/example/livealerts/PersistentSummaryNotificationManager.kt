package com.example.livealerts

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.HabitEntity
import com.example.domain.DateTimeUtils

/**
 * Optional, user-togglable quiet Persistent Shade Control Bar.
 * Strictly placed on a low-importance non-promoted channel (never flagged as a Live Update).
 */
class PersistentSummaryNotificationManager(private val context: Context) {

    companion object {
        const val HUB_NOTIFICATION_ID = 4299
    }

    fun updateSummary(
        enabled: Boolean,
        completedCount: Int,
        totalCount: Int,
        nextHabit: HabitEntity?,
        isGloballyMuted: Boolean
    ) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (!enabled) {
            nm.cancel(HUB_NOTIFICATION_ID)
            return
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            HUB_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextLabel = when {
            isGloballyMuted -> "Reminders muted"
            nextHabit == null -> "All caught up for today"
            else -> "Next: ${nextHabit.title} in ${DateTimeUtils.formatCountdown(nextHabit.nextTriggerEpochMs)}"
        }

        val doneNextPi = PendingIntent.getBroadcast(
            context,
            8801,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = LiveAlertNotificationManager.ACTION_DONE_NEXT
                putExtra(LiveAlertNotificationManager.EXTRA_HABIT_ID, nextHabit?.id ?: -1L)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val mutePi = PendingIntent.getBroadcast(
            context,
            8802,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = LiveAlertNotificationManager.ACTION_MUTE_1H
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val breakPi = PendingIntent.getBroadcast(
            context,
            8803,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = LiveAlertNotificationManager.ACTION_QUICK_BREAK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.PERSISTENT_HUB_ID)
            .setSmallIcon(R.drawable.ic_stat_aura)
            .setContentTitle("Today $completedCount/$totalCount Done")
            .setContentText(nextLabel)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_stat_aura, "Done Next", doneNextPi)
            .addAction(R.drawable.ic_stat_aura, if (isGloballyMuted) "Unmute" else "Mute 1h", mutePi)
            .addAction(R.drawable.ic_stat_aura, "Quick Break", breakPi)
            .build()

        try {
            nm.notify(HUB_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) { }
    }
}
