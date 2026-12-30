@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package com.tayyab.priora

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** One small line of facts under a task: when, repeat, steps, project, labels. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Facts(t: Task, showDate: Boolean, showProject: Boolean) {
    val now = LocalDate.now(); val d = t.on(now); val late = t.late(now); val steps = Store.steps(t.id); val p = Store.project(t.proj)
    val w = listOfNotNull(if (d != null && (showDate || late)) dayName(d) else null, t.clock?.let { clockText(it) + if (t.meets) " to " + clockText(it.plusMinutes(t.dur.toLong())) else "" }).joinToString(", ")
    if (w.isEmpty() && t.place.isEmpty() && t.rep == null && steps.isEmpty() && (p == null || !showProject) && t.labels.isEmpty() && t.files.isEmpty() && t.p == 4 && !t.meets) return
    FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), maxLines = 1) {
        @Composable fun f(s: String, icon: String? = null, c: Color = pal.mut, dot: Color? = null) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Ico(icon, 13.dp, c); if (dot != null) Box(Modifier.size(8.dp).background(dot, CircleShape)); if (s.isNotEmpty()) Txt(s, 13.sp, c = c, max = 1) }
        if (w.isNotEmpty()) f(w, c = if (late) (if (pal.dark) Color(0xFFFF7A70) else Prio[0]) else pal.mut)
        Series.din(t)?.let { f(it, c = pal.ac) }
        if (t.meets) f(" ", Kinds.first { it.first == t.kind }.third, taskColor(t))
        if (t.p < 4 && !t.done) f(prioText(t.p), "flag", Prio[t.p - 1])
        if (t.place.isNotEmpty()) f(t.place, "map-pin")
        if (t.files.isNotEmpty()) f("${t.files.size}", "paperclip")
        if (t.rep != null) f(if (showDate || !late) repText(t.rep) else "", "repeat")
        if (steps.isNotEmpty()) f("${steps.count { it.done }} of ${steps.size}", "list-checks")
        if (showProject && p != null) f(p.name, dot = colorOf(p.color))
        t.labels.forEach { f("@$it") }
    }
}

@Composable fun Row_(t: Task, nav: Nav, showDate: Boolean = true, showProject: Boolean = true, m: Modifier = Modifier) {
    val st = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
        if (v == SwipeToDismissBoxValue.StartToEnd) Store.complete(t.id)
        if (v == SwipeToDismissBoxValue.EndToStart) { val b = t; val d = LocalDate.now().plusDays(1); Store.change(t.id) { it.copy(due = d.toString(), day = null) }; Store.toast = Store.Toast("Moved to tomorrow") { Store.change(b.id) { it.copy(due = b.due, day = b.day) } } }
        false }, positionalThreshold = { it * .35f })
    val flat = LocalCard.current && MyDay.flat; val card = LocalCard.current && !flat; val shape = RoundedCornerShape(if (card) 18.dp else 0.dp)
    SwipeToDismissBox(st, { val r = st.dismissDirection == SwipeToDismissBoxValue.StartToEnd; val e = st.dismissDirection == SwipeToDismissBoxValue.Settled
        Row(Modifier.fillMaxSize().background(if (e) Color.Transparent else if (r) Color(0xFF22A565) else Gold, shape).padding(horizontal = 22.dp), if (r) Arrangement.Start else Arrangement.End, Alignment.CenterVertically) {
            if (!e) { Ico(if (r) "check" else "calendar-clock", 22.dp, if (r) Color.White else Color(0xFF141414)); Txt(if (r) "Done" else "Tomorrow", 15.sp, FontWeight.SemiBold, if (r) Color.White else Color(0xFF141414), Modifier.padding(start = 8.dp)) } }
    }, if (card) m.padding(horizontal = 12.dp, vertical = 5.dp) else m, !t.done, !t.done) { Plain(t, nav, showDate, showProject, if (card || flat) pal.card else pal.bg, shape) }
    if (flat) Box(Modifier.fillMaxWidth().background(pal.card).padding(start = 54.dp).height(1.dp).background(pal.line))
}

