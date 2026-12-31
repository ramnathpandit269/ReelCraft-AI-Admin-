package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.LockType
import com.example.ui.components.PatternLockCanvas
import com.example.ui.components.PinKeypad
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.SecondaryStudioButton
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioAccentSoft
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioDangerBorder
import com.example.ui.theme.StudioDangerSoft
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioSurface

enum class LockFlowPurpose { ENABLE, CHANGE, DISABLE }

private enum class LockFlowStep { VERIFY_CURRENT, CHOOSE_TYPE, ENTER_NEW, CONFIRM_NEW }

@Composable
fun LockSetupDialog(
    purpose: LockFlowPurpose,
    currentLockType: LockType,
    preselectedType: LockType,
    requireCurrentVerification: Boolean,
    onVerifyCurrent: (String) -> Boolean,
    onValidateNew: (LockType, String) -> String?,
    onCompleteSave: (LockType, String) -> Unit,
    onCompleteDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    val initialStep = if (requireCurrentVerification) LockFlowStep.VERIFY_CURRENT else LockFlowStep.CHOOSE_TYPE

    var step by remember { mutableStateOf(initialStep) }
    var chosenType by remember { mutableStateOf(preselectedType) }
    var verifyInput by remember { mutableStateOf("") }
    var newSecret by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun handleVerify(secret: String) {
        if (onVerifyCurrent(secret)) {
            errorMsg = null
            verifyInput = ""
            if (purpose == LockFlowPurpose.DISABLE) {
                onCompleteDisable()
            } else {
                step = LockFlowStep.CHOOSE_TYPE
            }
        } else {
            errorMsg = "Current ${currentLockType.shortName} is incorrect."
            verifyInput = ""
        }
    }

    fun handleNewEntry(secret: String) {
        val validation = onValidateNew(chosenType, secret)
        if (validation != null) {
            errorMsg = validation
            return
        }
        errorMsg = null
        newSecret = secret
        confirmInput = ""
        step = LockFlowStep.CONFIRM_NEW
    }

    fun handleConfirmEntry(secret: String) {
        if (secret == newSecret) {
            errorMsg = null
            onCompleteSave(chosenType, newSecret)
        } else {
            errorMsg = "${chosenType.shortName}s do not match. Try again."
            confirmInput = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(18.dp),
            color = StudioBg,
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when (step) {
                            LockFlowStep.VERIFY_CURRENT -> "Verify Current Lock"
                            LockFlowStep.CHOOSE_TYPE -> "Choose Lock Type"
                            LockFlowStep.ENTER_NEW -> "Set ${chosenType.displayName}"
                            LockFlowStep.CONFIRM_NEW -> "Confirm ${chosenType.displayName}"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioInk,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close dialog",
                            tint = StudioInk
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when (step) {
                        LockFlowStep.VERIFY_CURRENT -> {
                            if (purpose == LockFlowPurpose.DISABLE) {
                                "Enter your current ${currentLockType.displayName.lowercase()} to turn App Lock OFF."
                            } else {
                                "Verify your current ${currentLockType.displayName.lowercase()} before changing."
                            }
                        }
                        LockFlowStep.CHOOSE_TYPE -> "Select how you want to lock ReelCraft Admin."
                        LockFlowStep.ENTER_NEW -> chosenType.hint
                        LockFlowStep.CONFIRM_NEW -> "Re-enter your new ${chosenType.displayName.lowercase()} to confirm."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioInkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioDangerSoft,
                        border = BorderStroke(1.dp, StudioDangerBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = StudioDanger,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (step) {
                    LockFlowStep.VERIFY_CURRENT -> {
                        SecretEntryWidget(
                            type = currentLockType,
                            textValue = verifyInput,
                            showPassword = showPassword,
                            isError = errorMsg != null,
                            submitLabel = if (purpose == LockFlowPurpose.DISABLE) "Verify & Disable" else "Verify & Continue",
                            onTextChange = {
                                verifyInput = it
                                errorMsg = null
                            },
                            onTogglePassword = { showPassword = !showPassword },
                            onSubmit = { handleVerify(it) }
                        )
                    }

                    LockFlowStep.CHOOSE_TYPE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LockType.entries.forEach { type ->
                                val selected = type == chosenType
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) StudioAccentSoft else StudioSurface,
                                    border = BorderStroke(1.dp, if (selected) StudioAccent else StudioBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clickable { chosenType = type }
                                        .testTag("dialog_lock_type_${type.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = type.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) StudioAccent else StudioInk
                                            )
                                            Text(
                                                text = type.hint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioInkMuted
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .background(
                                                    if (selected) StudioAccent else StudioBorder,
                                                    RoundedCornerShape(999.dp)
                                                )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SecondaryStudioButton(
                                    text = "Cancel",
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryStudioButton(
                                    text = "Continue",
                                    onClick = {
                                        errorMsg = null
                                        newSecret = ""
                                        showPassword = false
                                        step = LockFlowStep.ENTER_NEW
                                    },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("lock_type_continue_button")
                                )
                            }
                        }
                    }

                    LockFlowStep.ENTER_NEW -> {
                        SecretEntryWidget(
                            type = chosenType,
                            textValue = newSecret,
                            showPassword = showPassword,
                            isError = errorMsg != null,
                            submitLabel = "Next: Confirm",
                            onTextChange = {
                                newSecret = it
                                errorMsg = null
                            },
                            onTogglePassword = { showPassword = !showPassword },
                            onSubmit = { handleNewEntry(it) }
                        )
                    }

                    LockFlowStep.CONFIRM_NEW -> {
                        SecretEntryWidget(
                            type = chosenType,
                            textValue = confirmInput,
                            showPassword = showPassword,
                            isError = errorMsg != null,
                            submitLabel = "Save Lock",
                            onTextChange = {
                                confirmInput = it
                                errorMsg = null
                            },
                            onTogglePassword = { showPassword = !showPassword },
                            onSubmit = { handleConfirmEntry(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretEntryWidget(
    type: LockType,
    textValue: String,
    showPassword: Boolean,
    isError: Boolean,
    submitLabel: String,
    onTextChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: (String) -> Unit
) {
    when (type) {
        LockType.PIN -> {
            PinKeypad(
                pin = textValue,
                isError = isError,
                submitContentDescription = submitLabel,
                onPinChange = onTextChange,
                onSubmit = onSubmit
            )
        }

        LockType.PASSWORD -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = onTextChange,
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = onTogglePassword) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = StudioInkMuted
                            )
                        }
                    },
                    colors = studioFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_password_input")
                )
                PrimaryStudioButton(
                    text = submitLabel,
                    enabled = textValue.isNotBlank(),
                    onClick = { onSubmit(textValue) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_password_submit")
                )
            }
        }

        LockType.PATTERN -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PatternLockCanvas(
                    isError = isError,
                    onPatternComplete = onSubmit
                )
                Text(
                    text = "Connect at least 4 dots, then lift finger",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioInkMuted
                )
            }
        }
    }
}
