package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cutout.CutoutDynamicPill
import com.example.cutout.DynamicPillState
import com.example.data.local.HabitEntity
import com.example.domain.DateTimeUtils
import com.example.oem.oxygenos.OxygenOsHelper
import com.example.ui.components.AppTab
import com.example.ui.components.GlassBottomBar
import com.example.ui.screens.ActiveSessionScreen
import com.example.ui.screens.CreateEditHabitSheet
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AuraHabitTheme
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.viewmodel.AuraHabitViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AuraHabitViewModel by viewModels {
        val app = application as AuraHabitApplication
        AuraHabitViewModel.Factory(app, app.container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            try {
                val attrs = window.attributes
                attrs.preferredRefreshRate = 120f
                window.attributes = attrs
            } catch (_: Throwable) { }
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
            val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
            val pillOverride by viewModel.pillOverride.collectAsStateWithLifecycle()
            val celebrationKey by viewModel.celebrationKey.collectAsStateWithLifecycle()
            val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshDiagnostics()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            AuraHabitTheme(
                themeMode = state.prefs.themeMode,
                dynamicColor = state.prefs.dynamicColor
            ) {
                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(statusBanner) {
                    statusBanner?.let {
                        snackbarHostState.showSnackbar(it)
                        viewModel.clearBanner()
                    }
                }

                if (!state.prefs.onboardingCompleted) {
                    OnboardingScreen(
                        diagnostics = diagnostics,
                        onRefreshDiagnostics = viewModel::refreshDiagnostics,
                        onFinish = viewModel::completeOnboarding
                    )
                } else {
                    AuraHabitMainShell(
                        state = state,
                        diagnostics = diagnostics,
                        activeSession = activeSession,
                        pillOverride = pillOverride,
                        celebrationKey = celebrationKey,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun AuraHabitMainShell(
    state: com.example.ui.viewmodel.AuraHabitUiState,
    diagnostics: com.example.oem.oxygenos.DeviceDiagnostics,
    activeSession: com.example.ui.viewmodel.ActiveSessionUiState?,
    pillOverride: DynamicPillState?,
    celebrationKey: Int,
    snackbarHostState: SnackbarHostState,
    viewModel: AuraHabitViewModel
) {
    val colors = AuraTheme.colors
    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val ambientBrush = if (colors.isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF0A1612), colors.canvas, Color(0xFF050706))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFEFF5F1), colors.canvas, Color(0xFFF3F6F4))
        )
    }

    val effectivePillState: DynamicPillState = when {
        pillOverride != null -> pillOverride
        activeSession != null && !activeSession.isCompleted -> DynamicPillState.LiveSession(
            title = activeSession.habit.title,
            secondsRemaining = activeSession.secondsRemaining,
            totalSeconds = activeSession.secondsTotal,
            accentColor = parseHexColor(activeSession.habit.colorHex)
        )
        else -> {
            val nextLabel = when {
                state.isGloballyMuted -> "Muted"
                state.nextHabit != null -> DateTimeUtils.formatCountdown(state.nextHabit.nextTriggerEpochMs, state.nowEpochMs)
                else -> "Done"
            }
            DynamicPillState.Idle(nextLabel = nextLabel, completionRatio = state.todayCompletionRatio)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 90.dp)) },
        containerColor = Color.Transparent
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ambientBrush)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mainTabContent"
            ) { tab ->
                when (tab) {
                    AppTab.TODAY -> TodayScreen(
                        state = state,
                        celebrationKey = celebrationKey,
                        onCreateHabit = {
                            editingHabit = null
                            showCreateSheet = true
                        },
                        onEditHabit = { habit ->
                            editingHabit = habit
                            showCreateSheet = true
                        },
                        onCompleteOrIncrement = viewModel::completeOrIncrementHabit,
                        onSnooze10m = { viewModel.snoozeHabit(it, 10) },
                        onOpenSession = viewModel::startSession,
                        onPauseToday = viewModel::pauseHabitToday,
                        onResumeHabit = viewModel::resumeHabit,
                        onResetTimer = viewModel::resetHabitTimer,
                        onDeleteHabit = viewModel::deleteHabit,
                        onPreviewPill = { habit ->
                            viewModel.previewNotification(habit)
                            viewModel.previewDynamicPill(habit.title, "Fluid Cloud", parseHexColor(habit.colorHex))
                        },
                        onToggleMute1h = viewModel::toggleGlobalMute1Hour
                    )

                    AppTab.INSIGHTS -> InsightsScreen(state = state)

                    AppTab.LIBRARY -> LibraryScreen(
                        onAddPack = { pack ->
                            viewModel.addHabitPack(pack)
                            currentTab = AppTab.TODAY
                        }
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        diagnostics = diagnostics,
                        onRefreshDiagnostics = viewModel::refreshDiagnostics,
                        onThemeMode = viewModel::setThemeMode,
                        onDynamicColor = viewModel::setDynamicColor,
                        onHapticLevel = viewModel::setHapticLevel,
                        onQuietHours = viewModel::setQuietHours,
                        onLiveAlertsToggle = viewModel::setLiveAlertsEnabled,
                        onInAppPillToggle = viewModel::setInAppDynamicPillEnabled,
                        onOverlayPillToggle = viewModel::setOverlayDynamicPillEnabled,
                        onPersistentSummaryToggle = viewModel::setPersistentSummaryEnabled,
                        onPillOffsets = viewModel::setPillOffsets,
                        onPreviewDynamicPill = {
                            viewModel.previewDynamicPill("AuraHabit Fluid Cloud", "120 Hz Ready")
                        },
                        onPreviewChime = viewModel::previewChime,
                        onExportBackup = viewModel::exportBackupToUri,
                        onImportBackup = viewModel::importBackupFromUri,
                        onResetToday = viewModel::resetTodayLogs,
                        onClearAll = viewModel::clearAllData
                    )
                }
            }

            // Floating Liquid Glass bottom navigation bar
            if (activeSession == null) {
                GlassBottomBar(
                    currentTab = currentTab,
                    onSelect = { currentTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Full-screen Active Focus / Live Session Screen
            AnimatedVisibility(
                visible = activeSession != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                activeSession?.let { session ->
                    ActiveSessionScreen(
                        session = session,
                        onTogglePause = viewModel::toggleSessionPause,
                        onMarkDone = viewModel::finishActiveSessionEarly,
                        onSnooze = viewModel::snoozeAndCloseSession,
                        onSkip = viewModel::closeActiveSession
                    )
                }
            }

            // Always-on Cutout-Aware Dynamic Pill (top overlay hugging punch-hole camera)
            if (state.prefs.inAppDynamicPillEnabled) {
                CutoutDynamicPill(
                    state = effectivePillState,
                    offsetXDp = state.prefs.pillOffsetXDp,
                    offsetYDp = state.prefs.pillOffsetYDp,
                    onTap = {
                        if (activeSession == null && state.nextHabit != null) {
                            viewModel.startSession(state.nextHabit)
                        } else {
                            viewModel.previewDynamicPill("AuraHabit", "${(state.todayCompletionRatio * 100).toInt()}% today")
                        }
                    },
                    onDismiss = viewModel::dismissDynamicPill,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }

    if (showCreateSheet) {
        CreateEditHabitSheet(
            existingHabit = editingHabit,
            onDismiss = {
                showCreateSheet = false
                editingHabit = null
            },
            onSave = viewModel::saveHabit,
            onPreviewChime = viewModel::previewChime,
            onPreviewNotification = viewModel::previewNotification,
            onPreviewDynamicPill = viewModel::previewDynamicPill
        )
    }
}
