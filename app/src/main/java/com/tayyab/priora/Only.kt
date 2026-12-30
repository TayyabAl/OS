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
import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ServiceCompat

/** While the focus timer runs only the chosen apps can be used. Calls, the home screen and the settings always work. */
object Only {
    private fun sp(c: Context) = c.getSharedPreferences("only", Context.MODE_PRIVATE)
    var tick by mutableIntStateOf(0)
    fun on(c: Context) = sp(c).getBoolean("on", false)
    fun set(c: Context, v: Boolean) { sp(c).edit().putBoolean("on", v).apply(); tick++; if (v) start(c) else stop(c) }
    fun apps(c: Context): Set<String> = sp(c).getStringSet("apps", null) ?: setOf("com.whatsapp", "com.google.android.dialer")
    fun flip(c: Context, p: String) { val a = apps(c); sp(c).edit().putStringSet("apps", if (p in a) a - p else a + p).apply(); tick++ }
    fun sees(c: Context): Boolean = runCatching { val o = c.getSystemService(AppOpsManager::class.java); @Suppress("DEPRECATION") val m = if (Build.VERSION.SDK_INT >= 29) o.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName) else o.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName); m == AppOpsManager.MODE_ALLOWED }.getOrDefault(false)
    fun covers(c: Context) = Settings.canDrawOverlays(c)
    fun ready(c: Context) = sees(c) && covers(c)
    /** Always free, so that nobody is locked out of their phone. */
    fun free(c: Context): Set<String> { val pm = c.packageManager; val o = hashSetOf(c.packageName, "android", "com.android.systemui", "com.android.settings", "com.android.phone", "com.android.server.telecom", "com.android.incallui", "com.samsung.android.incallui", "com.google.android.dialer", "com.android.dialer", "com.android.contacts", "com.android.emergency", "com.google.android.permissioncontroller", "com.android.permissioncontroller", "com.miui.securitycenter", "com.android.packageinstaller", "com.google.android.packageinstaller")
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0).forEach { o += it.activityInfo.packageName }; runCatching { c.getSystemService(android.telecom.TelecomManager::class.java).defaultDialerPackage?.let { o += it } }; runCatching { c.getSystemService(android.view.inputmethod.InputMethodManager::class.java).enabledInputMethodList.forEach { o += it.packageName } }; return o }
    fun list(c: Context): List<Pair<String, String>> { val pm = c.packageManager; val f = free(c); return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo.packageName to it.loadLabel(pm).toString() }.distinctBy { it.first }.filter { it.first !in f }.sortedBy { it.second.lowercase() } }
    fun busy() = Store.db.focus.let { it.phase == "Focus" && it.end > System.currentTimeMillis() }
    fun start(c: Context) { if (on(c) && ready(c) && busy()) runCatching { c.startForegroundService(Intent(c, OnlyService::class.java)) }.onFailure { android.util.Log.w("Only", it) } }
    fun stop(c: Context) { runCatching { c.stopService(Intent(c, OnlyService::class.java)) } }
}

