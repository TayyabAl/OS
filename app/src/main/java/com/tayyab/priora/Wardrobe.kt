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

private val Sorts = listOf("Shirt" to "👔", "T-shirt" to "👕", "Trousers" to "👖", "Shalwar kameez" to "🥼", "Suit" to "🤵", "Jacket" to "🧥", "Shoes" to "👞", "Watch" to "⌚", "Other" to "🧣")
val Uses = listOf("Everyday", "Office", "Interview", "Juma", "Wedding", "Gym")
private val Whole = listOf("Shalwar kameez", "Suit"); private val Tops = listOf("Shirt", "T-shirt")
object Wardrobe { fun icon(k: String) = Sorts.firstOrNull { it.first == k }?.second ?: "🧣"
    fun change(id: String, f: (Cloth) -> Cloth) = more { m -> m.copy(clothes = m.clothes.map { if (it.id == id) f(it) else it }) }
    fun rest(c: Cloth, now: LocalDate): Long = c.worn.maxOrNull()?.let { ChronoUnit.DAYS.between(LocalDate.parse(it), now) } ?: 400
    /** Clean clothes for a use, those that have hung longest first: either a whole dress, or a top with trousers, then shoes, and a jacket when it is [cold]. [n] asks for the next idea. */
    fun idea(l: List<Cloth>, use: String, now: LocalDate, cold: Boolean, n: Int = 0): List<Cloth> { val ok = l.filter { !it.wash && (use in it.use || it.use.isEmpty()) }.sortedWith(compareByDescending<Cloth> { rest(it, now) }.thenBy { it.id }); fun of(k: List<String>, i: Int) = ok.filter { it.kind in k }.let { if (it.isEmpty()) null else it[i % it.size] }
        val tops = ok.filter { it.kind in Tops }; val legs = ok.filter { it.kind == "Trousers" }; val sets = ok.filter { it.kind in Whole }.map { listOf(it) } + (if (legs.isEmpty()) emptyList() else tops.mapIndexed { i, t -> listOf(t, legs[i % legs.size]) }); if (sets.isEmpty()) return emptyList()
        val s = sets.sortedByDescending { x -> x.minOf { rest(it, now) } }.let { it[n % it.size] }; return s + listOfNotNull(if (cold && s.none { it.kind == "Suit" }) of(listOf("Jacket"), n) else null, of(listOf("Shoes"), n)) }
    fun wear(ids: List<String>, day: LocalDate) { val k = day.toString(); more { m -> val old = m.wear[k].orEmpty(); m.copy(wear = m.wear + (k to ids), clothes = m.clothes.map { c -> if (c.id in ids) c.copy(worn = (c.worn + k).distinct()) else if (c.id in old) c.copy(worn = c.worn - k) else c }) } } }

@Composable private fun Hang(c: Cloth, m: Modifier) { var i by remember(c.photo) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(c.photo) { i = if (c.photo.isEmpty()) null else withContext(Dispatchers.IO) { Att.picture(c.photo, 420) } }; Box(m.clip(RoundedCornerShape(13.dp)).background(if (c.color.isEmpty()) pal.soft else colorOf(c.color).copy(alpha = .3f)), Alignment.Center) { val p = i; if (p != null) Image(p, c.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Txt(Wardrobe.icon(c.kind), 38.sp, lh = 46.sp) } }
@Composable private fun Rack(l: List<Cloth>, on: (Cloth) -> Unit, picked: List<String> = emptyList()) = l.chunked(3).forEach { r -> Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) { r.forEach { c -> val y = c.id in picked; Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(if (y) pal.ac.copy(alpha = .3f) else if (LocalCard.current) pal.card else pal.soft).clickable { on(c) }.padding(7.dp)) { Box { Hang(c, Modifier.fillMaxWidth().aspectRatio(.88f)); if (c.wash) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).background(Color(0xFF3569F0), RoundedCornerShape(7.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) { Txt("Wash", 12.sp, FontWeight.SemiBold, Color.White) }; if (y) Box(Modifier.align(Alignment.Center).size(34.dp).background(pal.ac, CircleShape), Alignment.Center) { Ico("check", 20.dp, pal.onAc) } }; Txt(c.name, 14.sp, FontWeight.Medium, m = Modifier.padding(start = 3.dp, top = 6.dp), max = 2, lh = 18.sp); Txt(if (c.worn.isEmpty()) "Not worn yet" else Life.left(-Wardrobe.rest(c, LocalDate.now())), 13.sp, c = pal.mut, m = Modifier.padding(start = 3.dp), max = 1) } }; repeat(3 - r.size) { Spacer(Modifier.weight(1f)) } } }

