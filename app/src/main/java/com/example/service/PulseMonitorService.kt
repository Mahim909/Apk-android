package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PulseRepository
import com.example.data.RealUsageDataSource
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PulseMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile
    private var isScreenInteractive = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    serviceScope.launch { evaluateActiveLimits() }
                }
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        _isRunning.value = true
        ensureMonitorChannel(this)
        startForegroundCompat(buildMonitorNotification())

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        isScreenInteractive = pm?.isInteractive ?: true
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PulseGuard::MonitorWakeLock")?.apply {
            setReferenceCounted(false)
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        startMonitoringLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat(buildMonitorNotification())
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        start(applicationContext)
    }

    override fun onDestroy() {
        _isRunning.value = false
        monitorJob?.cancel()
        runCatching { unregisterReceiver(screenReceiver) }
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                if (isScreenInteractive) {
                    runCatching {
                        wakeLock?.acquire(4_000L)
                        evaluateActiveLimits()
                    }.also {
                        runCatching {
                            if (wakeLock?.isHeld == true) wakeLock?.release()
                        }
                    }
                    delay(3_000L)
                } else {
                    delay(10_000L)
                }
            }
        }
    }

    private fun evaluateActiveLimits() {
        val repo = PulseRepository(applicationContext)
        val limits = repo.loadAppLimits()
        if (limits.isEmpty()) return

        val usageSource = RealUsageDataSource(applicationContext)
        if (!usageSource.hasUsageAccessPermission()) return

        val activePkg = PulseAccessibilityService.foregroundPackage.value
            ?: usageSource.detectCurrentForegroundPackage()
            ?: return

        if (activePkg == packageName) return

        val limitSeconds = limits[activePkg] ?: return
        val lockedApps = repo.loadLockedPackages()
        val usedToday = usageSource.getTodayUsageSecondsForPackage(activePkg)

        if (activePkg in lockedApps || usedToday >= limitSeconds) {
            val newlyLocked = activePkg !in lockedApps
            if (newlyLocked) {
                repo.markPackageLocked(activePkg, true)
                val appLabel = usageSource.resolveAppLabel(activePkg)
                repo.recordAutoExitNotice(
                    packageName = activePkg,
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
            PulseAccessibilityService.requestForceExitLockedApp(applicationContext)
        }
    }

    private fun buildMonitorNotification(): Notification {
        val repo = PulseRepository(applicationContext)
        val limitsCount = repo.loadAppLimits().size
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            901,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (limitsCount > 0) {
            "24/7 guard active • $limitsCount app limit(s) monitored"
        } else {
            "24/7 usage & uninstall guard running in background"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_pulse_notification)
            .setContentTitle("PulseGuard Active")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "pulseguard_monitor_service"
        private const val NOTIFICATION_ID = 4001

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun ensureMonitorChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "PulseGuard Background Monitor",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Keeps real-time app limit checking and uninstall protection active in the background."
                        setShowBadge(false)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun start(context: Context) {
            val appCtx = context.applicationContext
            ensureMonitorChannel(appCtx)
            val intent = Intent(appCtx, PulseMonitorService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }
    }
}
