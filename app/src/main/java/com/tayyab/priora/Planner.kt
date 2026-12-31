@file:OptIn(ExperimentalLayoutApi::class)
package com.tayyab.priora

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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

val BizTips: Map<String, List<Pair<String, String>>> = mapOf(
    "Electronics" to listOf(("How to choose the right size of LED for your room" to "Apne kamre ke liye LED ka sahi size kaise chunen"), ("Three habits that cut the AC bill" to "AC ka bill kam karne ki teen aadatein"), ("What to look at before you buy a fridge" to "Fridge lene se pehle kya dekhen"), ("Clean the filter: it makes the AC last longer" to "Filter saaf rakhen, AC zyada chale ga")),
    "Property" to listOf(("What to check before you pay token money" to "Token dene se pehle kya check karein"), ("How to check the NOC of a society" to "Society ka NOC kaise check karein"), ("Rent or buy? What to compare" to "Kiraya ya khareed? Kya muqabla karein"), ("The papers you need for a transfer" to "Transfer ke liye kaunse kaghaz chahiye")),
    "Clothing" to listOf(("Three ways to wear one shirt" to "Ek shirt pehenne ke teen tareeqe"), ("How to wash lawn so that the colour stays" to "Lawn kaise dhoyen ke rang na jaye"), ("What to wear to a winter wedding" to "Sardi ki shadi par kya pehnen"), ("How to find your size" to "Apna size kaise naapen")),
    "Restaurant" to listOf(("See how the dish is made" to "Dekhen ye dish kaise banti hai"), ("What our regular guests always order" to "Hamare purane mehman kya mangwate hain"), ("The spice that makes the difference" to "Wo masala jo farq laata hai"), ("A table for the family: how to book" to "Family ke liye table kaise book karein")),
    "Salon" to listOf(("Before and after" to "Pehle aur baad mein"), ("How to keep a haircut good for longer" to "Haircut zyada din tak kaise theek rahe"), ("Skin care for dry winter days" to "Sardi mein jild ka khayal"), ("Which cut suits which face" to "Kis chehre par kaunsa cut")),
    "School" to listOf(("How to help with homework in 20 minutes" to "20 minute mein homework mein madad kaise karein"), ("A day in our classroom" to "Hamari class ka ek din"), ("How to prepare for exams calmly" to "Imtihan ki tayyari sukoon se"), ("Admissions: what you need to bring" to "Admission ke liye kya lana hai")),
    "Clinic" to listOf(("When to come for a checkup" to "Checkup ke liye kab aana chahiye"), ("How to prepare for your visit" to "Visit se pehle kya tayyari karein"), ("Meet our doctor" to "Hamare doctor se milen"), ("Our timings and how to book" to "Hamare auqat aur booking ka tareeqa")),
    "Grocery" to listOf(("How to keep vegetables fresh for a week" to "Sabzi hafta bhar taza kaise rakhen"), ("This week's fresh arrivals" to "Is hafte ka taza maal"), ("A monthly ration list for a family of five" to "Paanch logon ka mahine ka ration"), ("Order on WhatsApp, delivered home" to "WhatsApp par order, ghar par delivery")),
    "Online shop" to listOf(("How ordering works, step by step" to "Order karne ka tareeqa"), ("How we pack your parcel" to "Aap ka parcel kaise pack hota hai"), ("Our exchange policy in one minute" to "Exchange policy ek minute mein"), ("The three things people order most" to "Teen cheezen jo sab se zyada bikti hain")),
    "Services" to listOf(("What is included in our service" to "Hamari service mein kya shamil hai"), ("Five questions to ask before you hire anyone" to "Kisi ko kaam dene se pehle paanch sawal"), ("A job we finished this week" to "Is hafte ka mukammal kaam"), ("How to get a price from us" to "Hum se rate kaise len")))
