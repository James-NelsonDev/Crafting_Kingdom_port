package com.instinct.craftingkingdom

/**
 * The one matcher behind the codex search: a name he has just heard, answered with the goods it
 * could be.
 *
 * The codex browses the goods of one site at a time, so a good he cannot place is found only by
 * opening eight sites in turn. The estate asks for 800 Ladder, a quest asks for a Barrel, a boost
 * names a product he has never made, and nothing in the game could be asked "where is that made".
 *
 * A name is matched against both names a good has: the English one the original game showed and
 * the translated one he reads, anywhere inside them, so "lad" finds Ladder and the Indonesian word
 * finds it too whichever language the app is speaking. The results are in the order the map shows
 * the sites, so the list reads the way the rest of the game does, and nothing is hidden: the
 * search adds results above the normal browse rather than filtering it.
 */
object Find {

    /** every good whose English or translated name contains what he typed, in map order */
    fun goods(query: String): List<Prod> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val order = mapOrder()
        fun rank(p: Prod): Int {
            val at = order.indexOf(p.location)
            return if (at < 0) order.size else at
        }
        return Data.products
            .filter { matches(it, q) }
            .sortedWith(compareBy({ rank(it) }, { it.recipePrice }, { it.id }))
    }

    /** whether one good answers to this name, in either language */
    fun matches(p: Prod, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return false
        return p.english.contains(q, ignoreCase = true) || p.display.contains(q, ignoreCase = true)
    }
}
