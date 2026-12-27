package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.cutout.DynamicPillOverlayService
import com.example.cutout.DynamicPillState
import com.example.data.local.DailySnapshotEntity
import com.example.data.local.HabitCategory
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.HapticLevel
import com.example.data.local.LogStatus
import com.example.data.local.ThemeMode
import com.example.data.preferences.UserPreferences
import com.example.domain.DateTimeUtils
import com.example.domain.HabitPack
import com.example.domain.ScheduleCalculator
import com.example.domain.StarterPacks
import com.example.oem.oxygenos.DeviceDiagnostics
import com.example.oem.oxygenos.OxygenOsHelper
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.parseHexColor
import com.example.widgets.AuraWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AuraHabitUiState(
    val prefs: UserPreferences = UserPreferences(),
    val habits: List<HabitEntity> = emptyList(),
    val todayLogs: List<HabitLogEntity> = emptyList(),
    val todayProgressMap: Map<Long, Int> = emptyMap(),
    val snapshots90d: List<DailySnapshotEntity> = emptyList(),
    val logs90d: List<HabitLogEntity> = emptyList(),
    val completedHabitsCount: Int = 0,
    val totalActiveHabitsCount: Int = 0,
    val todayCompletionRatio: Float = 0f,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val nextHabit: HabitEntity? = null,
    val isGloballyMuted: Boolean = false,
    val nowEpochMs: Long = System.currentTimeMillis()
)

data class ActiveSessionUiState(
    val habit: HabitEntity,
    val secondsTotal: Int,
    val secondsRemaining: Int,
    val isRunning: Boolean = true,
    val isCompleted: Boolean = false
)

class AuraHabitViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val appContext: Context get() = getApplication<Application>().applicationContext

    private val _nowTick = MutableStateFlow(System.currentTimeMillis())
    private val _diagnostics = MutableStateFlow(OxygenOsHelper.collectDiagnostics(appContext))
    val diagnostics: StateFlow<DeviceDiagnostics> = _diagnostics.asStateFlow()

    private val _activeSession = MutableStateFlow<ActiveSessionUiState?>(null)
    val activeSession: StateFlow<ActiveSessionUiState?> = _activeSession.asStateFlow()

    private val _pillOverride = MutableStateFlow<DynamicPillState?>(null)
    val pillOverride: StateFlow<DynamicPillState?> = _pillOverride.asStateFlow()

    private val _celebrationKey = MutableStateFlow(0)
    val celebrationKey: StateFlow<Int> = _celebrationKey.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var sessionTimerJob: Job? = null
    private var pillAutoClearJob: Job? = null

    val uiState: StateFlow<AuraHabitUiState> = combine(
        container.preferences.preferencesFlow,
        container.repository.allHabitsFlow,
        container.repository.observeTodayLogs(),
        container.repository.observeSnapshots90Days(),
        container.repository.observeLogsSince90Days(),
        _nowTick
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val habits = values[1] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val todayLogs = values[2] as List<HabitLogEntity>
        @Suppress("UNCHECKED_CAST")
        val snapshots = values[3] as List<DailySnapshotEntity>
        @Suppress("UNCHECKED_CAST")
        val logs90d = values[4] as List<HabitLogEntity>
        val now = values[5] as Long

        container.haptics.level = prefs.hapticLevel

        val progressMap = todayLogs
            .filter { it.status == LogStatus.DONE.name }
            .groupBy { it.habitId }
            .mapValues { (_, list) -> list.sumOf { it.valueDelta } }

        val activeHabits = habits.filter { it.isEnabled }
        val completedCount = activeHabits.count {
            (progressMap[it.id] ?: 0) >= it.dailyTarget.coerceAtLeast(1)
        }
        val ratioSum = activeHabits.sumOf { h ->
            ((progressMap[h.id] ?: 0).toFloat() / h.dailyTarget.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f).toDouble()
        }.toFloat()
        val overallRatio = if (activeHabits.isEmpty()) 0f else (ratioSum / activeHabits.size).coerceIn(0f, 1f)

        val currentStreak = ScheduleCalculator.computeCurrentStreak(snapshots)
        val bestStreak = ScheduleCalculator.computeBestStreak(snapshots)
        val isMuted = prefs.globalMuteUntilEpochMs > now
        val nextHabit = activeHabits
            .filter { (progressMap[it.id] ?: 0) < it.dailyTarget.coerceAtLeast(1) && it.nextTriggerEpochMs > now }
            .minByOrNull { it.nextTriggerEpochMs }

        AuraHabitUiState(
            prefs = prefs,
            habits = habits,
            todayLogs = todayLogs,
            todayProgressMap = progressMap,
            snapshots90d = snapshots,
            logs90d = logs90d,
            completedHabitsCount = completedCount,
            totalActiveHabitsCount = activeHabits.size,
            todayCompletionRatio = overallRatio,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            nextHabit = nextHabit,
            isGloballyMuted = isMuted,
            nowEpochMs = now
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AuraHabitUiState()
    )

    init {
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _nowTick.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshDiagnostics() {
        _diagnostics.value = OxygenOsHelper.collectDiagnostics(appContext)
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun dismissDynamicPill() {
        pillAutoClearJob?.cancel()
        _pillOverride.value = null
    }

    private fun showPillToast(message: String, color: Color = EmeraldGlow, durationMs: Long = 2800L) {
        pillAutoClearJob?.cancel()
        _pillOverride.value = DynamicPillState.ToastConfirm(message, color)
        pillAutoClearJob = viewModelScope.launch {
            delay(durationMs)
            _pillOverride.value = null
        }
    }

    fun previewDynamicPill(title: String = "Live Alert Active", subtitle: String = "Fluid Cloud Ready", color: Color = EmeraldGlow) {
        container.haptics.pillMicroTick()
        pillAutoClearJob?.cancel()
        _pillOverride.value = DynamicPillState.AlertPreview(title, subtitle, color)
        val prefs = uiState.value.prefs
        if (prefs.overlayDynamicPillEnabled && OxygenOsHelper.collectDiagnostics(appContext).overlayPermissionGranted) {
            DynamicPillOverlayService.showPreview(appContext, "$title • $subtitle", prefs.pillOffsetXDp, prefs.pillOffsetYDp)
        }
        pillAutoClearJob = viewModelScope.launch {
            delay(3600L)
            _pillOverride.value = null
        }
    }

    fun previewNotification(habit: HabitEntity) {
        container.haptics.pillMicroTick()
        val current = uiState.value.todayProgressMap[habit.id] ?: 0
        container.liveAlertManager.showHabitReminder(habit, current, isPreview = true)
        if (habit.showInLiveAlerts && uiState.value.prefs.liveAlertsEnabled) {
            container.liveAlertManager.showLiveSessionAlert(
                habit = habit,
                targetEndEpochMs = System.currentTimeMillis() + habit.durationSeconds.coerceAtLeast(20) * 1000L,
                progressCurrent = current,
                progressTotal = habit.dailyTarget,
                isPreview = true
            )
        }
        showPillToast("Preview sent to shade", parseHexColor(habit.colorHex))
    }

    fun completeOnboarding(selectedPackIds: Set<String>) {
        viewModelScope.launch {
            val templates = if (selectedPackIds.isEmpty()) {
                StarterPacks.DEFAULT_STARTER_HABITS
            } else {
                StarterPacks.ALL_PACKS
                    .filter { it.id in selectedPackIds }
                    .flatMap { it.habits }
                    .ifEmpty { StarterPacks.DEFAULT_STARTER_HABITS }
            }
            val added = container.repository.addTemplates(templates)
            added.forEach { container.scheduler.scheduleHabit(it) }
            container.preferences.setOnboardingCompleted(true)
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
            showPillToast("Welcome to AuraHabit • ${added.size} habits ready")
        }
    }

    fun completeOrIncrementHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val (newCount, updated) = container.repository.logCompletion(habit.id, delta = 1)
            val accent = parseHexColor(habit.colorHex)
            val metGoal = ScheduleCalculator.isCounterGoalMet(newCount, habit.dailyTarget)
            if (metGoal) {
                container.haptics.milestoneBurst()
                _celebrationKey.value += 1
                showPillToast("${habit.title} complete • $newCount/${habit.dailyTarget}", accent)
            } else {
                container.haptics.habitCheckOff()
                showPillToast("${habit.title} $newCount/${habit.dailyTarget}", accent)
            }
            updated?.let { container.scheduler.scheduleHabit(it) }
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
        }
    }

    fun snoozeHabit(habit: HabitEntity, minutes: Int) {
        viewModelScope.launch {
            val updated = container.repository.snoozeHabit(habit.id, minutes)
            container.haptics.pillMicroTick()
            updated?.let { container.scheduler.scheduleHabit(it) }
            showPillToast("Snoozed ${habit.title} • ${minutes}m", Color(0xFFFBBF24))
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
        }
    }

    fun pauseHabitToday(habit: HabitEntity) {
        viewModelScope.launch {
            val updated = container.repository.pauseHabitToday(habit.id)
            container.haptics.pillMicroTick()
            updated?.let { container.scheduler.scheduleHabit(it) }
            showPillToast("${habit.title} paused today", Color(0xFFFBBF24))
            container.refreshShadeSummary()
        }
    }

    fun resumeHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val updated = container.repository.resumeHabit(habit.id)
            container.haptics.pillMicroTick()
            updated?.let { container.scheduler.scheduleHabit(it) }
            showPillToast("${habit.title} resumed", parseHexColor(habit.colorHex))
            container.refreshShadeSummary()
        }
    }

    fun resetHabitTimer(habit: HabitEntity) {
        viewModelScope.launch {
            val updated = container.repository.resetHabitTimer(habit.id)
            container.haptics.pillMicroTick()
            updated?.let { container.scheduler.scheduleHabit(it) }
            showPillToast("Timer reset for ${habit.title}")
            container.refreshShadeSummary()
        }
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val id = container.repository.saveHabit(habit)
            val saved = container.repository.getHabitById(id)
            saved?.let { container.scheduler.scheduleHabit(it) }
            container.haptics.habitCheckOff()
            showPillToast("Saved ${habit.title}", parseHexColor(habit.colorHex))
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            container.scheduler.cancelHabit(habitId)
            container.liveAlertManager.cancelHabitReminder(habitId)
            container.repository.deleteHabit(habitId)
            container.haptics.pillMicroTick()
            showPillToast("Habit deleted")
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
        }
    }

    fun addHabitPack(pack: HabitPack) {
        viewModelScope.launch {
            val habits = container.repository.addPack(pack)
            habits.forEach { container.scheduler.scheduleHabit(it) }
            container.haptics.milestoneBurst()
            _celebrationKey.value += 1
            showPillToast("Added ${pack.title}", parseHexColor(pack.accentHex))
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
        }
    }

    fun toggleGlobalMute1Hour() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val currentlyMuted = uiState.value.prefs.globalMuteUntilEpochMs > now
            val nextMute = if (currentlyMuted) 0L else now + 3_600_000L
            container.preferences.setGlobalMuteUntil(nextMute)
            container.haptics.pillMicroTick()
            container.scheduler.rescheduleAll()
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
            showPillToast(
                if (currentlyMuted) "Reminders resumed" else "All reminders muted for 1h",
                if (currentlyMuted) EmeraldGlow else Color(0xFFFBBF24)
            )
        }
    }

    // --- Live Timed Session Engine ---
    fun startSession(habit: HabitEntity) {
        val total = habit.durationSeconds.coerceAtLeast(15)
        sessionTimerJob?.cancel()
        _activeSession.value = ActiveSessionUiState(
            habit = habit,
            secondsTotal = total,
            secondsRemaining = total,
            isRunning = true,
            isCompleted = false
        )
        container.haptics.pillMicroTick()
        if (habit.showInLiveAlerts && uiState.value.prefs.liveAlertsEnabled) {
            container.liveAlertManager.showLiveSessionAlert(
                habit = habit,
                targetEndEpochMs = System.currentTimeMillis() + total * 1000L,
                progressCurrent = uiState.value.todayProgressMap[habit.id] ?: 0,
                progressTotal = habit.dailyTarget
            )
        }
        startSessionLoop()
    }

    fun toggleSessionPause() {
        val cur = _activeSession.value ?: return
        if (cur.isCompleted) return
        val nextRunning = !cur.isRunning
        _activeSession.value = cur.copy(isRunning = nextRunning)
        container.haptics.pillMicroTick()
        if (nextRunning) {
            if (cur.habit.showInLiveAlerts && uiState.value.prefs.liveAlertsEnabled) {
                container.liveAlertManager.showLiveSessionAlert(
                    habit = cur.habit,
                    targetEndEpochMs = System.currentTimeMillis() + cur.secondsRemaining * 1000L
                )
            }
            startSessionLoop()
        } else {
            sessionTimerJob?.cancel()
            container.liveAlertManager.cancelLiveSessionAlert()
        }
    }

    private fun startSessionLoop() {
        sessionTimerJob?.cancel()
        sessionTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _activeSession.value ?: break
                if (!cur.isRunning || cur.isCompleted) break
                val nextRem = (cur.secondsRemaining - 1).coerceAtLeast(0)
                // Gentle haptic breathing phase cue every 4 seconds for Mindful habits
                val elapsed = cur.secondsTotal - nextRem
                if (HabitCategory.fromName(cur.habit.category) == HabitCategory.MINDFUL &&
                    elapsed > 0 && elapsed % 4 == 0 && nextRem > 0
                ) {
                    container.haptics.breathingPhaseCue()
                }
                if (nextRem == 0) {
                    _activeSession.value = cur.copy(secondsRemaining = 0, isRunning = false, isCompleted = true)
                    completeOrIncrementHabit(cur.habit)
                    container.liveAlertManager.cancelLiveSessionAlert()
                    break
                } else {
                    _activeSession.value = cur.copy(secondsRemaining = nextRem)
                }
            }
        }
    }

    fun finishActiveSessionEarly() {
        val cur = _activeSession.value ?: return
        sessionTimerJob?.cancel()
        container.liveAlertManager.cancelLiveSessionAlert()
        completeOrIncrementHabit(cur.habit)
        _activeSession.value = null
    }

    fun snoozeAndCloseSession(minutes: Int) {
        val cur = _activeSession.value ?: return
        sessionTimerJob?.cancel()
        container.liveAlertManager.cancelLiveSessionAlert()
        snoozeHabit(cur.habit, minutes)
        _activeSession.value = null
    }

    fun closeActiveSession() {
        sessionTimerJob?.cancel()
        container.liveAlertManager.cancelLiveSessionAlert()
        _activeSession.value = null
    }

    // --- Settings Actions ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.preferences.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.preferences.setDynamicColor(enabled) }
    }

    fun setHapticLevel(level: HapticLevel) {
        viewModelScope.launch {
            container.preferences.setHapticLevel(level)
            container.haptics.level = level
            container.haptics.habitCheckOff()
        }
    }

    fun setQuietHours(enabled: Boolean, startMin: Int, endMin: Int) {
        viewModelScope.launch {
            container.preferences.setQuietHours(enabled, startMin, endMin)
            container.scheduler.rescheduleAll()
            showPillToast("Quiet hours updated")
        }
    }

    fun setLiveAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.setLiveAlertsEnabled(enabled)
            if (!enabled) container.liveAlertManager.cancelLiveSessionAlert()
        }
    }

    fun setInAppDynamicPillEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferences.setInAppDynamicPillEnabled(enabled) }
    }

    fun setOverlayDynamicPillEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.setOverlayDynamicPillEnabled(enabled)
            if (!enabled) {
                DynamicPillOverlayService.stop(appContext)
            }
        }
    }

    fun setPersistentSummaryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.setPersistentSummaryEnabled(enabled)
            container.refreshShadeSummary()
        }
    }

    fun setPillOffsets(xDp: Float, yDp: Float) {
        viewModelScope.launch { container.preferences.setPillOffsets(xDp, yDp) }
    }

    fun previewChime(soundKey: String) {
        viewModelScope.launch {
            container.preferences.setDefaultSoundKey(soundKey)
            container.chimeSynthesizer.playPreview(soundKey)
            container.haptics.pillMicroTick()
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = container.repository.exportToJson()
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                showPillToast("Backup exported cleanly")
            } catch (e: Exception) {
                _statusBanner.value = "Export failed: ${e.message}"
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: ""
                }
                if (json.isBlank()) {
                    _statusBanner.value = "Selected file is empty."
                    return@launch
                }
                val count = container.repository.importFromJson(json)
                container.scheduler.rescheduleAll()
                container.refreshShadeSummary()
                AuraWidgetUpdater.updateAll(appContext)
                showPillToast("Restored $count habits from backup")
            } catch (e: Exception) {
                _statusBanner.value = "Import failed: invalid backup JSON"
            }
        }
    }

    fun resetTodayLogs() {
        viewModelScope.launch {
            container.repository.resetTodayLogs()
            container.haptics.pillMicroTick()
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
            showPillToast("Today's progress reset")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            uiState.value.habits.forEach { container.scheduler.cancelHabit(it.id) }
            container.repository.clearAllData()
            container.liveAlertManager.cancelLiveSessionAlert()
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(appContext)
            showPillToast("All habit data cleared")
        }
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuraHabitViewModel(application, container) as T
        }
    }
}
