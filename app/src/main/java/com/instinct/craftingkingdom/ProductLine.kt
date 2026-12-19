package com.instinct.craftingkingdom

/**
 * What a product costs, how long it takes, and what it needs. The picker used to leave the
 * ingredients out, so he could choose something he had no materials for and only find out when he
 * pressed the slot.
 */
object ProductLine {

    fun of(p: Prod): String =
        if (p.ingredients.isEmpty()) {
            Texts.s(R.string.product_line, p.display, Engine.fmt(p.sale), Durations.spoken(p.timeSec.toLong()))
        } else {
            Texts.s(
                R.string.product_line_needs,
                p.display,
                Engine.fmt(p.sale),
                Durations.spoken(p.timeSec.toLong()),
                needs(p)
            )
        }

    /** "2 Grain, 1 Milk", in the order the data gives them */
    fun needs(p: Prod): String = p.ingredients.joinToString(Texts.s(R.string.list_separator)) { (name, count) ->
        val ingredient = Data.productNamed(name)
        Texts.s(R.string.count_then_name, count, ingredient?.display ?: name)
    }
}
