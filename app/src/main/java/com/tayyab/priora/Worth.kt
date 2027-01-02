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

/** Official values for tax, from the notifications of the FBR. Land and shops in rupees for one square foot. */
object Fbr { class Src(val name: String, val day: String, /** The building itself, a square foot: new, and older than five years. */ val built: Double, val old: Double)
    class Row(val area: String, val block: String, val home: Double, val shop: Double, val flat: Double, val src: Src)
    private val isb = Src("SRO 644(I)/2026", "2026-04-16", 2500.0, 1200.0); private val dha = Src("SRO 877(I)/2026", "2026-05-19", 735.0, 735.0); private val rwp = Src("SRO 1728(I)/2024", "2024-11-05", 0.0, 0.0); private val smart = Src("SRO 1812(I)/2024", "2024-11-13", 0.0, 0.0); private val att = Src("SRO 1680(I)/2024", "2024-11-01", 1000.0, 1000.0)
    /** Area|block|plot a square yard|shop plot a square yard|flat a square foot */
    private const val YARD = """E-7||225000||
F-6||210000||
F-7||210000||
F-8||200000||25000
F-10||175000||12500
F-11||160000||12500
F-14|Without possession|25000||
F-15|With possession|14000||
F-15|Without possession|12500||
G-6|G-6/1 and G-6/2|140000||
G-6|G-6/3 and G-6/4|180000||
G-7||120000||
G-8||120000||
G-9||130000||
G-10||125000||
G-11||125000||
G-13||70000||5600
G-14|G-14/1|31500||5600
G-14|G-14/2 and G-14/3|35000||5600
G-14|G-14/4|63000||5600
G-15|With possession|17500||2800
G-15|Without possession|7000||2800
G-16|With possession|10500||2800
G-16|Without possession|6000||2800
E-11|E-11/1 and E-11/2|70000||10000
E-11|E-11/3 and E-11/4|100000||10000
E-12||39200||
E-16|CDECHS|10500||
E-17|CDECHS|10500||
D-12||91000||10500
I-8||140000||10000
I-9||60000||
I-10||70000||
I-11||28000||
I-14||28000||
I-16||18900||
B-17 Multi Gardens|With possession|21000||4550
B-17 Multi Gardens|Without possession|10500||4550
C-14||21000||
C-15||17500||
C-16||14000||
Margalla Enclave||38500|45500|
Margalla Town||38500||
Bahria Enclave|Sectors A, B, C|35000||
Bahria Enclave|Other sectors|28000||
PWD Colony||35000||
Chak Shahzad||35000||
CDA Enclave|I|31500||
CDA Enclave|II|28000||
CDA Enclave|III|30800||
Park View City||24500|49000|5600
Margalla Orchard||21000|22050|
Zaraj Housing||17500|70000|
Naval Anchorage|With possession|17000|11710|
Naval Anchorage|Without possession|6800|6800|
Jinnah Garden|With possession|14000|28000|
Jinnah Garden|Without possession|8000|28000|
Gulberg Residencia|With possession|13300|63000|
Gulberg Residencia|Without possession|5000|63000|
Gulberg Greens|With possession|11200||
Gulberg Greens|Without possession|8000||
Gandhara City||10500||"""
    /** Area|block|plot a square foot|shop plot a square foot|source */
    private const val FOOT = """DHA Islamabad|Phase 1|2645|15427|dha
DHA Islamabad|Phase 2|2878|17677|dha
DHA Islamabad|Phase 2 Extension|778|5946|dha
DHA Islamabad|Phase 3|1011|5946|dha
DHA Islamabad|Phase 4|1322|5946|dha
DHA Islamabad|Phase 5|1478||dha
DHA Valley||466|3052|dha
Bahria Town|Phase 1 to 6|5510|16529|rwp
Bahria Town|Phase 7|3967|16759|rwp
Bahria Town|Phase 8|3085|13086|rwp
Askari||5950|20826|rwp
Chaklala Scheme 3|On the road|17355|35702|rwp
Chaklala Scheme 3|Away from the road|12000|22909|rwp
Chaklala Scheme 1 and 2|On the road|8871|16896|rwp
Chaklala Scheme 1 and 2|Away from the road|7434|14404|rwp
Westridge 1|On the road|13306|32948|rwp
Westridge 1|Away from the road|8828|18586|rwp
Chinar Valley||1707|2667|rwp
Capital Smart City||1555|2621|smart
Attock City|A Block|20202|36731|att
Attock City|A Block, away from the road|5510||att
Attock City|B Block|20202|36731|att
Attock City|B Block, away from the road|5510||att
Attock City|C Block|20202|40404|att
Attock City|C Block, away from the road|5510||att
Attock City|G Block|16529|31221|att
Attock City|G Block, away from the road|6061||att
Attock City|Pleader Line|20202|31221|att
Attock City|Civil Line, bus stop|18365|33058|att
Attock City|Civil Line, away from the road|7346||att
Attock City|Chhoi East|7346|16529|att
Al Fajar Town||2094|4224|att
Royal Garden Attock||2094|4224|att
Mehria Town||1910|3673|att
Behar Colony Attock||1469|3122|att
Sanjwal Town||1359|2755|att
Mehria Enclave||1047|2094|att
Alam Town||1047|2755|att"""
    private fun d(s: String) = s.toDoubleOrNull() ?: 0.0
    val Rows: List<Row> by lazy { YARD.trim().lines().map { l -> l.split("|").let { Row(it[0], it[1], d(it[2]) / 9, d(it[3]) / 9, d(it[4]), isb) } } + FOOT.trim().lines().map { l -> l.split("|").let { Row(it[0], it[1], d(it[2]), d(it[3]), 0.0, when (it[4]) { "dha" -> dha; "att" -> att; "smart" -> smart; else -> rwp }) } } }
    private val sector = Regex("^[B-I]-\\d{1,2}")
    fun key(s: String) = s.trim().uppercase().let { u -> sector.find(u)?.value ?: when { u.startsWith("DHA PHASE") || u == "DHA" -> "DHA ISLAMABAD"; u.startsWith("BAHRIA TOWN") || u == "BAHRIA" -> "BAHRIA TOWN"; u.startsWith("PARK VIEW") -> "PARK VIEW CITY"; u.startsWith("PWD") -> "PWD COLONY"; u.startsWith("GULBERG GREEN") -> "GULBERG GREENS"; else -> u } }
    fun of(area: String): List<Row> = key(area).let { k -> Rows.filter { key(it.area) == k } }
    /** The row for a block: the one named in it, or the only one there is. */
    fun row(area: String, block: String): Row? { val l = of(area); if (l.size == 1) return l[0]; val b = block.trim().lowercase().removePrefix("block ").trim(); if (b.isEmpty()) return null; return l.firstOrNull { it.block.equals(block.trim(), true) } ?: l.filter { r -> r.block.lowercase().let { it.startsWith(b + " ") || it.startsWith("$b,") || it == b } }.minByOrNull { it.block.length } }
}
/** What a plot or a house is worth: what the FBR says, and what the user heard. */
object Worth { val Sizes = mapOf("5 marla" to 5.0, "7 marla" to 7.0, "8 marla" to 8.0, "10 marla" to 10.0, "14 marla" to 14.0, "1 kanal" to 20.0)
    val Kinds = listOf("Plot sale" to "Plot", "House sale" to "House", "Flat sale" to "Flat", "Rent" to "Rent of a house")
    /** [low] and [high] hold what was heard, [exact] when it was heard for this very size. */
    class Guess(val mid: Double, val low: Double, val high: Double, val n: Int, val exact: Boolean, val inBlock: Boolean, val from: String, val to: String, val old: Boolean)
    private fun same(a: String, b: String) = a.trim().removePrefix("Block ").equals(b.trim().removePrefix("Block "), true)
    /** The rates of the block come first, then those of the whole society. The same size comes first, then other sizes by the marla. Rates of the last year come first. */
    fun guess(rates: List<Item>, block: String, what: String, marla: Double, now: LocalDate): Guess? { if (marla <= 0) return null; val all = rates.filter { it.s("for").ifEmpty { "Rent" } == what && it.n("price") > 0 && it.s("size") in Sizes }; val fresh = all.filter { it.d("date")?.let { d -> d > now.minusYears(1) } == true }; val base = fresh.ifEmpty { all }; if (base.isEmpty()) return null
        fun near(i: Item) = kotlin.math.abs(Sizes.getValue(i.s("size")) - marla) < .26
        val b = if (block.isBlank()) emptyList() else base.filter { same(it.s("block"), block) }; val (pool, inB) = if (b.isNotEmpty()) b to true else base to false; val e = pool.filter(::near); val use = e.ifEmpty { pool }; val v = use.map { if (e.isNotEmpty()) it.n("price") else it.n("price") / Sizes.getValue(it.s("size")) * marla }; val ds = use.map { it.s("date") }.filter { it.isNotEmpty() }
        return Guess(v.average(), v.min(), v.max(), v.size, e.isNotEmpty(), inB, ds.minOrNull() ?: "", ds.maxOrNull() ?: "", fresh.isEmpty()) }
    /** The official value: the land, and for a house what is built on it. */
    fun official(r: Fbr.Row, feet: Double, shop: Boolean, covered: Double, older: Boolean) = (if (shop) r.shop else r.home) * feet + covered * (if (older) r.src.old else r.src.built)
    /** Everything that has a name here, the user's own first. */
    fun areas(m: Extra): List<String> = (m.items.filter { it.kind == "society" }.map { it.s("name") } + House.Known.map { it.first } + Fbr.Rows.map { it.area } + Property.Sectors.filter { it.kind != "Official" && it.kind != "Park" }.map { it.name }).filter { it.isNotBlank() }.distinctBy(Fbr::key)
    fun society(m: Extra, area: String) = m.items.filter { it.kind == "society" }.let { l -> l.firstOrNull { it.s("name").equals(area, true) } ?: l.firstOrNull { Fbr.key(it.s("name")) == Fbr.key(area) } }
    fun blocks(m: Extra, area: String): List<String> { val s = society(m, area); return (Fbr.of(area).map { it.block } + m.items.filter { s != null && it.s("ref") == s.id }.mapNotNull { when (it.kind) { "block" -> it.s("name"); "rate" -> it.s("block"); else -> null } } + Property.Known.entries.firstOrNull { area.startsWith(it.key, true) }?.value.orEmpty().map { it.first }).filter { it.isNotBlank() }.distinctBy { it.lowercase().removePrefix("block ") } }
}
fun web(c: Context, q: String) { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))) }.onFailure { Store.toast = Store.Toast("There is no browser") } }

