package com.tayyab.priora

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val StageBg = Color(0xFF111214); private val Stage = Color(0xFF232427); private val Live = Color(0xFFE5352B)
/** Asks that nearly every interview has, with what the answer should hold. */
val Asks = listOf("Tell me about yourself" to "Who you are now, what brought you here, and why this job.", "Why do you want this job?" to "One thing about the company, one about the work, one about you.", "What are your strengths?" to "Two strengths, each with a real example.", "What is a weakness you work on?" to "A true one, and what you do about it.", "Tell me about a problem you solved" to "The situation, your task, what you did, the result in numbers.", "Tell me about a time you led a team" to "How many people, what was hard, how it ended.",
    "How do you handle pressure and deadlines?" to "One busy week, and how you chose what came first.", "Tell me about a mistake you made" to "What happened, how you put it right, what changed after.", "Why did you leave your last job?" to "Short, true and without blame. Then look ahead.", "What did you achieve in your last job?" to "Two results with numbers: sales, savings, time.", "Which tools and systems do you use?" to "Name them, and say what you made with each.", "Where do you see yourself in five years?" to "A direction that fits this company.", "What salary do you expect?" to "A range you have checked, and room to talk.", "Do you have questions for us?" to "Two questions about the work and the first three months.")

object Studio { fun find(id: String) = Store.db.recs.firstOrNull { it.id == id }
    fun change(id: String, f: (Rec) -> Rec) = Store.edit { d -> d.copy(recs = d.recs.map { if (it.id == id) f(it) else it }) }
    fun new(title: String, ask: Boolean = false): String { val n = Rec(Store.id(), title, at = System.currentTimeMillis(), ask = ask); Store.edit { it.copy(recs = it.recs + n) }; return n.id }
    fun fresh(): String { val n = Store.db.recs.count { !it.ask }; return new(if (n == 0) "Introduction" else "Recording ${n + 1}") }
    /** The new recording takes the place of the old one, which Undo brings back. */
    fun save(id: String, file: String, kind: String, secs: Int) { val old = find(id) ?: return; change(id) { it.copy(file = file, kind = kind, secs = maxOf(1, secs), at = System.currentTimeMillis(), link = "") }; Store.toast = if (old.file.isEmpty()) Store.Toast("Recording saved") else Store.Toast("The new recording is saved") { change(id) { old } } }
    fun long(s: Int) = if (s < 60) "$s sec" else "${s / 60} min" + if (s % 60 > 0) " ${s % 60} sec" else ""
    fun mime(r: Rec) = if (r.kind == "audio") "audio/mp4" else "video/mp4"
    fun send(c: Context, r: Rec, drive: Boolean) { val i = Intent(Intent.ACTION_SEND).setType(mime(r)).putExtra(Intent.EXTRA_STREAM, named(c, r)).putExtra(Intent.EXTRA_SUBJECT, r.title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (drive) runCatching { c.startActivity(Intent(i).setPackage("com.google.android.apps.docs")) }.onFailure { c.startActivity(Intent.createChooser(i, "Send")) } else c.startActivity(Intent.createChooser(i, "Send")) }
    /** A copy with a name people can read. */
    private fun named(c: Context, r: Rec): android.net.Uri { val d = File(c.cacheDir, "share").apply { mkdirs() }; val f = File(d, safe(r) + if (r.kind == "audio") ".m4a" else ".mp4"); Att.file(r.file).copyTo(f, true); return Att.uri(c, f) }
    fun safe(r: Rec) = listOf(Store.db.contact.name.ifBlank { Store.db.name }, r.title).filter { it.isNotBlank() }.joinToString(" ").filter { it.isLetterOrDigit() || it == ' ' }.trim().take(60).replace(' ', '_').ifEmpty { "Recording" }
}

@Composable fun StudioPage(nav: Nav, pad: PaddingValues) { val db = Store.db; val l = db.recs.filter { !it.ask }.sortedByDescending { it.at }; val done = db.recs.count { it.ask && it.file.isNotEmpty() }
    Column(Modifier.fillMaxSize()) { Hero("Studio", "Record it, send it, put it in a PDF", pad.calculateTopPadding(), { nav.back() })
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) {
            if (ScreenService.on.isNotEmpty()) item("live") { Card { Row(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Box(Modifier.size(12.dp).background(Live, CircleShape)); Txt("Recording the screen", 16.sp, FontWeight.SemiBold, m = Modifier.weight(1f)); val c = LocalContext.current; Lnk("Stop", c = Live) { ScreenService.stop(c) } } } }
            item("new") { Row(Modifier.padding(horizontal = 12.dp, vertical = 5.dp), Arrangement.spacedBy(8.dp)) { listOf(Triple("audio", "Audio", "mic"), Triple("video", "Video", "video"), Triple("screen", "Screen", "smartphone")).forEach { (k, n, i) -> Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(pal.card).clickable { nav.go("take", "$k:${Studio.fresh()}") }.padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(54.dp).background(pal.ac, CircleShape), Alignment.Center) { Ico(i, 25.dp, pal.onAc) }; Txt(n, 16.sp, FontWeight.SemiBold, m = Modifier.padding(top = 9.dp)) } } } }
            item("ask") { Card { Row(Modifier.fillMaxWidth().clickable { nav.go("interview") }.padding(horizontal = 18.dp, vertical = 10.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { Ico("user", 24.dp, pal.ac); Column(Modifier.weight(1f)) { Txt("Interview practice", 17.sp, FontWeight.SemiBold); Txt(if (done == 0) "${Asks.size} common questions. Answer aloud, then listen." else "$done of ${Asks.size} answered", 14.sp, c = pal.mut) }; Ico("chevron-right", 18.dp, pal.mut) } } }
            if (l.isEmpty()) item("none") { Card { Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) { Txt("An introduction people can hear", 17.sp, FontWeight.SemiBold); Txt("Write a few lines, record them, and get a one-page PDF with a play button and a QR code to send with your CV.", 15.sp, c = pal.mut, m = Modifier.padding(top = 4.dp)) } } } else item("h") { Head("Recordings", l.size) }
            items(l, { it.id }) { r -> Card(Modifier.animateItem()) { RecRow(r, "") { nav.go("rec", r.id) } } } } } }
