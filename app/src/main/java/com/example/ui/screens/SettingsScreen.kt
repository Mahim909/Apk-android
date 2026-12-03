package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PinConfig
import com.example.ui.components.PermissionSetupCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle
import com.example.viewmodel.PulseUiState

@OptIn(ExperimentalLayoutApi::class)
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
    onRequestBatteryOptimization: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onTestNotification: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onOpenDeviceAdminSettings: () -> Unit,
    onRequestToggleUninstallProtection: () -> Unit,
    onRequestAuthorizeUninstall: () -> Unit,
    onRevokeUninstallAccess: () -> Unit,
    onOpenDeveloperEmail: (String) -> Unit,
    onDeveloperEmailCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current
    val clipboard = LocalClipboardManager.current
    val devName = stringResource(R.string.developer_name)
    val devEmail = stringResource(R.string.developer_email)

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
                onRequestBatteryOptimization = onRequestBatteryOptimization,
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
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("24/7 Background Monitor & Alerts", style = MaterialTheme.typography.titleLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Foreground Monitor", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                        Text(
                            text = if (state.isBackgroundServiceRunning) "Running 24/7" else "Starting...",
                            style = PulseMonoStyle.copy(fontSize = 13.sp),
                            color = if (state.isBackgroundServiceRunning) pulse.success else pulse.warning
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Battery Optimization", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                        Text(
                            text = if (state.permissions.hasBatteryOptimizationIgnored) "Unrestricted" else "Restricted",
                            style = PulseMonoStyle.copy(fontSize = 13.sp),
                            color = if (state.permissions.hasBatteryOptimizationIgnored) pulse.success else pulse.warning
                        )
                    }

                    Text(
                        text = "On Xiaomi / MIUI / HyperOS devices, disable battery optimization and enable Autostart in App Info so limit checking and notifications never sleep in the background.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pulse.textMuted
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTestNotification,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("test_notification_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Notification")
                        }
                        FilledTonalButton(
                            onClick = onRequestBatteryOptimization,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("battery_opt_helper_button")
                        ) {
                            Icon(Icons.Rounded.BatterySaver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ignore Battery Opt")
                        }
                        OutlinedButton(
                            onClick = onOpenAppInfo,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("open_app_info_button")
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("App Info / Autostart")
                        }
                        OutlinedButton(
                            onClick = onOpenNotificationSettings,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("open_notif_settings_button")
                        ) {
                            Text("Notification Settings")
                        }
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
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uninstall Protection", style = MaterialTheme.typography.titleLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PIN Guard on Uninstall Screens", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Requires Accessibility Service. Intercepts Package Installer & Settings uninstall prompts with your PIN.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = pulse.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = state.pinConfig.uninstallProtectionEnabled,
                            onCheckedChange = { onRequestToggleUninstallProtection() },
                            modifier = Modifier.testTag("uninstall_protection_switch")
                        )
                    }

                    HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("OS Device Admin Lock", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                        Text(
                            text = if (state.permissions.hasDeviceAdminEnabled) "Protected (Active)" else "Not Enabled",
                            style = PulseMonoStyle.copy(fontSize = 13.sp),
                            color = if (state.permissions.hasDeviceAdminEnabled) pulse.success else pulse.warning
                        )
                    }

                    Text(
                        text = if (state.permissions.hasDeviceAdminEnabled) {
                            "Device Admin prevents Android from uninstalling PulseGuard. To uninstall intentionally: tap 'Authorize Uninstall (PIN)' below, then deactivate Device Admin."
                        } else {
                            "Enable Device Admin for OS-level uninstall blocking even if Accessibility is turned off."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = pulse.textMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!state.permissions.hasDeviceAdminEnabled) {
                            Button(
                                onClick = onEnableDeviceAdmin,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("enable_device_admin_button")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enable Device Admin")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenDeviceAdminSettings,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("device_admin_settings_button")
                            ) {
                                Text("Device Admin Settings")
                            }
                        }

                        if (state.uninstallBypassRemainingSeconds > 0) {
                            FilledTonalButton(
                                onClick = onRevokeUninstallAccess,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("revoke_uninstall_button")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Re-Lock (${state.uninstallBypassRemainingSeconds}s)")
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onRequestAuthorizeUninstall,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("authorize_uninstall_button")
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unlock Uninstall (PIN)")
                            }
                        }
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
                            text = "${state.pinConfig.pinLength}-digit (Masked)",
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Developer / About", style = MaterialTheme.typography.titleLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Developer Name", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                        Text(
                            text = devName,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDeveloperEmail(devEmail) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = "Developer Email",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Email", style = MaterialTheme.typography.labelMedium, color = pulse.textMuted)
                                Text(
                                    text = devEmail,
                                    style = PulseMonoStyle.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(devEmail))
                                onDeveloperEmailCopied()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("copy_developer_email_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy developer email",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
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
    var newPin by remember { mutableStateOf("") }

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
                    label = { Text("Enter new $pinLength-digit PIN") },
                    placeholder = { Text("•".repeat(pinLength)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(mask = '•'),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_settings_input")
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
                enabled = newPin.length == pinLength,
                modifier = Modifier.testTag("save_pin_settings_button")
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
