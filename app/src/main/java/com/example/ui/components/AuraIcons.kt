package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

fun habitIconForName(name: String): ImageVector = when (name) {
    "water_drop" -> Icons.Rounded.WaterDrop
    "visibility" -> Icons.Rounded.Visibility
    "accessibility_new" -> Icons.Rounded.AccessibilityNew
    "self_improvement" -> Icons.Rounded.SelfImprovement
    "directions_walk" -> Icons.Rounded.DirectionsWalk
    "bolt" -> Icons.Rounded.Bolt
    "menu_book" -> Icons.Rounded.MenuBook
    "bedtime" -> Icons.Rounded.Bedtime
    "air" -> Icons.Rounded.Air
    "timer" -> Icons.Rounded.Timer
    "wb_sunny" -> Icons.Rounded.WbSunny
    "favorite" -> Icons.Rounded.Favorite
    "psychology" -> Icons.Rounded.Psychology
    "spa" -> Icons.Rounded.Spa
    "coffee" -> Icons.Rounded.Coffee
    "fitness_center" -> Icons.Rounded.FitnessCenter
    "music_note" -> Icons.Rounded.MusicNote
    "edit_note" -> Icons.Rounded.EditNote
    else -> Icons.Rounded.WaterDrop
}
