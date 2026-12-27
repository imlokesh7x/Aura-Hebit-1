package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure Calendar/TimeZone helper ensuring full compatibility across API 24-37+
 * without requiring core library desugaring.
 */
object DateTimeUtils {

    fun todayIso(
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = timeZone
        return sdf.format(Date(nowEpochMs))
    }

    fun dateIsoOffsetDays(
        daysOffset: Int,
        baseEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = baseEpochMs
            add(Calendar.DAY_OF_YEAR, daysOffset)
        }
        return todayIso(cal.timeInMillis, timeZone)
    }

    fun dayOfWeekMaskBit(cal: Calendar): Int {
        // Calendar.MONDAY=2 .. Calendar.SATURDAY=7, Calendar.SUNDAY=1
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun minuteOfDay(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatMinutesOfDay(minutes: Int): String {
        val normalized = ((minutes % 1440) + 1440) % 1440
        val hour24 = normalized / 60
        val min = normalized % 60
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, period)
    }

    fun formatDisplayDate(epochMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(epochMs))
    }

    fun formatMonthShort(dateIso: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return ""
            SimpleDateFormat("MMM", Locale.getDefault()).format(date)
        } catch (_: Exception) {
            ""
        }
    }

    fun formatWeekdayShort(dateIso: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateIso) ?: return ""
            SimpleDateFormat("EEE", Locale.getDefault()).format(date)
        } catch (_: Exception) {
            ""
        }
    }

    fun formatGreeting(epochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return when (cal.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Wind down"
        }
    }

    fun formatCountdown(targetEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): String {
        if (targetEpochMs <= 0L) return "Unscheduled"
        val diffMs = (targetEpochMs - nowEpochMs).coerceAtLeast(0L)
        if (diffMs == 0L) return "Now"
        val totalSeconds = diffMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours >= 24L -> "${hours / 24L}d"
            hours > 0L -> String.format(Locale.US, "%dh %dm", hours, minutes)
            minutes > 0L -> String.format(Locale.US, "%dm", minutes)
            else -> String.format(Locale.US, "%ds", seconds.coerceAtLeast(1L))
        }
    }

    fun formatTimerMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun parseFixedTimesJson(json: String): List<Int> {
        if (json.isBlank()) return emptyList()
        return try {
            val cleaned = json.trim().removePrefix("[").removeSuffix("]")
            if (cleaned.isBlank()) return emptyList()
            cleaned.split(",")
                .mapNotNull { token ->
                    val t = token.trim().removeSurrounding("\"")
                    if (t.contains(":")) {
                        val parts = t.split(":")
                        val h = parts.getOrNull(0)?.toIntOrNull()
                        val m = parts.getOrNull(1)?.toIntOrNull()
                        if (h != null && m != null && h in 0..23 && m in 0..59) h * 60 + m else null
                    } else {
                        t.toIntOrNull()?.takeIf { it in 0..1439 }
                    }
                }
                .distinct()
                .sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeFixedTimesJson(minutesList: List<Int>): String {
        return minutesList.distinct().sorted()
            .joinToString(prefix = "[", postfix = "]", separator = ",")
    }

    fun hourBucketOfEpoch(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun startOfDayEpochMs(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun epochAtMinuteOfDay(
        baseDayEpochMs: Long,
        minuteOfDay: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = baseDayEpochMs
            set(Calendar.HOUR_OF_DAY, (minuteOfDay / 60).coerceIn(0, 23))
            set(Calendar.MINUTE, (minuteOfDay % 60).coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
