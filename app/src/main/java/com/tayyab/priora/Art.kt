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

/** Articles from the web, cleaned and kept on the phone. The words lie in a [Read] of the kind "web", what belongs to them in an item with the same id. */
object Art { const val KIND = "article"
    class Famous(val title: String, val by: String, val link: String, val tag: String, val what: String, val ur: String)
    /** Only what they are about, in our own words. The text comes from its own page when the user saves it. */
    val Known = listOf(
        Famous("How to fix your entire life in 1 day", "Dan Koe", "https://letters.thedankoe.com/p/how-to-fix-your-entire-life-in-1", "Life", "Habits fail when you still see yourself as the old person. One day of hard questions: the life you do not want, the one you do, and the next step.", "Aadat badalne se pehle khud ko dekhne ka tareeqa badlo."),
        Famous("How to do great work", "Paul Graham", "https://www.paulgraham.com/greatwork.html", "Work", "Choose something you are good at and curious about, get to its edge, and notice the gaps others walk past. Long, worth two evenings.", "Jis kaam ka shauq ho us ki hadd tak jao, khali jagah wahin milti hai."),
        Famous("Maker's schedule, manager's schedule", "Paul Graham", "https://www.paulgraham.com/makersschedule.html", "Work", "One meeting in the middle can spoil an afternoon for people who make things. Managers live in hours, makers need half days.", "Banane wale ko lamba waqt chahiye, aik meeting poora din tor deti hai."),
        Famous("Do things that don't scale", "Paul Graham", "https://www.paulgraham.com/ds.html", "Business", "At the start win customers one by one, by hand, and look after them more than seems sensible.", "Shuru mein har gahak ko haath se, aik aik kar ke banao."),
        Famous("1,000 true fans", "Kevin Kelly", "https://kk.org/thetechnium/1000-true-fans/", "Business", "You do not need millions. About a thousand people who gladly buy what you make can carry one person.", "Lakhon nahi, aik hazaar sachay chahne wale kaafi hain."),
        Famous("The psychology of money", "Morgan Housel", "https://collabfund.com/blog/the-psychology-of-money/", "Money", "Doing well with money is less about knowledge and more about behaviour: patience, enough, and room for error.", "Paisa ilm se kam, rawayye se zyada banta hai."),
        Famous("How to get rich, without getting lucky", "Naval Ravikant", "https://nav.al/rich", "Money", "Own a part of something, learn a skill that cannot be taught in a class, and use things that work while you sleep.", "Hissa malkiyat ka lo, sirf ghante mat becho."),
        Famous("Why procrastinators procrastinate", "Tim Urban", "https://waitbutwhy.com/2013/10/why-procrastinators-procrastinate.html", "Mind", "Funny and true: the part of us that wants fun now steers, until fear of the deadline wakes up.", "Hum kaam kyun taalte hain, hansi hansi mein."),
        Famous("The most important question of your life", "Mark Manson", "https://markmanson.net/question", "Life", "Everyone knows what they want to have. Better ask which pain you are ready to carry for it.", "Sawal yeh nahi ke kya chahiye, yeh ke kis mushkil ke liye tayyar ho."),
        Famous("Marginal gains", "James Clear", "https://jamesclear.com/marginal-gains", "Habits", "Improve a hundred little things by one percent and look again after a year. Told with a cycling team.", "Roz aik percent behtar, saal baad bohot bara farq."),
        Famous("Mental models", "Farnam Street", "https://fs.blog/mental-models/", "Mind", "A list of ways of thinking from many subjects. Learn some, and problems look different.", "Sochne ke auzaar, har mazmoon se."),
        Famous("Salary negotiation", "Patrick McKenzie", "https://www.kalzumeus.com/2012/01/23/salary-negotiation/", "Career", "A few sentences at the right moment can be worth years of raises. Never say the first number.", "Pehla number kabhi khud na batao."),
        Famous("Hell yeah or no", "Derek Sivers", "https://sive.rs/hellyeah", "Life", "When you have too much, take only what you really want. Everything else gets a no.", "Ya to dil se haan, warna na."),
        Famous("Permission marketing", "Seth Godin", "https://seths.blog/2008/01/permission-mark/", "Business", "Talk to people who want to hear from you. Attention is a gift and no right.", "Un se baat karo jo sunna chahte hain."))
    private val junk = Regex("(?is)<(nav|header|footer|aside|form|button|svg|noscript|iframe|select|template|dialog)\\b[^>]*>.*?</\\1>")
    private val noise = Regex("(?i)^(share|subscribe|sign in|sign up|log in|menu|comments?|advertisement|read more|related|cookie|accept|follow|like|reply|copy link|skip to|previous|next|home|search|©).{0,60}$")
    private fun attrs(html: String, key: String) = Regex("(?is)<meta\\b[^>]*>").findAll(html).map { it.value }.firstOrNull { Regex("(?i)(property|name)\\s*=\\s*[\"']$key[\"']").containsMatchIn(it) }?.let { Regex("(?is)content\\s*=\\s*(\"([^\"]*)\"|'([^']*)')").find(it) }?.let { it.groupValues[2] + it.groupValues[3] }?.let(Epub::plain)?.trim().orEmpty()
    class Page(val title: String, val by: String, val site: String, val l: List<Para>) { val words get() = l.sumOf { p -> p.text.split(' ').size }; val min get() = maxOf(1, Math.round(words / 220f)) }
    fun site(link: String) = link.substringAfter("://").substringBefore('/').removePrefix("www.")
    /** The part of a page that is meant to be read: the largest article, or the page without what stands around it. */
    fun read(html: String, link: String): Page { val t = attrs(html, "og:title").ifEmpty { Regex("(?is)<title[^>]*>(.*?)</title>").find(html)?.let { Epub.plain(it.groupValues[1]).trim() }.orEmpty() }.replace(Regex("\\s+"), " ").take(160); val by = attrs(html, "author").ifEmpty { attrs(html, "article:author") }.takeIf { "://" !in it }.orEmpty().take(60)
        fun size(s: String) = Regex("<[^>]+>").replace(s, "").length
        val best = listOf("article", "main").firstNotNullOfOrNull { k -> Regex("(?is)<$k\\b[^>]*>.*?</$k>").findAll(html).map { it.value }.maxByOrNull { it.length }?.takeIf { size(junk.replace(it, " ")) > 900 } } ?: html
        return Page(t.ifEmpty { site(link) }, by, attrs(html, "og:site_name").ifEmpty { site(link) }.take(40), tidy(Epub.blocks(junk.replace(best, " "), ""), t)) }
    /** Menus at the top and lists of links at the bottom go, the words between stay as they are. */
    fun tidy(l: List<Para>, title: String): List<Para> { val x = l.filter { it.kind != Para.PIC && !(it.kind < Para.PIC && (noise.matches(it.text.trim()) || it.text.trim().equals(title, true))) }; val a = x.indexOfFirst { it.kind == Para.P && it.text.length > 90 }; val b = x.indexOfLast { it.kind == Para.P && it.text.length > 60 }; if (a < 0 || b < a) return x.filter { it.kind < Para.PIC && it.text.length > 20 }
        var from = a; while (from > 0 && x[from - 1].let { p -> p.kind == Para.P && p.text.length in 12..90 && p.text.trim().last() in ".?!:…”\"" && !noise.matches(p.text.trim()) }) from--; if (from > 0 && x[from - 1].kind in listOf(Para.H1, Para.H2)) from--; return x.subList(from, b + 1) }
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    /** Written so that [Epub.blocks] reads the same paragraphs again. */
    fun html(l: List<Para>) = l.joinToString("\n") { p -> when (p.kind) { Para.LINE -> "<hr>"; Para.H1 -> "<h2>${esc(p.text)}</h2>"; Para.H2 -> "<h3>${esc(p.text)}</h3>"; else -> { val s = StringBuilder(); var at = 0; p.spans.sortedBy { it.first }.forEach { (x, y, k) -> if (x >= at && y <= p.text.length && y > x) { s.append(esc(p.text.substring(at, x))); val o = (if (k and 1 != 0) "<b>" else "") + (if (k and 2 != 0) "<i>" else ""); val c = (if (k and 2 != 0) "</i>" else "") + (if (k and 1 != 0) "</b>" else ""); s.append(o).append(esc(p.text.substring(x, y))).append(c); at = y } }; s.append(esc(p.text.substring(at))); "<p>$s</p>" } } }
    fun list(db: Db) = db.reads.filter { it.kind == "web" }
    fun of(r: Read) = Store.db.more.items.firstOrNull { it.id == r.id && it.kind == KIND } ?: Item(r.id, KIND)
    private fun fetch(u: String): String { val c = java.net.URL(u).openConnection() as java.net.HttpURLConnection; c.connectTimeout = 12_000; c.readTimeout = 20_000; c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12; Mobile) TAYNUM/3.7"); c.setRequestProperty("Accept", "text/html"); try { check(c.responseCode in 200..299) { "${c.responseCode}" }; return c.inputStream.use { i -> val o = java.io.ByteArrayOutputStream(); val b = ByteArray(65536); while (o.size() < 6_000_000) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n) }; Epub.text(o.toByteArray()) } } finally { c.disconnect() } }
    private fun keep(p: Page, link: String, tag: String): String { val n = Att.fresh("html"); Att.file(n).writeText(html(p.l)); val now = System.currentTimeMillis(); val r = Read(Store.id(), p.title, p.by.ifEmpty { p.site }, n, "web", "", 0, p.l.size, 0, now); Store.edit { it.copy(reads = it.reads + r) }; Items.save(Item(r.id, KIND, mapOf("link" to link, "site" to p.site, "min" to "${p.min}", "tags" to tag).filterValues { it.isNotEmpty() }, at = now)); return r.id }
    /** Brings an article onto the phone. Returns its id, or null and the reason. */
    suspend fun save(raw: String, tag: String = ""): Pair<String?, String> { val link = raw.trim().let { if (it.startsWith("http://")) "https://" + it.drop(7) else if ("://" in it) it else "https://$it" }; list(Store.db).firstOrNull { of(it).s("link") == link }?.let { return it.id to "" }
        val p = withContext(Dispatchers.IO) { runCatching { read(fetch(link), link) }.onFailure { android.util.Log.w("Art", "$link $it") }.getOrNull() } ?: return null to "The page could not be loaded. Check the internet, or paste the words."; if (p.words < 120) return null to "This page does not give out its words. Open it, copy the text and paste it here."; return withContext(Dispatchers.Main) { keep(p, link, tag) } to "" }
    fun paste(title: String, text: String): String { val l = Epub.plainText(text); return keep(Page(title.trim().ifEmpty { l.first().text.take(70) }, "", "Pasted", l), "", "") }
    fun delete(r: Read) { val i = of(r); val d = Store.db; Store.edit { it.copy(reads = it.reads - r) }; more { m -> m.copy(items = m.items.filter { it.id != r.id }) }; Store.toast = Store.Toast("Deleted") { Store.edit { it.copy(reads = it.reads + r) }; if (d.more.items.any { it.id == i.id }) Items.save(i) } }
    /** Lines the user marked, a few each day, the same ones all day. */
    fun lines(l: List<Read>, day: LocalDate, n: Int = 3): List<Pair<Read, Mark>> { val all = l.flatMap { r -> r.marks.filter { it.lit }.map { r to it } }; if (all.isEmpty()) return all; val s = Math.floorMod(day.toEpochDay().toInt() * n, all.size); return (0 until minOf(n, all.size)).map { all[(s + it) % all.size] } } }

