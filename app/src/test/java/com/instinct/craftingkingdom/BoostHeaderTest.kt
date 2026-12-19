package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The boosts screen asked for the gold without saying how long the boost lasts, the same gap the
 * automation row had. The duration comes from the game, so a reward that lengthens boosts is
 * spoken as the longer time.
 */
class BoostHeaderTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theHeaderSaysWhatTheGoldBuys() {
        val s = GameState()
        val line = Texts.s(R.string.boosts_header, 0, s.boostSlots.size, Engine.fmt(Engine.boostCost(s)), Engine.boostDurationMinutes(s))
        assertTrue("no duration: $line", line.contains(Engine.boostDurationMinutes(s).toString()))
        assertTrue("no price: $line", line.contains(Engine.fmt(Engine.boostCost(s))))
    }

    @Test
    fun theDurationFollowsHisRewards() {
        val plain = GameState()
        val longer = GameState()
        val q = Data.quests.first { it.rewardType == "QuickBoostDuration" && it.rewardValue > 0 }
        longer.claims.add(q.id)
        assertTrue("the reward did not lengthen boosts", Engine.boostDurationMinutes(longer) > Engine.boostDurationMinutes(plain))
        val line = Texts.s(R.string.boosts_header, 0, longer.boostSlots.size, "1", Engine.boostDurationMinutes(longer))
        assertTrue("the header did not follow it: $line", line.contains(Engine.boostDurationMinutes(longer).toString()))
    }

    @Test
    fun theScreenPassesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue(src.contains("Engine.boostDurationMinutes(s)"))
    }

    @Test
    fun itStillSaysHowManyAreRunning() {
        val s = GameState()
        val line = Texts.s(R.string.boosts_header, 2, s.boostSlots.size, "200", 10)
        assertEquals(true, line.contains("2") && line.contains(s.boostSlots.size.toString()))
    }
}
