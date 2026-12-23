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

    /**
     * The amount he has typed, when it is one this sale would actually take: a whole number of at
     * least one and no more than he holds. Anything else comes back null, and the Sell row then
     * says only "Sell" rather than quoting money for a sale that would be refused.
     */
    fun sellableAmount(raw: String, have: Int): Int? {
        val typed = raw.trim()
        if (typed.isEmpty()) return null
        if (!typed.all { it in '0'..'9' }) return null
        val n = typed.toLongOrNull() ?: return null
        if (n < 1L || n > have.toLong()) return null
        return n.toInt()
    }

    /** what the Sell row says while he types: the money this exact sale pays, or the plain word */
    fun quote(s: GameState, productId: Int, raw: String): String {
        val plain = Texts.s(R.string.sell_amount_do)
        val p = Data.product(productId) ?: return plain
        val n = sellableAmount(raw, s.storage[productId] ?: 0) ?: return plain
        return Texts.s(R.string.sell_for, Engine.fmt(n.toLong()), Engine.fmt(s.salePrice(p) * n))
    }

    /** everything he holds above what the estate is waiting for, in gold */
    fun sellAllButEstateValue(s: GameState): Long {
        val needs = estateNeeds(s)
        var total = 0L
        for ((id, have) in s.storage) {
            if (have <= 0) continue
            val p = Data.product(id) ?: continue
            val n = have - (needs[id] ?: 0)
            if (n <= 0) continue
            total += s.salePrice(p) * n
        }
        return total
    }

    /**
     * Sells every stack down to what the estate still needs, in one tap, through the same sale the
     * city rows use so the gold, the sold counts and the quest progress all move exactly as they do
     * for a single row. Nothing is sold when every good he holds is one the estate is waiting for.
     */
    fun sellAllButEstate(s: GameState): Msg {
        val needs = estateNeeds(s)
        val before = s.gold
        var soldSomething = false
        // the whole tap is one sale he can take back, not just the last stack it reached
        val taken = mutableListOf<Pair<Int, Int>>()
        for ((id, have) in s.storage.toMap()) {
            if (have <= 0) continue
            val n = have - (needs[id] ?: 0)
            if (n <= 0) continue
            s.lastSale = null
            Engine.sell(s, id, n)
            // read back the sale the engine has just written, never a record left over from the
            // stack before it
            s.lastSale?.lines?.let { taken.addAll(it) }
            soldSomething = true
        }
        if (!soldSomething) return Msg(R.string.sell_all_but_estate_none, sound = "error")
        s.lastSale = LastSale(taken, s.gold - before)
        // the whole tap is one sale for the record too: a stack at a time would make the biggest
        // sale the biggest stack rather than the sale he actually made
        Records.noteSale(s, s.gold - before)
        return Msg(
            R.string.sell_all_but_estate_done,
            listOf(Engine.fmt(s.gold - before)),
            "selling_goods",
            keepsLastSale = true
        )
    }
}
