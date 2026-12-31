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

import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.lazy.LazyListScope

/** Parts that belong together stand under one card, each on its own tab. What was saved stays where it was. */
object Twins { class One(val id: String, val title: String, val tabs: List<Pair<String, String>>)
    val All = listOf(One("food", "Food", listOf("food" to "Today", "meals" to "Meal plan", "taste" to "Eating out")), One("cleaning", "Home care", listOf("cleaning" to "Cleaning", "laundry" to "Laundry", "helpers" to "Helpers")), One("trips", "Trips", listOf("trips" to "Trips", "stays" to "Stays", "memories" to "Memories")), One("market", "Marketing", listOf("market" to "Offers and posts", "reputation" to "Reviews")))
    class Old(val name: String, val icon: String, val up: String)
    /** The cards of earlier versions, and the card that holds them now. */
    val Olds = mapOf("meals" to Old("Meals", "cooking-pot", "food"), "taste" to Old("Food diary", "coffee", "food"), "laundry" to Old("Laundry", "washing-machine", "cleaning"), "helpers" to Old("Helpers", "hard-hat", "cleaning"), "stays" to Old("Stays", "bed", "trips"), "memories" to Old("Memories", "images", "trips"), "reputation" to Old("Reputation", "star", "market"), "private" to Old("Private", "lock", "life"), "here" to Old("My area", "map-pin", "ways"), "counters" to Old("Counters", "hash", "counters"))
    fun of(route: String) = All.firstOrNull { t -> t.tabs.any { it.first == route } }
    fun up(id: String) = Olds[id]?.up ?: id
    /** Favourites follow their part. A card that was hidden comes back when something in it was in use. */
    fun tidy(x: Extra): Extra { val kids = Olds.filter { it.value.up != it.key }.entries.groupBy({ it.value.up }, { it.key }); val back = kids.filter { (p, l) -> p in x.hidden && l.any { it !in x.hidden } }.keys
        return x.copy(favs = x.favs.map(::up).distinct(), hidden = x.hidden.filter { it !in back && (it !in Olds || it == "counters") }) } }
val CounterCard = Part("counters", "Counters", "hash", 0xFF3569F0, "Every day")
fun partOf(id: String): Part? = Parts.firstOrNull { it.id == id } ?: CounterCard.takeIf { it.id == id }
val LocalPlace = staticCompositionLocalOf<Pair<Nav, String>?> { null }

/** The tabs of parts that belong together, under the title. */
@Composable fun TwinTabs(t: Twins.One, nav: Nav, now: String) = Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp)) { t.tabs.forEach { (r, n) -> val on = r == now; Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = androidx.compose.ui.semantics.Role.Tab) { nav.swap(r) }.semantics { selected = on }.heightIn(min = 46.dp).width(IntrinsicSize.Max).padding(horizontal = 10.dp), Arrangement.Center) { Txt(n, 17.sp, if (on) FontWeight.SemiBold else FontWeight.Medium, if (on) pal.onWall else pal.onWall.copy(alpha = .72f), max = 1); Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(3.dp).background(if (on) Gold else Color.Transparent, RoundedCornerShape(2.dp))) } } }

/** A rough number for a dish of the meal plan, null when nothing like it is known. */
object Plate { private val mains = listOf("biryani" to 500, "halwa puri" to 650, "pulao" to 450, "nihari" to 450, "karahi" to 350, "haleem" to 350, "korma" to 400, "qorma" to 400, "keema" to 330, "qeema" to 330, "kofta" to 350, "paratha" to 300, "kebab" to 300, "kabab" to 300, "pizza" to 570, "burger" to 500, "fish" to 250, "daal" to 200, "lentil" to 200, "chickpea" to 270, "chana" to 270, "omelette" to 190, "egg" to 160, "chicken" to 330, "beef" to 380, "mutton" to 380, "khichdi" to 300, "porridge" to 200, "salad" to 80, "sabzi" to 150, "potato" to 200, "aloo" to 200, "spinach" to 170, "vegetable" to 150)
    private val sides = listOf("roti" to 240, "naan" to 260, "rice" to 205, "yogurt" to 100, "raita" to 80, "toast" to 160, "omelette" to 190)
    fun guess(name: String, local: String = ""): Int? { val t = "$name $local".lowercase(); val m = mains.firstOrNull { it.first in t }; val s = sides.filter { it.first in name.lowercase() && it.first != m?.first && !(m?.first == "biryani" || m?.first == "pulao") }.sumOf { it.second }; return if (m == null && s == 0) null else (m?.second ?: 0) + s } }
/** What was planned for a day and is not yet written down as eaten. */
@Composable fun Planned(day: LocalDate) { val m = Store.db.more; val v = Kitchen.of(day, m) ?: return; val have = Store.db.meals.filter { it.day == day.toString() }; val l = Times3.mapNotNull { (k, n) -> v.s(k).ifEmpty { null }?.let { n to it } }.filter { (n, d) -> have.none { it.slot == n && it.name == d } }; if (l.isEmpty()) return; var ask by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun put(n: String, d: String, k: Int) { val id = Store.id(); Store.edit { it.copy(meals = it.meals + Meal(day.toString(), d, k, n, id)) }; Store.toast = Store.Toast("$d added, about $k") { Store.edit { x -> x.copy(meals = x.meals.filter { it.id != id }) } } }
    ask?.let { (n, d) -> AskName("Calories of $d", "Such as 400", { ask = null }) { s -> s.filter(Char::isDigit).take(4).toIntOrNull()?.takeIf { it > 0 }?.let { put(n, d, it) } } }
    Card { Txt("From your meal plan", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 18.dp, vertical = 3.dp)); l.forEach { (n, d) -> val k = have.firstOrNull { it.name == d }?.kcal ?: Store.db.meals.lastOrNull { it.name == d }?.kcal ?: Plate.guess(d, Kitchen.all(m).firstOrNull { it.name == d }?.local ?: ""); Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 3.dp, bottom = 3.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt(d, 16.sp, FontWeight.Medium); Txt(n + if (k == null) "" else ", about $k", 14.sp, c = pal.mut) }; Chip("I ate it", false, "check") { if (k == null) ask = n to d else put(n, d, k) } } } } }

