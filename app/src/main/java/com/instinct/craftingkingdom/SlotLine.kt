package com.instinct.craftingkingdom

/**
 * What a producing slot says. A quest reward can raise the output of a slot above one unit a
 * cycle, and the line never said so, so he had no way of knowing a slot was making two at a time.
 */
object SlotLine {

    fun producing(number: Int, product: Prod, secondsLeft: Long, units: Int, minutesLeft: Long?): String {
        val many = units > 1
        val left = Durations.spoken(secondsLeft)
        return when {
            minutesLeft != null && many ->
                Texts.s(R.string.slot_producing_automated_many, number, product.display, left, units, minutesLeft)
            minutesLeft != null ->
                Texts.s(R.string.slot_producing_automated, number, product.display, left, minutesLeft)
            many ->
                Texts.s(R.string.slot_producing_many, number, product.display, left, units)
            else ->
                Texts.s(R.string.slot_producing, number, product.display, left)
        }
    }
}
