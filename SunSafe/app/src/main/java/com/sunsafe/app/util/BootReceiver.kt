package com.sunsafe.app.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sunsafe.app.worker.DailyReminderWorker
import com.sunsafe.app.worker.UvCheckWorker

/**
 * BroadcastReceiver that triggers after device boot.
 * Re-schedules WorkManager tasks that were lost on reboot.
 *
 * Requires: android.permission.RECEIVE_BOOT_COMPLETED
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Re-schedule UV check worker
            UvCheckWorker.schedule(context)
            // Daily reminder is scheduled with saved preferences — use defaults here
            DailyReminderWorker.schedule(context, 9, 0)
        }
    }
}
