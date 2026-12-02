package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.MainActivity
import com.example.data.PulseRepository
import com.example.data.RealUsageDataSource
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PulseAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        _foregroundPackage.value = pkg

        val repo = PulseRepository(applicationContext)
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
                        limitLabel = Formatters.formatDuration(limitSeconds)
                    )
                }
            }
        }

        if (shouldBlock) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            val intent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            runCatching { startActivity(intent) }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        _isConnected.value = false
        super.onDestroy()
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _foregroundPackage = MutableStateFlow<String?>(null)
        val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()
    }
}
