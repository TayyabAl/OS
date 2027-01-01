@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

import java.time.YearMonth

import androidx.activity.compose.BackHandler

import android.app.NotificationManager
import android.app.PendingIntent

/** Places the user named: what waits there, and what to think of on leaving. */
object Spots { const val KIND = "spot"
    val Types = listOf("Home", "Work", "Masjid", "Shop", "Petrol pump", "Family", "Other")
    fun icon(t: String) = when (t) { "Home" -> "house"; "Work" -> "building-2"; "Masjid" -> "moon"; "Shop" -> "store"; "Petrol pump" -> "fuel"; "Family" -> "users"; else -> "map-pin" }
    fun all(m: Extra) = m.items.filter { it.kind == KIND }
    fun geo(i: Item): Pair<Double, Double>? = i.s("geo").split(",").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }?.let { it[0] to it[1] }
    fun far(i: Item, la: Double, ln: Double): Double? = geo(i)?.let { Out.metres(it.first, it.second, la, ln) }
    /** How near is there, in metres. */
    fun size(i: Item) = i.n("r").takeIf { it > 0 } ?: when (i.s("type")) { "Masjid" -> 100.0; "Shop", "Petrol pump" -> 300.0; else -> 200.0 }
    /** The places the phone is in. One that it was in already is left a little later, so that it does not jump in and out. */
    fun inside(l: List<Item>, was: Set<String>, la: Double, ln: Double, acc: Double = 0.0): Set<String> = l.filter { i -> val d = far(i, la, ln); d != null && d <= size(i) + if (i.id in was) 80 + minOf(acc, 300.0) else 0.0 }.map { it.id }.toSet()

    // ---- tasks that wait for a place ----
    fun link(m: Extra, task: String) = m.items.firstOrNull { it.id == "at/$task" }
    fun set(task: String, spot: String, out: Boolean) { if (spot.isEmpty()) more { m -> m.copy(items = m.items.filter { it.id != "at/$task" }) } else Items.save(Item("at/$task", "at", mapOf("spot" to spot, "way" to if (out) "out" else "in"))) }
    /** The place a task waits for: its own, or the one of its project. */
    fun of(m: Extra, t: Task): Item? { val l = all(m); link(m, t.id)?.let { a -> return l.firstOrNull { it.id == a.s("spot") } }; return if (t.proj == null) null else l.firstOrNull { it.s("proj") == t.proj } }
    fun waiting(db: Db, spot: Item, out: Boolean, now: LocalDate): List<Task> = db.todo.filter { t -> !t.done && !t.hist && t.parent == null && (t.on()?.let { it <= now } ?: true) && of(db.more, t)?.id == spot.id && (link(db.more, t.id)?.s("way") == "out") == out }
    fun tell(db: Db, t: Task): String? { val p = of(db.more, t) ?: return null; return (if (link(db.more, t.id)?.s("way") == "out") "Leaving " else "At ") + p.s("name") }
    val Carry = listOf("Keys", "Wallet", "Charger")
    fun carry(i: Item) = if ("carry" in i.v) i.l("carry") else if (i.s("type") == "Home") Carry else emptyList()

    /** What the phone says. With [tell] a button opens WhatsApp for this number. */
    class Say(val title: String, val text: String, val task: String? = null, val go: String = "spots", val tell: Triple<String, String, String>? = null)
    fun arrive(db: Db, i: Item, now: LocalDate): List<Say> { val n = i.s("name"); val o = ArrayList<Say>(); val w = waiting(db, i, false, now); val t = if (i.s("phone").isNotEmpty()) Triple(i.s("who").ifEmpty { "them" }, i.s("phone"), i.s("msg").ifEmpty { "I have reached $n." }) else null
        if (w.size == 1) o += Say(w[0].t, "You are at $n", w[0].id, tell = t) else if (w.size > 1) o += Say("${w.size} things at $n", w.take(6).joinToString("\n") { it.t }, tell = t)
        if (i.s("type") == "Shop") { val g = db.tasks.filter { it.kind == "grocery" && !it.done }; if (g.isNotEmpty()) o += Say("You are near $n", g.take(8).joinToString(", ") { it.t } + if (g.size > 8) " and ${g.size - 8} more" else "", go = "grocery") }
        if (i.s("type") == "Petrol pump") thirsty(db.more, now)?.let { (c, d) -> o += Say("Petrol for ${c.s("name")}?", "The last fill was ${plural(d, "day")} ago", go = "garage") }
        if (t != null && o.none { it.tell != null }) o += Say("You have reached $n", "Tell ${t.first}?", tell = t)
        return o }
    fun leave(db: Db, i: Item, now: LocalDate): List<Say> { val w = waiting(db, i, true, now); val c = carry(i); val o = ArrayList<Say>(); if (w.size == 1 && c.isEmpty()) o += Say(w[0].t, "You are leaving ${i.s("name")}", w[0].id) else if (w.isNotEmpty() || c.isNotEmpty()) o += Say(if (c.isNotEmpty()) c.joinToString(", ") + "?" else "Before you go", (w.map { it.t }.ifEmpty { listOf("You are leaving ${i.s("name")}") }).joinToString("\n"), go = "spots"); return o }
    /** A car that is due for petrol by its own habit: most of the usual days between two fills are over. */
    fun thirsty(m: Extra, now: LocalDate): Pair<Item, Int>? = m.items.filter { it.kind == "car" }.mapNotNull { c -> val d = m.items.filter { it.kind == "fuel" && it.s("ref") == c.id }.mapNotNull { it.d("date") }.distinct().sorted(); if (d.size < 3) null else { val g = d.takeLast(6).zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b).toInt() }.average(); val s = ChronoUnit.DAYS.between(d.last(), now).toInt(); if (s >= g * .75) c to s else null } }.maxByOrNull { it.second }
    /** Records with a place that lie close by: clients, dealers, properties, and food the user rated. */
    fun near(m: Extra, la: Double, ln: Double, people: Boolean, food: Boolean): List<Pair<Item, Say>> = m.items.filter { i -> (people && i.kind in listOf("client", "dealer", "listing") && i.s("stage") !in listOf("Closed", "Lost") || food && i.kind == "dish") && (far(i, la, ln) ?: 1e9) < if (i.kind == "dish") 70 else 150 }.map { i -> i to when (i.kind) {
        "client" -> Say("You are near ${i.s("name")}", listOf(if (i.n("max") > 0) "Budget ${money(i.n("max"))}" else "", i.s("areas"), i.log.lastOrNull()?.t.orEmpty().ifEmpty { i.s("note") }).filter { it.isNotBlank() }.joinToString("\n"), go = "client:${i.id}")
        "dealer" -> Say("You are near ${i.s("name")}", listOf(i.s("person"), i.s("stage"), i.s("note")).filter { it.isNotBlank() }.joinToString("\n"), go = "dealer:${i.id}")
        "listing" -> Say("You are near ${Items.title(i)}", listOf(if (i.n("price") > 0) money(i.n("price")) else "", i.s("soc")).filter { it.isNotBlank() }.joinToString(", "), go = "listing:${i.id}")
        else -> Say("You were here before", "${i.s("what")} at ${i.s("place")}" + (if (i.n("stars") > 0) ", ${i.n("stars").toInt()} of 5 stars" else "") + (if (i.s("again").isNotEmpty()) ". Go again? ${i.s("again")}" else ""), go = "taste") } }

    // ---- when to leave ----
    /** Minutes on the way: streets are longer than the straight line, the city moves at about 25 km an hour, and ten minutes are for the door and the parking. */
    fun way(metres: Double): Int { val km = metres * 1.35 / 1000; return Math.ceil(km / (if (km > 30) 60.0 else 25.0) * 60).toInt() + 10 }
    class Go(val at: LocalDateTime, val title: String, val min: Int, val id: String)
    fun leaving(db: Db, now: LocalDateTime, la: Double, ln: Double, where: (String) -> Pair<Double, Double>?): List<Go> { if (la == 0.0) return emptyList(); val m = db.more
        fun go(t: LocalDateTime, title: String, place: String, id: String): Go? { if (place.isBlank() || t <= now || t > now.plusHours(36)) return null; val g = all(m).firstOrNull { it.s("name").isNotBlank() && place.contains(it.s("name"), true) }?.let(::geo) ?: where(place) ?: return null; val d = Out.metres(la, ln, g.first, g.second); if (d < 400 || d > 150_000) return null; val n = way(d); return Go(t.minusMinutes(n.toLong()), title, n, id).takeIf { it.at > now } }
        return db.todo.filter { it.meets && !it.done && it.time != null && it.due != null }.mapNotNull { t -> go(t.on()!!.atTime(t.clock!!), t.t, t.place, t.id) } + m.items.filter { it.kind == "meet" && it.s("result").isEmpty() }.mapNotNull { i -> val d = i.d("date"); val t = Sales.time(i); if (d == null || t == null) null else go(d.atTime(t), Sales.name(i, m.items), i.s("place"), i.id) } }
}

