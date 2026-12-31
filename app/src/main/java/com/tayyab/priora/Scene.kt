package com.tayyab.priora

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** A landscape drawn by the app itself. [silk] is folds of cloth or water, otherwise ridges of mountains. Layers go from far to near. */
class Scene(val silk: Boolean, val seed: Float, val sky: Pair<Long, Long>, val layers: List<Long>, val glow: Light? = null, val orb: Light? = null, val stars: Boolean = false)
/** A light at [x], [y] of radius [r], all as parts of the picture. */
class Light(val x: Float, val y: Float, val r: Float, val c: Long, val a: Float)

object Painter {
    private val cache = object : LruCache<String, ImageBitmap>(48 * 1024) { override fun sizeOf(k: String, v: ImageBitmap) = v.width * v.height * 4 / 1024 }
    private fun key(t: Theme, s: IntSize, x: Float?) = "${t.name}/${s.width}/${s.height}/$x"
    /** The wallpaper of [t] for a place of size [s]. Pictures fill it from the bottom, where their subject is. */
    fun make(t: Theme, s: IntSize): ImageBitmap = cache.get(key(t, s, null)) ?: wall(t, s.width, s.height).asImageBitmap().also { cache.put(key(t, s, null), it) }
    fun wall(t: Theme, w: Int, h: Int): Bitmap {
        if (t.scene != null) return bitmap(t, w, h)
        val c = Store.app; val o = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
        fun read() = if (t.file.isNotEmpty()) BitmapFactory.decodeFile(File(c.filesDir, t.file).path, o) else BitmapFactory.decodeResource(c.resources, t.img, o)
        read(); o.inJustDecodeBounds = false; var q = 1; while (o.outWidth / (q * 2) >= w && o.outHeight / (q * 2) >= h) q *= 2; o.inSampleSize = q
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val b = read() ?: return out.also { it.eraseColor(t.base.toArgb()) }
        val z = maxOf(w / b.width.toFloat(), h / b.height.toFloat()); val x = (w - b.width * z) / 2; val y = if (t.file.isEmpty()) h - b.height * z else (h - b.height * z) / 2
        Canvas(out).drawBitmap(b, null, RectF(x, y, x + b.width * z, y + b.height * z), Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)); b.recycle(); return out
    }
    fun bitmap(t: Theme, w: Int, h: Int, orbX: Float? = null): Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { paint(Canvas(it), w.toFloat(), h.toFloat(), t.scene!!, orbX) }

    private fun rnd(n: Float): Float { val v = sin(n * 127.1) * 43758.5453; return (v - floor(v)).toFloat() }
    private fun jag(x: Float): Float { val i = floor(x); val f = x - i; return rnd(i) * (1 - f) + rnd(i + 1) * f }
    private fun soft(x: Float): Float { val i = floor(x); val f = x - i; val u = f * f * (3 - 2 * f); return rnd(i) * (1 - u) + rnd(i + 1) * u }
    private fun c(v: Long, a: Float = 1f) = Color(0xFF000000 or v).copy(alpha = a).toArgb()
    private fun mix(a: Long, b: Long, t: Float) = listOf(16, 8, 0).fold(0L) { o, s -> o or (((a shr s and 255) * (1 - t) + (b shr s and 255) * t).toLong() shl s) }

    private fun paint(g: Canvas, w: Float, h: Float, s: Scene, orbX: Float?) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG); val clamp = Shader.TileMode.CLAMP
        fun fill(sh: Shader) { p.shader = sh; g.drawRect(0f, 0f, w, h, p); p.shader = null }
        fun shine(l: Light, r: Float) = fill(RadialGradient(l.x * w, l.y * h, r, intArrayOf(c(l.c, l.a), c(l.c, l.a * .42f), c(l.c, 0f)), floatArrayOf(0f, .35f, 1f), clamp))
        fill(LinearGradient(0f, 0f, 0f, h, c(s.sky.first), c(s.sky.second), clamp))
        if (s.stars) for (i in 0 until 46) { p.color = c(0xFFFFFF, .25f + .6f * rnd(i + .3f)); g.drawCircle(rnd(i * 1.7f) * w, rnd(i * 2.9f) * h * .5f, .6f * w / 390 + rnd(i * 3.1f) * w / 420, p) }
        s.glow?.let { shine(it, it.r * w) }
        s.orb?.let { o -> if (orbX == null) o else Light(orbX, o.y, o.r, o.c, o.a) }?.let { shine(it, w * .55f); p.color = c(it.c); g.drawCircle(it.x * w, it.y * h, it.r * w, p) }
        val n = s.layers.size; val steps = 120
        s.layers.forEachIndexed { i, col ->
            val k = i / (n - 1f); val sd = s.seed
            val ys = FloatArray(steps + 1) { j -> val u = j / steps.toFloat()
                h * if (s.silk) .34f + k * .50f + (.13f - .03f * k) * sin(u * PI * (1.25 + .25 * rnd(i + sd)) + sd * 1.3 + i * 1.45).toFloat() + .055f * sin(u * PI * 2.6 + i * 2.1 + sd).toFloat()
                else { val f = 2.2f + i * .7f; .50f + k * .34f - (.25f - .10f * k) * (jag(u * f + sd * 3.1f + i * 9) * .62f + jag(u * f * 2.7f + sd + i * 5) * .25f + jag(u * f * 7 + i * 3) * .10f + soft(u * f * 17 + i) * .03f) } }
            fun line(o: Float) = Path().apply { moveTo(0f, ys[0] + o); for (j in 1..steps) lineTo(j / steps.toFloat() * w, ys[j] + o) }
            fun shape(o: Float) = line(o).apply { lineTo(w, h + 2); lineTo(0f, h + 2); close() }
            val top = ys.min()
            if (s.silk) { p.color = c(0, .045f); for (q in 1..7) g.drawPath(shape(-q * h * .008f), p) }
            p.color = c(0xFFFFFF)
            p.shader = if (s.silk) LinearGradient(0f, top, w * .25f, top + h * .42f, intArrayOf(c(mix(col, 0xFFFFFF, .26f)), c(col), c(mix(col, s.sky.first, .75f))), floatArrayOf(0f, .25f, 1f), clamp)
                else LinearGradient(0f, top, 0f, h, c(col), c(if (i < n - 1) mix(col, s.sky.second, .38f) else mix(col, 0, .35f)), clamp)
            g.drawPath(shape(0f), p); p.shader = null
            if (s.silk) { p.style = Paint.Style.STROKE; p.strokeWidth = w / 390
                p.shader = LinearGradient(0f, 0f, w, 0f, intArrayOf(c(0xFFFFFF, 0f), c(0xFFFFFF, .5f), c(0xFFFFFF, 0f)), floatArrayOf(0f, .35f + .3f * rnd(i * 5 + sd), 1f), clamp)
                g.drawPath(line(.6f), p); p.shader = null; p.style = Paint.Style.FILL }
        }
        // Quiet the top so white words always read.
        fill(LinearGradient(0f, 0f, 0f, h * .62f, c(0, .34f), c(0, 0f), clamp))
    }
}

