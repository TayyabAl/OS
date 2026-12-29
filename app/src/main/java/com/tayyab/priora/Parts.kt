@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.semantics.stateDescription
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
import androidx.compose.ui.focus.focusRequester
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

/** Everything the app can do, in groups. More shows them all, Home the four the user likes best. */
class Part(val id: String, val name: String, val icon: String, val color: Long, val group: String, val go: String = id)
val Parts = listOf(Part("grocery", "Groceries", "basket", 0xFF4CAF6D, "Every day"), Part("notes", "Notes", "notebook-pen", 0xFFF0B84B, "Every day"), Part("namaz", "Namaz", "moon", 0xFF12A5A0, "Every day"), Part("habits", "Habits", "flame", 0xFFF2503B, "Every day"), Part("counters", "Counters", "hash", 0xFF3569F0, "Every day"), Part("books", "Library", "book-open", 0xFF3569F0, "Every day"), Part("food", "Calories", "utensils", 0xFF22A565, "Every day"), Part("claude", "Claude", "sparkles", 0xFF8E6BFF, "Every day"),
    Part("market", "Marketing", "megaphone", 0xFFE5352B, "Business"), Part("house", "Property", "key-round", 0xFFF08A00, "Business"), Part("loans", "Loans", "hand-coins", 0xFF22A565, "Business"), Part("sales", "Sales", "handshake", 0xFF12A5A0, "Business"), Part("auto", "Auto deals", "car-front", 0xFF3569F0, "Business"), Part("calc", "Calculator", "calculator", 0xFFF08A00, "Business"),
    Part("family", "Family", "users", 0xFFE85BB4, "Household"), Part("bills", "Bills", "receipt", 0xFFF08A00, "Household"), Part("cleaning", "Cleaning", "brush-cleaning", 0xFF12A5A0, "Household"), Part("laundry", "Laundry", "washing-machine", 0xFF3569F0, "Household"), Part("garage", "Car", "car", 0xFF8E6BFF, "Household"), Part("things", "Inventory", "package", 0xFFB07B4F, "Household"), Part("helpers", "Helpers", "hard-hat", 0xFFF0B84B, "Household"), Part("meals", "Meals", "cooking-pot", 0xFFF08A00, "Household"),
    Part("life", "Life", "heart", 0xFFE5486B, "Me"), Part("wardrobe", "Wardrobe", "shirt", 0xFF8E6BFF, "Me"), Part("medical", "Medical", "stethoscope", 0xFFE5352B, "Me"), Part("docs", "Documents", "file-text", 0xFF3569F0, "Me"), Part("private", "Private", "lock", 0xFF6B6B72, "Me"), Part("learn", "Learn", "lightbulb", 0xFFF0B84B, "Me"), Part("studio", "Studio", "mic", 0xFFE85BB4, "Me"),
    Part("ways", "Waypoint", "route", 0xFF3569F0, "Out and about"), Part("markaz", "Markaz", "store", 0xFFF08A00, "Out and about"), Part("trips", "Trips", "plane", 0xFF12A5A0, "Out and about"), Part("memories", "Memories", "images", 0xFFE85BB4, "Out and about"), Part("here", "My area", "map-pin", 0xFFE5352B, "Out and about"), Part("stays", "Stays", "bed", 0xFF8E6BFF, "Out and about"), Part("taste", "Food diary", "coffee", 0xFFB07B4F, "Out and about"))
