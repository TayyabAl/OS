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


/** Takes any goal to its end: a plan of small steps, one next step at a time, and help when it gets hard. */
object Coach {
    class Plan(val name: String, val sub: String, val icon: String, val color: Long, val area: String, val words: String, val months: Int, val steps: List<Pair<String, String>>)
    private fun p(name: String, sub: String, icon: String, color: Long, area: String, words: String, months: Int, vararg s: String) = Plan(name, sub, icon, color, area, words, months, s.map { it.substringBefore("::").trim() to it.substringAfter("::", "").trim() })
    val Plans = listOf(
        p("Get married", "Rishte se nikah tak", "heart", 0xFFE5486B, "Home", "shadi shaadi shaddi nikah nikkah marriage married marry wedding rishta wife biwi dulhan", 9,
            "Write what matters to me in a partner :: Five things you want, three you cannot accept. Paanch baatein jo zaroori hain, teen jo qabool nahi.",
            "Tell my parents clearly that I am ready :: Sit down with them, or with an elder you trust. Seedhi baat aadha kaam hai.",
            "Write a simple budget for the wedding and the first months :: Nikah, walima, home. Sada shaadi jaldi hoti hai.",
            "Make a one-page biodata and two good photos :: Work, family, education, contact of an elder.",
            "Tell five people who know good families :: Relatives, friends, the imam, a trusted marriage bureau. Aaj aik ko phone karen.",
            "Meet the first family :: Ask about character, habits, expectations. Take an elder with you.",
            "Talk openly about work, home, money and children :: Both should agree freely. Dono ki marzi zaroori hai.",
            "Ask about the family, and do the health tests both agree to :: In Pakistan the thalassaemia test before marriage is important.",
            "Istikhara, then decide with both families",
            "Fix the date, the haq mehr and the number of guests :: Write it down so that nobody is surprised.",
            "Prepare the home and the papers :: CNIC of both, witnesses, nikah registrar.",
            "Nikah"),
        p("Get a new job", "CV se joining tak", "graduation-cap", 0xFF3569F0, "Career", "job naukri nokri work career salary interview promotion", 4,
            "Choose two job titles I really want", "Bring my CV to one page with numbers :: What you improved, by how much.", "Update my LinkedIn headline and about", "List 20 companies and one person in each", "Send 10 good applications :: Each one fitted to the job.", "Write to five people I worked with", "Practise ten interview answers aloud :: The Studio card records you.", "Take the first interview", "Ask for feedback and apply to 10 more", "Compare offers and settle the salary :: Handbook, Negotiation, BATNA.", "Sign and join"),
        p("Start a business", "Idea se pehli sale tak", "store", 0xFFF08A00, "Sales", "business karobar shop dukan startup company brand", 6,
            "Write in one line whom I help and with what", "Talk to ten possible customers :: Ask about their problem. Do not sell yet.", "Work out cost, price and margin", "Offer it to three people for money :: A real buyer tells more than a hundred likes.", "Make the first sale", "Ask the first customers what to improve", "Set up name, page and WhatsApp catalogue", "Write a budget for three months", "Reach ten customers", "Settle tax, papers and a separate account :: Ask an accountant.", "Make one month with a profit"),
        p("Close property deals", "Listing se commission tak", "key-round", 0xFFB07B4F, "Sales", "property deal deals plot commission real estate dealer", 6,
            "Choose two societies I will know best", "Write ten properties with photos into Property", "Write the rates of both societies", "Collect ten clients with budget and area", "Send matching properties to each client", "Show five properties", "Follow up with everyone within two days", "Bring the first deal to token", "Close the first deal", "Ask that client for two more names", "Close the third deal"),
        p("Save money", "Aik raqam jama karna", "wallet", 0xFF22A565, "Money", "save saving savings paisa paise jama bachat fund", 12,
            "Write down every expense for two weeks", "Choose the three expenses that I cut", "Open a separate account for it", "Move a fixed sum on the day the salary comes :: Pehle bachat, phir kharch.", "Reach a quarter of the sum", "Sell two things I do not use", "Reach half of the sum", "Find one extra income", "Reach three quarters", "Reach the whole sum"),
        p("Be free of debt", "Udhar khatam karna", "hand-coins", 0xFF12A5A0, "Money", "debt loan qarz qarza udhar installment", 12,
            "Write every debt with name, sum and date :: The Loans card keeps them.", "Talk to each person and agree a plan", "Take no new debt", "Pay off the smallest one", "Put that payment on the next one", "Pay off half of all", "Keep a small reserve for emergencies", "Pay off the last one"),
        p("Own a home or plot", "Bayana se qabza tak", "house", 0xFF8E6BFF, "Home", "house home ghar plot flat makan apartment", 18,
            "Write budget, area and size", "See what I can pay a month :: Property, Property calculator.", "Save the down payment", "Visit ten places and note them :: Property, Houses I saw.", "Check NOC, ownership papers and dues :: Let a lawyer read them.", "Negotiate and pay the token with a receipt", "Arrange the rest of the money", "Transfer the ownership", "Move in or take possession"),
        p("Go for Umrah or Hajj", "Niyyat se safar tak", "moon", 0xFF0F8A5F, "Deen", "umrah umra hajj haj makkah madina ziyarat", 10,
            "Make the intention and tell the family", "Find out the full cost from three licensed agents", "Save the first quarter", "Check that all passports are valid", "Learn the rites :: One part a week.", "Save the whole sum", "Settle debts and ask people for forgiveness", "Vaccines and medicines, as the doctor says", "Book and check the visa", "Pack with a list :: Trips, Packing.", "Travel"),
        p("Get fit", "Sehat aur taqat", "heart-pulse", 0xFFE5352B, "Health", "fit fitness weight wazan health sehat gym exercise strong", 6,
            "See a doctor for a check-up first", "Choose a movement I enjoy and three fixed days", "Walk 20 minutes on three days this week", "Prepare simple food at home five days a week", "Sleep at the same time for two weeks", "Add strength training twice a week", "Keep it up for one whole month", "Look at how I feel, and adjust the plan", "Keep it up for three months", "Make it part of my life"),
        p("Learn a skill", "Seekhna aur us se kamana", "lightbulb", 0xFFF0B84B, "Learning", "learn seekhna sikhna skill course english sql excel python driving", 4,
            "Write what I want to be able to do with it", "Choose one course or one playlist, not five :: Playlist, For learning.", "Fix 30 minutes a day and the hour", "Finish the basics", "Build a first small thing with it", "Show it to someone who knows", "Build something real for my work", "Put it on my CV or LinkedIn", "Do one paid job or task with it"),
        p("Buy a car or bike", "Bachat se chabi tak", "car", 0xFF5B7CFA, "Home", "car gari gaari bike motorcycle scooty", 9,
            "Write budget, use and three models", "Work out fuel, insurance and service a month", "Save half", "Test two of them", "Save the whole sum", "Let a mechanic check it", "Check the papers and the token tax", "Negotiate and pay with a receipt", "Transfer it to my name"),
        p("Leave a bad habit", "Aik aadat chorna", "cigarette-off", 0xFF6B6B72, "Health", "quit leave chorna chhorna smoking cigarette habit aadat addiction mobile", 3,
            "Write when and where it happens", "Write why I want to stop", "Choose what I do instead in that moment", "Remove what reminds me of it", "Tell one person who will ask me", "One whole day without it", "One whole week without it", "After a slip begin again the same day", "One whole month without it", "Three months without it"))
    /** For everything else. */
    val Any = p("My own goal", "Jo bhi dil mein hai", "target", 0xFF3569F0, "", "", 6,
        "Write in one sentence what is true when I have reached it", "Write what has stopped me so far", "Find one person who has done it, and ask", "Do the smallest first step, 15 minutes :: Aaj hi.", "Fix a time in the week for it", "Finish the first quarter", "Look at what works, and drop the rest", "Finish half", "Ask for help where I am stuck", "Finish it")
    fun match(s: String): Plan? { val w = s.lowercase().split(Regex("[^\\p{L}]+")).filter { it.length > 2 }; return Plans.map { p -> p to w.count { x -> x in p.words.split(" ") } }.filter { it.second > 0 }.maxByOrNull { it.second }?.first }
    private val hints by lazy { (Plans + Any).flatMap { it.steps }.filter { it.second.isNotEmpty() }.toMap() }
    fun hint(step: String) = hints[step].orEmpty()
    fun on(i: Item) = Aims.steps(i).isNotEmpty() && i.s("link").isEmpty() && i.n("target") <= 0
    fun left(i: Item): List<String> { val ok = Aims.ok(i); return Aims.steps(i).filter { it.replace("|", " ") !in ok } }
    fun next(i: Item) = if (on(i)) left(i).firstOrNull() else null
    /** The steps share the time evenly. */
    fun due(i: Item, step: String): LocalDate { val l = Aims.steps(i); val n = l.indexOf(step).coerceAtLeast(0); val a = Aims.from(i); val d = ChronoUnit.DAYS.between(a, Aims.by(i)); return a.plusDays(d * (n + 1) / l.size.coerceAtLeast(1)) }
    /** The step as a task: soon enough to keep moving, never further away than a week. */
    fun day(i: Item, step: String, now: LocalDate, first: Boolean) = if (first) now else minOf(maxOf(due(i, step), now.plusDays(1)), now.plusDays(7))
    fun start(name: String, plan: Plan, by: LocalDate, now: LocalDate, coach: Boolean) = Item(java.util.UUID.randomUUID().toString(), "aim", mapOf("name" to name.trim(), "area" to plan.area, "from" to now.toString(), "by" to by.toString(), "steps" to plan.steps.joinToString("\n") { it.first }, "coach" to if (coach) "1" else "").filterValues { it.isNotEmpty() }, at = System.currentTimeMillis())
    /** What has to change after a tick on My Day or on the goal: the goal, and the task that is new. */
    fun follow(db: Db, now: LocalDate): Pair<Item, Task?>? { for (i in Aims.all(db)) { if (!i.on("coach") || !on(i)) continue; val id = i.s("task"); val step = i.s("tstep"); val t = db.tasks.firstOrNull { it.id == id }
            if (id.isNotEmpty() && t != null && t.done && step in left(i)) return Aims.flip(i, step, now).put("task", "") to null
            if (id.isEmpty() || step !in left(i)) { val n = next(i) ?: if (id.isEmpty()) continue else return i.put("task", "").put("tstep", "") to null; if (id.isEmpty() && step == n) continue; val x = Task(java.util.UUID.randomUUID().toString(), n, note = "Goal: ${i.s("name")}" + hint(n).let { if (it.isEmpty()) "" else "\n$it" }, p = 1, due = day(i, n, now, Aims.ok(i).isEmpty()).toString(), at = System.currentTimeMillis()); return i.put("task", x.id).put("tstep", n) to x } }
        return null }
    fun run() { var n = 0; while (n++ < 12) { val (i, t) = follow(Store.db, LocalDate.now()) ?: return; Items.save(i); if (t != null) Store.add(t) } }
    /** A tick on the goal also ticks the task. */
    fun done(i: Item, step: String) { val id = i.s("task"); Items.change(i.id) { Aims.flip(it, step, LocalDate.now()).let { x -> if (x.s("tstep") == step) x.put("task", "") else x } }; if (i.s("tstep") == step) Store.task(id)?.takeIf { !it.done }?.let { Store.complete(it.id) } }
    fun insert(i: Item, before: String, s: String) = i.put("steps", Aims.steps(i).flatMap { if (it == before) listOf(s, it) else listOf(it) }.joinToString("\n"))
}

