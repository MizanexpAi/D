package com.example.service

import android.app.Activity
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast

/**
 * Real Android OS-Level DeviceAdminReceiver & Device Owner Engine (0% Battery Drain):
 * 1. Standard Device Admin Mode (`ACTION_ADD_DEVICE_ADMIN`):
 *    - Android OS itself blocks uninstalling the app from the Home Screen with 0% background battery.
 * 2. System-Embedded Device Owner Mode (`dpm set-device-owner`):
 *    - Uses `dpm.setPackagesSuspended()` (same OS API as Digital Wellbeing) to turn blocked apps
 *      permanently Greyscale (`ধূসর`) on the Home Screen with 0% background CPU/battery.
 *    - Uses `dpm.setUninstallBlocked()` so Uninstall & Force Stop are permanently disabled by Android OS.
 * 3. Unrestricted Battery Whitelist (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`):
 *    - Prevents Realme ColorOS / Xiaomi / Samsung from ever shutting down the Accessibility Service.
 */
class CoraminDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(CoraminFocusAccessibilityService.KEY_ANTI_UNINSTALL_SHIELD, true)
            .putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true)
            .putLong(CoraminFocusAccessibilityService.KEY_UNINSTALL_ALLOWED_UNTIL_MS, 0L)
            .commit()
        syncOsLevelProtection(context)
        Toast.makeText(
            context,
            "🛡️ System Device Admin Active! OS Uninstall Lock engaged (0% Battery).",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        if (CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs)) {
            CoraminFocusAccessibilityService.triggerEmergencyAntiUninstallIntervention(context)
        }
        return "⚠️ Active Study Lock commitment! Keep Device Admin enabled so Coramin OS cannot be uninstalled."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
        if (CoraminFocusAccessibilityService.shouldBlockUninstallAndTamper(context, prefs)) {
            CoraminFocusAccessibilityService.triggerEmergencyAntiUninstallIntervention(context)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                requestEnableAntiUninstall(context.applicationContext)
            }, 400L)
        }
    }

    companion object {
        fun getComponentName(context: Context): ComponentName {
            return ComponentName(context.applicationContext, CoraminDeviceAdminReceiver::class.java)
        }

        /**
         * Checks whether Coramin OS is genuinely registered as an active Android Device Administrator
         * or Device Owner in the Android OS.
         */
        fun isAntiUninstallActive(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                val admin = getComponentName(context)
                dpm?.isAdminActive(admin) == true || dpm?.isDeviceOwnerApp(context.packageName) == true
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Checks whether Coramin OS has been elevated to full System Device Owner (`dpm set-device-owner`).
         */
        fun isDeviceOwnerActive(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                dpm?.isDeviceOwnerApp(context.packageName) == true
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Checks whether Coramin OS is whitelisted from Realme/ColorOS Battery Optimization (Never Shut Down).
         */
        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            return try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                pm?.isIgnoringBatteryOptimizations(context.packageName) == true
            } catch (_: Throwable) {
                false
            }
        }

        /**
         * Launches Android's native 1-tap popup: "Let app always run in background?" (0% battery loop needed!).
         */
        fun requestIgnoreBatteryOptimizations(context: Context) {
            try {
                if (isIgnoringBatteryOptimizations(context)) {
                    Toast.makeText(
                        context,
                        "✅ Already on Unrestricted Battery Whitelist (Never Shut Down)!",
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                val intent = Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                try {
                    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                } catch (_: Throwable) {
                    Toast.makeText(
                        context,
                        "Open App Info → Battery Usage → Allow background activity",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        /**
         * Launches the REAL Android System `ACTION_ADD_DEVICE_ADMIN` screen so Android OS itself
         * blocks uninstalling Coramin OS from the Home Screen!
         */
        fun requestEnableAntiUninstall(context: Context) {
            try {
                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                prefs.edit()
                    .putBoolean(CoraminFocusAccessibilityService.KEY_ANTI_UNINSTALL_SHIELD, true)
                    .putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true)
                    .commit()

                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                val adminComponent = getComponentName(context)

                if (dpm?.isAdminActive(adminComponent) == true) {
                    syncOsLevelProtection(context)
                    if (!isIgnoringBatteryOptimizations(context)) {
                        requestIgnoreBatteryOptimizations(context)
                    } else {
                        Toast.makeText(
                            context,
                            "🛡️ System Device Admin is Active! OS Uninstall is blocked.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return
                }

                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Activate System Device Admin so Coramin OS cannot be uninstalled from the Home Screen during active 7/15/30-day focus locks (0% battery usage)."
                    )
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
            } catch (_: Throwable) {
                Toast.makeText(
                    context,
                    "Open Settings → Security → Device Admin Apps → Activate Coramin OS",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        /**
         * When Device Owner Mode is active, embeds app blocking & greyscale directly into Android OS
         * (`setPackagesSuspended` + `setUninstallBlocked`) just like Digital Wellbeing with 0% battery!
         */
        fun syncOsLevelProtection(context: Context) {
            try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
                val admin = getComponentName(context)
                if (!dpm.isDeviceOwnerApp(context.packageName)) return

                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                val shouldLockSelf = CoraminFocusAccessibilityService.isMultiDayHardLockActive(prefs) ||
                    prefs.getBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, true)
                dpm.setUninstallBlocked(admin, context.packageName, shouldLockSelf)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val shouldSuspendBlockedApps =
                        CoraminFocusAccessibilityService.isFocusLockOrScheduleActive(prefs, context)
                    val blockedPkgs = CoraminFocusAccessibilityService.getBlockedPackagesSet(prefs)
                        .filter { it != context.packageName }
                        .toTypedArray()

                    if (blockedPkgs.isNotEmpty()) {
                        dpm.setPackagesSuspended(admin, blockedPkgs, shouldSuspendBlockedApps)
                    }

                    // Also ensure any recently unblocked app is unsuspended
                    val unblockedPkgs = prefs.getStringSet(
                        CoraminFocusAccessibilityService.KEY_USER_UNBLOCKED_PACKAGES_SET,
                        emptySet()
                    ).orEmpty().toTypedArray()
                    if (unblockedPkgs.isNotEmpty()) {
                        dpm.setPackagesSuspended(admin, unblockedPkgs, false)
                    }
                }
            } catch (_: Throwable) {
            }
        }

        fun getDeviceOwnerCommand(context: Context): String {
            return "dpm set-device-owner ${context.packageName}/${CoraminDeviceAdminReceiver::class.java.name}"
        }

        fun copyDeviceOwnerCommandToClipboard(context: Context) {
            val cmd = getDeviceOwnerCommand(context)
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Device Owner Command", cmd))
            Toast.makeText(
                context,
                "✅ System Embed Command copied! Run once in Brevent / LADB / Wireless Debugging.",
                Toast.LENGTH_LONG
            ).show()
        }

        fun forceUnlockAndUninstall(context: Context) {
            try {
                val prefs = context.getSharedPreferences("coramin_os_prefs", Context.MODE_PRIVATE)
                if (CoraminFocusAccessibilityService.isAnyLockPeriodActive(prefs, context)) {
                    val rem = CoraminFocusAccessibilityService.getRemainingHardLockLabel(prefs)
                    Toast.makeText(
                        context,
                        "🔒 Lock Period Active ($rem)! Cannot uninstall before the lock period ends.",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
                val editor = prefs.edit()
                    .putLong(CoraminFocusAccessibilityService.KEY_HARD_LOCK_UNTIL_EPOCH_MS, 0L)
                    .putBoolean(CoraminFocusAccessibilityService.KEY_ANTI_UNINSTALL_SHIELD, false)
                    .putBoolean(CoraminFocusAccessibilityService.KEY_STRICT_MODE, false)
                    .putBoolean(CoraminFocusAccessibilityService.KEY_ALWAYS_ENFORCE_BLOCKER, false)
                    .putLong(
                        CoraminFocusAccessibilityService.KEY_UNINSTALL_ALLOWED_UNTIL_MS,
                        System.currentTimeMillis() + 60_000L
                    )
                prefs.all.keys
                    .filter { it.startsWith(CoraminFocusAccessibilityService.KEY_ONE_WAY_APP_LOCK_PREFIX) }
                    .forEach { editor.remove(it) }
                editor.commit()

                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                val admin = getComponentName(context)
                if (dpm != null) {
                    runCatching {
                        if (dpm.isDeviceOwnerApp(context.packageName)) {
                            dpm.setUninstallBlocked(admin, context.packageName, false)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                val allBlocked = CoraminFocusAccessibilityService.getBlockedPackagesSet(prefs).toTypedArray()
                                if (allBlocked.isNotEmpty()) {
                                    dpm.setPackagesSuspended(admin, allBlocked, false)
                                }
                            }
                            @Suppress("DEPRECATION")
                            dpm.clearDeviceOwnerApp(context.packageName)
                        }
                    }
                    runCatching {
                        if (dpm.isAdminActive(admin)) {
                            dpm.removeActiveAdmin(admin)
                        }
                    }
                }

                val uninstallIntent = Intent(Intent.ACTION_DELETE).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(uninstallIntent)
            } catch (_: Throwable) {
                Toast.makeText(
                    context,
                    "✅ All locks & Device Admin removed! You can now update or uninstall freely.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