fun openPart(nav: Nav, p: Part) { if (p.id == "counters") { nav.focusTab = "Counter"; nav.tab("focus") } else nav.go(p.go) }
/** What waits in a part, shown as a small number on it. */
private fun waits(id: String, m: Extra, now: LocalDate): Int = when (id) { "grocery" -> Shop.open().size; "bills" -> m.items.count { it.kind == "bill" && !it.on("paid") }; "cleaning" -> m.items.count { it.kind == "clean" && Items.nextClean(it, now) <= now }; "laundry" -> m.items.count { it.kind == "wash" && !it.on("done") }; "house" -> m.items.filter { it.kind == "lease" }.sumOf { Items.owed(it, now).size }; "medical" -> if (m.medLock) 0 else Health.doses(m.meds, now).count { (t, x) -> Health.key(now, t) !in x.took }; else -> 0 }
@Composable fun Tile3(p: Part, m: Modifier, n: Int = 0, mark: Boolean? = null, on: () -> Unit) = Column(m.clip(RoundedCornerShape(14.dp)).clickable(onClick = on).padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box { Box(Modifier.padding(horizontal = 6.dp, vertical = 2.dp).size(50.dp).background(Color(p.color).copy(alpha = if (mark == false) .06f else .17f), RoundedCornerShape(16.dp)), Alignment.Center) { Ico(p.icon, 25.dp, Color(p.color).copy(alpha = if (mark == false) .4f else 1f)) }
    if (mark == true) Box(Modifier.align(Alignment.TopEnd).size(21.dp).background(pal.ac, CircleShape), Alignment.Center) { Ico("check", 13.dp, pal.onAc) } else if (n > 0) Box(Modifier.align(Alignment.TopEnd).heightIn(min = 20.dp).widthIn(min = 20.dp).background(pal.ac, CircleShape).padding(horizontal = 5.dp), Alignment.Center) { Txt("$n", 12.sp, FontWeight.SemiBold, pal.onAc, lh = 16.sp) } }; Txt(p.name, if (p.name.length > 8) 12.sp else 13.sp, FontWeight.Medium, if (mark == false) pal.mut else pal.ink, Modifier.padding(top = 5.dp), 1) }
@Composable private fun Grid(l: List<Part>, tile: @Composable (Part, Modifier) -> Unit) = l.chunked(4).forEach { r -> Row(Modifier.padding(horizontal = 6.dp)) { r.forEach { tile(it, Modifier.weight(1f)) }; repeat(4 - r.size) { Spacer(Modifier.weight(1f)) } } }

/** A choice of four, each as wide as its word needs. */
@Composable fun Tabs4(l: List<String>, now: String, m: Modifier, set: (String) -> Unit) = Row(m.fillMaxWidth().background(pal.card, RoundedCornerShape(16.dp)).padding(4.dp)) { l.forEach { n -> val on = now == n; Box(Modifier.weight(3.5f + n.length).clip(RoundedCornerShape(12.dp)).background(if (on) pal.ac else Color.Transparent).clickable { set(n) }.heightIn(min = 42.dp), Alignment.Center) { Txt(n, 15.sp, if (on) FontWeight.SemiBold else FontWeight.Medium, if (on) pal.onAc else pal.ink, max = 1) } } }

