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

/** Everything the user has collected, in one place: own entries, notes, index, videos and books. Works without internet. */
object Know {
    class Fact(val icon: String, val title: String, val text: String, val topic: String, val from: String, val go: String, val id: String) { internal val words by lazy { Triple(toks(title), toks(topic), toks(text)) } }
    class Found(val f: Fact, val score: Int, val line: String)
    fun all(db: Db, lockOn: Boolean): List<Fact> { val m = db.more; val o = ArrayList<Fact>(); fun shut(p: String) = lockOn && p in m.locked
        m.items.filter { it.kind == "know" }.forEach { o += Fact("layers", it.s("title"), listOf(it.s("text"), it.s("link")).filter { x -> x.isNotEmpty() }.joinToString("\n"), it.s("topic").ifEmpty { "General" }, "Saved knowledge", "hub", it.id) }
        if (!shut("notes")) db.memos.filter { !it.lock && it.trash == 0L && it.day.isEmpty() && (it.title.isNotBlank() || it.body.isNotBlank()) }.forEach { n -> o += Fact("notebook-pen", n.title.ifBlank { Rich.line(n.body).take(60) }, Rich.plain(n.body), n.tags.firstOrNull() ?: "Notes", "Notes", "note", n.id) }
        m.items.filter { it.kind == "index" }.forEach { o += Fact("book-open", it.s("t"), it.s("note"), it.s("list").ifEmpty { "Index" }, "Index", "index", it.id) }
        if (!shut("learn")) { val clips = m.items.filter { it.kind == "clip" }.groupBy { it.s("ref") }; m.items.filter { it.kind == "video" }.forEach { v -> o += Fact("play", v.s("title"), (listOf(v.s("sum"), v.s("note")) + clips[v.id].orEmpty().map { it.s("text") }).filter { it.isNotEmpty() }.joinToString("\n"), v.s("skill").ifEmpty { "Videos" }, "Learn", "video", v.id) } }
        if (!shut("books")) db.reads.forEach { b -> o += Fact("bookmark", b.title, (listOf(b.author) + b.marks.filter { it.lit }.map { it.text }).filter { it.isNotEmpty() }.joinToString("\n"), "Books", "Library", "read", b.id) }
        if (!shut("sales")) m.items.filter { it.kind == "product" }.forEach { o += Fact("package", it.s("name"), listOf(if (it.n("price") > 0) "Price ${money(it.n("price"))}" else "", it.s("note")).filter { x -> x.isNotEmpty() }.joinToString("\n"), "Products", "Sales", "sales", it.id) }
        return o.filter { Cards.free(it.go, m, lockOn) } }
    /** The handbook as facts, so that one question looks in both. */
    val book by lazy { Frames.All.map { f -> Fact(Frames.Groups[f.group]!!.first, f.name, listOf(f.what, f.ur, f.whenTo, f.ex).joinToString("\n"), f.group, "Business Books", "frame", f.id) } }
    /** Everyday words of Roman Urdu, and the English ones that the handbook uses. */
    private val same by lazy { mapOf("mehnga" to "expensive", "mehenga" to "expensive", "mahanga" to "expensive", "sasta" to "cheap", "grahak" to "customer", "gahak" to "customer", "qeemat" to "price", "keemat" to "price", "mulazim" to "staff", "staff" to "staff", "sikhaun" to "teach", "sikhana" to "teach", "seekhna" to "learn", "sikhna" to "learn", "aadat" to "habit", "faisla" to "decide", "gussa" to "angry", "naraz" to "angry", "shikayat" to "complaint", "ghalti" to "mistake", "waqt" to "time", "munafa" to "profit", "nuqsan" to "loss", "bechna" to "selling", "pehle" to "important", "kaam" to "task", "dost" to "people", "tawajju" to "attention", "dhyan" to "attention", "yaad" to "remember", "maqsad" to "goal", "muqabla" to "rivals", "darr" to "fear", "dar" to "fear", "neend" to "sleep", "dawai" to "medicine", "dawa" to "medicine", "kiraya" to "rent", "udhar" to "loan", "qarz" to "loan", "safar" to "trip", "gari" to "car", "ghar" to "house", "makan" to "house", "kapre" to "laundry", "kapray" to "laundry", "dhobi" to "laundry", "salgirah" to "born", "paidaish" to "born", "fees" to "fee", "dukan" to "shop").entries.associate { norm(it.key) to norm(it.value) } }
    /** What came with the app stands behind what the user wrote. */
    private val Ready = setOf("Business Books", "Markaz", "Waypoint", "Calculator")
    private val stop = ("keh kehta kehti kehte kaho naya naye nayi roz mujhse karun karoon karein karen chahiye the a an is are was were be of to in on for and or with what which how when where who why do does did can my me i you it this that from about tell " +
        "ka ki ke k ko kia kya kyun ku kon konsa kaun kaunsa kaunsi kaise kaisay kab kahan mein main mai se sy par py hai hy hain hen ho hota hoti tha thi the aur or bhi b ye yeh wo woh mera meri mere mujhe mujy batao bataoo do dena kitna kitni kitne ek hoga hogi raha rahi karna karo").split(" ").toSet()
    /** Roman Urdu is written in many ways. This makes "wazeefa", "wazifa" and "wazifah" one word. */
    fun norm(s: String) = s.lowercase().replace("aa", "a").replace("ee", "i").replace("oo", "u").replace("ph", "f").replace("w", "v").replace(Regex("(.)\\1+"), "$1").let { if (it.length > 4 && it.endsWith("h")) it.dropLast(1) else it }
    private val cut = Regex("[^\\p{L}\\p{N}.]+")
    fun words(s: String) = s.lowercase().split(cut).map { it.trim('.') }.filter { it.isNotEmpty() && it !in stop && (it.length > 1 || it[0].isDigit()) }.map(::norm).filter { it.isNotEmpty() }.distinct()
    private fun toks(s: String) = s.lowercase().split(cut).map { norm(it.trim('.')) }.filter { it.isNotEmpty() }.toSet()
    private fun hit(w: String, t: Set<String>) = w in t || w.length >= 4 && t.any { it.startsWith(w) || it.length >= 4 && w.startsWith(it) }
    /** The best places for a question, each with the lines that answer it. */
    fun find(l: List<Fact>, q: String): List<Found> { val w = words(q); if (w.isEmpty()) return emptyList(); val need = (w.size + 1) / 2
        fun any(x: String, t: Set<String>) = hit(x, t) || same[x]?.let { hit(it, t) } == true
        val all = l.map { it.words }; /* A rare word says more than a common one. */ val rare = w.associateWith { x -> val n = all.count { (a, b, c) -> any(x, a) || any(x, b) || any(x, c) }; if (n == 0) 1.0 else 1 + (Math.log(l.size / n.toDouble()) / 2).coerceIn(0.0, 2.0) }; val wide = w + w.mapNotNull { same[it] }
        return l.mapIndexedNotNull { k, f -> val (a, b, c) = all[k]; val got = w.filter { any(it, a) || any(it, b) || any(it, c) }; if (got.size < need) null else Found(f, (got.sumOf { rare.getValue(it) } * 10).toInt() + w.count { any(it, a) } * 3 + w.count { any(it, b) } * 2 + (if (f.from in Ready) 0 else 6), passage(f.text, wide)) }.sortedByDescending { it.score }.take(20) }
    private fun passage(text: String, w: List<String>): String { val s = text.split(Regex("(?<=[.!?۔])\\s+|\\n+")).map { it.trim() }.filter { it.isNotEmpty() }; if (s.isEmpty()) return ""; val k = s.indices.maxByOrNull { n -> val t = toks(s[n]); w.count { hit(it, t) } * 100 - n } ?: 0; var o = s[k]; var n = k + 1; while (n < s.size && o.length < 160) { o += "\n" + s[n]; n++ }; return o.take(420) }
    fun link(s: String) = Regex("https?://[^\\s<>\"]+").find(s)?.value?.trimEnd('.', ',', ')')
}

