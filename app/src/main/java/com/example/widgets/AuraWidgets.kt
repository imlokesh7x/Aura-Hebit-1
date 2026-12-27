package com.example.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.AuraHabitApplication
import com.example.MainActivity
import com.example.domain.DateTimeUtils

private val WidgetBg = Color(0xFF070A09)
private val WidgetCard = Color(0xFF111816)
private val WidgetEmerald = Color(0xFF34D399)
private val WidgetTeal = Color(0xFF2DD4BF)
private val WidgetIvory = Color(0xFFF2F6F4)
private val WidgetSage = Color(0xFF8EA39B)

object AuraWidgetUpdater {
    suspend fun updateAll(context: Context) {
        try {
            CompactRingWidget().updateAll(context)
            DashboardWidget().updateAll(context)
        } catch (_: Exception) { }
    }
}

private val KEY_HABIT_ID = ActionParameters.Key<Long>("widget_habit_id")

class IncrementHabitActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val habitId = parameters[KEY_HABIT_ID] ?: return
        val app = context.applicationContext as? AuraHabitApplication ?: return
        val (_, updated) = app.container.repository.logCompletion(habitId, delta = 1)
        app.container.haptics.habitCheckOff()
        updated?.let { app.container.scheduler.scheduleHabit(it) }
        app.container.refreshShadeSummary()
        AuraWidgetUpdater.updateAll(context)
    }
}

class CompactRingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AuraHabitApplication
        val habits = app.container.repository.getAllHabits().filter { it.isEnabled }
        val progress = app.container.repository.getTodayProgressMap(DateTimeUtils.todayIso())
        val doneCount = habits.count { (progress[it.id] ?: 0) >= it.dailyTarget.coerceAtLeast(1) }
        val pct = if (habits.isEmpty()) 0 else (doneCount * 100 / habits.size)
        val next = habits
            .filter { (progress[it.id] ?: 0) < it.dailyTarget.coerceAtLeast(1) && it.nextTriggerEpochMs > System.currentTimeMillis() }
            .minByOrNull { it.nextTriggerEpochMs }

        provideContent {
            CompactWidgetBody(
                percent = pct,
                doneCount = doneCount,
                totalCount = habits.size,
                nextTitle = next?.title ?: "All done",
                nextCountdown = next?.let { DateTimeUtils.formatCountdown(it.nextTriggerEpochMs) } ?: "Today"
            )
        }
    }
}

@Composable
private fun CompactWidgetBody(
    percent: Int,
    doneCount: Int,
    totalCount: Int,
    nextTitle: String,
    nextCountdown: String
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AURAHABIT",
            style = TextStyle(color = ColorProvider(WidgetEmerald), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = "$percent%",
            style = TextStyle(color = ColorProvider(WidgetIvory), fontSize = 32.sp, fontWeight = FontWeight.Bold)
        )
        Text(
            text = "$doneCount / $totalCount habits",
            style = TextStyle(color = ColorProvider(WidgetSage), fontSize = 11.sp)
        )
        Spacer(GlanceModifier.height(8.dp))
        Text(
            text = "$nextTitle • $nextCountdown",
            style = TextStyle(color = ColorProvider(WidgetTeal), fontSize = 11.sp, fontWeight = FontWeight.Medium),
            maxLines = 1
        )
    }
}

class DashboardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as AuraHabitApplication
        val habits = app.container.repository.getAllHabits().filter { it.isEnabled }
        val progress = app.container.repository.getTodayProgressMap(DateTimeUtils.todayIso())
        val doneCount = habits.count { (progress[it.id] ?: 0) >= it.dailyTarget.coerceAtLeast(1) }
        val topTwo = habits.take(2).map { h ->
            Triple(h, progress[h.id] ?: 0, h.dailyTarget.coerceAtLeast(1))
        }

        provideContent {
            DashboardWidgetBody(
                doneCount = doneCount,
                totalCount = habits.size,
                rows = topTwo
            )
        }
    }
}

@Composable
private fun DashboardWidgetBody(
    doneCount: Int,
    totalCount: Int,
    rows: List<Triple<com.example.data.local.HabitEntity, Int, Int>>
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetBg)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AuraHabit Today",
                style = TextStyle(color = ColorProvider(WidgetIvory), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "$doneCount/$totalCount",
                style = TextStyle(color = ColorProvider(WidgetEmerald), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(GlanceModifier.height(10.dp))

        if (rows.isEmpty()) {
            Text(
                text = "Open AuraHabit to add your starter habits.",
                style = TextStyle(color = ColorProvider(WidgetSage), fontSize = 12.sp)
            )
        } else {
            rows.forEachIndexed { idx, (habit, cur, target) ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(WidgetCard)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = habit.title,
                            style = TextStyle(color = ColorProvider(WidgetIvory), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                        Text(
                            text = "$cur / $target today",
                            style = TextStyle(color = ColorProvider(WidgetSage), fontSize = 11.sp)
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(WidgetEmerald)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .clickable(
                                actionRunCallback<IncrementHabitActionCallback>(
                                    actionParametersOf(KEY_HABIT_ID to habit.id)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (target > 1) "+1" else "Done",
                            style = TextStyle(color = ColorProvider(Color(0xFF032318)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
                if (idx == 0 && rows.size > 1) {
                    Spacer(GlanceModifier.height(6.dp))
                }
            }
        }
    }
}

class CompactRingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactRingWidget()
}

class DashboardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DashboardWidget()
}
