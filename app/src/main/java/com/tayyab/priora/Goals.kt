@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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

/** Goals of the year, broken down to the month, the week and today. What is linked counts by itself. */
object Aims {
    val Areas = linkedMapOf("Career" to ("graduation-cap" to 0xFF3569F0), "Sales" to ("handshake" to 0xFF12A5A0), "Money" to ("wallet" to 0xFF22A565), "Health" to ("heart-pulse" to 0xFFE5352B), "Deen" to ("moon" to 0xFF8E6BFF), "Home" to ("house" to 0xFFF08A00), "Learning" to ("lightbulb" to 0xFFF0B84B))
    fun icon(i: Item) = Areas[i.s("area")]?.first ?: "target"
    fun color(i: Item) = Color(Areas[i.s("area")]?.second ?: 0xFF3569F0)
    /** In December one plans the next year. */
    fun year(now: LocalDate) = if (now.monthValue == 12) now.year + 1 else now.year
    fun from(i: Item): LocalDate = i.d("from") ?: LocalDate.of(year(dayOf(i.at)), 1, 1)
    fun by(i: Item): LocalDate = (i.d("by") ?: LocalDate.of(from(i).year, 12, 31)).let { if (it < from(i)) from(i) else it }
    fun steps(i: Item) = i.s("steps").lines().map { it.trim() }.filter { it.isNotEmpty() }
    /** The steps that are done, each with its day. */
    fun ok(i: Item): Map<String, String> = i.l("ok").mapNotNull { x -> val k = x.substringBeforeLast('@', ""); if (k.isEmpty()) null else k to x.substringAfterLast('@') }.toMap()
    fun flip(i: Item, step: String, now: LocalDate): Item { val m = ok(i); val key = step.replace("|", " "); val n = if (key in m) m - key else m + (key to now.toString()); return i.put("ok", n.entries.joinToString("|") { "${it.key}@${it.value}" }) }
    fun way(i: Item) = when { i.s("link").startsWith("p:") -> "Tasks of a project"; i.s("link").isNotEmpty() -> "Days of a wazifa or habit"; i.n("target") > 0 -> "Numbers you add"; steps(i).isNotEmpty() -> "Steps"; else -> "Not measured yet" }

