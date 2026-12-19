package com.instinct.craftingkingdom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

/**
 * Watches production while the app is in the background. Modern Android requires a foreground
 * service with a permanent notification for this, which is why the persistent notification exists.
 * The Options toggle stops the whole thing.
 */
class WatchService : Service() {

    private val scope = CoroutineScope(Dispatchers.Default)
    private var job: Job? = null
    private var lastState = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(localised(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        Texts.install(this)
        // the alert names the goods in the store, which needs the game data
        runCatching { Data.load(this) }
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(PERSISTENT_ID, persistent())
        if (job == null) {
            job = scope.launch {
                while (isActive) {
                    checkOnce()
                    delay(60_000)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        super.onDestroy()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, Texts.s(R.string.watch_channel_alerts), NotificationManager.IMPORTANCE_DEFAULT)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SERVICE, Texts.s(R.string.watch_channel_service), NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun persistent(): Notification =
        Notification.Builder(this, CHANNEL_SERVICE)
            .setContentTitle(Texts.s(R.string.watch_title))
            .setContentText(Texts.s(R.string.watch_text))
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()

    private fun alert(title: String, text: String) {
        val n = Notification.Builder(this, CHANNEL_ALERTS)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(ALERT_ID, n)
    }

    private fun checkOnce() {
        val f = File(filesDir, "game.json")
        if (!f.exists()) return
        val state = runCatching { JSONObject(f.readText()) }.getOrNull() ?: return
        val now = System.currentTimeMillis()

        val storage = state.optJSONObject("storage")
        var used = 0
        storage?.keys()?.forEach { k -> used += storage.optInt(k, 0) }
        val cap = state.optInt("storageCap", 0)

        var automationEnded = false
        state.optJSONObject("locations")?.let { locs ->
            locs.keys().forEach { name ->
                val slots = locs.getJSONObject(name).optJSONArray("slots")
                if (slots != null) {
                    for (i in 0 until slots.length()) {
                        val until = slots.getJSONObject(i).optLong("autoUntil", 0L)
                        if (until in 1 until now) automationEnded = true
                    }
                }
            }
        }

        val full = cap > 0 && used >= cap
        val stateKey = "$full/$automationEnded"
        if (stateKey == lastState) return
        lastState = stateKey
        when {
            full -> {
                // what is in the store, so the notification says what to sell as well
                val contents = runCatching {
                    Engine.storageContents(GameState.fromJson(state))
                }.getOrNull().orEmpty()
                alert(
                    Texts.s(R.string.watch_full_title),
                    if (contents.isEmpty()) Texts.s(R.string.watch_full_text)
                    else Texts.s(R.string.watch_full_text_contents, contents)
                )
            }
            automationEnded -> alert(Texts.s(R.string.watch_auto_title), Texts.s(R.string.watch_auto_text))
        }
    }

    companion object {
        const val CHANNEL_ALERTS = "alerts"
        const val CHANNEL_SERVICE = "watch"
        const val PERSISTENT_ID = 1001
        const val ALERT_ID = 1002

        fun start(ctx: Context) {
            val i = Intent(ctx, WatchService::class.java)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
                else ctx.startService(i)
            }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, WatchService::class.java))
        }
    }
}
