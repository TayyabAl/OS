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

/** A PIN, and the fingerprint if the phone has one. Only a salted hash of the PIN is kept. */
object Lock {
    private val p by lazy { Store.app.getSharedPreferences("lock", Context.MODE_PRIVATE) }
    var on by mutableStateOf(false); private set
    var finger by mutableStateOf(false); private set
    var shut by mutableStateOf(false)
    private var left = 0L
    fun open() { on = p.contains("hash"); finger = p.getBoolean("finger", false); shut = on }
    fun away() { left = System.currentTimeMillis() }
    /** Half a minute in another app is allowed, for copying something. */
    fun back() { if (on && left > 0 && System.currentTimeMillis() - left > 30_000) shut = true; left = 0 }
    private fun hash(pin: String, salt: ByteArray) = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 60_000, 256)).encoded
    fun set(pin: String) { val s = ByteArray(16).also { SecureRandom().nextBytes(it) }; p.edit().putString("salt", Base64.encodeToString(s, 2)).putString("hash", Base64.encodeToString(hash(pin, s), 2)).putInt("bad", 0).apply(); on = true }
    fun remove() { p.edit().clear().apply(); on = false; finger = false; shut = false }
    fun useFinger(v: Boolean) { p.edit().putBoolean("finger", v).apply(); finger = v }
    /** Seconds to wait after too many wrong tries. */
    fun wait() = ((p.getLong("until", 0) - System.currentTimeMillis()) / 1000).coerceIn(0, 300)
    fun check(pin: String): Boolean { if (wait() > 0) return false; val ok = MessageDigest.isEqual(hash(pin, Base64.decode(p.getString("salt", ""), 2)), Base64.decode(p.getString("hash", ""), 2))
        val bad = if (ok) 0 else p.getInt("bad", 0) + 1; p.edit().putInt("bad", bad).putLong("until", if (bad >= 5) System.currentTimeMillis() + 30_000L * (bad - 4) else 0).apply(); return ok }
    fun hasFinger(c: Context) = Build.VERSION.SDK_INT >= 30 && c.getSystemService(BiometricManager::class.java).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    @RequiresApi(30) fun ask(a: Activity, ok: () -> Unit) { BiometricPrompt.Builder(a).setTitle("Open TAYNUM").setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK).setNegativeButton("Use PIN", a.mainExecutor) { _, _ -> }.build()
        .authenticate(CancellationSignal(), a.mainExecutor, object : BiometricPrompt.AuthenticationCallback() { override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult?) = ok() }) }
}

/** Four digits. [first] makes it ask twice, to set a new PIN. */
@Composable fun PinPad(title: String, first: Boolean, done: (String) -> Boolean, extra: (@Composable () -> Unit)? = null) { var s by remember { mutableStateOf("") }; var once by remember { mutableStateOf("") }; var msg by remember { mutableStateOf("") }
    LaunchedEffect(s) { if (s.length == 4) { kotlinx.coroutines.delay(120); val v = s; s = ""
        if (first && once.isEmpty()) { once = v; msg = "" } else if (first && once != v) { once = ""; msg = "The two PINs were not the same. Start again" }
        else if (!done(v)) msg = Lock.wait().let { if (it > 0) "Too many tries. Wait $it seconds" else "Wrong PIN" } } }
    Column(Modifier.fillMaxWidth().padding(horizontal = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) { Txt(if (first && once.isNotEmpty()) "Type it once more" else title, 21.sp, FontWeight.SemiBold); Txt(msg, 14.sp, c = if (pal.dark) Color(0xFFFF7A70) else Prio[0], m = Modifier.padding(top = 6.dp).heightIn(min = 20.dp))
        Row(Modifier.padding(vertical = 18.dp), Arrangement.spacedBy(18.dp)) { repeat(4) { Box(Modifier.size(15.dp).background(if (it < s.length) pal.ac else pal.line, CircleShape)) } }
        listOf("123", "456", "789", " 0<").forEach { r -> Row(Modifier.padding(vertical = 5.dp), Arrangement.spacedBy(22.dp)) { r.forEach { k -> Box(Modifier.size(70.dp).clip(CircleShape).then(if (k == ' ') Modifier else Modifier.background(if (k == '<') Color.Transparent else pal.soft).clickable(role = Role.Button) { if (k == '<') s = s.dropLast(1) else if (s.length < 4) { s += k; msg = "" } }), Alignment.Center) { if (k == '<') Ico("arrow-left", 24.dp, label = "Delete digit") else if (k == ' ') extra?.invoke() else Txt("$k", 27.sp, FontWeight.Medium) } } } } } }

@Composable fun LockScreen() { val a = LocalContext.current as Activity; val f = Lock.finger && Lock.hasFinger(a); BackHandler { a.moveTaskToBack(true) }
    fun finger() { if (f && Build.VERSION.SDK_INT >= 30) runCatching { Lock.ask(a) { Lock.shut = false } } }
    LaunchedEffect(resumes) { finger() }
    Column(Modifier.fillMaxSize().background(pal.bg).clickable(enabled = false) {}.systemBarsPadding(), Arrangement.Center, Alignment.CenterHorizontally) { Txt("TAYNUM", 17.sp, FontWeight.SemiBold, pal.ac, Modifier.padding(bottom = 26.dp)); PinPad("Enter your PIN", false, { if (Lock.check(it)) { Lock.shut = false; true } else false }) { if (f) IcoBtn("fingerprint", "Use fingerprint", pal.ac) { finger() } } } }
