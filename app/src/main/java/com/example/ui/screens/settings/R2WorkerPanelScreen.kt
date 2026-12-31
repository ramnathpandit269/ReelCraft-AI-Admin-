package com.example.ui.screens.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.ConnectionState
import com.example.model.R2WorkerConfig
import com.example.services.AdminApi
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.screens.studioFieldColors
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberBorder
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun R2WorkerPanelScreen(
    state: AdminUiState,
    onConfigChange: ((R2WorkerConfig) -> R2WorkerConfig) -> Unit,
    onTestConnection: () -> Unit,
    onRunCleanupNow: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = studioFieldColors()

    var templateQuotaText by remember(state.r2Config.templateQuotaGb) {
        mutableStateOf(if (state.r2Config.templateQuotaGb % 1.0 == 0.0) state.r2Config.templateQuotaGb.toInt().toString() else state.r2Config.templateQuotaGb.toString())
    }
    var tempQuotaText by remember(state.r2Config.tempQuotaGb) {
        mutableStateOf(if (state.r2Config.tempQuotaGb % 1.0 == 0.0) state.r2Config.tempQuotaGb.toInt().toString() else state.r2Config.tempQuotaGb.toString())
    }
    var uploadTestStatus by remember { mutableStateOf<String?>(null) }
    var uploadTestError by remember { mutableStateOf(false) }

    val testFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (fileName, sizeMb) = readDocumentMeta(context, uri)
            scope.launch {
                val res = AdminApi.requestPresignedUploadUrl(
                    config = state.r2Config,
                    templateId = "diagnostics",
                    assetKind = "preview_test",
                    fileName = fileName
                )
                res.onSuccess { url ->
                    uploadTestError = false
                    uploadTestStatus = "$fileName (${String.format(Locale.US, "%.2f", sizeMb)} MB) → $url"
                    onToast("Presign test URL prepared.")
                }.onFailure { err ->
                    uploadTestError = true
                    uploadTestStatus = err.message ?: "Connect Cloudflare R2 to upload."
                    onToast(err.message ?: "Connect Cloudflare R2 to upload.")
                }
            }
        }
    }

    val connTone = when (state.r2State) {
        ConnectionState.CONNECTED -> PillTone.SUCCESS
        ConnectionState.CHECKING -> PillTone.AMBER
        ConnectionState.OFFLINE -> PillTone.DANGER
        ConnectionState.NOT_SET -> PillTone.NEUTRAL
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("r2_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Connection Config
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Worker & Bucket",
                    subtitle = state.r2StatusNote,
                    trailing = { StatusPill(text = state.r2State.label, tone = connTone, showDot = true) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = state.r2Config.workerGatewayUrl,
                    onValueChange = { v -> onConfigChange { it.copy(workerGatewayUrl = v) } },
                    label = { Text("Worker Gateway URL") },
                    placeholder = { Text("https://r2-worker.yourdomain.com") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("r2_worker_url_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.r2Config.bucketName,
                    onValueChange = { v -> onConfigChange { it.copy(bucketName = v) } },
                    label = { Text("R2 Bucket Name") },
                    placeholder = { Text("reelcraft-media") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("r2_bucket_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = templateQuotaText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            templateQuotaText = clean
                            val parsed = clean.toDoubleOrNull()
                            if (parsed != null && parsed > 0.0) {
                                onConfigChange { it.copy(templateQuotaGb = parsed) }
                            }
                        },
                        label = { Text("Template Quota (GB)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tempQuotaText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            tempQuotaText = clean
                            val parsed = clean.toDoubleOrNull()
                            if (parsed != null && parsed > 0.0) {
                                onConfigChange { it.copy(tempQuotaGb = parsed) }
                            }
                        },
                        label = { Text("Temp Quota (GB)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                PrimaryStudioButton(
                    text = if (state.r2State == ConnectionState.CHECKING) "Testing…" else "Test Connection",
                    enabled = state.r2State != ConnectionState.CHECKING,
                    onClick = onTestConnection,
                    leadingIcon = {
                        if (state.r2State == ConnectionState.CHECKING) {
                            CircularProgressIndicator(color = StudioSurface, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(18.dp))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("r2_test_button")
                )
            }
        }

        // Storage Bars (strictly 0.00 GB until live)
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Storage Usage",
                    subtitle = "Live quota bars (0.00 GB until Worker telemetry is live)"
                )
                Spacer(modifier = Modifier.height(12.dp))
                StorageBarRow(
                    label = "Template Packs",
                    usedGb = state.storage.templatePacksGb,
                    capGb = state.r2Config.templateQuotaGb,
                    barColor = StudioInk
                )
                Spacer(modifier = Modifier.height(14.dp))
                StorageBarRow(
                    label = "Temp Uploads",
                    usedGb = state.storage.tempUploadsGb,
                    capGb = state.r2Config.tempQuotaGb,
                    barColor = StudioAccent
                )
            }
        }

        // 2-Hour Temp Auto-Delete Cron Status
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "2-Hour Temp Auto-Delete Cron",
                    subtitle = "Purges expired temp renders from R2",
                    trailing = { StatusPill(text = state.cron.scheduleLabel.uppercase(), tone = PillTone.NEUTRAL) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioSubtle)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = StudioInk, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Last Cleanup", style = MaterialTheme.typography.labelMedium, color = StudioInkMuted)
                        Text(
                            text = state.cron.lastCleanupLabel ?: "—",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.SemiBold),
                            color = StudioInk
                        )
                        Text(
                            text = if (state.cron.filesRemoved != null && state.cron.freedMb != null) {
                                "${state.cron.filesRemoved} files removed · ${state.cron.freedMb} MB freed"
                            } else {
                                "Waiting for live Worker telemetry"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                PrimaryStudioButton(
                    text = if (state.isRunningCleanup) "Running…" else "Run Cleanup Now",
                    enabled = !state.isRunningCleanup,
                    onClick = onRunCleanupNow,
                    containerColor = StudioInk,
                    leadingIcon = {
                        if (state.isRunningCleanup) CircularProgressIndicator(color = StudioSurface, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        else Icon(Icons.Filled.CleaningServices, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("r2_cleanup_button")
                )
            }
        }

        // Preview Video Upload Test Slot (zero-permission OpenDocument)
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Preview Video Upload Test",
                    subtitle = "Pick a local .mp4 or .jpg to verify presigned upload endpoint"
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (!state.r2Config.isConfigured) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioAmberSoft,
                        border = BorderStroke(1.dp, StudioAmberBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Connect Cloudflare R2 above to enable upload testing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioInk
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                SecondaryStudioButton(
                    text = "Pick Test File (.mp4 / .jpg)",
                    onClick = { testFilePicker.launch(arrayOf("video/mp4", "image/jpeg", "image/png", "video/*", "image/*")) },
                    leadingIcon = { Icon(Icons.Filled.UploadFile, contentDescription = null, tint = StudioInk, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth().testTag("r2_upload_test_button")
                )
                if (uploadTestStatus != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uploadTestStatus ?: "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = if (uploadTestError) StudioDanger else StudioSuccess
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StorageBarRow(
    label: String,
    usedGb: Double,
    capGb: Double,
    barColor: androidx.compose.ui.graphics.Color
) {
    val ratio = if (capGb > 0) (usedGb / capGb).toFloat().coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = StudioInk)
            Text(
                text = String.format(Locale.US, "%.2f GB / %.0f GB", usedGb, capGb),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.SemiBold),
                color = StudioInkMuted
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = barColor,
            trackColor = StudioSubtle,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
        )
    }
}

private fun readDocumentMeta(context: Context, uri: Uri): Pair<String, Double> {
    var name = "test_asset"
    var sizeBytes = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
        }
    }
    val sizeMb = if (sizeBytes > 0L) (sizeBytes / (1024.0 * 1024.0)).coerceAtLeast(0.01) else 0.0
    return name to sizeMb
}
