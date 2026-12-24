package com.instinct.craftingkingdom

/**
 * What he holds, in a fixed order he can learn: grouped by the site it came from, in the order the
 * sites sit on his map, and inside a site by the order the goods are made. A plain map of what he
 * holds shuffles itself as he plays, so the same good sits somewhere new every visit.
 */
fun stockedGoods(s: GameState): List<Pair<Int, Int>> {
    val order = mapOrder()
    fun siteRank(id: Int): Int {
        val site = Data.product(id)?.location ?: return order.size
        val at = order.indexOf(site)
        return if (at < 0) order.size else at
    }
    return s.storage.filter { it.value > 0 }
        .map { it.key to it.value }
        .sortedWith(compareBy({ siteRank(it.first) }, { it.first }))
}

/**
 * How many of this good the estate he is on is waiting for, or zero when it wants none of it.
 *
 * The estate lives on another screen and asks for specific goods in quantity, so a city row that
 * sells the whole stack on one tap can destroy an hour of production aimed at it, and there is no
 * buy-back. The rows use this to warn him before the tap, not after.
 */
fun estateNeed(s: GameState, productId: Int): Int {
    val req = Engine.estateRequirements(s) ?: return 0
    val p = Data.product(productId) ?: return 0
    for ((name, count) in req.first) {
        if (count <= 0) continue
        if (Data.productNamed(name)?.id == productId) return count
    }
    return 0
}

/** every good the estate is waiting for, and how many of each, keyed by the product id */
fun estateNeeds(s: GameState): Map<Int, Int> {
    val req = Engine.estateRequirements(s) ?: return emptyMap()
    val out = mutableMapOf<Int, Int>()
    for ((name, count) in req.first) {
        if (count <= 0) continue
        val p = Data.productNamed(name) ?: continue
        out[p.id] = (out[p.id] ?: 0) + count
    }
    return out
}

/**
 * The sale-price percentage the boosts running right now are adding to this good.
 *
 * Only the boosts that really reach the price are counted: a site's boosts, and the ones with no
 * site at all. A boost tied to a single product never touches [GameState.salePrice], which reads the
 * site's factor alone, so counting it here would explain a price with something that is not in it.
 */
private fun boostSalesPct(s: GameState, p: Prod, now: Long): Long =
    s.boostSlots.filter { it.active && it.expiresAt > now }
        .mapNotNull { Data.boost(it.boostId) }
        .filter { it.rewardType == "SalesPrice" && it.affectedProduct == "None" }
        .filter { it.affectedLocation == "None" || it.affectedLocation == p.location }
        .sumOf { it.value.toLong() }

/**
 * Why the best price he can get today is what it is: the base price, the price now, and which of the
 * four things that move it are moving it. The unit price folds the base price, the site's quest
 * percentage, the princess's favour and any Salesman boost into one number, so when it rises he has
 * no way to tell which of them did it or whether the boost he paid for is working.
 *
 * Every part that is zero is left out, and with nothing boosting it the row says only the two prices.
 * It names the best stack he actually holds, never a good that is not in his store.
 */
/**
 * The one rule both sale-price rows use to pick a good: highest sale price first, and on a tie the
 * lower product id, so the princess row and the city row can never name different goods.
 */
fun bestSaleOrder(s: GameState): Comparator<Prod> = compareBy({ s.salePrice(it) }, { -it.id })

fun bestSaleLine(s: GameState, now: Long = System.currentTimeMillis()): String? {
    val best = stockedGoods(s)
        .mapNotNull { (id, _) -> Data.product(id) }
        .maxWithOrNull(bestSaleOrder(s))
        ?: return null
    val boosts = boostSalesPct(s, best, now)
    val quests = s.salesPct(best.location) - boosts
    val reasons = mutableListOf<String>()
    if (quests > 0) {
        reasons.add(Texts.s(R.string.city_why_quests, quests, Data.siteName(best.location)))
    }
    if (s.princessFavour > 0) {
        reasons.add(Texts.s(R.string.city_why_princess, s.princessFavour))
    }
    if (boosts > 0) {
        reasons.add(Texts.s(R.string.city_why_boosts, boosts))
    }
    return if (reasons.isEmpty()) {
        Texts.s(R.string.city_best_sale, best.display, Engine.fmt(best.sale), Engine.fmt(s.salePrice(best)))
    } else {
        Texts.s(
            R.string.city_best_sale_why,
            best.display,
            Engine.fmt(best.sale),
            Engine.fmt(s.salePrice(best)),
            reasons.joinToString(Texts.s(R.string.list_separator))
        )
    }
}

/** the one line that says what a good is worth, with the estate's warning when it is waiting */
private fun cityGoodLabel(s: GameState, p: Prod, have: Int, unit: Long, need: Int): String =
    if (need > 0) {
        Texts.s(
            R.string.city_line_estate,
            p.display,
            have,
            Engine.fmt(unit),
            Engine.fmt(unit * have),
            Engine.fmt(need.toLong())
        )
    } else {
        Texts.s(R.string.city_line, p.display, have, Engine.fmt(unit), Engine.fmt(unit * have))
    }