/** A song, a naat, a video or a whole playlist, kept as its link. It plays in its own app. */
object Tunes {
    private val hosts = listOf("music.youtube.com" to "YouTube Music", "youtube.com" to "YouTube", "youtu.be" to "YouTube", "spotify.com" to "Spotify", "soundcloud.com" to "SoundCloud", "tiktok.com" to "TikTok", "instagram.com" to "Instagram", "facebook.com" to "Facebook", "fb.watch" to "Facebook")
    fun app(link: String): String { val h = runCatching { java.net.URI(link.trim().substringBefore('?').substringBefore('#')).host?.lowercase() }.getOrNull() ?: return "Link"; return hosts.firstOrNull { h == it.first || h.endsWith("." + it.first) }?.second ?: h.removePrefix("www.") }
    fun whole(link: String) = Regex("/playlist|/album/|/sets/|[?&]list=(?!RD)").containsMatchIn(link) && !Regex("[?&]v=").containsMatchIn(link)
    fun about(link: String): Pair<String, String>? { val u = when (app(link)) { "YouTube", "YouTube Music" -> "https://www.youtube.com/oembed?format=json&url=" + Uri.encode(link.replace("music.youtube.com", "www.youtube.com")); "TikTok" -> "https://www.tiktok.com/oembed?url=" + Uri.encode(link); "Spotify" -> "https://open.spotify.com/oembed?url=" + Uri.encode(link); "SoundCloud" -> "https://soundcloud.com/oembed?format=json&url=" + Uri.encode(link); else -> return null }
        return runCatching { org.json.JSONObject(Net.get(u)).let { it.optString("title") to it.optString("author_name") } }.getOrNull() }
    fun open(c: Context, link: String) { if (link.isBlank()) { Store.toast = Store.Toast("There is no link yet"); return }; runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(if (link.startsWith("http")) link else "https://$link"))) }.onFailure { Store.toast = Store.Toast("No app opens this link") } }
}

