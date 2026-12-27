package com.tayyab.lifeos

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONObject

/** Home screen widget: money left, what needs a decision, and what comes next. */
class BriefWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val data = try {
            JSONObject(Store(context).read(Store.WIDGET) ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }
        val views = RemoteViews(context.packageName, R.layout.widget)
        views.setTextViewText(R.id.w_a, data.optString("a", context.getString(R.string.app_name)))
        views.setTextViewText(R.id.w_b, data.optString("b", context.getString(R.string.widget_empty)))
        views.setTextViewText(R.id.w_c, data.optString("c", ""))
        views.setOnClickPendingIntent(R.id.w_root, open(context, 1, "go:today"))
        views.setOnClickPendingIntent(R.id.w_add, open(context, 2, "add"))
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    private fun open(context: Context, code: Int, go: String) = PendingIntent.getActivity(
        context, code,
        Intent(context, MainActivity::class.java).setAction("widget.$go").putExtra("go", go),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BriefWidget::class.java))
            if (ids.isNotEmpty()) BriefWidget().onUpdate(context, manager, ids)
        }
    }
}