/**
 * The city screen, built without a Context so the selling rows can be tested together.
 *
 * Sell everything is the third row he reaches, straight under the heading, the way back and the
 * storage line. It is the action he repeats every session, and it used to sit at the bottom of the
 * longest list in the game. Sell an amount stays directly beneath it.
 */
fun cityRows(
    s: GameState,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    setAmount: (String) -> Unit,
    extendArmed: Boolean = false,
    extendTap: (Long) -> Unit = { act(Engine.extendStorage(s)) }
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.city_header, Engine.fmt(s.gold)), isHeading = true))
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    // what is left of the store, so a full store is not a subtraction in his head, and when it
    // will be full, from the units the producing slots are turning out: a full store stops every
    // slot in the game at once, and this row was the only place that never said it was coming
    val used = s.storageUsed()
    val free = (s.storageCap - used).coerceAtLeast(0)
    val fillsIn = RateWords.storeFillPhrase(s)
    items.add(
        Item(
            if (fillsIn == null) {
                Texts.s(
                    R.string.city_storage,
                    Engine.fmt(used.toLong()),
                    Engine.fmt(s.storageCap.toLong()),
                    Engine.fmt(free.toLong())
                )
            } else {
                Texts.s(
                    R.string.city_storage_full_in,
                    Engine.fmt(used.toLong()),
                    Engine.fmt(s.storageCap.toLong()),
                    Engine.fmt(free.toLong()),
                    fillsIn
                )
            }
        )
    )
    val stocked = stockedGoods(s)
    if (stocked.isEmpty()) {
        items.add(Item(Texts.s(R.string.storage_empty)))
    } else {
        val waiting = estateNeeds(s)
        items.add(
            Item(
                if (waiting.isEmpty()) {
                    Texts.s(R.string.sell_everything, Engine.fmt(Engine.sellAllValue(s)))
                } else {
                    Texts.s(R.string.sell_everything_estate, Engine.fmt(Engine.sellAllValue(s)))
                }
            ) { act(Engine.sellAll(s)) }
        )
        items.add(Item(Texts.s(R.string.sell_an_amount)) {
            setAmount("")
            navigate(Screen.SellPick)
        })
        // when the estate is waiting for goods, the row he taps every session is the one that would
        // sell them, so it says so in the words the per-good rows use, and the safe row sits right
        // there beside it. The sale itself is untouched: it still sells everything, because a
        // sell-everything that quietly kept something back is a tap he cannot predict.
        if (waiting.isNotEmpty()) {
            items.add(
                Item(Texts.s(R.string.sell_all_but_estate, Engine.fmt(Selling.sellAllButEstateValue(s)))) {
                    act(Selling.sellAllButEstate(s))
                }
            )
        }
        // when the store is nearly full the order to sell in is a multiplication he does in his
        // head, so the row that follows names the one good to sell first. It sits after every
        // selling action, so the rows he taps by position have not moved
        if (s.storageCap > 0 && used * 10 >= s.storageCap * 8) {
            val biggest = stocked.maxByOrNull { it.second }
            val p = biggest?.let { Data.product(it.first) }
            if (biggest != null && p != null) {
                items.add(
                    Item(
                        Texts.s(
                            R.string.city_sell_first,
                            p.display,
                            biggest.second,
                            Engine.fmt(s.salePrice(p) * biggest.second)
                        )
                    )
                )
            }
        }
        // what the best price is and which of the four things that move it are moving it: every
        // selling action comes first and the explanation follows all of them, so the taps he came
        // here for are still the first thing within reach
        bestSaleLine(s)?.let { items.add(Item(it)) }
    }
    // the rule that stops a full store stopping every slot: it sits beside the selling rows, and
    // the row says whether it is on so he can hear the state rather than remember it
    items.add(
        Item(
            if (s.keepStoreClear) Texts.s(R.string.keep_store_clear_on)
            else Texts.s(R.string.keep_store_clear_off)
        ) {
            s.keepStoreClear = !s.keepStoreClear
            act(
                Msg(
                    if (s.keepStoreClear) R.string.keep_store_clear_now_on
                    else R.string.keep_store_clear_now_off
                )
            )
        }
    )
    // the sale he could take back, directly under the rows that sold it and above everything else
    // he can spend on. It is here rather than inside the list of goods because selling everything
    // empties that list, and that is exactly the sale he most wants back.
    s.lastSale?.let { rec ->
        val one = rec.lines.singleOrNull()
        val p = one?.let { Data.product(it.first) }
        items.add(
            Item(
                if (one != null && p != null) {
                    Texts.s(R.string.undo_sale_one, one.second, p.display, Engine.fmt(rec.gold))
                } else {
                    Texts.s(R.string.undo_sale_many, rec.lines.size, Engine.fmt(rec.gold))
                }
            ) { act(Engine.undoSale(s)) }
        )
    }
    items.add(
        Item(
            if (extendArmed) {
                bigSpendAskLine(Texts.s(R.string.big_spend_storage), s.storageExtensionPrice(), s.gold)
            } else {
                Texts.s(R.string.extend_storage, s.storageExtensionSize(), Engine.fmt(s.storageExtensionPrice()))
            }
        ) {
            extendTap(s.storageExtensionPrice())
        }
    )
    for ((id, have) in stocked) {
        val p = Data.product(id) ?: continue
        val unit = s.salePrice(p)
        val need = estateNeed(s, id)
        items.add(Item(cityGoodLabel(s, p, have, unit, need)) {
            act(Engine.sell(s, id, have))
        })
        if (need > 0) {
            // the safe tap: it sells only what the estate is not waiting for
            val sellable = (have - need).coerceAtLeast(0)
            if (sellable > 0) {
                items.add(
                    Item(
                        Texts.s(
                            R.string.city_sell_keep,
                            Engine.fmt(need.toLong()),
                            Engine.fmt(unit * sellable)
                        )
                    ) { act(Engine.sell(s, id, sellable)) }
                )
            } else {
                items.add(
                    Item(
                        Texts.s(
                            R.string.city_sell_keep_none,
                            Engine.fmt(need.toLong()),
                            Engine.fmt(have.toLong())
                        )
                    ) {
                        act(
                            Msg(
                                R.string.sell_keep_nothing,
                                listOf(Engine.fmt(need.toLong()), p.display, Engine.fmt(have.toLong())),
                                "error"
                            )
                        )
                    }
                )
            }
        }
    }

    return items
}

