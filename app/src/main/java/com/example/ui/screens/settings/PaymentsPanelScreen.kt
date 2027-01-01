package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.SchemaContract
import com.example.model.ConnectionState
import com.example.model.PaymentGatewayConfig
import com.example.model.PaymentLedgerEntry
import com.example.model.PaymentProvider
import com.example.model.PaymentStatus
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
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.AdminUiState
import java.util.Locale

@Composable
fun PaymentsPanelScreen(
    state: AdminUiState,
    onConfigChange: ((PaymentGatewayConfig) -> PaymentGatewayConfig) -> Unit,
    onSaveGateway: () -> Unit,
    onTestGateway: () -> Unit,
    onOpenSupabasePanel: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = studioFieldColors()
    val revealed = remember { mutableStateMapOf<String, Boolean>() }
    val cfg = state.paymentGatewayConfig
    val webhookUrl = cfg.resolvedWebhookUrl(state.supabaseConfig.adminWorkerEndpoint)

    val statusLabel = when (state.paymentGatewayState) {
        ConnectionState.CONNECTED -> "Ready"
        ConnectionState.CHECKING -> "Testing…"
        ConnectionState.OFFLINE -> "Not Connected"
        ConnectionState.NOT_SET -> "Not Connected"
    }
    val statusTone = when (state.paymentGatewayState) {
        ConnectionState.CONNECTED -> PillTone.SUCCESS
        ConnectionState.CHECKING -> PillTone.AMBER
        ConnectionState.OFFLINE -> PillTone.AMBER
        ConnectionState.NOT_SET -> PillTone.NEUTRAL
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag("payments_panel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Provider Selector & Credentials
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Payments",
                    subtitle = state.paymentGatewayStatusNote,
                    trailing = {
                        if (state.vaultSavedAtLabel != null) {
                            StatusPill(
                                text = "Saved at ${state.vaultSavedAtLabel}",
                                tone = PillTone.SUCCESS,
                                showDot = true,
                                modifier = Modifier.testTag("payments_saved_badge")
                            )
                        } else {
                            StatusPill(text = statusLabel.uppercase(), tone = statusTone, showDot = true)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaymentProvider.entries.forEach { provider ->
                        val selected = cfg.provider == provider
                        FilterChip(
                            selected = selected,
                            onClick = { onConfigChange { it.copy(provider = provider) } },
                            label = { Text(provider.displayName, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioInk,
                                selectedLabelColor = StudioSurface,
                                containerColor = StudioSurface,
                                labelColor = StudioInk
                            ),
                            border = FilterChipDefaults.filterChipBorder(true, selected, borderColor = StudioBorder, selectedBorderColor = StudioInk),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("provider_pill_${provider.slug}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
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
                            text = "Saved to Backend Worker secrets in LIVE mode — never bundled inside the Customer APK.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = StudioInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MaskedGatewayField("key_id", "Key ID", cfg.keyId, revealed["key_id"] == true, { revealed["key_id"] = !(revealed["key_id"] == true) }) { v ->
                        onConfigChange { it.copy(keyId = v) }
                    }
                    MaskedGatewayField("key_secret", "Key Secret", cfg.keySecret, revealed["key_secret"] == true, { revealed["key_secret"] = !(revealed["key_secret"] == true) }) { v ->
                        onConfigChange { it.copy(keySecret = v) }
                    }
                    MaskedGatewayField("webhook_secret", "Webhook Secret", cfg.webhookSecret, revealed["webhook_secret"] == true, { revealed["webhook_secret"] = !(revealed["webhook_secret"] == true) }) { v ->
                        onConfigChange { it.copy(webhookSecret = v) }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryStudioButton(
                        text = "Save Gateway",
                        onClick = onSaveGateway,
                        leadingIcon = {
                            Icon(Icons.Filled.Save, contentDescription = null, tint = StudioOnAccent, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_gateway_button")
                    )
                    SecondaryStudioButton(
                        text = if (state.paymentGatewayState == ConnectionState.CHECKING) "Testing…" else "Test Gateway",
                        enabled = state.paymentGatewayState != ConnectionState.CHECKING,
                        onClick = onTestGateway,
                        leadingIcon = {
                            if (state.paymentGatewayState == ConnectionState.CHECKING) {
                                CircularProgressIndicator(color = StudioInk, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = StudioInk, modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("test_gateway_button")
                    )
                }
            }
        }

        // Dynamic UPI QR Settings
        item {
            StudioCard {
                StudioSectionHeader(
                    title = "Dynamic UPI QR Settings",
                    subtitle = "Short-lived orders prevent stale QR captures",
                    trailing = { StatusPill(text = "${cfg.qrExpiryMinutes} MIN", tone = PillTone.ACCENT) }
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioSubtle)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("QR Expiry Minutes", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                        Text("Default 5 minutes · range 3–15 min", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = cfg.qrExpiryMinutes > 3) {
                                    onConfigChange { it.copy(qrExpiryMinutes = it.qrExpiryMinutes - 1) }
                                }
                                .testTag("qr_expiry_minus_button")
                        ) {
                            Icon(
                                Icons.Filled.Remove,
                                contentDescription = "Decrease QR expiry minutes",
                                tint = if (cfg.qrExpiryMinutes > 3) StudioInk else StudioInkMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Text(
                            text = "${cfg.qrExpiryMinutes}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold),
                            color = StudioInk,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = cfg.qrExpiryMinutes < 15) {
                                    onConfigChange { it.copy(qrExpiryMinutes = it.qrExpiryMinutes + 1) }
                                }
                                .testTag("qr_expiry_plus_button")
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = "Increase QR expiry minutes",
                                tint = if (cfg.qrExpiryMinutes < 15) StudioInk else StudioInkMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Auto-expire unpaid orders", style = MaterialTheme.typography.titleSmall, color = StudioInk)
                        Text("Marks pending QR orders Expired after timeout", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted)
                    }
                    Switch(
                        checked = cfg.autoExpireUnpaid,
                        onCheckedChange = { checked -> onConfigChange { it.copy(autoExpireUnpaid = checked) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StudioSurface,
                            checkedTrackColor = StudioSuccess,
                            uncheckedThumbColor = StudioSurface,
                            uncheckedTrackColor = StudioBorder
                        ),
                        modifier = Modifier.testTag("auto_expire_orders_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Webhook URL", style = MaterialTheme.typography.labelMedium, color = StudioInkMuted)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioSubtle)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = webhookUrl,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = StudioInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("webhook_url", webhookUrl))
                            onToast("Webhook URL copied.")
                        },
                        modifier = Modifier.testTag("copy_webhook_url_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy webhook URL", tint = StudioAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Compliance Notice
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
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = StudioAccent, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Billing Compliance", style = MaterialTheme.typography.labelLarge, color = StudioInk)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Dynamic UPI QR is for Web checkout; in-app Android digital credits must comply with Google Play Billing rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                    }
                }
            }
        }

        // Payments Ledger
        item {
            StudioSectionHeader(
                title = "Payments Ledger",
                subtitle = "Mapped to ${SchemaContract.TABLE_PAYMENTS} (UNIQUE order_id idempotency)",
                trailing = {
                    StatusPill(
                        text = if (state.paymentLedger.isEmpty()) "EMPTY" else "${state.paymentLedger.size} ORDERS",
                        tone = if (state.paymentLedger.isEmpty()) PillTone.NEUTRAL else PillTone.SUCCESS
                    )
                }
            )
        }

        if (state.paymentLedger.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No payment orders yet", style = MaterialTheme.typography.titleMedium, color = StudioInk)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connect Supabase & your Worker webhook to stream Order ID, User, Pack, Amount (₹), Status, Credits Added, and Timestamp.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SecondaryStudioButton(
                            text = "Open Supabase",
                            onClick = onOpenSupabasePanel,
                            leadingIcon = { Icon(Icons.Filled.Storage, contentDescription = null, tint = StudioInk, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        } else {
            items(state.paymentLedger, key = { it.id }) { row ->
                PaymentLedgerCard(row)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MaskedGatewayField(
    id: String,
    label: String,
    value: String,
    isVisible: Boolean,
    onToggleVisibility: () -> Unit,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("Saved to Backend Worker secrets") },
        leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = StudioInkMuted, modifier = Modifier.size(16.dp)) },
        trailingIcon = {
            IconButton(onClick = onToggleVisibility, modifier = Modifier.testTag("gateway_eye_$id")) {
                Icon(
                    if (isVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (isVisible) "Mask $label" else "Reveal $label",
                    tint = StudioInkMuted
                )
            }
        },
        singleLine = true,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = StudioMono),
        colors = studioFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("gateway_input_$id")
    )
}

@Composable
private fun PaymentLedgerCard(entry: PaymentLedgerEntry) {
    val tone = when (entry.status) {
        PaymentStatus.CAPTURED -> PillTone.SUCCESS
        PaymentStatus.PENDING -> PillTone.AMBER
        PaymentStatus.EXPIRED -> PillTone.NEUTRAL
        PaymentStatus.FAILED -> PillTone.DANGER
    }
    StudioCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.orderId, style = MaterialTheme.typography.labelLarge.copy(fontFamily = StudioMono), color = StudioInk)
                Text("${entry.userLabel} · ${entry.packName}", style = MaterialTheme.typography.bodySmall, color = StudioInkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StatusPill(text = entry.status.label.uppercase(), tone = tone, showDot = true)
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = StudioBorder)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(String.format(Locale.US, "₹%.2f", entry.amountInr), style = MaterialTheme.typography.titleSmall.copy(fontFamily = StudioMono, fontWeight = FontWeight.Bold), color = StudioInk)
            Text("+${entry.creditsAdded} credits", style = MaterialTheme.typography.labelMedium.copy(fontFamily = StudioMono), color = StudioSuccess)
            Text(entry.createdAt, style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono), color = StudioInkMuted)
        }
    }
}