/** A heading that opens and closes what is under it. */
@Composable fun Drop(title: String, end: String, open: Boolean, flip: () -> Unit, lead: @Composable () -> Unit = {}, body: @Composable ColumnScope.() -> Unit) = Card(Modifier.animateContentSize()) { Row(Modifier.fillMaxWidth().clickable(onClick = flip).semantics { stateDescription = if (open) "Open" else "Closed" }.heightIn(min = 54.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { lead(); Txt(title, 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); if (end.isNotEmpty()) Txt(end, 15.sp, c = pal.mut); Ico(if (open) "chevron-up" else "chevron-down", 20.dp, pal.mut) }; if (open) body() }

/** The four favourites on Home. */
@Composable fun FavRow(nav: Nav) { val m = Store.db.more; val now = LocalDate.now(); var pick by remember { mutableStateOf(false) }; if (pick) PickParts("On Home, up to eight", { it in m.favs }, { pick = false }, "Tap in the order you want them.") { p -> more { x -> x.copy(favs = if (p.id in x.favs) x.favs - p.id else (x.favs + p.id).takeLast(8)) } }; val l = m.favs.mapNotNull { f -> Parts.firstOrNull { it.id == f } }
    Card { if (l.isEmpty()) Lnk("Choose the parts for Home", Modifier.padding(horizontal = 8.dp)) { pick = true } else Row(Modifier.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { l.chunked(4).forEach { r -> Row { r.forEach { p -> Tile3(p, Modifier.weight(1f), waits(p.id, m, now)) { openPart(nav, p) } }; repeat(4 - r.size) { Spacer(Modifier.weight(1f)) } } } }; IcoBtn("pencil", "Choose the parts on Home", pal.mut, Modifier) { pick = true } } } }
@Composable private fun PickParts(title: String, on: (String) -> Boolean, close: () -> Unit, hint: String = "", flip: (Part) -> Unit) = Sheet(title, close) { if (hint.isNotEmpty()) Txt(hint, 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); Parts.groupBy { it.group }.forEach { (g, l) -> Txt(g, 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 8.dp)); Grid(l) { p, mod -> Tile3(p, mod, mark = on(p.id)) { flip(p) } } }; Btn("Done", Modifier.fillMaxWidth().padding(20.dp), on = close) }

@Composable fun MorePage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); val at = rememberScrollState(nav.moreAt); DisposableEffect(Unit) { onDispose { nav.moreAt = at.value } }; var pick by remember { mutableStateOf(false) }; if (pick) PickParts("What do you use?", { it !in m.hidden }, { pick = false }) { p -> more { x -> x.copy(hidden = if (p.id in x.hidden) x.hidden - p.id else x.hidden + p.id, favs = if (p.id in x.hidden) x.favs else x.favs - p.id) } }
    Column(Modifier.fillMaxSize()) { Hero("More", "", pad.calculateTopPadding()) { IcoBtn("search", "Search everything", pal.onWall) { nav.go("find") }; IcoBtn("pencil", "Hide what you don't use", pal.onWall) { pick = true } }; Column(Modifier.weight(1f).verticalScroll(at)) {
        Parts.filter { it.id !in m.hidden }.groupBy { it.group }.forEach { (g, l) -> Card { Txt(g, 14.sp, FontWeight.Medium, pal.mut, Modifier.padding(start = 16.dp, top = 3.dp)); Grid(l) { p, mod -> Tile3(p, mod, waits(p.id, m, now)) { openPart(nav, p) } } } }
        @Composable fun line(icon: String, c: Color, name: String, sub: String, on: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = on).padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(40.dp).background(c.copy(alpha = .16f), RoundedCornerShape(12.dp)), Alignment.Center) { Ico(icon, 20.dp, c) }; Column(Modifier.weight(1f)) { Txt(name, 16.sp, FontWeight.Medium); Txt(sub, 14.sp, c = pal.mut, max = 1) }; Ico("chevron-right", 18.dp, pal.mut) }
        Card { line("circle-help", Color(0xFF12A5A0), "Help and about", "What each part is for, and how to use it") { nav.go("help") }; line("palette", Color(0xFFE85BB4), "Themes and wallpapers", Store.db.theme) { nav.go("themes") }; line("fingerprint", Color(0xFF3569F0), "App lock", if (Lock.on) "On" else "PIN and fingerprint") { nav.go("security") }; line("sun", Color(0xFFF08A00), "Daily review", "Plan the morning, close the evening") { nav.go("review") }; line("chart-column", Color(0xFF8E6BFF), "Monthly report", "Tasks, focus, habits, groceries") { nav.go("report") }; line("circle-check", Color(0xFF22A565), "Completed", "What you have finished") { nav.go("list", "done") }; line("download", Color(0xFFF08A00), "Backup and restore", if (m.saved == 0L) "Not saved yet" else "Saved ${dayIn(dayOf(m.saved))}") { nav.go("backup") }; line("settings", Color(0xFF6B6B72), "Settings", "Goal, reminders, name") { nav.go("me") } }
        Txt("TAYNUM. Prepared by Tayyab Shoukat.", 13.sp, c = pal.onWall.copy(alpha = .8f), m = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)); Spacer(Modifier.height(pad.calculateBottomPadding())) } } }

