package com.example.tiles

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.AuraHabitApplication
import com.example.widgets.AuraWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile 2: Toggles all AuraHabit reminders between ON and Paused 1h.
 */
class RemindersToggleTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? AuraHabitApplication ?: return
        val container = app.container
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = container.preferences.getSnapshot()
            val now = System.currentTimeMillis()
            val isMuted = prefs.globalMuteUntilEpochMs > now
            val nextMute = if (isMuted) 0L else now + 3_600_000L
            container.preferences.setGlobalMuteUntil(nextMute)
            container.haptics.pillMicroTick()
            container.scheduler.rescheduleAll()
            container.refreshShadeSummary()
            AuraWidgetUpdater.updateAll(applicationContext)
            updateTileUi(isActive = nextMute == 0L)
        }
    }

    private fun refreshTile() {
        val app = applicationContext as? AuraHabitApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val prefs = app.container.preferences.getSnapshot()
            val isMuted = prefs.globalMuteUntilEpochMs > System.currentTimeMillis()
            updateTileUi(isActive = !isMuted)
        }
    }

    private fun updateTileUi(isActive: Boolean) {
        val tile = qsTile ?: return
        tile.label = "AuraHabit"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (isActive) "Reminders ON" else "Paused 1h"
        }
        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
