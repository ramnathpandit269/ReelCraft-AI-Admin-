package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.SchemaContract
import com.example.model.ConnectionState
import com.example.model.SupabaseConfig
import com.example.model.TableAuditRow
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.screens.studioFieldColors
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioDangerBorder
import com.example.ui.theme.StudioDangerSoft
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioOnAccent
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import java.util.Locale

@Composable
fun SupabasePanelScreen(
    state: AdminUiState,
    onConfigChange: ((SupabaseConfig) -> SupabaseConfig) -> Unit,
    onSaveConnection: () -> Unit,
    onTestConnection: () -> Unit,
    onLoadSqlTemplate: (String, String) -> Unit,
    onSqlDraftChange: (String) -> Unit,
    onRequestRunSql: () -> Unit,
    onConfirmDangerousSql: () -> Unit,
    onDismissDangerModal: () -> Unit,
    onCopiedToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = studioFieldColors()
    var revealAnon by remember { mutableStateOf(false) }

    val connTone = when (state.supabaseState) {
        ConnectionState.CONNECTED -> PillTone.SUCCESS
        ConnectionState.CHECKING -> PillTone.AMBER
        ConnectionState.OFFLINE -> PillTone.DANGER
        ConnectionState.NOT_SET -> PillTone.NEUTRAL
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("supabase_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Connection form
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Supabase",
                    subtitle = state.supabaseStatusNote,
                    trailing = {
                        if (state.vaultSavedAtLabel != null) {
                            StatusPill(
                                text = "Saved at ${state.vaultSavedAtLabel}",
                                tone = PillTone.SUCCESS,
                                showDot = true,
                                modifier = Modifier.testTag("supabase_saved_badge")
                            )
                        } else {
                            StatusPill(text = state.supabaseState.label, tone = connTone, showDot = true)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.supabaseConfig.supabaseUrl,
                    onValueChange = { v -> onConfigChange { it.copy(supabaseUrl = v) } },
                    label = { Text("Supabase URL") },
                    placeholder = { Text("https://xxxx.supabase.co") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("supabase_url_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.supabaseConfig.anonKey,
                    onValueChange = { v -> onConfigChange { it.copy(anonKey = v) } },
                    label = { Text("Anon Key") },
                    placeholder = { Text("Public anon key (never service_role)") },
                    trailingIcon = {
                        IconButton(onClick = { revealAnon = !revealAnon }, modifier = Modifier.testTag("supabase_anon_eye")) {
                            Icon(
                                if (revealAnon) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (revealAnon) "Mask anon key" else "Reveal anon key",
                                tint = StudioInkMuted
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = if (revealAnon) VisualTransformation.None else PasswordVisualTransformation(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("supabase_anon_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.supabaseConfig.adminWorkerEndpoint,
                    onValueChange = { v -> onConfigChange { it.copy(adminWorkerEndpoint = v) } },
                    label = { Text("Admin Worker Endpoint") },
                    placeholder = { Text("https://admin-worker.yourdomain.com") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("supabase_worker_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryStudioButton(
                        text = "Save Connection",
                        onClick = onSaveConnection,
                        leadingIcon = {
                            Icon(Icons.Filled.Save, contentDescription = null, tint = StudioOnAccent, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("supabase_save_button")
                    )
                    SecondaryStudioButton(
                        text = if (state.supabaseState == ConnectionState.CHECKING) "Testing…" else "Test Connection",
                        enabled = state.supabaseState != ConnectionState.CHECKING,
                        onClick = onTestConnection,
                        leadingIcon = {
                            if (state.supabaseState == ConnectionState.CHECKING) {
                                CircularProgressIndicator(color = StudioInk, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = StudioInk, modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("supabase_test_button")
                    )
                }
            }
        }

        // Clean Supabase Storage (1 GB Free) Status Bar
        item {
            val storage = state.supabaseStorage
            val connected = state.supabaseState == ConnectionState.CONNECTED
            val usageLabel = if (connected) {
                String.format(Locale.US, "%.2f GB / %.0f GB", storage.usedGb, storage.capGb)
            } else {
                "— / 1 GB Free"
            }
            StudioCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Cloud, contentDescription = null, tint = StudioAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Supabase Storage (1 GB Free)",
                            style = MaterialTheme.typography.titleSmall,
                            color = StudioInk
                        )
                    }
                    Text(
                        text = usageLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                        color = StudioInkMuted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (connected) storage.usedRatio else 0f },
                    color = StudioAccent,
                    trackColor = StudioSubtle,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (connected) {
                        String.format(Locale.US, "%.0f MB free in Supabase Storage", storage.remainingMb)
                    } else {
                        "Connect Supabase to track live storage usage"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioInkMuted
                )
            }
        }

        // Live Database Summary KPIs (short non-truncating labels)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DbSummaryCard("Tables", state.tablesCreatedCount?.toString() ?: "—", Modifier.weight(1f))
                DbSummaryCard("RLS Status", state.rlsProtectedCount?.toString() ?: "—", Modifier.weight(1f))
                DbSummaryCard("Users", state.totalConnectedUsers?.toString() ?: "—", Modifier.weight(1f))
            }
        }

        // Locked SchemaContract Tables & RLS Audit List
        item {
            StudioSectionHeader(
                title = "Tables & RLS Audit",
                subtitle = "Locked SchemaContract (${SchemaContract.TABLES.size} tables) — Admin & Customer stay synced"
            )
        }

        items(state.tableAudit, key = { it.tableName }) { row ->
            TableAuditItem(row)
        }

        // SQL Editor
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "SQL Editor",
                    subtitle = "Executed exclusively through your Admin Worker Endpoint",
                    trailing = {
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("reelcraft_sql", state.sqlDraft))
                            onCopiedToast("SQL copied to clipboard.")
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy SQL", tint = StudioInk, modifier = Modifier.size(18.dp))
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SchemaContract.SQL_TEMPLATES.forEach { tpl ->
                        FilterChip(
                            selected = state.sqlDraft == tpl.sql,
                            onClick = { onLoadSqlTemplate(tpl.sql, tpl.title) },
                            label = {
                                Text(tpl.title, style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioAccentSoft,
                                selectedLabelColor = StudioAccent,
                                containerColor = StudioSurface,
                                labelColor = StudioInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(true, state.sqlDraft == tpl.sql, borderColor = StudioBorder, selectedBorderColor = StudioAccent),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sql_tpl_${tpl.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val warning = state.sqlWarning
                if (warning != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioDangerSoft,
                        border = BorderStroke(1.dp, StudioDangerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = StudioDanger, modifier = Modifier.size(18.dp))
                            Column {
                                Text(warning.headline, style = MaterialTheme.typography.labelLarge, color = StudioDanger)
                                Text(warning.detail, style = MaterialTheme.typography.bodySmall, color = StudioInk)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = state.sqlDraft,
                    onValueChange = onSqlDraftChange,
                    minLines = 8,
                    maxLines = 16,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = StudioMono,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    ),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("sql_editor_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryStudioButton(
                        text = "Copy SQL",
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("reelcraft_sql", state.sqlDraft))
                            onCopiedToast("SQL copied to clipboard.")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryStudioButton(
                        text = if (state.isRunningSql) "Running…" else "Run via Backend",
                        enabled = !state.isRunningSql,
                        onClick = onRequestRunSql,
                        containerColor = StudioInk,
                        leadingIcon = {
                            if (state.isRunningSql) CircularProgressIndicator(color = StudioSurface, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            else Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1.4f).testTag("run_sql_backend_button")
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    val pendingDanger = state.sqlPendingDangerModal
    if (pendingDanger != null) {
        AlertDialog(
            onDismissRequest = onDismissDangerModal,
            containerColor = StudioSurface,
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = StudioDanger) },
            title = { Text(pendingDanger.headline, color = StudioDanger, style = MaterialTheme.typography.titleMedium) },
            text = { Text(pendingDanger.detail, color = StudioInk, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = onConfirmDangerousSql,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioDanger, contentColor = StudioSurface),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_dangerous_sql_button")
                ) {
                    Text("Run Anyway")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDangerModal,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = StudioInk)
                }
            }
        )
    }
}

@Composable
private fun DbSummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    StudioCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioInkMuted,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = StudioMono,
                fontWeight = FontWeight.Bold
            ),
            color = StudioInk
        )
    }
}

@Composable
private fun TableAuditItem(row: TableAuditRow) {
    val rlsLabel = when (row.rlsEnabled) {
        true -> "RLS ON"
        false -> "RLS OFF"
        null -> "RLS —"
    }
    val rlsTone = when (row.rlsEnabled) {
        true -> PillTone.SUCCESS
        false -> PillTone.DANGER
        null -> PillTone.NEUTRAL
    }
    StudioCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = row.tableName,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                color = StudioInk,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = if (row.rowCount != null) "${row.rowCount} rows" else "— rows", tone = PillTone.NEUTRAL)
                StatusPill(text = rlsLabel, tone = rlsTone, showDot = row.rlsEnabled != null)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(row.purpose, style = MaterialTheme.typography.bodySmall, color = StudioInk)
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = StudioBorder)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = row.columnsSummary,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
            color = StudioInkMuted,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(StudioSubtle).padding(8.dp)
        )
    }
}
