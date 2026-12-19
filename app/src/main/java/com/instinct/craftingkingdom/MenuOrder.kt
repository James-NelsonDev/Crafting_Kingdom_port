package com.instinct.craftingkingdom

/**
 * Where the way back sits. On every screen that has one it is the first option, directly under the
 * heading, rather than the last row of the longest list in the game.
 */
object MenuOrder {

    /** Moves the way back to the first option, if the screen has one. */
    fun backFirst(items: MutableList<Item>) {
        val backText = Texts.s(R.string.back_to_map)
        val plainBack = Texts.s(R.string.back)
        // the sub-screens say "Back", which takes him up one level rather than to the map
        val at = items.indexOfFirst { it.text == backText || it.text == plainBack }
        if (at <= 0) return
        val back = items.removeAt(at)
        items.add(if (items.firstOrNull()?.isHeading == true) 1 else 0, back)
    }
}
