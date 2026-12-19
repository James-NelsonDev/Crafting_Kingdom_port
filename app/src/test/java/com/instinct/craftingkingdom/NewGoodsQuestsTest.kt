package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The four new goods have the same quest chain the old goods have: fourteen steps of selling, each
 * one paying the same kind of reward in the same order, with thresholds that climb with what the
 * good is worth. Nothing here may be uncompletable, and nothing may speak an id.
 */
class NewGoodsQuestsTest {

    // the scaling he chose: a quarter, a half, three quarters and double the Crown's own thresholds
    private val goods = listOf(
        Triple("Regalia", 5L, 4L),
        Triple("Sceptre", 3L, 2L),
        Triple("Throne", 7L, 4L),
        Triple("Reliquary", 2L, 1L)
    )

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun chain(good: String): List<QuestDef> =
        Data.quests.filter { it.group == "Sell_${good}_" }.sortedBy { it.index }

    private fun crownChain(): List<QuestDef> =
        Data.quests.filter { it.group == "Sell_Crown_" }.sortedBy { it.index }

    @Test
    fun everyNewGoodHasTheSameFourteenSteps() {
        for ((good, _, _) in goods) {
            val steps = chain(good)
            assertEquals("$good has the wrong number of steps", 14, steps.size)
            assertEquals("$good's steps are not numbered 0 to 13", (0..13).toList(), steps.map { it.index })
        }
    }

    @Test
    fun theStepsAskForMoreOfTheGoodAsTheyGoAndScaleWithItsPrice() {
        val crown = crownChain()
        for ((good, num, den) in goods) {
            val steps = chain(good)
            for (i in 1 until steps.size) {
                assertTrue("${good} step $i does not ask for more", steps[i].taskValue > steps[i - 1].taskValue)
            }
            for (i in steps.indices) {
                assertEquals(
                    "${good} step $i is not scaled from the Crown chain",
                    crown[i].taskValue * num / den,
                    steps[i].taskValue
                )
                assertEquals("${good} step $i is not a selling step", "MinSold", steps[i].taskType)
                assertEquals("${good} step $i is about another product", good, steps[i].taskProduct)
            }
        }
    }

    @Test
    fun theRewardsFollowTheSameLadderInTheSameOrder() {
        val crown = crownChain()
        for ((good, _, _) in goods) {
            val steps = chain(good)
            for (i in steps.indices) {
                assertEquals("${good} step $i pays a different kind of reward", crown[i].rewardType, steps[i].rewardType)
                assertEquals("${good} step $i pays a different amount", crown[i].rewardValue, steps[i].rewardValue)
            }
        }
    }

    @Test
    fun everyStepCanActuallyBeCompleted() {
        for ((good, _, _) in goods) {
            val p = Data.productNamed(good)!!
            assertTrue("$good cannot be made, so its chain cannot be finished", p.needsRecipe && p.recipePrice > 0)
            for (q in chain(good)) {
                assertTrue("${q.id} asks for nothing", q.taskValue > 0)
                assertTrue("${q.id} names no product", q.taskProduct == good)
            }
        }
    }

    @Test
    fun noStepSpeaksAnIdOrAnEmptyReward() {
        val s = GameState()
        for ((good, _, _) in goods) {
            for (q in chain(good)) {
                val line = Engine.describeQuest(s, q)
                assertTrue("${q.id} says nothing", line.isNotBlank())
                assertTrue("${q.id} leaks an id: $line", !Regex("[a-z][A-Z]").containsMatchIn(line))
                assertTrue("${q.id} does not name the good: $line", line.contains(Data.displayOf(good)))
            }
        }
    }

    @Test
    fun aFinishedChainCanBeClaimedStepByStep() {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        Engine.openLocation(s, "Jeweler")
        val good = "Regalia"
        val p = Data.productNamed(good)!!
        s.recipes.add(p.id)
        Engine.ensureBaselines(s)
        for (q in chain(good)) {
            s.sold[p.id] = (s.sold[p.id] ?: 0L) + q.taskValue
            assertTrue("${q.id} will not complete", Engine.isComplete(s, q))
            val m = Engine.claim(s, q.id)
            assertTrue("${q.id} would not claim: ${m.text()}", s.claims.contains(q.id))
            Engine.ensureBaselines(s)
        }
        assertEquals("the whole chain did not claim", 14, chain(good).count { s.claims.contains(it.id) })
    }
}
