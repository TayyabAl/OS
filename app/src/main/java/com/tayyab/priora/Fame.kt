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

/** What people see of a branch on Google, Facebook, Instagram and TikTok: before, now, and the change. */
object Fame {
    class Way(val key: String, val app: String, val name: String, val link: String)
    val Ways = listOf(Way("gr", "Google", "Rating", "g"), Way("gc", "Google", "Reviews", "g"), Way("fl", "Facebook", "Likes", "f"), Way("ff", "Facebook", "Followers", "f"), Way("if", "Instagram", "Followers", "i"), Way("tf", "TikTok", "Followers", "t"), Way("tl", "TikTok", "Likes", "t"))
    fun line(i: Item, k: String) = i.log.filter { it.t == k }.sortedBy { it.day }
    /** First the value at the beginning of the time, then the latest. Null when nothing was written. */
    fun change(i: Item, k: String, from: LocalDate?): Pair<Entry, Entry>? { val l = line(i, k); if (l.isEmpty()) return null; val a = if (from == null) l.first() else l.lastOrNull { it.day <= from.toString() } ?: l.first(); return a to l.last() }
    fun put(i: Item, day: LocalDate, v: Map<String, Double>) = i.copy(log = (i.log.filterNot { it.day == day.toString() && it.t in v.keys } + v.map { Entry(day.toString(), it.value, it.key) }).sortedBy { it.day })
    fun last(i: Item) = i.log.maxOfOrNull { it.day }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun show(d: Double) = Calc.num(d, 1)
        fun diff(d: Double) = if (Math.abs(d) < .05) "same" else (if (d > 0) "+" else "−") + Calc.num(Math.abs(d), 1)
    /** "12.4K" and "1,250" as they stand on the pages. */
    fun read(s: String): Double? { val m = Regex("^\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kKmM]?)\\s*$").find(s) ?: return null; val n = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null; return Math.round(n * when (m.groupValues[2].lowercase()) { "k" -> 1e3; "m" -> 1e6; else -> 1.0 } * 100) / 100.0 }
    val Spans = linkedMapOf("7 days" to 7L, "30 days" to 30L, "All" to 0L); fun from(s: String, now: LocalDate): LocalDate? = Spans[s]?.takeIf { it > 0 }?.let { now.minusDays(it) }
    fun report(l: List<Item>, from: LocalDate?, now: LocalDate) = "*Reputation, ${if (from == null) "since the beginning" else fmt(from, "d MMM")} to ${fmt(now, "d MMM yyyy")}*" + l.filter { it.log.isNotEmpty() }.joinToString("") { i -> "\n\n*${i.s("name")}*" + Ways.mapNotNull { w -> change(i, w.key, from)?.let { (a, b) -> "\n${w.app} ${w.name.lowercase()}: ${show(a.n)} → ${show(b.n)}" + if (a.day != b.day) " (${diff(b.n - a.n)})" else "" } }.joinToString("") }
    fun open(c: Context, i: Item, w: Way) { val u = i.s(w.link); if (u.isEmpty() && w.link == "g") runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(i.s("name"))))) } else Tunes.open(c, u) }
}

@Composable private fun Delta(d: Double) = Txt(Fame.diff(d), 15.sp, FontWeight.SemiBold, if (Math.abs(d) < .05) pal.mut else if (d > 0) pal.ac else Prio[0])

/** The numbers of a day. Only what is written counts, the rest stays as it was. */
@Composable private fun Numbers(i: Item, close: () -> Unit) { val c = LocalContext.current; var day by remember { mutableStateOf(LocalDate.now()) }; var pick by remember { mutableStateOf(false) }; val v = remember { mutableStateMapOf<String, String>() }
    if (pick) PickDate(day, { pick = false }) { d -> if (d != null) day = if (d > LocalDate.now()) LocalDate.now() else d }
    val good = v.mapNotNull { (k, s) -> Fame.read(s)?.takeIf { k != "gr" || it <= 5 }?.let { k to it } }.toMap(); val bad = v.any { it.value.isNotBlank() && it.key !in good }
    Sheet(i.s("name"), close) { Option(if (day == LocalDate.now()) "Today" else fmt(day, "EEE d MMM yyyy"), false, "calendar", sub = "Know the numbers of an earlier day? Tap to change it") { pick = true }
        Fame.Ways.groupBy { it.app }.forEach { (app, l) -> Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(app, 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); if (app == "Google" || i.s(l[0].link).isNotEmpty()) Lnk("Open the page") { Fame.open(c, i, l[0]) } }
            Row(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp)) { l.forEach { w -> val old = Fame.line(i, w.key).lastOrNull()?.n; Field(v[w.key].orEmpty(), { s -> v[w.key] = s.filter { it.isDigit() || it in ".,kKmM" }.take(12) }, w.name + if (old != null) ", was ${Fame.show(old)}" else "", Modifier.weight(1f), opt = KeyboardOptions(keyboardType = KeyboardType.Text), say = "$app ${w.name}") } } }
        if (bad) Txt("A rating is 5 at most. Numbers look like 1250 or 12.4K.", 14.sp, c = Prio[0], m = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        Btn("Save", Modifier.fillMaxWidth().padding(20.dp), good.isNotEmpty() && !bad) { Items.change(i.id) { Fame.put(it, day, good) }; close(); Store.toast = Store.Toast("Saved") { Items.save(i) } } } }

