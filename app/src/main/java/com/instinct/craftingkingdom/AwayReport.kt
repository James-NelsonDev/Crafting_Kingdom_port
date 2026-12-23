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

        // the two times that matter at the moment he comes back, which is the only decision he has
        // then: when the store fills, and when the first automation runs out. Each is left out when
        // it does not exist, and with neither the report ends where it always did.
        val times = mutableListOf<String>()
        RateWords.storeFillPhrase(s)?.let { times.add(Texts.s(R.string.away_store_fills, it)) }
        RateWords.firstAutomationEnd(s, now)?.let { times.add(Texts.s(R.string.away_first_automation_ends, it)) }
        val duration = Durations.until(away)
        val body = parts.joinToString(Texts.s(R.string.list_separator))
        if (times.isEmpty()) return Msg(R.string.away_report, listOf(duration, body))

        return Msg(
            R.string.away_report_times,
            listOf(duration, body, together(times))
        )
    }
}