/** Something shared to the app that goes to the hub ("know") or to a playlist ("tune"). */
@Composable fun KeepShared(kind: String, text: String, list: String = "", close: () -> Unit) {
    var x by remember { mutableStateOf<Item?>(null) }
    LaunchedEffect(Unit) { val l = Know.link(text) ?: ""; val words = text.replace(l, " ").trim(); val a = if (l.isEmpty()) null else withContext(Dispatchers.IO) { Tunes.about(l) }; val short = words.lines().firstOrNull { it.isNotBlank() }.orEmpty().trim().take(120)
        x = if (kind == "tune") Items.new("tune", "title" to (a?.first?.ifEmpty { null } ?: short), "by" to (a?.second ?: ""), "link" to l, "list" to list.ifEmpty { Items.of("tune").maxByOrNull { it.at }?.s("list") ?: "" })
        else Items.new("know", "title" to (a?.first?.ifEmpty { null } ?: short), "link" to l, "text" to if (words.length > short.length || a != null) words.take(8000) else "") }
    x?.let { i -> if (kind == "tune") EditTune(i, close) { Store.toast = Store.Toast("In your playlist") } else EditItem(i, close) { Store.toast = Store.Toast("Kept. Ask finds it") } }
}

@Composable fun AskPage(id: String, nav: Nav, pad: PaddingValues) {
    val db = Store.db; val c = LocalContext.current; var q by rememberSaveable { mutableStateOf("") }; var topic by rememberSaveable { mutableStateOf("") }; var edit by remember { mutableStateOf<Item?>(null) }; edit?.let { EditItem(it, { edit = null }) }; var see by remember { mutableStateOf(id.ifEmpty { null }) }
    var full by remember { mutableStateOf<List<Know.Fact>>(emptyList()) }; LaunchedEffect(db) { full = withContext(Dispatchers.Default) { Know.all(db, Lock.cards) + AskAll.cards(db, Lock.cards) + Know.book } }
    var hits by remember { mutableStateOf<List<Know.Found>>(emptyList()) }; var done by remember { mutableStateOf("") }; LaunchedEffect(q, full) { if (q.isBlank()) { hits = emptyList(); done = ""; return@LaunchedEffect }; kotlinx.coroutines.delay(180); hits = withContext(Dispatchers.Default) { Know.find(full, q) }; if (full.isNotEmpty()) done = q }; val today = remember(q, db) { AskAll.now(db, q, Lock.cards) }
    fun open(f: Know.Fact) { if (f.go == "hub") see = f.id else nav.go(f.go, f.id) }
    Items.find(see.orEmpty())?.let { i -> Sheet(i.s("title"), { see = null }) { Txt(i.s("topic").ifEmpty { "General" }, 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); if (i.s("text").isNotEmpty()) Txt(i.s("text"), 17.sp, m = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), lh = 26.sp); if (i.s("link").isNotEmpty()) Lnk("Open ${Tunes.app(i.s("link"))}", Modifier.padding(horizontal = 12.dp)) { Tunes.open(c, i.s("link")) }
        Items.find(i.s("aim"))?.let { a -> Lnk("For the goal: ${a.s("name")}", Modifier.padding(horizontal = 12.dp)) { see = null; nav.go("aim", a.id) } }
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { see = null; Items.delete(i) }; Btn2("Send", Modifier.weight(1f)) { sendCard(c, "*${i.s("title")}*\n${i.s("text")}\n${i.s("link")}".trim(), emptyList()) }; Btn("Edit", Modifier.weight(1f)) { see = null; edit = i } } } }
    fun claude() { val top = hits.take(6); Claude.ask(c, "Answer my question in Roman Urdu, short and clear. Use my own notes below first and say when something is not in them.\n\nQuestion: ${q.trim()}" + if (top.isEmpty()) "" else "\n\nMy notes:\n" + top.joinToString("\n\n") { "## ${it.f.title}\n${it.f.text.take(3000)}" }) }
    Shell("Ask", if (full.isEmpty()) "Reading your cards" else "One question, every card", nav, pad, { FavStar("ask") }) {
        item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "What do you want to know?", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear the question", pal.mut) { q = "" } } }
        if (q.isBlank()) { askStart(full, topic, { topic = it }, { q = it }, ::open); return@Shell }
        today?.let { t -> item("now") { Answer(t.title, t.text, "Counted from your cards") { if (t.go == "home" || t.go == "calendar") nav.tab(t.go) else nav.go(t.go) } } }
        if (hits.isEmpty() && today == null) { if (done == q) item("no") { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) { Txt("Not in your cards yet", 18.sp, FontWeight.SemiBold); Txt("Nothing in the app answers this. Try one main word, or ask Claude.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp, bottom = 12.dp), lh = 21.sp); Btn("Ask Claude", Modifier.fillMaxWidth()) { claude() } } } }; return@Shell }
        val rest = if (today == null) { val h = hits[0]; item("a") { Answer(h.f.title, h.line, h.f.from) { open(h.f) } }; hits.drop(1) } else hits
        if (rest.isNotEmpty()) item("more") { Card { rest.take(12).forEach { x -> Line2(x.f.title, x.f.from + (if (x.line.isEmpty()) "" else ": " + x.line.replace('\n', ' ').take(80)), icon = x.f.icon) { open(x.f) } } } }
        if (hits.isNotEmpty()) item("cl") { Card { Lnk("Ask Claude with these notes", Modifier.padding(horizontal = 8.dp)) { claude() } } }
    }
}
@Composable private fun Answer(title: String, text: String, from: String, on: () -> Unit) = Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF17181B)).clickable(onClick = on).padding(18.dp)) { Txt(title, 19.sp, FontWeight.SemiBold, Gold, lh = 25.sp); if (text.isNotEmpty()) Txt(text, 17.sp, c = Color.White, m = Modifier.padding(top = 8.dp), lh = 25.sp); Txt(from, 14.sp, c = Color.White.copy(alpha = .7f), m = Modifier.padding(top = 10.dp)) }

