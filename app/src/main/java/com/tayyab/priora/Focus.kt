@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The Pomodoro timer. It goes by the clock, so it stays right when the app is closed. */
/** The beep when a focus or a break is over. It uses the alarm volume, and stays quiet when the phone is on silent. */
object Beep { private fun prefs() = Store.app.getSharedPreferences("focus", android.content.Context.MODE_PRIVATE)
    var on: Boolean get() = prefs().getBoolean("beep", true); set(v) = prefs().edit().putBoolean("beep", v).apply()
    fun play(times: Int, hear: Boolean = false) { if (!hear && !on) return; val a = Store.app.getSystemService(android.media.AudioManager::class.java); val quiet = !hear && a.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL
        if (times > 1) runCatching { @Suppress("DEPRECATION") (Store.app.getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 350, 250, 350, 250, 350), -1)) }
        if (quiet) return
        Thread { runCatching { val t = android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 90); try { repeat(times) { t.startTone(android.media.ToneGenerator.TONE_PROP_BEEP2, 450); Thread.sleep(750) } } finally { t.release() }; android.util.Log.i("Priora", "beep x$times") }.onFailure { android.util.Log.w("Priora", "no beep", it) } }.start() } }
object Focus {
    fun length(f: FocusState) = when (f.phase) { "Break" -> f.rest; "Long break" -> f.long; else -> f.work }
    private fun set(f: (FocusState) -> FocusState) = Store.edit { it.copy(focus = f(it.focus)) }
    fun start(phase: String = "Focus", task: String? = null) = set { f -> f.copy(phase = phase, left = 0, task = task ?: f.task).let { it.copy(end = System.currentTimeMillis() + length(it) * 60000L) } }
    fun pause() = set { it.copy(left = (it.end - System.currentTimeMillis()).coerceAtLeast(1000), end = 0) }
    fun go() = set { it.copy(end = System.currentTimeMillis() + it.left, left = 0) }
    fun stop() = set { it.copy(phase = "", end = 0, left = 0, round = 1) }
    /** What comes after this one. */
    fun after(f: FocusState): FocusState = if (f.phase == "Focus") f.copy(phase = if (f.round >= f.rounds) "Long break" else "Break", end = 0, left = 0) else f.copy(phase = "Focus", round = if (f.phase == "Long break") 1 else f.round + 1, end = 0, left = 0)
    fun skip() = set { val n = after(it); n.copy(left = length(n) * 60000L) }
    /** When the time is up: note the minutes, say so, and wait for the user to begin the next part. */
    @Synchronized fun check(): Boolean { val f = Store.db.focus; if (f.phase.isEmpty() || f.end == 0L || f.end > System.currentTimeMillis()) return false; val n = after(f); val day = dayOf(f.end).toString()
        Store.edit { d -> d.copy(focus = n.copy(left = length(n) * 60000L), focused = if (f.phase == "Focus") d.focused + (day to (d.focused[day] ?: 0) + f.work) else d.focused) }
        Alarms.show(Store.app, 3, if (f.phase == "Focus") "${f.work} minutes of focus done" else "Break is over", if (n.phase == "Focus") "Ready for round ${n.round}?" else "Take ${length(n)} minutes off", null, "focus"); if (System.currentTimeMillis() - f.end < 90_000) Beep.play(4); return true }
}

private fun DrawScope.ticks(n: Int, part: Float, on: Color, off: Color, len: Float, inset: Float = 0f) { val r = size.minDimension / 2 - inset
    for (i in 0 until n) { val a = i * 2 * PI / n - PI / 2; val c = cos(a).toFloat(); val s = sin(a).toFloat(); drawLine(if (i < part * n) on else off, center + Offset(c * r, s * r), center + Offset(c * (r - len), s * (r - len)), 2.6.dp.toPx(), StrokeCap.Round) } }
/** A ring of ticks that fills up, with something in the middle. */
@Composable fun Dial(part: Float, size: Dp, color: Color, m: Modifier = Modifier, n: Int = 60, body: @Composable ColumnScope.() -> Unit) = Box(m.size(size), Alignment.Center) { val off = pal.mut.copy(alpha = .28f); Canvas(Modifier.fillMaxSize()) { ticks(n, part, color, off, this.size.minDimension * .075f) }; Column(horizontalAlignment = Alignment.CenterHorizontally, content = body) }

