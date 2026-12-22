package com.instinct.craftingkingdom

/**
 * What the automation row on a site says. It used to name the price without saying what the money
 * buys, so he was asked to spend without being told how long it lasts.
 */
object AutomationLabel {

    fun of(s: GameState, number: Int, location: String, slotIndex: Int): String {
        // the minutes this site gets, not every site's put together
        val minutes = s.automationMinutesAt(location)
        val slot = s.loc(location).slots.getOrNull(slotIndex)
        return if (slot?.automationOwned == true) {
            Texts.s(R.string.automation_restart_free, number, minutes)
        } else {
            Texts.s(R.string.automation_buy, number, Engine.fmt(s.automationPrice(location, slotIndex)), minutes)
        }
    }
}
