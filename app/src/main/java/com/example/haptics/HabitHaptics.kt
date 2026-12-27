package com.example.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.data.local.HapticLevel

/**
 * Tuned specifically for the OnePlus Nord CE 4 5G X-axis linear motor
 * using VibrationEffect.Composition primitives with clean fallbacks on older APIs.
 */
class HabitHaptics(private val context: Context) {

    @Volatile
    var level: HapticLevel = HapticLevel.CRISP

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    fun habitCheckOff(view: View? = null) {
        if (level == HapticLevel.OFF) return
        val s = level.scale
        val v = vibrator
        if (v != null && v.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.55f * s).coerceIn(0.1f, 1f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * s).coerceIn(0.15f, 1f), 42)
                    .compose()
                v.vibrate(effect)
                return
            } catch (_: Exception) { }
        }
        fallbackOneShot(view, 18L, (180 * s).toInt())
    }

    fun milestoneBurst(view: View? = null) {
        if (level == HapticLevel.OFF) return
        val s = level.scale
        val v = vibrator
        if (v != null && v.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.7f * s).coerceIn(0.15f, 1f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.5f * s).coerceIn(0.1f, 1f), 55)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (1.0f * s).coerceIn(0.2f, 1f), 75)
                    .compose()
                v.vibrate(effect)
                return
            } catch (_: Exception) { }
        }
        fallbackWaveform(view, longArrayOf(0, 18, 45, 24), intArrayOf(0, (170 * s).toInt(), 0, (230 * s).toInt()))
    }

    fun pillMicroTick(view: View? = null) {
        if (level == HapticLevel.OFF) return
        val s = level.scale
        val v = vibrator
        if (v != null && v.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.35f * s).coerceIn(0.08f, 1f))
                    .compose()
                v.vibrate(effect)
                return
            } catch (_: Exception) { }
        }
        fallbackOneShot(view, 10L, (100 * s).toInt())
    }

    fun breathingPhaseCue(view: View? = null) {
        if (level == HapticLevel.OFF) return
        val s = level.scale
        val v = vibrator
        if (v != null && v.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.45f * s).coerceIn(0.1f, 1f))
                    .compose()
                v.vibrate(effect)
                return
            } catch (_: Exception) { }
        }
        fallbackOneShot(view, 14L, (85 * s).toInt())
    }

    private fun fallbackOneShot(view: View?, durationMs: Long, amplitude: Int) {
        val v = vibrator
        try {
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(durationMs)
                }
                return
            }
        } catch (_: Exception) { }
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun fallbackWaveform(view: View?, timings: LongArray, amplitudes: IntArray) {
        val v = vibrator
        try {
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createWaveform(timings, amplitudes.map { it.coerceIn(0, 255) }.toIntArray(), -1))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(timings, -1)
                }
                return
            }
        } catch (_: Exception) { }
        view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }
}