@Composable fun WardrobePage(nav: Nav, pad: PaddingValues) { val m = Store.db.more; val now = LocalDate.now(); var tab by remember { mutableStateOf("Today") }; var edit by remember { mutableStateOf<Cloth?>(null) }; var out by remember { mutableStateOf<Outfit?>(null) }; edit?.let { EditCloth(it) { edit = null } }; out?.let { EditOutfit(it) { out = null } }; val new = { edit = Cloth("", "", "Shirt") }; val by = m.clothes.associateBy { it.id }
    Column(Modifier.fillMaxSize()) { Hero("Wardrobe", if (m.clothes.isEmpty()) "Know what to wear" else plural(m.clothes.size, "piece"), pad.calculateTopPadding(), { nav.back() }) { IcoBtn("plus", if (tab == "Outfits") "New outfit" else "Add clothes", pal.onWall) { if (tab == "Outfits" && m.clothes.isNotEmpty()) out = Outfit("", "", emptyList()) else new() } }; Segment(listOf("Today", "Clothes", "Outfits"), tab, Modifier.padding(horizontal = 12.dp)) { tab = it }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 6.dp)) { if (m.clothes.isEmpty()) Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("Hang up your first piece", 18.sp, FontWeight.SemiBold); Txt("Take a photo of each shirt, shalwar kameez, trousers and shoes. The app then suggests what to wear, and knows what hangs too long.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp)); Btn("Add clothes", Modifier.fillMaxWidth(), on = new) } }
            else when (tab) {
                "Today" -> { var use by remember { mutableStateOf(if (now.dayOfWeek.value == 5) "Juma" else "Everyday") }; var n by remember { mutableIntStateOf(0) }; val worn = m.wear[now.toString()].orEmpty().mapNotNull { by[it] }; val cold = now.monthValue in listOf(11, 12, 1, 2); val idea = remember(m.clothes, use, n) { Wardrobe.idea(m.clothes, use, now, cold, n) }
                    if (worn.isNotEmpty()) { Head("You wear today"); Rack(worn, { edit = it }); Card { Lnk("Change", Modifier.padding(horizontal = 8.dp)) { Wardrobe.wear(emptyList(), now) } } }
                    else { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) { Uses.forEach { u -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(u, use == u) { use = u; n = 0 } } } }
                        if (idea.isEmpty()) Empty("No set for $use yet", "Add a shalwar kameez or a suit, or a shirt with trousers. Things in the wash are left out.") else { Head("An idea for $use"); Rack(idea, { edit = it }); Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).background(pal.card, RoundedCornerShape(18.dp)).padding(12.dp), Arrangement.spacedBy(8.dp)) { Btn2("Another", Modifier.weight(1f), "refresh-cw") { n++ }; Btn("Wear this", Modifier.weight(1f)) { Wardrobe.wear(idea.map { it.id }, now); Store.toast = Store.Toast("Looking good") } } } }
                    val old = m.clothes.filter { Wardrobe.rest(it, now) in 60..399 }.sortedByDescending { Wardrobe.rest(it, now) }.take(3); if (old.isNotEmpty()) { Head("Not worn for two months"); Rack(old, { edit = it }) }
                    val past = m.wear.filter { it.key < now.toString() && it.value.isNotEmpty() }.toSortedMap().entries.reversed().take(7); if (past.isNotEmpty()) { Head("Last days"); Card { past.forEach { (d, ids) -> Row(Modifier.padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(10.dp)) { Txt(dayName(LocalDate.parse(d)), 14.sp, c = pal.mut, m = Modifier.width(96.dp)); Txt(ids.mapNotNull { by[it]?.name }.joinToString(", "), 15.sp, m = Modifier.weight(1f)) } } } } }
                "Clothes" -> { val w = m.clothes.count { it.wash }; if (w > 0) Card { Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt("${plural(w, "piece")} in the wash", 16.sp, m = Modifier.weight(1f)); Lnk("All clean") { more { x -> x.copy(clothes = x.clothes.map { it.copy(wash = false) }) } } } }; Sorts.forEach { (k, _) -> val l = m.clothes.filter { it.kind == k }; if (l.isNotEmpty()) { Head(k, l.size); Rack(l.sortedByDescending { Wardrobe.rest(it, now) }, { edit = it }) } } }
                else -> { if (m.outfits.isEmpty()) Empty("Put things together once", "Tap + to choose pieces that go well, such as your interview set."); m.outfits.forEach { o -> val l = o.items.mapNotNull { by[it] }; Head(o.name) { IcoBtn("pencil", "Change ${o.name}", pal.ink) { out = o } }; Rack(l, { edit = it }); Card { Lnk("Wear today", Modifier.padding(horizontal = 8.dp)) { Wardrobe.wear(o.items, now); tab = "Today" } } } } }
            Spacer(Modifier.height(pad.calculateBottomPadding())) } } }
