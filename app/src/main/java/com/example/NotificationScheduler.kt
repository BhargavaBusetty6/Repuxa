package com.example

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object NotificationScheduler {
    const val TYPE_BILL_DUE = "BILL_DUE"
    const val TYPE_DAILY_NIGHT_REMINDER = "DAILY_NIGHT_REMINDER"

    const val REQ_CODE_DAILY_REMINDER = 9001

    /**
     * Schedules a daily night notification at 10:00 PM (22:00) reminding the user to log expenses.
     */
    fun scheduleDailyNightReminder(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("EXTRA_NOTIF_TYPE", TYPE_DAILY_NIGHT_REMINDER)
                putExtra("EXTRA_NOTIF_ID", REQ_CODE_DAILY_REMINDER)
                putExtra("EXTRA_NOTIF_TITLE", "Daily Expense Reminder 🌙")
                putExtra("EXTRA_NOTIF_TEXT", "Have you uploaded your expenses today? Tap to record your daily spending in Rupexa.")
            }

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_CODE_DAILY_REMINDER,
                intent,
                pendingFlags
            )

            // Set target time to 10:00 PM (22:00) today or tomorrow
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 22)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Schedules a notification for a bill or EMI due date at exactly 10:00 AM on that date.
     */
    fun scheduleBillDueNotification(
        context: Context,
        billId: String,
        billTitle: String,
        amount: Double,
        dueDateMillis: Long
    ) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val notifId = billId.hashCode()

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("EXTRA_NOTIF_TYPE", TYPE_BILL_DUE)
                putExtra("EXTRA_NOTIF_ID", notifId)
                putExtra("EXTRA_NOTIF_TITLE", "Bill Due Today: $billTitle ⏰")
                putExtra("EXTRA_NOTIF_TEXT", "An amount of ₹$amount for '$billTitle' is due today at 10:00 AM. Tap to view & pay.")
            }

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                notifId,
                intent,
                pendingFlags
            )

            // Calculate 10:00 AM on the bill's due date
            val calendar = Calendar.getInstance().apply {
                timeInMillis = dueDateMillis
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Only schedule if 10:00 AM on due date is in the future
            if (calendar.timeInMillis > System.currentTimeMillis()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Cancels a pending bill notification.
     */
    fun cancelBillNotification(context: Context, billId: String) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val notifId = billId.hashCode()
            val intent = Intent(context, NotificationReceiver::class.java)
            val pendingFlags = PendingIntent.FLAG_NO_CREATE or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            val pendingIntent = PendingIntent.getBroadcast(context, notifId, intent, pendingFlags)
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
