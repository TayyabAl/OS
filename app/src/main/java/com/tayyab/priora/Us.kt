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

import androidx.activity.compose.BackHandler

/** For husband and wife, only behind the PIN: when it was, what made both happy, and an idea for the next time. Never in search, Ask, notifications or Todoist. */
object Us { const val KIND = "us"
    /** A few words each. The list is the couple's own: they add and leave out what they like. */
    val Ideas = listOf("Face to face" to "Close, easy to kiss and talk", "Side by side" to "Gentle, good when one of you is tired", "Wife on top" to "She sets the pace", "Sitting, face to face" to "Close and slow", "From behind" to "Go slowly, and ask her", "Long massage first" to "Relaxes both, take twenty minutes", "Slow evening" to "Phones away, dim light, no hurry", "Only kissing and holding" to "Closeness without any pressure")
    /** What the couple added themselves, with a picture of their own if they like. */
    const val OWN = "usidea"
    fun own(l: List<Item>) = l.filter { it.kind == OWN }.sortedBy { it.at }
    val days = listOf(0L to "Today", 1L to "Yesterday")
    fun all(l: List<Item>) = l.filter { it.kind == KIND }.sortedByDescending { it.s("date") }
    fun joy(i: Item) = listOf(i.n("her"), i.n("him")).filter { it > 0 }.let { if (it.isEmpty()) 0.0 else it.average() }
    /** What made both happiest: the average of each thing, where at least one star was given. */
    fun best(l: List<Item>): List<Pair<String, Double>> = all(l).filter { joy(it) > 0 }.flatMap { i -> i.l("what").map { it to joy(i) } }.groupBy({ it.first }, { it.second }).map { it.key to it.value.average() }.sortedByDescending { it.second }
    /** For the next time: something both loved that is longest ago, in turn with something new. Nothing that was not liked. */
    fun next(l: List<Item>, turn: Int): Pair<String, String> { val h = all(l); val b = best(l).filter { it.second >= 4 }.map { it.first }.sortedBy { x -> h.first { x in it.l("what") }.s("date") }; val bad = best(l).filter { it.second <= 2 }.map { it.first }.toSet(); val used = h.flatMap { it.l("what") }.toSet(); val new = (own(l).map { it.s("name") } + Ideas.map { it.first }).distinct().filter { it !in used && it !in bad }
        val pool = (0 until maxOf(b.size, new.size)).flatMap { k -> listOfNotNull(b.getOrNull(k)?.let { it to "You both loved it" }, new.getOrNull(k)?.let { it to "Something new, if you both like" }) }; return if (pool.isEmpty()) Ideas[Math.floorMod(turn, Ideas.size)].first to "" else pool[Math.floorMod(turn, pool.size)] }
}

