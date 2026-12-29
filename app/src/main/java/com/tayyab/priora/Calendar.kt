@file:OptIn(ExperimentalFoundationApi::class)
package com.tayyab.priora

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

fun dayOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

@Composable fun rememberEvents(from: LocalDate, to: LocalDate): List<Event> {
    val c = LocalContext.current; val on = Store.db.phoneCal; val pick = Store.db.cals; var l by remember(on) { mutableStateOf(emptyList<Event>()) }
    LaunchedEffect(from, to, on, pick, resumes) { l = withContext(Dispatchers.IO) { PhoneCalendar.read(c, from, to) } }
    return l
}
/** Counts how often the app came back to the front, so the phone calendar is read again. */
var resumes by mutableIntStateOf(0)

private fun monday(d: LocalDate) = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
fun tasksOn(d: LocalDate, l: List<Task>) = l.filter { it.due != null && !it.hist && d in Parse.dates(it, d, d) }.sortedWith(compareBy({ it.done }, { it.time ?: "" }, { it.p }))

@Composable fun Calendar(nav: Nav, pad: PaddingValues) {
    val now = LocalDate.now(); val day = nav.day; val mode = nav.calMode; val scope = rememberCoroutineScope()
    var cals by remember { mutableStateOf(false) }; if (cals) PickCals { cals = false }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) { Store.edit { it.copy(phoneCal = true) }; cals = true } else Store.toast = Store.Toast("Calendar access is off. You can allow it in the phone's settings") }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(if (mode == "Day") fmt(day, "EEEE, d MMM") else fmt(day, if (day.year == now.year) "MMMM" else "MMMM yyyy"), 26.sp, FontWeight.SemiBold, m = Modifier.weight(1f), max = 1)
            if (Store.db.phoneCal) IcoBtn("users", "Choose calendars") { cals = true }
            if (day != now) Lnk("Today") { nav.day = now }
            val step = { n: Long -> nav.day = when (mode) { "Month", "List" -> day.plusMonths(n); "Week" -> day.plusWeeks(n); else -> day.plusDays(n) } }
            IcoBtn("chevron-left", "Previous ${mode.lowercase()}") { step(-1) }; IcoBtn("chevron-right", "Next ${mode.lowercase()}") { step(1) }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().background(pal.soft, RoundedCornerShape(12.dp)).padding(3.dp)) {
            for (m in listOf("List", "Month", "Week", "Day")) Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(if (m == mode) pal.ac else Color.Transparent).clickable { nav.calMode = m }, Alignment.Center) { Txt(m, 14.sp, FontWeight.Medium, if (m == mode) pal.onAc else pal.ink) } }
        if (mode == "List") Days(nav, pad) else if (mode == "Month") {
            val base = remember { YearMonth.of(2020, 1) }; val at = ChronoUnit.MONTHS.between(base, YearMonth.from(day)).toInt()
            val pager = rememberPagerState(at) { 600 }
            LaunchedEffect(at) { if (pager.currentPage != at) pager.animateScrollToPage(at) }
            LaunchedEffect(pager.settledPage) { val m = base.plusMonths(pager.settledPage.toLong()); if (m != YearMonth.from(nav.day)) nav.day = if (m == YearMonth.from(now)) now else m.atDay(minOf(nav.day.dayOfMonth, m.lengthOfMonth())) }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                HorizontalPager(pager, beyondViewportPageCount = 1, verticalAlignment = Alignment.Top) { Month(base.plusMonths(it.toLong()), nav) }
                Rule(Modifier.padding(top = 8.dp)); Agenda(day, nav); if (!Store.db.phoneCal) PhoneCalOffer { ask.launch(Manifest.permission.READ_CALENDAR) }
                Spacer(Modifier.height(pad.calculateBottomPadding()))
            }
        } else Grid(if (mode == "Day") listOf(day) else monday(day).let { m -> (0L..6L).map { m.plusDays(it) } }, nav, pad)
    }
}

