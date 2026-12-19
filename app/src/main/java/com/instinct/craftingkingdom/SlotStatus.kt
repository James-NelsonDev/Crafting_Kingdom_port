package com.instinct.craftingkingdom

/**
 * Why a slot that has a product in it is standing idle, so the site screen can say it before he
 * presses the slot and is told. Null means there is nothing to explain: it is simply waiting.
 */
object SlotStatus {

    fun idleReason(s: GameState, p: Prod): Int? = when {
        s.storageUsed() >= s.storageCap -> R.string.slot_idle_store_full
        !Engine.hasIngredients(s, p) -> R.string.slot_idle_needs
        else -> null
    }
}