/** Silent while it has to be quiet, and back to what it was. */
object Hush { private fun p(c: Context) = c.getSharedPreferences("hush", Context.MODE_PRIVATE)
    fun may(c: Context) = c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    fun on(c: Context): Boolean = runCatching { val a = c.getSystemService(android.media.AudioManager::class.java); if (p(c).contains("was") || a.ringerMode == android.media.AudioManager.RINGER_MODE_SILENT) return false; val to = if (may(c)) android.media.AudioManager.RINGER_MODE_SILENT else android.media.AudioManager.RINGER_MODE_VIBRATE; val was = a.ringerMode; if (was == to) return false; a.ringerMode = to; p(c).edit().putInt("was", was).putInt("set", to).putLong("at", System.currentTimeMillis()).apply(); true }.getOrDefault(false)
    fun off(c: Context) { if (!p(c).contains("was")) return; runCatching { val a = c.getSystemService(android.media.AudioManager::class.java); if (a.ringerMode == p(c).getInt("set", -1)) a.ringerMode = p(c).getInt("was", android.media.AudioManager.RINGER_MODE_NORMAL) }; p(c).edit().clear().apply() }
    /** Never longer than three hours, whatever happens. */
    fun late(c: Context) { if (p(c).contains("was") && System.currentTimeMillis() - p(c).getLong("at", 0) > 3 * 3_600_000L) off(c) }
    fun ask(c: Context) { runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Store.toast = Store.Toast("Open the phone's settings, Do not disturb access") } } }

