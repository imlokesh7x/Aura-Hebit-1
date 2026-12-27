package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailySnapshotEntity
import com.example.domain.DateTimeUtils
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmberRose
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TealGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 1. Concentric Hero Progress Ring — sweeps smoothly at 120 fps with glowing tip dot.
 */
@Composable
fun ConcentricHeroRing(
    primaryProgress: Float,
    secondaryProgress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    onClick: (() -> Unit)? = null
) {
    val colors = AuraTheme.colors
    val pAnim by animateFloatAsState(
        targetValue = primaryProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "primaryRing"
    )
    val sAnim by animateFloatAsState(
        targetValue = secondaryProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessVeryLow),
        label = "secondaryRing"
    )

    Box(
        modifier = modifier
            .size(size)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeOuter = 12.dp.toPx()
            val strokeInner = 8.dp.toPx()
            val outerPad = strokeOuter / 2f + 6.dp.toPx()
            val innerPad = outerPad + strokeOuter + 8.dp.toPx()

            val outerSize = Size(this.size.width - outerPad * 2, this.size.height - outerPad * 2)
            val innerSize = Size(this.size.width - innerPad * 2, this.size.height - innerPad * 2)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Soft radial ambient halo (zero banding wide glow)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(EmeraldGlow.copy(alpha = 0.14f), Color.Transparent),
                    center = center,
                    radius = this.size.minDimension * 0.52f
                ),
                radius = this.size.minDimension * 0.52f,
                center = center
            )

            // Track rings
            drawArc(
                color = colors.rimStroke.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerPad, outerPad),
                size = outerSize,
                style = Stroke(strokeOuter, cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.rimStroke.copy(alpha = 0.35f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(innerPad, innerPad),
                size = innerSize,
                style = Stroke(strokeInner, cap = StrokeCap.Round)
            )

            // Primary sweep arc
            val sweepOuter = (pAnim * 360f).coerceAtLeast(if (pAnim > 0f) 6f else 0f)
            if (sweepOuter > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to colors.primaryAccent,
                        0.5f to colors.secondaryAccent,
                        1.0f to colors.primaryAccent
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepOuter,
                    useCenter = false,
                    topLeft = Offset(outerPad, outerPad),
                    size = outerSize,
                    style = Stroke(strokeOuter, cap = StrokeCap.Round)
                )
                // Glowing tip dot
                val tipAngleRad = ((-90f + sweepOuter) * PI / 180.0).toFloat()
                val radius = outerSize.width / 2f
                val tip = Offset(
                    x = center.x + radius * cos(tipAngleRad),
                    y = center.y + radius * sin(tipAngleRad)
                )
                drawCircle(
                    color = colors.primaryAccent.copy(alpha = 0.45f),
                    radius = strokeOuter * 0.85f,
                    center = tip
                )
                drawCircle(color = Color.White, radius = strokeOuter * 0.24f, center = tip)
            }

            // Secondary inner arc (consistency / streak momentum)
            val sweepInner = (sAnim * 360f).coerceAtLeast(if (sAnim > 0f) 6f else 0f)
            if (sweepInner > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to EmberAmber,
                        0.55f to EmberRose,
                        1.0f to EmberAmber
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepInner,
                    useCenter = false,
                    topLeft = Offset(innerPad, innerPad),
                    size = innerSize,
                    style = Stroke(strokeInner, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = centerSubtitle,
                color = colors.textSecondary,
                fontFamily = InterFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            )
        }
    }
}

/**
 * 2. Per-Card Circular Countdown Ring tightly hugging each habit's icon.
 */
@Composable
fun MicroCountdownRing(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    content: @Composable () -> Unit
) {
    val rim = AuraTheme.colors.rimStroke
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
        label = "microRing"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.2.dp.toPx()
            val pad = stroke / 2f
            drawCircle(
                color = accentColor.copy(alpha = 0.12f),
                radius = (this.size.minDimension - stroke * 2) / 2f
            )
            drawArc(
                color = rim.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(this.size.width - pad * 2, this.size.height - pad * 2),
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, accentColor.copy(alpha = 0.65f), accentColor)),
                    startAngle = -90f,
                    sweepAngle = animated * 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(this.size.width - pad * 2, this.size.height - pad * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

/**
 * 3. Interactive Breathing Lotus / Orb Pacer — layered translucent geometric petals at 120 fps.
 */
@Composable
fun BreathingLotusOrb(
    expansion: Float, // 0f contracted -> 1f fully expanded
    rotationDeg: Float,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension * 0.18f
        val petalOffset = size.minDimension * (0.06f + 0.15f * expansion)
        val petalRadius = baseRadius * (0.88f + 0.36f * expansion)

        // Outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.28f * (0.5f + expansion * 0.5f)),
                    secondaryColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = center,
                radius = size.minDimension * 0.52f
            ),
            radius = size.minDimension * 0.52f,
            center = center
        )

        // 8 rotating lotus glass petals
        val petalCount = 8
        for (i in 0 until petalCount) {
            val angle = rotationDeg + (i * 360f / petalCount)
            rotate(degrees = angle, pivot = center) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.36f),
                            secondaryColor.copy(alpha = 0.14f)
                        ),
                        center = Offset(center.x, center.y - petalOffset),
                        radius = petalRadius
                    ),
                    radius = petalRadius,
                    center = Offset(center.x, center.y - petalOffset)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = petalRadius,
                    center = Offset(center.x, center.y - petalOffset),
                    style = Stroke(1.2.dp.toPx())
                )
            }
        }

        // Core luminous sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), accentColor.copy(alpha = 0.65f)),
                center = center,
                radius = baseRadius * (0.6f + 0.25f * expansion)
            ),
            radius = baseRadius * (0.6f + 0.25f * expansion),
            center = center
        )
    }
}

