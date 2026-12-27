package com.example.cutout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import com.example.domain.DateTimeUtils
import com.example.ui.theme.CutoutBlack
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.IvoryText
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.SageSlate
import com.example.ui.theme.TealGlow
import kotlin.math.abs

@Immutable
sealed class DynamicPillState {
    data class Idle(val nextLabel: String, val completionRatio: Float) : DynamicPillState()
    data class LiveSession(
        val title: String,
        val secondsRemaining: Int,
        val totalSeconds: Int,
        val accentColor: Color
    ) : DynamicPillState()
    data class ToastConfirm(
        val message: String,
        val accentColor: Color = EmeraldGlow
    ) : DynamicPillState()
    data class AlertPreview(
        val title: String,
        val subtitle: String,
        val accentColor: Color = TealGlow
    ) : DynamicPillState()
}

/**
 * Tier 3A: Cutout-Aware In-App Dynamic Pill hugging the OnePlus Nord CE 4 5G
 * centered punch-hole camera via ViewCompat.getRootWindowInsets() -> displayCutout.
 * Uses spring(dampingRatio = 0.72f, stiffness = 380f) for 120 fps fluid morphing.
 */
@Composable
fun CutoutDynamicPill(
    state: DynamicPillState,
    offsetXDp: Float,
    offsetYDp: Float,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current

    val cutoutTopDp = remember(view) {
        val insets = ViewCompat.getRootWindowInsets(view)
        val rect = insets?.displayCutout?.boundingRects?.firstOrNull()
        if (rect != null && rect.height() > 0) {
            with(density) { rect.top.toDp() }.coerceAtLeast(4.dp)
        } else {
            10.dp
        }
    }

    val isExpanded = state !is DynamicPillState.Idle
    val targetWidth by animateDpAsState(
        targetValue = when (state) {
            is DynamicPillState.Idle -> 168.dp
            is DynamicPillState.LiveSession -> 276.dp
            is DynamicPillState.ToastConfirm -> 286.dp
            is DynamicPillState.AlertPreview -> 296.dp
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "pillWidth"
    )
    val targetHeight by animateDpAsState(
        targetValue = when (state) {
            is DynamicPillState.Idle -> 34.dp
            is DynamicPillState.LiveSession -> 48.dp
            is DynamicPillState.ToastConfirm -> 46.dp
            is DynamicPillState.AlertPreview -> 52.dp
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "pillHeight"
    )

    val rimColor = when (state) {
        is DynamicPillState.Idle -> Color(0xFF1F2B26)
        is DynamicPillState.LiveSession -> state.accentColor.copy(alpha = 0.55f)
        is DynamicPillState.ToastConfirm -> state.accentColor.copy(alpha = 0.75f)
        is DynamicPillState.AlertPreview -> state.accentColor.copy(alpha = 0.65f)
    }

    var dragX by remember { mutableFloatStateOf(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "pillPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = (cutoutTopDp + offsetYDp.dp).coerceAtLeast(4.dp)),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .offset(x = offsetXDp.dp)
                .graphicsLayer {
                    translationX = dragX
                    alpha = (1f - abs(dragX) / 260f).coerceIn(0.35f, 1f)
                }
                .pointerInput(isExpanded) {
                    if (isExpanded) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (abs(dragX) > 95f) onDismiss()
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f },
                            onHorizontalDrag = { _, delta -> dragX += delta }
                        )
                    }
                }
                .shadow(
                    elevation = if (isExpanded) 18.dp else 6.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = rimColor,
                    spotColor = rimColor
                )
                .width(targetWidth)
                .height(targetHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(CutoutBlack)
                .border(1.dp, rimColor, RoundedCornerShape(999.dp))
                .clickable(onClick = onTap)
                .testTag("cutout_dynamic_pill")
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "pillContent"
            ) { s ->
                when (s) {
                    is DynamicPillState.Idle -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Canvas(modifier = Modifier.size(10.dp)) {
                                    drawCircle(
                                        color = EmeraldGlow.copy(alpha = 0.25f + pulse * 0.35f),
                                        radius = size.minDimension / 2f
                                    )
                                    drawCircle(
                                        color = EmeraldGlow,
                                        radius = size.minDimension * 0.28f
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${(s.completionRatio * 100).toInt()}%",
                                    color = IvoryText,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = s.nextLabel,
                                color = SageSlate,
                                fontFamily = InterFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    is DynamicPillState.LiveSession -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                MiniWaveform(color = s.accentColor, phase = pulse)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = s.title,
                                    color = IvoryText,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(s.accentColor.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = s.accentColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = DateTimeUtils.formatTimerMmSs(s.secondsRemaining),
                                        color = s.accentColor,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    is DynamicPillState.ToastConfirm -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Confirmed",
                                tint = s.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.message,
                                color = IvoryText,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    is DynamicPillState.AlertPreview -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(s.accentColor.copy(alpha = 0.35f), EmeraldGlow.copy(alpha = 0.25f))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Live Alert",
                                    tint = s.accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${s.title} • ${s.subtitle}",
                                color = IvoryText,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWaveform(color: Color, phase: Float) {
    Canvas(modifier = Modifier.size(width = 18.dp, height = 14.dp)) {
        val barCount = 4
        val gap = size.width / barCount
        val midY = size.height / 2f
        val heights = floatArrayOf(0.45f, 0.9f, 0.65f, 0.8f)
        for (i in 0 until barCount) {
            val wave = if (i % 2 == 0) phase else (1.35f - phase).coerceIn(0.3f, 1f)
            val halfH = (size.height * 0.45f * heights[i] * wave).coerceAtLeast(2f)
            val x = gap * i + gap / 2f
            drawLine(
                color = color,
                start = Offset(x, midY - halfH),
                end = Offset(x, midY + halfH),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}
