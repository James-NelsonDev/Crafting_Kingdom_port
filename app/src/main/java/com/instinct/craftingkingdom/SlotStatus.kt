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

    /**
     * The first ingredient the recipe wants and he cannot cover, what the recipe asks for and what
     * he holds. One ingredient, not a list: the second one is only in the way after the first, and
     * "make more Oak Logs" is the answer he can act on.
     *
     * Null when every ingredient is covered, which is what a slot waiting for a tap looks like.
     */
    fun missingIngredient(s: GameState, p: Prod): Missing? {
        for ((name, need) in p.ingredients) {
            val ing = Data.productNamed(name) ?: continue
            val held = s.storage[ing.id] ?: 0
            if (held < need) return Missing(ing.display, need, held)
        }
        return null
    }

    /** the ingredient a slot is short of, named the way he hears it, and the two counts */
    data class Missing(val name: String, val need: Int, val held: Int)

    /**
     * The whole idle line for one slot, or null when there is nothing to explain.
     *
     * It used to be "Not enough for the ingredients" whatever the recipe was, which on the most
     * common stall in the game says nothing he can act on. The store-full sentence comes first
     * because a full store stops every slot in the game for the same reason, and selling is then
     * the one answer whatever the recipe wanted.
     */
    fun idleLine(s: GameState, p: Prod, number: Int): String? {
        if (s.storageUsed() >= s.storageCap) {
            return Texts.s(R.string.slot_idle_store_full, number, p.display)
        }
        val missing = missingIngredient(s, p) ?: return null
        return Texts.s(
            R.string.slot_idle_needs_named,
            number,
            p.display,
            missing.need,
            missing.name,
            missing.held
        )
    }
}
