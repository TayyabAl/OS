package com.tayyab.priora

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

    Column(Modifier.fillMaxSize()) {
        val hr = LocalTime.now().hour; val n = db.name.trim().split(" ").first()
        Hero("My Day", fmt(now, "EEEE, d MMMM"), pad.calculateTopPadding()) { IcoBtn("search", "Search everything", pal.onWall) { nav.go("find") }; IcoBtn("palette", "Themes", pal.onWall) { nav.go("themes") }; IcoBtn("user", "You and settings", pal.onWall) { nav.go("me") } }
        Txt((if (hr < 5) "Good night" else if (hr < 12) "Good morning" else if (hr < 17) "Good afternoon" else "Good evening") + (if (n.isEmpty()) "" else ", $n") + ". " + (if (today.isEmpty() && late.isEmpty()) (if (done.isEmpty()) "Nothing is planned yet." else "Everything is done.") else listOfNotNull(today.count { it.meets }.takeIf { it > 0 }?.let { plural(it, "event") }, today.count { !it.meets }.takeIf { it > 0 }?.let { plural(it, "task") }, late.size.takeIf { it > 0 }?.let { "$it overdue" }).joinToString(", ") + "."), 15.sp, c = pal.onWall.copy(alpha = .8f), m = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp))
        HereLine(nav)
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
        item("next") { NextCard(nav) }
        item("twice") { TwiceCard() }
        item("morning") { Morning(nav) }
        item("favs") { FavRow(nav) }
        item("save") { SaveCard(nav) }
        item("habits") { HabitRow(nav) }
        item("life") { LifeCard(nav) }
        if (LocalTime.now().hour >= 20 && db.evening && (today.isNotEmpty() || done.isNotEmpty())) item("eve") { Card { Row(Modifier.fillMaxWidth().clickable { nav.go("review") }.padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("moon", 22.dp, pal.ac); Column(Modifier.weight(1f)) { Txt("Close the day", 16.sp, FontWeight.SemiBold); Txt("See what is done and move the rest", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }
        item("sample") { SampleBar() }
        if (late.isNotEmpty()) {
            item("lh") { Head("Overdue", late.size, Modifier.animateItem()) { Lnk("Move all to today") { val b = late.associateBy { it.id }; late.forEach { t -> Store.change(t.id) { it.copy(due = key) } }
                Store.toast = Store.Toast("${plural(late.size, "task")} moved to today") { b.forEach { (i, o) -> Store.change(i) { it.copy(due = o.due) } } } } } }
            tasks("l", late, nav)
        }
        item("th") { if (late.isNotEmpty() || events.isNotEmpty()) Head("Today", today.size, Modifier.animateItem()) }
        events.forEachIndexed { i, e -> item("e$i") { Card { EventRow(e, now) } } }
        if (today.isEmpty() && events.isEmpty()) item("te") { Empty(if (done.isEmpty()) "Your day is open" else "All done for today", if (ideas.isEmpty()) "Tap Add a task and type it the way you would say it, such as \"Call Ali tomorrow 5pm\"." else "Pick something below, or add a task.") }
        tasks("t", today, nav, showDate = false)
        if (done.isNotEmpty()) {
            item("dh") { Head("Done today", done.size) { Lnk(if (showDone) "Hide" else "Show") { showDone = !showDone } } }
            if (showDone) tasks("d", done, nav, showDate = false)
        }
        if (ideas.isNotEmpty() && today.size < 8) {
            item("ih") { Head("You could also do") { Lnk(if (showIdeas) "Hide" else "Show") { showIdeas = !showIdeas } } }
            if (showIdeas) ideas.forEach { t -> item("i" + t.id) { Box(Modifier.animateItem().padding(horizontal = 12.dp, vertical = 3.dp)) { Plain(t, nav, bg = pal.card, shape = RoundedCornerShape(14.dp)) { IcoBtn("plus", "Add ${t.t} to today", pal.ac) { Store.change(t.id) { it.copy(day = key) } } } } } }
        }
    }
}
}

@Composable fun EventRow(e: Event, d: LocalDate) { val on = Seen.has(e); Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 2.dp, bottom = 2.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Tick(on, Color(0xFF3569F0), (if (on) "Not done, " else "Done, ") + e.t, 24.dp) { Seen.flip(e) }
    Column(Modifier.weight(1f).padding(vertical = 6.dp)) { Txt(e.t, 16.sp, c = if (on) pal.mut else pal.ink, max = 2, lh = 21.sp, strike = on); Txt(listOf(if (e.allDay) "All day" else (if (e.start.toLocalDate() < d) "Since ${fmt(e.start.toLocalDate(), "d MMM")}" else clockText(e.start.toLocalTime()) + " to " + clockText(e.end.toLocalTime())), e.place).filter { it.isNotBlank() }.joinToString(", "), 13.sp, c = pal.mut, max = 1) }; Ico("calendar", 18.dp, pal.mut) } }
