package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Automation bought for ten minutes has to pay for ten minutes, even when the app was closed for
 * longer than that. Catching up used to stop at the first cycle it found, so a minute of automation
 * left before closing and a phone in a pocket for an hour paid one cycle instead of nine minutes of
 * them.
 */
class OfflineAutomationTest {

    private val now = 1_000_000_000_000L
    private val minute = 60_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun automated(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 100_000
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs, no ingredients
        Engine.automate(s, "Lumberyard", 0, now)
        return s
    }

    @Test
    fun tenMinutesOfAutomationPaysTenMinutesEvenAfterAnHourAway() {
        val s = automated()
        val slot = s.loc("Lumberyard").slots[0]
        val cycle = slot.durSec * 1000L
        val expected = (Tuning.AUTOMATION_MINUTES * minute) / cycle
        Engine.tick(s, now + 60 * minute)
        val made = s.storage[1] ?: 0
        assertTrue("it made $made of about $expected cycles", made >= expected - 1 && made <= expected)
        assertFalse("the automation was still running after it had expired", slot.producing)
        assertEquals("the automation timer was not cleared", 0L, slot.autoUntil)
    }

    @Test
    fun aProductionHeStartedByHandStillPaysOneCycleAfterAnHour() {
        val s = GameState()
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 100_000
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 60 * minute)
        assertEquals("a hand started production paid more than its one batch", 1, s.storage[1] ?: 0)
    }

    @Test
    fun comingBackBeforeTheAutomationRunsOutStillPaysEveryCycle() {
        val s = automated()
        val slot = s.loc("Lumberyard").slots[0]
        val cycle = slot.durSec * 1000L
        Engine.tick(s, now + 2 * minute)
        val made = s.storage[1] ?: 0
        assertEquals("the catch up missed cycles", (2 * minute / cycle).toInt(), made)
        assertTrue("the automation should still be running", slot.producing)
    }

    @Test
    fun theStoreStillStopsItWhenItFills() {
        val s = automated()
        s.storageCap = 5
        Engine.tick(s, now + 60 * minute)
        assertEquals("it kept making past the store", 5, s.storageUsed())
    }
}
