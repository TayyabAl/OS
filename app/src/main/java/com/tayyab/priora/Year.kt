@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyListScope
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

/** Every day of a wazifa or habit on one page, each to tick or untick. */
object Year { class Plan(val key: String, val name: String, val start: LocalDate, val days: Int, val done: Set<LocalDate>, val part: Map<LocalDate, Int> = emptyMap(), val of: Int = 1) { val end get() = start.plusDays(days - 1L)
        fun gone(now: LocalDate) = ChronoUnit.DAYS.between(start, now).coerceIn(0, days.toLong()).toInt()
        val hit get() = done.count { it in start..end }
        fun missed(now: LocalDate) = (0 until gone(now)).count { start.plusDays(it.toLong()) !in done }
        fun row(now: LocalDate): Int { var d = if (now in done) now else now.minusDays(1); var n = 0; while (d in done && d >= start) { n++; d = d.minusDays(1) }; return n } }
    private val mon = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private fun date(d: String, m: String, near: LocalDate): LocalDate? { val k = mon.indexOf(m.lowercase().take(3)) + 1; if (k == 0) return null; return (-1..1).mapNotNull { y -> runCatching { LocalDate.of(near.year + y, k, d.toInt()) }.getOrNull() }.minByOrNull { kotlin.math.abs(ChronoUnit.DAYS.between(it, near)) } }
    /** Start and length as the task itself tells them: "Start 27 Dec", "365 din", "ending 5 Jan 2027". */
    fun span(t: Task, now: LocalDate): Pair<LocalDate, Int> { val s = t.t + "\n" + t.note + "\n" + t.rep.orEmpty(); val near = t.date ?: now; val a = Regex("(?:start|se)\\s+(\\d{1,2})\\s+([A-Za-z]{3,9})", RegexOption.IGNORE_CASE).find(s)?.let { date(it.groupValues[1], it.groupValues[2], near) } ?: Regex("(\\d{1,2})\\s+([A-Za-z]{3,9})(?:\\s+\\d{4})?(?:\\s*\\([^)]*\\))?\\s*→").find(s)?.let { date(it.groupValues[1], it.groupValues[2], near) } ?: minOf(near, now)
        val n = Regex("(\\d{1,4})\\s*(?:din|days?)\\b", RegexOption.IGNORE_CASE).findAll(s).map { it.groupValues[1].toInt() }.filter { it in 2..1500 }.maxOrNull(); val z = Regex("ending\\s+(\\d{1,2})\\s+([A-Za-z]{3,9})\\s*(\\d{4})?", RegexOption.IGNORE_CASE).find(s)?.let { x -> val y = x.groupValues[3].toIntOrNull(); if (y == null) date(x.groupValues[1], x.groupValues[2], near) else runCatching { LocalDate.of(y, mon.indexOf(x.groupValues[2].lowercase().take(3)) + 1, x.groupValues[1].toInt()) }.getOrNull() }
        return a to (n ?: z?.let { ChronoUnit.DAYS.between(a, it).toInt() + 1 }?.takeIf { it in 2..1500 } ?: 365) }
    fun daily(t: Task) = !t.done && !t.hist && t.rep != null && Parse.base(t.rep) in listOf("every day", "daily", "everyday", "har roz", "roz", "every 1 day")
    private fun plain(s: String) = s.trim().lowercase()
    fun mark(t: String) = "days/" + plain(t)
    fun task(t: Task, db: Db, now: LocalDate): Plan { val (a, n) = span(t, now); val x = db.more.items.firstOrNull { it.id == mark(t.t) }; val on = x?.l("on").orEmpty(); val off = x?.l("off").orEmpty().toSet(); val h = db.tasks.filter { it.hist && it.done && plain(it.t) == plain(t.t) }.mapNotNull { it.due ?: dayOf(it.doneAt).toString() }; return Plan("t:${t.id}", t.t, a, n, (on + h).filter { it !in off }.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()) }
    fun habit(h: Habit, db: Db, now: LocalDate): Plan { val log = h.log.filterKeys { '#' !in it }; val a = h.start.ifEmpty { null }?.let(LocalDate::parse) ?: log.filterValues { it > 0 }.keys.minOrNull()?.let(LocalDate::parse)?.let { minOf(it, now) } ?: now; val n = if (h.days > 0) h.days else 365; val all = (0 until n).map { a.plusDays(it.toLong()) }.takeWhile { it <= now }; return Plan("h:${h.id}", h.name, a, n, all.filter { Habits.met(h, it, db) }.toSet(), all.associateWith { Habits.n(h, it, db) }.filterValues { it > 0 }, h.target) }
    fun all(db: Db, now: LocalDate) = db.todo.filter(::daily).sortedBy { it.t }.map { task(it, db, now) } + db.habits.map { habit(it, db, now) }
    fun flip(p: Plan, d: LocalDate, now: LocalDate) { val on = d !in p.done; if (p.key.startsWith("h:")) { Store.db.habits.firstOrNull { it.id == p.key.drop(2) }?.let { if (it.counter.isEmpty()) Habits.whole(it, d, on) else Store.toast = Store.Toast("This habit follows a counter. Count there") }; return }
        val t = Store.task(p.key.drop(2)) ?: return; if (on && d == now && t.date == now) { Store.complete(t.id); put(t.t, listOf(d), true); return }; put(t.t, listOf(d), on) }
    fun put(name: String, l: List<LocalDate>, on: Boolean) = more { m -> val o = m.items.firstOrNull { it.id == mark(name) } ?: Item(mark(name), "days"); val s = l.map { it.toString() }; val a = o.l("on") - s.toSet() + if (on) s else emptyList(); val b = o.l("off") - s.toSet() + if (on) emptyList() else s; m.copy(items = m.items.filter { it.id != o.id } + o.put("on", a.joinToString("|")).put("off", b.joinToString("|"))) } }

