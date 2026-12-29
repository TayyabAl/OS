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

/** Parks, trails and walks in the hills. */
object Out { val Parks = listOf(Triple("Fatima Jinnah Park", "F-9, Islamabad", "Playground|Walking track|Parking|Food"), Triple("Lake View Park", "Rawal Lake, Islamabad", "Playground|Parking|Food|Lake|View"), Triple("Daman-e-Koh", "Pir Sohawa Road, Islamabad", "Parking|Food|View"), Triple("Shakarparian", "Islamabad", "Parking|View"), Triple("Rose and Jasmine Garden", "Islamabad", "Walking track|Parking"), Triple("Japanese Children Park", "Near Daman-e-Koh, Islamabad", "Playground"), Triple("Kachnar Park", "I-8, Islamabad", "Walking track"), Triple("Ayub National Park", "GT Road, Rawalpindi", "Playground|Walking track|Parking|Food|Lake"), Triple("Jinnah Park", "Rawalpindi", "Playground|Walking track|Parking|Food"), Triple("Allama Iqbal Park", "Murree Road, Rawalpindi", "Playground|Walking track|Parking"))
    class T(val name: String, val where: String, val km: String, val hard: String, val note: String)
    val Trails = listOf(T("Trail 1", "E-7 side, Margalla foothills", "4", "Hard", "Up to Pir Sohawa Road, about 2 hours. The start is described differently, so ask at the gate."), T("Trail 2", "Near the old zoo, Marghazar", "2", "Medium", "Up to Daman-e-Koh"), T("Trail 3", "Margalla Road, F-6", "5", "Hard", "The best known one. The viewpoint takes 30 to 50 minutes, the top about an hour more"), T("Trail 4", "Between Trail 3 and Trail 5", "4", "Medium", "Links two trails"), T("Trail 5", "Margalla Road, F-5", "5", "Medium", "Softer climb, water on the way, visitor centre"), T("Trail 6", "Behind Faisal Masjid", "4", "Medium", "Nature trail"))
    fun metres(a: Double, b: Double, c: Double, d: Double): Double { val r = 6_371_000.0; val x = Math.toRadians(c - a); val y = Math.toRadians(d - b); val h = Math.sin(x / 2).let { it * it } + Math.cos(Math.toRadians(a)) * Math.cos(Math.toRadians(c)) * Math.sin(y / 2).let { it * it }; return 2 * r * Math.asin(Math.sqrt(h)) }
    fun geo(i: Item) = i.s("geo").split(",").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }
    /** A park within 900 metres that was not announced today. */
    fun near(l: List<Item>, la: Double, ln: Double, day: String): Item? = l.filter { it.kind == "park" && it.s("told") != day }.mapNotNull { i -> geo(i)?.let { i to metres(la, ln, it[0], it[1]) } }.filter { it.second < 900 }.minByOrNull { it.second }?.first
    fun check(c: Context, la: Double, ln: Double) { val day = LocalDate.now().toString(); near(Store.db.more.items, la, ln, day)?.let { p -> Items.change(p.id) { it.put("told", day) }; Alarms.show(c, 87, "${p.s("name")} is near", p.l("has").take(3).joinToString(", ").ifEmpty { "Time for a walk?" }, null, "parks") } }
    fun find(c: Context, i: Item) = Thread { @Suppress("DEPRECATION") val a = runCatching { android.location.Geocoder(c, java.util.Locale.ENGLISH).getFromLocationName("${i.s("name")}, ${i.s("where")}, Pakistan", 1)?.firstOrNull() }.getOrNull(); if (a != null) android.os.Handler(android.os.Looper.getMainLooper()).post { Items.change(i.id) { if (it.s("geo").isEmpty()) it.put("geo", "%.5f,%.5f".format(java.util.Locale.ROOT, a.latitude, a.longitude)) else it } } }.start()

    // ---- a hike ----
    class P(val la: Double, val ln: Double, val h: Double, val t: Long)
    /** Distance and climb. Small jumps of the satellites do not count as metres or height. */
    class Sum { var m = 0.0; var up = 0.0; var last: P? = null; private var base = Double.NaN; val path = ArrayList<P>()
        fun add(p: P): Boolean { val o = last; if (o == null) { last = p; path += p; base = p.h; return true }; val d = metres(o.la, o.ln, p.la, p.ln); val s = (p.t - o.t) / 1000.0; if (d < 6 || s > 0 && d / s > 7) return false; m += d; last = p; path += p; if (!p.h.isNaN()) { if (base.isNaN()) base = p.h else if (p.h - base >= 6) { up += p.h - base; base = p.h } else if (p.h < base - 6) base = p.h }; return true } }
    /** At most [n] points, evenly taken, so that a long hike stays small. */
    fun thin(l: List<P>, n: Int = 700) = if (l.size <= n) l else List(n) { l[(it.toLong() * (l.size - 1) / (n - 1)).toInt()] }
    fun write(l: List<P>) = thin(l).joinToString(";") { "%.5f,%.5f".format(java.util.Locale.ROOT, it.la, it.ln) }
    fun read(s: String) = s.split(";").mapNotNull { x -> x.split(",").mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }?.let { it[0] to it[1] } }
    var sum by mutableStateOf<Sum?>(null); var n by mutableIntStateOf(0); var start by mutableLongStateOf(0L); var name by mutableStateOf("")
    private fun file(c: Context) = java.io.File(c.filesDir, "hike.txt")
    fun begin(c: Context, title: String) { sum = Sum(); n = 0; start = System.currentTimeMillis(); name = title; file(c).writeText("$start|${title.replace('\n', ' ')}\n") }
    fun got(c: Context, p: P) { if (sum?.add(p) == true) { n++; runCatching { file(c).appendText("${p.la},${p.ln},${p.h},${p.t}\n") } } }
    /** After the phone closed the app in the middle of a hike. */
    fun restore(c: Context): Boolean { if (sum != null) return true; val l = runCatching { file(c).readLines() }.getOrNull() ?: return false; if (l.isEmpty()) return false; start = l[0].substringBefore('|').toLongOrNull() ?: return false; name = l[0].substringAfter('|'); val s = Sum(); l.drop(1).forEach { x -> val p = x.split(","); if (p.size == 4) runCatching { s.add(P(p[0].toDouble(), p[1].toDouble(), p[2].toDouble(), p[3].toLong())) } }; sum = s; n = s.path.size; return true }
    fun end(c: Context, keep: Boolean): String? { val s = sum; val at = start; sum = null; file(c).delete(); c.stopService(Intent(c, HikeService::class.java)); if (!keep || s == null) return null; val id = Store.id(); val sec = (System.currentTimeMillis() - at) / 1000; Items.save(Item(id, "hike", mapOf("name" to name.ifEmpty { "Hike" }, "date" to LocalDate.now().toString(), "km" to "%.2f".format(java.util.Locale.ROOT, s.m / 1000), "up" to "${s.up.toInt()}", "sec" to "$sec", "path" to write(s.path)).filterValues { it.isNotEmpty() }, at = at)); return id }
    fun km(m: Double) = if (m < 1000) "${m.toInt()} m" else "%.2f km".format(java.util.Locale.ROOT, m / 1000) }

