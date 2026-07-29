package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetHelper {
    fun updateAllWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)

        // Update Today Spending Widget
        val todayIntent = Intent(context, TodaySpendingWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val todayIds = appWidgetManager.getAppWidgetIds(ComponentName(context, TodaySpendingWidgetProvider::class.java))
        if (todayIds.isNotEmpty()) {
            todayIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, todayIds)
            context.sendBroadcast(todayIntent)
        }

        // Update Balance Summary Widget
        val balanceIntent = Intent(context, BalanceWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val balanceIds = appWidgetManager.getAppWidgetIds(ComponentName(context, BalanceWidgetProvider::class.java))
        if (balanceIds.isNotEmpty()) {
            balanceIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, balanceIds)
            context.sendBroadcast(balanceIntent)
        }

        // Update Dashboard Widget
        val dashIntent = Intent(context, DashboardWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val dashIds = appWidgetManager.getAppWidgetIds(ComponentName(context, DashboardWidgetProvider::class.java))
        if (dashIds.isNotEmpty()) {
            dashIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, dashIds)
            context.sendBroadcast(dashIntent)
        }
    }
}
