@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

class Smart(val id: String, val name: String, val icon: String, val color: Color)
val Smarts = listOf(Smart("inbox", "Inbox", "inbox", Color(0xFF3569F0)), Smart("schedule", "Events and appointments", "calendar", Color(0xFFE85BB4)), Smart("upcoming", "Upcoming", "calendar-days", Color(0xFF8E6BFF)), Smart("important", "Important", "flag", Prio[0]), Smart("all", "All tasks", "layers", Color(0xFF12A5A0)), Smart("done", "Completed", "circle-check", Color(0xFF22A565)))

fun smartTasks(id: String): List<Task> { val o = Store.db.todo.filter { !it.done && it.parent == null }; return when (id) {
    "inbox" -> o.filter { it.proj == null }; "upcoming" -> o.filter { it.due != null && !it.over() }; "schedule" -> o.filter { it.meets && !it.over() }; "important" -> o.filter { it.p == 1 }
    "done" -> Store.db.todo.filter { it.done && it.parent == null }.sortedByDescending { it.doneAt }; else -> o } }

@Composable fun Projects(nav: Nav, pad: PaddingValues) {
    val db = Store.db; var new by remember { mutableStateOf(false) }; if (new) EditProject(null, { new = false }) { nav.go("project", it) }
    var entry by remember { mutableStateOf<Item?>(null) }; entry?.let { EditItem(it, { entry = null }) }; fun many(n: Int) = if (n == 1) "1 entry" else "$n entries"
    var tpl by remember { mutableStateOf(false) }; if (tpl) PickTemplate({ tpl = false }) { nav.go("project", it) }
    val left = db.todo.count { !it.done && it.parent == null }; val late = db.todo.count { it.late() && it.parent == null }
    @Composable fun line(icon: String, c: Color, name: String, n: Int, on: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = on).heightIn(min = 52.dp).padding(horizontal = 18.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Ico(icon, 22.dp, c); Txt(name, 16.sp, m = Modifier.weight(1f), max = 1); if (n > 0) Txt("$n", 15.sp, c = pal.mut) }
    Column(Modifier.fillMaxSize()) { Hero("Lists", plural(left, "open task") + if (late > 0) ", $late overdue" else "", pad.calculateTopPadding()) { IcoBtn("search", "Search", pal.onWall) { nav.go("search") }; IcoBtn("plus", "New project", pal.onWall) { new = true } }
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
        item { Card { Smarts.forEach { s -> line(s.icon, s.color, s.name, if (s.id == "done") 0 else smartTasks(s.id).size) { nav.go("list", s.id) } }; line("basket", Color(0xFF4CAF6D), "Groceries", Shop.open().size) { nav.go("grocery") } } }
        item { Head("Projects") }
        item { Card { if (db.projects.isEmpty()) { Empty("No projects yet", "A project holds the tasks for one goal, such as a job search or a house move."); Btn2("New project", Modifier.padding(start = 20.dp, bottom = 12.dp), "plus") { new = true } }
            @Composable fun row(p: Project) { val all = db.tasks.filter { it.kind != "grocery" && it.proj == p.id && it.parent == null && !it.hist }; val d = all.count { it.done }; val left = all.size - d; val late = all.count { it.late() }
            Row(Modifier.fillMaxWidth().clickable { nav.go("project", p.id) }.padding(horizontal = 20.dp, vertical = 11.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(colorOf(p.color), RoundedCornerShape(11.dp)), Alignment.Center) { Txt(p.name.take(1).uppercase(), 18.sp, FontWeight.SemiBold, onColor(colorOf(p.color))) }
                Column(Modifier.weight(1f)) { Txt(p.name, 16.sp, FontWeight.Medium, max = 1); Txt((if (all.isEmpty()) "No tasks yet" else if (left == 0) "All done" else plural(left, "task") + " left") + if (late > 0) ", $late overdue" else "", 13.sp, c = pal.mut)
                    if (all.isNotEmpty()) Box(Modifier.padding(top = 7.dp).fillMaxWidth().height(5.dp).background(pal.line, RoundedCornerShape(3.dp))) { Box(Modifier.fillMaxWidth(d / all.size.toFloat()).fillMaxHeight().background(colorOf(p.color), RoundedCornerShape(3.dp))) } }
            } }
            db.projects.filter { it.id !in db.apart }.forEach { p -> row(p) } } }
val far = db.projects.filter { it.id in db.apart }; val ix = Items.of("index"); item { Head("Index") { IcoBtn("plus", "New index entry") { entry = Items.new("index", "list" to (ix.firstOrNull()?.s("list") ?: "")) } } }
        item { Card { @Composable fun shelf(c: Color, name: String, sub: String, on: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = on).heightIn(min = 62.dp).padding(horizontal = 20.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(40.dp).background(c, RoundedCornerShape(11.dp)), Alignment.Center) { Ico("book-open", 21.dp, onColor(c)) }; Column(Modifier.weight(1f)) { Txt(name, 16.sp, FontWeight.Medium, max = 1); Txt(sub, 13.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) }
            if (ix.isEmpty()) shelf(Color(0xFF12A5A0), "Your index", "Empty. Tap + to add") { nav.go("index") } else ix.groupBy { it.s("list") }.toSortedMap().forEach { (g, x) -> shelf(Color(0xFF12A5A0), g.ifEmpty { "General" }, many(x.size)) { nav.go("index") } }
            far.forEach { p -> shelf(colorOf(p.color), p.name, many(db.tasks.count { it.proj == p.id && it.parent == null && !it.hist })) { nav.go("project", p.id) } } } }
        item { Btn2("Start from a template", Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).background(pal.card, RoundedCornerShape(14.dp)), "copy") { tpl = true } }
        if (db.filters.isNotEmpty()) { item { Head("Filters") }; item { Card { db.filters.forEach { x -> line("search", pal.mut, x.name, 0) { nav.go("filter", x.name) } } } } }
        val labels = db.todo.filter { !it.done }.flatMap { it.labels }.groupingBy { it }.eachCount().toSortedMap()
        if (labels.isNotEmpty()) { item { Head("Tags") }; item { Card { FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { labels.forEach { (l, n) -> Chip("$l  $n", icon = "tag") { nav.go("label", l) } } } } } }
    } }
}