/** An idea for one day: what kind of post it is, its title and a caption. */
class Idea(val day: LocalDate, val time: String, val kind: String, val title: String, val text: String)
object Planner { val goals = listOf("More sales", "New customers", "A known name")
    /** The mix for each goal, in turn. */
    private val mix = mapOf("More sales" to listOf("Offer", "Tip", "Product", "Review", "Offer", "Question"), "New customers" to listOf("Tip", "Product", "Question", "Review", "Behind the scenes", "Offer"), "A known name" to listOf("Tip", "Behind the scenes", "Question", "Review", "Tip", "Product"))
    private val days = mapOf(1 to listOf(5), 2 to listOf(2, 5), 3 to listOf(2, 5, 7), 4 to listOf(1, 3, 5, 7), 5 to listOf(1, 2, 4, 5, 7), 6 to listOf(1, 2, 3, 5, 6, 7), 7 to listOf(1, 2, 3, 4, 5, 6, 7))
    /** Days that matter in Pakistan between two dates. The moon decides the Islamic ones, so they are about right, give or take a day. */
    fun occasions(a: LocalDate, z: LocalDate): List<Pair<LocalDate, String>> { val o = ArrayList<Pair<LocalDate, String>>(); for (y in a.year..z.year) { o += LocalDate.of(y, 1, 1) to "New Year"; o += LocalDate.of(y, 2, 5) to "Kashmir Day"; o += LocalDate.of(y, 3, 8) to "Women's Day"; o += LocalDate.of(y, 3, 23) to "Pakistan Day"; o += LocalDate.of(y, 5, 1) to "Labour Day"; o += LocalDate.of(y, 5, 1).let { it.plusDays(((7 - it.dayOfWeek.value) % 7 + 7).toLong()) } to "Mother's Day"; o += LocalDate.of(y, 8, 14) to "14 August"; o += LocalDate.of(y, 9, 6) to "Defence Day"; o += LocalDate.of(y, 10, 5) to "Teachers' Day"; o += LocalDate.of(y, 11, 9) to "Iqbal Day"; o += LocalDate.of(y, 11, 11) to "11.11"; Items.event("Black Friday", LocalDate.of(y, 1, 1), LocalDate.of(y, 1, 1))?.let { o += it to "Black Friday" }; o += LocalDate.of(y, 12, 25) to "Quaid Day" }
        var d = a; while (d <= z) { val h = java.time.chrono.HijrahDate.from(d.minusDays(1)); val m = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR); val x = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH); if (m == 9 && x == 1) o += d to "Ramzan begins"; if (m == 10 && x == 1) o += d to "Eid ul Fitr"; if (m == 12 && x == 10) o += d to "Eid ul Adha"; if (m == 3 && x == 12) o += d to "12 Rabi ul Awwal"; d = d.plusDays(1) }
        return o.filter { it.first in a..z }.sortedBy { it.first } }
    private fun season(d: LocalDate, ur: Boolean) = when (d.monthValue) { 11, 12, 1, 2 -> if (ur) "sardi" else "winter"; in 5..8 -> if (ur) "garmi" else "summer"; else -> if (ur) "naya mausam" else "the new season" }
    fun make(biz: Item, from: LocalDate, to: LocalDate, ur: Boolean): List<Idea> { val name = biz.s("name"); val what = biz.s("sells").split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(if (ur) "hamari cheezen" else "our products") }; val tips = BizTips[biz.s("type")] ?: BizTips["Services"]!!; val m = mix[biz.s("goal")] ?: mix["More sales"]!!; val on = days[biz.n("week").toInt().coerceIn(1, 7)]!!; val tel = biz.s("phone").let { if (it.isEmpty()) "" else if (ur) "\nWhatsApp: $it" else "\nWhatsApp: $it" }; val tag = "\n#" + name.filter(Char::isLetterOrDigit); val o = ArrayList<Idea>(); var n = 0; var d = from; val best = best(biz.id)
        val special = occasions(from, to).associate { it }
        while (d <= to) { val ev = special[d]; val p = what[n % what.size]; val time = best?.second ?: if (d.dayOfWeek.value == 5) "15:00" else if (d.dayOfWeek.value >= 6) "17:00" else "20:00"
            if (ev != null) { o += Idea(d, "11:00", "Occasion", ev, if (ur) "$ev mubarak! $name ki taraf se aap aur aap ke ghar walon ke liye dua.$tag" else "Happy $ev from all of us at $name.$tag") }
            else if (d.dayOfWeek.value in on) { val k = m[n % m.size]; val t = tips[(n / 2) % tips.size]
                o += when (k) { "Offer" -> Idea(d, time, k, if (ur) "Offer: $p" else "Offer on $p", (if (ur) "Is hafte $p par khaas rate. Sirf ${fmt(d.plusDays(3), "d MMMM")} tak.\nRate ke liye message karein." else "A special price on $p this week, until ${fmt(d.plusDays(3), "d MMMM")}.\nSend a message for the price.") + tel + tag)
                    "Tip" -> Idea(d, time, k, if (ur) t.second else t.first, (if (ur) "${t.second}.\n1. \n2. \n3. \nSave kar len, kaam aaye ga." else "${t.first}.\n1. \n2. \n3. \nSave this for later.") + tag)
                    "Product" -> Idea(d, time, k, if (ur) "$p, ${season(d, true)} ke liye" else "$p for ${season(d, false)}", (if (ur) "$p: kis ke liye hai, kya khaas hai, aur price kya hai.\nAur tasveeron ke liye message karein." else "$p: who it is for, what is special, and the price.\nMessage us for more pictures.") + tel + tag)
                    "Review" -> Idea(d, time, k, if (ur) "Customer ki raye" else "What a customer says", (if (ur) "Yahan asli customer ki baat, us ki ijazat se.\nAap ka shukriya!" else "Put the words of a real customer here, with permission.\nThank you!") + tag)
                    "Question" -> Idea(d, time, k, if (ur) "Sawal: aap ko kya pasand hai?" else "A question for your followers", (if (ur) "$p lete waqt aap sab se pehle kya dekhte hain: price, quality ya brand?\nComment mein batayen." else "What do you look at first when you buy $p: price, quality or brand?\nTell us in the comments.") + tag)
                    else -> Idea(d, time, k, if (ur) "Parde ke peeche" else "Behind the scenes", (if (ur) "Aaj $name mein kaam kaise hota hai. Choti si video banayen." else "How the work is done at $name. Take a short video.") + tag) }; n++ }
            d = d.plusDays(1) }; return o }
    /** The weekday and hour that brought most answers, once five posts have a result. */
    fun best(biz: String): Pair<Int, String>? { val l = Store0.posts().filter { (biz.isEmpty() || it.s("biz") == biz) && it.s("state") == "Posted" && score(it) > 0 && it.d("date") != null }; if (l.size < 5) return null; val d = l.groupBy { it.d("date")!!.dayOfWeek.value }.maxByOrNull { x -> x.value.map(::score).average() }!!.key; val t = l.filter { it.s("time").isNotEmpty() }.groupBy { it.s("time") }.maxByOrNull { x -> x.value.map(::score).average() }?.key ?: "20:00"; return d to t }
    fun score(i: Item) = i.n("msgs") + i.n("sales") * 5
    /** Kept apart so that tests need no phone. */
    object Store0 { var posts: () -> List<Item> = { runCatching { Items.of("post") }.getOrDefault(emptyList()) } } }

