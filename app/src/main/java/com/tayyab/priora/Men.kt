@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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

object Men { val start = listOf(Triple("Haircut", 28, ""), Triple("Beard trim", 7, ""), Triple("Nails", 7, ""), Triple("Facial", 30, ""), Triple("Face wash", 1, "Morning"), Triple("Sunscreen", 1, "Morning"), Triple("Brush the teeth", 1, "Night"), Triple("Moisturiser", 1, "Night"))
    val checks = listOf("Blood pressure", "Sugar", "Cholesterol", "Teeth", "Eyes"); val ready = listOf("Haircut", "Beard", "Nails", "Suit ironed", "Shoes polished", "Perfume", "Watch", "Documents")
    fun next(i: Item, now: LocalDate): LocalDate = Items.nextClean(i, now)
    /** When a bottle that was opened will be empty. */
    fun empty(i: Item): LocalDate? = i.d("opened")?.takeIf { i.n("days") > 0 }?.plusDays(i.n("days").toLong())
    fun check(i: Item): LocalDate? = i.d("date")?.takeIf { i.n("months") > 0 }?.plusMonths(i.n("months").toLong()) }
@Composable fun MenPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); val today = now.toString(); var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Grooming") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var asked by remember { mutableStateOf(false) }; LaunchedEffect(tab, resumes) { if (tab != "Private" || Lock.shut) asked = false }
    val items = m.items; fun of(k: String) = items.filter { it.kind == k }
    fun done(i: Item) = Items.save(if (i.log.any { it.day == today }) i.copy(log = i.log.filter { it.day != today }) else i.copy(log = (i.log + Entry(today)).takeLast(200)))
    Shell("Men's care", "Grooming and health", nav, pad, {}, { Segment(listOf("Grooming", "Health", "Private"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it } }) {
        if (tab == "Grooming") { val g = of("groom"); val daily = g.filter { it.s("when").isNotEmpty() }; val rest = g.filter { it.s("when").isEmpty() }.sortedBy { Men.next(it, now) }
            if (g.isEmpty()) first("Look ready, always", "Haircut, beard and nails come back by themselves, and a short routine for the morning and the night.", "Start with the usual") { more { x -> x.copy(items = x.items + Men.start.map { (n, e, w) -> Item(Store.id(), "groom", mapOf("name" to n, "every" to "$e", "when" to w).filterValues { it.isNotEmpty() }, log = if (w.isEmpty()) listOf(Entry(now.minusDays(e / 2L).toString())) else emptyList(), at = System.currentTimeMillis()) }) } }
            listOf("Morning", "Night").forEach { w -> val x = daily.filter { it.s("when") == w }; if (x.isNotEmpty()) item(w) { Card { Txt(w, 14.sp, FontWeight.Medium, pal.mut, Modifier.padding(start = 16.dp, top = 2.dp)); x.forEach { i -> val on = i.log.any { it.day == today }; Row(Modifier.fillMaxWidth().clickable { edit = i }.padding(start = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) { Tick(on, pal.ac, (if (on) "Not done, " else "Done, ") + i.s("name"), 25.dp) { done(i) }; Txt(i.s("name"), 16.sp, m = Modifier.weight(1f).padding(start = 4.dp), c = if (on) pal.mut else pal.ink, strike = on); val n = i.log.count { it.day >= now.minusDays(6).toString() }; Txt("$n of 7", 14.sp, c = pal.mut) } } } } }
            if (g.isNotEmpty()) { item("gh") { Head("Comes back by itself") { IcoBtn("plus", "Add to grooming", pal.ink) { edit = Items.new("groom", "every" to "14") } } }; items(rest, { it.id }) { i -> val d = ChronoUnit.DAYS.between(now, Men.next(i, now)).toInt(); val last = i.log.maxOfOrNull { it.day }; Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(if (d < 0) "${plural(-d, "day")} late" else if (d == 0) "due today" else "in ${plural(d, "day")}", last?.let { "last ${dayIn(LocalDate.parse(it))}" }).joinToString(", "), icon = "scissors", hot = d < 0, right = { val on = last == today; Tick(on, pal.ac, (if (on) "Not done, " else "Done, ") + i.s("name"), 27.dp) { done(i) } }) { edit = i } } } }
            val s = of("salon"); item("sh") { Head("My salon", s.size.takeIf { it > 0 }) { IcoBtn("plus", "Add a salon", pal.ink) { edit = Items.new("salon") } } }; if (s.isEmpty()) item("sn") { Note2("The barber who does it right, his number, and a photo of the haircut to show next time.") }; items(s, { it.id }) { i -> Card { if (i.files.any(Att::isPicture)) Pic(i.files, "scissors", Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().height(170.dp), 700); Line2(i.s("name"), listOfNotNull(i.s("barber").ifEmpty { null }, if (i.n("price") > 0) money(i.n("price")) else null, i.s("note").ifEmpty { null }).joinToString(", "), icon = "scissors", right = { if (i.n("stars") > 0) Stars(i.n("stars").toInt(), 13.dp); if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call ${i.s("name")}", pal.ac) { phone(c, i.s("phone")) } }) { edit = i } } }
            val p = of("care"); item("ph") { Head("My products", p.size.takeIf { it > 0 }) { IcoBtn("plus", "Add a product", pal.ink) { edit = Items.new("care", "opened" to today, "days" to "60") } } }; if (p.isEmpty()) item("pn") { Note2("Shampoo, razor, perfume. You are told before one is empty.") }; items(p.sortedBy { Men.empty(it) ?: LocalDate.MAX }, { it.id }) { i -> val e = Men.empty(i); val d = e?.let { ChronoUnit.DAYS.between(now, it).toInt() }; Card { Line2(i.s("name"), if (d == null) "" else if (d <= 0) "should be empty now" else "enough for about ${plural(d, "day")}", i.files, "spray-can", if (i.n("price") > 0) money(i.n("price")) else "", d != null && d <= 5, right = { IcoBtn("basket", "Put ${i.s("name")} on the grocery list", pal.ac) { Shop.add(listOf(Triple(i.s("name"), "", i.n("price")))); Store.toast = Store.Toast("On the grocery list") } }) { edit = i } } }
            val r = of("ready"); item("rh") { Head("Get ready for", r.size.takeIf { it > 0 }) { IcoBtn("plus", "Prepare for an occasion", pal.ink) { edit = Items.new("ready", "name" to "Interview", "date" to now.plusDays(1).toString()) } } }; if (r.isEmpty()) item("rn") { Note2("An interview, a wedding or Eid: haircut, suit, shoes and perfume on one list.") }; items(r.sortedBy { it.s("date") }, { it.id }) { i -> val n = i.l("done").size; Card { Line2(i.s("name"), listOfNotNull(i.d("date")?.let { dayName(it) }, if (n == Men.ready.size) "all ready" else "$n of ${Men.ready.size} ready").joinToString(", "), icon = "badge-check") { edit = i } } } }
        if (tab == "Health") { item("v") { Card { Row(Modifier.fillMaxWidth().clickable { nav.go("medical") }.padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("activity", 22.dp, Color(0xFFE5352B)); Column(Modifier.weight(1f)) { Txt("Weight, sleep, walk, blood pressure", 16.sp, FontWeight.Medium); Txt("Readings and medicines are in Medical", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }
            val k = of("check"); item("ch") { Head("Checkups", k.size.takeIf { it > 0 }) { IcoBtn("plus", "Add a checkup", pal.ink) { edit = Items.new("check", "date" to today) } } }; if (k.isEmpty()) item("cn") { Card { Txt("When was the last one? Write how often your doctor wants it, and you are reminded.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), lh = 20.sp); FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Men.checks.forEach { n -> Chip(n) { edit = Items.new("check", "name" to n) } } } } }
            items(k, { it.id }) { i -> val e = Men.check(i); val late = e != null && e < now; Card { Line2(i.s("name"), listOfNotNull(i.d("date")?.let { "last ${dayIn(it)}" }, e?.let { "next ${dayIn(it)}" }).joinToString(", ").ifEmpty { "Tap to fill in" }, i.files, "shield-check", hot = late, right = { Lnk("Done") { val o = i; Items.save(i.put("date", today)); Store.toast = Store.Toast("Noted for today") { Items.save(o) } } }) { edit = i } } }
            val u = of("quit"); item("qh") { Head("Stopped smoking") { if (u.isEmpty()) IcoBtn("plus", "Start counting", pal.ink) { edit = Items.new("quit", "name" to "Smoking", "date" to today) } } }; if (u.isEmpty()) item("qn") { Note2("Only if it is for you: count the days without a cigarette, and the money you kept.") }; items(u, { it.id }) { i -> val d = i.d("date")?.let { ChronoUnit.DAYS.between(it, now) } ?: 0; Card { Column(Modifier.fillMaxWidth().clickable { edit = i }.padding(horizontal = 16.dp, vertical = 8.dp)) { Row { Fact("Free for", plural(d.toInt(), "day"), Modifier.weight(1f)); if (i.n("cost") > 0) Fact("Money kept", money(d * i.n("cost")), Modifier.weight(1f)) } } } }
            item("doc") { Card { Txt("This part keeps your records. It gives no medical advice, and a worry belongs to a doctor.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } } }
        if (tab == "Private") { if (!Lock.on) first("Set a PIN first", "What you note here shows only behind your PIN: never in search, notifications, widgets or Todoist.", "Set a PIN") { nav.go("security") }
            else if (!asked) item("pin") { Card { Spacer(Modifier.height(14.dp)); PinPad("Enter your PIN", false, { if (Lock.check(it)) { asked = true; true } else false }); Spacer(Modifier.height(14.dp)) } }
            else { val l = of("solo").sortedByDescending { it.s("date") + it.s("time") }; val last = l.firstOrNull()?.d("date"); val mon = l.count { it.s("date").startsWith(today.take(7)) }; val pre = l.count { it.s("date").startsWith(now.minusMonths(1).toString().take(7)) }
                item("top") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Txt("Private log", 18.sp, FontWeight.SemiBold); Row(Modifier.padding(top = 8.dp)) { Fact("Last time", last?.let { d -> val n = ChronoUnit.DAYS.between(d, now).toInt(); if (n == 0) "Today" else if (n == 1) "Yesterday" else "${plural(n, "day")} ago" } ?: "Not yet", Modifier.weight(1.3f)); Fact("This month", "$mon", Modifier.weight(1f)); Fact("Last month", "$pre", Modifier.weight(1f)) }
                    Btn("Add now", Modifier.fillMaxWidth().padding(top = 12.dp)) { val n = Item(Store.id(), "solo", mapOf("date" to today, "time" to LocalTime.now().toString().take(5), "type" to "Self"), at = System.currentTimeMillis()); Items.save(n); Store.toast = Store.Toast("Noted") { more { x -> x.copy(items = x.items.filter { it.id != n.id }) } } }; Lnk("Add another day") { edit = Items.new("solo", "date" to today, "type" to "Self") } } } }
                items(l.take(60), { it.id }) { i -> Card { Line2(i.d("date")?.let(::dayName) ?: "", listOf(i.s("time").ifEmpty { null }?.let { clockText(LocalTime.parse(it)) }, i.s("type").ifEmpty { null }, i.s("note").ifEmpty { null }).filterNotNull().joinToString(", "), icon = "lock") { edit = i } } }
                item("more") { Card { Lnk("Period, pregnancy and other private dates", Modifier.padding(horizontal = 8.dp)) { nav.go("private") }; Txt("A backup file holds this log too. Keep it where only you can open it.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } } } } } }
@Composable private fun Note2(s: String) = Card { Txt(s, 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), lh = 20.sp) }