/** Everything that is not a list of tasks. */
@Composable fun Security(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; var set by remember { mutableStateOf("") }; var off by remember { mutableStateOf(false) }; var pick by remember { mutableStateOf(false) }; val m = Store.db.more
    if (off) Sure("Turn off the app PIN?", "Anyone who opens this phone can then read your tasks." + if (Lock.cardOn) " Your locked cards still ask for the card PIN." else "", "Turn off", { off = false }) { Lock.remove() }
    if (pick) PickParts("Which cards ask for the PIN?", { Cards.locked(it, m) }, { pick = false }, "Tap to lock or open a card. Documents and Private always ask.") { Cards.flip(it.id) }
    @Composable fun box(icon: String, title: String, on: Boolean, text: String, body: @Composable ColumnScope.() -> Unit) = Column(Modifier.padding(horizontal = 16.dp, vertical = 7.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(pal.soft).padding(18.dp)) { Row(Modifier, Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Jewel(icon, if (on) Color(0xFF12A56A) else Color(0xFF6B6B72), 46.dp); Column(Modifier.weight(1f)) { Txt(title, 18.sp, FontWeight.SemiBold); Txt(if (on) "On" else "Off", 14.sp, FontWeight.Medium, if (on) pal.ac else pal.mut) } }; Txt(text, 15.sp, c = pal.mut, m = Modifier.padding(top = 10.dp, bottom = 12.dp), lh = 21.sp); body() }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).verticalScroll(rememberScrollState())) { Top(if (set.isEmpty()) "App lock" else "", nav)
        when (set) {
            "app" -> { Spacer(Modifier.height(30.dp)); PinPad("Choose the app PIN", true, { Lock.set(it); set = ""; Store.toast = Store.Toast("The app is locked with your PIN"); true }) }
            "card" -> { Spacer(Modifier.height(30.dp)); PinPad("Choose the card PIN", true, { Lock.newCard(it); set = ""; Store.toast = Store.Toast("The card PIN is set"); true }) }
            "old", "gone" -> { Spacer(Modifier.height(30.dp)); PinPad("Enter the card PIN you have now", false, { if (Lock.checkCard(it)) { if (set == "gone") { Lock.removeCard(); set = ""; Store.toast = Store.Toast("The card PIN is off") } else set = "card"; true } else false }) }
            else -> { box("fingerprint", "App PIN", Lock.on, "Poori app ko lock karta hai. TAYNUM asks when you open it, or come back after half a minute.") {
                    if (Lock.on) { if (Lock.hasFinger(c)) Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Open with fingerprint", 16.sp, m = Modifier.weight(1f)); Onoff(Lock.finger) { Lock.useFinger(it) } }; Row(Modifier, Arrangement.spacedBy(10.dp)) { Btn2("Turn off the lock", Modifier.weight(1.3f), c = Prio[0]) { off = true }; Btn2("Change PIN", Modifier.weight(1f)) { set = "app" } } }
                    else Btn("Set a PIN", Modifier.fillMaxWidth()) { set = "app" } }
                box("lock", "Card PIN", Lock.cardOn, "Sirf chune hue cards ko lock karta hai, jaise Private, Documents ya Loans. " + if (Lock.on && !Lock.cardOn) "Until you set one, these cards open with the app PIN." else "It is separate from the app PIN.") {
                    if (Lock.cardOn) Row(Modifier, Arrangement.spacedBy(10.dp)) { Btn2("Turn off", Modifier.weight(1f), c = Prio[0]) { set = "gone" }; Btn2("Change card PIN", Modifier.weight(1f)) { set = "old" } } else Btn("Set a card PIN", Modifier.fillMaxWidth()) { set = "card" }
                    if (Lock.cards) { val n = Parts.filter { Cards.locked(it.id, m) }; Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { pick = true }.heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Choose the cards", 16.sp, FontWeight.Medium); Txt(n.joinToString(", ") { it.name }, 14.sp, c = pal.mut, max = 2) }; Ico("chevron-right", 18.dp, pal.mut) } } }
                Txt("A forgotten PIN can't be recovered. Then only clearing the app's data opens it again, so keep a backup.", 14.sp, c = pal.mut, m = Modifier.padding(20.dp)) } } } }

@Composable fun Top(title: String, nav: Nav, right: @Composable RowScope.() -> Unit = {}) = Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { val c = if (LocalCard.current) pal.onWall else pal.ink; IcoBtn("arrow-left", "Back", c) { nav.back() }; Txt(title, if (LocalCard.current) 25.sp else 20.sp, FontWeight.SemiBold, c, m = Modifier.weight(1f).padding(start = 4.dp), max = 1); right() }

@Composable fun Menu(icon: String, label: String, items: List<Pair<String, () -> Unit>>, c: Color = if (LocalCard.current) pal.onWall else pal.ink) { var open by remember { mutableStateOf(false) }
    Box { IcoBtn(icon, label, c) { open = true }; DropdownMenu(open, { open = false }, containerColor = pal.sheet) { items.forEach { (s, f) -> DropdownMenuItem({ Text(s, fontSize = 16.sp) }, { open = false; f() }) } } } }

@Composable fun SmartList(id: String, nav: Nav, pad: PaddingValues) {
    val s = Smarts.first { it.id == id }; var sort by remember { mutableStateOf("Smart") }; val l = smartTasks(id)
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
        Top(s.name, nav) { if (id !in listOf("done", "upcoming", "schedule")) Menu("arrow-up-down", "Sort", listOf("Smart", "Priority", "Name", "Newest").map { it to { sort = it } }) }
        LazyColumn(contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
            if (l.isEmpty()) item { Empty(if (id == "inbox") "Inbox is clear" else if (id == "done") "Nothing completed yet" else "Nothing here", when (id) { "inbox" -> "Tasks without a project wait here."; "schedule" -> "Tap + and choose Event or Appointment."; "important" -> "Tasks with priority 1 show up here."; "done" -> "Tasks you finish are kept here."; else -> "Tap + to add a task." }) }
            if (l.isNotEmpty()) cap(true)
            when (id) {
                "upcoming", "schedule" -> l.sortedWith(smart).groupBy { if (it.late()) LocalDate.MIN else it.on() ?: LocalDate.MAX }.forEach { (d, x) -> item("h$d") { ListHead(if (d == LocalDate.MIN) "Overdue" else if (d == LocalDate.MAX) "No date" else dayName(d) + if (dayName(d).any(Char::isDigit)) "" else ", ${fmt(d, "d MMM")}", x.size) }; tasks("u", x, nav, d == LocalDate.MIN) }
                "done" -> l.take(300).groupBy { dayOf(it.doneAt) }.forEach { (d, x) -> item("h$d") { ListHead(dayName(d), x.size) }; tasks("c", x, nav, false) }
                else -> if (id == "all" && sort == "Smart") byDay("s", l, nav) else tasks("s", l.sortedWith(sorter(sort)), nav, showProject = id != "inbox")
            }
            if (l.isNotEmpty()) cap(false)
        }
    }
}

@Composable fun LabelList(l: String, nav: Nav, pad: PaddingValues) = Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Top("@$l", nav); LazyColumn(contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) { cap(true); tasks("l", Store.db.todo.filter { !it.done && l in it.labels }.sortedWith(smart), nav); cap(false) } }