    /** Where a goal stands on [now]. */
    class State(val i: Item, val db: Db, val now: LocalDate) {
        private val link = i.s("link")
        private val plan: Year.Plan? = if (link.startsWith("t:")) db.tasks.firstOrNull { "t:${it.id}" == link }?.let { Year.task(it, db, now) } else if (link.startsWith("h:")) db.habits.firstOrNull { "h:${it.id}" == link }?.let { Year.habit(it, db, now) } else null
        val b = by(i); val a = maxOf(from(i), plan?.start ?: from(i)).let { if (it > b) from(i) else it }; val days = ChronoUnit.DAYS.between(a, b).toInt() + 1
        private val st = steps(i)
        private val tasks = if (link.startsWith("p:")) db.tasks.filter { it.proj == link.drop(2) && it.parent == null && !it.sample } else emptyList()
        /** What was reached up to the end of day [d]. */
        fun upTo(d: LocalDate): Double = when {
            link.startsWith("p:") -> tasks.count { it.done && dayOf(it.doneAt) in a..d }.toDouble()
            link.isNotEmpty() -> (plan?.done?.count { it in a..d } ?: 0).toDouble()
            i.n("target") > 0 || st.isEmpty() -> i.log.filter { it.day <= d.toString() }.sumOf { it.n }
            else -> { val m = ok(i); st.count { s -> m[s.replace("|", " ")]?.let { it <= d.toString() } == true }.toDouble() } }
        val target: Double = when { i.n("target") > 0 -> i.n("target"); link.startsWith("p:") -> tasks.count { !it.hist && (!it.done || dayOf(it.doneAt) >= a) }.toDouble(); link.isNotEmpty() -> minOf(days, plan?.days ?: days).toDouble(); else -> st.size.toDouble() }
        val value = upTo(now); val part = if (target > 0) (value / target).coerceIn(0.0, 1.0).toFloat() else 0f
        val gone = (ChronoUnit.DAYS.between(a, now).toInt() + 1).coerceIn(0, days)
        val want = target * gone / days
        val reached = target > 0 && value >= target
        val late = !reached && target > 0 && now >= a && value < want * .95 - 1e-9 && want - value >= .5
        val say: String get() = when { target <= 0 -> "Give it a number, steps or a link"; reached -> "Reached"; now < a -> "Starts ${dayIn(a)}"; now > b -> "Ended ${dayIn(b)}"; late -> "Behind by ${amount(want - value)}"; else -> "On time" }
        /** Needed and reached since [start], when [left] equal parts remain from there. */
        private fun share(start: LocalDate, left: Double): Pair<Double, Double> { val s = if (start < a) a else start; val old = upTo(s.minusDays(1)); return (target - old).coerceAtLeast(0.0) / left.coerceAtLeast(1.0) to value - old }
        val live = target > 0 && now in a..b
        val month: Pair<Double, Double> get() = share(now.withDayOfMonth(1), ChronoUnit.MONTHS.between(YearMonth.from(now), YearMonth.from(b)) + 1.0)
        val week: Pair<Double, Double> get() { val m = Sales.week(now).let { if (it < a) a else it }; return share(m, Math.ceil((ChronoUnit.DAYS.between(m, b) + 1) / 7.0)) }
        val today: Pair<Double, Double> get() = share(now, ChronoUnit.DAYS.between(now, b) + 1.0)
        fun amount(d: Double) = Calc.num(if (d >= 10) Math.ceil(d - 1e-9) else Math.ceil(d * 10 - 1e-9) / 10, 1) + i.s("unit").let { if (it.isEmpty()) "" else " $it" }
    }
    /** "3" or, when it is less than one, how often one is needed. */
    fun pace(d: Double, day: Boolean = false): String = if (d <= 0) "0" else if (d >= 1) Calc.num(Math.ceil(d - 1e-9), 0) else if (day) Math.round(1 / d).let { if (it <= 7) "1 in $it days" else if (it <= 14) "1 a week" else if (it <= 45) "1 a month" else "Free" } else "1"
    fun all(db: Db) = db.more.items.filter { it.kind == "aim" }
    fun states(db: Db, now: LocalDate) = all(db).map { State(it, db, now) }

    /** The three things that matter most today: those of a goal first, then by priority and date. */
    fun three(db: Db, now: LocalDate): List<Task> { val p = all(db).map { it.s("link") }.filter { it.startsWith("p:") }.map { it.drop(2) }.toSet(); val own = all(db).map { it.s("task") }.toSet()
        return db.todo.filter { t -> !t.done && !t.sample && t.parent == null && !t.meets && !Year.daily(t) && (t.date?.let { it <= now } == true || t.day == now.toString()) }.sortedWith(compareBy({ if (it.proj in p || it.id in own) 0 else 1 }, { it.p }, { it.due ?: "9" }, { it.time ?: "99" })).take(3) }
    /** One message for the whole morning. */
    fun morning(db: Db, now: LocalDate): String { val three = three(db, now); val open = db.todo.filter { !it.done && it.parent == null && !it.sample }
        val meet = open.filter { it.meets && it.on() == now }.sortedBy { it.time ?: "" }; val daily = open.count { Year.daily(it) && it.date?.let { d -> d <= now } == true }; val behind = states(db, now).filter { it.late }
        return (three.mapIndexed { n, t -> "${n + 1}. ${t.t}" } + listOfNotNull(
            if (meet.isEmpty()) null else "Meetings: " + meet.take(3).joinToString(", ") { m -> (m.clock?.let { clockText(it) + " " } ?: "") + m.t } + if (meet.size > 3) " and ${meet.size - 3} more" else "",
            if (daily > 0) "Daily and wazaif: $daily" else null,
            if (behind.isNotEmpty()) "Goals behind: " + behind.take(2).joinToString(", ") { it.i.s("name") } else null)).joinToString("\n") }
    fun weekly(monday: LocalDate) = "weekly/$monday"
}

