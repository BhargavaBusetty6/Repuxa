package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            // Reschedule alarms after device reboot
            NotificationScheduler.scheduleDailyNightReminder(context)
            return
        }

        val type = intent.getStringExtra("EXTRA_NOTIF_TYPE") ?: return
        val id = intent.getIntExtra("EXTRA_NOTIF_ID", 1001)
        val title = intent.getStringExtra("EXTRA_NOTIF_TITLE") ?: "Rupexa Alert"
        val text = intent.getStringExtra("EXTRA_NOTIF_TEXT") ?: "Check your budget & expenses in Rupexa."

        // Show system notification
        NotificationHelper.showNotification(context, id, title, text)

        // If daily night reminder fired, schedule for tomorrow night at 10:00 PM
        if (type == NotificationScheduler.TYPE_DAILY_NIGHT_REMINDER) {
            NotificationScheduler.scheduleDailyNightReminder(context)
        }
    }
}