@Composable private fun RecRow(r: Rec?, name: String, sub: String = "", go: () -> Unit) = Row(Modifier.fillMaxWidth().clickable(onClick = go).padding(horizontal = 16.dp, vertical = 9.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) { val has = r != null && r.file.isNotEmpty(); Box(Modifier.size(44.dp).background(if (has) pal.ac else pal.soft, CircleShape), Alignment.Center) { Ico(when (r?.kind) { "video" -> "video"; "screen" -> "smartphone"; else -> "mic" }, 20.dp, if (has) pal.onAc else pal.mut) }
    Column(Modifier.weight(1f)) { Txt(name.ifEmpty { r?.title ?: "" }, 16.sp, FontWeight.Medium, max = 2); Txt(if (has) listOfNotNull(Studio.long(r!!.secs), dayName(dayOf(r.at)), if (r.link.isEmpty()) null else "Link ready").joinToString(", ") else sub.ifEmpty { "Not recorded yet" }, 14.sp, c = pal.mut, max = 2) }; Ico("chevron-right", 18.dp, pal.mut) }

@Composable fun InterviewPage(nav: Nav, pad: PaddingValues) { val by = Store.db.recs.filter { it.ask }.associateBy { it.title }; var own by remember { mutableStateOf(false) }; if (own) AskName("Your own question", "Question", { own = false }) { x -> if (x.isNotBlank()) nav.go("rec", Studio.new(x.trim(), true)) }; val more = by.keys - Asks.map { it.first }.toSet()
    Column(Modifier.fillMaxSize()) { Hero("Interview practice", "Aim for one to two minutes an answer", pad.calculateTopPadding(), { nav.back() }) { IcoBtn("plus", "Add a question", pal.onWall) { own = true } }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = pad.calculateBottomPadding())) { items(Asks + more.map { it to "" }, { it.first }) { (q, h) -> Card { RecRow(by[q], q, h) { nav.go("rec", by[q]?.id ?: Studio.new(q, true)) } } } } } }

