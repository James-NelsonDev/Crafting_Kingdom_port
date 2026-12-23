package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every timer in the game is a timestamp compared with the phone's clock, so a phone whose date is
 * corrected or moved backwards leaves slots producing against a finish time hours in the future:
 * nothing finishes, the store never fills, and the game is frozen and says nothing. At open the
 * clock is compared with the save's last open, and a clock that went backwards is put right by
 * moving every running timer with it, keeping the time each one had left.
 */
class ClockMovedTest {

    private val hour = 3_600_000L
    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun yard(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        return s
    }

    @Test
    fun aCorrectClockSaysNothingAndChangesNothing() {
        val s = yard()
        Engine.startProduction(s, "Lumberyard", 0, now)
        val start = s.loc("Lumberyard").slots[0].start
        assertNull(Engine.reanchor(s, now + 5_000L, now))
        assertEquals(start, s.loc("Lumberyard").slots[0].start)
    }

    @Test
    fun aClockThatJumpedForwardIsLeftAlone() {
        // a corrected clock looks exactly like this, and the catch-up tick already handles it
        val s = yard()
        Engine.startProduction(s, "Lumberyard", 0, now)
        val start = s.loc("Lumberyard").slots[0].start
        assertNull(Engine.reanchor(s, now + hour, now))
        assertEquals(start, s.loc("Lumberyard").slots[0].start)
    }

    @Test
    fun aSaveWithNoLastOpenHasNothingToCompareWith() {
        val s = yard()
        assertNull(Engine.reanchor(s, now, 0L))
    }

    @Test
    fun aSlotKeepsExactlyTheTimeItHadLeft() {
        val s = yard()
        // the phone said it was two hours later when he last had the game open; the slot had five
        // seconds to run against that clock
        val lastOpen = now + 2 * hour
        val slot = s.loc("Lumberyard").slots[0]
        slot.product = 1
        slot.start = lastOpen - 295_000L
        slot.durSec = 300
        slot.count = 1

        val line = Engine.reanchor(s, now, lastOpen)
        assertTrue("nothing was said about the clock: $line", line != null)
        assertEquals("the slot did not keep the time it had left", now + 5_000L, slot.start + slot.durSec * 1_000L)
    }

    @Test
    fun theLineSaysHowFarTheClockMoved() {
        val s = yard()
        assertEquals(
            "The phone's clock moved back by 2 hours. Every timer kept the time it had left.",
            Engine.reanchor(s, now, now + 2 * hour)
        )
    }

    @Test
    fun automationKeepsItsRemainingMinutes() {
        val s = yard()
        Engine.automate(s, "Lumberyard", 0, now + 2 * hour)
        val slot = s.loc("Lumberyard").slots[0]
        val autoUntil = slot.autoUntil
        Engine.reanchor(s, now, now + 2 * hour)
        assertEquals("the ten minutes he bought were not kept", autoUntil - 2 * hour, slot.autoUntil)
    }

    @Test
    fun aBoostAndAChestMoveWithTheClock() {
        val s = yard()
        s.boostSlots[0].boostId = Data.boosts.first().id
        s.boostSlots[0].startedAt = now + 2 * hour - 60_000L
        s.boostSlots[0].expiresAt = now + 2 * hour + 9 * 60_000L
        s.chestAt = now + 2 * hour + 3 * 60_000L
        Engine.reanchor(s, now, now + 2 * hour)
        assertEquals(now - 60_000L, s.boostSlots[0].startedAt)
        assertEquals(now + 9 * 60_000L, s.boostSlots[0].expiresAt)
        assertEquals(now + 3 * 60_000L, s.chestAt)
    }

    @Test
    fun todaySGiftIsNotLostToADayTheWrongClockClaimed() {
        val s = yard()
        val today = now / 86_400_000L
        // the wrong clock is two days ahead, so it had already taken the gift for a day that has
        // not happened yet
        s.princessLastGiftDay = today + 2
        val line = Engine.reanchor(s, now, now + 2 * hour)!!
        assertEquals(today - 1, s.princessLastGiftDay)
        assertTrue("the gift is still not waiting today", Engine.princessCanClaim(s, now))
        assertTrue("the line did not say the gift was kept: $line", line.contains("today's gift"))
    }

    @Test
    fun aGiftTakenYesterdayIsLeftWhereItIs() {
        val s = yard()
        val today = now / 86_400_000L
        s.princessLastGiftDay = today - 1
        Engine.reanchor(s, now, now + 2 * hour)
        assertEquals(today - 1, s.princessLastGiftDay)
    }

    @Test
    fun theCatchUpAfterTheReanchorFinishesTheCycleInTheTimeItHadLeft() {
        val s = yard()
        val lastOpen = now + 2 * hour
        val slot = s.loc("Lumberyard").slots[0]
        slot.product = 1
        slot.start = lastOpen - 295_000L
        slot.durSec = 300
        slot.count = 1
        Engine.reanchor(s, now, lastOpen)
        // five seconds later the cycle is done, rather than two hours later
        Engine.tick(s, now + 5_000L)
        assertEquals(1, s.storage[1] ?: 0)
    }
}