@Composable fun Segment(items: List<String>, on: String, m: Modifier = Modifier, set: (String) -> Unit) = Row(m.fillMaxWidth().background(pal.card, RoundedCornerShape(14.dp)).padding(4.dp)) { items.forEach { x -> val y = x == on
    Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(11.dp)).background(if (y) pal.ac else Color.Transparent).clickable { set(x) }, Alignment.Center) { Txt(x, 14.sp, FontWeight.Medium, if (y) pal.onAc else pal.ink, max = 1) } } }

@Composable fun FocusView(nav: Nav, pad: PaddingValues) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Hero(nav.focusTab, "", pad.calculateTopPadding()) { if (nav.focusTab == "Clock") IcoBtn("maximize", "Full screen clock", pal.onWall) { nav.go("desk") } }
    Segment(listOf("Focus", "Clock", "Counter"), nav.focusTab, Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { nav.focusTab = it }
    when (nav.focusTab) { "Clock" -> ClockPage(nav); "Counter" -> Counters(nav); else -> Pomodoro(nav) }
    Spacer(Modifier.height(pad.calculateBottomPadding()))
}

@Composable private fun Pomodoro(nav: Nav) { val f = Store.db.focus; val now = rememberNow(); val run = f.end > 0; val all = Focus.length(f) * 60000L; val left = if (run) (f.end - now).coerceAtLeast(0) else if (f.phase.isEmpty()) all else f.left; var pick by remember { mutableStateOf(false) }; var set by remember { mutableStateOf(false) }
    val rest = f.phase.contains("reak"); val t = Store.task(f.task)?.takeIf { !it.done }
    Card { Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Dial(if (f.phase.isEmpty()) 0f else 1f - left / all.toFloat(), 264.dp, if (rest) Colors["green"]!! else Gold) { Txt(f.phase.ifEmpty { "Ready" }, 15.sp, c = pal.mut); Digits(span(left), 54.sp, pal.ink, say = spoken(left)); Txt("Round ${f.round} of ${f.rounds}", 14.sp, c = pal.mut) }
        Row(Modifier.padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).clickable { pick = true }.padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ico("circle-check", 18.dp, pal.mut); Txt(t?.t ?: "Choose a task to work on", 15.sp, FontWeight.Medium, max = 1); Ico("chevron-down", 16.dp, pal.mut) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp)) {
            if (f.phase.isEmpty()) Btn("Start focus", Modifier.weight(1f)) { Focus.start() }
            else { Btn2("Stop", Modifier.weight(1f)) { Focus.stop(); Beep.play(1) }; Btn2("Skip", Modifier.weight(1f)) { Focus.skip() }; if (run) Btn("Pause", Modifier.weight(1.2f)) { Focus.pause() } else Btn(if (left == all) "Start" else "Go on", Modifier.weight(1.2f)) { Focus.go() } } }
        if (t != null) Lnk("Finish this task") { Store.complete(t.id) }
    } }
    OnlyCard()
    val d = LocalDate.now(); val week = (6L downTo 0L).map { d.minusDays(it) }; val mins = Store.db.focused; val max = maxOf(60, week.maxOf { mins[it.toString()] ?: 0 })
    Card { Row(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("${mins[d.toString()] ?: 0} minutes today", 17.sp, FontWeight.SemiBold); Txt("${week.sumOf { mins[it.toString()] ?: 0 }} in the last 7 days", 14.sp, c = pal.mut) }; Lnk("Lengths and beep") { set = true } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.Bottom) { week.forEach { x -> val v = mins[x.toString()] ?: 0; Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height((56 * v / max).dp.coerceAtLeast(4.dp)).background(if (v > 0) Gold else pal.line, RoundedCornerShape(5.dp))); Txt(fmt(x, "EEE"), 12.sp, c = pal.mut, m = Modifier.padding(top = 6.dp), max = 1) } } } }
    if (pick) Sheet("Work on", { pick = false }) { Option("No task", f.task.isEmpty()) { Store.edit { it.copy(focus = it.focus.copy(task = "")) }; pick = false }; Store.db.todo.filter { !it.done && it.parent == null && !it.meets }.sortedWith(smart).take(40).forEach { x -> Option(x.t, x.id == f.task, dot = Prio[x.p - 1]) { Store.edit { it.copy(focus = it.focus.copy(task = x.id)) }; pick = false } } }
    if (set) Sheet("Lengths and beep", { set = false }) { @Composable fun line(n: String, v: Int, step: Int, range: IntRange, unit: String, save: (Int) -> Unit) = Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Txt(n, 16.sp, m = Modifier.weight(1f)); Lnk("−") { save((v - step).coerceIn(range)) }; Txt("$v$unit", 16.sp, FontWeight.SemiBold); Lnk("+") { save((v + step).coerceIn(range)) } }
        fun ch(g: (FocusState) -> FocusState) = Store.edit { it.copy(focus = g(it.focus)) }
        line("Focus", f.work, 5, 5..120, " min") { v -> ch { it.copy(work = v) } }; line("Break", f.rest, 1, 1..30, " min") { v -> ch { it.copy(rest = v) } }; line("Long break", f.long, 5, 5..60, " min") { v -> ch { it.copy(long = v) } }; line("Rounds before a long break", f.rounds, 1, 2..8, "") { v -> ch { it.copy(rounds = v) } }
        var beep by remember { mutableStateOf(Beep.on) }; Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Beep when it stops", 16.sp, m = Modifier.weight(1f)); Lnk("Hear it") { Beep.play(4, true) }; Onoff(beep) { beep = it; Beep.on = it } } }
}

