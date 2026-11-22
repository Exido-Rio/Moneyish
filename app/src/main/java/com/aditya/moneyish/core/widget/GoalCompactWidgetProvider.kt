package com.aditya.moneyish.core.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class GoalCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            WidgetUpdater.updateWidgets(
                context = context,
                appWidgetManager = appWidgetManager,
                safeSpendIds = intArrayOf(),
                monthOverviewIds = intArrayOf(),
                focusCombinedIds = intArrayOf(),
                quitStreakIds = intArrayOf(),
                goalCompactIds = appWidgetIds,
            )
        }
    }
}

