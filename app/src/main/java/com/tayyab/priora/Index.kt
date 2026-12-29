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

/** Things to look up, not to do: they have no day and no tick, and never come to My Day. */
@Composable fun IndexPage(nav: Nav, pad: PaddingValues) { val l = Items.of("index"); var edit by remember { mutableStateOf<Item?>(null) }; var see by remember { mutableStateOf<String?>(null) }; edit?.let { EditItem(it, { edit = null }) }; fun add(list: String) { edit = Items.new("index", "list" to list) }
    Items.find(see.orEmpty())?.let { i -> Sheet(i.s("t"), { see = null }) { if (i.s("list").isNotEmpty()) Txt(i.s("list"), 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); Txt(i.s("note").ifEmpty { "No details yet." }, 17.sp, c = if (i.s("note").isEmpty()) pal.mut else pal.ink, m = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), lh = 27.sp); Row(Modifier.padding(20.dp), Arrangement.spacedBy(10.dp)) { Btn2("Delete", Modifier.weight(1f), c = Prio[0]) { see = null; Items.delete(i) }; Btn("Edit", Modifier.weight(1f)) { see = null; edit = i } } } }
    Shell("Index", if (l.isEmpty()) "To look up, not to do" else if (l.size == 1) "1 entry" else "${l.size} entries", nav, pad, { IcoBtn("plus", "New index entry", pal.onWall) { add(l.firstOrNull()?.s("list") ?: "") } }) {
        if (l.isEmpty()) item("no") { Empty("Your index is empty", "Tap + to add a wazifa, a rule or anything you look up. It has no date and no tick, and it never comes to My Day.") }
        l.groupBy { it.s("list") }.toSortedMap().forEach { (g, x) -> item("h$g") { Head(g.ifEmpty { "General" }, x.size) { IcoBtn("plus", "Add to ${g.ifEmpty { "General" }}") { add(g) } } }; item("l$g") { Card { x.sortedBy { it.s("t").lowercase() }.forEachIndexed { n, i -> if (n > 0) Rule(Modifier.padding(start = 16.dp)); Column(Modifier.fillMaxWidth().clickable { see = i.id }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.Center) { Txt(i.s("t"), 16.sp, lh = 21.sp); if (i.s("note").isNotEmpty()) Txt(i.s("note"), 14.sp, c = pal.mut, max = 1) } } } } } } }
