package com.example

import com.example.data.local.DailySnapshotEntity
import com.example.data.local.HabitEntity
import com.example.data.local.ScheduleType
import com.example.domain.DateTimeUtils
import com.example.domain.ScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ScheduleCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun epochUtc(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `quiet hours detects overnight span accurately`() {
        val start = 22 * 60 + 30 // 10:30 PM
        val end = 7 * 60 + 30    // 7:30 AM

        assertTrue(ScheduleCalculator.isWithinQuietHours(23 * 60, start, end))
        assertTrue(ScheduleCalculator.isWithinQuietHours(2 * 60 + 15, start, end))
        assertFalse(ScheduleCalculator.isWithinQuietHours(12 * 60, start, end))
        assertFalse(ScheduleCalculator.isWithinQuietHours(7 * 60 + 30, start, end))
    }

    @Test
    fun `quiet hours rollover pushes late evening trigger to next morning`() {
        val lateEvening = epochUtc(2026, Calendar.DECEMBER, 27, 23, 15)
        val rolled = ScheduleCalculator.advancePastQuietHours(
            candidateEpochMs = lateEvening,
            quietHoursEnabled = true,
            quietStartMin = 22 * 60 + 30,
            quietEndMin = 7 * 60 + 30,
            timeZone = utc
        )
        val expected = epochUtc(2026, Calendar.DECEMBER, 28, 7, 30)
        assertEquals(expected, rolled)
    }

    @Test
    fun `interval scheduling picks next slot inside active window`() {
        val habit = HabitEntity(
            id = 1L,
            title = "Water",
            cue = "Sip",
            category = "HYDRATION",
            iconName = "water_drop",
            colorHex = "#38BDF8",
            scheduleType = ScheduleType.INTERVAL.name,
            intervalMinutes = 60,
            windowStartMin = 9 * 60,
            windowEndMin = 20 * 60
        )
        val now = epochUtc(2026, Calendar.DECEMBER, 27, 10, 20)
        val next = ScheduleCalculator.computeNextTriggerEpochMs(
            habit = habit,
            nowEpochMs = now,
            quietHoursEnabled = false,
            timeZone = utc
        )
        assertEquals(epochUtc(2026, Calendar.DECEMBER, 27, 11, 0), next)
    }

    @Test
    fun `fixed time scheduling selects upcoming slot or wraps to next day`() {
        val habit = HabitEntity(
            id = 2L,
            title = "Breathing",
            cue = "Box",
            category = "MINDFUL",
            iconName = "air",
            colorHex = "#A78BFA",
            scheduleType = ScheduleType.FIXED_TIMES.name,
            fixedTimesJson = "[540,900,1200]" // 09:00, 15:00, 20:00
        )
        val morning = epochUtc(2026, Calendar.DECEMBER, 27, 10, 0)
        assertEquals(
            epochUtc(2026, Calendar.DECEMBER, 27, 15, 0),
            ScheduleCalculator.computeNextTriggerEpochMs(habit, morning, quietHoursEnabled = false, timeZone = utc)
        )
        val night = epochUtc(2026, Calendar.DECEMBER, 27, 21, 0)
        assertEquals(
            epochUtc(2026, Calendar.DECEMBER, 28, 9, 0),
            ScheduleCalculator.computeNextTriggerEpochMs(habit, night, quietHoursEnabled = false, timeZone = utc)
        )
    }

    @Test
    fun `short critical text is strictly under 7 characters for Fluid Cloud chip`() {
        assertTrue(ScheduleCalculator.formatShortCriticalText("00:20").length < 7)
        assertTrue(ScheduleCalculator.formatShortCriticalText("1234567890").length < 7)
        assertTrue(ScheduleCalculator.formatTimerCriticalText(3720).length < 7)
        assertTrue(ScheduleCalculator.formatCounterCriticalText(12, 16).length < 7)
        assertEquals("4/8", ScheduleCalculator.formatCounterCriticalText(4, 8))
    }

    @Test
    fun `streak engine counts consecutive active days and respects today in progress`() {
        val snaps = listOf(
            DailySnapshotEntity(DateTimeUtils.dateIsoOffsetDays(-3), 5, 6, 0.83f, 5),
            DailySnapshotEntity(DateTimeUtils.dateIsoOffsetDays(-2), 4, 6, 0.66f, 4),
            DailySnapshotEntity(DateTimeUtils.dateIsoOffsetDays(-1), 6, 6, 1.0f, 6)
        )
        assertEquals(3, ScheduleCalculator.computeCurrentStreak(snaps))
        assertEquals(3, ScheduleCalculator.computeBestStreak(snaps))
    }

    @Test
    fun `counter goal completion accurately checks target`() {
        assertFalse(ScheduleCalculator.isCounterGoalMet(3, 8))
        assertTrue(ScheduleCalculator.isCounterGoalMet(8, 8))
        assertTrue(ScheduleCalculator.isCounterGoalMet(10, 8))
    }

    @Test
    fun `dst and timezone change produces valid future timestamp`() {
        val nyTz = TimeZone.getTimeZone("America/New_York")
        val habit = HabitEntity(
            id = 5L,
            title = "Posture",
            cue = "Reset",
            category = "POSTURE",
            iconName = "accessibility_new",
            colorHex = "#2DD4BF",
            scheduleType = ScheduleType.FIXED_TIMES.name,
            fixedTimesJson = "[540]" // 09:00 local
        )
        // Spring forward weekend March 8, 2026 in New York
        val beforeDst = Calendar.getInstance(nyTz).apply {
            set(2026, Calendar.MARCH, 7, 22, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val next = ScheduleCalculator.computeNextTriggerEpochMs(
            habit = habit,
            nowEpochMs = beforeDst,
            quietHoursEnabled = true,
            quietStartMin = 22 * 60 + 30,
            quietEndMin = 7 * 60 + 30,
            timeZone = nyTz
        )
        assertTrue("Expected next trigger after spring-forward DST", next > beforeDst)
        assertEquals(9 * 60, DateTimeUtils.minuteOfDay(next, nyTz))
    }
}