/** A clock that also shows the day: every task with a time in the coming twelve hours is an arc on it, the next one in gold. */
@Composable fun DayClock(size: Dp, ink: Color, soft: Color) { val now = rememberNow(); val z = ZoneId.systemDefault(); val t = Instant.ofEpochMilli(now).atZone(z); val next = upcoming(now = now)
    val arcs = remember(Store.db.tasks, now / 60000) { val d = LocalDate.now(); Store.db.todo.filter { !it.done && !it.hist && it.time != null && it.due != null }.flatMap { x -> Parse.dates(x, d, d.plusDays(1)).mapNotNull { y -> val s = y.atTime(x.clock ?: return@mapNotNull null).atZone(z).toInstant().toEpochMilli(); if (s + x.dur * 60000L > now && s < now + 11 * 3_600_000L) Triple(x, s, x.clock!!.let { it.hour % 12 * 60 + it.minute }) else null } } }
    val cols = arcs.map { taskColor(it.first) }
    Canvas(Modifier.size(size).semantics { contentDescription = "Clock, ${clockText(t.toLocalTime())}" }) { val R = this.size.minDimension / 2; val w = R * .085f
        for (i in 0 until 60) { val a = i * PI / 30 - PI / 2; val c = cos(a).toFloat(); val s = sin(a).toFloat(); val big = i % 5 == 0; drawLine(if (big) ink else soft, center + Offset(c * R * .86f, s * R * .86f), center + Offset(c * R * (if (big) .76f else .81f), s * R * (if (big) .76f else .81f)), (if (big) 3 else 1.6).toFloat().dp.toPx() / 1f, StrokeCap.Round) }
        arcs.forEachIndexed { i, (x, _, m) -> val r = R - w / 2; drawArc(if (x.id == next?.task?.id) Gold else cols[i], m / 2f - 90, maxOf(x.dur / 2f, 5f), false, center - Offset(r, r), Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round)) }
        fun hand(deg: Double, len: Float, th: Float, c: Color, back: Float = 0f) { val a = Math.toRadians(deg - 90); val v = Offset(cos(a).toFloat(), sin(a).toFloat()); drawLine(c, center - v * (R * back), center + v * (R * len), th.dp.toPx(), StrokeCap.Round) }
        hand((t.hour % 12 + t.minute / 60.0) * 30, .44f, 7f, ink); hand((t.minute + t.second / 60.0) * 6, .66f, 5f, ink); hand(t.second * 6.0, .72f, 2f, Gold, .14f); drawCircle(Gold, 6.dp.toPx()) } }

