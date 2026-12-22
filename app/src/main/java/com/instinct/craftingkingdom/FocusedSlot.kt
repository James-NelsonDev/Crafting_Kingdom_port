package com.instinct.craftingkingdom

/**
 * Which slot row he is actually on.
 *
 * The production sound belongs to a slot, not to a site: in the original game a player only hears
 * it while the cursor is on a producing slot, and every slot keeps its own timer. So both the sound
 * that loops and the sound that says a cycle is done ask this one question, and they cannot drift
 * apart: the row under his focus is a slot at the site he is on, or there is no slot at all.
 */
object FocusedSlot {

    /**
     * [focused] is the row the focus sits on, [selected] the row he last pressed. The focus wins
     * when it names a row; a screen reader that keeps the focus on the heading falls back to the
     * row he last pressed, which is where he left the sound.
     */
    fun at(screen: Screen?, focused: Pair<String, Int>?, selected: Pair<String, Int>?): Pair<String, Int>? {
        val site = (screen as? Screen.Location)?.name ?: return null
        val row = focused ?: selected ?: return null
        return if (row.first == site) row else null
    }

    /** true only for a slot that is producing right now: an idle slot is silent */
    fun isProducing(s: GameState, slot: Pair<String, Int>?): Boolean {
        val at = slot ?: return false
        return s.locations[at.first]?.slots?.getOrNull(at.second)?.producing == true
    }
}
