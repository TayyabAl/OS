package com.tayyab.priora

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/** Pages that lie on the wallpaper. */
val Walls = listOf("home", "projects", "grocery", "claude", "focus", "more", "list", "label", "project", "counter", "desk", "habits", "notes", "review", "books", "studio", "interview", "life", "lines", "since", "dates", "memories", "food", "trips", "ways", "pair", "stops", "markaz", "area", "wardrobe", "medical", "family", "member", "docs", "loans", "house", "lease", "society", "market", "laundry", "garage", "vehicle", "things", "cleaning", "bills", "helpers", "namaz", "here", "help", "buses", "line", "ride", "meals", "taste", "men", "client", "listing", "sectors", "auto", "autoone", "learn", "video", "calm", "parks", "hike", "stays", "roads", "road", "year", "myways", "autolearn", "model", "engine", "sales", "dealer", "calc", "calcone", "sci", "currency", "units", "pivot", "economy", "periodic", "equations", "index", "aims", "aim", "week", "whole", "saving", "spots", "words", "quiet", "duas", "joy", "vows", "sign", "hub", "ask", "coach", "meds", "playlist", "wreport", "world", "living", "quote", "plist", "scan", "reputation", "branch", "detox", "frames", "frame", "cities", "worth", "doctors", "agents", "helper", "landed", "smart", "articles", "famous", "doctor")
val Tabs = listOf(Triple("home", "Home", "house"), Triple("calendar", "Calendar", "calendar-days"), Triple("projects", "Lists", "list-checks"), Triple("focus", "Focus", "timer"), Triple("more", "More", "ellipsis"))

data class Place(val name: String, val id: String = "")

/** Where the user is. The first place is a tab, the others lie on top of it. */
class Nav {
    val stack = mutableStateListOf(Place("home")); var day: LocalDate by mutableStateOf(LocalDate.now()); var calMode by mutableStateOf("List"); var focusTab by mutableStateOf("Focus"); var notesTab by mutableStateOf("Notes"); var book by mutableStateOf(""); var draft by mutableStateOf<Draft?>(null)
    /** The long page behind More stays where it was until its tab is pressed again. */
    var moreAt = 0; var moreTab by mutableStateOf("All")
    /** A shared text with a link to a video in it. */
    var video by mutableStateOf<String?>(null)
    /** A shared text about a meeting or a client. */
    var shared by mutableStateOf<String?>(null)
    /** Pictures shared from another app, for a property. */
    var pics by mutableStateOf<List<android.net.Uri>>(emptyList())
    /** What to keep, "know" or "tune", and the shared text. */
    var keep by mutableStateOf<Pair<String, String>?>(null)
    val here get() = stack.last(); val root get() = stack.first().name
    fun go(n: String, id: String = "") { if (here != Place(n, id)) stack += Place(n, id); runCatching { Used.mark(Store.app, n) } }
    fun tab(n: String) { if (n == "more") moreAt = 0; stack.clear(); stack += Place(n) }
    /** To a page beside this one, so that Back still leads out. */
    fun swap(n: String) { if (here.name == n) return; if (stack.size > 1) stack[stack.lastIndex] = Place(n) else stack += Place(n) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) else if (root != "home") tab("home") }
    /** Adding from a day, or inside a project, starts there. */
    fun add(due: LocalDate? = null, time: LocalTime? = null, proj: String? = null, sec: String? = null, text: String = "") { draft = Draft(text, due, time, proj, sec) }
    fun plus() = when { here.name == "project" -> add(proj = here.id); here.name == "calendar" -> add(due = day); here.name == "home" -> add(due = LocalDate.now()); else -> add() }
}