@Composable private fun ClockPage(nav: Nav) { val now = rememberNow(); val t = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()); val u = upcoming(now = now)
    Card { Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) { DayClock(270.dp, pal.ink, pal.mut.copy(alpha = .4f))
        Digits(fmtTime(t.toLocalTime()), 40.sp, pal.ink, Modifier.padding(top = 16.dp), say = clockText(t.toLocalTime())); Txt(fmt(t.toLocalDate(), "EEEE, d MMMM yyyy"), 15.sp, c = pal.mut)
        if (u == null) Txt("Nothing with a time in the next day", 15.sp, c = pal.mut, m = Modifier.padding(top = 12.dp)) else Digits("${u.task.t} in ${span(u.at - now)}", 15.sp, pal.ink, Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp), FontWeight.Medium, "${u.task.t} in ${spoken(u.at - now)}") } }
    Card { Line2("World clock", World.mine().take(3).joinToString(", ") { x -> "${x.name} ${clockText(t.withZoneSameInstant(ZoneId.of(x.zone)).toLocalTime())}" }.ifEmpty { "Choose your cities" }, icon = "clock") { nav.go("world") } }
    Card { Row(Modifier.fillMaxWidth().clickable { nav.go("desk") }.padding(horizontal = 18.dp, vertical = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("maximize", 22.dp); Column(Modifier.weight(1f)) { Txt("Desk clock", 16.sp, FontWeight.Medium); Txt("Fills the screen and keeps it on", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }
fun fmtTime(t: LocalTime): String = t.format(java.time.format.DateTimeFormatter.ofPattern("h:mm:ss a", java.util.Locale.ENGLISH))

/** The clock on the whole wallpaper, for a phone standing on a desk. */
@Composable fun Desk(nav: Nav) { val a = LocalContext.current as Activity; DisposableEffect(Unit) { a.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); onDispose { a.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    val now = rememberNow(); val t = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()); val u = upcoming(now = now); val w = pal.onWall
    Column(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { nav.back() }.systemBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) { Spacer(Modifier.weight(.5f)); DayClock(300.dp, w, w.copy(alpha = .4f)); Digits(fmtTime(t.toLocalTime()), 46.sp, w, Modifier.padding(top = 26.dp), say = clockText(t.toLocalTime())); Txt(fmt(t.toLocalDate(), "EEEE, d MMMM"), 17.sp, c = w.copy(alpha = .8f)); Spacer(Modifier.weight(1f))
        if (u != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xE6141416)).padding(18.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(u.task.t, 18.sp, FontWeight.SemiBold, Color.White, Modifier.weight(1f), 1); Digits(span(u.at - now), 24.sp, Gold, say = "in " + spoken(u.at - now)) }; GoldBar(u.part(now), 8.dp, Color(0xFF38383D), Modifier.padding(top = 12.dp)) } } }

// ---- counters ----
object Count {
    fun by(id: String, d: Int) { Store.edit { db -> db.copy(counters = db.counters.map { c -> if (c.id != id) c else step(c, d) }) } }
    /** Going past the target starts the next round. Going below zero gives the last round back. */
    fun step(c: Counter, d: Int, day: String = LocalDate.now().toString()): Counter { var n = c.n + d; var r = c.rounds
        if (c.target > 0) { if (c.n >= c.target && d > 0) { n = d; r = c.rounds + 1 } else if (n < 0) { if (r > 0) { r--; n = c.target + n } else n = 0 } }
        return c.copy(n = n, rounds = r, days = (c.days + (day to maxOf(0, (c.days[day] ?: 0) + if (c.target > 0 && n == 0 && c.n == 0 && d < 0) 0 else d))).entries.sortedByDescending { it.key }.take(60).associate { it.toPair() }) }
}

@Composable private fun Counters(nav: Nav) { var new by remember { mutableStateOf(false) }; val h = LocalHapticFeedback.current
    if (Store.db.counters.isEmpty()) Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) { Txt("Count anything", 18.sp, FontWeight.SemiBold); Txt("Repetitions with a target, such as 33 or 100 with rounds, or a plain number, such as glasses of water.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp)) } }
    Store.db.counters.forEach { c -> key(c.id) { Card { Row(Modifier.fillMaxWidth().clickable { nav.go("counter", c.id) }.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Dial(if (c.target > 0) c.n / c.target.toFloat() else 1f, 58.dp, colorOf(c.color), n = 24) { Txt("${c.n}", 17.sp, FontWeight.SemiBold, max = 1) }
        Column(Modifier.weight(1f)) { Txt(c.name, 16.sp, FontWeight.Medium, max = 1); Txt((if (c.target > 0) "of ${c.target}, ${plural(c.rounds, "round")}" else "Number") + ", ${c.days[LocalDate.now().toString()] ?: 0} today", 14.sp, c = pal.mut) }
        Box(Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)).background(pal.ac).clickable { h.performHapticFeedback(HapticFeedbackType.LongPress); Count.by(c.id, c.step) }, Alignment.Center) { Ico("plus", 24.dp, pal.onAc, label = "Add to ${c.name}") } } } } }
    Btn("New counter", Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) { new = true }; if (new) EditCounter(null) { new = false } }

@Composable fun EditCounter(c: Counter?, close: () -> Unit) { var name by remember { mutableStateOf(c?.name ?: "") }; var reps by remember { mutableStateOf(c == null || c.target > 0) }; var target by remember { mutableStateOf("${c?.target?.takeIf { it > 0 } ?: 33}") }; var step by remember { mutableStateOf("${c?.step ?: 1}") }; var color by remember { mutableStateOf(c?.color ?: Colors.keys.elementAt(Store.db.counters.size * 5 % 12)) }; val num = KeyboardOptions(keyboardType = KeyboardType.Number)
    Sheet(if (c == null) "New counter" else "Edit counter", close) { Field(name, { name = it }, "Name", Modifier.padding(horizontal = 20.dp))
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp)) { Chip("Repetitions", reps, "repeat") { reps = true }; Chip("Number", !reps, "hash") { reps = false } }
        if (reps) { Field(target, { target = it.filter(Char::isDigit).take(6) }, "Target", Modifier.padding(horizontal = 20.dp), opt = num); Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp)) { listOf("10", "33", "100", "500").forEach { Chip(it, target == it) { target = it } } } }
        else { Txt("Each tap adds", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, bottom = 6.dp)); Field(step, { step = it.filter(Char::isDigit).take(5) }, "Each tap adds", Modifier.padding(horizontal = 20.dp), opt = num) }
        FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp)) { Colors.entries.take(12).forEach { (k, v) -> Box(Modifier.size(38.dp).clip(CircleShape).background(v).clickable(onClickLabel = k) { color = k }, Alignment.Center) { if (k == color) Ico("check", 20.dp, onColor(v)) } } }
        Btn(if (c == null) "Create counter" else "Save", Modifier.fillMaxWidth().padding(20.dp), name.isNotBlank() && (!reps || (target.toIntOrNull() ?: 0) > 0)) { val n = (c ?: Counter(Store.id(), "")).copy(name = name.trim(), target = if (reps) target.toInt() else 0, step = if (reps) 1 else (step.toIntOrNull() ?: 1).coerceAtLeast(1), color = color); Store.edit { d -> d.copy(counters = if (c == null) d.counters + n else d.counters.map { if (it.id == n.id) n else it }) }; close() } } }