/**
 * The choose-a-good screen. Every row says the unit price and what the whole stack is worth, so he
 * can pick by the money he wants rather than by the count he would have to work out in his head.
 */
fun sellPickRows(s: GameState, navigate: (Screen) -> Unit, setAmount: (String) -> Unit): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.sell_pick_header), isHeading = true))
    items.add(Item(Texts.s(R.string.back)) { navigate(Screen.City) })
    val stocked = stockedGoods(s)
    if (stocked.isEmpty()) {
        items.add(Item(Texts.s(R.string.storage_empty)))
    } else {
        for ((id, have) in stocked) {
            val p = Data.product(id) ?: continue
            val unit = s.salePrice(p)
            items.add(
                Item(
                    Texts.s(
                        R.string.sell_pick_line,
                        p.display,
                        have,
                        Engine.fmt(unit),
                        Engine.fmt(unit * have)
                    )
                ) {
                    setAmount("")
                    navigate(Screen.SellAmount(id))
                }
            )
        }
    }
    return items
}

/**
 * Selling part of a stack without typing: the rows that fit what he holds come first, each labelled
 * with the money it pays, one tap sells. The field stays for exact amounts, and the Sell row quotes
 * what it will pay as he types, so it never promises a number it will not pay.
 */
fun sellAmountRows(
    s: GameState,
    productId: Int,
    amount: () -> String,
    setAmount: (String) -> Unit,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    val p = Data.product(productId)
    if (p == null) {
        items.add(Item(Texts.s(R.string.unknown_product), isHeading = true))
        items.add(Item(Texts.s(R.string.back)) { navigate(Screen.SellPick) })
        return items
    }
    val have = s.storage[productId] ?: 0
    val unit = s.salePrice(p)
    items.add(
        Item(
            Texts.s(R.string.sell_amount_header, p.display, have, Engine.fmt(unit)),
            isHeading = true
        )
    )
    items.add(Item(Texts.s(R.string.back)) { navigate(Screen.SellPick) })

    fun sellNow(n: Int) {
        setAmount("")
        act(Selling.byAmount(s, productId, n.toString()))
    }

    for (n in listOf(10, 100, 1_000)) {
        if (have >= n) {
            items.add(
                Item(Texts.s(R.string.sell_for, Engine.fmt(n.toLong()), Engine.fmt(unit * n))) {
                    sellNow(n)
                }
            )
        }
    }
    if (have >= 2) {
        val half = have / 2
        items.add(
            Item(Texts.s(R.string.sell_quick_half, Engine.fmt(half.toLong()), Engine.fmt(unit * half))) {
                sellNow(half)
            }
        )
    }
    if (have >= 1) {
        items.add(
            Item(Texts.s(R.string.sell_quick_all, Engine.fmt(have.toLong()), Engine.fmt(unit * have))) {
                sellNow(have)
            }
        )
    }

    items.add(
        Item(
            Texts.s(R.string.sell_amount_ask, p.display),
            textInput = TextInput(value = amount, onChange = setAmount)
        )
    )
    items.add(Item(Selling.quote(s, productId, amount())) {
        val result = Selling.byAmount(s, productId, amount())
        // whatever came of it, the field is done with: a refusal left the rejected text in it, so
        // "2.5" had to be deleted digit by digit before he could try again
        setAmount("")
        act(result)
    })
    items.add(Item(Texts.s(R.string.sell_clear)) { setAmount("") })
    return items
}
