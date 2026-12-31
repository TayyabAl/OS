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


/** What to do next in the property work, counted from the lists. */
object Estate {
    class Match(val client: Item, val listing: Item, val fit: Int, val why: String)
    private val over = listOf("Closed", "Lost")
    fun clients(l: List<Item>) = l.filter { it.kind == "client" && it.s("stage") !in over }
    fun listings(l: List<Item>) = l.filter { it.kind == "listing" && it.s("state") != "Closed" }
    /** The best pairs that were not yet sent, the strongest first. */
    fun matches(l: List<Item>): List<Match> { val p = listings(l); return clients(l).flatMap { c -> p.mapNotNull { x -> val f = Property.fit(c, x); if (f.first < 60 || x.s("code").let { it.isNotEmpty() && (it in c.l("sent") || it in c.l("liked")) }) null else Match(c, x, f.first, f.second.joinToString(", ")) } }.sortedByDescending { it.fit + if (it.client.s("stage") == "Hot") 5 else 0 } }
    class Do(val item: Item, val title: String, val sub: String, val late: Boolean)
    fun today(l: List<Item>, now: LocalDate): List<Do> { val soon = now.plusDays(1); val p = listings(l).associateBy { it.s("code") }
        return clients(l).filter { c -> c.d("next")?.let { it <= now } == true }.map { Do(it, "Call ${it.s("name")}", if (it.d("next") == now) "Today" else "Since ${dayName(it.d("next")!!)}", it.d("next")!! < now) } +
            l.filter { it.kind == "deal" && it.s("stage") !in listOf("Done", "Lost") && it.d("date")?.let { d -> d <= soon } == true }.map { Do(it, it.s("name"), it.s("stage") + ", " + dayName(it.d("date")!!).lowercase(), it.d("date")!! < now) } +
            clients(l).filter { c -> c.l("liked").any { it in p } && l.none { it.kind == "deal" && it.s("client") == c.id } }.map { c -> Do(c, "${c.s("name")} likes ${c.l("liked").filter { it in p }.joinToString(", ")}", "Set the visit or start a deal", false) } }
    /** Remembers that a client has seen a property, so that it is not offered twice. */
    fun sent(client: String, p: Item) { val k = p.s("code"); if (k.isNotEmpty()) Items.change(client) { if (k in it.l("sent")) it else it.put("sent", (it.l("sent") + k).joinToString("|")) } }
    /** All that is on offer, in one message for a group. */
    fun list(l: List<Item>, me: String) = "*Properties available*\n" + listings(l).sortedBy { it.s("soc") }.joinToString("\n") { p -> "\n*${p.s("code")}*  " + listOfNotNull(Items.title(p), Offer.where(p.put("no", "")).takeIf { w -> w.isNotEmpty() && w !in Items.title(p) }, p.s("size").takeIf { it.isNotEmpty() && it !in Items.title(p) }).joinToString(", ") + (if (p.n("price") > 0) "\n" + (if (p.s("for") == "Rent") "Rent: ${money(p.n("price"))} a month" else "Demand: ${House.short(p.n("price"))}") else "") } + if (me.isBlank()) "" else "\n\nWhatsApp: $me"
    /** A page for each property: pictures, facts, and who to call. Owner and flat number stay out. */
    fun brochure(c: Context, l: List<Item>, me: Contact, name: String): java.io.File? = runCatching { val d = android.graphics.pdf.PdfDocument(); val fr = c.resources.getFont(R.font.geist_regular); val fb = c.resources.getFont(R.font.geist_semibold); val ink = 0xFF16181C.toInt(); val mut = 0xFF6A6D75.toInt(); val green = 0xFF0F6B4F.toInt(); val gold = 0xFFB98A2E.toInt()
        l.forEachIndexed { k, p -> val pg = d.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, k + 1).create()); val v = pg.canvas; val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
            fun put(s: String, x: Float, y: Float, w: Int, size: Float, bold: Boolean, col: Int, lines: Int = 9): Int { val t = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = if (bold) fb else fr; textSize = size; color = col }; val b = android.text.StaticLayout.Builder.obtain(s, 0, s.length, t, w).setLineSpacing(0f, 1.12f).setMaxLines(lines).setEllipsize(android.text.TextUtils.TruncateAt.END).build(); v.save(); v.translate(x, y); b.draw(v); v.restore(); return b.height }
            fun pic(f: String, x: Float, y: Float, w: Float, h: Float) { val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }; android.graphics.BitmapFactory.decodeFile(Att.file(f).path, o); var n = 1; while (o.outWidth / (n * 2) >= 900) n *= 2; val b = android.graphics.BitmapFactory.decodeFile(Att.file(f).path, android.graphics.BitmapFactory.Options().apply { inSampleSize = n }) ?: return; val r = maxOf(w / b.width, h / b.height); val sw = w / r; val sh = h / r; val sx = (b.width - sw) / 2; val sy = (b.height - sh) / 2; v.save(); v.clipPath(android.graphics.Path().apply { addRoundRect(x, y, x + w, y + h, 10f, 10f, android.graphics.Path.Direction.CW) }); v.drawBitmap(b, android.graphics.Rect(sx.toInt(), sy.toInt(), (sx + sw).toInt(), (sy + sh).toInt()), android.graphics.RectF(x, y, x + w, y + h), fill); v.restore(); b.recycle() }
            val f = p.files.filter(Att::isPicture); var y = 40f
            if (f.isNotEmpty()) { pic(f[0], 40f, y, 515f, 290f); y += 300f; val few = f.drop(1).take(3); if (few.isNotEmpty()) { val w = (515f - 10f * (few.size - 1)) / few.size; few.forEachIndexed { n, x -> pic(x, 40f + n * (w + 10f), y, w, 110f) }; y += 120f } }
            y += 14f; put(p.s("code"), 455f, y + 4f, 100, 13f, true, mut, 1); y += put(Items.title(p), 40f, y, 400, 25f, true, ink, 2) + 5f; val w = Offer.where(p.put("no", "")); if (w.isNotEmpty()) y += put(w, 40f, y, 515, 13f, false, mut, 2) + 12f
            if (p.n("price") > 0) y += put(if (p.s("for") == "Rent") money(p.n("price")) + " a month" else House.short(p.n("price")), 40f, y, 515, 23f, true, green, 1) + 14f
            val facts = listOf("For" to p.s("for"), "Type" to p.s("type"), "Size" to p.s("size"), "Bedrooms" to p.s("rooms"), "Floor" to p.s("floor")).filter { it.second.isNotEmpty() }; val cw = 515f / facts.size.coerceAtLeast(3); fill.color = 0xFFF1F3F1.toInt(); if (facts.isNotEmpty()) { v.drawRoundRect(40f, y, 555f, y + 54f, 10f, 10f, fill); facts.forEachIndexed { n, (a, b) -> put(a, 54f + n * cw, y + 9f, cw.toInt() - 14, 10f, false, mut, 1); put(b, 54f + n * cw, y + 25f, cw.toInt() - 14, 14f, true, ink, 1) }; y += 68f }
            val has = p.l("has"); if (has.isNotEmpty()) y += put(has.joinToString("   "), 40f, y, 515, 13f, false, ink, 3) + 8f
            fill.color = green; v.drawRect(0f, 772f, 595f, 842f, fill); fill.color = gold; v.drawRect(0f, 768f, 595f, 772f, fill); val who = me.name.ifBlank { name }; if (who.isNotBlank()) put(who, 40f, 787f, 300, 16f, true, 0xFFFFFFFF.toInt(), 1); put(listOf("Property adviser", me.web).filter { it.isNotBlank() }.joinToString(", "), 40f, 810f, 300, 11f, false, 0xFFDDE8E2.toInt(), 1); if (me.phone.isNotBlank()) { put("WhatsApp", 370f, 787f, 185, 11f, false, 0xFFDDE8E2.toInt(), 1); put(me.phone, 370f, 802f, 185, 17f, true, 0xFFFFFFFF.toInt(), 1) }
            d.finishPage(pg) }
        val o = java.io.File(java.io.File(c.cacheDir, "share").apply { mkdirs() }, Scan.clean(if (l.size == 1) "${l[0].s("code")} ${Items.title(l[0])}" else "Properties ${fmt(LocalDate.now(), "d MMM yyyy")}") + ".pdf"); o.outputStream().use { d.writeTo(it) }; d.close(); o }.onFailure { android.util.Log.w("Estate", it) }.getOrNull()
}
/** Makes the brochure away from the screen and hands it to another app. */
@Composable fun rememberBrochure(): (List<Item>) -> Unit { val c = LocalContext.current; val sc = rememberCoroutineScope(); return { l -> sc.launch { Store.toast = Store.Toast("Making the brochure"); val f = withContext(Dispatchers.IO) { Estate.brochure(c, l.take(30), Store.db.contact, Store.db.name) }; if (f == null) Store.toast = Store.Toast("The brochure could not be made") else runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Send the brochure")) } } } }

/** The numbers of the work on one dark panel. */
@Composable fun EstatePanel(m: Extra, go: (String) -> Unit) { val ds = m.items.filter { it.kind == "deal" }; val live = ds.filter { it.s("stage") !in listOf("Done", "Lost") }; val now = LocalDate.now(); val got = ds.filter { it.s("stage") == "Done" && dayOf(it.at).year == now.year }.sumOf { it.n("got").takeIf { x -> x > 0 } ?: Property.commission(it) }; val open = live.sumOf(Property::commission)
    Column(Modifier.padding(horizontal = 12.dp, vertical = 5.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF17181B)).padding(horizontal = 8.dp, vertical = 16.dp)) {
        Column(Modifier.fillMaxWidth().clickable { go("Deals") }.padding(horizontal = 10.dp)) { Txt(if (got > 0 || open == 0.0) "Commission this year" else "Commission in open deals", 15.sp, c = Color.White.copy(alpha = .75f)); Digits(House.short(if (got > 0 || open == 0.0) got else open), 30.sp, Gold); if (got > 0 && open > 0) Txt("${House.short(open)} more in open deals", 15.sp, c = Color.White.copy(alpha = .75f), m = Modifier.padding(top = 3.dp)) }
        Row(Modifier.padding(top = 14.dp)) { listOf("Properties" to Estate.listings(m.items).size, "Clients" to Estate.clients(m.items).size, "Deals" to live.size).forEach { (n, k) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { go(n) }.padding(horizontal = 10.dp, vertical = 6.dp)) { Txt("$k", 22.sp, FontWeight.SemiBold, Color.White); Txt(n, 14.sp, c = Color.White.copy(alpha = .75f)) } } } } }
/** What is due today, and the best pairs of client and property. */
fun androidx.compose.foundation.lazy.LazyListScope.estateToday(m: Extra, nav: Nav, send: (Estate.Match) -> Unit, open: (Item) -> Unit) { val t = Estate.today(m.items, LocalDate.now()); val l = Estate.matches(m.items)
    if (t.isNotEmpty()) item("today") { Card { Txt("To do now", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); t.take(6).forEach { x -> Line2(x.title, x.sub, icon = if (x.item.kind == "deal") "handshake" else "user", hot = x.late) { open(x.item) } } } }
    if (l.isNotEmpty()) item("match") { Card { Txt("Best matches to send", 17.sp, FontWeight.SemiBold, m = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)); l.take(5).forEach { x -> Line2("${x.client.s("name")}: ${Items.title(x.listing)}", listOf("${x.fit}%", x.why).filter { it.isNotEmpty() }.joinToString(", "), icon = "badge-check", right = { IcoBtn("send", "Send to ${x.client.s("name")}", pal.ac) { send(x) } }) { nav.go("client", x.client.id) } } } } }
/** What a client was shown, and what they said. */
@Composable fun Shown(c: Item, nav: Nav) { val by = Items.of("listing").associateBy { it.s("code") }; val l = (c.l("liked").map { it to "Likes it" } + c.l("passed").map { it to "Does not like it" } + c.l("sent").filter { it !in c.l("liked") && it !in c.l("passed") }.map { it to "Sent, no answer yet" }).filter { it.first in by }; if (l.isNotEmpty()) Card { Txt("Already shown", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)); l.forEach { (k, s) -> Line2("$k  ${Items.title(by.getValue(k))}", s, icon = "building-2") { nav.go("listing", by.getValue(k).id) } } } }
