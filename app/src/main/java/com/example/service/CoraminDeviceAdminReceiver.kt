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
        Toast.makeText(
            context,
            "🛡️ Anti-Uninstall Protection Enabled! App cannot be uninstalled.",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "⚠️ Warning: Disabling Anti-Uninstall Protection breaks your 30-Day Study Lock commitment! Stay focused!"
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Toast.makeText(
            context,
            "Anti-Uninstall Protection disabled",
            Toast.LENGTH_SHORT
        ).show()
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context.applicationContext, CoraminDeviceAdminReceiver::class.java)
        }

        fun isAntiUninstallActive(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    ?: return false
                dpm.isAdminActive(getComponentName(context))
            } catch (_: Throwable) {
                false
            }
        }

        fun requestEnableAntiUninstall(context: Context) {
            try {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, getComponentName(context))
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Prevents uninstalling Coramin OS during an active 30-Day or 57-Minute Study Lock."
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                Toast.makeText(context, "Unable to open Device Admin screen", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
