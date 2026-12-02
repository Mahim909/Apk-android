package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppIconBadge
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle
import com.example.util.Formatters
import com.example.viewmodel.PulseUiState

@Composable
fun TelemetryScreen(
    state: PulseUiState,
    onRefreshTelemetry: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HardwareMonitorCard(state = state)
        }

        item {
            NetworkDetailsCard(
                state = state,
                onRefreshTelemetry = onRefreshTelemetry,
                onRequestLocation = onRequestLocation
            )
        }

        item {
            DataBreakdownCard(
                state = state,
                onRequestUsageAccess = onRequestUsageAccess
            )
        }

        item {
            DeviceHardwareCard(state = state)
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HardwareMonitorCard(state: PulseUiState) {
    val pulse = LocalPulseColors.current
    val device = state.deviceTelemetry

    val ramColor = when {
        device.ramUsedPercent >= 85 -> pulse.danger
        device.ramUsedPercent >= 65 -> pulse.warning
        else -> MaterialTheme.colorScheme.primary
    }

    val cpuColor = when {
        (device.cpuLoadPercent ?: 0) >= 75 -> pulse.danger
        (device.cpuLoadPercent ?: 0) >= 50 -> pulse.warning
        else -> pulse.wifiColor
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Live Hardware Telemetry", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Real RAM, CPU/GPU kernel metrics & thermal state",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pulse.textMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TelemetryGaugeTile(
                    title = "RAM USAGE",
                    percent = device.ramUsedPercent,
                    subtitle = device.ramSummaryText,
                    history = device.ramHistory,
                    accent = ramColor,
                    modifier = Modifier.weight(1f)
                )
                TelemetryGaugeTile(
                    title = "CPU LOAD",
                    percent = device.cpuLoadPercent,
                    subtitle = if (device.cpuLoadPercent != null) "Kernel CPU" else "OS Restricted",
                    history = device.cpuHistory,
                    accent = cpuColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pulse.surfaceElevated,
                border = BorderStroke(1.dp, pulse.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GPU Load: ${device.gpuLoadPercent?.let { "$it%" } ?: "Not exposed by driver"}",
                        style = PulseMonoStyle.copy(fontSize = 12.sp),
                        color = pulse.textMuted
                    )
                    Text(
                        text = "Thermal: ${device.thermalStatusLabel}",
                        style = PulseMonoStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryGaugeTile(
    title: String,
    percent: Int?,
    subtitle: String,
    history: List<Int>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current
    val safePercent = percent ?: 0
    val animatedSweep by animateFloatAsState(
        targetValue = (safePercent.coerceIn(0, 100) / 100f) * 240f,
        animationSpec = tween(550),
        label = "gauge_sweep"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = pulse.surfaceElevated,
        border = BorderStroke(1.dp, pulse.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = pulse.textMuted
            )

            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    val pad = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    drawArc(
                        color = pulse.trackBackground,
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (percent != null) {
                        drawArc(
                            color = accent,
                            startAngle = 150f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }
                Text(
                    text = if (percent != null) "$percent%" else "N/A",
                    style = PulseMonoStyle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = if (percent != null) accent else pulse.textMuted
                )
            }

            Text(
                text = subtitle,
                style = PulseMonoStyle.copy(fontSize = 11.sp),
                color = pulse.textMuted
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(pulse.trackBackground)
            ) {
                if (percent != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((percent / 100f).coerceIn(0.05f, 1f))
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                if (history.size >= 2) {
                    val path = Path()
                    val stepX = size.width / (history.size - 1).coerceAtLeast(1)
                    history.forEachIndexed { idx, value ->
                        val x = idx * stepX
                        val y = size.height - ((value.coerceIn(0, 100) / 100f) * size.height)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = accent.copy(alpha = 0.85f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkDetailsCard(
    state: PulseUiState,
    onRefreshTelemetry: () -> Unit,
    onRequestLocation: () -> Unit
) {
    val pulse = LocalPulseColors.current
    val net = state.networkTelemetry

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (net.transportType.contains("Mobile")) Icons.Rounded.CellTower else Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = pulse.wifiColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connected Network Details", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(
                    onClick = onRefreshTelemetry,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("refresh_network_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh network details")
                }
            }

            TelemetryRowItem(label = "Active Wi-Fi / SSID", value = net.ssid, accent = pulse.wifiColor)
            if (!state.permissions.hasLocationPermission && net.transportType == "Wi-Fi") {
                OutlinedButton(
                    onClick = onRequestLocation,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Grant Location Permission to Read SSID")
                }
            }
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            TelemetryRowItem(
                label = "Connection Status",
                value = "${net.connectionStatus} (${net.transportType})",
                accent = if (net.isOnline) pulse.success else pulse.warning
            )
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            TelemetryRowItem(label = "Local IP Address", value = net.localIp, mono = true)
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            TelemetryRowItem(
                label = "Public IP & Latency",
                value = if (net.pingMs != null) "${net.publicIp} • ${net.pingMs} ms" else net.publicIp,
                mono = true
            )
        }
    }
}

@Composable
private fun DataBreakdownCard(
    state: PulseUiState,
    onRequestUsageAccess: () -> Unit
) {
    val pulse = LocalPulseColors.current
    val topDataApps = state.apps.filter { it.totalDataMbToday > 0.01 }.sortedByDescending { it.totalDataMbToday }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Real Data Usage Today", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (state.permissions.hasUsageAccess) Formatters.formatDataGbOnly(state.totalDataMbToday) else "—",
                    style = PulseMonoStyle.copy(fontSize = 18.sp),
                    color = pulse.wifiColor
                )
            }

            if (!state.permissions.hasUsageAccess) {
                OutlinedButton(
                    onClick = onRequestUsageAccess,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Grant Usage Access to Read NetworkStats")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = pulse.wifiColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, pulse.wifiColor.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("WI-FI DATA", style = MaterialTheme.typography.labelMedium, color = pulse.wifiColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatDataGbOnly(state.totalWifiDeviceMb),
                                style = PulseMonoStyle.copy(fontSize = 17.sp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = pulse.mobileColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, pulse.mobileColor.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("MOBILE DATA", style = MaterialTheme.typography.labelMedium, color = pulse.mobileColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatDataGbOnly(state.totalMobileDeviceMb),
                                style = PulseMonoStyle.copy(fontSize = 17.sp)
                            )
                        }
                    }
                }

                if (topDataApps.isNotEmpty()) {
                    HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
                    topDataApps.take(10).forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppIconBadge(packageName = app.packageName, accentHex = app.accentHex, size = 32.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(app.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Wi-Fi ${Formatters.formatDataMb(app.wifiDataMbToday)} • Mobile ${Formatters.formatDataMb(app.mobileDataMbToday)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pulse.textMuted
                                    )
                                }
                            }
                            Text(
                                text = Formatters.formatDataMb(app.totalDataMbToday),
                                style = PulseMonoStyle.copy(fontSize = 13.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceHardwareCard(state: PulseUiState) {
    val pulse = LocalPulseColors.current
    val dev = state.deviceTelemetry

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
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Device Information", style = MaterialTheme.typography.titleLarge)
            }

            TelemetryRowItem(label = "Device Model", value = dev.deviceName)
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            TelemetryRowItem(label = "Operating System", value = dev.osVersion, mono = true)
            HorizontalDivider(color = pulse.cardBorder.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Battery Level", style = MaterialTheme.typography.bodyMedium, color = pulse.textMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (dev.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = if (dev.batteryPercent <= 20) pulse.danger else pulse.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${dev.batteryPercent}% ${if (dev.isCharging) "• Charging" else "• On Battery"}",
                        style = PulseMonoStyle.copy(fontSize = 13.sp),
                        color = if (dev.batteryPercent <= 20) pulse.danger else pulse.success
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryRowItem(
    label: String,
    value: String,
    mono: Boolean = false,
    accent: Color? = null
) {
    val pulse = LocalPulseColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = pulse.textMuted
        )
        Text(
            text = value,
            style = if (mono) PulseMonoStyle.copy(fontSize = 13.sp) else MaterialTheme.typography.titleMedium,
            color = accent ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
