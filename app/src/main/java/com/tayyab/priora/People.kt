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

/** Doctors and dealers: the number, the user's own stars, and one tap to what Google says. */
object People { val Specs = listOf("General doctor", "Child doctor", "Women's doctor", "Heart", "Skin", "Teeth", "Eyes", "Ear, nose, throat", "Bones", "Stomach", "Sugar", "Mind", "Lab", "Pharmacy", "Hospital", "Other")
    fun sorted(l: List<Item>) = l.sortedWith(compareByDescending<Item> { it.on("mine") }.thenByDescending { it.n("stars") }.thenBy { it.s("name") })
    /** What to look for on Google Maps, so that the right one opens. */
    fun map(i: Item) = listOf(i.s("name"), i.s("firm").ifEmpty { i.s("place") }, i.s("city")).filter { it.isNotEmpty() }.joinToString(", ")
    fun look(s: String) = (if (s in listOf("Lab", "Pharmacy", "Hospital") || "doctor" in s) s else if (s == "Teeth") "Dentist" else if (s == "Mind") "Psychiatrist" else "$s specialist doctor") + " near me"
    fun line(i: Item) = listOfNotNull(i.s("spec").ifEmpty { null }, i.s("firm").ifEmpty { i.s("place") }.ifEmpty { null }, i.s("areas").ifEmpty { null }, i.s("city").ifEmpty { null }, if (i.n("g") > 0) "Google ${Calc.num(i.n("g"), 1)}" else null).joinToString(", ")
    /** Whether a dealer works in an area. */
    fun near(l: List<Item>, area: String) = Fbr.key(area).let { k -> if (k.isBlank()) emptyList() else l.filter { i -> Property.words(i.s("areas")).any { Fbr.key(it) == k } } } }
