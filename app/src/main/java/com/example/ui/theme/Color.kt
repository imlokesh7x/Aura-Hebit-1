package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// True OLED Dark Mode (Tailored for OnePlus Nord CE 4 5G AMOLED)
val OledBackground = Color(0xFF070A09)
val CutoutBlack = Color(0xFF000000)
val OledSurfaceCard = Color(0xEB111816) // 92% alpha glass card
val OledSurfaceElevated = Color(0xFF16201D)
val OledBorderRim = Color(0xFF20302A)

val EmeraldGlow = Color(0xFF34D399)
val TealGlow = Color(0xFF2DD4BF)
val EmberAmber = Color(0xFFFBBF24)
val EmberRose = Color(0xFFFB7185)

val IvoryText = Color(0xFFF2F6F4)
val SageSlate = Color(0xFF8EA39B)

// Light Mode (Crisp Alabaster)
val AlabasterBackground = Color(0xFFF5F7F5)
val LightSurfaceCard = Color(0xE6FFFFFF) // 90% alpha
val LightSurfaceElevated = Color(0xFFEDF2EE)
val LightBorderRim = Color(0xFFE3E9E4)

val EmeraldLight = Color(0xFF10B981)
val TealLight = Color(0xFF0D9488)
val AmberLight = Color(0xFFF59E0B)
val OrangeLight = Color(0xFFF97316)

val PineCharcoal = Color(0xFF111A17)
val MutedSage = Color(0xFF586A63)

// Semantic Category Accents
val CatHydration = Color(0xFF38BDF8)
val CatHydrationDeep = Color(0xFF0EA5E9)
val CatMindful = Color(0xFFA78BFA)
val CatMindfulDeep = Color(0xFF8B5CF6)
val CatPosture = Color(0xFF2DD4BF)
val CatPostureDeep = Color(0xFF14B8A6)
val CatEyeCare = Color(0xFFFBBF24)
val CatEyeCareDeep = Color(0xFFF59E0B)
val CatFitness = Color(0xFFFB7185)
val CatFitnessDeep = Color(0xFFF43F5E)
val CatFocus = Color(0xFF818CF8)
val CatFocusDeep = Color(0xFF6366F1)

fun parseHexColor(hex: String, fallback: Color = EmeraldGlow): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
