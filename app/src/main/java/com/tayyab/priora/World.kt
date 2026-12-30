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
import java.time.ZoneId
import java.time.ZonedDateTime

/** The time elsewhere. */
object World { class City(val name: String, val land: String, val zone: String)
    val Cities = listOf(City("Makkah", "Saudi Arabia", "Asia/Riyadh"), City("Dubai", "UAE", "Asia/Dubai"), City("Doha", "Qatar", "Asia/Qatar"), City("Kuwait City", "Kuwait", "Asia/Kuwait"), City("Muscat", "Oman", "Asia/Muscat"), City("Manama", "Bahrain", "Asia/Bahrain"), City("Istanbul", "Türkiye", "Europe/Istanbul"), City("Tehran", "Iran", "Asia/Tehran"), City("Kabul", "Afghanistan", "Asia/Kabul"), City("Karachi", "Pakistan", "Asia/Karachi"), City("Delhi", "India", "Asia/Kolkata"), City("Dhaka", "Bangladesh", "Asia/Dhaka"), City("Beijing", "China", "Asia/Shanghai"), City("Hong Kong", "China", "Asia/Hong_Kong"), City("Singapore", "Singapore", "Asia/Singapore"), City("Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"), City("Bangkok", "Thailand", "Asia/Bangkok"), City("Jakarta", "Indonesia", "Asia/Jakarta"), City("Tokyo", "Japan", "Asia/Tokyo"), City("Seoul", "South Korea", "Asia/Seoul"), City("London", "United Kingdom", "Europe/London"), City("Berlin", "Germany", "Europe/Berlin"), City("Paris", "France", "Europe/Paris"), City("Rome", "Italy", "Europe/Rome"), City("Madrid", "Spain", "Europe/Madrid"), City("Athens", "Greece", "Europe/Athens"), City("Moscow", "Russia", "Europe/Moscow"), City("Cairo", "Egypt", "Africa/Cairo"), City("Lagos", "Nigeria", "Africa/Lagos"), City("Johannesburg", "South Africa", "Africa/Johannesburg"), City("New York", "USA", "America/New_York"), City("Chicago", "USA", "America/Chicago"), City("Houston", "USA", "America/Chicago"), City("Los Angeles", "USA", "America/Los_Angeles"), City("Toronto", "Canada", "America/Toronto"), City("Vancouver", "Canada", "America/Vancouver"), City("São Paulo", "Brazil", "America/Sao_Paulo"), City("Sydney", "Australia", "Australia/Sydney"), City("Perth", "Australia", "Australia/Perth"), City("Auckland", "New Zealand", "Pacific/Auckland"))
    const val KEY = "clock/cities"
    fun mine(): List<City> { val l = Items.find(KEY)?.l("on") ?: listOf("Makkah", "Dubai", "London", "New York"); return l.mapNotNull { n -> Cities.firstOrNull { it.name == n } } }
    fun flip(n: String) { val l = mine().map { it.name }; Items.save(Item(KEY, "clock", mapOf("on" to (if (n in l) l - n else l + n).joinToString("|").ifEmpty { "-" }))) }
    /** "3 h 30 min behind" of the phone's own time. */
    fun gap(at: ZonedDateTime, zone: String): String { val m = (at.withZoneSameInstant(ZoneId.of(zone)).offset.totalSeconds - at.offset.totalSeconds) / 60; val a = Math.abs(m); return if (m == 0) "Same time as here" else (if (a % 60 == 0) "${a / 60} h" else if (a < 60) "$a min" else "${a / 60} h ${a % 60} min") + if (m > 0) " ahead" else " behind" } }
@Composable fun WorldPage(nav: Nav, pad: PaddingValues) { val now = rememberNow(); val here = java.time.Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()); var pick by remember { mutableStateOf(false) }; var shift by rememberSaveable { mutableIntStateOf(0) }; val at = here.plusHours(shift.toLong()); val l = World.mine()
    if (pick) Sheet("Cities", { pick = false }) { val on = l.map { it.name }; World.Cities.sortedBy { if (it.name in on) 0 else 1 }.forEach { x -> Option("${x.name}, ${x.land}", x.name in on) { World.flip(x.name) } }; Btn("Done", Modifier.fillMaxWidth().padding(20.dp)) { pick = false } }
    Shell("World clock", "Here it is ${clockText(here.toLocalTime())}", nav, pad, { IcoBtn("plus", "Choose cities", pal.onWall) { pick = true } }) {
        item("s") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { Txt(if (shift == 0) "Now" else "When it is ${clockText(at.toLocalTime())} here", 17.sp, FontWeight.SemiBold); Row(verticalAlignment = Alignment.CenterVertically) { Lnk("1 h earlier") { shift = (shift - 1).coerceAtLeast(-24) }; Lnk("1 h later") { shift = (shift + 1).coerceAtMost(24) }; if (shift != 0) Lnk("Now") { shift = 0 } } } } }
        if (l.isEmpty()) item("no") { Empty("No city chosen", "Tap + and choose the cities you call or write to.") }
        items(l, { it.name }) { x -> val t = at.withZoneSameInstant(ZoneId.of(x.zone)); val day = ChronoUnit.DAYS.between(at.toLocalDate(), t.toLocalDate()); val light = t.hour in 6..18; Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico(if (light) "sun" else "moon", 24.dp, if (light) Gold else pal.mut); Column(Modifier.weight(1f)) { Txt(x.name, 17.sp, FontWeight.SemiBold); Txt(World.gap(at, x.zone) + if (day > 0L) ", tomorrow" else if (day < 0L) ", yesterday" else "", 14.sp, c = pal.mut) }; Digits(clockText(t.toLocalTime()), 24.sp, pal.ink) } } } } }

