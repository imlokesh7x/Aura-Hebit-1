package com.example.oem.oxygenos

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Display
import android.view.Surface
import androidx.core.content.ContextCompat
import com.example.R
import com.example.tiles.InstantBreakTileService
import com.example.tiles.QuickLogTileService
import com.example.tiles.RemindersToggleTileService

data class DeviceDiagnostics(
    val isOnePlusDevice: Boolean,
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val notificationsGranted: Boolean,
    val exactAlarmGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val promotedLiveUpdatesSupported: Boolean,
    val promotedLiveUpdatesGranted: Boolean,
    val overlayPermissionGranted: Boolean
)

/**
 * OnePlus Nord CE 4 5G & OxygenOS 14/15/16 compatibility helper.
 * Every OEM intent is wrapped in safe try/catch fallbacks to standard Android settings.
 */
object OxygenOsHelper {

    fun collectDiagnostics(context: Context): DeviceDiagnostics {
        val nm = context.getSystemService(NotificationManager::class.java)
        val am = context.getSystemService(AlarmManager::class.java)
        val pm = context.getSystemService(PowerManager::class.java)

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            nm?.areNotificationsEnabled() ?: true
        }

        val exactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am?.canScheduleExactAlarms() ?: false
        } else {
            true
        }

        val batteryUnrestricted = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false

        val promotedSupported = Build.VERSION.SDK_INT >= 36
        val promotedGranted = if (Build.VERSION.SDK_INT >= 36) {
            try {
                nm?.canPostPromotedNotifications() ?: false
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }

        val overlayGranted = Settings.canDrawOverlays(context)
        val isOnePlus = Build.MANUFACTURER.contains("oneplus", ignoreCase = true) ||
            Build.BRAND.contains("oneplus", ignoreCase = true) ||
            Build.MODEL.contains("CPH2613", ignoreCase = true) // OnePlus Nord CE 4 5G model code

        return DeviceDiagnostics(
            isOnePlusDevice = isOnePlus,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            notificationsGranted = notificationsGranted,
            exactAlarmGranted = exactAlarmGranted,
            batteryUnrestricted = batteryUnrestricted,
            promotedLiveUpdatesSupported = promotedSupported,
            promotedLiveUpdatesGranted = promotedGranted,
            overlayPermissionGranted = overlayGranted
        )
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchSafely(context, intent)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchSafely(context, intent)
        } else {
            openAppDetails(context)
        }
    }

    fun openPromotedNotificationSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= 36) {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, intent)) return
        }
        openNotificationSettings(context)
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(context, direct)) return

        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchSafely(context, listIntent)
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchSafely(context, intent)
    }

    /**
     * Launches OxygenOS Auto-Launch / Startup Manager if available, falling back
     * safely to standard Android App Info details so it never crashes.
     */
    fun openOxygenOsAutoLaunch(context: Context) {
        val candidates = listOf(
            ComponentName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
        )
        for (component in candidates) {
            val intent = Intent().apply {
                this.component = component
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, intent)) return
        }
        openAppDetails(context)
    }

    fun openAppDetails(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        tryStart(context, intent)
    }

    fun requestAddQuickSettingsTile(
        context: Context,
        tileType: QuickTileType,
        onResult: (Int) -> Unit = {}
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResult(-1)
            return
        }
        val statusBarManager = context.getSystemService(StatusBarManager::class.java) ?: return
        val (serviceClass, labelRes, iconRes) = when (tileType) {
            QuickTileType.QUICK_LOG -> Triple(
                QuickLogTileService::class.java,
                R.string.tile_quick_log_label,
                R.drawable.ic_tile_water
            )
            QuickTileType.REMINDERS_TOGGLE -> Triple(
                RemindersToggleTileService::class.java,
                R.string.tile_reminders_label,
                R.drawable.ic_tile_bell
            )
            QuickTileType.INSTANT_BREAK -> Triple(
                InstantBreakTileService::class.java,
                R.string.tile_instant_break_label,
                R.drawable.ic_tile_eye
            )
        }
        try {
            statusBarManager.requestAddTileService(
                ComponentName(context, serviceClass),
                context.getString(labelRes),
                Icon.createWithResource(context, iconRes),
                context.mainExecutor
            ) { resultCode ->
                onResult(resultCode)
            }
        } catch (_: Exception) {
            onResult(-1)
        }
    }

    /**
     * Request 120 Hz fixed-source frame rate hint on OnePlus Nord CE 4 5G when supported.
     */
    fun applyHighRefreshRateHint(windowSurface: Surface?) {
        if (windowSurface == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                windowSurface.setFrameRate(
                    120f,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                )
            } catch (_: Throwable) { }
        }
    }

    fun isLandscapeDisplay(context: Context): Boolean {
        val dm = context.getSystemService(android.hardware.display.DisplayManager::class.java)
        val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        return rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
    }

    private fun launchSafely(context: Context, intent: Intent) {
        if (!tryStart(context, intent)) {
            openAppDetails(context)
        }
    }

    private fun tryStart(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

enum class QuickTileType {
    QUICK_LOG,
    REMINDERS_TOGGLE,
    INSTANT_BREAK
}
