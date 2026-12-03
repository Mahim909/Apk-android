package com.example.data

import android.content.Context
import com.example.model.LimitNotice
import com.example.model.PinConfig
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PulseRepository(context: Context) {

    private val prefs = context.getSharedPreferences("pulseguard_real_prefs_v1", Context.MODE_PRIVATE)

    fun loadDarkTheme(): Boolean = prefs.getBoolean(KEY_DARK_THEME, true)

    fun saveDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    fun loadPinConfig(): PinConfig {
        val pin = prefs.getString(KEY_PIN_CODE, "1234") ?: "1234"
        val length = prefs.getInt(KEY_PIN_LENGTH, 4).let { if (it == 6) 6 else 4 }
        val lockOnLaunch = prefs.getBoolean(KEY_LOCK_ON_LAUNCH, true)
        val uninstallProtection = prefs.getBoolean(KEY_UNINSTALL_PROTECTION, true)
        return PinConfig(
            pinCode = pin.take(length).padEnd(length, '0'),
            pinLength = length,
            lockOnLaunch = lockOnLaunch,
            uninstallProtectionEnabled = uninstallProtection
        )
    }

    fun savePinConfig(config: PinConfig) {
        prefs.edit()
            .putString(KEY_PIN_CODE, config.pinCode)
            .putInt(KEY_PIN_LENGTH, config.pinLength)
            .putBoolean(KEY_LOCK_ON_LAUNCH, config.lockOnLaunch)
            .putBoolean(KEY_UNINSTALL_PROTECTION, config.uninstallProtectionEnabled)
            .apply()
    }

    fun setUninstallProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_UNINSTALL_PROTECTION, enabled).apply()
    }

    fun isUninstallProtectionEnabled(): Boolean = prefs.getBoolean(KEY_UNINSTALL_PROTECTION, true)

    fun grantTemporaryUninstallAccess(durationMillis: Long = 60_000L) {
        prefs.edit()
            .putLong(KEY_UNINSTALL_AUTHORIZED_UNTIL, System.currentTimeMillis() + durationMillis)
            .apply()
    }

    fun revokeTemporaryUninstallAccess() {
        prefs.edit().remove(KEY_UNINSTALL_AUTHORIZED_UNTIL).apply()
    }

    fun remainingUninstallBypassSeconds(): Int {
        val until = prefs.getLong(KEY_UNINSTALL_AUTHORIZED_UNTIL, 0L)
        val diff = until - System.currentTimeMillis()
        return if (diff > 0L) ((diff / 1000L).toInt() + 1) else 0
    }

    fun isUninstallBypassActive(): Boolean {
        val until = prefs.getLong(KEY_UNINSTALL_AUTHORIZED_UNTIL, 0L)
        return System.currentTimeMillis() < until
    }

    fun loadAppLimits(): Map<String, Int> {
        val raw = prefs.getString(KEY_LIMITS_JSON, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { pkg ->
                    val seconds = obj.optInt(pkg, -1)
                    if (seconds > 0) put(pkg, seconds)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveAppLimit(packageName: String, limitSeconds: Int?) {
        val current = loadAppLimits().toMutableMap()
        if (limitSeconds == null || limitSeconds <= 0) {
            current.remove(packageName)
        } else {
            current[packageName] = limitSeconds
        }
        val obj = JSONObject()
        current.forEach { (pkg, sec) -> obj.put(pkg, sec) }
        prefs.edit().putString(KEY_LIMITS_JSON, obj.toString()).apply()
    }

    fun loadLockedPackages(): Set<String> {
        ensureSameDayLocks()
        return prefs.getStringSet(KEY_LOCKED_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    fun markPackageLocked(packageName: String, locked: Boolean) {
        ensureSameDayLocks()
        val updated = loadLockedPackages().toMutableSet()
        if (locked) updated.add(packageName) else updated.remove(packageName)
        prefs.edit()
            .putStringSet(KEY_LOCKED_PACKAGES, updated)
            .putString(KEY_LOCKED_DATE, todayKey())
            .apply()
    }

    fun loadAutoExitPackagesToday(): Set<String> {
        ensureSameDayLocks()
        return prefs.getStringSet(KEY_AUTO_EXIT_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    fun recordAutoExitNotice(
        packageName: String,
        appName: String,
        limitSeconds: Int,
        sessionDurationSeconds: Int
    ) {
        ensureSameDayLocks()
        val autoSet = loadAutoExitPackagesToday().toMutableSet().apply { add(packageName) }
        val noticeObj = JSONObject().apply {
            put("appId", packageName)
            put("appName", appName)
            put("limitSeconds", limitSeconds)
            put("sessionDurationSeconds", sessionDurationSeconds)
            put("timestampMillis", System.currentTimeMillis())
        }
        prefs.edit()
            .putStringSet(KEY_AUTO_EXIT_PACKAGES, autoSet)
            .putString(KEY_PENDING_NOTICE_JSON, noticeObj.toString())
            .putString(KEY_LOCKED_DATE, todayKey())
            .apply()
    }

    fun consumePendingAutoExitNotice(): LimitNotice? {
        val raw = prefs.getString(KEY_PENDING_NOTICE_JSON, null) ?: return null
        prefs.edit().remove(KEY_PENDING_NOTICE_JSON).apply()
        return runCatching {
            val obj = JSONObject(raw)
            LimitNotice(
                appId = obj.getString("appId"),
                appName = obj.getString("appName"),
                limitSeconds = obj.getInt("limitSeconds"),
                sessionDurationSeconds = obj.getInt("sessionDurationSeconds"),
                timestampMillis = obj.getLong("timestampMillis")
            )
        }.getOrNull()
    }

    fun clearAllLimitsAndLocks() {
        prefs.edit()
            .remove(KEY_LIMITS_JSON)
            .remove(KEY_LOCKED_PACKAGES)
            .remove(KEY_AUTO_EXIT_PACKAGES)
            .remove(KEY_PENDING_NOTICE_JSON)
            .apply()
    }

    private fun ensureSameDayLocks() {
        val savedDate = prefs.getString(KEY_LOCKED_DATE, null)
        val today = todayKey()
        if (savedDate != today) {
            prefs.edit()
                .putString(KEY_LOCKED_DATE, today)
                .putStringSet(KEY_LOCKED_PACKAGES, emptySet())
                .putStringSet(KEY_AUTO_EXIT_PACKAGES, emptySet())
                .remove(KEY_PENDING_NOTICE_JSON)
                .apply()
        }
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    companion object {
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_PIN_CODE = "pin_code"
        private const val KEY_PIN_LENGTH = "pin_length"
        private const val KEY_LOCK_ON_LAUNCH = "lock_on_launch"
        private const val KEY_UNINSTALL_PROTECTION = "uninstall_protection_enabled"
        private const val KEY_UNINSTALL_AUTHORIZED_UNTIL = "uninstall_authorized_until_ms"
        private const val KEY_LIMITS_JSON = "app_limits_json"
        private const val KEY_LOCKED_PACKAGES = "locked_packages_today"
        private const val KEY_AUTO_EXIT_PACKAGES = "auto_exit_packages_today"
        private const val KEY_LOCKED_DATE = "locked_date_ymd"
        private const val KEY_PENDING_NOTICE_JSON = "pending_limit_notice"
    }
}
