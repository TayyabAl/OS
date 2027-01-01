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

    fun channel(c: Context) = c.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(NotificationChannel("tasks", "Task reminders", NotificationManager.IMPORTANCE_HIGH), NotificationChannel("next", "Next task countdown", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) }))

    fun allowed(c: Context) = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun pi(c: Context, code: Int, i: Intent? = null) = PendingIntent.getBroadcast(c, code, i ?: Intent(c, AlarmReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or if (i == null) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT)

    /** Set the next alarms again from the tasks as they are now. */
    @Synchronized fun plan() {
        val c = Store.app; val db = Store.db; runCatching { TodayWidget.draw(c); NextWidget.draw(c) }; val am = c.getSystemService(AlarmManager::class.java)
        val now = LocalDateTime.now(); val list = ArrayList<Pair<LocalDateTime, Intent>>()
        if (db.reminders) db.todo.filter { !it.done && it.rem != null && it.time != null && it.due != null }.forEach { t ->
            val clock = t.clock ?: return@forEach; var at = t.on()!!.atTime(clock).minusMinutes(t.rem!!.toLong())
            if (at <= now && t.meets && t.rep != null) Parse.next(t.rep, t.on()!!, t.on()!!)?.let { at = it.atTime(clock).minusMinutes(t.rem.toLong()) }
            if (at > now) list += at to Intent(c, AlarmReceiver::class.java).putExtra("id", t.id)
        }
        if (db.morning && db.welcomed) for (i in 0L..6L) LocalDate.now().plusDays(i).atTime(LocalTime.of(8, 0)).let {
            if (it > now) list += it to Intent(c, AlarmReceiver::class.java).putExtra("morning", true) }
        if (db.evening && db.welcomed) for (i in 0L..6L) LocalDate.now().plusDays(i).atTime(LocalTime.of(21, 0)).let { if (it > now) list += it to Intent(c, AlarmReceiver::class.java).putExtra("evening", true) }
        if (db.reminders) db.habits.forEach { h -> Habits.slots(h).forEachIndexed { n, s -> if (s.isNotEmpty()) { val t = LocalTime.parse(s); (0L..7L).map { LocalDate.now().plusDays(it) }.firstOrNull { Habits.due(h, it) && it.atTime(t) > now }?.let { list += it.atTime(t) to Intent(c, AlarmReceiver::class.java).putExtra("habit", h.id).putExtra("slot", n) } } } }
        if (db.reminders) db.more.items.filter { it.kind == "meet" && it.s("result").isEmpty() }.forEach { m -> val t = Sales.time(m); val d = m.d("date"); if (t != null && d != null) { val at = d.atTime(t).minusMinutes(30); if (at > now && d < LocalDate.now().plusDays(9)) list += at to Intent(c, AlarmReceiver::class.java).putExtra("meet", m.id) } }
        if (db.reminders) db.habits.filter { it.time.isNotEmpty() }.forEach { h -> val t = LocalTime.parse(h.time); (0L..7L).map { LocalDate.now().plusDays(it) }.firstOrNull { Habits.due(h, it) && it.atTime(t) > now }?.let { list += it.atTime(t) to Intent(c, AlarmReceiver::class.java).putExtra("habit", h.id) } }
        if (db.reminders && db.welcomed) { Life.calls(db, LocalDate.now()).forEach { (d, t) -> d.atTime(9, 0).let { if (it > now) list += it to Intent(c, AlarmReceiver::class.java).putExtra("life", t.first).putExtra("text", t.second) } }
            if (db.lineAt.isNotEmpty()) LocalTime.parse(db.lineAt).let { t -> (0L..5L).map { LocalDate.now().plusDays(it) }.filter { it.atTime(t) > now }.forEach { list += it.atTime(t) to Intent(c, AlarmReceiver::class.java).putExtra("line", it.toString()) } } }
        if (db.reminders && db.welcomed) { Items.calls(db.more, now).forEach { x -> list += x.at to Intent(c, AlarmReceiver::class.java).putExtra("life", x.title).putExtra("text", x.text).putExtra("go", x.go) }
            Prayer.calls(db.more.namaz, now).forEach { (at, k) -> list += at to Intent(c, AlarmReceiver::class.java).putExtra("namaz", k) } }
        if (db.reminders) { Health.calls(db.more.meds, now).forEach { (at, m, k) -> list += at to Intent(c, AlarmReceiver::class.java).putExtra("med", m.id).putExtra("dose", k) }
            db.more.visits.filter { it.next.isNotEmpty() }.forEach { v -> val d = LocalDate.parse(v.next); listOf(d.minusDays(1) to "Tomorrow", d to "Today").forEach { (x, s) -> x.atTime(9, 0).let { if (it > now && it < now.plusDays(31)) list += it to Intent(c, AlarmReceiver::class.java).putExtra("life", "Doctor's visit").putExtra("text", s + if (db.more.medHide || v.doctor.isEmpty()) "" else ", ${v.doctor}") } } } }
        if (db.reminders) runCatching { Watch.calls(c, db, now).forEach { g -> list += g.at to Intent(c, AlarmReceiver::class.java).putExtra("life", "Leave now: ${g.title}").putExtra("text", "About ${g.min} min on the way, without the traffic").putExtra("go", "home") } }
        db.focus.takeIf { it.phase.isNotEmpty() && it.end > 0 }?.let { list += LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(it.end), ZoneId.systemDefault()) to Intent(c, AlarmReceiver::class.java).putExtra("focus", true) }
        val next = upcoming(db); if (next != null) list += LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(next.at + 500), ZoneId.systemDefault()) to Intent(c, AlarmReceiver::class.java).putExtra("next", true)
        runCatching { pinned(c, db, next) }
        for (n in 0 until MAX) pi(c, n)?.let { am.cancel(it); it.cancel() }
        list.sortedBy { it.first }.take(MAX).forEachIndexed { n, (at, i) ->
            val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); val p = pi(c, n, i)!!
            try {
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
            } catch (e: SecurityException) { Log.w("Priora", "exact alarm refused"); am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p) }
        }
    }

    private var shown = ""
    /** One quiet notification that stays: the running focus timer, or the next task, counting down by itself. */
    private fun pinned(c: Context, db: Db, next: Upcoming?) { val nm = c.getSystemService(NotificationManager::class.java); val f = db.focus; val run = f.phase.isNotEmpty() && f.end > 0
        val end = if (run) f.end else next?.at ?: 0; val title = if (run) f.phase else next?.task?.t ?: ""
        if (!allowed(c) || end == 0L || !run && !db.pinNext) { nm.cancel(2); shown = ""; return }
        val k = "$title$end"; if (k == shown) return; shown = k
        nm.notify(2, NotificationCompat.Builder(c, "next").setSmallIcon(R.drawable.icon_mono).setContentTitle(title).setContentText(if (run) "Round ${f.round} of ${f.rounds}" else "Next, at " + clockText(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(end), ZoneId.systemDefault()).toLocalTime()))
            .setWhen(end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setTimeoutAfter(end - System.currentTimeMillis() + 1000).setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setColor(0xFFE2B04A.toInt()).setColorized(true)
            .setContentIntent(PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java).setAction("pinned").apply { if (run) putExtra("go", "focus") else putExtra("task", next!!.task.id) }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()) }

    fun show(c: Context, id: Int, title: String, text: String, task: String?, go: String? = null, dose: Pair<String, String>? = null) {
        if (!allowed(c)) return
        val open = PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java).setAction("open-$id").putExtra("task", task).putExtra("go", go).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, "tasks").setSmallIcon(R.drawable.icon_mono).setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_REMINDER)
        if (task != null) for ((what, label) in if (Store.task(task)?.meets == true) emptyList() else listOf("done" to "Done", "hour" to "In 1 hour", "tomorrow" to "Tomorrow"))
            n.addAction(0, label, PendingIntent.getBroadcast(c, id, Intent(c, AlarmReceiver::class.java).setAction(what).putExtra("id", task).putExtra("n", id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        if (dose != null) n.addAction(0, "Taken", PendingIntent.getBroadcast(c, id, Intent(c, AlarmReceiver::class.java).setAction("taken").putExtra("med", dose.first).putExtra("dose", dose.second).putExtra("n", id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        c.getSystemService(NotificationManager::class.java).notify(id, n.build().apply { if (task != null && Store.db.insist) flags = flags or android.app.Notification.FLAG_INSISTENT })
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Quiet.check(c); val db = Store.db; val today = LocalDate.now()
        if (i.getBooleanExtra("morning", false)) {
            val open = db.todo.filter { !it.done && it.parent == null && it.due != null }
            val all = open.filter { it.on() == today }.sortedWith(smart); val now = all.filter { !it.meets }; val meet = all.filter { it.meets }; val late = open.count { it.late() }
            val say = listOfNotNull(meet.size.takeIf { it > 0 }?.let { plural(it, "event") }, now.size.takeIf { it > 0 }?.let { plural(it, "task") }, late.takeIf { it > 0 }?.let { "$it overdue" })
            val text = Aims.morning(db, today); if (say.isNotEmpty() || text.isNotEmpty()) Alarms.show(c, 1, if (say.isEmpty()) "Your day" else "Today: " + say.joinToString(", "), text.ifEmpty { "Choose three things for today" }, null, "review")
            Alarms.plan(); return
        }
        if (i.getBooleanExtra("evening", false)) { val left = db.todo.count { !it.done && it.parent == null && !it.meets && (it.on() == today || it.late() || it.day == today.toString()) }; val done = db.todo.count { it.done && it.parent == null && dayOf(it.doneAt) == today }
            if (left + done > 0) Alarms.show(c, 4, "Close the day", "$done done, $left left. A minute now makes tomorrow lighter.", null, "review"); Alarms.plan(); return }
        i.getStringExtra("meet")?.let { id -> db.more.items.firstOrNull { it.id == id && it.s("result").isEmpty() }?.let { m -> Alarms.show(c, m.id.hashCode(), "In 30 minutes: ${Sales.name(m, db.more.items)}", listOf(Sales.time(m)?.let(::clockText).orEmpty(), m.s("place")).filter { it.isNotEmpty() }.joinToString(", "), null, "sales") }; Alarms.plan(); return }
        i.getStringExtra("habit")?.let { id -> db.habits.firstOrNull { it.id == id }?.let { h -> val s = i.getIntExtra("slot", -1); if (s >= 0) { if (!Habits.slot(h, today, s)) Alarms.show(c, h.id.hashCode() + s, h.name, "${s + 1} of ${h.target} today", null, "habits") } else if (!Habits.met(h, today)) Alarms.show(c, h.id.hashCode(), h.name, Habits.streak(h, today).let { if (it > 0) "${plural(it, "day")} in a row so far" else "Start today" }, null, "habits") }; Alarms.plan(); return }
        i.getStringExtra("med")?.let { id -> val k = i.getStringExtra("dose") ?: ""; val m = db.more.meds.firstOrNull { it.id == id }
            if (m != null && i.action == "taken") { if (k !in m.took) Health.take(id, k); c.getSystemService(NotificationManager::class.java).cancel(i.getIntExtra("n", 0)) }
            else if (m != null && k !in m.took) { val who = db.more.people.firstOrNull { it.id == m.who }?.name.orEmpty(); val hide = db.more.medHide || db.more.medLock; Alarms.show(c, (id + k).hashCode(), if (hide) "Time for a medicine" else m.name, if (hide) "" else listOf(m.dose, if (db.more.people.size > 1) who else "").filter { it.isNotBlank() }.joinToString(", "), null, "meds", id to k) }
            Alarms.plan(); return }
        i.getStringExtra("life")?.let { Alarms.show(c, it.hashCode(), it, i.getStringExtra("text") ?: "", null, i.getStringExtra("go") ?: "life"); Alarms.plan(); return }
        i.getStringExtra("namaz")?.let { Alarms.show(c, 6, it, "It is time for $it", null, "namaz"); Alarms.plan(); return }
        i.getStringExtra("line")?.let { Alarms.show(c, 5, "For today", Life.line(db, LocalDate.parse(it)), null, "lines"); Alarms.plan(); return }
        if (i.getBooleanExtra("focus", false)) { if (!Focus.check()) Alarms.plan(); return }
        if (i.getBooleanExtra("next", false)) { Alarms.plan(); return }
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
