@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

object Habits {
    fun n(h: Habit, d: LocalDate, db: Db = Store.db) = if (h.counter.isEmpty()) h.log[d.toString()] ?: 0 else db.counters.firstOrNull { it.id == h.counter }?.days?.get(d.toString()) ?: 0
    fun met(h: Habit, d: LocalDate, db: Db = Store.db) = n(h, d, db) >= h.target
    fun due(h: Habit, d: LocalDate) = d.dayOfWeek.value in h.on
    /** Days in a row, counting only its own days. Today does not break it while the day lasts. */
    fun streak(h: Habit, now: LocalDate, db: Db = Store.db): Int { if (h.on.isEmpty()) return 0; var d = now; var s = 0; var left = 3700; while (left-- > 0) { if (due(h, d)) { if (met(h, d, db)) s++ else if (d != now) break }; d = d.minusDays(1) }; return s }
    fun today(d: LocalDate = LocalDate.now()) = Store.db.habits.filter { due(it, d) }
    /** One more, and after the target back to none, so a wrong tap is easily put right. */
    fun slots(h: Habit) = if (h.slots.size == h.target && h.target > 1) h.slots else emptyList()
    fun slot(h: Habit, d: LocalDate, i: Int) = (h.log["$d#$i"] ?: 0) > 0
    /** One of the times of a day, on or off. The day's number follows. */
    fun flip(h: Habit, d: LocalDate, i: Int) = Store.edit { db -> db.copy(habits = db.habits.map { if (it.id == h.id) turned(it, d, i) else it }) }
    fun turned(h: Habit, d: LocalDate, i: Int): Habit { val l = h.log + ("$d#$i" to if (slot(h, d, i)) 0 else 1); return h.copy(log = l + (d.toString() to h.slots.indices.count { (l["$d#$it"] ?: 0) > 0 })) }
    /** A whole day, on or off. */
    fun whole(h: Habit, d: LocalDate, on: Boolean) = Store.edit { db -> db.copy(habits = db.habits.map { x -> if (x.id == h.id) x.copy(log = x.log + (d.toString() to if (on) x.target else 0) + slots(x).indices.map { "$d#$it" to if (on) 1 else 0 }) else x }) }
    fun tap(h: Habit, d: LocalDate = LocalDate.now()) { if (h.counter.isNotEmpty()) return; if (slots(h).isNotEmpty()) { val i = h.slots.indices.firstOrNull { !slot(h, d, it) }; if (i == null) whole(h, d, false) else flip(h, d, i); return }; val v = (h.log[d.toString()] ?: 0).let { if (it >= h.target) 0 else it + 1 }; Store.edit { db -> db.copy(habits = db.habits.map { if (it.id == h.id) it.copy(log = it.log + (d.toString() to v)) else it }) } }
}

@Composable private fun Ring(h: Habit, d: LocalDate, size: androidx.compose.ui.unit.Dp) { val n = Habits.n(h, d); val ok = n >= h.target; val c = colorOf(h.color)
    if (ok) Box(Modifier.size(size).background(c, CircleShape), Alignment.Center) { Ico("check", size * .5f, onColor(c)) } else Dial(n / h.target.toFloat(), size, c, n = 24) { Txt(if (h.target > 1) "$n" else "", 14.sp, FontWeight.SemiBold) } }