/** The one thing to do now for a goal. */
@Composable fun NextStep(i: Item, nav: Nav, big: Boolean = false) { val s = Coach.next(i) ?: return; val now = LocalDate.now(); val due = Coach.due(i, s); var hard by remember { mutableStateOf(false) }; if (hard) Hard(i, s, nav) { hard = false }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF17181B)).padding(18.dp)) { Txt("Your next step", 14.sp, FontWeight.Medium, Gold); Txt(s, if (big) 21.sp else 18.sp, FontWeight.SemiBold, Color.White, Modifier.padding(top = 5.dp), lh = if (big) 28.sp else 24.sp); Coach.hint(s).let { if (it.isNotEmpty()) Txt(it, 15.sp, c = Color.White.copy(alpha = .78f), m = Modifier.padding(top = 6.dp), lh = 21.sp) }
        Txt(if (due < now) "Was planned until ${fmt(due, "d MMM")}. Do a small part today" else "Until ${fmt(due, "EEE d MMM")}", 14.sp, c = Color.White.copy(alpha = .6f), m = Modifier.padding(top = 8.dp, bottom = 12.dp))
        Row(Modifier, Arrangement.spacedBy(10.dp)) { @Composable fun b(t: String, m: Modifier, main: Boolean, on: () -> Unit) = Box(m.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(if (main) Gold else Color.White.copy(alpha = .12f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = on), Alignment.Center) { Txt(t, 16.sp, FontWeight.SemiBold, if (main) Color(0xFF1B1507) else Color.White) }
            b("It is hard", Modifier.weight(1f), false) { hard = true }; b("Done", Modifier.weight(1f), true) { val old = i; Coach.done(i, s); val n = Coach.next(Items.find(i.id) ?: old); Store.toast = Store.Toast(if (n == null) "Mubarak! Goal reached" else "Well done. Next: $n") } } } }