@Composable fun UsPage(pad: PaddingValues, nav: Nav, close: () -> Unit) { BackHandler { close() }; val m = Store.db.more; val l = Us.all(m.items); val now = LocalDate.now(); var turn by remember { mutableIntStateOf(0) }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { UsEdit(it) { edit = null } }; var idea by remember { mutableStateOf<Item?>(null) }; idea?.let { UsIdea(it) { idea = null } }; val own = Us.own(m.items)
    val box = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { IcoBtn("arrow-left", "Back", pal.ink) { close() }; Txt("Us two", 20.sp, FontWeight.SemiBold, m = Modifier.weight(1f).padding(start = 4.dp)); IcoBtn("plus", "Add a time", pal.ac) { edit = Item("", Us.KIND, mapOf("date" to now.toString())) } }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Column(box.background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFB8405E), Color(0xFF4A1626)))).padding(20.dp)) { val w = Color.White; Txt("Last time", 15.sp, c = w.copy(alpha = .8f)); val d = l.firstOrNull()?.d("date"); Txt(if (d == null) "Not written yet" else ChronoUnit.DAYS.between(d, now).let { if (it <= 0) "Today" else if (it == 1L) "Yesterday" else "$it days ago" }, 28.sp, FontWeight.SemiBold, w)
                Us.best(m.items).firstOrNull()?.let { (n, s) -> Txt("What made you both happiest", 15.sp, c = w.copy(alpha = .8f), m = Modifier.padding(top = 14.dp)); Txt("$n, ${Calc.num(s, 1)} of 5", 18.sp, FontWeight.SemiBold, w) } }
            Column(box.background(pal.soft).padding(18.dp)) { val (n, why) = Us.next(m.items, turn); Txt("For the next time", 15.sp, c = pal.mut); Txt(n, 21.sp, FontWeight.SemiBold, m = Modifier.padding(top = 3.dp)); (own.firstOrNull { it.s("name") == n }?.s("note")?.ifEmpty { null } ?: Us.Ideas.toMap()[n])?.let { Txt(it, 16.sp, m = Modifier.padding(top = 3.dp), lh = 22.sp) }; own.firstOrNull { it.s("name") == n }?.files?.takeIf { it.any(Att::isPicture) }?.let { Pic(it, "image", Modifier.padding(top = 10.dp).fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)), 900) }; if (why.isNotEmpty()) Txt(why, 14.sp, c = pal.mut, m = Modifier.padding(top = 3.dp)); if (Store.db.baby.isNotEmpty()) Txt("During the pregnancy ask your doctor first what is safe.", 14.sp, c = Prio[1], m = Modifier.padding(top = 8.dp), lh = 19.sp)
                Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) { Btn2("Another idea", Modifier.weight(1f)) { turn++ }; Btn("Write it down", Modifier.weight(1f)) { edit = Item("", Us.KIND, mapOf("date" to now.toString(), "what" to n)) } } }
            Column(box.background(pal.soft).padding(vertical = 10.dp)) { Txt("Your own ideas", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)); if (own.isEmpty()) Txt("Apni pasand khud likhen. Chahen to apni tasveer bhi lagayen.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 18.dp), lh = 21.sp); own.forEach { o -> key(o.id) { Line2(o.s("name"), o.s("note"), o.files, "heart") { idea = o } } }; Lnk("Add an idea", Modifier.padding(horizontal = 10.dp)) { idea = Item("", Us.OWN) } }
            Column(box.background(pal.soft).padding(18.dp)) { Txt("What helps most", 17.sp, FontWeight.SemiBold); listOf("Ask her what she likes. Pyar se poochen, andaza na lagayen.", "Take your time, before and after. Jaldi na karen.", "Only what you both want. A no today is fine.", "Pain, bleeding or a lasting worry is a matter for a doctor.").forEach { Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(10.dp)) { Box(Modifier.padding(top = 8.dp).size(6.dp).background(pal.ac, CircleShape)); Txt(it, 15.sp, m = Modifier.weight(1f), lh = 21.sp) } } }
            if (l.isNotEmpty()) Txt("Your times", 18.sp, FontWeight.SemiBold, m = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 2.dp)); l.take(100).forEach { i -> key(i.id) { Column(box.background(pal.soft).clickable { edit = i }.padding(16.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt(i.d("date")?.let { fmt(it, "EEE d MMM yyyy") } ?: "", 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Us.joy(i).let { if (it > 0) Txt("${Calc.num(it, 1)} of 5", 15.sp, FontWeight.SemiBold, pal.ac) } }; val t = listOf(i.l("what").joinToString(", "), i.s("liked").let { if (it.isEmpty()) "" else "She liked: $it" }, i.s("note")).filter { it.isNotEmpty() }; if (t.isNotEmpty()) Txt(t.joinToString("\n"), 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp), lh = 21.sp) } } }
            Txt("Only here, behind your PIN. A backup file holds it too, so keep that safe.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)); Spacer(Modifier.height(pad.calculateBottomPadding())) } } }
@Composable private fun UsEdit(i: Item, close: () -> Unit) { var x by remember { mutableStateOf(i) }; var own by remember { mutableStateOf(false) }; var pick by remember { mutableStateOf(false) }; val now = LocalDate.now(); val side = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    if (own) { AskName("Your own words", "What was it?", { own = false }) { s -> if (s.isNotBlank()) x = x.put("what", (x.l("what") + s.trim().replace("|", " ")).distinct().joinToString("|")) }; return }
    Sheet(if (i.id.isEmpty()) "A time for us" else "Change", close) { val d = x.d("date") ?: now; FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Us.days.forEach { (n, t) -> Chip(t, d == now.minusDays(n)) { x = x.put("date", now.minusDays(n).toString()) } }; Chip(if (ChronoUnit.DAYS.between(d, now) > 1) fmt(d, "d MMM") else "Other day", ChronoUnit.DAYS.between(d, now) > 1, "calendar") { pick = true } }
        Txt("What was it?", 16.sp, FontWeight.SemiBold, m = side); val all = (Us.own(Store.db.more.items).map { it.s("name") } + Us.Ideas.map { it.first } + Us.all(Store.db.more.items).flatMap { it.l("what") } + x.l("what")).distinct(); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { all.forEach { n -> val on = n in x.l("what"); Chip(n, on) { x = x.put("what", (if (on) x.l("what") - n else x.l("what") + n).joinToString("|")) } }; Chip("Your own", icon = "plus") { own = true } }
        listOf("her" to "How happy was she?", "him" to "How happy were you?").forEach { (k, t) -> Txt(t, 16.sp, FontWeight.SemiBold, m = side); Row(Modifier.padding(horizontal = 12.dp)) { Stars(x.n(k).toInt(), 30.dp) { x = x.put(k, if (it == 0) "" else "$it") } } }
        Field(x.s("liked"), { x = x.put("liked", it) }, "What she liked most (optional)", side); Field(x.s("note"), { x = x.put("note", it) }, "Note (optional)", side, one = false)
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (i.id.isNotEmpty()) Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { close(); Items.delete(i) }; Btn("Save", Modifier.weight(1f)) { Items.save(x.copy(id = i.id.ifEmpty { Store.id() }, v = x.v.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }, at = if (i.id.isEmpty()) System.currentTimeMillis() else i.at)); close() } } }
    if (pick) PickDate(x.d("date"), { pick = false }) { d -> if (d != null) x = x.put("date", minOf(d, now).toString()) } }

@Composable private fun UsIdea(i: Item, close: () -> Unit) { var x by remember { mutableStateOf(i) }; val side = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    Sheet(if (i.id.isEmpty()) "Your own idea" else "Change", close) { Field(x.s("name"), { x = x.put("name", it.replace("|", " ")) }, "Name", side); Field(x.s("note"), { x = x.put("note", it) }, "A few words (optional)", side, one = false); Txt("Picture (optional). It stays on this phone and in your backup file.", 14.sp, c = pal.mut, m = side, lh = 19.sp); Files(x.files, { x = x.copy(files = it) }, side)
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (i.id.isNotEmpty()) Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { close(); Items.delete(i) }; Btn("Save", Modifier.weight(1f), x.s("name").isNotBlank()) { Items.save(x.put("name", x.s("name").trim()).copy(id = i.id.ifEmpty { Store.id() }, at = if (i.id.isEmpty()) System.currentTimeMillis() else i.at)); close() } } } }
