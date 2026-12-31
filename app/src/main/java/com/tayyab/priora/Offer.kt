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


/** Pictures that belong to a property, and what a client answers to them. No website is needed: the links open WhatsApp with words ready to send. */
object Offer {
    val fields = listOf("Area", "Size", "Budget", "Bedrooms", "Buy or rent", "By when")
    fun code(i: Item) = i.s("code")
    /** Gives each property its number, once and for good. */
    fun number(items: List<Item>): List<Item> { if (items.none { it.kind == "listing" && it.s("code").isEmpty() }) return items; var n = items.filter { it.kind == "listing" }.maxOfOrNull { it.s("code").removePrefix("P-").toIntOrNull() ?: 0 } ?: 0; val order = items.filter { it.kind == "listing" && it.s("code").isEmpty() }.sortedBy { it.at }.associate { n++; it.id to "P-$n" }; return items.map { i -> order[i.id]?.let { i.put("code", it) } ?: i } }
    fun where(i: Item) = listOfNotNull(i.s("no").ifEmpty { null }, i.s("floor").ifEmpty { null }?.let { if (it.contains("floor", true) || it.toIntOrNull() == null) it else "floor $it" }, i.s("bld").ifEmpty { null }, i.s("block").ifEmpty { null }, i.s("soc").ifEmpty { null }).joinToString(", ")
    private fun link(phone: String, text: String) = "https://wa.me/${Items.digits(phone)}?text=" + java.net.URLEncoder.encode(text, "UTF-8").replace("+", "%20")
    /** For the client: nothing about the owner. The exact flat number stays with the user. */
    fun message(i: Item, me: String) = Property.card(i).let { val t = "*${Items.title(i)}*"; "$t (${code(i)})" + it.removePrefix(t) } + (if (i.s("bld").isEmpty()) "" else "\nBuilding: ${i.s("bld")}") + (if (i.s("floor").isEmpty()) "" else "\nFloor: ${i.s("floor")}") + if (Items.digits(me).length < 9) "" else "\n\n✅ Pasand hai? Yahan tap karen:\n${link(me, "${code(i)} pasand hai. Kab dekh sakte hain?")}\n\n❌ Nahi? Batayen aap ko kya chahiye:\n${link(me, "${code(i)} pasand nahi. Mujhe yeh chahiye:\n" + fields.joinToString("\n") { "$it: " })}"

    class Reply(val codes: List<String>, val liked: Boolean?, val v: Map<String, String>) { val any get() = codes.isNotEmpty() || v.isNotEmpty() }
    fun money(s: String): Double? { val m = Regex("(\\d[\\d,]*(?:\\.\\d+)?)\\s*(crore|cr|lakh|lac|k|hazar|thousand|million)?", RegexOption.IGNORE_CASE).findAll(s).lastOrNull() ?: return null; val n = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null; return n * when (m.groupValues[2].lowercase()) { "crore", "cr" -> 1e7; "lakh", "lac" -> 1e5; "million" -> 1e6; "k", "hazar", "thousand" -> 1e3; else -> if (n < 100 && s.contains("cro", true)) 1e7 else 1.0 } }
    fun sizes(s: String): List<String> { val t = s.lowercase(); val n = Regex("\\d+").findAll(t).map { it.value }.toList(); return Marlas.filter { m -> val (a, u) = m.split(" "); if (u == "kanal") "kanal" in t && ("1" in n || n.isEmpty()) else a in n && !(a == "1") } }
    /** What the answer of a client says. */
    fun read(s: String): Reply { val codes = Regex("\\bP-?\\s?(\\d+)\\b", RegexOption.IGNORE_CASE).findAll(s).map { "P-" + it.groupValues[1] }.distinct().toList(); val t = s.lowercase(); val no = Regex("pasand\\s*(nahi|nahin|ni|nhi)|nahi pasand|not interested|didn.t like").containsMatchIn(t); val yes = Regex("pasand|interested|like").containsMatchIn(t)
        val v = LinkedHashMap<String, String>(); s.lines().forEach { l -> fields.forEach { f -> if (l.trim().startsWith("$f:", true)) l.substringAfter(':').trim().ifEmpty { null }?.let { v[f] = it } } }; return Reply(codes, if (no) false else if (yes) true else null, v) }
    /** The client with everything the answer says. */
    fun take(c: Item, r: Reply): Item { var x = c; val v = r.v; v["Area"]?.let { x = x.put("areas", it.replace(" ya ", ", ").replace("/", ", ")) }; v["Size"]?.let { val s = sizes(it); if (s.isNotEmpty()) x = x.put("sizes", s.joinToString("|")) }; v["Budget"]?.let { b -> money(b)?.takeIf { it > 0 }?.let { x = x.put("max", it.toLong().toString()) } }; v["Buy or rent"]?.let { x = x.put("want", if (Regex("rent|kiraya|kiraye", RegexOption.IGNORE_CASE).containsMatchIn(it)) "Rent" else "Buy") }
        val more = listOfNotNull(v["Bedrooms"]?.let { "Bedrooms: $it" }, v["By when"]?.let { "By when: $it" }, v["Size"]?.takeIf { sizes(it).isEmpty() }?.let { "Size: $it" }); if (more.isNotEmpty()) x = x.put("note", (x.s("note").lines().filter { l -> l.isNotBlank() && more.none { m -> l.substringBefore(':') == m.substringBefore(':') } } + more).joinToString("\n"))
        if (r.liked != null) r.codes.forEach { k -> x = x.put("liked", (x.l("liked") - k + if (r.liked) listOf(k) else emptyList()).joinToString("|")).put("passed", (x.l("passed") - k + if (r.liked) emptyList() else listOf(k)).joinToString("|")) }; if (r.liked == true) x = x.put("stage", "Hot"); return x }
}

