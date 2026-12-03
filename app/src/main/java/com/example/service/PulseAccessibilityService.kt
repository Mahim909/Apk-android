package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.MainActivity
import com.example.data.PulseRepository
import com.example.data.RealUsageDataSource
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.Locale

class PulseAccessibilityService : AccessibilityService() {

    private var lastContentScanMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        _isConnected.value = true
        PulseMonitorService.start(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            _foregroundPackage.value = pkg
        } else {
            val now = System.currentTimeMillis()
            if (now - lastContentScanMs < 400L) return
            lastContentScanMs = now
        }

        val repo = PulseRepository(applicationContext)

        // 1. Uninstall & Deactivation Protection
        if (repo.isUninstallProtectionEnabled() && !repo.isUninstallBypassActive()) {
            if (isUninstallOrAdminScreenTargeted(pkg, event)) {
                exitToPinGuard(requireUninstallPin = true)
                return
            }
        }

        // Skip limit enforcement on non-window-state-change bursts
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        // 2. Per-app Daily Time Limit Check & Auto-Exit
        val limits = repo.loadAppLimits()
        val lockedApps = repo.loadLockedPackages()
        val limitSeconds = limits[pkg]

        var shouldBlock = pkg in lockedApps
        if (!shouldBlock && limitSeconds != null) {
            val usageSource = RealUsageDataSource(applicationContext)
            if (usageSource.hasUsageAccessPermission()) {
                val usedToday = usageSource.getTodayUsageSecondsForPackage(pkg)
                if (usedToday >= limitSeconds) {
                    repo.markPackageLocked(pkg, true)
                    shouldBlock = true
                    val appLabel = usageSource.resolveAppLabel(pkg)
                    repo.recordAutoExitNotice(
                        packageName = pkg,
                        appName = appLabel,
                        limitSeconds = limitSeconds,
                        sessionDurationSeconds = usedToday
                    )
                    LimitNotificationHelper.showLimitReachedNotification(
                        context = applicationContext,
                        appName = appLabel,
                        usedLabel = Formatters.formatDuration(usedToday),
                        limitLabel = Formatters.formatDuration(limitSeconds)
                    )
                }
            }
        }

        if (shouldBlock) {
            exitToPinGuard(requireUninstallPin = false)
        }
    }

    private fun isUninstallOrAdminScreenTargeted(pkg: String, event: AccessibilityEvent): Boolean {
        val isPackageInstaller = pkg in PACKAGE_INSTALLER_PACKAGES
        val isSettingsOrSecurity = pkg in SETTINGS_PACKAGES
        if (!isPackageInstaller && !isSettingsOrSecurity) return false

        val collectedText = buildString {
            event.text?.forEach { cs ->
                if (!cs.isNullOrBlank()) append(cs).append(' ')
            }
            rootInActiveWindow?.let { root ->
                collectNodeText(root, this, 0, intArrayOf(0))
            }
        }.lowercase(Locale.US)

        val targetsPulseGuard = collectedText.contains("pulseguard") ||
            collectedText.contains(packageName.lowercase(Locale.US))
        if (!targetsPulseGuard) return false

        if (isPackageInstaller) {
            return true
        }

        return UNINSTALL_KEYWORDS.any { keyword -> collectedText.contains(keyword) }
    }

    private fun collectNodeText(
        node: AccessibilityNodeInfo,
        out: StringBuilder,
        depth: Int,
        visitedCount: IntArray
    ) {
        if (depth > 12 || visitedCount[0] > 90) return
        visitedCount[0]++

        node.text?.let { if (it.isNotBlank()) out.append(it).append(' ') }
        node.contentDescription?.let { if (it.isNotBlank()) out.append(it).append(' ') }

        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            collectNodeText(child, out, depth + 1, visitedCount)
        }
    }

    private fun exitToPinGuard(requireUninstallPin: Boolean) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (requireUninstallPin) {
                putExtra(PulseDeviceAdminReceiver.EXTRA_UNINSTALL_PIN_REQUIRED, true)
            }
        }
        runCatching { startActivity(intent) }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        _isConnected.value = false
        instanceRef = null
        super.onDestroy()
    }

    companion object {
        private val PACKAGE_INSTALLER_PACKAGES = setOf(
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.oplus.packageinstaller",
            "com.coloros.safecenter"
        )

        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.miui.securitycenter",
            "com.coloros.securitypermission"
        )

        private val UNINSTALL_KEYWORDS = listOf(
            "uninstall",
            "do you want to uninstall",
            "remove app",
            "deactivate",
            "remove active admin",
            "turn off",
            "force stop",
            "clear data",
            "clear all data"
        )

        @Volatile
        private var instanceRef: WeakReference<PulseAccessibilityService>? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _foregroundPackage = MutableStateFlow<String?>(null)
        val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

        fun requestForceExitLockedApp(context: Context) {
            val activeService = instanceRef?.get()
            if (activeService != null) {
                activeService.exitToPinGuard(requireUninstallPin = false)
            } else {
                val intent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                runCatching { context.startActivity(intent) }
            }
        }
    }
}
