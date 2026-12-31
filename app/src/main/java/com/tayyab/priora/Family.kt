@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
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

object Family { /** Age as people say it. */
    fun age(p: Person, now: LocalDate): String { val b = runCatching { LocalDate.parse(p.born) }.getOrNull() ?: return ""; val a = java.time.Period.between(b, now); return if (a.isNegative) "" else if (a.years >= 18) plural(a.years, "year") else listOf(a.years to "year", a.months to "month").filter { it.first > 0 }.joinToString(" ") { plural(it.first, it.second) }.ifEmpty { plural(a.days, "day") } }
    fun stars(l: List<Item>, who: String) = l.filter { it.kind == "star" && it.s("who") == who }.sumOf { it.n("n") }.toInt()
    /** The measurements in words, for the tailor. */
    fun words(i: Item, name: String): String = Kinds2["size"]!!.f.filter { it.k !in listOf("who", "note", "date") }.mapNotNull { f -> i.s(f.k).takeIf { it.isNotEmpty() }?.let { "${f.label}: ${it.replace("|", ", ")}" } }.joinToString("\n", "Measurements of $name" + (i.d("date")?.let { ", ${fmt(it, "d MMM yyyy")}" } ?: "") + " (inches)\n") + (if (i.s("note").isEmpty()) "" else "\nNote: ${i.s("note")}") }

@Composable fun FamilyPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); var add by remember { mutableStateOf<Person?>(null) }; add?.let { EditPerson(it, { add = null }) { id -> nav.go("member", id) } }
    Shell("Family", if (m.people.isEmpty()) "Sizes, tailor, school, moments" else plural(m.people.size, "person").replace("persons", "people"), nav, pad, { IcoBtn("plus", "Add a person", pal.onWall) { add = Person("", "") } }) {
        if (m.people.isEmpty()) first("Everyone at home, one card each", "Dress sizes for the tailor, and for children school, vaccines, moments and stars. Medical and birthdays use the same cards.", "Add a person") { add = Person("", if (m.people.isEmpty()) Store.db.name else "") }
        items(m.people, { it.id }) { p -> val size = m.items.filter { it.kind == "size" && it.s("who") == p.id }.mapNotNull { it.d("date") }.maxOrNull(); val late = p.kid && size != null && size.plusDays(90) <= now; val st = Family.stars(m.items, p.id); val ord = m.items.count { it.kind == "order" && it.s("who") == p.id && !it.on("done") }
            Card(Modifier.animateItem()) { Row(Modifier.fillMaxWidth().clickable { nav.go("member", p.id) }.padding(horizontal = 14.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.size(56.dp).background(pal.ac.copy(alpha = .13f), RoundedCornerShape(16.dp)), Alignment.Center) { Txt(p.icon, 30.sp, lh = 37.sp) }; Column(Modifier.weight(1f)) { Txt(p.name, 18.sp, FontWeight.SemiBold); Txt(listOfNotNull(Family.age(p, now).ifEmpty { null }, if (late) "time to measure again" else null, if (ord > 0) plural(ord, "suit") + " at the tailor" else null).joinToString(", ").ifEmpty { "Tap to fill in" }, 14.sp, c = if (late) Prio[1] else pal.mut) }; if (p.kid && st > 0) { Ico("star-on", 18.dp, Gold); Txt("$st", 16.sp, FontWeight.SemiBold) } } } }
        val o = m.items.filter { it.kind == "order" && !it.on("done") }.sortedBy { it.s("ready").ifEmpty { "9" } }; if (o.isNotEmpty()) { item("oh") { Head("At the tailor", o.size) }; items(o, { it.id }) { i -> Order(i, m) } } } }
