@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    val db = Store.db; val now = LocalDate.now(); val key = now.toString(); val view = MyDay.view; val sort = MyDay.sort
    val top = db.todo.filter { !it.hist && (it.parent == null || Store.task(it.parent) == null || it.due != null) }.distinctBy { it.id }
    val open = top.filter { !it.done }
    val late = if (view == "Calendar" || !MyDay.on("late")) emptyList() else open.filter { it.late(now) }.sortedWith(smart)
    // What waits for another place stands aside until the phone is there.
    val else_ = if (Here.keep && Spots.all(db.more).isNotEmpty() && view != "Calendar") open.filter { t -> Spots.of(db.more, t)?.let { it.s("geo").isNotEmpty() && it.id !in Watch.now } == true && !t.late(now) } else emptyList(); var far by remember { mutableStateOf(false) }
    val today = open.filter { it !in else_ || far }.filter { !it.late(now) && (it.on(now) == now || it.day == key) }
    val done = db.todo.filter { it.done && it.parent == null && dayOf(it.doneAt) == now }.sortedByDescending { it.doneAt }
    // The same event can stand in two calendars. It is shown once.
    val events = rememberEvents(now, now).distinctBy { Seen.key(it) }; val pairs = remember(events, db.tasks) { events.associateWith { MyDay.twin(it, db.todo, now) } }
    // What is also a task is one line, the task. Only when the calendar is shown alone does the event stand for both.
    val own = if (view == "Calendar") events else events.filter { pairs[it] == null }; val seen = own.filter { e -> pairs[e]?.let { MyDay.ticked(it, now) } ?: Seen.has(e) }; val left = own - seen.toSet()
    val parts = remember(today, left, view, sort, db.projects) { MyDay.parts(today, left, view, sort, db.projects.associate { it.id to it.name }, now) }; val doneT = if (view == "Calendar") done.filter { it.meets } else done; val doneE = if (view == "Tasks") emptyList() else seen
    var choose by remember { mutableStateOf(false) }; if (choose) MyDaySort { choose = false }

    Column(Modifier.fillMaxSize()) {
        val hr = LocalTime.now().hour; val n = db.name.trim().split(" ").first(); val count = parts.sumOf { it.second.size } + late.size; val did = doneT.size + doneE.size
        Hero("My Day", fmt(now, "EEEE, d MMMM"), pad.calculateTopPadding()) { IcoBtn("search", "Search everything", pal.onWall) { nav.go("find") }; IcoBtn("arrow-up-down", "Sort and choose", pal.onWall) { choose = true }; IcoBtn("user", "You and settings", pal.onWall) { nav.go("me") } }
        Txt((if (hr < 5) "Good night" else if (hr < 12) "Good morning" else if (hr < 17) "Good afternoon" else "Good evening") + (if (n.isEmpty()) "" else ", $n") + ". " + (if (count == 0) (if (did == 0) "Nothing is planned yet." else "Everything is done.") else "$count left" + (if (did > 0) ", $did done." else ".")), 15.sp, c = pal.onWall.copy(alpha = .8f), m = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp))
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
        val showDone = (view == "Completed" || MyDay.on("done")) && (doneT.isNotEmpty() || doneE.isNotEmpty()); val showOpen = view != "Completed"
        if (!(showOpen && (parts.isNotEmpty() || late.isNotEmpty() || else_.isNotEmpty())) && !showDone) item("te") { Empty(if (view == "Completed") "Nothing done yet today" else if (view == "Calendar") "No events today" else "Your day is open", if (view == "Completed") "What you tick today shows up here." else if (view == "Calendar") (if (db.phoneCal) "Only the calendars you ticked are shown. Change them in the settings, Calendars to show." else "Turn on Phone calendar in the settings.") else "Tap Add a task and type it the way you would say it, such as \"Call Ali tomorrow 5pm\".") }
        else { cap(true)
            if (showOpen) { if (late.isNotEmpty()) { item("lh") { ListHead("Overdue", late.size, Prio[0]) { Lnk("Move all to today") { val b = late.associateBy { it.id }; late.forEach { t -> Store.change(t.id) { it.copy(due = key) } }
                Store.toast = Store.Toast("${plural(late.size, "task")} moved to today") { b.forEach { (i, o) -> Store.change(i) { it.copy(due = o.due) } } } } } }; tasks("l", late, nav, showProject = sort != "Project") }
                parts.forEach { (h, l) -> if (h.isNotEmpty() || late.isNotEmpty()) item("h$h") { ListHead(h.ifEmpty { "Today" }, l.size) }; items(l, { it.key }) { x -> Column(Modifier.animateItem()) { if (x.t != null) Row_(x.t, nav, showDate = false, showProject = sort != "Project") else ListEvent(x.e!!, now, pairs[x.e]) } } } }
            else_.filter { it.on(now) == now || it.day == key }.let { l -> if (showOpen && l.isNotEmpty()) item("far") { Row(Modifier.fillMaxWidth().background(pal.card).clickable { far = !far }.heightIn(min = 50.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico("map-pin", 19.dp, pal.mut); Txt("${l.size} for " + l.mapNotNull { Spots.of(db.more, it)?.s("name") }.distinct().joinToString(", "), 15.sp, c = pal.mut, m = Modifier.weight(1f), max = 1); Txt(if (far) "Hide" else "Show", 14.sp, FontWeight.SemiBold, pal.ac) } } }
            if (showDone) { item("dh") { ListHead("Done", doneT.size + doneE.size, pal.mut) }; items(doneE, { "de" + Seen.key(it) }) { ListEvent(it, now, pairs[it]) }; tasks("d", doneT, nav, false, sort != "Project") }
            cap(false) }
    }
}
}

