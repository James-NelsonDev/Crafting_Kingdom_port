package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every automated slot keeps its own timer, the way the original does. One running out stops that
 * slot and leaves the others running on their own minutes. What the automation quests count is the
 * slots that own automation, so a timer running out does not take a slot back off the ladder.
 */
class AutomationTimersTest {

    private val now = 1_000_000_000_000L
    private val minute = 60_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun twoAutomatedSlots(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 100_000
        Engine.buySlot(s, "Lumberyard")
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        Engine.selectProduct(s, "Lumberyard", 1, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        Engine.automate(s, "Lumberyard", 1, now + 3 * minute)
        return s
    }

    @Test
    fun eachSlotHasItsOwnExpiry() {
        val s = twoAutomatedSlots()
        val a = s.loc("Lumberyard").slots[0]
        val b = s.loc("Lumberyard").slots[1]
        assertEquals(now + Tuning.AUTOMATION_MINUTES * minute, a.autoUntil)
        assertEquals(now + 3 * minute + Tuning.AUTOMATION_MINUTES * minute, b.autoUntil)
        assertTrue("the two slots share one timer", a.autoUntil != b.autoUntil)
    }

    @Test
    fun oneRunningOutLeavesTheOtherRunning() {
        val s = twoAutomatedSlots()
        val a = s.loc("Lumberyard").slots[0]
        val b = s.loc("Lumberyard").slots[1]
        val bUntil = b.autoUntil

        Engine.tick(s, now + 11 * minute)

        assertFalse("the expired slot is still producing", a.producing)
        assertEquals("the expired slot kept its timer", 0L, a.autoUntil)
        assertTrue("the other slot was stopped with it", b.producing)
        assertEquals("the other slot's timer moved", bUntil, b.autoUntil)
    }

    @Test
    fun aSlotThatRunsOutKeepsItsAutomationOnTheQuestCount() {
        // the count is slots that own automation, not slots busy this second: a slot keeps its
        // automation through every cycle and every stop, and a running-out timer used to take it
        // back off the ladder
        val s = twoAutomatedSlots()
        val quest = Data.quests.first { it.taskType == "MinAutomationCount" }
        assertEquals("both slots should be counted", 2L, Engine.rawProgress(s, quest))
        Engine.tick(s, now + 11 * minute)
        assertEquals("a slot that stopped counting lost its automation", 2L, Engine.rawProgress(s, quest))
    }

    @Test
    fun theSlotThatIsStillRunningKeepsProducing() {
        val s = twoAutomatedSlots()
        val before = s.storageUsed()
        Engine.tick(s, now + 11 * minute)
        assertTrue("nothing was produced at all", s.storageUsed() > before)
        val b = s.loc("Lumberyard").slots[1]
        assertTrue("the running slot stopped producing", b.producing)
    }
}