/** Four ways out when a step does not move. */
@Composable private fun Hard(i: Item, s: String, nav: Nav, close: () -> Unit) { val c = LocalContext.current; var small by remember { mutableStateOf(false) }
    if (small) { AskName("The first 10 minutes of it", "Such as: find the phone number", { small = false; close() }) { x -> if (x.isNotBlank()) { if (i.s("tstep") == s && Store.task(i.s("task"))?.done == false) Store.delete(i.s("task")); Items.change(i.id) { Coach.insert(it, s, x.trim().replace("|", " ")).put("task", "").put("tstep", "") }; Store.toast = Store.Toast("Now your next step: ${x.trim()}") } }; return }
    Sheet("What makes it hard?", close) { Txt(s, 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 2.dp), lh = 21.sp)
        Option("It is too big", false, "list-checks", sub = "Chota tukra: likhen pehle 10 minute mein kya ho sakta hai") { small = true }
        Option("I have no time", false, "clock", sub = "Aaj sirf 15 minute, reminder ke sath") { close(); nav.add(LocalDate.now(), text = "15 minutes: $s") }
        Option("I wait for someone", false, "users", sub = "3 din baad yaad dilao") { close(); Store.add(Task(Store.id(), "Ask again: $s", note = "Goal: ${i.s("name")}", due = LocalDate.now().plusDays(3).toString(), at = System.currentTimeMillis())); Store.toast = Store.Toast("I remind you in three days") }
        Option("I don't know how", false, "sparkles", sub = "Claude se seedha tareeqa poochen") { close(); Claude.ask(c, "My goal: ${i.s("name")}. I am stuck at this step: $s. Answer in Roman Urdu. Give me a simple way in five small actions, the first one doable today in 15 minutes. If it needs words, write the message or the sentences for me.") }
        Option("It is not needed", false, "x", sub = "Is qadam ko chor kar agla dikhao") { close(); Coach.done(i, s) }; Spacer(Modifier.height(16.dp)) } }

