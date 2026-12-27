package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val cue: String,
    val category: String,
    val iconName: String,
    val colorHex: String,
    val habitType: String = HabitType.CHECK.name,
    val durationSeconds: Int = 60,
    val counterStepLabel: String = "glass",
    val scheduleType: String = ScheduleType.INTERVAL.name,
    val intervalMinutes: Int = 60,
    val fixedTimesJson: String = "[]",
    val activeDaysMask: Int = 0b1111111, // bit 0=Mon .. bit 6=Sun
    val windowStartMin: Int = 8 * 60,
    val windowEndMin: Int = 21 * 60,
    val dailyTarget: Int = 1,
    val soundKey: String = "dew_drop",
    val vibrateEnabled: Boolean = true,
    val showInLiveAlerts: Boolean = true,
    val allowRemoteInput: Boolean = false,
    val isQuickLogPinned: Boolean = false,
    val isEnabled: Boolean = true,
    val snoozedUntilEpochMs: Long = 0L,
    val nextTriggerEpochMs: Long = 0L,
    val pausedUntilDate: String? = null,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index("localDateIso")]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val completedAtEpochMs: Long,
    val localDateIso: String,
    val valueDelta: Int = 1,
    val note: String? = null,
    val status: String = LogStatus.DONE.name
)

@Entity(tableName = "daily_snapshots")
data class DailySnapshotEntity(
    @PrimaryKey val localDateIso: String,
    val completedHabits: Int,
    val totalHabits: Int,
    val completionRatio: Float,
    val totalEvents: Int,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
