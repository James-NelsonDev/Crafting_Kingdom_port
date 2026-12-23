package com.instinct.craftingkingdom

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences

/**
 * The button on the full-store alert, and the only place in the game where an action is taken from
 * outside it.
 *
 * Three rules hold it together. The press carries a one-shot token that the watcher armed when it
 * posted the alert, and the token is spent before anything else happens, so one press can never
 * sell twice, even if Android hands the same intent back after the process was killed. The sale is
 * worked out against the save as it is at the moment of the press, never against the save the alert
 * was posted from, and it only happens while the store is still full: if he has already made room
 * the press says so and sells nothing. And the sale is the one the city's own row makes, everything
 * except what the estate is waiting for, so a sale he did not watch cannot take the goods his
 * estate needs.
 *
 * There is deliberately no undo. A sale he watched can be taken back; one that happened from the
 * shade while the app was shut is not a sale he saw happen, and an undo row for it would be an
 * offer to argue with a decision he never made.
 */
class AlertPress(val token: String)

object AlertAction {

    /** the intent action, so a plain launch of the app is never mistaken for a press */
    const val ACTION = "com.instinct.craftingkingdom.action.SELL_FROM_ALERT"

    /** the one-shot token, armed by the watcher when it posts the alert */
    const val EXTRA_TOKEN = "com.instinct.craftingkingdom.extra.ALERT_TOKEN"

    const val REQUEST_CODE = 2001

    /**
     * The flags the press opens with: the game that is already running is brought to the front
     * rather than stacked a second time, and the press works from outside the app.
     */
    const val FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP

    /**
     * The intent the alert's action opens: the app itself, carrying the token. The manifest
     * declares the activity singleTop so a game that is already running gets onNewIntent.
     */
    fun intent(ctx: Context, token: String): Intent =
        Intent(ctx, MainActivity::class.java).apply {
            action = ACTION
            putExtra(EXTRA_TOKEN, token)
            flags = FLAGS
        }

    fun pending(ctx: Context, token: String): PendingIntent =
        PendingIntent.getActivity(
            ctx,
            REQUEST_CODE,
            intent(ctx, token),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /**
     * What a launch asks for, decided from the two values the intent carries: the token, when this
     * really was the alert's action, and nothing for a plain launch or an action with no token.
     */
    fun pressFrom(action: String?, token: String?): AlertPress? {
        if (action != ACTION) return null
        val clean = token?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return AlertPress(clean)
    }

    /**
     * The press a launch intent carries, and the extra is taken off the intent as it is read, so
     * the same intent object cannot ask twice.
     */
    fun take(intent: Intent?): AlertPress? {
        if (intent == null) return null
        val press = pressFrom(intent.action, intent.getStringExtra(EXTRA_TOKEN)) ?: return null
        intent.removeExtra(EXTRA_TOKEN)
        return press
    }

    /**
     * The sale the press asks for, against the save as it is now.
     *
     * Nothing is sold unless the store is still full: the alert was about a store that had stopped
     * production, and a press that arrived after he had already made room is answered with a
     * sentence rather than with a sale of goods he chose to keep. A store full of nothing but what
     * the estate needs is the other no-op, and the engine's own words say why.
     */
    fun act(s: GameState): Msg {
        val cap = s.storageCap
        val used = s.storageUsed()
        if (cap <= 0 || used < cap) return Msg(R.string.alert_sell_not_full, sound = "error")
        if (Selling.sellAllButEstateValue(s) <= 0L) {
            return Msg(R.string.sell_all_but_estate_none, sound = "error")
        }
        val sold = Selling.sellAllButEstate(s)
        // no undo for a sale he did not watch, so the record the undo row reads is cleared here
        s.lastSale = null
        return sold
    }

    /**
     * The whole press: the token is spent first, and only then is anything sold. A token that was
     * already spent, or that belongs to an alert the watcher has replaced, sells nothing and says
     * nothing, because there is nothing he did that needs an answer.
     */
    fun perform(store: AlertToken.Store, s: GameState, token: String): Msg? {
        if (!AlertToken.consume(store, token)) return null
        return act(s)
    }

    /** the alert has done its job, so it leaves the shade instead of offering the action again */
    fun dismiss(ctx: Context) {
        runCatching {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(WatchService.ALERT_ID)
        }
    }
}

/**
 * The one-shot token the alert's action carries.
 *
 * The watcher arms it when it posts a full-store alert, and the app spends it the first time that
 * press arrives. Spending is the test: a second press of the same notification, a relaunch from the
 * same intent after the process died, or a press that arrives twice because the activity was
 * created again all find nothing to spend and do nothing.
 *
 * The store is an interface so the rule can be tested without a phone; the app's store is the
 * phone's own preferences.
 */
object AlertToken {
    private const val FILE = "ck_alert"
    private const val KEY = "pending"

    interface Store {
        fun read(): String?
        fun write(token: String?)
    }

    private class Prefs(private val prefs: SharedPreferences) : Store {
        override fun read(): String? = prefs.getString(KEY, "")
        override fun write(token: String?) {
            val editor = prefs.edit()
            if (token == null) editor.remove(KEY) else editor.putString(KEY, token)
            editor.apply()
        }
    }

    fun store(ctx: Context): Store = Prefs(ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE))

    fun arm(store: Store, token: String) {
        if (token.isEmpty()) return
        store.write(token)
    }

    fun consume(store: Store, token: String): Boolean {
        if (token.isEmpty()) return false
        if (store.read() != token) return false
        store.write(null)
        return true
    }
}
