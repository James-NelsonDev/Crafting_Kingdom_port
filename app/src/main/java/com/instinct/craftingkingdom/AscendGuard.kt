package com.instinct.craftingkingdom

/**
 * Ascending throws away a whole round, and it used to happen on a single double tap. It now takes
 * two: the first tap arms it, the second performs it, and anything else disarms it again.
 */
class AscendGuard {
    var armed: Boolean = false
        private set

    /** true when the ascend should actually happen, which is only on the second tap */
    fun tap(): Boolean {
        if (!armed) {
            armed = true
            return false
        }
        armed = false
        return true
    }

    fun cancel() {
        armed = false
    }
}
