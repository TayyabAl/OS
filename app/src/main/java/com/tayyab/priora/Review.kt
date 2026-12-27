package com.tayyab.priora

import androidx.compose.foundation.horizontalScroll
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/** In the morning: choose the day. In the evening: close it, and give what is left a new day. */
@Composable fun ReviewPage(nav: Nav, pad: PaddingValues) { val now = LocalDate.now(); val key = now.toString(); val db = Store.db; val eve = remember { LocalTime.now().hour >= 15 }
    val open = db.todo.filter { !it.done && !it.hist && it.parent == null && !it.meets }; val today = open.filter { it.on() == now || it.day == key }; val late = open.filter { it.late() }; val left = (late + today).distinctBy { it.id }.sortedWith(smart)
    val done = db.todo.filter { it.done && it.parent == null && dayOf(it.doneAt) == now }; val next = open.filter { it.on() == now.plusDays(1) }; val ideas = open.filter { it.date == null && it.day != key }.sortedBy { it.p }.take(8)
    fun move(t: Task, d: LocalDate?) { val b = t; Store.change(t.id) { it.copy(due = d?.toString(), time = if (d == null) null else it.time, rep = if (d == null) null else it.rep, day = null) }; Store.toast = Store.Toast(if (d == null) "Kept without a date" else "Moved to ${dayName(d).lowercase()}") { Store.change(b.id) { it.copy(due = b.due, time = b.time, rep = b.rep, day = b.day) } } }
    Column(Modifier.fillMaxSize()) { Hero(if (eve) "Evening review" else "Plan the day", if (eve) "${plural(done.size, "task")} done today, ${left.size} left" else "${plural(today.size, "task")} for today", pad.calculateTopPadding(), { nav.back() })
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
            if (eve) { item { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt(if (done.isEmpty()) "Tomorrow is a new start" else if (left.isEmpty()) "Everything is done" else "Well done", 19.sp, FontWeight.SemiBold); done.take(6).forEach { Txt("✓  ${it.t}", 15.sp, c = pal.mut, m = Modifier.padding(top = 5.dp), max = 1) }; if (done.size > 6) Txt("and ${done.size - 6} more", 14.sp, c = pal.mut, m = Modifier.padding(top = 5.dp)) } } }
                if (left.isNotEmpty()) item { Head("Still open", left.size) { Lnk("All to tomorrow") { val b = left; b.forEach { t -> Store.change(t.id) { it.copy(due = now.plusDays(1).toString(), day = null) } }; Store.toast = Store.Toast("${plural(b.size, "task")} moved to tomorrow") { b.forEach { o -> Store.change(o.id) { it.copy(due = o.due, day = o.day) } } } } } }
                items(left, { it.id }) { t -> Card(Modifier.animateItem()) { Plain(t, nav); Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { Chip("Tomorrow", true) { move(t, now.plusDays(1)) }; Chip("Next week") { move(t, now.plusDays((8 - now.dayOfWeek.value).toLong())) }; Chip("No date") { move(t, null) } } } }
                item { Head("Tomorrow", next.size) }; if (next.isEmpty()) item { Empty("Nothing yet", "What you move to tomorrow shows here.") }; items(next, { "n" + it.id }) { Card(Modifier.animateItem()) { Plain(it, nav) } }
                item { Btn("Write in the diary", Modifier.fillMaxWidth().padding(12.dp)) { nav.notesTab = "Diary"; nav.go("note", Memos.page(now)) } } }
            else { if (late.isNotEmpty()) { item { Head("Overdue", late.size) }; items(late.sortedWith(smart), { it.id }) { t -> Card(Modifier.animateItem()) { Plain(t, nav); Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { Chip("Today", true) { move(t, now) }; Chip("Tomorrow") { move(t, now.plusDays(1)) }; Chip("No date") { move(t, null) } } } } }
                item { Head("Today", today.size) }; if (today.isEmpty()) item { Empty("Nothing chosen yet", "Take a few things from below. Three to five is a good day.") }; items(today.sortedWith(smart), { "t" + it.id }) { Card(Modifier.animateItem()) { Plain(it, nav) } }
                if (ideas.isNotEmpty()) { item { Head("Without a date") }; items(ideas, { "i" + it.id }) { t -> Card(Modifier.animateItem()) { Plain(t, nav) { IcoBtn("plus", "Do ${t.t} today", pal.ac) { Store.change(t.id) { it.copy(day = key) } } } } } }
                item { Btn("Start the day", Modifier.fillMaxWidth().padding(12.dp)) { nav.tab("home") } } } } } }

