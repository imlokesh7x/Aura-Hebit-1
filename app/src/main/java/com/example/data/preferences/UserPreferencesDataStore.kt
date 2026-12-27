package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.HapticLevel
import com.example.data.local.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aurahabit_prefs")

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.OLED_DARK,
    val dynamicColor: Boolean = false,
    val hapticLevel: HapticLevel = HapticLevel.CRISP,
    val quietHoursEnabled: Boolean = true,
    val quietStartMin: Int = 22 * 60 + 30, // 10:30 PM
    val quietEndMin: Int = 7 * 60 + 30,    // 7:30 AM
    val liveAlertsEnabled: Boolean = true,
    val inAppDynamicPillEnabled: Boolean = true,
    val overlayDynamicPillEnabled: Boolean = false, // Opt-in, OFF by default
    val persistentSummaryEnabled: Boolean = false,
    val globalMuteUntilEpochMs: Long = 0L,
    val pillOffsetXDp: Float = 0f,
    val pillOffsetYDp: Float = 0f,
    val defaultSoundKey: String = "dew_drop",
    val dismissedLiveAlertHabitId: Long = -1L,
    val lastRolloverDateIso: String = ""
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTIC_LEVEL = stringPreferencesKey("haptic_level")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_MIN = intPreferencesKey("quiet_start_min")
        val QUIET_END_MIN = intPreferencesKey("quiet_end_min")
        val LIVE_ALERTS_ENABLED = booleanPreferencesKey("live_alerts_enabled")
        val IN_APP_DYNAMIC_PILL = booleanPreferencesKey("in_app_dynamic_pill")
        val OVERLAY_DYNAMIC_PILL = booleanPreferencesKey("overlay_dynamic_pill")
        val PERSISTENT_SUMMARY = booleanPreferencesKey("persistent_summary")
        val GLOBAL_MUTE_UNTIL = longPreferencesKey("global_mute_until")
        val PILL_OFFSET_X = floatPreferencesKey("pill_offset_x")
        val PILL_OFFSET_Y = floatPreferencesKey("pill_offset_y")
        val DEFAULT_SOUND_KEY = stringPreferencesKey("default_sound_key")
        val DISMISSED_LIVE_ALERT_HABIT = longPreferencesKey("dismissed_live_alert_habit")
        val LAST_ROLLOVER_DATE = stringPreferencesKey("last_rollover_date")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE] ?: ThemeMode.OLED_DARK.name),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            hapticLevel = HapticLevel.fromName(prefs[Keys.HAPTIC_LEVEL] ?: HapticLevel.CRISP.name),
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartMin = prefs[Keys.QUIET_START_MIN] ?: (22 * 60 + 30),
            quietEndMin = prefs[Keys.QUIET_END_MIN] ?: (7 * 60 + 30),
            liveAlertsEnabled = prefs[Keys.LIVE_ALERTS_ENABLED] ?: true,
            inAppDynamicPillEnabled = prefs[Keys.IN_APP_DYNAMIC_PILL] ?: true,
            overlayDynamicPillEnabled = prefs[Keys.OVERLAY_DYNAMIC_PILL] ?: false,
            persistentSummaryEnabled = prefs[Keys.PERSISTENT_SUMMARY] ?: false,
            globalMuteUntilEpochMs = prefs[Keys.GLOBAL_MUTE_UNTIL] ?: 0L,
            pillOffsetXDp = prefs[Keys.PILL_OFFSET_X] ?: 0f,
            pillOffsetYDp = prefs[Keys.PILL_OFFSET_Y] ?: 0f,
            defaultSoundKey = prefs[Keys.DEFAULT_SOUND_KEY] ?: "dew_drop",
            dismissedLiveAlertHabitId = prefs[Keys.DISMISSED_LIVE_ALERT_HABIT] ?: -1L,
            lastRolloverDateIso = prefs[Keys.LAST_ROLLOVER_DATE] ?: ""
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHapticLevel(level: HapticLevel) {
        context.dataStore.edit { it[Keys.HAPTIC_LEVEL] = level.name }
    }

    suspend fun setQuietHours(enabled: Boolean, startMin: Int, endMin: Int) {
        context.dataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_START_MIN] = startMin
            it[Keys.QUIET_END_MIN] = endMin
        }
    }

    suspend fun setLiveAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_ALERTS_ENABLED] = enabled }
    }

    suspend fun setInAppDynamicPillEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IN_APP_DYNAMIC_PILL] = enabled }
    }

    suspend fun setOverlayDynamicPillEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OVERLAY_DYNAMIC_PILL] = enabled }
    }

    suspend fun setPersistentSummaryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSISTENT_SUMMARY] = enabled }
    }

    suspend fun setGlobalMuteUntil(epochMs: Long) {
        context.dataStore.edit { it[Keys.GLOBAL_MUTE_UNTIL] = epochMs }
    }

    suspend fun setPillOffsets(xDp: Float, yDp: Float) {
        context.dataStore.edit {
            it[Keys.PILL_OFFSET_X] = xDp.coerceIn(-8f, 8f)
            it[Keys.PILL_OFFSET_Y] = yDp.coerceIn(-8f, 8f)
        }
    }

    suspend fun setDefaultSoundKey(soundKey: String) {
        context.dataStore.edit { it[Keys.DEFAULT_SOUND_KEY] = soundKey }
    }

    suspend fun setDismissedLiveAlertHabitId(habitId: Long) {
        context.dataStore.edit { it[Keys.DISMISSED_LIVE_ALERT_HABIT] = habitId }
    }

    suspend fun setLastRolloverDate(dateIso: String) {
        context.dataStore.edit { it[Keys.LAST_ROLLOVER_DATE] = dateIso }
    }
}