@Composable private fun Order(i: Item, m: Extra) { var edit by remember { mutableStateOf(false) }; if (edit) EditItem(i, { edit = false }); val c = LocalContext.current; val now = LocalDate.now(); val late = !i.on("done") && i.d("ready")?.let { it < now } == true; val rest = i.n("cost") - i.n("paid")
    Card { Line2(Items.title(i), listOfNotNull(m.people.firstOrNull { it.id == i.s("who") }?.name, i.s("tailor").ifEmpty { null }, i.d("ready")?.let { if (i.on("done")) "collected" else "ready ${dayIn(it)}" }, if (rest > 0 && !i.on("done")) "${money(rest)} to pay" else null).joinToString(", "), i.files, "scissors", hot = late, right = { if (!i.on("done")) { if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call the tailor", pal.ac) { phone(c, i.s("phone")) }; Tick(false, pal.ac, "Collected, ${Items.title(i)}", 26.dp) { Items.save(i.put("done", "1")) } } }) { edit = true } } }

@Composable fun MemberPage(id: String, nav: Nav, pad: PaddingValues) { val m = Store.db.more; val p = m.people.firstOrNull { it.id == id }; if (p == null) { LaunchedEffect(id) { nav.back() }; return }; val c = LocalContext.current; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; var who by remember { mutableStateOf(false) }; var old by remember { mutableStateOf(false) }; var star by remember { mutableStateOf(false) }
    edit?.let { EditItem(it, { edit = null }, listOf("who")) }; if (who) EditPerson(p, { who = false }) {}; fun of(k: String) = m.items.filter { it.kind == k && it.s("who") == id }
    val sizes = of("size").sortedByDescending { it.s("date") }; val s = sizes.firstOrNull(); val st = Family.stars(m.items, id)
    if (star) Sheet("A star for ${p.name}", { star = false }) { listOf("Homework done", "Tidied the room", "Helped at home", "Prayed on time", "Was kind", "Read a book").forEach { w -> Option(w, false, "star") { star = false; val n = Item(Store.id(), "star", mapOf("who" to id, "n" to "1", "text" to w, "date" to now.toString()), at = System.currentTimeMillis()); Items.save(n); Store.toast = Store.Toast("Shabash, ${p.name}!") { more { x -> x.copy(items = x.items - n) } } } } }
    Shell(p.name, listOf(p.icon, Family.age(p, now)).filter { it.isNotEmpty() }.joinToString("  "), nav, pad, { IcoBtn("stethoscope", "Medical", pal.onWall) { nav.go("medical") }; IcoBtn("pencil", "Change ${p.name}", pal.onWall) { who = true } }) {
        if (p.kid) item("stars") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Ico("star-on", 30.dp, Gold); Digits("$st", 34.sp, pal.ink, Modifier.padding(start = 9.dp)); Txt(if (st >= 10) "Time for a reward" else "${10 - st} more to a reward", 15.sp, c = pal.mut, m = Modifier.weight(1f).padding(start = 12.dp)) }; Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { if (st >= 10) Btn2("Reward given", Modifier.weight(1f)) { val n = Item(Store.id(), "star", mapOf("who" to id, "n" to "-10", "text" to "Reward", "date" to now.toString())); Items.save(n); Store.toast = Store.Toast("10 stars used") { more { x -> x.copy(items = x.items - n) } } }; Btn("Give a star", Modifier.weight(1f)) { star = true } } } } }
        if (p.born.isNotEmpty() && Store.db.bigs.none { it.kind == "birthday" && it.date == p.born }) item("born") { Card { Lnk("Remind me of the birthday every year", Modifier.padding(horizontal = 8.dp)) { Store.edit { it.copy(bigs = it.bigs + Big(Store.id(), p.name, p.born, "birthday")) }; Store.toast = Store.Toast("Added to Dates") } } }
        item("sh") { Head("Sizes for the tailor") { IcoBtn("plus", "New measurements", pal.ink) { edit = (s ?: Item("", "size", mapOf("who" to id))).copy(id = "", files = s?.files.orEmpty()).put("date", now.toString()) } } }
        item("size") { Card { if (s == null) Txt("Measure once in inches, and send it to any tailor with one tap.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) else { val prev = sizes.getOrNull(1); Column(Modifier.fillMaxWidth().clickable { edit = s }.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("Measured ${s.d("date")?.let { fmt(it, "d MMM yyyy") } ?: ""}", 14.sp, c = pal.mut)
            Kinds2["size"]!!.f.filter { it.type == Is.NUM && s.s(it.k).isNotEmpty() }.chunked(3).forEach { r -> Row(Modifier.padding(top = 9.dp)) { r.forEach { f -> val d = if (prev == null || prev.n(f.k) == 0.0) 0.0 else s.n(f.k) - prev.n(f.k); Fact(f.label.replace("Shalwar or pant length", "Shalwar").replace("Kameez length", "Kameez"), s.s(f.k) + if (d == 0.0) "" else if (d > 0) " ↑" else " ↓", Modifier.weight(1f)) }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } }
            val style = Kinds2["size"]!!.f.filter { (it.type == Is.PICK || it.type == Is.MANY) && s.s(it.k).isNotEmpty() }.joinToString(", ") { "${it.label}: ${s.s(it.k).replace("|", " and ").lowercase()}" }; if (style.isNotEmpty()) Txt(style, 14.sp, c = pal.mut, m = Modifier.padding(top = 9.dp)) }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) { Btn("Send to the tailor", Modifier.weight(1f)) { val o = of("order").lastOrNull { it.s("phone").isNotEmpty() }; whatsapp(c, o?.s("phone").orEmpty(), Family.words(s, p.name)) }; if (sizes.size > 1) Btn2(if (old) "Hide older" else "Older", Modifier) { old = !old } } } } }
        if (old) items(sizes.drop(1), { it.id }) { i -> Card { Line2(Items.title(i), Kinds2["size"]!!.f.filter { it.type == Is.NUM && i.s(it.k).isNotEmpty() }.joinToString(", ") { "${it.label.lowercase()} ${i.s(it.k)}" }, icon = "ruler") { edit = i } } }
        section(this, m, id, "order", "Tailor's orders", "What you gave, the price, and when it is ready.", { edit = it }) { i, _ -> Order(i, m) }
        section(this, m, id, "brand", "Ready-made sizes", "Every brand cuts differently. Note what fits.", { edit = it }) { i, go -> Card { Line2(listOf(i.s("brand"), i.s("what").lowercase()).filter { it.isNotEmpty() }.joinToString(" "), i.s("note"), icon = "shirt", end = i.s("size"), go = go) } }
        if (p.kid) { section(this, m, id, "school", "School", "Fee day, exams, the teacher's number.", { edit = it }) { i, go -> Card { Line2(i.s("name"), listOfNotNull(i.s("cls").ifEmpty { null }, i.s("teacher").ifEmpty { null }, if (i.n("fee") > 0) "fee ${money(i.n("fee"))}" else null, i.d("exam")?.takeIf { it >= now }?.let { "exam ${dayIn(it)}" }).joinToString(", "), i.files, "graduation-cap", right = { if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call the school", pal.ac) { phone(c, i.s("phone")) } }, go = go) } }
            section(this, m, id, "vaccine", "Vaccines", "Copy the dates from the vaccine card.", { edit = it }) { i, go -> Card { Line2(i.s("name"), listOfNotNull(i.d("date")?.let { "given ${fmt(it, "d MMM yyyy")}" }, i.d("next")?.let { "next ${fmt(it, "d MMM yyyy")}" }).joinToString(", "), i.files, "syringe", go = go) } } }
        section(this, m, id, "moment", "Moments", "Small things you don't want to forget.", { edit = it }) { i, go -> Card { Column(Modifier.fillMaxWidth().clickable(onClick = go)) { if (i.files.any(Att::isPicture)) Pic(i.files, "sparkles", Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().height(190.dp), 700); Column(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { Txt(i.s("text"), 17.sp, FontWeight.Medium); i.d("date")?.let { Txt(fmt(it, "d MMMM yyyy") + (runCatching { LocalDate.parse(p.born) }.getOrNull()?.let { b -> Family.age(p.copy(born = b.toString()), it).let { a -> if (a.isEmpty()) "" else ", at $a" } } ?: ""), 14.sp, c = pal.mut) }; if (i.s("note").isNotEmpty()) Txt(i.s("note"), 15.sp, m = Modifier.padding(top = 4.dp)) } } } } } }
/** One kind of record of one person, with a button to add. */
private fun section(l: androidx.compose.foundation.lazy.LazyListScope, m: Extra, who: String, kind: String, title: String, none: String, edit: (Item) -> Unit, row: @Composable (Item, () -> Unit) -> Unit) { val x = m.items.filter { it.kind == kind && it.s("who") == who }.sortedByDescending { it.s("date").ifEmpty { it.s("ready") } + it.at }; l.item("h$kind") { Head(title, x.size.takeIf { it > 0 }) { IcoBtn("plus", "Add, $title", pal.ink) { edit(Items.new(kind, "who" to who).let { if (kind in listOf("moment", "vaccine")) it.put("date", LocalDate.now().toString()) else if (kind == "order") it.put("given", LocalDate.now().toString()) else it }) } } }
    if (x.isEmpty()) l.item("n$kind") { Card { Txt(none, 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) } }; l.items(x, { it.id }) { i -> row(i) { edit(i) } } }

// ---- papers ----
@Composable fun DocsPage(nav: Nav, pad: PaddingValues) = Gate("docs", "Documents", nav, pad, true) { val m = Store.db.more; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; val l = m.items.filter { it.kind == "doc" }.sortedBy { it.s("till").ifEmpty { "9" } }; val new = { edit = Items.new("doc") }
    Shell("Documents", "Only behind your PIN", nav, pad, { IcoBtn("camera", "Scan a paper", pal.onWall) { nav.go("scan") }; IcoBtn("plus", "Add a document", pal.onWall, on = new) }) {
        if (l.isEmpty()) first("Your papers, always with you", "Photos of CNIC, passport, licence, degrees and car papers. You are told a month before one runs out.", "Add a document", new)
        items(l, { it.id }) { i -> val d = i.d("till")?.let { ChronoUnit.DAYS.between(now, it) }; Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(m.people.firstOrNull { it.id == i.s("who") }?.name, d?.let { if (it < 0) "ran out ${fmt(i.d("till")!!, "d MMM yyyy")}" else "valid until ${fmt(i.d("till")!!, "d MMM yyyy")}" }).joinToString(", ").ifEmpty { i.s("type") }, i.files, "file-text", hot = d != null && d < 30) { edit = i } } }
        if (l.isNotEmpty()) item("note") { Card { Txt("A backup file holds these photos too. Keep it somewhere only you can open.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } } } }

// ---- loans ----
@Composable fun LoansPage(nav: Nav, pad: PaddingValues) = Gate("loans", "Loans", nav, pad) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var pay by remember { mutableStateOf<Item?>(null) }; val l = m.items.filter { it.kind == "loan" }; val open = l.filter { Items.left(it) > 0 }.sortedBy { it.s("due").ifEmpty { "9" } }; val inn = open.filter { it.s("way") != "I owe them" }.sumOf(Items::left); val out = open.filter { it.s("way") == "I owe them" }.sumOf(Items::left); val new = { edit = Items.new("loan", "way" to "They owe me", "date" to now.toString()) }
    pay?.let { i -> var v by remember { mutableStateOf(Items.left(i).toLong().toString()) }; Sheet("Paid back", { pay = null }) { Field(v, { v = it.filter(Char::isDigit).take(9) }, "Amount in Rs", Modifier.padding(horizontal = 20.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Number)); Btn("Save", Modifier.fillMaxWidth().padding(20.dp), (v.toDoubleOrNull() ?: 0.0) > 0) { Items.save(i.copy(log = i.log + Entry(now.toString(), v.toDouble()))); pay = null; Store.toast = Store.Toast("Saved") { Items.save(i) } } } }
    Shell("Loans", "Who owes whom", nav, pad, { IcoBtn("plus", "Add a loan", pal.onWall, on = new); PinMenu("loans", nav) }) {
        if (l.isEmpty()) first("Clear accounts, good friends", "Note what was lent and borrowed. Get reminded, and send a kind message when it is time.", "Add a loan", new) else item("sum") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Fact("Comes to you", money(inn), Modifier.weight(1f)); Fact("You pay back", money(out), Modifier.weight(1f)) } } }
        items(open, { it.id }) { i -> val mine = i.s("way") == "I owe them"; val late = i.d("due")?.let { it < now } == true; Card(Modifier.animateItem()) { Line2(i.s("name"), listOfNotNull(if (mine) "you owe" else "owes you", i.d("due")?.let { "by ${dayIn(it)}" }, i.s("note").ifEmpty { null }).joinToString(", "), i.files, "hand-coins", money(Items.left(i)), late) { edit = i }; Row(Modifier.padding(horizontal = 8.dp)) { Lnk("Paid back") { pay = i }; if (!mine) Lnk("Send a reminder") { whatsapp(c, i.s("phone"), "Assalam o Alaikum ${i.s("name")}, umeed hai aap khairiyat se hain. ${money(Items.left(i))} ki yaad-dihani thi" + (i.d("due")?.let { ", ${fmt(it, "d MMMM")} tak" } ?: "") + ". Jab asaani ho bata dein. Shukriya.") } } } }
        val done = l.filter { Items.left(it) <= 0 }; if (done.isNotEmpty()) { item("dh") { Head("Settled", done.size) }; items(done, { it.id }) { i -> Card { Line2(i.s("name"), "Settled ${i.log.lastOrNull()?.day?.let { fmt(LocalDate.parse(it), "d MMM yyyy") } ?: ""}", icon = "circle-check", end = money(i.n("sum"))) { edit = i } } } } } }
