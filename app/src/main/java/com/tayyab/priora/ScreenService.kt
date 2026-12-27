package com.tayyab.priora

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ServiceCompat

/** Records the screen with the user's voice until they press Stop in the notification. */
class ScreenService : Service() { private var pro: MediaProjection? = null; private var show: VirtualDisplay? = null; private var rec: MediaRecorder? = null; private var file = ""; private var id = ""; private var from = 0L
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, n: Int): Int { if (i == null || i.action == "stop") { end(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("studio", "Recording", NotificationManager.IMPORTANCE_LOW))
        val note = Notification.Builder(this, "studio").setSmallIcon(R.drawable.icon_mono).setContentTitle("Recording the screen").setContentText("Your voice is recorded too").setOngoing(true).setUsesChronometer(true).setWhen(System.currentTimeMillis()).setShowWhen(true).setContentIntent(PendingIntent.getActivity(this, 71, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .addAction(Notification.Action.Builder(null, "Stop", PendingIntent.getService(this, 72, Intent(this, ScreenService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)).build()).build()
        try { ServiceCompat.startForeground(this, 70, note, if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0)
            id = i.getStringExtra("id")!!; @Suppress("DEPRECATION") val d: Intent = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra("data", Intent::class.java)!! else i.getParcelableExtra("data")!!
            val p = getSystemService(MediaProjectionManager::class.java).getMediaProjection(i.getIntExtra("code", 0), d)!!; pro = p; p.registerCallback(object : MediaProjection.Callback() { override fun onStop() = end() }, Handler(Looper.getMainLooper()))
            val (sw, sh) = if (Build.VERSION.SDK_INT >= 30) getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds.let { it.width() to it.height() } else resources.displayMetrics.let { it.widthPixels to it.heightPixels }; val k = minOf(1f, 1920f / maxOf(sw, sh)); val w = (sw * k).toInt() / 16 * 16; val h = (sh * k).toInt() / 16 * 16
            file = Att.fresh("mp4"); @Suppress("DEPRECATION") val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder(); rec = r
            r.setAudioSource(MediaRecorder.AudioSource.MIC); r.setVideoSource(MediaRecorder.VideoSource.SURFACE); r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); r.setVideoEncoder(MediaRecorder.VideoEncoder.H264); r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC); r.setAudioSamplingRate(44100); r.setAudioEncodingBitRate(128000); r.setVideoSize(w, h); r.setVideoFrameRate(30); r.setVideoEncodingBitRate(6_000_000); r.setOutputFile(Att.file(file).path); r.prepare()
            show = p.createVirtualDisplay("studio", w, h, resources.displayMetrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, r.surface, null, null); r.start(); from = System.currentTimeMillis(); on = id
        } catch (e: Exception) { android.util.Log.w("Studio", e); Store.toast = Store.Toast("The screen could not be recorded"); end() }
        return START_NOT_STICKY }
    private fun end() { val r = rec; rec = null; if (r != null) { val ok = from > 0 && runCatching { r.stop() }.isSuccess; r.release(); if (ok) Studio.save(id, "$file|Screen", "screen", ((System.currentTimeMillis() - from) / 1000).toInt()) else Att.file(file).delete() }
        show?.release(); show = null; pro?.let { pro = null; it.stop() }; on = ""; ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE); stopSelf() }
    override fun onDestroy() { end(); super.onDestroy() }
    companion object { /** The recording that is being made. */ var on by mutableStateOf(""); private set
        fun start(c: Context, code: Int, data: Intent, id: String) { c.startForegroundService(Intent(c, ScreenService::class.java).putExtra("code", code).putExtra("data", data).putExtra("id", id)) }
        fun stop(c: Context) { c.startService(Intent(c, ScreenService::class.java).setAction("stop")) } } }