@Composable fun ArticlesPage(nav: Nav, pad: PaddingValues) { val db = Store.db; val c = LocalContext.current; val sc = rememberCoroutineScope(); val all = Art.list(db).sortedByDescending { maxOf(it.at, it.added) }; var tab by rememberSaveable { mutableStateOf("To read") }; var tag by rememberSaveable { mutableStateOf("") }; var q by rememberSaveable { mutableStateOf("") }; var add by remember { mutableStateOf(false) }; var busy by remember { mutableStateOf("") }; var menu by remember { mutableStateOf<Read?>(null) }; var inText by remember { mutableStateOf<Set<String>>(emptySet()) }; val now = LocalDate.now()
    fun get(link: String, t: String, open: Boolean) { if (busy.isNotEmpty()) return; busy = link; sc.launch { val (id, why) = Art.save(link, t); busy = ""; if (id == null) Store.toast = Store.Toast(why) else if (open) nav.go("read", id) else Store.toast = Store.Toast("Saved. You can read it without internet") } }
    if (add) AddArticle({ add = false }, { add = false; get(it, "", false) }) { add = false; nav.go("read", it) }; menu?.let { r -> ArticleMenu(r, nav) { menu = null } }
    LaunchedEffect(q, db.reads.size) { delay(300); inText = if (q.trim().length < 3) emptySet() else withContext(Dispatchers.IO) { all.filter { r -> runCatching { Att.file(r.file).readText().contains(q.trim(), true) }.getOrDefault(false) }.map { it.id }.toSet() } }
    val tags = all.flatMap { Art.of(it).l("tags") }.distinct().sorted(); val l = all.filter { r -> val i = Art.of(r); (q.isNotBlank() || when (tab) { "To read" -> !r.done; "Short" -> !r.done && i.n("min") <= 5; "Favourites" -> i.on("fav"); else -> r.done }) && (tag.isEmpty() || tag in i.l("tags")) && (q.isBlank() || r.title.contains(q.trim(), true) || r.author.contains(q.trim(), true) || r.id in inText) }; val lines = Art.lines(all, now)
    Shell("Articles", if (all.isEmpty()) "Save now, read later, without internet" else "${all.count { !it.done }} to read, ${all.count { it.done }} read", nav, pad, { IcoBtn("plus", "Add an article", pal.onWall) { add = true } }) {
        if (busy.isNotEmpty()) item("busy") { Card { Txt("Fetching the article", 16.sp, m = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) } }
        if (all.isEmpty()) first("Your own reading list", "Paste a link, or press Share in the browser and choose TAYNUM. The app takes away ads and menus, reads aloud, and keeps the lines you mark.", "Add an article") { add = true }
        if (lines.isNotEmpty() && q.isBlank()) item("lines") { Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Txt("Lines you marked, for today", 14.sp, c = Color.White.copy(alpha = .7f)); lines.forEach { (r, k) -> Column(Modifier.fillMaxWidth().clickable { nav.go("read", r.id) }.padding(top = 11.dp)) { Txt(k.text, 17.sp, c = Color.White, max = 5, lh = 25.sp); Txt(r.title, 13.sp, c = Gold, m = Modifier.padding(top = 3.dp), max = 1) } } } }
        if (all.size > 2) item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Search titles and words", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear", pal.mut) { q = "" } } }
        if (all.isNotEmpty()) { item("tabs") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { listOf("To read", "Short", "Favourites", "Read").forEach { t -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(t, tab == t && q.isBlank()) { tab = t; q = "" } } }; tags.forEach { t -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(t, tag == t, "tag") { tag = if (tag == t) "" else t } } } } }
            if (l.isEmpty()) item("none") { Empty(if (q.isNotBlank()) "Nothing found" else if (tab == "Short") "No short ones" else if (tab == "To read") "All read" else "Nothing here yet", if (tab == "Short") "Articles of up to five minutes stand here." else "Choose one of the famous ones below.") }
            items(l, { it.id }) { r -> val i = Art.of(r); Card(Modifier.animateItem()) { Row(Modifier.fillMaxWidth().clickable { nav.go("read", r.id) }.padding(start = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Row(Modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (i.on("fav")) Ico("heart-on", 14.dp, Color(0xFFE5486B), label = "Favourite"); Txt(listOf(i.s("site"), "${i.s("min")} min").joinToString(", "), 13.sp, c = pal.mut, max = 1) }; Txt(r.title, 17.sp, FontWeight.SemiBold, m = Modifier.padding(top = 2.dp), max = 3, lh = 23.sp); val p = Books.part(r); if (p > 0 && !r.done) Box(Modifier.padding(top = 7.dp).fillMaxWidth().height(4.dp).background(pal.line, CircleShape)) { Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(pal.ac, CircleShape)) }; val n = r.marks.count { it.lit }; if (n > 0) Txt(plural(n, "line") + " marked", 13.sp, c = pal.ac, m = Modifier.padding(top = 4.dp)) }; IcoBtn("ellipsis", "More for ${r.title}", pal.mut) { menu = r } } } } }
        val have = all.map { Art.of(it).s("link") }.toSet(); item("fh") { Head("Famous articles", Art.Known.size) }; items(Art.Known, { it.link }) { f -> var open by remember { mutableStateOf(false) }; Card { Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 7.dp)) { Txt("${f.by}, ${f.tag}", 13.sp, c = pal.mut); Txt(f.title, 17.sp, FontWeight.SemiBold, m = Modifier.padding(top = 2.dp), lh = 23.sp); Txt(f.ur, 15.sp, c = pal.mut, m = Modifier.padding(top = 3.dp), lh = 21.sp); if (open) Txt(f.what, 16.sp, m = Modifier.padding(top = 8.dp), lh = 24.sp) }
            if (open) Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { Btn2("In the browser", Modifier.weight(1f)) { runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(f.link))) } }; Btn(if (f.link in have) "Read" else if (busy == f.link) "Fetching" else "Save and read", Modifier.weight(1f), busy.isEmpty()) { get(f.link, f.tag, true) } } } }
        item("write") { Card { Line2("Write your own article", "A page in Notes with a plan: beginning, three points, example, end", icon = "pencil") { val n = Memo(Store.id(), "My article", "> One sentence: what shall the reader take home?\\n## Beginning\\nA moment, a question or a number that surprises.\\n## First point\\n\\n## Second point\\n\\n## Third point\\n\\n## An example from my own life\\n\\n## The end\\nWhat should the reader do tomorrow?".replace("\\n", "\n"), System.currentTimeMillis(), icon = "✍️"); Store.edit { it.copy(memos = it.memos + n) }; nav.go("note", n.id) } } } } }
