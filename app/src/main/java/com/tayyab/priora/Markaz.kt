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

private val ShopKinds = listOf("Clothes" to "👔", "Shoes" to "👞", "Food" to "🍽️", "Cafe" to "☕", "Grocery" to "🛒", "Pharmacy" to "💊", "Electronics" to "📱", "Home" to "🛋️", "Books" to "📚", "Tailor" to "🧵", "Repair" to "🔧", "Bank" to "🏦", "Fun" to "🎬", "Other" to "🏬")
private fun a(id: String, name: String, sub: String, kind: String = "Markaz", city: String = "Islamabad") = Area(id, name, sub, kind, city)
private val Areas = listOf(a("f6", "F-6 Markaz", "Super Market"), a("f7", "F-7 Markaz", "Jinnah Super"), a("f8", "F-8 Markaz", "Ayub Market"), a("f10", "F-10 Markaz", "Shops and restaurants"), a("f11", "F-11 Markaz", "Cafes and plazas"), a("g6", "G-6 Markaz", "Melody Market"), a("g7", "G-7 Markaz", "Sitara Market"), a("g8", "G-8 Markaz", "Near PIMS"), a("g9", "G-9 Markaz", "Karachi Company"), a("g10", "G-10 Markaz", "Everyday shopping"), a("g11", "G-11 Markaz", "Everyday shopping"), a("i8", "I-8 Markaz", "Plazas and food"), a("i10", "I-10 Markaz", "Everyday shopping"),
    a("centaurus", "The Centaurus", "Jinnah Avenue, F-8", "Mall"), a("safa", "Safa Gold Mall", "F-7 Markaz", "Mall"), a("giga", "Giga Mall", "GT Road, DHA Phase 2", "Mall"), a("blue", "Blue Area", "Jinnah Avenue", "Market"), a("aabpara", "Aabpara Market", "G-6", "Market"), a("kohsar", "Kohsar Market", "F-6/3", "Market"), a("itwar", "Itwar Bazaar", "H-9, Peshawar Morr", "Market"),
    a("saddar", "Saddar", "Bank Road, Adamjee Road", "Market", "Rawalpindi"), a("commercial", "Commercial Market", "Satellite Town", "Market", "Rawalpindi"), a("raja", "Raja Bazaar", "Low prices, everything", "Market", "Rawalpindi"), a("moti", "Moti Bazaar", "Women's clothes, bridal", "Market", "Rawalpindi"), a("jpark", "Jinnah Park", "Food and cinema", "Mall", "Rawalpindi"))
/** Shops named in public guides, as "area|kind|name". Shops move, so each can be corrected or removed. */
private val Known = listOf("f6|Clothes|Khaadi", "f6|Clothes|Bonanza", "f6|Food|Nando's", "f6|Food|American Steak House", "f6|Food|The Smokey Cauldron", "f6|Food|Khyber Dodai", "f6|Cafe|The Butler's Cafe", "f6|Cafe|Coffee Bean and Tea Leaf", "f6|Cafe|Chaaye Khana", "f6|Pharmacy|D. Watson", "f6|Grocery|Shams Store", "f7|Clothes|Junaid Jamshed", "f7|Clothes|Generation", "f7|Clothes|Nishat Linen", "f7|Clothes|Amir Adnan", "f7|Clothes|Levi's", "f7|Shoes|Hush Puppies", "f7|Shoes|Adidas", "f7|Food|Ox and Grill", "f7|Food|Chikachino", "f7|Food|Qishmisch", "f7|Cafe|Burn Out Cafe", "f7|Cafe|Roasters", "f7|Cafe|Sage Cafe", "f7|Home|ChenOne", "f7|Pharmacy|D. Watson", "f8|Pharmacy|D. Watson", "f10|Pharmacy|D. Watson", "f10|Food|Hot n Chilli", "f11|Grocery|Al-Fatah", "f11|Pharmacy|D. Watson", "f11|Pharmacy|Shaheen Chemist", "f11|Cafe|Burning Brownie", "f11|Cafe|Chaaye Khana", "f11|Cafe|Mocca", "f11|Cafe|Cafe Addiction", "g6|Grocery|Islamabad Cash and Carry", "g6|Grocery|Save Mart", "g6|Food|Melody Food Park", "g9|Grocery|Punjab Cash and Carry", "g9|Pharmacy|D. Watson", "i8|Grocery|Save Mart", "i8|Pharmacy|D. Watson", "i8|Cafe|Chaaye Khana", "i8|Cafe|Junkyard Cafe", "i10|Pharmacy|D. Watson", "blue|Food|Usmania Restaurant", "blue|Food|Khoka Khola", "blue|Pharmacy|D. Watson", "kohsar|Cafe|Street 1 Cafe", "centaurus|Clothes|Khaadi", "centaurus|Clothes|Sana Safinaz", "centaurus|Clothes|Nishat Linen", "centaurus|Clothes|Ego", "centaurus|Clothes|Alkaram", "centaurus|Food|KFC", "centaurus|Food|McDonald's", "centaurus|Food|Hardee's", "centaurus|Food|Pizza Hut", "centaurus|Grocery|Al-Fatah", "centaurus|Pharmacy|D. Watson", "giga|Grocery|Carrefour", "jpark|Food|McDonald's", "jpark|Fun|Cinepax", "saddar|Food|KFC", )
object Markaz { fun areas(m: Extra) = Areas + m.areas
    private val base = Known.map { val (a, k, n) = it.split("|"); Venue("$a/$n", n, k, a) }
    /** The ready-made shops with the user's changes on top, and the user's own. */
    fun all(m: Extra): List<Venue> { val by = m.venues.associateBy { it.id }; return (base.map { by[it.id] ?: it } + m.venues.filter { v -> base.none { it.id == v.id } }).filter { !it.gone } }
    fun put(v: Venue) = more { m -> m.copy(venues = m.venues.filter { it.id != v.id } + v) }
    fun mean(l: List<Venue>): Double? = l.filter { it.stars > 0 }.let { x -> if (x.isEmpty()) null else x.map { it.stars }.average() }
    fun icon(k: String) = ShopKinds.firstOrNull { it.first == k }?.second ?: "🏬"
    fun one(d: Double) = "%.1f".format(java.util.Locale.ROOT, d) }

