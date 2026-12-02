package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PinConfig
import com.example.ui.components.PermissionSetupCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle
import com.example.viewmodel.PulseUiState

@Composable
fun SettingsScreen(
    state: PulseUiState,
    onToggleTheme: () -> Unit,
    onOpenPinSettings: () -> Unit,
    onLockNow: () -> Unit,
    onRequestClearLimits: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PermissionSetupCard(
                permissions = state.permissions,
                onRequestUsageAccess = onRequestUsageAccess,
                onRequestAccessibility = onRequestAccessibility,
                onRequestLocation = onRequestLocation,
                onRequestNotifications = onRequestNotifications,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pulse.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Theme & Display", style = MaterialTheme.typography.titleLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.isDarkTheme) "Dark Slate Mode" else "White / Light Mode",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Switch instantly between deep slate dark surfaces and clean white mode.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = pulse.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = state.isDarkTheme,
                            onCheckedChange = { onToggleTheme() },
                            modifier = Modifier.testTag("settings_theme_switch")
                        )
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pulse.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PIN Protection", style = MaterialTheme.typography.titleLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PIN Length", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                        Text(
                            text = "${state.pinConfig.pinLength}-digit",
                            style = PulseMonoStyle.copy(fontSize = 13.sp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lock on Launch", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                        Text(
                            text = if (state.pinConfig.lockOnLaunch) "Enabled" else "Disabled",
                            style = PulseMonoStyle.copy(fontSize = 13.sp),
                            color = if (state.pinConfig.lockOnLaunch) pulse.success else pulse.warning
                        )
                    }

                    HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenPinSettings,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("configure_pin_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Configure PIN")
                        }
                        OutlinedButton(
                            onClick = onLockNow,
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("settings_lock_now_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock Now")
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestClearLimits,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = pulse.danger),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("clear_limits_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear All Time Limits (PIN Protected)")
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, pulse.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = null,
                            tint = pulse.success
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("GitHub Actions APK Build", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Workflow included at .github/workflows/build-apk.yml. Push this repository to GitHub to automatically compile and download app-debug.apk from Actions Artifacts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pulse.textMuted
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun PinSettingsDialog(
    currentConfig: PinConfig,
    onDismiss: () -> Unit,
    onSave: (String, Int, Boolean) -> Unit
) {
    var pinLength by remember { mutableIntStateOf(currentConfig.pinLength) }
    var lockOnLaunch by remember { mutableStateOf(currentConfig.lockOnLaunch) }
    var newPin by remember { mutableStateOf(currentConfig.pinCode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Key, contentDescription = null) },
        title = { Text("Configure Security PIN", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = pinLength == 4,
                        onClick = {
                            pinLength = 4
                            newPin = newPin.take(4)
                        },
                        label = { Text("4-Digit PIN") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = pinLength == 6,
                        onClick = { pinLength = 6 },
                        label = { Text("6-Digit PIN") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(pinLength)
                        newPin = digits
                    },
                    label = { Text("Enter $pinLength-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Require PIN on app launch", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = lockOnLaunch,
                        onCheckedChange = { lockOnLaunch = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(newPin, pinLength, lockOnLaunch) },
                enabled = newPin.length == pinLength
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
