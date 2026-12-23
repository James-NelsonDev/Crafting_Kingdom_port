package com.instinct.craftingkingdom

import android.content.Context

/**
 * The watcher's pulse.
 *
 * Nothing used to tell him whether the thing that watches the store was running. The Options
 * toggle says what he asked for, not what is happening, so a watcher killed by a restart or by the
 * system looked exactly like one that was working, and a day could pass with no alert and nothing
 * saying why.
 *
 * This is the answer, and it is deliberately written in one place only: [WatchService]'s own loop.
 * The app never writes it. A beat that the app could write would be the toggle again, in a
 * different file, and it would say "watching" on a phone where nothing runs. Only the service's
 * minute-by-minute pass can honestly say it looked at the store.
 */
object WatchHeartbeat {

    /**
     * How long a beat is trusted: three of the watcher's minutes, so one pass delayed by the
     * system is not called dead, and a watcher that stopped is called dead inside three minutes.
     */
    const val FRESH_MS = 3 * 60_000L

    fun read(ctx: Context): Long = Settings.watchBeat(ctx)

    /** called by the watcher's loop, never by the app */
    fun write(ctx: Context, at: Long) = Settings.setWatchBeat(ctx, at)

    /** a beat inside the trust window, and not one from a clock that has moved back */
    fun fresh(beat: Long, now: Long): Boolean = beat > 0L && now >= beat && now - beat < FRESH_MS

    /**
     * The Options row, from the heartbeat and the toggle together. The toggle only ever removes the
     * claim: a beat is what earns "watching", and with notifications off the row says plainly that
     * the watcher is off rather than counting down a beat that is not being written.
     */
    fun line(beat: Long, notifications: Boolean, now: Long): String = when {
        !notifications -> Texts.s(R.string.options_watch_off)
        beat <= 0L -> Texts.s(R.string.options_watch_never)
        fresh(beat, now) -> Texts.s(R.string.options_watch_alive, Durations.until(now - beat))
        else -> Texts.s(R.string.options_watch_stale, Durations.until(now - beat))
    }
}