/** Pictures from the gallery, or shared from any app: which property are they of? */
@Composable fun WhosePhotos(uris: List<Uri>, close: () -> Unit, go: (String) -> Unit) { val c = LocalContext.current; val sc = rememberCoroutineScope(); var edit by remember { mutableStateOf<Item?>(null) }; var busy by remember { mutableStateOf(false) }; var q by remember { mutableStateOf("") }
    edit?.let { e -> EditItem(e, close) { go(it.id) }; return }
    fun with(use: (List<String>) -> Unit) { if (busy) return; busy = true; sc.launch { val got = withContext(Dispatchers.IO) { uris.take(30).mapNotNull { Att.take(c, it) } }; busy = false; if (got.isEmpty()) { Store.toast = Store.Toast("The pictures could not be read. Choose them inside Property instead"); close() } else use(got) } }
    val l = Items.of("listing").filter { q.isBlank() || q.trim().lowercase().split(" ").all { w -> w in (it.v.values.joinToString(" ")).lowercase() } }.sortedByDescending { it.at }
    Sheet("Of which property?", close) { Txt(if (busy) "Adding the pictures" else "${plural(uris.size, "picture")}. They stay with the property, so you find them by its place and not in the gallery.", 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp), lh = 21.sp)
        Option("A new property", false, "plus") { with { edit = Items.new("listing", "for" to "Sale", "type" to "Flat", "state" to "Available").copy(files = it) } }
        if (Items.of("listing").size > 6) Field(q, { q = it }, "Code, building or society", Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        l.take(40).forEach { i -> Option(listOf(i.s("code"), Items.title(i)).filter { it.isNotEmpty() }.joinToString("  "), false, "building-2", sub = Offer.where(i).ifEmpty { null }) { with { p -> Items.change(i.id) { it.copy(files = it.files + p) }; close(); Store.toast = Store.Toast(if (p.size < uris.size) "${p.size} of ${uris.size} pictures added" else "${plural(p.size, "picture")} added"); go(i.id) } } }; Spacer(Modifier.height(16.dp)) } }