@Composable fun ProjectView(id: String, nav: Nav, pad: PaddingValues) {
    val p = Store.project(id); if (p == null) { LaunchedEffect(id) { nav.back() }; return }
    val db = Store.db; val all = db.tasks.filter { it.kind != "grocery" && it.proj == id && it.parent == null && !it.hist }; val open = all.filter { !it.done }.sortedWith(sorter(p.sort)); val done = all.filter { it.done }.sortedByDescending { it.doneAt }
    val secs = db.sections.filter { it.proj == id }.sortedBy { it.order }; var edit by remember { mutableStateOf(false) }; var sec by remember { mutableStateOf(false) }; var del by remember { mutableStateOf(false) }; var showDone by remember { mutableStateOf(false) }
    if (edit) EditProject(p, { edit = false }); if (sec) AskName("New section", "Section name", { sec = false }) { Store.addSection(id, it) }
    if (del) Sure("Delete ${p.name}?", "Its ${plural(all.size, "task")} will be deleted too" + if (Store.connected) ", also in Todoist." else ".", "Delete", { del = false }) { nav.back(); Store.deleteProject(id) }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
        Top(p.name, nav) {
            IcoBtn(if (p.board) "list" else "columns-3", if (p.board) "Show as list" else "Show as board", pal.onWall) { Store.changeProject(id) { it.copy(board = !it.board) } }
            Menu("ellipsis", "Project options", listOf<Pair<String, () -> Unit>>("New section" to { sec = true }, "Edit name and color" to { edit = true }, (if (id in db.apart) "Show it in My Day and lists" else "Keep separate") to { val on = id !in db.apart; Items.save(Item("apart/$id", "apart", mapOf("on" to if (on) "1" else "0"))); Store.toast = Store.Toast(if (on) "${p.name} now keeps to its own page" else "${p.name} is back in My Day and lists") }, "Copy project" to { val n = Store.copyProject(id); nav.back(); nav.go("project", n); Store.toast = Store.Toast("Copied, with every task open again") }) + listOf("Smart", "Priority", "Name", "Newest", "My order").filter { it != p.sort }.map { s -> "Sort: $s" to { Store.changeProject(id) { it.copy(sort = s) } } } + ("Delete project" to { del = true }))
        }
        if (all.isNotEmpty()) Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) { Txt("${done.size} of ${all.size} done", 14.sp, c = pal.onWall.copy(alpha = .8f)); Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(8.dp).background(pal.card, RoundedCornerShape(4.dp))) { Box(Modifier.fillMaxWidth(done.size / all.size.toFloat()).fillMaxHeight().background(colorOf(p.color), RoundedCornerShape(4.dp))) } }
        if (p.board) LazyRow(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items((listOf<Section?>(null) + secs).filter { it != null || secs.isEmpty() || open.any { t -> t.sec == null } }, { it?.id ?: "none" }) { s -> val l = open.filter { it.sec == s?.id }
                Column(Modifier.width(288.dp)) {
                    Row(Modifier.padding(bottom = 6.dp).background(pal.card, RoundedCornerShape(12.dp)).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(s?.name ?: "No section", 16.sp, FontWeight.SemiBold); Txt("${l.size}", 15.sp, c = pal.mut, m = Modifier.padding(start = 8.dp).weight(1f)); IcoBtn("plus", "Add a task to ${s?.name ?: "this project"}") { nav.add(proj = id, sec = s?.id) } }
                    LazyColumn(contentPadding = PaddingValues(bottom = pad.calculateBottomPadding()), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(l, { it.id }) { t -> Box(Modifier.animateItem().fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, pal.line, RoundedCornerShape(14.dp))) { Plain(t, nav, showProject = false, bg = pal.card) } } } } }
            item { Btn2("New section", icon = "plus") { sec = true } }
        } else LazyColumn(contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
            if (all.isEmpty() && secs.isEmpty()) item { Empty("No tasks yet", "Tap + to add the first task of this project.") }
            if (all.isNotEmpty() || secs.isNotEmpty()) cap(true)
            val loose = open.filter { t -> t.sec == null || secs.none { it.id == t.sec } }; if (p.sort == "Smart" && secs.isEmpty()) byDay("n", loose, nav, false) else tasks("n", loose, nav, showProject = false)
            secs.forEach { s -> val l = open.filter { it.sec == s.id }; item("s" + s.id) { ListHead(s.name, l.size) { IcoBtn("plus", "Add a task to ${s.name}") { nav.add(proj = id, sec = s.id) } } }; tasks(s.id, l, nav, showProject = false) }
            if (done.isNotEmpty()) { item("dh") { ListHead("Completed", done.size, pal.mut) { Lnk(if (showDone) "Hide" else "Show") { showDone = !showDone } } }; if (showDone) tasks("d", done, nav, false, false) }
            if (all.isNotEmpty() || secs.isNotEmpty()) cap(false)
        }
    }
}

