package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSubtle
import com.example.ui.theme.StudioSurface

@Composable
fun PinKeypad(
    pin: String,
    maxLength: Int = 6,
    minLength: Int = 4,
    enabled: Boolean = true,
    isError: Boolean = false,
    submitContentDescription: String = "Submit PIN",
    onPinChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 290.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(24.dp)
        ) {
            repeat(maxLength) { index ->
                val filled = index < pin.length
                val dotColor = when {
                    isError && filled -> StudioDanger
                    filled -> StudioInk
                    else -> StudioBorder
                }
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) dotColor else StudioSurface)
                        .border(1.5.dp, dotColor, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { digit ->
                    KeypadButton(
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_key_$digit"),
                        onClick = {
                            if (pin.length < maxLength) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPinChange(pin + digit)
                            }
                        }
                    ) {
                        Text(
                            text = digit,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = StudioMono,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (enabled) StudioInk else StudioInkMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KeypadButton(
                enabled = enabled && pin.isNotEmpty(),
                isSubtle = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_backspace")
                    .semantics { contentDescription = "Delete last digit" },
                onClick = {
                    if (pin.isNotEmpty()) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPinChange(pin.dropLast(1))
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = if (enabled && pin.isNotEmpty()) StudioInk else StudioInkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            KeypadButton(
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_0"),
                onClick = {
                    if (pin.length < maxLength) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPinChange(pin + "0")
                    }
                }
            ) {
                Text(
                    text = "0",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = StudioMono,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (enabled) StudioInk else StudioInkMuted
                )
            }

            val canSubmit = enabled && pin.length >= minLength
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("pin_key_submit")
                    .semantics { contentDescription = submitContentDescription }
                    .clickable(enabled = canSubmit) { onSubmit(pin) },
                shape = RoundedCornerShape(12.dp),
                color = if (canSubmit) StudioAccent else StudioSubtle,
                border = BorderStroke(1.dp, if (canSubmit) StudioAccent else StudioBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = submitContentDescription,
                        tint = if (canSubmit) StudioSurface else StudioInkMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    enabled: Boolean,
    isSubtle: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSubtle) StudioSubtle else StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
