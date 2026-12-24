package com.instinct.craftingkingdom

/**
 * What an active boost slot says. It used to give the name and the minutes left, so he had to
 * remember what Salesman or Bag of Gold actually does; it now says the effect as well.
 */
object BoostLine {

    fun active(s: GameState, number: Int, slot: BoostSlot, now: Long): String {
        // a boost in its last minute has one minute left, not zero
        val left = Minutes.left(slot.expiresAt - now)
        val boost = Data.boost(slot.boostId)
            ?: return Texts.s(R.string.boost_slot_active, number, boostName(slot.boostId), left)
        return Texts.s(
            R.string.boost_slot_active_effect,
            number,
            boostName(slot.boostId),
            left,
            boostEffectText(s, boost)
        )
    }
}
