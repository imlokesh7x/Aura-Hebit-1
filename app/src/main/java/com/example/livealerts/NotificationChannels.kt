package com.example.livealerts

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import com.example.audio.ChimeSynthesizer
import com.example.data.local.HabitCategory

object NotificationChannels {
    const val LIVE_ALERTS_ID = "aurahabit_live_alerts"
    const val PERSISTENT_HUB_ID = "aurahabit_persistent_hub"
    const val OVERLAY_SERVICE_ID = "aurahabit_overlay_service"

    fun channelIdForCategory(category: HabitCategory): String =
        "aurahabit_cat_${category.name.lowercase()}"

    fun ensureAllChannels(context: Context, chimeSynthesizer: ChimeSynthesizer) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // 1. Live Alerts / Fluid Cloud channel (IMPORTANCE_DEFAULT required for promotion)
        val liveChannel = NotificationChannel(
            LIVE_ALERTS_ID,
            "Live Alerts & Timed Sessions",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Active timers, eye-rest countdowns, and OxygenOS Fluid Cloud pills."
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(liveChannel)

        // 2. Optional quiet Persistent Shade Summary Bar (never promoted)
        val hubChannel = NotificationChannel(
            PERSISTENT_HUB_ID,
            "Persistent Shade Control Bar",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Optional quiet daily progress card in the notification shade."
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(hubChannel)

        // 3. Opt-in overlay foreground service channel
        val overlayChannel = NotificationChannel(
            OVERLAY_SERVICE_ID,
            "Dynamic Pill Overlay",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Shown only while the opt-in floating cutout pill is enabled."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(overlayChannel)

        // 4. Dedicated per-category reminder channels with synthesized chimes
        val categorySounds = mapOf(
            HabitCategory.HYDRATION to "dew_drop",
            HabitCategory.EYE_CARE to "soft_woodblock",
            HabitCategory.POSTURE to "harmony_chime",
            HabitCategory.MINDFUL to "warm_bell",
            HabitCategory.FITNESS to "harmony_chime",
            HabitCategory.FOCUS to "warm_bell"
        )
        val categoryVibration = mapOf(
            HabitCategory.HYDRATION to longArrayOf(0, 28, 60, 28),
            HabitCategory.EYE_CARE to longArrayOf(0, 20, 45, 20, 45, 20),
            HabitCategory.POSTURE to longArrayOf(0, 35, 80, 35),
            HabitCategory.MINDFUL to longArrayOf(0, 50, 90, 50),
            HabitCategory.FITNESS to longArrayOf(0, 40, 55, 55),
            HabitCategory.FOCUS to longArrayOf(0, 30, 70, 30)
        )

        HabitCategory.entries.forEach { cat ->
            val id = channelIdForCategory(cat)
            if (nm.getNotificationChannel(id) == null) {
                val ch = NotificationChannel(
                    id,
                    "${cat.label} Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Gentle reminders for ${cat.label.lowercase()} habits."
                    enableVibration(true)
                    vibrationPattern = categoryVibration[cat] ?: longArrayOf(0, 30, 60, 30)
                    val soundUri = chimeSynthesizer.getOrCreateChimeUri(categorySounds[cat] ?: "dew_drop")
                    if (soundUri != null) {
                        setSound(soundUri, audioAttrs)
                    }
                }
                nm.createNotificationChannel(ch)
            }
        }
    }
}