class MainActivity : ComponentActivity() {
    private val nav = Nav()
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); if (b == null) take(intent)
        setContent { Look { val first = !Store.db.welcomed && step == 0
            val wall = Store.db.welcomed && !Lock.shut && nav.here.name in Walls
            val top = if (first || wall && pale(pal.onWall)) Color.Black else if (wall) Color.White else under(nav.here.name); val low = if (first || wall && nav.here.name == "desk" && pale(pal.onWall)) Color.Black else under(nav.here.name)
            fun bar(c: Color) = if (pale(c)) SystemBarStyle.light(0, 0) else SystemBarStyle.dark(0)
            LaunchedEffect(top, low) { enableEdgeToEdge(bar(top), bar(low)) }
            Surface(Modifier.fillMaxSize(), color = pal.bg) { if (!Store.db.welcomed) Welcome() else if (Lock.shut) LockScreen() else if (Guard.stop) SafeScreen(nav) else { LaunchedEffect(Unit) { delay(12_000); Guard.fine() }; Main(nav) } } } }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); take(i) }
    override fun onResume() { super.onResume(); Lock.back(); if (Lock.on) window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); resumes++; Focus.check(); Store.sync(); Here.read(this); Auto.plan(this); Watch.load(this); Hush.late(this); Quiet.check(this); if (Here.keep) { HereService.start(this); Watch.learn(this) } }
    override fun onStop() { super.onStop(); Lock.away(); Quiet.away(this) }
    private fun take(i: Intent?) {
        if (i == null || !Store.db.welcomed) return
        i.getStringExtra("task")?.let { if (Store.task(it) != null) { nav.tab("home"); nav.go("task", it) } }
        i.getStringExtra("go")?.let { val to = it.substringBefore(':'); if (to in Walls && Tabs.none { t -> t.first == to } || it == "backup") { nav.tab("home"); if (':' in it) nav.go(to, it.substringAfter(':')) else nav.go(it) } else nav.tab(it) }
        if (i.action == "com.tayyab.priora.NEW") nav.add()
        if (i.action == Intent.ACTION_VIEW) i.data?.let { u -> Books.add(this, u) { id -> if (id != null) { nav.tab("more"); nav.go("books"); nav.go("read", id) } } }
        val pic = if (i.type?.startsWith("image/") == true) (if (i.action == Intent.ACTION_SEND_MULTIPLE) androidx.core.content.IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, android.net.Uri::class.java) else if (i.action == Intent.ACTION_SEND) listOfNotNull(androidx.core.content.IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, android.net.Uri::class.java)) else null).orEmpty().filter { it.scheme == "content" } else emptyList()
        if (pic.isNotEmpty()) nav.pics = pic else if (i.action == Intent.ACTION_SEND) { val x = i.getStringExtra(Intent.EXTRA_TEXT).orEmpty(); if (Learn.link(x) != null) nav.video = listOf(i.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty(), x).filter { it.isNotBlank() }.joinToString(" ").take(600) else if (Grab.talks(x) || Know.link(x) != null || x.length > 200) nav.shared = listOf(i.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty(), x).filter { it.isNotBlank() }.joinToString("\n").take(6000) else nav.add(text = x.replace('\n', ' ').take(300)) }
    }
}