/** Every day with a large number and what it holds. Days without anything stay faint. */
@Composable private fun Days(nav: Nav, pad: PaddingValues) { val now = LocalDate.now(); val from = remember(nav.day) { minOf(nav.day, now).minusDays(14) }; val n = 150; val db = Store.db
    val per = remember(db.tasks, from) { val o = HashMap<LocalDate, MutableList<Task>>(); db.todo.filter { it.due != null && !it.hist && it.parent == null }.forEach { t -> Parse.dates(t, from, from.plusDays(n - 1L)).forEach { o.getOrPut(it) { ArrayList() } += t } }; o.values.forEach { l -> l.sortWith(compareBy({ it.time ?: "" }, { it.p })) }; o }
    val ev = rememberEvents(from, from.plusDays(n - 1L)); val st = androidx.compose.foundation.lazy.rememberLazyListState(ChronoUnit.DAYS.between(from, nav.day).toInt())
    LaunchedEffect(nav.day) { st.scrollToItem(ChronoUnit.DAYS.between(from, nav.day).toInt()) }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), st, PaddingValues(bottom = pad.calculateBottomPadding())) { items(n, { from.plusDays(it.toLong()).toEpochDay() }) { i -> val d = from.plusDays(i.toLong()); val l = per[d].orEmpty(); val e = ev.filter { it.on(d) }; val any = l.isNotEmpty() || e.isNotEmpty(); val c = if (d == now) pal.ac else if (any) pal.ink else pal.mut.copy(alpha = .45f)
        Column(Modifier.fillMaxWidth().clickable { nav.add(due = d) }.padding(start = 12.dp, end = 20.dp, top = if (any) 22.dp else 12.dp, bottom = if (any) 14.dp else 4.dp)) {
            Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) { Digits("${d.dayOfMonth}", 46.sp, c, w = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); Column(horizontalAlignment = Alignment.End) { Txt(if (d == now) "Today" else fmt(d, "EEEE"), 16.sp, FontWeight.SemiBold, if (any || d == now) pal.ink else c); Txt(fmt(d, "MMMM"), 15.sp, c = if (any || d == now) pal.mut else c) } }
            @Composable fun line(tag: String, s: String, tc: Color, done: Boolean, tick: () -> Unit, click: (() -> Unit)?) = Row(Modifier.fillMaxWidth().then(if (click != null) Modifier.clickable(onClick = click) else Modifier).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) { Tick(done, tc, (if (done) "Not done, " else "Done, ") + s, 22.dp, tick); Txt(tag, 14.sp, FontWeight.SemiBold, if (done) pal.mut else tc, Modifier.widthIn(min = 80.dp).padding(start = 2.dp, end = 10.dp), 1); Txt(s, 16.sp, c = if (done) pal.mut else pal.ink, m = Modifier.weight(1f), max = 2, strike = done) }
            e.forEach { line(if (it.allDay) "All day" else clockText(it.start.toLocalTime()), it.t, Color(0xFF3569F0), Seen.has(it), { Seen.flip(it) }, null) }
            l.forEach { t -> val dn = t.done; line(t.clock?.let(::clockText) ?: if (dn) "Done" else if (t.meets) "Event" else "To do", t.t, if (t.late(now)) Prio[0] else pal.ac, dn, { if (dn) Store.reopen(t.id) else Store.complete(t.id) }) { nav.go("task", t.id) } } } } } }

@Composable private fun PhoneCalOffer(on: () -> Unit) = Row(Modifier.fillMaxWidth().padding(20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) { Txt("Show the phone's calendar here", 15.sp, FontWeight.Medium); Txt("Google and other calendars, next to your tasks", 13.sp, c = pal.mut) }; Btn2("Turn on", on = on) }

