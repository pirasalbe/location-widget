package com.pirasalbe.locationwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

class LocationWidget : AppWidgetProvider() {
    override fun onReceive(c: Context, intent: android.content.Intent) {
        if (intent.action == android.content.Intent.ACTION_CONFIGURATION_CHANGED) Scheduler.renderNow(c, false)
        else super.onReceive(c, intent)
    }

    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        Scheduler.renderNow(c, false); Scheduler.schedule(c)
    }
    // Fires when the user resizes the widget: re-render at the new size from cached location/tiles.
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) {
        Scheduler.renderNow(c, false)
    }
    override fun onEnabled(c: Context) { Scheduler.schedule(c) }
    override fun onDisabled(c: Context) { Scheduler.cancel(c) }
}
