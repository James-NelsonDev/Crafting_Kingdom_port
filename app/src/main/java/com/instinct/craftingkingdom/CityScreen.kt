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
    setAmount: (String) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.city_header, Engine.fmt(s.gold)), isHeading = true))
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    items.add(
        Item(
            Texts.s(
                R.string.city_storage,
                Engine.fmt(s.storageUsed().toLong()),
                Engine.fmt(s.storageCap.toLong())
            )
        )
    )
    val stocked = stockedGoods(s)
    if (stocked.isEmpty()) {
        items.add(Item(Texts.s(R.string.storage_empty)))
    } else {
        items.add(
            Item(Texts.s(R.string.sell_everything, Engine.fmt(Engine.sellAllValue(s)))) {
                act(Engine.sellAll(s))
            }
        )
        items.add(Item(Texts.s(R.string.sell_an_amount)) {
            setAmount("")
            navigate(Screen.SellPick)
        })
        // when the estate is waiting for goods, selling everything is the wrong tap, so the right
        // one sits right there beside it: it keeps exactly what the estate still needs
        if (estateNeeds(s).isNotEmpty()) {
            items.add(
                Item(Texts.s(R.string.sell_all_but_estate, Engine.fmt(Selling.sellAllButEstateValue(s)))) {
                    act(Selling.sellAllButEstate(s))
                }
            )
        }
    }
    items.add(
        Item(Texts.s(R.string.extend_storage, s.storageExtensionSize(), Engine.fmt(s.storageExtensionPrice()))) {
            act(Engine.extendStorage(s))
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
