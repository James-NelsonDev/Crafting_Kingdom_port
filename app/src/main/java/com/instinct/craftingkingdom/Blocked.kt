package com.instinct.craftingkingdom

/**
 * Why nothing in the factory is producing, in one line the map can say.
 *
 * Every slot already says why it is idle, but only inside its own site, so from the map a factory
 * that stopped an hour ago looks exactly like one that is working and the reason is behind a screen
 * he has to guess at. This answers it for the whole factory and nothing else: the store full, how
 * many slots are short of ingredients, how many have no good chosen, how many automations have run
 * out, and how many are simply waiting for a tap, plus the one thing that starts it again.
 *
 * It says nothing at all when something is producing, and nothing when he owns no site yet: there
 * is no factory to explain, and a row that says "nothing is producing" to a player who has not
 * bought his first site is a placeholder rather than an answer.
 */
object Blocked {

    /** how the idle slots divide up, so a test and a screen can read the counts apart from the words */
    data class Counts(
        val producing: Int,
        val shortOfIngredients: Int,
        val noGoodChosen: Int,
        val automationRanOut: Int,
        val waitingToStart: Int
    ) {
        val ownedSlots: Int
            get() = producing + shortOfIngredients + noGoodChosen + automationRanOut + waitingToStart
    }

    /**
     * What every owned slot is doing, counted by the reason it is not producing.
     *
     * The order inside a slot is the order of the fix: no good chosen is a choice, a missing
     * ingredient is a good to make, and an automation that ran out is one tap on the site. A slot
     * with no product cannot be short of anything, and the store being full is not counted per
     * slot because it stops all of them at once for the same reason.
     */
    fun count(s: GameState, now: Long): Counts {
        var producing = 0
        var short = 0
        var noGood = 0
        var ranOut = 0
        var waiting = 0
        val full = s.storageUsed() >= s.storageCap
        for (st in s.locations.values) {
            if (!st.owned) continue
            for (slot in st.slots) {
                if (slot.producing) {
                    producing++
                    continue
                }
                val p = Data.product(slot.product)
                when {
                    p == null -> noGood++
                    full -> short++
                    !Engine.hasIngredients(s, p) -> short++
                    slot.automationOwned && slot.autoUntil <= now -> ranOut++
                    else -> waiting++
                }
            }
        }
        return Counts(producing, short, noGood, ranOut, waiting)
    }

    /**
     * The line for the map, or null when there is nothing to say: something is producing, or there
     * is no factory yet.
     */
    fun line(s: GameState, now: Long): String? {
        val c = count(s, now)
        if (c.producing > 0 || c.ownedSlots == 0) return null
        // a full store is the one reason that stops every slot at once, so it is said alone and
        // the answer to it is selling rather than starting anything
        if (s.storageUsed() >= s.storageCap) return Texts.s(R.string.blocked_store_full)

        val parts = mutableListOf<String>()
        if (c.shortOfIngredients > 0) {
            parts.add(
                if (c.shortOfIngredients == 1) Texts.s(R.string.blocked_short_one)
                else Texts.s(R.string.blocked_short_many, c.shortOfIngredients)
            )
        }
        if (c.noGoodChosen > 0) {
            parts.add(
                if (c.noGoodChosen == 1) Texts.s(R.string.blocked_no_good_one)
                else Texts.s(R.string.blocked_no_good_many, c.noGoodChosen)
            )
        }
        if (c.automationRanOut > 0) {
            parts.add(
                if (c.automationRanOut == 1) Texts.s(R.string.blocked_automation_one)
                else Texts.s(R.string.blocked_automation_many, c.automationRanOut)
            )
        }
        if (c.waitingToStart > 0) {
            parts.add(
                if (c.waitingToStart == 1) Texts.s(R.string.blocked_waiting_one)
                else Texts.s(R.string.blocked_waiting_many, c.waitingToStart)
            )
        }
        // every slot stopped and none of the four reasons fits: say so rather than nothing
        if (parts.isEmpty()) return null

        val reasons = parts.joinToString(Texts.s(R.string.list_separator))
        // with only automations run out the fix is on the site; anything else is started with a tap
        val action = if (c.automationRanOut > 0 && c.shortOfIngredients + c.noGoodChosen + c.waitingToStart == 0) {
            Texts.s(R.string.blocked_act_automation)
        } else {
            Texts.s(R.string.blocked_act_start)
        }
        return Texts.s(R.string.blocked_head, reasons) + " " + action
    }
}
