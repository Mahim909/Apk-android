package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceTelemetryProvider
import com.example.data.PulseRepository
import com.example.data.RealUsageDataSource
import com.example.model.AppCategory
import com.example.model.DeviceTelemetry
import com.example.model.LimitNotice
import com.example.model.MainTab
import com.example.model.NetworkTelemetry
import com.example.model.PermissionStatus
import com.example.model.PinConfig
import com.example.model.PinProtectedAction
import com.example.model.SessionLog
import com.example.model.TrackedApp
import com.example.model.UsageFilter
import com.example.service.LimitNotificationHelper
import com.example.service.PulseAccessibilityService
import com.example.service.PulseDeviceAdminReceiver
import com.example.service.PulseMonitorService
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PulseUiState(
    val isDarkTheme: Boolean = true,
    val selectedTab: MainTab = MainTab.USAGE,
    val usageFilter: UsageFilter = UsageFilter.ALL,
    val timelineAppFilterId: String? = null,
    val permissions: PermissionStatus = PermissionStatus(),
    val isBackgroundServiceRunning: Boolean = false,
    val uninstallBypassRemainingSeconds: Int = 0,
    val apps: List<TrackedApp> = emptyList(),
    val sessions: List<SessionLog> = emptyList(),
    val totalWifiDeviceMb: Double = 0.0,
    val totalMobileDeviceMb: Double = 0.0,
    val activeForegroundPackage: String? = null,
    val pinConfig: PinConfig = PinConfig(),
    val isAppLockedOnEntry: Boolean = true,
    val pendingPinAction: PinProtectedAction? = null,
    val pinErrorMessage: String? = null,
    val limitEditorAppId: String? = null,
    val unlockDialogAppId: String? = null,
    val showPinSettingsSheet: Boolean = false,
    val activeLimitNotice: LimitNotice? = null,
    val bannerMessage: String? = null,
    val isRefreshing: Boolean = false,
    val networkTelemetry: NetworkTelemetry = NetworkTelemetry(
        ssid = "Checking...",
        connectionStatus = "Checking...",
        transportType = "Checking...",
        localIp = "—",
        publicIp = "—",
        pingMs = null,
        isOnline = false
    ),
    val deviceTelemetry: DeviceTelemetry = DeviceTelemetry(
        deviceName = "",
        osVersion = "",
        batteryPercent = 0,
        isCharging = false,
        cpuLoadPercent = null,
        gpuLoadPercent = null,
        ramUsedPercent = 0,
        ramSummaryText = "—",
        thermalStatusLabel = "—",
        cpuHistory = emptyList(),
        gpuHistory = emptyList(),
        ramHistory = emptyList()
    )
) {
    val totalScreenSecondsToday: Int
        get() = apps.sumOf { it.usageSecondsToday }

    val totalDataMbToday: Double
        get() = totalWifiDeviceMb + totalMobileDeviceMb

    val sortedApps: List<TrackedApp>
        get() = apps
            .filter {
                when (usageFilter) {
                    UsageFilter.ALL -> true
                    UsageFilter.APPS -> it.category == AppCategory.APP
                    UsageFilter.GAMES -> it.category == AppCategory.GAME
                }
            }
            .sortedByDescending { it.usageSecondsToday }
}

class PulseViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = PulseRepository(appContext)
    private val usageDataSource = RealUsageDataSource(appContext)
    private val telemetryProvider = DeviceTelemetryProvider(appContext)

    private val _uiState = MutableStateFlow(PulseUiState())
    val uiState: StateFlow<PulseUiState> = _uiState.asStateFlow()

    init {
        LimitNotificationHelper.ensureChannel(appContext)
        PulseMonitorService.start(appContext)

        val isDark = repository.loadDarkTheme()
        val pinConfig = repository.loadPinConfig()
        val (battery, charging) = telemetryProvider.readBatteryStatus()
        val hw = telemetryProvider.readHardwareSample()

        _uiState.update {
            it.copy(
                isDarkTheme = isDark,
                pinConfig = pinConfig,
                isAppLockedOnEntry = pinConfig.lockOnLaunch,
                pendingPinAction = if (pinConfig.lockOnLaunch) PinProtectedAction.UnlockLaunch else null,
                permissions = readPermissionStatus(),
                isBackgroundServiceRunning = PulseMonitorService.isRunning.value,
                uninstallBypassRemainingSeconds = repository.remainingUninstallBypassSeconds(),
                deviceTelemetry = it.deviceTelemetry.copy(
                    deviceName = telemetryProvider.getDeviceName(),
                    osVersion = telemetryProvider.getOsVersion(),
                    batteryPercent = battery,
                    isCharging = charging,
                    cpuLoadPercent = hw.cpuLoadPercent,
                    gpuLoadPercent = hw.gpuLoadPercent,
                    ramUsedPercent = hw.ramUsedPercent,
                    ramSummaryText = hw.ramSummaryText,
                    thermalStatusLabel = hw.thermalStatusLabel,
                    ramHistory = listOf(hw.ramUsedPercent)
                )
            )
        }

        refreshAll(includeNetwork = true)
        startRealtimeSyncLoop()
    }

    fun readPermissionStatus(): PermissionStatus {
        val hasUsage = usageDataSource.hasUsageAccessPermission()
        val hasAccessibility = usageDataSource.hasAccessibilityServiceEnabled()
        val hasLocation = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val powerManager = appContext.getSystemService(PowerManager::class.java)
        val hasBatteryOptIgnored = powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false
        val hasDeviceAdmin = PulseDeviceAdminReceiver.isAdminActive(appContext)

        return PermissionStatus(
            hasUsageAccess = hasUsage,
            hasAccessibilityEnabled = hasAccessibility,
            hasLocationPermission = hasLocation,
            hasNotificationPermission = hasNotifications,
            hasBatteryOptimizationIgnored = hasBatteryOptIgnored,
            hasDeviceAdminEnabled = hasDeviceAdmin
        )
    }

    fun onPermissionOrResumeUpdate() {
        PulseMonitorService.start(appContext)
        refreshAll(includeNetwork = true)
    }

    fun onUninstallGuardTriggeredFromSystem() {
        _uiState.update { state ->
            if (state.isAppLockedOnEntry) {
                state.copy(
                    pendingPinAction = PinProtectedAction.UnlockLaunch,
                    pinErrorMessage = "Uninstall blocked. Enter PIN to unlock PulseGuard."
                )
            } else {
                state.copy(
                    selectedTab = MainTab.SETTINGS,
                    pendingPinAction = PinProtectedAction.AuthorizeUninstall,
                    pinErrorMessage = null,
                    bannerMessage = "Uninstall attempt blocked. Verify PIN to authorize uninstall."
                )
            }
        }
    }

    fun refreshAll(includeNetwork: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val perms = readPermissionStatus()
            val limits = repository.loadAppLimits()
            val locked = repository.loadLockedPackages()
            val autoExit = repository.loadAutoExitPackagesToday()

            val snapshot = withContext(Dispatchers.IO) {
                usageDataSource.loadTodaySnapshot(limits, locked, autoExit)
            }

            var newlyTriggeredNotice: LimitNotice? = repository.consumePendingAutoExitNotice()
            val updatedApps = snapshot.apps.map { app ->
                val limit = app.dailyLimitSeconds
                if (limit != null && app.usageSecondsToday >= limit && !app.isLocked) {
                    repository.markPackageLocked(app.packageName, true)
                    repository.recordAutoExitNotice(
                        packageName = app.packageName,
                        appName = app.name,
                        limitSeconds = limit,
                        sessionDurationSeconds = app.usageSecondsToday
                    )
                    LimitNotificationHelper.showLimitReachedNotification(
                        context = appContext,
                        appName = app.name,
                        usedLabel = Formatters.formatDuration(app.usageSecondsToday),
                        limitLabel = Formatters.formatDuration(limit)
                    )
                    if (newlyTriggeredNotice == null) {
                        newlyTriggeredNotice = repository.consumePendingAutoExitNotice()
                    }
                    app.copy(isLocked = true)
                } else {
                    app
                }
            }

            val hw = withContext(Dispatchers.IO) { telemetryProvider.readHardwareSample() }
            val (battery, charging) = telemetryProvider.readBatteryStatus()
            val net = if (includeNetwork) {
                telemetryProvider.readNetworkTelemetry()
            } else {
                _uiState.value.networkTelemetry
            }

            _uiState.update { state ->
                val nextCpuHist = if (hw.cpuLoadPercent != null) {
                    (state.deviceTelemetry.cpuHistory + hw.cpuLoadPercent).takeLast(18)
                } else state.deviceTelemetry.cpuHistory
                val nextGpuHist = if (hw.gpuLoadPercent != null) {
                    (state.deviceTelemetry.gpuHistory + hw.gpuLoadPercent).takeLast(18)
                } else state.deviceTelemetry.gpuHistory
                val nextRamHist = (state.deviceTelemetry.ramHistory + hw.ramUsedPercent).takeLast(18)

                state.copy(
                    isRefreshing = false,
                    permissions = perms,
                    isBackgroundServiceRunning = PulseMonitorService.isRunning.value,
                    uninstallBypassRemainingSeconds = repository.remainingUninstallBypassSeconds(),
                    apps = updatedApps,
                    sessions = snapshot.sessions,
                    totalWifiDeviceMb = snapshot.totalWifiDeviceMb,
                    totalMobileDeviceMb = snapshot.totalMobileDeviceMb,
                    activeForegroundPackage = PulseAccessibilityService.foregroundPackage.value,
                    activeLimitNotice = newlyTriggeredNotice ?: state.activeLimitNotice,
                    networkTelemetry = net,
                    deviceTelemetry = state.deviceTelemetry.copy(
                        batteryPercent = battery,
                        isCharging = charging,
                        cpuLoadPercent = hw.cpuLoadPercent,
                        gpuLoadPercent = hw.gpuLoadPercent,
                        ramUsedPercent = hw.ramUsedPercent,
                        ramSummaryText = hw.ramSummaryText,
                        thermalStatusLabel = hw.thermalStatusLabel,
                        cpuHistory = nextCpuHist,
                        gpuHistory = nextGpuHist,
                        ramHistory = nextRamHist
                    )
                )
            }
        }
    }

    fun sendTestNotification() {
        val posted = LimitNotificationHelper.showTestNotification(appContext)
        _uiState.update {
            it.copy(
                bannerMessage = if (posted) {
                    "Test notification sent! Check your status bar."
                } else {
                    "Notification permission is not granted yet. Tap Grant Notifications first."
                }
            )
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        repository.saveDarkTheme(next)
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectUsageFilter(filter: UsageFilter) {
        _uiState.update { it.copy(usageFilter = filter) }
    }

    fun selectTimelineAppFilter(appId: String?) {
        _uiState.update { it.copy(timelineAppFilterId = appId) }
    }

    fun inspectAppTimeline(appId: String) {
        _uiState.update {
            it.copy(
                timelineAppFilterId = appId,
                selectedTab = MainTab.TIMELINE
            )
        }
    }

    fun openInstalledApp(packageName: String) {
        val target = _uiState.value.apps.firstOrNull { it.packageName == packageName }
        if (target?.isLocked == true) {
            requestUnlockLockedApp(packageName)
            return
        }
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(launchIntent) }
                .onFailure {
                    _uiState.update { it.copy(bannerMessage = "Unable to launch ${target?.name ?: packageName}.") }
                }
        } else {
            _uiState.update { it.copy(bannerMessage = "${target?.name ?: packageName} has no launcher activity.") }
        }
    }

    fun requestSetLimit(appId: String) {
        _uiState.update {
            it.copy(
                pendingPinAction = PinProtectedAction.OpenLimitEditor(appId),
                pinErrorMessage = null
            )
        }
    }

    fun requestUnlockLockedApp(appId: String) {
        _uiState.update {
            it.copy(
                pendingPinAction = PinProtectedAction.UnlockTimeLockedApp(appId),
                pinErrorMessage = null
            )
        }
    }

    fun requestPinSettings() {
        _uiState.update {
            it.copy(
                pendingPinAction = PinProtectedAction.OpenPinSettings,
                pinErrorMessage = null
            )
        }
    }

    fun requestClearAllLimits() {
        _uiState.update {
            it.copy(
                pendingPinAction = PinProtectedAction.ResetLimitsAndLocks,
                pinErrorMessage = null
            )
        }
    }

    fun requestAuthorizeUninstall() {
        _uiState.update {
            it.copy(
                pendingPinAction = PinProtectedAction.AuthorizeUninstall,
                pinErrorMessage = null
            )
        }
    }

    fun requestToggleUninstallProtection() {
        _uiState.update {
            it.copy(
                pendingPinAction = PinProtectedAction.ToggleUninstallProtection,
                pinErrorMessage = null
            )
        }
    }

    fun revokeUninstallAccess() {
        repository.revokeTemporaryUninstallAccess()
        _uiState.update {
            it.copy(
                uninstallBypassRemainingSeconds = 0,
                bannerMessage = "Uninstall protection re-locked."
            )
        }
    }

    fun showBannerMessage(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun dismissPinPrompt() {
        val current = _uiState.value.pendingPinAction
        if (current is PinProtectedAction.UnlockLaunch) return
        _uiState.update {
            it.copy(
                pendingPinAction = null,
                pinErrorMessage = null
            )
        }
    }

    fun submitPin(enteredPin: String) {
        val state = _uiState.value
        val expected = state.pinConfig.pinCode
        if (enteredPin != expected) {
            _uiState.update { it.copy(pinErrorMessage = "Incorrect PIN. Try again.") }
            return
        }

        when (val action = state.pendingPinAction) {
            is PinProtectedAction.UnlockLaunch -> {
                _uiState.update {
                    it.copy(
                        isAppLockedOnEntry = false,
                        pendingPinAction = null,
                        pinErrorMessage = null
                    )
                }
                refreshAll(includeNetwork = true)
            }
            is PinProtectedAction.OpenLimitEditor -> {
                _uiState.update {
                    it.copy(
                        pendingPinAction = null,
                        pinErrorMessage = null,
                        limitEditorAppId = action.appId
                    )
                }
            }
            is PinProtectedAction.UnlockTimeLockedApp -> {
                _uiState.update {
                    it.copy(
                        pendingPinAction = null,
                        pinErrorMessage = null,
                        unlockDialogAppId = action.appId
                    )
                }
            }
            is PinProtectedAction.OpenPinSettings -> {
                _uiState.update {
                    it.copy(
                        pendingPinAction = null,
                        pinErrorMessage = null,
                        showPinSettingsSheet = true
                    )
                }
            }
            is PinProtectedAction.ResetLimitsAndLocks -> {
                repository.clearAllLimitsAndLocks()
                _uiState.update {
                    it.copy(
                        pendingPinAction = null,
                        pinErrorMessage = null,
                        activeLimitNotice = null,
                        bannerMessage = "All app time limits and locks cleared."
                    )
                }
                refreshAll(includeNetwork = false)
            }
            is PinProtectedAction.AuthorizeUninstall -> {
                repository.grantTemporaryUninstallAccess(60_000L)
                _uiState.update {
                    it.copy(
                        pendingPinAction = null,
                        pinErrorMessage = null,
                        uninstallBypassRemainingSeconds = 60,
                        bannerMessage = "Uninstall & Device Admin actions unlocked for 60 seconds."
                    )
                }
            }
            is PinProtectedAction.ToggleUninstallProtection -> {
                val next = !state.pinConfig.uninstallProtectionEnabled
                repository.setUninstallProtectionEnabled(next)
                _uiState.update {
                    it.copy(
                        pendingPinAction = null,
                        pinErrorMessage = null,
                        pinConfig = it.pinConfig.copy(uninstallProtectionEnabled = next),
                        bannerMessage = if (next) {
                            "Uninstall Protection enabled."
                        } else {
                            "Uninstall Protection paused."
                        }
                    )
                }
            }
            null -> Unit
        }
    }

    fun closeLimitEditor() {
        _uiState.update { it.copy(limitEditorAppId = null) }
    }

    fun saveAppLimit(appId: String, limitSeconds: Int?) {
        repository.saveAppLimit(appId, limitSeconds)
        val app = _uiState.value.apps.firstOrNull { it.id == appId }
        val hitLimit = limitSeconds != null && app != null && app.usageSecondsToday >= limitSeconds
        repository.markPackageLocked(appId, hitLimit)
        PulseMonitorService.start(appContext)

        _uiState.update {
            it.copy(
                limitEditorAppId = null,
                bannerMessage = if (limitSeconds != null) {
                    "Daily limit for ${app?.name ?: appId} set to ${Formatters.formatDuration(limitSeconds)}."
                } else {
                    "Daily limit removed for ${app?.name ?: appId}."
                }
            )
        }
        refreshAll(includeNetwork = false)
    }

    fun closeUnlockDialog() {
        _uiState.update { it.copy(unlockDialogAppId = null) }
    }

    fun unlockAppWithExtension(appId: String, extraMinutes: Int?) {
        val app = _uiState.value.apps.firstOrNull { it.id == appId }
        val currentUsage = app?.usageSecondsToday ?: 0
        if (extraMinutes == null) {
            repository.saveAppLimit(appId, null)
        } else {
            repository.saveAppLimit(appId, currentUsage + (extraMinutes * 60))
        }
        repository.markPackageLocked(appId, false)

        _uiState.update {
            it.copy(
                unlockDialogAppId = null,
                activeLimitNotice = if (it.activeLimitNotice?.appId == appId) null else it.activeLimitNotice,
                bannerMessage = if (extraMinutes == null) {
                    "${app?.name ?: appId} unlocked and daily limit cleared."
                } else {
                    "${app?.name ?: appId} unlocked (+${extraMinutes}m added)."
                }
            )
        }
        refreshAll(includeNetwork = false)
    }

    fun closePinSettingsSheet() {
        _uiState.update { it.copy(showPinSettingsSheet = false) }
    }

    fun savePinSettings(newPin: String, pinLength: Int, lockOnLaunch: Boolean) {
        val normalizedLength = if (pinLength == 6) 6 else 4
        val validPin = if (newPin.length == normalizedLength && newPin.all { it.isDigit() }) {
            newPin
        } else {
            _uiState.value.pinConfig.pinCode.take(normalizedLength).padEnd(normalizedLength, '0')
        }
        val next = _uiState.value.pinConfig.copy(
            pinCode = validPin,
            pinLength = normalizedLength,
            lockOnLaunch = lockOnLaunch
        )
        repository.savePinConfig(next)
        _uiState.update {
            it.copy(
                pinConfig = next,
                showPinSettingsSheet = false,
                bannerMessage = "Security PIN settings updated."
            )
        }
    }

    fun lockDashboardNow() {
        _uiState.update {
            it.copy(
                isAppLockedOnEntry = true,
                pendingPinAction = PinProtectedAction.UnlockLaunch,
                pinErrorMessage = null
            )
        }
    }

    fun dismissLimitNotice() {
        _uiState.update { it.copy(activeLimitNotice = null) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    private fun startRealtimeSyncLoop() {
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(2500L)
                tick++
                if (!_uiState.value.isAppLockedOnEntry) {
                    val hw = withContext(Dispatchers.IO) { telemetryProvider.readHardwareSample() }
                    val (battery, charging) = telemetryProvider.readBatteryStatus()
                    val perms = readPermissionStatus()

                    _uiState.update { state ->
                        val nextCpuHist = if (hw.cpuLoadPercent != null) {
                            (state.deviceTelemetry.cpuHistory + hw.cpuLoadPercent).takeLast(18)
                        } else state.deviceTelemetry.cpuHistory
                        val nextGpuHist = if (hw.gpuLoadPercent != null) {
                            (state.deviceTelemetry.gpuHistory + hw.gpuLoadPercent).takeLast(18)
                        } else state.deviceTelemetry.gpuHistory
                        val nextRamHist = (state.deviceTelemetry.ramHistory + hw.ramUsedPercent).takeLast(18)

                        state.copy(
                            permissions = perms,
                            isBackgroundServiceRunning = PulseMonitorService.isRunning.value,
                            uninstallBypassRemainingSeconds = repository.remainingUninstallBypassSeconds(),
                            activeForegroundPackage = PulseAccessibilityService.foregroundPackage.value,
                            deviceTelemetry = state.deviceTelemetry.copy(
                                batteryPercent = battery,
                                isCharging = charging,
                                cpuLoadPercent = hw.cpuLoadPercent,
                                gpuLoadPercent = hw.gpuLoadPercent,
                                ramUsedPercent = hw.ramUsedPercent,
                                ramSummaryText = hw.ramSummaryText,
                                thermalStatusLabel = hw.thermalStatusLabel,
                                cpuHistory = nextCpuHist,
                                gpuHistory = nextGpuHist,
                                ramHistory = nextRamHist
                            )
                        )
                    }

                    if (tick % 4 == 0) {
                        refreshAll(includeNetwork = false)
                    }
                }
            }
        }
    }
}
