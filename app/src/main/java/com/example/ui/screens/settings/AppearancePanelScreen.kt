package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.paletteForMode

fun themeModeIcon(mode: ThemeMode): ImageVector = when (mode) {
    ThemeMode.LIGHT -> Icons.Filled.LightMode
    ThemeMode.DARK -> Icons.Filled.DarkMode
    ThemeMode.NIGHT -> Icons.Filled.Bedtime
}

@Composable
fun AppearancePanelScreen(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("appearance_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Theme Mode",
                    subtitle = "Saved immediately & applied across Lock Screen and all panels",
                    trailing = { StatusPill(text = selectedMode.label.uppercase(), tone = PillTone.ACCENT) }
                )
                Spacer(modifier = Modifier.height(14.dp))

                // 3-Pill Selector: Light | Dark | Night
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioSubtle)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == selectedMode
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) StudioSurface else StudioSubtle,
                            border = if (selected) BorderStroke(1.dp, StudioAccent.copy(alpha = 0.55f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("theme_pill_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = themeModeIcon(mode),
                                    contentDescription = "${mode.label} theme",
                                    tint = if (selected) StudioAccent else StudioInkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) StudioInk else StudioInkMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Swatch Preview Cards for each mode
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeMode.entries.forEach { mode ->
                    val p = paletteForMode(mode)
                    val selected = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioSurface,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) StudioAccent else StudioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("theme_card_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) StudioAccentSoft else StudioSubtle),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = themeModeIcon(mode),
                                    contentDescription = null,
                                    tint = if (selected) StudioAccent else StudioInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, color = StudioInk)
                                Text(mode.description, style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ColorDot(p.bg, p.border)
                                    ColorDot(p.surface, p.border)
                                    ColorDot(p.ink, p.border)
                                    ColorDot(p.accent, p.border)
                                    Text(
                                        text = when (mode) {
                                            ThemeMode.LIGHT -> "#F7F7F5 · #E14D2A"
                                            ThemeMode.DARK -> "#0F1012 · #F05A37"
                                            ThemeMode.NIGHT -> "#090807 · #E87A3D"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                                        color = StudioInkMuted
                                    )
                                }
                            }

                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = StudioAccent, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ColorDot(color: androidx.compose.ui.graphics.Color, border: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, border, CircleShape)
    )
}
