package com.instinct.craftingkingdom

/**
 * The statistics screen, built without a Context so its rows can be tested on their own.
 *
 * A player who cannot watch the map fill up has no way to feel how far along he is. The quest
 * ladder is the one completion bar the game can actually say out loud, so it comes first, with the
 * count and the percentage together.
 *
 * Two of these numbers are handed in rather than read from the save, because the save does not
 * carry them yet: [bestGold], the most gold he has ever held, and [playedMillis], the time he has
 * played across every round. Both need a counter on GameState that is written in the clock and kept
 * in the save; until then the caller passes what it has.
 */
fun statisticsRows(
    s: GameState,
    bestGold: Long,
    playedMillis: Long,
    navigate: (Screen) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    val quests = Data.quests.size
    val done = s.claims.size

    items.add(Item(Texts.s(R.string.stats_header, s.ascensions + 1, quests), isHeading = true))

    items.add(Item(Texts.s(R.string.stats_quests, done, quests, percent(done, quests))))

    val makeable = Data.products.count { p -> !p.needsRecipe || s.recipes.contains(p.id) }
    items.add(Item(Texts.s(R.string.stats_products, makeable, Data.products.size)))

    val open = s.locations.values.count { it.owned }
    items.add(Item(Texts.s(R.string.stats_sites, open, Data.locations.size)))

    val made = s.produced.values.sumOf { it }
    items.add(Item(Texts.s(R.string.stats_made, Engine.fmt(made))))

    val sold = s.sold.values.sumOf { it }
    items.add(Item(Texts.s(R.string.stats_sold, Engine.fmt(sold))))

    items.add(Item(Texts.s(R.string.stats_best_gold, Engine.fmt(bestGold))))
    // the three records the game keeps as he plays: the hour, the sale and the store at its fullest
    // a record that has never been set says so rather than claiming a best of zero
    items.add(
        Item(
            if (s.bestHourGold > 0L) Texts.s(R.string.stats_best_hour, Engine.fmt(s.bestHourGold))
            else Texts.s(R.string.stats_best_hour_none)
        )
    )
    items.add(
        Item(
            if (s.bestSaleGold > 0L) Texts.s(R.string.stats_best_sale, Engine.fmt(s.bestSaleGold))
            else Texts.s(R.string.stats_best_sale_none)
        )
    )
    items.add(
        Item(
            if (s.mostGoodsHeld > 0) Texts.s(R.string.stats_most_held, Engine.fmt(s.mostGoodsHeld.toLong()))
            else Texts.s(R.string.stats_most_held_none)
        )
    )
    items.add(Item(Texts.s(R.string.stats_gold, Engine.fmt(s.gold))))
    items.add(Item(Texts.s(R.string.stats_chests, s.chestsOpened)))
    items.add(Item(Texts.s(R.string.stats_boosts, s.boostsUsed)))
    items.add(Item(Texts.s(R.string.stats_round, s.ascensions + 1, s.ascensions)))
    items.add(Item(Texts.s(R.string.stats_played, Durations.until(playedMillis))))

    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    return items
}

/** whole percent, never a fraction he would have to work out */
private fun percent(part: Int, whole: Int): Int =
    if (whole <= 0) 0 else (part.toLong() * 100L / whole).toInt()
