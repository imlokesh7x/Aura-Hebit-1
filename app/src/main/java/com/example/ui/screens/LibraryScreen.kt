package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.HabitPack
import com.example.domain.StarterPacks
import com.example.ui.components.habitIconForName
import com.example.ui.theme.AuraTheme
import com.example.ui.theme.InterFont
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onAddPack: (HabitPack) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AuraTheme.colors
    var previewPack by remember { mutableStateOf<HabitPack?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 74.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Habit Library",
                color = colors.textPrimary,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp
            )
            Text(
                text = "Curated starter packs tuned for energy, eyes, posture, and calm.",
                color = colors.textSecondary,
                fontFamily = InterFont,
                fontSize = 13.sp
            )
        }

        items(StarterPacks.ALL_PACKS, key = { it.id }) { pack ->
            val accent = parseHexColor(pack.accentHex, colors.primaryAccent)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(listOf(colors.glassCard, accent.copy(alpha = 0.08f)))
                    )
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                    .clickable { previewPack = pack }
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = pack.title,
                        color = colors.textPrimary,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "${pack.habits.size} habits",
                            color = accent,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = pack.subtitle,
                    color = colors.textSecondary,
                    fontFamily = InterFont,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pack.habits.forEach { tpl ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(tpl.colorHex).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = habitIconForName(tpl.iconName),
                                    contentDescription = tpl.title,
                                    tint = parseHexColor(tpl.colorHex),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tpl.title,
                                color = colors.textPrimary,
                                fontFamily = InterFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Button(
                    onClick = { onAddPack(pack) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF042117)
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Pack", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }

    previewPack?.let { pack ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val accent = parseHexColor(pack.accentHex, colors.primaryAccent)
        ModalBottomSheet(
            onDismissRequest = { previewPack = null },
            sheetState = sheetState,
            containerColor = colors.glassElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(pack.title, color = colors.textPrimary, fontFamily = PlusJakartaSans, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                Text(pack.subtitle, color = colors.textSecondary, fontFamily = InterFont, fontSize = 13.sp)
                pack.habits.forEach { tpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.canvas)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(habitIconForName(tpl.iconName), contentDescription = null, tint = parseHexColor(tpl.colorHex), modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, color = colors.textPrimary, fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(tpl.cue, color = colors.textSecondary, fontFamily = InterFont, fontSize = 12.sp)
                        }
                    }
                }
                Button(
                    onClick = {
                        onAddPack(pack)
                        previewPack = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF042117))
                ) {
                    Text("Add ${pack.habits.size} Habits", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}
