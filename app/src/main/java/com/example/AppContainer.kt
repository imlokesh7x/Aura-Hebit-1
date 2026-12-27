package com.example

import android.content.Context
import com.example.audio.ChimeSynthesizer
import com.example.data.local.AuraHabitDatabase
import com.example.data.preferences.UserPreferencesDataStore
import com.example.data.repository.HabitRepository
import com.example.domain.DateTimeUtils
import com.example.haptics.HabitHaptics
import com.example.livealerts.LiveAlertNotificationManager
import com.example.livealerts.PersistentSummaryNotificationManager
import com.example.scheduler.ReminderScheduler

class AppContainer(private val context: Context) {
    val database: AuraHabitDatabase = AuraHabitDatabase.getInstance(context)
    val preferences: UserPreferencesDataStore = UserPreferencesDataStore(context)
    val haptics: HabitHaptics = HabitHaptics(context)
    val chimeSynthesizer: ChimeSynthesizer = ChimeSynthesizer(context)
    val liveAlertManager: LiveAlertNotificationManager = LiveAlertNotificationManager(context)
    val persistentSummaryManager: PersistentSummaryNotificationManager =
        PersistentSummaryNotificationManager(context)

    val repository: HabitRepository = HabitRepository(
        habitDao = database.habitDao(),
        logDao = database.habitLogDao(),
        snapshotDao = database.dailySnapshotDao(),
        prefsDataStore = preferences
    )

    val scheduler: ReminderScheduler = ReminderScheduler(
        context = context,
        repository = repository
    )

    suspend fun refreshShadeSummary() {
        val prefs = preferences.getSnapshot()
        if (!prefs.persistentSummaryEnabled) {
            persistentSummaryManager.updateSummary(false, 0, 0, null, false)
            return
        }
        val habits = repository.getAllHabits().filter { it.isEnabled }
        val progress = repository.getTodayProgressMap(DateTimeUtils.todayIso())
        val completed = habits.count { (progress[it.id] ?: 0) >= it.dailyTarget.coerceAtLeast(1) }
        val now = System.currentTimeMillis()
        val isMuted = prefs.globalMuteUntilEpochMs > now
        val next = habits
            .filter { (progress[it.id] ?: 0) < it.dailyTarget.coerceAtLeast(1) && it.nextTriggerEpochMs > now }
            .minByOrNull { it.nextTriggerEpochMs }
        persistentSummaryManager.updateSummary(
            enabled = true,
            completedCount = completed,
            totalCount = habits.size,
            nextHabit = next,
            isGloballyMuted = isMuted
        )
    }
}
