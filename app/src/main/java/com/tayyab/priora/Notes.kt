@file:OptIn(ExperimentalLayoutApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

val Moods = listOf("😞" to "Hard", "😕" to "Low", "😐" to "Fine", "🙂" to "Good", "😄" to "Great")
val MoodColors = listOf("red", "orange", "yellow", "lime_green", "green")
private val Icons = "📓 📔 📒 📚 📝 💡 🎯 🚀 💼 🏠 🏢 💰 📈 🧾 🛒 🍽️ ✈️ 🚗 ❤️ 👨‍👩‍👧 🎓 🏋️ 🩺 🤲 🕌 🌙 ⭐ 🌱 🎉 🎂 📷 🎵 🔧 💻 🔑 📌".split(" ")
/** A question for each day of the diary, always the same one on the same day. */
private val Questions = listOf("What went well today?", "What are you thankful for?", "Who made today better?", "What did you learn?", "What would you do again?", "What was hard, and how did you handle it?", "What do you want to remember of today?", "What made you smile?", "What gave you energy?", "What is one thing for tomorrow?", "What did you finish that you had put off?", "How did you help someone?", "What surprised you?", "What can wait?")
fun question(d: LocalDate) = Questions[Math.floorMod(d.toEpochDay(), Questions.size.toLong()).toInt()]

/** The first web address in these texts. */
fun linkIn(vararg s: String) = s.firstNotNullOfOrNull { Regex("(?i)\\b(?:https?://|(?:[a-z0-9-]+\\.)*(?:zoom\\.us|meet\\.google\\.com|teams\\.microsoft\\.com|teams\\.live\\.com)/)[^\\s<>\"]+").find(it)?.value }?.trimEnd('.', ',', ')')?.let { if (it.startsWith("http", true)) it else "https://$it" }

class PageTemplate(val name: String, val icon: String, val cover: String, val body: String)
val PageTemplates = listOf(
    PageTemplate("Meeting", "🤝", "Study", "## Who\n- \n## What we talked about\n- \n## Decided\n- \n## To do\n- [ ] "),
    PageTemplate("Project plan", "🚀", "Summit", "> What will be true when this is done?\n## Goal\n\n## Steps\n- [ ] \n- [ ] \n- [ ] \n## Risks\n- \n## Money and people\n- "),
    PageTemplate("Week plan", "🗓️", "Horizon", "## Three things that matter\n1. \n2. \n3. \n## Monday\n- [ ] \n## Tuesday\n- [ ] \n## Wednesday\n- [ ] \n## Thursday\n- [ ] \n## Friday\n- [ ] \n## Weekend\n- [ ] "),
    PageTemplate("Interview notes", "💼", "Strategy", "## The company\n- \n## Why me\n- \n## Questions to ask\n- \n## Afterwards\n- "),
    PageTemplate("Book notes", "📚", "Coffee", "**Writer:** \n## In one line\n\n## Best ideas\n- \n## Words to keep\n> \n## What I will do\n- [ ] "),
    PageTemplate("Recipe", "🍽️", "Maple", "**For:** 4 people\n## You need\n- [ ] \n- [ ] \n## How\n1. \n2. \n3. "),
    PageTemplate("Trip", "✈️", "Harbour", "**Dates:** \n## Bookings\n- [ ] Tickets\n- [ ] Hotel\n## Places to see\n- \n## Pack\n- [ ] Charger\n- [ ] Medicines\n- [ ] ID card"),
    PageTemplate("Decision", "⚖️", "Valley", "## The question\n\n## For\n- \n## Against\n- \n## What I choose, and why\n"))

object Memos {
    private fun put(m: Memo): String { Store.edit { it.copy(memos = it.memos + m) }; return m.id }
    fun new(book: String = "", parent: String = "", t: PageTemplate? = null) = put(Memo(Store.id(), if (t == null) "" else t.name, t?.body ?: "", System.currentTimeMillis(), book = book, parent = parent, icon = t?.icon ?: "", cover = t?.cover ?: ""))
    /** The page for what is said in a meeting. */
    fun meeting(t: Task) = put(Memo(Store.id(), t.t, "**When:** " + listOfNotNull(t.date?.let { fmt(it, "EEE d MMM") }, t.clock?.let(::clockText)).joinToString(", ").ifEmpty { "-" } + (if (t.place.isEmpty() || linkIn(t.place) != null) "" else "\n**Where:** ${t.place}") + "\n" + PageTemplates[0].body, System.currentTimeMillis(), icon = "🤝", cover = PageTemplates[0].cover, task = t.id))
    /** The diary page of a day, made when it is first opened. */
    fun page(d: LocalDate): String = Store.db.memos.firstOrNull { it.day == d.toString() && it.trash == 0L }?.id ?: put(Memo(Store.id(), day = d.toString(), at = System.currentTimeMillis()))
    fun change(id: String, f: (Memo) -> Memo) = Store.edit { d -> d.copy(memos = d.memos.map { if (it.id == id) f(it) else it }) }
    fun blank(m: Memo) = m.title.isBlank() && m.body.isBlank() && m.mood == 0 && m.files.isEmpty() && Store.db.memos.none { it.parent == m.id }
    fun remove(id: String) = Store.edit { d -> d.copy(memos = d.memos.filter { it.id != id }) }
    /** The page and all pages inside it. */
    fun tree(id: String): Set<String> { val o = LinkedHashSet<String>(); fun go(i: String) { if (o.add(i)) Store.db.memos.filter { it.parent == i }.forEach { go(it.id) } }; go(id); return o }
    fun trash(m: Memo) { val t = tree(m.id); val now = System.currentTimeMillis(); Store.edit { d -> d.copy(memos = d.memos.map { if (it.id in t) it.copy(trash = now) else it }) }; Store.toast = Store.Toast("Moved to the trash") { Store.edit { d -> d.copy(memos = d.memos.map { if (it.id in t) it.copy(trash = 0) else it }) } } }
    fun streak(now: LocalDate, days: Set<String>): Int { var d = if (now.toString() in days) now else now.minusDays(1); var n = 0; while (d.toString() in days) { n++; d = d.minusDays(1) }; return n }
    fun text(m: Memo) = listOf(m.title, Rich.plain(m.body)).filter { it.isNotBlank() }.joinToString("\n\n")
}

@Composable private fun rememberPicture(s: String, side: Int = 480): ImageBitmap? { var i by remember(s) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(s) { if (s.isNotEmpty() && Att.isPicture(s)) i = withContext(Dispatchers.IO) { Att.picture(s, side) } }; return i }
@Composable private fun Cover(c: String, m: Modifier) { val t = Themes.firstOrNull { it.name == c }; if (t != null) Box(m.wall(t, false)) else { val i = rememberPicture(c, 900); Box(m.background(pal.soft)) { if (i != null) Image(i, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }

@Composable fun NotesPage(nav: Nav, pad: PaddingValues) { val db = Store.db; val diary = nav.notesTab == "Diary"; var q by remember { mutableStateOf("") }; var tag by remember { mutableStateOf("") }; var newBook by remember { mutableStateOf(false) }; var edit by remember { mutableStateOf<Book?>(null) }; var tpl by remember { mutableStateOf(false) }; val book = nav.book; val here = db.books.firstOrNull { it.id == book }
    if (newBook) EditBook(null) { newBook = false }; edit?.let { EditBook(it) { edit = null } }
    if (tpl) Sheet("Start a page", { tpl = false }) { Option("Empty page", false, "file") { tpl = false; nav.go("note", Memos.new(if (here != null) book else "")) }; PageTemplates.forEach { t -> Row(Modifier.fillMaxWidth().clickable { tpl = false; nav.go("note", Memos.new(if (here != null) book else "", t = t)) }.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Txt(t.icon, 24.sp, lh = 28.sp); Txt(t.name, 16.sp, m = Modifier.weight(1f)); Cover(t.cover, Modifier.size(54.dp, 34.dp).clip(RoundedCornerShape(7.dp))) } } }
    val old = book == "archive"; val bin = book == "trash"; val any = q.isNotBlank() || tag.isNotEmpty()
    val pool = db.memos.filter { m -> m.day.isEmpty() && (if (bin) m.trash > 0 else m.trash == 0L && m.arch == old) && (here == null || m.book == book) }
    val l = pool.filter { m -> (any || m.parent.isEmpty() || bin || pool.none { it.id == m.parent }) && (tag.isEmpty() || tag in m.tags) && (q.isBlank() || !m.lock && Memos.text(m).contains(q.trim(), true) || m.title.contains(q.trim(), true)) }.sortedWith(compareByDescending<Memo> { it.pin }.thenByDescending { it.at }); val tags = pool.flatMap { it.tags }.distinct().sorted()
    Column(Modifier.fillMaxSize()) { Hero(if (diary) "Diary" else if (old) "Archive" else if (bin) "Trash" else here?.let { "${it.icon}  ${it.name}" } ?: "Notes", if (bin && !diary) "Notes stay here for 30 days" else "", pad.calculateTopPadding(), { if (!diary && book.isNotEmpty()) nav.book = "" else nav.back() }) {
            if (!diary) { IcoBtn(if (db.rows) "layout-grid" else "list", if (db.rows) "Side by side" else "One below the other", pal.onWall) { Store.edit { it.copy(rows = !it.rows) } }
                Menu("ellipsis", "Notes options", listOfNotNull(here?.let { b -> "Edit notebook" to { edit = b } }, here?.let { b -> "Delete notebook, keep its notes" to { nav.book = ""; Store.edit { d -> d.copy(books = d.books - b, memos = d.memos.map { if (it.book == b.id) it.copy(book = "") else it }) }; Store.toast = Store.Toast("Notebook deleted") } }, "New notebook" to { newBook = true }, "Archive" to { nav.book = "archive" }, "Trash" to { nav.book = "trash" },
                    if (bin && pool.isNotEmpty()) "Empty the trash" to { Store.edit { d -> d.copy(memos = d.memos.filter { it.trash == 0L }) } } else null), pal.onWall) } }
        Segment(listOf("Notes", "Diary"), nav.notesTab, Modifier.padding(horizontal = 12.dp)) { nav.notesTab = it }
        if (diary) { Diary(nav, pad); return@Column }
        Box(Modifier.weight(1f)) { LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(if (db.rows) 1 else 2), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = pad.calculateBottomPadding() + 76.dp), verticalItemSpacing = 8.dp, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item("find", span = StaggeredGridItemSpan.FullLine) { Row(Modifier.background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Search notes", Modifier.weight(1f).padding(vertical = 7.dp), box = false); if (q.isNotEmpty()) IcoBtn("x", "Clear search", pal.mut) { q = "" } } }
            if (book.isEmpty() && !any) item("books", span = StaggeredGridItemSpan.FullLine) { LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(db.books, { it.id }) { b -> val c = colorOf(b.color); val f = onColor(c)
                    Row(Modifier.animateItem().size(104.dp, 126.dp).clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 14.dp, bottomEnd = 14.dp)).background(c).clickable { nav.book = b.id }) { Box(Modifier.width(9.dp).fillMaxHeight().background(Color.Black.copy(alpha = .18f))); Column(Modifier.padding(10.dp).fillMaxHeight()) { Txt(b.icon, 25.sp, lh = 30.sp); Spacer(Modifier.weight(1f)); Txt(b.name, 14.sp, FontWeight.SemiBold, f, max = 2, lh = 17.sp); Txt(plural(db.memos.count { it.book == b.id && it.trash == 0L }, "page"), 12.sp, c = f.copy(alpha = .8f)) } } }
                item { Column(Modifier.size(104.dp, 126.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { newBook = true }, Arrangement.Center, Alignment.CenterHorizontally) { Ico("plus", 24.dp, pal.ac, label = "New notebook"); Txt("New", 14.sp, FontWeight.Medium, pal.ac, Modifier.padding(top = 6.dp)) } } } }
            if (tags.isNotEmpty()) item("tags", span = StaggeredGridItemSpan.FullLine) { Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { tags.forEach { t -> Box(Modifier.background(pal.card, RoundedCornerShape(20.dp))) { Chip(t, tag == t, "tag") { tag = if (tag == t) "" else t } } } } }
            if (l.isEmpty()) item("none", span = StaggeredGridItemSpan.FullLine) { Column(Modifier.fillMaxWidth().background(pal.card, RoundedCornerShape(18.dp)).padding(20.dp)) { Txt(if (bin) "The trash is empty" else if (any) "No note matches" else "Nothing written yet", 18.sp, FontWeight.SemiBold); Txt(if (bin || old) "" else if (any) "Try fewer words." else "Ideas, meetings, plans, recipes. Begin with an empty page or a ready one.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp)) } }
            items(l, { it.id }) { NoteCard(it, nav, Modifier.animateItem()) } }
            if (!old && !bin) Row(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = pad.calculateBottomPadding()), Arrangement.spacedBy(10.dp)) {
                Box(Modifier.height(56.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { nav.go("draw", Memos.new(if (here != null) book else "")) }.padding(horizontal = 17.dp), Alignment.Center) { Ico("pen-tool", 23.dp, label = "New drawing") }
                Row(Modifier.height(56.dp).clip(RoundedCornerShape(18.dp)).background(pal.ac).clickable { tpl = true }.padding(horizontal = 20.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Ico("plus", 23.dp, pal.onAc); Txt("New page", 16.sp, FontWeight.SemiBold, pal.onAc) } } } } }

@Composable private fun NoteCard(m: Memo, nav: Nav, mod: Modifier) { val pic = m.files.firstOrNull(Att::isPicture) ?: ""; val top = m.cover.ifEmpty { pic }; val shut = m.lock && Lock.cards; val inside = Store.db.memos.count { it.parent == m.id && it.trash == 0L }
    Column(mod.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card).background(if (m.color.isEmpty()) Color.Transparent else colorOf(m.color).copy(alpha = if (pal.dark) .22f else .2f)).clickable { if (m.trash > 0) Store.toast = Store.Toast("Bring this note back?") { Memos.change(m.id) { it.copy(trash = 0) } } else nav.go("note", m.id) }) {
        if (top.isNotEmpty() && !shut) Cover(top, Modifier.fillMaxWidth().height(if (top == pic) 128.dp else 58.dp))
        Column(Modifier.padding(14.dp)) { Row { Txt((if (m.icon.isEmpty()) "" else "${m.icon}  ") + m.title.ifBlank { if (m.body.isBlank() && pic.isEmpty()) "Empty page" else "" }, 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f), max = 2); if (shut) Ico("lock", 16.dp, pal.mut, label = "Locked"); if (m.pin) Ico("star-on", 16.dp, Gold, label = "Pinned") }
            if (m.body.isNotBlank() && !shut) Text(shown(remember(m.body) { Rich.of(m.body) }), Modifier.padding(top = 4.dp), pal.ink, 14.sp, lineHeight = 20.sp, fontFamily = Geist, maxLines = 8, overflow = TextOverflow.Ellipsis)
            val foot = listOfNotNull(dayName(dayOf(m.at)), if (inside > 0) plural(inside, "page") + " inside" else null) + m.tags.map { "#$it" }; Txt(foot.joinToString("  "), 12.sp, c = pal.mut, m = Modifier.padding(top = 8.dp), max = 2) } } }

@Composable private fun EditBook(b: Book?, close: () -> Unit) { var name by remember { mutableStateOf(b?.name ?: "") }; var icon by remember { mutableStateOf(b?.icon ?: Icons[0]) }; var color by remember { mutableStateOf(b?.color ?: Colors.keys.elementAt(Store.db.books.size * 7 % 12)) }
    Sheet(if (b == null) "New notebook" else "Edit notebook", close) { Field(name, { name = it }, "Notebook name", Modifier.padding(horizontal = 20.dp)); PickIcon(icon) { icon = it }
        FlowRow(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp)) { Colors.entries.take(12).forEach { (k, v) -> Box(Modifier.size(38.dp).clip(CircleShape).background(v).clickable(onClickLabel = k) { color = k }, Alignment.Center) { if (k == color) Ico("check", 20.dp, onColor(v)) } } }
        Btn(if (b == null) "Create notebook" else "Save", Modifier.fillMaxWidth().padding(20.dp), name.isNotBlank()) { val n = Book(b?.id ?: Store.id(), name.trim(), icon, color); Store.edit { d -> d.copy(books = if (b == null) d.books + n else d.books.map { if (it.id == n.id) n else it }) }; close() } } }
@Composable private fun PickIcon(now: String, set: (String) -> Unit) = FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(3.dp)) { Icons.forEach { e -> Box(Modifier.size(43.dp).clip(RoundedCornerShape(11.dp)).background(if (e == now) pal.ac.copy(alpha = .22f) else Color.Transparent).clickable { set(e) }, Alignment.Center) { Txt(e, 23.sp, lh = 28.sp) } } }

// ---- the diary ----
@Composable private fun ColumnScope.Diary(nav: Nav, pad: PaddingValues) { val now = LocalDate.now(); val all = Store.db.memos.filter { it.day.isNotEmpty() && it.trash == 0L && !Memos.blank(it) }; val by = all.associateBy { it.day }; val t = by[now.toString()]; var m by remember { mutableStateOf(YearMonth.now()) }; var q by remember { mutableStateOf("") }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Card { Column(Modifier.fillMaxWidth().clickable { nav.go("note", Memos.page(now)) }.padding(horizontal = 18.dp, vertical = 12.dp)) { val s = Memos.streak(now, by.keys)
            Row(verticalAlignment = Alignment.CenterVertically) { Txt("Today", 14.sp, c = pal.mut, m = Modifier.weight(1f)); if (s > 0) { Ico("flame", 17.dp, Color(0xFFF08A00)); Txt("${plural(s, "day")} in a row", 14.sp, FontWeight.Medium, m = Modifier.padding(start = 5.dp)) } }
            Txt(question(now), 20.sp, FontWeight.SemiBold, m = Modifier.padding(top = 4.dp), lh = 26.sp); Txt(if (t == null || t.body.isBlank()) "Tap to write a few lines." else Rich.line(t.body), 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp), max = 3)
            MoodRow(t?.mood ?: 0, Modifier.padding(top = 12.dp)) { v -> val id = Memos.page(now); Memos.change(id) { it.copy(mood = if (it.mood == v) 0 else v) } } } }
        Card { Row(Modifier.padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt(fmt(m.atDay(1), "MMMM yyyy"), 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); IcoBtn("chevron-left", "Previous month") { m = m.minusMonths(1) }; IcoBtn("chevron-right", "Next month", if (m < YearMonth.now()) pal.ink else pal.line) { if (m < YearMonth.now()) m = m.plusMonths(1) } }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { Row { listOf("M", "T", "W", "T", "F", "S", "S").forEach { Box(Modifier.weight(1f), Alignment.Center) { Txt(it, 12.sp, c = pal.mut) } } }
                val first = m.atDay(1).let { it.minusDays(it.dayOfWeek.value - DayOfWeek.MONDAY.value.toLong()) }; for (w in 0..5) { val a = first.plusDays(w * 7L); if (a > m.atEndOfMonth()) break; Row { for (i in 0..6) { val d = a.plusDays(i.toLong()); val e = by[d.toString()]; val inM = YearMonth.from(d) == m; val mc = e?.let { Moods.getOrNull(it.mood - 1) }?.let { colorOf(MoodColors[e.mood - 1]) }
                    Box(Modifier.weight(1f).height(44.dp).then(if (inM && d <= now) Modifier.clip(CircleShape).clickable { nav.go("note", Memos.page(d)) } else Modifier).semantics(true) { contentDescription = if (inM) fmt(d, "d MMMM") + (if (e != null) ", written" else "") else "" }, Alignment.Center) { if (inM) Box(Modifier.size(36.dp).background(mc ?: if (e != null) pal.soft else Color.Transparent, CircleShape), Alignment.Center) { Txt("${d.dayOfMonth}", 14.sp, if (d == now) FontWeight.SemiBold else FontWeight.Normal, if (mc != null) onColor(mc) else if (d == now) pal.ac else if (d > now) pal.mut.copy(alpha = .5f) else pal.ink) } } } } }
                val mm = all.filter { it.mood > 0 && it.day.startsWith(m.toString()) }; if (mm.isNotEmpty()) Row(Modifier.padding(horizontal = 6.dp, vertical = 8.dp).fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) { (5 downTo 1).forEach { v -> val n = mm.count { it.mood == v }; if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(colorOf(MoodColors[v - 1]))) } } } }
        val past = all.filter { val d = LocalDate.parse(it.day); d < now && d.dayOfMonth == now.dayOfMonth && (d.month == now.month || d == now.minusMonths(1)) }.sortedByDescending { it.day }
        if (past.isNotEmpty()) { Head("On this day"); past.forEach { DayCard(it, nav, true) } }
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("search", 19.dp, pal.mut); Field(q, { q = it }, "Search the diary", Modifier.weight(1f).padding(vertical = 7.dp), box = false) }
        val l = all.filter { if (q.isBlank()) it.day.startsWith(m.toString()) else Rich.plain(it.body).contains(q.trim(), true) }.sortedByDescending { it.day }.take(80); l.forEach { key(it.id) { DayCard(it, nav, q.isNotBlank()) } }
        Spacer(Modifier.height(pad.calculateBottomPadding())) } }
