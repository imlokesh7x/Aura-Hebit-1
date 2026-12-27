package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChimeSynthesizer
import com.example.data.local.HapticLevel
import com.example.data.local.ThemeMode
import com.example.domain.DateTimeUtils
import com.example.oem.oxygenos.DeviceDiagnostics
import com.example.oem.oxygenos.OxygenOsHelper
import com.example.oem.oxygenos.QuickTileType
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmberRose
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TealGlow
import com.example.ui.viewmodel.AuraHabitUiState

@Composable
fun SettingsScreen(
    state: AuraHabitUiState,
    diagnostics: DeviceDiagnostics,
    onRefreshDiagnostics: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onHapticLevel: (HapticLevel) -> Unit,
    onQuietHours: (Boolean, Int, Int) -> Unit,
    onLiveAlertsToggle: (Boolean) -> Unit,
    onInAppPillToggle: (Boolean) -> Unit,
    onOverlayPillToggle: (Boolean) -> Unit,
    onPersistentSummaryToggle: (Boolean) -> Unit,
    onPillOffsets: (Float, Float) -> Unit,
    onPreviewDynamicPill: () -> Unit,
    onPreviewChime: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onResetToday: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    val prefs = state.prefs
    var showClearDialog by remember { mutableStateOf(false) }
    var tipsExpanded by remember { mutableStateOf(true) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshDiagnostics() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 74.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp
            )
            Text(
                text = "Dynamic Island Studio & OnePlus Reliability Center",
                color = colors.textSecondary,
                fontFamily = InterFont,
                fontSize = 13.sp
            )
        }

        // 1. Appearance & Haptics
        item {
            SettingsCard("Appearance & Tactile Feel") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val active = prefs.themeMode == mode
                        ChipChoice(mode.label, active, Modifier.weight(1f)) { onThemeMode(mode) }
                    }
                }
                SettingsSwitch("Material You Dynamic Color", "Blend accents with wallpaper", prefs.dynamicColor, onDynamicColor)
                Text("Haptic Intensity (X-Axis Linear Motor)", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HapticLevel.entries.forEach { lvl ->
                        ChipChoice(lvl.label, prefs.hapticLevel == lvl, Modifier.weight(1f)) { onHapticLevel(lvl) }
                    }
                }
                Text(
                    text = "Display tuning: 120 Hz fixed-source frame hint active on supported AMOLED displays.",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // 2. Dynamic Island & Fluid Cloud Studio
        item {
            SettingsCard("Dynamic Island & Fluid Cloud Studio") {
                SettingsSwitch(
                    "Android 16 Live Updates / Fluid Cloud",
                    if (diagnostics.promotedLiveUpdatesSupported) {
                        if (diagnostics.promotedLiveUpdatesGranted) "Active around punch-hole camera"
                        else "Permission off — tap Manage below"
                    } else "Fallback countdown notification on Android ${diagnostics.androidVersion}",
                    prefs.liveAlertsEnabled,
                    onLiveAlertsToggle
                )
                SettingsSwitch(
                    "In-App Cutout Dynamic Pill",
                    "Zero-permission pill hugging the Nord CE 4 camera",
                    prefs.inAppDynamicPillEnabled,
                    onInAppPillToggle
                )
                SettingsSwitch(
                    "Floating Overlay Pill (Opt-In)",
                    if (diagnostics.overlayPermissionGranted) "Overlay granted • auto-hides in landscape" else "OFF by default • requires overlay permission",
                    prefs.overlayDynamicPillEnabled
                ) { enable ->
                    if (enable && !diagnostics.overlayPermissionGranted) {
                        OxygenOsHelper.openOverlayPermissionSettings(context)
                    } else {
                        onOverlayPillToggle(enable)
                    }
                }
                SettingsSwitch(
                    "Persistent Shade Control Bar",
                    "Quiet non-promoted hub card in notification shade",
                    prefs.persistentSummaryEnabled,
                    onPersistentSummaryToggle
                )

                // Cutout alignment sliders (±8dp)
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cutout Fine-Tune X", color = colors.textSecondary, fontSize = 12.sp)
                        Text("${String.format("%.1f", prefs.pillOffsetXDp)} dp", color = colors.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.pillOffsetXDp,
                        onValueChange = { onPillOffsets(it, prefs.pillOffsetYDp) },
                        valueRange = -8f..8f,
                        colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Cutout Fine-Tune Y", color = colors.textSecondary, fontSize = 12.sp)
                        Text("${String.format("%.1f", prefs.pillOffsetYDp)} dp", color = colors.primaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = prefs.pillOffsetYDp,
                        onValueChange = { onPillOffsets(prefs.pillOffsetXDp, it) },
                        valueRange = -8f..8f,
                        colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillButton("Test Pill", Icons.Rounded.Sensors, EmeraldGlow, Modifier.weight(1f)) {
                        onPreviewDynamicPill()
                    }
                    ActionPillButton("Fluid Cloud Settings", Icons.Rounded.NotificationsActive, TealGlow, Modifier.weight(1f)) {
                        OxygenOsHelper.openPromotedNotificationSettings(context)
                    }
                }
            }
        }

        // 3. Guided OxygenOS Quick Settings Tile Installer
        item {
            SettingsCard("Quick Settings Tiles (OxygenOS 16)") {
                Text(
                    "Add 1-tap controls straight into your OxygenOS Quick Settings drawer.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                TileInstallRow("Quick Log Tile", "Log pinned water/habit count with 1 tap") {
                    OxygenOsHelper.requestAddQuickSettingsTile(context, QuickTileType.QUICK_LOG) {
                        Toast.makeText(context, "Check Quick Settings prompt", Toast.LENGTH_SHORT).show()
                    }
                }
                TileInstallRow("Reminders ON / Paused 1h", "Instant meeting or gaming mute toggle") {
                    OxygenOsHelper.requestAddQuickSettingsTile(context, QuickTileType.REMINDERS_TOGGLE) {
                        Toast.makeText(context, "Check Quick Settings prompt", Toast.LENGTH_SHORT).show()
                    }
                }
                TileInstallRow("Instant Eye Rest (20s)", "Launch Fluid Cloud countdown immediately") {
                    OxygenOsHelper.requestAddQuickSettingsTile(context, QuickTileType.INSTANT_BREAK) {
                        Toast.makeText(context, "Check Quick Settings prompt", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // 4. Quiet Hours (Global DND)
        item {
            SettingsCard("Quiet Hours (Global DND)") {
                SettingsSwitch(
                    "Automatic Overnight Quiet Hours",
                    "${DateTimeUtils.formatMinutesOfDay(prefs.quietStartMin)} – ${DateTimeUtils.formatMinutesOfDay(prefs.quietEndMin)}",
                    prefs.quietHoursEnabled
                ) { enabled ->
                    onQuietHours(enabled, prefs.quietStartMin, prefs.quietEndMin)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("10 PM–7 AM", 22 * 60, 7 * 60),
                        Triple("10:30–7:30", 22 * 60 + 30, 7 * 60 + 30),
                        Triple("11 PM–8 AM", 23 * 60, 8 * 60)
                    ).forEach { (label, s, e) ->
                        val active = prefs.quietStartMin == s && prefs.quietEndMin == e
                        ChipChoice(label, active, Modifier.weight(1f)) {
                            onQuietHours(prefs.quietHoursEnabled, s, e)
                        }
                    }
                }
            }
        }

        // 5. Synthesized Sound Studio
        item {
            SettingsCard("Synthesized Sound Studio") {
                Text("Procedural PCM bell & droplet chimes — zero external downloads.", color = colors.textSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChimeSynthesizer.AVAILABLE_TONES.forEach { tone ->
                        val selected = prefs.defaultSoundKey == tone.key
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) EmeraldGlow.copy(alpha = 0.2f) else colors.canvas)
                                .border(1.dp, if (selected) EmeraldGlow else colors.rimStroke, RoundedCornerShape(999.dp))
                                .clickable { onPreviewChime(tone.key) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = if (selected) EmeraldGlow else colors.textSecondary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(tone.label, color = if (selected) EmeraldGlow else colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 6. OnePlus Nord CE 4 5G Reliability Diagnostic Panel
        item {
            SettingsCard("OnePlus Reliability Diagnostics") {
                Text(
                    "${diagnostics.manufacturer} ${diagnostics.model} • Android ${diagnostics.androidVersion} (API ${diagnostics.sdkInt})",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
                DiagnosticRow("POST_NOTIFICATIONS", diagnostics.notificationsGranted) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else OxygenOsHelper.openNotificationSettings(context)
                }
                DiagnosticRow("SCHEDULE_EXACT_ALARM", diagnostics.exactAlarmGranted) {
                    OxygenOsHelper.openExactAlarmSettings(context)
                }
                DiagnosticRow(
                    "Fluid Cloud Promotion",
                    !diagnostics.promotedLiveUpdatesSupported || diagnostics.promotedLiveUpdatesGranted
                ) {
                    OxygenOsHelper.openPromotedNotificationSettings(context)
                }
                DiagnosticRow("Battery Unrestricted", diagnostics.batteryUnrestricted) {
                    OxygenOsHelper.openBatteryOptimizationSettings(context)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.canvas)
                        .border(1.dp, colors.rimStroke, RoundedCornerShape(16.dp))
                        .clickable { tipsExpanded = !tipsExpanded }
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "OxygenOS App Management Tips ${if (tipsExpanded) "▾" else "▸"}",
                            color = colors.primaryAccent,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (tipsExpanded) {
                            Text(
                                "1. Allow Auto-launch for AuraHabit.\n2. Battery → Allow background activity.\n3. Disable \"Pause app activity if unused\".\n4. Lock AuraHabit in Recents view.",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                            TextButton(onClick = { OxygenOsHelper.openOxygenOsAutoLaunch(context) }) {
                                Text("Open OxygenOS Auto-Launch / App Info", color = EmeraldGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 7. Backup & Data
        item {
            SettingsCard("Backup & Data (Offline Local)") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillButton("Export JSON", Icons.Rounded.Upload, TealGlow, Modifier.weight(1f)) {
                        exportLauncher.launch("aurahabit_backup.json")
                    }
                    ActionPillButton("Import JSON", Icons.Rounded.Download, EmeraldGlow, Modifier.weight(1f)) {
                        importLauncher.launch(arrayOf("application/json", "text/plain"))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillButton("Reset Today", Icons.Rounded.Refresh, EmberAmber, Modifier.weight(1f)) {
                        onResetToday()
                    }
                    ActionPillButton("Clear All", Icons.Rounded.DeleteForever, EmberRose, Modifier.weight(1f)) {
                        showClearDialog = true
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.glassElevated,
            title = { Text("Clear all AuraHabit data?", color = colors.textPrimary, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = { Text("This deletes all habits, logs, and streaks stored locally on this phone.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearAll()
                }) {
                    Text("Clear All", color = EmberRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.glassCard)
            .border(1.dp, colors.rimStroke, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            color = colors.textPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        content()
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, color = colors.textPrimary, fontFamily = InterFont, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            Text(subtitle, color = colors.textSecondary, fontFamily = InterFont, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryAccent, checkedThumbColor = Color(0xFF042218))
        )
    }
}

@Composable
private fun ChipChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.primaryAccent.copy(alpha = 0.2f) else colors.canvas)
            .border(1.dp, if (selected) colors.primaryAccent else colors.rimStroke, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) colors.primaryAccent else colors.textSecondary,
            fontFamily = InterFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun TileInstallRow(title: String, subtitle: String, onClick: () -> Unit) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.canvas)
            .border(1.dp, colors.rimStroke, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = colors.textSecondary, fontSize = 11.sp)
        }
        Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Add tile", tint = EmeraldGlow, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun DiagnosticRow(label: String, ok: Boolean, onClick: () -> Unit) {
    val colors = AuraTheme.colors
    val tint = if (ok) EmeraldGlow else EmberAmber
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.canvas)
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = if (ok) "OK" else "Needs action",
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, color = colors.textPrimary, fontFamily = InterFont, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(if (ok) "OK" else "Open", color = tint, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.canvas)
            .border(1.dp, tint.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
