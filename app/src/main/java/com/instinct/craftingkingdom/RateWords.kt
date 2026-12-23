package com.instinct.craftingkingdom

/**
 * What the rate model's answers sound like on the rows he already has.
 *
 * [Rates] says what a good, a slot and the whole factory earn an hour, and it says when there is
 * no number to give. This file is the other half of that: the sentences the picker, the map, the
 * city and the away report put on those rows, in his terms rather than the engine's. "About 20
 * gold a minute" and "the store fills in about 40 minutes" are decisions he can make; "rate: 1200"
 * is a number with nothing behind it.
 *
 * Nothing here works anything out a second time. Every figure is read from [Rates], every good and
 * site name from the data, and every length of time from [Durations], so a price, a speed or a
 * number word that moves in one of them moves here too.
 *
 * A question the model has no number for gets no sentence at all. A row that says "unknown" is
 * noise, so every function here returns null rather than a placeholder.
 */
object RateWords {

    /**
     * "about 20 gold a minute", and "less than a gold a minute" when the good has a price and a
     * cycle time but its share of an hour has not come to a whole gold yet. A real zero is still
     * a real zero, so it is said as a rate and not left out.
     */
    fun perMinute(r: Rate.Earns): String =
        if (r.perMinute <= 0L) Texts.s(R.string.rate_under_a_minute)
        else Texts.s(R.string.rate_per_minute, Engine.fmt(r.perMinute))

    /**
     * What this picker row's good would earn against what the slot it is being chosen for earns
     * now: "This pays more than your Cart, about 20 gold a minute", or the same and less.
     *
     * An empty slot has nothing to compare against, so the row says only what the good pays, which
     * is the whole question when he is filling a slot for the first time. A slot with no rate of
     * its own gets no clause, and neither does a good the model has no number for.
     */
    fun comparison(s: GameState, site: String, slot: Int, candidate: Prod): String? {
        val wanted = Rates.product(s, site, slot, candidate.id)
        if (wanted !is Rate.Earns) return null
        val money = perMinute(wanted)
        val now = Rates.slot(s, site, slot)
        if (now !is Rate.Earns) return Texts.s(R.string.picker_rate_only, money)
        val current = currentName(s, site, slot) ?: return null
        return when {
            wanted.perHour > now.perHour -> Texts.s(R.string.picker_rate_more, current, money)
            wanted.perHour < now.perHour -> Texts.s(R.string.picker_rate_less, current, money)
            else -> Texts.s(R.string.picker_rate_same, current, money)
        }
    }

    /** the good the slot is set to, as he hears it, or null when it has none */
    private fun currentName(s: GameState, site: String, slot: Int): String? {
        val id = s.locations[site]?.slots?.getOrNull(slot)?.product ?: return null
        if (id < 0) return null
        return Data.product(id)?.display
    }

    /**
     * What a site's price is in hours of what his own factory earns, so a big purchase has a scale
     * on it: "About 2,500 hours of what the factory earns". Rounded to the nearest hour, and under
     * an hour said as such rather than as "about 0 hours".
     *
     * Null when the factory earns nothing, which is [Rate.NothingEarning]'s own case: a price
     * divided by no income is not a number of hours, and the row then says only the price.
     */
    fun siteHours(s: GameState, price: Long): String? {
        val income = Rates.factory(s)
        if (income !is Rate.Earns) return null
        val perHour = income.perHour
        if (perHour <= 0L) return null
        var hours = price / perHour
        // half an hour rounds up, worked out without doubling anything that could overflow
        val rest = price % perHour
        if (rest >= perHour - rest) hours += 1L
        return when {
            hours < 1L -> Texts.s(R.string.map_hours_under)
            hours == 1L -> Texts.s(R.string.map_hours_one)
            else -> Texts.s(R.string.map_hours_many, Engine.fmt(hours))
        }
    }

    /**
     * How long the store has left before it is full, as a length of time: "40 minutes".
     *
     * The room left times sixty, over the units the producing slots turn out an hour, rounded up
     * so it never promises the store sooner than it comes. Null when there is no room left (it is
     * already full, and the row already says so) and null when nothing is producing, because then
     * nothing is filling it and the honest answer is silence.
     */
    fun storeFillPhrase(s: GameState): String? {
        val room = s.storageCap - s.storageUsed()
        if (room <= 0) return null
        val units = Rates.unitsPerHour(s)
        if (units <= 0L) return null
        val wanted = room.toLong() * 60L
        val minutes = (wanted + units - 1L) / units
        if (minutes <= 0L) return null
        return Durations.until(minutes * 60_000L)
    }

    /**
     * How long the first automation has left, as a length of time: "6 minutes". Null when none is
     * running, so a report with no automation in it says nothing about one.
     */
    fun firstAutomationEnd(s: GameState, now: Long): String? {
        var soonest = Long.MAX_VALUE
        for (st in s.locations.values) {
            if (!st.owned) continue
            for (slot in st.slots) {
                if (slot.autoUntil > now && slot.autoUntil < soonest) soonest = slot.autoUntil
            }
        }
        if (soonest == Long.MAX_VALUE) return null
        return Durations.until(soonest - now)
    }
}
