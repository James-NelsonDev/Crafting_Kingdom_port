package com.instinct.craftingkingdom

/**
 * The estate screen, built without a Context so its rows can be tested on their own.
 *
 * The needs row used to speak the data ids of the goods it asks for, so a level wanting Metal Parts
 * said "MetalParts" while the row under it said "Metal Parts".
 *
 * The needs and the holdings were also two lists he had to pair by ear and subtract himself, and
 * the gold route named a price with no "you have" beside it. The screen knows both numbers, so it
 * now says the answer first: one row per good with what is missing, a summary of how many goods are
 * short, and a gold row that carries both the price and his purse.
 */
fun estateRows(
    s: GameState,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    spendArmed: Boolean = false,
    spendTap: (Long, () -> Unit) -> Unit = { _, spend -> spend() },
    goodsArmed: Boolean = false,
    goodsTap: (Long, () -> Unit) -> Unit = { _, spend -> spend() }
): List<Item> {
    val items = mutableListOf<Item>()
    val req = Engine.estateRequirements(s)
    items.add(
        Item(
            Texts.s(
                R.string.estate_header,
                // the level he is on, which is the number the row under this one and the codex use.
                // It used to read estateLevelsBuilt, so a new estate said "level 0 of 40" over a
                // row that said "Level 1 needs 50 Ladder"
                Engine.estateLevel(s),
                Data.homesteadLevels.size,
                s.storageExtensionSize()
            ),
            isHeading = true
        )
    )
    if (req == null) {
        items.add(Item(Texts.s(R.string.estate_done)))
    } else {
        val needs = req.first
        val goldCost = req.second
        val held = Engine.estateHeld(s)
        // one entry per good this level asks for: what it wants, what he has, and the shortfall
        val goods = needs.mapIndexed { i, need ->
            val p = Data.productNamed(need.first)
            val name = if (p != null) p.display else Data.displayOf(need.first)
            Triple(name, need.second, held.getOrElse(i) { 0 })
        }
        val short = goods.filter { it.third < it.second }
        // what this level takes, in the words the needs row uses, so the goods route can say what
        // it is about to spend before it asks for the second tap
        val needsText = needs.joinToString(Texts.s(R.string.list_separator)) {
            Texts.s(R.string.count_then_name, it.second, Data.displayOf(it.first))
        }

        // the answer before the arithmetic: can this level be built now, and if not, what is missing
        items.add(
            Item(
                estateShortfallLine(
                    short.map { it.first to (it.second - it.third).toLong() }
                )
            )
        )

        // the two joined rows are a glance when a level asks for two or three goods. A level asking
        // for six would make them a paragraph, and the row per good below already says what each
        // one wants, what he has and what is short, so above that count the summary and the rows
        // are the whole answer.
        if (needs.size <= SUMMARY_NAMES) {
            items.add(Item(Texts.s(R.string.estate_needs, Engine.estateLevel(s), needsText)))
            // what he already has, so he is not left guessing until a build fails
            val heldText = needs.mapIndexed { i, need ->
                Texts.s(R.string.count_then_name, held.getOrElse(i) { 0 }, Data.displayOf(need.first))
            }.joinToString(Texts.s(R.string.list_separator))
            items.add(Item(Texts.s(R.string.estate_have, heldText)))
        }

        // one row per good, so nothing is left to subtract across two lists
        for ((name, need, have) in goods) {
            items.add(
                Item(
                    if (have >= need) {
                        Texts.s(
                            R.string.estate_good_enough,
                            name,
                            Engine.fmt(need.toLong()),
                            Engine.fmt(have.toLong())
                        )
                    } else {
                        Texts.s(
                            R.string.estate_good_short,
                            name,
                            Engine.fmt(need.toLong()),
                            Engine.fmt(have.toLong()),
                            Engine.fmt((need - have).toLong())
                        )
                    }
                )
            )
        }

        items.add(
            Item(
                if (goodsArmed) Texts.s(R.string.big_spend_estate_goods_ask)
                else Texts.s(R.string.estate_build_goods)
            ) {
                // the goods route is the cheaper one and the one he takes, and it spent on a single
                // tap while the gold route asked twice. It is measured by the price the gold route
                // pays, so a level worth two taps in gold asks twice in goods too and a small one
                // still takes one tap, and the guard knows it by a key of its own.
                goodsTap(goldCost) { act(Engine.buildEstateWithProducts(s)) }
            }
        )
        items.add(
            Item(
                if (spendArmed) {
                    bigSpendAskLine(Texts.s(R.string.big_spend_estate), goldCost, s.gold)
                } else if (s.gold >= goldCost) {
                    Texts.s(R.string.estate_build_gold_enough, Engine.fmt(goldCost), Engine.fmt(s.gold))
                } else {
                    Texts.s(
                        R.string.estate_build_gold_short,
                        Engine.fmt(goldCost),
                        Engine.fmt(s.gold),
                        Engine.fmt(goldCost - s.gold)
                    )
                }
            ) {
                spendTap(goldCost) { act(Engine.buildEstateWithGold(s)) }
            }
        )
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
}

/** how many short goods the summary names before it counts the rest instead */
private const val SUMMARY_NAMES = 3

/**
 * The answer to "can I build this now", in one line.
 *
 * One good short names it, two or three name them all, and a level asking for more than that names
 * the first three and counts the rest, so the top of the estate screen stays a sentence instead of
 * becoming a paragraph. Every good still has a row of its own underneath, saying what it wants,
 * what he has and what is missing, so nothing is lost when the summary stops naming them.
 */
fun estateShortfallLine(short: List<Pair<String, Long>>): String = when {
    short.isEmpty() -> Texts.s(R.string.estate_can_build)
    short.size == 1 -> Texts.s(
        R.string.estate_short_one,
        Texts.s(R.string.estate_short_item, Engine.fmt(short[0].second), short[0].first)
    )
    short.size <= SUMMARY_NAMES -> Texts.s(
        R.string.estate_short_many,
        short.size,
        short.joinToString(Texts.s(R.string.list_separator)) {
            Texts.s(R.string.estate_short_item, Engine.fmt(it.second), it.first)
        }
    )
    else -> Texts.s(
        R.string.estate_short_more,
        short.size,
        short.take(SUMMARY_NAMES).joinToString(Texts.s(R.string.list_separator)) {
            Texts.s(R.string.estate_short_item, Engine.fmt(it.second), it.first)
        },
        short.size - SUMMARY_NAMES
    )
}
