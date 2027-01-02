@file:OptIn(ExperimentalFoundationApi::class, FlowPreview::class)
package com.tayyab.priora

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

class Paper(val name: String, val bg: Color, val ink: Color, val mut: Color)
val Papers = listOf(Paper("Paper", Color(0xFFFCFBF7), Color(0xFF1C1C1E), Color(0xFF6C6A64)), Paper("Sepia", Color(0xFFF3E6CB), Color(0xFF3F3021), Color(0xFF7D6A50)), Paper("Mint", Color(0xFFDDEBDD), Color(0xFF1D3325), Color(0xFF557060)), Paper("Night", Color(0xFF111214), Color(0xFFD3D3D6), Color(0xFF8C8C92)))
fun papers() = Papers.firstOrNull { it.name == Store.db.paper } ?: Papers[0]

object Books {
    private val io: CoroutineScope = MainScope()
    var busy by mutableStateOf(false); private set
    fun find(id: String) = Store.db.reads.firstOrNull { it.id == id }
    fun change(id: String, f: (Read) -> Read) = Store.edit { d -> d.copy(reads = d.reads.map { if (it.id == id) f(it) else it }) }
    fun part(r: Read) = if (r.done) 1f else if (r.total < 2) 0f else (r.pos / (r.total - 1f)).coerceIn(0f, 1f)
    fun streak(now: LocalDate) = Memos.streak(now, Store.db.readDays.filterValues { it > 0 }.keys)
    /** Copies a book into the app and puts it on the shelf. */
    fun add(c: Context, u: Uri, done: (String?) -> Unit) { busy = true; io.launch { var why = "This book could not be opened"; val r = withContext(Dispatchers.IO) { val s = Att.take(c, u, 300L * 1024 * 1024); if (s == null) null else runCatching { val f = Att.file(s); val head = f.inputStream().use { i -> val b = ByteArray(1024); val n = i.read(b); b.copyOf(maxOf(n, 0)) }; val name = Att.name(s).substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "Book" }; val now = System.currentTimeMillis()
            if (String(head, Charsets.ISO_8859_1).contains("%PDF")) { val p = try { Pdf(s) } catch (e: SecurityException) { why = "This PDF is locked with a password"; throw e }; try { Read(Store.id(), name, "", s, "pdf", p.page(0, 420)?.let(::jpg) ?: "", 0, p.count, 0, now) } finally { p.close() } }
            else if (head.size > 3 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) { why = "This file is not a book. PDF, EPUB and text files can be read"; val b = Epub.read(f); if (b.blocks.none { it.text.isNotEmpty() && it.kind < Para.PIC }) { why = "This book is protected by its shop and can't be opened here"; error("empty") }; Read(Store.id(), b.title.ifEmpty { name }, b.author, s, "epub", b.cover?.let { Epub.picture(f, it) }?.let { x -> small(x) }?.let(::jpg) ?: "", 0, b.blocks.size, 0, now) }
            else { why = "This file is not a book. PDF, EPUB and text files can be read"; require(f.length() < 20_000_000 && head.isNotEmpty() && (head.none { it == 0.toByte() } || head[0] == 0xFF.toByte() || head[0] == 0xFE.toByte())); val b = Epub.plainText(Epub.text(f.readBytes())); require(b.isNotEmpty()); Read(Store.id(), name, "", s, "txt", "", 0, b.size, 0, now) } }.onFailure { Att.file(s).delete() }.getOrNull() }
        busy = false; if (r == null) Store.toast = Store.Toast(why) else Store.edit { it.copy(reads = it.reads + r) }; done(r?.id) } }
    private fun small(b: ByteArray): Bitmap? { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(b, 0, b.size, o); o.inJustDecodeBounds = false; o.inSampleSize = maxOf(1, o.outWidth / 420); return BitmapFactory.decodeByteArray(b, 0, b.size, o) }
    private fun jpg(b: Bitmap): String { val n = Att.fresh("jpg"); Att.file(n).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 88, it) }; return n }
    fun load(r: Read): List<Para> = runCatching { val f = Att.file(r.file); if (r.kind == "web") Epub.blocks(f.readText(), "") else if (r.kind == "txt") Epub.plainText(Epub.text(f.readBytes())) else Epub.read(f).blocks }.getOrDefault(emptyList())
    /** Lines from a book go into one note, each under the last. */
    fun quote(id: String, s: String) { val r = find(id) ?: return; val q = Rich("${Rich.QUOTE}${s.trim()}").md(); val old = Store.db.memos.firstOrNull { it.id == r.note && it.trash == 0L }; val now = System.currentTimeMillis()
        if (old != null) Memos.change(old.id) { it.copy(body = it.body.trimEnd() + "\n\n" + q, at = now) } else { val n = Memo(Store.id(), r.title, (if (r.author.isEmpty()) "" else "*${r.author}*\n\n") + q, now, icon = if (r.kind == "web") "📰" else "📚", tags = listOf(if (r.kind == "web") "articles" else "books")); Store.edit { d -> d.copy(memos = d.memos + n, reads = d.reads.map { if (it.id == id) it.copy(note = n.id) else it }) } }
        Store.toast = Store.Toast("Kept in Notes") }
}

