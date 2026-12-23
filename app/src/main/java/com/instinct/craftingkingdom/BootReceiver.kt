package com.instinct.craftingkingdom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The watcher after a restart.
 *
 * A phone restarting takes the foreground service with it, and nothing the app carries could bring
 * it back: the only thing that used to start the watcher was leaving the game. So the first time
 * the game starts something without being opened is this receiver, and it is deliberately the
 * narrowest version of that.
 *
 * It reads [Settings.notifications] before it starts anything. A receiver that restarts the watcher
 * on a phone where he has turned notifications off is a defect, not a feature: it would watch for
 * someone who asked not to be watched, and the Options toggle would be a lie. If the toggle is off,
 * this does nothing at all.
 *
 * What it cannot do: a force-stopped app stays stopped, and Android is right to refuse. That is why
 * the heartbeat exists, so the next time he opens the game it says the watcher was not running
 * instead of pretending it was.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!Settings.notifications(context)) return
        WatchService.start(context)
    }
}
