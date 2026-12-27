package com.example.cutout

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.livealerts.NotificationChannels

/**
 * Tier 3B: Optional Opt-In Floating Overlay Dynamic Pill (OFF by default).
 * Respects landscape fullscreen games/videos by auto-hiding.
 * Fades out smoothly after showing an active pill cue.
 */
class DynamicPillOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var pillView: View? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { removePillView() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        startForegroundSafe()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        val action = intent?.action
        if (action == ACTION_HIDE) {
            removePillView()
            return START_NOT_STICKY
        }
        val text = intent?.getStringExtra(EXTRA_PILL_TEXT) ?: "AuraHabit Active"
        val offsetXDp = intent?.getFloatExtra(EXTRA_OFFSET_X, 0f) ?: 0f
        val offsetYDp = intent?.getFloatExtra(EXTRA_OFFSET_Y, 0f) ?: 0f
        val autoHideMs = intent?.getLongExtra(EXTRA_AUTO_HIDE_MS, 5000L) ?: 5000L

        if (resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) {
            showOverlayPill(text, offsetXDp, offsetYDp, autoHideMs)
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            removePillView()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(hideRunnable)
        removePillView()
        super.onDestroy()
    }

    private fun startForegroundSafe() {
        val notification: Notification = NotificationCompat.Builder(this, NotificationChannels.OVERLAY_SERVICE_ID)
            .setSmallIcon(R.drawable.ic_stat_aura)
            .setContentTitle("AuraHabit Cutout Pill")
            .setContentText("Opt-in floating capsule ready for active reminders.")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .build()
        try {
            startForeground(4399, notification)
        } catch (_: Exception) { }
    }

    private fun showOverlayPill(text: String, offsetXDp: Float, offsetYDp: Float, autoHideMs: Long) {
        removePillView()
        val wm = windowManager ?: return

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(999f)
            setColor(Color.BLACK)
            setStroke(dp(1f).toInt(), Color.parseColor("#34D399"))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = bg
            setPadding(dp(16f).toInt(), dp(8f).toInt(), dp(16f).toInt(), dp(8f).toInt())
        }

        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#F2F6F4"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
        }
        container.addView(tv)
        container.setOnClickListener { removePillView() }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(offsetXDp).toInt()
            y = dp(10f + offsetYDp).toInt().coerceAtLeast(0)
        }

        try {
            wm.addView(container, params)
            pillView = container
            mainHandler.removeCallbacks(hideRunnable)
            mainHandler.postDelayed(hideRunnable, autoHideMs.coerceAtLeast(1500L))
        } catch (_: Exception) { }
    }

    private fun removePillView() {
        val v = pillView ?: return
        try {
            windowManager?.removeView(v)
        } catch (_: Exception) { }
        pillView = null
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    companion object {
        const val ACTION_SHOW = "com.example.aurahabit.OVERLAY_SHOW"
        const val ACTION_HIDE = "com.example.aurahabit.OVERLAY_HIDE"
        const val EXTRA_PILL_TEXT = "extra_pill_text"
        const val EXTRA_OFFSET_X = "extra_offset_x"
        const val EXTRA_OFFSET_Y = "extra_offset_y"
        const val EXTRA_AUTO_HIDE_MS = "extra_auto_hide_ms"

        fun showPreview(context: Context, text: String, offsetXDp: Float, offsetYDp: Float) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, DynamicPillOverlayService::class.java).apply {
                action = ACTION_SHOW
                putExtra(EXTRA_PILL_TEXT, text)
                putExtra(EXTRA_OFFSET_X, offsetXDp)
                putExtra(EXTRA_OFFSET_Y, offsetYDp)
                putExtra(EXTRA_AUTO_HIDE_MS, 4500L)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) { }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, DynamicPillOverlayService::class.java))
            } catch (_: Exception) { }
        }
    }
}