@Composable fun MarkazPage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val c = LocalContext.current; var city by remember { mutableStateOf("Islamabad") }; var q by remember { mutableStateOf("") }; var kind by remember { mutableStateOf("") }; var edit by remember { mutableStateOf<Venue?>(null) }; var add by remember { mutableStateOf(false) }; edit?.let { EditVenue(it) { edit = null } }
    if (add) AskName("New market or mall", "Name", { add = false }) { n -> if (n.isNotBlank()) { val x = Area(Store.id(), n.trim(), "Added by you", if (n.contains("mall", true)) "Mall" else if (n.contains("markaz", true)) "Markaz" else "Market", city); more { it.copy(areas = it.areas + x) }; nav.go("area", x.id) } }
    val areas = Markaz.areas(m); val here = areas.filter { it.city == city }; val ids = here.map { it.id }.toSet(); val all = Markaz.all(m).filter { it.area in ids }; val any = q.isNotBlank() || kind.isNotEmpty(); val name = areas.associate { it.id to it.name }
    val hits = if (any) all.filter { (kind.isEmpty() || if (kind == "Favourites") it.fav else it.kind == kind) && (q.isBlank() || it.name.contains(q.trim(), true) || name[it.area].orEmpty().contains(q.trim(), true)) }.sortedWith(compareByDescending<Venue> { it.stars }.thenBy { it.name }) else emptyList(); val top = all.filter { it.stars >= 4 }.sortedByDescending { it.stars }.take(6)
    Column(Modifier.fillMaxSize()) { Hero("Markaz", "Markets, malls and their shops", pad.calculateTopPadding(), { nav.back() }) { IcoBtn("plus", "Add a market or mall", pal.onWall) { add = true } }; Segment(listOf("Islamabad", "Rawalpindi"), city, Modifier.padding(horizontal = 12.dp)) { city = it }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = pad.calculateBottomPadding())) {
            item("find") { Column { Row(Modifier.padding(horizontal = 12.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Search shops", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear search", pal.mut) { q = "" } }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) { (listOf("Favourites" to "❤️") + ShopKinds.filter { k -> all.any { it.kind == k.first } }).forEach { (k, e) -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip("$e $k", kind == k) { kind = if (kind == k) "" else k } } } } } }
            if (any) { if (hits.isEmpty()) item("no") { Empty("No shop found", "Open its market and add it there.") }; items(hits, { it.id }) { v -> Card(Modifier.animateItem()) { VenueRow(v, name[v.area]) { edit = v } } } }
            else { if (top.isNotEmpty()) { item("top") { Head("Your best") }; items(top, { "t" + it.id }) { v -> Card { VenueRow(v, name[v.area]) { edit = v } } } }
                listOf("Markaz", "Mall", "Market").forEach { k -> val l = here.filter { it.kind == k }; if (l.isNotEmpty()) { item(k) { Head(if (k == "Markaz") "Markaz" else k + "s", l.size) }; items(l.chunked(2), { it.first().id }) { r -> Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { r.forEach { x -> val s = all.filter { it.area == x.id }; val mean = Markaz.mean(s); Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { nav.go("area", x.id) }.padding(14.dp)) { Txt(x.name, 17.sp, FontWeight.SemiBold); Txt(x.sub, 14.sp, c = pal.mut, lh = 18.sp); Spacer(Modifier.weight(1f)); Row(Modifier.padding(top = 9.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { if (mean != null) { Ico("star-on", 15.dp, Gold); Txt(Markaz.one(mean), 14.sp, FontWeight.SemiBold) }; Txt(if (s.isEmpty()) "Add shops" else plural(s.size, "shop"), 14.sp, c = pal.mut) } } }; if (r.size == 1) Spacer(Modifier.weight(1f)) } } } } } } } }
