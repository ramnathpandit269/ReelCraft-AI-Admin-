package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.SchemaContract
import com.example.model.RegionStatRow
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState

@Composable
fun RegionInsightsPanelScreen(
    state: AdminUiState,
    onOpenSupabasePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sorted = remember(state.regionStats) {
        state.regionStats.sortedByDescending { it.activeUsers }
    }
    val maxUsers = remember(sorted) {
        (sorted.maxOfOrNull { it.activeUsers } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("region_insights_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Privacy Compliance Card
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.LocationOff, contentDescription = null, tint = StudioSuccess, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Coarse Analytics Only (No GPS)", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Zero GPS permission requested in Android app (Play Store & DPDP friendly). Counts derive strictly from Backend Worker / Edge Function IP headers: Country → State → City.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                    }
                }
            }
        }

        item {
            StudioSectionHeader(
                title = "Country → State → City",
                subtitle = "Mapped to ${SchemaContract.TABLE_REGION_STATS} (admin-read-only RLS)",
                trailing = {
                    StatusPill(
                        text = if (sorted.isEmpty()) "EMPTY" else "${sorted.sumOf { it.activeUsers }} USERS",
                        tone = if (sorted.isEmpty()) PillTone.NEUTRAL else PillTone.SUCCESS
                    )
                }
            )
        }

        if (sorted.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No region analytics yet", style = MaterialTheme.typography.titleMedium, color = StudioInk)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connect Supabase & your Edge Function to stream aggregate Country → State → City user counts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        PrimaryStudioButton(
                            text = "Open Supabase",
                            onClick = onOpenSupabasePanel,
                            leadingIcon = { Icon(Icons.Filled.Storage, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        } else {
            items(sorted, key = { it.id }) { row ->
                RegionBarCard(row = row, maxUsers = maxUsers)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun RegionBarCard(row: RegionStatRow, maxUsers: Int) {
    val ratio = (row.activeUsers.toFloat() / maxUsers.toFloat()).coerceIn(0f, 1f)
    StudioCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${row.country} → ${row.state} → ${row.city}",
                style = MaterialTheme.typography.titleSmall,
                color = StudioInk,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = "${row.activeUsers}",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                color = StudioAccent
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = StudioAccent,
            trackColor = StudioSubtle,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Updated ${row.updatedAt}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
            color = StudioInkMuted
        )
    }
}
