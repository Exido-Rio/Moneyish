package com.aditya.moneyish.core.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

class GoalCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        launchWidgetUpdate {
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

