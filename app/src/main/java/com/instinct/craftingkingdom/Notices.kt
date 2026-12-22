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

    /** forget what was last seen: the next look is the baseline and says nothing */
    fun reset() {
        started = false
    }

    /** at most one line, or null when nothing has changed since the last look */
    fun diff(s: GameState, now: Long): Msg? {
        val ready = claimableCount(s)
        val running = automatedCount(s, now)
        val active = activeBoosts(s, now)
        val chestWaiting = Engine.chestAvailable(s, now)
        val giftWaiting = Engine.princessCanClaim(s, now)

        val before = Snapshot(claimable, automated, boosts, chest, gift)
        claimable = ready
        automated = running
        boosts = active
        chest = chestWaiting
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
        if (chestWaiting && !before.chest) parts.add(Texts.s(R.string.notice_chest))
        if (giftWaiting && !before.gift) parts.add(Texts.s(R.string.notice_gift))
        if (parts.isEmpty()) return null

        return Msg(
            R.string.notice_line,
            listOf(parts.joinToString(Texts.s(R.string.list_separator))),
            urgency = Urgency.LATER
        )
    }

    private data class Snapshot(val claimable: Int, val automated: Int, val boosts: Int, val chest: Boolean, val gift: Boolean)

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
