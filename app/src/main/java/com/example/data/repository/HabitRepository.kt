package com.example.data.repository

import com.example.data.local.DailySnapshotDao
import com.example.data.local.DailySnapshotEntity
import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogDao
import com.example.data.local.HabitLogEntity
import com.example.data.local.LogStatus
import com.example.data.preferences.UserPreferencesDataStore
import com.example.domain.DateTimeUtils
import com.example.domain.HabitPack
import com.example.domain.HabitTemplate
import com.example.domain.ScheduleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class HabitRepository(
    private val habitDao: HabitDao,
    private val logDao: HabitLogDao,
    private val snapshotDao: DailySnapshotDao,
    private val prefsDataStore: UserPreferencesDataStore
) {
    val allHabitsFlow: Flow<List<HabitEntity>> = habitDao.observeAllHabits()

    fun observeTodayLogs(dateIso: String = DateTimeUtils.todayIso()): Flow<List<HabitLogEntity>> =
        logDao.observeLogsForDate(dateIso)

    fun observeSnapshots90Days(): Flow<List<DailySnapshotEntity>> =
        snapshotDao.observeSnapshotsSince(DateTimeUtils.dateIsoOffsetDays(-89))

    fun observeLogsSince90Days(): Flow<List<HabitLogEntity>> =
        logDao.observeLogsSince(DateTimeUtils.dateIsoOffsetDays(-89))

    suspend fun getAllHabits(): List<HabitEntity> = habitDao.getAllHabits()

    suspend fun getHabitById(id: Long): HabitEntity? = habitDao.getHabitById(id)

    suspend fun getQuickLogHabit(): HabitEntity? =
        habitDao.getQuickLogPinnedHabit() ?: habitDao.getAllHabits().firstOrNull { it.isEnabled }

    suspend fun getTodayProgressMap(dateIso: String = DateTimeUtils.todayIso()): Map<Long, Int> {
        return logDao.getLogsForDate(dateIso)
            .filter { it.status == LogStatus.DONE.name }
            .groupBy { it.habitId }
            .mapValues { (_, logs) -> logs.sumOf { it.valueDelta } }
    }

    suspend fun saveHabit(habit: HabitEntity): Long {
        val prefs = prefsDataStore.getSnapshot()
        if (habit.isQuickLogPinned) {
            habitDao.clearQuickLogPins()
        }
        val nextTrigger = ScheduleCalculator.computeNextTriggerEpochMs(
            habit = habit,
            nowEpochMs = System.currentTimeMillis(),
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin,
            globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
        )
        val id = habitDao.insertHabit(habit.copy(nextTriggerEpochMs = nextTrigger))
        recalculateDailySnapshot(DateTimeUtils.todayIso())
        return id
    }

    suspend fun deleteHabit(habitId: Long) {
        habitDao.deleteHabitById(habitId)
        recalculateDailySnapshot(DateTimeUtils.todayIso())
    }

    suspend fun pinQuickLogHabit(habitId: Long) {
        habitDao.clearQuickLogPins()
        habitDao.pinQuickLogHabit(habitId)
    }

    suspend fun addTemplates(templates: List<HabitTemplate>): List<HabitEntity> {
        val existing = habitDao.getAllHabits()
        val existingTitles = existing.map { it.title.lowercase() }.toSet()
        val prefs = prefsDataStore.getSnapshot()
        val now = System.currentTimeMillis()
        val toInsert = templates
            .filter { it.title.lowercase() !in existingTitles }
            .mapIndexed { idx, tpl ->
                val entity = tpl.toEntity(sortOrder = existing.size + idx)
                val next = ScheduleCalculator.computeNextTriggerEpochMs(
                    habit = entity,
                    nowEpochMs = now,
                    quietHoursEnabled = prefs.quietHoursEnabled,
                    quietStartMin = prefs.quietStartMin,
                    quietEndMin = prefs.quietEndMin,
                    globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
                )
                entity.copy(nextTriggerEpochMs = next)
            }
        if (toInsert.isNotEmpty()) {
            val ids = habitDao.insertHabits(toInsert)
            if (existing.none { it.isQuickLogPinned }) {
                val pinIndex = toInsert.indexOfFirst { it.isQuickLogPinned }.takeIf { it >= 0 } ?: 0
                ids.getOrNull(pinIndex)?.let { habitDao.pinQuickLogHabit(it) }
            }
        }
        recalculateDailySnapshot(DateTimeUtils.todayIso())
        return habitDao.getAllHabits()
    }

    suspend fun addPack(pack: HabitPack): List<HabitEntity> = addTemplates(pack.habits)

    suspend fun logCompletion(
        habitId: Long,
        delta: Int = 1,
        note: String? = null,
        status: LogStatus = LogStatus.DONE
    ): Pair<Int, HabitEntity?> {
        val habit = habitDao.getHabitById(habitId) ?: return 0 to null
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayIso(now)
        logDao.insertLog(
            HabitLogEntity(
                habitId = habitId,
                completedAtEpochMs = now,
                localDateIso = today,
                valueDelta = delta.coerceAtLeast(1),
                note = note?.takeIf { it.isNotBlank() },
                status = status.name
            )
        )
        val totalToday = logDao.getLogsForHabitOnDate(habitId, today)
            .filter { it.status == LogStatus.DONE.name }
            .sumOf { it.valueDelta }

        val prefs = prefsDataStore.getSnapshot()
        val updated = habit.copy(
            snoozedUntilEpochMs = 0L,
            nextTriggerEpochMs = ScheduleCalculator.computeNextTriggerEpochMs(
                habit = habit.copy(snoozedUntilEpochMs = 0L),
                nowEpochMs = now,
                quietHoursEnabled = prefs.quietHoursEnabled,
                quietStartMin = prefs.quietStartMin,
                quietEndMin = prefs.quietEndMin,
                globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
            )
        )
        habitDao.updateHabit(updated)
        recalculateDailySnapshot(today)
        return totalToday to updated
    }

    suspend fun undoLastLog(habitId: Long): Int {
        val today = DateTimeUtils.todayIso()
        logDao.deleteLatestLogForHabitOnDate(habitId, today)
        recalculateDailySnapshot(today)
        return logDao.getLogsForHabitOnDate(habitId, today)
            .filter { it.status == LogStatus.DONE.name }
            .sumOf { it.valueDelta }
    }

    suspend fun snoozeHabit(habitId: Long, minutes: Int): HabitEntity? {
        val habit = habitDao.getHabitById(habitId) ?: return null
        val now = System.currentTimeMillis()
        val snoozedUntil = now + minutes.coerceAtLeast(1) * 60_000L
        val prefs = prefsDataStore.getSnapshot()
        val effective = ScheduleCalculator.advancePastQuietHours(
            candidateEpochMs = snoozedUntil,
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin
        )
        val updated = habit.copy(
            snoozedUntilEpochMs = effective,
            nextTriggerEpochMs = effective
        )
        habitDao.updateHabit(updated)
        return updated
    }

    suspend fun pauseHabitToday(habitId: Long): HabitEntity? {
        val habit = habitDao.getHabitById(habitId) ?: return null
        val today = DateTimeUtils.todayIso()
        val prefs = prefsDataStore.getSnapshot()
        val updatedBase = habit.copy(pausedUntilDate = today, snoozedUntilEpochMs = 0L)
        val next = ScheduleCalculator.computeNextTriggerEpochMs(
            habit = updatedBase,
            nowEpochMs = System.currentTimeMillis(),
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin,
            globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
        )
        val updated = updatedBase.copy(nextTriggerEpochMs = next)
        habitDao.updateHabit(updated)
        return updated
    }

    suspend fun resumeHabit(habitId: Long): HabitEntity? {
        val habit = habitDao.getHabitById(habitId) ?: return null
        val prefs = prefsDataStore.getSnapshot()
        val updatedBase = habit.copy(pausedUntilDate = null, snoozedUntilEpochMs = 0L, isEnabled = true)
        val next = ScheduleCalculator.computeNextTriggerEpochMs(
            habit = updatedBase,
            nowEpochMs = System.currentTimeMillis(),
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin,
            globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
        )
        val updated = updatedBase.copy(nextTriggerEpochMs = next)
        habitDao.updateHabit(updated)
        return updated
    }

    suspend fun resetHabitTimer(habitId: Long): HabitEntity? {
        val habit = habitDao.getHabitById(habitId) ?: return null
        val prefs = prefsDataStore.getSnapshot()
        val updatedBase = habit.copy(snoozedUntilEpochMs = 0L, pausedUntilDate = null)
        val next = ScheduleCalculator.computeNextTriggerEpochMs(
            habit = updatedBase,
            nowEpochMs = System.currentTimeMillis(),
            quietHoursEnabled = prefs.quietHoursEnabled,
            quietStartMin = prefs.quietStartMin,
            quietEndMin = prefs.quietEndMin,
            globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
        )
        val updated = updatedBase.copy(nextTriggerEpochMs = next)
        habitDao.updateHabit(updated)
        return updated
    }

    suspend fun recalculateAllSchedules(): List<HabitEntity> {
        val prefs = prefsDataStore.getSnapshot()
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayIso(now)
        val updated = habitDao.getAllHabits().map { habit ->
            val clearPause = if (habit.pausedUntilDate != null && habit.pausedUntilDate < today) null else habit.pausedUntilDate
            val cleanHabit = habit.copy(
                pausedUntilDate = clearPause,
                snoozedUntilEpochMs = if (habit.snoozedUntilEpochMs > now) habit.snoozedUntilEpochMs else 0L
            )
            val next = ScheduleCalculator.computeNextTriggerEpochMs(
                habit = cleanHabit,
                nowEpochMs = now,
                quietHoursEnabled = prefs.quietHoursEnabled,
                quietStartMin = prefs.quietStartMin,
                quietEndMin = prefs.quietEndMin,
                globalMuteUntilEpochMs = prefs.globalMuteUntilEpochMs
            )
            cleanHabit.copy(nextTriggerEpochMs = next).also { habitDao.updateHabit(it) }
        }
        recalculateDailySnapshot(today)
        return updated
    }

    suspend fun recalculateDailySnapshot(dateIso: String) {
        val habits = habitDao.getAllHabits().filter { it.isEnabled }
        if (habits.isEmpty()) {
            snapshotDao.upsertSnapshot(
                DailySnapshotEntity(dateIso, 0, 0, 0f, 0)
            )
            return
        }
        val logs = logDao.getLogsForDate(dateIso).filter { it.status == LogStatus.DONE.name }
        val totalsByHabit = logs.groupBy { it.habitId }.mapValues { (_, list) -> list.sumOf { it.valueDelta } }
        var completed = 0
        var ratioSum = 0f
        for (h in habits) {
            val done = totalsByHabit[h.id] ?: 0
            val target = h.dailyTarget.coerceAtLeast(1)
            if (done >= target) completed++
            ratioSum += (done.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
        val overallRatio = (ratioSum / habits.size.toFloat()).coerceIn(0f, 1f)
        snapshotDao.upsertSnapshot(
            DailySnapshotEntity(
                localDateIso = dateIso,
                completedHabits = completed,
                totalHabits = habits.size,
                completionRatio = overallRatio,
                totalEvents = logs.size
            )
        )
    }

    suspend fun resetTodayLogs() {
        val today = DateTimeUtils.todayIso()
        logDao.deleteLogsForDate(today)
        recalculateDailySnapshot(today)
    }

    suspend fun clearAllData() {
        logDao.deleteAllLogs()
        snapshotDao.deleteAllSnapshots()
        habitDao.deleteAllHabits()
    }

    suspend fun exportToJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val habitsArr = JSONArray()
        for (h in habitDao.getAllHabits()) {
            habitsArr.put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("cue", h.cue)
                put("category", h.category)
                put("iconName", h.iconName)
                put("colorHex", h.colorHex)
                put("habitType", h.habitType)
                put("durationSeconds", h.durationSeconds)
                put("counterStepLabel", h.counterStepLabel)
                put("scheduleType", h.scheduleType)
                put("intervalMinutes", h.intervalMinutes)
                put("fixedTimesJson", h.fixedTimesJson)
                put("activeDaysMask", h.activeDaysMask)
                put("windowStartMin", h.windowStartMin)
                put("windowEndMin", h.windowEndMin)
                put("dailyTarget", h.dailyTarget)
                put("soundKey", h.soundKey)
                put("vibrateEnabled", h.vibrateEnabled)
                put("showInLiveAlerts", h.showInLiveAlerts)
                put("allowRemoteInput", h.allowRemoteInput)
                put("isQuickLogPinned", h.isQuickLogPinned)
                put("isEnabled", h.isEnabled)
                put("sortOrder", h.sortOrder)
                put("createdAtEpochMs", h.createdAtEpochMs)
            })
        }
        root.put("habits", habitsArr)

        val logsArr = JSONArray()
        for (l in logDao.getAllLogs()) {
            logsArr.put(JSONObject().apply {
                put("habitId", l.habitId)
                put("completedAtEpochMs", l.completedAtEpochMs)
                put("localDateIso", l.localDateIso)
                put("valueDelta", l.valueDelta)
                put("note", l.note ?: "")
                put("status", l.status)
            })
        }
        root.put("logs", logsArr)
        return root.toString(2)
    }

    suspend fun importFromJson(jsonString: String): Int {
        val root = JSONObject(jsonString)
        val habitsArr = root.optJSONArray("habits") ?: return 0
        val idMap = mutableMapOf<Long, Long>()
        var imported = 0
        for (i in 0 until habitsArr.length()) {
            val obj = habitsArr.getJSONObject(i)
            val oldId = obj.optLong("id", 0L)
            val habit = HabitEntity(
                id = 0L,
                title = obj.getString("title"),
                cue = obj.optString("cue", ""),
                category = obj.optString("category", "HYDRATION"),
                iconName = obj.optString("iconName", "water_drop"),
                colorHex = obj.optString("colorHex", "#38BDF8"),
                habitType = obj.optString("habitType", "CHECK"),
                durationSeconds = obj.optInt("durationSeconds", 60),
                counterStepLabel = obj.optString("counterStepLabel", "time"),
                scheduleType = obj.optString("scheduleType", "INTERVAL"),
                intervalMinutes = obj.optInt("intervalMinutes", 60),
                fixedTimesJson = obj.optString("fixedTimesJson", "[]"),
                activeDaysMask = obj.optInt("activeDaysMask", 0b1111111),
                windowStartMin = obj.optInt("windowStartMin", 480),
                windowEndMin = obj.optInt("windowEndMin", 1260),
                dailyTarget = obj.optInt("dailyTarget", 1),
                soundKey = obj.optString("soundKey", "dew_drop"),
                vibrateEnabled = obj.optBoolean("vibrateEnabled", true),
                showInLiveAlerts = obj.optBoolean("showInLiveAlerts", true),
                allowRemoteInput = obj.optBoolean("allowRemoteInput", false),
                isQuickLogPinned = obj.optBoolean("isQuickLogPinned", false),
                isEnabled = obj.optBoolean("isEnabled", true),
                sortOrder = obj.optInt("sortOrder", i),
                createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
            )
            val newId = habitDao.insertHabit(habit)
            if (oldId != 0L) idMap[oldId] = newId
            imported++
        }

        val logsArr = root.optJSONArray("logs")
        if (logsArr != null) {
            val newLogs = mutableListOf<HabitLogEntity>()
            val datesTouched = mutableSetOf<String>()
            for (i in 0 until logsArr.length()) {
                val obj = logsArr.getJSONObject(i)
                val mappedHabitId = idMap[obj.optLong("habitId", -1L)] ?: continue
                val dateIso = obj.optString("localDateIso", DateTimeUtils.todayIso())
                datesTouched.add(dateIso)
                newLogs.add(
                    HabitLogEntity(
                        habitId = mappedHabitId,
                        completedAtEpochMs = obj.optLong("completedAtEpochMs", System.currentTimeMillis()),
                        localDateIso = dateIso,
                        valueDelta = obj.optInt("valueDelta", 1),
                        note = obj.optString("note").takeIf { it.isNotBlank() },
                        status = obj.optString("status", LogStatus.DONE.name)
                    )
                )
            }
            if (newLogs.isNotEmpty()) logDao.insertLogs(newLogs)
            for (d in datesTouched) recalculateDailySnapshot(d)
        }
        recalculateAllSchedules()
        return imported
    }

    suspend fun getTodaySnapshot(): DailySnapshotEntity? {
        val today = DateTimeUtils.todayIso()
        return snapshotDao.observeSnapshotsSince(today).first().firstOrNull()
    }
}
