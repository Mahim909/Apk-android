package com.example

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.MainTab
import com.example.service.PulseDeviceAdminReceiver
import com.example.service.PulseMonitorService
import com.example.ui.components.LimitEditorDialog
import com.example.ui.components.LimitReachedNoticeModal
import com.example.ui.components.PinLockScreen
import com.example.ui.components.PinPromptDialog
import com.example.ui.components.PulseTopBar
import com.example.ui.components.StatusBannerStrip
import com.example.ui.components.UnlockLockedAppDialog
import com.example.ui.screens.PinSettingsDialog
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.screens.UsageScreen
import com.example.ui.theme.PulseGuardTheme
import com.example.viewmodel.PulseViewModel

class MainActivity : ComponentActivity() {

    private val pulseViewModel: PulseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PulseMonitorService.start(this)
        handleGuardIntent(intent)
        setContent {
            PulseGuardApp(viewModel = pulseViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleGuardIntent(intent)
    }

    private fun handleGuardIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PulseDeviceAdminReceiver.EXTRA_UNINSTALL_PIN_REQUIRED, false) == true) {
            pulseViewModel.onUninstallGuardTriggeredFromSystem()
            intent.removeExtra(PulseDeviceAdminReceiver.EXTRA_UNINSTALL_PIN_REQUIRED)
        }
    }
}

private fun openUsageAccessSettings(context: Context) {
    val pkgIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(pkgIntent) }
        .onFailure {
            val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
}

private fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(directIntent) }
        .onFailure {
            val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(listIntent) }
        }
}

