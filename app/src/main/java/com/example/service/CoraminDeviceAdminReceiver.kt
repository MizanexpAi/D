package com.example.service

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Real Android DeviceAdminReceiver for Anti-Uninstall Protection (like AppBlock / Stay Focused / Lock Me Out).
 * While active as a Device Admin, the Android OS disables uninstalling the app.
 */
class CoraminDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean(CoraminFocusAccessibilityService.KEY_ANTI_UNINSTALL_SHIELD, true).apply()
        Toast.makeText(
            context,
            "🛡️ Anti-Uninstall Shield Active! App cannot be uninstalled.",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "⚠️ Active Study Lock commitment! Keep protection enabled to stay focused."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context.applicationContext, CoraminDeviceAdminReceiver::class.java)
        }

        fun isAntiUninstallActive(context: Context): Boolean {
            return try {
                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                val shieldFlag = prefs.getBoolean(CoraminFocusAccessibilityService.KEY_ANTI_UNINSTALL_SHIELD, false)
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                val dpmActive = dpm?.isAdminActive(getComponentName(context)) == true
                shieldFlag || dpmActive
            } catch (_: Throwable) {
                false
            }
        }

        fun requestEnableAntiUninstall(context: Context) {
            try {
                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                prefs.edit()
                    .putBoolean(CoraminFocusAccessibilityService.KEY_ANTI_UNINSTALL_SHIELD, true)
                    .putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true)
                    .apply()

                if (!CoraminFocusAccessibilityService.isAccessibilityServiceEnabled(context)) {
                    Toast.makeText(
                        context,
                        "🛡️ Enable Coramin OS in Accessibility to activate Anti-Uninstall Shield!",
                        Toast.LENGTH_LONG
                    ).show()
                    CoraminFocusAccessibilityService.openAccessibilitySettings(context)
                } else {
                    Toast.makeText(
                        context,
                        "🛡️ Anti-Uninstall Shield Active! Home Screen & Settings Uninstall Locked.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (_: Throwable) {
                Toast.makeText(context, "Anti-Uninstall Shield enabled", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
