package com.example.service

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.MainActivity
import com.example.data.PulseRepository

class PulseDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val repo = PulseRepository(context.applicationContext)
        if (!repo.isUninstallBypassActive()) {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_UNINSTALL_PIN_REQUIRED, true)
            }
            runCatching { context.startActivity(launchIntent) }
            return "PulseGuard Uninstall Protection is active. Enter your security PIN inside PulseGuard to authorize disabling protection."
        }
        return "PulseGuard protection unlocked for owner."
    }

    companion object {
        const val EXTRA_UNINSTALL_PIN_REQUIRED = "extra_uninstall_pin_required"

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, PulseDeviceAdminReceiver::class.java)

        fun isAdminActive(context: Context): Boolean {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                ?: return false
            return dpm.isAdminActive(componentName(context))
        }
    }
}