@Composable fun FamePage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val now = LocalDate.now(); var span by rememberSaveable { mutableStateOf("30 days") }; val from = Fame.from(span, now); val l = Items.of("branch"); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) { n -> if (it.id.isEmpty()) nav.go("branch", n.id) } }; var put by remember { mutableStateOf<String?>(null) }; Items.find(put.orEmpty())?.let { Numbers(it) { put = null } }
    Shell("Reputation", if (l.isEmpty()) "Reviews, likes and followers" else plural(l.size, "branch").replace("branchs", "branches"), nav, pad, { IcoBtn("plus", "Add a branch", pal.onWall) { edit = Items.new("branch") } }, { if (l.isNotEmpty()) Segment(Fame.Spans.keys.toList(), span, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { span = it } }) {
        if (l.isEmpty()) first("How do people see your branch?", "Write the rating, reviews, likes and followers once a week. You see what they were, what they are, and the change.", "Add a branch") { edit = Items.new("branch") }
        items(l, { it.id }) { i -> val rows = Fame.Ways.mapNotNull { w -> Fame.change(i, w.key, from)?.let { w to it } }; val old = Fame.last(i)?.let { ChronoUnit.DAYS.between(it, now) }
            Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(if (i.on("rival")) "competitor" else null, if (old == null) "No numbers yet" else if (old == 0L) "written today" else "written ${plural(old.toInt(), "day")} ago").joinToString(", "), icon = "store", hot = old != null && old >= 14) { nav.go("branch", i.id) }
                rows.forEach { (w, p) -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Txt("${w.app} ${w.name.lowercase()}", 15.sp, c = pal.mut, m = Modifier.weight(1f), max = 1); if (p.first.day != p.second.day) Txt(Fame.show(p.first.n) + " →", 15.sp, c = pal.mut); Txt(Fame.show(p.second.n), 16.sp, FontWeight.SemiBold); if (p.first.day != p.second.day) Box(Modifier.widthIn(min = 52.dp), Alignment.CenterEnd) { Delta(p.second.n - p.first.n) } } }
                Lnk("Write today's numbers", Modifier.padding(horizontal = 8.dp)) { put = i.id } } }
        if (l.any { it.log.isNotEmpty() }) item("send") { Card { Lnk("Send the report", Modifier.padding(horizontal = 8.dp)) { sendCard(c, Fame.report(l, from, now), emptyList()) } } } } }