@Composable fun Search(nav: Nav, pad: PaddingValues, start: Filter? = null) {
    var q by remember { mutableStateOf(start?.q ?: "") }; var p by remember { mutableStateOf(start?.p?.takeIf { it > 0 }) }; var w by remember { mutableStateOf(start?.w?.ifEmpty { null }) }; var proj by remember { mutableStateOf(start?.proj?.ifEmpty { null }) }; var keep by remember { mutableStateOf(false) }
    if (keep) AskName("Save this filter", "Filter name", { keep = false }, start?.name ?: "") { n -> Store.edit { d -> d.copy(filters = d.filters.filter { it.name != n } + Filter(n, q.trim(), p ?: 0, w ?: "", proj ?: "")) }; Store.toast = Store.Toast("Saved. It is in Projects, under Filters") }
    val f = remember { FocusRequester() }; LaunchedEffect(Unit) { if (start == null) runCatching { f.requestFocus() } }
    val now = LocalDate.now(); val any = q.isNotBlank() || p != null || w != null || proj != null
    val l = if (!any) emptyList() else Store.db.todo.filter { t -> !t.hist && q.trim().lowercase().split(" ").all { x -> x in (t.t + " " + t.note + " " + t.place + " " + t.labels.joinToString(" ") { "@$it" } + " " + (Store.project(t.proj)?.name ?: "inbox")).lowercase() } && (p == null || t.p == p) && (proj == null || t.proj == proj) && when (w) { "Overdue" -> t.late(now); "Events" -> t.meets; "Next 7 days" -> !t.done && t.on(now) != null && t.on(now)!! in now..now.plusDays(6); "No date" -> !t.done && t.due == null; "Done" -> t.done; else -> true } }.sortedWith(compareBy<Task> { it.done }.then(smart))
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
        Row(Modifier.padding(start = 8.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) { IcoBtn("arrow-left", "Back") { nav.back() }; Field(q, { q = it }, "Search tasks", Modifier.focusRequester(f)) }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp)) {
            for (s in listOf("Overdue", "Next 7 days", "Events", "No date", "Done")) Chip(s, w == s) { w = if (w == s) null else s }
            for (n in 1..3) Chip("Priority $n", p == n, "flag", if (p == n) null else Prio[n - 1]) { p = if (p == n) null else n }
            Store.db.projects.forEach { x -> Chip(x.name, proj == x.id) { proj = if (proj == x.id) null else x.id } } }
        LazyColumn(contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) { if (any && l.isEmpty()) item { Empty("No task matches", "Try fewer words, or turn off a filter.") }; if (any && l.isNotEmpty()) item { Row(Modifier.padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) { Txt(plural(l.size, "task"), 14.sp, c = pal.mut, m = Modifier.weight(1f)); if (start != null) Lnk("Delete filter", c = pal.mut) { nav.back(); Store.edit { d -> d.copy(filters = d.filters.filter { it.name != start.name }) } }; Lnk("Save filter") { keep = true } } }; if (l.isNotEmpty()) { cap(true); tasks("q", l, nav); cap(false) } }
    }
}