class HikeService : android.app.Service() { private val hear = androidx.core.location.LocationListenerCompat { l -> if (l.accuracy < 35) { Out.got(this, Out.P(l.latitude, l.longitude, if (l.hasAltitude()) l.altitude else Double.NaN, l.time)); show() } }
    override fun onBind(i: Intent?): android.os.IBinder? = null
    @android.annotation.SuppressLint("MissingPermission") override fun onStartCommand(i: Intent?, f: Int, n: Int): Int { try { androidx.core.app.ServiceCompat.startForeground(this, 88, note(), if (android.os.Build.VERSION.SDK_INT >= 29) android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0); if (!Out.restore(this)) { stopSelf(); return START_NOT_STICKY }
            val m = getSystemService(android.location.LocationManager::class.java); val p = listOf("gps", "fused", "network").firstOrNull { q -> q in m.allProviders && runCatching { m.isProviderEnabled(q) }.getOrDefault(false) } ?: "gps"; androidx.core.location.LocationManagerCompat.removeUpdates(m, hear); androidx.core.location.LocationManagerCompat.requestLocationUpdates(m, p, androidx.core.location.LocationRequestCompat.Builder(4_000).setMinUpdateDistanceMeters(5f).build(), hear, android.os.Looper.getMainLooper())
        } catch (e: Exception) { android.util.Log.w("Hike", e); Store.toast = Store.Toast("The recording could not start"); stopSelf(); return START_NOT_STICKY }
        return START_STICKY }
    private fun show() = getSystemService(android.app.NotificationManager::class.java).notify(88, note())
    private fun note(): android.app.Notification { getSystemService(android.app.NotificationManager::class.java).createNotificationChannel(android.app.NotificationChannel("hike", "Hike recording", android.app.NotificationManager.IMPORTANCE_LOW)); return android.app.Notification.Builder(this, "hike").setSmallIcon(R.drawable.icon_mono).setContentTitle("Recording your hike").setContentText(Out.sum?.let { "${Out.km(it.m)}, ${it.up.toInt()} m up" } ?: "").setOngoing(true).setOnlyAlertOnce(true).setContentIntent(android.app.PendingIntent.getActivity(this, 89, Intent(this, MainActivity::class.java).setAction("open-hike").putExtra("go", "parks").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)).build() }
    @android.annotation.SuppressLint("MissingPermission") override fun onDestroy() { runCatching { androidx.core.location.LocationManagerCompat.removeUpdates(getSystemService(android.location.LocationManager::class.java), hear) }; super.onDestroy() } }

