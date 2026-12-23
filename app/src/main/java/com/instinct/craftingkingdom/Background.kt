package com.instinct.craftingkingdom

/**
 * What the game does while he is in another app.
 *
 * Two things have to be true at once, and round seven nearly shipped with only the second. The
 * watcher reads the save file to decide whether the store is full, so that file has to keep moving
 * while the app is in the background, which means the loop keeps ticking and keeps saving. And
 * nothing may be said, and no house rule may fire, because he is not there to hear it and a rule
 * that sold what the factory made while he was in a call is the thing round six forbade.
 *
 * So the background step is [Engine.tick], the catch-up tick, never [Engine.tickLive]: the two
 * house rules live only in the live one. What finished is returned rather than spoken, and
 * [BackgroundTally] holds it until he comes back, where the report names it once.
 *
 * The tally is memory, not the save, and it does not need to survive a process kill: a killed
 * process is a cold open, and a cold open catches up from the file and reports from that.
 */
object BackgroundTick {

    /** what one background second did */
    data class Step(val finished: Int, val changed: Boolean)

    fun step(s: GameState, now: Long): Step {
        Engine.ensureBaselines(s)
        val r = Engine.tick(s, now)
        val boostGold = Engine.tickBoosts(s, now)
        Engine.tickChest(s, now)
        return Step(r?.finished ?: 0, r != null || boostGold > 0L)
    }
}

/** The cycles that finished while he was away, waiting to be named by the report on his return. */
class BackgroundTally {
    var finished: Int = 0
        private set

    fun add(n: Int) {
        if (n > 0) finished += n
    }

    /** the count, and the tally starts again: a report is said once */
    fun take(): Int {
        val n = finished
        finished = 0
        return n
    }
}
