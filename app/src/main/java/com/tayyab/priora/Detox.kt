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


/** Water with fruit and herbs, and the glasses of a day. */
object Detox { class Mix(val name: String, val emoji: String, val taste: String, val soak: String, val need: List<String>, val care: String = "")
    const val ID = "water/log"
    val Mixes = listOf(Mix("Cucumber, lemon and mint", "🥒", "Cool and light", "2 to 4 hours", listOf("Cucumber, half", "Lemon, half", "Mint, 8 leaves")),
        Mix("Lemon and ginger", "🍋", "Fresh and warm", "1 to 2 hours", listOf("Lemon, one", "Ginger, 4 thin slices"), "Sour and sharp. Go easy with acidity or a sore stomach."),
        Mix("Orange and mint", "🍊", "Sweet and fresh", "2 to 4 hours", listOf("Orange, one", "Mint, 8 leaves")),
        Mix("Apple and cinnamon", "🍎", "Mild and warm", "4 hours, in the fridge", listOf("Apple, one, no seeds", "Cinnamon, one stick"), "One stick for the whole jug. Large amounts of cinnamon every day are not good for the liver."),
        Mix("Watermelon and mint", "🍉", "Sweet, for summer", "2 hours", listOf("Watermelon, one cup", "Mint, 8 leaves")),
        Mix("Zeera water", "🌿", "Earthy", "One night", listOf("Zeera, one teaspoon"), "Strain it before you drink."),
        Mix("Saunf water", "🌱", "Mild and sweet", "One night", listOf("Saunf, one teaspoon"), "Strain it before you drink."),
        Mix("Tukh malanga and lemon", "🥤", "Soft, for summer", "20 minutes", listOf("Tukh malanga, one teaspoon", "Lemon, half"), "Let the seeds swell fully first. Not for small children: dry seeds can stick in the throat."),
        Mix("Pomegranate and lemon", "🍷", "Sweet and sour", "2 to 3 hours", listOf("Pomegranate, half", "Lemon, half")),
        Mix("Falsa and mint", "🫐", "Sour, for summer", "1 to 2 hours", listOf("Falsa, one cup", "Mint, 8 leaves")))
    fun glasses(i: Item?, d: LocalDate) = i?.log?.firstOrNull { it.day == d.toString() }?.n?.toInt() ?: 0
    fun turn(i: Item?, d: LocalDate, by: Int): Item { val o = i ?: Item(ID, "water"); val n = (glasses(o, d) + by).coerceIn(0, 40); return o.copy(log = (o.log.filter { it.day != d.toString() } + Entry(d.toString(), n.toDouble())).sortedBy { it.day }.takeLast(400)) }
}
@Composable fun DetoxPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val now = LocalDate.now(); val w = Items.find(Detox.ID); val n = Detox.glasses(w, now); var open by rememberSaveable { mutableStateOf("") }
    Shell("Detox water", "Fruit, herbs and water", nav, pad) {
        item("g") { Card { Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Txt("💧", 28.sp); Column(Modifier.weight(1f).padding(start = 14.dp)) { Txt(plural(n, "glass").replace("glasss", "glasses") + " today", 19.sp, FontWeight.SemiBold); Txt((6L downTo 0L).joinToString("  ") { "${Detox.glasses(w, now.minusDays(it))}" } + "  last 7 days", 13.sp, c = pal.mut) }
            IcoBtn("minus", "One glass less", pal.mut) { Items.save(Detox.turn(w, now, -1)) }; IcoBtn("plus", "One glass more", pal.ac) { Items.save(Detox.turn(w, now, 1)) } } } }
        items(Detox.Mixes, { it.name }) { m -> val on = open == m.name; Card { Row(Modifier.fillMaxWidth().clickable { open = if (on) "" else m.name }.padding(horizontal = 16.dp, vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Txt(m.emoji, 28.sp); Column(Modifier.weight(1f)) { Txt(m.name, 17.sp, FontWeight.Medium, lh = 22.sp); Txt("${m.taste}. ${m.soak}", 14.sp, c = pal.mut) }; Ico(if (on) "chevron-up" else "chevron-down", 18.dp, pal.mut) }
            if (on) Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { m.need.forEach { Txt("•  $it", 16.sp, m = Modifier.padding(vertical = 3.dp)) }; Txt("Wash everything well and cut it thin. Put it in a jug with 1 litre of clean water and leave it: ${m.soak.replaceFirstChar(Char::lowercase)}. Keep it in the fridge and finish it the same day.", 15.sp, m = Modifier.padding(top = 8.dp), lh = 22.sp); if (m.care.isNotEmpty()) Txt(m.care, 14.sp, c = Prio[1], m = Modifier.padding(top = 8.dp), lh = 20.sp)
                Row(Modifier.offset(x = (-8).dp)) { Lnk("To groceries") { val have = Store.db.tasks.filter { it.kind == "grocery" && !it.done }.map { it.t.lowercase() }; val add = m.need.map { it.substringBefore(',') }.filter { it.lowercase() !in have }; val at = System.currentTimeMillis(); add.forEachIndexed { k, x -> Store.add(Task(Store.id(), x, kind = "grocery", rem = null, at = at, order = at + k)) }; Store.toast = Store.Toast(if (add.isEmpty()) "Already in your groceries" else "${add.size} in your groceries") }; Lnk("Send") { sendCard(c, "*${m.name}* ${m.emoji}\n" + m.need.joinToString("\n") { "• $it" } + "\n\n1 litre of water, ${m.soak.replaceFirstChar(Char::lowercase)}. Drink it the same day.", emptyList()) } } } } }
        item("true") { Card { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { Txt("What it does, honestly", 17.sp, FontWeight.SemiBold); Txt("Liver and kidneys clean the body by themselves. This water does not wash out poison or melt fat. It tastes good, so you drink more water and less cola, and that is a real gain. It does not replace a meal or a medicine. With kidney or heart disease ask your doctor how much to drink.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp), lh = 22.sp) } } } } }