/** The clothes that are away, on the page of the house jobs. */
@Composable fun AwayClothes(nav: Nav) { val l = Items.of("wash").filter { !it.on("done") }; if (l.isEmpty()) return; val now = LocalDate.now().toString(); val late = l.filter { it.s("back").let { b -> b.isNotEmpty() && b <= now } }
    Card { Line2(if (late.isEmpty()) "Clothes at the laundry" else "Clothes to fetch today", l.joinToString(", ") { i -> listOfNotNull(i.n("n").takeIf { it > 0 }?.let { plural(it.toInt(), "piece") } ?: "clothes", i.d("back")?.let { "back ${dayName(it).lowercase()}" }).joinToString(" ") }, icon = "washing-machine", hot = late.isNotEmpty()) { nav.swap("laundry") } } }

/** Pictures and stays of one trip. */
@Composable fun TripPhotos(id: String) { val c = LocalContext.current; val key = "pics/$id"; val i = Items.find(key); val sc = rememberCoroutineScope(); val pick = rememberPhotos { u -> sc.launch { val got = withContext(Dispatchers.IO) { u.mapNotNull { Att.take(c, it) } }; Items.save((Items.find(key) ?: Item(key, "pics", at = System.currentTimeMillis())).let { it.copy(files = it.files + got) }); Store.toast = Store.Toast("${plural(got.size, "picture")} added") } }
    if (i != null && i.files.isNotEmpty()) Gallery(i.files, Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth().height(230.dp)) else Txt("The pictures of this trip stay here, apart from the gallery.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), lh = 21.sp)
    Btn("Add pictures", Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) { pick() } }
@Composable fun TripStays(t: Trip, add: (String) -> Unit) { val l = Items.of("stay").filter { s -> t.book.none { s.s("name") in it.text } }.sortedByDescending { s -> s.s("city").let { it.isNotEmpty() && t.name.contains(it, true) } }.take(5); if (l.isEmpty()) return; Txt("From your Stays", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp)); l.forEach { s -> Option(s.s("name"), false, "bed", sub = listOfNotNull(s.s("city").ifEmpty { null }, s.n("price").takeIf { it > 0 }?.let { "${money(it)} a night" }).joinToString(", ").ifEmpty { null }) { add("Stay: ${s.s("name")}") } } }

/** The door to everything that is known, above its cards in More. */
@Composable fun AskBar(nav: Nav) = Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.ac.copy(alpha = .1f)).clickable(role = androidx.compose.ui.semantics.Role.Button) { nav.go("ask") }.heightIn(min = 50.dp).padding(horizontal = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.ac); Txt("Ask everything you know", 16.sp, c = pal.mut) }
/** What the page shows before a question is written. */
fun LazyListScope.askStart(full: List<Know.Fact>, topic: String, set: (String) -> Unit, ask: (String) -> Unit, nav: Nav, open: (Know.Fact) -> Unit) { val own = full.filter { it.from != "Handbook" }; val topics = own.groupBy { it.topic.trim().lowercase() }.values.sortedByDescending { it.size }.map { it[0].topic.trim() } + Frames.Groups.keys
    item("t") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { topics.forEach { x -> Chip(x, topic.equals(x, true)) { set(if (topic.equals(x, true)) "" else x) } } } }
    if (topic.isNotEmpty()) full.filter { it.topic.trim().equals(topic, true) || it.title.contains(topic, true) }.groupBy { it.from }.forEach { (n, x) -> item("h$n") { Head(n, x.size) }; item("c$n") { Card { x.take(60).forEach { f -> Line2(f.title, f.text.replace('\n', ' ').take(90).ifEmpty { f.topic }, icon = f.icon) { open(f) } } } } }
    else { item("try") { Card { Txt("Ask like you speak", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)); listOf("Customer kehta hai mehnga hai", "Naye mulazim ko kaise sikhaun", "Roz ka kaam pehle kya karun").forEach { s -> Line2(s, "", icon = "search") { ask(s) } } } }
        item("in") { Card { Txt("It looks in", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)); fun n(vararg k: String) = full.count { it.from in k }
        listOf(listOf("hub", "My knowledge", "layers", "${n("Knowledge", "Index")}"), listOf("frames", "Handbook", "layout-grid", "${n("Handbook")}"), listOf("books", "Library", "book-open", "${n("Book")}"), listOf("learn", "Learn", "lightbulb", "${n("Video")}"), listOf("notes", "Notes", "notebook-pen", "${n("Note")}")).forEach { (r, t, ic, k) -> Line2(t, "", icon = ic, end = k) { nav.go(r) } } } } } }
/** Sets a day to show a property to a client. */
fun visit(nav: Nav, client: Item, p: Item) { if (client.s("stage") in listOf("", "New", "Thinking")) Items.save(client.put("stage", "Hot")); nav.add(LocalDate.now().plusDays(1), LocalTime.of(17, 0), text = "Property visit with ${client.s("name")}, ${p.s("code").ifEmpty { Items.title(p) }}") }