@Composable private fun MoodRow(now: Int, m: Modifier = Modifier, set: (Int) -> Unit) = Row(m.fillMaxWidth(), Arrangement.SpaceBetween) { Moods.forEachIndexed { i, (e, n) -> val on = now == i + 1; Column(Modifier.clip(RoundedCornerShape(14.dp)).background(if (on) colorOf(MoodColors[i]).copy(alpha = .35f) else Color.Transparent).clickable { set(i + 1) }.semantics(true) { contentDescription = n }.padding(horizontal = 9.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(e, 27.sp, lh = 32.sp); Txt(n, 12.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) pal.ink else pal.mut) } } }
@Composable private fun DayCard(m: Memo, nav: Nav, year: Boolean) { val d = LocalDate.parse(m.day); val pic = rememberPicture(m.files.firstOrNull(Att::isPicture) ?: "", 200); val shut = m.lock && Lock.cards
    Card { Row(Modifier.fillMaxWidth().clickable { nav.go("note", m.id) }.padding(horizontal = 18.dp, vertical = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) { Digits("${d.dayOfMonth}", 28.sp, pal.ink, say = fmt(d, "d MMMM")); Txt(fmt(d, if (year) "MMM yy" else "EEE"), 13.sp, c = pal.mut, max = 1) }; Column(Modifier.weight(1f)) { Moods.getOrNull(m.mood - 1)?.let { Txt("${it.first}  ${it.second}", 14.sp, c = pal.mut) }; Txt(if (shut) "Locked" else Rich.line(m.body), 15.sp, max = 3) }; if (pic != null && !shut) Image(pic, null, Modifier.size(58.dp).clip(RoundedCornerShape(11.dp)), contentScale = ContentScale.Crop) } } }

