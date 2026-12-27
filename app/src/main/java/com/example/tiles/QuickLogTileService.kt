package com.example.tiles

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.AuraHabitApplication
import com.example.domain.DateTimeUtils
import com.example.widgets.AuraWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile 1: 1-tap quick log for the user's pinned habit (default: Hydration).
 */
class QuickLogTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? AuraHabitApplication ?: return
        val container = app.container
        CoroutineScope(Dispatchers.IO).launch {
            val habit = container.repository.getQuickLogHabit() ?: return@launch
            val (newCount, updated) = container.repository.logCompletion(habit.id, delta = 1)
            container.haptics.habitCheckOff()
            updated?.let { container.scheduler.scheduleHabit(it) }
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(applicationContext)
            updateTileUi(habit.title, newCount, habit.dailyTarget)
        }
    }

    private fun refreshTile() {
        val app = applicationContext as? AuraHabitApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val habit = app.container.repository.getQuickLogHabit()
            if (habit == null) {
                updateTileUi("Log Habit", 0, 1)
                return@launch
            }
            val progress = app.container.repository.getTodayProgressMap(DateTimeUtils.todayIso())
            val current = progress[habit.id] ?: 0
            updateTileUi(habit.title, current, habit.dailyTarget)
        }
    }

    private fun updateTileUi(title: String, current: Int, target: Int) {
        val tile = qsTile ?: return
        val done = current >= target.coerceAtLeast(1)
        tile.label = if (title.length > 14) title.take(14) else title
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "$current/$target"
        }
        tile.state = if (done) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
