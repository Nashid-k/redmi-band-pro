package com.redmibandpro.apple

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.redmibandpro.apple.data.HealthStore

/** Simple home screen widget: today's steps, last sleep and latest heart rate. */
class BandWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val health = runCatching { HealthStore(context).load() }.getOrNull()
        val today = health?.today()
        val sleep = health?.latestSleep()
        val steps = today?.totalSteps ?: 0
        val kcal = today?.totalActiveKcal ?: 0
        val sleepText = sleep?.let { "${it.asleepMin / 60}h ${it.asleepMin % 60}m" } ?: "–"
        val hr = today?.restingHr?.let { "$it bpm" } ?: today?.avgHr?.let { "$it bpm" } ?: "–"
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_band)
            views.setTextViewText(R.id.widget_steps, "$steps steps")
            views.setTextViewText(R.id.widget_kcal, "$kcal kcal")
            views.setTextViewText(R.id.widget_sleep, sleepText)
            views.setTextViewText(R.id.widget_hr, hr)
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
