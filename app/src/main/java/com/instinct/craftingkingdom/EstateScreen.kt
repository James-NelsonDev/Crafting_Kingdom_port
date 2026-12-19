package com.instinct.craftingkingdom

/**
 * The estate screen, built without a Context so its rows can be tested on their own.
 *
 * The needs row used to speak the data ids of the goods it asks for, so a level wanting Metal Parts
 * said "MetalParts" while the row under it said "Metal Parts".
 */
fun estateRows(
    s: GameState,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    val req = Engine.estateRequirements(s)
    items.add(
        Item(
            Texts.s(
                R.string.estate_header,
                s.estateLevelsBuilt,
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
        val needText = needs.joinToString(Texts.s(R.string.list_separator)) {
            Texts.s(R.string.count_then_name, it.second, Data.displayOf(it.first))
        }
        items.add(Item(Texts.s(R.string.estate_needs, Engine.estateLevel(s), needText)))
        // what he already has, so he is not left guessing until a build fails
        val held = Engine.estateHeld(s)
        val heldText = needs.mapIndexed { i, need ->
            Texts.s(R.string.count_then_name, held.getOrElse(i) { 0 }, Data.displayOf(need.first))
        }.joinToString(Texts.s(R.string.list_separator))
        items.add(Item(Texts.s(R.string.estate_have, heldText)))
        items.add(Item(Texts.s(R.string.estate_build_goods)) { act(Engine.buildEstateWithProducts(s)) })
        items.add(Item(Texts.s(R.string.estate_build_gold, Engine.fmt(goldCost))) {
            act(Engine.buildEstateWithGold(s))
        })
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
}