/** One month in numbers. */
class Report(val m: YearMonth, db: Db) { private val k = m.toString(); val days = (1..m.lengthOfMonth()).map(m::atDay)
    val done = db.todo.filter { it.done && it.parent == null && !it.sample && dayOf(it.doneAt).toString().startsWith(k) }; val focus = db.focused.filterKeys { it.startsWith(k) }.values.sum(); val spent = db.shop.filter { it.done && !it.sample && dayOf(it.doneAt).toString().startsWith(k) }.sumOf { it.price }
    val perDay = done.groupingBy { dayOf(it.doneAt) }.eachCount(); val best = perDay.maxByOrNull { it.value }; val projects = done.groupingBy { t -> db.projects.firstOrNull { it.id == t.proj }?.name ?: "Inbox" }.eachCount().entries.sortedByDescending { it.value }
    private val now = LocalDate.now(); val habits = db.habits.map { h -> val d = days.filter { it <= now && Habits.due(h, it) && it >= dayOf(h.at) }; h.name to if (d.isEmpty()) 0 else d.count { Habits.met(h, it, db) } * 100 / d.size }
    val lines get() = listOf("Tasks finished" to "${done.size}", "Minutes of focus" to "$focus", "Best day" to (best?.let { "${fmt(it.key, "d MMMM")}, ${plural(it.value, "task")}" } ?: "None yet"), "Groceries" to Shop.rs(spent)) }

@Composable fun ReportPage(nav: Nav, pad: PaddingValues) { var m by remember { mutableStateOf(YearMonth.now()) }; val db = Store.db; val r = remember(m, db) { Report(m, db) }; val c = LocalContext.current
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState())) { Top(fmt(m.atDay(1), "MMMM yyyy"), nav) { IcoBtn("chevron-left", "Previous month") { m = m.minusMonths(1) }; if (m < YearMonth.now()) IcoBtn("chevron-right", "Next month") { m = m.plusMonths(1) } }
        r.lines.forEach { (a, b) -> Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Txt(a, 16.sp, c = pal.mut, m = Modifier.weight(1f)); Txt(b, 19.sp, FontWeight.SemiBold) } }
        Head("Each day"); val max = maxOf(1, r.perDay.values.maxOrNull() ?: 1); Row(Modifier.fillMaxWidth().height(110.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(3.dp), Alignment.Bottom) { r.days.forEach { d -> val v = r.perDay[d] ?: 0; Box(Modifier.weight(1f).height((104 * v / max).dp.coerceAtLeast(3.dp)).background(if (v > 0) pal.ac else pal.line, RoundedCornerShape(3.dp))) } }; Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), Arrangement.SpaceBetween) { Txt("1", 12.sp, c = pal.mut); Txt("${r.days.size}", 12.sp, c = pal.mut) }
        @Composable fun bars(title: String, l: List<Triple<String, String, Float>>) { if (l.isNotEmpty()) { Head(title); l.forEach { (a, b, w) -> Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) { Row { Txt(a, 15.sp, m = Modifier.weight(1f), max = 1); Txt(b, 15.sp, FontWeight.SemiBold) }; Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(7.dp).background(pal.line, RoundedCornerShape(4.dp))) { Box(Modifier.fillMaxWidth(w.coerceIn(0f, 1f)).fillMaxHeight().background(pal.ac, RoundedCornerShape(4.dp))) } } } } }
        bars("Projects", r.projects.take(8).map { Triple(it.key, "${it.value}", it.value / r.projects[0].value.toFloat()) }); bars("Habits", r.habits.map { Triple(it.first, "${it.second}%", it.second / 100f) })
        Btn("Share as PDF", Modifier.fillMaxWidth().padding(20.dp)) { runCatching { pdf(c, r) }.onFailure { Store.toast = Store.Toast("The PDF could not be made") } }; Spacer(Modifier.height(pad.calculateBottomPadding())) } }

