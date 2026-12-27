@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package com.tayyab.priora

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
    if (w.isEmpty() && t.place.isEmpty() && t.rep == null && steps.isEmpty() && (p == null || !showProject) && t.labels.isEmpty() && t.note.isBlank()) return
    FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp)) {
        @Composable fun f(s: String, icon: String? = null, c: Color = pal.mut, dot: Color? = null) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (icon != null) Ico(icon, 13.dp, c); if (dot != null) Box(Modifier.size(8.dp).background(dot, CircleShape)); if (s.isNotEmpty()) Txt(s, 13.sp, c = c, max = 1) }
        if (w.isNotEmpty()) f(w, c = if (late) (if (pal.dark) Color(0xFFFF7A70) else Prio[0]) else pal.mut)
        if (t.place.isNotEmpty()) f(t.place, "map-pin")
        if (t.rep != null) f(if (showDate || !late) repText(t.rep) else "", "repeat")
        if (steps.isNotEmpty()) f("${steps.count { it.done }} of ${steps.size}", "list-checks")
        if (t.note.isNotBlank()) f("Note", "notebook-pen")
        if (showProject && p != null) f(p.name, dot = colorOf(p.color))
        t.labels.forEach { f("@$it") }
    }
}

@Composable fun Row_(t: Task, nav: Nav, showDate: Boolean = true, showProject: Boolean = true, m: Modifier = Modifier) {
    val st = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
        if (v == SwipeToDismissBoxValue.StartToEnd) Store.complete(t.id)
        if (v == SwipeToDismissBoxValue.EndToStart) { val b = t; val d = LocalDate.now().plusDays(1); Store.change(t.id) { it.copy(due = d.toString(), day = null) }; Store.toast = Store.Toast("Moved to tomorrow") { Store.change(b.id) { it.copy(due = b.due, day = b.day) } } }
        false }, positionalThreshold = { it * .35f })
    SwipeToDismissBox(st, { val r = st.dismissDirection == SwipeToDismissBoxValue.StartToEnd; val e = st.dismissDirection == SwipeToDismissBoxValue.Settled
        Row(Modifier.fillMaxSize().background(if (e) pal.bg else if (r) Color(0xFF22A565) else Color(0xFFF5C518)).padding(horizontal = 22.dp), if (r) Arrangement.Start else Arrangement.End, Alignment.CenterVertically) {
            if (!e) { Ico(if (r) "check" else "calendar-clock", 22.dp, if (r) Color.White else Color(0xFF141414)); Txt(if (r) "Done" else "Tomorrow", 15.sp, FontWeight.SemiBold, if (r) Color.White else Color(0xFF141414), Modifier.padding(start = 8.dp)) } }
    }, m, !t.done, !t.done) { Plain(t, nav, showDate, showProject) }
}

@Composable fun Plain(t: Task, nav: Nav, showDate: Boolean = true, showProject: Boolean = true, bg: Color = pal.bg) =
    Row(Modifier.fillMaxWidth().background(bg).combinedClickable(onClick = { nav.go("task", t.id) }).padding(start = 8.dp, end = 20.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.Top) {
        if (t.meets) Box(Modifier.size(44.dp), Alignment.Center) { val c = taskColor(t).copy(alpha = if (t.done || t.over()) .35f else 1f); Box(Modifier.size(28.dp).background(c, RoundedCornerShape(8.dp)), Alignment.Center) { Ico(Kinds.first { it.first == t.kind }.third, 17.dp, onColor(taskColor(t)), label = t.kind) } }
        else Tick(t.done, Prio[t.p - 1], if (t.done) "Reopen ${t.t}" else "Complete ${t.t}") { if (t.hist) Store.delete(t.id) else if (t.done) Store.reopen(t.id) else Store.complete(t.id) }
        Column(Modifier.weight(1f).heightIn(min = 44.dp).padding(vertical = 10.dp, horizontal = 4.dp), Arrangement.Center) {
            Txt(t.t, 16.sp, c = if (t.done) pal.mut else pal.ink, max = 3, strike = t.done, lh = 21.sp); Facts(t, showDate, showProject) }
        if (t.meets && t.p < 4) Ico("flag", 16.dp, Prio[t.p - 1], Modifier.padding(top = 16.dp), "Priority ${t.p}")
    }

fun LazyListScope.tasks(key: String, l: List<Task>, nav: Nav, showDate: Boolean = true, showProject: Boolean = true) =
    items(l, { key + it.id }) { Row_(it, nav, showDate, showProject, Modifier.animateItem()) }

/** Yellow bar while the example tasks are there. */
@Composable fun SampleBar() { if (Store.db.tasks.any { it.sample }) Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp).background(pal.soft, RoundedCornerShape(12.dp)).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
    Txt("Sample tasks", 14.sp, c = pal.mut, m = Modifier.weight(1f)); Lnk("Clear them") { Store.clearSamples() } } }