/**
 * 4. 90-Day Consistency Heatmap — interactive rounded-square matrix with 5 intensity levels.
 */
@Composable
fun ConsistencyHeatmap90Days(
    snapshots: List<DailySnapshotEntity>,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    val byDate = remember(snapshots) { snapshots.associateBy { it.localDateIso } }
    val dates = remember { (89 downTo 0).map { DateTimeUtils.dateIsoOffsetDays(-it) } }
    var selectedIdx by remember { mutableIntStateOf(dates.lastIndex) }

    val selectedDate = dates.getOrNull(selectedIdx) ?: dates.last()
    val selectedSnap = byDate[selectedDate]

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "90-Day Consistency",
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                text = "${selectedDate.drop(5)}: ${((selectedSnap?.completionRatio ?: 0f) * 100).toInt()}% (${selectedSnap?.completedHabits ?: 0}/${selectedSnap?.totalHabits ?: 0})",
                color = colors.primaryAccent,
                fontFamily = InterFont,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(12.dp))

        // 13 columns x 7 rows (91 slots, showing last 90 days)
        val cols = 13
        val rows = 7
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .pointerInput(dates) {
                    detectTapGestures { offset ->
                        val gap = 4.dp.toPx()
                        val cellW = (size.width - gap * (cols - 1)) / cols
                        val cellH = (size.height - gap * (rows - 1)) / rows
                        val c = (offset.x / (cellW + gap)).toInt().coerceIn(0, cols - 1)
                        val r = (offset.y / (cellH + gap)).toInt().coerceIn(0, rows - 1)
                        val idx = c * rows + r
                        if (idx in dates.indices) selectedIdx = idx
                    }
                }
        ) {
            val gap = 4.dp.toPx()
            val cellW = (size.width - gap * (cols - 1)) / cols
            val cellH = (size.height - gap * (rows - 1)) / rows
            for (c in 0 until cols) {
                for (r in 0 until rows) {
                    val idx = c * rows + r
                    if (idx >= dates.size) continue
                    val d = dates[idx]
                    val ratio = byDate[d]?.completionRatio ?: 0f
                    val fill = when {
                        ratio <= 0f -> colors.rimStroke.copy(alpha = 0.42f)
                        ratio < 0.25f -> colors.primaryAccent.copy(alpha = 0.24f)
                        ratio < 0.5f -> colors.primaryAccent.copy(alpha = 0.45f)
                        ratio < 0.8f -> colors.primaryAccent.copy(alpha = 0.72f)
                        else -> colors.primaryAccent
                    }
                    val topLeft = Offset(c * (cellW + gap), r * (cellH + gap))
                    drawRoundRect(
                        color = fill,
                        topLeft = topLeft,
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (idx == selectedIdx) {
                        drawRoundRect(
                            color = colors.textPrimary,
                            topLeft = topLeft,
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            style = Stroke(1.6.dp.toPx())
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = DateTimeUtils.formatMonthShort(dates.first()),
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontFamily = InterFont
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Less", color = colors.textSecondary, fontSize = 10.sp)
                listOf(0.42f, 0.24f, 0.45f, 0.72f, 1f).forEachIndexed { idx, alpha ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (idx == 0) colors.rimStroke.copy(alpha = alpha)
                                else colors.primaryAccent.copy(alpha = alpha)
                            )
                    )
                }
                Text("More", color = colors.textSecondary, fontSize = 10.sp)
            }
            Text(
                text = "Today",
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontFamily = InterFont
            )
        }
    }
}

/**
 * 5. Weekly Adherence Spline Chart — smooth cubic Bezier curve with gradient fill & touch scrub.
 */