// ---- one recording ----
/** Plays a file. A video needs [view], sound doesn't. */
private class Play(val go: (Boolean) -> Unit, val seek: (Int) -> Unit, val at: () -> Int, val len: () -> Int, val on: () -> Boolean)
@Composable private fun Player(r: Rec) { var p by remember(r.file) { mutableStateOf<Play?>(null) }; var at by remember(r.file) { mutableIntStateOf(0) }; var on by remember(r.file) { mutableStateOf(false) }; var drag by remember { mutableStateOf<Float?>(null) }; val len = maxOf(1, p?.len?.invoke()?.takeIf { it > 0 } ?: (r.secs * 1000))
    LaunchedEffect(p) { while (true) { p?.let { at = it.at(); on = it.on() }; delay(120) } }
    if (r.kind == "audio") DisposableEffect(r.file) { val m = MediaPlayer(); runCatching { m.setDataSource(Att.file(r.file).path); m.prepare(); p = Play({ if (it) m.start() else m.pause() }, { m.seekTo(it) }, { runCatching { m.currentPosition }.getOrDefault(0) }, { runCatching { m.duration }.getOrDefault(0) }, { runCatching { m.isPlaying }.getOrDefault(false) }) }; onDispose { p = null; m.release() } }
    else key(r.file) { AndroidView({ x -> VideoView(x).apply { setVideoPath(Att.file(r.file).path); setOnErrorListener { _, _, _ -> Store.toast = Store.Toast("This video could not be played"); true }; setOnPreparedListener { seekTo(1) }; val v = this; p = Play({ if (it) v.start() else v.pause() }, { v.seekTo(it) }, { v.currentPosition }, { v.duration }, { v.isPlaying }) } }, Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(320.dp).clip(RoundedCornerShape(16.dp)).background(StageBg), onRelease = { it.stopPlayback() }) }
    Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.soft).padding(10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) { Box(Modifier.size(54.dp).clip(CircleShape).background(pal.ac).clickable { p?.go?.invoke(!on) }, Alignment.Center) { Ico(if (on) "pause" else "play", 24.dp, pal.onAc, label = if (on) "Pause" else "Play") }
        Slider((drag ?: at.toFloat()).coerceIn(0f, len.toFloat()), { drag = it }, Modifier.weight(1f).semantics { contentDescription = "Place in the recording" }, valueRange = 0f..len.toFloat(), onValueChangeFinished = { drag?.let { p?.seek?.invoke(it.toInt()); at = it.toInt() }; drag = null }, colors = SliderDefaults.colors(thumbColor = pal.ac, activeTrackColor = pal.ac, inactiveTrackColor = pal.line)); Digits(span(((drag?.toInt() ?: at) / 1000) * 1000L), 14.sp, pal.mut, Modifier.padding(end = 8.dp)) } }

