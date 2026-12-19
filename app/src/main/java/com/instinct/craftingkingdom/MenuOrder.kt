package com.instinct.craftingkingdom

/**
 * Where the way back sits. On every screen that has one it is the first option, directly under the
 * heading, rather than the last row of the longest list in the game.
 */
object MenuOrder {

    /** Moves the "Back to the map" row to the first option, if the screen has one. */
    fun backFirst(items: MutableList<Item>) {
        val at = items.indexOfFirst { it.text == Texts.s(R.string.back_to_map) }
        if (at <= 0) return
        val back = items.removeAt(at)
        items.add(if (items.firstOrNull()?.isHeading == true) 1 else 0, back)
    }
}