/** One line of My Day: a task of the app or an event of the phone's calendar. */
class DayLine(val key: String, val time: String, val p: Int, val name: String, val t: Task? = null, val e: Event? = null)
/** What My Day shows, how it is sorted, and whether it is a list or cards. */
object MyDay { const val ID = "myday"; private val it0 get() = Store.db.more.items.firstOrNull { it.id == ID }
    val Views = listOf("Both" to "Tasks and calendar", "Tasks" to "Only tasks", "Calendar" to "Only calendar", "Completed" to "Completed"); val Sorts = listOf("Time", "Project", "Priority", "Name"); private val Base = listOf("late", "done")
    val Rows = listOf("late" to ("Overdue" to "Tasks of earlier days"), "done" to ("Ticked today" to "At the end of the list"), "next" to ("Next task" to "The countdown"), "habits" to ("Habits" to "To tick for today"), "meets" to ("Meetings" to "From Sales"), "morning" to ("Your morning" to "Until noon"), "favs" to ("Favourites" to "The row of icons"), "life" to ("Good line and dates" to "Birthdays of this week"), "here" to ("My area" to "The name of the place"), "twice" to ("Duplicates" to "When a task is there twice"), "save" to ("Backup reminder" to "Every 14 days"), "evening" to ("Close the day" to "After 8 PM"))
    val view get() = it0?.s("view")?.ifEmpty { null } ?: "Both"; val sort get() = it0?.s("sort")?.ifEmpty { null } ?: "Time"; val flat get() = it0?.s("look") != "Cards"
    fun set(k: String, v: String) = Items.save((it0 ?: Item(ID, "myday")).put(k, v))
    fun on(k: String) = if (k in Base) k !in it0?.l("off").orEmpty() else k in it0?.l("extra").orEmpty()
        fun flip(k: String) { val f = if (k in Base) "off" else "extra"; val o = it0?.l(f).orEmpty(); set(f, (if (k in o) o - k else o + k).joinToString("|")) }
    private val num = Regex("^[*\\s]*0*(\\d{1,3})[.)]"); private fun words(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    /** The task that says the same as this event: the same minute, and the same number in front ("13. ...") or the same name. */
    fun twin(e: Event, l: List<Task>, now: LocalDate): Task? { if (e.allDay || e.start.toLocalDate() != now) return null; val at = e.start.toLocalTime().toString().take(5); val n = num.find(e.t)?.groupValues?.get(1)
        val s = l.filter { t -> t.parent == null && t.time == at && (n != null && num.find(t.t)?.groupValues?.get(1) == n || words(t.t) == words(e.t)) }
        // Today's, open or done; else a daily one that is already past today because it was ticked elsewhere.
        return s.firstOrNull { !it.done && it.date == now } ?: s.firstOrNull { it.done && it.date == now } ?: s.firstOrNull { !it.done && it.rep != null && (it.date ?: now) > now } }
    fun ticked(t: Task, now: LocalDate) = t.done || (t.date ?: now) > now
    /** The open things of the day under their headings. Sorted by time or name there is one heading, left empty. */
    fun parts(tasks: List<Task>, events: List<Event>, view: String, sort: String, names: Map<String, String>, now: LocalDate): List<Pair<String, List<DayLine>>> { val l = (if (view == "Calendar") tasks.filter { it.meets } else tasks).map { t -> DayLine("t" + t.id, if (t.on(now) == now) t.time ?: "99" else "99", t.p, t.t, t) } + (if (view == "Tasks") emptyList() else events.distinctBy { Seen.key(it) + it.cal }).map { e -> DayLine("e" + Seen.key(e) + e.cal, if (e.allDay || e.start.toLocalDate() < now) "" else e.start.toLocalTime().toString().take(5), 4, e.t, e = e) }
        val s = when (sort) { "Priority" -> l.sortedWith(compareBy({ it.p }, { it.time })); "Name" -> l.sortedBy { it.name.lowercase() }; else -> l.sortedWith(compareBy({ it.time }, { it.p }, { it.t?.order ?: 0L })) }
        return when (sort) { "Project" -> s.groupBy { x -> if (x.e != null) "Calendar" else names[x.t!!.proj.orEmpty()] ?: "Inbox" }.toList().sortedBy { (h, _) -> if (h == "Calendar") "~" else h.lowercase() }; "Priority" -> s.groupBy { prioText(it.p) }.toList(); else -> if (s.isEmpty()) emptyList() else listOf("" to s) } } }
@Composable private fun Picks(title: String, l: List<Pair<String, String>>, now: String, set: (String) -> Unit) { Txt(title, 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 6.dp)); FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { l.forEach { (k, n) -> Chip(n, k == now) { set(k) } } } }
@Composable private fun Choices() { Picks("Show", MyDay.Views, MyDay.view) { MyDay.set("view", it) }; Picks("Sort by", MyDay.Sorts.map { it to it }, MyDay.sort) { MyDay.set("sort", it) } }
@Composable fun MyDaySort(close: () -> Unit) = Sheet("My Day", close) { Choices(); Btn("Done", Modifier.fillMaxWidth().padding(20.dp), on = close) }
@Composable fun MyDaySheet(close: () -> Unit) = Sheet("What My Day shows", close) { Choices(); Picks("Tasks as", listOf("List" to "Simple list", "Cards" to "Cards"), if (MyDay.flat) "List" else "Cards") { MyDay.set("look", it) }; Txt("Also show", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 16.dp)); MyDay.Rows.forEach { (k, x) -> val on = MyDay.on(k); Row(Modifier.fillMaxWidth().clickable { MyDay.flip(k) }.heightIn(min = 58.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(x.first, 16.sp, FontWeight.Medium); Txt(x.second, 14.sp, c = pal.mut) }; Onoff(on) { MyDay.flip(k) } } }; Btn("Done", Modifier.fillMaxWidth().padding(20.dp), on = close) }
@Composable private fun ListEvent(e: Event, d: LocalDate, twin: Task? = null) = if (MyDay.flat) Column(Modifier.background(pal.card)) { EventRow(e, d, twin); Box(Modifier.fillMaxWidth().padding(start = 54.dp).height(1.dp).background(pal.line)) } else Card { EventRow(e, d, twin) }
@Composable fun EventRow(e: Event, d: LocalDate, twin: Task? = null) { val on = twin?.let { MyDay.ticked(it, d) } ?: Seen.has(e); Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 2.dp, bottom = 2.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Tick(on, Color(0xFF3569F0), (if (on) "Not done, " else "Done, ") + e.t, 24.dp) { if (twin == null) Seen.flip(e) else if (!on) Store.complete(twin.id) else if (twin.done && !twin.hist) Store.reopen(twin.id) else Store.toast = Store.Toast("This one is done for today") }
    Column(Modifier.weight(1f).padding(vertical = 6.dp)) { Txt(e.t, 16.sp, c = if (on) pal.mut else pal.ink, max = 2, lh = 21.sp, strike = on); Txt(listOf(if (e.allDay) "All day" else (if (e.start.toLocalDate() < d) "Since ${fmt(e.start.toLocalDate(), "d MMM")}" else clockText(e.start.toLocalTime()) + " to " + clockText(e.end.toLocalTime())), e.place).filter { it.isNotBlank() }.joinToString(", "), 13.sp, c = pal.mut, max = 1) }; Ico("calendar", 18.dp, pal.mut) } }
