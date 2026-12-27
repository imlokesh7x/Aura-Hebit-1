package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        DailySnapshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AuraHabitDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun dailySnapshotDao(): DailySnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: AuraHabitDatabase? = null

        fun getInstance(context: Context): AuraHabitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuraHabitDatabase::class.java,
                    "aurahabit.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
