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
    if (w.isEmpty() && t.place.isEmpty() && t.rep == null && steps.isEmpty() && (p == null || !showProject) && t.labels.isEmpty() && t.files.isEmpty() && t.p == 4) return
    FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), maxLines = 1) {
        @Composable fun f(s: String, icon: String? = null, c: Color = pal.mut, dot: Color? = null) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Ico(icon, 13.dp, c); if (dot != null) Box(Modifier.size(8.dp).background(dot, CircleShape)); if (s.isNotEmpty()) Txt(s, 13.sp, c = c, max = 1) }
        if (t.p < 4 && !t.done) f(prioText(t.p), "flag", Prio[t.p - 1])
        if (w.isNotEmpty()) f(w, c = if (late) (if (pal.dark) Color(0xFFFF7A70) else Prio[0]) else pal.mut)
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
    val card = LocalCard.current; val shape = RoundedCornerShape(if (card) 18.dp else 0.dp)
    SwipeToDismissBox(st, { val r = st.dismissDirection == SwipeToDismissBoxValue.StartToEnd; val e = st.dismissDirection == SwipeToDismissBoxValue.Settled
        Row(Modifier.fillMaxSize().background(if (e) Color.Transparent else if (r) Color(0xFF22A565) else Gold, shape).padding(horizontal = 22.dp), if (r) Arrangement.Start else Arrangement.End, Alignment.CenterVertically) {
            if (!e) { Ico(if (r) "check" else "calendar-clock", 22.dp, if (r) Color.White else Color(0xFF141414)); Txt(if (r) "Done" else "Tomorrow", 15.sp, FontWeight.SemiBold, if (r) Color.White else Color(0xFF141414), Modifier.padding(start = 8.dp)) } }
    }, if (card) m.padding(horizontal = 12.dp, vertical = 5.dp) else m, !t.done, !t.done) { Plain(t, nav, showDate, showProject, if (card) pal.card else pal.bg, shape) }
}

/** A task: tick, name, description, facts, and a star for what matters most. */
@Composable fun Plain(t: Task, nav: Nav, showDate: Boolean = true, showProject: Boolean = true, bg: Color = Color.Transparent, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(0.dp), end: (@Composable () -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().clip(shape).background(bg).combinedClickable(onClick = { nav.go("task", t.id) }).heightIn(min = 72.dp).padding(start = 6.dp, end = 4.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        if (t.meets) Box(Modifier.size(44.dp), Alignment.Center) { val c = taskColor(t).copy(alpha = if (t.done || t.over()) .35f else 1f); Box(Modifier.size(28.dp).background(c, RoundedCornerShape(8.dp)), Alignment.Center) { Ico(Kinds.first { it.first == t.kind }.third, 17.dp, onColor(taskColor(t)), label = t.kind) } }
        else Tick(t.done, Prio[t.p - 1], if (t.done) "Reopen ${t.t}" else "Complete ${t.t}") { if (t.hist) Store.delete(t.id) else if (t.done) Store.reopen(t.id) else Store.complete(t.id) }
        Column(Modifier.weight(1f).heightIn(min = 44.dp).padding(vertical = 10.dp, horizontal = 4.dp), Arrangement.Center) {
            Txt(t.t, 16.sp, c = if (t.done) pal.mut else pal.ink, max = 2, strike = t.done, lh = 21.sp)
            if (t.note.isNotBlank() && t.t.length < 34) Txt(remember(t.note) { Rich.line(t.note) }, 14.sp, c = pal.mut, m = Modifier.padding(top = 1.dp), max = 1)
            Facts(t, showDate, showProject) }
        if (end != null) end() else if (t.parent == null && !t.done) { val on = t.p == 1
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { Store.change(t.id) { it.copy(p = if (on) 4 else 1) } }, Alignment.Center) { Icon(Ic[if (on) "star-on" else "star"], if (on) "Not important: ${t.t}" else "Important: ${t.t}", Modifier.size(21.dp), if (on) Gold else pal.mut) } }
    }

fun LazyListScope.tasks(key: String, l: List<Task>, nav: Nav, showDate: Boolean = true, showProject: Boolean = true) = Series.fold(l).forEach { (t, rest) ->
    item(key + t.id) { Row_(t, nav, showDate, showProject, Modifier.animateItem()) }
    if (rest.isNotEmpty()) { val k = Series.key(t)!!; val on = Series.open[k] == true; item(key + "series" + t.id) { Row(Modifier.animateItem().padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (LocalCard.current) pal.card else pal.soft).clickable { Series.open[k] = !on }.height(50.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico("calendar-days", 19.dp, pal.ac); Txt(if (on) "Hide the other days" else "${plural(rest.size, "more day")} of this", 15.sp, FontWeight.Medium, m = Modifier.weight(1f)); Ico(if (on) "chevron-up" else "chevron-down", 18.dp, pal.mut) } }
        if (on) items(rest, { key + it.id }) { Row_(it, nav, showDate, showProject, Modifier.animateItem()) } } }
/** Tasks written once for every day, such as "Surah Waqiah, 2 baar (Din 2/14)". The next one stands for all. */
object Series { val open = androidx.compose.runtime.mutableStateMapOf<String, Boolean>(); private val rx = Regex("\\((?:din|day)\\s*(\\d+)\\s*/\\s*(\\d+)[^)]*\\)", RegexOption.IGNORE_CASE)
    fun key(t: Task): String? { val m = rx.find(t.t) ?: return null; return t.t.substring(0, m.range.first).replace(Regex("[–—-]?\\s*\\d+\\s*(?:baar|bar|times|x)\\s*$", RegexOption.IGNORE_CASE), "").trim().lowercase() + "/" + m.groupValues[2] + "/" + t.proj }
    fun number(t: Task) = rx.find(t.t)?.groupValues?.get(1)?.toInt() ?: 0
    fun fold(l: List<Task>): List<Pair<Task, List<Task>>> { val g = l.filter { !it.done && key(it) != null }.groupBy { key(it)!! }.filter { it.value.size > 1 }; val seen = HashSet<String>(); return l.mapNotNull { t -> val k = if (t.done) null else key(t); val x = k?.let { g[it] }; if (x == null) t to emptyList() else if (!seen.add(k)) null else x.sortedWith(compareBy({ it.due ?: "9" }, { number(it) })).let { it.first() to it.drop(1) } } } }

/** Yellow bar while the example tasks are there. */
@Composable fun SampleBar() { if (Store.db.tasks.any { it.sample }) Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp).background(pal.card, RoundedCornerShape(12.dp)).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Txt("Sample tasks", 14.sp, c = pal.mut, m = Modifier.weight(1f)); Lnk("Clear them") { Store.clearSamples() } } }