class OnlyService : Service() {
    private val h = Handler(Looper.getMainLooper()); private var cover: LinearLayout? = null; private var left: TextView? = null; private var app = ""; private var since = 0L; private var free = emptySet<String>()
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, n: Int): Int {
        val nm = getSystemService(NotificationManager::class.java); nm.createNotificationChannel(android.app.NotificationChannel("only", "Focus lock", NotificationManager.IMPORTANCE_LOW))
        val note = Notification.Builder(this, "only").setSmallIcon(R.drawable.icon_mono).setContentTitle("Focus lock is on").setContentText("Only the apps you chose open now").setOngoing(true).setContentIntent(PendingIntent.getActivity(this, 73, Intent(this, MainActivity::class.java).setAction("only").putExtra("go", "focus"), PendingIntent.FLAG_IMMUTABLE)).build()
        try { ServiceCompat.startForeground(this, 74, note, if (Build.VERSION.SDK_INT >= 34) android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0) } catch (e: Exception) { android.util.Log.w("Only", e); stopSelf(); return START_NOT_STICKY }
        free = Only.free(this); if (since == 0L) since = System.currentTimeMillis() - 60_000; h.removeCallbacks(look); h.post(look); return START_NOT_STICKY }
    private val look = object : Runnable { override fun run() { if (!Only.busy() || !Only.on(this@OnlyService)) { off(); stopSelf(); return }
        runCatching { val now = System.currentTimeMillis(); val e = getSystemService(UsageStatsManager::class.java).queryEvents(since, now); val x = UsageEvents.Event(); while (e.hasNextEvent()) { e.getNextEvent(x); @Suppress("DEPRECATION") if (x.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) app = x.packageName }; since = now - 1500 }
        if (app.isNotEmpty() && app !in free && app !in Only.apps(this@OnlyService)) show() else off(); h.postDelayed(this, 700) } }
    private fun show() { left?.text = "${((Store.db.focus.end - System.currentTimeMillis()) / 60000 + 1)} minutes left"; if (cover != null) return
        val d = resources.displayMetrics.density; fun px(v: Int) = (v * d).toInt()
        fun line(s: String, size: Float, col: Int, bold: Boolean = false) = TextView(this).apply { text = s; textSize = size; setTextColor(col); gravity = Gravity.CENTER; typeface = runCatching { resources.getFont(if (bold) R.font.geist_semibold else R.font.geist_regular) }.getOrDefault(Typeface.DEFAULT); setPadding(0, px(6), 0, px(6)) }
        fun button(s: String, bg: Int, fg: Int, on: () -> Unit) = line(s, 17f, fg, true).apply { background = GradientDrawable().apply { cornerRadius = 16 * d; setColor(bg) }; setPadding(px(20), px(15), px(20), px(15)); layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = px(12) }; setOnClickListener { on() } }
        fun home() { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); app = ""; off() }
        val t = line("", 17f, 0xCCFFFFFF.toInt()); left = t; val task = Store.task(Store.db.focus.task)?.t
        val v = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(0xFF17181B.toInt()); setPadding(px(32), px(32), px(32), px(32)); addView(line("Not now", 32f, 0xFFE2B04A.toInt(), true)); addView(line(task?.let { "You are working on: $it" } ?: "You are in focus", 18f, 0xFFFFFFFF.toInt())); addView(t)
            addView(button("Back to work", 0xFFE2B04A.toInt(), 0xFF241C05.toInt()) { home() }); addView(button("Open TAYNUM", 0xFF303136.toInt(), 0xFFFFFFFF.toInt()) { startActivity(Intent(this@OnlyService, MainActivity::class.java).setAction("only").putExtra("go", "focus").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); app = packageName; off() }) }
        runCatching { getSystemService(WindowManager::class.java).addView(v, WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE)); cover = v; t.text = "${((Store.db.focus.end - System.currentTimeMillis()) / 60000 + 1)} minutes left" }.onFailure { android.util.Log.w("Only", it) } }
    private fun off() { cover?.let { v -> runCatching { getSystemService(WindowManager::class.java).removeView(v) } }; cover = null; left = null }
    override fun onDestroy() { h.removeCallbacks(look); off(); super.onDestroy() }
}

/** Under the focus timer. */
@Composable fun OnlyCard() { val c = LocalContext.current; val seen = resumes; val t = Only.tick; val on = remember(t) { Only.on(c) }; val ready = remember(seen, t) { Only.ready(c) }; var pick by remember { mutableStateOf(false) }; var ask by remember { mutableStateOf(false) }; val f = Store.db.focus
    LaunchedEffect(f.end, f.phase, on, ready) { if (on && ready && Only.busy()) Only.start(c) }
    if (ask) Sheet("Focus lock needs two permissions", { ask = false }) { Txt("Android asks for both in the settings. Then come back here.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp), lh = 21.sp)
        Option("1. See which app is open", remember(seen) { Only.sees(c) }, "smartphone", sub = "Usage access: choose TAYNUM and allow it") { runCatching { c.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } }
        Option("2. Show the lock over other apps", remember(seen) { Only.covers(c) }, "lock", sub = "Display over other apps: allow it for TAYNUM") { runCatching { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}"))) } }
        Btn("Done", Modifier.fillMaxWidth().padding(20.dp), remember(seen) { Only.ready(c) }) { ask = false; Only.set(c, true) } }
    if (pick) { var l by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }; LaunchedEffect(Unit) { l = withContext(Dispatchers.IO) { runCatching { Only.list(c) }.getOrDefault(emptyList()) } }; val a = remember(t) { Only.apps(c) }; Sheet("Apps that stay open", { pick = false }) { Txt("Calls, home screen and settings always work.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); if (l.isEmpty()) Txt("Reading your apps", 15.sp, m = Modifier.padding(20.dp)); l.sortedBy { if (it.first in a) 0 else 1 }.forEach { (p, n) -> Option(n, p in a) { Only.flip(c, p) } }; Btn("Done", Modifier.fillMaxWidth().padding(20.dp)) { pick = false } } }
    Card { Row(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("lock", 22.dp, if (on && ready) pal.ac else pal.mut); Column(Modifier.weight(1f)) { Txt("Focus lock", 17.sp, FontWeight.SemiBold); Txt(if (on && ready) "${plural(remember(t) { Only.apps(c) }.size, "app")} and calls stay open, the rest waits" else "Only chosen apps open while the timer runs", 14.sp, c = pal.mut, lh = 19.sp) }; Onoff(on && ready) { v -> if (!v) Only.set(c, false) else if (Only.ready(c)) Only.set(c, true) else ask = true } }
        if (on && ready) Lnk("Choose the apps", Modifier.padding(horizontal = 10.dp)) { pick = true } } }
