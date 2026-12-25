package com.instinct.craftingkingdom

/**
 * The castle screen, built without a Context so the quest rows can be tested on their own.
 *
 * A reroll throws away the count on the quest it sits under, so it is only offered while that quest
 * is still running. A finished quest he can claim has no reroll row beneath it, one swipe away from
 * losing the step he just completed.
 */

/**
 * The quests on the board he could claim right now: the same set the castle heading counts, so the
 * count in the heading and the one-tap row can never disagree.
 */
fun claimableFrom(board: List<Pair<QuestDef, Boolean>>, s: GameState): List<QuestDef> =
    board.filter { (q, blocked) -> !blocked && Engine.isComplete(s, q) }.map { it.first }

/**
 * Claims every finished quest on the board in one tap. Each quest goes through Engine.claim, the
 * same call its own row makes, so the gold and the claims left behind are exactly what claiming
 * them one at a time leaves. An unfinished quest is never touched, so the reroll trick is untouched
 * too, and the summary names how many were claimed and what the claims paid.
 */
fun claimAll(s: GameState, quests: List<QuestDef>): Msg {
    val before = s.gold
    var claimed = 0
    for (q in quests) {
        Engine.claim(s, q.id)
        if (s.claims.contains(q.id)) claimed++
    }
    if (claimed == 0) return Msg(R.string.claim_all_nothing, sound = "error")
    val paid = s.gold - before
    return when {
        claimed == 1 && paid > 0L -> Msg(R.string.claim_all_one_paid, listOf(Engine.fmt(paid)), "boost_activated")
        claimed == 1 -> Msg(R.string.claim_all_one, sound = "boost_activated")
        paid > 0L -> Msg(R.string.claim_all_paid, listOf(claimed, Engine.fmt(paid)), "boost_activated")
        else -> Msg(R.string.claim_all_free, listOf(claimed), "boost_activated")
    }
}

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
    val ready = claimableFrom(board, s)
    val readyToClaim = ready.size
    items.add(
        Item(
            Texts.s(R.string.castle_header, categoryName(questCategory), readyToClaim),
            isHeading = true
        )
    )
    // one tap for every finished quest on this board, instead of a search through all of them. It
    // sits directly under the heading, above the category rows, so it is the first thing he reaches.
    if (ready.isNotEmpty()) {
        items.add(
            Item(
                if (ready.size == 1) Texts.s(R.string.claim_all_row_one)
                else Texts.s(R.string.claim_all_row, ready.size)
            ) { act(claimAll(s, ready)) }
        )
    }
    for (cat in Remembered.categories) {
        items.add(
            Item(
                if (cat == questCategory) Texts.s(R.string.quest_category_selected, categoryName(cat))
                else Texts.s(R.string.quest_category_show, categoryName(cat))
            ) { selectCategory(cat) }
        )
    }
    items.add(Item(Texts.s(R.string.quests_in_category, Counts.quests(board.size))))
    for ((q, blocked) in board) {
        val progress = Engine.questProgress(s, q)
        val done = progress >= q.taskValue
        val desc = Engine.describeQuest(s, q)
        if (blocked) {
            // a chain whose next step needs a site or a recipe he has not got yet: it stays on the
            // board and says so, instead of vanishing when the step under it is claimed
            items.add(Item(Texts.s(R.string.quest_blocked, desc)))
        } else if (done) {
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
    if (ascendArmed) {
        // at the start of a round there is nothing banked, and "you keep 0 quest rewards" says the
        // least at the moment the tap costs the most: it lists what goes instead
        items.add(
            Item(
                if (s.claims.isEmpty()) Texts.s(R.string.ascend_ask_nothing)
                else Texts.s(R.string.ascend_ask, s.claims.size)
            ) { ascendTap() }
        )
        items.add(Item(Texts.s(R.string.ascend_cancel)) { ascendCancel() })
    } else {
        items.add(Item(Texts.s(R.string.ascend)) { ascendTap() })
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
}