/** On Home when there is much to lose and no backup for two weeks. */
@Composable fun SaveCard(nav: Nav) { val c = LocalContext.current; val sp = remember { c.getSharedPreferences("home", Context.MODE_PRIVATE) }; var quiet by remember { mutableLongStateOf(sp.getLong("backup", 0)) }; val db = Store.db; val m = db.more; val much = db.todo.count { !it.sample } + db.memos.size + m.items.size + m.clothes.size > 15; val now = System.currentTimeMillis(); if (!much || now < quiet || now - m.saved < 14 * 86_400_000L || Auto.uri(c) != null && !Auto.fail(c)) return
    fun hide(t: Long, s: String) { val o = quiet; quiet = t; sp.edit().putLong("backup", t).apply(); Store.toast = Store.Toast(s) { quiet = o; sp.edit().putLong("backup", o).apply() } }
    Card { Row(Modifier.fillMaxWidth().clickable { nav.go("backup") }.padding(start = 16.dp, end = 4.dp, top = 5.dp, bottom = 5.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("download", 21.dp, Prio[1]); Column(Modifier.weight(1f)) { Txt("Save a backup", 16.sp, FontWeight.SemiBold); Txt(if (m.saved == 0L) "If this phone is lost, everything here is lost" else "The last one is from ${fmt(dayOf(m.saved), "d MMMM")}", 14.sp, c = pal.mut, lh = 18.sp) }
        Menu("ellipsis", "Backup reminder", listOf("Save it now" to { nav.go("backup") }, "Remind me in 7 days" to { hide(now + 7 * 86_400_000L, "You are reminded in 7 days") }, "Hide it" to { hide(Long.MAX_VALUE, "Hidden. It is in More, Backup and restore") }), pal.ink) } } }

// ---- search in everything ----
class Hit(val icon: String, val title: String, val sub: String, val go: String, val id: String = "")
object Find { /** Up to forty things that hold every word. What lies behind a PIN is left out. */
    fun all(db: Db, q: String, lockOn: Boolean): List<Hit> { val w = q.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }; if (w.isEmpty()) return emptyList(); val o = ArrayList<Hit>(); val m = db.more
        fun ok(vararg s: String): Boolean { val t = s.joinToString(" ").lowercase(); return w.all { it in t } }
        if (ok("men care grooming haircut beard salon")) o += Hit("scissors", "Men's care", "grooming and health", "men"); if (ok("buses metro electric bus")) o += Hit("bus", "Buses", "all lines and stops", "buses")
        if (ok("calm meditation breathing sleep mood stretch relax")) o += Hit("smile", "Calm", "breathing, mood and sleep", "calm"); if (ok("parks hiking trail margalla walk")) o += Hit("trees", "Parks and hiking", "parks, trails, your hikes", "parks"); if (ok("stays hotel hostel guest house")) o += Hit("bed", "Stays", "hotels and hostels", "stays"); Calc.Forms.filter { ok(it.name, it.group, "calculator") }.take(5).forEach { o += Hit("calculator", it.name, "calculator", "calcone", it.id) }; if (ok("currency converter dollar exchange rate")) o += Hit("calculator", "Currency", "today's rates", "currency"); if (ok("pivot table excel csv")) o += Hit("columns-3", "Pivot table", "from Excel or CSV", "pivot"); if (ok("periodic table elements chemistry")) o += Hit("flask-conical", "Periodic table", "118 elements", "periodic"); if (ok("equations formulas probability black scholes kelly")) o += Hit("trending-up", "Equations", "step by step", "equations"); if (ok("economy inflation gdp pakistan")) o += Hit("calculator", "Economy", "Pakistan in numbers", "economy"); if (ok("scientific calculator sin cos")) o += Hit("calculator", "Scientific calculator", "sin, log, powers", "sci"); if (ok("day by day 365 days year wazifa tick")) o += Hit("calendar-check", "Day by day", "every day of a wazifa or habit", "year"); if (ok("auto learnings engine battery models")) o += Hit("lightbulb", "Auto learnings", "models, engines, batteries", "autolearn"); if (ok("islamabad sector map")) o += Hit("layout-grid", "Islamabad by sector", "map of the sectors", "sectors")
        if (ok("highways motorway interchange toll")) o += Hit("milestone", "Highways", "motorways and interchanges", "roads"); Roads.all.filter { ok(it.id, it.title) }.take(5).forEach { o += Hit("milestone", it.id, it.title, "road", it.id) }; if (w.joinToString("").length > 3) Roads.all.flatMap { x -> x.gates.filter { g -> ok(g.name, g.serves.joinToString(" ")) }.map { it to x } }.take(4).forEach { (g, x) -> o += Hit("milestone", g.name, "exit of ${x.id}", "road", x.id) }
        val who = m.people.associate { it.id to it.name }; if (ok("help about guide madad")) o += Hit("circle-help", "Help and about", "how everything works", "help"); Parts.filter { ok(it.name) }.forEach { o += Hit(it.icon, it.name, it.group, "part", it.id) }
        db.todo.filter { !it.hist && ok(it.t, it.note, it.place) }.sortedBy { it.done }.take(12).forEach { o += Hit(if (it.done) "circle-check" else "list-checks", it.t, listOfNotNull(if (it.done) "done" else "task", it.on()?.let(::dayName)).joinToString(", "), "task", it.id) }
        db.memos.filter { !it.lock && it.trash == 0L && ok(it.title, Rich.plain(it.body), it.tags.joinToString(" ")) }.take(10).forEach { o += Hit("notebook-pen", it.title.ifBlank { Rich.line(it.body).take(60) }, if (it.day.isEmpty()) "note" else "diary, ${fmt(LocalDate.parse(it.day), "d MMM yyyy")}", "note", it.id) }
        m.items.filter { i -> val k = Kinds2[i.kind]; k != null && !k.secret && !(lockOn && Parts.firstOrNull { it.id == part(i.kind) }?.id in m.locked) && ok(i.v.filterKeys { it !in listOf("ref", "who", "geo") }.values.joinToString(" "), who[i.s("who")].orEmpty(), k.name) }.take(16).forEach { i -> val k = Kinds2[i.kind]!!; o += Hit(k.icon, Items.title(i), listOfNotNull(k.name.lowercase(), who[i.s("who")], i.d("date")?.let { fmt(it, "d MMM yyyy") }).joinToString(", "), k.go, if (k.go == "member") i.s("who") else i.s("ref").ifEmpty { i.id }) }
        Markaz.all(m).filter { ok(it.name, it.note, it.kind) }.take(8).forEach { v -> o += Hit("store", v.name, Markaz.areas(m).firstOrNull { it.id == v.area }?.name.orEmpty(), "area", v.area) }
        Buses.all(m).filter { it.kind != "Pink" }.let { l -> l.filter { ok(it.code, it.title, it.name) || q.any(Char::isDigit) && Buses.plain(q) == Buses.plain(it.code) }.take(5).forEach { o += Hit("bus", it.title, it.name, "line", it.code) }; if (w.joinToString("").length > 3) l.flatMap { b -> b.stops.filter { ok(it) }.map { it to b } }.distinctBy { it.first }.take(5).forEach { (s, b) -> o += Hit("map-pin", s, "stop of ${b.title}", "line", b.code) } }
        m.ways.filter { ok(it.name, it.from, it.to) }.take(6).forEach { o += Hit("route", "${it.from} to ${it.to}", it.name, "way", it.id) }; m.people.filter { ok(it.name) }.forEach { o += Hit("users", it.name, "family", "member", it.id) }; m.clothes.filter { ok(it.name, it.kind) }.take(6).forEach { o += Hit("shirt", it.name, it.kind.lowercase(), "wardrobe") }
        db.trips.filter { t -> ok(t.name, t.plan.joinToString(" ") { it.text }) }.forEach { o += Hit("plane", it.name, "trip", "trip", it.id) }; db.reads.filter { ok(it.title, it.author) }.forEach { o += Hit("book-open", it.title, it.author.ifEmpty { "book" }, "read", it.id) }; db.recs.filter { ok(it.title, it.script) }.take(6).forEach { o += Hit("mic", it.title, "recording", "rec", it.id) }; db.bigs.filter { ok(it.title) }.forEach { o += Hit("calendar-heart", it.title, fmt(LocalDate.parse(it.date), "d MMMM"), "dates") }; db.since.filter { !it.secret && ok(it.title) }.forEach { o += Hit("history", it.title, "last time", "sinceone", it.id) }
        return o.take(60) }
    private fun part(kind: String) = when (kind) { "lease", "fix", "home", "society", "rate", "client", "listing", "deal", "block" -> "house"; "dealer", "order", "product", "goals", "meet" -> "sales"; "loan" -> "loans"; else -> "" } }