/** The whole page is the button, so it can be counted without looking. */
@Composable fun CounterPage(id: String, nav: Nav, pad: PaddingValues) { val c = Store.db.counters.firstOrNull { it.id == id }; if (c == null) { LaunchedEffect(id) { nav.back() }; return }
    val h = LocalHapticFeedback.current; val v = LocalContext.current.getSystemService(android.os.Vibrator::class.java); var edit by remember { mutableStateOf(false) }; if (edit) EditCounter(c) { edit = false }
    Column(Modifier.fillMaxSize()) { Hero(c.name, "", pad.calculateTopPadding(), { nav.back() }) { Menu("ellipsis", "Counter options", listOf("Set back to zero" to { val b = c; Store.edit { d -> d.copy(counters = d.counters.map { if (it.id == id) it.copy(n = 0, rounds = 0) else it }) }; Store.toast = Store.Toast("Set back to zero") { Store.edit { d -> d.copy(counters = d.counters.map { if (it.id == id) b else it }) } } }, "Edit" to { edit = true }, "Delete counter" to { val b = c; nav.back(); Store.edit { d -> d.copy(counters = d.counters.filter { it.id != id }) }; Store.toast = Store.Toast("Counter deleted") { Store.edit { it.copy(counters = it.counters + b) } } }), pal.onWall) }
        Column(Modifier.weight(1f).padding(12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable(onClickLabel = "Count") { val hit = c.target > 0 && c.n + c.step == c.target; if (hit) runCatching { v.vibrate(android.os.VibrationEffect.createOneShot(350, 255)) } else h.performHapticFeedback(HapticFeedbackType.LongPress); Count.by(id, c.step) }, Arrangement.Center, Alignment.CenterHorizontally) {
            Dial(if (c.target > 0) c.n / c.target.toFloat() else 1f, 290.dp, if (c.target > 0 && c.n >= c.target) Gold else colorOf(c.color)) { Digits("${c.n}", if (c.n > 99999) 48.sp else 76.sp, pal.ink); Txt(if (c.target > 0) "of ${c.target}" else "Each tap adds ${c.step}", 16.sp, c = pal.mut) }
            Txt(if (c.target > 0) "${plural(c.rounds, "round")} done" else "", 17.sp, FontWeight.Medium, m = Modifier.padding(top = 18.dp)); Txt("${c.days[LocalDate.now().toString()] ?: 0} today", 15.sp, c = pal.mut); Txt("Tap anywhere to count", 14.sp, c = pal.mut, m = Modifier.padding(top = 22.dp)) }
        Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = pad.calculateBottomPadding()), Arrangement.spacedBy(10.dp)) { Btn("Take back ${c.step}", Modifier.weight(1f), c.n > 0 || c.rounds > 0) { Count.by(id, -c.step) } } } }