/** What do you want to achieve? From here the app makes the plan. */
@Composable fun CoachPage(nav: Nav, pad: PaddingValues) { var q by rememberSaveable { mutableStateOf("") }; var plan by remember { mutableStateOf<Coach.Plan?>(null) }; val now = LocalDate.now(); val hit = Coach.match(q)
    plan?.let { p -> var name by remember(p) { mutableStateOf(q.trim().ifEmpty { if (p === Coach.Any) "" else p.name }) }; var by by remember(p) { mutableStateOf(now.plusMonths(p.months.toLong())) }; var day by remember { mutableStateOf(true) }; var pick by remember { mutableStateOf(false) }; if (pick) PickDate(by, { pick = false }) { if (it != null && it > now) by = it }
        Sheet(p.name, { plan = null }) { Field(name, { name = it }, "Your goal in your words", Modifier.padding(horizontal = 20.dp, vertical = 5.dp)); Txt("By when?", 16.sp, FontWeight.SemiBold, m = Modifier.padding(start = 20.dp, top = 10.dp)); val quick = listOf(3 to "3 months", 6 to "6 months", 12 to "1 year"); FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { quick.forEach { (n, t) -> Chip(t, by == now.plusMonths(n.toLong())) { by = now.plusMonths(n.toLong()) } }; Chip(fmt(by, "d MMM yyyy"), quick.none { by == now.plusMonths(it.first.toLong()) }, "calendar") { pick = true } }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(min = 60.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Txt("Put each next step in My Day", 16.sp, FontWeight.Medium); Txt("Aik waqt mein aik qadam. Tick karen, agla khud aa jata hai", 14.sp, c = pal.mut, lh = 19.sp) }; Onoff(day) { day = it } }
            Btn("Begin", Modifier.fillMaxWidth().padding(20.dp), name.isNotBlank()) { val i = Coach.start(name, p, by, now, day); Items.save(i); Coach.run(); plan = null; nav.back(); nav.go("aim", i.id) }
            Txt("The plan, ${p.steps.size} steps. You can change it later.", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)); p.steps.forEachIndexed { n, (s, _) -> Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp), Arrangement.spacedBy(10.dp)) { Txt("${n + 1}", 15.sp, FontWeight.SemiBold, pal.ac, Modifier.width(22.dp)); Txt(s, 15.sp, m = Modifier.weight(1f), lh = 21.sp) } }
            Spacer(Modifier.height(20.dp)) } }
    Shell("New goal", "What do you want to achieve?", nav, pad) {
        item("q") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(pal.card).padding(start = 14.dp, end = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Ico("target", 20.dp, pal.ac); Field(q, { q = it }, "Such as: shaadi, new job, umrah", Modifier.weight(1f).padding(vertical = 7.dp), box = false) } }
        if (q.isNotBlank()) item("own") { Card { hit?.let { h -> Line2("Plan: ${h.name}", "${h.steps.size} steps, ${h.sub}", icon = h.icon) { plan = h } }; Line2("Plan for \"${q.trim()}\"", "A simple plan that fits any goal", icon = "target") { plan = Coach.Any } } }
        items((Coach.Plans + Coach.Any).chunked(2)) { r -> Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) { r.forEach { p -> Column(Modifier.weight(1f).fillMaxHeight().heightIn(min = 132.dp).clip(RoundedCornerShape(20.dp)).background(pal.card).clickable { plan = p }.padding(16.dp)) { Jewel(p.icon, Color(p.color), 46.dp); Txt(p.name, 17.sp, FontWeight.SemiBold, m = Modifier.padding(top = 10.dp), lh = 22.sp); Txt(p.sub, 14.sp, c = pal.mut, lh = 19.sp) } }; if (r.size == 1) Spacer(Modifier.weight(1f)) } }
        item("num") { Card { Line2("A goal with a number", "Such as 50 books or 200 days, counted by month and week", icon = "hash") { nav.back(); nav.go("aims", "new") } } } } }

