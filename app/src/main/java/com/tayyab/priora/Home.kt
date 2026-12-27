package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

@Composable fun Home(nav: Nav, pad: PaddingValues) {
    val db = Store.db; val now = LocalDate.now(); val key = now.toString()
    val top = db.todo.filter { !it.hist && (it.parent == null || Store.task(it.parent) == null || it.due != null) }
    val open = top.filter { !it.done }
    val late = open.filter { it.late(now) }.sortedWith(smart)
    val today = open.filter { it.on(now) == now || (it.day == key && (it.date == null || it.date!! > now)) }.sortedWith(compareBy<Task>({ it.time.takeIf { _ -> it.on(now) == now } ?: "99" }, { it.p }, { it.order }))
    val done = db.todo.filter { it.done && it.parent == null && dayOf(it.doneAt) == now }.sortedByDescending { it.doneAt }
    val events = rememberEvents(now, now)
    val ideas = open.filter { !it.meets && it.day != key && (it.date == null || it.date!! > now) && it.parent == null }.sortedWith(compareBy<Task> { it.p }.then(smart)).take(4)
    var showDone by remember { mutableStateOf(false) }; var showIdeas by remember { mutableStateOf(true) }

    // While the scene is on top the clock is white on it; once it scrolls away a strip of page colour keeps the clock readable.
    val list = rememberLazyListState(); val past by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }; LaunchedEffect(past) { nav.past = past }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), list, PaddingValues(bottom = pad.calculateBottomPadding())) {
        item("head") { Column(Modifier.fillMaxWidth().scene(LocalTheme.current).padding(top = pad.calculateTopPadding())) {
            val c = Color.White
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt(fmt(now, "EEEE, d MMMM"), 15.sp, c = c.copy(alpha = .85f), m = Modifier.weight(1f)); IcoBtn("search", "Search", c) { nav.go("search") }; IcoBtn("palette", "Themes", c) { nav.go("themes") }; IcoBtn("user", "You and settings", c) { nav.go("me") } }
            val h = LocalTime.now().hour; val n = db.name.trim().split(" ").first()
            Txt((if (h < 5) "Good night" else if (h < 12) "Good morning" else if (h < 17) "Good afternoon" else "Good evening") + if (n.isEmpty()) "" else ", $n", 30.sp, FontWeight.SemiBold, c, Modifier.padding(horizontal = 20.dp), lh = 35.sp)
            Txt(if (today.isEmpty() && late.isEmpty()) (if (done.isEmpty()) "Nothing is planned for today" else "Everything for today is done") else listOfNotNull(today.count { it.meets }.takeIf { it > 0 }?.let { plural(it, "event") }, today.count { !it.meets }.takeIf { it > 0 }?.let { plural(it, "task") + " today" }, late.size.takeIf { it > 0 }?.let { "$it overdue" }, done.size.takeIf { it > 0 }?.let { "$it done" }).joinToString(", "), 16.sp, c = c.copy(alpha = .85f), m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            WeekBlocks(now) { nav.day = it; nav.calMode = "Day"; nav.tab("calendar") }
            Lip()
        } }
        item("sample") { SampleBar() }
        if (late.isNotEmpty()) {
            item("lh") { Head("Overdue", late.size, Modifier.animateItem()) { Lnk("Move all to today") { val b = late.associateBy { it.id }; late.forEach { t -> Store.change(t.id) { it.copy(due = key) } }
                Store.toast = Store.Toast("${plural(late.size, "task")} moved to today") { b.forEach { (i, o) -> Store.change(i) { it.copy(due = o.due) } } } } } }
            tasks("l", late, nav)
        }
        item("th") { Head("Today", today.size, Modifier.animateItem()) }
        events.forEachIndexed { i, e -> item("e$i") { EventRow(e, now) } }
        if (today.isEmpty() && events.isEmpty()) item("te") { Empty(if (done.isEmpty()) "Your day is open" else "All done for today", if (ideas.isEmpty()) "Tap + and type a task the way you would say it, such as \"Call Ali tomorrow 5pm\"." else "Pick something below, or tap + to add a task.") }
        tasks("t", today, nav, showDate = false)
        if (done.isNotEmpty()) {
            item("dh") { Head("Done today", done.size) { Lnk(if (showDone) "Hide" else "Show") { showDone = !showDone } } }
            if (showDone) tasks("d", done, nav, showDate = false)
        }
        if (ideas.isNotEmpty() && today.size < 8) {
            item("ih") { Head("You could also do") { Lnk(if (showIdeas) "Hide" else "Show") { showIdeas = !showIdeas } } }
            if (showIdeas) ideas.forEach { t -> item("i" + t.id) { Row(Modifier.animateItem(), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { Plain(t, nav) }; IcoBtn("plus", "Add ${t.t} to today", m = Modifier.padding(end = 8.dp)) { Store.change(t.id) { it.copy(day = key) } } } } }
        }
    }
    if (past) Box(Modifier.fillMaxWidth().height(pad.calculateTopPadding()).background(pal.bg)) }
}

/** The coming seven days as towers of light, one block for each task. The most important ones are solid. */
@Composable fun WeekBlocks(now: LocalDate, open: (LocalDate) -> Unit) {
    val all = Store.db.todo.filter { !it.hist && it.parent == null && it.due != null }; val w = Color.White
    val days = remember(all, now) { (0L..6L).map { i -> val d = now.plusDays(i); d to all.filter { t -> if (t.done) dayOf(t.doneAt) == d && d == now else d in Parse.dates(t, d, d) }.sortedBy { it.p } } }
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 18.dp), Arrangement.spacedBy(6.dp)) {
        days.forEach { (d, l) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { open(d) }.semantics(true) { contentDescription = "${dayName(d)}, ${plural(l.size, "task")}" }, horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.fillMaxWidth().height(104.dp).padding(horizontal = 3.dp), Arrangement.spacedBy(3.dp, Alignment.Bottom)) {
                    if (l.isEmpty()) Box(Modifier.fillMaxWidth().height(3.dp).background(w.copy(alpha = .3f), RoundedCornerShape(2.dp)))
                    l.take(6).reversed().forEach { Box(Modifier.fillMaxWidth().height(if (it.p == 1) 20.dp else 12.dp).background(w.copy(alpha = if (it.done) .16f else listOf(.96f, .72f, .52f, .36f)[it.p - 1]), RoundedCornerShape(4.dp))) }
                }
                Txt(fmt(d, "EEE"), 13.sp, c = w.copy(alpha = .85f), m = Modifier.padding(top = 9.dp), max = 1)
                Box(Modifier.padding(top = 2.dp).size(32.dp).background(if (d == now) w else Color.Transparent, CircleShape), Alignment.Center) { Txt("${d.dayOfMonth}", 15.sp, FontWeight.SemiBold, if (d == now) Color(0xFF141416) else w) }
            }
        }
    }
}

@Composable fun EventRow(e: Event, d: LocalDate) = Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Box(Modifier.width(20.dp), Alignment.Center) { Ico("calendar", 19.dp, pal.mut) }
    Column(Modifier.weight(1f)) { Txt(e.t, 16.sp, max = 2, lh = 21.sp); Txt(listOf(if (e.allDay) "All day" else (if (e.start.toLocalDate() < d) "Since ${fmt(e.start.toLocalDate(), "d MMM")}" else clockText(e.start.toLocalTime()) + " to " + clockText(e.end.toLocalTime())), e.place).filter { it.isNotBlank() }.joinToString(", "), 13.sp, c = pal.mut, max = 1) }
}
