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

/** One interchange or town on a road, and the places it is for. */
class Gate2(val name: String, val serves: List<String>)
class Road(val id: String, val title: String, val km: Int, val motor: Boolean, val gates: List<Gate2>)
class Drive(val road: Road, val on: Int, val off: Int) { val gates get() = if (on <= off) road.gates.subList(on, off + 1) else road.gates.subList(off, on + 1).reversed() }
/** The motorways and national highways of Pakistan, from published lists. Interchanges are in order. */
object Roads { private fun r(id: String, title: String, km: Int, s: String) = Road(id, title, km, id.startsWith("M"), s.split("|").map { x -> val p = x.split(":"); Gate2(p[0].trim(), p.getOrNull(1)?.split(",")?.map { it.trim() } ?: listOf(p[0].trim())) })
    val all = listOf(
        r("M-1", "Islamabad to Peshawar", 155, "Islamabad:Islamabad,Rawalpindi|Airport link:Islamabad Airport|Fateh Jang Road:Taxila,Wah Cantt|Hakla:Hakla|AWT and Sangjani:Sangjani|Brahma Bahtar:Brahma Bahtar|Burhan:Attock,Hasan Abdal|Hazara junction:Hazara junction|Ghazi:Ghazi,Lawrencepur|Chach:Chach,Hazro|Swabi:Swabi,Topi,Jehangira|Swat junction:Swat junction|Wali:Wali|Rashakai:Mardan,Risalpur|Nowshera:Nowshera|Charsadda:Charsadda|Peshawar Ring Road:Peshawar"),
        r("M-2", "Islamabad to Lahore", 375, "Islamabad:Islamabad,Rawalpindi|Thalian:Islamabad Airport|Chakri:Chakri|Neelah Dullah:Neelah Dullah|Balkasar:Chakwal,Talagang|Kallar Kahar:Kallar Kahar,Choa Saidan Shah,Katas Raj|Lilla:Lilla,Pind Dadan Khan|Bhera:Bhera|Salam:Salam,Bhalwal,Sargodha|Kot Momin:Kot Momin|Makhdoom:Makhdoom|Pindi Bhattian:Pindi Bhattian,Hafizabad|Sukheki:Sukheki|Khanqah Dogran:Khanqah Dogran|Hiran Minar:Hiran Minar|Sheikhupura:Sheikhupura|Kala Shah Kaku:Kala Shah Kaku|Faizpur:Faizpur|Babu Sabu:Lahore|Thokar Niaz Baig:Lahore"),
        r("M-3", "Lahore to Abdul Hakeem", 230, "Lahore junction:Lahore junction|Sharaqpur:Sharaqpur|Nankana Sahib:Nankana Sahib|Jaranwala:Jaranwala,Syedwala|Samundri:Samundri,Tandlianwala|Rajana:Rajana,Kamalia|Pir Mahal:Pir Mahal|Darkhana:Darkhana"),
        r("M-4", "Pindi Bhattian to Multan", 309, "Pindi Bhattian:Pindi Bhattian|Sangla Hill:Sangla Hill|Sahianwala:Chiniot,Faisalabad|Deptywala:Faisalabad|Kamalpur:Faisalabad|Aminpur:Aminpur|Painsra:Painsra|Gojra:Gojra|Toba Tek Singh:Toba Tek Singh,Jhang|Waryam Wala:Waryam Wala|Shorkot Cantt:Shorkot|M-3 junction:M-3 junction|Abdul Hakeem:Abdul Hakeem|Makhdoom Pur:Makhdoom Pur Pahoran|Kabirwala:Kabirwala|Shamkot:Khanewal|Shah Rukn-e-Alam:Multan,Vehari|Shah Shams Tabrez:Multan|Sher Shah:Multan"),
        r("M-5", "Multan to Sukkur", 392, "Sher Shah:Multan|Shujaabad:Shujaabad,Lodhran|Jalalpur Pirwala:Jalalpur Pirwala|Jhangra:Bahawalpur|Uch Sharif:Uch Sharif,Alipur|Tarinda Muhammad Panah:Tarinda Muhammad Panah|Zahir Pir:Zahir Pir,Khanpur|Rahim Yar Khan:Rahim Yar Khan|Guddu:Sadiqabad,Kashmore|Ghotki:Ghotki|Pano Aqil:Pano Aqil|Rohri:Sukkur,Rohri"),
        r("M-9", "Hyderabad to Karachi", 136, "Hyderabad:Hyderabad|Jamshoro:Jamshoro,Kotri|Loni Kot:Loni Kot|Thana Bula Khan:Thana Bula Khan|Nooriabad:Nooriabad|Kirthar:Kirthar|DHA City:DHA City Karachi|Bahria Town:Bahria Town Karachi|Dumba Goth:Dumba Goth|Malir:Karachi"),
        r("M-11", "Lahore to Sialkot", 89, "Kala Shah Kaku|Narang:Narang Mandi,Muridke|Eminabad:Kamoke,Gujranwala|Pasrur:Pasrur,Daska|Sialkot:Sialkot,Sambrial"),
        r("M-14", "Hakla to D.I. Khan", 285, "Hakla:Hakla|Fateh Jang:Fateh Jang|Pindi Gheb:Pindi Gheb|Tarap:Tarap|Daud Khel:Daud Khel|Mianwali:Mianwali|Yarik:Dera Ismail Khan"),
        r("M-15", "Hasan Abdal to Thakot", 180, "Burhan:Hazara junction|Haripur:Haripur|Havelian:Havelian|Abbottabad:Abbottabad|Mansehra:Mansehra|Battagram:Battagram|Thakot"),
        r("M-16", "Swat Motorway", 160, "Karnal Sher Khan:Swat junction|Ismaila:Ismaila|Bakhshali|Katlang:Katlang|Palai:Palai,Dargai|Chakdara:Chakdara,Malakand"),
        r("N-5", "Karachi to Torkham, the GT Road", 1819, "Karachi|Thatta|Hyderabad|Moro|Khairpur|Rohri:Sukkur,Rohri|Sadiqabad|Rahim Yar Khan|Bahawalpur|Multan|Khanewal|Sahiwal|Okara|Lahore|Gujranwala|Gujrat|Jhelum|Rawalpindi|Taxila:Taxila,Wah Cantt|Hasan Abdal|Attock|Nowshera|Peshawar|Torkham"),
        r("N-15", "Mansehra to Chilas, Babusar only in summer", 240, "Mansehra|Balakot|Kaghan|Naran|Babusar Top|Chilas"),
        r("N-25", "Karachi to Chaman", 813, "Karachi|Hub|Bela|Khuzdar|Kalat|Quetta|Chaman"),
        r("N-35", "Karakoram Highway", 1300, "Hasan Abdal|Haripur|Abbottabad|Mansehra|Battagram|Thakot|Besham|Dasu|Chilas|Gilgit|Hunza:Hunza,Karimabad,Aliabad|Passu|Sost|Khunjerab Pass"),
        r("N-45", "Nowshera to Chitral", 309, "Nowshera|Mardan|Malakand|Chakdara|Timergara|Dir|Chitral"),
        r("N-50", "D.I. Khan to Quetta", 531, "Dera Ismail Khan|Zhob|Qila Saifullah|Muslim Bagh|Kuchlak:Quetta,Kuchlak"),
        r("N-55", "Indus Highway", 1264, "Kotri|Jamshoro|Sehwan|Dadu|Larkana|Shikarpur|Kashmore|Rajanpur|Dera Ghazi Khan|Dera Ismail Khan|Lakki Marwat|Karak|Kohat|Peshawar"),
        r("N-65", "Sukkur to Quetta", 385, "Sukkur|Shikarpur|Jacobabad|Sibi|Quetta"),
        r("N-70", "Multan to Qila Saifullah", 447, "Multan|Muzaffargarh|Dera Ghazi Khan|Loralai|Qila Saifullah"),
        r("N-75", "Islamabad to Kohala", 90, "Islamabad:Islamabad,Rawalpindi|Barakahu|Murree|Kohala"),
        r("N-95", "Chakdara to Kalam", 135, "Chakdara|Mingora:Mingora,Swat,Saidu Sharif|Madyan|Bahrain|Kalam"))
    val closed = listOf("M-6 Sukkur to Hyderabad", "M-8 Ratodero to Gwadar, open in parts", "M-12 Sialkot to Kharian", "M-13 Kharian to Rawalpindi")
    /** Where one can change from road to road without a town between. */
    private val joins = listOf("M-1/Islamabad" to "M-2/Islamabad", "M-1/Hakla" to "M-14/Hakla", "M-1/Hazara junction" to "M-15/Burhan", "M-1/Swat junction" to "M-16/Karnal Sher Khan", "M-2/Pindi Bhattian" to "M-4/Pindi Bhattian", "M-2/Faizpur" to "M-3/Lahore junction", "M-2/Kala Shah Kaku" to "M-11/Kala Shah Kaku", "M-3/Darkhana" to "M-4/M-3 junction", "M-4/Sher Shah" to "M-5/Sher Shah")
    fun road(id: String) = all.firstOrNull { it.id == id }
    val inner = setOf("Hazara junction", "Swat junction", "M-3 junction", "Hakla", "Lahore junction")
    val places by lazy { all.flatMap { x -> x.gates.flatMap { it.serves } }.distinct().filter { it !in inner }.sorted() }
    private class Node(val r: Int, val g: Int)
    private val nodes by lazy { all.flatMapIndexed { i, x -> x.gates.indices.map { Node(i, it) } } }
    private val edges by lazy { val ix = HashMap<Pair<Int, Int>, Int>(); nodes.forEachIndexed { n, x -> ix[x.r to x.g] = n }; val e = Array(nodes.size) { ArrayList<Pair<Int, Double>>() }; fun both(a: Int, b: Int, w: Double) { e[a] += b to w; e[b] += a to w }
        all.forEachIndexed { i, x -> val w = x.km.toDouble() / (x.gates.size - 1) * (if (x.motor) 1.0 else if (x.id == "N-15") 3.0 else 1.6); for (g in 1 until x.gates.size) both(ix[i to g - 1]!!, ix[i to g]!!, w) }
        fun at(s: String): Int { val (a, b) = s.split("/"); val i = all.indexOfFirst { it.id == a }; return ix[i to all[i].gates.indexOfFirst { it.name == b }]!! }
        joins.forEach { (a, b) -> both(at(a), at(b), 4.0) }
        // Two roads that serve the same town meet through it, more slowly.
        nodes.indices.forEach { a -> for (b in a + 1 until nodes.size) if (nodes[a].r != nodes[b].r && gate(a).serves.any { it !in inner && it in gate(b).serves }) both(a, b, 45.0) }; e }
    private fun gate(n: Int) = nodes[n].let { all[it.r].gates[it.g] }
    /** Which roads to take between two places, and where to get on and off. */
    fun find(from: String, to: String): List<Drive> { fun at(s: String) = nodes.indices.filter { n -> gate(n).serves.any { it.equals(s.trim(), true) } }
        val a = at(from); val b = at(to).toSet(); if (a.isEmpty() || b.isEmpty() || from.trim().equals(to.trim(), true)) return emptyList()
        val d = DoubleArray(nodes.size) { Double.MAX_VALUE }; val p = IntArray(nodes.size) { -1 }; val done = BooleanArray(nodes.size); a.forEach { d[it] = 0.0 }; var end = -1
        while (true) { val n = nodes.indices.filter { !done[it] && d[it] < Double.MAX_VALUE }.minByOrNull { d[it] } ?: break; if (n in b) { end = n; break }; done[n] = true; edges[n].forEach { (m, w) -> if (d[n] + w < d[m]) { d[m] = d[n] + w; p[m] = n } } }
        if (end < 0) return emptyList(); val path = ArrayList<Int>(); var x = end; while (x >= 0) { path.add(0, x); x = p[x] }
        val o = ArrayList<Drive>(); var s = 0; for (i in 1..path.size) if (i == path.size || nodes[path[i]].r != nodes[path[s]].r) { if (i - 1 > s) o += Drive(all[nodes[path[s]].r], nodes[path[s]].g, nodes[path[i - 1]].g); s = i }; return o }
    fun tollId(d: Drive) = "toll/${d.road.id}/" + listOf(d.gates.first().name, d.gates.last().name).sorted().joinToString("/")
    fun toll(d: Drive) = Items.find(tollId(d))?.n("price") ?: 0.0
    fun dye(r: Road) = if (r.motor) Color(0xFF2B6CD4) else Color(0xFF1E8A4C) }