/** Follows the phone through the places. Only the minutes at named places are kept, and only on this phone. */
object Watch { var now by mutableStateOf<Set<String>>(emptySet()); private set
    var times by mutableStateOf<Map<String, Int>>(emptyMap()); private set
    private var loaded = false
    private fun p(c: Context) = c.getSharedPreferences("watch", Context.MODE_PRIVATE)
    fun load(c: Context) { if (loaded) return; loaded = true; now = p(c).getStringSet("in", emptySet()).orEmpty().toSet(); times = p(c).getString("times", "").orEmpty().split(";").mapNotNull { x -> val k = x.substringBeforeLast('='); x.substringAfterLast('=').toIntOrNull()?.let { k to it } }.toMap() }
    fun flag(c: Context, k: String) = p(c).getBoolean(k, true); fun flag(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()
    /** [min] more minutes at [id] on [day]. Sixty days are kept. */
    fun count(t: Map<String, Int>, day: LocalDate, id: String, min: Int) = (t + ("$day $id" to (t["$day $id"] ?: 0) + min)).filterKeys { it.take(10) >= day.minusDays(60).toString() }
    /** Minutes of the last [days] days for each place. "road" is the way between them. */
    fun sums(t: Map<String, Int>, day: LocalDate, days: Long = 7) = t.entries.filter { it.key.take(10) > day.minusDays(days).toString() }.groupBy({ it.key.drop(11) }, { it.value }).mapValues { it.value.sum() }
    fun check(c: Context, la: Double, ln: Double, acc: Double = 0.0) { load(c); Hush.late(c); if (!Here.keep || acc > 400) return; val db = Store.db; val l = Spots.all(db.more); val day = LocalDate.now(); val ms = System.currentTimeMillis(); val last = p(c).getLong("last", 0); val was = now.filter { w -> l.any { it.id == w } }.toSet(); val ins = Spots.inside(l, was, la, ln, acc); val e = p(c).edit()
        val gone = ((ms - last) / 60_000).toInt(); if (last > 0 && gone >= 1 && l.isNotEmpty()) { val id = was.firstOrNull() ?: "road"; if (gone <= if (id == "road") 30 else 14 * 60) { times = count(times, day, id, gone); e.putString("times", times.entries.joinToString(";") { "${it.key}=${it.value}" }) }; e.putLong("last", ms) } else if (last == 0L) e.putLong("last", ms)
        (ins - was).mapNotNull { i -> l.firstOrNull { it.id == i } }.forEach { i -> if (ms - p(c).getLong("e/${i.id}", 0) > 20 * 60_000) { Spots.arrive(db, i, day).forEachIndexed { n, s -> ping(c, (i.id + n).hashCode(), s) }; e.putLong("e/${i.id}", ms) }; if (quiet(i)) Hush.on(c) }
        (was - ins).mapNotNull { i -> l.firstOrNull { it.id == i } }.forEach { i -> if (quiet(i)) Hush.off(c); if (ms - p(c).getLong("x/${i.id}", 0) > 20 * 60_000) { Spots.leave(db, i, day).forEachIndexed { n, s -> ping(c, (i.id + "x$n").hashCode(), s) }; e.putLong("x/${i.id}", ms) } }
        if (!Lock.cards) Spots.near(db.more, la, ln, flag(c, "people"), flag(c, "food")).forEach { (i, s) -> if (p(c).getString("n/${i.id}", "") != day.toString()) { ping(c, i.id.hashCode(), s); e.putString("n/${i.id}", day.toString()) } }
        if (ins != was || was != now) { now = ins; e.putStringSet("in", ins) }; e.apply(); android.util.Log.i("Watch", "in ${ins.size} of ${l.size}") }
    fun quiet(i: Item) = if ("hush" in i.v) i.on("hush") else i.s("type") == "Masjid"
    fun stop(c: Context) { now = emptySet(); p(c).edit().remove("in").remove("last").apply(); Hush.off(c) }
    private fun ping(c: Context, id: Int, s: Spots.Say) { if (!Alarms.allowed(c)) return; Alarms.channel(c); val f = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val b = androidx.core.app.NotificationCompat.Builder(c, "tasks").setSmallIcon(R.drawable.icon_mono).setContentTitle(s.title).setContentText(s.text.replace("\n", ", ")).setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(s.text)).setAutoCancel(true).setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH).setCategory(androidx.core.app.NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(PendingIntent.getActivity(c, id, Intent(c, MainActivity::class.java).setAction("spot-$id").putExtra("task", s.task).putExtra("go", if (s.task == null) s.go else null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), f))
        if (s.task != null) b.addAction(0, "Done", PendingIntent.getBroadcast(c, id, Intent(c, AlarmReceiver::class.java).setAction("done").putExtra("id", s.task).putExtra("n", id), f))
        s.tell?.let { (who, no, text) -> b.addAction(0, "Tell $who", PendingIntent.getActivity(c, id + 1, Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${Items.digits(no)}?text=${Uri.encode(text)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), f)) }
        c.getSystemService(NotificationManager::class.java).notify(id, b.build()) }