@Composable private fun Month(m: YearMonth, nav: Nav) {
    val now = LocalDate.now(); val first = monday(m.atDay(1)); val weeks = (ChronoUnit.DAYS.between(first, m.atEndOfMonth()) / 7 + 1).toInt()
    val db = Store.db; val events = rememberEvents(first, first.plusDays(weeks * 7L - 1))
    val per = remember(db.todo, m) { val o = HashMap<LocalDate, MutableList<Task>>(); db.todo.filter { it.due != null && !it.hist }.forEach { t -> Parse.dates(t, first, first.plusDays(weeks * 7L - 1)).forEach { o.getOrPut(it) { ArrayList() } += t } }; o.values.forEach { l -> l.sortWith(compareBy({ it.done }, { it.p })) }; o }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row { "Mon Tue Wed Thu Fri Sat Sun".split(" ").forEach { Box(Modifier.weight(1f).padding(vertical = 6.dp), Alignment.Center) { Txt(it, 13.sp, c = pal.mut) } } }
        for (w in 0 until weeks) Row { for (i in 0..6) {
            val d = first.plusDays(w * 7L + i); val sel = d == nav.day; val inM = YearMonth.from(d) == m; val l = per[d].orEmpty(); val ev = events.filter { it.on(d) }
            Column(Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) pal.soft else pal.bg).clickable { nav.day = d }.padding(horizontal = 4.dp, vertical = 4.dp).semantics(true) { contentDescription = "${fmt(d, "d MMMM")}, ${plural(l.size, "task")}" }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(28.dp).background(if (d == now) pal.ac else Color.Transparent, CircleShape), Alignment.Center) { Txt("${d.dayOfMonth}", 15.sp, if (sel || d == now) FontWeight.SemiBold else FontWeight.Normal, if (d == now) pal.onAc else if (inM) pal.ink else pal.mut.copy(alpha = .55f)) }
                Column(Modifier.padding(top = 3.dp).fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
                    ev.take(1).forEach { Box(Modifier.fillMaxWidth().height(5.dp).background(Color(it.color).copy(alpha = .45f), RoundedCornerShape(3.dp))) }
                    l.take(4 - minOf(ev.size, 1)).forEach { Box(Modifier.fillMaxWidth().height(5.dp).background(taskColor(it).copy(alpha = if (it.done || !inM) .3f else 1f), RoundedCornerShape(3.dp))) } }
            } } }
    }
}

@Composable private fun Agenda(d: LocalDate, nav: Nav) {
    val l = tasksOn(d, Store.db.todo); val ev = rememberEvents(d, d)
    Head(dayName(d), l.size) { Lnk("Add") { nav.add(due = d) } }
    ev.forEach { EventRow(it, d) }; l.forEach { key(it.id) { Row_(it, nav, showDate = false) } }
    if (l.isEmpty() && ev.isEmpty()) Txt("Nothing on this day.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
}

private class Block(val from: Int, val to: Int, val task: Task?, val event: Event?) { var lane = 0; var lanes = 1 }

/** Hours down the side, a column for each day. Tap an empty hour to add there; hold a task and drag to move it. */
@Composable private fun Grid(days: List<LocalDate>, nav: Nav, pad: PaddingValues) {
    val hour = 56.dp; val now = LocalDate.now(); val wide = days.size == 1; val db = Store.db; val events = rememberEvents(days.first(), days.last())
    val scroll = rememberScrollState(); val dens = LocalDensity.current; var clock by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); clock = LocalTime.now() } }
    val firstTimed = remember(days) { days.flatMap { tasksOn(it, db.todo) }.mapNotNull { it.clock?.hour }.minOrNull() }
    LaunchedEffect(days) { scroll.scrollTo(with(dens) { (hour * ((minOf(firstTimed ?: 8, if (now in days) LocalTime.now().hour else 8) - 1).coerceAtLeast(0))).roundToPx() }) }
    Column(Modifier.fillMaxSize()) {
        if (!wide) Row(Modifier.padding(start = 44.dp, end = 8.dp)) { days.forEach { d -> Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { nav.day = d; nav.calMode = "Day" }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(fmt(d, "EEE"), 13.sp, c = pal.mut, max = 1); Box(Modifier.size(28.dp).background(if (d == now) pal.ac else Color.Transparent, CircleShape), Alignment.Center) { Txt("${d.dayOfMonth}", 14.sp, FontWeight.SemiBold, if (d == now) pal.onAc else pal.ink) } } } }
        Row(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()).padding(start = if (wide) 0.dp else 44.dp, end = 8.dp, bottom = 6.dp)) { days.forEach { d ->
            val l = tasksOn(d, db.todo).filter { it.time == null }; val e = events.filter { it.on(d) && it.allDay }
            Column(Modifier.weight(1f).padding(horizontal = 1.dp), Arrangement.spacedBy(2.dp)) {
                if (wide) { e.forEach { EventRow(it, d) }; l.forEach { key(it.id) { Row_(it, nav, showDate = false) } } }
                else { e.take(1).forEach { Tiny(it.t, Color(it.color)) {} }; l.take(3).forEach { t -> Tiny(t.t, taskColor(t).copy(alpha = if (t.done) .35f else 1f)) { nav.go("task", t.id) } }; if (l.size > 3) Txt("+${l.size - 3}", 13.sp, c = pal.mut) } } } }
        Rule()
        Row(Modifier.weight(1f).verticalScroll(scroll)) {
            Column(Modifier.width(44.dp)) { for (h in 0..23) Box(Modifier.height(hour).fillMaxWidth().padding(end = 6.dp), Alignment.TopEnd) { if (h > 0) Txt(if (h == 12) "12 PM" else if (h < 12) "$h AM" else "${h - 12} PM", 11.sp, c = pal.mut, m = Modifier.offset(y = (-8).dp), max = 1) } }
            days.forEach { d -> BoxWithConstraints(Modifier.weight(1f).height(hour * 24 + pad.calculateBottomPadding()).padding(end = if (wide) 12.dp else 1.dp).pointerInput(d) { detectTapGestures { o -> val m = (o.y / (hour.toPx() / 60)).toInt() / 30 * 30; if (m < 1440) nav.add(due = d, time = LocalTime.of(m / 60, m % 60)) } }) {
                val w = maxWidth
                for (h in 0..24) Box(Modifier.offset(y = hour * h).fillMaxWidth().height(1.dp).background(pal.line))
                if (!wide) Box(Modifier.width(1.dp).fillMaxHeight().background(pal.line))
                val blocks = tasksOn(d, db.todo).mapNotNull { t -> t.clock?.let { c -> val s = c.hour * 60 + c.minute; Block(s, minOf(1440, s + maxOf(30, t.dur)), t, null) } } +
                    events.filter { it.on(d) && !it.allDay }.map { e -> val s = if (e.start.toLocalDate() < d) 0 else e.start.hour * 60 + e.start.minute; Block(s, maxOf(s + 30, if (e.end.toLocalDate() > d) 1440 else e.end.hour * 60 + e.end.minute), null, e) }
                place(blocks)
                blocks.forEach { b -> key(b.task?.id ?: b.event.hashCode()) { val lw = (w - 4.dp) / b.lanes
                    BlockView(b, Modifier.offset(x = 2.dp + lw * b.lane, y = hour * (b.from / 60f)).width(lw - 2.dp).height(hour * ((b.to - b.from) / 60f) - 2.dp), wide, hour.value / 60, nav, d) } }
                if (d == now) { val y = hour * ((clock.hour * 60 + clock.minute) / 60f); Box(Modifier.offset(y = y).fillMaxWidth().height(2.dp).background(Prio[0])); Box(Modifier.offset(x = (-4).dp, y = y - 4.dp).size(10.dp).background(Prio[0], CircleShape)) }
            } }
        }
    }
}

