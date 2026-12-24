package com.instinct.craftingkingdom

import androidx.annotation.PluralsRes

/**
 * The nouns that take a count, so a count of one reads as one thing.
 *
 * There is no plural resource anywhere else in the project and there was no need for one: every
 * row either carried no count or dodged the single case with a second string. The rows that do
 * carry a count call this, and the forms live in `plurals.xml` in both languages, so English says
 * "1 slot" and "3 slots" while Indonesian says "1 slot" and "3 slot", which is what it says.
 *
 * A row that builds a sentence around a count must call this rather than write the noun itself: a
 * plural resource nothing reads is dead weight, so each of these is called by the builder that
 * shows it.
 */
object Counts {
    fun slots(n: Int): String = plural(R.plurals.count_slots, n)
    fun quests(n: Int): String = plural(R.plurals.count_quests, n)
    fun minutes(n: Int): String = plural(R.plurals.count_minutes, n)

    /** "9 more minutes": the slot rows say how long the automation has left, in that word order */
    fun minutesMore(n: Int): String = plural(R.plurals.count_minutes_more, n)
    fun levels(n: Int): String = plural(R.plurals.count_levels, n)
    fun products(n: Int): String = plural(R.plurals.count_products, n)
    fun sites(n: Int): String = plural(R.plurals.count_sites, n)
    fun goods(n: Int): String = plural(R.plurals.count_goods, n)

    /** the chains header says what these goods do, so the single form has to carry the verb too */
    fun chainGoods(n: Int): String = plural(R.plurals.count_chain_goods, n)

    private fun plural(@PluralsRes id: Int, n: Int): String = Texts.plural(id, n)
}
