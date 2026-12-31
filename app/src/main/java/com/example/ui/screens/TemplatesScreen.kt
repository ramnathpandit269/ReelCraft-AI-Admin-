package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ReelTemplate
import com.example.model.SettingsSubPage
import com.example.model.TemplateCategory
import com.example.model.TemplateWorkflowStatus
import com.example.ui.components.PillTone
import com.example.ui.components.PricePill
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberBorder
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState

@Composable
fun TemplatesScreen(
    state: AdminUiState,
    onSelectCategory: (TemplateCategory?) -> Unit,
    onToggleNeedsSeoOnly: () -> Unit,
    onSearchChange: (String) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (ReelTemplate) -> Unit,
    onRollbackClick: (String) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onOpenSettingsSubPage: (SettingsSubPage) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredTemplates = remember(
        state.templates,
        state.selectedCategoryFilter,
        state.showNeedsSeoOnly,
        state.templateSearchQuery
    ) {
        val query = state.templateSearchQuery.trim().lowercase()
        state.templates.filter { tpl ->
            val matchCat = state.selectedCategoryFilter == null || tpl.category == state.selectedCategoryFilter
            val matchSeo = !state.showNeedsSeoOnly || !tpl.seo.hasCompleteSeo
            val matchQuery = query.isEmpty() ||
                tpl.title.lowercase().contains(query) ||
                tpl.category.slug.contains(query) ||
                tpl.audioSearchKeyword.lowercase().contains(query) ||
                tpl.seo.searchKeywordsCsv.lowercase().contains(query)
            matchCat && matchSeo && matchQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("templates_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text("Templates", style = MaterialTheme.typography.headlineSmall, color = StudioInk)
                    Text(
                        text = if (state.templates.isEmpty()) "No templates yet · add a draft or connect Supabase"
                        else "${state.activeTemplatesCount ?: 0} live · ${state.needsSeoCount} need SEO · ${state.templates.size} total",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioInkMuted
                    )
                }

                if (!state.r2Config.isConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StudioAmberSoft,
                        border = BorderStroke(1.dp, StudioAmberBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenSettingsSubPage(SettingsSubPage.R2_WORKER) }
                            .testTag("templates_connect_r2_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Connect Cloudflare R2 to upload", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                                Text("Add Worker URL & bucket name in Settings to enable media uploads.", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open R2 Settings", tint = StudioAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.templateSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search title, tag, audio…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search templates", tint = StudioInkMuted) },
                        singleLine = true,
                        colors = studioFieldColors(),
                        modifier = Modifier.weight(1f).testTag("template_search_input")
                    )

                    PrimaryStudioButton(
                        text = "Add",
                        onClick = onAddClick,
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("add_template_button")
                    )
                }
            }
        }

        // Category + Needs SEO quick filter chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.showNeedsSeoOnly,
                    onClick = onToggleNeedsSeoOnly,
                    label = {
                        Text(
                            text = "Needs SEO (${state.needsSeoCount})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioAccentSoft,
                        selectedLabelColor = StudioAccent,
                        containerColor = StudioSurface,
                        labelColor = StudioInk
                    ),
                    border = FilterChipDefaults.filterChipBorder(true, state.showNeedsSeoOnly, borderColor = StudioBorder, selectedBorderColor = StudioAccent),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("filter_needs_seo_chip")
                )

                val allSelected = state.selectedCategoryFilter == null
                FilterChip(
                    selected = allSelected,
                    onClick = { onSelectCategory(null) },
                    label = { Text("all (${state.templates.size})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioInk, selectedLabelColor = StudioSurface, containerColor = StudioSurface, labelColor = StudioInk),
                    border = FilterChipDefaults.filterChipBorder(true, allSelected, borderColor = StudioBorder, selectedBorderColor = StudioInk),
                    modifier = Modifier.heightIn(min = 48.dp)
                )

                TemplateCategory.entries.forEach { category ->
                    val count = state.templates.count { it.category == category }
                    val selected = state.selectedCategoryFilter == category
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        label = { Text("${category.slug} ($count)", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioInk, selectedLabelColor = StudioSurface, containerColor = StudioSurface, labelColor = StudioInk),
                        border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = StudioBorder, selectedBorderColor = StudioInk),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (filteredTemplates.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.templates.isEmpty()) "Not connected yet — configure in Settings" else "No matching templates",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioInk
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.templates.isEmpty()) {
                                "Create a template blueprint draft locally or connect Supabase to sync your catalog."
                            } else {
                                "Adjust your category, search, or SEO filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                        if (state.templates.isEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryStudioButton(
                                    text = "Add Template",
                                    onClick = onAddClick,
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f).testTag("empty_add_template_button")
                                )
                                SecondaryStudioButton(
                                    text = "Supabase Panel",
                                    onClick = { onOpenSettingsSubPage(SettingsSubPage.SUPABASE) },
                                    leadingIcon = { Icon(Icons.Filled.Storage, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.weight(1f).testTag("empty_open_supabase_button")
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredTemplates, key = { it.id }) { tpl ->
                TemplateListCard(
                    template = tpl,
                    onEdit = { onEditClick(tpl) },
                    onRollback = { onRollbackClick(tpl.id) },
                    onToggleActive = { active -> onToggleActive(tpl.id, active) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TemplateListCard(
    template: ReelTemplate,
    onEdit: () -> Unit,
    onRollback: () -> Unit,
    onToggleActive: (Boolean) -> Unit
) {
    val wfTone = when (template.workflowStatus) {
        TemplateWorkflowStatus.LIVE -> PillTone.SUCCESS
        TemplateWorkflowStatus.TESTING -> PillTone.AMBER
        TemplateWorkflowStatus.DRAFT -> PillTone.NEUTRAL
        TemplateWorkflowStatus.HIDDEN -> PillTone.DANGER
    }

    StudioCard(
        borderColor = if (template.isActive) StudioBorder else StudioBorder.copy(alpha = 0.7f),
        containerColor = if (template.isActive) StudioSurface else StudioSubtle.copy(alpha = 0.55f)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(text = template.category.slug, tone = PillTone.ACCENT)
                StatusPill(text = template.workflowStatus.label.uppercase(), tone = wfTone, showDot = true)
                StatusPill(text = template.versionTag, tone = PillTone.NEUTRAL)
                if (!template.seo.hasCompleteSeo) {
                    StatusPill(text = "SEO GAP", tone = PillTone.AMBER)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(template.title, style = MaterialTheme.typography.titleMedium, color = StudioInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PricePill(priceInr = template.priceInr)
                if (template.discountPercent > 0) {
                    Text(
                        text = "₹${template.mrpInr}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = StudioMono,
                            textDecoration = TextDecoration.LineThrough
                        ),
                        color = StudioInkMuted
                    )
                    StatusPill(text = "-${template.discountPercent}%", tone = PillTone.ACCENT)
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (template.netProfitInr >= 0) "Net +₹${"%.0f".format(template.netProfitInr)}" else "Net ₹${"%.0f".format(template.netProfitInr)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                    color = if (template.netProfitInr >= 0) StudioSuccess else StudioInkMuted
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                MetaMetric(Icons.Filled.Layers, template.requiredInputsSummary)
                MetaMetric(Icons.Filled.Timer, "${template.durationSec}s · ${template.fps}fps")
                MetaMetric(Icons.Filled.GraphicEq, "${template.bpm} BPM")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(StudioSubtle).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ratios: ${template.aspectRatios.joinToString("/")} · langs: ${template.videoLanguages.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = StudioInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Switch(
                    checked = template.isActive,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioSurface,
                        checkedTrackColor = StudioSuccess,
                        uncheckedThumbColor = StudioSurface,
                        uncheckedTrackColor = StudioBorder
                    ),
                    modifier = Modifier.testTag("toggle_template_${template.id}")
                )
                Text(
                    text = if (template.isActive) "Live" else "Hidden",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (template.isActive) StudioSuccess else StudioInkMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (template.canRollback) {
                    SecondaryStudioButton(
                        text = "Rollback",
                        onClick = onRollback,
                        leadingIcon = { Icon(Icons.Filled.Restore, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("rollback_card_${template.id}")
                    )
                }
                SecondaryStudioButton(
                    text = "Studio",
                    onClick = onEdit,
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("edit_template_${template.id}")
                )
            }
        }
    }
}

@Composable
private fun MetaMetric(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(13.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono), color = StudioInkMuted, maxLines = 1)
    }
}
