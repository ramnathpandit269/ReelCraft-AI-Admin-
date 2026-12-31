package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.LockType
import com.example.ui.components.AppBrandMark
import com.example.ui.components.PatternLockCanvas
import com.example.ui.components.PillTone
import com.example.ui.components.PinKeypad
import com.example.ui.components.PrimaryStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioDanger
import com.example.ui.theme.StudioDangerBorder
import com.example.ui.theme.StudioDangerSoft
import com.example.ui.theme.StudioInk
import com.example.ui.theme.StudioInkMuted
import com.example.ui.theme.StudioMono
import com.example.ui.theme.StudioSurface

import com.example.ui.screens.settings.themeModeIcon
import com.example.ui.theme.ThemeMode

@Composable
fun LockScreen(
    lockType: LockType,
    error: String?,
    cooldownSeconds: Int,
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    onUnlockAttempt: (String) -> Boolean,
    onClearError: () -> Unit
) {
    val isCoolingDown = cooldownSeconds > 0
    var pinInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    LaunchedEffect(lockType) {
        pinInput = ""
        passwordInput = ""
        onClearError()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("lock_screen_root"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("lock_theme_toggle_button")
        ) {
            IconButton(onClick = onCycleTheme) {
                Icon(
                    imageVector = themeModeIcon(themeMode),
                    contentDescription = "Switch theme (${themeMode.label})",
                    tint = StudioAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppBrandMark(sizeDp = 36)
                Column {
                    Text(
                        text = "ReelCraft Admin",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioInk
                    )
                    Text(
                        text = "CONTROL PANEL LOCKED",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = StudioMono),
                        color = StudioInkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            StudioCard(
                borderColor = if (isCoolingDown || error != null) StudioDangerBorder else StudioBorder
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isCoolingDown) StudioDangerSoft else StudioBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCoolingDown) Icons.Filled.LockClock else Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = if (isCoolingDown) StudioDanger else StudioInk,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isCoolingDown) "Security Cooldown" else "Unlock Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isCoolingDown) {
                            "Too many wrong attempts. Try again in ${cooldownSeconds}s."
                        } else {
                            "Enter your ${lockType.displayName.lowercase()} to access ReelCraft Admin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCoolingDown) StudioDanger else StudioInkMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    StatusPill(
                        text = "SHA-256 SALTED · ${lockType.shortName.uppercase()}",
                        tone = if (isCoolingDown) PillTone.DANGER else PillTone.NEUTRAL
                    )

                    if (error != null && !isCoolingDown) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioDangerSoft,
                            border = BorderStroke(1.dp, StudioDangerBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = StudioDanger,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    when (lockType) {
                        LockType.PIN -> {
                            PinKeypad(
                                pin = pinInput,
                                enabled = !isCoolingDown,
                                isError = error != null && !isCoolingDown,
                                onPinChange = {
                                    pinInput = it
                                    if (error != null) onClearError()
                                },
                                onSubmit = { entered ->
                                    if (!onUnlockAttempt(entered)) {
                                        pinInput = ""
                                    }
                                }
                            )
                        }

                        LockType.PASSWORD -> {
                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = {
                                    passwordInput = it
                                    if (error != null) onClearError()
                                },
                                enabled = !isCoolingDown,
                                label = { Text("Admin Password") },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (passwordInput.isNotEmpty() && !isCoolingDown) {
                                            if (!onUnlockAttempt(passwordInput)) {
                                                passwordInput = ""
                                            }
                                        }
                                    }
                                ),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showPassword = !showPassword },
                                        modifier = Modifier.testTag("lock_password_eye_toggle")
                                    ) {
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
                                    .testTag("lock_password_input")
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            PrimaryStudioButton(
                                text = if (isCoolingDown) "Wait ${cooldownSeconds}s" else "Unlock Panel",
                                enabled = !isCoolingDown && passwordInput.isNotBlank(),
                                onClick = {
                                    if (!onUnlockAttempt(passwordInput)) {
                                        passwordInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_password_submit")
                            )
                        }

                        LockType.PATTERN -> {
                            Text(
                                text = "Draw your pattern to unlock",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioInkMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PatternLockCanvas(
                                enabled = !isCoolingDown,
                                isError = error != null && !isCoolingDown,
                                onPatternComplete = { pattern ->
                                    onUnlockAttempt(pattern)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = StudioInkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "5 wrong attempts trigger a 30s lockout",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioInkMuted
                        )
                    }
                }
            }
        }
    }
}
