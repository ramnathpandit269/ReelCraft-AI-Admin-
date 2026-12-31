package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.ALL_VIDEO_LANGUAGES
import com.example.model.AiKeysConfig
import com.example.model.ModelRateConfig
import com.example.model.R2WorkerConfig
import com.example.model.ReelTemplate
import com.example.model.SlotType
import com.example.model.TemplateAssetState
import com.example.model.TemplateCategory
import com.example.model.TemplateSlot
import com.example.model.TemplateVersionSnapshot
import com.example.services.AdminApi
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberBorder
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSurface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch

private enum class EditorSection(val label: String) {
    STUDIO("Studio & Files"),
    PRICING_TIMELINE("Pricing & Slots"),
    SEO("SEO & Preview"),
    VERSIONS_JSON("Versions & JSON")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateEditorSheet(
    initialTemplate: ReelTemplate,
    isExisting: Boolean,
    r2Config: R2WorkerConfig,
    modelRates: List<ModelRateConfig>,
    aiKeysConfig: AiKeysConfig,
    remainingQuotaMb: Double,
    onDismiss: () -> Unit,
    onSave: (ReelTemplate) -> Unit,
    onPublish: (ReelTemplate) -> Unit,
    onRollback: (String, TemplateVersionSnapshot) -> Unit,
    onOpenR2Settings: () -> Unit,
    onCopiedToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var section by remember { mutableStateOf(EditorSection.STUDIO) }

    var title by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.title) }
    var category by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.category) }
    var mrpText by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.mrpInr.toString()) }
    var priceText by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.priceInr.toString()) }
    var apiCostText by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.estimatedApiCostInr.toString()) }
    var durationText by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.durationSec.toString()) }
    var bpmText by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.bpm.toString()) }
    var fps by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.fps) }
    var aspectRatios by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.aspectRatios.toSet()) }
    var audioKeyword by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.audioSearchKeyword) }
    var igReelUrl by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.igReelUrl) }
    var r2UploadUrl by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.r2UploadUrl) }
    var languages by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.videoLanguages.toSet()) }
    var workflowStatus by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.workflowStatus) }
    var timelineSlots by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.timelineSlots) }
    var seo by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.seo) }
    var includeWhatsappBadge by remember(initialTemplate.id, initialTemplate.versionTag) { mutableStateOf(initialTemplate.includeWhatsappPriceBadge) }

    var previewAsset by remember(initialTemplate.id) { mutableStateOf(initialTemplate.previewVideoAsset) }
    var posterAsset by remember(initialTemplate.id) { mutableStateOf(initialTemplate.posterAsset) }
    var audioAsset by remember(initialTemplate.id) { mutableStateOf(initialTemplate.audioPackAsset) }

    fun handlePickedFile(
        uri: Uri,
        kind: String,
        setAsset: (TemplateAssetState) -> Unit
    ) {
        val (name, sizeMb) = readFileMeta(context, uri)
        if (!r2Config.isConfigured) {
            setAsset(
                TemplateAssetState(
                    kind = kind,
                    fileName = name,
                    sizeMb = sizeMb,
                    errorMessage = "Connect Cloudflare R2 in Settings to upload."
                )
            )
            onCopiedToast("Connect Cloudflare R2 to upload.")
            return
        }
        if (sizeMb > remainingQuotaMb) {
            setAsset(
                TemplateAssetState(
                    kind = kind,
                    fileName = name,
                    sizeMb = sizeMb,
                    errorMessage = "Exceeds remaining ${"%.1f".format(remainingQuotaMb)} MB of ${"%.0f".format(r2Config.templateQuotaGb)} GB quota."
                )
            )
            onCopiedToast("Upload blocked: exceeds template quota.")
            return
        }
        scope.launch {
            val res = AdminApi.requestPresignedUploadUrl(
                config = r2Config,
                templateId = initialTemplate.id,
                assetKind = kind,
                fileName = name
            )
            res.onSuccess { presignUrl ->
                setAsset(
                    TemplateAssetState(
                        kind = kind,
                        fileName = name,
                        sizeMb = sizeMb,
                        progress = 0f,
                        isUploading = false,
                        isUploaded = false,
                        r2UrlStub = presignUrl
                    )
                )
                r2UploadUrl = presignUrl
                onCopiedToast("Presign endpoint prepared for $name. Complete PUT via Worker.")
            }.onFailure { err ->
                setAsset(
                    TemplateAssetState(
                        kind = kind,
                        fileName = name,
                        sizeMb = sizeMb,
                        errorMessage = err.message ?: "Connect Cloudflare R2 to upload."
                    )
                )
                onCopiedToast(err.message ?: "Connect Cloudflare R2 to upload.")
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handlePickedFile(uri, "preview_mp4") { previewAsset = it }
    }
    val posterPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handlePickedFile(uri, "poster_img") { posterAsset = it }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handlePickedFile(uri, "audio_pack") { audioAsset = it }
    }

    val draft = ReelTemplate(
        id = initialTemplate.id,
        title = title,
        category = category,
        priceInr = priceText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
        mrpInr = mrpText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
        estimatedApiCostInr = apiCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
        durationSec = durationText.toIntOrNull()?.coerceAtLeast(1) ?: 15,
        fps = fps,
        aspectRatios = aspectRatios.ifEmpty { setOf("9:16") }.toList(),
        slots = if (timelineSlots.isNotEmpty()) timelineSlots.size else initialTemplate.slots,
        bpm = bpmText.toIntOrNull()?.coerceAtLeast(40) ?: 120,
        audioSearchKeyword = audioKeyword,
        igReelUrl = igReelUrl,
        videoLanguages = languages.toList(),
        r2UploadUrl = r2UploadUrl,
        isActive = workflowStatus == com.example.model.TemplateWorkflowStatus.LIVE,
        workflowStatus = workflowStatus,
        versionTag = initialTemplate.versionTag,
        versionHistory = initialTemplate.versionHistory,
        timelineSlots = timelineSlots,
        seo = seo,
        previewVideoAsset = previewAsset,
        posterAsset = posterAsset,
        audioPackAsset = audioAsset,
        includeWhatsappPriceBadge = includeWhatsappBadge
    )
    val jsonPreview = remember(draft) { draft.toBlueprintJson() }
    val colors = studioFieldColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioBg,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().testTag("template_editor_sheet")) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().background(StudioSurface).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isExisting) "Template Studio" else "New Template Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioInk
                        )
                        StatusPill(text = draft.versionTag, tone = PillTone.ACCENT)
                    }
                    Text(
                        text = "${draft.id} · ${workflowStatus.label} · ${draft.requiredInputsSummary}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = StudioInkMuted
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_template_sheet_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close editor", tint = StudioInk)
                }
            }

            // Inner Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorSection.entries.forEach { sec ->
                    val selected = sec == section
                    FilterChip(
                        selected = selected,
                        onClick = { section = sec },
                        label = { Text(sec.label, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioInk,
                            selectedLabelColor = StudioSurface,
                            containerColor = StudioBg,
                            labelColor = StudioInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = StudioBorder, selectedBorderColor = StudioInk),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("editor_tab_${sec.name.lowercase()}")
                    )
                }
            }
            HorizontalDivider(color = StudioBorder)

            // Active Section Body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (section) {
                    EditorSection.STUDIO -> {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Template Title") },
                            singleLine = true,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth().testTag("template_title_input")
                        )

                        Text("Category", style = MaterialTheme.typography.labelLarge, color = StudioInk)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TemplateCategory.entries.forEach { cat ->
                                val selected = cat == category
                                FilterChip(
                                    selected = selected,
                                    onClick = { category = cat },
                                    label = { Text(cat.slug, style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono)) },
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

                        Text(
                            text = "Upload Studio Assets (${String.format("%.0f", remainingQuotaMb)} MB free of ${String.format("%.0f", r2Config.templateQuotaGb)} GB)",
                            style = MaterialTheme.typography.labelLarge,
                            color = StudioInk
                        )
                        if (!r2Config.isConfigured) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioAmberSoft,
                                border = BorderStroke(1.dp, StudioAmberBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenR2Settings()
                                    }
                                    .testTag("editor_connect_r2_banner")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Connect Cloudflare R2 to upload", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                                        Text("Tap to configure Worker Gateway URL & Bucket.", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open R2 Settings", tint = StudioAmber, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        AssetUploadCard(
                            title = "Preview Video (.mp4)",
                            subtitle = if (r2Config.isConfigured) "Zero-permission picker · R2 presigned URL" else "Connect Cloudflare R2 to upload",
                            icon = Icons.Filled.VideoFile,
                            asset = previewAsset,
                            remainingQuotaMb = remainingQuotaMb,
                            testTagPrefix = "asset_video",
                            onPickFile = { videoPicker.launch(arrayOf("video/mp4", "video/*")) }
                        )
                        AssetUploadCard(
                            title = "Poster Thumbnail (.jpg/.png)",
                            subtitle = if (r2Config.isConfigured) "Cover art shown in Customer App feed" else "Connect Cloudflare R2 to upload",
                            icon = Icons.Filled.Image,
                            asset = posterAsset,
                            remainingQuotaMb = remainingQuotaMb,
                            testTagPrefix = "asset_poster",
                            onPickFile = { posterPicker.launch(arrayOf("image/jpeg", "image/png", "image/*")) }
                        )
                        AssetUploadCard(
                            title = "Audio / SFX Pack",
                            subtitle = if (r2Config.isConfigured) "Optional audio stems or .zip SFX bundle" else "Connect Cloudflare R2 to upload",
                            icon = Icons.Filled.AudioFile,
                            asset = audioAsset,
                            remainingQuotaMb = remainingQuotaMb,
                            testTagPrefix = "asset_audio",
                            onPickFile = { audioPicker.launch(arrayOf("audio/*", "application/zip", "*/*")) }
                        )

                        OutlinedTextField(
                            value = r2UploadUrl,
                            onValueChange = { r2UploadUrl = it },
                            label = { Text("R2 Template Pack URL") },
                            placeholder = { Text("Populated via Worker presign endpoint") },
                            singleLine = true,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Video Languages", style = MaterialTheme.typography.labelLarge, color = StudioInk)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ALL_VIDEO_LANGUAGES.forEach { lang ->
                                val selected = lang in languages
                                FilterChip(
                                    selected = selected,
                                    onClick = { languages = if (selected) languages - lang else languages + lang },
                                    label = { Text(lang, style = MaterialTheme.typography.bodySmall) },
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
                    }

                    EditorSection.PRICING_TIMELINE -> {
                        PricingAndSpecsSection(
                            draft = draft,
                            modelRates = modelRates,
                            aiKeysConfig = aiKeysConfig,
                            mrpText = mrpText,
                            priceText = priceText,
                            apiCostText = apiCostText,
                            durationText = durationText,
                            bpmText = bpmText,
                            onMrpChange = { mrpText = it },
                            onPriceChange = { priceText = it },
                            onApiCostChange = { apiCostText = it },
                            onDurationChange = { durationText = it },
                            onBpmChange = { bpmText = it },
                            onFpsSelect = { fps = it },
                            onToggleAspectRatio = { ratio ->
                                aspectRatios = if (ratio in aspectRatios && aspectRatios.size > 1) aspectRatios - ratio
                                else aspectRatios + ratio
                            },
                            onToggleWhatsappBadge = { includeWhatsappBadge = it }
                        )

                        TimelineSlotBuilderSection(
                            slots = timelineSlots,
                            onAddSlot = {
                                val lastEnd = timelineSlots.lastOrNull()?.endSec ?: 0.0
                                val newSlot = TemplateSlot(
                                    id = "slot_${System.currentTimeMillis() % 100000}",
                                    startSec = lastEnd,
                                    endSec = lastEnd + 4.0,
                                    type = SlotType.PHOTO,
                                    hintLabel = "User Media #${timelineSlots.size + 1}"
                                )
                                timelineSlots = timelineSlots + newSlot
                            },
                            onMoveUp = { idx ->
                                if (idx > 0) {
                                    val mutable = timelineSlots.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx - 1, item)
                                    timelineSlots = mutable
                                }
                            },
                            onMoveDown = { idx ->
                                if (idx < timelineSlots.lastIndex) {
                                    val mutable = timelineSlots.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx + 1, item)
                                    timelineSlots = mutable
                                }
                            },
                            onDelete = { idx ->
                                timelineSlots = timelineSlots.filterIndexed { i, _ -> i != idx }
                            },
                            onUpdateSlot = { idx, updated ->
                                timelineSlots = timelineSlots.mapIndexed { i, old -> if (i == idx) updated else old }
                            }
                        )
                    }

                    EditorSection.SEO -> {
                        SeoAndPreviewSection(
                            draft = draft,
                            seo = seo,
                            audioKeyword = audioKeyword,
                            igReelUrl = igReelUrl,
                            onSeoChange = { seo = it },
                            onAudioKeywordChange = { audioKeyword = it },
                            onIgReelUrlChange = { igReelUrl = it },
                            context = context,
                            onCopiedToast = onCopiedToast
                        )
                    }

                    EditorSection.VERSIONS_JSON -> {
                        VersioningAndJsonSection(
                            draft = draft,
                            workflowStatus = workflowStatus,
                            jsonPreview = jsonPreview,
                            context = context,
                            onSelectWorkflowStatus = { workflowStatus = it },
                            onPublish = { onPublish(draft) },
                            onRollback = { snap -> onRollback(draft.id, snap) },
                            onCopiedToast = onCopiedToast
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryStudioButton("Close", onDismiss, Modifier.weight(1f))
                    PrimaryStudioButton(
                        text = if (isExisting) "Save Draft" else "Create Template",
                        onClick = { onSave(draft) },
                        modifier = Modifier.weight(1.4f).testTag("save_template_button")
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun readFileMeta(context: Context, uri: Uri): Pair<String, Double> {
    var name = "selected_asset"
    var sizeBytes = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
        }
    }
    val sizeMb = if (sizeBytes > 0L) (sizeBytes / (1024.0 * 1024.0)).coerceAtLeast(0.05) else 2.4
    return name to sizeMb
}