/** What life costs: how far a sum reaches in other countries, and the user's own month. */
object Living { class Land(val code: String, val name: String, val cur: String)
    val Lands = listOf(Land("PAK", "Pakistan", "PKR"), Land("SAU", "Saudi Arabia", "SAR"), Land("ARE", "UAE", "AED"), Land("QAT", "Qatar", "QAR"), Land("KWT", "Kuwait", "KWD"), Land("OMN", "Oman", "OMR"), Land("TUR", "Türkiye", "TRY"), Land("IND", "India", "INR"), Land("BGD", "Bangladesh", "BDT"), Land("CHN", "China", "CNY"), Land("MYS", "Malaysia", "MYR"), Land("GBR", "United Kingdom", "GBP"), Land("DEU", "Germany", "EUR"), Land("ITA", "Italy", "EUR"), Land("USA", "USA", "USD"), Land("CAN", "Canada", "CAD"), Land("AUS", "Australia", "AUD"), Land("JPN", "Japan", "JPY"))
    val url get() = "https://api.worldbank.org/v2/country/" + Lands.joinToString(";") { it.code } + "/indicator/PA.NUS.PRVT.PP?format=json&per_page=60&mrnev=1"
    /** Local money that buys what one dollar buys in the USA, and the year of it. */
    fun power(j: String): Map<String, Pair<Double, Int>> = runCatching { val a = org.json.JSONArray(j).getJSONArray(1); (0 until a.length()).mapNotNull { n -> val o = a.getJSONObject(n); if (o.isNull("value")) null else o.getString("countryiso3code") to (o.getDouble("value") to o.getString("date").toInt()) }.toMap() }.getOrDefault(emptyMap())
    /** Local money needed abroad for the life that [sum] pays for in Pakistan. */
    fun same(sum: Double, p: Map<String, Pair<Double, Int>>, to: Land): Double? { val a = p["PAK"]?.first ?: return null; val b = p[to.code]?.first ?: return null; return sum / a * b }
    /** What was paid for a thing in month [m], or the last month before it. */
    fun cost(i: Item, m: YearMonth): Double = i.log.filter { it.day <= m.toString() }.maxByOrNull { it.day }?.n ?: 0.0
    val Things = listOf("Rent", "Groceries", "Atta and rice", "Milk", "Meat and chicken", "Electricity", "Gas", "Petrol and transport", "School fees", "Mobile and internet", "Medicines") }
