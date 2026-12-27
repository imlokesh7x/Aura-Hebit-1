package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitCategory
import com.example.data.local.HabitEntity
import com.example.domain.DateTimeUtils
import com.example.ui.components.CelebrationBurst
import com.example.ui.components.ConcentricHeroRing
import com.example.ui.components.EmptyHabitsIllustration
import com.example.ui.components.HabitCard
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmberRose
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TealGlow
import com.example.ui.viewmodel.AuraHabitUiState

private enum class HabitFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    PAUSED("Paused"),
    HYDRATION("Hydration"),
    MINDFUL("Mindful"),
    HEALTH("Health"),
    FOCUS("Focus")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    state: AuraHabitUiState,
    celebrationKey: Int,
    onCreateHabit: () -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCompleteOrIncrement: (HabitEntity) -> Unit,
    onSnooze10m: (HabitEntity) -> Unit,
    onOpenSession: (HabitEntity) -> Unit,
    onPauseToday: (HabitEntity) -> Unit,
    onResumeHabit: (HabitEntity) -> Unit,
    onResetTimer: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onPreviewPill: (HabitEntity) -> Unit,
    onToggleMute1h: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    var selectedFilter by remember { mutableStateOf(HabitFilter.ALL) }
    var flipHeroToRemaining by remember { mutableStateOf(false) }
    var quickSheetHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val todayIso = remember(state.nowEpochMs) { DateTimeUtils.todayIso(state.nowEpochMs) }

    val filteredHabits = remember(state.habits, selectedFilter, todayIso) {
        state.habits.filter { h ->
            val cat = HabitCategory.fromName(h.category)
            val isPaused = h.pausedUntilDate == todayIso || !h.isEnabled
            when (selectedFilter) {
                HabitFilter.ALL -> true
                HabitFilter.ACTIVE -> !isPaused
                HabitFilter.PAUSED -> isPaused
                HabitFilter.HYDRATION -> cat == HabitCategory.HYDRATION
                HabitFilter.MINDFUL -> cat == HabitCategory.MINDFUL
                HabitFilter.HEALTH -> cat == HabitCategory.POSTURE || cat == HabitCategory.EYE_CARE || cat == HabitCategory.FITNESS
                HabitFilter.FOCUS -> cat == HabitCategory.FOCUS
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 74.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Greeting header + Streak flame + Quick Mute 1h pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateTimeUtils.formatDisplayDate(state.nowEpochMs),
                            color = colors.textSecondary,
                            fontFamily = InterFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                        Text(
                            text = DateTimeUtils.formatGreeting(state.nowEpochMs),
                            color = colors.textPrimary,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 27.sp,
                            letterSpacing = (-0.6).sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Streak chip
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmberAmber.copy(alpha = 0.14f))
                                .border(1.dp, EmberAmber.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Current streak",
                                tint = EmberAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${state.currentStreak}",
                                color = EmberAmber,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        // Quick Mute (1h) pill button (min 48dp accessible height)
                        Row(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (state.isGloballyMuted) EmberRose.copy(alpha = 0.18f)
                                    else colors.glassCard
                                )
                                .border(
                                    1.dp,
                                    if (state.isGloballyMuted) EmberRose.copy(alpha = 0.45f) else colors.rimStroke,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable(onClick = onToggleMute1h)
                                .testTag("quick_mute_button")
                                .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (state.isGloballyMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.VolumeUp,
                                contentDescription = if (state.isGloballyMuted) "Unmute reminders" else "Mute reminders for 1 hour",
                                tint = if (state.isGloballyMuted) EmberRose else colors.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (state.isGloballyMuted) "Muted" else "1h Mute",
                                color = if (state.isGloballyMuted) EmberRose else colors.textPrimary,
                                fontFamily = InterFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // Hero Concentric Progress Ring card
            item {
                val remaining = (state.totalActiveHabitsCount - state.completedHabitsCount).coerceAtLeast(0)
                val centerTitle = if (flipHeroToRemaining) "$remaining" else "${(state.todayCompletionRatio * 100).toInt()}%"
                val centerSubtitle = if (flipHeroToRemaining) "remaining" else "${state.completedHabitsCount}/${state.totalActiveHabitsCount} done"

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.glassCard,
                                    colors.primaryAccent.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(1.dp, colors.rimStroke, RoundedCornerShape(28.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConcentricHeroRing(
                            primaryProgress = state.todayCompletionRatio,
                            secondaryProgress = (state.currentStreak.coerceAtMost(14) / 14f),
                            centerTitle = centerTitle,
                            centerSubtitle = centerSubtitle,
                            size = 142.dp,
                            onClick = { flipHeroToRemaining = !flipHeroToRemaining }
                        )

                        Spacer(Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (state.isGloballyMuted) "Quiet Mode Active" else "Next Gentle Cue",
                                color = if (state.isGloballyMuted) EmberRose else colors.primaryAccent,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            val next = state.nextHabit
                            Text(
                                text = when {
                                    state.isGloballyMuted -> "Paused until ${DateTimeUtils.formatMinutesOfDay(DateTimeUtils.minuteOfDay(state.prefs.globalMuteUntilEpochMs))}"
                                    next != null -> next.title
                                    else -> "All caught up!"
                                },
                                color = colors.textPrimary,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                maxLines = 2
                            )
                            Text(
                                text = when {
                                    state.isGloballyMuted -> "Tap 1h Mute above to resume early."
                                    next != null -> "In ${DateTimeUtils.formatCountdown(next.nextTriggerEpochMs, state.nowEpochMs)} • tap ring to flip view"
                                    else -> "Tap any habit to log an extra mindful round."
                                },
                                color = colors.textSecondary,
                                fontFamily = InterFont,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Category filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitFilter.entries.forEach { filter ->
                        val active = filter == selectedFilter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) colors.primaryAccent.copy(alpha = 0.18f)
                                    else colors.glassCard
                                )
                                .border(
                                    1.dp,
                                    if (active) colors.primaryAccent.copy(alpha = 0.6f) else colors.rimStroke,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { selectedFilter = filter }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = filter.label,
                                color = if (active) colors.primaryAccent else colors.textSecondary,
                                fontFamily = InterFont,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (filteredHabits.isEmpty()) {
                item {
                    EmptyHabitsIllustration(
                        title = "Quiet slate",
                        subtitle = "No habits match this filter yet. Tap + to add one."
                    )
                }
            } else {
                items(filteredHabits, key = { it.id }) { habit ->
                    HabitCard(
                        habit = habit,
                        completedCount = state.todayProgressMap[habit.id] ?: 0,
                        nowEpochMs = state.nowEpochMs,
                        onCompleteOrIncrement = { onCompleteOrIncrement(habit) },
                        onSnooze10m = { onSnooze10m(habit) },
                        onOpenSession = { onOpenSession(habit) },
                        onLongPress = { quickSheetHabit = habit }
                    )
                }
            }
        }

        // Gradient Squircle + FAB anchored above bottom bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 104.dp)
                .size(58.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(EmeraldGlow, TealGlow)))
                .clickable(onClick = onCreateHabit)
                .testTag("add_habit_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create new habit",
                tint = Color(0xFF032419),
                modifier = Modifier.size(28.dp)
            )
        }

        // Celebration confetti overlay
        CelebrationBurst(
            triggerKey = celebrationKey,
            modifier = Modifier.fillMaxSize()
        )
    }

    // Long-press quick action sheet
    quickSheetHabit?.let { habit ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isPausedToday = habit.pausedUntilDate == todayIso
        ModalBottomSheet(
            onDismissRequest = { quickSheetHabit = null },
            sheetState = sheetState,
            containerColor = colors.glassElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = habit.title,
                    color = colors.textPrimary,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = habit.cue.ifBlank { "Quick controls" },
                    color = colors.textSecondary,
                    fontFamily = InterFont,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))

                SheetActionRow(Icons.Rounded.PlayArrow, "Start Live Session", EmeraldGlow) {
                    quickSheetHabit = null
                    onOpenSession(habit)
                }
                SheetActionRow(Icons.Rounded.Sensors, "Preview Dynamic Pill & Live Alert", TealGlow) {
                    quickSheetHabit = null
                    onPreviewPill(habit)
                }
                SheetActionRow(Icons.Rounded.Edit, "Edit Habit", colors.textPrimary) {
                    quickSheetHabit = null
                    onEditHabit(habit)
                }
                if (isPausedToday) {
                    SheetActionRow(Icons.Rounded.PlayArrow, "Resume Today", EmeraldGlow) {
                        quickSheetHabit = null
                        onResumeHabit(habit)
                    }
                } else {
                    SheetActionRow(Icons.Rounded.Pause, "Pause Today", EmberAmber) {
                        quickSheetHabit = null
                        onPauseToday(habit)
                    }
                }
                SheetActionRow(Icons.Rounded.Refresh, "Reset Next Timer", colors.textSecondary) {
                    quickSheetHabit = null
                    onResetTimer(habit)
                }
                SheetActionRow(Icons.Rounded.DeleteOutline, "Delete Habit", EmberRose) {
                    quickSheetHabit = null
                    onDeleteHabit(habit.id)
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = tint,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}
