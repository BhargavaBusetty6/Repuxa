package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.database.ExpenseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DashboardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val db = ExpenseDatabase.getDatabase(context)
        val dao = db.expenseDao()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Load currency preference
                val prefs = context.getSharedPreferences("rupexa_settings", Context.MODE_PRIVATE)
                val currencyCode = prefs.getString("currency", "INR") ?: "INR"

                // Fetch transactions and calculate statistics
                val allTx = dao.getAllTransactions().first()
                val totalIncome = allTx.filter { it.type == "INCOME" }.sumOf { it.amount }
                val totalExpense = allTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                val netBalance = totalIncome - totalExpense

                val formattedBalance = formatCurrency(netBalance, currencyCode)
                val formattedIncome = formatCurrency(totalIncome, currencyCode)
                val formattedExpense = formatCurrency(totalExpense, currencyCode)

                val recentTx = allTx.take(3)

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_dashboard)
                    views.setTextViewText(R.id.widget_dash_balance, formattedBalance)
                    views.setTextViewText(R.id.widget_dash_income, formattedIncome)
                    views.setTextViewText(R.id.widget_dash_expense, formattedExpense)

                    if (recentTx.isEmpty()) {
                        views.setViewVisibility(R.id.widget_tx_container, View.GONE)
                        views.setViewVisibility(R.id.widget_tx_empty, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.widget_tx_container, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_tx_empty, View.GONE)

                        // Bind Slot 1
                        if (recentTx.size >= 1) {
                            val tx = recentTx[0]
                            views.setViewVisibility(R.id.widget_tx_item_1, View.VISIBLE)
                            views.setTextViewText(R.id.widget_tx_title_1, tx.title)
                            views.setTextViewText(R.id.widget_tx_cat_1, tx.category)
                            
                            val displayAmount = if (tx.type == "INCOME") {
                                views.setTextColor(R.id.widget_tx_amount_1, android.graphics.Color.parseColor("#81C784"))
                                views.setImageViewResource(R.id.widget_tx_badge_1, R.drawable.widget_badge_green)
                                "+${formatCurrency(tx.amount, currencyCode)}"
                            } else {
                                views.setTextColor(R.id.widget_tx_amount_1, android.graphics.Color.parseColor("#E57373"))
                                views.setImageViewResource(R.id.widget_tx_badge_1, R.drawable.widget_badge_red)
                                "-${formatCurrency(tx.amount, currencyCode)}"
                            }
                            views.setTextViewText(R.id.widget_tx_amount_1, displayAmount)
                        } else {
                            views.setViewVisibility(R.id.widget_tx_item_1, View.GONE)
                        }

                        // Bind Slot 2
                        if (recentTx.size >= 2) {
                            val tx = recentTx[1]
                            views.setViewVisibility(R.id.widget_tx_item_2, View.VISIBLE)
                            views.setTextViewText(R.id.widget_tx_title_2, tx.title)
                            views.setTextViewText(R.id.widget_tx_cat_2, tx.category)
                            
                            val displayAmount = if (tx.type == "INCOME") {
                                views.setTextColor(R.id.widget_tx_amount_2, android.graphics.Color.parseColor("#81C784"))
                                views.setImageViewResource(R.id.widget_tx_badge_2, R.drawable.widget_badge_green)
                                "+${formatCurrency(tx.amount, currencyCode)}"
                            } else {
                                views.setTextColor(R.id.widget_tx_amount_2, android.graphics.Color.parseColor("#E57373"))
                                views.setImageViewResource(R.id.widget_tx_badge_2, R.drawable.widget_badge_red)
                                "-${formatCurrency(tx.amount, currencyCode)}"
                            }
                            views.setTextViewText(R.id.widget_tx_amount_2, displayAmount)
                        } else {
                            views.setViewVisibility(R.id.widget_tx_item_2, View.GONE)
                        }

                        // Bind Slot 3
                        if (recentTx.size >= 3) {
                            val tx = recentTx[2]
                            views.setViewVisibility(R.id.widget_tx_item_3, View.VISIBLE)
                            views.setTextViewText(R.id.widget_tx_title_3, tx.title)
                            views.setTextViewText(R.id.widget_tx_cat_3, tx.category)
                            
                            val displayAmount = if (tx.type == "INCOME") {
                                views.setTextColor(R.id.widget_tx_amount_3, android.graphics.Color.parseColor("#81C784"))
                                views.setImageViewResource(R.id.widget_tx_badge_3, R.drawable.widget_badge_green)
                                "+${formatCurrency(tx.amount, currencyCode)}"
                            } else {
                                views.setTextColor(R.id.widget_tx_amount_3, android.graphics.Color.parseColor("#E57373"))
                                views.setImageViewResource(R.id.widget_tx_badge_3, R.drawable.widget_badge_red)
                                "-${formatCurrency(tx.amount, currencyCode)}"
                            }
                            views.setTextViewText(R.id.widget_tx_amount_3, displayAmount)
                        } else {
                            views.setViewVisibility(R.id.widget_tx_item_3, View.GONE)
                        }
                    }

                    // Open App when clicking the widget
                    val intent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    val pendingIntent = PendingIntent.getActivity(
                        context, 
                        103, 
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_dash_balance, pendingIntent)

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