@Composable fun Main(nav: Nav) {
    val steps = Store.db; LaunchedEffect(steps.tasks, steps.more.items) { Coach.run() }
    BackHandler(nav.stack.size > 1 || nav.root != "home") { nav.back() }
    val sys = WindowInsets.systemBars.asPaddingValues(); val here = nav.here.name; val bar = here !in listOf("task", "desk", "note", "draw", "read", "rec", "take", "trip", "sinceone", "private", "way"); val wall = here in Walls
    val add = here in listOf("home", "list", "label", "project"); val low = sys.calculateBottomPadding()
    var barH by remember { mutableStateOf(0.dp) }; val den = LocalDensity.current
    val pad = PaddingValues(top = sys.calculateTopPadding(), bottom = if (bar) barH + 16.dp else low + 24.dp)
    Box(Modifier.fillMaxSize().background(pal.bg)) {
        // One wallpaper stays still behind every page, down to the tabs, while the pages change on it.
        if (wall) Box(Modifier.fillMaxSize().padding(bottom = if (here == "desk") 0.dp else tabH() + low).wall(LocalTheme.current))
        AnimatedContent(nav.here, transitionSpec = { fadeIn(tween(170, 70)) togetherWith fadeOut(tween(70)) }, label = "place") { p -> val w = p.name in Walls; CompositionLocalProvider(LocalCard provides w, LocalPlace provides (nav to p.name)) { Box(Modifier.fillMaxSize().background(if (w) Color.Transparent else pal.bg)) { val card = Cards.of(p.name); LaunchedEffect(p) { if (nav.here == p && Lock.card.isNotEmpty() && Lock.card != card && !(card == "meds" && Lock.card == "medical")) Lock.card = "" }; val own = card in listOf("docs", "private", "medical", "meds", "house", "loans"); val guard: @Composable (@Composable () -> Unit) -> Unit = { x -> if (partOf(card) == null || own && p.name in listOf("docs", "private", "medical", "meds", "house", "loans")) x() else key(p.name, p.id) { Gate(card, partOf(card)!!.name, nav, pad) { x() } } }; guard { when (p.name) {
            "home" -> Home(nav, pad); "calendar" -> Calendar(nav, pad); "projects" -> Projects(nav, pad); "grocery" -> Groceries(nav, pad); "claude" -> ClaudeView(nav, pad); "me" -> Me(nav, pad); "themes" -> ThemesView(nav, pad); "filter" -> Search(nav, pad, Store.db.filters.firstOrNull { it.name == p.id }); "search" -> Search(nav, pad)
            "focus" -> FocusView(nav, pad); "more" -> MorePage(nav, pad); "find" -> FindPage(nav, pad); "desk" -> Desk(nav); "counter" -> CounterPage(p.id, nav, pad); "security" -> Security(nav, pad); "backup" -> Backup(nav, pad); "habits" -> HabitsPage(nav, pad); "notes" -> NotesPage(nav, pad); "note" -> NotePage(p.id, nav, pad); "draw" -> DrawPage(p.id, nav, pad); "books" -> Shelf(nav, pad); "read" -> ReadPage(p.id, nav, pad); "studio" -> StudioPage(nav, pad); "interview" -> InterviewPage(nav, pad); "life" -> LifePage(nav, pad); "lines" -> LinesPage(nav, pad); "since" -> SincePage(nav, pad); "dates" -> DatesPage(nav, pad); "memories" -> MemoriesPage(nav, pad); "food" -> FoodPage(nav, pad); "trips" -> TripsPage(nav, pad); "trip" -> TripPage(p.id, nav, pad); "ways" -> WaysPage(nav, pad); "pair" -> PairPage(p.id, nav, pad); "way" -> WayPage(p.id, nav, pad); "stops" -> StopsPage(nav, pad); "markaz" -> MarkazPage(nav, pad); "area" -> AreaPage(p.id, nav, pad); "wardrobe" -> WardrobePage(nav, pad); "medical" -> MedicalPage(nav, pad); "family" -> FamilyPage(nav, pad); "member" -> MemberPage(p.id, nav, pad); "docs" -> DocsPage(nav, pad); "loans" -> LoansPage(nav, pad); "house" -> HousePage(p.id, nav, pad); "lease" -> LeasePage(p.id, nav, pad); "society" -> SocietyPage(p.id, nav, pad); "market" -> MarketPage(nav, pad)
            "laundry" -> LaundryPage(nav, pad); "garage" -> GaragePage(nav, pad); "vehicle" -> VehiclePage(p.id, nav, pad); "things" -> ThingsPage(nav, pad); "cleaning" -> CleaningPage(nav, pad); "bills" -> BillsPage(nav, pad); "helpers" -> HelpersPage(nav, pad); "helper" -> HelperPage(p.id, nav, pad); "cities" -> MarkazPage(nav, pad, true); "worth" -> WorthPage(p.id, nav, pad); "doctors" -> DoctorsPage(nav, pad); "agents" -> AgentsPage(nav, pad); "landed" -> LandedPage(nav, pad); "smart" -> SmartPage(nav, pad); "articles" -> ArticlesPage(nav, pad); "famous" -> FamousPage(p.id, nav, pad); "doctor" -> DoctorPage(p.id, nav, pad); "namaz" -> NamazPage(nav, pad); "spots" -> SpotsPage(nav, pad); "words" -> WordsPage(nav, pad); "quiet" -> QuietPage(nav, pad); "duas" -> DuasPage(nav, pad); "joy" -> JoyPage(nav, pad); "vows" -> VowsPage(nav, pad); "sign" -> SignPage(nav, pad); "whole" -> MasterPage(nav, pad); "saving" -> JarPage(nav, pad); "here" -> HerePage(nav, pad); "buses" -> BusesPage(nav, pad); "line" -> LinePage(p.id, nav, pad); "ride" -> RidePage(p.id, nav, pad); "meals" -> MealsPage(nav, pad); "taste" -> TastePage(nav, pad); "men" -> MenPage(nav, pad); "client" -> ClientPage(p.id, nav, pad); "listing" -> ListingPage(p.id, nav, pad); "sectors" -> SectorsPage(nav, pad); "auto" -> TradePage(nav, pad); "autoone" -> TradeOne(p.id, nav, pad); "learn" -> LearnPage(nav, pad); "video" -> VideoPage(p.id, nav, pad); "calm" -> CalmPage(nav, pad); "parks" -> ParksPage(nav, pad); "hike" -> HikePage(p.id, nav, pad); "stays" -> StaysPage(nav, pad); "roads" -> RoadsPage(nav, pad); "road" -> RoadPage(p.id, nav, pad); "year" -> YearPage(p.id, nav, pad); "myways" -> MyWaysPage(nav, pad); "autolearn" -> AutoLearnPage(nav, pad); "sales" -> SalesPage(nav, pad); "calc" -> CalcPage(nav, pad); "calcone" -> FormPage(p.id, nav, pad); "sci" -> SciPage(nav, pad); "currency" -> CurrencyPage(nav, pad); "units" -> UnitsPage(nav, pad); "pivot" -> PivotPage(nav, pad); "economy" -> EconomyPage(nav, pad); "periodic" -> PeriodicPage(nav, pad); "index" -> IndexPage(nav, pad); "aims" -> AimsPage(p.id, nav, pad); "coach" -> CoachPage(nav, pad); "aim" -> AimPage(p.id, nav, pad); "week" -> WeekPage(nav, pad); "hub", "ask" -> AskPage(p.id, nav, pad); "meds" -> MedsPage(nav, pad); "playlist" -> PlaylistPage(nav, pad); "plist" -> PlistPage(p.id, nav, pad); "scan" -> ScanPage(nav, pad); "detox" -> DetoxPage(nav, pad); "frames" -> FramesPage(nav, pad, p.id); "frame" -> FramePage(p.id, nav, pad); "reputation" -> FamePage(nav, pad); "branch" -> BranchPage(p.id, nav, pad); "wreport" -> DailyReport(nav, pad); "world" -> WorldPage(nav, pad); "living" -> LivingPage(nav, pad); "quote" -> QuotePage(p.id, nav, pad); "equations" -> EquationsPage(nav, pad); "dealer" -> DealerPage(p.id, nav, pad); "model" -> ModelPage(p.id, nav, pad); "engine" -> EnginePage(p.id, nav, pad); "help" -> HelpPage(nav, pad, p.id); "sinceone" -> SinceOne(p.id, nav, pad); "private" -> PrivatePage(nav, pad); "rec" -> RecPage(p.id, nav, pad); "take" -> TakePage(p.id.substringAfter(':'), p.id.substringBefore(':'), nav, pad); "review" -> ReviewPage(nav, pad); "report" -> ReportPage(nav, pad)
            "list" -> SmartList(p.id, nav, pad); "label" -> LabelList(p.id, nav, pad); "project" -> ProjectView(p.id, nav, pad); "task" -> TaskView(p.id, nav, pad) } } } } }
        // Lists scroll behind the clock without showing through it.
        if (!wall && here != "read" && here != "take") Box(Modifier.fillMaxWidth().height(sys.calculateTopPadding()).background(pal.bg))
        Column(Modifier.align(Alignment.BottomCenter).imePadding()) {
            Note()
            if (bar) Column(Modifier.onSizeChanged { barH = with(den) { it.height.toDp() } }) {
                if (add) Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.ac).clickable(role = Role.Button) { nav.plus() }.heightIn(min = 54.dp).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Ico("plus", 24.dp, pal.onAc); Txt("Add a task", 16.sp, FontWeight.SemiBold, pal.onAc) }
                else if (here == "calendar") Box(Modifier.align(Alignment.End).padding(end = 18.dp, bottom = 14.dp).size(60.dp).clip(RoundedCornerShape(19.dp)).background(pal.ac).clickable(role = Role.Button) { nav.plus() }, Alignment.Center) { Ico("plus", 28.dp, pal.onAc, label = "Add a task") }
                NextStrip(nav)
                Fit(1f) { Row(Modifier.fillMaxWidth().background(pal.bg).padding(bottom = low).height(tabH())) { for ((id, n, i) in Tabs) { val on = nav.root == id
                    Column(Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Tab) { nav.tab(id) }.semantics { selected = on }, Arrangement.Center, Alignment.CenterHorizontally) { Box(Modifier.width(54.dp).height(30.dp).background(if (on) pal.ac.copy(alpha = .14f) else Color.Transparent, RoundedCornerShape(15.dp)), Alignment.Center) { Ico(i, 23.dp, if (on) pal.ac else pal.mut) }; Txt(n, 13.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) pal.ac else pal.mut, Modifier.padding(top = 2.dp), 1) } } } }
            }
        }
        nav.shared?.let { x -> key(x) { SaveShared(x, { nav.shared = null }, { nav.add(text = x.replace('\n', ' ').take(300)) }, { k -> nav.keep = k to x }) { a, b -> nav.go(a, b) } } }
        if (nav.pics.isNotEmpty()) key(nav.pics) { WhosePhotos(nav.pics, { nav.pics = emptyList() }) { nav.go("listing", it) } }
        nav.keep?.let { x -> key(x) { KeepShared(x.first, x.second) { nav.keep = null } } }
        nav.video?.let { x -> key(x) { SaveVideo(x, { nav.video = null }, { nav.add(text = x.replace('\n', ' ').take(300)) }, { k -> nav.keep = k to x }) { nav.go("video", it) } } }
        nav.draft?.let { key(it) { QuickAdd(it, { x -> nav.draft = x }) { nav.draft = null } } }
    }
}

/** What lies behind the clock on pages with a colour of their own. */
@Composable private fun under(n: String) = when (n) { "read" -> papers().bg; "take" -> StageBg; else -> pal.bg }
private fun tabH() = 64.dp

/** A short message at the bottom, with Undo when there is something to undo. */
@Composable private fun Note() {
    val t = Store.toast; var last by remember { mutableStateOf(t) }; if (t != null) last = t
    LaunchedEffect(t) { if (t != null) { delay(if (t.undo != null) 7000 else 3000); if (Store.toast === t) Store.toast = null } }
    AnimatedVisibility(t != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) { last?.let { n ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF2A2A2D)).padding(start = 16.dp, end = 6.dp).heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) { Txt(n.text, 15.sp, c = Color.White, m = Modifier.weight(1f).padding(vertical = 10.dp)); if (n.undo != null) Lnk(n.act, c = Color(0xFFF5C518)) { n.undo.invoke(); Store.toast = null } } } }
}
