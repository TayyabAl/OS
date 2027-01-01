@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat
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

/** The name of the area the phone is in, as the old phones showed it from the tower. */
object Here { var name by mutableStateOf(""); private set
    var at by mutableStateOf(0L); private set
    var home by mutableStateOf(true); private set
    var keep by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    private var lat = 0.0; private var lng = 0.0; private var loaded = false
    private fun prefs(c: Context) = c.getSharedPreferences("here", Context.MODE_PRIVATE)
    fun load(c: Context) { if (loaded) return; loaded = true; val p = prefs(c); name = p.getString("name", "")!!; at = p.getLong("at", 0); home = p.getBoolean("home", true); keep = p.getBoolean("keep", false); lat = p.getString("lat", "0")!!.toDouble(); lng = p.getString("lng", "0")!!.toDouble() }
    fun may(c: Context) = c.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun home(c: Context, v: Boolean) { home = v; prefs(c).edit().putBoolean("home", v).apply() }
    fun keep(c: Context, v: Boolean) { keep = v; prefs(c).edit().putBoolean("keep", v).apply(); if (v) HereService.start(c) else { c.stopService(Intent(c, HereService::class.java)); Watch.stop(c) } }
    fun map(c: Context) = Ways.search(c, if (lat != 0.0) "$lat,$lng" else name)
    /** "Satellite Town, Rawalpindi": the smallest name that is known, then the city. */
    fun label(vararg parts: String?): String { val l = parts.map { it?.trim().orEmpty() }.filter { it.isNotEmpty() && !it.startsWith("Unnamed") && '+' !in it }; val a = l.firstOrNull() ?: return ""; val b = l.drop(1).firstOrNull { !it.equals(a, true) && !a.contains(it, true) }; return if (b == null) a else "$a, $b" }
    /** The nearest large city, for when there is no internet. */
    fun near(la: Double, ln: Double): String = Prayer.Cities.map { (n, a, b) -> n to Math.hypot((a - la) * 111, (b - ln) * 111 * Math.cos(Math.toRadians(la))) }.minByOrNull { it.second }!!.let { if (it.second < 45) "Near ${it.first}" else "" }
    fun provider(m: LocationManager): String? = listOf("network", "gps", "fused").firstOrNull { p -> p in m.allProviders && runCatching { m.isProviderEnabled(p) }.getOrDefault(false) }
    /** Reads the place once. [force] when the user asked, else at most every two minutes. */
    @android.annotation.SuppressLint("MissingPermission") fun read(ctx: Context, force: Boolean = false) { val c = ctx.applicationContext; load(c); if (!may(c) || (!home && !keep && !force) || (!force && System.currentTimeMillis() - at < 120_000)) return; val m = c.getSystemService(LocationManager::class.java); val p = provider(m); if (p == null) { if (force) Store.toast = Store.Toast("Turn on location on the phone first"); return }; busy = true; val fresh = m.allProviders.mapNotNull { q -> runCatching { m.getLastKnownLocation(q) }.getOrNull() }.filter { System.currentTimeMillis() - it.time < 180_000 }.maxByOrNull { it.time }; if (fresh != null) { got(c, fresh.latitude, fresh.longitude); return }
        val all = if (force || name.isEmpty()) listOf("network", "gps", "fused").filter { q -> q in m.allProviders && runCatching { m.isProviderEnabled(q) }.getOrDefault(false) } else listOf(p); var wait = all.size; var found = false
        all.forEach { q -> runCatching { LocationManagerCompat.getCurrentLocation(m, q, null as android.os.CancellationSignal?, androidx.core.content.ContextCompat.getMainExecutor(c)) { l -> wait--; if (l != null && !found) { found = true; got(c, l.latitude, l.longitude) } else if (wait == 0 && !found) { busy = false; if (force) Store.toast = Store.Toast("The phone does not know its place yet. Try again near a window") } } }.onFailure { wait--; if (wait == 0 && !found) busy = false } } }
    /** The last place that was read, or zeros. */
    fun spot(c: Context): Pair<Double, Double> { load(c); return lat to lng }
    fun got(c: Context, la: Double, ln: Double, acc: Double = 0.0) { runCatching { Watch.check(c, la, ln, acc) }.onFailure { android.util.Log.w("Watch", it) }
        // A few steps further the name is the same, so nothing is asked of the internet.
        if (name.isNotEmpty() && lat != 0.0 && Out.metres(lat, lng, la, ln) < 150 && System.currentTimeMillis() - at < 30 * 60_000) { busy = false; at = System.currentTimeMillis(); if (HereService.on) HereService.show(c); return }
        Thread { @Suppress("DEPRECATION") val a = runCatching { android.location.Geocoder(c, java.util.Locale.ENGLISH).getFromLocation(la, ln, 1)?.firstOrNull() }.getOrNull(); val n = (if (a == null) "" else label(a.subLocality, a.thoroughfare, a.locality, a.subAdminArea, a.adminArea).let { x -> val city = a.locality ?: a.subAdminArea; if (city == null || x.contains(city, true)) x else "${x.substringBefore(",")}, $city" })
        android.os.Handler(Looper.getMainLooper()).post { val old = Math.hypot(la - lat, ln - lng) > .01; busy = false; Out.check(c, la, ln); val say = n.ifEmpty { if (old || name.isEmpty()) near(la, ln) else name }; if (say.isNotEmpty()) { name = say; at = System.currentTimeMillis(); lat = la; lng = ln; prefs(c).edit().putString("name", say).putLong("at", at).putString("lat", "$la").putString("lng", "$ln").apply(); if (HereService.on) HereService.show(c); runCatching { TodayWidget.draw(c); HereWidget.draw(c) } } } }.start() } }