@Composable private fun VenueRow(v: Venue, where: String?, go: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = go).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Txt(Markaz.icon(v.kind), 23.sp, lh = 29.sp); Column(Modifier.weight(1f)) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(v.name, 16.sp, FontWeight.Medium); if (v.fav) Ico("heart-on", 15.dp, Color(0xFFE5486B), label = "Favourite") }; listOfNotNull(where, v.note.ifEmpty { null }).joinToString(", ").let { if (it.isNotEmpty()) Txt(it, 14.sp, c = pal.mut, max = 2) } }; if (v.stars > 0) Stars(v.stars, 15.dp) else Txt("Rate", 14.sp, FontWeight.Medium, pal.ac) }
@Composable fun AreaPage(id: String, nav: Nav, pad: PaddingValues) { val m = Store.db.more; val x = Markaz.areas(m).firstOrNull { it.id == id }; if (x == null) { LaunchedEffect(id) { nav.back() }; return }; val c = LocalContext.current; val l = Markaz.all(m).filter { it.area == id }; var edit by remember { mutableStateOf<Venue?>(null) }; edit?.let { EditVenue(it) { edit = null } }; val new = { edit = Venue("", "", "Clothes", id) }; var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(listOf<String>()) }
    Column(Modifier.fillMaxSize()) { Hero(x.name, x.sub + (Markaz.mean(l)?.let { ", ${Markaz.one(it)} stars by you" } ?: ""), pad.calculateTopPadding(), { nav.back() }) { IcoBtn("map-pin", "Open on the map", pal.onWall) { Ways.search(c, "${x.name}, ${x.city}") }; IcoBtn("plus", "Add a shop", pal.onWall, on = new); if (m.areas.any { it.id == id }) IcoBtn("trash-2", "Delete this market", pal.onWall) { nav.back(); more { e -> e.copy(areas = e.areas - x) }; Store.toast = Store.Toast("Deleted") { more { e -> e.copy(areas = e.areas + x) } } } }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) { if (l.isEmpty()) item("none") { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("Which shops do you know here?", 18.sp, FontWeight.SemiBold); Txt("Add a shop, give it stars, and write what is good there.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn("Add a shop", Modifier.fillMaxWidth(), on = new) } } }
            ShopKinds.forEach { (k, e) -> val s = l.filter { it.kind == k }.sortedWith(compareByDescending<Venue> { it.stars }.thenBy { it.name }); if (s.isNotEmpty()) item(k) { Drop(k, plural(s.size, "shop"), k in open, { open = if (k in open) open - k else open + k }, { Txt(e, 23.sp, lh = 29.sp) }) { s.forEach { v -> key(v.id) { VenueRow(v, null) { edit = v } } }; Lnk("Add a shop here", Modifier.padding(horizontal = 8.dp)) { edit = Venue("", "", k, id) } } } }
            if (l.isNotEmpty() && m.areas.none { it.id == id }) item("src") { Card { Txt("The first shops come from public guides. If one has moved or closed, open it and remove it.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) } } } } }
@Composable private fun EditVenue(v: Venue, close: () -> Unit) { var x by remember { mutableStateOf(v) }; val c = LocalContext.current; val area = Markaz.areas(Store.db.more).firstOrNull { it.id == v.area }; Sheet(if (v.id.isEmpty()) "New shop" else v.name, close) { if (v.id.isEmpty()) Field(x.name, { x = x.copy(name = it) }, "Shop name", Modifier.padding(horizontal = 20.dp)); Txt("Your rating", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 8.dp)); Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) { Stars(x.stars, 32.dp, Modifier.weight(1f)) { x = x.copy(stars = it) }; IcoBtn(if (x.fav) "heart-on" else "heart", if (x.fav) "Not a favourite" else "Favourite", if (x.fav) Color(0xFFE5486B) else pal.ink) { x = x.copy(fav = !x.fav) } }
    Field(x.note, { x = x.copy(note = it) }, "What is good here? Prices, floor, timing", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), one = false); FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { ShopKinds.forEach { (k, e) -> Chip("$e $k", x.kind == k) { x = x.copy(kind = k) } } }
    if (v.id.isNotEmpty()) Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) { Btn2("Google stars", Modifier.weight(1f)) { Ways.search(c, "${v.name}, ${area?.name ?: ""}, ${area?.city ?: ""}") }; Btn2("Add to stops", Modifier.weight(1f)) { more { m -> m.copy(stops = m.stops + Stop(Store.id(), "${v.name}, ${area?.name ?: ""}")) }; close(); Store.toast = Store.Toast("Added to today's stops") } }
    Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (v.id.isNotEmpty()) Btn2("Remove", c = Prio[0]) { close(); Markaz.put(v.copy(gone = true)); Store.toast = Store.Toast("${v.name} removed") { Markaz.put(v) } }; Btn("Save", Modifier.weight(1f), x.name.isNotBlank()) { Markaz.put(x.copy(id = v.id.ifEmpty { Store.id() }, name = x.name.trim(), note = x.note.trim())); close() } } } }