/** A list of the user: for learning, with a tick for what was watched, or for listening. */
object Lists { const val LEARN = "Learning"; const val LISTEN = "Listening"
    class One(val name: String, val learn: Boolean, val item: Item?, val tunes: List<Item>) { val total get() = tunes.sumOf(::of); val seen get() = tunes.sumOf(::seen) }
    /** Videos behind an entry: one, or as many as the playlist has. */
    fun of(i: Item) = if (Tunes.whole(i.s("link"))) i.n("count").toInt().coerceAtLeast(1) else 1
    fun seen(i: Item) = if (Tunes.whole(i.s("link"))) i.n("watched").toInt().coerceIn(0, of(i)) else if (i.on("seen")) 1 else 0
    fun all(items: List<Item>): List<One> { val t = items.filter { it.kind == "tune" }.groupBy { it.s("list").ifEmpty { "Other" } }; val own = items.filter { it.kind == "plist" }; return own.map { o -> One(o.s("name"), o.s("type") != LISTEN, o, t[o.s("name")].orEmpty()) } + t.filter { (n, _) -> own.none { it.s("name") == n } }.map { (n, l) -> One(n, false, null, l) } }
    fun make(name: String, learn: Boolean): String { val n = name.trim().take(40); val old = all(Store.db.more.items).firstOrNull { it.name.equals(n, true) }; if (old != null) return old.name; Items.save(Item(Store.id(), "plist", mapOf("name" to n, "type" to if (learn) LEARN else LISTEN), at = System.currentTimeMillis())); return n }
    /** A new name or kind. The links move along. */
    fun change(items: List<Item>, o: One, name: String, learn: Boolean, id: String): List<Item> { val n = name.trim().take(40); val it2 = (o.item ?: Item(id, "plist")).put("name", n).put("type", if (learn) LEARN else LISTEN); return items.filter { it.id != it2.id }.map { if (it.kind == "tune" && it.s("list").ifEmpty { "Other" } == o.name) it.put("list", n) else it } + it2 }
}