@Composable fun BranchPage(id: String, nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }; val now = LocalDate.now(); var span by rememberSaveable { mutableStateOf("All") }; val from = Fame.from(span, now); var edit by remember { mutableStateOf(false) }; if (edit) EditItem(i, { edit = false }); var put by remember { mutableStateOf(false) }; if (put) Numbers(i) { put = false }
    val has = Fame.Ways.filter { w -> i.log.any { it.t == w.key } }; var key by rememberSaveable { mutableStateOf("gc") }; val w = has.firstOrNull { it.key == key } ?: has.firstOrNull()
    Shell(i.s("name"), if (i.on("rival")) "Competitor" else "Reputation", nav, pad, { IcoBtn("pencil", "Change the branch and its links", pal.onWall) { edit = true } }, { Segment(Fame.Spans.keys.toList(), span, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { span = it } }) {
        item("go") { Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) { Btn("Write today's numbers", Modifier.fillMaxWidth()) { put = true } } }
        Fame.Ways.groupBy { it.app }.forEach { (app, l) -> val rows = l.mapNotNull { x -> Fame.change(i, x.key, from)?.let { x to it } }; item(app) { Card { Row(Modifier.padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(app, 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); if (app == "Google" || i.s(l[0].link).isNotEmpty()) Lnk("Open") { Fame.open(c, i, l[0]) } else Lnk("Add the link") { edit = true } }
            if (rows.isEmpty()) Txt("Nothing written yet", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); rows.forEach { (x, p) -> val (a, b) = p; Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(x.name, 14.sp, c = pal.mut); Txt(Fame.show(b.n), 24.sp, FontWeight.SemiBold) }; if (a.day != b.day) Column(horizontalAlignment = Alignment.End) { Delta(b.n - a.n); Txt("${Fame.show(a.n)} on ${fmt(LocalDate.parse(a.day), "d MMM")}", 14.sp, c = pal.mut) } } } } } }
        if (w != null) { val l = Fame.line(i, w.key).let { x -> if (from == null) x else x.filter { it.day >= (Fame.change(i, w.key, from)?.first?.day ?: "") } }; item("graph") { Card { Txt("Over time", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) { has.forEach { x -> Chip("${x.app} ${x.name.lowercase()}", x.key == w.key) { key = x.key } } }
            if (l.size < 2) Txt("The graph begins with the second day you write.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) else { val d0 = LocalDate.parse(l.first().day); PlotView(Formula.Plot("Days since ${fmt(d0, "d MMM")}", "${w.app} ${w.name.lowercase()}", listOf("" to l.map { ChronoUnit.DAYS.between(d0, LocalDate.parse(it.day)).toDouble() to it.n }))) } } } }
        val days = i.log.map { it.day }.distinct().sortedDescending(); if (days.isNotEmpty()) { item("dh") { Head("Written on") }; item("days") { Card { days.take(12).forEach { d -> Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) { Txt(fmt(LocalDate.parse(d), "d MMM yyyy"), 15.sp, m = Modifier.weight(1f)); Txt(plural(i.log.count { it.day == d }, "number"), 14.sp, c = pal.mut); IcoBtn("x", "Remove ${fmt(LocalDate.parse(d), "d MMM")}", pal.mut) { val o = i; Items.change(id) { it.copy(log = it.log.filter { e -> e.day != d }) }; Store.toast = Store.Toast("Removed") { Items.save(o) } } } } } } }
        item("send") { Card { Lnk("Send the report", Modifier.padding(horizontal = 8.dp)) { sendCard(c, Fame.report(listOf(i), from, now), emptyList()) } } } } }

/** When a part was last opened, on this phone only. */
object Used { private fun sp(c: Context) = c.getSharedPreferences("used", Context.MODE_PRIVATE)
    fun mark(c: Context, go: String) { val p = Parts.firstOrNull { it.go == Twins.up(go) } ?: return; sp(c).edit().putLong(p.id, System.currentTimeMillis()).apply() }
    fun idle(ids: List<String>, last: (String) -> Long, now: Long): String? = ids.filter { now - last(it) > 30 * 86_400_000L }.minByOrNull(last)
    /** The part that was not opened for the longest time, when that is more than 30 days. Counting begins with the first look. */
    fun ask(c: Context, ids: List<String>): String? { val s = sp(c); val now = System.currentTimeMillis(); val none = ids.filter { !s.contains(it) }; if (none.isNotEmpty()) { val e = s.edit(); none.forEach { e.putLong(it, now) }; e.apply() }; return idle(ids, { s.getLong(it, now) }, now) }
    fun keep(c: Context, id: String) { sp(c).edit().putLong(id, System.currentTimeMillis()).apply() } }
@Composable fun UnusedCard(shown: List<Part>) { val c = LocalContext.current; var n by remember { mutableIntStateOf(0) }; val favs = Store.db.more.favs; val id = remember(shown.size, n) { Used.ask(c, shown.map { it.id }.filter { it !in favs }) }; val p = Parts.firstOrNull { it.id == id } ?: return
    Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico(p.icon, 22.dp, Color(p.color)); Column(Modifier.weight(1f)) { Txt("${p.name}: not opened for 30 days", 16.sp, FontWeight.SemiBold, lh = 21.sp); Txt("Hide the card? What you wrote in it stays.", 14.sp, c = pal.mut) } }
        Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), Arrangement.spacedBy(10.dp)) { Btn2("Keep it", Modifier.weight(1f)) { Used.keep(c, p.id); n++ }; Btn("Hide it", Modifier.weight(1f)) { more { it.copy(hidden = it.hidden + p.id) }; Used.keep(c, p.id); Store.toast = Store.Toast("Hidden. The pencil above brings it back") { more { it.copy(hidden = it.hidden - p.id) } } } } } }