/** Choose the place and the size, and the value stands there. [at] is an area, or the id of a property. */
@Composable fun WorthPage(at: String, nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; val now = LocalDate.now(); val from = remember { Items.find(at) }; var area by rememberSaveable { mutableStateOf(from?.let { it.s(if (it.kind == "listing") "soc" else "name") } ?: at) }; var block by rememberSaveable { mutableStateOf(from?.takeIf { it.kind == "listing" }?.s("block") ?: "") }; var what by rememberSaveable { mutableStateOf(from?.takeIf { it.kind == "listing" }?.let { if (it.s("for") == "Rent") "Rent" else if (it.s("type") == "Plot") "Plot sale" else if (it.s("type") == "Flat") "Flat sale" else "House sale" } ?: "Plot sale") }; var size by rememberSaveable { mutableStateOf(from?.s("size")?.let { Worth.Sizes[it] }?.let { Calc.num(it, 2) } ?: "5") }; var unit by rememberSaveable { mutableStateOf("Marla") }; var feet by rememberSaveable { mutableStateOf("225") }; var built by rememberSaveable { mutableStateOf("") }; var older by rememberSaveable { mutableStateOf(false) }; var shop by rememberSaveable { mutableStateOf(false) }
    var pick by remember { mutableStateOf(area.isBlank()) }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }
    LaunchedEffect(area) { Worth.society(Store.db.more, area)?.s("marla")?.takeWhile { it.isDigit() || it == '.' }?.let { if (it.isNotEmpty()) feet = it } }
    if (pick) Sheet("Which area?", { pick = false; if (area.isBlank()) nav.back() }) { var q by remember { mutableStateOf("") }; Field(q, { q = it }, "Society or sector, such as G-13", Modifier.padding(horizontal = 20.dp)); val l = Worth.areas(m).filter { q.isBlank() || it.contains(q.trim(), true) }.sortedBy { !it.startsWith(q.trim(), true) }; FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { l.take(if (q.isBlank()) 120 else 24).forEach { n -> Chip(n, n == area) { area = n; block = ""; pick = false } }; if (q.isNotBlank() && l.none { it.equals(q.trim(), true) }) Chip("Use ${q.trim()}", icon = "plus") { area = q.trim(); block = ""; pick = false } } }
    val soc = Worth.society(m, area); val rates = if (soc == null) emptyList() else m.items.filter { it.kind == "rate" && it.s("ref") == soc.id }; val mar = feet.toDoubleOrNull() ?: 225.0; val sq = House.area(size.toDoubleOrNull() ?: 0.0, unit, mar).getValue("Sq ft"); val marla = sq / mar; val row = Fbr.row(area, block); val blocks = Worth.blocks(m, area); val g = Worth.guess(rates, block, what, marla, now); val cov = if (what == "House sale") built.toDoubleOrNull() ?: 0.0 else 0.0
    val flat = what == "Flat sale"; val fbr = row?.takeIf { what != "Rent" && (!shop || it.shop > 0) && (!flat || it.flat > 0) }?.let { if (flat) it.flat * sq else Worth.official(it, sq, shop, cov, older) }
    val sizeText = "$size ${unit.lowercase()}"; val place = listOf(block, area).filter { it.isNotBlank() }.joinToString(", ")
    val say = listOfNotNull("*$sizeText ${if (what == "Plot sale") "plot" else if (flat) "flat" else "house"}, $place*", g?.let { (if (what == "Rent") "Market rent: about ${money(Math.round(it.mid / 500) * 500.0)} a month" else "Market: about ${House.short(it.mid)}") + ", from ${plural(it.n, "rate")}" }, fbr?.let { "FBR value (for tax): ${House.short(it)}, ${row!!.src.name}" }).joinToString("\n")
    fun add() { val s = soc ?: Item(Store.id(), "society", mapOf("name" to area, "city" to House.city(area), "noc" to "To check"), at = System.currentTimeMillis()).also { Items.save(it) }; edit = Items.new("rate", "ref" to s.id, "for" to what, "size" to (Worth.Sizes.entries.firstOrNull { kotlin.math.abs(it.value - marla) < .26 }?.key ?: "5 marla"), "block" to block, "date" to now.toString()) }
    Shell("What is it worth?", "Choose the place and the size", nav, pad, { if (g != null || fbr != null) IcoBtn("send", "Send the value", pal.onWall) { sendCard(c, say, emptyList()) } }) {
        item("where") { Card { Row(Modifier.fillMaxWidth().clickable { pick = true }.padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("map-pinned", 23.dp, pal.ac); Column(Modifier.weight(1f)) { Txt("Area", 14.sp, c = pal.mut); Txt(area.ifEmpty { "Choose" }, 19.sp, FontWeight.SemiBold) }; Ico("chevron-right", 18.dp, pal.mut) }
            if (blocks.isNotEmpty()) FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { blocks.take(24).forEach { b -> Chip(b, b == block) { block = if (b == block) "" else b } } } } }
        item("what") { Card { FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Worth.Kinds.forEach { (k, n) -> Chip(n, k == what) { what = k } } }
            Row(Modifier.padding(horizontal = 14.dp, vertical = 5.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Field(size, { size = it.filter { x -> x.isDigit() || x == '.' }.take(7) }, "Size", Modifier.width(96.dp), 20.sp, opt = KeyboardOptions(keyboardType = KeyboardType.Decimal)); Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { listOf("Marla", "Kanal", "Sq yard", "Sq ft").forEach { Chip(it, it == unit) { unit = it } } } }
            FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Txt("One marla, sq ft", 14.sp, c = pal.mut, m = Modifier.padding(top = 9.dp)); listOf("225", "250", "272.25").forEach { Chip(it, it == feet) { feet = it } } }
            if (what == "House sale") { Field(built, { built = it.filter(Char::isDigit).take(6) }, "Covered area in sq ft, for the FBR value (optional)", Modifier.padding(horizontal = 14.dp, vertical = 5.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Number)); if (built.isNotEmpty()) Row(Modifier.padding(horizontal = 14.dp)) { Chip("Up to 5 years old", !older) { older = false }; Spacer(Modifier.width(8.dp)); Chip("Older", older) { older = true } } }
            if (what == "Plot sale" && Fbr.of(area).any { it.shop > 0 }) Row(Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) { Chip("Residential", !shop) { shop = false }; Spacer(Modifier.width(8.dp)); Chip("Commercial", shop) { shop = true } } } }
        item("market") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { val w = Color.White; Txt(if (shop) "Market, from rates you heard for homes" else "Market, from rates you heard", 15.sp, c = w.copy(alpha = .75f)); if (g == null) { Txt("No rate yet for $area", 20.sp, FontWeight.SemiBold, w, Modifier.padding(top = 4.dp)); Txt("Ask a dealer or look at two ads, and write the price. After that the value appears by itself, for every size.", 15.sp, c = w.copy(alpha = .8f), m = Modifier.padding(top = 5.dp), lh = 21.sp) } else { Txt(if (what == "Rent") money(Math.round(g.mid / 500) * 500.0) + " a month" else House.short(g.mid), 30.sp, FontWeight.SemiBold, Gold, Modifier.padding(top = 3.dp))
            Txt(listOfNotNull(if (g.n > 1) "${House.short(g.low)} to ${House.short(g.high)}" else "one rate only", if (g.inBlock) "this block" else if (block.isNotEmpty()) "whole society, none for this block" else null, if (!g.exact) "worked out from other sizes" else null).joinToString(", "), 15.sp, c = w.copy(alpha = .8f), m = Modifier.padding(top = 4.dp), lh = 21.sp); if (g.to.isNotEmpty()) Txt("Heard ${if (g.from == g.to) "" else fmt(LocalDate.parse(g.from), "MMM yyyy") + " to "}${fmt(LocalDate.parse(g.to), "d MMM yyyy")}" + if (g.old) ". Older than a year, ask again." else "", 14.sp, c = if (g.old) Gold else w.copy(alpha = .65f), m = Modifier.padding(top = 4.dp)) }
            Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(10.dp)) { Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(w.copy(alpha = .16f)).clickable { web(c, "$sizeText ${if (what == "Rent") "house for rent" else if (flat) "flat for sale" else if (what == "House sale") "house for sale" else "plot for sale"} $area ${House.city(area)} price") }, Alignment.Center) { Txt("See ads today", 15.sp, FontWeight.SemiBold, w) }; Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(w).clickable { add() }, Alignment.Center) { Txt("Add a rate", 15.sp, FontWeight.SemiBold, Color(0xFF17181B)) } } } }
        if (what != "Rent") item("fbr") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) { Txt("FBR value, for tax only", 14.sp, c = pal.mut); if (fbr != null) { Txt(House.short(fbr), 24.sp, FontWeight.SemiBold, m = Modifier.padding(top = 2.dp)); val a = if (shop) row!!.shop else row!!.home; Txt(if (flat) "${money(row.flat)} a square foot" else "${money(a * 9)} a square yard, ${money(a * mar)} a marla${if (cov > 0 && (if (older) row.src.old else row.src.built) > 0) ", plus the building" else ""}${if (row.flat > 0) ". A flat: ${money(row.flat)} a square foot" else ""}", 15.sp, m = Modifier.padding(top = 3.dp), lh = 21.sp); Txt("${row.src.name}, ${fmt(LocalDate.parse(row.src.day), "d MMMM yyyy")}${if (row.block.isNotEmpty()) ", ${row.block}" else ""}", 14.sp, c = pal.mut, m = Modifier.padding(top = 3.dp)) }
            else Txt(if (flat && row != null) "The list kept here has no flats for $area." else if (Fbr.of(area).isNotEmpty()) (if (block.isEmpty()) "Choose the block above." else "This block is not in the list kept here. Choose another one above.") else "$area is not in the list kept here. The FBR has it in its full table.", 16.sp, m = Modifier.padding(top = 3.dp), lh = 22.sp); Txt("Taken from a published copy of the FBR tables. The price on the market is usually different. Before a transfer check the newest table.", 13.sp, c = pal.mut, m = Modifier.padding(top = 7.dp), lh = 18.sp) }; Lnk("Open the FBR tables", Modifier.padding(horizontal = 8.dp)) { web(c, "FBR valuation of immovable properties ${House.city(area)} fbr.gov.pk") } } }
        if (rates.isNotEmpty()) { item("rh") { Head("Rates you heard here", rates.size) }; item("r") { Card { rates.sortedByDescending { it.s("date") }.take(12).forEach { x -> Line2("${x.s("size")}, ${x.s("for").lowercase()}", listOfNotNull(x.s("block").ifEmpty { null }, x.d("date")?.let { fmt(it, "d MMM yyyy") }, x.s("src").ifEmpty { null }).joinToString(", "), icon = "trending-up", end = House.short(x.n("price"))) { edit = x } } } } }
        if (soc != null) item("soc") { Card { Line2("About ${soc.s("name")}", "NOC, blocks, maps and your rating", icon = "map-pinned") { nav.go("society", soc.id) } } } } }
