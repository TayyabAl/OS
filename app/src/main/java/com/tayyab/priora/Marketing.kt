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

object Market { /** The offers of an event, the newest year first. */
    fun events(l: List<Item>): List<Pair<Pair<String, Int>, List<Item>>> = l.filter { it.s("event").isNotEmpty() }.groupBy { it.s("event") to Items.seen(it).year }.toList().sortedByDescending { x -> x.second.maxOf { Items.seen(it) } }
    fun mean(l: List<Item>): Int? = l.mapNotNull(Items::off).let { if (it.isEmpty()) null else Math.round(it.average()).toInt() }
    /** The offers as a page to read or send. */
    fun report(name: String, l: List<Item>): Memo { val b = StringBuilder(); mean(l)?.let { b.append("**${plural(l.size, "offer")}, $it% off on average**\n") }; l.groupBy { it.s("brand") }.toSortedMap().forEach { (n, x) -> b.append("## $n\n"); x.sortedByDescending { Items.off(it) ?: 0 }.forEach { i -> b.append("- ${i.s("what").ifEmpty { "Offer" }}" + (if (i.n("new") > 0) ", ${money(i.n("new"))}" else "") + (if (i.n("old") > 0) " (before ${money(i.n("old"))})" else "") + (Items.off(i)?.let { ", **$it% off**" } ?: "") + listOf(i.s("place"), i.s("shop")).filter { it.isNotEmpty() }.joinToString(", ").let { if (it.isEmpty()) "" else ", $it" } + ", ${fmt(Items.seen(i), "d MMM yyyy")}\n") } }
        return Memo("offers", name, b.toString().trimEnd(), files = l.flatMap { it.files }.filter(Att::isPicture).take(12)) } }

