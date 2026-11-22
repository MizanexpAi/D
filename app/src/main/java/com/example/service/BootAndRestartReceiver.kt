package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.audio.VoiceReminderEngine
import com.example.data.CoraminDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores exact Habit Alarms and OS-level Device Owner package suspensions automatically
 * whenever the phone boots up or the app is updated. Uses 0% background battery.
 */
class BootAndRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        // Sync OS-level suspended packages if Device Owner is active
        runCatching {
            CoraminDeviceAdminReceiver.syncOsLevelProtection(appContext)
        }

        // Auto-restore active Floating Task & Study Schedule windows if enabled
        runCatching {
            com.example.floating.FloatingBoardStore.ensureLoaded(appContext)
            if (com.example.floating.FloatingBoardStore.isBoardActive.value &&
                CoraminFocusAccessibilityService.isOverlayPermissionGranted(appContext) &&
                com.example.floating.FloatingBoardStore.getActiveFloatingItems(appContext).isNotEmpty()
            ) {
                com.example.floating.FloatingTaskBoardService.launchOrSync(appContext)
            }
        }

        // Re-schedule all exact Habit Alarms on boot or app update
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = CoraminDatabase.getInstance(appContext)
                val habits = db.coraminDao().getAllHabitsOnce()
                VoiceReminderEngine.syncAllHabitAlarms(appContext, habits)
            } catch (_: Throwable) {
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
