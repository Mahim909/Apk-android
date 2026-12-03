package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TrackedApp
import com.example.model.UsageFilter
import com.example.ui.components.AppIconBadge
import com.example.ui.components.CategoryPill
import com.example.ui.components.PermissionSetupCard
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle
import com.example.util.Formatters
import com.example.viewmodel.PulseUiState

@Composable
fun UsageScreen(
    state: PulseUiState,
    onSelectFilter: (UsageFilter) -> Unit,
    onOpenApp: (String) -> Unit,
    onSetLimitClick: (String) -> Unit,
    onUnlockAppClick: (String) -> Unit,
    onViewAppTimeline: (String) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current
    val totalSeconds = state.totalScreenSecondsToday.coerceAtLeast(1)
    val apps = state.sortedApps
    val showPermissionBanner = !state.permissions.hasUsageAccess ||
        !state.permissions.hasAccessibilityEnabled ||
        !state.permissions.hasNotificationPermission ||
        !state.permissions.hasBatteryOptimizationIgnored

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showPermissionBanner) {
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
        }

        item {
            UsageHeroSummaryCard(state = state)
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Top Usage Ranking",
                    style = MaterialTheme.typography.titleLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UsageFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.usageFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("usage_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (!state.permissions.hasUsageAccess) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pulse.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueryStats,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Waiting for Usage Access",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap Grant above to allow Android UsageStatsManager access and load real app screen time and network usage.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pulse.textMuted
                        )
                    }
                }
            }
        } else if (apps.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pulse.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = pulse.textMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No App Usage Recorded Yet Today",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Open any installed app or game on your device and return here to inspect real screen time and data consumption.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pulse.textMuted
                        )
                    }
                }
            }
        } else {
            itemsIndexed(apps, key = { _, app -> app.id }) { index, app ->
                val sharePercent = (app.usageSecondsToday.toFloat() / totalSeconds.toFloat()) * 100f
                val isActive = state.activeForegroundPackage == app.packageName
                RankedAppCard(
                    rank = index + 1,
                    app = app,
                    sharePercent = sharePercent,
                    isActive = isActive,
                    onOpenApp = { onOpenApp(app.packageName) },
                    onSetLimit = { onSetLimitClick(app.id) },
                    onUnlock = { onUnlockAppClick(app.id) },
                    onViewTimeline = { onViewAppTimeline(app.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun UsageHeroSummaryCard(state: PulseUiState) {
    val pulse = LocalPulseColors.current
    val topApp = state.apps.maxByOrNull { it.usageSecondsToday }
    val wifiShare = if (state.totalDataMbToday > 0) {
        (state.totalWifiDeviceMb / state.totalDataMbToday).toFloat().coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, pulse.cardBorder),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SCREEN TIME TODAY",
                                style = MaterialTheme.typography.labelMedium,
                                color = pulse.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.permissions.hasUsageAccess) {
                                Formatters.formatDuration(state.totalScreenSecondsToday)
                            } else "—",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = PulseMonoStyle.fontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DataUsage,
                                contentDescription = null,
                                tint = pulse.wifiColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "DATA TODAY",
                                style = MaterialTheme.typography.labelMedium,
                                color = pulse.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (state.permissions.hasUsageAccess) {
                                Formatters.formatDataGbOnly(state.totalDataMbToday)
                            } else "—",
                            style = PulseMonoStyle.copy(fontSize = 22.sp),
                            color = pulse.wifiColor
                        )
                    }
                }

                // Wi-Fi vs Mobile Data Split Bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (state.totalDataMbToday > 0) pulse.mobileColor.copy(alpha = 0.75f)
                                else pulse.trackBackground
                            )
                    ) {
                        if (state.totalDataMbToday > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(wifiShare)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(pulse.wifiColor)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Wi-Fi: ${Formatters.formatDataGbOnly(state.totalWifiDeviceMb)}",
                            style = PulseMonoStyle.copy(fontSize = 12.sp),
                            color = pulse.wifiColor
                        )
                        Text(
                            text = "Mobile: ${Formatters.formatDataGbOnly(state.totalMobileDeviceMb)}",
                            style = PulseMonoStyle.copy(fontSize = 12.sp),
                            color = pulse.mobileColor
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulse.surfaceElevated,
                    border = BorderStroke(1.dp, pulse.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (topApp != null) "Most Used: ${topApp.name}" else "Device: ${state.deviceTelemetry.deviceName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "RAM ${state.deviceTelemetry.ramUsedPercent}% • Bat ${state.deviceTelemetry.batteryPercent}%",
                            style = PulseMonoStyle.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RankedAppCard(
    rank: Int,
    app: TrackedApp,
    sharePercent: Float,
    isActive: Boolean,
    onOpenApp: () -> Unit,
    onSetLimit: () -> Unit,
    onUnlock: () -> Unit,
    onViewTimeline: () -> Unit
) {
    val pulse = LocalPulseColors.current
    val accent = Color(app.accentHex)
    val animatedShare by animateFloatAsState(
        targetValue = (sharePercent / 100f).coerceIn(0.02f, 1f),
        animationSpec = tween(450),
        label = "usage_share"
    )

    val borderColor = when {
        app.isLocked -> pulse.danger.copy(alpha = 0.65f)
        isActive -> MaterialTheme.colorScheme.primary
        else -> pulse.cardBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .testTag("app_card_${app.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isActive || app.isLocked) 1.4.dp else 1.dp, borderColor),
        tonalElevation = if (isActive) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "#$rank",
                        style = PulseMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = if (rank == 1) MaterialTheme.colorScheme.primary else pulse.textMuted,
                        modifier = Modifier.width(28.dp)
                    )
                    AppIconBadge(packageName = app.packageName, accentHex = app.accentHex, size = 44.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            CategoryPill(category = app.category)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = Formatters.formatDataMb(app.totalDataMbToday),
                                style = PulseMonoStyle.copy(fontSize = 12.sp),
                                color = pulse.textMuted
                            )
                            if (app.isLocked) {
                                Text(
                                    text = "• TIME-LOCKED",
                                    style = PulseMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = pulse.danger
                                )
                            } else if (isActive) {
                                Text(
                                    text = "• FOREGROUND",
                                    style = PulseMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = pulse.success
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatDuration(app.usageSecondsToday),
                        style = PulseMonoStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.formatPercent(sharePercent),
                        style = PulseMonoStyle.copy(fontSize = 12.sp),
                        color = accent
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(pulse.trackBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedShare)
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent, accent.copy(alpha = 0.7f))
                            )
                        )
                )
            }

            if (app.dailyLimitSeconds != null) {
                val limitColor = when {
                    app.isLocked -> pulse.danger
                    app.limitProgress >= 0.85f -> pulse.warning
                    else -> pulse.success
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (app.isLocked) {
                            "Daily Limit (${Formatters.formatDuration(app.dailyLimitSeconds)}) Reached"
                        } else {
                            "Limit: ${Formatters.formatDuration(app.usageSecondsToday)} / ${Formatters.formatDuration(app.dailyLimitSeconds)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = limitColor
                    )
                    if (!app.isLocked && app.remainingSeconds != null) {
                        Text(
                            text = "${Formatters.formatDuration(app.remainingSeconds!!)} left",
                            style = PulseMonoStyle.copy(fontSize = 11.sp),
                            color = limitColor
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (app.isLocked) {
                    Button(
                        onClick = onUnlock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = pulse.danger,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(40.dp)
                            .testTag("unlock_app_${app.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Unlock (PIN)", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onOpenApp,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("open_app_${app.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Open App", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onSetLimit,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("set_limit_${app.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = if (app.dailyLimitSeconds != null) Icons.Rounded.Timer else Icons.Rounded.Lock,
                        contentDescription = "Set Limit with PIN",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Limit", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onViewTimeline,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("view_logs_${app.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = "View Session History", modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