@Composable private fun EditCloth(c: Cloth, close: () -> Unit) { var x by remember { mutableStateOf(c) }; var p by remember { mutableStateOf(if (c.price > 0) "${c.price.toInt()}" else "") }; val old = c.id.isNotEmpty(); Sheet(if (old) c.name else "New piece", close) { if (x.photo.isNotEmpty()) Hang(x, Modifier.padding(horizontal = 20.dp).size(150.dp, 170.dp)); Files(if (x.photo.isEmpty()) emptyList() else listOf(x.photo), { l -> val n = l.lastOrNull() ?: ""; if (n.isEmpty() || Att.isPicture(n)) x = x.copy(photo = n) else Store.toast = Store.Toast("Choose a picture") }, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
    Field(x.name, { x = x.copy(name = it) }, "Name, such as Blue shirt", Modifier.padding(horizontal = 20.dp)); FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Sorts.forEach { (k, e) -> Chip("$e $k", x.kind == k) { x = x.copy(kind = k) } } }
    Txt("Good for", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { Uses.forEach { u -> Chip(u, u in x.use) { x = x.copy(use = if (u in x.use) x.use - u else x.use + u) } } }
    FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), Arrangement.spacedBy(9.dp), Arrangement.spacedBy(9.dp)) { listOf("blue", "sky_blue", "teal", "green", "yellow", "orange", "red", "magenta", "violet", "taupe", "charcoal", "grey").filter { it in Colors }.forEach { k -> Box(Modifier.size(34.dp).clip(CircleShape).background(colorOf(k)).clickable(onClickLabel = k) { x = x.copy(color = if (x.color == k) "" else k) }, Alignment.Center) { if (x.color == k) Ico("check", 18.dp, onColor(colorOf(k))) } } }
    Field(p, { p = it.filter(Char::isDigit).take(7) }, "Price in Rs", Modifier.padding(horizontal = 20.dp, vertical = 8.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Number))
    if (old) { Txt("Worn ${plural(c.worn.size, "time")}" + (if (c.price > 0 && c.worn.isNotEmpty()) ", ${money(c.price / c.worn.size)} each time" else ""), 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) { Txt("In the wash", 16.sp, m = Modifier.weight(1f)); Onoff(x.wash) { x = x.copy(wash = it) } } }
    Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (old) Btn2("Delete", c = Prio[0]) { close(); val o = Store.db.more; more { m -> m.copy(clothes = m.clothes.filter { it.id != c.id }, outfits = m.outfits.map { it.copy(items = it.items - c.id) }.filter { it.items.isNotEmpty() }) }; Store.toast = Store.Toast("${c.name} deleted") { more { it.copy(clothes = o.clothes, outfits = o.outfits) } } }; Btn("Save", Modifier.weight(1f)) { val n = x.copy(id = c.id.ifEmpty { Store.id() }, name = x.name.trim().ifEmpty { x.kind }, price = p.toDoubleOrNull() ?: 0.0); more { m -> m.copy(clothes = if (old) m.clothes.map { if (it.id == n.id) n else it } else m.clothes + n) }; close() } } } }
@Composable private fun EditOutfit(o: Outfit, close: () -> Unit) { var x by remember { mutableStateOf(o) }; Sheet(if (o.id.isEmpty()) "New outfit" else "Change the outfit", close) { Field(x.name, { x = x.copy(name = it) }, "Name, such as Interview", Modifier.padding(horizontal = 20.dp, vertical = 6.dp)); Rack(Store.db.more.clothes.sortedBy { c -> Sorts.indexOfFirst { it.first == c.kind } }, { c -> x = x.copy(items = if (c.id in x.items) x.items - c.id else x.items + c.id) }, x.items)
    Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (o.id.isNotEmpty()) Btn2("Delete", c = Prio[0]) { close(); more { m -> m.copy(outfits = m.outfits.filter { it.id != o.id }) }; Store.toast = Store.Toast("Outfit deleted") { more { it.copy(outfits = it.outfits + o) } } }; Btn("Save", Modifier.weight(1f), x.items.isNotEmpty()) { val n = x.copy(id = o.id.ifEmpty { Store.id() }, name = x.name.trim().ifEmpty { "Outfit" }); more { m -> m.copy(outfits = m.outfits.filter { it.id != n.id } + n) }; close() } } } }
