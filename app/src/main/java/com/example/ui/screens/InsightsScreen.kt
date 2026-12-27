package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LogStatus
import com.example.domain.DateTimeUtils
import com.example.ui.components.ConsistencyHeatmap90Days
import com.example.ui.components.WeeklySplineChart
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmberRose
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TealGlow
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.AuraHabitUiState

@Composable
fun InsightsScreen(
    state: AuraHabitUiState,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    var rangeDays by remember { mutableIntStateOf(7) }

    val rangeCutoffIso = remember(rangeDays) { DateTimeUtils.dateIsoOffsetDays(-(rangeDays - 1)) }
    val filteredSnaps = remember(state.snapshots90d, rangeCutoffIso) {
        state.snapshots90d.filter { it.localDateIso >= rangeCutoffIso }
    }
    val filteredLogs = remember(state.logs90d, rangeCutoffIso) {
        state.logs90d.filter { it.localDateIso >= rangeCutoffIso && it.status == LogStatus.DONE.name }
    }

    val avgAdherence = if (filteredSnaps.isEmpty()) 0f else {
        filteredSnaps.map { it.completionRatio }.average().toFloat()
    }

    val splinePoints = remember(state.snapshots90d, rangeDays) {
        val byDate = state.snapshots90d.associateBy { it.localDateIso }
        val step = when (rangeDays) {
            7 -> 1
            30 -> 5
            else -> 15
        }
        val offsets = ((rangeDays - 1) downTo 0 step step).toList().let {
            if (it.lastOrNull() != 0) it + 0 else it
        }
        offsets.map { off ->
            val iso = DateTimeUtils.dateIsoOffsetDays(-off)
            val label = if (rangeDays == 7) DateTimeUtils.formatWeekdayShort(iso) else iso.drop(5)
            label to (byDate[iso]?.completionRatio ?: 0f)
        }
    }

    // Time-of-day breakdown (Morning 5-11, Afternoon 12-16, Evening 17-21, Night 22-4)
    val timeBuckets = remember(filteredLogs) {
        var morning = 0; var afternoon = 0; var evening = 0; var night = 0
        for (l in filteredLogs) {
            when (DateTimeUtils.hourBucketOfEpoch(l.completedAtEpochMs)) {
                in 5..11 -> morning++
                in 12..16 -> afternoon++
                in 17..21 -> evening++
                else -> night++
            }
        }
        val maxVal = maxOf(morning, afternoon, evening, night, 1)
        listOf(
            Triple("Morning", morning, morning.toFloat() / maxVal),
            Triple("Afternoon", afternoon, afternoon.toFloat() / maxVal),
            Triple("Evening", evening, evening.toFloat() / maxVal),
            Triple("Night", night, night.toFloat() / maxVal)
        )
    }

    // Per-habit leaderboard
    val leaderboard = remember(state.habits, filteredLogs) {
        val countByHabit = filteredLogs.groupBy { it.habitId }.mapValues { (_, list) -> list.sumOf { it.valueDelta } }
        state.habits.map { h ->
            val done = countByHabit[h.id] ?: 0
            val expected = (h.dailyTarget * rangeDays).coerceAtLeast(1)
            Triple(h, done, (done.toFloat() / expected.toFloat()).coerceIn(0f, 1f))
        }.sortedByDescending { it.third }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 74.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Insights",
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp
            )
            Text(
                text = "Patterns across your gentle daily rhythm",
                color = colors.textSecondary,
                fontFamily = InterFont,
                fontSize = 13.sp
            )
        }

        // 7D / 30D / 90D segmented switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.glassCard)
                    .border(1.dp, colors.rimStroke, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                listOf(7 to "7D", 30 to "30D", 90 to "90D").forEach { (days, label) ->
                    val selected = rangeDays == days
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primaryAccent.copy(alpha = 0.2f) else Color.Transparent)
                            .clickable { rangeDays = days },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.primaryAccent else colors.textSecondary,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // 2x2 KPI Glass Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        icon = Icons.Rounded.CheckCircle,
                        label = "Adherence",
                        value = "${(avgAdherence * 100).toInt()}%",
                        accent = EmeraldGlow,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "Current Streak",
                        value = "${state.currentStreak}d",
                        accent = EmberAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "Best Streak",
                        value = "${state.bestStreak}d",
                        accent = EmberRose,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        icon = Icons.Rounded.Bolt,
                        label = "Check-ins (${rangeDays}D)",
                        value = "${filteredLogs.size}",
                        accent = TealGlow,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Spline Chart card
        item {
            GlassCardBox {
                WeeklySplineChart(points = splinePoints)
            }
        }

        // 90-Day Heatmap card
        item {
            GlassCardBox {
                ConsistencyHeatmap90Days(snapshots = state.snapshots90d)
            }
        }

        // Time-of-Day Breakdown
        item {
            GlassCardBox {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Time-of-Day Rhythm",
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    timeBuckets.forEach { (label, count, ratio) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                color = colors.textSecondary,
                                fontFamily = InterFont,
                                fontSize = 12.sp,
                                modifier = Modifier.width(74.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.rimStroke.copy(alpha = 0.5f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceAtLeast(if (count > 0) 0.08f else 0f))
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.primaryAccent)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "$count",
                                color = colors.textPrimary,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // Per-Habit Consistency Leaderboard
        item {
            GlassCardBox {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Consistency Leaderboard",
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    if (leaderboard.isEmpty()) {
                        Text("Add habits to see consistency rankings.", color = colors.textSecondary, fontSize = 13.sp)
                    } else {
                        leaderboard.forEach { (habit, done, ratio) ->
                            val c = parseHexColor(habit.colorHex, colors.primaryAccent)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(habit.title, color = colors.textPrimary, fontFamily = InterFont, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                    Text("${(ratio * 100).toInt()}% • $done logs", color = c, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.rimStroke.copy(alpha = 0.45f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(c)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(colors.glassCard)
            .border(1.dp, colors.rimStroke, RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontFamily = InterFont,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun GlassCardBox(content: @Composable () -> Unit) {
    val colors = AuraTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.glassCard)
            .border(1.dp, colors.rimStroke, RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        content()
    }
}
