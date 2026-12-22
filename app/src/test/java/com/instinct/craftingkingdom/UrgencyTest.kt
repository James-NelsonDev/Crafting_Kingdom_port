package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every message was an interrupting announcement, so a production finishing cut him off in the
 * middle of a quest line. What he did himself is said now; what happened on its own waits.
 */
class UrgencyTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun somethingHeDidIsSaidAtOnce() {
        assertEquals(0L, Announcement.holdMs(Urgency.NOW))
        assertEquals(Urgency.NOW, Msg(R.string.sold_all).urgency)
    }

    @Test
    fun somethingThatHappenedOnItsOwnWaits() {
        assertTrue(Announcement.holdMs(Urgency.LATER) > 0L)
    }

    @Test
    fun aProductionFinishingWaitsItsTurn() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        val slot = Slot(product = 1, start = 1_000L, durSec = 1)
        s.loc("Lumberyard").slots.add(slot)
        val r = Engine.tick(s, 1_000L + 1_500L)
        assertEquals(Urgency.LATER, r!!.message!!.urgency)
    }

    @Test
    fun aFullStoreWaitsItsTurnToo() {
        val s = GameState()
        s.storageCap = 1
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot(product = 1, start = 1_000L, durSec = 1, count = 5))
        val r = Engine.tick(s, 1_000L + 1_500L)
        assertEquals(Urgency.LATER, r!!.message!!.urgency)
    }
}
