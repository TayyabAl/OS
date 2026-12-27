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
    fun tap(h: Habit, d: LocalDate = LocalDate.now()) { if (h.counter.isNotEmpty()) return; val v = (h.log[d.toString()] ?: 0).let { if (it >= h.target) 0 else it + 1 }; Store.edit { db -> db.copy(habits = db.habits.map { if (it.id == h.id) it.copy(log = it.log + (d.toString() to v)) else it }) } }
}

@Composable private fun Ring(h: Habit, d: LocalDate, size: androidx.compose.ui.unit.Dp) { val n = Habits.n(h, d); val ok = n >= h.target; val c = colorOf(h.color)
    if (ok) Box(Modifier.size(size).background(c, CircleShape), Alignment.Center) { Ico("check", size * .5f, onColor(c)) } else Dial(n / h.target.toFloat(), size, c, n = 24) { Txt(if (h.target > 1) "$n" else "", 14.sp, FontWeight.SemiBold) } }

/** Today's habits on My Day: a tap marks one. */
@Composable fun HabitRow(nav: Nav) { val l = Habits.today(); if (l.isEmpty()) return; val f = LocalHapticFeedback.current; val d = LocalDate.now()
    LazyRow(Modifier.padding(vertical = 5.dp), contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(l, { it.id }) { h -> Column(Modifier.width(92.dp).clip(RoundedCornerShape(16.dp)).background(pal.card).clickable { f.performHapticFeedback(HapticFeedbackType.LongPress); if (h.counter.isNotEmpty()) nav.go("counter", h.counter) else Habits.tap(h) }.semantics(true) { contentDescription = "${h.name}, ${Habits.n(h, d)} of ${h.target}" }.padding(horizontal = 8.dp, vertical = 11.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ring(h, d, 46.dp); Txt(h.name, 13.sp, FontWeight.Medium, m = Modifier.padding(top = 7.dp), max = 1) } } } }

@Composable fun HabitsPage(nav: Nav, pad: PaddingValues) { var new by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf<String?>(null) }; val now = LocalDate.now(); val db = Store.db; val t = Habits.today(); val f = LocalHapticFeedback.current
    if (new) EditHabit(null) { new = false }; edit?.let { i -> db.habits.firstOrNull { it.id == i }?.let { EditHabit(it) { edit = null } } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Hero("Habits", if (t.isEmpty()) "Small things, every day" else "${t.count { Habits.met(it, now) }} of ${t.size} done today", pad.calculateTopPadding(), { nav.back() }) { IcoBtn("plus", "New habit", pal.onWall) { new = true } }
        if (db.habits.isEmpty()) Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) { Txt("Build a habit", 18.sp, FontWeight.SemiBold); Txt("A walk, water, wazaif, reading. Tick it each day and keep the row going. A habit can also follow one of your counters.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn("New habit", Modifier.fillMaxWidth()) { new = true } } }
        db.habits.forEach { h -> key(h.id) { Card { Row(Modifier.fillMaxWidth().clickable { edit = h.id }.padding(start = 16.dp, end = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(h.name, 17.sp, FontWeight.SemiBold, max = 1); val s = Habits.streak(h, now); Txt(listOf(if (s > 0) "${plural(s, "day")} in a row" else "Not started", if (h.target > 1) "${h.target} a day" else "", if (h.time.isEmpty()) "" else clockText(LocalTime.parse(h.time)), if (h.counter.isEmpty()) "" else "from a counter").filter { it.isNotEmpty() }.joinToString(", "), 14.sp, c = pal.mut) }; if (Habits.streak(h, now) >= 3) Ico("flame", 22.dp, Color(0xFFF08A00)) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) { (6L downTo 0L).map { now.minusDays(it) }.forEach { d -> val on = Habits.due(h, d); Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(on && h.counter.isEmpty()) { f.performHapticFeedback(HapticFeedbackType.LongPress); Habits.tap(h, d) }.semantics(true) { contentDescription = "${h.name}, ${dayName(d)}, ${Habits.n(h, d)} of ${h.target}" }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(fmt(d, "EEE"), 12.sp, c = if (d == now) pal.ink else pal.mut, max = 1); Box(Modifier.padding(top = 5.dp).size(34.dp), Alignment.Center) { if (on) Ring(h, d, 34.dp) else Box(Modifier.size(6.dp).background(pal.line, CircleShape)) } } } } } } }
        Spacer(Modifier.height(pad.calculateBottomPadding())) } }

@Composable private fun EditHabit(h: Habit?, close: () -> Unit) { var name by remember { mutableStateOf(h?.name ?: "") }; var on by remember { mutableStateOf((h?.on ?: (1..7).toList()).toSet()) }; var target by remember { mutableStateOf("${h?.target ?: 1}") }; var time by remember { mutableStateOf(h?.time ?: "") }; var counter by remember { mutableStateOf(h?.counter ?: "") }; var color by remember { mutableStateOf(h?.color ?: Colors.keys.elementAt(Store.db.habits.size * 5 % 12)) }; var clock by remember { mutableStateOf(false) }; val cs = Store.db.counters
    if (clock) PickTime(time.takeIf { it.isNotEmpty() }?.let(LocalTime::parse), { clock = false }) { time = it?.toString()?.take(5) ?: "" }
    Sheet(if (h == null) "New habit" else "Edit habit", close) { Field(name, { name = it }, "Habit, such as Morning walk", Modifier.padding(horizontal = 20.dp))
        Txt("Days", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp)); Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), Arrangement.SpaceBetween) { listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").forEachIndexed { i, n -> val y = i + 1 in on; Box(Modifier.size(42.dp).clip(CircleShape).background(if (y) pal.ac else pal.soft).clickable { on = if (y) on - (i + 1) else on + (i + 1) }, Alignment.Center) { Txt(n, 14.sp, FontWeight.Medium, if (y) pal.onAc else pal.ink) } } }
        Txt("Times a day", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp)); Field(target, { target = it.filter(Char::isDigit).take(5) }, "Times a day", Modifier.padding(horizontal = 20.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Number))
        FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Chip(if (time.isEmpty()) "Reminder" else clockText(LocalTime.parse(time)), time.isNotEmpty(), "bell") { clock = true }; cs.forEach { c -> Chip("Follow ${c.name}", counter == c.id, "hash") { counter = if (counter == c.id) "" else c.id; if (counter.isNotEmpty() && c.target > 0 && target == "1") target = "${c.target}" } } }
        FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp)) { Colors.entries.take(12).forEach { (k, v) -> Box(Modifier.size(38.dp).clip(CircleShape).background(v).clickable(onClickLabel = k) { color = k }, Alignment.Center) { if (k == color) Ico("check", 20.dp, onColor(v)) } } }
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (h != null) Btn2("Delete", c = if (pal.dark) Color(0xFFFF7A70) else Prio[0]) { close(); Store.edit { d -> d.copy(habits = d.habits.filter { it.id != h.id }) }; Store.toast = Store.Toast("Habit deleted") { Store.edit { it.copy(habits = it.habits + h) } } }
            Btn(if (h == null) "Create habit" else "Save", Modifier.weight(1f), name.isNotBlank() && on.isNotEmpty() && (target.toIntOrNull() ?: 0) > 0) { val x = (h ?: Habit(Store.id(), "", at = System.currentTimeMillis())).copy(name = name.trim(), on = on.sorted(), target = target.toInt(), time = time, counter = counter, color = color); Store.edit { d -> d.copy(habits = if (h == null) d.habits + x else d.habits.map { if (it.id == x.id) x else it }) }; close() } } } }