@Composable fun PlannerSheet(close: () -> Unit) { val m = Store.db.more; val biz = m.items.filter { it.kind == "biz" }; var pick by remember { mutableStateOf(biz.firstOrNull()?.id ?: "") }; var x by remember { mutableStateOf(biz.firstOrNull() ?: Item("", "biz", mapOf("type" to "Electronics", "goal" to "More sales", "week" to "3", "on" to "Facebook|Instagram"))) }; val now = LocalDate.now(); var len by remember { mutableStateOf(30L) }; var ur by remember { mutableStateOf(true) }
    Sheet("Plan my posts", close) { if (biz.isNotEmpty()) FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { biz.forEach { b -> Chip(b.s("name"), pick == b.id) { pick = b.id; x = b } }; Chip("Another business", pick.isEmpty(), "plus") { pick = ""; x = Item("", "biz", mapOf("type" to "Services", "goal" to "More sales", "week" to "3", "on" to "Facebook|Instagram")) } }
        val side = Modifier.padding(horizontal = 20.dp)
        @Composable fun lab(s: String) = Txt(s, 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp))
        @Composable fun chips(k: String, l: List<String>, many: Boolean = false) = FlowRow(side, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { val on = x.l(k); l.forEach { o -> Chip(o, o in on) { x = x.put(k, if (many) (if (o in on) on - o else on + o).joinToString("|") else o) } } }
        Field(x.s("name"), { x = x.put("name", it) }, "Name of the business", side.padding(vertical = 4.dp)); Field(x.s("sells"), { x = x.put("sells", it) }, "What you sell, such as LED, AC, fridge", side.padding(vertical = 4.dp)); Field(x.s("phone"), { x = x.put("phone", it) }, "WhatsApp number for the posts (optional)", side.padding(vertical = 4.dp), opt = KeyboardOptions(keyboardType = KeyboardType.Phone))
        lab("Kind of business"); chips("type", BizTips.keys.toList()); lab("What do you want?"); chips("goal", Planner.goals); lab("Posts a week"); chips("week", listOf("2", "3", "4", "5", "7")); lab("Where"); chips("on", Places, true); lab("For how long"); FlowRow(side, Arrangement.spacedBy(8.dp)) { listOf(7L to "One week", 30L to "One month", 90L to "Three months").forEach { (d, n) -> Chip(n, len == d) { len = d } } }
        lab("Captions in"); FlowRow(side, Arrangement.spacedBy(8.dp)) { Chip("Roman Urdu", ur) { ur = true }; Chip("English", !ur) { ur = false } }
        Btn("Make the plan", Modifier.fillMaxWidth().padding(20.dp), x.s("name").isNotBlank()) { val b = x.copy(id = x.id.ifEmpty { Store.id() }, at = System.currentTimeMillis()); val l = Planner.make(b, now.plusDays(1), now.plusDays(len), ur); val o = m.items; val taken = o.filter { it.kind == "post" && it.s("biz") == b.id }.map { it.s("date") }.toSet(); val new = l.filter { it.day.toString() !in taken }.map { i -> Item(Store.id(), "post", mapOf("title" to i.title, "date" to i.day.toString(), "time" to i.time, "on" to b.s("on"), "state" to "Idea", "text" to i.text, "biz" to b.id, "type" to i.kind), at = System.currentTimeMillis()) }
            more { e -> e.copy(items = e.items.filter { it.id != b.id } + b + new) }; close(); Store.toast = Store.Toast("${plural(new.size, "post")} planned") { more { it.copy(items = o) } } } } }
