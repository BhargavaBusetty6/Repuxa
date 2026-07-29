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

class BalanceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val db = ExpenseDatabase.getDatabase(context)
        val dao = db.expenseDao()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Load currency preference
                val prefs = context.getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
                val currencyCode = prefs.getString("currency", "INR") ?: "INR"

                // Fetch transactions and calculate balance summaries
                val allTx = dao.getAllTransactions().first()
                val totalIncome = allTx.filter { it.type == "INCOME" }.sumOf { it.amount }
                val totalExpense = allTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                val netBalance = totalIncome - totalExpense

                val formattedBalance = formatCurrency(netBalance, currencyCode)
                val formattedIncome = formatCurrency(totalIncome, currencyCode)
                val formattedExpense = formatCurrency(totalExpense, currencyCode)

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_balance_summary)
                    views.setTextViewText(R.id.widget_net_balance, formattedBalance)
                    views.setTextViewText(R.id.widget_income, formattedIncome)
                    views.setTextViewText(R.id.widget_expense, formattedExpense)

                    // Open App when clicking the widget
                    val intent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    val pendingIntent = PendingIntent.getActivity(
                        context, 
                        102, 
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_net_balance, pendingIntent)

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
        val absoluteValue = kotlin.math.abs(amount)
        val formatted = if (code == "JPY") {
            "$symbol%,.0f".format(absoluteValue)
        } else {
            "$symbol%,.2f".format(absoluteValue)
        }
        return if (amount < 0) "-$formatted" else formatted
    }
}
