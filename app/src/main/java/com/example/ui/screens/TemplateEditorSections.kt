package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ALL_ASPECT_RATIOS
import com.example.model.ALL_FPS_OPTIONS
import com.example.model.AiKeysConfig
import com.example.model.DurationCostBreakdown
import com.example.model.ModelRateConfig
import com.example.model.ReelTemplate
import com.example.model.SlotType
import com.example.model.TemplateAssetState
import com.example.model.TemplateSeoMetadata
import com.example.model.TemplateSlot
import com.example.model.TemplateVersionSnapshot
import com.example.model.TemplateWorkflowStatus
import com.example.model.computeDurationCostBreakdown
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import java.util.Locale

import com.example.ui.theme.StudioCodeBg
import com.example.ui.theme.StudioCodeInk
import com.example.ui.theme.StudioCodeMuted

@Composable
fun studioFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = StudioAccent,
    unfocusedBorderColor = StudioBorder,
    focusedContainerColor = StudioSurface,
    unfocusedContainerColor = StudioSurface,
    focusedTextColor = StudioInk,
    unfocusedTextColor = StudioInk,
    focusedLabelColor = StudioAccent,
    unfocusedLabelColor = StudioInkMuted,
    focusedPlaceholderColor = StudioInkMuted,
    unfocusedPlaceholderColor = StudioInkMuted,
    cursorColor = StudioAccent
)