@Composable
fun WeeklySplineChart(
    points: List<Pair<String, Float>>, // (label, 0..1)
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    var scrubIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Adherence Trend",
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            val sel = points.getOrNull(scrubIndex)
            if (sel != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.primaryAccent.copy(alpha = 0.14f))
                        .border(1.dp, colors.primaryAccent.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${sel.first} • ${(sel.second * 100).toInt()}%",
                        color = colors.primaryAccent,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (points.size < 2) {
            Text("Keep logging habits to reveal your trend curve.", color = colors.textSecondary, fontSize = 13.sp)
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            val step = size.width / (points.size - 1).coerceAtLeast(1)
                            scrubIndex = (change.position.x / step).toInt().coerceIn(0, points.lastIndex)
                        }
                    }
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val step = size.width / (points.size - 1).coerceAtLeast(1)
                            scrubIndex = (offset.x / step).toInt().coerceIn(0, points.lastIndex)
                        }
                    }
            ) {
                val padTop = 14.dp.toPx()
                val padBottom = 10.dp.toPx()
                val h = size.height - padTop - padBottom
                val w = size.width
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))

                // Horizontal guidelines
                listOf(0f, 0.5f, 1f).forEach { level ->
                    val y = padTop + h * (1f - level)
                    drawLine(
                        color = colors.rimStroke.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                }

                val coords = points.mapIndexed { idx, (_, value) ->
                    val x = w * idx / (points.size - 1).coerceAtLeast(1)
                    val y = padTop + h * (1f - value.coerceIn(0f, 1f))
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, padTop + h)
                    lineTo(coords.first().x, padTop + h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.primaryAccent.copy(alpha = 0.30f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + h
                    )
                )
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(listOf(colors.primaryAccent, colors.secondaryAccent)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Active crosshair + dot
                val active = coords.getOrNull(scrubIndex)
                if (active != null) {
                    drawLine(
                        color = colors.primaryAccent.copy(alpha = 0.4f),
                        start = Offset(active.x, padTop),
                        end = Offset(active.x, padTop + h),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dash
                    )
                    drawCircle(color = colors.primaryAccent.copy(alpha = 0.28f), radius = 12.dp.toPx(), center = active)
                    drawCircle(color = colors.primaryAccent, radius = 5.5.dp.toPx(), center = active)
                    drawCircle(color = Color.White, radius = 2.4.dp.toPx(), center = active)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                points.forEachIndexed { idx, (label, _) ->
                    Text(
                        text = label,
                        color = if (idx == scrubIndex) colors.primaryAccent else colors.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (idx == scrubIndex) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * 6. Feather-light Celebration Particle Burst triggered on habit completion.
 */
@Composable
fun CelebrationBurst(
    triggerKey: Int,
    accentColor: Color = EmeraldGlow,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return
    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey)
        List(22) {
            Triple(
                rng.nextFloat() * (2f * PI.toFloat()),
                0.35f + rng.nextFloat() * 0.65f,
                listOf(accentColor, TealGlow, EmberAmber, EmberRose, Color.White)[rng.nextInt(5)]
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
    }

    if (progress.value < 1f) {
        Canvas(modifier = modifier) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            val center = Offset(size.width / 2f, size.height * 0.35f)
            val maxDist = size.minDimension * 0.55f
            particles.forEach { (angle, speed, color) ->
                val dist = maxDist * speed * t
                val pos = Offset(
                    x = center.x + cos(angle) * dist,
                    y = center.y + sin(angle) * dist + (t * t * 38.dp.toPx())
                )
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = (4.dp.toPx() * (1f - t * 0.4f)).coerceAtLeast(1f),
                    center = pos
                )
            }
        }
    }
}

/**
 * 7. Minimal Geometric Empty State Illustration.
 */
@Composable
fun EmptyHabitsIllustration(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.primaryAccent.copy(alpha = 0.16f), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.5f
                ),
                radius = size.minDimension * 0.5f,
                center = c
            )
            drawArc(
                color = colors.rimStroke,
                startAngle = 20f,
                sweepAngle = 320f,
                useCenter = false,
                topLeft = Offset(14.dp.toPx(), 14.dp.toPx()),
                size = Size(size.width - 28.dp.toPx(), size.height - 28.dp.toPx()),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.primaryAccent.copy(alpha = 0.7f),
                startAngle = -75f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(28.dp.toPx(), 28.dp.toPx()),
                size = Size(size.width - 56.dp.toPx(), size.height - 56.dp.toPx()),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(color = colors.secondaryAccent, radius = 6.dp.toPx(), center = c)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = colors.textSecondary,
            fontFamily = InterFont,
            fontSize = 13.sp
        )
    }
}
