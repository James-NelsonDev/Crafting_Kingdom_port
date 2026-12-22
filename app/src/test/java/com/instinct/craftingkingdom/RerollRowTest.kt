package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Where the reroll row sits. A reroll moves the quest to another product and starts its count again,
 * so it must not sit under a quest he has already finished: one swipe past the claim row would throw
 * the step away. It is offered only while the quest is still running, and it says what it does.
 */
class RerollRowTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** every site and recipe, so a reroll always has a step he can act on to move to */
    private fun state(): GameState {
        val s = GameState()
        s.gold = 10_000_000_000_000L
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products.filter { it.needsRecipe && it.recipePrice > 0 }) {
            Engine.unlockRecipe(s, p.location, p.id)
        }
        return s
    }

    private fun rows(s: GameState): List<Item> = castleRows(
        s = s,
        questCategory = "All",
        ascendArmed = false,
        act = { },
        navigate = { },
        selectCategory = { },
        ascendTap = { },
        ascendCancel = { }
    )

    private fun rerollRow(s: GameState): String = Texts.s(R.string.quest_reroll, Engine.fmt(s.rerollCost()))

    @Test
    fun thereIsOneRerollRowPerQuestItCanMoveAndNoMore() {
        val s = state()
        val open = Engine.questBoard(s, "All").count { (q, claimed) ->
            !claimed && Engine.questProgress(s, q) < q.taskValue && Engine.canReroll(s, q)
        }
        assertTrue("no reroll row to check", open > 0)
        val offered = rows(s).count { it.text == rerollRow(s) }
        assertEquals("the reroll rows do not match the quests it can move", open, offered)
    }

    @Test
    fun noRerollRowSitsWhereThereIsNowhereToRerollTo() {
        // five of the seven first steps have no other quest to move to, and a row that only ever
        // answers "there is no other quest of that step" is a dead button
        val s = state()
        val texts = rows(s).map { it.text }
        for ((q, claimed) in Engine.questBoard(s, "All")) {
            if (claimed || Engine.canReroll(s, q)) continue
            val desc = Engine.describeQuest(s, q)
            val at = texts.indexOfFirst { it.startsWith(desc) }
            assertTrue("no row for $desc", at >= 0)
            assertTrue("a dead reroll row sits under $desc", texts.getOrNull(at + 1) != rerollRow(s))
        }
    }

    @Test
    fun aFinishedQuestHasNoRerollRowUnderIt() {
        // gold and storage he already has finishes the first steps of those ladders
        val s = state()
        s.gold = 1_000_000_000_000L
        s.storageCap = 1_000_000
        val texts = rows(s).map { it.text }
        val reroll = rerollRow(s)
        var claims = 0
        for ((q, claimed) in Engine.questBoard(s, "All")) {
            if (claimed || !Engine.isComplete(s, q)) continue
            claims++
            val desc = Engine.describeQuest(s, q)
            val at = texts.indexOfFirst { it.startsWith(desc) }
            assertTrue("no row for $desc", at >= 0)
            assertTrue("a reroll row sits under a finished quest: $desc", texts.getOrNull(at + 1) != reroll)
        }
        assertTrue("no finished quest to check", claims > 0)
    }

    @Test
    fun theRerollRowSaysWhatItDoesAndWhatItCosts() {
        val s = state()
        val row = rerollRow(s)
        assertTrue("the row does not say the product changes: $row", row.contains("another product"))
        assertTrue("the row does not name its cost: $row", row.contains(Engine.fmt(s.rerollCost())))
    }

    @Test
    fun pressingTheRerollRowRerollsThatQuest() {
        val s = state()
        val quest = Engine.questBoard(s, "All").map { it.first }.first { Engine.canReroll(s, it) }
        val texts = rows(s)
        val desc = Engine.describeQuest(s, quest)
        val progressRow = Texts.s(
            R.string.quest_progress,
            desc,
            Engine.fmt(Engine.questProgress(s, quest)),
            Engine.fmt(quest.taskValue)
        )
        val at = texts.indexOfFirst { it.text == progressRow }
        assertTrue("the quest row is missing", at >= 0)
        val row = texts[at + 1]
        assertEquals("the reroll row does not sit under its quest", rerollRow(s), row.text)
        row.action?.invoke()
        assertTrue("the reroll row did nothing", s.rerolled.containsKey(quest.id))
    }
}
