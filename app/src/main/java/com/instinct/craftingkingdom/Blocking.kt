package com.instinct.craftingkingdom

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings as DeviceSettings

/**
 * What the system says about this game's notifications, asked fresh every time it is wanted.
 *
 * The permission is requested once on launch and the answer was thrown away, so a denial was
 * invisible: the permanent line and the full-store alert could never arrive, and Options still
 * offered to turn notifications on. This is the check that makes that visible, and it reads the
 * system rather than a remembered answer, because he can change it in the phone's settings while
 * the game is in the background.
 *
 * Two answers matter and both are asked: whether the app may post at all, and whether the alerts
 * channel itself is off, because Android lets the game keep the permission and still silence one
 * channel.
 */
object Blocking {

    /** true while the system is stopping this game's alerts, at app level or on the alerts channel */
    fun reasons(ctx: Context): Boolean {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        if (!nm.areNotificationsEnabled()) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = nm.getNotificationChannel(WatchService.CHANNEL_ALERTS)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return true
        }
        return false
    }

    /**
     * True while the phone itself is silencing this game's alerts: do not disturb, or a mode.
     *
     * The other two checks ask whether this app may post and whether its channel is on. A phone in
     * do not disturb silences the full-store alert just as thoroughly, and the game used to say
     * nothing about it, so an alert he was relying on simply never came. This is the answer, not an
     * offer to change his phone's mode: which mode the phone is in is his to choose.
     */
    fun silencedByMode(ctx: Context): Boolean {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        val filter = runCatching { nm.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_ALL)
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    /** the game's own notification page, not the phone's general settings */
    fun openSettings(ctx: Context) {
        val intent = Intent(DeviceSettings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(DeviceSettings.EXTRA_APP_PACKAGE, ctx.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }
}
