package com.instinct.craftingkingdom

/**
 * Writes the save on a thread of its own, never on the one drawing the screen.
 *
 * Every action used to call the engine's save straight from the composition, and so did the one
 * second clock whenever a production finished: a burst of finishes meant a burst of whole save
 * files written while the screen waited. Now an action only marks the round as changed. One writer
 * thread picks that up, waits for a short quiet moment so a burst becomes one write, and writes it.
 *
 * A write that fails is said out loud once, and the round stays marked, so the next quiet moment
 * tries again instead of the player losing everything since the last good save in silence.
 */
class SaveWriter(
    private val write: () -> Boolean,
    private val onFailure: () -> Unit = {},
    private val debounceMs: Long = 400L
) {

    private val lock = Object()
    private var dirty = false
    private var lastMarkAt = 0L
    private var worker: Thread? = null
    private var stopped = false
    private var failing = false

    /** the round has changed and needs writing; cheap enough to call on every action */
    fun markDirty() {
        synchronized(lock) {
            dirty = true
            lastMarkAt = System.currentTimeMillis()
            val running = worker
            if (running == null) startWorker() else lock.notifyAll()
        }
    }

    /** writes right now, for the moment he leaves the app; nothing is left for the writer to do */
    fun saveNow(): Boolean {
        synchronized(lock) { dirty = false }
        return attempt()
    }

    /** true when there is something not yet written, so a caller can decide to flush */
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
                // let a burst settle: write only once nothing has changed for debounceMs
                while (!stopped) {
                    val left = debounceMs - (System.currentTimeMillis() - lastMarkAt)
                    if (left <= 0L) break
                    lock.wait(left)
                }
                if (stopped) {
                    worker = null
                    return
                }
                dirty = false
            }
            // outside the lock, so a change made while the file is being written is not lost
            attempt()
        }
    }

    private fun attempt(): Boolean {
        val ok = runCatching { write() }.getOrDefault(false)
        var report = false
        synchronized(lock) {
            if (ok) {
                failing = false
            } else {
                // keep the round marked, so the next quiet moment tries again
                dirty = true
                lastMarkAt = System.currentTimeMillis()
                report = !failing
                failing = true
            }
        }
        if (report) runCatching { onFailure() }
        return ok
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
