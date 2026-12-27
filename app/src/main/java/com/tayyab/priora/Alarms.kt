package com.tayyab.priora

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Reminders that ring on the phone at the minute, with or without internet. */
object Alarms {
    private const val MAX = 80

    fun channel(c: Context) = c.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(NotificationChannel("tasks", "Task reminders", NotificationManager.IMPORTANCE_HIGH))

    fun allowed(c: Context) = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun pi(c: Context, code: Int, i: Intent? = null) = PendingIntent.getBroadcast(c, code, i ?: Intent(c, AlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or if (i == null) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT)

    /** Set the next alarms again from the tasks as they are now. */
    @Synchronized fun plan() {
        val c = Store.app; val db = Store.db; runCatching { TodayWidget.draw(c) }; val am = c.getSystemService(AlarmManager::class.java)
        val now = LocalDateTime.now(); val list = ArrayList<Pair<LocalDateTime, Intent>>()
        if (db.reminders) db.tasks.filter { !it.done && it.rem != null && it.time != null && it.due != null }.forEach { t ->
            val clock = t.clock ?: return@forEach; var at = t.on()!!.atTime(clock).minusMinutes(t.rem!!.toLong())
            if (at <= now && t.meets && t.rep != null) Parse.next(t.rep, t.on()!!, t.on()!!)?.let { at = it.atTime(clock).minusMinutes(t.rem.toLong()) }
            if (at > now) list += at to Intent(c, AlarmReceiver::class.java).putExtra("id", t.id)
        }
        if (db.morning && db.welcomed) for (i in 0L..6L) LocalDate.now().plusDays(i).atTime(LocalTime.of(8, 0)).let {
            if (it > now) list += it to Intent(c, AlarmReceiver::class.java).putExtra("morning", true) }
        for (n in 0 until MAX) pi(c, n)?.let { am.cancel(it); it.cancel() }
        list.sortedBy { it.first }.take(MAX).forEachIndexed { n, (at, i) ->
            val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); val p = pi(c, n, i)!!
            try {
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
            } catch (e: SecurityException) { Log.w("Priora", "exact alarm refused"); am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p) }
        }
    }

    fun show(c: Context, id: Int, title: String, text: String, task: String?) {
        if (!allowed(c)) return
        val open = PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java).setAction("open-$id").putExtra("task", task).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, "tasks").setSmallIcon(R.drawable.icon_mono).setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_REMINDER)
        if (task != null) for ((what, label) in if (Store.task(task)?.meets == true) emptyList() else listOf("done" to "Done", "hour" to "In 1 hour", "tomorrow" to "Tomorrow"))
            n.addAction(0, label, PendingIntent.getBroadcast(c, id, Intent(c, AlarmReceiver::class.java).setAction(what).putExtra("id", task).putExtra("n", id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        c.getSystemService(NotificationManager::class.java).notify(id, n.build())
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val db = Store.db; val today = LocalDate.now()
        if (i.getBooleanExtra("morning", false)) {
            val open = db.tasks.filter { !it.done && it.parent == null && it.due != null }
            val all = open.filter { it.on() == today }.sortedWith(smart); val now = all.filter { !it.meets }; val meet = all.filter { it.meets }; val late = open.count { it.late() }
            val say = listOfNotNull(meet.size.takeIf { it > 0 }?.let { plural(it, "event") }, now.size.takeIf { it > 0 }?.let { plural(it, "task") }, late.takeIf { it > 0 }?.let { "$it overdue" })
            if (say.isNotEmpty()) Alarms.show(c, 1, "Your day", say.joinToString(", ") + (all.firstOrNull()?.let { ". First: ${it.t}" } ?: ""), null)
            Alarms.plan(); return
        }
        val t = Store.task(i.getStringExtra("id")) ?: return
        val n = i.getIntExtra("n", t.id.hashCode())
        val nm = c.getSystemService(NotificationManager::class.java)
        when (i.action) {
            "done" -> { Store.complete(t.id); nm.cancel(n) }
            "hour" -> { LocalDateTime.now().plusHours(1).let { x -> Store.change(t.id) { it.copy(due = x.toLocalDate().toString(), time = "%02d:%02d".format(java.util.Locale.ROOT, x.hour, x.minute), rem = 0) } }; nm.cancel(n) }
            "tomorrow" -> { Store.change(t.id) { it.copy(due = today.plusDays(1).toString()) }; nm.cancel(n) }
            else -> {
                if (!t.done) Alarms.show(c, n, t.t, listOfNotNull(t.clock?.let(::clockText), t.place.ifEmpty { null }, Store.project(t.proj)?.name).joinToString(", "), t.id)
                Alarms.plan()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) = Alarms.plan()
}
