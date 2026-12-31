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

/** Shows every entry that is there more than once. Nothing goes until the user says so. */
@Composable fun TwiceSheet(close: () -> Unit) { val g = remember(Store.db.tasks) { Sync.twice(Store.db.tasks) }; var skip by remember { mutableStateOf(emptySet<String>()) }; val take = g.filter { it.first().id !in skip }; val names = Store.db.projects.associate { it.id to it.name }; val near = remember(Store.db.tasks) { Sync.alike(Store.db.tasks, names) }; Sheet("Duplicates", close) { if (near.isNotEmpty()) { Txt("${plural(near.size, "entry").replace("entrys", "entries")} in two lists", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 20.dp)); Txt("The same name with other words, such as an index of your wazaif. Nothing is wrong with that. Open one to delete it, or keep the list separate in its menu.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), lh = 20.sp); near.take(20).forEach { l -> Column(Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) { Txt(l.first().t, 15.sp, FontWeight.Medium, max = 1); Txt(l.map { names[it.proj.orEmpty()] ?: "Inbox" }.distinct().joinToString(" and "), 14.sp, c = pal.mut) } }; Spacer(Modifier.height(10.dp)) }; if (g.isEmpty()) { Txt("Nothing is there twice.", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)); Btn("Good", Modifier.fillMaxWidth().padding(20.dp), on = close) } else {
    Txt("These have the same words, day and project. One of each stays, the one with the most in it. Take the mark off to leave a group as it is." + if (Store.connected) " The copies also go from Todoist." else "", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp), lh = 20.sp)
    g.forEach { l -> val t = l.first(); val on = t.id !in skip; Row(Modifier.fillMaxWidth().clickable { skip = if (on) skip + t.id else skip - t.id }.padding(start = 10.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) { Tick(on, pal.ac, "Tidy ${t.t}", 25.dp) { skip = if (on) skip + t.id else skip - t.id }; Column(Modifier.weight(1f).padding(start = 4.dp, top = 6.dp, bottom = 6.dp)) { Txt(t.t, 16.sp, FontWeight.Medium, max = 2); Txt(listOfNotNull("${l.size} times", t.on()?.let(::dayName), Store.project(t.proj)?.name).joinToString(", "), 14.sp, c = pal.mut) } } }
    Btn("Remove ${plural(take.sumOf { it.size - 1 }, "copy").replace("copys", "copies")}", Modifier.fillMaxWidth().padding(20.dp), take.isNotEmpty()) { Store.tidyTwice(take); close() } } } }
@Composable fun TwiceCard() { val g = remember(Store.db.tasks) { Sync.twice(Store.db.tasks) }; var open by remember { mutableStateOf(false) }; if (open) TwiceSheet { open = false }; if (g.isNotEmpty()) Card { Row(Modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 16.dp, vertical = 7.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("copy", 21.dp, Prio[1]); Column(Modifier.weight(1f)) { Txt("${plural(g.size, "task")} there twice", 16.sp, FontWeight.SemiBold); Txt("Look at them and remove the copies", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }

/** Ticks on events of the phone's calendar. They live only here, the calendar itself is not changed. */
object Seen { fun key(e: Event) = "${e.t}~${e.start}"
        private const val ID = "events"; fun all(m: Extra) = m.items.firstOrNull { it.id == ID }?.s("list").orEmpty().split("\n")
    fun has(e: Event) = key(e) in all(Store.db.more)
        fun flip(e: Event) = more { m -> val k = key(e); val o = all(m).filter { it.isNotEmpty() }; m.copy(items = m.items.filter { it.id != ID } + Item(ID, "events", mapOf("list" to (if (k in o) o - k else (o + k).takeLast(400)).joinToString("\n")))) } }
