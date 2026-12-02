package com.example.data

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.model.NetworkTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.util.Locale
import kotlin.system.measureTimeMillis

data class HardwareSample(
    val cpuLoadPercent: Int?,
    val gpuLoadPercent: Int?,
    val ramUsedPercent: Int,
    val ramSummaryText: String,
    val thermalStatusLabel: String
)

class DeviceTelemetryProvider(private val context: Context) {

    private var prevProcTotal: Long? = null
    private var prevProcIdle: Long? = null

    fun getDeviceName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() -> "Android Device"
            model.startsWith(manufacturer, ignoreCase = true) -> model.replaceFirstChar { it.uppercase() }
            manufacturer.isNotBlank() -> "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
            else -> model
        }
    }

    fun getOsVersion(): String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

    fun readBatteryStatus(): Pair<Int, Boolean> {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val levelFromIntent = intent?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) (level * 100) / scale else null
        }
        val capacity = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return (levelFromIntent ?: capacity ?: 0) to isCharging
    }

    fun readHardwareSample(): HardwareSample {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalMem = memInfo.totalMem.coerceAtLeast(1L)
        val availMem = memInfo.availMem.coerceAtLeast(0L)
        val usedMem = (totalMem - availMem).coerceAtLeast(0L)
        val ramPercent = ((usedMem * 100.0) / totalMem.toDouble()).toInt().coerceIn(0, 100)
        val usedGb = usedMem / (1024.0 * 1024.0 * 1024.0)
        val totalGb = totalMem / (1024.0 * 1024.0 * 1024.0)
        val ramSummary = String.format(Locale.US, "%.1f / %.1f GB", usedGb, totalGb)

        val cpuLoad = readRealCpuPercent()
        val gpuLoad = readRealGpuPercent()
        val thermalLabel = readThermalStatus()

        return HardwareSample(
            cpuLoadPercent = cpuLoad,
            gpuLoadPercent = gpuLoad,
            ramUsedPercent = ramPercent,
            ramSummaryText = ramSummary,
            thermalStatusLabel = thermalLabel
        )
    }

    private fun readRealCpuPercent(): Int? {
        // Attempt 1: /proc/stat delta
        val procStat = runCatching { File("/proc/stat").readLines().firstOrNull() }.getOrNull()
        if (procStat != null && procStat.startsWith("cpu ")) {
            val parts = procStat.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size >= 4) {
                val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
                val total = parts.sum()
                val lastTotal = prevProcTotal
                val lastIdle = prevProcIdle
                prevProcTotal = total
                prevProcIdle = idle
                if (lastTotal != null && lastIdle != null && total > lastTotal) {
                    val deltaTotal = total - lastTotal
                    val deltaIdle = (idle - lastIdle).coerceAtLeast(0L)
                    return (((deltaTotal - deltaIdle) * 100.0) / deltaTotal.toDouble()).toInt().coerceIn(0, 100)
                }
            }
        }

        // Attempt 2: Real CPU frequency scaling ratio from sysfs
        val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val ratios = (0 until coreCount).mapNotNull { core ->
            runCatching {
                val cur = File("/sys/devices/system/cpu/cpu$core/cpufreq/scaling_cur_freq")
                    .readText().trim().toDoubleOrNull() ?: return@mapNotNull null
                val max = File("/sys/devices/system/cpu/cpu$core/cpufreq/cpuinfo_max_freq")
                    .readText().trim().toDoubleOrNull() ?: return@mapNotNull null
                if (max > 0.0) ((cur / max) * 100.0).toInt().coerceIn(0, 100) else null
            }.getOrNull()
        }
        return if (ratios.isNotEmpty()) ratios.average().toInt().coerceIn(0, 100) else null
    }

    private fun readRealGpuPercent(): Int? {
        val candidatePaths = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/kernel/gpu/gpu_busy",
            "/sys/class/misc/mali0/device/utilization"
        )
        for (path in candidatePaths) {
            val raw = runCatching { File(path).readText().trim() }.getOrNull() ?: continue
            val digits = raw.replace("%", "").trim().toIntOrNull()
            if (digits != null) return digits.coerceIn(0, 100)
        }
        return null
    }

    private fun readThermalStatus(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return "Normal"
            return when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light Warmth"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "High Heat"
                PowerManager.THERMAL_STATUS_CRITICAL,
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Critical"
                else -> "Nominal"
            }
        }
        return "Nominal"
    }

    @Suppress("DEPRECATION")
    suspend fun readNetworkTelemetry(): NetworkTelemetry = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNetwork)

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val transportType = when {
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile Data"
            isEthernet -> "Ethernet"
            else -> "Disconnected"
        }

        val hasLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        var ssid = when {
            isWifi -> {
                val transportSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    (caps?.transportInfo as? WifiInfo)?.ssid
                } else null
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val legacySsid = runCatching { wifiManager?.connectionInfo?.ssid }.getOrNull()
                val raw = (transportSsid ?: legacySsid)
                    ?.removePrefix("\"")
                    ?.removeSuffix("\"")
                when {
                    !raw.isNullOrBlank() && raw != "<unknown ssid>" && raw != "0x" -> raw
                    !hasLocation -> "Location Permission Required"
                    else -> "Wi-Fi Connected"
                }
            }
            isCellular -> "Mobile Carrier"
            isEthernet -> "Wired Ethernet"
            else -> "No Active Network"
        }

        val localIp = resolveLocalIpv4(cm, activeNetwork) ?: "Unavailable"

        var pingMs: Int? = null
        var publicIp = "Unavailable"
        var reachable = false

        if (hasInternet) {
            runCatching {
                val elapsed = measureTimeMillis {
                    val conn = (URL("https://api.ipify.org").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 2000
                        readTimeout = 2000
                        requestMethod = "GET"
                    }
                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().use { it.readText().trim() }
                        if (body.isNotBlank() && body.length <= 45) {
                            publicIp = body
                        }
                        reachable = true
                    }
                    conn.disconnect()
                }
                if (reachable) {
                    pingMs = elapsed.toInt().coerceAtLeast(1)
                }
            }
        }

        val status = when {
            reachable -> "Connected • Online"
            activeNetwork != null -> "Connected • No Internet"
            else -> "Offline"
        }

        NetworkTelemetry(
            ssid = ssid,
            connectionStatus = status,
            transportType = transportType,
            localIp = localIp,
            publicIp = publicIp,
            pingMs = pingMs,
            isOnline = reachable
        )
    }

    private fun resolveLocalIpv4(
        cm: ConnectivityManager?,
        activeNetwork: android.net.Network?
    ): String? {
        val linkProps = if (activeNetwork != null) cm?.getLinkProperties(activeNetwork) else null
        linkProps?.linkAddresses?.forEach { linkAddr ->
            val addr = linkAddr.address
            if (addr is Inet4Address && !addr.isLoopbackAddress) {
                return addr.hostAddress
            }
        }
        return runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList()
                ?.flatMap { it.inetAddresses.toList() }
                ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                ?.hostAddress
        }.getOrNull()
    }
}