@Composable fun LivingPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; var tab by rememberSaveable { mutableStateOf("Abroad") }; var pow by remember { mutableStateOf<Map<String, Pair<Double, Int>>>(emptyMap()) }; var rate by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }; var busy by remember { mutableStateOf(true) }; var x by rememberSaveable { mutableStateOf("100000") }; val sum = x.toDoubleOrNull() ?: 0.0
    LaunchedEffect(Unit) { pow = Net.load(c, "ppp", Living.url, 24 * 30) { Living.power(it).size > 3 }?.let(Living::power) ?: emptyMap(); rate = Net.load(c, "rates", "https://open.er-api.com/v6/latest/USD", 12) { Rates.read(it) != null }?.let(Rates::read)?.first ?: emptyMap(); busy = false }
    val m = YearMonth.now(); val l = Items.of("cost"); var ask by remember { mutableStateOf<String?>(null) }; var new by remember { mutableStateOf(false) }
    fun put(name: String, n: Double) { val o = l.firstOrNull { it.s("name").equals(name, true) } ?: Item(Store.id(), "cost", mapOf("name" to name), at = System.currentTimeMillis()); Items.save(o.copy(log = o.log.filter { it.day != m.toString() } + Entry(m.toString(), n))) }
    ask?.let { n -> AskName(n, "What do you pay in ${fmt(m.atDay(1), "MMMM")}? Rs", { ask = null }) { s -> Calc.list(s).firstOrNull()?.let { put(n, it) } } }; if (new) AskName("Add something", "Such as Gym or Helper", { new = false }) { s -> if (s.isNotBlank()) ask = s.trim() }
    Shell("Cost of living", if (tab == "Abroad") "Pakistan and the world" else fmt(m.atDay(1), "MMMM yyyy"), nav, pad, { FavStar("living") }, { Segment(listOf("Abroad", "My month"), tab, Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) { tab = it } }) {
        if (tab == "Abroad") { item("in") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("What costs so much in Pakistan, Rs", 15.sp, c = pal.mut); Field(x, { s -> x = s.filter { it.isDigit() }.take(11) }, "100000", Modifier.padding(top = 6.dp), size = 22.sp, opt = KeyboardOptions(keyboardType = KeyboardType.Number)) } } }
            if (pow["PAK"] == null) item("w") { Empty(if (busy) "Getting the numbers" else "No numbers yet", if (busy) "One moment." else "Connect to the internet once. After that it works without.") } else {
                val rows = Living.Lands.drop(1).mapNotNull { a -> val v = Living.same(sum, pow, a) ?: return@mapNotNull null; Triple(a, v, if (a.cur in rate && "PKR" in rate) Rates.turn(v, a.cur, "PKR", rate) else null) }
                item("l") { Card { Txt("The same life costs there", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); rows.sortedBy { it.third ?: 0.0 }.forEach { (a, v, r) -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(a.name, 16.sp, FontWeight.Medium); if (r != null) Txt("at today's rate ${money(r)}", 13.sp, c = pal.mut) }; Column(horizontalAlignment = Alignment.End) { Txt("${Calc.num(v, 0)} ${a.cur}", 17.sp, FontWeight.SemiBold); if (r != null && sum > 0) Txt("${Calc.num(r / sum, 1)} times", 13.sp, c = pal.mut) } } } } }
                item("s") { Card { Txt("Price levels of the World Bank for household spending, ${pow["PAK"]!!.second}, as an average of the whole country. A big city costs more, and rent differs most.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), lh = 18.sp) } } } }
        else { val now = l.sumOf { Living.cost(it, m) }; val b4 = l.sumOf { Living.cost(it, m.minusMonths(1)) }; val first = l.flatMap { it.log }.minOfOrNull { it.day }?.let(YearMonth::parse) ?: m; val ms = generateSequence(maxOf(first, m.minusMonths(11))) { it.plusMonths(1) }.takeWhile { it <= m }.toList()
            item("t") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(money(now), 26.sp, FontWeight.SemiBold); Txt(if (b4 > 0 && first < m) (((now - b4) / b4 * 100).let { (if (it > 0) "+" else "") + Calc.num(it, 1) + "%" }) + " against last month" else "Your month in Rawalpindi or wherever you live", 14.sp, c = if (b4 > 0 && now > b4 && first < m) Prio[0] else pal.mut) }; if (ms.size > 2) Trend(ms.map { k -> l.sumOf { Living.cost(it, k) } }, Modifier.size(90.dp, 34.dp)) } } }
            item("c") { Card { val names = l.map { it.s("name") }; l.sortedByDescending { Living.cost(it, m) }.forEach { i -> val fresh = i.log.any { it.day == m.toString() }; Line2(i.s("name"), if (fresh) "written this month" else "from ${i.log.maxOfOrNull { it.day }?.let { fmt(YearMonth.parse(it).atDay(1), "MMMM") } ?: "before"}", icon = "receipt", end = money(Living.cost(i, m)), right = { IcoBtn("x", "Remove ${i.s("name")}", pal.mut) { Items.delete(i); Store.toast = Store.Toast("Removed") { Items.save(i) } } }) { ask = i.s("name") } }
                Txt(if (l.isEmpty()) "Tap what you pay for. Write it once a month and see how your own prices move." else "Add more", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), lh = 21.sp); FlowRow(Modifier.padding(horizontal = 14.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Living.Things.filter { t -> names.none { it.equals(t, true) } }.forEach { t -> Chip(t) { ask = t } }; Chip("Other", icon = "plus") { new = true } } } }
            item("e") { Card { Line2("Economy of Pakistan", "Inflation, dollar, growth by year", icon = "trending-up") { nav.go("economy") } } } } } }

