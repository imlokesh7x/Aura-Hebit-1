package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.StarterPacks
import com.example.oem.oxygenos.DeviceDiagnostics
import com.example.oem.oxygenos.OxygenOsHelper
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.EmberAmber
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.TealGlow
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay

@Composable
fun OnboardingScreen(
    diagnostics: DeviceDiagnostics,
    onRefreshDiagnostics: () -> Unit,
    onFinish: (Set<String>) -> Unit
) {
    val colors = AuraTheme.colors
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var step by remember { mutableIntStateOf(0) }
    var selectedPacks by remember { mutableStateOf(setOf("desk_rescue", "hydration_vitality")) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshDiagnostics() }

    LaunchedEffect(Unit) {
        delay(950L)
        showSplash = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF07110E), colors.canvas, Color(0xFF050807))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        if (showSplash) {
            SplashMarkReveal()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Step progress dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == step) 26.dp else 8.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (idx <= step) colors.primaryAccent else colors.rimStroke)
                            )
                        }
                    }
                    if (step < 3) {
                        TextButton(onClick = { onFinish(selectedPacks) }) {
                            Text("Skip", color = colors.textSecondary, fontFamily = InterFont)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.weight(1f),
                    label = "onboardStep"
                ) { s ->
                    when (s) {
                        0 -> OnboardingIntroSlide(
                            title = "Gentle habits,\nzero nagging.",
                            subtitle = "Engineered for OnePlus Nord CE 4 5G — crisp OLED obsidian canvas, 120 Hz spring motion, and tactile X-axis haptics.",
                            badge = "OnePlus Nord CE 4 5G Edition",
                            accent = EmeraldGlow
                        )
                        1 -> OnboardingIntroSlide(
                            title = "Fluid Cloud &\nLive Alerts ready.",
                            subtitle = "Active eye-rest timers and breathing sessions wrap smoothly around your centered punch-hole camera, plus 3 OxygenOS Quick Settings tiles.",
                            badge = "Android 16 Live Updates",
                            accent = TealGlow
                        )
                        2 -> PackPickerSlide(
                            selectedPacks = selectedPacks,
                            onTogglePack = { id ->
                                selectedPacks = if (id in selectedPacks) selectedPacks - id else selectedPacks + id
                            }
                        )
                        else -> OnePlusSetupCheckSlide(
                            diagnostics = diagnostics,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    OxygenOsHelper.openNotificationSettings(context)
                                }
                            },
                            onOpenExactAlarms = { OxygenOsHelper.openExactAlarmSettings(context) },
                            onOpenFluidCloud = { OxygenOsHelper.openPromotedNotificationSettings(context) },
                            onOpenBattery = { OxygenOsHelper.openBatteryOptimizationSettings(context) },
                            onOpenAutoLaunch = { OxygenOsHelper.openOxygenOsAutoLaunch(context) }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (step < 3) step++ else onFinish(selectedPacks)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = Color(0xFF032318)
                    )
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Continue"
                            1 -> "Pick Starter Habits"
                            2 -> "OnePlus Setup Check"
                            else -> "Start AuraHabit"
                        },
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun SplashMarkReveal() {
    val scale = remember { Animatable(0.6f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 260f))
        alpha.animateTo(1f)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
        ) {
            Canvas(modifier = Modifier.size(116.dp)) {
                val strokeOuter = 10.dp.toPx()
                val strokeInner = 8.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(EmeraldGlow.copy(alpha = 0.30f), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.6f
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(EmeraldGlow, TealGlow, EmeraldGlow)),
                    startAngle = -65f,
                    sweepAngle = 310f,
                    useCenter = false,
                    topLeft = Offset(strokeOuter, strokeOuter),
                    size = Size(size.width - strokeOuter * 2, size.height - strokeOuter * 2),
                    style = Stroke(strokeOuter, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(TealGlow, Color(0xFF38BDF8), TealGlow)),
                    startAngle = -55f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(26.dp.toPx(), 26.dp.toPx()),
                    size = Size(size.width - 52.dp.toPx(), size.height - 52.dp.toPx()),
                    style = Stroke(strokeInner, cap = StrokeCap.Round)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "AuraHabit",
                color = AuraTheme.colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                letterSpacing = (-0.8).sp
            )
            Text(
                text = "Breathe • Sip • Reset",
                color = AuraTheme.colors.primaryAccent,
                fontFamily = InterFont,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun OnboardingIntroSlide(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color
) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(164.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                    ),
                    radius = size.minDimension * 0.52f
                )
                drawArc(
                    color = accent.copy(alpha = 0.35f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(12.dp.toPx(), 12.dp.toPx()),
                    size = Size(size.width - 24.dp.toPx(), size.height - 24.dp.toPx()),
                    style = Stroke(2.dp.toPx())
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(accent, EmeraldGlow, accent)),
                    startAngle = -85f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(24.dp.toPx(), 24.dp.toPx()),
                    size = Size(size.width - 48.dp.toPx(), size.height - 48.dp.toPx()),
                    style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Icon(
                imageVector = if (accent == EmeraldGlow) Icons.Rounded.WaterDrop else Icons.Rounded.Sensors,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(badge, color = accent, fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 36.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = subtitle,
            color = colors.textSecondary,
            fontFamily = InterFont,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PackPickerSlide(
    selectedPacks: Set<String>,
    onTogglePack: (String) -> Unit
) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose your starter\nrhythm",
            color = colors.textPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            lineHeight = 32.sp
        )
        Text(
            "Select one or more curated packs. You can customize every habit later.",
            color = colors.textSecondary,
            fontFamily = InterFont,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(4.dp))

        StarterPacks.ALL_PACKS.forEach { pack ->
            val selected = pack.id in selectedPacks
            val accent = parseHexColor(pack.accentHex, colors.primaryAccent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (selected) accent.copy(alpha = 0.12f) else colors.glassCard)
                    .border(
                        1.dp,
                        if (selected) accent.copy(alpha = 0.65f) else colors.rimStroke,
                        RoundedCornerShape(22.dp)
                    )
                    .clickable { onTogglePack(pack.id) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pack.title, color = colors.textPrimary, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(pack.subtitle, color = colors.textSecondary, fontFamily = InterFont, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${pack.habits.size} habits • ${pack.habits.joinToString { it.title }}",
                        color = accent,
                        fontFamily = InterFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (selected) "Selected" else "Select pack",
                    tint = if (selected) accent else colors.textSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun OnePlusSetupCheckSlide(
    diagnostics: DeviceDiagnostics,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarms: () -> Unit,
    onOpenFluidCloud: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenAutoLaunch: () -> Unit
) {
    val colors = AuraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "OnePlus Setup Check",
            color = colors.textPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 27.sp
        )
        Text(
            "${diagnostics.manufacturer} ${diagnostics.model} • Android ${diagnostics.androidVersion}\nTap each row to keep gentle reminders 100% reliable on OxygenOS.",
            color = colors.textSecondary,
            fontFamily = InterFont,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        Spacer(Modifier.height(4.dp))

        SetupCheckRow(
            icon = Icons.Rounded.NotificationsActive,
            title = "Notifications",
            subtitle = if (diagnostics.notificationsGranted) "Allowed" else "Tap to enable reminder alerts",
            isReady = diagnostics.notificationsGranted,
            onClick = onRequestNotifications
        )
        SetupCheckRow(
            icon = Icons.Rounded.Schedule,
            title = "Exact Alarms",
            subtitle = if (diagnostics.exactAlarmGranted) "Enabled for pinpoint timing" else "Tap to allow exact schedule alarms",
            isReady = diagnostics.exactAlarmGranted,
            onClick = onOpenExactAlarms
        )
        SetupCheckRow(
            icon = Icons.Rounded.Sensors,
            title = "Fluid Cloud / Live Alerts",
            subtitle = when {
                !diagnostics.promotedLiveUpdatesSupported -> "In-app Cutout Pill active (Android 16 required for native Fluid Cloud)"
                diagnostics.promotedLiveUpdatesGranted -> "Promoted Live Updates enabled"
                else -> "Tap to allow Live Updates around punch-hole"
            },
            isReady = !diagnostics.promotedLiveUpdatesSupported || diagnostics.promotedLiveUpdatesGranted,
            onClick = onOpenFluidCloud
        )
        SetupCheckRow(
            icon = Icons.Rounded.BatteryChargingFull,
            title = "Unrestricted Battery",
            subtitle = if (diagnostics.batteryUnrestricted) "Exempt from battery kill" else "Recommended on OxygenOS 5,500 mAh mode",
            isReady = diagnostics.batteryUnrestricted,
            onClick = onOpenBattery
        )
        SetupCheckRow(
            icon = Icons.Rounded.CheckCircle,
            title = "OxygenOS Auto-launch",
            subtitle = "Optional step: Allow background activity & lock in Recents",
            isReady = false,
            onClick = onOpenAutoLaunch
        )
    }
}

@Composable
private fun SetupCheckRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isReady: Boolean,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val tint = if (isReady) EmeraldGlow else EmberAmber
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.glassCard)
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = colors.textSecondary, fontFamily = InterFont, fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isReady) "Ready" else "Fix",
            color = tint,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}