@Composable private fun AddArticle(close: () -> Unit, link: (String) -> Unit, done: (String) -> Unit) { val c = LocalContext.current; val clip = remember { runCatching { c.getSystemService(android.content.ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(c)?.toString() }.getOrNull().orEmpty() }; var u by remember { mutableStateOf(Know.link(clip).orEmpty()) }; var words by remember { mutableStateOf(false) }; var t by remember { mutableStateOf("") }; var x by remember { mutableStateOf("") }; val b = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    Sheet("Add an article", close) { if (!words) { Field(u, { u = it }, "Link of the article", b); Btn("Save for later", Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), u.trim().length > 5 && '.' in u) { link(Know.link(u) ?: u) }; Lnk("Paste the words instead", Modifier.padding(horizontal = 12.dp)) { words = true }; Spacer(Modifier.height(14.dp)) } else { Field(t, { t = it }, "Title", b); Field(x, { x = it }, "Paste the text here", b.heightIn(min = 140.dp, max = 280.dp), one = false); Btn("Save", Modifier.fillMaxWidth().padding(20.dp), x.isNotBlank()) { done(Art.paste(t, x)) } } } }
@Composable private fun ArticleMenu(r: Read, nav: Nav, close: () -> Unit) { val c = LocalContext.current; val i = Art.of(r); var tag by remember { mutableStateOf(false) }; if (tag) { AskName("Tags", "Such as Work, Money", close, i.l("tags").joinToString(", ")) { s -> Items.save(Art.of(r).put("tags", s.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("|"))) }; return }
    Sheet(r.title, close) { Option(if (i.on("fav")) "Not a favourite" else "Favourite", false, if (i.on("fav")) "heart-on" else "heart") { close(); Items.save(i.put("fav", if (i.on("fav")) "" else "1")) }; Option(if (r.done) "Put back to read" else "I have read it", false, "circle-check") { close(); Books.change(r.id) { it.copy(done = !it.done, pos = if (it.done) 0 else it.pos) } }; Option("Tags", false, "tag") { tag = true }
        Option("Short version with Claude", false, "sparkles") { close(); val t = runCatching { Epub.blocks(Att.file(r.file).readText(), "").filter { it.kind < Para.PIC }.joinToString("\n\n") { it.text } }.getOrDefault(""); Claude.ask(c, "Give me the key ideas of this article in Roman Urdu, in five short points, and one thing I can do today.\n\n${r.title}\n${i.s("link")}\n\n${t.take(24_000)}") }
        Option("Read tomorrow", false, "calendar-plus") { close(); nav.add(LocalDate.now().plusDays(1), text = "Read: ${r.title}") }; if (i.s("link").isNotEmpty()) { Option("Send the link", false, "send") { close(); sendCard(c, "${r.title}\n${i.s("link")}", emptyList()) }; Option("Open in the browser", false, "link") { close(); runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(i.s("link")))) } } }; Option("Delete", false, "trash-2", Prio[0]) { close(); Art.delete(r) }; Spacer(Modifier.height(14.dp)) } }
