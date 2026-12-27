package com.example.data.local

enum class HabitCategory(val label: String, val defaultColorHex: String) {
    HYDRATION("Hydration", "#38BDF8"),
    MINDFUL("Mindful", "#A78BFA"),
    POSTURE("Posture", "#2DD4BF"),
    EYE_CARE("Eye Care", "#FBBF24"),
    FITNESS("Fitness", "#FB7185"),
    FOCUS("Focus", "#818CF8");

    companion object {
        fun fromName(raw: String): HabitCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HYDRATION
    }
}

enum class HabitType(val label: String) {
    CHECK("Check-off"),
    COUNTER("Counter"),
    TIMED("Timed Session");

    companion object {
        fun fromName(raw: String): HabitType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHECK
    }
}

enum class ScheduleType(val label: String) {
    INTERVAL("Every X min"),
    FIXED_TIMES("Fixed Times");

    companion object {
        fun fromName(raw: String): ScheduleType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INTERVAL
    }
}

enum class LogStatus {
    DONE,
    SKIPPED
}

enum class ThemeMode(val label: String) {
    OLED_DARK("OLED Dark"),
    LIGHT("Light"),
    SYSTEM("System");

    companion object {
        fun fromName(raw: String): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OLED_DARK
    }
}

enum class HapticLevel(val label: String, val scale: Float) {
    OFF("Off", 0f),
    SUBTLE("Subtle", 0.45f),
    CRISP("Crisp", 0.78f),
    STRONG("Strong", 1.0f);

    companion object {
        fun fromName(raw: String): HapticLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CRISP
    }
}