@Composable private fun EditList(o: Lists.One?, close: () -> Unit, saved: (String) -> Unit = {}) { var n by remember { mutableStateOf(o?.name ?: "") }; var learn by remember { mutableStateOf(o?.learn ?: true) }; var sure by remember { mutableStateOf(false) }; val taken = Lists.all(Store.db.more.items).any { it.name.equals(n.trim(), true) && it.name != o?.name }
    if (sure && o != null) Sure("Delete ${o.name}?", if (o.tunes.isEmpty()) "The list is empty." else "Its ${plural(o.tunes.size, "link")} go too.", "Delete", { sure = false }) { val old = Store.db.more.items; more { m -> m.copy(items = m.items.filter { x -> x.id != o.item?.id && o.tunes.none { it.id == x.id } }) }; Store.toast = Store.Toast("Deleted") { more { m -> m.copy(items = m.items + old.filter { x -> (x.id == o.item?.id || o.tunes.any { it.id == x.id }) && m.items.none { it.id == x.id } }) } }; close(); saved("") }
    Sheet(if (o == null) "New playlist" else o.name, close) { Field(n, { n = it }, "Name, such as SQL or Naat", Modifier.padding(horizontal = 20.dp, vertical = 6.dp)); Option("For learning", learn, "lightbulb", sub = "Tick what you watched and see how far you are") { learn = true }; Option("For listening", !learn, "play", sub = "Just play, no ticks") { learn = false }
        if (taken) Txt("You already have a list with this name.", 14.sp, c = Prio[0], m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (o != null) Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { sure = true }; Btn("Save", Modifier.weight(1f), n.isNotBlank() && !taken) { if (o == null) Lists.make(n, learn) else { val id = Store.id(); more { m -> m.copy(items = Lists.change(m.items, o, n, learn, id)) } }; close(); saved(n.trim().take(40)) } } } }