/** Songs to begin an album with. Without a link the name is looked up on YouTube. */
object Songs { class Album(val name: String, val sub: String, val color: Long, val songs: List<Pair<String, String>>)
    private fun a(n: String, s: String, c: Long, t: String) = Album(n, s, c, t.split(";").map { it.substringBefore("/").trim() to it.substringAfter("/", "").trim() })
    val Albums = listOf(
        a("90s songs", "Film songs of the nineties", 0xFFE5486B, "Pehla Nasha/Udit Narayan, Sadhana Sargam;Tujhe Dekha To/Kumar Sanu, Lata Mangeshkar;Ek Ladki Ko Dekha/Kumar Sanu;Dheere Dheere Se/Kumar Sanu, Anuradha Paudwal;Mera Dil Bhi Kitna Pagal Hai/Kumar Sanu, Alka Yagnik;Baazigar O Baazigar/Kumar Sanu, Alka Yagnik;Dil To Pagal Hai/Lata Mangeshkar, Udit Narayan;Kuch Kuch Hota Hai/Udit Narayan, Alka Yagnik;Chaiyya Chaiyya/Sukhwinder Singh, Sapna Awasthi;Pardesi Pardesi/Udit Narayan, Alka Yagnik;Sandese Aate Hain/Sonu Nigam, Roop Kumar Rathod;Taal Se Taal/Alka Yagnik, Udit Narayan"),
        a("90s Pakistani pop", "Vital Signs, Junoon, Ali Haider", 0xFF12A56A, "Purani Jeans/Ali Haider;Sayonee/Junoon;Aitebar/Vital Signs;Yeh Shaam/Vital Signs;Sanwali Saloni/Vital Signs;Boohey Barian/Hadiqa Kiani;Billo De Ghar/Abrar ul Haq;Afreen Afreen/Nusrat Fateh Ali Khan"),
        a("Old is gold", "Rafi, Kishore, Mehdi Hassan", 0xFFF08A00, "Lag Ja Gale/Lata Mangeshkar;Abhi Na Jao Chhod Kar/Mohammed Rafi, Asha Bhosle;Chaudhvin Ka Chand/Mohammed Rafi;Pal Pal Dil Ke Paas/Kishore Kumar;Yeh Shaam Mastani/Kishore Kumar;Kabhi Kabhie Mere Dil Mein/Mukesh;Ranjish Hi Sahi/Mehdi Hassan;Zindagi Mein To Sabhi/Mehdi Hassan;Akele Na Jana/Ahmed Rushdi;Ko Ko Korina/Ahmed Rushdi"),
        a("Qawwali", "Nusrat and the Sabri Brothers", 0xFF8E6BFF, "Tajdar-e-Haram/Sabri Brothers;Bhar Do Jholi Meri/Sabri Brothers;Allah Hoo/Nusrat Fateh Ali Khan;Dam Mast Qalandar/Nusrat Fateh Ali Khan;Tumhein Dillagi/Nusrat Fateh Ali Khan;Mere Rashke Qamar/Nusrat Fateh Ali Khan;Yeh Jo Halka Halka Suroor/Nusrat Fateh Ali Khan"),
        a("Naat", "Hamd and naat", 0xFF0F8A5F, "Qasida Burda Sharif;Tu Kuja Man Kuja;Faslon Ko Takalluf;Meetha Meetha Hai Mere Muhammad Ka Naam/Junaid Jamshed;Mera Dil Badal De/Junaid Jamshed;Muhammad Ka Roza/Junaid Jamshed"))
    fun make(x: Album) { val n = Lists.make(x.name, false); val t = System.currentTimeMillis(); more { m -> m.copy(items = m.items + x.songs.filter { s -> m.items.none { it.kind == "tune" && it.s("list") == n && it.s("title") == s.first } }.mapIndexed { k, (a, b) -> Item(Store.id(), "tune", mapOf("title" to a, "by" to b, "list" to n).filterValues { it.isNotEmpty() }, at = t + k) }) } }
    /** The link, or a search for the name. */
    fun url(i: Item) = i.s("link").ifEmpty { "https://www.youtube.com/results?search_query=" + java.net.URLEncoder.encode(listOf(i.s("title"), i.s("by")).filter { it.isNotEmpty() }.joinToString(" "), "UTF-8") }
    fun color(n: String) = Albums.firstOrNull { it.name == n }?.color ?: listOf(0xFFE5486B, 0xFF3569F0, 0xFF12A56A, 0xFFF08A00, 0xFF8E6BFF, 0xFF12A5A0)[Math.floorMod(n.hashCode(), 6)]
    const val FAV = "My favourites" }
/** An album as a cover. */
@Composable fun Cover(name: String, sub: String, color: Long, m: Modifier, icon: String = "play", on: () -> Unit) { val c = Color(color); Column(m.heightIn(min = 146.dp).clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c, androidx.compose.ui.graphics.lerp(c, Color.Black, .55f)))).clickable(onClick = on).padding(16.dp)) { Box(Modifier.size(40.dp).background(Color.White.copy(alpha = .22f), CircleShape), Alignment.Center) { Ico(icon, 19.dp, Color.White) }; Spacer(Modifier.weight(1f).heightIn(min = 18.dp)); Txt(name, 18.sp, FontWeight.SemiBold, Color.White, max = 2, lh = 23.sp); Txt(sub, 14.sp, c = Color.White.copy(alpha = .8f), max = 2, lh = 18.sp) } }
