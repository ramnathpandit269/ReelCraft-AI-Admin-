package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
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
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiKeysPanelScreen(
    state: AdminUiState,
    onKeysChange: ((AiKeysConfig) -> AiKeysConfig) -> Unit,
    onSaveVault: () -> Unit,
    onTestAiSlot: (slotId: String, label: String, value: String, isEndpointUrl: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = studioFieldColors()
    val revealed = remember { mutableStateMapOf<String, Boolean>() }
    val keys = state.aiKeysConfig

    fun slotStatus(slotId: String): AiSlotStatus =
        state.aiSlotStatuses[slotId] ?: AiSlotStatus.NOT_CONNECTED

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("ai_keys_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Security Notice + Vault Status
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "AI Keys & Rates Vault",
                    subtitle = if (state.vaultEncrypted) {
                        "AES-GCM encrypted storage (App Lock ON)"
                    } else {
                        "Persistent dual local vault — auto-restores on launch"
                    },
                    trailing = {
                        if (state.vaultSavedAtLabel != null) {
                            StatusPill(
                                text = "Saved at ${state.vaultSavedAtLabel}",
                                tone = PillTone.SUCCESS,
                                showDot = true,
                                modifier = Modifier.testTag("vault_saved_badge")
                            )
                        } else {
                            StatusPill(
                                text = if (keys.hasAnyKey) "UNSAVED" else "NOT SET",
                                tone = if (keys.hasAnyKey) PillTone.AMBER else PillTone.NEUTRAL
                            )
                        }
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
                            text = "One rate input per provider with its exact billing unit. Saved locally in Vault and pushed to Worker secrets in LIVE mode — never bundled in Customer APK.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = StudioInk
                        )
                    }
                }
            }
        }

        // 1. Gemini (₹/1M tokens)
        item {
            val status = slotStatus("gemini")
            val isVisible = revealed["gemini"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Gemini",
                    subtitle = "Script, hooks & AI router",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.geminiRouterKey,
                    onValueChange = { v -> onKeysChange { it.copy(geminiRouterKey = v) } },
                    label = "Gemini API Key",
                    placeholder = "Paste Gemini / router key",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["gemini"] = !isVisible },
                    leadingIcon = Icons.Filled.Key,
                    inputTestTag = "ai_key_input_gemini",
                    eyeTestTag = "ai_key_eye_gemini"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.geminiRatePer1MTokensInr,
                    onValueChange = { v -> onKeysChange { it.copy(geminiRatePer1MTokensInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/1M tokens)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_gemini")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("gemini", status) {
                    onTestAiSlot("gemini", "Gemini", keys.geminiRouterKey, false)
                }
            }
        }

        // 2. Groq Whisper (₹/sec)
        item {
            val status = slotStatus("groq")
            val isVisible = revealed["groq"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Groq Whisper",
                    subtitle = "Speech-to-text captions & timing",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.groqWhisperKey,
                    onValueChange = { v -> onKeysChange { it.copy(groqWhisperKey = v) } },
                    label = "Groq Whisper API Key",
                    placeholder = "Paste Groq key",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["groq"] = !isVisible },
                    leadingIcon = Icons.Filled.Mic,
                    inputTestTag = "ai_key_input_groq",
                    eyeTestTag = "ai_key_eye_groq"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.whisperRatePerSecInr,
                    onValueChange = { v -> onKeysChange { it.copy(whisperRatePerSecInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/sec)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_groq")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("groq", status) {
                    onTestAiSlot("groq", "Groq Whisper", keys.groqWhisperKey, false)
                }
            }
        }

        // 3. Sarvam TTS (₹/1,000 chars)
        item {
            val status = slotStatus("sarvam_tts")
            val isVisible = revealed["sarvam_tts"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Sarvam TTS",
                    subtitle = "Indian language voiceover synthesis",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.sarvamTtsKey,
                    onValueChange = { v -> onKeysChange { it.copy(sarvamTtsKey = v) } },
                    label = "Sarvam TTS API Key",
                    placeholder = "Paste Sarvam TTS key",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["sarvam_tts"] = !isVisible },
                    leadingIcon = Icons.Filled.GraphicEq,
                    inputTestTag = "ai_key_input_sarvam_tts",
                    eyeTestTag = "ai_key_eye_sarvam_tts"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.sarvamTtsRatePer1kCharsInr,
                    onValueChange = { v -> onKeysChange { it.copy(sarvamTtsRatePer1kCharsInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/1,000 chars)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_sarvam_tts")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("sarvam_tts", status) {
                    onTestAiSlot("sarvam_tts", "Sarvam TTS", keys.sarvamTtsKey, false)
                }
            }
        }

        // 4. Sarvam Translate (₹/1,000 chars)
        item {
            val status = slotStatus("sarvam_translate")
            val isVisible = revealed["sarvam_translate"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Sarvam Translate",
                    subtitle = "Multilingual scripts & captions",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.sarvamTranslateKey,
                    onValueChange = { v -> onKeysChange { it.copy(sarvamTranslateKey = v) } },
                    label = "Sarvam Translate Key",
                    placeholder = "Paste Sarvam Translate key",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["sarvam_translate"] = !isVisible },
                    leadingIcon = Icons.Filled.Translate,
                    inputTestTag = "ai_key_input_sarvam_translate",
                    eyeTestTag = "ai_key_eye_sarvam_translate"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.translateRatePer1kCharsInr,
                    onValueChange = { v -> onKeysChange { it.copy(translateRatePer1kCharsInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/1,000 chars)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_sarvam_translate")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("sarvam_translate", status) {
                    onTestAiSlot("sarvam_translate", "Sarvam Translate", keys.sarvamTranslateKey, false)
                }
            }
        }

        // 5. BG Remove (API4AI / Stability AI / SnapEdit, ₹/image)
        item {
            val status = slotStatus("bg_remove")
            val isVisible = revealed["bg_remove"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "BG Remove",
                    subtitle = "Active cutout providers only",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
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
                            label = { Text(provider.displayName, style = MaterialTheme.typography.labelMedium) },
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
                    placeholder = "Paste cutout API key",
                    isVisible = isVisible,
                    onToggleVisible = { revealed["bg_remove"] = !isVisible },
                    leadingIcon = Icons.Filled.AutoFixHigh,
                    inputTestTag = "ai_key_input_bg_remove",
                    eyeTestTag = "ai_key_eye_bg_remove"
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.bgRemoveRatePerImageInr,
                    onValueChange = { v -> onKeysChange { it.copy(bgRemoveRatePerImageInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/image)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_bg_remove")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("bg_remove", status) {
                    onTestAiSlot(
                        "bg_remove",
                        "${keys.bgRemoveProvider.displayName} BG Remove",
                        keys.bgRemoveKey,
                        false
                    )
                }
            }
        }

        // 6. Shotstack / Renderer (₹/60s render)
        item {
            val status = slotStatus("video_renderer")
            StudioCard {
                StudioSectionHeader(
                    title = "Shotstack / Renderer",
                    subtitle = "Cloud template render endpoint",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = keys.rendererEndpoint,
                    onValueChange = { v -> onKeysChange { it.copy(rendererEndpoint = v) } },
                    label = { Text("Renderer Endpoint URL") },
                    placeholder = { Text("https://api.shotstack.io/...") },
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
                    onValueChange = { v -> onKeysChange { it.copy(renderRatePer60sInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/60s render)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_video_renderer")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("video_renderer", status) {
                    onTestAiSlot("video_renderer", "Shotstack / Renderer", keys.rendererEndpoint, true)
                }
            }
        }

        // 7. Hero AI Clip (₹/sec)
        item {
            val status = slotStatus("hero_video")
            val isVisible = revealed["hero_video"] == true
            StudioCard {
                StudioSectionHeader(
                    title = "Hero AI Clip",
                    subtitle = "Optional 3–5s intro · ${keys.heroVideoProviderLabel}",
                    trailing = { StatusPill(text = status.label, tone = status.toPillTone()) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                MaskedSecretField(
                    value = keys.optionalI2vKey,
                    onValueChange = { v -> onKeysChange { it.copy(optionalI2vKey = v) } },
                    label = "Wan / Kling / Veo Key",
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
                    onValueChange = { v -> onKeysChange { it.copy(heroVideoRatePerSecInr = filterDecimal(v)) } },
                    label = { Text("Rate (₹/sec)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("rate_hero_video")
                )
                Spacer(modifier = Modifier.height(8.dp))
                SlotTestActionRow("hero_video", status) {
                    onTestAiSlot("hero_video", "Hero AI Clip", keys.optionalI2vKey, false)
                }
            }
        }

        // Real Persistent Save Vault Action
        item {
            PrimaryStudioButton(
                text = "Save Vault",
                onClick = onSaveVault,
                leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null, tint = StudioOnAccent, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.fillMaxWidth().testTag("save_vault_button")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Saves Supabase, AI Keys & Rates, and Payments to both local stores (AES-GCM encrypted when App Lock is ON).",
                style = MaterialTheme.typography.labelSmall,
                color = StudioInkMuted
            )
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
            IconButton(onClick = onToggleVisible, modifier = Modifier.testTag(eyeTestTag)) {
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
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp))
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