    // ---- where a meeting is ----
    private fun known(c: Context, s: String) = c.getSharedPreferences("geo", Context.MODE_PRIVATE).getString(s.trim().lowercase(), null)
    fun where(c: Context): (String) -> Pair<Double, Double>? = { s -> known(c, s)?.split(",")?.mapNotNull { it.toDoubleOrNull() }?.takeIf { it.size == 2 }?.let { it[0] to it[1] } }
    fun calls(c: Context, db: Db, now: LocalDateTime): List<Spots.Go> { if (!Here.keep) return emptyList(); val (a, b) = Here.spot(c); return Spots.leaving(db, now, a, b, where(c)) }
    /** Finds the places of the coming meetings once, with the phone's map service. */
    fun learn(c: Context) { if (!Here.keep) return; val d = listOf(LocalDate.now(), LocalDate.now().plusDays(1)); val l = (Store.db.todo.filter { it.meets && !it.done && it.on() in d }.map { it.place } + Store.db.more.items.filter { it.kind == "meet" && it.d("date") in d }.map { it.s("place") }).map { it.trim() }.filter { it.length > 2 && "://" !in it && known(c, it) == null }.distinct().take(5); if (l.isEmpty()) return
        Thread { var got = false; l.forEach { s -> find(c, s, 1).firstOrNull()?.let { a -> c.getSharedPreferences("geo", Context.MODE_PRIVATE).edit().putString(s.lowercase(), "${a.second},${a.third}").apply(); got = true } }; if (got) Alarms.plan() }.start() }
    /** Places by name, those near the phone's city first. */
    @Suppress("DEPRECATION") fun find(c: Context, s: String, n: Int = 5): List<Triple<String, Double, Double>> { val (la, ln) = Here.spot(c); val g = android.location.Geocoder(c, java.util.Locale.ENGLISH); val l = (if (la != 0.0) runCatching { g.getFromLocationName(s, n, la - .5, ln - .5, la + .5, ln + .5) }.getOrNull().orEmpty() else emptyList()).ifEmpty { runCatching { g.getFromLocationName(if (s.contains("pakistan", true)) s else "$s, Pakistan", n) }.getOrNull().orEmpty() }; return l.filter { it.hasLatitude() }.map { Triple(it.getAddressLine(0) ?: listOfNotNull(it.featureName, it.locality).joinToString(", "), it.latitude, it.longitude) }.distinctBy { it.first } }
}

