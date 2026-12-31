package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AiKeysConfig
import com.example.model.AiSlotStatus
import com.example.model.BgRemoveProvider
import com.example.model.ModelRateConfig
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.screens.studioFieldColors
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberBorder
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioOnAccent
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiKeysPanelScreen(
    state: AdminUiState,
    onKeysChange: ((AiKeysConfig) -> AiKeysConfig) -> Unit,
    onSaveKeysNotice: () -> Unit,
    onTestAiSlot: (slotId: String, label: String, value: String, isEndpointUrl: Boolean) -> Unit,
    onUpdateModelRate: (String, (ModelRateConfig) -> ModelRateConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = studioFieldColors()
    val revealed = remember { mutableStateMapOf<String, Boolean>() }
    val keys = state.aiKeysConfig

    fun slotStatus(slotId: String): AiSlotStatus =
        state.aiSlotStatuses[slotId] ?: AiSlotStatus.NOT_CONNECTED

    val coreSecretFields = listOf(
        SecretKeySpec("gemini", "Gemini / AI Router Key", keys.geminiRouterKey) { v -> onKeysChange { it.copy(geminiRouterKey = v) } },
        SecretKeySpec("groq", "Groq Whisper Key", keys.groqWhisperKey) { v -> onKeysChange { it.copy(groqWhisperKey = v) } },
        SecretKeySpec("sarvam_tts", "Sarvam TTS Key", keys.sarvamTtsKey) { v -> onKeysChange { it.copy(sarvamTtsKey = v) } }
    )

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("ai_keys_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Security Banner + Core Keys
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Core AI Provider Keys",
                    subtitle = "Session-only inputs — never hardcoded in source",
                    trailing = {
                        StatusPill(
                            text = if (keys.hasAnyKey) "SET" else "NOT SET",
                            tone = if (keys.hasAnyKey) PillTone.SUCCESS else PillTone.NEUTRAL
                        )
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioAmberSoft,
                    border = BorderStroke(1.dp, StudioAmberBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Sent securely to Backend Worker secrets in LIVE mode — never stored in Customer APK",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = StudioInk
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    coreSecretFields.forEach { field ->
                        val isVisible = revealed[field.id] == true
                        val status = slotStatus(field.id)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MaskedSecretField(
                                value = field.value,
                                onValueChange = field.onChange,
                                label = field.label,
                                placeholder = "Paste key (Worker secret)",
                                isVisible = isVisible,
                                onToggleVisible = { revealed[field.id] = !isVisible },
                                leadingIcon = Icons.Filled.Key,
                                inputTestTag = "ai_key_input_${field.id}",
                                eyeTestTag = "ai_key_eye_${field.id}"
                            )
                            SlotTestActionRow(
                                slotId = field.id,
                                status = status,
                                onTestClick = { onTestAiSlot(field.id, field.label, field.value, false) }
                            )
                        }
                    }
                }
            }
        }

        // 1. Translation API: Sarvam Translate
        item {
            val status = slotStatus("sarvam_translate")
            val isVisible = revealed["sarvam_translate"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Translation API",
                    subtitle = "Sarvam Translate · Multilingual scripts & captions",
                    trailing = {
                        StatusPill(text = status.label, tone = status.toPillTone())
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.sarvamTranslateKey,
                    onValueChange = { v -> onKeysChange { it.copy(sarvamTranslateKey = v) } },
                    label = "Sarvam Translate API Key",
                    placeholder = "Paste Sarvam Translate secret",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["sarvam_translate"] = !isVisible },
                    leadingIcon = Icons.Filled.Translate,
                    inputTestTag = "ai_key_input_sarvam_translate",
                    eyeTestTag = "ai_key_eye_sarvam_translate"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.translateRatePer1kCharsInr,
                    onValueChange = { v ->
                        val clean = filterDecimal(v)
                        onKeysChange { it.copy(translateRatePer1kCharsInr = clean) }
                    },
                    label = { Text("Default Rate (₹ / 1,000 chars)") },
                    supportingText = { Text("Editable — used in 30s / 60s / 90s cost presets", color = StudioInkMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_sarvam_translate")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow(
                    slotId = "sarvam_translate",
                    status = status,
                    onTestClick = { onTestAiSlot("sarvam_translate", "Sarvam Translate", keys.sarvamTranslateKey, false) }
                )
            }
        }

        // 2. Background Removal API (NO closed remove.bg)
        item {
            val status = slotStatus("bg_remove")
            val isVisible = revealed["bg_remove"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Background Removal API",
                    subtitle = "Provider selector · Active cutout APIs only",
                    trailing = {
                        StatusPill(text = status.label, tone = status.toPillTone())
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Provider", style = MaterialTheme.typography.labelMedium, color = StudioInkMuted)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BgRemoveProvider.entries.forEach { provider ->
                        val selected = keys.bgRemoveProvider == provider
                        FilterChip(
                            selected = selected,
                            onClick = { onKeysChange { it.copy(bgRemoveProvider = provider) } },
                            label = {
                                Text(
                                    text = provider.displayName,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioAccentSoft,
                                selectedLabelColor = StudioAccent,
                                containerColor = StudioSurface,
                                labelColor = StudioInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = StudioBorder,
                                selectedBorderColor = StudioAccent
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bg_remove_provider_${provider.slug}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.bgRemoveKey,
                    onValueChange = { v -> onKeysChange { it.copy(bgRemoveKey = v) } },
                    label = "${keys.bgRemoveProvider.displayName} API Key",
                    placeholder = "Paste cutout API secret",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["bg_remove"] = !isVisible },
                    leadingIcon = Icons.Filled.AutoFixHigh,
                    inputTestTag = "ai_key_input_bg_remove",
                    eyeTestTag = "ai_key_eye_bg_remove"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.bgRemoveRatePerImageInr,
                    onValueChange = { v ->
                        val clean = filterDecimal(v)
                        onKeysChange { it.copy(bgRemoveRatePerImageInr = clean) }
                    },
                    label = { Text("Default Rate (₹ / image)") },
                    supportingText = { Text("Editable — multiplies by cutout count per reel", color = StudioInkMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_bg_remove")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow(
                    slotId = "bg_remove",
                    status = status,
                    onTestClick = {
                        onTestAiSlot(
                            "bg_remove",
                            "${keys.bgRemoveProvider.displayName} BG-Remove",
                            keys.bgRemoveKey,
                            false
                        )
                    }
                )
            }
        }

        // 3. Template Video Renderer (Remotion Lambda / FFmpeg Worker Endpoint)
        item {
            val status = slotStatus("video_renderer")
            StudioCard {
                StudioSectionHeader(
                    title = "Template Video Renderer",
                    subtitle = "Remotion Lambda / FFmpeg Worker Endpoint",
                    trailing = {
                        StatusPill(text = status.label, tone = status.toPillTone())
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.rendererEndpoint,
                    onValueChange = { v -> onKeysChange { it.copy(rendererEndpoint = v) } },
                    label = { Text("Worker Render Endpoint URL") },
                    placeholder = { Text("https://render-worker.example.com/render") },
                    leadingIcon = { Icon(Icons.Filled.VideoSettings, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("ai_key_input_renderer_endpoint")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.renderRatePer60sInr,
                    onValueChange = { v ->
                        val clean = filterDecimal(v)
                        onKeysChange { it.copy(renderRatePer60sInr = clean) }
                    },
                    label = { Text("Render Rate (₹ / 60s render)") },
                    supportingText = { Text("Scales linearly for 30s, 60s, and 90s templates", color = StudioInkMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_video_renderer")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow(
                    slotId = "video_renderer",
                    status = status,
                    onTestClick = {
                        onTestAiSlot(
                            "video_renderer",
                            "Video Renderer Worker",
                            keys.rendererEndpoint,
                            true
                        )
                    }
                )
            }
        }

        // 4. Optional 3-5s AI Video (Hero Clip): Wan / Kling / Veo
        item {
            val status = slotStatus("hero_video")
            val isVisible = revealed["hero_video"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Optional 3–5s AI Video (Hero Clip)",
                    subtitle = keys.heroVideoProviderLabel,
                    trailing = {
                        StatusPill(text = status.label, tone = status.toPillTone())
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.optionalI2vKey,
                    onValueChange = { v -> onKeysChange { it.copy(optionalI2vKey = v) } },
                    label = "Wan / Kling / Veo API Key",
                    placeholder = "Paste optional hero clip key",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["hero_video"] = !isVisible },
                    leadingIcon = Icons.Filled.Movie,
                    inputTestTag = "ai_key_input_hero_video",
                    eyeTestTag = "ai_key_eye_hero_video"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.heroVideoRatePerSecInr,
                    onValueChange = { v ->
                        val clean = filterDecimal(v)
                        onKeysChange { it.copy(heroVideoRatePerSecInr = clean) }
                    },
                    label = { Text("Hero Clip Rate (₹ / second)") },
                    supportingText = { Text("Applied when 3s, 4s, or 5s AI intro clip is enabled", color = StudioInkMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_hero_video")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow(
                    slotId = "hero_video",
                    status = status,
                    onTestClick = { onTestAiSlot("hero_video", "Hero AI Video (${keys.heroVideoProviderLabel})", keys.optionalI2vKey, false) }
                )
            }
        }

        // Session Hold Action
        item {
            PrimaryStudioButton(
                text = "Verify & Hold All Keys in Session",
                onClick = onSaveKeysNotice,
                leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null, tint = StudioOnAccent, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.fillMaxWidth().testTag("save_ai_keys_button")
            )
        }

        // Editable Per-Model Rate Table
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Per-Model Token & Video Rates",
                    subtitle = "Automatically feeds Pricing & Token Calculator"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioSubtle)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Baseline 15s reel est. cost", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                    Text(
                        text = String.format(Locale.US, "₹%.2f", state.estimatedUnitCostFromRates),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = StudioMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = StudioAccent
                    )
                }
            }
        }

        items(state.modelRates, key = { it.id }) { rate ->
            StudioCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(rate.displayName, style = MaterialTheme.typography.titleSmall, color = StudioInk)
                    StatusPill(text = rate.modeLabel, tone = PillTone.NEUTRAL)
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (rate.modeLabel.contains("TOKEN")) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rate.inputRatePer1MInr,
                            onValueChange = { v ->
                                val clean = filterDecimal(v)
                                onUpdateModelRate(rate.id) { it.copy(inputRatePer1MInr = clean) }
                            },
                            label = { Text("Input ₹ / 1M") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                            colors = colors,
                            modifier = Modifier.weight(1f).testTag("rate_in_${rate.id}")
                        )
                        OutlinedTextField(
                            value = rate.outputRatePer1MInr,
                            onValueChange = { v ->
                                val clean = filterDecimal(v)
                                onUpdateModelRate(rate.id) { it.copy(outputRatePer1MInr = clean) }
                            },
                            label = { Text("Output ₹ / 1M") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                            colors = colors,
                            modifier = Modifier.weight(1f).testTag("rate_out_${rate.id}")
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = rate.perSecondRateInr,
                        onValueChange = { v ->
                            val clean = filterDecimal(v)
                            onUpdateModelRate(rate.id) { it.copy(perSecondRateInr = clean) }
                        },
                        label = { Text("Rate ₹ / sec") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().testTag("rate_sec_${rate.id}")
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MaskedSecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    isVisible: Boolean,
    onToggleVisible: () -> Unit,
    leadingIcon: ImageVector,
    inputTestTag: String,
    eyeTestTag: String
) {
    val colors = studioFieldColors()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(16.dp)) },
        trailingIcon = {
            IconButton(
                onClick = onToggleVisible,
                modifier = Modifier.testTag(eyeTestTag)
            ) {
                Icon(
                    if (isVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (isVisible) "Mask key" else "Reveal key",
                    tint = StudioInkMuted
                )
            }
        },
        singleLine = true,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
        colors = colors,
        modifier = Modifier.fillMaxWidth().testTag(inputTestTag)
    )
}

@Composable
private fun SlotTestActionRow(
    slotId: String,
    status: AiSlotStatus,
    onTestClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StatusPill(
            text = status.label,
            tone = status.toPillTone(),
            modifier = Modifier.testTag("ai_slot_status_$slotId")
        )
        SecondaryStudioButton(
            text = if (status == AiSlotStatus.CHECKING) "Testing…" else "Test API",
            enabled = status != AiSlotStatus.CHECKING,
            onClick = onTestClick,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = StudioInk,
                    modifier = Modifier.size(16.dp)
                )
            },
            modifier = Modifier.testTag("ai_slot_test_$slotId")
        )
    }
}

private fun AiSlotStatus.toPillTone(): PillTone = when (this) {
    AiSlotStatus.READY -> PillTone.SUCCESS
    AiSlotStatus.CHECKING -> PillTone.AMBER
    AiSlotStatus.NOT_CONNECTED -> PillTone.NEUTRAL
}

private fun filterDecimal(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val dotIdx = filtered.indexOf('.')
    return if (dotIdx >= 0) {
        filtered.substring(0, dotIdx + 1) + filtered.substring(dotIdx + 1).replace(".", "")
    } else filtered
}

private data class SecretKeySpec(
    val id: String,
    val label: String,
    val value: String,
    val onChange: (String) -> Unit
)