/** Give things that overlap their own lanes. */
private fun place(l: List<Block>) {
    var group = ArrayList<Block>(); var end = -1
    fun close() { val n = (group.maxOfOrNull { it.lane } ?: 0) + 1; group.forEach { it.lanes = n }; group = ArrayList() }
    for (b in l.sortedBy { it.from }) { if (b.from >= end && group.isNotEmpty()) close(); var lane = 0; while (group.any { it.lane == lane && it.to > b.from }) lane++; b.lane = lane; group += b; end = maxOf(if (group.size == 1) 0 else end, b.to) }
    close()
}

@Composable private fun Tiny(s: String, c: Color, on: () -> Unit) = Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(4.dp)).background(c).clickable(onClick = on).padding(horizontal = 3.dp), Alignment.CenterStart) { Txt(s, 11.sp, FontWeight.Medium, onColor(c), max = 1) }

@Composable private fun BlockView(b: Block, m: Modifier, wide: Boolean, perMin: Float, nav: Nav, day: LocalDate) {
    val t = b.task; val c = if (t != null) taskColor(t) else pal.soft; val dens = LocalDensity.current; val h = LocalHapticFeedback.current
    var drag by remember { mutableStateOf<Offset?>(null) }; fun mins() = with(dens) { ((drag?.y ?: 0f) / perMin.dp.toPx() / 15).roundToInt() * 15 }
    val at = (b.from + mins()).coerceIn(0, 1425)
    val fg = if (t != null) onColor(c) else pal.ink
    Column((if (drag != null) m.offset(y = (perMin * mins()).dp).zIndex(2f) else m).clip(RoundedCornerShape(8.dp)).background(if (t?.done == true) pal.soft else c)
        .then(if (t == null) Modifier else Modifier.pointerInput(t.id, b.from) { detectTapGestures { nav.go("task", t.id) } }
            .pointerInput(t.id, b.from) { detectDragGesturesAfterLongPress({ h.performHapticFeedback(HapticFeedbackType.LongPress); drag = Offset.Zero },
                { val x = (b.from + mins()).coerceIn(0, 1425); drag = null; if (x != b.from) { val old = t.time; Store.change(t.id) { it.copy(time = "%02d:%02d".format(java.util.Locale.ROOT, x / 60, x % 60)) }; Store.toast = Store.Toast("Moved to ${clockText(LocalTime.of(x / 60, x % 60))}") { Store.change(t.id) { it.copy(time = old) } } } },
                { drag = null }) { ch, o -> ch.consume(); drag = (drag ?: Offset.Zero) + o } })
        .padding(horizontal = if (wide) 10.dp else 4.dp, vertical = 3.dp).semantics(true) { contentDescription = "${t?.t ?: b.event?.t}, ${clockText(LocalTime.of(b.from / 60, b.from % 60))}" }) {
        val ink = if (t?.done == true) pal.mut else fg
        Txt(t?.t ?: b.event!!.t, if (wide) 15.sp else 11.sp, FontWeight.Medium, ink, max = if (wide) 2 else 3, strike = t?.done == true, lh = if (wide) 18.sp else 13.sp)
        if (wide && (b.to - b.from >= 45 || drag != null)) Txt(clockText(LocalTime.of(at / 60, at % 60)) + (Store.project(t?.proj)?.let { ", ${it.name}" } ?: ""), 13.sp, c = ink, max = 1)
    }
}

