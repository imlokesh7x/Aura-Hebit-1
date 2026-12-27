package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ChimeSynthesizer
import com.example.data.local.HabitCategory
import com.example.data.local.HabitEntity
import com.example.data.local.HabitType
import com.example.data.local.ScheduleType
import com.example.domain.DateTimeUtils
import com.example.domain.StarterPacks
import com.example.ui.components.MicroCountdownRing
import com.example.ui.components.habitIconForName
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditHabitSheet(
    existingHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit,
    onPreviewChime: (String) -> Unit,
    onPreviewNotification: (HabitEntity) -> Unit,
    onPreviewDynamicPill: (String, String, Color) -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(existingHabit?.title ?: "") }
    var cue by remember { mutableStateOf(existingHabit?.cue ?: "") }
    var category by remember { mutableStateOf(HabitCategory.fromName(existingHabit?.category ?: HabitCategory.HYDRATION.name)) }
    var iconName by remember { mutableStateOf(existingHabit?.iconName ?: "water_drop") }
    var colorHex by remember { mutableStateOf(existingHabit?.colorHex ?: category.defaultColorHex) }
    var habitType by remember { mutableStateOf(HabitType.fromName(existingHabit?.habitType ?: HabitType.CHECK.name)) }
    var durationSeconds by remember { mutableIntStateOf(existingHabit?.durationSeconds ?: 20) }
    var counterStepLabel by remember { mutableStateOf(existingHabit?.counterStepLabel ?: "glass") }
    var dailyTarget by remember { mutableIntStateOf(existingHabit?.dailyTarget ?: 1) }
    var scheduleType by remember { mutableStateOf(ScheduleType.fromName(existingHabit?.scheduleType ?: ScheduleType.INTERVAL.name)) }
    var intervalMinutes by remember { mutableIntStateOf(existingHabit?.intervalMinutes ?: 60) }
    var fixedTimes by remember {
        mutableStateOf(
            DateTimeUtils.parseFixedTimesJson(existingHabit?.fixedTimesJson ?: "[540,840,1140]")
                .ifEmpty { listOf(540, 840, 1140) }
        )
    }
    var activeDaysMask by remember { mutableIntStateOf(existingHabit?.activeDaysMask ?: 0b1111111) }
    var windowStartMin by remember { mutableIntStateOf(existingHabit?.windowStartMin ?: 8 * 60) }
    var windowEndMin by remember { mutableIntStateOf(existingHabit?.windowEndMin ?: 21 * 60) }
    var soundKey by remember { mutableStateOf(existingHabit?.soundKey ?: "dew_drop") }
    var vibrateEnabled by remember { mutableStateOf(existingHabit?.vibrateEnabled ?: true) }
    var showInLiveAlerts by remember { mutableStateOf(existingHabit?.showInLiveAlerts ?: true) }
    var allowRemoteInput by remember { mutableStateOf(existingHabit?.allowRemoteInput ?: false) }
    var isQuickLogPinned by remember { mutableStateOf(existingHabit?.isQuickLogPinned ?: false) }

    val swatches = listOf("#34D399", "#38BDF8", "#A78BFA", "#2DD4BF", "#FBBF24", "#FB7185", "#818CF8")
    val accent = parseHexColor(colorHex, colors.primaryAccent)
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

    fun buildCandidate(): HabitEntity = HabitEntity(
        id = existingHabit?.id ?: 0L,
        title = title.trim().ifBlank { "New Habit" },
        cue = cue.trim(),
        category = category.name,
        iconName = iconName,
        colorHex = colorHex,
        habitType = habitType.name,
        durationSeconds = durationSeconds,
        counterStepLabel = counterStepLabel.trim().ifBlank { "time" },
        scheduleType = scheduleType.name,
        intervalMinutes = intervalMinutes,
        fixedTimesJson = DateTimeUtils.encodeFixedTimesJson(fixedTimes),
        activeDaysMask = activeDaysMask,
        windowStartMin = windowStartMin,
        windowEndMin = windowEndMin.coerceAtLeast(windowStartMin + 60),
        dailyTarget = dailyTarget.coerceAtLeast(1),
        soundKey = soundKey,
        vibrateEnabled = vibrateEnabled,
        showInLiveAlerts = showInLiveAlerts,
        allowRemoteInput = allowRemoteInput,
        isQuickLogPinned = isQuickLogPinned,
        isEnabled = existingHabit?.isEnabled ?: true,
        sortOrder = existingHabit?.sortOrder ?: 0,
        createdAtEpochMs = existingHabit?.createdAtEpochMs ?: System.currentTimeMillis()
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingHabit == null) "Create Habit" else "Edit Habit",
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp
            )

            // Live Mini-Card Preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.canvas)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MicroCountdownRing(progress = 0.65f, accentColor = accent, size = 46.dp) {
                    Icon(habitIconForName(iconName), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { "Hydration Check" },
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = cue.ifBlank { "Short gentle reminder cue..." },
                        color = colors.textSecondary,
                        fontFamily = InterFont,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = when (habitType) {
                        HabitType.TIMED -> "${durationSeconds}s"
                        HabitType.COUNTER -> "0/$dailyTarget"
                        HabitType.CHECK -> if (dailyTarget > 1) "0/$dailyTarget" else "Done"
                    },
                    color = accent,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            // Title & cue inputs
            val tfColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = colors.rimStroke,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = accent,
                unfocusedLabelColor = colors.textSecondary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Habit Name") },
                placeholder = { Text("e.g., 20-20-20 Eye Break") },
                singleLine = true,
                colors = tfColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input")
            )
            OutlinedTextField(
                value = cue,
                onValueChange = { cue = it },
                label = { Text("Motivational Micro-Cue") },
                placeholder = { Text("e.g., Look 20 ft away and blink softly") },
                singleLine = true,
                colors = tfColors,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Category chips
            SectionLabel("Category")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitCategory.entries.forEach { cat ->
                    val selected = cat == category
                    val c = parseHexColor(cat.defaultColorHex)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) c.copy(alpha = 0.2f) else colors.canvas)
                            .border(1.dp, if (selected) c else colors.rimStroke, RoundedCornerShape(999.dp))
                            .clickable {
                                category = cat
                                colorHex = cat.defaultColorHex
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(cat.label, color = if (selected) c else colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Icon picker
            SectionLabel("Icon")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StarterPacks.AVAILABLE_ICONS.forEach { key ->
                    val selected = key == iconName
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.2f) else colors.canvas)
                            .border(1.dp, if (selected) accent else colors.rimStroke, RoundedCornerShape(14.dp))
                            .clickable { iconName = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            habitIconForName(key),
                            contentDescription = key,
                            tint = if (selected) accent else colors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Color swatches
            SectionLabel("Accent Color")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                swatches.forEach { hex ->
                    val c = parseHexColor(hex)
                    val selected = hex.equals(colorHex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (selected) 3.dp else 0.dp, colors.textPrimary, CircleShape)
                            .clickable { colorHex = hex }
                    )
                }
            }

            // Habit type segmented
            SectionLabel("Habit Type")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitType.entries.forEach { type ->
                    val selected = type == habitType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.2f) else colors.canvas)
                            .border(1.dp, if (selected) accent else colors.rimStroke, RoundedCornerShape(14.dp))
                            .clickable {
                                habitType = type
                                if (type == HabitType.COUNTER && dailyTarget < 4) dailyTarget = 8
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(type.label, color = if (selected) accent else colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (habitType == HabitType.TIMED) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SectionLabel("Session Duration")
                        Text("${durationSeconds}s", color = accent, fontWeight = FontWeight.Bold, fontFamily = PlusJakartaSans, fontSize = 13.sp)
                    }
                    Slider(
                        value = durationSeconds.toFloat(),
                        onValueChange = { durationSeconds = (it.toInt() / 10 * 10).coerceAtLeast(20) },
                        valueRange = 20f..600f,
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                    )
                }
            }

            if (habitType == HabitType.COUNTER) {
                OutlinedTextField(
                    value = counterStepLabel,
                    onValueChange = { counterStepLabel = it },
                    label = { Text("Unit Label (e.g., glass, cup, 250 ml)") },
                    singleLine = true,
                    colors = tfColors,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Daily Goal Target
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SectionLabel("Daily Goal")
                    Text("$dailyTarget / day", color = accent, fontWeight = FontWeight.Bold, fontFamily = PlusJakartaSans, fontSize = 13.sp)
                }
                Slider(
                    value = dailyTarget.toFloat(),
                    onValueChange = { dailyTarget = it.toInt().coerceIn(1, 16) },
                    valueRange = 1f..16f,
                    steps = 14,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                )
            }

            // Schedule Mode
            SectionLabel("Schedule Engine")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleType.entries.forEach { st ->
                    val selected = st == scheduleType
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.2f) else colors.canvas)
                            .border(1.dp, if (selected) accent else colors.rimStroke, RoundedCornerShape(14.dp))
                            .clickable { scheduleType = st },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(st.label, color = if (selected) accent else colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (scheduleType == ScheduleType.INTERVAL) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(20, 30, 45, 60, 75, 90, 120, 180, 240).forEach { mins ->
                        val selected = mins == intervalMinutes
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent.copy(alpha = 0.2f) else colors.canvas)
                                .border(1.dp, if (selected) accent else colors.rimStroke, RoundedCornerShape(999.dp))
                                .clickable { intervalMinutes = mins }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (mins >= 60) "${mins / 60}h${if (mins % 60 > 0) " ${mins % 60}m" else ""}" else "${mins}m",
                                color = if (selected) accent else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Preset Daily Times (tap to toggle)",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
                val presets = listOf(480, 540, 630, 720, 840, 930, 1020, 1140, 1260)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { min ->
                        val selected = min in fixedTimes
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent.copy(alpha = 0.2f) else colors.canvas)
                                .border(1.dp, if (selected) accent else colors.rimStroke, RoundedCornerShape(999.dp))
                                .clickable {
                                    fixedTimes = if (selected && fixedTimes.size > 1) fixedTimes - min else (fixedTimes + min).sorted()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                DateTimeUtils.formatMinutesOfDay(min),
                                color = if (selected) accent else colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Active Days M-S
            SectionLabel("Active Days")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                dayLetters.forEachIndexed { idx, letter ->
                    val bit = 1 shl idx
                    val active = (activeDaysMask and bit) != 0
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (active) accent.copy(alpha = 0.22f) else colors.canvas)
                            .border(1.dp, if (active) accent else colors.rimStroke, CircleShape)
                            .clickable { activeDaysMask = activeDaysMask xor bit },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(letter, color = if (active) accent else colors.textSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Sound picker with live preview
            SectionLabel("Synthesized Chime")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChimeSynthesizer.AVAILABLE_TONES.forEach { tone ->
                    val selected = tone.key == soundKey
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) accent.copy(alpha = 0.2f) else colors.canvas)
                            .border(1.dp, if (selected) accent else colors.rimStroke, RoundedCornerShape(999.dp))
                            .clickable {
                                soundKey = tone.key
                                onPreviewChime(tone.key)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = if (selected) accent else colors.textSecondary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tone.label, color = if (selected) accent else colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Fluid Cloud & Alert Options
            SwitchRow("Show in Live Alerts / Fluid Cloud", showInLiveAlerts, accent) { showInLiveAlerts = it }
            SwitchRow("Pin to Quick Log Tile", isQuickLogPinned, accent) { isQuickLogPinned = it }
            SwitchRow("Direct Reply / Quick Note (RemoteInput)", allowRemoteInput, accent) { allowRemoteInput = it }
            SwitchRow("X-Axis Haptic Vibration", vibrateEnabled, accent) { vibrateEnabled = it }

            // Preview buttons
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.canvas)
                        .border(1.dp, colors.rimStroke, RoundedCornerShape(16.dp))
                        .clickable { onPreviewNotification(buildCandidate()) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Shade", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.canvas)
                        .border(1.dp, colors.rimStroke, RoundedCornerShape(16.dp))
                        .clickable {
                            val h = buildCandidate()
                            onPreviewDynamicPill(h.title, if (h.habitType == HabitType.TIMED.name) "${h.durationSeconds}s" else "Ready", accent)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Pill", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Button(
                onClick = {
                    onSave(buildCandidate())
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_habit_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGlow,
                    contentColor = Color(0xFF032318)
                )
            ) {
                Text(
                    text = if (existingHabit == null) "Save Habit" else "Save Changes",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = AuraTheme.colors.textSecondary,
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp
    )
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = AuraTheme.colors.textPrimary,
            fontFamily = InterFont,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = Color(0xFF042218))
        )
    }
}
