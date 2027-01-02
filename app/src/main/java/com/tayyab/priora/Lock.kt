package com.tayyab.priora

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Two PINs: one for the whole app, one for single cards. Without a card PIN the app PIN opens the cards. The app can also use the fingerprint. Only salted hashes are kept. */
object Lock {
    private val p by lazy { Store.app.getSharedPreferences("lock", Context.MODE_PRIVATE) }
    var on by mutableStateOf(false); private set
    var finger by mutableStateOf(false); private set
    var shut by mutableStateOf(false)
    /** A PIN of their own for the cards. */
    var cardOn by mutableStateOf(false); private set
    /** Cards can ask for a PIN. */
    val cards get() = cardOn || on
    val cardTitle get() = if (cardOn) "Enter your card PIN" else "Enter your PIN"
    /** Grows whenever open cards have to close again. */
    var stamp by mutableIntStateOf(0); private set
    /** The card that is open at the moment. */
    var card by mutableStateOf("")
    private var left = 0L
    fun open() { on = p.contains("hash"); finger = p.getBoolean("finger", false); shut = on; cardOn = p.contains("chash") }
    fun away() { left = System.currentTimeMillis() }
    /** Half a minute in another app is allowed, for copying something. */
    fun back() { if (left > 0 && System.currentTimeMillis() - left > 30_000) { if (on) shut = true; if (cards) { stamp++; card = "" } }; left = 0 }
    private fun hash(pin: String, salt: ByteArray) = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 60_000, 256)).encoded
    fun set(pin: String) { val s = ByteArray(16).also { SecureRandom().nextBytes(it) }; p.edit().putString("salt", Base64.encodeToString(s, 2)).putString("hash", Base64.encodeToString(hash(pin, s), 2)).putInt("bad", 0).apply(); on = true }
    fun remove() { p.edit().remove("salt").remove("hash").remove("bad").remove("until").remove("finger").apply(); on = false; finger = false; shut = false }
    fun newCard(pin: String) { val s = ByteArray(16).also { SecureRandom().nextBytes(it) }; p.edit().putString("csalt", Base64.encodeToString(s, 2)).putString("chash", Base64.encodeToString(hash(pin, s), 2)).putInt("cbad", 0).apply(); cardOn = true }
    fun removeCard() { p.edit().remove("csalt").remove("chash").remove("cbad").remove("cuntil").apply(); cardOn = false; card = "" }
    fun checkCard(pin: String) = if (cardOn) test(pin, "c") else check(pin)
    fun useFinger(v: Boolean) { p.edit().putBoolean("finger", v).apply(); finger = v }
    /** Seconds to wait after too many wrong tries. */
    fun wait(k: String = "") = ((p.getLong(k + "until", 0) - System.currentTimeMillis()) / 1000).coerceIn(0, 300)
    fun check(pin: String) = test(pin, "")
    private fun test(pin: String, k: String): Boolean { if (wait(k) > 0) return false; val ok = MessageDigest.isEqual(hash(pin, Base64.decode(p.getString(k + "salt", ""), 2)), Base64.decode(p.getString(k + "hash", ""), 2))
        val bad = if (ok) 0 else p.getInt(k + "bad", 0) + 1; p.edit().putInt(k + "bad", bad).putLong(k + "until", if (bad >= 5) System.currentTimeMillis() + 30_000L * (bad - 4) else 0).apply(); return ok }
    fun hasFinger(c: Context) = Build.VERSION.SDK_INT >= 30 && c.getSystemService(BiometricManager::class.java).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    @RequiresApi(30) fun ask(a: Activity, ok: () -> Unit) { BiometricPrompt.Builder(a).setTitle("Open TAYNUM").setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK).setNegativeButton("Use PIN", a.mainExecutor) { _, _ -> }.build()
        .authenticate(CancellationSignal(), a.mainExecutor, object : BiometricPrompt.AuthenticationCallback() { override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult?) = ok() }) }
}

