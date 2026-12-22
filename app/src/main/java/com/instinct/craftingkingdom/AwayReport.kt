package com.instinct.craftingkingdom

/**
 * What he missed while the app was closed, in one line, when he opens it again.
 *
 * Everything he needs to know on coming back used to arrive as a burst of separate messages, or not
 * at all: the store had filled, three slots had finished, automation had run out, and the princess
 * was waiting. One line answers all of it, and says nothing at all when there is nothing to say.
 */
object AwayReport {

    /** below this he has only just been here, and being told he was away for seconds is noise */
    const val MIN_AWAY_MS = 60_000L

    /**
     * Two things that both have to be heard, said as one utterance: the app speaks with a flush, so
     * a second message would cut the first off rather than follow it.
     */
    fun together(parts: List<String>): String =
        parts.filter { it.isNotBlank() }
            .joinToString(" ") { it.trimEnd('.', ' ') + "." }
            .trim()

    fun build(s: GameState, now: Long, lastOpenMs: Long, finished: Int): Msg? {
        // a first run has no last visit to be away from
        if (lastOpenMs <= 0L) return null
        val away = now - lastOpenMs
        if (away < MIN_AWAY_MS) return null

        val stocked = s.storageUsed()
        val worth = Engine.sellAllValue(s)
        val automated = s.locations.values
            .filter { it.owned }
            .sumOf { st -> st.slots.count { it.autoUntil > now } }
        val gift = Engine.princessCanClaim(s, now)

        // nothing happened: silence is the right answer
        if (finished <= 0 && stocked <= 0 && automated <= 0 && !gift) return null

        val parts = mutableListOf<String>()
        // a full store is the one thing that actually stopped the game, so it comes first
        if (stocked >= s.storageCap) parts.add(Texts.s(R.string.away_store_full))
        else if (stocked > 0) parts.add(Texts.s(R.string.away_store, stocked, Engine.fmt(worth)))
        if (finished > 0) parts.add(Texts.s(R.string.away_finished, finished))
        if (automated > 0) parts.add(Texts.s(R.string.away_automated, automated))
        if (gift) parts.add(Texts.s(R.string.away_gift))

        return Msg(
            R.string.away_report,
            listOf(Durations.until(away), parts.joinToString(Texts.s(R.string.list_separator)))
        )
    }
}