/** Put the wallpaper of [t] behind this. It is painted once, away from the screen's thread, and then kept. */
@Composable fun Modifier.wall(t: Theme, dark: Boolean = pal.dark): Modifier {
    var size by remember { mutableStateOf(IntSize.Zero) }; var img by remember(t) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(t, size) { if (size.width > 0 && size.height > 0) img = withContext(Dispatchers.Default) { runCatching { Painter.make(t, size) }.getOrNull() } }
    val a by animateFloatAsState(if (img != null) 1f else 0f, tween(320), label = "wall"); val base = t.base
    // At night a light picture is dimmed, and a photo is always quietened a little so words can be read on it.
    val veil = if (dark && t.pale) Color(0xFF0B0C10).copy(alpha = .74f) else if (dark) Color.Black.copy(alpha = .28f) else if (t.file.isNotEmpty()) (if (t.pale) Color.White.copy(alpha = .25f) else Color.Black.copy(alpha = .25f)) else Color.Transparent
    return onSizeChanged { size = it }.drawBehind { drawRect(base); img?.let { drawImage(it, alpha = a) }; drawRect(veil) }
}

/** The title of a page, straight on the wallpaper. */
@Composable fun Hero(title: String, sub: String, top: androidx.compose.ui.unit.Dp, back: (() -> Unit)? = null, right: @Composable RowScope.() -> Unit = {}) { val place = LocalPlace.current; val twin = place?.let { Twins.of(it.second) }; Column(Modifier.fillMaxWidth().padding(top = top + 8.dp, bottom = 8.dp)) {
    Row(Modifier.fillMaxWidth().padding(start = if (back != null) 6.dp else 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) { if (back != null) IcoBtn("arrow-left", "Back", pal.onWall, on = back); Txt(twin?.title ?: title, if (back != null) 26.sp else 32.sp, FontWeight.SemiBold, pal.onWall, Modifier.weight(1f), max = 1, lh = 38.sp); right() }
    if (sub.isNotEmpty()) Txt(sub, 15.sp, c = pal.onWall.copy(alpha = .8f), m = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp))
    if (twin != null) TwinTabs(twin, place.first, place.second)
} }

/** Take the user's picture in: a copy the size of a screen, how light its top is, and its strongest colour. */
fun usePhoto(c: Context, u: Uri): Boolean = runCatching {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; c.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, o) }
    o.inJustDecodeBounds = false; o.inSampleSize = 1; while (o.outWidth / (o.inSampleSize * 2) >= 1080 && o.outHeight / (o.inSampleSize * 2) >= 1600) o.inSampleSize *= 2
    var b = c.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, o) }!!
    val turn = c.contentResolver.openInputStream(u)!!.use { when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f } }
    if (turn != 0f) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(turn) }, true)
    val z = minOf(1f, 2400f / maxOf(b.width, b.height)); if (z < 1) b = Bitmap.createScaledBitmap(b, (b.width * z).toInt(), (b.height * z).toInt(), true)
    val name = "photo-${System.currentTimeMillis()}.jpg"; File(c.filesDir, name).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    val s = Bitmap.createScaledBitmap(b, 24, 48, true); var lum = 0f; var n = 0; val hsv = FloatArray(3); val bins = FloatArray(12); val hue = FloatArray(12)
    for (y in 0 until 48) for (x in 0 until 24) { val p = s.getPixel(x, y); if (y < 20) { val k = Color(p); lum += .299f * k.red + .587f * k.green + .114f * k.blue; n++ }
        android.graphics.Color.colorToHSV(p, hsv); val w = hsv[1] * hsv[2]; val i = (hsv[0] / 30).toInt().coerceIn(0, 11); bins[i] += w; hue[i] += hsv[0] * w }
    val i = bins.indices.maxBy { bins[it] }; val h = if (bins[i] > 6f) hue[i] / bins[i] else 215f
    val ac = android.graphics.Color.HSVToColor(floatArrayOf(h, .68f, .55f)).toLong() and 0xFFFFFF; val old = Store.db.photo
    Store.edit { it.copy(theme = "Photo", photo = name, photoPale = lum / n > .56f, photoAc = ac) }; if (old.isNotEmpty()) File(c.filesDir, old).delete(); true
}.getOrDefault(false)