/** Pages of a PDF. The phone allows one page at a time to be drawn. */
class Pdf(s: String) { private val fd = ParcelFileDescriptor.open(Att.file(s), ParcelFileDescriptor.MODE_READ_ONLY); private val r = try { PdfRenderer(fd) } catch (e: Exception) { fd.close(); throw e }; private var shut = false; val count = r.pageCount
    @Synchronized fun shape(i: Int): Float = if (shut) 1.4f else runCatching { r.openPage(i).use { it.height.toFloat() / it.width } }.getOrDefault(1.4f)
    @Synchronized fun page(i: Int, w: Int): Bitmap? = if (shut) null else runCatching { r.openPage(i).use { p -> val h = (w.toLong() * p.height / p.width).toInt().coerceIn(1, 6000); Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { it.eraseColor(android.graphics.Color.WHITE); p.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) } } }.getOrNull()
    @Synchronized fun close() { if (!shut) { shut = true; r.close(); fd.close() } } }

/** Reads paragraphs aloud with the phone's own voice, one after the other. */
class Teller(c: Context, val next: (Int) -> Int?, val text: (Int) -> String) { var at by mutableStateOf<Int?>(null); private var ready = false; private val main = Handler(Looper.getMainLooper()); private var run = 0
    private val t: TextToSpeech = TextToSpeech(c.applicationContext) { ok -> main.post { ready = ok == TextToSpeech.SUCCESS; if (!ready) { at = null; Store.toast = Store.Toast("This phone has no reading voice. Install Speech Services by Google") } else at?.let(::say) } }
    init { t.setOnUtteranceProgressListener(object : UtteranceProgressListener() { override fun onStart(id: String?) {}; override fun onDone(id: String?) = over(id)
        @Deprecated("") override fun onError(id: String?) = over(id) }) }
    private fun over(id: String?) { main.post { val i = at; if (i != null && id == "$run-end") { val n = next(i); if (n == null) at = null else say(n) } } }
    fun say(i: Int) { at = i; if (!ready) return; run++; val s = text(i); val l = if (s.any { it in '\u0600'..'\u06ff' }) Locale("ur", "PK") else Locale.ENGLISH; if (t.setLanguage(l) < 0) { stop(); Store.toast = Store.Toast(if (l.language == "ur") "Add the Urdu voice in the phone's text-to-speech settings" else "The voice for this language is not installed"); return }
        val parts = s.chunked(3500).ifEmpty { listOf(" ") }; parts.forEachIndexed { k, p -> t.speak(p, if (k == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, if (k == parts.lastIndex) "$run-end" else "$run-$k") } }
    fun stop() { at = null; run++; t.stop() }; fun close() { at = null; t.stop(); t.shutdown() } }

@Composable private fun Front(r: Read, m: Modifier) { var i by remember(r.cover) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(r.cover) { if (r.cover.isNotEmpty()) i = withContext(Dispatchers.IO) { Att.picture(r.cover, 400) } }
    val c = colorOf(Colors.keys.elementAt(Math.floorMod(r.title.hashCode(), 12))); Box(m.clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp)).background(c)) { val p = i; if (p != null) Image(p, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Txt(r.title, 14.sp, FontWeight.SemiBold, onColor(c), Modifier.padding(start = 14.dp, top = 14.dp, end = 8.dp), 5, lh = 18.sp); Box(Modifier.width(6.dp).fillMaxHeight().background(Color.Black.copy(alpha = .14f))) } }