@Composable
fun AssetUploadCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    asset: TemplateAssetState,
    remainingQuotaMb: Double,
    testTagPrefix: String,
    onPickFile: () -> Unit
) {
    StudioCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (asset.isUploaded) StudioAccentSoft else StudioSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (asset.isUploaded) Icons.Filled.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (asset.isUploaded) StudioSuccess else StudioInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = StudioInk)
                Text(
                    text = if (asset.fileName.isNotBlank()) {
                        "${asset.fileName} (${String.format(Locale.US, "%.2f", asset.sizeMb)} MB)"
                    } else subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (asset.errorMessage != null) StudioDanger else StudioInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SecondaryStudioButton(
                text = if (asset.isUploaded) "Replace" else "Pick",
                onClick = onPickFile,
                enabled = !asset.isUploading,
                leadingIcon = {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("${testTagPrefix}_pick_button")
            )
        }

        if (asset.isUploading || asset.isUploaded) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { asset.progress.coerceIn(0f, 1f) },
                color = if (asset.isUploaded) StudioSuccess else StudioAccent,
                trackColor = StudioSubtle,
                strokeCap = StrokeCap.Round,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (asset.isUploading) "Preparing presigned URL…" else "Presign URL ready",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                    color = if (asset.isUploaded) StudioSuccess else StudioAccent
                )
                Text(
                    text = "${String.format(Locale.US, "%.0f", remainingQuotaMb)} MB free",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                    color = StudioInkMuted
                )
            }
        }

        if (asset.errorMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = asset.errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = StudioDanger
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PricingAndSpecsSection(
    draft: ReelTemplate,
    modelRates: List<ModelRateConfig>,
    aiKeysConfig: AiKeysConfig,
    mrpText: String,
    priceText: String,
    apiCostText: String,
    durationText: String,
    bpmText: String,
    onMrpChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onApiCostChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
    onBpmChange: (String) -> Unit,
    onFpsSelect: (Int) -> Unit,
    onToggleAspectRatio: (String) -> Unit,
    onToggleWhatsappBadge: (Boolean) -> Unit
) {
    val colors = studioFieldColors()
    var includeTranslate by remember { mutableStateOf(false) }
    var bgRemoveCount by remember { mutableIntStateOf(0) }
    var heroClipSec by remember { mutableIntStateOf(0) }

    val selectedDuration = durationText.toIntOrNull()?.coerceAtLeast(1) ?: draft.durationSec
    val breakdownSelected = remember(selectedDuration, modelRates, aiKeysConfig, includeTranslate, bgRemoveCount, heroClipSec) {
        computeDurationCostBreakdown(
            durationSec = selectedDuration,
            modelRates = modelRates,
            aiKeys = aiKeysConfig,
            includeTranslate = includeTranslate,
            bgRemoveImages = bgRemoveCount,
            heroClipSec = heroClipSec
        )
    }
    val breakdown60 = remember(modelRates, aiKeysConfig, includeTranslate, bgRemoveCount, heroClipSec) {
        computeDurationCostBreakdown(
            durationSec = 60,
            modelRates = modelRates,
            aiKeys = aiKeysConfig,
            includeTranslate = includeTranslate,
            bgRemoveImages = bgRemoveCount,
            heroClipSec = heroClipSec
        )
    }
    val breakdown90 = remember(modelRates, aiKeysConfig, includeTranslate, bgRemoveCount, heroClipSec) {
        computeDurationCostBreakdown(
            durationSec = 90,
            modelRates = modelRates,
            aiKeys = aiKeysConfig,
            includeTranslate = includeTranslate,
            bgRemoveImages = bgRemoveCount,
            heroClipSec = heroClipSec
        )
    }

    StudioCard {
        StudioSectionHeader(
            title = "Dynamic Pricing & MRP",
            subtitle = "Auto-computes Discount %, Play Store fee & Net Profit",
            trailing = {
                StatusPill(
                    text = if (draft.netProfitInr >= 0) "PROFIT +₹${String.format(Locale.US, "%.2f", draft.netProfitInr)}"
                    else "LOSS -₹${String.format(Locale.US, "%.2f", -draft.netProfitInr)}",
                    tone = if (draft.netProfitInr >= 0) PillTone.SUCCESS else PillTone.DANGER
                )
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = mrpText,
                onValueChange = { onMrpChange(it.filter(Char::isDigit)) },
                label = { Text("MRP (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                modifier = Modifier.weight(1f).testTag("template_mrp_input")
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { onPriceChange(it.filter(Char::isDigit)) },
                label = { Text("Sell (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                modifier = Modifier.weight(1f).testTag("template_sell_price_input")
            )
            OutlinedTextField(
                value = apiCostText,
                onValueChange = { v ->
                    val clean = v.filter { it.isDigit() || it == '.' }
                    if (clean.count { it == '.' } <= 1) onApiCostChange(clean)
                },
                label = { Text("API ₹") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = colors,
                modifier = Modifier.weight(1f).testTag("template_api_cost_input")
            )
        }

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
            Column {
                Text("Web / UPI Display", style = MaterialTheme.typography.labelSmall, color = StudioInkMuted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (draft.discountPercent > 0) {
                        Text(
                            text = "₹${draft.mrpInr}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = StudioMono,
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = StudioInkMuted
                        )
                    }
                    Text(
                        text = draft.formattedPrice,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                        color = StudioInk
                    )
                    if (draft.discountPercent > 0) {
                        StatusPill(text = "${draft.discountPercent}% OFF", tone = PillTone.ACCENT)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Play Store (+15%+18%)", style = MaterialTheme.typography.labelSmall, color = StudioInkMuted)
                Text(
                    text = if (draft.priceInr <= 0) "FREE" else "₹${String.format(Locale.US, "%.2f", draft.playStorePriceInr)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                    color = StudioAccent
                )
            }
        }

        // Duration-Based Cost Presets & Comparison
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = StudioBorder)
        Spacer(modifier = Modifier.height(12.dp))

        Text("Duration-Based Cost Presets", style = MaterialTheme.typography.titleSmall, color = StudioInk)
        Text(
            text = "LLM + TTS + optional Translate + BG-Remove + Render + Hero AI clip",
            style = MaterialTheme.typography.bodySmall,
            color = StudioInkMuted
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30 to "30s", 60 to "60s (1 min)", 90 to "90s (1.5 min)").forEach { (sec, label) ->
                val active = selectedDuration == sec
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) StudioAccentSoft else StudioSurface,
                    border = BorderStroke(1.dp, if (active) StudioAccent else StudioBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onDurationChange(sec.toString())
                            val calc = computeDurationCostBreakdown(
                                durationSec = sec,
                                modelRates = modelRates,
                                aiKeys = aiKeysConfig,
                                includeTranslate = includeTranslate,
                                bgRemoveImages = bgRemoveCount,
                                heroClipSec = heroClipSec
                            )
                            onApiCostChange(String.format(Locale.US, "%.2f", calc.actualCostInr))
                        }
                        .testTag("duration_preset_${sec}s")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) StudioAccent else StudioInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Calculator modifiers: Translate, BG-Remove count, Hero AI Clip seconds
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = includeTranslate,
                onClick = {
                    val next = !includeTranslate
                    includeTranslate = next
                    val calc = computeDurationCostBreakdown(selectedDuration, modelRates, aiKeysConfig, next, bgRemoveCount, heroClipSec)
                    onApiCostChange(String.format(Locale.US, "%.2f", calc.actualCostInr))
                },
                label = { Text("Sarvam Translate", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = StudioAccentSoft,
                    selectedLabelColor = StudioAccent,
                    containerColor = StudioSurface,
                    labelColor = StudioInk
                ),
                border = FilterChipDefaults.filterChipBorder(true, includeTranslate, borderColor = StudioBorder, selectedBorderColor = StudioAccent),
                modifier = Modifier.heightIn(min = 48.dp).testTag("calc_toggle_translate")
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StudioSubtle,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "BG-Remove",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioInkMuted,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    IconButton(
                        onClick = {
                            if (bgRemoveCount > 0) {
                                val next = bgRemoveCount - 1
                                bgRemoveCount = next
                                val calc = computeDurationCostBreakdown(selectedDuration, modelRates, aiKeysConfig, includeTranslate, next, heroClipSec)
                                onApiCostChange(String.format(Locale.US, "%.2f", calc.actualCostInr))
                            }
                        },
                        modifier = Modifier.testTag("calc_bg_minus")
                    ) {
                        Text("−", style = MaterialTheme.typography.titleMedium, color = StudioInk)
                    }
                    Text(
                        text = "$bgRemoveCount",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                        color = StudioInk
                    )
                    IconButton(
                        onClick = {
                            val next = (bgRemoveCount + 1).coerceAtMost(20)
                            bgRemoveCount = next
                            val calc = computeDurationCostBreakdown(selectedDuration, modelRates, aiKeysConfig, includeTranslate, next, heroClipSec)
                            onApiCostChange(String.format(Locale.US, "%.2f", calc.actualCostInr))
                        },
                        modifier = Modifier.testTag("calc_bg_plus")
                    ) {
                        Text("+", style = MaterialTheme.typography.titleMedium, color = StudioInk)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text("Optional Hero AI Video Clip (seconds)", style = MaterialTheme.typography.labelSmall, color = StudioInkMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 3, 4, 5).forEach { sec ->
                val selected = heroClipSec == sec
                FilterChip(
                    selected = selected,
                    onClick = {
                        heroClipSec = sec
                        val calc = computeDurationCostBreakdown(selectedDuration, modelRates, aiKeysConfig, includeTranslate, bgRemoveCount, sec)
                        onApiCostChange(String.format(Locale.US, "%.2f", calc.actualCostInr))
                    },
                    label = { Text(if (sec == 0) "Off" else "${sec}s", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioInk,
                        selectedLabelColor = StudioSurface,
                        containerColor = StudioSurface,
                        labelColor = StudioInk
                    ),
                    border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = StudioBorder, selectedBorderColor = StudioInk),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("calc_hero_${sec}s")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        SecondaryStudioButton(
            text = "Apply ${selectedDuration}s Cost (₹${String.format(Locale.US, "%.2f", breakdownSelected.actualCostInr)})",
            onClick = { onApiCostChange(String.format(Locale.US, "%.2f", breakdownSelected.actualCostInr)) },
            modifier = Modifier.fillMaxWidth().testTag("apply_calculated_cost_button")
        )

        Spacer(modifier = Modifier.height(10.dp))
        // Side-by-side comparison cards: 60s (1 min) vs 90s (1.5 min)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DurationComparisonCard(
                title = "60s (1 min)",
                breakdown = breakdown60,
                isHighlighted = selectedDuration == 60,
                modifier = Modifier.weight(1f).testTag("comparison_card_60s")
            )
            DurationComparisonCard(
                title = "90s (1.5 min)",
                breakdown = breakdown90,
                isHighlighted = selectedDuration == 90,
                modifier = Modifier.weight(1f).testTag("comparison_card_90s")
            )
        }

        // WhatsApp Number & Price Badge Overlay Checkbox
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = StudioSubtle,
            border = BorderStroke(1.dp, if (draft.includeWhatsappPriceBadge) StudioAccent.copy(alpha = 0.45f) else StudioBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggleWhatsappBadge(!draft.includeWhatsappPriceBadge) }
                .testTag("whatsapp_price_badge_row")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(
                    checked = draft.includeWhatsappPriceBadge,
                    onCheckedChange = onToggleWhatsappBadge,
                    colors = CheckboxDefaults.colors(
                        checkedColor = StudioAccent,
                        uncheckedColor = StudioInkMuted,
                        checkmarkColor = StudioSurface
                    ),
                    modifier = Modifier.testTag("whatsapp_price_badge_checkbox")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include WhatsApp Number & Price Badge Overlay",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StudioInk
                    )
                    Text(
                        text = "Synced into blueprint JSON (include_whatsapp_price_badge)",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioInkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = StudioBorder)
        Spacer(modifier = Modifier.height(12.dp))

        Text("Video Spec & Required Inputs", style = MaterialTheme.typography.titleSmall, color = StudioInk)
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = durationText,
                onValueChange = { onDurationChange(it.filter(Char::isDigit)) },
                label = { Text("Duration (s)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = bpmText,
                onValueChange = { onBpmChange(it.filter(Char::isDigit)) },
                label = { Text("BPM") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = colors,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("FPS", style = MaterialTheme.typography.labelMedium, color = StudioInkMuted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ALL_FPS_OPTIONS.forEach { fps ->
                val selected = draft.fps == fps
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) StudioInk else StudioSurface,
                    border = BorderStroke(1.dp, if (selected) StudioInk else StudioBorder),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { onFpsSelect(fps) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Text(
                            text = "${fps} fps",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = StudioMono),
                            color = if (selected) StudioSurface else StudioInk
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Aspect Ratios", style = MaterialTheme.typography.labelMedium, color = StudioInkMuted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ALL_ASPECT_RATIOS.forEach { ratio ->
                val selected = ratio in draft.aspectRatios
                FilterChip(
                    selected = selected,
                    onClick = { onToggleAspectRatio(ratio) },
                    label = { Text(ratio, style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioAccentSoft,
                        selectedLabelColor = StudioAccent,
                        containerColor = StudioSurface,
                        labelColor = StudioInk
                    ),
                    border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = StudioBorder, selectedBorderColor = StudioAccent),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Required User Inputs:", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
            StatusPill(text = draft.requiredInputsSummary, tone = PillTone.NEUTRAL)
        }
    }
}

@Composable
private fun DurationComparisonCard(
    title: String,
    breakdown: DurationCostBreakdown,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isHighlighted) StudioAccentSoft else StudioSubtle,
        border = BorderStroke(1.dp, if (isHighlighted) StudioAccent else StudioBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isHighlighted) StudioAccent else StudioInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(color = StudioBorder)
            ComparisonMetricRow("Actual Cost", breakdown.actualCostInr, StudioInk)
            ComparisonMetricRow("Safety Buffer (×2)", breakdown.safetyBufferInr, StudioInk)
            ComparisonMetricRow("Web/UPI (+GST)", breakdown.recommendedWebUpiPriceInr, StudioSuccess)
            ComparisonMetricRow("Play (+15% +GST)", breakdown.recommendedPlayStorePriceInr, StudioAccent)
        }
    }
}

@Composable
private fun ComparisonMetricRow(
    label: String,
    valueInr: Double,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = StudioInkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = String.format(Locale.US, "₹%.2f", valueInr),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = StudioMono,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
fun TimelineSlotBuilderSection(
    slots: List<TemplateSlot>,
    onAddSlot: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onUpdateSlot: (Int, TemplateSlot) -> Unit
) {
    val colors = studioFieldColors()
    StudioCard {
        StudioSectionHeader(
            title = "Visual Slot Timeline Builder",
            subtitle = "Auto-syncs into Template JSON Blueprint",
            trailing = {
                SecondaryStudioButton(
                    text = "Add Slot",
                    onClick = onAddSlot,
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("add_timeline_slot_button")
                )
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (slots.isEmpty()) {
            Text(
                text = "No slots defined yet. Tap Add Slot to map your timeline.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioInkMuted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slots.forEachIndexed { idx, slot ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSubtle)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = "SLOT #${idx + 1}", tone = PillTone.ACCENT)
                                StatusPill(
                                    text = "${formatSec(slot.startSec)}–${formatSec(slot.endSec)}s",
                                    tone = PillTone.NEUTRAL
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMoveUp(idx) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move slot up", tint = if (idx > 0) StudioInk else StudioInkMuted, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveDown(idx) },
                                    enabled = idx < slots.lastIndex
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move slot down", tint = if (idx < slots.lastIndex) StudioInk else StudioInkMuted, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDelete(idx) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete slot", tint = StudioDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Slot type selector
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SlotType.entries.forEach { st ->
                                val selected = slot.type == st
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateSlot(idx, slot.copy(type = st)) },
                                    label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StudioInk,
                                        selectedLabelColor = StudioSurface,
                                        containerColor = StudioSurface,
                                        labelColor = StudioInk
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = StudioBorder, selectedBorderColor = StudioInk),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = formatSec(slot.startSec),
                                onValueChange = { v ->
                                    val parsed = v.toDoubleOrNull() ?: slot.startSec
                                    onUpdateSlot(idx, slot.copy(startSec = parsed.coerceAtLeast(0.0)))
                                },
                                label = { Text("Start (s)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = colors,
                                modifier = Modifier.weight(0.9f)
                            )
                            OutlinedTextField(
                                value = formatSec(slot.endSec),
                                onValueChange = { v ->
                                    val parsed = v.toDoubleOrNull() ?: slot.endSec
                                    onUpdateSlot(idx, slot.copy(endSec = parsed.coerceAtLeast(slot.startSec + 0.5)))
                                },
                                label = { Text("End (s)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = colors,
                                modifier = Modifier.weight(0.9f)
                            )
                            OutlinedTextField(
                                value = slot.hintLabel,
                                onValueChange = { onUpdateSlot(idx, slot.copy(hintLabel = it)) },
                                label = { Text("Hint Label") },
                                singleLine = true,
                                colors = colors,
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeoAndPreviewSection(
    draft: ReelTemplate,
    seo: TemplateSeoMetadata,
    audioKeyword: String,
    igReelUrl: String,
    onSeoChange: (TemplateSeoMetadata) -> Unit,
    onAudioKeywordChange: (String) -> Unit,
    onIgReelUrlChange: (String) -> Unit,
    context: Context,
    onCopiedToast: (String) -> Unit
) {
    val colors = studioFieldColors()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Customer Card & Search Preview
        StudioCard(borderColor = StudioAccent.copy(alpha = 0.45f)) {
            StudioSectionHeader(
                title = "Customer Card & Search Preview",
                subtitle = "How this template appears inside ReelCraft Android",
                trailing = {
                    StatusPill(
                        text = if (seo.hasCompleteSeo) "SEO OK" else "NEEDS SEO",
                        tone = if (seo.hasCompleteSeo) PillTone.SUCCESS else PillTone.AMBER
                    )
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioSubtle)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(text = draft.category.displayName.uppercase(), tone = PillTone.ACCENT)
                        StatusPill(text = "${draft.durationSec}s · ${draft.fps}fps", tone = PillTone.NEUTRAL)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (draft.discountPercent > 0) {
                            Text(
                                text = "₹${draft.mrpInr}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = StudioMono,
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = StudioInkMuted
                            )
                        }
                        Text(
                            text = draft.formattedPrice,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                            color = StudioInk
                        )
                    }
                }
                Text(
                    text = seo.seoTitle.ifBlank { draft.title.ifBlank { "Untitled Template" } },
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = seo.metaDescription.ifBlank { "Add a concise description so creators understand this reel pack." },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (seo.keywordList.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        seo.keywordList.take(5).forEach { tag ->
                            StatusPill(text = "#$tag", tone = PillTone.NEUTRAL)
                        }
                    }
                }
            }
        }

        // Editable SEO Fields
        StudioCard {
            OutlinedTextField(
                value = seo.seoTitle,
                onValueChange = { onSeoChange(seo.copy(seoTitle = it)) },
                label = { Text("SEO Title") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth().testTag("seo_title_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = seo.metaDescription,
                onValueChange = { onSeoChange(seo.copy(metaDescription = it)) },
                label = { Text("Meta / Caption Description") },
                minLines = 2,
                maxLines = 4,
                colors = colors,
                modifier = Modifier.fillMaxWidth().testTag("seo_description_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = seo.searchKeywordsCsv,
                onValueChange = { onSeoChange(seo.copy(searchKeywordsCsv = it)) },
                label = { Text("Search Keywords (comma-separated)") },
                placeholder = { Text("diwali, sale promo, business reel") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = seo.instagramHashtags,
                onValueChange = { onSeoChange(seo.copy(instagramHashtags = it)) },
                label = { Text("Instagram Hashtags") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = audioKeyword,
                onValueChange = onAudioKeywordChange,
                label = { Text("Audio Search Keyword") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = seo.demoReelUrl.ifBlank { igReelUrl },
                onValueChange = {
                    onSeoChange(seo.copy(demoReelUrl = it))
                    onIgReelUrlChange(it)
                },
                label = { Text("IG / YT Demo Reel URL") },
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            PrimaryStudioButton(
                text = "Copy Full Caption + Hashtags",
                onClick = {
                    val caption = seo.fullCaptionText().ifBlank { draft.title }
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("template_caption", caption))
                    onCopiedToast("Full caption & hashtags copied.")
                },
                containerColor = StudioInk,
                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.fillMaxWidth().testTag("copy_seo_caption_button")
            )
        }
    }
}

@Composable
fun VersioningAndJsonSection(
    draft: ReelTemplate,
    workflowStatus: TemplateWorkflowStatus,
    jsonPreview: String,
    context: Context,
    onSelectWorkflowStatus: (TemplateWorkflowStatus) -> Unit,
    onPublish: () -> Unit,
    onRollback: (TemplateVersionSnapshot) -> Unit,
    onCopiedToast: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Workflow Status & Publish / Rollback Card
        StudioCard {
            StudioSectionHeader(
                title = "Workflow & Versioning",
                subtitle = "Current: ${draft.versionTag} · ${workflowStatus.label}",
                trailing = {
                    StatusPill(text = draft.versionTag, tone = PillTone.ACCENT)
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TemplateWorkflowStatus.entries.forEach { st ->
                    val selected = st == workflowStatus
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) StudioInk else StudioSurface,
                        border = BorderStroke(1.dp, if (selected) StudioInk else StudioBorder),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { onSelectWorkflowStatus(st) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) StudioSurface else StudioInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryStudioButton(
                    text = "Publish Live (${draft.bumpMinorVersion()})",
                    onClick = onPublish,
                    leadingIcon = { Icon(Icons.Filled.Publish, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1.3f).testTag("publish_template_button")
                )
                val prev = draft.versionHistory.firstOrNull()
                SecondaryStudioButton(
                    text = "Rollback",
                    enabled = prev != null,
                    onClick = { if (prev != null) onRollback(prev) },
                    leadingIcon = { Icon(Icons.Filled.Restore, contentDescription = null, tint = if (prev != null) StudioInk else StudioInkMuted, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(0.9f).testTag("rollback_template_button")
                )
            }

            if (draft.versionHistory.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = StudioBorder)
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(16.dp))
                    Text("Version History", style = MaterialTheme.typography.labelLarge, color = StudioInk)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    draft.versionHistory.forEach { snap ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioSubtle)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(snap.versionTag, style = MaterialTheme.typography.labelMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold), color = StudioInk)
                                    Text("₹${snap.priceInr} · ${snap.slotsCount} slots · ${snap.savedAtLabel}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono), color = StudioInkMuted)
                                }
                                Text(snap.summary, style = MaterialTheme.typography.bodySmall, color = StudioInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            SecondaryStudioButton(
                                text = "Restore",
                                onClick = { onRollback(snap) }
                            )
                        }
                    }
                }
            }
        }

        // Raw JSON Blueprint Preview
        StudioCard(containerColor = StudioCodeBg, borderColor = StudioBorder, contentPadding = PaddingValues(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SYNCED JSON BLUEPRINT (${draft.versionTag})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono), color = StudioCodeMuted)
                IconButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("template_blueprint", jsonPreview))
                    onCopiedToast("Synced Blueprint JSON copied.")
                }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy JSON blueprint", tint = StudioCodeInk, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = jsonPreview,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono, fontSize = 11.sp, lineHeight = 16.sp),
                color = StudioCodeInk
            )
        }
    }
}

private fun formatSec(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)
