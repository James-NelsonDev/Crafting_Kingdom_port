package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A quest reward can raise a slot's output above one unit a cycle, and the producing line never
 * said so. It now says how many come out of each cycle when it is more than one.
 */
class SlotLineTest {

    // built in setUp, not at construction: a property initialiser runs before @Before, so this
    // class only passed while another test in the same JVM had happened to load the data first
    private lateinit var logs: Prod

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
        logs = Data.productNamed("Logs")!!
    }

    @Test
    fun oneUnitA_cycleReadsAsBefore() {
        assertEquals(
            Texts.s(R.string.slot_producing, 2, logs.display, Durations.spoken(12L)),
            SlotLine.producing(2, logs, 12L, units = 1, autoMsLeft = null)
        )
    }

    @Test
    fun twoUnitsACycleAreSaidOutLoud() {
        val line = SlotLine.producing(2, logs, 12L, units = 2, autoMsLeft = null)
        assertTrue("the output is still silent: $line", line.contains("2 each cycle"))
        assertTrue("the product is gone: $line", line.contains(logs.display))
        assertTrue("the time is gone: $line", line.contains("12"))
    }

    @Test
    fun theAutomatedLineKeepsBothFacts() {
        val line = SlotLine.producing(3, logs, 5L, units = 4, autoMsLeft = 9 * 60_000L)
        assertTrue("the output is gone: $line", line.contains("4 each cycle"))
        assertTrue("the automation is gone: $line", line.contains("9"))
    }

    @Test
    fun theAutomatedLineWithOneUnitIsUnchanged() {
        assertEquals(
            Texts.s(R.string.slot_producing_automated, 3, logs.display, Durations.spoken(5L), Counts.minutesMore(9)),
            SlotLine.producing(3, logs, 5L, units = 1, autoMsLeft = 9 * 60_000L)
        )
    }

    @Test
    fun theOutputComesFromTheGameNotAConstant() {
        // a quest reward raises the output, so the number has to be read from the game
        val reward = Data.quests.first { it.rewardType == "ProductionOutput" && it.rewardValue > 0 }
        val product = Data.productNamed(reward.taskProduct) ?: logs
        val plain = GameState()
        val boosted = GameState()
        boosted.claims.add(reward.id)
        assertTrue("the reward did not raise the output", boosted.unitsPerCycle(product) > plain.unitsPerCycle(product))
        val line = SlotLine.producing(1, product, 3L, boosted.unitsPerCycle(product), null)
        assertTrue("the line did not follow the raised output: $line", line.contains("each cycle"))
    }

    @Test
    fun aLongWaitIsSaidInMinutes() {
        val crown = Data.productNamed("Crown")!!
        val line = SlotLine.producing(1, crown, 300L, units = 1, autoMsLeft = null)
        assertTrue("still counting in seconds: $line", line.contains("5 minutes"))
    }

    @Test
    fun aShortWaitStaysInSeconds() {
        val line = SlotLine.producing(1, logs, 45L, units = 1, autoMsLeft = null)
        assertTrue("seconds were lost: $line", line.contains("45 seconds"))
    }

    @Test
    fun theSiteScreenUsesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the site screen does not use it", src.contains("SlotLine.producing("))
    }
}