@Composable fun rememberPhotos(on: (List<Uri>) -> Unit): () -> Unit { val go by rememberUpdatedState(on); val l = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { if (it.isNotEmpty()) go(it) }; return { runCatching { l.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.onFailure { Store.toast = Store.Toast("No gallery was found") } } }

/** The answer of a client becomes their wishes, and the fitting properties come up. */
@Composable fun ReadReply(first: String, close: () -> Unit, go: (String) -> Unit) { var t by remember { mutableStateOf(first) }; val r = remember(t) { Offer.read(t) }; var name by remember { mutableStateOf("") }; var phone by remember { mutableStateOf("") }; val cl = Items.of("client").sortedByDescending { it.at }; val side = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)
    fun done(c: Item) { val n = Offer.take(c, r); Items.save(n); close(); go(n.id) }
    Sheet("Answer of a client", close) { Field(t, { t = it }, "Copy the answer in WhatsApp and paste it here", side.heightIn(min = 80.dp, max = 200.dp), one = false)
        if (t.isNotBlank()) Txt(if (!r.any) "No property code and no wishes found. Write it like: P-12 pasand hai" else listOfNotNull(r.codes.joinToString(", ").ifEmpty { null }?.let { it + when (r.liked) { true -> ": likes it"; false -> ": does not like it"; null -> "" } }, r.v.entries.joinToString(", ") { "${it.key}: ${it.value}" }.ifEmpty { null }).joinToString("\n"), 15.sp, FontWeight.Medium, if (r.any) pal.ac else pal.mut, side, lh = 21.sp)
        if (r.any) { Txt("Who wrote it?", 15.sp, c = pal.mut, m = side); cl.take(12).forEach { c -> Option(c.s("name"), false, "user", sub = c.s("phone").ifEmpty { null }) { done(c) } }; Txt("Or someone new", 15.sp, c = pal.mut, m = side); Field(name, { name = it }, "Name", side); Field(phone, { phone = it }, "WhatsApp number", side, opt = KeyboardOptions(keyboardType = KeyboardType.Phone)); Btn("Add this client", Modifier.fillMaxWidth().padding(20.dp), name.isNotBlank()) { done(Item(Store.id(), "client", mapOf("name" to name.trim(), "phone" to phone.trim(), "want" to "Buy", "stage" to "New").filterValues { it.isNotEmpty() }, at = System.currentTimeMillis())) } } else Spacer(Modifier.height(20.dp)) } }

/** Sends the pictures and the words with the two links. The own number is asked once. */
@Composable fun SendOffer(i: Item, close: () -> Unit) { val c = LocalContext.current; val me = Store.db.contact.phone; var ask by remember { mutableStateOf(Items.digits(me).length < 9) }; val cl = Items.of("client").filter { it.s("phone").isNotEmpty() && it.s("stage") !in listOf("Closed", "Lost") }.sortedByDescending { Property.fit(it, i).first }
    if (ask) { AskName("Your WhatsApp number", "Clients answer to this number, such as 0300 1234567", { ask = false }, me) { s -> if (Items.digits(s).length >= 9) Store.edit { it.copy(contact = it.contact.copy(phone = s.trim())) } }; return }
    val pdf = rememberBrochure(); val msg = Offer.message(i, me); val n = i.files.count(Att::isPicture)
    Sheet("Send ${i.s("code")}", close) { Option("Pictures and details", false, "images", sub = if (n == 0) "No pictures yet" else "${plural(minOf(n, 6), "picture")}. If WhatsApp leaves the words out, paste them: they are copied") { close(); sendCard(c, msg, i.files) }
        Option("Brochure as PDF", false, "file-text", sub = "Pictures, facts and your number on one page") { pdf(listOf(i)) }
        Option("Only the words with both links", false, "send", sub = "Like it, or tell what you need") { close(); sendCard(c, msg, emptyList()) }
        if (cl.isNotEmpty()) Txt("Straight to a client, words only", 14.sp, c = pal.mut, m = Modifier.padding(start = 20.dp, top = 10.dp)); cl.take(8).forEach { x -> val f = Property.fit(x, i).first; Option(x.s("name"), false, "user", sub = if (f > 0) "$f% fits" else null) { close(); whatsapp(c, x.s("phone"), msg); Estate.sent(x.id, i) } }
        Txt("The owner, his number and the flat number are never in the message.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 12.dp), lh = 19.sp) } }