/** One link: its name, its list, and for a whole playlist how many videos it has. */
@Composable fun EditTune(i: Item, close: () -> Unit, saved: () -> Unit = {}) { var t by remember { mutableStateOf(i.s("title")) }; var by by remember { mutableStateOf(i.s("by")) }; var link by remember { mutableStateOf(i.s("link")) }; var list by remember { mutableStateOf(i.s("list")) }; var count by remember { mutableStateOf(i.s("count")) }; var new by remember { mutableStateOf(false) }; if (new) EditList(null, { new = false }) { if (it.isNotEmpty()) list = it }; val side = Modifier.padding(horizontal = 20.dp, vertical = 5.dp); val all = Lists.all(Store.db.more.items)
    Sheet(if (i.id.isEmpty()) "Add to a playlist" else i.s("title"), close) { Txt("Playlist", 14.sp, c = pal.mut, m = side); FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { all.forEach { o -> Chip(o.name, o.name == list) { list = o.name } }; Chip("New playlist", icon = "plus") { new = true } }
        Field(t, { t = it }, "Name", side); Field(link, { link = it }, "Link", side); Field(by, { by = it }, "By (optional)", side)
        if (Tunes.whole(link)) Field(count, { s -> count = s.filter { it.isDigit() }.take(4) }, "How many videos are in it?", side, opt = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { if (i.id.isNotEmpty()) Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { close(); Items.delete(i) }; Btn("Save", Modifier.weight(1f), t.isNotBlank() && list.isNotEmpty()) { Items.save(Item(i.id.ifEmpty { Store.id() }, "tune", (i.v + mapOf("title" to t.trim(), "by" to by.trim(), "link" to link.trim(), "list" to list, "count" to count)).filterValues { it.isNotEmpty() }, at = if (i.id.isEmpty()) System.currentTimeMillis() else i.at)); close(); saved() } } } }

@Composable fun PlaylistPage(nav: Nav, pad: PaddingValues) { val all = Lists.all(Store.db.more.items); var new by remember { mutableStateOf(false) }; if (new) EditList(null, { new = false }) { if (it.isNotEmpty()) nav.go("plist", it) }
    Shell("Playlist", if (all.isEmpty()) "Your lists, your names" else plural(all.size, "list"), nav, pad, { IcoBtn("plus", "New playlist", pal.onWall) { new = true } }) {
        if (all.isEmpty()) first("Make your own playlists", "SQL, English, Naat, whatever you like. One kind is for learning, with ticks. The other is just for listening. In YouTube, Spotify or TikTok tap Share, then TAYNUM, then Playlist.", "New playlist") { new = true }
        val music = all.filter { !it.learn }; val fav = Items.of("tune").count { it.on("fav") }
        run { item("hm") { Head("Music", music.size.takeIf { it > 0 }) }; val covers = listOfNotNull(if (fav > 0) Songs.Album(Songs.FAV, plural(fav, "song"), 0xFFE5352B, emptyList()) else null) + music.map { o -> Songs.Album(o.name, plural(o.tunes.size, "song"), Songs.color(o.name), emptyList()) }
            items(covers.chunked(2), { r -> "m" + r.joinToString { it.name } }) { r -> Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) { r.forEach { a -> Cover(a.name, a.sub, a.color, Modifier.weight(1f).fillMaxHeight(), if (a.name == Songs.FAV) "heart" else "play") { nav.go("plist", a.name) } }; if (r.size == 1) Spacer(Modifier.weight(1f)) } }
            val more = Songs.Albums.filter { a -> all.none { it.name == a.name } }; if (more.isNotEmpty()) item("ready") { Card { Txt("Ready albums, one tap adds them", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)); more.forEach { a -> Line2(a.name, "${a.sub}, ${a.songs.size} songs", icon = "plus") { Songs.make(a); nav.go("plist", a.name) } } } } }
        all.filter { it.learn }.let { l -> if (l.isNotEmpty()) { item("hl") { Head(Lists.LEARN, l.size) }; items(l, { "l${it.name}" }) { o -> Card { Line2(o.name, if (o.tunes.isEmpty()) "Empty" else "${o.seen} of ${o.total} watched", icon = "lightbulb", end = if (o.total > 0) "${o.seen * 100 / o.total}%" else "") { nav.go("plist", o.name) }; if (o.total > 0) GoldBar(o.seen / o.total.toFloat(), 6.dp, pal.line, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) } } } } } }