/** Four digits. [first] makes it ask twice, to set a new PIN. */
@Composable fun PinPad(title: String, first: Boolean, done: (String) -> Boolean, extra: (@Composable () -> Unit)? = null) { var s by remember { mutableStateOf("") }; var once by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    LaunchedEffect(s) { if (s.length == 4) { kotlinx.coroutines.delay(120); val v = s; s = ""
        if (first && once.isEmpty()) { once = v; msg = "" } else if (first && once != v) { once = ""; msg = "The two PINs were not the same. Start again" }
        else if (!done(v)) msg = maxOf(Lock.wait(), Lock.wait("c")).let { if (it > 0) "Too many tries. Wait $it seconds" else "Wrong PIN" } } }
    Column(Modifier.fillMaxWidth().padding(horizontal = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (first && once.isNotEmpty()) "Type it once more" else title, 21.sp, FontWeight.SemiBold); Txt(msg, 14.sp, c = if (pal.dark) Color(0xFFFF7A70) else Prio[0], m = Modifier.padding(top = 6.dp).heightIn(min = 20.dp))
        Row(Modifier.padding(vertical = 18.dp), Arrangement.spacedBy(18.dp)) { repeat(4) { Box(Modifier.size(15.dp).background(if (it < s.length) pal.ac else pal.line, CircleShape)) } }
        listOf("123", "456", "789", " 0<").forEach { r -> Row(Modifier.padding(vertical = 5.dp), Arrangement.spacedBy(22.dp)) { r.forEach { k -> Box(Modifier.size(70.dp).clip(CircleShape).then(if (k == ' ') Modifier else Modifier.background(if (k == '<') Color.Transparent else pal.soft).clickable(role = Role.Button) { if (k == '<') s = s.dropLast(1) else if (s.length < 4) { s += k; msg = "" } }), Alignment.Center) { if (k == '<') Ico("arrow-left", 24.dp, label = "Delete digit") else if (k == ' ') extra?.invoke() else Txt("$k", 27.sp, FontWeight.Medium) } } } } } }

@Composable fun LockScreen() { val a = LocalContext.current as Activity; val f = Lock.finger && Lock.hasFinger(a); BackHandler { a.moveTaskToBack(true) }
    fun finger() { if (f && Build.VERSION.SDK_INT >= 30) runCatching { Lock.ask(a) { Lock.shut = false } } }
    LaunchedEffect(resumes) { finger() }
    Column(Modifier.fillMaxSize().background(pal.bg).clickable(enabled = false) {}.systemBarsPadding(), Arrangement.Center, Alignment.CenterHorizontally) { Txt("TAYNUM", 17.sp, FontWeight.SemiBold, pal.ac, Modifier.padding(bottom = 26.dp)); PinPad("Enter your PIN", false, { if (Lock.check(it)) { Lock.shut = false; true } else false }) { if (f) IcoBtn("fingerprint", "Use fingerprint", pal.ac) { finger() } } } }

/** Which card a page belongs to, so that a locked card also locks what is inside it. */
object Cards { private val inside = mapOf("house" to "lease society sectors client listing worth agents", "market" to "reputation branch", "sales" to "dealer", "auto" to "autoone autolearn model engine", "aims" to "aim week year coach whole saving", "playlist" to "plist", "notes" to "note draw index", "food" to "detox", "garage" to "vehicle", "family" to "member", "medical" to "men doctors doctor", "life" to "since sinceone dates lines calm words quiet joy vows", "here" to "spots", "namaz" to "duas", "books" to "read", "learn" to "video", "studio" to "rec take interview", "ways" to "way pair stops myways buses line ride roads road", "markaz" to "area", "trips" to "trip", "calc" to "calcone sci currency units pivot economy periodic equations quote living world", "frames" to "frame landed smart articles famous", "helpers" to "helper", "cities" to "", "habits" to "wreport", "stays" to "", "ask" to "hub").flatMap { (k, v) -> v.split(" ").filter { it.isNotEmpty() }.map { it to k } }.toMap()
    fun of(route: String) = inside[route] ?: route
    /** Documents and Private always ask. Medical and Medication share one lock. */
    fun locked(id: String, m: Extra) = when (id) { "docs", "private" -> true; "medical", "meds" -> m.medLock; else -> id in m.locked }
    fun free(route: String, m: Extra, lockOn: Boolean) = !lockOn || of(route).let { it == "docs" && !lockOn || !locked(it, m) }
    fun flip(id: String) { when (id) { "docs", "private" -> Store.toast = Store.Toast("This card always asks"); "medical", "meds" -> more { it.copy(medLock = !it.medLock) }; else -> more { it.copy(locked = if (id in it.locked) it.locked - id else it.locked + id) } } } }
