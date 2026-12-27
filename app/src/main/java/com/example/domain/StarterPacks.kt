package com.example.domain

import com.example.data.local.HabitCategory
import com.example.data.local.HabitEntity
import com.example.data.local.HabitType
import com.example.data.local.ScheduleType

data class HabitPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentHex: String,
    val habits: List<HabitTemplate>
)

data class HabitTemplate(
    val title: String,
    val cue: String,
    val category: HabitCategory,
    val iconName: String,
    val colorHex: String,
    val habitType: HabitType,
    val durationSeconds: Int = 60,
    val counterStepLabel: String = "time",
    val scheduleType: ScheduleType = ScheduleType.INTERVAL,
    val intervalMinutes: Int = 60,
    val fixedTimesJson: String = "[]",
    val windowStartMin: Int = 8 * 60 + 30,
    val windowEndMin: Int = 21 * 60,
    val dailyTarget: Int = 1,
    val soundKey: String = "dew_drop",
    val showInLiveAlerts: Boolean = true,
    val isQuickLogPinned: Boolean = false
) {
    fun toEntity(sortOrder: Int = 0): HabitEntity = HabitEntity(
        title = title,
        cue = cue,
        category = category.name,
        iconName = iconName,
        colorHex = colorHex,
        habitType = habitType.name,
        durationSeconds = durationSeconds,
        counterStepLabel = counterStepLabel,
        scheduleType = scheduleType.name,
        intervalMinutes = intervalMinutes,
        fixedTimesJson = fixedTimesJson,
        activeDaysMask = 0b1111111,
        windowStartMin = windowStartMin,
        windowEndMin = windowEndMin,
        dailyTarget = dailyTarget,
        soundKey = soundKey,
        vibrateEnabled = true,
        showInLiveAlerts = showInLiveAlerts,
        isQuickLogPinned = isQuickLogPinned,
        isEnabled = true,
        sortOrder = sortOrder
    )
}

object StarterPacks {

    val AVAILABLE_ICONS = listOf(
        "water_drop", "visibility", "accessibility_new", "self_improvement",
        "directions_walk", "bolt", "menu_book", "bedtime",
        "air", "timer", "wb_sunny", "favorite",
        "psychology", "spa", "coffee", "fitness_center",
        "music_note", "edit_note"
    )

    val DEFAULT_STARTER_HABITS = listOf(
        HabitTemplate(
            title = "Hydration",
            cue = "Sip 250 ml of cool water slowly",
            category = HabitCategory.HYDRATION,
            iconName = "water_drop",
            colorHex = "#38BDF8",
            habitType = HabitType.COUNTER,
            counterStepLabel = "glass",
            scheduleType = ScheduleType.INTERVAL,
            intervalMinutes = 75,
            windowStartMin = 8 * 60,
            windowEndMin = 21 * 60,
            dailyTarget = 8,
            soundKey = "dew_drop",
            isQuickLogPinned = true
        ),
        HabitTemplate(
            title = "20-20-20 Eye Break",
            cue = "Look 20 ft away for 20 seconds",
            category = HabitCategory.EYE_CARE,
            iconName = "visibility",
            colorHex = "#FBBF24",
            habitType = HabitType.TIMED,
            durationSeconds = 20,
            scheduleType = ScheduleType.INTERVAL,
            intervalMinutes = 40,
            windowStartMin = 9 * 60,
            windowEndMin = 19 * 60 + 30,
            dailyTarget = 6,
            soundKey = "soft_woodblock"
        ),
        HabitTemplate(
            title = "Posture Reset",
            cue = "Unclench jaw, drop shoulders, lengthen spine",
            category = HabitCategory.POSTURE,
            iconName = "accessibility_new",
            colorHex = "#2DD4BF",
            habitType = HabitType.CHECK,
            scheduleType = ScheduleType.INTERVAL,
            intervalMinutes = 60,
            windowStartMin = 9 * 60,
            windowEndMin = 19 * 60,
            dailyTarget = 4,
            soundKey = "harmony_chime"
        ),
        HabitTemplate(
            title = "Box Breathing",
            cue = "4s inhale • 4s hold • 4s exhale",
            category = HabitCategory.MINDFUL,
            iconName = "air",
            colorHex = "#A78BFA",
            habitType = HabitType.TIMED,
            durationSeconds = 60,
            scheduleType = ScheduleType.FIXED_TIMES,
            fixedTimesJson = "[630,930,1260]", // 10:30 AM, 3:30 PM, 9:00 PM
            dailyTarget = 3,
            soundKey = "warm_bell"
        ),
        HabitTemplate(
            title = "Micro Walk",
            cue = "Stand and walk lightly for 5 minutes",
            category = HabitCategory.FITNESS,
            iconName = "directions_walk",
            colorHex = "#FB7185",
            habitType = HabitType.TIMED,
            durationSeconds = 300,
            scheduleType = ScheduleType.FIXED_TIMES,
            fixedTimesJson = "[720,1020]", // 12:00 PM, 5:00 PM
            dailyTarget = 2,
            soundKey = "harmony_chime"
        ),
        HabitTemplate(
            title = "Deep Focus Sprint",
            cue = "Silence pings & tackle one priority",
            category = HabitCategory.FOCUS,
            iconName = "bolt",
            colorHex = "#818CF8",
            habitType = HabitType.CHECK,
            scheduleType = ScheduleType.FIXED_TIMES,
            fixedTimesJson = "[570,840]", // 9:30 AM, 2:00 PM
            dailyTarget = 2,
            soundKey = "warm_bell"
        )
    )

