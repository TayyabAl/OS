package com.tayyab.lifeos

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray

/** Reminders for the next seven days. The page works out the list; Android rings them. */
object Alarms {
    const val CHANNEL = "reminders"
    private const val MAX = 90

    fun save(context: Context, plan: String) {
        Store(context).write(Store.PLAN, plan)
        apply(context, JSONArray(plan))
    }

    fun restore(context: Context) {
        val plan = Store(context).read(Store.PLAN) ?: return
        apply(context, JSONArray(plan))
    }

    private fun apply(context: Context, plan: JSONArray) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val due = (0 until plan.length()).map { plan.getJSONObject(it) }.filter { it.getLong("t") > now }.take(MAX)
        for (i in 0 until MAX) {
            val item = due.getOrNull(i)
            val intent = Intent(context, AlarmReceiver::class.java)
            if (item == null) {
                PendingIntent.getBroadcast(context, i, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                    ?.let { manager.cancel(it); it.cancel() }
                continue
            }
            intent.putExtra("title", item.getString("ti")).putExtra("text", item.getString("tx")).putExtra("go", item.getString("g"))
            val ring = PendingIntent.getBroadcast(context, i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (exact(context)) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.getLong("t"), ring)
            else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, item.getLong("t"), ring)
        }
    }

    fun exact(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun allowed(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun channel(context: Context) {
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.channel), NotificationManager.IMPORTANCE_HIGH)
        channel.enableVibration(true)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Alarms.allowed(context)) return
        Alarms.channel(context)
        val title = intent.getStringExtra("title") ?: return
        val id = (title + System.currentTimeMillis() / 60000).hashCode()
        val open = Intent(context, MainActivity::class.java).putExtra("go", intent.getStringExtra("go"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val note = NotificationCompat.Builder(context, Alarms.CHANNEL)
            .setSmallIcon(R.drawable.ic_note)
            .setColor(0xFF2457C5.toInt())
            .setContentTitle(title)
            .setContentText(intent.getStringExtra("text"))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, note)
        } catch (e: SecurityException) {
            Log.w("LifeOS", "Notifications are not allowed", e)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            Alarms.restore(context)
        } catch (e: Exception) {
            Log.e("LifeOS", "Could not restore reminders", e)
        }
    }
}