@Composable fun RecPage(id: String, nav: Nav, pad: PaddingValues) { val r = Studio.find(id); if (r == null) { LaunchedEffect(id) { nav.back() }; return }
    val c = LocalContext.current; val sc = rememberCoroutineScope(); var title by remember(id) { mutableStateOf(r.title) }; var script by remember(id) { mutableStateOf(r.script) }; var pick by remember { mutableStateOf("") }; val has = r.file.isNotEmpty(); val hint = Asks.firstOrNull { it.first == r.title }?.second
    fun put() { val x = Studio.find(id) ?: return; if (x.script != script.trimEnd() || title.isNotBlank() && x.title != title.trim()) Studio.change(id) { it.copy(title = title.trim().ifEmpty { it.title }, script = script.trimEnd()) } }
    LaunchedEffect(title, script) { delay(600); put() }; DisposableEffect(id) { onDispose { put(); if (nav.stack.none { it.name == "take" || it.id == id }) Studio.find(id)?.let { x -> if (x.file.isEmpty() && x.script.isBlank() && ScreenService.on != id) Store.edit { d -> d.copy(recs = d.recs.filter { it.id != id }) } } } }
    fun pdf() { put(); val x = Studio.find(id)!!; sc.launch { runCatching { withContext(Dispatchers.IO) { recPdf(c, x, Store.db.contact) } }.onSuccess { f -> c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, Att.uri(c, f)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Send the PDF")) }.onFailure { Store.toast = Store.Toast("The PDF could not be made") } } }
    Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding()).imePadding()) { Top("", nav) { Menu("ellipsis", "Recording options", listOfNotNull(if (has) "Send the recording" to { Studio.send(c, r, false) } else null, "Your details for the PDF" to { pick = "me" }, "Delete" to { nav.back(); Store.edit { d -> d.copy(recs = d.recs.filter { it.id != id }) }; Store.toast = Store.Toast("Recording deleted") { Store.edit { d -> d.copy(recs = d.recs + r) } } })) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { Field(title, { title = it.replace("\n", "") }, "Title", Modifier.padding(horizontal = 20.dp), 24.sp, FontWeight.SemiBold, box = false, one = false); if (hint != null) Txt(hint, 15.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            if (has) { Spacer(Modifier.height(8.dp)); Player(r) }
            Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), Arrangement.spacedBy(8.dp)) { listOf(Triple("audio", "Audio", "mic"), Triple("video", "Video", "video"), Triple("screen", "Screen", "smartphone")).forEach { (k, n, _) -> Btn2(n, Modifier.weight(1f)) { put(); nav.go("take", "$k:$id") } } }; if (has) Txt("A new recording takes the place of this one.", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp))
            Head("Script"); Field(script, { script = it }, if (r.ask) "Write the main points of your answer" else "Hello, my name is", Modifier.padding(horizontal = 20.dp), 16.sp, one = false); val words = script.trim().split(Regex("\\s+")).count { it.isNotEmpty() }; Txt(if (words == 0) "It moves on the screen while you record." else "$words words, about ${Studio.long(maxOf(5, words * 60 / 130 / 5 * 5))} at a calm pace", 13.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            if (has) { Head("PDF with a play button"); Column(Modifier.padding(horizontal = 20.dp)) {
                if (r.link.isEmpty()) { listOf("Send the recording to your Google Drive.", "In Drive, open Share and choose Anyone with the link.", "Copy the link, come back, and paste it here.").forEachIndexed { i, s -> Row(Modifier.padding(vertical = 5.dp), Arrangement.spacedBy(12.dp)) { Digits("${i + 1}", 16.sp, pal.ac, say = "Step ${i + 1}"); Txt(s, 15.sp) } }; Btn2("Send to Google Drive", Modifier.fillMaxWidth().padding(top = 8.dp), "upload") { Studio.send(c, r, true) } }
                else Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(pal.soft).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) { Ico("circle-check", 20.dp, Color(0xFF22A565)); Txt(r.link, 14.sp, c = pal.mut, m = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp), max = 1); IcoBtn("x", "Remove the link", pal.mut) { Studio.change(id) { it.copy(link = "") } } }
                Btn(if (r.link.isEmpty()) "Paste the link" else "Make the PDF", Modifier.fillMaxWidth().padding(vertical = 10.dp)) { if (r.link.isEmpty()) { val t = (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString() ?: ""; val u = Regex("https?://\\S+").find(t)?.value; if (u == null) pick = "link" else Studio.change(id) { it.copy(link = u) } } else if (Store.db.contact.name.isBlank()) pick = "me" else pdf() } } }
            Spacer(Modifier.height(pad.calculateBottomPadding() + 20.dp)) } }
    when (pick) { "link" -> AskName("Link to the recording", "https://", { pick = "" }) { x -> Regex("https?://\\S+").find(x)?.let { u -> Studio.change(id) { it.copy(link = u.value) } } ?: run { Store.toast = Store.Toast("That is not a link") } }
        "me" -> Details({ pick = "" }) { if (r.link.isNotEmpty() && has) pdf() } } }