@Composable private fun AimBar(part: Float, c: Color, want: Float = -1f) = Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(pal.line)) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(part.coerceIn(0f, 1f)).background(c))
    if (want in .01f..(.99f)) Row(Modifier.fillMaxSize()) { Spacer(Modifier.weight(want)); Box(Modifier.width(2.dp).fillMaxHeight().background(pal.ink)); Spacer(Modifier.weight(1f - want)) }
}
@Composable private fun Needs(s: Aims.State) = Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
    listOf(Triple("Month", s.month, false), Triple("Week", s.week, false), Triple("Today", s.today, true)).forEach { (n, p, day) ->
        val done = p.second >= p.first - 1e-9 && p.first > 0
        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (done) pal.ac.copy(alpha = .14f) else pal.soft).padding(horizontal = 11.dp, vertical = 8.dp)) {
            Txt(n, 13.sp, c = pal.mut)
            Txt(if (day && p.first < 1) Aims.pace(p.first, true) else "${Calc.num(p.second, 1)} of ${Aims.pace(p.first)}", 15.sp, FontWeight.SemiBold, if (done) pal.ac else pal.ink, max = 1) } } }

@Composable fun AimsPage(id: String, nav: Nav, pad: PaddingValues) {
    val db = Store.db; val now = LocalDate.now(); val l = remember(db, now) { Aims.states(db, now) }; var edit by remember { mutableStateOf<Item?>(null) }
    edit?.let { EditItem(it, { edit = null }) { n -> if (it.id.isEmpty()) nav.go("aim", n.id) } }
    val y = Aims.year(now); val behind = l.count { it.late }
    fun new(area: String = "") { edit = Items.new("aim", "area" to area, "from" to "$y-01-01", "by" to "$y-12-31") }
    LaunchedEffect(id) { if (id == "new") new() }
    Shell("Goals", if (l.isEmpty()) "Whatever you want, step by step" else if (behind > 0) "$behind of ${l.size} behind" else "${plural(l.size, "goal")}, all on time", nav, pad, { IcoBtn("plus", "New goal", pal.onWall) { nav.go("coach") } }) {
        if (l.isEmpty()) item("none") { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("What do you want to achieve?", 21.sp, FontWeight.SemiBold, lh = 27.sp); Txt("Shaadi, job, ghar, umrah, jo bhi ho. The app makes the plan, gives you one step at a time, and helps when it gets hard.", 16.sp, c = pal.mut, m = Modifier.padding(top = 6.dp, bottom = 14.dp), lh = 22.sp); Btn("Choose a goal", Modifier.fillMaxWidth()) { nav.go("coach") } } } }
        else item("sum") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF17181B)).padding(18.dp)) {
            val day = if (now.year == y) now.dayOfYear else 0; val len = LocalDate.of(y, 1, 1).lengthOfYear()
            Row(verticalAlignment = Alignment.Bottom) { Digits("${(l.map { it.part }.average() * 100).toInt()}%", 40.sp, Gold); Txt(" of all goals", 17.sp, c = Color.White.copy(alpha = .8f), m = Modifier.padding(bottom = 7.dp)) }
            GoldBar(l.map { it.part }.average().toFloat(), 8.dp, Color.White.copy(alpha = .16f), Modifier.padding(top = 8.dp))
            Txt("${l.count { it.reached }} of ${plural(l.size, "goal")} reached. " + if (day == 0) "$y begins ${dayIn(LocalDate.of(y, 1, 1))}" else "${len - day} days left in $y", 15.sp, c = Color.White.copy(alpha = .8f), m = Modifier.padding(top = 10.dp)) } }
        items(l.sortedWith(compareBy({ if (it.reached) 1 else 0 }, { if (it.late) 0 else 1 }, { it.i.at })), { it.i.id }) { s -> val c = Aims.color(s.i)
            Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { nav.go("aim", s.i.id) }.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Jewel(Aims.icon(s.i), c, 44.dp)
                    Column(Modifier.weight(1f)) { Txt(s.i.s("name"), 17.sp, FontWeight.SemiBold, max = 2, lh = 22.sp); Txt(s.say, 14.sp, FontWeight.Medium, if (s.late) Prio[0] else if (s.target <= 0) pal.mut else pal.ac) }
                    if (s.target > 0) Txt("${(s.part * 100).toInt()}%", 19.sp, FontWeight.SemiBold) }
                if (s.target > 0) { Spacer(Modifier.height(12.dp)); AimBar(s.part, c, (s.want / s.target).toFloat()); if (Coach.next(s.i) == null) Txt("${Calc.num(s.value, 1)} of ${s.amount(s.target)}" + if (s.live && !s.reached) ". Today: ${Aims.pace(s.today.first, true)}" else "", 14.sp, c = pal.mut, m = Modifier.padding(top = 6.dp)); Coach.next(s.i)?.let { Spacer(Modifier.height(12.dp)); NextStep(s.i, nav) } } } }
        item("whole") { Card { val w = Master.of(y, db.more.items); val k = Master.count(w); Line2("My year on one page", if (k == 0) "Eight areas of $y, a few words in each" else "${Master.ready(w)} of ${plural(k, "thing")} done in $y", icon = "layout-grid") { nav.go("whole") }; val j = Saving.of(db.more.items); Line2("365-day saving", if (j == null) "A little more each day" else "${money(Saving.saved(j))} so far", icon = "coins") { nav.go("saving") } } }
        if (l.isNotEmpty()) item("week") { Card { Line2("Weekly review", "Five minutes on Sunday: what moved, what is stuck", icon = "calendar-check") { nav.go("week") } } }
        if (l.size > 7) item("many") { Card { Txt("You have ${l.size} goals. Fewer goals are reached more often: which can wait until next year?", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), lh = 21.sp) } }
    }
}

