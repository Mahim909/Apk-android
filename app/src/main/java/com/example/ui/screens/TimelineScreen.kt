package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExitReason
import com.example.model.SessionLog
import com.example.ui.components.AppIconBadge
import com.example.ui.components.CategoryPill
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle
import com.example.util.Formatters
import com.example.viewmodel.PulseUiState

@Composable
fun TimelineScreen(
    state: PulseUiState,
    onSelectAppFilter: (String?) -> Unit,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = LocalPulseColors.current
    val filteredSessions = if (state.timelineAppFilterId == null) {
        state.sessions
    } else {
        state.sessions.filter { it.appId == state.timelineAppFilterId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Real Session Timeline",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "App open & exit timestamps (${Formatters.localTimeZoneLabel()})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pulse.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${filteredSessions.size} logs",
                            style = PulseMonoStyle.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                if (state.apps.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.timelineAppFilterId == null,
                            onClick = { onSelectAppFilter(null) },
                            label = { Text("All Apps") },
                            modifier = Modifier.testTag("timeline_filter_all")
                        )
                        state.apps.forEach { app ->
                            FilterChip(
                                selected = state.timelineAppFilterId == app.id,
                                onClick = { onSelectAppFilter(app.id) },
                                label = { Text(app.name) },
                                modifier = Modifier.testTag("timeline_filter_${app.id}")
                            )
                        }
                    }
                }
            }
        }

        if (!state.permissions.hasUsageAccess) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(vertical = 12.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, pulse.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueryStats,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("Usage Access Required", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Grant Usage Access in Android Settings to view exact entry, exit, and duration history for apps on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pulse.textMuted
                        )
                        Button(onClick = onRequestUsageAccess) {
                            Text("Grant Usage Access")
                        }
                    }
                }
            }
        } else if (filteredSessions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(vertical = 12.dp),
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
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = pulse.textMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No sessions logged yet today", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Android UsageEvents will appear here as you switch between apps.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pulse.textMuted
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredSessions, key = { _, item -> item.id }) { index, session ->
                TimelineSessionRow(
                    session = session,
                    isLast = index == filteredSessions.lastIndex
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TimelineSessionRow(
    session: SessionLog,
    isLast: Boolean
) {
    val pulse = LocalPulseColors.current
    val statusColor = when (session.exitReason) {
        ExitReason.ACTIVE -> pulse.success
        ExitReason.AUTO_LIMIT_EXIT -> pulse.danger
        ExitReason.USER_EXIT -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .background(pulse.cardBorder)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                if (session.exitReason == ExitReason.ACTIVE || session.exitReason == ExitReason.AUTO_LIMIT_EXIT) 1.2.dp else 1.dp,
                if (session.exitReason == ExitReason.USER_EXIT) pulse.cardBorder else statusColor.copy(alpha = 0.55f)
            )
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
                        AppIconBadge(packageName = session.appId, accentHex = session.accentHex, size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(session.appName, style = MaterialTheme.typography.titleMedium)
                                CategoryPill(category = session.category)
                            }
                            Text(
                                text = session.exitReason.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColor
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Formatters.formatDuration(session.durationSeconds),
                            style = PulseMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = pulse.surfaceElevated
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Login,
                                contentDescription = null,
                                tint = pulse.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Column {
                                Text(
                                    text = "ENTERED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pulse.textMuted
                                )
                                Text(
                                    text = Formatters.formatTimeOfDay(session.startTimeMillis),
                                    style = PulseMonoStyle.copy(fontSize = 11.sp)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = null,
                                tint = if (session.exitReason == ExitReason.AUTO_LIMIT_EXIT) pulse.danger else pulse.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (session.endTimeMillis == null) "STATUS" else "EXITED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pulse.textMuted
                                )
                                Text(
                                    text = session.endTimeMillis?.let { Formatters.formatTimeOfDay(it) } ?: "Active Now",
                                    style = PulseMonoStyle.copy(fontSize = 11.sp),
                                    color = if (session.endTimeMillis == null) pulse.success else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