/** A task: tick, name, description, facts, and a star for what matters most. */
@Composable fun Plain(t: Task, nav: Nav, showDate: Boolean = true, showProject: Boolean = true, bg: Color = Color.Transparent, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(0.dp), end: (@Composable () -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().clip(shape).background(bg).combinedClickable(onClick = { nav.go("task", t.id) }).heightIn(min = 72.dp).padding(start = 6.dp, end = 4.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Tick(t.done, if (t.meets) taskColor(t) else Prio[t.p - 1], if (t.done) "Reopen ${t.t}" else "Complete ${t.t}") { if (t.hist) Store.delete(t.id) else if (t.done) Store.reopen(t.id) else Store.complete(t.id) }
        Column(Modifier.weight(1f).heightIn(min = 44.dp).padding(vertical = 10.dp, horizontal = 4.dp), Arrangement.Center) {
            Txt(t.t, 16.sp, c = if (t.done) pal.mut else pal.ink, max = 2, strike = t.done, lh = 21.sp)
            if (t.note.isNotBlank() && t.t.length < 34) Txt(remember(t.note) { Rich.line(t.note) }, 14.sp, c = pal.mut, m = Modifier.padding(top = 1.dp), max = 1)
            Facts(t, showDate, showProject) }
        if (end != null) end() else if (t.parent == null && !t.done) { val on = t.p == 1
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { Store.change(t.id) { it.copy(p = if (on) 4 else 1) } }, Alignment.Center) { Icon(Ic[if (on) "star-on" else "star"], if (on) "Not important: ${t.t}" else "Important: ${t.t}", Modifier.size(21.dp), if (on) Gold else pal.mut) } }
    }

fun LazyListScope.tasks(key: String, l: List<Task>, nav: Nav, showDate: Boolean = true, showProject: Boolean = true) = items(l.distinctBy { it.id }, { key + it.id }) { t -> Column(Modifier.animateItem()) { Row_(t, nav, showDate, showProject) } }
/** The rounded top and bottom of a plain list. With cards there is none. */
fun LazyListScope.cap(top: Boolean) { if (MyDay.flat) item("cap$top") { if (LocalCard.current) Box(Modifier.padding(top = if (top) 8.dp else 0.dp, bottom = if (top) 0.dp else 12.dp).fillMaxWidth().height(12.dp).background(pal.card, if (top) RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) else RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))) } }
/** A heading within a plain list, or a card of its own. */
@Composable fun ListHead(s: String, n: Int = 0, c: Color = pal.ac, right: @Composable RowScope.() -> Unit = {}) = if (LocalCard.current && MyDay.flat) Row(Modifier.fillMaxWidth().background(pal.card).heightIn(min = 44.dp).padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(s, 15.sp, FontWeight.SemiBold, c); if (n > 0) Txt("$n", 14.sp, c = pal.mut, m = Modifier.padding(start = 8.dp)); Spacer(Modifier.weight(1f)); right() } else Head(s, n, right = right)
/** Tasks under the day they are for. */
fun LazyListScope.byDay(key: String, l: List<Task>, nav: Nav, showProject: Boolean = true) { l.sortedWith(smart).groupBy { if (it.late()) LocalDate.MIN else it.on() ?: LocalDate.MAX }.toSortedMap().forEach { (d, x) -> item(key + "day$d") { ListHead(if (d == LocalDate.MIN) "Overdue" else if (d == LocalDate.MAX) "No date" else dayName(d) + if (dayName(d).any(Char::isDigit)) "" else ", ${fmt(d, "d MMM")}", x.size, if (d == LocalDate.MIN) Prio[0] else pal.ac) }; tasks(key, x.sortedWith(compareBy({ it.time ?: "99" }, { it.p })), nav, d == LocalDate.MIN, showProject) } }
/** Tasks written once for every day, such as "Surah Waqiah, 2 baar (Din 2/14)". The next one stands for all. */
object Series { private val began = Regex("\\bStart (\\d{1,2}) (Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)", RegexOption.IGNORE_CASE); private val months = "janfebmaraprmayjunjulaugsepoctnovdec"
    /** "Din 4/365" for a daily one that says "Start 27 Dec", when its name has no day of its own. */
    fun din(t: Task): String? { if (t.rep == null || rx.containsMatchIn(t.t)) return null; val m = began.find(t.t) ?: return null; val d = t.date ?: return null; val mo = months.indexOf(m.groupValues[2].lowercase()) / 3 + 1; val at = runCatching { LocalDate.of(d.year, mo, m.groupValues[1].toInt()) }.getOrNull()?.let { if (it > d) it.minusYears(1) else it } ?: return null; val n = java.time.temporal.ChronoUnit.DAYS.between(at, d) + 1; val all = Regex("(\\d+) din\\b", RegexOption.IGNORE_CASE).find(t.note)?.groupValues?.get(1)?.toLongOrNull(); return if (all != null && n > all) null else "Din $n" + (if (all != null) "/$all" else "") }
 val open = androidx.compose.runtime.mutableStateMapOf<String, Boolean>(); private val rx = Regex("\\((?:din|day)\\s*(\\d+)\\s*/\\s*(\\d+)[^)]*\\)", RegexOption.IGNORE_CASE)
    fun key(t: Task): String? { val m = rx.find(t.t) ?: return null; return t.t.substring(0, m.range.first).replace(Regex("[–—-]?\\s*\\d+\\s*(?:baar|bar|times|x)\\s*$", RegexOption.IGNORE_CASE), "").trim().lowercase() + "/" + m.groupValues[2] + "/" + t.proj }
    fun number(t: Task) = rx.find(t.t)?.groupValues?.get(1)?.toInt() ?: 0
    fun fold(l: List<Task>): List<Pair<Task, List<Task>>> { val g = l.filter { !it.done && key(it) != null }.groupBy { key(it)!! }.filter { it.value.size > 1 }; val seen = HashSet<String>(); return l.mapNotNull { t -> val k = if (t.done) null else key(t); val x = k?.let { g[it] }; if (x == null) t to emptyList() else if (!seen.add(k)) null else x.sortedWith(compareBy({ it.due ?: "9" }, { number(it) })).let { it.first() to it.drop(1) } } } }

/** Yellow bar while the example tasks are there. */
@Composable fun SampleBar() { if (Store.db.tasks.any { it.sample }) Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp).background(pal.card, RoundedCornerShape(12.dp)).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Txt("Sample tasks", 14.sp, c = pal.mut, m = Modifier.weight(1f)); Lnk("Clear them") { Store.clearSamples() } } }