private fun pdf(c: Context, r: Report) { val d = PdfDocument(); val pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create()); val g = pg.canvas; val f = c.resources.getFont(R.font.geist_regular); val b = c.resources.getFont(R.font.geist_semibold); val p = Paint(Paint.ANTI_ALIAS_FLAG); var y = 74f
    fun t(s: String, x: Float, size: Float, tf: Typeface = f, col: Int = 0xFF141416.toInt(), right: Boolean = false) { p.typeface = tf; p.textSize = size; p.color = col; p.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT; g.drawText(if (p.measureText(s) > 360 && !right) s.take(46) + "…" else s, x, y, p) }
    t(fmt(r.m.atDay(1), "MMMM yyyy"), 48f, 28f, b); y += 22; t("TAYNUM monthly report", 48f, 12f, col = 0xFF6A6A70.toInt()); y += 40; r.lines.forEach { (a, v) -> t(a, 48f, 13f, col = 0xFF6A6A70.toInt()); t(v, 547f, 15f, b, right = true); y += 27 }
    y += 14; t("Each day", 48f, 15f, b); y += 96; val max = maxOf(1, r.perDay.values.maxOrNull() ?: 1); val w = 499f / r.days.size; r.days.forEachIndexed { i, x -> val v = r.perDay[x] ?: 0; p.color = if (v > 0) 0xFF0F6B4F.toInt() else 0xFFE4E4E7.toInt(); g.drawRect(48 + i * w, y - maxOf(2f, 78f * v / max), 48 + (i + 1) * w - 2, y, p) }; y += 38
    fun rows(title: String, l: List<Pair<String, String>>) { if (l.isEmpty()) return; t(title, 48f, 15f, b); y += 24; l.forEach { (a, v) -> if (y < 780) { t(a, 48f, 13f); t(v, 547f, 13f, b, right = true); y += 21 } }; y += 16 }
    rows("Projects", r.projects.take(8).map { it.key to "${it.value}" }); rows("Habits", r.habits.take(10).map { it.first to "${it.second}%" }); d.finishPage(pg)
    val o = File(c.cacheDir, "share").apply { mkdirs() }; val file = File(o, "TAYNUM ${r.m}.pdf"); file.outputStream().use { d.writeTo(it) }; d.close()
    c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share the report")) }

/** Projects that come ready with their tasks. A number says how many days from today, none means no date. */
class Template(val name: String, val icon: String, val color: String, val tasks: List<Triple<String, Int?, Int>>)
val Templates = listOf(
    Template("Job interview", "user", "blue", listOf(Triple("Read about the company", 0, 1), Triple("Match my experience to the job description", 0, 1), Triple("Prepare answers to ten common questions", 1, 2), Triple("Write three questions to ask them", 1, 3), Triple("Print the CV and certificates", 2, 2), Triple("Get clothes ready", 2, 3), Triple("Check the address and leave early", 3, 1), Triple("Send a thank you message", 4, 2))),
    Template("Trip", "map-pin", "teal", listOf(Triple("Fix the dates", 0, 1), Triple("Book tickets", 1, 1), Triple("Book the hotel", 1, 1), Triple("Check ID card or passport", 2, 1), Triple("Plan the budget", 2, 2), Triple("Make a packing list", 4, 3), Triple("Medicines and chargers", 5, 2), Triple("Tell family the plan", 5, 3))),
    Template("Monthly bills", "wallet", "orange", listOf(Triple("Electricity", 5, 1), Triple("Gas", 7, 1), Triple("Internet", 4, 2), Triple("Water", 8, 2), Triple("Rent", 3, 1), Triple("School fees", 6, 1), Triple("Mobile packages", 2, 3))),
    Template("House move", "house", "violet", listOf(Triple("Arrange the transport", 0, 1), Triple("Collect boxes and tape", 1, 2), Triple("Pack room by room", 3, 2), Triple("Label every box", 3, 3), Triple("Move the internet connection", 4, 1), Triple("Clean the old house", 6, 2), Triple("Tell the bank the new address", 7, 2))),
    Template("Event at home", "calendar-days", "magenta", listOf(Triple("Make the guest list", 0, 1), Triple("Send invitations", 1, 1), Triple("Decide the menu", 2, 2), Triple("Order food", 4, 1), Triple("Seating and decoration", 5, 3), Triple("Buy drinks and snacks", 5, 2), Triple("Confirm who is coming", 5, 2))))
fun useTemplate(t: Template): String { val p = Store.addProject(t.name, t.color); val n = LocalDate.now(); val at = System.currentTimeMillis(); t.tasks.forEachIndexed { i, (s, d, pr) -> Store.add(Task(Store.id(), s, p = pr, proj = p, due = d?.let { n.plusDays(it.toLong()).toString() }, at = at, order = i + 1L)) }; return p }
@Composable fun PickTemplate(close: () -> Unit, done: (String) -> Unit) = Sheet("Start from a template", close) { Templates.forEach { t -> Option(t.name, false, t.icon, colorOf(t.color), sub = plural(t.tasks.size, "task") + ", " + t.tasks.take(2).joinToString(", ") { it.first.lowercase() }) { close(); done(useTemplate(t)) } } }