/** What has worked, on top of the calendar. */
@Composable fun ResultCard(biz: String) { val l = Items.of("post").filter { (biz.isEmpty() || it.s("biz") == biz) && it.s("state") == "Posted" }; val r = l.filter { Planner.score(it) > 0 }; if (r.isEmpty()) return; val top = r.maxByOrNull(Planner::score)!!; val b = Planner.best(biz)
    Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Txt("What works", 18.sp, FontWeight.SemiBold); Row(Modifier.padding(vertical = 8.dp)) { Fact("Posts", "${l.size}", Modifier.weight(1f)); Fact("Messages", "%.0f".format(r.sumOf { it.n("msgs") }), Modifier.weight(1f)); Fact("Sales", "%.0f".format(r.sumOf { it.n("sales") }), Modifier.weight(1f)) }; Txt("Best so far: ${top.s("title")}", 15.sp); Txt(if (b == null) "After five posts with a result you see your best day and hour." else "Your best day is ${java.time.DayOfWeek.of(b.first).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)}, at ${clockText(LocalTime.parse(b.second))}. New plans use this hour.", 14.sp, c = pal.mut, m = Modifier.padding(top = 3.dp), lh = 19.sp) } } }

// ---- the morning in one card ----
@Composable fun Morning(nav: Nav) { val c = LocalContext.current; val sp = remember { c.getSharedPreferences("home", Context.MODE_PRIVATE) }; val now = LocalDateTime.now(); val d = now.toLocalDate(); var gone by remember { mutableStateOf(sp.getString("morning", "") == d.toString()) }; var off by remember { mutableStateOf(sp.getBoolean("noMorning", false)) }; if (gone || off || now.hour !in 4..11) return; val db = Store.db; val m = db.more
    val tasks = db.todo.count { !it.done && it.parent == null && it.on()?.let { x -> x <= d } == true }; val nx = Prayer.next(m.namaz, now); val meal = Kitchen.of(d, m); val bills = m.items.filter { it.kind == "bill" && !it.on("paid") && it.d("due")?.let { x -> x <= d.plusDays(2) } == true }; val post = m.items.filter { it.kind == "post" && it.s("date") == d.toString() && it.s("state") != "Posted" }; val doses = if (m.medLock || m.medHide) 0 else Health.doses(m.meds, d).size
    @Composable fun row(i: String, col: Long, t: String, go: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = go).padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) { Ico(i, 19.dp, Color(col)); Txt(t, 15.sp, m = Modifier.weight(1f), lh = 20.sp) }
    Card { Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Your morning", 17.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); Menu("ellipsis", "Morning card", listOf("Hide for today" to { sp.edit().putString("morning", d.toString()).apply(); gone = true }, "Never show it" to { sp.edit().putBoolean("noMorning", true).apply(); off = true }), pal.ink) }
        row("list-checks", 0xFF3569F0, if (tasks == 0) "Nothing is due today" else "${plural(tasks, "thing")} to do today") { nav.go("list", "today") }; row("moon", 0xFF12A5A0, "${nx.first} at ${clockText(nx.second.toLocalTime())}") { nav.go("namaz") }
        if (meal != null) row("cooking-pot", 0xFFF08A00, Times3.mapNotNull { (k, n) -> meal.s(k).ifEmpty { null }?.let { "$n: $it" } }.joinToString("\n")) { nav.go("meals") }; if (bills.isNotEmpty()) row("receipt", 0xFFE5352B, "Pay the ${bills.joinToString(" and ") { it.s("type").lowercase() }} bill") { nav.go("bills") }; if (post.isNotEmpty()) row("megaphone", 0xFFE5352B, "Post: ${post.first().s("title")}") { nav.go("market") }; if (doses > 0) row("stethoscope", 0xFFE5352B, "${plural(doses, "medicine")} today") { nav.go("meds") } } }

