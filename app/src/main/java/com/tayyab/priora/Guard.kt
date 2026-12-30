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

/** When the app has closed by itself twice in a row right after opening, it opens on a simple page instead, with the way to a backup. */
object Guard { private lateinit var app: Context; private val prefs by lazy { app.getSharedPreferences("guard", Context.MODE_PRIVATE) }; private val file get() = java.io.File(app.filesDir, "last-error.txt")
    var stop by mutableStateOf(false)
    fun watch(c: Context) { app = c.applicationContext; stop = prefs.getInt("n", 0) >= 2; val before = Thread.getDefaultUncaughtExceptionHandler(); val from = android.os.SystemClock.elapsedRealtime()
        Thread.setDefaultUncaughtExceptionHandler { t, e -> runCatching { file.writeText("TAYNUM ${android.os.Build.VERSION.RELEASE}, ${android.os.Build.MODEL}\n" + e.stackTraceToString().take(6000)); prefs.edit().putInt("n", if (android.os.SystemClock.elapsedRealtime() - from < 20_000) prefs.getInt("n", 0) + 1 else 0).commit() }; before?.uncaughtException(t, e) } }
    fun fine() { prefs.edit().putInt("n", 0).apply() }
    fun error() = runCatching { file.readText() }.getOrDefault("") }
@Composable fun SafeScreen(nav: Nav) { val c = LocalContext.current; fun on(go: () -> Unit) { Guard.fine(); go(); Guard.stop = false }
    Column(Modifier.fillMaxSize().background(pal.bg).systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(12.dp)) { Spacer(Modifier.height(30.dp)); Txt("TAYNUM closed by itself", 26.sp, FontWeight.SemiBold); Txt("Your tasks and notes are safe on this phone. Please do not uninstall the app. Save a backup first, then send the error so it can be corrected.", 16.sp, c = pal.mut, lh = 23.sp, m = Modifier.padding(bottom = 10.dp))
        Btn("Save a backup", Modifier.fillMaxWidth()) { on { nav.tab("more"); nav.go("backup") } }; Btn2("Send the error", Modifier.fillMaxWidth()) { runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Guard.error()), "Send the error")) } }; Btn2("Open without My Day", Modifier.fillMaxWidth()) { on { nav.tab("projects") } }; Btn2("Try again", Modifier.fillMaxWidth()) { on { } } } }