    val ALL_PACKS = listOf(
        HabitPack(
            id = "desk_rescue",
            title = "Desk Worker Rescue",
            subtitle = "Protect your eyes, neck, and lower back during long screen hours.",
            accentHex = "#2DD4BF",
            habits = listOf(
                HabitTemplate(
                    title = "20-20-20 Eye Break",
                    cue = "Look 20 ft away to relax ciliary muscles",
                    category = HabitCategory.EYE_CARE,
                    iconName = "visibility",
                    colorHex = "#FBBF24",
                    habitType = HabitType.TIMED,
                    durationSeconds = 20,
                    intervalMinutes = 40,
                    dailyTarget = 6,
                    soundKey = "soft_woodblock"
                ),
                HabitTemplate(
                    title = "Shoulders & Spine",
                    cue = "Roll shoulders back 5 times & align chin",
                    category = HabitCategory.POSTURE,
                    iconName = "accessibility_new",
                    colorHex = "#2DD4BF",
                    habitType = HabitType.CHECK,
                    intervalMinutes = 60,
                    dailyTarget = 4,
                    soundKey = "harmony_chime"
                ),
                HabitTemplate(
                    title = "Stand & Stretch",
                    cue = "Hip flexors & wrist decompression",
                    category = HabitCategory.FITNESS,
                    iconName = "directions_walk",
                    colorHex = "#FB7185",
                    habitType = HabitType.TIMED,
                    durationSeconds = 120,
                    intervalMinutes = 90,
                    dailyTarget = 3,
                    soundKey = "warm_bell"
                )
            )
        ),
        HabitPack(
            id = "hydration_vitality",
            title = "Hydration & Vitality",
            subtitle = "Stay energized across warm afternoons with paced water & daylight.",
            accentHex = "#38BDF8",
            habits = listOf(
                HabitTemplate(
                    title = "Pure Water",
                    cue = "One full 250 ml glass before reaching for coffee",
                    category = HabitCategory.HYDRATION,
                    iconName = "water_drop",
                    colorHex = "#38BDF8",
                    habitType = HabitType.COUNTER,
                    counterStepLabel = "glass",
                    intervalMinutes = 75,
                    dailyTarget = 8,
                    soundKey = "dew_drop",
                    isQuickLogPinned = true
                ),
                HabitTemplate(
                    title = "Morning Sunlight",
                    cue = "Step outdoors for natural daylight",
                    category = HabitCategory.FITNESS,
                    iconName = "wb_sunny",
                    colorHex = "#FBBF24",
                    habitType = HabitType.TIMED,
                    durationSeconds = 300,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[480]", // 8:00 AM
                    dailyTarget = 1,
                    soundKey = "warm_bell"
                ),
                HabitTemplate(
                    title = "Electrolyte Sip",
                    cue = "Rehydrate after afternoon movement",
                    category = HabitCategory.HYDRATION,
                    iconName = "spa",
                    colorHex = "#2DD4BF",
                    habitType = HabitType.CHECK,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[960]", // 4:00 PM
                    dailyTarget = 1,
                    soundKey = "dew_drop"
                )
            )
        ),
        HabitPack(
            id = "calm_mind",
            title = "Calm Mind",
            subtitle = "Gentle breathing resets and evening gratitude to lower nervous tension.",
            accentHex = "#A78BFA",
            habits = listOf(
                HabitTemplate(
                    title = "Box Breathing",
                    cue = "Breathe quietly with haptic phase cues",
                    category = HabitCategory.MINDFUL,
                    iconName = "air",
                    colorHex = "#A78BFA",
                    habitType = HabitType.TIMED,
                    durationSeconds = 60,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[660,960,1260]",
                    dailyTarget = 3,
                    soundKey = "warm_bell"
                ),
                HabitTemplate(
                    title = "Gratitude Note",
                    cue = "One small moment that felt calm today",
                    category = HabitCategory.MINDFUL,
                    iconName = "edit_note",
                    colorHex = "#818CF8",
                    habitType = HabitType.CHECK,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[1290]", // 9:30 PM
                    dailyTarget = 1,
                    soundKey = "harmony_chime"
                ),
                HabitTemplate(
                    title = "Screen Dim Down",
                    cue = "Switch to warm reading comfort before sleep",
                    category = HabitCategory.EYE_CARE,
                    iconName = "bedtime",
                    colorHex = "#A78BFA",
                    habitType = HabitType.CHECK,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[1320]", // 10:00 PM
                    dailyTarget = 1,
                    soundKey = "soft_woodblock"
                )
            )
        ),
        HabitPack(
            id = "deep_focus",
            title = "Deep Focus",
            subtitle = "Protect uninterrupted maker blocks and close loops intentionally.",
            accentHex = "#818CF8",
            habits = listOf(
                HabitTemplate(
                    title = "Focus Block Start",
                    cue = "Pick one deliverable & mute pings",
                    category = HabitCategory.FOCUS,
                    iconName = "bolt",
                    colorHex = "#818CF8",
                    habitType = HabitType.CHECK,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[570,840]",
                    dailyTarget = 2,
                    soundKey = "warm_bell"
                ),
                HabitTemplate(
                    title = "Evening Read",
                    cue = "Read 15 quiet pages without scrolling",
                    category = HabitCategory.FOCUS,
                    iconName = "menu_book",
                    colorHex = "#38BDF8",
                    habitType = HabitType.TIMED,
                    durationSeconds = 600,
                    scheduleType = ScheduleType.FIXED_TIMES,
                    fixedTimesJson = "[1230]", // 8:30 PM
                    dailyTarget = 1,
                    soundKey = "harmony_chime"
                )
            )
        )
    )
}
