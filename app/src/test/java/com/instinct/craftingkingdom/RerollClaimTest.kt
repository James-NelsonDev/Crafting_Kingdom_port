package com.instinct.craftingkingdom

import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * After a reroll the quest is about a different product, and every line about it has to say the
 * new one. The claim message used to name the original product, which is the one thing he is no
 * longer being asked to make.
 */
class RerollClaimTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun stateWithGold(): GameState {
        val s = GameState()
        s.gold = 10_000_000_000_000L
        for (loc in Data.locations) Engine.openLocation(s, loc.name)
        for (p in Data.products.filter { it.needsRecipe && it.recipePrice > 0 }) {
            Engine.unlockRecipe(s, p.location, p.id)
        }
        return s
    }

    @Test
    fun claimingAfterARerollNamesTheNewProduct() {
        val s = stateWithGold()
        // find a selling quest the reroll will actually move to another product
        val quest = Data.quests.first { q ->
            q.taskType == "MinSold" && !s.claims.contains(q.id) && run {
                val probe = stateWithGold()
                Engine.reroll(probe, q.id).sound != "error" && probe.rerolled[q.id] != null
            }
        }
        val before = Engine.reroll(s, quest.id)
        val newProduct = s.rerolled[quest.id]!!
        assertTrue("the reroll did not happen: ${before.text()}", newProduct != quest.taskProduct)

        // finish it on the new product and claim
        val p = Data.productNamed(newProduct)!!
        s.sold[p.id] = quest.taskValue + 10
        val m = Engine.claim(s, quest.id)
        assertTrue("the claim still names the old product: ${m.text()}", m.text().contains(p.display))
    }

    @Test
    fun theQuestLineItselfFollowsTheReroll() {
        val s = stateWithGold()
        val quest = Data.quests.first { q ->
            q.taskType == "MinSold" && !s.claims.contains(q.id) && run {
                val probe = stateWithGold()
                Engine.reroll(probe, q.id).sound != "error" && probe.rerolled[q.id] != null
            }
        }
        Engine.reroll(s, quest.id)
        val p = Data.productNamed(s.rerolled[quest.id]!!)!!
        assertTrue("the board still shows the old product", Engine.describeQuest(s, quest).contains(p.display))
    }

    @Test
    fun progressIsCountedOnTheNewProduct() {
        val s = stateWithGold()
        val quest = Data.quests.first { q ->
            q.taskType == "MinSold" && !s.claims.contains(q.id) && run {
                val probe = stateWithGold()
                Engine.reroll(probe, q.id).sound != "error" && probe.rerolled[q.id] != null
            }
        }
        Engine.reroll(s, quest.id)
        val newId = Data.productNamed(s.rerolled[quest.id]!!)!!.id
        val oldId = Data.productNamed(quest.taskProduct)?.id
        s.sold[newId] = quest.taskValue + 10
        if (oldId != null) s.sold[oldId] = 0
        assertTrue("it does not count the new product", Engine.isComplete(s, quest))
    }
}