@Composable fun AimPage(id: String, nav: Nav, pad: PaddingValues) {
    val db = Store.db; val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }
    val now = LocalDate.now(); val s = remember(db, now) { Aims.State(i, db, now) }; val c = Aims.color(i)
    var edit by remember { mutableStateOf(false) }; if (edit) EditItem(i, { edit = false })
    var add by remember { mutableStateOf(false) }; var link by remember { mutableStateOf(false) }; var note by remember { mutableStateOf(false) }; var know by remember { mutableStateOf<Item?>(null) }
    know?.let { EditItem(it, { know = null }) }
    if (add) AskName("How much was done?", "Number" + i.s("unit").let { if (it.isEmpty()) "" else ", $it" }, { add = false }) { t -> val n = Calc.list(t).firstOrNull(); if (n == null) Store.toast = Store.Toast("Write a number") else { val old = i; Items.change(id) { it.copy(log = it.log + Entry(now.toString(), n)) }; Store.toast = Store.Toast("${Calc.num(n)} added") { Items.save(old) } } }
    if (link) Sheet("Count by itself from", { link = false }) { Txt("Choose what moves this goal. Ticks there count here.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), lh = 21.sp)
        fun use(x: String) { Items.save(i.put("link", x)); link = false }
        Option("Nothing, I add it myself", i.s("link").isEmpty(), "pencil") { use("") }
        val pl = Year.all(db, now); if (pl.isNotEmpty()) { Txt("Wazaif and habits, one for each day", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 10.dp)); pl.forEach { p -> Option(p.name, i.s("link") == p.key, "flame") { use(p.key) } } }
        val pr = db.projects.filter { !it.sample }; if (pr.isNotEmpty()) { Txt("Projects, one for each finished task", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 10.dp)); pr.forEach { p -> Option(p.name, i.s("link") == "p:${p.id}", "folder", colorOf(p.color)) { use("p:${p.id}") } } }
        Spacer(Modifier.height(16.dp)) }
    val memos = db.memos.filter { !it.lock && it.trash == 0L && it.day.isEmpty() && (it.title.isNotBlank() || it.body.isNotBlank()) }; val mine = i.l("notes")
    if (note) Sheet("Notes for this goal", { note = false }) { if (memos.isEmpty()) Txt("You have no notes yet.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); memos.sortedByDescending { it.at }.take(60).forEach { m -> Option(m.title.ifBlank { Rich.line(m.body).take(60) }, m.id in mine, "notebook-pen") { Items.change(id) { o -> val l = o.l("notes"); o.put("notes", (if (m.id in l) l - m.id else l + m.id).joinToString("|")) } } }; Btn("Done", Modifier.fillMaxWidth().padding(20.dp)) { note = false } }
    Shell(i.s("name"), listOf(i.s("area"), "until ${fmt(s.b, "d MMM yyyy")}").filter { it.isNotEmpty() }.joinToString(", "), nav, pad, { IcoBtn("pencil", "Change the goal", pal.onWall) { edit = true } }) {
        if (s.reached && Coach.on(i)) item("won") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF3CF7A), Color(0xFFB98A2E)))).padding(20.dp)) { Txt("Mubarak!", 26.sp, FontWeight.SemiBold, Color(0xFF1B1507)); Txt("You did it: ${i.s("name")}. Every step is done.", 17.sp, c = Color(0xFF1B1507), m = Modifier.padding(top = 4.dp), lh = 24.sp) } }
        if (Coach.next(i) != null) item("next") { Box(Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) { NextStep(i, nav, true) } }
        item("top") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(if (s.target > 0) "${Calc.num(s.value, 1)} of ${s.amount(s.target)}" else "No measure yet", 22.sp, FontWeight.SemiBold, lh = 28.sp); Txt(s.say, 15.sp, FontWeight.Medium, if (s.late) Prio[0] else pal.ac) }; if (s.target > 0) Dial(s.part, 74.dp, c, n = 30) { Txt("${(s.part * 100).toInt()}%", 16.sp, FontWeight.SemiBold) } }
            if (s.target > 0) { Spacer(Modifier.height(12.dp)); AimBar(s.part, c, (s.want / s.target).toFloat()); if (s.now >= s.a && !s.reached) Txt("The line shows where you should be today.", 13.sp, c = pal.mut, m = Modifier.padding(top = 6.dp)) }
            if (s.live && !s.reached && !Coach.on(i)) Needs(s)
            val self = i.s("link").isEmpty() && (i.n("target") > 0 || Aims.steps(i).isEmpty())
            if (Coach.on(i)) Row(Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 52.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt("Put each next step in My Day", 16.sp, m = Modifier.weight(1f)); Onoff(i.on("coach")) { v -> Items.change(id) { it.put("coach", if (v) "1" else "") } } }
            else Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) { Btn2(if (i.s("link").isEmpty()) "Link it" else "Change link", Modifier.weight(1f), "link") { link = true }; if (self) Btn("Add progress", Modifier.weight(1f)) { if (i.n("target") <= 0) edit = true else add = true } }
            if (!Coach.on(i)) Txt(if (i.s("link").isEmpty()) "Counted: ${Aims.way(i).lowercase()}" else "Counted by itself: ${Aims.way(i).lowercase()}", 14.sp, c = pal.mut, m = Modifier.padding(top = 10.dp)) } } }
        if (i.s("why").isNotEmpty()) item("why") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Why it matters", 14.sp, c = pal.mut); Txt(i.s("why"), 17.sp, m = Modifier.padding(top = 3.dp), lh = 24.sp) } } }
        val st = Aims.steps(i); if (st.isNotEmpty()) { item("sh") { Head("Steps", st.size) }; item("st") { Card { val ok = Aims.ok(i); st.forEach { x -> val on = x.replace("|", " ") in ok; Row(Modifier.fillMaxWidth().clickable { if (on) Items.change(id) { Aims.flip(it, x, now) } else Coach.done(i, x) }.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Box(Modifier.size(26.dp).background(if (on) pal.ac else pal.soft, CircleShape), Alignment.Center) { if (on) Ico("check", 16.dp, pal.onAc) }; Txt(x, 16.sp, c = if (on) pal.mut else pal.ink, strike = on, m = Modifier.weight(1f), lh = 22.sp); if (!on) Txt(fmt(Coach.due(i, x), "d MMM"), 13.sp, c = if (Coach.due(i, x) < now) Prio[0] else pal.mut) } } } } }
        if (s.target > 0 && now >= s.a) item("mon") { val ms = generateSequence(YearMonth.from(s.a)) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(s.b) }.take(24).toList(); val v = ms.map { m -> if (m > YearMonth.from(now)) 0.0 else s.upTo(minOf(m.atEndOfMonth(), now)) - s.upTo(m.atDay(1).minusDays(1)) }; val top = maxOf(v.maxOrNull() ?: 0.0, s.target / ms.size, 1.0)
            Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Month by month", 17.sp, FontWeight.SemiBold); Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(5.dp), Alignment.Bottom) { ms.forEachIndexed { n, m -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.fillMaxWidth().height((80 * v[n] / top).toFloat().dp.coerceAtLeast(4.dp)).background(if (v[n] > 0) c else pal.line, RoundedCornerShape(4.dp))); Txt(fmt(m.atDay(1), "MMM").take(if (ms.size > 6) 1 else 3), 12.sp, if (m == YearMonth.from(now)) FontWeight.SemiBold else FontWeight.Normal, pal.mut, Modifier.padding(top = 4.dp), 1) } } } } } }
        val ks = Items.of("know").filter { it.s("aim") == id }
        item("kh") { Head("Knowledge for it", (ks.size + mine.size).takeIf { it > 0 }) { IcoBtn("plus", "Add knowledge") { know = Items.new("know", "aim" to id, "topic" to i.s("area")) } } }
        item("kn") { Card { mine.mapNotNull { m -> memos.firstOrNull { it.id == m } }.forEach { m -> Line2(m.title.ifBlank { Rich.line(m.body).take(60) }, "Note", icon = "notebook-pen") { nav.go("note", m.id) } }; ks.forEach { k -> Line2(k.s("title"), k.s("text").take(80), icon = "layers") { know = k } }; Lnk("Choose from your notes", Modifier.padding(horizontal = 8.dp)) { note = true } } }
        if (i.log.isNotEmpty() && i.s("link").isEmpty()) { item("lh") { Head("What you added") }; item("log") { Card { i.log.withIndex().toList().takeLast(12).reversed().forEach { (n, e) -> Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp).heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) { Txt(runCatching { dayName(LocalDate.parse(e.day)) }.getOrDefault(e.day), 15.sp, c = pal.mut, m = Modifier.weight(1f)); Txt(Calc.num(e.n), 16.sp, FontWeight.SemiBold); IcoBtn("x", "Remove this", pal.mut) { val old = i; Items.change(id) { o -> o.copy(log = o.log.filterIndexed { k, _ -> k != n }) }; Store.toast = Store.Toast("Removed") { Items.save(old) } } } } } } }
    }
}

