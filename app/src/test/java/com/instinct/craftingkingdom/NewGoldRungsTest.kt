package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Eight more have-gold steps above the 750 million one, each doubling what Bag of Gold pays. They are
 * what makes the top of the storage ladder earnable: the last extension costs 127 billion, and the
 * last rung sits at 192 billion, so the money to buy it exists before the price runs out.
 */
class NewGoldRungsTest {

    private val expected = listOf(
        1_500_000_000L, 3_000_000_000L, 6_000_000_000L, 12_000_000_000L,
        24_000_000_000L, 48_000_000_000L, 96_000_000_000L, 192_000_000_000L
    )

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun bankSteps(): List<QuestDef> =
        Data.quests.filter { it.group == "Bank" }.sortedBy { it.index }

    @Test
    fun theEightNewStepsSitAboveTheOldTop() {
        val steps = bankSteps()
        val new = steps.filter { it.index >= 13 }
        assertEquals("the wrong number of new steps", 8, new.size)
        assertEquals(expected, new.map { it.taskValue })
        for (q in new) {
            assertEquals("${q.id} is not a have-gold step", "MinMoneyInBank", q.taskType)
            assertEquals("${q.id} does not double Bag of Gold", "InstantMoney", q.rewardType)
        }
        assertEquals("the chain has a gap", (0..20).toList(), steps.map { it.index })
    }

    @Test
    fun everyRungStillDoublesTheRate() {
        val s = GameState()
        s.claims.addAll(bankSteps().filter { it.rewardType == "InstantMoney" }.map { it.id })
        assertEquals("the rung count is wrong", 20, Engine.bagOfGoldRungs(s))
        assertEquals("the top rate is wrong", 209_715_200L, Engine.bagOfGoldRate(s))
    }

    @Test
    fun theTopRateIsExactForAMinute() {
        val s = GameState()
        s.claims.addAll(bankSteps().filter { it.rewardType == "InstantMoney" }.map { it.id })
        val boost = Data.boosts.first { it.rewardType == "InstantMoney" }
        val now = 1_000_000_000_000L
        // an activation now costs a minute of the rate, so give him that much before he buys one
        s.gold = Engine.boostCost(s)
        Engine.activateBoost(s, 0, boost.id, now)
        s.gold = 0
        Engine.tickBoosts(s, now + 60_000L)
        assertEquals("a minute at the top rung pays something else", 209_715_200L, s.gold)
    }

    @Test
    fun theTopRungCoversTheLastStorageExtension() {
        // the fiftieth extension is the one that reaches 15,000 storage at estate level 20
        val s = GameState()
        s.estateLevel = 20
        repeat(49) {
            s.gold = Long.MAX_VALUE / 2
            Engine.extendStorage(s)
        }
        val lastPrice = s.storageExtensionPrice()
        assertTrue("the fiftieth extension should be the last one", s.storageCap + s.storageExtensionSize() >= 15_000)
        assertTrue(
            "the last extension ($lastPrice) is beyond the top rung (${expected.last()})",
            expected.last() >= lastPrice
        )
        assertTrue("the top rung wrapped", Engine.bagOfGoldRate(GameState()) > 0)
    }

    @Test
    fun theNewStepsSayWhatTheyAreFor() {
        val s = GameState()
        for (q in bankSteps().filter { it.index >= 13 }) {
            val line = Engine.describeQuest(s, q)
            assertTrue("${q.id} says nothing", line.isNotBlank())
            assertTrue("${q.id} does not name the gold: $line", line.contains(Engine.fmt(q.taskValue)))
            assertTrue("${q.id} does not say it doubles the boost: $line", line.contains("Bag of Gold"))
        }
    }
}
