package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A rerolled quest is a new quest about a new product, so it starts counting from zero the way a
 * freshly opened step does. It used to keep the count it had banked against the original product,
 * which left a quest he had never started already part finished, or a counter that could not move.
 */
class RerollBaselineTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** gold, every site and every recipe, so a reroll has somewhere he can actually act on */
    private fun stateWithGold(): GameState {
        val s = GameState()
        s.gold = 10_000_000_000_000L
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products.filter { it.needsRecipe && it.recipePrice > 0 }) {
            Engine.unlockRecipe(s, p.location, p.id)
        }
        return s
    }

    /** a quest on the board that a reroll will actually move to a different product */
    private fun rerollableSelling(s: GameState): QuestDef = Engine.questBoard(s, "All")
        .map { it.first }
        .first { q ->
            q.taskType == "MinSold" && run {
                val probe = stateWithGold()
                Engine.reroll(probe, q.id).sound != "error" && probe.rerolled[q.id] != null
            }
        }

    @Test
    fun aRerolledQuestStartsAtZeroEvenIfTheOldProductWasBusy() {
        val s = stateWithGold()
        val quest = rerollableSelling(s)
        val old = Data.productNamed(quest.taskProduct)!!
        s.sold[old.id] = 5_000
        Engine.ensureBaselines(s)
        assertEquals("the quest did not start from zero", 0L, Engine.questProgress(s, quest))

        Engine.reroll(s, quest.id)
        assertEquals("the rerolled quest kept the old count", 0L, Engine.questProgress(s, quest))
    }

    @Test
    fun theRerolledQuestThenCountsOnlyTheNewProduct() {
        val s = stateWithGold()
        val quest = rerollableSelling(s)
        Engine.reroll(s, quest.id)
        val new = Data.productNamed(s.rerolled[quest.id]!!)!!
        val old = Data.productNamed(quest.taskProduct)!!
        s.sold[old.id] = 9_000
        s.sold[new.id] = 2
        assertEquals("it is counting the old product", 2L, Engine.questProgress(s, quest))
    }

    @Test
    fun aRerolledQuestCanStillBeFinishedAndClaimed() {
        val s = stateWithGold()
        val quest = rerollableSelling(s)
        Engine.reroll(s, quest.id)
        val new = Data.productNamed(s.rerolled[quest.id]!!)!!
        s.sold[new.id] = quest.taskValue + 5
        assertTrue("the rerolled quest will not complete", Engine.isComplete(s, quest))
        val goldBefore = s.gold
        val m = Engine.claim(s, quest.id)
        assertTrue("the claim was refused: ${m.text()}", s.claims.contains(quest.id))
        assertTrue("the claim paid nothing", s.gold >= goldBefore)
    }
}