/** Five minutes a week: what moved, what is stuck, the next three. */
@Composable fun WeekPage(nav: Nav, pad: PaddingValues) {
    val db = Store.db; val now = LocalDate.now(); var mon by remember { mutableStateOf(Sales.week(now)) }; val sun = mon.plusDays(6); val id = Aims.weekly(mon); val r = Items.find(id) ?: Item(id, "weekly", mapOf("date" to mon.toString()), at = System.currentTimeMillis())
    val end = minOf(sun, now); val states = remember(db, mon) { Aims.all(db).map { Aims.State(it, db, end) } }; val c = LocalContext.current
    val done = db.tasks.count { it.done && it.parent == null && !it.sample && !it.meets && dayOf(it.doneAt) in mon..sun }; val mins = (0L..6L).sumOf { db.focused[mon.plusDays(it).toString()] ?: 0 }; val held = Sales.held(db.more.items, mon, sun).size
    fun put(k: String, v: String) = Items.save(r.put(k, v))
    Shell("Weekly review", "${fmt(mon, "d MMM")} to ${fmt(sun, "d MMM")}", nav, pad, { IcoBtn("chevron-left", "Week before", pal.onWall) { mon = mon.minusDays(7) }; if (mon < Sales.week(now)) IcoBtn("chevron-right", "Next week", pal.onWall) { mon = mon.plusDays(7) } }) {
        item("n") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { listOf("$done" to "tasks", "$mins" to "focus minutes", "$held" to "meetings").forEach { (a, b) -> Column(Modifier.weight(1f)) { Digits(a, 28.sp, pal.ink); Txt(b, 14.sp, c = pal.mut) } } } } }
        if (states.isNotEmpty()) item("g") { Card { Txt("Goals this week", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); states.forEach { s -> val got = s.value - s.upTo(mon.minusDays(1)); Row(Modifier.fillMaxWidth().clickable { nav.go("aim", s.i.id) }.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 5.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico(Aims.icon(s.i), 20.dp, Aims.color(s.i)); Column(Modifier.weight(1f)) { Txt(s.i.s("name"), 16.sp, max = 1); Txt(s.say, 13.sp, c = if (s.late) Prio[0] else pal.mut) }; Txt((if (got > 0) "+" else "") + Calc.num(got, 1), 17.sp, FontWeight.SemiBold, if (got > 0) pal.ac else pal.mut) } } } }
        listOf(Triple("good", "What went well?", "One or two lines"), Triple("stuck", "What got stuck, and why?", "The honest reason"), Triple("next", "The three things of next week", "One a line")).forEach { (k, t, h) -> item("$k$mon") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt(t, 17.sp, FontWeight.SemiBold); var v by remember(mon) { mutableStateOf(r.s(k)) }; Field(v, { v = it; put(k, it) }, h, Modifier.padding(top = 8.dp).heightIn(min = 72.dp, max = 200.dp), one = false, say = t)
            if (k == "next") { val l = v.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(3); val made = r.s("made"); if (l.isNotEmpty()) Lnk(if (made == l.joinToString("\n")) "They are in your tasks" else "Put them in Monday's tasks", Modifier.offset(x = (-8).dp)) { if (made != l.joinToString("\n")) { val was = made.lines(); l.filter { it !in was }.forEachIndexed { n, x -> Store.add(Task(Store.id(), x, p = 1, due = mon.plusDays(7).toString(), at = System.currentTimeMillis(), order = n + 1L)) }; Items.save((Items.find(id) ?: r).put("made", l.joinToString("\n"))); Store.toast = Store.Toast("Added for Monday") } } } } } } }
        item("send") { Card { Lnk("Send the review", Modifier.padding(horizontal = 8.dp)) { sendCard(c, "*Week ${fmt(mon, "d MMM")} to ${fmt(sun, "d MMM yyyy")}*\n$done tasks, $mins focus minutes, $held meetings\n" + states.joinToString("\n") { "• ${it.i.s("name")}: ${it.say}" } + listOf("good" to "Went well", "stuck" to "Stuck", "next" to "Next week").filter { r.s(it.first).isNotEmpty() }.joinToString("") { "\n\n*${it.second}*\n${r.s(it.first)}" }, emptyList()) } } }
    }
}
