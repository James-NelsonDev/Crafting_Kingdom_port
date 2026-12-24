package com.instinct.craftingkingdom

import org.json.JSONObject

/**
 * What the permanent notification says, read from the same save the watcher already parses.
 *
 * The line used to be one fixed sentence, which is the same words whether the store is empty or
 * full and whether nothing or five automations are running. This is the standing answer to "where
 * do I stand" in the one place he can read it without opening the game: what the store holds, how
 * many automations are running, and how long the next one has left.
 *
 * The countdown is a length of time, in the same words every other screen uses, so it needs no
 * timezone arithmetic from him. It is rounded up to five minutes, which is the number he acts on
 * and the step the shade can live with: a countdown to the minute changes its words every sixty
 * seconds, and every change re-posts the notification, so the line would rewrite itself all day
 * and TalkBack would read a line that never settles. Five minutes is also the smallest promise
 * that is never wrong, because it rounds up.
 */
object WatchStatus {

    data class Snapshot(val used: Int, val cap: Int, val running: Int, val nextEndsAt: Long)

    /** what the store holds, from the save's own shape */
    fun storageUsed(state: JSONObject): Int {
        var used = 0
        state.optJSONObject("storage")?.let { storage ->
            storage.keys().forEach { k -> used += storage.optInt(k, 0) }
        }
        return used
    }

    /** true when the store is at or over its cap, which is the moment every slot stops */
    fun isFull(state: JSONObject): Boolean {
        val cap = state.optInt("storageCap", 0)
        return cap > 0 && storageUsed(state) >= cap
    }

    /** true when an automation has run out since it was last seen running */
    fun automationEnded(state: JSONObject, now: Long): Boolean {
        var ended = false
        state.optJSONObject("locations")?.let { locs ->
            locs.keys().forEach { name ->
                val slots = locs.optJSONObject(name)?.optJSONArray("slots") ?: return@forEach
                for (i in 0 until slots.length()) {
                    val until = slots.optJSONObject(i)?.optLong("autoUntil", 0L) ?: 0L
                    if (until in 1 until now) ended = true
                }
            }
        }
        return ended
    }

    /** the store, the automations and the soonest finish, read from the save's own shape */
    fun read(state: JSONObject, now: Long): Snapshot {
        val used = storageUsed(state)
        val cap = state.optInt("storageCap", 0)
        var running = 0
        var soonest = 0L
        state.optJSONObject("locations")?.let { locs ->
            locs.keys().forEach { name ->
                val loc = locs.optJSONObject(name) ?: return@forEach
                // a site he has not built is not producing and has nothing running
                if (!loc.optBoolean("owned", false)) return@forEach
                val slots = loc.optJSONArray("slots") ?: return@forEach
                for (i in 0 until slots.length()) {
                    val until = slots.optJSONObject(i)?.optLong("autoUntil", 0L) ?: 0L
                    if (until > now) {
                        running++
                        if (soonest == 0L || until < soonest) soonest = until
                    }
                }
            }
        }
        return Snapshot(used, cap, running, soonest)
    }

    /** how long a countdown waits before its words change: five minutes, as he counts them */
    const val COUNTDOWN_STEP_MS = 5 * 60_000L

    /**
     * The time left, rounded up to the next five minutes, so the words change once per five and
     * never promise something sooner than it comes. A countdown that has already run out is left
     * alone: it is not the watcher's to say anything about.
     */
    fun countdown(ms: Long): Long {
        if (ms <= 0L) return ms
        return ((ms + COUNTDOWN_STEP_MS - 1) / COUNTDOWN_STEP_MS) * COUNTDOWN_STEP_MS
    }

    /** the whole line: the store first, then the automations, as two sentences he can read alone */
    fun line(s: Snapshot, now: Long): String {
        val store = when {
            s.used <= 0 -> Texts.s(R.string.watch_now_store_empty)
            s.cap > 0 && s.used >= s.cap -> Texts.s(R.string.watch_now_store_full, s.cap)
            s.cap > 0 -> Texts.s(R.string.watch_now_store, s.used, s.cap)
            else -> Texts.s(R.string.watch_now_store_empty)
        }
        val auto = when {
            s.running <= 0 -> Texts.s(R.string.watch_now_no_automation)
            s.running == 1 ->
                Texts.s(R.string.watch_now_one_automation, Durations.until(countdown(s.nextEndsAt - now)))
            else ->
                Texts.s(R.string.watch_now_automations, s.running, Durations.until(countdown(s.nextEndsAt - now)))
        }
        return store + " " + auto
    }
}