// ---- the backup that makes itself ----
object Auto { private fun p(c: Context) = c.getSharedPreferences("backup", Context.MODE_PRIVATE)
    fun uri(c: Context) = p(c).getString("uri", null)
        fun last(c: Context) = p(c).getLong("last", 0)
        fun fail(c: Context) = p(c).getBoolean("fail", false)
    fun on(c: Context, u: Uri) { runCatching { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }; p(c).edit().putString("uri", "$u").putBoolean("fail", false).apply(); plan(c) }
    fun off(c: Context) { p(c).edit().remove("uri").apply(); androidx.work.WorkManager.getInstance(c).cancelUniqueWork("backup") }
    fun plan(c: Context) { if (uri(c) != null) androidx.work.WorkManager.getInstance(c).enqueueUniquePeriodicWork("backup", androidx.work.ExistingPeriodicWorkPolicy.KEEP, androidx.work.PeriodicWorkRequestBuilder<BackupWorker>(24, java.util.concurrent.TimeUnit.HOURS).build()) }
    /** The whole file is made on the phone first, so a full disk or a lost line can't leave half a backup behind unnoticed. */
    @Synchronized fun run(c: Context): Boolean { val u = uri(c) ?: return true; val t = java.io.File(c.cacheDir, "backup.zip"); val ok = runCatching { t.outputStream().use { Store.pack(it) }; check(t.length() > 100); (c.contentResolver.openOutputStream(Uri.parse(u), "wt") ?: error("no file")).use { o -> t.inputStream().use { it.copyTo(o) } } }.onFailure { android.util.Log.w("Priora", "auto backup", it) }.isSuccess; t.delete()
        p(c).edit().putBoolean("fail", !ok).apply { if (ok) putLong("last", System.currentTimeMillis()) }.apply(); if (ok) { android.util.Log.i("Priora", "auto backup saved"); android.os.Handler(android.os.Looper.getMainLooper()).post { more { it.copy(saved = System.currentTimeMillis()) } } } else Alarms.show(c, 7, "The daily backup could not be saved", "Open TAYNUM and choose the file again", null, "backup"); return ok } }
class BackupWorker(c: Context, p: androidx.work.WorkerParameters) : androidx.work.Worker(c, p) { override fun doWork(): Result { Auto.run(applicationContext); return Result.success() } }
@Composable fun AutoCard() { val c = LocalContext.current; var uri by remember { mutableStateOf(Auto.uri(c)) }; val saved = Store.db.more.saved; val sc = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u -> if (u != null) { Auto.on(c, u); uri = Auto.uri(c); busy = true; sc.launch { val ok = withContext(Dispatchers.IO) { Auto.run(c.applicationContext) }; busy = false; Store.toast = Store.Toast(if (ok) "The daily backup is on" else "This place can't be written to. Choose another") } } }
    Head("Every day by itself"); Txt(if (uri == null) "Choose a file once, in Google Drive or on the phone. TAYNUM writes the full backup into it every day." else if (busy) "Saving the first one" else if (Auto.fail(c)) "The last one could not be saved. Choose the file again." else if (Auto.last(c) > 0) "On. Last saved ${dayIn(dayOf(Auto.last(c)))} at ${clockText(Life.time(Auto.last(c)).toLocalTime())}" else "On", 15.sp, c = if (uri != null && Auto.fail(c)) Prio[0] else pal.mut, m = Modifier.padding(horizontal = 20.dp), lh = 20.sp); key(saved) {}
    Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp)) { Btn(if (uri == null) "Turn on daily backup" else "Choose another file", Modifier.weight(1f)) { pick.launch("TAYNUM daily backup.zip") }; if (uri != null) Btn2("Turn off") { Auto.off(c); uri = null } } }