/** The way walked, drawn without a map, north at the top. */
@Composable private fun PathDraw(l: List<Pair<Double, Double>>, m: Modifier) { val ac = pal.ac; val ink = pal.ink; Canvas(m) { if (l.size < 2) return@Canvas; val k = Math.cos(Math.toRadians(l[0].first)); val x0 = l.minOf { it.second } * k; val x1 = l.maxOf { it.second } * k; val y0 = l.minOf { it.first }; val y1 = l.maxOf { it.first }; val pad = 14.dp.toPx(); val s = minOf((size.width - 2 * pad) / maxOf(x1 - x0, 1e-5), (size.height - 2 * pad) / maxOf(y1 - y0, 1e-5)).toFloat(); val ox = (size.width - (x1 - x0).toFloat() * s) / 2; val oy = (size.height - (y1 - y0).toFloat() * s) / 2; val p = l.map { Offset(ox + ((it.second * k - x0) * s).toFloat(), size.height - oy - ((it.first - y0) * s).toFloat()) }; val path = androidx.compose.ui.graphics.Path().apply { moveTo(p[0].x, p[0].y); p.drop(1).forEach { lineTo(it.x, it.y) } }
    drawPath(path, ac, style = androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)); drawCircle(ink, 6.dp.toPx(), p.first(), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx())); drawCircle(ac, 7.dp.toPx(), p.last()) } }
