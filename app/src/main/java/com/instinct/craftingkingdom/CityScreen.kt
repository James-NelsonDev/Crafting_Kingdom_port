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

/** The city screen, built without a Context so the two selling rows can be tested together. */
fun cityRows(
    s: GameState,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    setAmount: (String) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.city_header, Engine.fmt(s.gold)), isHeading = true))
    items.add(
        Item(
            Texts.s(
                R.string.city_storage,
                Engine.fmt(s.storageUsed().toLong()),
                Engine.fmt(s.storageCap.toLong())
            )
        )
    )
    items.add(
        Item(Texts.s(R.string.extend_storage, s.storageExtensionSize(), Engine.fmt(s.storageExtensionPrice()))) {
            act(Engine.extendStorage(s))
        }
    )
    val stocked = stockedGoods(s)
    if (stocked.isEmpty()) {
        items.add(Item(Texts.s(R.string.storage_empty)))
    } else {
        for ((id, have) in stocked) {
            val p = Data.product(id) ?: continue
            val unit = s.salePrice(p)
            items.add(
                Item(Texts.s(R.string.city_line, p.display, have, Engine.fmt(unit), have)) {
                    act(Engine.sell(s, id, have))
                }
            )
        }
        items.add(
            Item(Texts.s(R.string.sell_everything, Engine.fmt(Engine.sellAllValue(s)))) {
                act(Engine.sellAll(s))
            }
        )
        items.add(Item(Texts.s(R.string.sell_an_amount)) {
            setAmount("")
            navigate(Screen.SellPick)
        })
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
}

