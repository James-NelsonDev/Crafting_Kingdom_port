package com.instinct.craftingkingdom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
    /** the words on the permanent notification now, so it is only re-posted when they change */
    private var lastPersistent = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(localised(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        Texts.install(this)
        // the alert names the goods in the store, which needs the game data
        runCatching { Data.load(this) }
        ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // the permanent line says where he stands from the first moment, read from the save the
        // app last wrote, and falls back to the plain sentence only when there is no save yet
        val opening = runCatching { saveJson()?.let { state -> statusLine(state, System.currentTimeMillis()) } }
            .getOrNull() ?: Texts.s(R.string.watch_text)
        lastPersistent = opening
        startForeground(PERSISTENT_ID, persistent(opening))
        if (job == null) {
            job = scope.launch {
                while (isActive) {
                    // the pulse Options reads: written here, by the loop, on every pass, so it
                    // exists only while this service is actually running
                    WatchHeartbeat.write(this@WatchService, System.currentTimeMillis())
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

    private fun persistent(text: String): Notification =
        Notification.Builder(this, CHANNEL_SERVICE)
            .setContentTitle(Texts.s(R.string.watch_title))
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()

    /** the save the app last wrote, or null when it has never been written */
    private fun saveJson(): JSONObject? {
        val f = File(filesDir, "game.json")
        if (!f.exists()) return null
        return runCatching { JSONObject(f.readText()) }.getOrNull()
    }

    private fun statusLine(state: JSONObject, now: Long): String =
        WatchStatus.line(WatchStatus.read(state, now), now)

    /**
     * Re-posts the permanent notification only when its words have changed: the store's count, the
     * number of automations running and the countdown to the next one. Between changes the line
     * stays as it was, so the shade is not rewritten for nothing.
     */
    private fun refreshPersistent(state: JSONObject, now: Long) {
        val text = runCatching { statusLine(state, now) }.getOrNull() ?: return
        if (text == lastPersistent) return
        lastPersistent = text
        runCatching {
            getSystemService(NotificationManager::class.java).notify(PERSISTENT_ID, persistent(text))
        }
    }

    private fun checkOnce() {
        val f = File(filesDir, "game.json")
        if (!f.exists()) return
        val state = runCatching { JSONObject(f.readText()) }.getOrNull() ?: return
        val now = System.currentTimeMillis()
        // the permanent line follows the same save, on every pass, before anything is alerted
        refreshPersistent(state, now)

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
                postFullAlert(this, contents, now)
            }
            automationEnded -> postAlert(
                this,
                Texts.s(R.string.watch_auto_title),
                Texts.s(R.string.watch_auto_text)
            )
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

        /**
         * The two channels, made whenever they might be missing. They used to be made only in the
         * service's own creation, which was fine while the service posted every alert; the test
         * row posts one with the service stopped, and a notification on a channel that does not
         * exist is dropped without a word on Android 8 and later.
         */
        fun ensureChannels(ctx: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, Texts.s(R.string.watch_channel_alerts), NotificationManager.IMPORTANCE_DEFAULT)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_SERVICE, Texts.s(R.string.watch_channel_service), NotificationManager.IMPORTANCE_LOW)
            )
        }

        /**
         * One alert, built in one place. Everything that posts an alert comes through here, so the
         * test row posts exactly the notification the watcher posts, action and all.
         */
        fun postAlert(ctx: Context, title: String, text: String, action: PendingIntent? = null) {
            val builder = Notification.Builder(ctx, CHANNEL_ALERTS)
                .setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setAutoCancel(true)
            // the alert about a full store carries the sale itself, so the press is the answer
            if (action != null) builder.addAction(0, Texts.s(R.string.watch_full_action), action)
            runCatching {
                ctx.getSystemService(NotificationManager::class.java)?.notify(ALERT_ID, builder.build())
            }
        }

        /**
         * The full-store alert, armed with a token for this alert and no other. The watcher calls
         * this when the store fills while the game is shut; the Options test row calls it so he can
         * meet the alert and its action without waiting for a store to fill. The token and the
         * intent are the real ones, so the press lands in [AlertAction.perform] like any other.
         */
        fun postFullAlert(ctx: Context, contents: String, now: Long) {
            ensureChannels(ctx)
            val token = now.toString()
            AlertToken.arm(AlertToken.store(ctx), token)
            val text = if (contents.isEmpty()) Texts.s(R.string.watch_full_text)
            else Texts.s(R.string.watch_full_text_contents, contents)
            postAlert(ctx, Texts.s(R.string.watch_full_title), text, AlertAction.pending(ctx, token))
        }
    }
}
