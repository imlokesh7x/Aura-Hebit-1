package com.example.tiles

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.AuraHabitApplication
import com.example.data.local.HabitEntity
import com.example.data.local.HabitType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile 3: Immediately launches a 20s Eye Rest Live Alert countdown
 * right into OxygenOS Fluid Cloud + haptic micro-tick.
 */
class InstantBreakTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        tile.label = "Eye Rest"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "20s Live Alert"
        }
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val app = applicationContext as? AuraHabitApplication ?: return
        val container = app.container
        CoroutineScope(Dispatchers.IO).launch {
            val habit = container.repository.getAllHabits()
                .firstOrNull { it.category == "EYE_CARE" || it.habitType == HabitType.TIMED.name }
                ?: HabitEntity(
                    id = 999L,
                    title = "20-20-20 Eye Break",
                    cue = "Look 20 ft away for 20 seconds",
                    category = "EYE_CARE",
                    iconName = "visibility",
                    colorHex = "#FBBF24",
                    habitType = HabitType.TIMED.name,
                    durationSeconds = 20
                )
            val durationSec = habit.durationSeconds.coerceIn(20, 60)
            container.haptics.pillMicroTick()
            container.liveAlertManager.showLiveSessionAlert(
                habit = habit,
                targetEndEpochMs = System.currentTimeMillis() + durationSec * 1000L
            )
            qsTile?.let { tile ->
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Running ${durationSec}s"
                }
                tile.updateTile()
            }
        }
    }
}
