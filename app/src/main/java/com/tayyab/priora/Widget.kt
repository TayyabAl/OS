package com.tayyab.priora

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate

/** Today on the home screen, with a button for a new task. */
class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = draw(c)

    companion object {
        private val rows = listOf(R.id.r1, R.id.r2, R.id.r3, R.id.r4)
        fun draw(c: Context) {
            val m = AppWidgetManager.getInstance(c); val me = ComponentName(c, TodayWidget::class.java); if (m.getAppWidgetIds(me).isEmpty()) return
            val now = LocalDate.now(); val l = Store.db.todo.filter { !it.done && it.parent == null && (it.late(now) || it.on(now) == now || it.day == now.toString()) }.sortedWith(smart)
            val v = RemoteViews(c.packageName, R.layout.widget)
            val th = Themes.firstOrNull { it.name == Store.db.theme } ?: Themes[0]
            v.setImageViewBitmap(R.id.scene, Painter.bitmap(th, 480, 300))
            fun open(n: Int, i: Intent) = PendingIntent.getActivity(c, 900 + n, i.setClass(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setTextViewText(R.id.date, fmt(now, "EEE, d MMM")); v.setTextViewText(R.id.count, if (l.isEmpty()) "Nothing left today" else plural(l.size, "thing") + " today")
            rows.forEachIndexed { i, id -> val t = l.getOrNull(i); v.setViewVisibility(id, if (t == null) View.GONE else View.VISIBLE)
                if (t != null) { v.setTextViewText(id, (if (t.late(now)) "Late: " else t.clock?.let { clockText(it) + "  " } ?: "") + t.t); v.setOnClickPendingIntent(id, open(i, Intent("widget-$i").putExtra("task", t.id))) } }
            v.setOnClickPendingIntent(R.id.add, open(8, Intent("com.tayyab.priora.NEW"))); v.setOnClickPendingIntent(R.id.box, open(9, Intent(Intent.ACTION_MAIN)))
            m.updateAppWidget(me, v)
        }
    }
}