@android.annotation.SuppressLint("ForegroundServiceType") @Composable fun ParksPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val m = Store.db.more; LaunchedEffect(Unit) { Here.load(c); if (Out.sum == null && Out.restore(c)) runCatching { c.startForegroundService(Intent(c, HikeService::class.java)) } }; val sum = Out.sum; var tab by rememberSaveable { mutableStateOf(if (Out.sum != null) "Hiking" else "Parks") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { e -> EditItem(e, { edit = null }) { n -> if (n.kind == "park" && n.s("geo").isEmpty()) Out.find(c.applicationContext, n) } }; var name by remember { mutableStateOf("") }; var stop by remember { mutableStateOf(false) }
    fun go() { runCatching { Out.begin(c, name); c.startForegroundService(Intent(c, HikeService::class.java)) }.onFailure { Out.end(c, false); Store.toast = Store.Toast("The recording could not start") } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> if (r[android.Manifest.permission.ACCESS_FINE_LOCATION] == true) go() else Store.toast = Store.Toast("A hike needs the exact location. You can allow it in the phone's settings") }
    fun begin(n: String) { name = n; if (c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) go() else ask.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }
    if (stop) Sure("End the hike?", "It is kept under My hikes.", "End it", { stop = false }) { Out.end(c, true)?.let { nav.go("hike", it) } }
    Shell("Parks and hiking", "Fresh air near you", nav, pad, { IcoBtn("plus", if (tab == "Parks") "Add a park" else "Add a trail", pal.onWall) { edit = Items.new(if (tab == "Parks") "park" else "trail") } }, { Segment(listOf("Parks", "Hiking"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it } }) {
        if (tab == "Parks") { val l = m.items.filter { it.kind == "park" }.sortedWith(compareByDescending<Item> { it.n("stars") }.thenBy { it.s("name") }); if (l.isEmpty()) first("Where can the children play?", "Start with ten parks of Islamabad and Rawalpindi, and add your own with photos and stars.", "Add the ten parks") { val n = Out.Parks.map { (a, b, h) -> Item(Store.id(), "park", mapOf("name" to a, "where" to b, "has" to h), at = System.currentTimeMillis()) }; more { it.copy(items = it.items + n) }; val app = c.applicationContext; n.forEach { Out.find(app, it) } }
            else item("near") { Card { Row(Modifier.fillMaxWidth().clickable { nav.go("here") }.padding(horizontal = 16.dp, vertical = 5.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico("bell", 21.dp, if (Here.keep) pal.ac else pal.mut); Txt(if (Here.keep) "You are told once a day when a park is near" else "To hear when a park is near, turn on Keep it in the notifications in My area", 15.sp, m = Modifier.weight(1f), lh = 20.sp); Ico("chevron-right", 18.dp, pal.mut) } } }
            items(l, { it.id }) { p -> Card { Line2(p.s("name"), listOf(p.s("where"), p.l("has").joinToString(", ")).filter { it.isNotEmpty() }.joinToString(". "), p.files, "trees", right = { Column(horizontalAlignment = Alignment.End) { if (p.n("stars") > 0) Stars(p.n("stars").toInt(), 13.dp); IcoBtn("map-pin", "Way to ${p.s("name")}", pal.ac) { Ways.search(c, "${p.s("name")}, ${p.s("where")}") } } }) { edit = p } } } }
        else { if (sum != null) item("live") { var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }; val pts = remember(Out.n) { sum.path.map { it.la to it.ln } }; Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Txt(if (pts.isEmpty()) "Looking for satellites. Stand under the open sky" else Out.name.ifEmpty { "Your hike" }, 15.sp, c = Color.White.copy(alpha = .75f)); Digits(Out.km(sum.m), 34.sp, Gold); Txt("${Learn.clock(((now - Out.start) / 1000).toInt())}, ${sum.up.toInt()} m up", 17.sp, c = Color.White, m = Modifier.padding(top = 3.dp)); if (pts.size > 1) CompositionLocalProvider(LocalCard provides false) { PathDraw(pts, Modifier.fillMaxWidth().height(170.dp).padding(top = 10.dp)) }; Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) { Btn2("Throw away", c = Color.White) { Out.end(c, false) }; Btn("End the hike", Modifier.weight(1f)) { stop = true } } } }
            else item("start") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Txt("Record a hike", 18.sp, FontWeight.SemiBold); Txt("Your path, kilometres, time and climb. Works without internet. The phone can stay in your pocket.", 15.sp, c = pal.mut, m = Modifier.padding(top = 3.dp, bottom = 12.dp), lh = 20.sp); Btn("Start now", Modifier.fillMaxWidth()) { begin("") } } } }
            val h = m.items.filter { it.kind == "hike" }.sortedByDescending { it.at }; if (h.isNotEmpty()) { item("hh") { Head("My hikes", h.size) }; items(h, { it.id }) { x -> Card { Line2(x.s("name"), "${x.d("date")?.let(::dayName) ?: ""}, ${Learn.clock(x.n("sec").toInt())}, ${x.s("up").ifEmpty { "0" }} m up", x.files, "mountain", "${x.s("km")} km") { nav.go("hike", x.id) } } } }
            val mine = m.items.filter { it.kind == "trail" }; item("th") { Head("Margalla trails") }; items(Out.Trails, { "t" + it.name }) { t -> Trail(t.name, t.where, t.km, t.hard, t.note, sum == null, { begin(t.name) }, { Ways.search(c, "${t.name} Margalla Hills, Islamabad") }) {} }; if (mine.isNotEmpty()) { item("mh") { Head("Your trails", mine.size) }; items(mine, { it.id }) { t -> Trail(t.s("name"), t.s("where"), t.s("km"), t.s("hard"), t.s("note"), sum == null, { begin(t.s("name")) }, { Ways.search(c, t.s("geo").ifEmpty { "${t.s("name")}, ${t.s("where")}" }) }) { edit = t } } }
            item("safe") { Card { Txt("Lengths are about right only, as lists differ. Take water, tell someone where you go, and be down before dark. Trails can be closed for fire or leopards.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp), lh = 19.sp) } } } } }
@Composable private fun Trail(n: String, w: String, km: String, hard: String, note: String, can: Boolean, go: () -> Unit, map: () -> Unit, tap: () -> Unit) = Card { Column(Modifier.fillMaxWidth().clickable(onClick = tap).padding(horizontal = 16.dp, vertical = 5.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(n, 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Txt(listOf(hard, if (km.isEmpty()) "" else "about $km km").filter { it.isNotEmpty() }.joinToString(", "), 14.sp, FontWeight.Medium, pal.ac) }; Txt(listOf(w, note).filter { it.isNotEmpty() }.joinToString(". "), 15.sp, c = pal.mut, m = Modifier.padding(top = 2.dp), lh = 20.sp); Row(Modifier.offset(x = (-8).dp)) { if (can) Lnk("Start") { go() }; Lnk("Map") { map() } } } }
@Composable fun HikePage(id: String, nav: Nav, pad: PaddingValues) { val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }; val c = LocalContext.current; var edit by remember { mutableStateOf(false) }; if (edit) EditItem(i, { edit = false }); val l = remember(i.s("path")) { Out.read(i.s("path")) }; Shell(i.s("name"), i.d("date")?.let { fmt(it, "EEEE d MMMM yyyy") } ?: "", nav, pad, { IcoBtn("pencil", "Change", pal.onWall) { edit = true } }) { item("a") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Row { Fact("Distance", "${i.s("km")} km", Modifier.weight(1f)); Fact("Time", Learn.clock(i.n("sec").toInt()), Modifier.weight(1f)); Fact("Climb", "${i.s("up").ifEmpty { "0" }} m", Modifier.weight(1f)) }; if (l.size > 1) PathDraw(l, Modifier.fillMaxWidth().height(260.dp).padding(top = 12.dp)) else Txt("The phone found no way to draw.", 15.sp, c = pal.mut, m = Modifier.padding(top = 10.dp)); if (i.files.any(Att::isPicture)) Gallery(i.files, Modifier.fillMaxWidth().height(170.dp).padding(top = 12.dp)); if (i.s("note").isNotEmpty()) Txt(i.s("note"), 16.sp, m = Modifier.padding(top = 10.dp), lh = 22.sp)
    Btn2("Share", Modifier.fillMaxWidth().padding(top = 14.dp)) { sendCard(c, "${i.s("name")}: ${i.s("km")} km in ${Learn.clock(i.n("sec").toInt())}, ${i.s("up").ifEmpty { "0" }} m up", i.files) } } } } } }

