package com.example.domain

import com.example.data.local.DailySnapshotEntity
import com.example.data.local.HabitEntity
import com.example.data.local.ScheduleType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Kotlin scheduling, Quiet Hours rollover, streak engine, and Live Alerts
 * short critical text (< 7 chars) calculator.
 */
object ScheduleCalculator {

    const val MAX_CRITICAL_TEXT_LEN = 6 // Strictly under 7 characters for Fluid Cloud chip

    fun isWithinQuietHours(
        minuteOfDay: Int,
        quietStartMin: Int,
        quietEndMin: Int
    ): Boolean {
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((quietStartMin % 1440) + 1440) % 1440
        val end = ((quietEndMin % 1440) + 1440) % 1440
        if (start == end) return false
        return if (start < end) {
            m in start until end
        } else {
            // Overnight span, e.g. 22:30 -> 07:30
            m >= start || m < end
        }
    }

    /**
     * Advances a candidate timestamp past Global Quiet Hours if it lands inside the quiet window.
     */
    fun advancePastQuietHours(
        candidateEpochMs: Long,
        quietHoursEnabled: Boolean,
        quietStartMin: Int,
        quietEndMin: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        if (!quietHoursEnabled) return candidateEpochMs
        val candidateMin = DateTimeUtils.minuteOfDay(candidateEpochMs, timeZone)
        if (!isWithinQuietHours(candidateMin, quietStartMin, quietEndMin)) return candidateEpochMs

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = candidateEpochMs
        }
        val endHour = ((quietEndMin % 1440) + 1440) % 1440 / 60
        val endMinute = ((quietEndMin % 1440) + 1440) % 1440 % 60
        val startNorm = ((quietStartMin % 1440) + 1440) % 1440
        val endNorm = ((quietEndMin % 1440) + 1440) % 1440

        if (startNorm > endNorm && candidateMin >= startNorm) {
            // Late evening before midnight -> move to next morning
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, endHour)
        cal.set(Calendar.MINUTE, endMinute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun isDayActive(cal: Calendar, activeDaysMask: Int): Boolean {
        val bit = DateTimeUtils.dayOfWeekMaskBit(cal)
        return (activeDaysMask and (1 shl bit)) != 0
    }

    /**
     * Calculates the next valid alarm epoch ms honoring:
     * - active flag & pausedUntilDate
     * - snooze override
     * - activeDaysMask
     * - habit active window (windowStartMin..windowEndMin)
     * - Global Quiet Hours rollover
     * - DST / TimeZone transitions
     */
    fun computeNextTriggerEpochMs(
        habit: HabitEntity,
        nowEpochMs: Long,
        quietHoursEnabled: Boolean = true,
        quietStartMin: Int = 22 * 60 + 30,
        quietEndMin: Int = 7 * 60 + 30,
        globalMuteUntilEpochMs: Long = 0L,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        if (!habit.isEnabled || habit.activeDaysMask == 0) return 0L

        val todayIso = DateTimeUtils.todayIso(nowEpochMs, timeZone)
        val effectiveBase = maxOf(nowEpochMs, globalMuteUntilEpochMs)

        // Honor explicit snooze if still in the future
        if (habit.snoozedUntilEpochMs > effectiveBase) {
            return advancePastQuietHours(
                candidateEpochMs = habit.snoozedUntilEpochMs,
                quietHoursEnabled = quietHoursEnabled,
                quietStartMin = quietStartMin,
                quietEndMin = quietEndMin,
                timeZone = timeZone
            )
        }

        val skipToday = habit.pausedUntilDate == todayIso
        val scheduleType = ScheduleType.fromName(habit.scheduleType)
        val startMin = habit.windowStartMin.coerceIn(0, 1439)
        val endMin = habit.windowEndMin.coerceIn(startMin + 15, 1439)

        val fixedTimes = DateTimeUtils.parseFixedTimesJson(habit.fixedTimesJson)
            .ifEmpty { listOf(startMin) }

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = effectiveBase
        }

        // Scan up to 14 days ahead to guarantee finding the next valid active day (safe across DST)
        for (dayOffset in 0..14) {
            if (dayOffset == 0 && skipToday) continue

            val dayCal = Calendar.getInstance(timeZone).apply {
                timeInMillis = cal.timeInMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!isDayActive(dayCal, habit.activeDaysMask)) continue

            val dayStartEpoch = dayCal.timeInMillis
            val candidate = if (scheduleType == ScheduleType.FIXED_TIMES) {
                fixedTimes.map { min ->
                    DateTimeUtils.epochAtMinuteOfDay(dayStartEpoch, min, timeZone)
                }.firstOrNull { it > effectiveBase + 15_000L }
            } else {
                val intervalMs = habit.intervalMinutes.coerceAtLeast(15) * 60_000L
                val windowStart = DateTimeUtils.epochAtMinuteOfDay(dayStartEpoch, startMin, timeZone)
                val windowEnd = DateTimeUtils.epochAtMinuteOfDay(dayStartEpoch, endMin, timeZone)
                when {
                    dayOffset > 0 || effectiveBase < windowStart -> windowStart
                    else -> {
                        val elapsed = effectiveBase - windowStart
                        val nextSlot = windowStart + ((elapsed / intervalMs) + 1L) * intervalMs
                        if (nextSlot <= windowEnd) nextSlot else null
                    }
                }
            }

            if (candidate != null) {
                val adjusted = advancePastQuietHours(
                    candidateEpochMs = candidate,
                    quietHoursEnabled = quietHoursEnabled,
                    quietStartMin = quietStartMin,
                    quietEndMin = quietEndMin,
                    timeZone = timeZone
                )
                // If advancing past quiet hours pushed past today's window, re-validate loop for next slot
                val adjustedDayIso = DateTimeUtils.todayIso(adjusted, timeZone)
                val adjustedMin = DateTimeUtils.minuteOfDay(adjusted, timeZone)
                if (adjustedDayIso == DateTimeUtils.todayIso(dayStartEpoch, timeZone) &&
                    (scheduleType == ScheduleType.FIXED_TIMES || adjustedMin <= endMin)
                ) {
                    return adjusted
                } else if (adjusted > effectiveBase) {
                    return adjusted
                }
            }
        }
        return 0L
    }

