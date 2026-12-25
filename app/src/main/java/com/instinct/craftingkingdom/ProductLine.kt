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
        // what the ingredients would sell for, so a good that eats more than it pays is visible on
        // the row he chooses from rather than worked out afterwards
        val worth = ingredientWorth(p)
        return when {
            description != null && needs != null && worth != null ->
                Texts.s(R.string.product_line_desc_needs_worth, p.display, description, price, time, needs, Engine.fmt(worth))
            needs != null && worth != null ->
                Texts.s(R.string.product_line_needs_worth, p.display, price, time, needs, Engine.fmt(worth))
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

    /**
     * What the ingredients are worth at their own base prices, or null when the good has none or
     * one of them has no price in the data. Base prices, the same ones the row already quotes, so
     * the two numbers on the line are measured the same way.
     */
    fun ingredientWorth(p: Prod): Long? {
        if (p.ingredients.isEmpty()) return null
        var total = 0L
        for ((name, count) in p.ingredients) {
            val ing = Data.productNamed(name) ?: return null
            if (ing.sale <= 0L || count <= 0) return null
            total += ing.sale * count
        }
        return total
    }

    /** "2 Grain, 1 Milk", in the order the data gives them */
    fun needs(p: Prod): String = p.ingredients.joinToString(Texts.s(R.string.list_separator)) { (name, count) ->
        val ingredient = Data.productNamed(name)
        Texts.s(R.string.count_then_name, count, ingredient?.display ?: name)
    }
}
