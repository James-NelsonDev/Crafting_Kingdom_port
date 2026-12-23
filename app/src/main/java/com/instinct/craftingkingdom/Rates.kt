package com.instinct.craftingkingdom

/**
 * The answer to a rate question: a number of gold an hour, or the reason there is not one.
 */
sealed class Rate {

    /**
     * Gold an hour, which is the figure the engine itself works in. [perMinute] is that figure
     * rounded down, so "about N a minute" never promises more than the hour holds.
     *
     * A zero here is a real zero and not a refusal: the good has a price and a cycle time, and
     * its share of an hour has not come to a whole gold yet.
     */
    data class Earns(val perHour: Long) : Rate() {
        val perMinute: Long get() = perHour / 60L
    }

    /**
     * There is no slot there: the site is not his, or it has fewer slots than the one asked
     * about. A caller should say nothing rather than name a slot that does not exist.
     */
    object NoSlot : Rate()

    /**
     * The slot is there and has no good chosen in it. A caller comparing two goods has nothing
     * to compare against, so it should leave the comparison out.
     */
    object NoProduct : Rate()

    /**
     * The good is made at another site, so this slot cannot make it and the question does not
     * apply. Only a wrong call reaches this; a caller should not be offering that good here.
     */
    object WrongSite : Rate()

    /**
     * The good has no price or no cycle time, so there is nothing to divide. The engine floors
     * a sale price at one gold so that a one percent reward is never worth nothing, but a good
     * with no price in the tables at all is not that, and its rate would be a made-up number.
     * A caller should say the good pays nothing rather than show a rate.
     */
    object Worthless : Rate()

    /**
     * The factory earns nothing at all: no site of his turns out a good the city will buy. A
     * caller should leave out any figure that divides by income, which is what the map does
     * with a site's price in hours.
     */
    object NothingEarning : Rate()
}

/**
 * What one good, one slot and the whole factory earn, in gold a minute, before ingredients.
 *
 * Every number here is read from what the engine already works out when it pays him:
 * [GameState.salePrice] is what the city pays for one unit of the good today, with the site's
 * sale-price rewards and the princess's favour on it, [GameState.productionTimeSec] is how long one
 * cycle takes there, with the site's speed rewards on it, and [GameState.unitsPerCycle] is how many
 * he gets for it. Nothing is worked out a second way, so a change to a price or a speed moves this
 * with it instead of drifting from it.
 *
 * A rate is before ingredients on purpose: it answers "what would this good pay here", not "what
 * would it profit". What the ingredients cost is the picker's own run-state line, which asks the
 * storage the slot itself asks.
 *
 * Not every question has a number for an answer, and a screen must be able to tell the difference
 * between "nothing" and "no answer": a slot that is not there, a slot with nothing chosen, a good
 * this slot cannot make, a good with no price or no time, and a factory that earns nothing at all.
 * Each is its own case of [Rate] rather than a zero, so no screen has to invent a number for a
 * question that has none.
 */
object Rates {

    /**
     * What one good would earn in a slot at [site], as the save stands: the price the city pays
     * for it, the time this site takes to make it, and the units it yields, with the site's
     * rewards, his princess favour and any boost running now already counted.
     *
     * A good whose recipe he has not unlocked still has a rate. This says what the good would earn,
     * not whether he may choose it; the picker decides that.
     */
    fun product(s: GameState, site: String, slot: Int, productId: Int): Rate {
        val st = s.locations[site]
        if (st == null || !st.owned || slot < 0 || slot >= st.slots.size) return Rate.NoSlot
        val p = Data.product(productId) ?: return Rate.NoProduct
        if (p.location != site) return Rate.WrongSite
        return rateOf(s, p)
    }

    /**
     * What the good the slot is already set to earns there now. The same three numbers as
     * [product], taken from the slot's own choice, so a comparison row and the row it compares
     * against can never be worked out differently.
     */
    fun slot(s: GameState, site: String, slot: Int): Rate {
        val st = s.locations[site]
        if (st == null || !st.owned || slot < 0 || slot >= st.slots.size) return Rate.NoSlot
        val id = st.slots[slot].product
        if (id < 0) return Rate.NoProduct
        val p = Data.product(id) ?: return Rate.NoProduct
        if (p.location != site) return Rate.WrongSite
        return rateOf(s, p)
    }

    /**
     * What the whole factory earns in an hour: the engine's own [GameState.incomePerHour], the
     * figure the princess gift, the reroll and the chest are already priced against, so a screen
     * that divides by it and the game that pays him are talking about the same money.
     *
     * It is what every slot he owns would earn set to the one good that pays best there, which is
     * what the factory is worth rather than what it happens to be making this second, and a slot
     * with nothing chosen still counts.
     */
    fun factory(s: GameState): Rate {
        val perHour = s.incomePerHour()
        return if (perHour <= 0L) Rate.NothingEarning else Rate.Earns(perHour)
    }

    /**
     * What the slots that are actually producing turn out in an hour, in units of every good added
     * together, which is what the store fills with.
     *
     * The store row needs this to say when it will be full: room times sixty, divided by this, is
     * the minutes. A slot set to a good that has not been started is not producing yet and is not
     * counted, so this is zero when nothing is running, which is the honest answer: nothing is
     * filling the store.
     */
    fun unitsPerHour(s: GameState): Long {
        var total = 0L
        for ((site, st) in s.locations) {
            if (!st.owned) continue
            for (slot in st.slots) {
                if (!slot.producing) continue
                val p = Data.product(slot.product) ?: continue
                if (p.location != site) continue
                val seconds = s.productionTimeSec(p)
                if (seconds <= 0) continue
                val units = s.unitsPerCycle(p).toLong()
                if (units <= 0L) continue
                total += if (units <= Long.MAX_VALUE / 3600L) units * 3600L / seconds
                else units / seconds * 3600L
            }
        }
        return total
    }

    /**
     * The one place the three numbers become a rate. Internal so a test can measure a good the
     * shipped tables do not have.
     */
    internal fun rateOf(s: GameState, p: Prod): Rate {
        // the tables themselves, before the engine's floors: a good with no price or no time in
        // the data has no rate, whatever the floor would pay for it
        if (p.sale <= 0L || p.timeSec <= 0) return Rate.Worthless
        val price = s.salePrice(p)
        val seconds = s.productionTimeSec(p)
        val units = s.unitsPerCycle(p)
        if (price <= 0L || seconds <= 0 || units <= 0) return Rate.Worthless
        // gold for one finished cycle, and the same overflow guard the engine's own income uses
        val perCycle =
            if (price > Long.MAX_VALUE / units) Long.MAX_VALUE else units.toLong() * price
        val perHour = if (perCycle <= Long.MAX_VALUE / 3600L)
            (perCycle * 3600L + seconds / 2L) / seconds
        else perCycle / seconds * 3600L
        return Rate.Earns(perHour)
    }
}
