package com.example.ui.screens.settings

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.SchemaContract
import com.example.model.ConnectedUserRecord
import com.example.model.DiscountType
import com.example.model.PrivateDiscount
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.screens.studioFieldColors
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBg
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
fun UsersDiscountsPanelScreen(
    state: AdminUiState,
    onSearchChange: (String) -> Unit,
    onSelectUser: (ConnectedUserRecord?) -> Unit,
    onAssignDiscount: (userId: String, type: DiscountType, valueText: String, expiresAt: String, maxUsesText: String, message: String) -> String?,
    onRevokeDiscount: (String) -> Unit,
    onOpenSupabasePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredUsers = remember(state.connectedUsers, state.userSearchQuery) {
        val q = state.userSearchQuery.trim().lowercase()
        if (q.isEmpty()) state.connectedUsers
        else state.connectedUsers.filter { u ->
            u.email.lowercase().contains(q) ||
                u.displayName.lowercase().contains(q) ||
                u.topCategory.lowercase().contains(q) ||
                u.userId.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("users_discounts_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = state.userSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search email, name, or category…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search users", tint = StudioInkMuted) },
                singleLine = true,
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("users_search_input")
            )
        }

        // Privacy Banner
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = StudioAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Raw user uploads stay private (2h auto-delete) and are visible only if user submits a Support Report.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioInkMuted
                    )
                }
            }
        }

        if (filteredUsers.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.People, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.connectedUsers.isEmpty()) "No connected users loaded yet" else "No matching users",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioInk
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connect Supabase to view Google-connected users (${SchemaContract.TABLE_USER_PROFILES}), spending summaries, and assign account-only private discounts (${SchemaContract.TABLE_USER_DISCOUNTS}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                        if (state.connectedUsers.isEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            PrimaryStudioButton(
                                text = "Open Supabase Panel",
                                onClick = onOpenSupabasePanel,
                                leadingIcon = { Icon(Icons.Filled.Storage, contentDescription = null, tint = StudioSurface, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredUsers, key = { it.userId }) { user ->
                ConnectedUserCard(
                    user = user,
                    activeDiscountsCount = state.privateDiscounts.count { it.userId == user.userId && it.isActive },
                    onClick = { onSelectUser(user) }
                )
            }
        }

        // Active Private Discounts Overview (if any exist)
        val activeGlobal = state.privateDiscounts.filter { it.isActive }
        if (activeGlobal.isNotEmpty()) {
            item {
                StudioSectionHeader(
                    title = "Active Private Discounts",
                    subtitle = "Strict auth.uid() = user_id SELECT-only RLS"
                )
            }
            items(activeGlobal, key = { it.id }) { disc ->
                PrivateDiscountRow(disc = disc, onRevoke = { onRevokeDiscount(disc.id) })
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    val selected = state.selectedUserForSheet
    if (selected != null) {
        UserDetailRewardSheet(
            user = selected,
            userDiscounts = state.privateDiscounts.filter { it.userId == selected.userId && it.isActive },
            onDismiss = { onSelectUser(null) },
            onAssignDiscount = { type, valStr, exp, maxUses, msg ->
                onAssignDiscount(selected.userId, type, valStr, exp, maxUses, msg)
            },
            onRevokeDiscount = onRevokeDiscount
        )
    }
}

@Composable
private fun ConnectedUserCard(
    user: ConnectedUserRecord,
    activeDiscountsCount: Int,
    onClick: () -> Unit
) {
    StudioCard(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("user_card_${user.userId}"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(user.displayName.ifBlank { user.email }, style = MaterialTheme.typography.titleSmall, color = StudioInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = StudioInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = user.topCategory.ifBlank { "—" }, tone = PillTone.NEUTRAL)
                if (activeDiscountsCount > 0) {
                    StatusPill(text = "$activeDiscountsCount REWARD", tone = PillTone.ACCENT)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(StudioSubtle).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            UserStatMini("Reels", "${user.totalReels}")
            UserStatMini("Spent", String.format(Locale.US, "₹%.0f", user.totalSpentInr))
            UserStatMini("Net Profit", String.format(Locale.US, "₹%.0f", user.netProfitInr), if (user.netProfitInr >= 0) StudioSuccess else StudioDanger)
            UserStatMini("Wallet", String.format(Locale.US, "₹%.0f", user.walletBalanceInr))
        }
    }
}

@Composable
private fun UserStatMini(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = StudioInk) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = StudioInkMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserDetailRewardSheet(
    user: ConnectedUserRecord,
    userDiscounts: List<PrivateDiscount>,
    onDismiss: () -> Unit,
    onAssignDiscount: (type: DiscountType, valueText: String, expiresAt: String, maxUsesText: String, message: String) -> String?,
    onRevokeDiscount: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = studioFieldColors()

    var discountType by remember { mutableStateOf(DiscountType.PERCENT_OFF) }
    var valueText by remember { mutableStateOf("") }
    var expiresAt by remember { mutableStateOf("2027-01-31") }
    var maxUsesText by remember { mutableStateOf("1") }
    var message by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioBg,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().testTag("user_detail_reward_sheet")) {
            Row(
                modifier = Modifier.fillMaxWidth().background(StudioSurface).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.displayName.ifBlank { user.email }, style = MaterialTheme.typography.titleLarge, color = StudioInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${user.email} · uid: ${user.userId}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = StudioInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close user detail", tint = StudioInk)
                }
            }
            HorizontalDivider(color = StudioBorder)

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Video Type Summary Metadata
                StudioCard {
                    StudioSectionHeader(
                        title = "Video Type Summary",
                        subtitle = "Safe metadata only — no raw user media"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Raw user uploads stay private (2h auto-delete) and are visible only if user submits a Support Report.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioInkMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (user.videoSummaries.isEmpty()) {
                        Text(
                            text = "No video summary rows available for this user yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            user.videoSummaries.forEach { row ->
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(StudioSubtle).padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(row.templateTitle, style = MaterialTheme.typography.labelLarge, color = StudioInk, modifier = Modifier.weight(1f))
                                        StatusPill(text = row.status.uppercase(), tone = PillTone.NEUTRAL)
                                    }
                                    Text(
                                        text = "${row.category} · ${row.durationSec}s · ${row.language} · ${row.aspectRatio} · ₹${String.format(Locale.US, "%.2f", row.tokenCostInr)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                                        color = StudioInkMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // Grant Account-Only Private Discount Form
                StudioCard {
                    StudioSectionHeader(
                        title = "Grant Account-Only Private Discount",
                        subtitle = "Locked strictly to this user_id — invisible to other accounts",
                        trailing = { Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = StudioAccent, modifier = Modifier.size(18.dp)) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiscountType.entries.forEach { t ->
                            val selected = discountType == t
                            FilterChip(
                                selected = selected,
                                onClick = { discountType = t; formError = null },
                                label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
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

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = valueText,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() || it == '.' }
                                valueText = clean
                                formError = null
                            },
                            label = { Text("Value") },
                            placeholder = { Text(discountType.unitHint) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            colors = colors,
                            modifier = Modifier.weight(1f).testTag("discount_value_input")
                        )
                        OutlinedTextField(
                            value = maxUsesText,
                            onValueChange = { maxUsesText = it.filter(Char::isDigit); formError = null },
                            label = { Text("Max Uses") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = colors,
                            modifier = Modifier.weight(0.8f).testTag("discount_max_uses_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = expiresAt,
                        onValueChange = { expiresAt = it; formError = null },
                        label = { Text("Valid Until (YYYY-MM-DD)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().testTag("discount_expiry_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Personal Message") },
                        placeholder = { Text("Thank you for creating with ReelCraft!") },
                        minLines = 2,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().testTag("discount_message_input")
                    )
                    if (formError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(formError ?: "", style = MaterialTheme.typography.labelSmall, color = StudioDanger)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PrimaryStudioButton(
                        text = "Assign Private Discount",
                        onClick = {
                            val err = onAssignDiscount(discountType, valueText, expiresAt, maxUsesText, message)
                            formError = err
                            if (err == null) {
                                valueText = ""
                                message = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("assign_private_discount_button")
                    )
                }

                // Active Private Discounts for this user
                if (userDiscounts.isNotEmpty()) {
                    StudioSectionHeader(
                        title = "Active Private Discounts",
                        subtitle = "${userDiscounts.size} active for this account"
                    )
                    userDiscounts.forEach { disc ->
                        PrivateDiscountRow(disc = disc, onRevoke = { onRevokeDiscount(disc.id) })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PrivateDiscountRow(
    disc: PrivateDiscount,
    onRevoke: () -> Unit
) {
    StudioCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(text = disc.valueLabel, tone = PillTone.ACCENT)
                    Text(
                        text = "${disc.remainingUses}/${disc.maxUses} left · exp ${disc.expiresAt}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = StudioInkMuted
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(disc.message, style = MaterialTheme.typography.bodySmall, color = StudioInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("uid: ${disc.userId}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono), color = StudioInkMuted)
            }
            SecondaryStudioButton(
                text = "Revoke",
                onClick = onRevoke,
                textColor = StudioDanger,
                borderColor = StudioDanger.copy(alpha = 0.4f),
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = StudioDanger, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("revoke_discount_${disc.id}")
            )
        }
    }
}
