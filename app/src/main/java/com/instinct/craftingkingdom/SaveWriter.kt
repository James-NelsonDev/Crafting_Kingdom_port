package com.instinct.craftingkingdom

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Writes the save on a thread of its own, never on the one drawing the screen.
 *
 * Every action used to call the engine's save straight from the composition, and so did the one
 * second clock whenever a production finished: a burst of finishes meant a burst of whole save
 * files written while the screen waited. Now an action only marks the round as changed.
 *
 * The round itself is never read from this thread. The writer asks the drawing thread for a
 * snapshot, which is the only place the round is ever touched, so a save can neither catch a
 * collection half changed nor write a round that is halfway through an action.
 *
 * Two things keep it from writing all day: a burst of changes settles for [debounceMs] and becomes
 * one write, and no two writes happen closer together than [minIntervalMs]. He is never left with
 * an old save for long, because leaving the app writes at once and a new best is written as soon as
 * it happens.
 *
 * A write that fails is said out loud once, and the round stays marked, so the next quiet moment
 * tries again instead of the player losing everything since the last good save in silence.
 */
class SaveWriter(
    /** builds the save text; it runs on the drawing thread, never on the writer's */
    private val snapshot: () -> String,
    /** writes the text that was handed to it */
    private val write: (String) -> Boolean,
    /** runs the snapshot on the drawing thread, and blocks until it is done */
    private val post: ((() -> Unit) -> Unit) = { it() },
    private val onFailure: () -> Unit = {},
    private val debounceMs: Long = 400L,
    private val minIntervalMs: Long = 15_000L
) {

    private val lock = Object()
    /** one writer at a time, including the synchronous write when he leaves the app */
    private val writing = Object()
    private var dirty = false
    private var lastMarkAt = 0L
    private var lastWriteAt = 0L
    private var worker: Thread? = null
    private var stopped = false
    private var failing = false

    /** the round has changed and needs writing; cheap enough to call on every action */
    fun markDirty() {
        synchronized(lock) {
            dirty = true
            lastMarkAt = System.currentTimeMillis()
            if (worker == null) startWorker() else lock.notifyAll()
        }
    }

    /**
     * Writes right now, for the moment he leaves the app: the snapshot is taken here, on the
     * drawing thread, and the write waits for any write already in flight.
     */
    fun saveNow(): Boolean {
        synchronized(lock) { dirty = false }
        val json = runCatching { snapshot() }.getOrNull() ?: return failed()
        return writeLocked(json)
    }

    fun hasUnsavedWork(): Boolean = synchronized(lock) { dirty }

    fun stop() {
        synchronized(lock) {
            stopped = true
            lock.notifyAll()
        }
    }

    private fun startWorker() {
        val t = Thread({ loop() }, "ck-save")
        t.isDaemon = true
        worker = t
        t.start()
    }

    private fun loop() {
        while (true) {
            synchronized(lock) {
                while (!dirty && !stopped) lock.wait()
                if (stopped) {
                    worker = null
                    return
                }
                // let a burst of changes settle: write only once nothing has changed for debounceMs
                while (!stopped) {
                    val left = debounceMs - (System.currentTimeMillis() - lastMarkAt)
                    if (left <= 0L) break
                    lock.wait(left)
                }
                if (stopped) {
                    worker = null
                    return
                }
                // and never more often than the interval, however busy the game is
                while (!stopped) {
                    val left = minIntervalMs - (System.currentTimeMillis() - lastWriteAt)
                    if (left <= 0L) break
                    lock.wait(left)
                }
                if (stopped) {
                    worker = null
                    return
                }
                dirty = false
            }
            // the round is read on the drawing thread and handed over as text
            val json = runCatching { onDrawingThread() }.getOrNull()
            if (json == null) failed() else writeLocked(json)
        }
    }

    private fun onDrawingThread(): String? {
        var json: String? = null
        val done = CountDownLatch(1)
        post {
            json = runCatching { snapshot() }.getOrNull()
            done.countDown()
        }
        // if the drawing thread never answers, the round stays marked and is tried again
        if (!done.await(5, TimeUnit.SECONDS)) return null
        return json
    }

    private fun writeLocked(json: String): Boolean {
        synchronized(writing) {
            val ok = runCatching { write(json) }.getOrDefault(false)
            synchronized(lock) {
                lastWriteAt = System.currentTimeMillis()
                if (ok) {
                    failing = false
                } else {
                    // keep the round marked, so the next quiet moment tries again
                    dirty = true
                    lastMarkAt = System.currentTimeMillis()
                }
            }
            if (!ok) failed()
            return ok
        }
    }

    /** a failure is said once, not once a second while it keeps failing */
    private fun failed(): Boolean {
        var report = false
        synchronized(lock) {
            report = !failing
            failing = true
            dirty = true
            lastMarkAt = System.currentTimeMillis()
        }
        if (report) runCatching { onFailure() }
        return false
    }
}

/**
 * The save the screen wants written the moment the app goes to the background. The screen owns the
 * round, the activity owns the moment, so the activity asks here rather than holding the state.
 */
object SaveOnPause {
    @Volatile private var save: (() -> Unit)? = null

    fun register(f: () -> Unit) { save = f }
    fun clear() { save = null }
    fun run() { save?.invoke() }
}

/** Whether the app is in front, so the clock only counts the time he is actually playing. */
object AppLifecycle {
    @Volatile var inForeground: Boolean = true
}
