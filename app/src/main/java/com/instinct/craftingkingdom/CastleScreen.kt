package com.instinct.craftingkingdom

/**
 * The castle screen, built without a Context so the quest rows can be tested on their own.
 *
 * A reroll throws away the count on the quest it sits under, so it is only offered while that quest
 * is still running. A finished quest he can claim has no reroll row beneath it, one swipe away from
 * losing the step he just completed.
 */
fun castleRows(
    s: GameState,
    questCategory: String,
    ascendArmed: Boolean,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    selectCategory: (String) -> Unit,
    ascendTap: () -> Unit,
    ascendCancel: () -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    val board = Engine.questBoard(s, questCategory)
    // how many on this board he could claim right now, so he does not have to scan for them
    val readyToClaim = board.count { (q, claimed) -> !claimed && Engine.isComplete(s, q) }
    items.add(
        Item(
            Texts.s(R.string.castle_header, categoryName(questCategory), readyToClaim),
            isHeading = true
        )
    )
    for (cat in listOf("All", "Selling", "Boosts", "Gold", "Chests", "Storage", "Automations", "Slots")) {
        items.add(
            Item(
                if (cat == questCategory) Texts.s(R.string.quest_category_selected, categoryName(cat))
                else Texts.s(R.string.quest_category_show, categoryName(cat))
            ) { selectCategory(cat) }
        )
    }
    items.add(Item(Texts.s(R.string.quests_in_category, board.size)))
    for ((q, claimed) in board) {
        if (claimed) {
            // a finished step stays on the ladder so he can see where he is
            items.add(Item(Texts.s(R.string.quest_completed, Engine.describeQuest(s, q))))
        } else {
            val progress = Engine.questProgress(s, q)
            val done = progress >= q.taskValue
            val desc = Engine.describeQuest(s, q)
            if (done) {
                items.add(
                    Item(
                        Texts.s(
                            R.string.quest_progress_claim,
                            desc,
                            Engine.fmt(progress),
                            Engine.fmt(q.taskValue)
                        )
                    ) { act(Engine.claim(s, q.id)) }
                )
            } else {
                items.add(Item(Texts.s(R.string.quest_progress, desc, Engine.fmt(progress), Engine.fmt(q.taskValue))))
                // only where there is another quest of this step to move to, so the row always works
                if (Engine.canReroll(s, q)) {
                    items.add(Item(Texts.s(R.string.quest_reroll, Engine.fmt(s.rerollCost()))) {
                        act(Engine.reroll(s, q.id))
                    })
                }
            }
        }
    }
    if (ascendArmed) {
        items.add(Item(Texts.s(R.string.ascend_ask, s.claims.size)) { ascendTap() })
        items.add(Item(Texts.s(R.string.ascend_cancel)) { ascendCancel() })
    } else {
        items.add(Item(Texts.s(R.string.ascend)) { ascendTap() })
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
}