/** Hotels, hostels and guest houses one has seen. */
@Composable fun StaysPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val all = Store.db.more.items.filter { it.kind == "stay" }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var city by rememberSaveable { mutableStateOf("All") }; var fam by rememberSaveable { mutableStateOf(false) }; val cities = all.map { it.s("city") }.filter { it.isNotEmpty() }.distinct().sorted(); val l = all.filter { (city == "All" || city !in cities || it.s("city") == city) && (!fam || "Good for families" in it.l("has")) }.sortedWith(compareByDescending<Item> { it.n("stars") }.thenBy { it.n("price") })
    val new = { edit = Items.new("stay", "type" to "Hotel", "city" to if (city == "All") "" else city, "date" to LocalDate.now().toString()) }; Shell("Stays", "Hotels, hostels, guest houses", nav, pad, { IcoBtn("plus", "Add a stay", pal.onWall) { new() } }) { if (all.isEmpty()) first("Never book a bad room twice", "Rate, phone, cleanliness, hot water, wifi and your stars. Next time you know where to go, and where not.", "Add a stay", new) else item("f") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { Chip("For families", fam, "users") { fam = !fam }; if (cities.size > 1) (listOf("All") + cities).forEach { x -> Chip(x, x == city) { city = x } } } }
        items(l, { it.id }) { x -> Card { Line2(x.s("name"), listOf(x.s("city"), x.s("type").lowercase(), x.s("clean").lowercase(), x.l("has").take(3).joinToString(", ").lowercase()).filter { it.isNotEmpty() }.joinToString(", "), x.files, "bed", if (x.n("price") > 0) money(x.n("price")) else ""){ edit = x }; Row(Modifier.padding(start = 10.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) { if (x.n("stars") > 0) Stars(x.n("stars").toInt(), 15.dp, Modifier.padding(start = 6.dp)); x.s("again").ifEmpty { null }?.let { Txt(when (it) { "Yes" -> "Go again"; "No" -> "Never again"; else -> "Maybe again" }, 14.sp, FontWeight.Medium, if (it == "No") Prio[0] else pal.ac, Modifier.padding(start = 8.dp)) }; Spacer(Modifier.weight(1f)); if (x.s("phone").isNotEmpty()) IcoBtn("phone", "Call ${x.s("name")}", pal.ac) { phone(c, x.s("phone")) }; IcoBtn("map-pin", "Map of ${x.s("name")}", pal.ac) { Ways.search(c, x.s("geo").ifEmpty { "${x.s("name")}, ${x.s("city")}" }) } } } }
        if (all.isNotEmpty() && l.isEmpty()) item("no") { Card { Txt("Nothing here with this choice.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } } } }
