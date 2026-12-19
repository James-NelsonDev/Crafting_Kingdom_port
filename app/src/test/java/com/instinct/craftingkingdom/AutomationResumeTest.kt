package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * He reported that when the store fills, automation goes idle and stays idle after he sells
 * something, until he restarts it by hand. It should carry on by itself for as long as its ten
 * minutes are still running, without paying for the stalled time twice and without restarting
 * the clock.
 */
class AutomationResumeTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun automatedWithFullStore(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs, no ingredients
        Engine.automate(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 10_000)
        return s
    }

    @Test
    fun aFullStoreStopsIt() {
        val s = automatedWithFullStore()
        assertEquals(1, s.storage[1])
        assertFalse("it kept producing with a full store", s.loc("Lumberyard").slots[0].producing)
    }

    @Test
    fun sellingOneLetsItCarryOnByItself() {
        val s = automatedWithFullStore()
        val slot = s.loc("Lumberyard").slots[0]
        val autoUntil = slot.autoUntil

        Engine.sell(s, 1, 1)
        assertEquals(0, s.storage[1] ?: 0)

        Engine.tick(s, now + 11_000)
        assertTrue("it stayed idle after the sale", slot.producing)
        assertEquals("the ten minutes were restarted", autoUntil, slot.autoUntil)
        assertEquals("the cycle was backdated into the stall", now + 11_000, slot.start)
        assertEquals("it started with a stale batch size", 1, slot.count)
    }

    @Test
    fun theStalledTimeEarnsNothing() {
        val s = automatedWithFullStore()
        Engine.sell(s, 1, 1)
        Engine.tick(s, now + 11_000)
        // half a cycle after it restarts, nothing has been produced yet
        Engine.tick(s, now + 11_400)
        assertEquals(0, s.storage[1] ?: 0)
        // and a full cycle after the restart, one unit, exactly as if he had just started it
        Engine.tick(s, now + 16_000)
        assertEquals(1, s.storage[1] ?: 0)
    }

    @Test
    fun itProducesOnItsOwnClockAfterTheResume() {
        val s = automatedWithFullStore()
        Engine.sell(s, 1, 1)
        Engine.tick(s, now + 11_000)
        val slot = s.loc("Lumberyard").slots[0]
        val firstCycleEnds = slot.start + slot.durSec * 1000L
        // one millisecond before the cycle ends, still nothing
        Engine.tick(s, firstCycleEnds - 1)
        assertEquals(0, s.storage[1] ?: 0)
        Engine.tick(s, firstCycleEnds)
        assertEquals(1, s.storage[1] ?: 0)
    }

    @Test
    fun aSlotHeNeverAutomatedStaysIdle() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 10_000)
        assertEquals(1, s.storage[1])
        Engine.sell(s, 1, 1)
        Engine.tick(s, now + 11_000)
        assertFalse("a manual slot restarted itself", s.loc("Lumberyard").slots[0].producing)
    }

    @Test
    fun anExpiredAutomationStaysIdle() {
        val s = automatedWithFullStore()
        val slot = s.loc("Lumberyard").slots[0]
        val expiry = slot.autoUntil
        Engine.sell(s, 1, 1)
        // the ten minutes ran out while the store was full
        Engine.tick(s, expiry + 1_000)
        assertFalse("expired automation came back to life", slot.producing)
        assertEquals(0L, slot.autoUntil)
    }
}