/** Today's habits on My Day: a tap marks one. */
@Composable fun HabitRow(nav: Nav) { val l = Habits.today(); if (l.isEmpty()) return; val f = LocalHapticFeedback.current; val d = LocalDate.now()
    Card { Row(Modifier.fillMaxWidth().clickable { nav.go("habits") }.padding(start = 16.dp, end = 12.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Habits", 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Txt("${l.count { Habits.met(it, d) }} of ${l.size}", 15.sp, c = pal.mut); Ico("chevron-right", 18.dp, pal.mut) }
        l.chunked(4).forEach { r -> Row(Modifier.padding(horizontal = 8.dp)) { r.forEach { h -> Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { f.performHapticFeedback(HapticFeedbackType.LongPress); if (h.counter.isNotEmpty()) nav.go("counter", h.counter) else Habits.tap(h) }.semantics(true) { contentDescription = "${h.name}, ${Habits.n(h, d)} of ${h.target}" }.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ring(h, d, 46.dp); Txt(h.name, 13.sp, FontWeight.Medium, m = Modifier.padding(top = 7.dp), max = 1) } }; repeat(4 - r.size) { Spacer(Modifier.weight(1f)) } } } } }

@Composable fun HabitsPage(nav: Nav, pad: PaddingValues) { var new by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf<String?>(null) }; val now = LocalDate.now(); val db = Store.db; val t = Habits.today(); val f = LocalHapticFeedback.current
    if (new) EditHabit(null) { new = false }; edit?.let { i -> db.habits.firstOrNull { it.id == i }?.let { EditHabit(it) { edit = null } } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Hero("Habits", if (t.isEmpty()) "Small things, every day" else "${t.count { Habits.met(it, now) }} of ${t.size} done today", pad.calculateTopPadding(), { nav.back() }) { IcoBtn("plus", "New habit", pal.onWall) { new = true } }
        if (db.habits.isEmpty()) Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) { Txt("Build a habit", 18.sp, FontWeight.SemiBold); Txt("A walk, water, wazaif, reading. Tick it each day and keep the row going. A habit can also follow one of your counters.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn("New habit", Modifier.fillMaxWidth()) { new = true } } }
        db.habits.forEach { h -> key(h.id) { Card { Row(Modifier.fillMaxWidth().clickable { edit = h.id }.padding(start = 16.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(h.name, 17.sp, FontWeight.SemiBold, max = 1); val s = Habits.streak(h, now); Txt(listOf(if (s > 0) "${plural(s, "day")} in a row" else "Not started", if (h.target > 1) "${h.target} a day" else "", if (h.time.isEmpty()) "" else clockText(LocalTime.parse(h.time)), if (h.counter.isEmpty()) "" else "from a counter").filter { it.isNotEmpty() }.joinToString(", "), 14.sp, c = pal.mut) }; if (Habits.streak(h, now) >= 3) Ico("flame", 22.dp, Color(0xFFF08A00)) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) { (6L downTo 0L).map { now.minusDays(it) }.forEach { d -> val on = Habits.due(h, d); Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(on && h.counter.isEmpty()) { f.performHapticFeedback(HapticFeedbackType.LongPress); Habits.tap(h, d) }.semantics(true) { contentDescription = "${h.name}, ${dayName(d)}, ${Habits.n(h, d)} of ${h.target}" }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(fmt(d, "EEE"), 12.sp, c = if (d == now) pal.ink else pal.mut, max = 1); Box(Modifier.padding(top = 5.dp).size(34.dp), Alignment.Center) { if (on) Ring(h, d, 34.dp) else Box(Modifier.size(6.dp).background(pal.line, CircleShape)) } } } }
            val sl = Habits.slots(h); if (sl.isNotEmpty() && Habits.due(h, now)) FlowRow(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { sl.forEachIndexed { i, x -> val y = Habits.slot(h, now, i); Chip(if (x.isEmpty()) "Time ${i + 1}" else clockText(LocalTime.parse(x)), y, if (y) "check" else null) { f.performHapticFeedback(HapticFeedbackType.LongPress); Habits.flip(h, now, i) } } }
            Lnk(if (h.days > 0) "Its ${h.days} days" else "Every day of the year", Modifier.padding(horizontal = 8.dp)) { nav.go("year", "h:${h.id}") } } } }
        Spacer(Modifier.height(pad.calculateBottomPadding())) } }

@Composable private fun EditHabit(h: Habit?, close: () -> Unit) { var name by remember { mutableStateOf(h?.name ?: "") }; var on by remember { mutableStateOf((h?.on ?: (1..7).toList()).toSet()) }; var target by remember { mutableStateOf("${h?.target ?: 1}") }; var time by remember { mutableStateOf(h?.time ?: "") }; var counter by remember { mutableStateOf(h?.counter ?: "") }; var color by remember { mutableStateOf(h?.color ?: Colors.keys.elementAt(Store.db.habits.size * 5 % 12)) }; var clock by remember { mutableStateOf(false) }; var slots by remember { mutableStateOf(h?.slots ?: emptyList()) }; var at by remember { mutableIntStateOf(-1) }; var days by remember { mutableStateOf(h?.days?.takeIf { it > 0 }?.toString() ?: "") }; var start by remember { mutableStateOf(h?.start?.ifEmpty { null } ?: LocalDate.now().toString()) }; var from by remember { mutableStateOf(false) }; val cs = Store.db.counters; val many = target.toIntOrNull() ?: 0; if (from) PickDate(LocalDate.parse(start), { from = false }) { if (it != null) start = it.toString() }; if (at >= 0) PickTime(slots.getOrNull(at)?.takeIf { it.isNotEmpty() }?.let(LocalTime::parse), { at = -1 }) { x -> slots = List(many) { i -> if (i == at) x?.toString()?.take(5) ?: "" else slots.getOrElse(i) { "" } } }
    if (clock) PickTime(time.takeIf { it.isNotEmpty() }?.let(LocalTime::parse), { clock = false }) { time = it?.toString()?.take(5) ?: "" }
    Sheet(if (h == null) "New habit" else "Edit habit", close) { Field(name, { name = it }, "Habit, such as Morning walk", Modifier.padding(horizontal = 20.dp))
        Txt("Days", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp)); Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), Arrangement.SpaceBetween) { listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEachIndexed { i, n -> val y = i + 1 in on; Box(Modifier.size(42.dp).clip(CircleShape).background(if (y) pal.ac else pal.soft).clickable { on = if (y) on - (i + 1) else on + (i + 1) }, Alignment.Center) { Txt(n, 14.sp, FontWeight.Medium, if (y) pal.onAc else pal.ink) } } }
        Txt("Times a day", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp)); FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { listOf(1, 2, 3, 5).forEach { k -> Chip(if (k == 1) "Once" else "$k times", target == "$k") { target = "$k" } } }; Field(target, { target = it.filter(Char::isDigit).take(5) }, "Another number", Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Number))
        if (many in 2..8 && counter.isEmpty()) { Txt("A time and a tick for each", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp)); FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { repeat(many) { i -> val x = slots.getOrElse(i) { "" }; Chip(if (x.isEmpty()) "Time ${i + 1}" else clockText(LocalTime.parse(x)), x.isNotEmpty(), "clock") { at = i } }; if (many == 5 && slots.none { it.isNotEmpty() }) Chip("As the five prayers", false, "moon") { slots = listOf("06:00", "13:30", "16:00", "17:30", "19:30") } } }
        Field(days, { days = it.filter(Char::isDigit).take(4) }, "For how many days? Such as 41 or 365", Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Number)); if (days.isNotEmpty()) Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) { Chip("From ${dayIn(LocalDate.parse(start))}", true, "calendar") { from = true } }
        FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { if (slots.none { it.isNotEmpty() }) Chip(if (time.isEmpty()) "Reminder" else clockText(LocalTime.parse(time)), time.isNotEmpty(), "bell") { clock = true }; cs.forEach { c -> Chip("Follow ${c.name}", counter == c.id, "hash") { counter = if (counter == c.id) "" else c.id; if (counter.isNotEmpty() && c.target > 0 && target == "1") target = "${c.target}" } } }
        FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp)) { Colors.entries.take(12).forEach { (k, v) -> Box(Modifier.size(38.dp).clip(CircleShape).background(v).clickable(onClickLabel = k) { color = k }, Alignment.Center) { if (k == color) Ico("check", 20.dp, onColor(v)) } } }
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (h != null) Btn2("Delete", c = if (pal.dark) Color(0xFFFF7A70) else Prio[0]) { close(); Store.edit { d -> d.copy(habits = d.habits.filter { it.id != h.id }) }; Store.toast = Store.Toast("Habit deleted") { Store.edit { it.copy(habits = it.habits + h) } } }
            Btn(if (h == null) "Create habit" else "Save", Modifier.weight(1f), name.isNotBlank() && on.isNotEmpty() && (target.toIntOrNull() ?: 0) > 0) { val x = (h ?: Habit(Store.id(), "", at = System.currentTimeMillis())).copy(name = name.trim(), on = on.sorted(), target = target.toInt(), time = if (slots.any { it.isNotEmpty() } && many > 1) "" else time, counter = counter, color = color, slots = if (slots.any { it.isNotEmpty() } && many in 2..8 && counter.isEmpty()) List(many) { slots.getOrElse(it) { "" } } else emptyList(), days = days.toIntOrNull() ?: 0, start = if (days.isEmpty()) "" else start); Store.edit { d -> d.copy(habits = if (h == null) d.habits + x else d.habits.map { if (it.id == x.id) x else it }) }; close() } } } }