    /**
     * Enforces strictly < 7 characters for Android 16 Fluid Cloud / Live Alerts status chips.
     */
    fun formatShortCriticalText(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.length <= MAX_CRITICAL_TEXT_LEN) {
            trimmed
        } else {
            trimmed.take(MAX_CRITICAL_TEXT_LEN)
        }
    }

    fun formatTimerCriticalText(secondsRemaining: Int): String {
        val safe = secondsRemaining.coerceAtLeast(0)
        return if (safe >= 3600) {
            formatShortCriticalText("${safe / 3600}h${(safe % 3600) / 60}m")
        } else {
            formatShortCriticalText(DateTimeUtils.formatTimerMmSs(safe))
        }
    }

    fun formatCounterCriticalText(current: Int, target: Int): String {
        val candidate = "$current/$target"
        return if (candidate.length <= MAX_CRITICAL_TEXT_LEN) {
            candidate
        } else {
            formatShortCriticalText(String.format(Locale.US, "%d%%", (current * 100 / target.coerceAtLeast(1))))
        }
    }

    /**
     * Computes consecutive streak days ending today (or yesterday if today isn't completed yet).
     */
    fun computeCurrentStreak(
        snapshots: List<DailySnapshotEntity>,
        todayIso: String = DateTimeUtils.todayIso(),
        minRatioThreshold: Float = 0.5f
    ): Int {
        if (snapshots.isEmpty()) return 0
        val byDate = snapshots.associateBy { it.localDateIso }
        var streak = 0
        var offset = 0
        // Allow today to still be in progress without breaking yesterday's streak
        val todaySnap = byDate[todayIso]
        if (todaySnap == null || todaySnap.completionRatio < minRatioThreshold) {
            offset = -1
        }
        while (offset >= -365) {
            val dateIso = DateTimeUtils.dateIsoOffsetDays(offset)
            val snap = byDate[dateIso]
            if (snap != null && snap.totalHabits > 0 && snap.completionRatio >= minRatioThreshold) {
                streak++
                offset--
            } else {
                break
            }
        }
        return streak
    }

    fun computeBestStreak(
        snapshots: List<DailySnapshotEntity>,
        minRatioThreshold: Float = 0.5f
    ): Int {
        if (snapshots.isEmpty()) return 0
        val sorted = snapshots.sortedBy { it.localDateIso }
        var best = 0
        var current = 0
        for (snap in sorted) {
            if (snap.totalHabits > 0 && snap.completionRatio >= minRatioThreshold) {
                current++
                if (current > best) best = current
            } else {
                current = 0
            }
        }
        return best
    }

    fun isCounterGoalMet(currentCount: Int, dailyTarget: Int): Boolean {
        return currentCount >= dailyTarget.coerceAtLeast(1)
    }
}
