package com.example.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import com.example.model.AppCategory
import com.example.model.ExitReason
import com.example.model.SessionLog
import com.example.model.TrackedApp
import com.example.service.PulseAccessibilityService
import java.util.Calendar
import kotlin.math.abs

data class RealDeviceUsageSnapshot(
    val apps: List<TrackedApp>,
    val sessions: List<SessionLog>,
    val totalWifiDeviceMb: Double,
    val totalMobileDeviceMb: Double
)

class RealUsageDataSource(private val context: Context) {

    private val palette = listOf(
        0xFF22D3EE,
        0xFF818CF8,
        0xFF10B981,
        0xFFF59E0B,
        0xFFEC4899,
        0xFF3B82F6,
        0xFF8B5CF6,
        0xFFEF4444
    )

    @Suppress("DEPRECATION")
    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasAccessibilityServiceEnabled(): Boolean {
        if (PulseAccessibilityService.isConnected.value) return true
        val expectedComponent = ComponentName(context, PulseAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentNameString = splitter.next()
            val enabledService = ComponentName.unflattenFromString(componentNameString)
            if (enabledService == expectedComponent) {
                return true
            }
        }
        return false
    }

    fun resolveAppLabel(packageName: String): String {
        val pm = context.packageManager
        return runCatching {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrElse { packageName }
    }

    fun detectCurrentForegroundPackage(): String? {
        if (!hasUsageAccessPermission()) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - 60_000L, now)
        val event = UsageEvents.Event()
        var currentPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when {
                isForegroundEvent(event.eventType) -> currentPkg = event.packageName
                isScreenOffOrShutdownEvent(event.eventType) -> currentPkg = null
                isPauseEvent(event.eventType) && event.packageName == currentPkg -> currentPkg = null
            }
        }
        return currentPkg
    }

    fun getTodayUsageSecondsForPackage(packageName: String): Int {
        if (!hasUsageAccessPermission()) return 0
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return 0
        val startOfDay = startOfTodayMillis()
        val now = System.currentTimeMillis()
        val sessions = parseSessionsFromEvents(
            usageStatsManager = usageStatsManager,
            launchablePackages = emptySet(),
            startOfDay = startOfDay,
            now = now,
            autoExitPackages = emptySet()
        )
        val eventSeconds = sessions
            .filter { it.packageName == packageName }
            .sumOf { it.durationSeconds }

        val dailyStats = usageStatsManager.queryAndAggregateUsageStats(startOfDay, now)
        val statSeconds = ((dailyStats[packageName]?.totalTimeInForeground ?: 0L) / 1000L).toInt()
        return maxOf(eventSeconds, statSeconds)
    }

    @Suppress("DEPRECATION")
    fun loadTodaySnapshot(
        appLimits: Map<String, Int>,
        lockedPackages: Set<String>,
        autoExitPackages: Set<String>
    ): RealDeviceUsageSnapshot {
        if (!hasUsageAccessPermission()) {
            return RealDeviceUsageSnapshot(
                apps = emptyList(),
                sessions = emptyList(),
                totalWifiDeviceMb = 0.0,
                totalMobileDeviceMb = 0.0
            )
        }

        val pm = context.packageManager
        val launchablePackages = resolveLaunchablePackages(pm)
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return RealDeviceUsageSnapshot(emptyList(), emptyList(), 0.0, 0.0)

        val startOfDay = startOfTodayMillis()
        val now = System.currentTimeMillis()

        val rawSessions = parseSessionsFromEvents(
            usageStatsManager = usageStatsManager,
            launchablePackages = launchablePackages,
            startOfDay = startOfDay,
            now = now,
            autoExitPackages = autoExitPackages
        )

        val durationSecondsByPkg = mutableMapOf<String, Int>()
        rawSessions.forEach { session ->
            durationSecondsByPkg[session.packageName] =
                (durationSecondsByPkg[session.packageName] ?: 0) + session.durationSeconds
        }

        // Supplement with UsageStats summary for apps opened across midnight
        val dailyStats = usageStatsManager.queryAndAggregateUsageStats(startOfDay, now)
        dailyStats.forEach { (pkg, stat) ->
            if (pkg == context.packageName) return@forEach
            if (launchablePackages.isNotEmpty() && pkg !in launchablePackages) return@forEach
            val statSeconds = (stat.totalTimeInForeground / 1000L).toInt()
            val current = durationSecondsByPkg[pkg] ?: 0
            if (statSeconds > current && statSeconds > 0) {
                durationSecondsByPkg[pkg] = statSeconds
            }
        }

        val wifiBytesByUid = readUidNetworkBytes(ConnectivityManager.TYPE_WIFI, startOfDay, now)
        val mobileBytesByUid = readUidNetworkBytes(ConnectivityManager.TYPE_MOBILE, startOfDay, now)
        val totalWifiDeviceMb = readTotalDeviceNetworkMb(ConnectivityManager.TYPE_WIFI, startOfDay, now)
        val totalMobileDeviceMb = readTotalDeviceNetworkMb(ConnectivityManager.TYPE_MOBILE, startOfDay, now)

        val candidatePackages = (durationSecondsByPkg.keys + appLimits.keys + lockedPackages)
            .filter { it != context.packageName }
            .distinct()

        val appMetadataCache = mutableMapOf<String, Triple<String, AppCategory, Int>>()

        val trackedApps = candidatePackages.mapNotNull { pkg ->
            val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
            val label = pm.getApplicationLabel(info).toString()
            val category = resolveCategory(info)
            val uid = info.uid
            appMetadataCache[pkg] = Triple(label, category, uid)

            val usageSec = durationSecondsByPkg[pkg] ?: 0
            val wifiMb = (wifiBytesByUid[uid] ?: 0L) / (1024.0 * 1024.0)
            val mobileMb = (mobileBytesByUid[uid] ?: 0L) / (1024.0 * 1024.0)
            val limit = appLimits[pkg]
            val locked = pkg in lockedPackages || (limit != null && usageSec >= limit)

            if (usageSec == 0 && wifiMb < 0.1 && mobileMb < 0.1 && limit == null && !locked) {
                return@mapNotNull null
            }

            TrackedApp(
                id = pkg,
                name = label,
                packageName = pkg,
                uid = uid,
                category = category,
                accentHex = accentForPackage(pkg),
                usageSecondsToday = usageSec,
                wifiDataMbToday = wifiMb,
                mobileDataMbToday = mobileMb,
                dailyLimitSeconds = limit,
                isLocked = locked
            )
        }.sortedByDescending { it.usageSecondsToday }

        val sessions = rawSessions
            .sortedByDescending { it.startMillis }
            .take(150)
            .mapIndexed { index, raw ->
                val meta = appMetadataCache[raw.packageName] ?: run {
                    val info = runCatching { pm.getApplicationInfo(raw.packageName, 0) }.getOrNull()
                    val label = info?.let { pm.getApplicationLabel(it).toString() } ?: raw.packageName
                    val cat = info?.let { resolveCategory(it) } ?: AppCategory.APP
                    val uid = info?.uid ?: -1
                    Triple(label, cat, uid)
                }
                SessionLog(
                    id = "${raw.packageName}_${raw.startMillis}_$index",
                    appId = raw.packageName,
                    appName = meta.first,
                    category = meta.second,
                    accentHex = accentForPackage(raw.packageName),
                    startTimeMillis = raw.startMillis,
                    endTimeMillis = raw.endMillis,
                    durationSeconds = raw.durationSeconds,
                    dataUsedMb = null,
                    exitReason = raw.exitReason
                )
            }

        val sumAppsWifiMb = trackedApps.sumOf { it.wifiDataMbToday }
        val sumAppsMobileMb = trackedApps.sumOf { it.mobileDataMbToday }

        return RealDeviceUsageSnapshot(
            apps = trackedApps,
            sessions = sessions,
            totalWifiDeviceMb = maxOf(totalWifiDeviceMb, sumAppsWifiMb),
            totalMobileDeviceMb = maxOf(totalMobileDeviceMb, sumAppsMobileMb)
        )
    }

    private fun parseSessionsFromEvents(
        usageStatsManager: UsageStatsManager,
        launchablePackages: Set<String>,
        startOfDay: Long,
        now: Long,
        autoExitPackages: Set<String>
    ): List<RawSession> {
        val events = usageStatsManager.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        val sessions = mutableListOf<RawSession>()

        var activePkg: String? = null
        var activeStartMs = 0L
        var pendingPausePkg: String? = null
        var pendingPauseMs = 0L

        fun closeSession(pkg: String, startMs: Long, endMs: Long) {
            if (pkg == context.packageName) return
            if (launchablePackages.isNotEmpty() && pkg !in launchablePackages) return
            if (endMs <= startMs) return

            val last = sessions.lastOrNull()
            // Merge rapid intra-app activity transitions (<= 2000ms gap) into one clean session
            if (last != null && last.packageName == pkg && last.endMillis != null && (startMs - last.endMillis) <= 2_000L) {
                val mergedDur = ((endMs - last.startMillis) / 1000L).toInt().coerceAtLeast(1)
                sessions[sessions.lastIndex] = last.copy(
                    endMillis = endMs,
                    durationSeconds = mergedDur
                )
                return
            }

            val durSec = ((endMs - startMs) / 1000L).toInt()
            if (durSec >= 1) {
                sessions.add(
                    RawSession(
                        packageName = pkg,
                        startMillis = startMs,
                        endMillis = endMs,
                        durationSeconds = durSec,
                        exitReason = if (pkg in autoExitPackages) ExitReason.AUTO_LIMIT_EXIT else ExitReason.USER_EXIT
                    )
                )
            }
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val ts = event.timeStamp
            val type = event.eventType
            val pkg = event.packageName

            if (isScreenOffOrShutdownEvent(type)) {
                val cur = activePkg
                if (cur != null) {
                    val endTs = if (pendingPausePkg == cur && pendingPauseMs in activeStartMs..ts) pendingPauseMs else ts
                    closeSession(cur, activeStartMs, endTs)
                    activePkg = null
                    pendingPausePkg = null
                }
                continue
            }

            if (pkg == null) continue

            when {
                isForegroundEvent(type) -> {
                    if (pkg == activePkg) {
                        // Same app switched between internal activities — keep original start time
                        if (pendingPausePkg == pkg) {
                            pendingPausePkg = null
                        }
                    } else {
                        val prev = activePkg
                        if (prev != null) {
                            val closeAt = if (pendingPausePkg == prev && pendingPauseMs in activeStartMs..ts) {
                                pendingPauseMs
                            } else {
                                ts
                            }
                            closeSession(prev, activeStartMs, closeAt)
                        }
                        if (pkg != context.packageName && (launchablePackages.isEmpty() || pkg in launchablePackages)) {
                            activePkg = pkg
                            activeStartMs = ts
                        } else {
                            activePkg = null
                        }
                        pendingPausePkg = null
                    }
                }
                isPauseEvent(type) -> {
                    if (pkg == activePkg) {
                        pendingPausePkg = pkg
                        pendingPauseMs = ts
                    }
                }
                isStopEvent(type) -> {
                    if (pkg == activePkg) {
                        val endTs = if (pendingPausePkg == pkg && pendingPauseMs >= activeStartMs) pendingPauseMs else ts
                        closeSession(pkg, activeStartMs, endTs)
                        activePkg = null
                        pendingPausePkg = null
                    }
                }
            }
        }

        // Resolve any open session at the end of the event stream
        val remainingPkg = activePkg
        if (remainingPkg != null && remainingPkg != context.packageName &&
            (launchablePackages.isEmpty() || remainingPkg in launchablePackages)
        ) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val screenOn = pm?.isInteractive ?: true
            val currentFg = PulseAccessibilityService.foregroundPackage.value

            val wasPausedAndLeft = pendingPausePkg == remainingPkg && (
                (now - pendingPauseMs) > 2_000L || (currentFg != null && currentFg != remainingPkg) || !screenOn
            )

            if (wasPausedAndLeft) {
                closeSession(remainingPkg, activeStartMs, pendingPauseMs)
            } else if (screenOn && (currentFg == null || currentFg == remainingPkg)) {
                val durSec = ((now - activeStartMs) / 1000L).toInt().coerceAtLeast(1)
                sessions.add(
                    RawSession(
                        packageName = remainingPkg,
                        startMillis = activeStartMs,
                        endMillis = null,
                        durationSeconds = durSec,
                        exitReason = ExitReason.ACTIVE
                    )
                )
            } else {
                closeSession(remainingPkg, activeStartMs, now)
            }
        }

        return sessions
    }

    @Suppress("DEPRECATION")
    private fun readUidNetworkBytes(networkType: Int, startMs: Long, endMs: Long): Map<Int, Long> {
        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager ?: return emptyMap()
        val map = mutableMapOf<Int, Long>()
        runCatching {
            val stats = nsm.querySummary(networkType, null, startMs, endMs)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val uid = bucket.uid
                val bytes = bucket.rxBytes + bucket.txBytes
                if (uid > 0 && bytes > 0) {
                    map[uid] = (map[uid] ?: 0L) + bytes
                }
            }
            stats.close()
        }
        return map
    }

    @Suppress("DEPRECATION")
    private fun readTotalDeviceNetworkMb(networkType: Int, startMs: Long, endMs: Long): Double {
        val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager ?: return 0.0
        return runCatching {
            val bucket = nsm.querySummaryForDevice(networkType, null, startMs, endMs)
            (bucket.rxBytes + bucket.txBytes) / (1024.0 * 1024.0)
        }.getOrDefault(0.0)
    }

    private fun resolveLaunchablePackages(pm: PackageManager): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    @Suppress("DEPRECATION")
    private fun resolveCategory(info: ApplicationInfo): AppCategory {
        val isGameFlag = (info.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        val isGameCategory = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            info.category == ApplicationInfo.CATEGORY_GAME
        return if (isGameFlag || isGameCategory) AppCategory.GAME else AppCategory.APP
    }

    private fun accentForPackage(packageName: String): Long {
        val idx = abs(packageName.hashCode()) % palette.size
        return palette[idx]
    }

    private fun isForegroundEvent(eventType: Int): Boolean {
        return eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
    }

    private fun isPauseEvent(eventType: Int): Boolean {
        return eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
    }

    private fun isStopEvent(eventType: Int): Boolean {
        return eventType == UsageEvents.Event.ACTIVITY_STOPPED
    }

    private fun isScreenOffOrShutdownEvent(eventType: Int): Boolean {
        val screenNonInteractive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            UsageEvents.Event.SCREEN_NON_INTERACTIVE
        } else 16
        val keyguardShown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            UsageEvents.Event.KEYGUARD_SHOWN
        } else 17
        val deviceShutdown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            UsageEvents.Event.DEVICE_SHUTDOWN
        } else 26
        return eventType == screenNonInteractive ||
            eventType == keyguardShown ||
            eventType == deviceShutdown
    }

    private fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private data class RawSession(
        val packageName: String,
        val startMillis: Long,
        val endMillis: Long?,
        val durationSeconds: Int,
        val exitReason: ExitReason
    )
}