private fun openAppInfoSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openAppNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun openDeviceAdminActivation(context: Context) {
    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, PulseDeviceAdminReceiver.componentName(context))
        putExtra(
            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
            "Protects PulseGuard from unauthorized uninstallation without PIN verification."
        )
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openDeviceAdminSecuritySettings(context: Context) {
    val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openDeveloperEmailClient(context: Context, email: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$email")
        putExtra(Intent.EXTRA_SUBJECT, "PulseGuard Android Feedback")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
fun PulseGuardApp(viewModel: PulseViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onPermissionOrResumeUpdate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.onPermissionOrResumeUpdate()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionOrResumeUpdate()
        if (granted) {
            viewModel.showBannerMessage("Notification permission granted!")
        } else {
            openAppNotificationSettings(context)
        }
    }

    val requestUsageAccess = { openUsageAccessSettings(context) }
    val requestAccessibility = { openAccessibilitySettings(context) }
    val requestBatteryOpt = { openBatteryOptimizationSettings(context) }
    val requestLocation = {
        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings(context)
        }
    }

    PulseGuardTheme(darkTheme = state.isDarkTheme) {
        if (state.isAppLockedOnEntry) {
            PinLockScreen(
                pinLength = state.pinConfig.pinLength,
                errorMessage = state.pinErrorMessage,
                onSubmitPin = viewModel::submitPin
            )
            return@PulseGuardTheme
        }

        if (state.selectedTab != MainTab.USAGE) {
            BackHandler {
                viewModel.selectTab(MainTab.USAGE)
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                PulseTopBar(
                    isDarkTheme = state.isDarkTheme,
                    accessibilityActive = state.permissions.hasAccessibilityEnabled,
                    onRefresh = { viewModel.refreshAll(includeNetwork = true) },
                    onToggleTheme = viewModel::toggleTheme,
                    onLockNow = viewModel::lockDashboardNow
                )
            },
            bottomBar = {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    val items = listOf(
                        Triple(MainTab.USAGE, "Usage", Icons.Rounded.BarChart to Icons.Outlined.BarChart),
                        Triple(MainTab.TIMELINE, "Timeline", Icons.Rounded.History to Icons.Outlined.History),
                        Triple(MainTab.TELEMETRY, "Telemetry", Icons.Rounded.Memory to Icons.Outlined.Memory),
                        Triple(MainTab.SETTINGS, "Settings", Icons.Rounded.Settings to Icons.Outlined.Settings)
                    )
                    items.forEach { (tab, label, icons) ->
                        val selected = state.selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                StatusBannerStrip(
                    message = state.bannerMessage,
                    onDismiss = viewModel::dismissBanner
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (state.selectedTab) {
                        MainTab.USAGE -> UsageScreen(
                            state = state,
                            onSelectFilter = viewModel::selectUsageFilter,
                            onOpenApp = viewModel::openInstalledApp,
                            onSetLimitClick = viewModel::requestSetLimit,
                            onUnlockAppClick = viewModel::requestUnlockLockedApp,
                            onViewAppTimeline = viewModel::inspectAppTimeline,
                            onRequestUsageAccess = requestUsageAccess,
                            onRequestAccessibility = requestAccessibility,
                            onRequestLocation = requestLocation,
                            onRequestNotifications = requestNotifications,
                            onRequestBatteryOptimization = requestBatteryOpt
                        )
                        MainTab.TIMELINE -> TimelineScreen(
                            state = state,
                            onSelectAppFilter = viewModel::selectTimelineAppFilter,
                            onRequestUsageAccess = requestUsageAccess
                        )
                        MainTab.TELEMETRY -> TelemetryScreen(
                            state = state,
                            onRefreshTelemetry = { viewModel.refreshAll(includeNetwork = true) },
                            onRequestLocation = requestLocation,
                            onRequestUsageAccess = requestUsageAccess
                        )
                        MainTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onToggleTheme = viewModel::toggleTheme,
                            onOpenPinSettings = viewModel::requestPinSettings,
                            onLockNow = viewModel::lockDashboardNow,
                            onRequestClearLimits = viewModel::requestClearAllLimits,
                            onRequestUsageAccess = requestUsageAccess,
                            onRequestAccessibility = requestAccessibility,
                            onRequestLocation = requestLocation,
                            onRequestNotifications = requestNotifications,
                            onRequestBatteryOptimization = requestBatteryOpt,
                            onOpenAppInfo = { openAppInfoSettings(context) },
                            onOpenNotificationSettings = { openAppNotificationSettings(context) },
                            onTestNotification = viewModel::sendTestNotification,
                            onEnableDeviceAdmin = { openDeviceAdminActivation(context) },
                            onOpenDeviceAdminSettings = { openDeviceAdminSecuritySettings(context) },
                            onRequestToggleUninstallProtection = viewModel::requestToggleUninstallProtection,
                            onRequestAuthorizeUninstall = viewModel::requestAuthorizeUninstall,
                            onRevokeUninstallAccess = viewModel::revokeUninstallAccess,
                            onOpenDeveloperEmail = { email -> openDeveloperEmailClient(context, email) },
                            onDeveloperEmailCopied = { viewModel.showBannerMessage("Developer email copied to clipboard.") }
                        )
                    }
                }
            }
        }

        val pendingAction = state.pendingPinAction
        if (pendingAction != null) {
            PinPromptDialog(
                action = pendingAction,
                pinLength = state.pinConfig.pinLength,
                errorMessage = state.pinErrorMessage,
                onDismiss = viewModel::dismissPinPrompt,
                onSubmitPin = viewModel::submitPin
            )
        }

        val editorApp = state.limitEditorAppId?.let { id -> state.apps.firstOrNull { it.id == id } }
        if (editorApp != null) {
            LimitEditorDialog(
                app = editorApp,
                onDismiss = viewModel::closeLimitEditor,
                onSaveLimit = { limitSec -> viewModel.saveAppLimit(editorApp.id, limitSec) }
            )
        }

        val unlockApp = state.unlockDialogAppId?.let { id -> state.apps.firstOrNull { it.id == id } }
        if (unlockApp != null) {
            UnlockLockedAppDialog(
                app = unlockApp,
                onDismiss = viewModel::closeUnlockDialog,
                onUnlockWithExtension = { mins -> viewModel.unlockAppWithExtension(unlockApp.id, mins) }
            )
        }

        if (state.showPinSettingsSheet) {
            PinSettingsDialog(
                currentConfig = state.pinConfig,
                onDismiss = viewModel::closePinSettingsSheet,
                onSave = viewModel::savePinSettings
            )
        }

        val notice = state.activeLimitNotice
        if (notice != null) {
            LimitReachedNoticeModal(
                notice = notice,
                onAcknowledge = viewModel::dismissLimitNotice,
                onUnlockWithPin = {
                    viewModel.dismissLimitNotice()
                    viewModel.requestUnlockLockedApp(notice.appId)
                }
            )
        }
    }
}
