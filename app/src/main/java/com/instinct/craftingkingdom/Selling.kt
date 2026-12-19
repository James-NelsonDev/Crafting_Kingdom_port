package com.instinct.craftingkingdom

/**
 * Selling an amount he types himself.
 *
 * This is the only place in the game where he types anything, so nothing is sold until the whole
 * field reads as a whole number of at least one that he actually has. Every refusal comes back as
 * a sentence that says what is wrong and what he has, never as a silent no.
 */
object Selling {

    fun byAmount(s: GameState, productId: Int, raw: String): Msg {
        val p = Data.product(productId) ?: return Msg(R.string.unknown_product, sound = "error")
        val typed = raw.trim()
        if (typed.isEmpty()) return Msg(R.string.sell_amount_blank, sound = "error")
        if (typed.startsWith("-")) return Msg(R.string.sell_amount_negative, sound = "error")
        if (typed.contains('.')) return Msg(R.string.sell_amount_decimal, sound = "error")
        if (typed.contains(',')) return Msg(R.string.sell_amount_comma, sound = "error")
        if (!typed.all { it in '0'..'9' }) return Msg(R.string.sell_amount_letters, sound = "error")
        val want = typed.toLongOrNull() ?: Long.MAX_VALUE
        if (want == 0L) return Msg(R.string.sell_amount_zero, sound = "error")
        val have = s.storage[productId] ?: 0
        if (have <= 0) return Msg(R.string.nothing_to_sell, listOf(p.display), "error")
        if (want > have) return Msg(R.string.sell_amount_too_many, listOf(Engine.fmt(have.toLong()), p.display), "error")
        return Engine.sell(s, productId, want.toInt())
    }
}
