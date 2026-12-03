package com.example.model

enum class AppCategory(val label: String) {
    APP("App"),
    GAME("Game")
}

enum class ExitReason(val label: String) {
    ACTIVE("Active Now"),
    USER_EXIT("Exited"),
    AUTO_LIMIT_EXIT("Auto-Exited (Limit)")
}

data class PermissionStatus(
    val hasUsageAccess: Boolean = false,
    val hasAccessibilityEnabled: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasBatteryOptimizationIgnored: Boolean = false,
    val hasDeviceAdminEnabled: Boolean = false
) {
    val allCoreGranted: Boolean
        get() = hasUsageAccess && hasAccessibilityEnabled && hasNotificationPermission
}

data class TrackedApp(
    val id: String,
    val name: String,
    val packageName: String,
    val uid: Int,
    val category: AppCategory,
    val accentHex: Long,
    val usageSecondsToday: Int,
    val wifiDataMbToday: Double,
    val mobileDataMbToday: Double,
    val dailyLimitSeconds: Int? = null,
    val isLocked: Boolean = false
) {
    val totalDataMbToday: Double
        get() = wifiDataMbToday + mobileDataMbToday

    val limitProgress: Float
        get() = if (dailyLimitSeconds != null && dailyLimitSeconds > 0) {
            (usageSecondsToday.toFloat() / dailyLimitSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val remainingSeconds: Int?
        get() = dailyLimitSeconds?.let { (it - usageSecondsToday).coerceAtLeast(0) }
}

data class SessionLog(
    val id: String,
    val appId: String,
    val appName: String,
    val category: AppCategory,
    val accentHex: Long,
    val startTimeMillis: Long,
    val endTimeMillis: Long?,
    val durationSeconds: Int,
    val dataUsedMb: Double?,
    val exitReason: ExitReason
)

data class NetworkTelemetry(
    val ssid: String,
    val connectionStatus: String,
    val transportType: String,
    val localIp: String,
    val publicIp: String,
    val pingMs: Int?,
    val isOnline: Boolean
)

data class DeviceTelemetry(
    val deviceName: String,
    val osVersion: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val cpuLoadPercent: Int?,
    val gpuLoadPercent: Int?,
    val ramUsedPercent: Int,
    val ramSummaryText: String,
    val thermalStatusLabel: String,
    val cpuHistory: List<Int>,
    val gpuHistory: List<Int>,
    val ramHistory: List<Int>
)

data class PinConfig(
    val pinCode: String = "1234",
    val pinLength: Int = 4,
    val lockOnLaunch: Boolean = true,
    val uninstallProtectionEnabled: Boolean = true
)

data class LimitNotice(
    val appId: String,
    val appName: String,
    val limitSeconds: Int,
    val sessionDurationSeconds: Int,
    val timestampMillis: Long
)

sealed interface PinProtectedAction {
    data object UnlockLaunch : PinProtectedAction
    data class OpenLimitEditor(val appId: String) : PinProtectedAction
    data class UnlockTimeLockedApp(val appId: String) : PinProtectedAction
    data object OpenPinSettings : PinProtectedAction
    data object ResetLimitsAndLocks : PinProtectedAction
    data object AuthorizeUninstall : PinProtectedAction
    data object ToggleUninstallProtection : PinProtectedAction
}

enum class MainTab {
    USAGE,
    TIMELINE,
    TELEMETRY,
    SETTINGS
}

enum class UsageFilter(val label: String) {
    ALL("All"),
    APPS("Apps"),
    GAMES("Games")
}
