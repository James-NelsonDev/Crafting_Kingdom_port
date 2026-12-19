package com.instinct.craftingkingdom

/**
 * What a product costs, how long it takes, what it needs, and what it is. The list used to leave
 * the ingredients out and never said what the thing was at all.
 */
object ProductLine {

    fun of(p: Prod): String {
        val description = ProductDescriptions.of(p)
        val price = Engine.fmt(p.sale)
        val time = Durations.spoken(p.timeSec.toLong())
        val needs = if (p.ingredients.isEmpty()) null else needs(p)
        return when {
            description != null && needs != null ->
                Texts.s(R.string.product_line_desc_needs, p.display, description, price, time, needs)
            description != null ->
                Texts.s(R.string.product_line_desc, p.display, description, price, time)
            needs != null ->
                Texts.s(R.string.product_line_needs, p.display, price, time, needs)
            else ->
                Texts.s(R.string.product_line, p.display, price, time)
        }
    }

    /** a locked product, which he cannot make yet */
    fun locked(p: Prod): String {
        val description = ProductDescriptions.of(p)
        return if (description == null) {
            Texts.s(R.string.product_locked_line, p.display, Engine.fmt(p.recipePrice))
        } else {
            Texts.s(R.string.product_locked_line_desc, p.display, description, Engine.fmt(p.recipePrice))
        }
    }

    /** "2 Grain, 1 Milk", in the order the data gives them */
    fun needs(p: Prod): String = p.ingredients.joinToString(Texts.s(R.string.list_separator)) { (name, count) ->
        val ingredient = Data.productNamed(name)
        Texts.s(R.string.count_then_name, count, ingredient?.display ?: name)
    }
}
