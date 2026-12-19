package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * He confirmed how the original works: Bag of Gold pays 200 gold a minute, and each have-X-gold
 * quest he claims doubles it. 200, 400, 800, 1600, and so on up the ladder.
 */
class BagOfGoldTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** the doubling rungs, cheapest first, as the game's own data gives them */
    private fun rungs(): List<QuestDef> = Data.quests
        .filter { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }
        .sortedBy { it.taskValue }

    private fun rich(): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000L
        return s
    }

    @Test
    fun itStartsAtTwoHundredAMinute() {
        assertEquals(200L, Engine.bagOfGoldRate(GameState()))
    }

    @Test
    fun eachRungDoublesIt() {
        val s = rich()
        var expected = 200L
        for (q in rungs()) {
            Engine.claim(s, q.id)
            expected *= 2
            assertEquals("after ${q.id} at ${q.taskValue} gold", expected, Engine.bagOfGoldRate(s))
        }
    }

    @Test
    fun theFirstRungIsTheSeventyFiveThousandOne() {
        val first = rungs().first()
        assertEquals(75_000L, first.taskValue)
        val s = rich()
        Engine.claim(s, first.id)
        assertEquals("the first rung did not make it 400", 400L, Engine.bagOfGoldRate(s))
    }

    @Test
    fun theTenThousandGoldQuestDoesNotDoubleIt() {
        // that one pays five percent higher sale prices instead
        val notARung = Data.quests.first { it.taskType == "MinMoneyInBank" && it.rewardType != "InstantMoney" }
        assertEquals(10_000L, notARung.taskValue)
        val s = rich()
        Engine.claim(s, notARung.id)
        assertEquals(200L, Engine.bagOfGoldRate(s))
    }

    @Test
    fun aRungPaysNoGoldOfItsOwn() {
        // the reward is the doubling, not a hundred gold on the side
        val s = rich()
        val before = s.gold
        val m = Engine.claim(s, rungs().first().id)
        assertEquals("claiming paid gold as well as doubling", before, s.gold)
        assertTrue("the claim did not say the new rate: ${m.text()}", m.text().contains("400"))
    }

    @Test
    fun theBoostActuallyPaysTheDoubledRate() {
        val s = rich()
        Engine.claim(s, rungs().first().id)
        val b = Data.boosts.first { it.rewardType == "InstantMoney" }
        s.boostSlots[0] = BoostSlot(boostId = b.id, startedAt = now, expiresAt = now + 60_000L)
        val gained = Engine.tickBoosts(s, now + 60_000L)
        assertEquals("a minute paid the old rate", 400L, gained)
    }

    @Test
    fun theBoostsScreenSaysTheCurrentRate() {
        val s = rich()
        assertEquals(true, boostEffectText(s, Data.boosts.first { it.rewardType == "InstantMoney" }).contains("200"))
        Engine.claim(s, rungs().first().id)
        val line = boostEffectText(s, Data.boosts.first { it.rewardType == "InstantMoney" })
        assertTrue("the screen still says the old rate: $line", line.contains("400"))
        assertFalse("the screen still says the old rate: $line", line.contains("200"))
    }

    @Test
    fun theQuestLineSaysItDoublesTheRate() {
        val line = Engine.describeQuest(rungs().first())
        assertTrue("the quest still promises plain gold: $line", line.contains("Bag of Gold"))
        assertFalse("the quest still promises plain gold: $line", line.contains("100 gold"))
    }

    @Test
    fun theRungsComeFromTheData() {
        // no hardcoded ladder: the count is whatever the data holds
        assertEquals(12, rungs().size)
        val s = rich()
        for (q in rungs()) Engine.claim(s, q.id)
        assertEquals(200L * (1L shl 12), Engine.bagOfGoldRate(s))
    }
}
