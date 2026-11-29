package com.siddumoni.fakecall.trigger

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.siddumoni.fakecall.R

/** A one-tap home screen button that schedules a call. */
class QuickCallWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val tap =
            PendingIntent.getActivity(
                context,
                0,
                QuickCallActivity.intent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val views = RemoteViews(context.packageName, R.layout.widget_quick_call)
        views.setOnClickPendingIntent(R.id.widget_quick_call, tap)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }
}