@Composable private fun Details(close: () -> Unit, then: () -> Unit) { val k = Store.db.contact; var n by remember { mutableStateOf(k.name.ifBlank { Store.db.name }) }; var p by remember { mutableStateOf(k.phone) }; var e by remember { mutableStateOf(k.email) }; var w by remember { mutableStateOf(k.web) }
    Sheet("Your details", close) { Txt("They stand at the top of the PDF. Leave out what you don't want to share.", 14.sp, c = pal.mut, m = Modifier.padding(horizontal = 20.dp)); val m = Modifier.padding(horizontal = 20.dp, vertical = 5.dp); Field(n, { n = it }, "Full name", m); Field(p, { p = it }, "Phone", m, opt = KeyboardOptions(keyboardType = KeyboardType.Phone)); Field(e, { e = it }, "Email", m, opt = KeyboardOptions(keyboardType = KeyboardType.Email)); Field(w, { w = it }, "LinkedIn or website", m, opt = KeyboardOptions(keyboardType = KeyboardType.Uri))
        Btn("Save", Modifier.fillMaxWidth().padding(20.dp), n.isNotBlank()) { Store.edit { it.copy(contact = Contact(n.trim(), p.trim(), e.trim(), w.trim())) }; close(); then() } } }

// ---- recording ----
@Composable fun TakePage(id: String, mode: String, nav: Nav, pad: PaddingValues) { val r = Studio.find(id); if (r == null) { LaunchedEffect(id) { nav.back() }; return }
    val c = LocalContext.current; val v = LocalView.current; val act = c as ComponentActivity; val db = Store.db; val need = if (mode == "video") arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO) else arrayOf(Manifest.permission.RECORD_AUDIO)
    fun has() = need.all { c.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    var may by remember { mutableStateOf(has()) }; val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { may = has(); if (!may) Store.toast = Store.Toast("Recording needs this permission. You can change it in the phone's settings") }
    var state by remember { mutableStateOf("") }; var ms by remember { mutableLongStateOf(0L) }; val level = remember { mutableStateListOf<Float>() }; var write by remember { mutableStateOf(false) }; var front by remember { mutableStateOf(true) }; val scroll = rememberScrollState()
    val sound = remember { arrayOfNulls<MediaRecorder>(1) }; val film = remember { arrayOfNulls<Recording>(1) }; var video by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }; val file = remember { arrayOf("") }
    fun over(ok: Boolean) { state = ""; val s = (ms / 1000).toInt(); if (ok) { Studio.save(id, "${file[0]}|${r.title}", mode, s); if (nav.here.name == "take") { nav.back(); if (nav.here.name != "rec") nav.go("rec", id) } } else { Att.file(file[0]).delete(); Store.toast = Store.Toast("Nothing was recorded. Try again") } }
    fun stop() { if (state.isEmpty()) return; if (mode == "audio") { val m = sound[0]; sound[0] = null; val ok = runCatching { m!!.stop() }.isSuccess; m?.release(); over(ok) } else { val f = film[0]; film[0] = null; f?.stop() } }
    @SuppressLint("MissingPermission") fun start() { ms = 0; level.clear(); if (mode == "audio") { file[0] = Att.fresh("m4a"); @Suppress("DEPRECATION") val m = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()
            runCatching { m.setAudioSource(MediaRecorder.AudioSource.MIC); m.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); m.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); m.setAudioSamplingRate(44100); m.setAudioEncodingBitRate(128000); m.setOutputFile(Att.file(file[0]).path); m.prepare(); m.start(); sound[0] = m; state = "on" }.onFailure { m.release(); Store.toast = Store.Toast("The microphone is busy. Close other apps and try again") } }
        else { file[0] = Att.fresh("mp4"); val x = video ?: return; film[0] = x.output.prepareRecording(c, FileOutputOptions.Builder(Att.file(file[0])).build()).withAudioEnabled().start(ContextCompat.getMainExecutor(c)) { e -> if (e is VideoRecordEvent.Finalize) { film[0] = null; over(!e.hasError() || Att.file(file[0]).length() > 50_000 && e.error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE) } }; state = "on" } }
    fun hold() { if (state == "on") { if (mode == "audio") sound[0]?.pause() else film[0]?.pause(); state = "wait" } else { if (mode == "audio") sound[0]?.resume() else film[0]?.resume(); state = "on" } }
    val shoot = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { x -> val d = x.data; if (x.resultCode == android.app.Activity.RESULT_OK && d != null) { ScreenService.start(c, x.resultCode, d, id); nav.back(); if (nav.here.name != "rec") nav.go("rec", id); Store.toast = Store.Toast("Recording. Stop it from the notification") } }
    // Leaving the page or the app ends the recording and keeps it.
    DisposableEffect(id) { val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) stop() }; act.lifecycle.addObserver(o); onDispose { act.lifecycle.removeObserver(o); stop(); v.keepScreenOn = false; if (nav.stack.none { it.id == id }) Studio.find(id)?.let { x -> if (x.file.isEmpty() && x.script.isBlank() && film[0] == null && state.isEmpty()) Store.edit { d -> d.copy(recs = d.recs.filter { it.id != id }) } } } }
    BackHandler(state.isNotEmpty()) { stop() }
    LaunchedEffect(state) { v.keepScreenOn = state == "on"; var last = System.nanoTime(); while (state == "on") { delay(70); val n = System.nanoTime(); ms += (n - last) / 1_000_000; last = n; if (mode == "audio") { level += ((sound[0]?.maxAmplitude ?: 0) / 14000f).coerceIn(.03f, 1f); if (level.size > 60) level.removeAt(0) } } }
    val den = LocalDensity.current.density; LaunchedEffect(state, db.pace) { if (state == "on" && db.pace > 0) { delay(1200); var rest = 0f; var last = 0L; while (true) withFrameNanos { n -> if (last > 0) { rest += (n - last) / 1e9f * db.pace * 11f * den }; last = n }.also { val k = rest.toInt(); if (k > 0) { rest -= k; scroll.scrollBy(k.toFloat()) } } } else if (state.isEmpty()) scroll.scrollTo(0) }
    if (write) WriteScript(r) { write = false }
    val white = Color.White; Box(Modifier.fillMaxSize().background(StageBg)) {
        if (mode == "video" && may) { val view = remember { PreviewView(c) }; AndroidView({ view }, Modifier.fillMaxSize()); LaunchedEffect(front) { val f = ProcessCameraProvider.getInstance(c); f.addListener({ runCatching { val p = f.get(); val pre = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }; val x = VideoCapture.withOutput(Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.HD))).build()); val want = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA; val s = if (p.hasCamera(want)) want else if (front) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA; p.unbindAll(); p.bindToLifecycle(act, s, pre, x); video = x }.onFailure { Store.toast = Store.Toast("The camera could not be opened") } }, ContextCompat.getMainExecutor(c)) }
            DisposableEffect(Unit) { onDispose { runCatching { ProcessCameraProvider.getInstance(c).get().unbindAll() } } } }
        if (mode == "video") { Box(Modifier.fillMaxWidth().height(150.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Black.copy(alpha = .75f), Color.Transparent)))); Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(190.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .75f))))) }
        Column(Modifier.fillMaxSize().padding(top = pad.calculateTopPadding() + 4.dp, bottom = pad.calculateBottomPadding())) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) { IcoBtn("arrow-left", "Back", white) { if (state.isNotEmpty()) stop() else nav.back() }; Txt(r.title, 18.sp, FontWeight.SemiBold, white, Modifier.weight(1f), 1); if (state.isEmpty()) Lnk(if (r.script.isBlank()) "Write a script" else "Edit script", c = Color(0xFFF5C518)) { write = true } else { if (state == "on") Box(Modifier.size(11.dp).background(Live, CircleShape)); Digits(span(ms / 1000 * 1000), 20.sp, white, Modifier.padding(horizontal = 12.dp)) } }
            if (r.script.isNotBlank()) Column(Modifier.padding(12.dp).fillMaxWidth().then(if (mode == "video") Modifier.height(230.dp) else Modifier.weight(1f)).clip(RoundedCornerShape(18.dp)).background(if (mode == "video") Color.Black.copy(alpha = .55f) else Stage)) { Column(Modifier.weight(1f).verticalScroll(scroll).padding(18.dp)) { Txt(r.script, if (mode == "video") 21.sp else 25.sp, FontWeight.Medium, white, lh = if (mode == "video") 31.sp else 38.sp); Spacer(Modifier.height(130.dp)) }
                Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .3f)).padding(start = 18.dp), verticalAlignment = Alignment.CenterVertically) { Txt(if (db.pace == 0) "Script stands still" else "Script speed ${db.pace}", 14.sp, c = white.copy(alpha = .8f), m = Modifier.weight(1f)); IcoBtn("minus", "Slower", white) { Store.edit { it.copy(pace = maxOf(0, it.pace - 1)) } }; IcoBtn("plus", "Faster", white) { Store.edit { it.copy(pace = minOf(5, it.pace + 1)) } } } }
            else if (mode != "video") Box(Modifier.weight(1f).fillMaxWidth().padding(30.dp), Alignment.Center) { Txt(if (mode == "screen") "Record what happens on your screen, with your voice. You stop it from the notification." else "Speak close to the phone, in a quiet room. A script helps you stay calm.", 18.sp, c = white.copy(alpha = .75f), lh = 27.sp) }
            if (mode == "video") Spacer(Modifier.weight(1f))
            if (mode == "audio") Canvas(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 24.dp)) { val n = 60; val w = size.width / n; level.forEachIndexed { i, a -> val h = maxOf(4f, a * size.height); drawRoundRect(if (state == "on") Live else white.copy(alpha = .4f), Offset((n - level.size + i) * w + w * .2f, (size.height - h) / 2), Size(w * .6f, h), CornerRadius(w)) } }
            if (!may) Btn(if (mode == "video") "Allow the camera and microphone" else "Allow the microphone", Modifier.fillMaxWidth().padding(20.dp)) { ask.launch(need) }
            else Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) { val side = Modifier.size(58.dp).clip(CircleShape)
                if (state.isNotEmpty()) Box(side.background(Stage).clickable { hold() }, Alignment.Center) { Ico(if (state == "on") "pause" else "play", 25.dp, white, label = if (state == "on") "Pause" else "Go on") } else if (mode == "video") Box(side.background(Stage).clickable { front = !front }, Alignment.Center) { Ico("refresh-cw", 24.dp, white, label = "Turn the camera") } else Spacer(side)
                Box(Modifier.size(84.dp).border(4.dp, white, CircleShape).padding(9.dp).clip(CircleShape).clickable(mode != "video" || video != null) { if (state.isNotEmpty()) stop() else if (mode == "screen") { runCatching { shoot.launch(c.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()) } } else start() }.semantics { contentDescription = if (state.isEmpty()) "Start recording" else "Stop recording" }, Alignment.Center) { if (state.isEmpty()) Box(Modifier.fillMaxSize().background(Live, CircleShape)) else Box(Modifier.size(32.dp).background(Live, RoundedCornerShape(8.dp))) }; Spacer(side) } } } }
