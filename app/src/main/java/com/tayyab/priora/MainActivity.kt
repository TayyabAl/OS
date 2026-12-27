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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/** Pages that begin with the theme's scene. */
val Heroes = listOf("projects", "grocery", "claude")

data class Place(val name: String, val id: String = "")

/** Where the user is. The first place is a tab, the others lie on top of it. */
class Nav {
    val stack = mutableStateListOf(Place("home")); var day: LocalDate by mutableStateOf(LocalDate.now()); var calMode by mutableStateOf("Month"); var draft by mutableStateOf<Draft?>(null)
    /** Home has scrolled past its scene. */
    var past by mutableStateOf(false)
    val here get() = stack.last(); val root get() = stack.first().name
    fun go(n: String, id: String = "") { if (here != Place(n, id)) stack += Place(n, id) }
    fun tab(n: String) { stack.clear(); stack += Place(n) }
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
            val top = if (first) Color.Black else if (Store.db.welcomed && (nav.here.name == "home" && !nav.past || nav.here.name in Heroes)) Color.Black else pal.bg; val low = if (first) Color.Black else pal.bg
            fun bar(c: Color) = if (pale(c)) SystemBarStyle.light(0, 0) else SystemBarStyle.dark(0)
            LaunchedEffect(top, low) { enableEdgeToEdge(bar(top), bar(low)) }
            Surface(Modifier.fillMaxSize(), color = pal.bg) { if (Store.db.welcomed) Main(nav) else Welcome() } } }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); setIntent(i); take(i) }
    override fun onResume() { super.onResume(); resumes++; Store.sync() }
    private fun take(i: Intent?) {
        if (i == null || !Store.db.welcomed) return
        i.getStringExtra("task")?.let { if (Store.task(it) != null) { nav.tab("home"); nav.go("task", it) } }
        if (i.action == "com.tayyab.priora.NEW") nav.add()
        if (i.action == Intent.ACTION_SEND) nav.add(text = i.getStringExtra(Intent.EXTRA_TEXT).orEmpty().replace('\n', ' ').take(300))
    }
}

@Composable fun Main(nav: Nav) {
    BackHandler(nav.stack.size > 1 || nav.root != "home") { nav.back() }
    val sys = WindowInsets.systemBars.asPaddingValues(); val bar = nav.here.name != "task"
    val pad = PaddingValues(top = sys.calculateTopPadding(), bottom = sys.calculateBottomPadding() + if (bar) 156.dp else 24.dp)
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(nav.here, transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(90)) }, label = "place") { p -> Box(Modifier.fillMaxSize().background(pal.bg)) { when (p.name) {
            "home" -> Home(nav, pad); "calendar" -> Calendar(nav, pad); "projects" -> Projects(nav, pad); "grocery" -> Groceries(nav, pad); "claude" -> ClaudeView(nav, pad); "me" -> Me(nav, pad); "themes" -> ThemesView(nav, pad); "filter" -> Search(nav, pad, Store.db.filters.firstOrNull { it.name == p.id }); "search" -> Search(nav, pad)
            "list" -> SmartList(p.id, nav, pad); "label" -> LabelList(p.id, nav, pad); "project" -> ProjectView(p.id, nav, pad); "task" -> TaskView(p.id, nav, pad) } } }
        // Lists scroll behind the clock without showing through it. Home paints its own strip.
        if (nav.here.name != "home" && nav.here.name !in Heroes) Box(Modifier.fillMaxWidth().height(sys.calculateTopPadding()).background(pal.bg))
        Column(Modifier.align(Alignment.BottomCenter)) {
            Note()
            if (bar) {
                if (nav.root != "claude" && nav.here.name !in listOf("me", "themes", "grocery")) Box(Modifier.align(Alignment.End).padding(end = 18.dp, bottom = 14.dp).size(60.dp).clip(RoundedCornerShape(19.dp)).background(pal.ac).clickable(role = Role.Button) { nav.plus() }, Alignment.Center) { Ico("plus", 28.dp, pal.onAc, label = "Add task") }
                Column(Modifier.background(pal.bg)) { Rule(); Row(Modifier.fillMaxWidth().padding(bottom = sys.calculateBottomPadding())) { for ((id, n, i) in listOf(Triple("home", "Home", "house"), Triple("calendar", "Calendar", "calendar-days"), Triple("projects", "Projects", "folder"), Triple("grocery", "Grocery", "basket"), Triple("claude", "Claude", "sparkles"))) { val on = nav.root == id
                    Column(Modifier.weight(1f).clickable(role = Role.Tab) { nav.tab(id) }.semantics { selected = on }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ico(i, 24.dp, if (on) pal.ac else pal.mut); Txt(n, 13.sp, if (on) FontWeight.SemiBold else FontWeight.Normal, if (on) pal.ac else pal.mut, Modifier.padding(top = 3.dp)) } } } }
            }
        }
        nav.draft?.let { key(it) { QuickAdd(it, { x -> nav.draft = x }) { nav.draft = null } } }
    }
}

/** A short message at the bottom, with Undo when there is something to undo. */
@Composable private fun Note() {
    val t = Store.toast; var last by remember { mutableStateOf(t) }; if (t != null) last = t
    LaunchedEffect(t) { if (t != null) { delay(if (t.undo != null) 7000 else 3000); if (Store.toast === t) Store.toast = null } }
    AnimatedVisibility(t != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) { last?.let { n ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF2A2A2D)).padding(start = 16.dp, end = 6.dp).heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) { Txt(n.text, 15.sp, c = Color.White, m = Modifier.weight(1f).padding(vertical = 10.dp)); if (n.undo != null) Lnk("Undo", c = Color(0xFFF5C518)) { n.undo.invoke(); Store.toast = null } } } }
}
