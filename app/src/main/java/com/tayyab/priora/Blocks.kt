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

/** Where the blocks of a society lie to each other, as its developers and dealers describe them. No survey map. */
object Blocks { class Cell(val name: String, val x: Float, val y: Float, val w: Float, val h: Float); class Plan(val top: String, val bottom: String, val left: String, val right: String, val cells: List<Cell>, val known: Map<String, String>, val note: String)
    private val all = mapOf("Faisal Town" to Plan("M-1 Motorway", "Rawalpindi-Kohat Road (N-80)", "", "", listOf(Cell("B-1", 0f, 0f, 1f, 1f), Cell("B", 1f, 0f, 1.4f, 1f), Cell("C", 0f, 1f, 1.2f, 1f), Cell("A", 1.2f, 1f, 1.2f, 1f)), mapOf("A" to "Main Gate 1, parks and football ground", "B" to "Large park with a lake", "C" to "Gate 2, shops and apartments", "B-1" to "Newer"), "Gate 1 is at Block A, Gate 2 at Block C."),
        "B-17" to Plan("Margalla hills", "", "M-1", "GT Road", listOf(Cell("E", 0f, 0f, .9f, .8f), Cell("F", .9f, 0f, .9f, .8f), Cell("A", 3f, 0f, 1f, 1f), Cell("G", 0f, 1f, 1f, 1f), Cell("D", 1f, 1f, 1f, 1f), Cell("C", 2f, 1f, .6f, 1f), Cell("C-1", 2.6f, 1f, .5f, 1f), Cell("B", 3.1f, 1f, .9f, 1f)), mapOf("G" to "The newest, touches the motorway", "A" to "Lies in sector A-17", "B" to "Lies in sector B-17"), "Blocks A and B are nearest to the GT Road, G to the motorway."),
        "Top City" to Plan("Srinagar Highway", "Airport", "", "", listOf(Cell("A", 0f, 0f, 1f, 1f), Cell("B", 1f, 0f, 1f, 1f), Cell("C", 2f, 0f, 1f, 1f), Cell("D", 3f, 0f, 1f, 1f), Cell("E", 0f, 1f, 1f, 1f), Cell("F", 1f, 1f, 1f, 1f), Cell("G", 2f, 1f, 1f, 1f), Cell("H", 3f, 1f, 1f, 1f)), mapOf("A" to "Developed", "B" to "Developed", "C" to "Developed", "D" to "Developed", "F" to "Near the airport", "G" to "Nearest to the airport. Check if building is allowed", "H" to "Near the airport"), "Only that A to D are on the highway side and F to H near the airport is known. The order in a row is a guess."))
    fun of(name: String) = all.entries.firstOrNull { name.startsWith(it.key, true) || name.contains(it.key, true) && it.key == "B-17" }?.value }
@Composable fun BlockMap(p: Blocks.Plan, have: List<Item>, tap: (String) -> Unit) = Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { @Composable fun road(s: String) { if (s.isNotEmpty()) Box(Modifier.padding(vertical = 5.dp).fillMaxWidth().height(28.dp).background(Color(0xFF45464C), RoundedCornerShape(8.dp)), Alignment.Center) { Txt(s, 13.sp, FontWeight.Medium, Color.White, max = 1) } }
    val W = p.cells.maxOf { it.x + it.w }; val H = p.cells.maxOf { it.y + it.h }; road(p.top); if (p.left.isNotEmpty() || p.right.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) { Txt("← ${p.left}", 13.sp, FontWeight.Medium, pal.mut, Modifier.weight(1f)); Txt("${p.right} →", 13.sp, FontWeight.Medium, pal.mut) }
    BoxWithConstraints(Modifier.fillMaxWidth().height((H * 84).dp)) { val u = maxWidth / W; p.cells.forEach { c -> val i = have.firstOrNull { it.s("name").removePrefix("Block ").equals(c.name, true) }; val col = when (i?.s("state")) { "Developed" -> Color(0xFF22A565); "Under development" -> Color(0xFFF08A00); "Planned" -> Color(0xFF7B7C84); else -> pal.ac }; Column(Modifier.offset(u * c.x, 84.dp * c.y).size(u * c.w, 84.dp * c.h).padding(3.dp).clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = if (i == null) .75f else 1f)).clickable { tap(c.name) }.semantics(true) { contentDescription = "Block ${c.name}, ${p.known[c.name] ?: ""}" }, Arrangement.Center, Alignment.CenterHorizontally) { Txt(c.name, 19.sp, FontWeight.SemiBold, onColor(col)); if ((i?.n("stars") ?: 0.0) > 0) Txt("★".repeat(i!!.n("stars").toInt()), 11.sp, c = onColor(col)) } } }
    road(p.bottom); Txt("${p.note} A drawing to find your way, not a survey map. Tap a block for its notes.", 13.sp, c = pal.mut, m = Modifier.padding(top = 4.dp), lh = 18.sp) }
