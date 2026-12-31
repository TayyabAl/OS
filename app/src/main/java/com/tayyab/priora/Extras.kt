package com.tayyab.priora

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Pictures and files that belong to tasks. They are copied into the app, so they stay when the original goes. */
object Att {
    private const val MAX = 25L * 1024 * 1024
    private val dir get() = File(Store.app.filesDir, "att").apply { mkdirs() }
    fun file(s: String) = File(dir, s.substringBefore('|'))
        fun name(s: String) = s.substringAfter('|')
    fun uri(c: Context, f: File): Uri = FileProvider.getUriForFile(c, "${c.packageName}.files", f)
    fun all(): List<File> { val used = used(); return dir.listFiles().orEmpty().filter { it.name in used } }
    fun fresh(ext: String) = UUID.randomUUID().toString() + "." + ext
    /** The stored name, or null when it can't be read or is larger than [max]. */
    fun take(c: Context, u: Uri, max: Long = MAX): String? { var name = u.takeIf { it.scheme == "file" }?.lastPathSegment ?: "File"; runCatching { c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) name = it.getString(0) ?: name } }
        val ext = name.substringAfterLast('.', "").lowercase().filter(Char::isLetterOrDigit).take(8).ifEmpty { MimeTypeMap.getSingleton().getExtensionFromMimeType(c.contentResolver.getType(u)) ?: "bin" }; val s = fresh(ext); val f = File(dir, s)
        val ok = runCatching { c.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { o -> val b = ByteArray(65536); var n = 0L; while (true) { val r = i.read(b); if (r < 0) break; n += r; require(n <= max); o.write(b, 0, r) } } } }.isSuccess
        if (!ok) { f.delete(); return null }; return s + "|" + name.replace('|', ' ') }
    fun picture(s: String, side: Int): ImageBitmap? = runCatching { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(file(s).path, o); o.inJustDecodeBounds = false; o.inSampleSize = maxOf(1, minOf(o.outWidth, o.outHeight) / side); BitmapFactory.decodeFile(file(s).path, o)?.asImageBitmap() }.getOrNull()
    fun open(c: Context, s: String) { val f = file(s); val t = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension) ?: "*/*"
        try { c.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri(c, f), t).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } catch (e: ActivityNotFoundException) { Store.toast = Store.Toast("No app on this phone opens this file") } }
    fun isPicture(s: String) = file(s).extension in listOf("jpg", "jpeg", "png", "webp", "gif", "heic")
    private fun used(): Set<String> = (Store.db.tasks.flatMap { it.files } + Store.db.memos.flatMap { it.files } + Store.db.reads.flatMap { listOf(it.file, it.cover) } + Store.db.recs.map { it.file } + Store.db.more.files).map { it.substringBefore('|') }.toSet()
    /** Remove files no task has any more. A day of grace keeps Undo working. */
    fun tidy() { val used = used(); val old = System.currentTimeMillis() - 86_400_000L; dir.listFiles()?.forEach { if (it.name !in used && it.lastModified() < old) it.delete() } }
}

@Composable fun Files(l: List<String>, set: (List<String>) -> Unit, m: Modifier = Modifier) { val c = LocalContext.current; val sc = rememberCoroutineScope(); val now by rememberUpdatedState(l); val put by rememberUpdatedState(set); var shot by rememberSaveable { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us -> if (us.isNotEmpty()) sc.launch { val got = withContext(Dispatchers.IO) { us.take(10).map { Att.take(c, it) } }; put(now + got.filterNotNull()); if (null in got) Store.toast = Store.Toast("A file could not be added. The limit is 25 MB") } }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok && shot.isNotEmpty()) put(now + "$shot|Photo") else if (shot.isNotEmpty()) Att.file(shot).delete(); shot = "" }
    val shoot = { val n = Att.fresh("jpg"); shot = n; runCatching { val f = Att.file(n); f.createNewFile(); cam.launch(Att.uri(c, f)) }.onFailure { shot = ""; Store.toast = Store.Toast("There is no camera app") }; Unit }
    val may = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) shoot() else Store.toast = Store.Toast("The camera is not allowed. You can change that in the phone's settings") }
    Column(m) { l.forEach { s -> key(s) { Row(Modifier.padding(bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(pal.soft).clickable { Att.open(c, s) }.padding(start = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        var img by remember(s) { mutableStateOf<ImageBitmap?>(null) }; LaunchedEffect(s) { if (Att.isPicture(s)) img = withContext(Dispatchers.IO) { runCatching { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(Att.file(s).path, o); o.inJustDecodeBounds = false; o.inSampleSize = maxOf(1, minOf(o.outWidth, o.outHeight) / 160); BitmapFactory.decodeFile(Att.file(s).path, o)?.asImageBitmap() }.getOrNull() } }
        Box(Modifier.padding(vertical = 8.dp).size(46.dp).clip(RoundedCornerShape(9.dp)).background(pal.line), Alignment.Center) { img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Ico("file", 22.dp, pal.mut) }
        Txt(Att.name(s), 15.sp, m = Modifier.weight(1f), max = 1); IcoBtn("x", "Remove ${Att.name(s)}", pal.mut) { set(l - s) } } } }
        val scan = rememberScan { got -> put(now + got) }; Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { Chip("Scan", icon = "file-text") { scan() }; Chip("Photo or file", icon = "paperclip") { runCatching { pick.launch(arrayOf("*/*")) } }; Chip("Camera", icon = "camera") { if (c.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) shoot() else may.launch(android.Manifest.permission.CAMERA) } } } }

/** Speech to text by the phone's own recogniser. */
object Voice { private val words = mapOf("آج" to "aaj", "کل" to "kal", "پرسوں" to "parson", "بجے" to "baje", "صبح" to "subah", "دوپہر" to "dopahar", "شام" to "sham", "رات" to "raat", "روزانہ" to "daily", "پیر" to "monday", "منگل" to "tuesday", "بدھ" to "wednesday", "جمعرات" to "thursday", "جمعہ" to "friday", "ہفتہ" to "saturday", "ہفتے" to "saturday", "اتوار" to "sunday",
        "ایک" to "1", "دو" to "2", "تین" to "3", "چار" to "4", "پانچ" to "5", "چھ" to "6", "سات" to "7", "آٹھ" to "8", "نو" to "9", "دس" to "10", "گیارہ" to "11", "بارہ" to "12")
    private val nums = words.filterValues { it.all(Char::isDigit) }.keys
    /** Spoken Urdu with its times written so that they are understood. A number word only counts before "baje". */
    fun clean(s: String): String { val w = s.map { if (it in '۰'..'۹') '0' + (it - '۰') else if (it in '٠'..'٩') '0' + (it - '٠') else it }.joinToString("").trim().split(Regex("\\s+"))
        return w.mapIndexed { i, x -> if (x in nums && w.getOrNull(i + 1) != "بجے") x else words[x] ?: x }.filterIndexed { i, x -> !(x == "کو" && i > 0 && words[w[i - 1]] != null) }.joinToString(" ") } }
@Composable fun rememberVoice(on: (String) -> Unit): () -> Unit { val go by rememberUpdatedState(on); val l = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { go(Voice.clean(it)) } }
    return { try { val t = Store.db.voice; l.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, t).putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, t).putExtra(RecognizerIntent.EXTRA_PROMPT, if (t == "ur-PK") "Kal 5 baje Ali ko call" else "Call Ali tomorrow at 5 pm")) } catch (e: ActivityNotFoundException) { Store.toast = Store.Toast("This phone has no voice typing. Install the Google app for it") } } }
