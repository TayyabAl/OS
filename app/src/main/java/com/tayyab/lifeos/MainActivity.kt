package com.tayyab.lifeos

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.ContactsContract
import android.provider.Settings
import android.speech.RecognizerIntent
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject

class MainActivity : FragmentActivity() {
    private lateinit var web: WebView
    private lateinit var cover: TextView
    private val prefs by lazy { getSharedPreferences("app", MODE_PRIVATE) }
    private var ready = false
    private var pending: String? = null
    private var insetScript = ""
    private var leftAt = 0L
    private var unlocked = false
    private var exportText = ""
    private var asking = ""

    val lockOn get() = prefs.getBoolean("lock", false)

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && asking != "notify") toast(R.string.not_allowed)
        if (granted) Alarms.channel(this)
        emit("perm", "$asking:${if (granted) 1 else 0}")
    }
    private val speech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { emit("speak", it) }
    }
    private val contact = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data ?: return@registerForActivityResult
        contentResolver.query(
            uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, null
        )?.use { c ->
            if (c.moveToFirst())
                emit("contact", JSONObject().put("n", c.getString(0) ?: "").put("p", c.getString(1) ?: "").toString())
        }
    }
    private val create = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@registerForActivityResult
        val ok = try {
            contentResolver.openOutputStream(uri, "wt")!!.use { it.write(exportText.toByteArray()) }
            true
        } catch (e: Exception) {
            Log.e("LifeOS", "Export failed", e)
            false
        }
        exportText = ""
        emit("export", if (ok) "ok" else "failed")
    }
    private val openFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val text = try {
            contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
        } catch (e: Exception) {
            Log.e("LifeOS", "Import failed", e)
            ""
        }
        emit("import", text)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(saved: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(saved)
        Alarms.channel(this)
        if (saved == null) pending = intent.getStringExtra("go")

        val root = FrameLayout(this).apply { setBackgroundColor(getColor(R.color.screen)) }
        web = WebView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addJavascriptInterface(Bridge(this@MainActivity), "Native")
            webViewClient = Client()
        }
        cover = TextView(this).apply {
            setBackgroundColor(getColor(R.color.screen))
            setTextColor(getColor(R.color.blue))
            textSize = 20f
            gravity = Gravity.CENTER
            setText(R.string.unlock)
            isClickable = true
            visibility = View.GONE
            setOnClickListener { unlock() }
        }
        root.addView(web, FrameLayout.LayoutParams(-1, -1))
        root.addView(cover, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        secure()

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            view.setPadding(bars.left, 0, bars.right, keyboard)
            val d = resources.displayMetrics.density
            val bottom = if (keyboard > 0) 0f else bars.bottom / d
            insetScript = "document.documentElement.style.setProperty('--sat','${bars.top / d}px');" +
                "document.documentElement.style.setProperty('--sab','${bottom}px');"
            if (ready) web.evaluateJavascript(insetScript, null)
            WindowInsetsCompat.CONSUMED
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (cover.visibility == View.VISIBLE) { moveTaskToBack(true); return }
                web.evaluateJavascript("window.onBack?onBack():0") { if (it != "1") moveTaskToBack(true) }
            }
        })
        web.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("go")?.let { if (ready) emit("open", it) else pending = it }
    }

    override fun onStart() {
        super.onStart()
        if (lockOn && (!unlocked || SystemClock.elapsedRealtime() - leftAt > 60_000)) {
            unlocked = false
            cover.visibility = View.VISIBLE
            unlock()
        }
        if (ready) emit("resume", "")
    }

    override fun onStop() {
        leftAt = SystemClock.elapsedRealtime()
        super.onStop()
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }

    /* ---- called by the page ---- */

    fun has(name: String) = ContextCompat.checkSelfPermission(this, name) == PackageManager.PERMISSION_GRANTED

    fun emit(kind: String, value: String) = runOnUiThread {
        web.evaluateJavascript("window.onNative&&onNative(${JSONObject.quote(kind)},${JSONObject.quote(value)})", null)
    }

    fun ask(what: String) {
        asking = what
        when (what) {
            "notify" -> when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !has(Manifest.permission.POST_NOTIFICATIONS) ->
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                !Alarms.allowed(this) -> notificationSettings()
                !Alarms.exact(this) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                else -> emit("perm", "notify:1")
            }
            "notify-off" -> notificationSettings()
            "sms" -> request(Manifest.permission.READ_SMS)
            "calendar" -> request(Manifest.permission.READ_CALENDAR)
            "sms-off", "calendar-off" -> emit("perm", what.removeSuffix("-off") + ":0")
            "lock" -> {
                if (BiometricManager.from(this).canAuthenticate(LOCK) != BiometricManager.BIOMETRIC_SUCCESS) toast(R.string.no_lock)
                else confirm { setLock(true) }
            }
            "lock-off" -> confirm { setLock(false) }
        }
    }

    fun speak() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        try { speech.launch(intent) } catch (e: ActivityNotFoundException) { toast(R.string.no_speech) }
    }

    fun pickContact() {
        try {
            contact.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
        } catch (e: ActivityNotFoundException) { toast(R.string.no_app) }
    }

    fun export(name: String, text: String) { exportText = text; create.launch(name) }

    fun import() = openFile.launch(arrayOf("application/json", "text/*", "application/octet-stream"))

    fun bars(color: String, light: Boolean) {
        (web.parent as View).setBackgroundColor(Color.parseColor(color))
        WindowCompat.getInsetsController(window, web).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }

    /* ---- lock ---- */

    private fun unlock() = confirm { unlocked = true; cover.visibility = View.GONE }

    private fun setLock(on: Boolean) {
        prefs.edit().putBoolean("lock", on).apply()
        unlocked = true
        secure()
        emit("perm", "lock:${if (on) 1 else 0}")
    }

    /** While the lock is on, keep the app out of screenshots and the recent apps view. */
    private fun secure() {
        if (lockOn) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    private fun confirm(then: () -> Unit) {
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = then()
            override fun onAuthenticationError(code: Int, text: CharSequence) {
                // The owner removed the phone's screen lock: nothing is left to check against.
                if (code == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL) then()
            }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder().setTitle(getString(R.string.app_name))
                .setSubtitle(getString(R.string.unlock_sub)).setAllowedAuthenticators(LOCK).build()
        )
    }

    /* ---- small helpers ---- */

    private fun request(name: String) = if (has(name)) emit("perm", "$asking:1") else permission.launch(name)

    private fun notificationSettings() =
        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))

    private fun open(intent: Intent) =
        try { startActivity(intent) } catch (e: ActivityNotFoundException) { toast(R.string.no_app) }

    private fun toast(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private inner class Client : WebViewClient() {
        private val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this@MainActivity)).build()

        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
            assets.shouldInterceptRequest(request.url)

        /** Links to WhatsApp, meetings or the dialer open in their own app, never inside this one. */
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url
            if (url.host == WebViewAssetLoader.DEFAULT_DOMAIN) return false
            when (url.scheme) {
                "https" -> open(Intent(Intent.ACTION_VIEW, url))
                "tel" -> open(Intent(Intent.ACTION_DIAL, url))
            }
            return true
        }

        override fun onPageFinished(view: WebView, url: String) {
            ready = true
            view.evaluateJavascript(insetScript, null)
            pending?.let { emit("open", it) }
            pending = null
        }
    }

    companion object { private const val LOCK = BIOMETRIC_WEAK or DEVICE_CREDENTIAL }
}
