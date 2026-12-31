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

/** Offers, posts and reviews stand under one card, each on its own tab. */
object Twins { class One(val id: String, val title: String, val tabs: List<Pair<String, String>>)
    val All = listOf(One("market", "Marketing", listOf("market" to "Offers and posts", "reputation" to "Reviews")))
    class Old(val name: String, val icon: String, val up: String)
    /** The cards of earlier versions, and the card that holds them now. */
    val Olds = mapOf("reputation" to Old("Reputation", "star", "market"), "hub" to Old("Knowledge", "layers", "ask"))
    fun of(route: String) = All.firstOrNull { t -> t.tabs.any { it.first == route } }
    fun up(id: String) = Olds[id]?.up ?: id
    /** Favourites follow their part. A card that was hidden comes back when something in it was in use. */
    fun tidy(x: Extra): Extra { val back = Olds.entries.groupBy({ it.value.up }, { it.key }).filter { (p, l) -> p in x.hidden && l.any { it !in x.hidden } && x.hidden.any { it in Olds } }.keys
        return x.copy(favs = x.favs.map(::up).distinct(), hidden = x.hidden.filter { it !in back && it !in Olds }) } }
fun partOf(id: String): Part? = Parts.firstOrNull { it.id == id }
val LocalPlace = staticCompositionLocalOf<Pair<Nav, String>?> { null }

/** The tabs of parts that belong together, under the title. */
@Composable fun TwinTabs(t: Twins.One, nav: Nav, now: String) = Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 6.dp)) { t.tabs.forEach { (r, n) -> val on = r == now; Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = androidx.compose.ui.semantics.Role.Tab) { nav.swap(r) }.semantics { selected = on }.heightIn(min = 46.dp).width(IntrinsicSize.Max).padding(horizontal = 10.dp), Arrangement.Center) { Txt(n, 17.sp, if (on) FontWeight.SemiBold else FontWeight.Medium, if (on) pal.onWall else pal.onWall.copy(alpha = .72f), max = 1); Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(3.dp).background(if (on) Gold else Color.Transparent, RoundedCornerShape(2.dp))) } } }

/** Pictures and stays of one trip. */
@Composable fun TripPhotos(id: String) { val c = LocalContext.current; val key = "pics/$id"; val i = Items.find(key); val sc = rememberCoroutineScope(); val pick = rememberPhotos { u -> sc.launch { val got = withContext(Dispatchers.IO) { u.mapNotNull { Att.take(c, it) } }; Items.save((Items.find(key) ?: Item(key, "pics", at = System.currentTimeMillis())).let { it.copy(files = it.files + got) }); Store.toast = Store.Toast("${plural(got.size, "picture")} added") } }
    if (i != null && i.files.isNotEmpty()) Gallery(i.files, Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth().height(230.dp)) else Txt("The pictures of this trip stay here, apart from the gallery.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), lh = 21.sp)
    Btn("Add pictures", Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) { pick() } }
@Composable fun TripStays(t: Trip, add: (String) -> Unit) { val l = Items.of("stay").filter { s -> t.book.none { s.s("name") in it.text } }.sortedByDescending { s -> s.s("city").let { it.isNotEmpty() && t.name.contains(it, true) } }.take(5); if (l.isEmpty()) return; Txt("From your Stays", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 14.dp)); l.forEach { s -> Option(s.s("name"), false, "bed", sub = listOfNotNull(s.s("city").ifEmpty { null }, s.n("price").takeIf { it > 0 }?.let { "${money(it)} a night" }).joinToString(", ").ifEmpty { null }) { add("Stay: ${s.s("name")}") } } }

/** What the page shows before a question is written: examples, and each card that it reads. */
fun LazyListScope.askStart(full: List<Know.Fact>, from: String, set: (String) -> Unit, ask: (String) -> Unit, open: (Know.Fact) -> Unit) {
    if (from.isNotEmpty()) { val l = full.filter { it.from == from }; item("b") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp)) { Chip(from, true, "x") { set("") } } }; items(l.take(200).chunked(20)) { x -> Card { x.forEach { f -> Line2(f.title, f.text.replace('\n', ' ').take(90), icon = f.icon) { open(f) } } } }; return }
    item("try") { Card { Txt("Ask like you speak", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)); listOf("Aaj kya karna hai", "Dawai kab leni hai", "Customer kehta hai mehnga hai").forEach { s -> Line2(s, "", icon = "search") { ask(s) } } } }
    item("in") { Card { Txt("It reads these cards", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)); full.groupBy { it.from }.toList().sortedByDescending { it.second.size }.forEach { (n, l) -> Line2(n, "", icon = l[0].icon, end = "${l.size}") { set(n) } }; Txt("What is behind your PIN is left out.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) } } }
/** Sets a day to show a property to a client. */
fun visit(nav: Nav, client: Item, p: Item) { if (client.s("stage") in listOf("", "New", "Thinking")) Items.save(client.put("stage", "Hot")); nav.add(LocalDate.now().plusDays(1), LocalTime.of(17, 0), text = "Property visit with ${client.s("name")}, ${p.s("code").ifEmpty { Items.title(p) }}") }