@Composable fun PickSpot(task: String, close: () -> Unit, nav: Nav) { val m = Store.db.more; val l = Spots.all(m); val a = Spots.link(m, task); var out by remember { mutableStateOf(a?.s("way") == "out") }
    Sheet("Remind me at a place", close) { if (l.isEmpty()) { Txt("You have no places yet. Add Home, Work, a shop or a masjid once, then any task can wait for it.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp), lh = 21.sp); Btn("Add a place", Modifier.fillMaxWidth().padding(20.dp)) { close(); nav.go("spots") } }
        else { Segment(listOf("When I arrive", "When I leave"), if (out) "When I leave" else "When I arrive", Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { out = it == "When I leave" }; l.forEach { s -> Option(s.s("name"), a?.s("spot") == s.id, Spots.icon(s.s("type")), sub = s.s("type")) { Spots.set(task, s.id, out); close(); if (!Here.keep) Store.toast = Store.Toast("Turn on Watch my places, so that it can remind you", "Open") { nav.go("spots") } } }
            if (a != null) Option("No place", false, "x") { Spots.set(task, "", false); close() }; Option("Add a place", false, "plus") { close(); nav.go("spots") }; Spacer(Modifier.height(14.dp)) } } }

@Composable fun SpotsPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val db = Store.db; val l = Spots.all(db.more); val now = LocalDate.now(); LaunchedEffect(Unit) { Here.load(c); Watch.load(c); if (Here.keep) Here.read(c, true) }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { SpotEdit(it) { edit = null } }; var people by remember { mutableStateOf(Watch.flag(c, "people")) }; var food by remember { mutableStateOf(Watch.flag(c, "food")) }; var gps by remember { mutableStateOf(!Watch.flag(c, "nogps")) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { x -> if (x.values.any { it }) { Here.keep(c, true); Here.read(c, true) } else Store.toast = Store.Toast("The location is not allowed. You can change that in the phone's settings") }
    fun watch(v: Boolean) { if (!v) { Here.keep(c, false); Watch.stop(c) } else if (Here.may(c)) { Here.keep(c, true); Here.read(c, true) } else ask.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }
    @Composable fun switch(t: String, s: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(t, 16.sp, FontWeight.Medium); Txt(s, 14.sp, c = pal.mut, lh = 19.sp) }; Onoff(on, set) }
    Shell("My places", if (!Here.keep) "Reminders where you need them" else if (l.isEmpty()) "No places yet" else plural(l.size, "place"), nav, pad, { IcoBtn("plus", "Add a place", pal.onWall) { edit = Items.new(Spots.KIND, "type" to if (l.none { it.s("type") == "Home" }) "Home" else "Other") } }) {
        if (l.isEmpty()) first("The phone reminds you where it matters", "Add Home, Work, a shop or a masjid. At the shop you see your grocery list. Leaving home it asks for keys and wallet. In the masjid the phone goes silent by itself.", "Add my home") { edit = Items.new(Spots.KIND, "type" to "Home", "name" to "Home") }
        if (l.isNotEmpty()) item("now") { val h = l.filter { it.id in Watch.now }; Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { val w = Color.White.copy(alpha = .75f); Txt(if (!Here.keep) "Not watching" else "You are", 15.sp, c = w); Txt(if (!Here.keep) "Turn it on below" else if (h.isEmpty()) "On the way" else "At " + h.joinToString(" and ") { it.s("name") }, 26.sp, FontWeight.SemiBold, if (h.isEmpty()) Color.White else Gold, lh = 33.sp); val n = h.sumOf { Spots.waiting(db, it, false, now).size }; if (n > 0) Txt("${plural(n, "task")} for this place", 15.sp, c = w, m = Modifier.padding(top = 3.dp)) } }
        val wait = l.filter { it.id in Watch.now }.flatMap { Spots.waiting(db, it, false, now) }.distinctBy { it.id }; if (wait.isNotEmpty()) item("wait") { Card { wait.forEach { t -> key(t.id) { Row_(t, nav) } } } }
        item("on") { Card { switch("Watch my places", "Uses a little battery. A quiet notification shows that it runs.", Here.keep) { watch(it) } } }
        items(l, { it.id }) { i -> val n = Spots.waiting(db, i, false, now).size + Spots.waiting(db, i, true, now).size; Card(Modifier.animateItem()) { Line2(i.s("name"), listOf(if (i.s("geo").isEmpty()) "No place on the map yet" else i.s("type").takeIf { it != i.s("name") }.orEmpty(), if (n > 0) plural(n, "task") else "", if (Watch.quiet(i)) "Silent" else "").filter { it.isNotEmpty() }.joinToString(", "), icon = Spots.icon(i.s("type")), hot = i.s("geo").isEmpty()) { edit = i } } }
        val t = Watch.sums(Watch.times, now).filter { (k, v) -> v > 0 && (k == "road" || l.any { it.id == k }) }.entries.sortedByDescending { it.value }
        if (t.isNotEmpty()) item("time") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Where my week went", 17.sp, FontWeight.SemiBold); t.forEach { (k, v) -> Row(Modifier.padding(top = 10.dp)) { Txt(if (k == "road") "On the way" else l.first { it.id == k }.s("name"), 15.sp, m = Modifier.weight(1f)); Txt(lenText(v), 15.sp, FontWeight.SemiBold) }; Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(8.dp).background(pal.soft, RoundedCornerShape(4.dp))) { Box(Modifier.fillMaxWidth((v / t.first().value.toFloat()).coerceIn(.02f, 1f)).fillMaxHeight().background(if (k == "road") Prio[1] else pal.ac, RoundedCornerShape(4.dp))) } }; Txt("The last seven days, while the app was watching", 13.sp, c = pal.mut, m = Modifier.padding(top = 10.dp)) } } }
        item("also") { Card { switch("Exact, with GPS", "Finds the place sooner, and uses more battery", gps) { gps = it; Watch.flag(c, "nogps", !it); if (Here.keep) HereService.again(c) }; switch("Clients and dealers near me", "Their card appears when you reach the place you saved", people) { people = it; Watch.flag(c, "people", it) }; switch("Food I rated near me", "What you ate here last time, and your stars", food) { food = it; Watch.flag(c, "food", it) }; if (!Hush.may(c)) Line2("Allow full silence", "Without it the phone only vibrates in the masjid", icon = "bell") { Hush.ask(c) }; Line2("Redmi or Xiaomi phone?", "Turn on Autostart, and remove the battery limit", icon = "settings") { runCatching { c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))) } } } }
        item("why") { Card { Txt("Only the places you add are watched, and only the minutes there are kept, on this phone. After a restart of the phone, open TAYNUM once. Meetings with a place also get a note when it is time to leave. The time is worked out from the distance, without the traffic.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), lh = 18.sp) } } } }

@Composable private fun SpotEdit(i: Item, close: () -> Unit) { val c = LocalContext.current; val sc = rememberCoroutineScope(); var x by remember { mutableStateOf(i) }; var q by remember { mutableStateOf("") }; var hits by remember { mutableStateOf<List<Triple<String, Double, Double>>?>(null) }; var busy by remember { mutableStateOf(false) }; var more by remember { mutableStateOf(false) }; var proj by remember { mutableStateOf(false) }; val side = Modifier.padding(horizontal = 20.dp); val here = rememberPlace { a, b -> x = x.put("geo", "$a,$b") }; val type = x.s("type")
    if (proj) PickProject(x.s("proj").ifEmpty { null }, null, { proj = false }) { a, _ -> x = x.put("proj", a.orEmpty()) }
    Sheet(if (i.id.isEmpty()) "New place" else i.s("name"), close) { FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Spots.Types.forEach { t -> Chip(t, t == type, Spots.icon(t)) { x = x.put("type", t).let { if (it.s("name").isEmpty() || it.s("name") in Spots.Types) it.put("name", if (t == "Other") "" else t) else it } } } }
        Field(x.s("name"), { x = x.put("name", it) }, "Name, such as F-10 Markaz", side.padding(top = 12.dp))
        Txt("Where is it?", 16.sp, FontWeight.SemiBold, m = side.padding(top = 14.dp)); if (x.s("geo").isNotEmpty()) Row(side, verticalAlignment = Alignment.CenterVertically) { Ico("circle-check", 20.dp, pal.ac); Txt("Saved on the map", 15.sp, m = Modifier.padding(start = 8.dp).weight(1f)); Lnk("Check it") { Ways.search(c, x.s("geo")) } }
        Option("I am there now", false, "map-pin", sub = "Reads your place once") { here() }
        Row(side, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Field(q, { q = it }, "Or find it by name", Modifier.weight(1f)); Btn(if (busy) "..." else "Find", Modifier.width(100.dp), q.isNotBlank() && !busy) { busy = true; sc.launch { hits = withContext(Dispatchers.IO) { Watch.find(c, q.trim()) }; busy = false } } }
        hits?.let { h -> if (h.isEmpty()) Txt("Not found. It needs internet. Try the sector and the city.", 14.sp, c = pal.mut, m = side.padding(top = 6.dp)); h.forEach { (n, a, b) -> Option(n, x.s("geo") == "$a,$b", "map-pin") { x = x.put("geo", "$a,$b"); if (x.s("name").isBlank()) x = x.put("name", q.trim()); hits = null } } }
        if (type == "Masjid" || more) Row(side.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Silent while I am there", 16.sp, m = Modifier.weight(1f)); Onoff(Watch.quiet(x)) { x = x.copy(v = x.v + ("hush" to if (it) "1" else "0")) } }
        if (type == "Home" || more) { Txt("Ask when I leave", 14.sp, c = pal.mut, m = side.padding(top = 8.dp, bottom = 4.dp)); var t by remember(type) { mutableStateOf(Spots.carry(x).joinToString(", ")) }; Field(t, { s -> t = s; x = x.copy(v = x.v + ("carry" to s.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString("|"))) }, "Keys, Wallet, Charger", side) }
        if (more) { Txt("How near counts", 14.sp, c = pal.mut, m = side.padding(top = 12.dp, bottom = 6.dp)); FlowRow(side, Arrangement.spacedBy(8.dp)) { listOf(100, 200, 400, 800).forEach { n -> Chip("$n m", Spots.size(x).toInt() == n) { x = x.put("r", "$n") } } }
            Option("Tasks of a project belong here", false, "folder", sub = Store.project(x.s("proj"))?.name ?: "None. They then wait until you are here") { proj = true }
            Txt("Tell someone when I arrive", 14.sp, c = pal.mut, m = side.padding(top = 8.dp, bottom = 4.dp)); Field(x.s("who"), { x = x.put("who", it) }, "Name, such as Ammi", side); Field(x.s("phone"), { x = x.put("phone", it) }, "WhatsApp number", side.padding(top = 8.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Phone)); Field(x.s("msg"), { x = x.put("msg", it) }, "Message, or leave it empty", side.padding(top = 8.dp)) }
        else Lnk("More choices", Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { more = true }
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (i.id.isNotEmpty()) Btn2("Delete", c = Prio[0]) { close(); Items.delete(i) }; Btn("Save", Modifier.weight(1f), x.s("name").isNotBlank()) { val firstOne = Spots.all(Store.db.more).isEmpty(); Items.save(x.put("name", x.s("name").trim()).copy(id = i.id.ifEmpty { Store.id() }, at = if (i.id.isEmpty()) System.currentTimeMillis() else i.at)); close(); if (Here.keep) { if (firstOne) HereService.again(c); Here.read(c, true) } } } } }