@Composable fun PlistPage(name: String, nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val o = if (name == Songs.FAV) Lists.One(name, false, null, Items.of("tune").filter { it.on("fav") }) else Lists.all(Store.db.more.items).firstOrNull { it.name == name }; if (o == null) { LaunchedEffect(name) { nav.back() }; return }; var edit by remember { mutableStateOf(false) }; if (edit) EditList(o, { edit = false }) { n -> if (n != name) { nav.back(); if (n.isNotEmpty()) nav.go("plist", n) } }; var one by remember { mutableStateOf<Item?>(null) }; one?.let { EditTune(it, { one = null }) }; var paste by remember { mutableStateOf(false) }; var got by remember { mutableStateOf<String?>(null) }; got?.let { KeepShared("tune", it, name) { got = null } }
    if (paste) AskName("Add to $name", "Name of a song, or a link", { paste = false }) { s -> if (s.isNotBlank()) got = if (Know.link(s) != null || '.' !in s || ' ' in s.trim()) s else "https://${s.trim()}" }
    val l = o.tunes.sortedBy { it.at }; val next = l.firstOrNull { Lists.seen(it) < Lists.of(it) }
    Shell(name, if (o.learn && o.total > 0) "${o.seen} of ${o.total} watched" else if (l.isEmpty()) "Empty" else plural(l.size, "link"), nav, pad, { if (name != Songs.FAV) { IcoBtn("plus", "Add a song or link", pal.onWall) { paste = true }; IcoBtn("pencil", "Change the list", pal.onWall) { edit = true } } }) {
        if (l.isEmpty()) if (name == Songs.FAV) item("nf") { Empty("No favourites yet", "Tap the heart beside a song and it stands here.") } else first("Fill the list", "Write the name of a song, or paste a link. In YouTube, Spotify or TikTok you can also tap Share, then TAYNUM, then Playlist.", "Add the first") { paste = true }
        else item("top") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { if (o.learn) { Row(verticalAlignment = Alignment.Bottom) { Digits("${o.seen * 100 / o.total}%", 32.sp, pal.ink); Txt(if (next == null) " all watched" else "  ${o.total - o.seen} left", 15.sp, c = pal.mut, m = Modifier.padding(bottom = 5.dp)) }; GoldBar(o.seen / o.total.toFloat(), 8.dp, pal.line, Modifier.padding(top = 6.dp, bottom = 12.dp)) }
            Btn(if (!o.learn) "Play any" else if (next == null) "Watch again" else "Go on: ${next.s("title").take(28)}", Modifier.fillMaxWidth()) { Tunes.open(c, Songs.url(if (o.learn) next ?: l[0] else l.random())) } } } }
        items(l, { it.id }) { i -> val whole = Tunes.whole(i.s("link")); val done = Lists.seen(i) >= Lists.of(i); fun turn() { if (whole) { if (i.n("count") < 1) one = i else Items.change(i.id) { x -> x.put("watched", "${if (done) 0 else Lists.seen(x) + 1}") } } else Items.change(i.id) { x -> x.put("seen", if (done) "" else "1") } }
            Card(Modifier.animateItem()) { Row(verticalAlignment = Alignment.CenterVertically) { if (o.learn) Box(Modifier.padding(start = 10.dp).size(44.dp).clip(CircleShape).clickable { turn() }.semantics { contentDescription = if (whole) "One more video watched" else if (done) "Not watched" else "Watched" }, Alignment.Center) { Box(Modifier.size(27.dp).background(if (done) pal.ac else pal.soft, CircleShape), Alignment.Center) { if (done) Ico("check", 16.dp, pal.onAc) else if (whole) Ico("plus", 16.dp, pal.mut) } }
                Box(Modifier.weight(1f)) { Line2(i.s("title").ifEmpty { "Without a name" }, listOf(if (whole && o.learn) (if (i.n("count") < 1) "tap + and say how many videos" else "${Lists.seen(i)} of ${Lists.of(i)} watched") else if (whole) "whole playlist" else "", i.s("by"), if (i.s("link").isEmpty()) "" else Tunes.app(i.s("link"))).filter { it.isNotEmpty() }.joinToString(", "), icon = if (whole) "list" else "play", right = { if (!o.learn) IcoBtn("heart", if (i.on("fav")) "No longer a favourite" else "Favourite", if (i.on("fav")) Color(0xFFE5486B) else pal.mut.copy(alpha = .45f)) { Items.change(i.id) { x -> x.put("fav", if (x.on("fav")) "" else "1") } }; IcoBtn("pencil", "Change ${i.s("title")}", pal.mut) { one = i } }) { Tunes.open(c, Songs.url(i)) } } } } } } }
