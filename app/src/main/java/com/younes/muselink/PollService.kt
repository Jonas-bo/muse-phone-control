package com.younes.muselink

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Foreground service that polls commands.json in the GitHub repo every 15 seconds
 * and executes a command only when its secret matches BuildConfig.MUSE_SECRET.
 */
class PollService : Service() {

    companion object {
        private const val TAG = "MuseLink"
        private const val POLL_SECONDS = 15L
        var isRunning = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, PollService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val executor = Executors.newSingleThreadScheduledExecutor()
    private var future: ScheduledFuture<*>? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startForeground(1, NotificationHelper.serviceNotification(this))
        future = executor.scheduleWithFixedDelay(
            { pollOnce() }, 0, POLL_SECONDS, TimeUnit.SECONDS
        )
        Log.i(TAG, "PollService started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        future?.cancel(true)
        executor.shutdownNow()
    }

    private fun pollOnce() {
        try {
            val url = URL(BuildConfig.COMMANDS_URL)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "MuseLink/1.0")
                // Bypass CDN caches so a fresh command is seen quickly.
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (conn.responseCode != 200) {
                Log.w(TAG, "poll HTTP ${conn.responseCode}")
                return
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            markPoll()

            val json = JSONObject(body)
            val id = json.optString("id", "")
            val secret = json.optString("secret", "")
            if (id.isEmpty() || id == "none") return
            if (secret != BuildConfig.MUSE_SECRET) {
                Log.w(TAG, "poll: secret mismatch, ignoring command $id")
                return
            }
            val prefs = getSharedPreferences("muselink", Context.MODE_PRIVATE)
            val lastId = prefs.getString("last_id", "")
            if (id == lastId) return // already executed

            val action = json.optString("action", "")
            val text = json.optString("text", "")
            val time = json.optString("time", "")
            prefs.edit()
                .putString("last_id", id)
                .putString("last_command", "$action ${if (text.isNotEmpty()) "- $text" else ""}")
                .apply()
            Log.i(TAG, "executing command $id action=$action")
            CommandExecutor.execute(this, action, text, time)
        } catch (e: Exception) {
            Log.w(TAG, "poll failed: ${e.message}")
        }
    }

    private fun markPoll() {
        getSharedPreferences("muselink", Context.MODE_PRIVATE).edit()
            .putLong("last_poll", System.currentTimeMillis())
            .apply()
    }
}
