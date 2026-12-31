package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.SchemaContract
import com.example.model.SettingsSubPage
import com.example.model.TokenUsageEntry
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import java.util.Locale

@Composable
fun UsageScreen(
    state: AdminUiState,
    onSearchChange: (String) -> Unit,
    onOpenSettingsSubPage: (SettingsSubPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredEntries = remember(state.usageLedger, state.usageSearchQuery) {
        val q = state.usageSearchQuery.trim().lowercase()
        if (q.isEmpty()) state.usageLedger
        else state.usageLedger.filter { entry ->
            entry.userLabel.lowercase().contains(q) ||
                entry.reelOrTemplate.lowercase().contains(q) ||
                entry.model.lowercase().contains(q)
        }
    }

    val hasRows = state.usageLedger.isNotEmpty()
    val totalSpend = state.usageLedger.sumOf { it.actualCostInr }
    val totalPaid = state.usageLedger.sumOf { it.userPaidInr }
    val totalProfit = state.usageLedger.sumOf { it.netProfitInr }
    val totalTokens = state.usageLedger.sumOf { it.inputTokens + it.outputTokens }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("usage_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Token Usage Ledger", style = MaterialTheme.typography.headlineSmall, color = StudioInk)
                    Text(
                        text = "Per-user & per-video ledger (${SchemaContract.TABLE_AI_USAGE_LOGS})",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioInkMuted
                    )
                }
                StatusPill(
                    text = if (hasRows) "${state.usageLedger.size} ROWS" else "EMPTY",
                    tone = if (hasRows) PillTone.SUCCESS else PillTone.NEUTRAL
                )
            }
        }

        // Summary KPI Row (shows "—" when empty)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 700.dp
                val spendText = if (hasRows) String.format(Locale.US, "₹%.2f", totalSpend) else "—"
                val paidText = if (hasRows) String.format(Locale.US, "₹%.2f", totalPaid) else "—"
                val profitText = if (hasRows) String.format(Locale.US, "₹%.2f", totalProfit) else "—"
                val tokensText = if (hasRows) formatCompactNumber(totalTokens) else "—"
                val profitColor = if (!hasRows) StudioInk else if (totalProfit >= 0) StudioSuccess else StudioDanger

                if (wide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UsageSummaryTile("Total Spend", spendText, Modifier.weight(1f), StudioInk)
                        UsageSummaryTile("User Paid", paidText, Modifier.weight(1f), StudioInk)
                        UsageSummaryTile("Net Profit", profitText, Modifier.weight(1f), profitColor)
                        UsageSummaryTile("Tokens Used", tokensText, Modifier.weight(1f), StudioInk)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UsageSummaryTile("Total Spend", spendText, Modifier.weight(1f), StudioInk)
                            UsageSummaryTile("User Paid", paidText, Modifier.weight(1f), StudioInk)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UsageSummaryTile("Net Profit", profitText, Modifier.weight(1f), profitColor)
                            UsageSummaryTile("Tokens Used", tokensText, Modifier.weight(1f), StudioInk)
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = state.usageSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search user, reel/template, or model…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search usage ledger", tint = StudioInkMuted) },
                singleLine = true,
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("usage_search_input")
            )
        }

        if (filteredEntries.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = StudioInkMuted,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.usageLedger.isEmpty()) "Not connected yet — configure in Settings" else "No matching usage rows",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioInk
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.usageLedger.isEmpty()) {
                                "Connect Supabase to stream live ${SchemaContract.TABLE_AI_USAGE_LOGS} rows and set your per-model token rates."
                            } else {
                                "Try clearing your search filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                        if (state.usageLedger.isEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryStudioButton(
                                    text = "Supabase Panel",
                                    onClick = { onOpenSettingsSubPage(SettingsSubPage.SUPABASE) },
                                    leadingIcon = { Icon(Icons.Filled.Storage, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f).testTag("usage_open_supabase_button")
                                )
                                SecondaryStudioButton(
                                    text = "Token Rates",
                                    onClick = { onOpenSettingsSubPage(SettingsSubPage.AI_KEYS) },
                                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f).testTag("usage_open_ai_rates_button")
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                UsageEntryCard(entry)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun UsageSummaryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = StudioInk
) {
    StudioCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioInkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = StudioMono,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UsageEntryCard(entry: TokenUsageEntry) {
    val profitable = entry.netProfitInr >= 0.0
    StudioCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.userLabel, style = MaterialTheme.typography.titleSmall, color = StudioInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(entry.reelOrTemplate, style = MaterialTheme.typography.bodySmall, color = StudioInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusPill(text = entry.model, tone = PillTone.NEUTRAL)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(StudioSubtle)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricMini("In Tok", formatCompactNumber(entry.inputTokens))
            MetricMini("Out Tok", formatCompactNumber(entry.outputTokens))
            MetricMini("Video", String.format(Locale.US, "%.1fs", entry.videoSec))
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = StudioBorder)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricMini("Actual Cost", String.format(Locale.US, "₹%.2f", entry.actualCostInr))
            MetricMini("User Paid", String.format(Locale.US, "₹%.2f", entry.userPaidInr))
            Column(horizontalAlignment = Alignment.End) {
                Text("Net Profit", style = MaterialTheme.typography.labelSmall, color = StudioInkMuted)
                Text(
                    text = String.format(Locale.US, "%s₹%.2f", if (profitable) "+" else "", entry.netProfitInr),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                    color = if (profitable) StudioSuccess else StudioDanger
                )
            }
        }
    }
}

@Composable
private fun MetricMini(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = StudioInkMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.SemiBold), color = StudioInk)
    }
}

private fun formatCompactNumber(value: Long): String = when {
    value >= 1_000_000L -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
    value >= 1_000L -> String.format(Locale.US, "%.1fk", value / 1_000.0)
    else -> value.toString()
}