// ---- one page ----
@Composable fun NotePage(id: String, nav: Nav, pad: PaddingValues) { val m = Store.db.memos.firstOrNull { it.id == id }; if (m == null || m.trash > 0) { LaunchedEffect(id) { nav.back() }; return }
    var open by remember(id) { mutableStateOf(!(m.lock && Lock.cards)) }
    if (!open) { Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Top("", nav); Spacer(Modifier.height(30.dp)); PinPad("Enter your PIN to open", false, { if (Lock.checkCard(it)) { open = true; true } else false }) }; return }
    val c = LocalContext.current; val sc = rememberCoroutineScope(); var title by remember(id) { mutableStateOf(m.title) }; var body by remember(id) { mutableStateOf(Rich.of(m.body)) }; val day = m.day.isNotEmpty(); val ctl = remember(id) { RichCtl() }; var pick by remember { mutableStateOf("") }; val db = Store.db
    fun put() { val x = Store.db.memos.firstOrNull { it.id == id } ?: return; val b = body.md().trimEnd('\n'); if (x.title != title.trim() || x.body != b) Memos.change(id) { it.copy(title = title.trim(), body = b, at = System.currentTimeMillis()) } }
    fun ch(f: (Memo) -> Memo) = Memos.change(id, f)
    LaunchedEffect(title, body) { delay(700); put() }
    // A page left empty is not kept. Going to one inside it is not leaving it empty.
    DisposableEffect(id) { onDispose { put(); if (nav.stack.none { it.id == id }) Store.db.memos.firstOrNull { it.id == id }?.let { if (Memos.blank(it)) Memos.remove(it.id) } } }
    val voice = rememberVoice { v -> ctl.insert("$v ") }; val add = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us -> if (us.isNotEmpty()) sc.launch { val got = withContext(Dispatchers.IO) { us.take(10).map { Att.take(c, it) } }; ch { it.copy(files = it.files + got.filterNotNull()) }; if (null in got) Store.toast = Store.Toast("A file could not be added. The limit is 25 MB") } }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).imePadding()) { Top(if (day) dayName(LocalDate.parse(m.day)) else db.memos.firstOrNull { it.id == m.parent }?.let { it.title.ifBlank { "Page" } } ?: db.books.firstOrNull { it.id == m.book }?.name ?: "", nav) { if (!day) IcoBtn(if (m.pin) "star-on" else "star", if (m.pin) "Unpin" else "Pin", if (m.pin) Gold else pal.ink) { ch { it.copy(pin = !it.pin) } }
            Menu("ellipsis", "Note options", listOfNotNull("Share as text" to { put(); c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Memos.text(Store.db.memos.first { it.id == id })), "Share")) }, "Share as PDF" to { put(); runCatching { notePdf(c, Store.db.memos.first { it.id == id }) }.onFailure { Store.toast = Store.Toast("The PDF could not be made") } },
                if (day) null else "Cover and icon" to { pick = "cover" }, if (day) null else "Colour" to { pick = "color" }, if (day) null else "Move to a notebook" to { pick = "book" }, "Tags" to { pick = "tags" }, if (day) null else "Add a page inside" to { put(); nav.go("note", Memos.new(m.book, id)) }, "Make a task of it" to { put(); nav.add(text = title.ifBlank { Rich.line(body.md()).take(80) }) },
                (if (m.lock) "Remove the lock" else "Lock with PIN") to { if (Lock.cards) ch { it.copy(lock = !it.lock) } else Store.toast = Store.Toast("First set a card PIN in More, App lock") }, if (day) null else (if (m.arch) "Take out of the archive" else "Archive") to { put(); ch { it.copy(arch = !it.arch) }; nav.back(); Store.toast = Store.Toast(if (m.arch) "Back among your notes" else "Archived") { ch { it.copy(arch = m.arch) } } }, "Delete" to { put(); val x = Store.db.memos.first { it.id == id }; nav.back(); Memos.trash(x) })) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (m.cover.isNotEmpty()) Cover(m.cover, Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)).clickable { pick = "cover" })
            Column(Modifier.padding(horizontal = 20.dp)) {
                if (m.icon.isNotEmpty()) Box(Modifier.offset(y = if (m.cover.isEmpty()) 0.dp else (-28).dp).clickable { pick = "cover" }) { Txt(m.icon, 46.sp, lh = 56.sp) }
                if (day) { val d = LocalDate.parse(m.day); Txt(fmt(d, "EEEE, d MMMM yyyy"), 24.sp, FontWeight.SemiBold, lh = 30.sp); MoodRow(m.mood, Modifier.padding(vertical = 12.dp)) { v -> ch { it.copy(mood = if (it.mood == v) 0 else v) } }
                    val done = db.todo.count { it.done && it.parent == null && dayOf(it.doneAt) == d }; val f = db.focused[m.day] ?: 0; val hb = db.habits.count { Habits.due(it, d) && Habits.met(it, d) }; val facts = listOfNotNull(if (done > 0) plural(done, "task") + " done" else null, if (f > 0) "$f minutes of focus" else null, if (hb > 0) plural(hb, "habit") + " kept" else null); if (facts.isNotEmpty()) Txt(facts.joinToString(", "), 14.sp, c = pal.mut, m = Modifier.padding(bottom = 8.dp)); if (body.text.isBlank()) Txt(question(d), 17.sp, FontWeight.Medium, pal.ac, Modifier.padding(bottom = 6.dp)) }
                else { Field(title, { title = it.replace("\n", "") }, "Title", if (m.icon.isNotEmpty() && m.cover.isNotEmpty()) Modifier.offset(y = (-18).dp) else Modifier, size = 27.sp, w = FontWeight.SemiBold, box = false, one = false)
                    if (m.icon.isEmpty() || m.cover.isEmpty()) Lnk(if (m.icon.isEmpty() && m.cover.isEmpty()) "Add cover and icon" else if (m.icon.isEmpty()) "Add icon" else "Add cover", Modifier.offset(x = (-8).dp), pal.mut) { pick = "cover" } }
                if (m.tags.isNotEmpty()) FlowRow(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { m.tags.forEach { Chip(it, icon = "tag") { pick = "tags" } } }
                RichField(body, { body = it }, if (day) "What happened today?" else "Write here", Modifier.padding(top = 4.dp), 220.dp, false, 17.sp, false, ctl)
                val kids = db.memos.filter { it.parent == id && it.trash == 0L }.sortedBy { it.title.lowercase() }; if (kids.isNotEmpty()) { Txt("Pages inside", 15.sp, FontWeight.SemiBold, pal.mut, Modifier.padding(top = 18.dp, bottom = 4.dp)); kids.forEach { k -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { put(); nav.go("note", k.id) }.heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { if (k.icon.isEmpty()) Ico("file", 20.dp, pal.mut) else Txt(k.icon, 20.sp, lh = 25.sp); Txt(k.title.ifBlank { "Empty page" }, 16.sp, FontWeight.Medium, m = Modifier.weight(1f), max = 1); Ico("chevron-right", 18.dp, pal.mut) } } }
                val pics = m.files.filter(Att::isPicture); pics.chunked(2).forEach { r -> Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) { r.forEach { p -> val i = rememberPicture(p, if (r.size == 1) 900 else 480); Box(Modifier.weight(1f).height(if (r.size == 1) 220.dp else 150.dp).clip(RoundedCornerShape(14.dp)).background(pal.soft).clickable { Att.open(c, p) }) { if (i != null) Image(i, Att.name(p), Modifier.fillMaxSize().background(if (Att.name(p) == "Drawing.png") Color.White else Color.Transparent), contentScale = if (Att.name(p) == "Drawing.png") ContentScale.Fit else ContentScale.Crop); Box(Modifier.align(Alignment.TopEnd).padding(4.dp).background(Color.Black.copy(alpha = .45f), CircleShape)) { IcoBtn("x", "Remove ${Att.name(p)}", Color.White) { ch { it.copy(files = it.files - p, cover = if (it.cover == p) "" else it.cover) }; Store.toast = Store.Toast("Picture removed") { ch { it.copy(files = it.files + p) } } } } } } } }
                m.files.filter { !Att.isPicture(it) }.forEach { p -> Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.soft).clickable { Att.open(c, p) }.padding(start = 14.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico("file", 20.dp, pal.mut); Txt(Att.name(p), 15.sp, m = Modifier.weight(1f), max = 1); IcoBtn("x", "Remove ${Att.name(p)}", pal.mut) { ch { it.copy(files = it.files - p) } } } }
                Spacer(Modifier.height(30.dp)) } }
        Rule(); Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp + pad.calculateBottomPadding() - 24.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { IcoBtn("plus", "Add to the page", pal.ac) { pick = "add" }; IcoBtn("mic", "Speak", pal.ac) { voice() }; RichBar(ctl, true, Modifier.weight(1f)) } }
    val end = { pick = "" }
    when (pick) { "tags" -> PickTags(m.tags, end) { l -> ch { it.copy(tags = l) } }
        "book" -> Sheet("Move to a notebook", end) { Option("No notebook", m.book.isEmpty()) { ch { it.copy(book = "") }; end() }; db.books.forEach { b -> Option("${b.icon}  ${b.name}", m.book == b.id) { val t = Memos.tree(id); Store.edit { d -> d.copy(memos = d.memos.map { if (it.id in t) it.copy(book = b.id) else it }) }; end() } } }
        "color" -> Sheet("Colour", end) { FlowRow(Modifier.padding(20.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(12.dp)) { (listOf("") + listOf("yellow", "lime_green", "green", "teal", "sky_blue", "violet", "magenta", "salmon", "orange", "taupe")).forEach { k -> Box(Modifier.size(48.dp).clip(CircleShape).background(if (k.isEmpty()) pal.soft else colorOf(k)).clickable(onClickLabel = k.ifEmpty { "No colour" }) { ch { it.copy(color = k) }; end() }, Alignment.Center) { if (m.color == k) Ico("check", 22.dp, if (k.isEmpty()) pal.ink else onColor(colorOf(k))) } } } }
        "add" -> Sheet("Add to the page", end) { Option("Photo or file", false, "paperclip") { end(); runCatching { add.launch(arrayOf("*/*")) } }; Option("Drawing or handwriting", false, "pen-tool") { end(); put(); nav.go("draw", id) }; if (!day) Option("A page inside this one", false, "file") { end(); put(); nav.go("note", Memos.new(m.book, id)) }; Option("Tags", false, "tag") { pick = "tags" }; if (!day && body.text.isBlank()) PageTemplates.forEach { t -> Option("${t.icon}  ${t.name} template", false) { end(); body = Rich.of(t.body); if (title.isBlank()) title = t.name; ch { it.copy(icon = it.icon.ifEmpty { t.icon }, cover = it.cover.ifEmpty { t.cover }) } } } }
        "cover" -> Sheet("Cover and icon", end) { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), Arrangement.spacedBy(9.dp)) { Box(Modifier.size(92.dp, 62.dp).clip(RoundedCornerShape(11.dp)).background(pal.soft).clickable { ch { it.copy(cover = "") } }, Alignment.Center) { Txt("None", 14.sp) }; (m.files.filter(Att::isPicture) + Themes.map { it.name }).forEach { k -> Box(Modifier.clip(RoundedCornerShape(11.dp)).clickable(onClickLabel = "Cover") { ch { it.copy(cover = k) } }) { Cover(k, Modifier.size(92.dp, 62.dp)); if (m.cover == k) Box(Modifier.align(Alignment.Center).size(26.dp).background(Gold, CircleShape), Alignment.Center) { Ico("check", 16.dp, Color(0xFF141416)) } } } }
            PickIcon(m.icon) { e -> ch { it.copy(icon = if (it.icon == e) "" else e) } } } } }

