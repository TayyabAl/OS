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

/** Quiet sounds made by the phone itself, so nothing has to be loaded. */
object Sounds { val names = listOf("Rain", "Sea", "Wind", "Silence"); @Volatile private var run = 0; private var th: Thread? = null
    fun stop() { run++; th = null }
    fun play(kind: String) { stop(); if (kind == "Silence") return; val me = run; th = Thread { runCatching { val rate = 22_050; val size = maxOf(android.media.AudioTrack.getMinBufferSize(rate, android.media.AudioFormat.CHANNEL_OUT_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT), rate / 2)
        val t = android.media.AudioTrack.Builder().setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(android.media.AudioFormat.Builder().setSampleRate(rate).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(size).build(); t.play(); val g = Noise(kind, rate); val b = ShortArray(2048)
        try { while (run == me) { for (i in b.indices) b[i] = (g.next() * 32_000).toInt().coerceIn(-32_000, 32_000).toShort(); t.write(b, 0, b.size) } } finally { runCatching { t.pause(); t.flush() }; t.release() } }.onFailure { android.util.Log.w("Sounds", it) } }.apply { isDaemon = true; start() } }
    /** Filtered noise: rain is light with drops, the sea swells slowly, the wind moves. */
    class Noise(private val kind: String, private val rate: Int) { private val r = java.util.Random(7); private var low = 0.0; private var mid = 0.0; private var n = 0L; private var drop = 0.0; private var up = 0.0
        fun next(): Double { val w = r.nextDouble() * 2 - 1; val t = n++ / rate.toDouble(); up = minOf(1.0, up + 1.0 / rate); return up * when (kind) {
            "Rain" -> { low += .35 * (w - low); if (r.nextInt(900) == 0) drop = .5; drop *= .985; low * .22 + drop * w * .35 }
            "Sea" -> { low += .06 * (w - low); val s = .25 + .75 * Math.pow((1 + Math.sin(2 * Math.PI * t / 9.5)) / 2, 1.7); low * 1.1 * s }
            else -> { val k = .02 + .025 * (1 + Math.sin(2 * Math.PI * t / 13) * .7 + Math.sin(2 * Math.PI * t / 5.3) * .3) / 2; low += k * (w - low); mid += .3 * (low - mid); mid * 1.5 } } } } }
object Calm { class Breath(val name: String, val why: String, val steps: List<Pair<String, Int>>)
    val Ways = listOf(Breath("Slow", "In 4, out 6. Calms you down quickly.", listOf("Breathe in" to 4, "Breathe out" to 6)), Breath("Box", "4 in, 4 hold, 4 out, 4 hold. For a clear head before work.", listOf("Breathe in" to 4, "Hold" to 4, "Breathe out" to 4, "Hold " to 4)), Breath("Sleep", "4 in, 7 hold, 8 out. In bed, a few rounds only.", listOf("Breathe in" to 4, "Hold" to 7, "Breathe out" to 8)))
    /** Which step it is at a second, how many seconds are left in it, and how wide the circle is. */
    fun at(b: Breath, ms: Long): Triple<String, Int, Float> { val all = b.steps.sumOf { it.second } * 1000L; var t = ms % all; b.steps.forEachIndexed { i, (n, s) -> val d = s * 1000L; if (t < d) { val p = t / d.toFloat(); val prev = b.steps.getOrNull(i - 1)?.first; return Triple(n.trim(), ((d - t + 999) / 1000).toInt(), when (n) { "Breathe in" -> p; "Breathe out" -> 1 - p; "Hold" -> if (prev == "Breathe in") 1f else 0f; else -> 0f }) }; t -= d }; return Triple("", 0, 0f) }
    val Moods = listOf("Bad", "Low", "Okay", "Good", "Great"); val Stretch = listOf("Neck" to "Ear slowly to the shoulder, 15 seconds each side.", "Shoulders" to "Lift them to the ears, let them fall. Ten times.", "Chest" to "Hands together behind the back, chest forward.", "Back" to "Sitting, turn slowly to one side, then the other.", "Legs" to "Stand on one leg, hold the other foot behind you. Hold on to a wall.", "Calves" to "Hands on the wall, one leg back, heel on the floor.")
    fun id(d: LocalDate) = "mood/$d"
        fun day(d: LocalDate, m: Extra) = m.items.firstOrNull { it.id == id(d) }
    fun put(d: LocalDate, k: String, x: String) = more { m -> val o = day(d, m) ?: Item(id(d), "mood", mapOf("date" to d.toString()), at = System.currentTimeMillis()); m.copy(items = m.items.filter { it.id != o.id } + o.put(k, x)) }
    /** Minutes between going to bed and getting up. */
    fun slept(i: Item): Int? { val a = i.s("bed").ifEmpty { return null }; val b = i.s("up").ifEmpty { return null }; val n = ChronoUnit.MINUTES.between(LocalTime.parse(a), LocalTime.parse(b)).toInt(); return if (n < 0) n + 1440 else n }
    fun days(m: Extra) = m.items.filter { it.kind == "mood" }.sortedBy { it.s("date") }
    /** What goes with good days, once there is enough to say so. */
    fun hint(l: List<Item>): String? { val x = l.filter { it.n("mood") > 0 }.mapNotNull { i -> slept(i)?.let { it to i.n("mood") } }; if (x.size < 8) return null; val a = x.filter { it.first >= 420 }.map { it.second }; val b = x.filter { it.first < 420 }.map { it.second }; if (a.size < 3 || b.size < 3) return null; val d = a.average() - b.average(); return if (d >= .5) "Your mood was better on days after 7 hours of sleep or more." else null }
    fun low(l: List<Item>, now: LocalDate) = l.filter { it.s("date") > now.minusDays(8).toString() && it.n("mood") > 0 }.let { x -> x.size >= 4 && x.takeLast(4).all { it.n("mood") <= 2 } } }

@Composable fun CalmPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); val d = Calm.day(now, m); val l = Calm.days(m); var tab by rememberSaveable { mutableStateOf("Today") }; var go by remember { mutableStateOf<Pair<String, Int>?>(null) }; var pick by remember { mutableStateOf("") }; var sound by rememberSaveable { mutableStateOf("Rain") }; var min by rememberSaveable { mutableIntStateOf(5) }; var thanks by remember(d?.s("thanks")) { mutableStateOf(d?.s("thanks") ?: "") }
    go?.let { (n, k) -> Sitting(n, k, sound) { go = null } }; if (pick.isNotEmpty()) PickTime(d?.s(pick)?.ifEmpty { null }?.let(LocalTime::parse) ?: if (pick == "bed") LocalTime.of(23, 30) else LocalTime.of(7, 0), { pick = "" }) { t -> if (t != null) Calm.put(now, pick, t.toString().take(5)) }
    @Composable fun five(names: List<String>, v: Int, set: (Int) -> Unit) = Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(6.dp)) { names.forEachIndexed { i, n -> val on = v == i + 1; Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) pal.ac else pal.soft).clickable { set(if (on) 0 else i + 1) }.heightIn(min = 46.dp), Alignment.Center) { Txt(n, 14.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) pal.onAc else pal.ink, max = 1) } } }
    Shell("Calm", "A few quiet minutes", nav, pad, {}, { Segment(listOf("Today", "Quiet", "History"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it } }) { when (tab) {
        "Today" -> { item("mood") { Card { Txt("How do you feel?", 18.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); five(Calm.Moods, d?.n("mood")?.toInt() ?: 0) { Calm.put(now, "mood", if (it == 0) "" else "$it") }; Txt("How much energy?", 15.sp, c = pal.mut, m = Modifier.padding(start = 16.dp, top = 5.dp)); five(listOf("1", "2", "3", "4", "5"), d?.n("energy")?.toInt() ?: 0) { Calm.put(now, "energy", if (it == 0) "" else "$it") } } }
            if (Calm.low(l, now)) item("low") { Card { Txt("The last days were heavy. Tell someone you trust how you are. If it stays like this, a doctor can help.", 15.sp, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), lh = 21.sp) } }
            item("sleep") { Card { Txt("Last night", 18.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); Row { listOf("bed" to "To bed", "up" to "Got up").forEach { (k, n) -> Column(Modifier.weight(1f).clickable { pick = k }.padding(start = 16.dp, top = 6.dp, bottom = 6.dp)) { Txt(n, 14.sp, c = pal.mut); Txt(d?.s(k)?.ifEmpty { null }?.let { clockText(LocalTime.parse(it)) } ?: "Set", 17.sp, FontWeight.SemiBold, if (d?.s(k).isNullOrEmpty()) pal.ac else pal.ink, max = 1) } }; Column(Modifier.weight(1f).padding(start = 14.dp, top = 6.dp, bottom = 6.dp)) { Txt("In bed", 14.sp, c = pal.mut); Txt(d?.let(Calm::slept)?.let(::lenText) ?: "–", 17.sp, FontWeight.SemiBold, max = 1) } }; Txt("How rested are you?", 15.sp, c = pal.mut, m = Modifier.padding(start = 16.dp, top = 5.dp)); five(listOf("1", "2", "3", "4", "5"), d?.n("rest")?.toInt() ?: 0) { Calm.put(now, "rest", if (it == 0) "" else "$it") } } }
            item("thanks") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("One good thing today", 18.sp, FontWeight.SemiBold); Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Field(thanks, { thanks = it }, "Alhamdulillah for", Modifier.weight(1f), one = false); if (thanks.trim() != d?.s("thanks").orEmpty()) Lnk("Save") { Calm.put(now, "thanks", thanks.trim()) } } } } } }
        "Quiet" -> { item("sound") { Card { Txt("Sound", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp)); Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) { Sounds.names.forEach { x -> Chip(x, x == sound) { sound = x } } } } }
            item("sit") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Sit quietly", 18.sp, FontWeight.SemiBold); Txt("Eyes closed, notice your breath. When a thought comes, let it go.", 15.sp, c = pal.mut, m = Modifier.padding(top = 3.dp), lh = 20.sp); Row(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(8.dp)) { listOf(3, 5, 10, 20).forEach { n -> Chip("$n min", n == min) { min = n } } }; Btn("Start", Modifier.fillMaxWidth()) { go = "" to min } } } }
            item("bh") { Head("Breathing") }; Calm.Ways.forEach { b -> item("b" + b.name) { Card { Row(Modifier.fillMaxWidth().clickable { go = b.name to 3 }.padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("wind", 23.dp, pal.ac); Column(Modifier.weight(1f)) { Txt(b.name, 17.sp, FontWeight.SemiBold); Txt(b.why, 14.sp, c = pal.mut, lh = 19.sp) }; Ico("play", 20.dp, pal.ac) } } } }
            item("st") { Head("Stretch, 3 minutes") }; item("sl") { Card { Calm.Stretch.forEachIndexed { i, (n, t) -> Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("${i + 1}. $n", 16.sp, FontWeight.Medium); Txt(t, 15.sp, c = pal.mut, lh = 20.sp) } }; Btn("Start", Modifier.fillMaxWidth().padding(16.dp)) { go = "Stretch" to 3 }; Txt("Stop when something hurts or you feel dizzy.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp)) } } }
        else -> { val x = l.filter { it.n("mood") > 0 }; if (x.isEmpty()) item("n") { Card { Txt("Your days appear here once you have marked how you feel.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } }
            else { item("line") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Last 30 days", 18.sp, FontWeight.SemiBold); Row(Modifier.padding(top = 10.dp).height(74.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) { for (k in 29 downTo 0) { val v = Calm.day(now.minusDays(k.toLong()), m)?.n("mood")?.toInt() ?: 0; Box(Modifier.weight(1f).fillMaxHeight(if (v == 0) .05f else v / 5f).background(if (v == 0) pal.line else pal.ac.copy(alpha = .35f + v * .13f), RoundedCornerShape(3.dp))) } }; val s = l.mapNotNull(Calm::slept).takeLast(7); if (s.isNotEmpty()) Txt("In bed about ${lenText(s.average().toInt())} a night lately", 15.sp, m = Modifier.padding(top = 10.dp)); Calm.hint(l)?.let { Txt(it, 15.sp, FontWeight.Medium, pal.ac, Modifier.padding(top = 5.dp), lh = 20.sp) } } } }
                items(l.reversed().take(60), { it.id }) { i -> Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), Arrangement.spacedBy(12.dp)) { Column(Modifier.weight(1f)) { Txt(i.d("date")?.let(::dayName) ?: "", 16.sp, FontWeight.Medium); Txt(listOfNotNull(if (i.n("energy") > 0) "energy ${i.s("energy")}" else null, Calm.slept(i)?.let { "in bed ${lenText(it)}" }, i.s("thanks").ifEmpty { null }).joinToString(", "), 14.sp, c = pal.mut, lh = 19.sp) }; Txt(Calm.Moods.getOrNull(i.n("mood").toInt() - 1) ?: "", 16.sp, FontWeight.SemiBold, pal.ac) } } } }
            item("p") { Card { Txt("Only for you. This never shows in search, notifications or widgets, and it is no medical test.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), lh = 18.sp) } } } } } }
/** The quiet screen: a circle that breathes, the time left, and a sound. */
@Composable private fun Sitting(name: String, min: Int, sound: String, close: () -> Unit) { val b = Calm.Ways.firstOrNull { it.name == name }; val all = min * 60_000L; var t by remember { mutableLongStateOf(0L) }; var on by remember { mutableStateOf(true) }; val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(on) { if (on) Sounds.play(sound); view.keepScreenOn = true; onDispose { Sounds.stop(); view.keepScreenOn = false } }; LaunchedEffect(on) { var last = System.currentTimeMillis(); while (on && t < all) { delay(33); val x = System.currentTimeMillis(); t += x - last; last = x }; if (t >= all && on) { on = false; Beep.play(1, true) } }
    val say = if (t >= all) "Well done" else if (name == "Stretch") Calm.Stretch[(t / 30_000).toInt().coerceAtMost(5)].first else if (b == null) "Breathe" else ""; val (step, left, wide) = if (b != null && t < all) Calm.at(b, t) else Triple(say, 0, if (b == null && t < all) ((1 - kotlin.math.cos(t / 5000.0 * Math.PI)) / 2).toFloat() else .5f)
    androidx.compose.ui.window.Dialog(close, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { val low = androidx.compose.ui.platform.LocalView.current; SideEffect { if (android.os.Build.VERSION.SDK_INT >= 29) (low.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window?.isNavigationBarContrastEnforced = false }; Column(Modifier.fillMaxSize().background(Color(0xFF0E1A1F)).systemBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) { Row(Modifier.fillMaxWidth(), Arrangement.End) { IcoBtn("x", "Close", Color.White, on = close) }
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Canvas(Modifier.size(290.dp)) { val r = size.minDimension / 2; val k = .45f + .55f * wide; drawCircle(Color(0xFF2FA4A0).copy(alpha = .18f), r * k); drawCircle(Color(0xFF2FA4A0).copy(alpha = .35f), r * k * .78f); drawCircle(Color(0xFF57C7C2), r * k * .54f) }; Column(horizontalAlignment = Alignment.CenterHorizontally) { Txt(step, 22.sp, FontWeight.SemiBold, Color.White); if (left > 0) Txt("$left", 30.sp, FontWeight.SemiBold, Color.White) } }
        if (name == "Stretch" && t < all) Txt(Calm.Stretch[(t / 30_000).toInt().coerceAtMost(5)].second, 17.sp, c = Color.White.copy(alpha = .8f), m = Modifier.padding(bottom = 16.dp), lh = 24.sp, center = true); Txt(Learn.clock(((all - t).coerceAtLeast(0) / 1000).toInt()), 20.sp, c = Color.White.copy(alpha = .7f)); Btn(if (t >= all) "Done" else if (on) "Pause" else "Go on", Modifier.fillMaxWidth().padding(top = 18.dp)) { if (t >= all) close() else on = !on } } } }
