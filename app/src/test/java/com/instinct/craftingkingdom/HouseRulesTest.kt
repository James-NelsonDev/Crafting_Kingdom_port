package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The two house rules: keep the store clear, and restart automation by itself.
 *
 * Both are his to turn on, both act only while the app is open, and neither acts in the catch-up
 * tick: a rule that sold what the factory made overnight would be selling goods he was never told
 * about, and one that restarted automation through a closed app would pay him production for time
 * he was away.
 */
class HouseRulesTest {

    private val now = 1_000_000_000_000L
    private val minute = 60_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun yard(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 100
        return s
    }

    // ---- keep the store clear -------------------------------------------------------------

    @Test
    fun atNineTenthsTheRuleSellsAndSaysTheGold() {
        val s = yard()
        s.keepStoreClear = true
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        // Stone, because the estate's first level is waiting for every Log he can make
        s.storage[14] = 90
        val gold = s.gold
        val r = Engine.tickLive(s, now)
        assertEquals("the store was not cleared", 0, s.storageUsed())
        assertEquals("the gold was not paid", gold + 900L, s.gold)
        assertNotNull("the sale was not said", r?.houseRule)
        assertEquals(
            "The store was nearly full, so everything but what the estate is waiting for was sold for 900 gold.",
            r!!.houseRule!!.text()
        )
    }

    @Test
    fun belowNineTenthsNothingIsSold() {
        val s = yard()
        s.keepStoreClear = true
        s.storage[14] = 89
        Engine.tickLive(s, now)
        assertEquals(89, s.storage[14])
    }

    @Test
    fun withTheRuleOffNothingIsSold() {
        val s = yard()
        s.storage[14] = 100
        Engine.tickLive(s, now)
        assertEquals(100, s.storage[14])
    }

    @Test
    fun whatTheEstateIsWaitingForStays() {
        val s = yard()
        s.keepStoreClear = true
        s.storageCap = 300
        // level one asks for a hundred Logs and a hundred Timber
        s.storage[1] = 100
        s.storage[2] = 100
        s.storage[14] = 80 // Stone, which the estate is not waiting for
        Engine.tickLive(s, now)
        assertEquals("the estate's Logs were sold", 100, s.storage[1])
        assertEquals("the estate's Timber were sold", 100, s.storage[2])
        assertEquals("the goods the estate does not want were kept", 0, s.storage[14] ?: 0)
    }

    @Test
    fun theSaleLeavesNoUndoBehind() {
        // a sale he did not watch is not one to take back
        val s = yard()
        s.keepStoreClear = true
        s.storage[14] = 95
        Engine.tickLive(s, now)
        assertNull("the rule left an undo he could reach back an hour with", s.lastSale)
    }

    @Test
    fun theCatchUpTickNeverSells() {
        // opening the app after an hour away: the factory's goods are caught up, not sold
        val s = yard()
        s.keepStoreClear = true
        s.storage[14] = 100
        Engine.tick(s, now)
        assertEquals(100, s.storage[14])
    }

    @Test
    fun theRuleDoesNothingInTheBackground() {
        val s = yard()
        s.keepStoreClear = true
        s.storage[14] = 100
        Engine.tickLive(s, now, foreground = false)
        assertEquals(100, s.storage[14])
    }

    @Test
    fun aStoreFullOfOnlyTheEstateSWantsSaysNothing() {
        val s = yard()
        s.keepStoreClear = true
        s.storageCap = 100
        s.storage[1] = 100
        val r = Engine.tickLive(s, now)
        assertNull("the rule said a refusal every second", r?.houseRule)
        assertEquals(100, s.storage[1])
    }

    // ---- restart automation by itself -------------------------------------------------------

    @Test
    fun automationRestartsAtTheMomentItLapsedAndSaysNothing() {
        val s = yard()
        s.storageCap = 10_000
        s.autoRestart = true
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        val slot = s.loc("Lumberyard").slots[0]
        val lapsed = now + 10 * minute
        val r = Engine.tickLive(s, lapsed + 1_000L)
        assertNull("the restart was announced as news", r?.message)
        assertNull("the restart was announced as news", r?.houseRule)
        assertTrue("the automation was not restarted", slot.autoUntil > lapsed)
        assertEquals("the restart was anchored to the tick, not to the moment it lapsed", lapsed, slot.start)
        assertTrue(slot.producing)
    }

    @Test
    fun withTheRuleOffTheSlotStaysIdle() {
        val s = yard()
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        val slot = s.loc("Lumberyard").slots[0]
        Engine.tickLive(s, now + 10 * minute + 1_000L)
        assertFalse("the slot restarted with the rule off", slot.producing)
        assertEquals(0L, slot.autoUntil)
    }

    @Test
    fun theCatchUpAfterAnHourAwayDoesNotRestartIt() {
        // closing the app for an hour with the rule on: no production is granted for that hour
        val s = yard()
        s.storageCap = 10_000
        s.autoRestart = true
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 60 * minute)
        val slot = s.loc("Lumberyard").slots[0]
        assertFalse("the catch-up tick restarted the automation", slot.producing)
        assertEquals(0L, slot.autoUntil)
        // what it made in the ten minutes he paid for is still there: a cycle every three seconds
        assertEquals(200, s.storage[1] ?: 0)
    }

    @Test
    fun theRuleKeepsTheSlotRunningForAsLongAsTheAppIsOpen() {
        val s = yard()
        s.autoRestart = true
        s.storageCap = 10_000
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        var t = now
        repeat(25) {
            t += minute
            Engine.tickLive(s, t)
        }
        val slot = s.loc("Lumberyard").slots[0]
        assertTrue("the slot stopped with the rule on", slot.producing)
        assertTrue("the automation ran out with the rule on", slot.autoUntil > t)
        assertTrue("nothing was produced over twenty-five minutes", (s.storage[1] ?: 0) > 10)
    }
}
