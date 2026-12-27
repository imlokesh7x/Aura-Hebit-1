package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    fun observeHabitById(id: Long): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE isQuickLogPinned = 1 LIMIT 1")
    suspend fun getQuickLogPinnedHabit(): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>): List<Long>

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Query("UPDATE habits SET isQuickLogPinned = 0")
    suspend fun clearQuickLogPins()

    @Query("UPDATE habits SET isQuickLogPinned = 1 WHERE id = :habitId")
    suspend fun pinQuickLogHabit(habitId: Long)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}

@Dao
interface HabitLogDao {
    @Query("SELECT * FROM habit_logs WHERE localDateIso = :dateIso ORDER BY completedAtEpochMs DESC")
    fun observeLogsForDate(dateIso: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE localDateIso = :dateIso ORDER BY completedAtEpochMs DESC")
    suspend fun getLogsForDate(dateIso: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND localDateIso = :dateIso")
    suspend fun getLogsForHabitOnDate(habitId: Long, dateIso: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE localDateIso >= :fromDateIso ORDER BY completedAtEpochMs DESC")
    fun observeLogsSince(fromDateIso: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE localDateIso >= :fromDateIso ORDER BY completedAtEpochMs DESC")
    suspend fun getLogsSince(fromDateIso: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs ORDER BY completedAtEpochMs DESC")
    suspend fun getAllLogs(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE localDateIso = :dateIso")
    suspend fun deleteLogsForDate(dateIso: String)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND localDateIso = :dateIso AND id = (SELECT id FROM habit_logs WHERE habitId = :habitId AND localDateIso = :dateIso ORDER BY completedAtEpochMs DESC LIMIT 1)")
    suspend fun deleteLatestLogForHabitOnDate(habitId: Long, dateIso: String)

    @Query("DELETE FROM habit_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface DailySnapshotDao {
    @Query("SELECT * FROM daily_snapshots WHERE localDateIso >= :fromDateIso ORDER BY localDateIso ASC")
    fun observeSnapshotsSince(fromDateIso: String): Flow<List<DailySnapshotEntity>>

    @Query("SELECT * FROM daily_snapshots ORDER BY localDateIso ASC")
    suspend fun getAllSnapshots(): List<DailySnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: DailySnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(snapshots: List<DailySnapshotEntity>)

    @Query("DELETE FROM daily_snapshots")
    suspend fun deleteAllSnapshots()
}