/** The value in two lines, on the page of a society or a property. */
@Composable fun WorthCard(i: Item, nav: Nav) { val m = Store.db.more; val lst = i.kind == "listing"; val area = i.s(if (lst) "soc" else "name"); if (area.isBlank()) return; val row = Fbr.row(area, if (lst) i.s("block") else ""); val size = Worth.Sizes[i.s("size")]; val soc = Worth.society(m, area); val g = if (!lst || size == null || soc == null) null else Worth.guess(m.items.filter { it.kind == "rate" && it.s("ref") == soc.id }, i.s("block"), if (i.s("for") == "Rent") "Rent" else if (i.s("type") == "Plot") "Plot sale" else if (i.s("type") == "Flat") "Flat sale" else "House sale", size, LocalDate.now())
    Card { Line2("What is it worth?", listOfNotNull(g?.let { "Market about ${House.short(it.mid)}" }, row?.let { if (lst && i.s("type") == "Flat") (if (it.flat > 0 && i.s("for") != "Rent") "FBR value ${House.short(it.flat * (size ?: 0.0) * 225)}" else null) else if (lst && size != null && i.s("for") != "Rent") "FBR land value ${House.short(it.home * size * 225)}" else "FBR ${money(it.home * 225)} a marla" }).joinToString(", ").ifEmpty { "Market and FBR value for every size" }, icon = "coins") { nav.go("worth", if (lst) i.id else area) } } }