fun notePdf(c: Context, m: Memo) { val f = c.resources.getFont(R.font.geist_regular); val b = c.resources.getFont(R.font.geist_semibold); val d = PdfDocument(); var n = 1; var pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create()); var y = 60f
    fun room(h: Float) { if (y + h > 790) { d.finishPage(pg); n++; pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create()); y = 60f } }
    fun para(s: CharSequence, size: Float, bold: Boolean, gap: Float) { val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = if (bold) b else f; textSize = size; color = 0xFF141416.toInt(); fontFeatureSettings = NoJoin }; val l = StaticLayout.Builder.obtain(s, 0, s.length, p, 495).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.3f).build()
        for (i in 0 until l.lineCount) { val h = (l.getLineBottom(i) - l.getLineTop(i)).toFloat(); room(h); pg.canvas.save(); pg.canvas.translate(50f, y - l.getLineTop(i)); pg.canvas.clipRect(-4f, l.getLineTop(i).toFloat(), 520f, l.getLineBottom(i).toFloat()); l.draw(pg.canvas); pg.canvas.restore(); y += h }; y += gap }
    val t = if (m.day.isEmpty()) m.title else fmt(LocalDate.parse(m.day), "EEEE, d MMMM yyyy"); if (t.isNotBlank()) para((if (m.icon.isEmpty()) "" else m.icon + " ") + t, 24f, true, 12f)
    val r = Rich.of(m.body); var a = 0; r.text.split('\n').forEach { l -> val h1 = l.startsWith(Rich.H1); val h2 = l.startsWith(Rich.H2); val k = if (h1 || h2) 1 else 0
        val s = android.text.SpannableString(l.substring(k)); for (i in s.indices) { val z = r.st[a + k + i]; if (z and Rich.B != 0) s.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), i, i + 1, 0); if (z and Rich.I != 0) s.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.ITALIC), i, i + 1, 0); if (z and Rich.U != 0) s.setSpan(android.text.style.UnderlineSpan(), i, i + 1, 0); if (z and Rich.H != 0) s.setSpan(android.text.style.BackgroundColorSpan(0xFFFFE680.toInt()), i, i + 1, 0); if (z and Rich.S != 0) s.setSpan(android.text.style.StrikethroughSpan(), i, i + 1, 0) }
        para(s, if (h1) 19f else if (h2) 15.5f else 12f, h1 || h2, 4f); a += l.length + 1 }
    m.files.filter(Att::isPicture).forEach { p -> val o = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }; android.graphics.BitmapFactory.decodeFile(Att.file(p).path, o)?.let { i -> val w = 495f; val h = minOf(420f, w * i.height / i.width); val ww = h * i.width / i.height; room(h + 12); pg.canvas.drawBitmap(i, null, android.graphics.RectF(50f, y, 50f + ww, y + h), Paint(Paint.FILTER_BITMAP_FLAG)); y += h + 12 } }
    d.finishPage(pg); val o = File(c.cacheDir, "share").apply { mkdirs() }; val file = File(o, t.filter { it.isLetterOrDigit() || it == ' ' }.trim().take(40).ifEmpty { "Note" } + ".pdf"); file.outputStream().use { d.writeTo(it) }; d.close()
    c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share")) }