@Composable private fun Shield(r: Road) = Box(Modifier.size(62.dp, 32.dp).background(Roads.dye(r), RoundedCornerShape(8.dp)), Alignment.Center) { Txt(r.id, 15.sp, FontWeight.SemiBold, Color.White, max = 1) }
@Composable fun PlacePick(title: String, close: () -> Unit, set: (String) -> Unit) { var q by remember { mutableStateOf("") }; val l = Roads.places.filter { q.isBlank() || it.contains(q.trim(), true) }.sortedBy { !it.startsWith(q.trim(), true) }.take(if (q.isBlank()) 0 else 12); Sheet(title, close) { Field(q, { q = it }, "City or town", Modifier.padding(horizontal = 20.dp)); if (q.isBlank()) FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { listOf("Rawalpindi", "Islamabad", "Lahore", "Multan", "Peshawar", "Faisalabad", "Karachi", "Sialkot", "Murree", "Naran", "Swat", "Hunza").forEach { x -> Chip(x) { set(x); close() } } }; l.forEach { x -> Option(x, false, "map-pin") { set(x); close() } }; if (q.isNotBlank() && l.isEmpty()) Txt("Not on these roads. Try the nearest town.", 15.sp, c = pal.mut, m = Modifier.padding(20.dp)); Spacer(Modifier.height(16.dp)) } }
@Composable fun RoadsPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val m = Store.db.more; var from by rememberSaveable { mutableStateOf("Rawalpindi") }; var to by rememberSaveable { mutableStateOf("") }; var pick by remember { mutableStateOf("") }; var toll by remember { mutableStateOf<Drive?>(null) }; var open by rememberSaveable { mutableIntStateOf(-1) }
    if (pick == "from") PlacePick("From", { pick = "" }) { from = it }; if (pick == "to") PlacePick("To", { pick = "" }) { to = it }
    toll?.let { d -> AskName("Toll on ${d.road.id}", "Rupees, as on your receipt", { toll = null }, Roads.toll(d).takeIf { it > 0 }?.toLong()?.toString() ?: "") { v -> Items.save(Item(Roads.tollId(d), "toll", mapOf("price" to v.filter(Char::isDigit)), at = System.currentTimeMillis())) } }
    val way = remember(from, to) { if (to.isEmpty()) emptyList() else Roads.find(from, to) }
    Shell("Waypoint", "Motorways and interchanges", nav, pad, {}, { WayTabs(nav, "Highways") }) {
        item("go") { Card { listOf("From" to from, "To" to to).forEach { (n, v) -> Row(Modifier.fillMaxWidth().clickable { pick = n.lowercase() }.padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(n, 15.sp, c = pal.mut, m = Modifier.width(48.dp)); Txt(v.ifEmpty { "Which city?" }, 18.sp, FontWeight.SemiBold, if (v.isEmpty()) pal.ac else pal.ink, Modifier.weight(1f), 1); if (n == "From") IcoBtn("arrow-up-down", "Turn the way round", pal.ac) { if (to.isNotEmpty()) { val x = from; from = to; to = x } } } } } }
        if (to.isNotEmpty() && way.isEmpty()) item("no") { Card { Txt("No highway is needed between these two.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } }
        way.forEachIndexed { n, d -> item("d$n") { val g = d.gates; val t = Roads.toll(d); val ways = g.first().name to g.last().name; Card(Modifier.animateContentSize()) { Column(Modifier.fillMaxWidth().clickable { open = if (open == n) -1 else n }.padding(horizontal = 16.dp, vertical = 6.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Shield(d.road); Txt("Towards " + if (d.on < d.off) d.road.title.substringAfter(" to ").substringBefore(",") else d.road.title.substringBefore(" to "), 16.sp, FontWeight.Medium, m = Modifier.weight(1f), max = 2, lh = 21.sp); Ico(if (open == n) "chevron-up" else "chevron-down", 19.dp, pal.mut) }
            Txt("Get on at ${ways.first}", 16.sp, m = Modifier.padding(top = 9.dp)); if (open == n) g.drop(1).dropLast(1).forEach { x -> Txt(x.name + x.serves.filter { it != x.name && it !in Roads.inner }.joinToString(", ").let { if (it.isEmpty()) "" else ", for $it" }, 15.sp, c = pal.mut, m = Modifier.padding(start = 16.dp, top = 5.dp), lh = 20.sp) } else if (g.size > 2) Txt("${g.size - 2} exits you pass", 14.sp, c = pal.mut, m = Modifier.padding(start = 16.dp, top = 3.dp)); Txt(if (n < way.lastIndex) "Change to ${way[n + 1].road.id} at ${ways.second}" else "Exit at ${ways.second}" + (if (ways.second.equals(to, true)) "" else ", for $to"), 16.sp, FontWeight.SemiBold, pal.ac, Modifier.padding(top = 5.dp)) }; Lnk(if (t > 0) "Toll ${money(t)}" else "Write the toll", Modifier.padding(horizontal = 8.dp)) { toll = d } } } }
        if (way.isNotEmpty()) item("map") { val t = way.sumOf(Roads::toll); Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { if (t > 0) Txt("Toll so far noted: ${money(t)}", 16.sp, FontWeight.SemiBold, m = Modifier.padding(bottom = 8.dp)); Btn("Time and traffic in Google Maps", Modifier.fillMaxWidth()) { Ways.open(c, Ways.url(listOf(from, to), "Pakistan", "driving")) } } } }
        item("h") { Head("Motorways") }; items(Roads.all.filter { it.motor }, { it.id }) { x -> RoadRow(x, nav) }; item("nh") { Head("National highways") }; items(Roads.all.filter { !it.motor }, { it.id }) { x -> RoadRow(x, nav) }
        item("closed") { Card { Txt("Not open yet, or only in parts: ${Roads.closed.joinToString("; ")}. Exits and names can change. Look at the road signs.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp), lh = 19.sp) } } } }
@Composable private fun RoadRow(x: Road, nav: Nav) = Card { Row(Modifier.fillMaxWidth().clickable { nav.go("road", x.id) }.padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Shield(x); Column(Modifier.weight(1f)) { Txt(x.title, 16.sp, FontWeight.Medium, max = 2, lh = 21.sp); Txt("${x.km} km", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } }
@Composable fun RoadPage(id: String, nav: Nav, pad: PaddingValues) { val x = Roads.road(id); if (x == null) { LaunchedEffect(id) { nav.back() }; return }; val c = LocalContext.current; Shell(x.id, "${x.title}, ${x.km} km", nav, pad) { item("l") { Card { x.gates.forEachIndexed { i, g -> Row(Modifier.fillMaxWidth().clickable { Ways.search(c, "${g.name} ${if (x.motor) "interchange ${x.id}" else ""}, Pakistan") }.height(IntrinsicSize.Min).heightIn(min = 48.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Box(Modifier.width(16.dp).fillMaxHeight(), Alignment.Center) { Box(Modifier.width(4.dp).fillMaxHeight().background(Roads.dye(x))); Box(Modifier.size(if (i == 0 || i == x.gates.lastIndex) 16.dp else 11.dp).background(Roads.dye(x), CircleShape)) }
    Column(Modifier.weight(1f).padding(vertical = 7.dp)) { Txt(g.name, 16.sp, FontWeight.Medium); val s = g.serves.filter { it != g.name }; if (s.isNotEmpty()) Txt("For ${s.joinToString(", ")}", 14.sp, c = pal.mut) } } } } }; item("n") { Card { Txt(if (x.motor) "The main exits in their order. Tap one to see it on the map." else "The main towns in their order. Tap one to see it on the map.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) } } } }
