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
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri as Link
import androidx.activity.result.IntentSenderRequest
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Paper into a clean PDF, with the scanner of Google Play services. */
object Scan {
    private const val W = 595; private const val H = 842
    /** Where a picture of [w] by [h] stands when [n] of [of] share a page. */
    fun spot(w: Int, h: Int, n: Int, of: Int): IntArray { val m = 24; val room = (H - m * (of + 1)) / of; val k = minOf((W - 2f * m) / w, room.toFloat() / h); val a = (w * k).toInt().coerceAtLeast(1); val b = (h * k).toInt().coerceAtLeast(1); val x = (W - a) / 2; val y = m + n * (room + m) + (room - b) / 2; return intArrayOf(x, y, x + a, y + b) }
    private fun small(s: String): Bitmap? { val f = Att.file(s).path; val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f, o); o.inJustDecodeBounds = false; o.inSampleSize = maxOf(1, maxOf(o.outWidth, o.outHeight) / 1700); o.inPreferredConfig = Bitmap.Config.RGB_565; return BitmapFactory.decodeFile(f, o) }
    /** A4 pages from pictures, [each] on a page. The stored name, or null. */
    fun pdf(l: List<String>, name: String, each: Int = 1): String? { val s = Att.fresh("pdf"); val f = Att.file(s); return runCatching { val d = PdfDocument(); val p = Paint(Paint.FILTER_BITMAP_FLAG)
        l.chunked(each).forEachIndexed { n, g -> val pg = d.startPage(PdfDocument.PageInfo.Builder(W, H, n + 1).create()); g.forEachIndexed { k, x -> small(x)?.let { b -> val r = spot(b.width, b.height, k, each); pg.canvas.drawBitmap(b, null, Rect(r[0], r[1], r[2], r[3]), p); b.recycle() } }; d.finishPage(pg) }
        f.outputStream().use { d.writeTo(it) }; d.close(); s + "|" + clean(name) + ".pdf" }.onFailure { android.util.Log.w("Scan", it); f.delete() }.getOrNull() }
    fun clean(s: String) = s.filter { it.isLetterOrDigit() || it in " -_" }.trim().take(50).ifEmpty { "Scan" }
    /** The printed words in the pictures. Only Latin letters are read. */
    suspend fun read(c: Context, l: List<String>): String { val r = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS); val o = StringBuilder(); for (s in l.take(20)) { val t = suspendCancellableCoroutine<String> { k -> runCatching { r.process(InputImage.fromFilePath(c, Link.fromFile(Att.file(s)))).addOnSuccessListener { k.resume(it.text) }.addOnFailureListener { k.resume("") } }.onFailure { k.resume("") } }; if (t.isNotBlank()) o.append(t.trim()).append("\n\n") }; r.close(); return o.toString().trim() }
    fun send(c: Context, s: String) { runCatching { val f = Att.file(s); val d = java.io.File(c.cacheDir, "share").apply { mkdirs() }; val o = java.io.File(d, Att.name(s)); f.copyTo(o, true); c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(if (o.extension == "pdf") "application/pdf" else "image/*").putExtra(Intent.EXTRA_STREAM, Att.uri(c, o)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Send")) }.onFailure { android.util.Log.w("Scan", it); Store.toast = Store.Toast("It could not be sent") } }
}

/** Opens the scanner and gives back the stored pictures of the pages. */
@Composable fun rememberScan(on: (List<String>) -> Unit): () -> Unit { val c = LocalContext.current; val sc = rememberCoroutineScope(); val go by rememberUpdatedState(on)
    val l = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r -> val p = if (r.resultCode == Activity.RESULT_OK) GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pages.orEmpty() else emptyList()
        if (p.isNotEmpty()) sc.launch { val got = withContext(Dispatchers.IO) { p.mapIndexedNotNull { n, x -> Att.take(c, x.imageUri)?.let { it.substringBefore('|') + "|Page ${n + 1}.jpg" } } }; if (got.size < p.size) Store.toast = Store.Toast("A page could not be saved"); if (got.isNotEmpty()) go(got) } }
    return { val a = generateSequence(c) { (it as? android.content.ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull(); val no = { Store.toast = Store.Toast("The scanner of Google did not open. Update Google Play services, or use Camera") }
        if (a == null) no() else runCatching { GmsDocumentScanning.getClient(GmsDocumentScannerOptions.Builder().setGalleryImportAllowed(true).setPageLimit(30).setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG).setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL).build()).getStartScanIntent(a).addOnSuccessListener { s -> runCatching { l.launch(IntentSenderRequest.Builder(s).build()) }.onFailure { no() } }.addOnFailureListener { android.util.Log.w("Scan", it); no() } }.onFailure { android.util.Log.w("Scan", it); no() }; Unit } }

@Composable fun ScanPage(nav: Nav, pad: PaddingValues) { val c = LocalContext.current; val sc = rememberCoroutineScope(); val l = Items.of("scan").sortedByDescending { it.at }; var see by remember { mutableStateOf<String?>(null) }; var busy by remember { mutableStateOf(false) }; var name by remember { mutableStateOf<String?>(null) }; var text by remember { mutableStateOf<String?>(null) }
    val scan = rememberScan { pages -> busy = true; sc.launch { val t = "Scan ${fmt(LocalDate.now(), "d MMM")} ${fmtTime()}"; val id = Store.id(); Items.save(Item(id, "scan", mapOf("title" to t), pages, at = System.currentTimeMillis())); busy = false; see = id; val w = runCatching { Scan.read(c, pages) }.getOrDefault(""); if (w.isNotEmpty() && Items.find(id) != null) Items.change(id) { it.put("text", w.take(20000)) } } }
    name?.let { id -> Items.find(id)?.let { i -> AskName("Name of the scan", "Such as Bill of the fridge", { name = null }, i.s("title")) { n -> if (n.isNotBlank()) Items.change(id) { it.put("title", n.trim()) } } } }
    text?.let { id -> Items.find(id)?.let { i -> Sheet("Words on the paper", { text = null }) { androidx.compose.foundation.text.selection.SelectionContainer { Txt(i.s("text"), 16.sp, m = Modifier.padding(horizontal = 20.dp), lh = 24.sp) }; Btn("Copy all", Modifier.fillMaxWidth().padding(20.dp)) { copyText(c, i.s("text")); text = null } } } }
    /** Makes the PDF when it is needed, so that a new name counts. */
    fun out(i: Item, each: Int, use: (String) -> Unit) { busy = true; sc.launch { val p = withContext(Dispatchers.IO) { Scan.pdf(i.files, i.s("title"), each) }; busy = false; if (p == null) Store.toast = Store.Toast("The PDF could not be made") else use(p) } }
    Items.find(see.orEmpty())?.let { i -> Sheet(i.s("title"), { see = null }) { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp)) { i.files.forEachIndexed { n, s -> key(s) { val b = rememberPic(s); Box(Modifier.size(104.dp, 140.dp).clip(RoundedCornerShape(12.dp)).background(pal.soft).clickable { Att.open(c, s) }, Alignment.Center) { b?.let { Image(it, "Page ${n + 1}", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } } } } }
        Option("Send as PDF", false, "send", sub = plural(i.files.size, "page")) { out(i, 1) { Scan.send(c, it) } }
        if (i.files.size > 1) Option("PDF with two on one page", false, "layers", sub = "Such as both sides of a CNIC") { out(i, 2) { Scan.send(c, it) } }
        Option("Open the PDF", false, "file-text") { out(i, 1) { Att.open(c, it) } }
        Option("Words on the paper", false, "book-open", sub = if (i.s("text").isEmpty()) "None found. English print is read best, Urdu is not read" else i.s("text").replace('\n', ' ').take(60)) { if (i.s("text").isNotEmpty()) { see = null; text = i.id } }
        Option("Change the name", false, "pencil") { see = null; name = i.id }
        Option("Move to Documents", false, "lock", sub = "Behind your PIN") { see = null; Items.save(Item(Store.id(), "doc", mapOf("name" to i.s("title")), i.files, at = System.currentTimeMillis())); more { m -> m.copy(items = m.items.filter { it.id != i.id }) }; Store.toast = Store.Toast("It is in Documents now") }
        Option("Delete", false, "trash-2", tint = Prio[0]) { see = null; Items.delete(i) }; Spacer(Modifier.height(16.dp)) } }
    Shell("Scan", if (busy) "One moment" else if (l.isEmpty()) "Paper into a clean PDF" else plural(l.size, "scan"), nav, pad, { IcoBtn("camera", "New scan", pal.onWall) { scan() } }) {
        if (l.isEmpty()) first("Hold the camera over the paper", "The edges are found by themselves, shadows go. Several pages become one PDF without any watermark. The first time Google loads its scanner, that needs internet.", "Scan now") { scan() }
        else item("new") { Card { Line2("New scan", "Bill, letter, CNIC, notes", icon = "camera") { scan() } } }
        item("sign") { Card { Line2("Sign a PDF", "Your signature, with the finger", icon = "pencil") { nav.go("sign") } } }
        items(l, { it.id }) { i -> Card(Modifier.animateItem()) { Line2(i.s("title"), "${fmt(dayOf(i.at), "d MMM yyyy")}, ${plural(i.files.size, "page")}", i.files.take(1), "file-text", right = { IcoBtn("send", "Send ${i.s("title")}", pal.mut) { out(i, 1) { Scan.send(c, it) } } }) { see = i.id } } } } }
fun copyText(c: Context, s: String) { c.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Text", s)); Store.toast = Store.Toast("Copied") }
private fun fmtTime() = clockText(LocalTime.now())
@Composable private fun rememberPic(s: String): ImageBitmap? { var b by remember(s) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(s) { b = withContext(Dispatchers.IO) { Att.picture(s, 300) } }; return b }
