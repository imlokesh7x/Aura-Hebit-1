package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitType
import com.example.data.local.ScheduleType
import com.example.domain.DateTimeUtils
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.parseHexColor

/**
 * Swipe-driven glass habit card:
 * - Swipe Right -> Mark Done / +1
 * - Swipe Left -> Snooze 10m
 * - Long Press -> Quick Action Sheet
 * - Tap -> Open Timed Session or Detail Edit
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitCard(
    habit: HabitEntity,
    completedCount: Int,
    nowEpochMs: Long,
    onCompleteOrIncrement: () -> Unit,
    onSnooze10m: () -> Unit,
    onOpenSession: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val accent = parseHexColor(habit.colorHex, colors.primaryAccent)
    val type = HabitType.fromName(habit.habitType)
    val target = habit.dailyTarget.coerceAtLeast(1)
    val isComplete = completedCount >= target
    val isPausedToday = habit.pausedUntilDate == DateTimeUtils.todayIso(nowEpochMs)
    val progress = (completedCount.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onCompleteOrIncrement()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSnooze10m()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier.fillMaxWidth(),
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = when (swipeState.targetValue) {
                    SwipeToDismissBoxValue.StartToEnd -> EmeraldGlow.copy(alpha = 0.24f)
                    SwipeToDismissBoxValue.EndToStart -> EmberAmber.copy(alpha = 0.24f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipeBg"
            )
            val isStart = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isStart) Arrangement.Start else Arrangement.End
            ) {
                if (isStart) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = EmeraldGlow)
                    Spacer(Modifier.width(8.dp))
                    Text("Done", color = EmeraldGlow, fontWeight = FontWeight.Bold, fontFamily = PlusJakartaSans)
                } else {
                    Text("Snooze 10m", color = EmberAmber, fontWeight = FontWeight.Bold, fontFamily = PlusJakartaSans)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.Snooze, contentDescription = "Snooze", tint = EmberAmber)
                }
            }
        },
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.glassCard)
                    .border(
                        width = 1.dp,
                        color = if (isComplete) accent.copy(alpha = 0.45f) else colors.rimStroke,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .combinedClickable(
                        onClick = {
                            if (type == HabitType.TIMED) onOpenSession() else onLongPress()
                        },
                        onLongClick = onLongPress
                    )
                    .testTag("habit_card_${habit.id}")
                    .padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icon with circular countdown/progress ring
                MicroCountdownRing(
                    progress = progress,
                    accentColor = if (isPausedToday) colors.textSecondary else accent,
                    size = 48.dp
                ) {
                    Icon(
                        imageVector = habitIconForName(habit.iconName),
                        contentDescription = habit.title,
                        tint = if (isPausedToday) colors.textSecondary else accent,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                // Title, cue, schedule chip & dot tally
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = habit.title,
                            color = if (isComplete) colors.textSecondary else colors.textPrimary,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPausedToday) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "Paused today",
                                tint = EmberAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (habit.cue.isNotBlank()) {
                        Text(
                            text = habit.cue,
                            color = colors.textSecondary,
                            fontFamily = InterFont,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Next reminder chip
                        val scheduleLabel = when {
                            isPausedToday -> "Paused today"
                            habit.snoozedUntilEpochMs > nowEpochMs ->
                                "Snoozed • ${DateTimeUtils.formatCountdown(habit.snoozedUntilEpochMs, nowEpochMs)}"
                            habit.nextTriggerEpochMs > nowEpochMs ->
                                DateTimeUtils.formatCountdown(habit.nextTriggerEpochMs, nowEpochMs)
                            ScheduleType.fromName(habit.scheduleType) == ScheduleType.INTERVAL ->
                                "Every ${habit.intervalMinutes}m"
                            else -> "Done for now"
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.glassElevated)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = scheduleLabel,
                                color = colors.textSecondary,
                                fontFamily = InterFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp
                            )
                        }

                        // Daily dot tally (max 8 visual dots)
                        if (target > 1) {
                            val showDots = target.coerceAtMost(8)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(showDots) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx < completedCount) accent
                                                else colors.rimStroke.copy(alpha = 0.65f)
                                            )
                                    )
                                }
                                Text(
                                    text = "$completedCount/$target",
                                    color = if (isComplete) accent else colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans
                                )
                            }
                        }
                    }
                }

                // Expressive 1-tap action button (48dp touch target guaranteed!)
                IconButton(
                    onClick = {
                        if (type == HabitType.TIMED && !isComplete) onOpenSession()
                        else onCompleteOrIncrement()
                    },
                    modifier = Modifier.testTag("habit_action_${habit.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (isComplete) {
                                    Brush.linearGradient(listOf(accent, colors.secondaryAccent))
                                } else {
                                    Brush.linearGradient(listOf(accent.copy(alpha = 0.18f), accent.copy(alpha = 0.1f)))
                                }
                            )
                            .border(
                                1.dp,
                                if (isComplete) Color.Transparent else accent.copy(alpha = 0.35f),
                                RoundedCornerShape(13.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when {
                            isComplete -> Icons.Rounded.Check
                            type == HabitType.TIMED -> Icons.Rounded.PlayArrow
                            type == HabitType.COUNTER -> Icons.Rounded.Add
                            else -> Icons.Rounded.Check
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = if (isComplete) "Completed" else "Complete habit",
                            tint = if (isComplete) Color(0xFF042419) else accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    )
}