/** All wazaif and daily habits of a week and a month on one page. */
object Daily { class Row(val p: Year.Plan, val days: List<Pair<LocalDate, Boolean?>>, val week: Pair<Int, Int>, val month: Pair<Int, Int>)
    private fun part(p: Year.Plan, a: LocalDate, b: LocalDate): Pair<Int, Int> { val x = maxOf(a, p.start); val y = minOf(b, p.end); if (y < x) return 0 to 0; return p.done.count { it in x..y } to ChronoUnit.DAYS.between(x, y).toInt() + 1 }
    /** The last seven days, where null is a day outside the plan. Today counts only once it is done. */
    fun rows(l: List<Year.Plan>, end: LocalDate, now: LocalDate): List<Row> = l.filter { it.start <= end && it.end >= end.minusDays(29) }.map { p -> val z = if (end == now && now !in p.done) end.minusDays(1) else end; Row(p, (6L downTo 0L).map { end.minusDays(it) }.map { d -> d to if (d !in p.start..p.end) null else d in p.done }, part(p, end.minusDays(6), z), part(p, end.minusDays(29), z)) }
    fun pct(l: List<Pair<Int, Int>>): Int { val n = l.sumOf { it.second }; return if (n == 0) 0 else l.sumOf { it.first } * 100 / n } }
@Composable fun DailyReport(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val db = Store.db; val now = LocalDate.now(); var back by rememberSaveable { mutableIntStateOf(0) }; val end = now.minusDays(back * 7L); val l = remember(db.tasks, db.habits, db.more, db.counters, end) { Daily.rows(Year.all(db, now), end, now) }; val w = Daily.pct(l.map { it.week }); val m = Daily.pct(l.map { it.month })
    fun short(s: String) = s.replace(Regex("^\\d+\\.\\s*"), "").replace(Regex("\\s*(?:·\\s*Start\\s.*|\\(Din[^)]*\\).*)$", RegexOption.IGNORE_CASE), "").ifBlank { s }
    Shell("Wazaif report", "${fmt(end.minusDays(6), "d MMM")} to ${fmt(end, "d MMM")}", nav, pad, { IcoBtn("chevron-left", "Week before", pal.onWall) { back++ }; if (back > 0) IcoBtn("chevron-right", "Next week", pal.onWall) { back-- } }) { if (l.isEmpty()) { item("no") { Empty("Nothing daily yet", "Daily tasks and habits come here by themselves.") }; return@Shell }
        item("top") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) { Dial(w / 100f, 92.dp, pal.ac, n = 36) { Txt("$w%", 21.sp, FontWeight.SemiBold) }; Column(Modifier.weight(1f)) { Txt("${l.sumOf { it.week.first }} of ${l.sumOf { it.week.second }} in seven days", 17.sp, FontWeight.SemiBold, lh = 23.sp); Txt("$m% in thirty days", 15.sp, c = pal.mut); l.count { it.week.second > 0 && it.week.first == it.week.second }.let { if (it > 0) Txt("$it complete this week", 15.sp, c = pal.ac) } } } } }
        item("l") { Card { Row(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) { Spacer(Modifier.weight(1f)); (6L downTo 0L).forEach { Txt(fmt(end.minusDays(it), "EEEEE"), 12.sp, c = pal.mut, m = Modifier.width(23.dp), center = true) } }
            l.sortedBy { if (it.week.second == 0) 2f else it.week.first / it.week.second.toFloat() }.forEach { r -> Row(Modifier.fillMaxWidth().clickable { nav.go("year", r.p.key) }.heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f).padding(end = 8.dp)) { Txt(short(r.p.name), 15.sp, FontWeight.Medium, max = 2, lh = 19.sp); Txt("${r.month.first} of ${r.month.second} in 30 days" + r.p.row(now).let { if (back == 0 && it > 1) ", $it in a row" else "" }, 13.sp, c = pal.mut) }
                r.days.forEach { (d, ok) -> Box(Modifier.width(23.dp), Alignment.Center) { Box(Modifier.size(17.dp).background(if (ok == true) pal.ac else if (ok == null) Color.Transparent else if (d == now) pal.soft else Prio[0].copy(alpha = .22f), CircleShape).semantics(true) { contentDescription = "${fmt(d, "d MMMM")}, ${if (ok == true) "done" else if (ok == null) "not in the plan" else "open"}" }, Alignment.Center) { if (ok == true) Ico("check", 11.dp, pal.onAc) } } } } } } }
        val miss = l.filter { it.week.first < it.week.second }.map { r -> r to r.days.filter { it.second == false && it.first < now }.map { fmt(it.first, "EEE") } }.filter { it.second.isNotEmpty() }; if (miss.isNotEmpty()) item("miss") { Card { Txt("Open days", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); miss.forEach { (r, d) -> Txt("${short(r.p.name)}: ${d.joinToString(", ")}", 15.sp, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), lh = 21.sp) }; Txt("Did you do one of them? Tap it above and tick the day.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } }
        item("send") { Card { Lnk("Send the report", Modifier.padding(horizontal = 8.dp)) { sendCard(c, "*Wazaif, ${fmt(end.minusDays(6), "d MMM")} to ${fmt(end, "d MMM yyyy")}*\n$w% this week, $m% in 30 days\n\n" + l.joinToString("\n") { "• ${short(it.p.name)}: ${it.week.first} of ${it.week.second}" }, emptyList()) } } } } }