@Composable fun YearPage(id: String, nav: Nav, pad: PaddingValues) { val db = Store.db; val now = LocalDate.now(); val all = remember(db.tasks, db.habits, db.more, db.counters) { Year.all(db, now) }; var pick by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(id) }; val p = all.firstOrNull { it.key == pick } ?: all.firstOrNull(); var fill by remember { mutableStateOf(false) }; val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    if (p != null && fill) Sure("Tick every day until yesterday?", "${plural(p.missed(now), "open day")} of ${p.name} become ticked. You can take single ones off again.", "Tick them", { fill = false }) { val l = (0 until p.gone(now)).map { p.start.plusDays(it.toLong()) }.filter { it !in p.done }; if (p.key.startsWith("h:")) Store.db.habits.firstOrNull { it.id == p.key.drop(2) }?.let { h -> l.forEach { Habits.whole(h, it, true) } } else Year.put(p.name, l, true) }
    Shell("Day by day", "Tap a day to tick or untick it", nav, pad, { IcoBtn("chart-column", "Report of the week", pal.onWall) { nav.go("wreport") }; IcoBtn("flame", "Habits", pal.onWall) { nav.go("habits") } }) { if (p == null) { first("41 days, 365 days, all on one page", "Daily tasks and habits appear here by themselves, each with every one of its days.", "New habit") { nav.go("habits") }; return@Shell }
        if (all.size > 1) item("pick") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { all.forEach { x -> Chip(x.name.replace(Regex("^\\d+\\.\\s*"), "").substringBefore(" –").substringBefore(" ·").take(26), x.key == p.key) { pick = x.key } } } }
        item("sum") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Txt(p.name, 16.sp, FontWeight.Medium, Color.White, max = 2, lh = 22.sp); Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Bottom) { Digits("${p.hit}", 40.sp, Gold); Txt(" of ${p.days} days", 17.sp, c = Color.White.copy(alpha = .8f), m = Modifier.padding(bottom = 7.dp)) }
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = .16f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(p.hit / p.days.toFloat()).background(Gold)) }; Txt(listOfNotNull(p.row(now).takeIf { it > 1 }?.let { "$it days in a row" }, p.missed(now).takeIf { it > 0 }?.let { "$it missed" }, if (now > p.end) "ended ${dayIn(p.end)}" else if (now < p.start) "starts ${dayIn(p.start)}" else "${ChronoUnit.DAYS.between(now, p.end)} days left, until ${fmt(p.end, "d MMM yyyy")}").joinToString(", "), 15.sp, c = Color.White.copy(alpha = .8f), m = Modifier.padding(top = 10.dp), lh = 20.sp) } }
        if (p.missed(now) > 2) item("fill") { Card { Lnk("Did you do the earlier days? Tick them all", Modifier.padding(horizontal = 8.dp)) { fill = true } } }
        val ms = generateSequence(YearMonth.from(p.start)) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(p.end) }.toList(); val cur = YearMonth.from(now); (ms.filter { it >= cur } + ms.filter { it < cur }.reversed()).forEach { ym -> item("m$ym") { MonthCard(p, ym, now) { d -> hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); Year.flip(p, d, now) } } } } }
@Composable private fun MonthCard(p: Year.Plan, ym: YearMonth, now: LocalDate, tap: (LocalDate) -> Unit) = Card { val f = ym.atDay(1); val l = (1..ym.lengthOfMonth()).map(ym::atDay).filter { it in p.start..p.end }; Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { Txt(fmt(f, "MMMM yyyy"), 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Txt("${l.count { it in p.done }} of ${l.size}", 15.sp, c = pal.mut) }
    Row(Modifier.padding(horizontal = 10.dp)) { listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEach { Txt(it, 12.sp, c = pal.mut, m = Modifier.weight(1f), center = true) } }; val off = f.dayOfWeek.value - 1
    for (w in 0 until (off + ym.lengthOfMonth() + 6) / 7) Row(Modifier.padding(horizontal = 10.dp)) { for (k in 0..6) { val n = w * 7 + k - off + 1; val d = if (n in 1..ym.lengthOfMonth()) ym.atDay(n) else null; val inn = d != null && d in p.start..p.end; val ok = d in p.done; val can = inn && d!! <= now; val part = p.part[d] ?: 0
        Box(Modifier.weight(1f).height(46.dp).then(if (can) Modifier.clip(CircleShape).clickable { tap(d!!) }.semantics(true) { contentDescription = "${fmt(d!!, "d MMMM")}, ${if (ok) "done" else "not done"}" } else Modifier), Alignment.Center) { if (d != null) Box(Modifier.size(38.dp).background(if (ok) pal.ac else if (part > 0) pal.ac.copy(alpha = .25f) else if (can && d < now) Prio[0].copy(alpha = .13f) else Color.Transparent, CircleShape).then(if (d == now) Modifier.border(2.dp, Gold, CircleShape) else Modifier), Alignment.Center) { if (ok) Ico("check", 18.dp, pal.onAc) else Txt("$n", 15.sp, if (d == now) FontWeight.SemiBold else FontWeight.Normal, if (!inn) pal.line else if (can) pal.ink else pal.mut) } } } } }
