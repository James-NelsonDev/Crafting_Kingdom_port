package com.instinct.craftingkingdom

/**
 * What happened while he was looking somewhere else, said in one line.
 *
 * A quest becoming claimable, automation running out, a boost ending, a chest appearing while he is
 * off the map, the princess gift opening: each of these used to happen in silence, because the tick
 * that clears a timer has nothing to say. Announcing them one by one would be worse than silence
 * when fifty two chains finish together, so everything that changed since the last look goes into
 * one line, with a count where a count is what he needs.
 */
class Notices {

    private var claimable = 0
    private var automated = 0
    private var boosts = 0
    private var chest = false
    private var gift = false
    private var started = false
    private var lastLineAt = 0L
    private var scannedAt = 0L
    private var scannedClaims = -1
    private var scanned = 0

    /** at most one line this often, however busy the game is */
    private val gapMs = 20_000L
    /** the ladder is only walked this often, and at once when a claim changes it */
    private val scanMs = 10_000L

    /** forget what was last seen: the next look is the baseline and says nothing */
    fun reset() {
        started = false
    }

    /** at most one line, or null when nothing has changed since the last look */
    fun diff(s: GameState, now: Long, onMap: Boolean = false): Msg? {
        val ready = claimableNow(s, now)
        val running = automatedCount(s, now)
        val active = activeBoosts(s, now)
        val chestWaiting = Engine.chestAvailable(s, now)
        val giftWaiting = Engine.princessCanClaim(s, now)

        val before = Snapshot(claimable, automated, boosts, chest, gift)
        claimable = ready
        automated = running
        boosts = active
        // a chest he is standing next to is not counted as told: it is news when he leaves the map
        chest = chestWaiting && (!onMap || before.chest)
        gift = giftWaiting
        // the first look is where he already is: it is not news
        if (!started) {
            started = true
            return null
        }

        val parts = mutableListOf<String>()
        if (ready > before.claimable) {
            val more = ready - before.claimable
            parts.add(
                if (more == 1) Texts.s(R.string.notice_quest_ready)
                else Texts.s(R.string.notice_quests_ready, more)
            )
        }
        if (running < before.automated) parts.add(Texts.s(R.string.notice_automation_done))
        if (active < before.boosts) parts.add(Texts.s(R.string.notice_boost_ended))
        // a chest is only news while he is not standing on the map, where he can already hear it
        if (chestWaiting && !before.chest && !onMap) parts.add(Texts.s(R.string.notice_chest))
        if (giftWaiting && !before.gift) parts.add(Texts.s(R.string.notice_gift))
        if (parts.isEmpty()) return null
        // one line at a time: what changed during the gap is still here for the next line, because
        // the snapshot above is only kept when a line is actually said
        if (now - lastLineAt < gapMs && lastLineAt != 0L) {
            claimable = before.claimable
            automated = before.automated
            boosts = before.boosts
            chest = before.chest
            gift = before.gift
            return null
        }
        lastLineAt = now

        return Msg(
            R.string.notice_line,
            listOf(parts.joinToString(Texts.s(R.string.list_separator))),
            urgency = Urgency.LATER
        )
    }

    private data class Snapshot(val claimable: Int, val automated: Int, val boosts: Int, val chest: Boolean, val gift: Boolean)

    /**
     * The claimable count, without walking the whole ladder every second: it is taken when a claim
     * changes it, and otherwise at most every ten seconds. This runs on the drawing thread.
     */
    private fun claimableNow(s: GameState, now: Long): Int {
        val claimsChanged = s.claims.size != scannedClaims
        if (!claimsChanged && scannedAt != 0L && now - scannedAt < scanMs) return scanned
        scanned = claimableCount(s)
        scannedClaims = s.claims.size
        scannedAt = now
        return scanned
    }

    /** every step that is open, unfinished and already complete: what he could claim right now */
    fun claimableCount(s: GameState): Int {
        var n = 0
        for (q in Data.quests) {
            if (s.claims.contains(q.id)) continue
            if (!Engine.chainUnlocked(s, q)) continue
            if (!Engine.isComplete(s, q)) continue
            n++
        }
        return n
    }

    fun automatedCount(s: GameState, now: Long): Int =
        s.locations.values.filter { it.owned }.sumOf { st -> st.slots.count { it.autoUntil > now } }

    fun activeBoosts(s: GameState, now: Long): Int = s.boostSlots.count { it.active && it.expiresAt > now }
}
