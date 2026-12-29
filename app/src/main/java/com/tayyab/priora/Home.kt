package com.tayyab.priora

import androidx.compose.foundation.background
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
    val all = rememberEvents(now, now); val events = if (MyDay.on("events")) all else emptyList()
    var choose by remember { mutableStateOf(false) }; if (choose) MyDaySheet { choose = false }
    var showDone by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        val hr = LocalTime.now().hour; val n = db.name.trim().split(" ").first()
        Hero("My Day", fmt(now, "EEEE, d MMMM"), pad.calculateTopPadding()) { IcoBtn("search", "Search everything", pal.onWall) { nav.go("find") }; IcoBtn("palette", "Themes", pal.onWall) { nav.go("themes") }; IcoBtn("user", "You and settings", pal.onWall) { nav.go("me") } }
        Txt((if (hr < 5) "Good night" else if (hr < 12) "Good morning" else if (hr < 17) "Good afternoon" else "Good evening") + (if (n.isEmpty()) "" else ", $n") + ". " + (if (today.isEmpty() && late.isEmpty()) (if (done.isEmpty()) "Nothing is planned yet." else "Everything is done.") else listOfNotNull(today.count { it.meets }.takeIf { it > 0 }?.let { plural(it, "event") }, today.count { !it.meets }.takeIf { it > 0 }?.let { plural(it, "task") }, late.size.takeIf { it > 0 }?.let { "$it overdue" }).joinToString(", ") + "."), 15.sp, c = pal.onWall.copy(alpha = .8f), m = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp))
        if (MyDay.on("here")) HereLine(nav)
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
        if (MyDay.on("next")) item("next") { NextCard(nav) }
        if (MyDay.on("twice")) item("twice") { TwiceCard() }
        if (MyDay.on("meets")) item("meets") { MeetCard(nav) }
        if (MyDay.on("morning")) item("morning") { Morning(nav) }
        if (MyDay.on("favs")) item("favs") { FavRow(nav) }
        if (MyDay.on("save")) item("save") { SaveCard(nav) }
        if (MyDay.on("habits")) item("habits") { HabitRow(nav) }
        if (MyDay.on("life")) item("life") { LifeCard(nav) }
        if (LocalTime.now().hour >= 20 && db.evening && MyDay.on("evening") && (today.isNotEmpty() || done.isNotEmpty())) item("eve") { Card { Row(Modifier.fillMaxWidth().clickable { nav.go("review") }.padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("moon", 22.dp, pal.ac); Column(Modifier.weight(1f)) { Txt("Close the day", 16.sp, FontWeight.SemiBold); Txt("See what is done and move the rest", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }
        item("sample") { SampleBar() }
        if (late.isNotEmpty() && MyDay.on("late")) {
            item("lh") { Head("Overdue", late.size, Modifier.animateItem()) { Lnk("Move all to today") { val b = late.associateBy { it.id }; late.forEach { t -> Store.change(t.id) { it.copy(due = key) } }
                Store.toast = Store.Toast("${plural(late.size, "task")} moved to today") { b.forEach { (i, o) -> Store.change(i) { it.copy(due = o.due) } } } } } }
            tasks("l", late, nav)
        }
        item("th") { if (late.isNotEmpty() || events.isNotEmpty()) Head("Today", today.size, Modifier.animateItem()) }
        events.forEachIndexed { i, e -> item("e$i") { Card { EventRow(e, now) } } }
        if (today.isEmpty() && events.isEmpty()) item("te") { Empty(if (done.isEmpty()) "Your day is open" else "All done for today", "Tap Add a task and type it the way you would say it, such as \"Call Ali tomorrow 5pm\".") }
        tasks("t", today, nav, showDate = false)
        if (done.isNotEmpty() && MyDay.on("done")) item("done") { Drop("Done today", "${done.size}", showDone, { showDone = !showDone }, { Ico("circle-check", 21.dp, pal.ac) }) { done.forEach { t -> key(t.id) { Plain(t, nav, showDate = false) } } } }
        item("choose") { Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), Alignment.Center) { Lnk("What My Day shows", Modifier.background(pal.card, RoundedCornerShape(18.dp))) { choose = true } } }
    }
}
}

/** Which parts My Day shows. What is not listed as off is on. */
object MyDay { const val ID = "myday"; val Rows = listOf("next" to ("Next task" to "The countdown"), "meets" to ("Meetings" to "From Sales"), "morning" to ("Your morning" to "Until noon"), "favs" to ("Favourite parts" to "The row of icons"), "habits" to ("Habits" to "To tick for today"), "life" to ("Good line and dates" to "Birthdays of this week"), "events" to ("Phone calendar" to "Events of today"), "late" to ("Overdue" to "Tasks of earlier days"), "done" to ("Done today" to "At the end of the list"), "here" to ("My area" to "The name of the place"), "twice" to ("Duplicates" to "When a task is there twice"), "save" to ("Backup reminder" to "Every 14 days"), "evening" to ("Close the day" to "After 8 PM"))
    fun off() = Store.db.more.items.firstOrNull { it.id == ID }?.l("off").orEmpty(); fun on(k: String) = k !in off(); fun flip(k: String) { val o = off(); Items.save(Item(ID, "myday", mapOf("off" to (if (k in o) o - k else o + k).joinToString("|")))) } }
@Composable fun MyDaySheet(close: () -> Unit) = Sheet("What My Day shows", close) { MyDay.Rows.forEach { (k, x) -> val on = MyDay.on(k); Row(Modifier.fillMaxWidth().clickable { MyDay.flip(k) }.heightIn(min = 58.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(x.first, 16.sp, FontWeight.Medium); Txt(x.second, 14.sp, c = pal.mut) }; Onoff(on) { MyDay.flip(k) } } }; Txt("The tasks of today always stay.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)); Btn("Done", Modifier.fillMaxWidth().padding(20.dp), on = close) }
@Composable fun EventRow(e: Event, d: LocalDate) { val on = Seen.has(e); Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 2.dp, bottom = 2.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Tick(on, Color(0xFF3569F0), (if (on) "Not done, " else "Done, ") + e.t, 24.dp) { Seen.flip(e) }
    Column(Modifier.weight(1f).padding(vertical = 6.dp)) { Txt(e.t, 16.sp, c = if (on) pal.mut else pal.ink, max = 2, lh = 21.sp, strike = on); Txt(listOf(if (e.allDay) "All day" else (if (e.start.toLocalDate() < d) "Since ${fmt(e.start.toLocalDate(), "d MMM")}" else clockText(e.start.toLocalTime()) + " to " + clockText(e.end.toLocalTime())), e.place).filter { it.isNotBlank() }.joinToString(", "), 13.sp, c = pal.mut, max = 1) }; Ico("calendar", 18.dp, pal.mut) } }