@Composable fun FindPage(nav: Nav, pad: PaddingValues) { var q by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }; var hits by remember { mutableStateOf<List<Hit>>(emptyList()) }; val db = Store.db; LaunchedEffect(q, db) { if (q.isNotBlank()) delay(120); hits = withContext(Dispatchers.Default) { Find.all(db, q, Lock.on) } }; val f = remember { androidx.compose.ui.focus.FocusRequester() }; LaunchedEffect(Unit) { if (q.isEmpty()) runCatching { f.requestFocus() } }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Row(Modifier.padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { IcoBtn("arrow-left", "Back") { nav.back() }; Field(q, { q = it }, "Search everything", Modifier.focusRequester(f)) }; Lnk("Search tasks with filters", Modifier.padding(horizontal = 12.dp)) { nav.go("search") }
        LazyColumn(contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) { if (q.isNotBlank() && hits.isEmpty()) item { Empty("Nothing found", "Try fewer letters. What is behind your PIN is not searched.") }
            items(hits.withIndex().toList(), { "${it.index}${it.value.go}${it.value.id}" }) { (_, h) -> Row(Modifier.fillMaxWidth().clickable { if (h.go == "part") Parts.firstOrNull { it.id == h.id }?.let { openPart(nav, it) } else nav.go(h.go, h.id) }.padding(horizontal = 20.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico(h.icon, 21.dp, pal.ac); Column { Txt(h.title, 16.sp, FontWeight.Medium, max = 2); if (h.sub.isNotEmpty()) Txt(h.sub, 14.sp, c = pal.mut, max = 1) } } } } } }