@Composable fun MarketPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Offers") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var brand by remember { mutableStateOf("") }; var day by remember { mutableStateOf(now) }; var month by remember { mutableStateOf(YearMonth.now()) }; var plan by remember { mutableStateOf(false) }; if (plan) PlannerSheet { plan = false }; var biz by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }; val firms = m.items.filter { it.kind == "biz" }; fun dye(i: Item) = Color(listOf(0xFF3569F0, 0xFFE5352B, 0xFF22A565, 0xFF8E6BFF, 0xFFE85BB4)[(firms.indexOfFirst { it.id == i.s("biz") }.coerceAtLeast(0)) % 5])
    val snap = rememberCamera { f -> edit = (if (tab == "Boards") Items.new("board", "city" to "Islamabad", "type" to "Digital SMD") else Items.new("offer", "from" to now.toString(), "place" to "Billboard")).copy(files = listOf(f)) }
    val new = { edit = when (tab) { "Offers" -> Items.new("offer", "from" to now.toString()); "Boards" -> Items.new("board", "city" to "Islamabad"); else -> Items.new("post", "date" to day.toString(), "state" to "Idea") } }
    Shell("Marketing", "Offers, billboards, content", nav, pad, { if (tab != "Calendar") IcoBtn("camera", "Quick note with a photo", pal.onWall, on = snap); IcoBtn("plus", "Add", pal.onWall, on = new) }, { Segment(listOf("Offers", "Boards", "Calendar"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it; brand = "" } }) {
        if (tab == "Offers") { val all = m.items.filter { it.kind == "offer" }; val brands = all.map { it.s("brand") }.filter { it.isNotEmpty() }.distinct().sorted(); val l = all.filter { brand.isEmpty() || it.s("brand") == brand }.sortedByDescending { Items.seen(it) }
            if (all.isEmpty()) first("See an offer? Keep it", "Take a photo of the board or shop, write the brand, done. Next year you know who gave what, and when they began.", "Take a photo", snap)
            Market.events(l).firstOrNull()?.let { (k, x) -> val d = Items.event(k.first, x.maxOf { Items.seen(it) }, now); val best = x.maxByOrNull { Items.off(it) ?: 0 }; item("ev") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Txt("${k.first} ${k.second}", 22.sp, FontWeight.SemiBold, Color.White); Txt(listOfNotNull(plural(x.size, "offer"), Market.mean(x)?.let { "$it% off on average" }).joinToString(", "), 15.sp, c = Color.White.copy(alpha = .75f)); if (best != null && Items.off(best) != null) Txt("Best: ${best.s("brand")} ${best.s("what")}, ${Items.off(best)}% off", 16.sp, FontWeight.Medium, Gold, Modifier.padding(top = 9.dp)); Txt("First seen ${fmt(x.minOf { Items.seen(it) }, "d MMMM")}" + (d?.let { ". Comes again about ${fmt(it, "d MMMM yyyy")}" } ?: ""), 14.sp, c = Color.White.copy(alpha = .75f), m = Modifier.padding(top = 6.dp)) } } }
            if (brands.size > 1) item("brands") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { brands.forEach { b -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(b, brand == b) { brand = if (brand == b) "" else b } } } } }
            (Market.events(l).map { (k, x) -> "${k.first} ${k.second}" to x } + listOf("Other offers" to l.filter { it.s("event").isEmpty() })).filter { it.second.isNotEmpty() }.forEach { (n, x) -> item("h$n") { Head(n, x.size) { IcoBtn("send", "Send $n as PDF", pal.ink) { runCatching { notePdf(c, Market.report(n, x)) }.onFailure { Store.toast = Store.Toast("The PDF could not be made") } } } }; items(x, { it.id }) { i -> val live = (i.d("to") ?: LocalDate.MIN) >= now; Card(Modifier.animateItem()) { Line2(listOf(i.s("brand"), i.s("what")).filter { it.isNotEmpty() }.joinToString(" "), listOfNotNull(if (i.n("new") > 0) money(i.n("new")) + (if (i.n("old") > 0) ", before ${money(i.n("old"))}" else "") else null, i.s("shop").ifEmpty { i.s("place") }.ifEmpty { null }, if (live) "until ${dayIn(i.d("to")!!)}" else null).joinToString(", "), i.files, "badge-percent", Items.off(i)?.let { "−$it%" } ?: "") { edit = i } } } } }
        if (tab == "Boards") { val l = m.items.filter { it.kind == "board" }.sortedWith(compareByDescending<Item> { it.on("want") }.thenByDescending { it.on("free") }.thenByDescending { it.n("stars") }); if (l.isEmpty()) first("Every board you pass", "A photo, the plaza, digital or printed, whose ad is on it, and the number of the agency.", "Take a photo", snap)
            items(l, { it.id }) { i -> Card(Modifier.animateItem()) { Line2(i.s("place"), listOfNotNull(if (i.on("want")) "You want this one" else null, i.s("type").ifEmpty { null }, i.s("size").ifEmpty { null }, if (i.on("free")) "empty now" else i.s("brand").ifEmpty { null }?.let { "$it is on it" }, if (i.n("rent") > 0) "${money(i.n("rent"))} a month" else null).joinToString(", "), i.files, "rectangle-horizontal", right = { if (i.s("phone").isNotEmpty()) IcoBtn("phone", "Call the agency", pal.ac) { phone(c, i.s("phone")) }; IcoBtn("map-pin", "Open ${i.s("place")} on the map", pal.mut) { Ways.search(c, i.s("geo").ifEmpty { "${i.s("place")}, ${i.s("city")}" }) } }) { edit = i }; if (i.n("stars") > 0) Stars(i.n("stars").toInt(), 14.dp, Modifier.padding(start = 79.dp, bottom = 4.dp)) } } }
        if (tab == "Calendar") { val l = m.items.filter { it.kind == "post" && (biz.isEmpty() || it.s("biz") == biz) }; item("plan") { Card { Row(Modifier.fillMaxWidth().clickable { plan = true }.padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("wand-sparkles", 23.dp, pal.ac); Column(Modifier.weight(1f)) { Txt("Plan my posts", 17.sp, FontWeight.SemiBold); Txt("What to post, on which day, with a caption", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }
            if (firms.size > 1) item("firms") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) { firms.forEach { f -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(f.s("name"), biz == f.id) { biz = if (biz == f.id) "" else f.id } } } } }
            item("res") { ResultCard(biz) }
            item("cal") { Card { Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt(fmt(month.atDay(1), "MMMM yyyy"), 18.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); IcoBtn("chevron-left", "The month before") { month = month.minusMonths(1) }; IcoBtn("chevron-right", "The month after") { month = month.plusMonths(1) } }
            Row(Modifier.padding(horizontal = 8.dp)) { listOf("M", "T", "W", "T", "F", "S", "S").forEach { Box(Modifier.weight(1f), Alignment.Center) { Txt(it, 13.sp, c = pal.mut) } } }; val a = month.atDay(1).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
            for (w in 0..5) { val f = a.plusDays(w * 7L); if (f > month.atEndOfMonth()) break; Row(Modifier.padding(horizontal = 8.dp)) { for (n in 0..6) { val d = f.plusDays(n.toLong()); val x = l.filter { it.s("date") == d.toString() }; Column(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(12.dp)).background(if (d == day) pal.ac else Color.Transparent).clickable { day = d }.semantics(true) { contentDescription = fmt(d, "d MMMM") + if (x.isEmpty()) "" else ", ${plural(x.size, "post")}" }, Arrangement.Center, Alignment.CenterHorizontally) { Txt("${d.dayOfMonth}", 15.sp, if (d == now) FontWeight.Bold else FontWeight.Normal, if (d == day) pal.onAc else if (YearMonth.from(d) != month) pal.mut.copy(alpha = .5f) else pal.ink); Row(Modifier.height(8.dp), Arrangement.spacedBy(3.dp)) { x.take(3).forEach { Box(Modifier.size(6.dp).background(if (d == day) pal.onAc else if (it.s("state") == "Posted") Color(0xFF22A565) else if (it.s("state") == "Ready") Color(0xFF3569F0) else if (firms.size > 1) dye(it) else Color(0xFFF08A00), CircleShape)) } } } } } } } }
            val x = l.filter { it.s("date") == day.toString() }.sortedBy { it.s("time") }; item("dh") { Head(dayName(day), x.size.takeIf { it > 0 }) { IcoBtn("plus", "Add a post on this day", pal.ink, on = new) } }; if (x.isEmpty()) item("dn") { Card { Txt("No post on this day. Tap + to plan one.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) } }
            items(x, { it.id }) { i -> Card(Modifier.animateItem()) { Line2(i.s("title"), listOfNotNull(i.s("type").ifEmpty { null }, firms.firstOrNull { it.id == i.s("biz") }?.s("name")?.takeIf { firms.size > 1 }, i.s("state").ifEmpty { null }, i.s("time").ifEmpty { null }?.let { clockText(LocalTime.parse(it)) }, i.l("on").joinToString(", ").ifEmpty { null }).joinToString(", "), i.files, "megaphone") { edit = i }; if (i.s("state") != "Posted") Row(Modifier.padding(horizontal = 8.dp)) { Lnk("Copy caption and share") { post(c, i) }; Lnk("It is posted") { Items.save(i.put("state", "Posted")); Store.toast = Store.Toast("Later, open it and write how many messages it brought") } } } }
            val idea = l.filter { it.d("date") == null }; if (idea.isNotEmpty()) { item("ih") { Head("Ideas without a day", idea.size) }; items(idea, { it.id }) { i -> Card { Line2(i.s("title"), i.s("text"), i.files, "megaphone") { edit = i } } } } } } }
private fun post(c: Context, i: Item) { val t = i.s("text").ifEmpty { i.s("title") }; c.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Caption", t)); val f = i.files.firstOrNull(); val s = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, t); if (f == null) s.type = "text/plain" else { val u = Att.uri(c, Att.file(f)); s.setType(if (Att.isPicture(f)) "image/*" else c.contentResolver.getType(u) ?: "*/*").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); s.clipData = android.content.ClipData.newRawUri("", u) }; runCatching { c.startActivity(Intent.createChooser(s, "Share the post")) }; Store.toast = Store.Toast("The caption is copied. Paste it if it is missing") }