/** Which account's calendars to show. A tap on the account takes all of its calendars, or none. */
@Composable fun PickCals(close: () -> Unit) { val c = LocalContext.current; val all = remember { PhoneCalendar.all(c) }; val on = (Store.db.cals ?: all.map { it.id }).toSet()
    fun put(s: Set<String>) = Store.edit { d -> d.copy(cals = all.map { it.id }.filter { it in s }) }
    val full = Store.db.cals == null || all.all { it.id in on }; fun tap(ids: Set<String>) = put(if (full && ids.size < all.size) ids else if (on.containsAll(ids)) on - ids else on + ids)
    @Composable fun box(v: Boolean, n: String) = Box(Modifier.size(26.dp).background(if (v) pal.ac else Color.Transparent, RoundedCornerShape(7.dp)).border(2.dp, if (v) pal.ac else pal.mut, RoundedCornerShape(7.dp)).semantics { contentDescription = if (v) "$n is shown" else "$n is hidden" }, Alignment.Center) { if (v) Ico("check", 17.dp, pal.onAc) }
    Sheet("Calendars to show", close) { if (all.isEmpty()) Txt("This phone has no calendars.", 15.sp, m = Modifier.padding(20.dp)) else Row(Modifier.padding(start = 20.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (full) "All are shown. Tap one to see only that." else "Only those with a tick are shown.", 15.sp, c = pal.mut, m = Modifier.weight(1f), lh = 20.sp); if (!full) Lnk("Show all") { put(all.map { it.id }.toSet()) } }
        all.groupBy { it.account }.forEach { (a, l) -> val ids = l.map { it.id }.toSet()
            Row(Modifier.fillMaxWidth().clickable { tap(ids) }.padding(start = 20.dp, end = 20.dp, top = 6.dp).heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) { Txt(a, 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f), max = 1); if (l.size > 1) box(on.containsAll(ids), a) }
            l.forEach { x -> Row(Modifier.fillMaxWidth().clickable { tap(setOf(x.id)) }.heightIn(min = 50.dp).padding(start = 34.dp, end = 20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Box(Modifier.size(11.dp).background(Color(x.color), CircleShape)); Txt(x.name, 16.sp, c = if (x.id in on) pal.ink else pal.mut, m = Modifier.weight(1f), max = 1); box(x.id in on, x.name) } } }
        Btn("Done", Modifier.fillMaxWidth().padding(20.dp), on = close) } }
