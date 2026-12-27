package com.tayyab.lifeos

import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.CalendarContract
import android.provider.Telephony
import android.util.Log
import android.webkit.JavascriptInterface
import org.json.JSONArray
import org.json.JSONObject

/** What the page may ask of the phone. Only the app's own bundled page is ever loaded. */
class Bridge(private val app: MainActivity) {
    private val store = Store(app)

    @JavascriptInterface fun load(): String = store.read(Store.DATA) ?: "{}"

    @JavascriptInterface fun save(json: String) = guard("save") { store.write(Store.DATA, json) }

    @JavascriptInterface fun schedule(json: String) = guard("schedule") { Alarms.save(app, json) }

    @JavascriptInterface fun widget(json: String) = guard("widget") {
        store.write(Store.WIDGET, json)
        BriefWidget.refresh(app)
    }

    @JavascriptInterface fun state(): String = JSONObject()
        .put("notify", Alarms.allowed(app)).put("exact", Alarms.exact(app))
        .put("sms", app.has(android.Manifest.permission.READ_SMS))
        .put("calendar", app.has(android.Manifest.permission.READ_CALENDAR))
        .put("lock", app.lockOn).toString()

    @JavascriptInterface fun ask(what: String) = app.runOnUiThread { app.ask(what) }

    @JavascriptInterface fun speak() = app.runOnUiThread { app.speak() }

    @JavascriptInterface fun pick() = app.runOnUiThread { app.pickContact() }

    @JavascriptInterface fun exportFile(name: String, text: String) = app.runOnUiThread { app.export(name, text) }

    @JavascriptInterface fun importFile() = app.runOnUiThread { app.import() }

    @JavascriptInterface fun bars(color: String, light: Boolean) = app.runOnUiThread { app.bars(color, light) }

    @JavascriptInterface fun tap(ms: Int) = guard("tap") {
        app.getSystemService(Vibrator::class.java)
            .vibrate(VibrationEffect.createOneShot(ms.coerceIn(1, 60).toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /** Messages received after [since]. The page keeps only those that look like payments. */
    @JavascriptInterface fun sms(since: Double): String {
        val out = JSONArray()
        if (!app.has(android.Manifest.permission.READ_SMS)) return out.toString()
        guard("sms") {
            app.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI, arrayOf(Telephony.Sms.DATE, Telephony.Sms.BODY),
                "${Telephony.Sms.DATE} > ?", arrayOf(since.toLong().toString()), "${Telephony.Sms.DATE} DESC"
            )?.use { c ->
                while (c.moveToNext() && out.length() < 400)
                    out.put(JSONObject().put("d", c.getLong(0)).put("b", c.getString(1) ?: ""))
            }
        }
        return out.toString()
    }

    /** Events from every calendar on the phone, Google Calendar included. */
    @JavascriptInterface fun calendar(from: Double, to: Double): String {
        val out = JSONArray()
        if (!app.has(android.Manifest.permission.READ_CALENDAR)) return out.toString()
        guard("calendar") {
            CalendarContract.Instances.query(
                app.contentResolver, arrayOf(
                    CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_LOCATION,
                    CalendarContract.Instances.CALENDAR_DISPLAY_NAME
                ), from.toLong(), to.toLong() - 1
            )?.use { c ->
                while (c.moveToNext() && out.length() < 60) out.put(
                    JSONObject().put("t", c.getString(0) ?: "Event").put("b", c.getLong(1)).put("e", c.getLong(2))
                        .put("all", c.getInt(3) == 1).put("p", c.getString(4) ?: "").put("c", c.getString(5) ?: "")
                )
            }
        }
        return out.toString()
    }

    private fun guard(name: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.e("LifeOS", "$name failed", e)
            if (name == "save") app.emit("saveFailed", e.message ?: "")
        }
    }
}
