package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppCategory
import com.example.model.LimitNotice
import com.example.model.PermissionStatus
import com.example.model.TrackedApp
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle
import com.example.util.AppIconCache
import com.example.util.Formatters

@Composable
fun AppIconBadge(
    packageName: String,
    accentHex: Long,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val realIcon = remember(packageName) { AppIconCache.getAppIcon(context, packageName) }
    val accent = Color(accentHex)

    if (realIcon != null) {
        Image(
            bitmap = realIcon,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.10f))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
fun CategoryPill(category: AppCategory, modifier: Modifier = Modifier) {
    val pulse = LocalPulseColors.current
    val tint = if (category == AppCategory.GAME) pulse.gameTag else pulse.appTag
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
    ) {
        Text(
            text = category.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = tint,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PulseTopBar(
    isDarkTheme: Boolean,
    accessibilityActive: Boolean,
    onRefresh: () -> Unit,
    onToggleTheme: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "PulseGuard Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "PulseGuard",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (accessibilityActive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                LiveGuardBadge()
                            }
                        }
                        Text(
                            text = "Real Usage & Telemetry",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pulse.textMuted
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("top_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh real device data",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onLockNow,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("lock_dashboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock Dashboard with PIN",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("theme_toggle_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to White Mode" else "Switch to Dark Mode",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isDarkTheme) "White" else "Dark",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            HorizontalDivider(color = pulse.cardBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun LiveGuardBadge() {
    val pulse = LocalPulseColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "guard_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Surface(
        color = pulse.success.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, pulse.success.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(pulse.success.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "GUARD",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pulse.success
            )
        }
    }
}

@Composable
fun PermissionSetupCard(
    permissions: PermissionStatus,
    onRequestUsageAccess: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestBatteryOptimization: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Android Permissions Required",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Grant system permissions below for real app screen time, data usage, notifications, and 24/7 background limit & uninstall protection.",
                style = MaterialTheme.typography.bodyMedium,
                color = pulse.textMuted
            )

            PermissionRow(
                icon = Icons.Rounded.QueryStats,
                title = "Usage Access",
                description = "Reads real app screen time, entry/exit logs & Wi-Fi/Mobile bytes",
                granted = permissions.hasUsageAccess,
                onGrant = onRequestUsageAccess,
                testTag = "grant_usage_access_button"
            )
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            PermissionRow(
                icon = Icons.Rounded.AccessibilityNew,
                title = "Accessibility Service",
                description = "Auto-exits apps at limit & blocks unauthorized uninstallation",
                granted = permissions.hasAccessibilityEnabled,
                onGrant = onRequestAccessibility,
                testTag = "grant_accessibility_button"
            )
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            PermissionRow(
                icon = Icons.Rounded.Notifications,
                title = "Notifications (Android 13+)",
                description = "Posts high-priority alerts immediately when a limit expires",
                granted = permissions.hasNotificationPermission,
                onGrant = onRequestNotifications,
                testTag = "grant_notifications_button"
            )
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            PermissionRow(
                icon = Icons.Rounded.Shield,
                title = "Ignore Battery Optimization",
                description = "Keeps the background limit monitor active 24/7 without OS sleep",
                granted = permissions.hasBatteryOptimizationIgnored,
                onGrant = onRequestBatteryOptimization,
                testTag = "grant_battery_opt_button"
            )
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            PermissionRow(
                icon = Icons.Rounded.LocationOn,
                title = "Location Access (Wi-Fi SSID)",
                description = "Required by Android 10+ to display active Wi-Fi network name",
                granted = permissions.hasLocationPermission,
                onGrant = onRequestLocation,
                testTag = "grant_location_button"
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onGrant: () -> Unit,
    testTag: String
) {
    val pulse = LocalPulseColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) pulse.success else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelMedium,
                    color = pulse.textMuted
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = pulse.success.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, pulse.success.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Granted",
                        tint = pulse.success,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Granted",
                        style = MaterialTheme.typography.labelLarge,
                        color = pulse.success
                    )
                }
            }
        } else {
            Button(
                onClick = onGrant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag(testTag),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Text("Grant", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun StatusBannerStrip(
    message: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = message != null) {
        if (message != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LimitReachedNoticeModal(
    notice: LimitNotice,
    onAcknowledge: () -> Unit,
    onUnlockWithPin: () -> Unit
) {
    val pulse = LocalPulseColors.current
    AlertDialog(
        onDismissRequest = onAcknowledge,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(pulse.danger.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TimerOff,
                    contentDescription = "Time Limit Expired",
                    tint = pulse.danger,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Time Limit Reached • Auto-Exited",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${notice.appName} reached its daily limit of ${Formatters.formatDuration(notice.limitSeconds)}.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulse.danger.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, pulse.danger.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Action Executed: App Exited & Locked",
                            style = MaterialTheme.typography.labelLarge,
                            color = pulse.danger
                        )
                        Text(
                            text = "Timestamp: ${Formatters.formatTimeOfDay(notice.timestampMillis)}",
                            style = PulseMonoStyle.copy(fontSize = 12.sp)
                        )
                        Text(
                            text = "Usage Today: ${Formatters.formatDuration(notice.sessionDurationSeconds)}",
                            style = PulseMonoStyle.copy(fontSize = 12.sp)
                        )
                    }
                }
                Text(
                    text = "${notice.appName} is now Time-Locked until tomorrow or unlocked with your PIN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = pulse.textMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAcknowledge,
                modifier = Modifier.testTag("acknowledge_limit_notice_button")
            ) {
                Text("OK, Got It")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onUnlockWithPin,
                modifier = Modifier.testTag("unlock_from_notice_button")
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Unlock with PIN")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimitEditorDialog(
    app: TrackedApp,
    onDismiss: () -> Unit,
    onSaveLimit: (Int?) -> Unit
) {
    val initialMins = ((app.dailyLimitSeconds ?: 7200) / 60).coerceAtLeast(15)
    var hours by remember(app.id) { mutableIntStateOf(initialMins / 60) }
    var minutes by remember(app.id) { mutableIntStateOf(initialMins % 60) }

    val presets = listOf(15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { AppIconBadge(packageName = app.packageName, accentHex = app.accentHex, size = 48.dp) },
        title = {
            Text(
                text = "Daily Limit • ${app.name}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Used today: ${Formatters.formatDuration(app.usageSecondsToday)}. When Accessibility Guard is active, the app will auto-exit when this limit is reached.",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (totalM, label) ->
                        val selected = (hours * 60 + minutes) == totalM
                        FilterChip(
                            selected = selected,
                            onClick = {
                                hours = totalM / 60
                                minutes = totalM % 60
                            },
                            label = { Text(label, style = PulseMonoStyle.copy(fontSize = 12.sp)) }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeStepper(
                            label = "Hours",
                            value = hours,
                            onDecrement = { if (hours > 0) hours-- },
                            onIncrement = { if (hours < 12) hours++ }
                        )
                        Text(":", style = MaterialTheme.typography.headlineMedium)
                        TimeStepper(
                            label = "Minutes",
                            value = minutes,
                            onDecrement = {
                                minutes = if (minutes >= 5) minutes - 5 else 55
                            },
                            onIncrement = {
                                minutes = (minutes + 5) % 60
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val totalSeconds = (hours * 3600) + (minutes * 60)
            Button(
                onClick = { onSaveLimit(totalSeconds.coerceAtLeast(60)) },
                enabled = totalSeconds >= 60,
                modifier = Modifier.testTag("save_limit_button")
            ) {
                Text("Save Limit")
            }
        },
        dismissButton = {
            Row {
                if (app.dailyLimitSeconds != null) {
                    TextButton(onClick = { onSaveLimit(null) }) {
                        Text("Remove", color = LocalPulseColors.current.danger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
private fun TimeStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = value.toString().padStart(2, '0'),
                style = PulseMonoStyle.copy(fontSize = 22.sp)
            )
            IconButton(onClick = onIncrement, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
fun UnlockLockedAppDialog(
    app: TrackedApp,
    onDismiss: () -> Unit,
    onUnlockWithExtension: (Int?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.HourglassEmpty,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text("Unlock ${app.name}", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PIN verified. Choose how much extra time to grant today:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = { onUnlockWithExtension(15) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Grant +15 Minutes") }
                FilledTonalButton(
                    onClick = { onUnlockWithExtension(30) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Grant +30 Minutes") }
                FilledTonalButton(
                    onClick = { onUnlockWithExtension(60) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Grant +1 Hour") }
                OutlinedButton(
                    onClick = { onUnlockWithExtension(null) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clear Limit for Today") }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