@Composable private fun WriteScript(r: Rec, close: () -> Unit) { var s by remember { mutableStateOf(r.script) }; Sheet("Script", { Studio.change(r.id) { it.copy(script = s.trimEnd()) }; close() }) { Field(s, { s = it }, "Hello, my name is", Modifier.padding(horizontal = 20.dp), 17.sp, one = false); if (s.isBlank() && !r.ask) Lnk("Start from an example", Modifier.padding(horizontal = 12.dp)) { s = "Hello, my name is ${Store.db.contact.name.ifBlank { Store.db.name }.ifBlank { "[your name]" }}. I am from [your city].\n\nI have [number] years of experience in [your field].\n\nIn my last job at [company], I [what you were responsible for].\n\nMy best result there was [a result with a number].\n\nI am interested in this job because [your reason].\n\nThank you for your time." }
    Btn("Save the script", Modifier.fillMaxWidth().padding(20.dp)) { Studio.change(r.id) { it.copy(script = s.trimEnd()) }; close() } } }

// ---- the page to send ----
/** Joined letters, such as tt, can not be found or copied from a PDF. */
const val NoJoin = "'liga' 0, 'clig' 0, 'calt' 0, 'dlig' 0"
/** One page with a play button, a QR code and the words, like a visiting card for the ear. */
fun recPdf(c: Context, r: Rec, k: Contact): File { val f = c.resources.getFont(R.font.geist_regular); val b = c.resources.getFont(R.font.geist_semibold); val d = PdfDocument(); var n = 1; var pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create()); val navy = 0xFF15304B.toInt(); val grey = 0xFF5A6673.toInt(); val spots = ArrayList<Spot>()
    fun p(z: Float, col: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = if (bold) b else f; textSize = z; color = col; fontFeatureSettings = NoJoin }
    val watch = r.kind != "audio"; val name = k.name.ifBlank { Store.db.name }; val intro = r.title.startsWith("intro", true); pg.canvas.drawText(name, 55f, 78f, p(26f, navy, true)); pg.canvas.drawText((if (intro) if (watch) "Video introduction" else "Audio introduction" else r.title) + " (${Studio.long(r.secs)})", 55f, 98f, p(13f, grey))
    var x = 55f; val q = p(10.5f, grey); listOf(k.phone to "tel:" + k.phone.filter { it.isDigit() || it == '+' }, k.email to "mailto:${k.email}", k.web.removePrefix("https://").removePrefix("www.").trimEnd('/') to if (k.web.startsWith("http")) k.web else "https://${k.web}").filter { it.first.isNotBlank() }.forEach { (t, to) -> val w = q.measureText(t); pg.canvas.drawText(t, x, 119f, q); spots += Spot(x, 107f, x + w, 123f, to); x += w + 22f }
    val g = pg.canvas; g.drawRoundRect(RectF(55f, 146f, 540f, 296f), 9f, 9f, p(1f, 0xFFECF1F6.toInt())); g.drawRoundRect(RectF(75f, 178f, 325f, 221f), 6f, 6f, p(1f, navy)); g.drawPath(android.graphics.Path().apply { moveTo(93f, 190f); lineTo(93f, 209f); lineTo(108f, 199.5f); close() }, p(1f, -1)); g.drawText(if (intro) (if (watch) "Watch my introduction" else "Listen to my introduction") else if (watch) "Watch" else "Listen", 121f, 204.5f, p(14f, -1, true)); spots += Spot(75f, 178f, 325f, 221f, r.link)
    g.drawText("Click the button or scan the code.", 75f, 243f, p(10f, grey)); val lp = p(7.5f, 0xFF1A5FB4.toInt()); val lt = android.text.TextUtils.ellipsize(r.link, lp, 310f, android.text.TextUtils.TruncateAt.END).toString(); g.drawText(lt, 75f, 263f, lp); spots += Spot(75f, 253f, 75f + lp.measureText(lt), 268f, r.link)
    val m = QRCodeWriter().encode(r.link, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)); g.drawRect(405f, 161f, 525f, 281f, p(1f, -1)); val u = 104f / m.width; val ink = Paint().apply { color = 0xFF000000.toInt() }; for (yy in 0 until m.height) { var a = 0; while (a < m.width) { if (!m.get(a, yy)) { a++; continue }; var e = a; while (e < m.width && m.get(e, yy)) e++; g.drawRect(413f + a * u, 169f + yy * u, 413f + e * u, 169f + (yy + 1) * u + .05f, ink); a = e } }; spots += Spot(405f, 161f, 525f, 281f, r.link)
    var y = 330f; if (r.script.isNotBlank()) { g.drawText(if (intro) "Introduction text" else "Text", 55f, y, p(13.5f, navy, true)); y += 12f; r.script.split('\n').filter { it.isNotBlank() }.forEach { s -> val l = StaticLayout.Builder.obtain(s.trim(), 0, s.trim().length, p(11.5f, 0xFF1C1C1E.toInt()), 485).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.3f).build(); if (y + l.height > 800) { d.finishPage(pg); n++; pg = d.startPage(PdfDocument.PageInfo.Builder(595, 842, n).create()); y = 55f }; pg.canvas.save(); pg.canvas.translate(55f, y); l.draw(pg.canvas); pg.canvas.restore(); y += l.height + 7f } }
    d.finishPage(pg); val o = ByteArrayOutputStream(); d.writeTo(o); d.close(); val out = File(File(c.cacheDir, "share").apply { mkdirs() }, Studio.safe(r) + ".pdf"); val raw = o.toByteArray(); out.writeBytes(runCatching { pdfLinks(raw, 842f, spots) }.getOrDefault(raw)); return out }