// ---- drawing ----
private class Ink(val path: Path, val color: Color, val width: Float, var end: Offset)
/** A sheet to write or draw on with a finger or a pen. It is saved as a picture in the note. */
@Composable fun DrawPage(id: String, nav: Nav, pad: PaddingValues) { val lines = remember { mutableStateListOf<Ink>() }; val undone = remember { mutableStateListOf<Ink>() }; var color by remember { mutableStateOf(Color(0xFF141416)) }; var width by remember { mutableFloatStateOf(5f) }; var tick by remember { mutableIntStateOf(0) }; var size by remember { mutableStateOf(IntSize.Zero) }; val white = Color.White; var paper by remember { mutableIntStateOf(1) }
    fun leave() { nav.back(); if (nav.here.name != "note") { if (Store.db.memos.firstOrNull { it.id == id }?.let(Memos::blank) == true) Memos.remove(id) else nav.go("note", id) } }
    fun save() { if (lines.isEmpty() || size.width == 0) { leave(); return }; val b = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888); val g = android.graphics.Canvas(b); g.drawColor(android.graphics.Color.WHITE); val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        lines.forEach { p.color = it.color.toArgb(); p.strokeWidth = it.width; g.drawPath(it.path.asAndroidPath(), p) }; val n = Att.fresh("png"); val ok = runCatching { Att.file(n).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.isSuccess
        if (ok) Memos.change(id) { it.copy(files = it.files + "$n|Drawing.png", at = System.currentTimeMillis()) } else Store.toast = Store.Toast("The drawing could not be saved"); leave() }
    androidx.activity.compose.BackHandler { save() }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding())) { Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) { IcoBtn("arrow-left", "Save and go back") { save() }; Txt("Drawing", 19.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); IcoBtn("undo-2", "Undo", if (lines.isEmpty()) pal.line else pal.ink) { lines.removeLastOrNull()?.let { undone += it } }; IcoBtn("redo-2", "Redo", if (undone.isEmpty()) pal.line else pal.ink) { undone.removeLastOrNull()?.let { lines += it } }; IcoBtn("layout-grid", "Change paper") { paper = (paper + 1) % 3 }; Lnk("Done") { save() } }
        Canvas(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp).clip(RoundedCornerShape(16.dp)).background(white).onSizeChanged { size = it }.semantics { contentDescription = "Drawing sheet" }.pointerInput(Unit) { awaitEachGesture { val d = awaitFirstDown(); d.consume(); val i = Ink(Path().apply { moveTo(d.position.x, d.position.y); lineTo(d.position.x + .1f, d.position.y) }, color, width * density, d.position); lines += i; undone.clear()
            while (true) { val e = awaitPointerEvent(); val c = e.changes.firstOrNull { it.id == d.id } ?: break; if (!c.pressed) break; (c.historical.map { it.position } + c.position).forEach { p -> i.path.quadraticTo(i.end.x, i.end.y, (i.end.x + p.x) / 2, (i.end.y + p.y) / 2); i.end = p }; c.consume(); tick++ } } }) {
            tick; val g = 30.dp.toPx(); if (paper > 0) { var y = g; while (y < this.size.height) { drawLine(Color(0xFFD9E3EE), Offset(0f, y), Offset(this.size.width, y), 1f); y += g }; if (paper == 2) { var x = g; while (x < this.size.width) { drawLine(Color(0xFFD9E3EE), Offset(x, 0f), Offset(x, this.size.height), 1f); x += g } } }
            lines.forEach { drawPath(it.path, it.color, style = Stroke(it.width, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 10.dp + pad.calculateBottomPadding() - 24.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { listOf(3f to "Thin pen", 5f to "Pen", 11f to "Marker").forEach { (w, n) -> Box(Modifier.size(42.dp).clip(CircleShape).background(if (width == w && color != white) pal.soft else Color.Transparent).clickable(onClickLabel = n) { width = w; if (color == white) color = Color(0xFF141416) }, Alignment.Center) { Box(Modifier.size((w * 1.5f + 4).dp).background(pal.ink, CircleShape)) } }
            Box(Modifier.size(42.dp).clip(CircleShape).background(if (color == white) pal.soft else Color.Transparent).clickable { color = white; width = 24f }, Alignment.Center) { Ico("eraser", 21.dp, label = "Eraser") }
            listOf(0xFF141416, 0xFF2F6FED, 0xFFE5352B, 0xFF22A565, 0xFFF08A00, 0xFF8E6BFF, 0x66FFD400).forEach { k -> val v = Color(k); Box(Modifier.size(36.dp).clip(CircleShape).background(v).clickable(onClickLabel = "Colour") { color = v; if (k == 0x66FFD400L) width = 18f else if (width > 11f) width = 5f }, Alignment.Center) { if (color == v) Ico("check", 18.dp, if (k == 0x66FFD400L) Color(0xFF141416) else Color.White) } } } } }
