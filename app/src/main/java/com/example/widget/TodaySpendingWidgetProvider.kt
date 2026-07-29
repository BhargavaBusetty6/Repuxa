package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.database.ExpenseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class TodaySpendingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val db = ExpenseDatabase.getDatabase(context)
        val dao = db.expenseDao()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Get start of today in local time
                val calendar = Calendar.getInstance()
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val startOfToday = calendar.timeInMillis

                // Load currency preference
                val prefs = context.getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
                val currencyCode = prefs.getString("currency", "INR") ?: "INR"

                // Fetch transactions and calculate today's spending
                val allTx = dao.getAllTransactions().first()
                val todayExpenses = allTx.filter { it.timestamp >= startOfToday && it.type == "EXPENSE" }

                val todaySpendSum = todayExpenses.sumOf { it.amount }
                val todaySpendCount = todayExpenses.size

                val formattedSum = formatCurrency(todaySpendSum, currencyCode)
                val countText = if (todaySpendCount == 1) "1 transaction" else "$todaySpendCount transactions"

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_today_spending)
                    views.setTextViewText(R.id.widget_today_amount, formattedSum)
                    views.setTextViewText(R.id.widget_today_count, countText)

                    // Open App when clicking the widget
                    val intent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    val pendingIntent = PendingIntent.getActivity(
                        context, 
                        101, 
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_title, pendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_today_amount, pendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_footer, pendingIntent)

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun getCurrencySymbol(code: String): String {
        return when (code) {
            "INR" -> "₹"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "JPY" -> "¥"
            "AUD" -> "A$"
            "CAD" -> "C$"
            "SGD" -> "S$"
            else -> "₹"
        }
    }

    private fun formatCurrency(amount: Double, code: String): String {
        val symbol = getCurrencySymbol(code)
        return if (code == "JPY") {
            "$symbol%,.0f".format(amount)
        } else {
            "$symbol%,.2f".format(amount)
        }
    }
}