@Composable private fun Bar(p: Float, m: Modifier = Modifier, h: Dp = 5.dp) = Box(m.fillMaxWidth().height(h).background(pal.line, RoundedCornerShape(3.dp))) { Box(Modifier.fillMaxWidth(p.coerceIn(0f, 1f)).fillMaxHeight().background(pal.ac, RoundedCornerShape(3.dp))) }

@Composable fun Shelf(nav: Nav, pad: PaddingValues) { val db = Store.db; val c = LocalContext.current; val now = LocalDate.now(); var goal by remember { mutableStateOf(false) }; var name by remember { mutableStateOf<Read?>(null) }; val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) Books.add(c, u) {} }
    val open = { runCatching { pick.launch(arrayOf("application/pdf", "application/epub+zip", "text/plain", "application/octet-stream")) }; Unit }
    if (goal) Sheet("Minutes a day", { goal = false }) { listOf(5, 10, 15, 20, 30, 45, 60).forEach { n -> Option("$n minutes", db.readGoal == n) { Store.edit { it.copy(readGoal = n) }; goal = false } } }
    name?.let { r -> AskName("Title", "Title of the book", { name = null }, r.title) { x -> if (x.isNotBlank()) Books.change(r.id) { it.copy(title = x.trim()) } } }
    val l = db.reads.filter { it.kind != "web" }.sortedWith(compareBy<Read> { it.done }.thenByDescending { maxOf(it.at, it.added) }); val cur = l.firstOrNull { !it.done && it.at > 0 }; val min = db.readDays[now.toString()] ?: 0; val streak = Books.streak(now)
    Box(Modifier.fillMaxSize()) { Column { Hero("Library", if (l.isEmpty()) "Your books, on this phone" else plural(l.size, "book"), pad.calculateTopPadding(), { nav.back() })
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = pad.calculateBottomPadding() + 76.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item("day", { GridItemSpan(3) }) { Column(Modifier.clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { goal = true }.padding(18.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Txt("$min of ${db.readGoal} minutes today", 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); if (streak > 0) { Ico("flame", 17.dp, Color(0xFFF08A00)); Txt(plural(streak, "day"), 14.sp, FontWeight.Medium, m = Modifier.padding(start = 5.dp)) } }; Bar(min / db.readGoal.toFloat(), Modifier.padding(top = 12.dp), 7.dp) } }
            if (cur != null) item("go", { GridItemSpan(3) }) { Row(Modifier.clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { nav.go("read", cur.id) }.padding(16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Front(cur, Modifier.size(74.dp, 108.dp)); Column(Modifier.weight(1f)) { Txt("Go on reading", 14.sp, FontWeight.Medium, pal.ac); Txt(cur.title, 18.sp, FontWeight.SemiBold, max = 2); if (cur.author.isNotEmpty()) Txt(cur.author, 14.sp, c = pal.mut, max = 1); Bar(Books.part(cur), Modifier.padding(top = 10.dp)); Txt(where(cur), 13.sp, c = pal.mut, m = Modifier.padding(top = 5.dp)) } } }
            if (l.isEmpty()) item("none", { GridItemSpan(3) }) { Column(Modifier.clip(RoundedCornerShape(18.dp)).background(pal.card).padding(20.dp)) { Txt("Add your first book", 18.sp, FontWeight.SemiBold); Txt("PDF, EPUB and text files from this phone. The app remembers your page, reads aloud, and keeps good lines in Notes.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp)) } }
            items(l, { it.id }) { r -> Column(Modifier.animateItem().clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { nav.go("read", r.id) }.padding(9.dp)) { Front(r, Modifier.fillMaxWidth().aspectRatio(.69f)); Txt(r.title, 14.sp, FontWeight.Medium, m = Modifier.padding(top = 7.dp).heightIn(min = 36.dp), max = 2, lh = 18.sp); Row(verticalAlignment = Alignment.CenterVertically) { Txt(if (r.done) "Read" else if (r.at == 0L) "New" else "${(Books.part(r) * 100).toInt()}%", 13.sp, c = pal.mut, m = Modifier.weight(1f)); CompositionLocalProvider(LocalCard provides false) { Menu("ellipsis", "Options for ${r.title}", listOfNotNull("Change the title" to { name = r }, (if (r.done) "Read it again" else "Mark as read") to { Books.change(r.id) { it.copy(done = !r.done, pos = if (r.done) 0 else it.pos, at = System.currentTimeMillis()) } }, if (db.memos.any { it.id == r.note && it.trash == 0L }) "Open its notes" to { nav.go("note", r.note) } else null, "Remove" to { Store.edit { d -> d.copy(reads = d.reads.filter { it.id != r.id }) }; Store.toast = Store.Toast("Removed from the library") { Store.edit { it.copy(reads = it.reads + r) } } })) } } } } } }
        Row(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = pad.calculateBottomPadding()).height(56.dp).clip(RoundedCornerShape(18.dp)).background(pal.ac).clickable(!Books.busy, onClick = open).padding(horizontal = 20.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Ico("plus", 23.dp, pal.onAc); Txt(if (Books.busy) "Adding the book" else "Add a book", 16.sp, FontWeight.SemiBold, pal.onAc) } } }
private fun where(r: Read) = if (r.kind == "pdf") "Page ${r.pos + 1} of ${r.total}" else "${(Books.part(r) * 100).toInt()}% read"

@Composable fun ReadPage(id: String, nav: Nav, pad: PaddingValues) { val r = Books.find(id); if (r == null) { LaunchedEffect(id) { nav.back() }; return }
    val c = LocalContext.current; val v = LocalView.current; val paper = papers(); val pdf = r.kind == "pdf"; val sc = rememberCoroutineScope(); val db = Store.db
    var bars by remember { mutableStateOf(true) }; var pick by remember { mutableStateOf("") }; var line by remember { mutableIntStateOf(-1) }; var blocks by remember(id) { mutableStateOf<List<Para>?>(null) }; var doc by remember(id) { mutableStateOf<Pdf?>(null) }; var shapes by remember(id) { mutableStateOf<List<Float>>(emptyList()) }; var bad by remember(id) { mutableStateOf(false) }; val st = rememberSaveable(id, saver = LazyListState.Saver) { LazyListState(r.pos) }; var zoom by remember { mutableFloatStateOf(1f) }
    val tell = remember(id) { mutableStateOf<Teller?>(null) }
    LaunchedEffect(id) { withContext(Dispatchers.IO) { if (pdf) { val d = runCatching { Pdf(r.file) }.getOrNull(); val s = d?.let { x -> List(x.count) { x.shape(it) } }; withContext(Dispatchers.Main) { doc = d; shapes = s ?: emptyList(); bad = d == null } } else { val b = Books.load(r); withContext(Dispatchers.Main) { blocks = b; bad = b.isEmpty() } } }; Books.change(id) { it.copy(at = System.currentTimeMillis()) } }
    DisposableEffect(id) { v.keepScreenOn = true; onDispose { v.keepScreenOn = false; tell.value?.close(); val d = doc; Thread { d?.close() }.start() } }
    // Only time with the book in front of you counts.
    LaunchedEffect(id) { while (true) { delay(60_000); if ((c as? ComponentActivity)?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) { val k = LocalDate.now().toString(); Store.edit { it.copy(readDays = it.readDays + (k to (it.readDays[k] ?: 0) + 1)) } } } }
    val total = if (pdf) shapes.size else blocks?.size ?: 0
    fun keep() { if (total > 0 && st.layoutInfo.totalItemsCount >= total) { val p = if (!st.canScrollForward) total - 1 else st.firstVisibleItemIndex.coerceAtMost(total - 1); val x = Books.find(id) ?: return; if (x.pos != p || x.total != total) Books.change(id) { it.copy(pos = p, total = total, at = System.currentTimeMillis()) } } }
    LaunchedEffect(id, total) { if (total > 0) snapshotFlow { st.firstVisibleItemIndex to st.canScrollForward }.debounce(700).collect { keep() } }
    DisposableEffect(id, total) { onDispose { keep() } }
    val heads = remember(blocks) { blocks.orEmpty().withIndex().filter { it.value.kind == Para.H1 || it.value.kind == Para.H2 }.map { it.index to it.value } }
    fun jump(i: Int) { sc.launch { st.scrollToItem(i.coerceIn(0, maxOf(0, total - 1))) } }
    fun speak(i: Int) { val b = blocks ?: return; val t = tell.value ?: Teller(c, { k -> (k + 1 until b.size).firstOrNull { b[it].kind < Para.PIC } }, { b[it].text }).also { tell.value = it }; ((i until b.size).firstOrNull { b[it].kind < Para.PIC })?.let(t::say) }
    val told = tell.value?.at; LaunchedEffect(told) { if (told != null && st.layoutInfo.visibleItemsInfo.none { it.index == told && it.offset >= 0 && it.offset + minOf(it.size, 300) < st.layoutInfo.viewportEndOffset - 260 }) st.animateScrollToItem(told, -160) }
    val here by remember(total) { derivedStateOf { if (total > 0 && !st.canScrollForward && st.layoutInfo.totalItemsCount > 0) total - 1 else st.firstVisibleItemIndex } }
    val marked = r.marks.any { !it.lit && it.pos == here }; val toggle = { bars = !bars }
    Box(Modifier.fillMaxSize().background(paper.bg)) {
        if (bad) Column(Modifier.align(Alignment.Center).padding(30.dp)) { Txt("This book could not be opened", 18.sp, FontWeight.SemiBold, paper.ink); Txt("Its file may be damaged. Remove it and add it again.", 15.sp, c = paper.mut, m = Modifier.padding(top = 4.dp)) }
        else if (total == 0) Txt("Opening the book", 16.sp, c = paper.mut, m = Modifier.align(Alignment.Center))
        else if (pdf) Pages(doc!!, shapes, st, zoom, { zoom = it }, paper, pad, toggle)
        else Words(r, blocks!!, st, paper, pad, told, toggle) { line = it }
        AnimatedVisibility(bars, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) { Row(Modifier.fillMaxWidth().background(paper.bg).padding(top = pad.calculateTopPadding() + 4.dp, start = 6.dp, end = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) { IcoBtn("arrow-left", "Back", paper.ink) { nav.back() }; Txt(r.title, 16.sp, FontWeight.SemiBold, paper.ink, Modifier.weight(1f).padding(horizontal = 4.dp), 1)
            if (!pdf) IcoBtn("search", "Search in the book", paper.ink) { pick = "find" }; IcoBtn("bookmark", if (marked) "Remove the bookmark" else "Bookmark this page", if (marked) Gold else paper.ink) { Books.change(id) { x -> x.copy(marks = if (marked) x.marks.filter { it.lit || it.pos != here } else x.marks + Mark(here, blocks?.drop(here)?.firstOrNull { it.kind < Para.PIC }?.text?.take(120) ?: "Page ${here + 1}", false, System.currentTimeMillis())) } }; IcoBtn("list", "Contents and marks", paper.ink) { pick = "list" }; IcoBtn("a-large-small", "Text and paper", paper.ink) { pick = "look" } } }
        AnimatedVisibility(bars && total > 0, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) { Row(Modifier.fillMaxWidth().background(paper.bg).padding(start = 16.dp, end = 12.dp, top = 2.dp, bottom = maxOf(4.dp, pad.calculateBottomPadding() - 22.dp)), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { var drag by remember { mutableStateOf<Float?>(null) }; val p = drag ?: here.toFloat()
            Slider(p.coerceIn(0f, maxOf(1f, total - 1f)), { drag = it }, Modifier.weight(1f).semantics { contentDescription = "Place in the book" }, valueRange = 0f..maxOf(1f, total - 1f), onValueChangeFinished = { drag?.let { jump(it.toInt()) }; drag = null }, colors = SliderDefaults.colors(thumbColor = pal.ac, activeTrackColor = pal.ac, inactiveTrackColor = paper.mut.copy(alpha = .3f)))
            Digits(if (pdf) "${p.toInt() + 1} / $total" else "${(p / maxOf(1, total - 1) * 100).toInt()}%", 14.sp, paper.mut); if (!pdf) IcoBtn(if (told != null) "pause" else "volume-2", if (told != null) "Stop reading aloud" else "Read aloud", if (told != null) pal.ac else paper.ink) { if (told != null) tell.value?.stop() else speak(here) } } }
        if (here >= total - 1 && total > 0 && !r.done && bars && !st.canScrollForward) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = pad.calculateBottomPadding() + 44.dp)) { Btn(if (r.kind == "web") "I have read it" else "Finished this book") { Books.change(id) { it.copy(done = true) }; Store.toast = Store.Toast("Well read") ; nav.back() } } }
    val end = { pick = "" }
    if (line >= 0) blocks?.getOrNull(line)?.let { b -> val i = line; val lit = r.marks.any { it.lit && it.pos == i }; val shut = { line = -1 }
        Sheet("This paragraph", shut) { Txt(b.text, 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 6.dp), max = 4)
            Option("Keep in Notes", false, "notebook-pen") { shut(); Books.quote(id, b.text) }; Option(if (lit) "Remove the highlight" else "Highlight", false, "highlighter") { shut(); Books.change(id) { x -> x.copy(marks = if (lit) x.marks.filter { !it.lit || it.pos != i } else x.marks + Mark(i, b.text.take(300), true, System.currentTimeMillis())) } }
            Option("Read aloud from here", false, "volume-2") { shut(); speak(i) }; Option("Copy", false, "copy") { shut(); (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Book", b.text)) }
            Option("Share", false, "send") { shut(); c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${b.text}\n\n${r.title}" + if (r.author.isEmpty()) "" else ", ${r.author}"), "Share")) } } }
    when (pick) { "look" -> Sheet("Text and paper", end) { Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(9.dp)) { Papers.forEach { p -> Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp)).background(if (p.name == paper.name) pal.ac else pal.line).padding(2.dp).clip(RoundedCornerShape(11.dp)).background(p.bg).clickable { Store.edit { it.copy(paper = p.name) } }.padding(vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("Aa", color = p.ink, fontSize = 21.sp, fontFamily = if (db.serif) FontFamily.Serif else Geist); Txt(p.name, 13.sp, c = p.ink) } } }
            Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (pdf) "Page size" else "Text size", 16.sp, m = Modifier.weight(1f)); IcoBtn("minus", "Smaller") { if (pdf) zoom = maxOf(1f, zoom - .25f) else Store.edit { it.copy(readSize = maxOf(13, it.readSize - 1)) } }; Digits(if (pdf) "${(zoom * 100).toInt()}%" else "${db.readSize}", 17.sp, pal.ink); IcoBtn("plus", "Larger") { if (pdf) zoom = minOf(4f, zoom + .25f) else Store.edit { it.copy(readSize = minOf(34, it.readSize + 1)) } } }
            if (!pdf) Segment(listOf("Book letters", "Clean letters"), if (db.serif) "Book letters" else "Clean letters", Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { x -> Store.edit { it.copy(serif = x == "Book letters") } } }
        "find" -> Sheet("Search in the book", end) { var q by remember { mutableStateOf("") }; var hits by remember { mutableStateOf<List<Pair<Int, String>>?>(null) }; LaunchedEffect(q) { delay(250); hits = if (q.trim().length < 2) null else withContext(Dispatchers.Default) { blocks.orEmpty().asSequence().withIndex().filter { it.value.kind < Para.PIC }.mapNotNull { (i, b) -> val a = b.text.indexOf(q.trim(), ignoreCase = true); if (a < 0) null else i to ((if (a > 40) "…" else "") + b.text.substring(maxOf(0, a - 40), minOf(b.text.length, a + 90))) }.take(60).toList() } }
            Field(q, { q = it }, "Word or line", Modifier.padding(horizontal = 20.dp, vertical = 6.dp)); hits?.let { h -> if (h.isEmpty()) Txt("Nothing found", 15.sp, c = pal.mut, m = Modifier.padding(20.dp)); h.forEach { (i, s) -> Option(s, false, sub = "${i * 100 / maxOf(1, total - 1)}%") { end(); jump(i) } } } }
        "list" -> Sheet("Contents and marks", end) { val mk = r.marks.sortedBy { it.pos }; if (mk.isEmpty() && heads.isEmpty()) Txt(if (pdf) "Bookmarks you add are listed here." else "Bookmarks and highlights you add are listed here.", 15.sp, c = pal.mut, m = Modifier.padding(20.dp))
            mk.forEach { k -> Option(k.text.take(90), false, if (k.lit) "highlighter" else "bookmark", Gold, sub = if (pdf) "Page ${k.pos + 1}" else "${k.pos * 100 / maxOf(1, total - 1)}%") { end(); jump(k.pos) } }; if (mk.isNotEmpty() && heads.isNotEmpty()) Rule(Modifier.padding(vertical = 6.dp)); val cur = heads.lastOrNull { it.first <= here }?.first; heads.take(400).forEach { (i, b) -> Option(b.text.take(90), i == cur) { end(); jump(i) } } } } }

@Composable private fun Words(r: Read, l: List<Para>, st: LazyListState, p: Paper, pad: PaddingValues, told: Int?, tap: () -> Unit, hold: (Int) -> Unit) { val size = Store.db.readSize; val font = if (Store.db.serif) FontFamily.Serif else Geist; val lit = r.marks.filter { it.lit }.map { it.pos }.toSet()
    LazyColumn(Modifier.fillMaxSize(), st, PaddingValues(start = 14.dp, end = 14.dp, top = pad.calculateTopPadding() + 62.dp, bottom = pad.calculateBottomPadding() + 110.dp)) { itemsIndexed(l) { i, b -> when (b.kind) {
        Para.LINE -> Box(Modifier.fillMaxWidth().height(56.dp).clickable(remember { MutableInteractionSource() }, null, onClick = tap), Alignment.Center) { Box(Modifier.size(54.dp, 1.dp).background(p.mut.copy(alpha = .5f))) }
        Para.PIC -> { var img by remember(b.text) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(b.text) { img = withContext(Dispatchers.IO) { Epub.picture(Att.file(r.file), b.text)?.let { x -> runCatching { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(x, 0, x.size, o); o.inJustDecodeBounds = false; o.inSampleSize = maxOf(1, o.outWidth / 1000); BitmapFactory.decodeByteArray(x, 0, x.size, o)?.asImageBitmap() }.getOrNull() } } }; Box(Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(vertical = 12.dp), Alignment.Center) { img?.let { Image(it, "Picture", Modifier.fillMaxWidth(if (it.width < 260) .4f else 1f), contentScale = ContentScale.FillWidth) } } }
        else -> { val head = b.kind != Para.P; val urdu = remember(b) { b.text.count { it in '\u0600'..'\u06ff' } > b.text.length / 4 }; val z = if (b.kind == Para.H1) size * 1.45f else if (head) size * 1.18f else size.toFloat()
            Text(remember(b) { buildAnnotatedString { append(b.text); b.spans.forEach { (x, y, k) -> addStyle(SpanStyle(fontWeight = if (k and 1 != 0) FontWeight.Bold else null, fontStyle = if (k and 2 != 0) FontStyle.Italic else null), x, y) } } },
                Modifier.fillMaxWidth().padding(top = if (head) 22.dp else 0.dp).clip(RoundedCornerShape(8.dp)).background(if (i == told) pal.ac.copy(alpha = .2f) else if (i in lit) Color(0xFFFFD84D).copy(alpha = if (p.name == "Night") .26f else .5f) else Color.Transparent).combinedClickable(remember { MutableInteractionSource() }, null, onLongClickLabel = "Highlight, keep or read aloud", onLongClick = { hold(i) }, onClick = tap).padding(horizontal = 8.dp, vertical = if (head) 6.dp else 7.dp),
                style = TextStyle(p.ink, z.sp, if (head) FontWeight.Bold else FontWeight.Normal, fontFamily = font, lineHeight = (z * if (urdu) 1.95f else if (head) 1.3f else 1.6f).sp, textDirection = TextDirection.Content, textAlign = TextAlign.Start)) } } } } }

@Composable private fun Pages(d: Pdf, shapes: List<Float>, st: LazyListState, zoom: Float, set: (Float) -> Unit, p: Paper, pad: PaddingValues, tap: () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) { val w = maxWidth; val side = rememberScrollState(); val z by rememberUpdatedState(zoom); val put by rememberUpdatedState(set); val sc = rememberCoroutineScope(); val px = with(LocalDensity.current) { w.toPx() }
    val was = remember { floatArrayOf(zoom) }; LaunchedEffect(zoom) { val k = zoom / was[0]; was[0] = zoom; if (k != 1f) { st.requestScrollToItem(st.firstVisibleItemIndex, (st.firstVisibleItemScrollOffset * k).toInt()) } }
    val filter = remember(p) { when (p.name) { "Night" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(-.76f, 0f, 0f, 0f, 211f, 0f, -.76f, 0f, 0f, 212f, 0f, 0f, -.76f, 0f, 214f, 0f, 0f, 0f, 1f, 0f))); "Paper" -> null; else -> ColorFilter.tint(p.bg, androidx.compose.ui.graphics.BlendMode.Multiply) } }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitEachGesture { awaitFirstDown(false, PointerEventPass.Initial); while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); if (e.changes.none { it.pressed }) break; if (e.changes.count { it.pressed } >= 2) { val k = e.calculateZoom(); if (k != 1f) put((z * k).coerceIn(1f, 4f)); e.changes.forEach { it.consume() } } } } }.horizontalScroll(side)) {
        LazyColumn(Modifier.width(w * zoom).fillMaxHeight(), st, PaddingValues(top = pad.calculateTopPadding() + 56.dp, bottom = pad.calculateBottomPadding() + 60.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { itemsIndexed(shapes) { i, s -> val sharp = (px * kotlin.math.ceil(zoom * 2 - .01f) / 2).coerceAtMost(2200f).toInt(); var img by remember(i) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(i, sharp) { delay(if (img == null) 40 else 220); withContext(Dispatchers.IO) { d.page(i, sharp) }?.let { img = it.asImageBitmap() } }
            Box(Modifier.fillMaxWidth().aspectRatio(1 / s.coerceIn(.2f, 5f)).background(if (p.name == "Night") Color(0xFF17181B) else if (p.name == "Paper") Color.White else p.bg).combinedClickable(remember { MutableInteractionSource() }, null, onDoubleClick = { if (z > 1f) put(1f) else { put(2f); sc.launch { delay(60); side.scrollTo((px / 2).toInt()) } } }, onClick = tap).semantics { contentDescription = "Page ${i + 1}" }) { img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, colorFilter = filter) } } } } } }
