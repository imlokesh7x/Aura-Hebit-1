package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HabitCategory
import com.example.domain.DateTimeUtils
import com.example.ui.components.BreathingLotusOrb
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TealGlow
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.ActiveSessionUiState

@Composable
fun ActiveSessionScreen(
    session: ActiveSessionUiState,
    onTogglePause: () -> Unit,
    onMarkDone: () -> Unit,
    onSnooze: (Int) -> Unit,
    onSkip: () -> Unit
) {
    BackHandler { onSkip() }

    val colors = AuraTheme.colors
    val accent = parseHexColor(session.habit.colorHex, colors.primaryAccent)
    val isBreathing = HabitCategory.fromName(session.habit.category) == HabitCategory.MINDFUL
    val progress = if (session.secondsTotal > 0) {
        1f - (session.secondsRemaining.toFloat() / session.secondsTotal.toFloat())
    } else 1f

    val breathTransition = rememberInfiniteTransition(label = "breath")
    val breathExpansion by breathTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val rotation by breathTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lotusRot"
    )

    val phaseText = if (isBreathing) {
        val cyclePos = (session.secondsTotal - session.secondsRemaining) % 12
        when (cyclePos) {
            in 0..3 -> "Inhale gently..."
            in 4..7 -> "Hold softly..."
            else -> "Exhale slowly..."
        }
    } else {
        session.habit.cue.ifBlank { "Rest your focus gently until the chime." }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), Color(0xFF070A09), Color(0xFF030404)),
                    radius = 900f
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        // Top close row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (session.isCompleted) "Session Complete" else "Live Session",
                    color = accent,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = onSkip, modifier = Modifier.testTag("session_close_button")) {
                Icon(Icons.Rounded.Close, contentDescription = "Close session", tint = colors.textPrimary)
            }
        }

        // Center orb / countdown gauge
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = session.habit.title,
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = phaseText,
                color = colors.textSecondary,
                fontFamily = InterFont,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(34.dp))

            Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                if (isBreathing) {
                    BreathingLotusOrb(
                        expansion = if (session.isRunning) breathExpansion else 0.35f,
                        rotationDeg = if (session.isRunning) rotation else 0f,
                        accentColor = accent,
                        secondaryColor = TealGlow,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 14.dp.toPx()
                        val pad = stroke
                        drawArc(
                            color = Color.White.copy(alpha = 0.08f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - pad * 2, size.height - pad * 2),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(accent, TealGlow, accent)),
                            startAngle = -90f,
                            sweepAngle = (progress * 360f).coerceAtLeast(4f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - pad * 2, size.height - pad * 2),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateTimeUtils.formatTimerMmSs(session.secondsRemaining),
                        color = Color.White,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 52.sp,
                        letterSpacing = (-1).sp
                    )
                    Text(
                        text = if (session.isRunning) "Tap pause anytime" else if (session.isCompleted) "Well done" else "Paused",
                        color = colors.textSecondary,
                        fontFamily = InterFont,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Ergonomic thumb-zone controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Snooze chips row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(5, 10, 15).forEach { min ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.glassCard)
                            .border(1.dp, colors.rimStroke, RoundedCornerShape(16.dp))
                            .clickable { onSnooze(min) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Snooze ${min}m",
                            color = colors.textPrimary,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pause/Resume circular button
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(colors.glassCard)
                        .border(1.dp, colors.rimStroke, CircleShape)
                        .testTag("session_pause_button")
                ) {
                    Icon(
                        imageVector = if (session.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (session.isRunning) "Pause" else "Resume",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Button(
                    onClick = onMarkDone,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("session_done_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF042117)
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (session.isCompleted) "Finish" else "Mark Done",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
