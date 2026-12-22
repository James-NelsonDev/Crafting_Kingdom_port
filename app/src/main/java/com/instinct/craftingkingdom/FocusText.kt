package com.instinct.craftingkingdom

/**
 * Which row the screen reader is on, worked out from the words it just announced.
 *
 * TalkBack does not set input focus, so nothing in the composition can be asked where it is: the
 * only sign that a row has been reached is the accessibility focus event the view sends, which
 * carries the row's own text. Turning that back into a row is this, and it is the whole of the
 * mapping so it can be tested without a phone.
 */
object FocusText {

    /** -1 when the words are not one of the rows: a heading from somewhere else, or a system message */
    fun index(items: List<Item>, spoken: String): Int {
        val text = stripSelected(spoken)
        if (text.isEmpty()) return -1
        return items.indexOfFirst { it.text == text }
    }

    /** the row the screen reader is on, if it is a slot */
    fun slot(items: List<Item>, spoken: String): Pair<String, Int>? {
        val at = index(items, spoken)
        if (at < 0) return null
        val item = items[at]
        return if (item.slotIndex >= 0) item.locationName to item.slotIndex else null
    }

    /** "Boosts, selected" is the row "Boosts": the marker is the app's own, not part of the row */
    fun stripSelected(spoken: String): String {
        val trimmed = spoken.trim()
        val marker = Texts.s(R.string.item_selected, "").trim().trimStart(',', ' ').trim()
        if (marker.isEmpty()) return trimmed
        val suffix = ", " + marker
        return if (trimmed.endsWith(suffix)) trimmed.dropLast(suffix.length) else trimmed
    }
}
