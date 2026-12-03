package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PinProtectedAction
import com.example.ui.theme.LocalPulseColors
import com.example.ui.theme.PulseMonoStyle

@Composable
fun PinLockScreen(
    pinLength: Int,
    errorMessage: String?,
    onSubmitPin: (String) -> Unit
) {
    val pulse = LocalPulseColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        RoundedCornerShape(20.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "PulseGuard PIN Lock",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "PulseGuard Locked",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enter your $pinLength-digit security PIN to access usage analytics, time limits & telemetry.",
                style = MaterialTheme.typography.bodyMedium,
                color = pulse.textMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "PIN Masked • $pinLength-Digit Security",
                    style = PulseMonoStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            PinKeypadBody(
                pinLength = pinLength,
                errorMessage = errorMessage,
                onSubmitPin = onSubmitPin
            )
        }
    }
}

@Composable
fun PinPromptDialog(
    action: PinProtectedAction,
    pinLength: Int,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmitPin: (String) -> Unit
) {
    val pulse = LocalPulseColors.current
    val (title, subtitle) = when (action) {
        is PinProtectedAction.OpenLimitEditor ->
            "PIN Required for App Limit" to "Enter your $pinLength-digit PIN to configure daily screen time limits."
        is PinProtectedAction.UnlockTimeLockedApp ->
            "Unlock Time-Locked App" to "Enter your $pinLength-digit PIN to override the time limit."
        is PinProtectedAction.OpenPinSettings ->
            "Security Settings" to "Enter your current $pinLength-digit PIN to modify PIN settings."
        is PinProtectedAction.ResetLimitsAndLocks ->
            "Clear All Limits" to "Enter your $pinLength-digit PIN to remove all daily app limits and locks."
        is PinProtectedAction.AuthorizeUninstall ->
            "Authorize Uninstall / Admin" to "Enter your $pinLength-digit PIN to allow uninstalling or disabling Device Admin for 60 seconds."
        is PinProtectedAction.ToggleUninstallProtection ->
            "Uninstall Protection" to "Enter your $pinLength-digit PIN to change Uninstall Protection settings."
        is PinProtectedAction.UnlockLaunch ->
            "Unlock PulseGuard" to "Enter your $pinLength-digit PIN."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, pulse.cardBorder),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(title, style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close PIN dialog")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = pulse.textMuted,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                PinKeypadBody(
                    pinLength = pinLength,
                    errorMessage = errorMessage,
                    onSubmitPin = onSubmitPin
                )
            }
        }
    }
}

@Composable
fun PinKeypadBody(
    pinLength: Int,
    errorMessage: String?,
    onSubmitPin: (String) -> Unit
) {
    val pulse = LocalPulseColors.current
    var entered by remember(pinLength) { mutableStateOf("") }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            entered = ""
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Strictly masked PIN dots — entered digits are never shown in plain text
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pinLength) { index ->
                val filled = index < entered.length
                val dotColor = when {
                    errorMessage != null && entered.isEmpty() -> pulse.danger
                    filled -> MaterialTheme.colorScheme.primary
                    else -> pulse.cardBorder
                }
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) dotColor else dotColor.copy(alpha = 0.25f))
                        .border(1.5.dp, dotColor, CircleShape)
                )
            }
        }

        AnimatedVisibility(visible = errorMessage != null) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = pulse.danger,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CLR", "0", "DEL")
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { key ->
                        PinKeyButton(
                            label = key,
                            onClick = {
                                when (key) {
                                    "CLR" -> entered = ""
                                    "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                    else -> {
                                        if (entered.length < pinLength) {
                                            val next = entered + key
                                            entered = next
                                            if (next.length == pinLength) {
                                                onSubmitPin(next)
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    onClick: () -> Unit
) {
    val pulse = LocalPulseColors.current
    val isAction = label == "CLR" || label == "DEL"
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isAction) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(1.dp, pulse.cardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        if (label == "DEL") {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                tint = MaterialTheme.colorScheme.onSurface
            )
        } else if (label == "CLR") {
            Text(
                text = "Clear",
                style = MaterialTheme.typography.labelLarge,
                color = pulse.textMuted
            )
        } else {
            Text(
                text = label,
                style = PulseMonoStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