@Composable fun DoctorsPage(nav: Nav, pad: PaddingValues) = Gate("medical", "Doctors", nav, pad) { Directory("doctor", "Doctors", "Number, your rating, and Google's", "Who was good, and who was not?", "Name, hospital, number and your experience. Next time nobody has to ask around.", "Add a doctor", nav, pad) }
@Composable fun AgentsPage(nav: Nav, pad: PaddingValues) = Gate("house", "Dealers", nav, pad) { Directory("agent", "Dealers", "Who knows which area, and who keeps his word", "Which dealer is honest?", "Name, office, number, his areas and your experience. Dealers of an area stand beside its rates.", "Add a dealer", nav, pad) }
@Composable private fun Directory(kind: String, title: String, sub: String, ask: String, why: String, add: String, nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val all = People.sorted(Items.of(kind)); var q by rememberSaveable { mutableStateOf("") }; var f by rememberSaveable { mutableStateOf("") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) { n -> if (n.kind == "doctor") nav.go("doctor", n.id) } }; var open by remember { mutableStateOf("") }; Items.find(open)?.let { Person1(it, { edit = it; open = "" }) { open = "" } }
    val tags = all.map { it.s(if (kind == "doctor") "spec" else "city") }.filter { it.isNotEmpty() }.distinct(); val l = all.filter { i -> (f.isEmpty() || i.s("spec") == f || i.s("city") == f) && (q.isBlank() || q.trim().lowercase().split(" ").all { w -> i.v.values.any { w in it.lowercase() } }) }; val new = { edit = Items.new(kind, "city" to "Islamabad") }
    Shell(title, sub, nav, pad, { IcoBtn("plus", add, pal.onWall, on = new) }) { if (kind == "doctor") item("which") { Column { WhichDoctor(nav) } }; if (all.isEmpty()) first(ask, why, add, new)
        if (all.size > 4) item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Name, area or word", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear", pal.mut) { q = "" } } }
        if (tags.size > 1) item("tags") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { (listOf("") + tags).forEach { t -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(t.ifEmpty { "All" }, f == t) { f = t } } } } }
        if (all.isNotEmpty() && l.isEmpty()) item("no") { Empty("Nothing found", "Try another word.") }
        items(l, { it.id }) { i -> Card(Modifier.animateItem()) { Line2(i.s("name"), (if (i.on("mine")) "Our doctor. " else "") + People.line(i) + (if (kind == "doctor") Clinic.next(Store.db.more, i, LocalDate.now())?.let { ". Next ${dayIn(LocalDate.parse(it.next))}" } ?: "" else ""), icon = if (kind == "doctor") "stethoscope" else "user", right = { Rated(i); if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call ${i.s("name")}", pal.ac) { phone(c, i.s("phone")) } }) { if (kind == "doctor") nav.go("doctor", i.id) else open = i.id } } }
        item("g") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Find on Google Maps", 17.sp, FontWeight.SemiBold); Txt("Opens the map with Google's stars and reviews. Save the good one here.", 14.sp, c = pal.mut, lh = 19.sp) }; FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { if (kind == "doctor") People.Specs.dropLast(1).forEach { s -> Chip(s) { Ways.search(c, People.look(s)) } } else listOf("Islamabad", "Rawalpindi", "G-13 Islamabad", "B-17 Islamabad", "Attock", "Wah Cantt", "Kamra").forEach { s -> Chip(s) { Ways.search(c, "Property dealer $s") } } } } } } }
/** One person, with everything that can be done from here. */
@Composable private fun Person1(i: Item, change: () -> Unit, close: () -> Unit) { val c = LocalContext.current; val b = Modifier.padding(horizontal = 20.dp); Sheet(i.s("name"), close) { Txt(People.line(i), 16.sp, c = pal.mut, m = b, lh = 22.sp); listOfNotNull(i.s("time").ifEmpty { null }, if (i.s("fee").isEmpty()) null else if (i.kind == "doctor") "Fee ${money(i.n("fee"))}" else "Commission ${i.s("fee")}", i.l("good").joinToString(", ").ifEmpty { null }).forEach { Txt(it, 16.sp, m = b.padding(top = 4.dp)) }
    Txt("Your rating", 14.sp, c = pal.mut, m = b.padding(top = 12.dp)); Row(Modifier.padding(horizontal = 12.dp)) { Stars(i.n("stars").toInt(), 30.dp) { Items.save(i.put("stars", if (it == 0) "" else "$it")) } }; if (i.s("exp").isNotEmpty()) Txt(i.s("exp"), 16.sp, m = b.padding(top = 6.dp), lh = 23.sp)
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp), Arrangement.spacedBy(10.dp)) { if (i.s("phone").isNotEmpty()) { Btn("Call", Modifier.weight(1f)) { phone(c, i.s("phone")) }; Btn2("WhatsApp", Modifier.weight(1f)) { whatsapp(c, i.s("phone"), "") } } }; Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Google rating", Modifier.weight(1f)) { Ways.search(c, People.map(i)) }; Btn2("Change", Modifier.weight(1f), on = change) } } }

/** What a helper is to get for a month. In the log: "off" a day off, "advance" money given before, everything else money paid. */
object Wage { val Monthly = listOf("Maid", "Driver", "Milkman", "Gardener", "Dhobi")
    fun monthly(i: Item) = i.s("job") in Monthly
    class Bill(val pay: Double, val off: Int, val cut: Double, val advance: Double, val paid: Double) { val left get() = maxOf(0.0, pay - cut - advance - paid); /** More was given than the month is worth. */ val over get() = maxOf(0.0, advance + paid + cut - pay) }
    private fun of(i: Item, m: YearMonth) = i.log.filter { it.day.startsWith(m.toString()) }
    fun isOff(i: Item, d: LocalDate) = i.log.any { it.t == "off" && it.day == d.toString() }
    fun flip(i: Item, d: LocalDate) = if (isOff(i, d)) i.copy(log = i.log.filterNot { it.t == "off" && it.day == d.toString() }) else i.copy(log = i.log + Entry(d.toString(), 0.0, "off"))
    /** Days off above those allowed are cut, a day being the pay divided by the days of that month. */
    fun bill(i: Item, m: YearMonth): Bill { val l = of(i, m); val off = l.count { it.t == "off" }; val more = (off - i.n("free").toInt()).coerceAtLeast(0); val pay = i.n("pay"); return Bill(pay, off, if (i.on("cut")) Math.round(pay / m.lengthOfMonth() * more).toDouble() else 0.0, l.filter { it.t == "advance" }.sumOf { it.n }, l.filter { it.t != "off" && it.t != "advance" }.sumOf { it.n }) }
    /** Money belongs to the month that is open, also when it is given later. */
    fun give(i: Item, m: YearMonth, n: Double, t: String, now: LocalDate) = i.copy(log = i.log + Entry((if (YearMonth.from(now) == m) now else m.atEndOfMonth()).toString(), n, t))
    fun text(i: Item, m: YearMonth) = bill(i, m).let { b -> "*${i.s("name")}, ${fmt(m.atDay(1), "MMMM yyyy")}*\nTankhwah: ${money(b.pay)}" + (if (b.off > 0) "\nChhutti: ${b.off} din" else "") + (if (b.cut > 0) "\nKaati gayi raqam: ${money(b.cut)}" else "") + (if (b.advance > 0) "\nAdvance diya: ${money(b.advance)}" else "") + (if (b.paid > 0) "\nDe diye: ${money(b.paid)}" else "") + "\n*Baqi: ${money(b.left)}*" } }
@Composable fun HelpersPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val ym = YearMonth.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) { n -> nav.go("helper", n.id) } }; val l = m.items.filter { it.kind == "helper" }.sortedWith(compareByDescending<Item> { Wage.monthly(it) && it.n("pay") > 0 }.thenByDescending { it.n("stars") }.thenBy { it.s("name") }); val new = { edit = Items.new("helper") }; val staff = l.filter { Wage.monthly(it) && it.n("pay") > 0 }
    Shell("Helpers", "The right number, and the right pay", nav, pad, { IcoBtn("plus", "Add a helper", pal.onWall, on = new) }) { if (l.isEmpty()) first("Who fixed it last time?", "Plumber, electrician, maid, driver. Their number, what they take, and how good they were. For monthly help also days off and advance.", "Add a helper", new)
        if (staff.isNotEmpty()) item("sum") { val b = staff.map { Wage.bill(it, ym) }; Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) { Fact("To pay for ${fmt(ym.atDay(1), "MMMM")}", money(b.sumOf { it.left }), Modifier.weight(1.3f)); Fact("Given so far", money(b.sumOf { it.paid + it.advance }), Modifier.weight(1f)) } } }
        items(l, { it.id }) { i -> val b = if (Wage.monthly(i) && i.n("pay") > 0) Wage.bill(i, ym) else null; Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(i.s("job").ifEmpty { null }, if (b != null && b.off > 0) plural(b.off, "day") + " off" else null, if (b != null && b.advance > 0) "advance ${money(b.advance)}" else null, if (b == null && i.n("pay") > 0) money(i.n("pay")) else null, i.s("note").ifEmpty { null }).joinToString(", "), icon = "hard-hat", end = if (b == null) "" else if (b.left > 0) money(b.left) else "Paid", right = { if (b == null) Rated(i); if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call ${i.s("name")}", pal.ac) { phone(c, i.s("phone")) } }) { nav.go("helper", i.id) } } } } }
@Composable fun HelperPage(id: String, nav: Nav, pad: PaddingValues) { val i = Items.find(id); if (i == null) { LaunchedEffect(id) { nav.back() }; return }; val c = LocalContext.current; val now = LocalDate.now(); var ym by remember { mutableStateOf(YearMonth.from(now)) }; var edit by remember { mutableStateOf(false) }; if (edit) EditItem(i, { edit = false }); var ask by remember { mutableStateOf("") }; val mon = Wage.monthly(i); val b = Wage.bill(i, ym)
    if (ask.isNotEmpty()) AskName(if (ask == "advance") "Advance, Rs" else "Paid, Rs", if (mon && ask != "advance") "Such as ${b.left.toInt()}" else "Amount", { ask = "" }, if (ask == "paid" && mon && b.left > 0) "${b.left.toInt()}" else "") { s -> val n = s.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0; if (n > 0) Items.save(Wage.give(i, ym, n, if (ask == "advance") "advance" else "", now)) }
    Shell(i.s("name"), i.s("job").ifEmpty { "Helper" }, nav, pad, { if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call ${i.s("name")}", pal.onWall) { phone(c, i.s("phone")) }; IcoBtn("pencil", "Change", pal.onWall) { edit = true } }) {
        if (mon && i.n("pay") <= 0) first("What is the pay a month?", "Then the app counts days off and advance, and tells you what to pay.", "Write the pay") { edit = true }
        if (mon && i.n("pay") > 0) { item("bill") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { val w = Color.White; Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (b.left > 0) "To pay for ${fmt(ym.atDay(1), "MMMM yyyy")}" else "${fmt(ym.atDay(1), "MMMM yyyy")} is paid", 15.sp, c = w.copy(alpha = .8f), m = Modifier.weight(1f)); IcoBtn("chevron-left", "The month before", w) { ym = ym.minusMonths(1) }; if (ym < YearMonth.from(now)) IcoBtn("chevron-right", "The next month", w) { ym = ym.plusMonths(1) } }
            Txt(money(b.left), 32.sp, FontWeight.SemiBold, Gold); @Composable fun row(n: String, v: String) = Row(Modifier.padding(top = 7.dp)) { Txt(n, 15.sp, c = w.copy(alpha = .8f), m = Modifier.weight(1f)); Txt(v, 15.sp, FontWeight.Medium, w) }
            row("Pay a month", money(b.pay)); row("Days off" + if (i.n("free") > 0) ", ${i.n("free").toInt()} allowed" else "", "${b.off}"); if (b.cut > 0) row("Cut for more days off", "- ${money(b.cut)}"); if (b.advance > 0) row("Advance given", "- ${money(b.advance)}"); if (b.paid > 0) row("Paid", "- ${money(b.paid)}"); if (b.over > 0) Txt("${money(b.over)} was given too much. Take it off next month.", 15.sp, c = Gold, m = Modifier.padding(top = 8.dp), lh = 20.sp) } }
            item("do") { Card { Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { Btn2("Advance", Modifier.weight(1f)) { ask = "advance" }; Btn("Paid", Modifier.weight(1f)) { ask = "paid" } } } }
            item("days") { Card { Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { Txt("Tap a day off", 17.sp, FontWeight.SemiBold); Txt("Jis din nahi aaya, us din par tap karen.", 14.sp, c = pal.mut, m = Modifier.padding(bottom = 8.dp)); val lead = ym.atDay(1).dayOfWeek.value - 1; Row { listOf("M", "T", "W", "T", "F", "S", "S").forEach { Txt(it, 13.sp, c = pal.mut, m = Modifier.weight(1f), center = true) } }
                (1 - lead..ym.lengthOfMonth()).chunked(7).forEach { r -> Row(Modifier.padding(vertical = 2.dp)) { (r + List(7 - r.size) { 99 }).forEach { n -> if (n !in 1..ym.lengthOfMonth()) Spacer(Modifier.weight(1f)) else { val d = ym.atDay(n); val off = Wage.isOff(i, d); Box(Modifier.weight(1f).height(42.dp).padding(2.dp).clip(RoundedCornerShape(10.dp)).background(if (off) Prio[0].copy(alpha = .9f) else if (d == now) pal.ac.copy(alpha = .18f) else Color.Transparent).clickable(enabled = d <= now) { Items.save(Wage.flip(i, d)) }.semantics { contentDescription = (if (off) "Was off, " else "Came, ") + fmt(d, "d MMMM") }, Alignment.Center) { Txt("$n", 15.sp, if (off) FontWeight.SemiBold else FontWeight.Normal, if (off) Color.White else if (d > now) pal.mut else pal.ink) } } } } } } } }
            item("cut") { Card { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Cut the pay for more days off", 16.sp); Txt(if (i.n("free") > 0) "After ${plural(i.n("free").toInt(), "day")} a month" else "From the first day off", 14.sp, c = pal.mut) }; Onoff(i.on("cut")) { Items.save(i.put("cut", if (it) "1" else "")) } } } } }
        else if (!mon) item("do") { Card { Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { Btn("Write what you paid", Modifier.weight(1f)) { ask = "paid" } } } }
        item("about") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) { Txt("Your rating", 14.sp, c = pal.mut); Stars(i.n("stars").toInt(), 26.dp) { Items.save(i.put("stars", if (it == 0) "" else "$it")) }; if (i.s("note").isNotEmpty()) Txt(i.s("note"), 16.sp, m = Modifier.padding(top = 6.dp), lh = 22.sp) }; if (mon && i.n("pay") > 0) Line2("Send the account", "Days off, advance and what is left, on WhatsApp", icon = "send") { whatsapp(c, i.s("phone"), Wage.text(i, ym)) } } }
        val h = i.log.filter { it.t != "off" && it.n > 0 }.sortedByDescending { it.day }; if (h.isNotEmpty()) { item("hh") { Head("Money given", h.size) }; item("h") { Card { h.take(30).forEach { e -> Row(Modifier.padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(fmt(LocalDate.parse(e.day), "d MMM yyyy") + if (e.t == "advance") ", advance" else "", 15.sp, m = Modifier.weight(1f)); Txt(money(e.n), 16.sp, FontWeight.Medium); IcoBtn("x", "Delete this payment", pal.mut) { val o = i; Items.save(i.copy(log = i.log - e)); Store.toast = Store.Toast("Deleted") { Items.save(o) } } } } } } } } }
/** The stars in one sign, so that the name keeps its room. */
@Composable private fun Rated(i: Item) { val n = i.n("stars").toInt(); if (n > 0) Row(Modifier.semantics(true) { contentDescription = "$n of 5 stars" }, Arrangement.spacedBy(3.dp), Alignment.CenterVertically) { Ico("star-on", 15.dp, Gold); Txt("$n", 15.sp, FontWeight.SemiBold) } }