/** Keeps the name of the area in the notifications while the user moves about. */
class HereService : Service() { private val hear = LocationListenerCompat { l -> Here.got(applicationContext, l.latitude, l.longitude, l.accuracy.toDouble()) }
    private var fused: com.google.android.gms.location.FusedLocationProviderClient? = null
    private val back = object : com.google.android.gms.location.LocationCallback() { override fun onLocationResult(r: com.google.android.gms.location.LocationResult) { r.lastLocation?.let { l -> Here.got(applicationContext, l.latitude, l.longitude, l.accuracy.toDouble()) } } }
    /** With places to watch, Google's location service saves battery by joining Wi-Fi, towers and satellites. Without it the phone's own service does the work. */
    @android.annotation.SuppressLint("MissingPermission") private fun exact(m: LocationManager) { val gps = Watch.flag(this, "nogps").not(); runCatching { val f = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this); fused = f; f.requestLocationUpdates(com.google.android.gms.location.LocationRequest.Builder(if (gps) com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY else com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY, if (gps) 30_000L else 60_000L).setMinUpdateIntervalMillis(15_000).setMinUpdateDistanceMeters(40f).build(), back, Looper.getMainLooper()).addOnFailureListener { android.util.Log.w("Here", it); plain(m, true) } }.onFailure { plain(m, true) } }
    @android.annotation.SuppressLint("MissingPermission") private fun plain(m: LocationManager, sharp: Boolean) { runCatching { Here.provider(m)?.let { p -> LocationManagerCompat.requestLocationUpdates(m, p, LocationRequestCompat.Builder(if (sharp) 60_000 else 90_000).setQuality(LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY).setMinUpdateIntervalMillis(if (sharp) 30_000 else 45_000).setMinUpdateDistanceMeters(if (sharp) 40f else 250f).build(), hear, Looper.getMainLooper()) } } }
    override fun onBind(i: Intent?): IBinder? = null
    @android.annotation.SuppressLint("MissingPermission") override fun onStartCommand(i: Intent?, f: Int, n: Int): Int { Here.load(this); if (i?.action == "off") Here.keep(this, false); val m = getSystemService(LocationManager::class.java)
        try { ServiceCompat.startForeground(this, 80, note(this), if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0); if (!Here.keep || !Here.may(this)) { stopSelf(); return START_NOT_STICKY }; on = true; val sharp = Spots.all(Store.db.more).isNotEmpty(); Watch.load(this)
            LocationManagerCompat.removeUpdates(m, hear); fused?.removeLocationUpdates(back); if (sharp) exact(m) else plain(m, false)
        } catch (e: Exception) { android.util.Log.w("Here", e); stopSelf(); return START_NOT_STICKY }
        return START_STICKY }
    @android.annotation.SuppressLint("MissingPermission") override fun onDestroy() { on = false; fused?.removeLocationUpdates(back); runCatching { LocationManagerCompat.removeUpdates(getSystemService(LocationManager::class.java), hear) }; super.onDestroy() }
    companion object { var on = false; private set
        fun start(c: Context) { if (!on && Here.may(c)) runCatching { c.startForegroundService(Intent(c, HereService::class.java)) } }
        fun again(c: Context) { runCatching { c.startForegroundService(Intent(c, HereService::class.java)) } }
        fun note(c: Context): Notification { c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("here", "Name of the area", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
            return Notification.Builder(c, "here").setSmallIcon(R.drawable.icon_mono).setContentTitle(Spots.all(Store.db.more).firstOrNull { it.id in Watch.now }?.let { "At ${it.s("name")}" } ?: Here.name.ifEmpty { "Looking for the area" }).setContentText(if (Here.at == 0L) "" else "You are here, ${clockText(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(Here.at), java.time.ZoneId.systemDefault()).toLocalTime())}").setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setContentIntent(PendingIntent.getActivity(c, 81, Intent(c, MainActivity::class.java).setAction("open-here").putExtra("go", "here").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .addAction(Notification.Action.Builder(null, "Turn off", PendingIntent.getService(c, 82, Intent(c, HereService::class.java).setAction("off"), PendingIntent.FLAG_IMMUTABLE)).build()).build() }
        fun show(c: Context) = c.getSystemService(NotificationManager::class.java).notify(80, note(c)) } }

/** The name of the area on the phone's home screen. */
class HereWidget : android.appwidget.AppWidgetProvider() { override fun onUpdate(c: Context, m: android.appwidget.AppWidgetManager, ids: IntArray) = draw(c)
    companion object { fun draw(c: Context) { val m = android.appwidget.AppWidgetManager.getInstance(c); val me = android.content.ComponentName(c, HereWidget::class.java); if (m.getAppWidgetIds(me).isEmpty()) return; Here.load(c); val v = android.widget.RemoteViews(c.packageName, R.layout.widget_here); val l = Here.name.split(", ")
        v.setTextViewText(R.id.area, l[0].ifEmpty { "Tap to show your area" }); v.setTextViewText(R.id.city, l.drop(1).joinToString(", ").ifEmpty { "TAYNUM" }); v.setOnClickPendingIntent(R.id.box, PendingIntent.getActivity(c, 83, Intent(c, MainActivity::class.java).setAction("widget-here").putExtra("go", "here").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)); m.updateAppWidget(me, v) } } }

/** The small line on Home. */
@Composable fun HereLine(nav: Nav) { val c = LocalContext.current; LaunchedEffect(Unit) { Here.load(c) }; if (!Here.home) return; val may = Here.may(c)
    Row(Modifier.padding(start = 14.dp, bottom = 4.dp).clip(RoundedCornerShape(12.dp)).clickable { nav.go("here") }.padding(horizontal = 6.dp, vertical = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Ico("map-pin", 17.dp, Gold); Txt(if (!may) "Show the name of my area" else Here.name.ifEmpty { if (Here.busy) "Looking for your area" else "Your area is not known yet" }, 15.sp, FontWeight.Medium, pal.onWall, max = 1) } }
@Composable fun HerePage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; LaunchedEffect(Unit) { Here.load(c); Here.read(c) }; var may by remember { mutableStateOf(Here.may(c)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { x -> may = x.values.any { it }; if (may) Here.read(c, true) else Store.toast = Store.Toast("The location is not allowed. You can change that in the phone's settings") }; val get = { ask.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) }
    @Composable fun switch(t: String, s: String, on: Boolean, set: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(t, 16.sp, FontWeight.Medium); Txt(s, 14.sp, c = pal.mut, lh = 19.sp) }; Onoff(on, set) }
    Shell("My area", "Where you are, by name", nav, pad) {
        if (!may) first("As the old phones did", "The old phones showed the name of the area from the tower. TAYNUM reads your location and shows the name on Home, on a widget, and in the notifications if you like.", "Show my area", get)
        else item("now") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { val l = Here.name.split(", "); Txt(if (Here.busy) "Looking" else if (Here.at > 0) "Read at ${clockText(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(Here.at), java.time.ZoneId.systemDefault()).toLocalTime())}" else "Not read yet", 15.sp, c = Color.White.copy(alpha = .75f)); Txt(l[0].ifEmpty { "Your area" }, 30.sp, FontWeight.SemiBold, Color.White, lh = 37.sp); if (l.size > 1) Txt(l.drop(1).joinToString(", "), 18.sp, c = Gold) }; Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).background(pal.card, RoundedCornerShape(18.dp)).padding(10.dp), Arrangement.spacedBy(8.dp)) { Btn("Read again", Modifier.weight(1f)) { Here.read(c, true) }; Btn2("Open the map", Modifier.weight(1f)) { Here.map(c) } } }
        item("spots") { Card { val n = Spots.all(Store.db.more).size; Line2("My places", if (n == 0) "Reminders at a shop, silent in the masjid, keys when you leave" else plural(n, "place") + if (Here.keep) ", watching" else ", not watching", icon = "map-pinned") { nav.go("spots") } } }
        item("set") { Card { switch("Show it on Home", "A small line under the date", Here.home) { Here.home(c, it) }; if (may) switch("Keep it in the notifications", "The name changes by itself as you move. It uses a little battery. After the phone restarts, open TAYNUM once.", Here.keep) { Here.keep(c, it) } } }
        item("why") { Card { Txt("The name comes from the phone's map service and needs internet. Without it you see the last name, or the nearest city. The place stays on this phone. No list of the places you visit is kept, only the minutes at the places you added yourself.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } } } }
