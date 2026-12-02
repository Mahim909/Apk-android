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

    fun getTodayUsageSecondsForPackage(packageName: String): Int {
        if (!hasUsageAccessPermission()) return 0
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return 0
        val startOfDay = startOfTodayMillis()
        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()
        var activeStart: Long? = null
        var totalMs = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != packageName) continue
            when {
                isForegroundEvent(event.eventType) -> {
                    if (activeStart == null) activeStart = event.timeStamp
                }
                isBackgroundEvent(event.eventType) -> {
                    val start = activeStart
                    if (start != null && event.timeStamp >= start) {
                        totalMs += (event.timeStamp - start)
                        activeStart = null
                    }
                }
            }
        }
        if (activeStart != null && now > activeStart) {
            totalMs += (now - activeStart)
        }
        return (totalMs / 1000L).toInt()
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
        val events = usageStatsManager.queryEvents(startOfDay, now)
        val event = UsageEvents.Event()

        val openStartByPkg = mutableMapOf<String, Long>()
        val durationSecondsByPkg = mutableMapOf<String, Int>()
        val rawSessions = mutableListOf<RawSession>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue
            if (launchablePackages.isNotEmpty() && pkg !in launchablePackages) continue

            when {
                isForegroundEvent(event.eventType) -> {
                    if (!openStartByPkg.containsKey(pkg)) {
                        openStartByPkg[pkg] = event.timeStamp
                    }
                }
                isBackgroundEvent(event.eventType) -> {
                    val startTs = openStartByPkg.remove(pkg) ?: continue
                    val durSec = ((event.timeStamp - startTs) / 1000L).toInt()
                    if (durSec >= 1) {
                        durationSecondsByPkg[pkg] = (durationSecondsByPkg[pkg] ?: 0) + durSec
                        rawSessions.add(
                            RawSession(
                                packageName = pkg,
                                startMillis = startTs,
                                endMillis = event.timeStamp,
                                durationSeconds = durSec,
                                exitReason = if (pkg in autoExitPackages) ExitReason.AUTO_LIMIT_EXIT else ExitReason.USER_EXIT
                            )
                        )
                    }
                }
            }
        }

        // Handle any currently active foreground session
        val currentForeground = PulseAccessibilityService.foregroundPackage.value
        openStartByPkg.forEach { (pkg, startTs) ->
            val durSec = ((now - startTs) / 1000L).toInt().coerceAtLeast(1)
            val isCurrentlyActive = currentForeground == null || currentForeground == pkg
            if (isCurrentlyActive) {
                durationSecondsByPkg[pkg] = (durationSecondsByPkg[pkg] ?: 0) + durSec
                rawSessions.add(
                    RawSession(
                        packageName = pkg,
                        startMillis = startTs,
                        endMillis = null,
                        durationSeconds = durSec,
                        exitReason = ExitReason.ACTIVE
                    )
                )
            }
        }

        // Supplement with UsageStats summary for apps active before midnight or missing paired events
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

        // Read real NetworkStatsManager Wi-Fi & Mobile bytes per UID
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

    private fun isBackgroundEvent(eventType: Int): Boolean {
        return eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
            eventType == UsageEvents.Event.ACTIVITY_STOPPED ||
            @Suppress("DEPRECATION")
            eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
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
