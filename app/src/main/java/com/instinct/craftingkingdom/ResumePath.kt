package com.instinct.craftingkingdom

/**
 * Coming back to the game is not the same as arriving in it.
 *
 * The away report was built in the open effect only, so it ran on a cold open and never on a
 * resume: an hour in another app came back to whatever the tick happened to say next, and nothing
 * about the store, the automations or the gift, while the same hour with the game shut said all of
 * it. This is the same report, from the same [AwayReport.build], on the way back in.
 *
 * The two faults this has to avoid are the ones he has reported before. Said twice: the report
 * says what finished, so the tick that lands on the return must not say the same finishes again,
 * which is why the return is caught up here and the live tick is skipped for that second. Said on
 * an open: a cold open already builds its own report, so a return only counts when the game
 * actually left the front first.
 */
object ResumePath {

    /** what one look at the clock says about how he arrived */
    sealed class Return {
        /** the game has not left the front since it was composed: this is an open, not a return */
        object First : Return()

        /** he came back within the minute, so there is nothing to report */
        object Soon : Return()

        /** he was away long enough to have missed something */
        data class Back(val awayMs: Long) : Return()
    }

    /**
     * Where he went and when he came back.
     *
     * The moment he leaves is kept by the activity, not by the round, because it is about this
     * phone's clock and this app's life rather than about the game he is playing.
     */
    class Watch(private val minAwayMs: Long = AwayReport.MIN_AWAY_MS) {
        private var leftAt = 0L

        /** he left the front, at this moment */
        fun left(now: Long) {
            leftAt = now
        }

        /** one look, which spends the leaving so a return is only ever seen once */
        fun arrived(now: Long): Return {
            val left = leftAt
            leftAt = 0L
            if (left <= 0L) return Return.First
            val away = now - left
            if (away < minAwayMs) return Return.Soon
            return Return.Back(away)
        }
    }

    /**
     * Everything that happened while he was in another app, caught up and said in one line.
     *
     * It is [Engine.tick], the catch-up tick, and never [Engine.tickLive]: the two house rules act
     * only while he is watching, and a rule that sold what the factory made while he was in a call
     * would be selling goods he was never told about. The count of finishes goes to the report, so
     * the line says what finished instead of leaving it to the tick.
     *
     * Null when there is nothing worth saying, which is what a return within the minute gets: the
     * catch-up still happens, so the tick after it has nothing left to announce.
     */
    fun report(s: GameState, now: Long, lastOpenMs: Long, finishedBefore: Int = 0): Msg? {
        Engine.ensureBaselines(s)
        val caughtUp = Engine.tick(s, now)
        Engine.tickBoosts(s, now)
        Engine.tickChest(s, now)
        // what the catch-up just finished, plus what finished while the app was in the background:
        // those ticks already happened, so their count is the only record of them
        return AwayReport.build(s, now, lastOpenMs, (caughtUp?.finished ?: 0) + finishedBefore)
    }
}
