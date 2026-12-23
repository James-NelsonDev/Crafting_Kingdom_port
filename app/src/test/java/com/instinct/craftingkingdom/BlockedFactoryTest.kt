package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A slot says why it is idle, but only inside its own site, so from the map a factory that stopped
 * an hour ago looked exactly like one that was working. One row under the map heading now says that
 * nothing anywhere is producing, why, and the one thing that starts it again.
 */
class BlockedFactoryTest {

    private val now = 1_000_000_000_000L
    private val barrel = 33

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun yard(slots: Int = 2): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        s.recipes.add(barrel)
        while (s.loc("Lumberyard").slots.size < slots) Engine.buySlot(s, "Lumberyard")
        while (s.loc("Lumberyard").slots.size > slots) s.loc("Lumberyard").slots.removeAt(s.loc("Lumberyard").slots.size - 1)
        return s
    }

    @Test
    fun aSaveWithNoSiteYetHasNothingToExplain() {
        // a row saying "nothing is producing" to a player who has not bought his first site is a
        // placeholder, not an answer
        val s = GameState()
        assertNull(Blocked.line(s, now))
        assertEquals(0, Blocked.count(s, now).ownedSlots)
    }

    @Test
    fun oneSlotProducingIsEnoughForTheRowToGo() {
        val s = yard()
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        Engine.startProduction(s, "Lumberyard", 0, now)
        assertNull(Blocked.line(s, now))
        assertEquals(1, Blocked.count(s, now).producing)
    }

    @Test
    fun slotsWithNoGoodChosenAreCountedAndTheActionIsStartingOne() {
        val s = yard(2)
        assertEquals(
            "Nothing is producing: 2 slots have no good chosen. Start a slot on a site to begin again.",
            Blocked.line(s, now)
        )
        assertEquals(2, Blocked.count(s, now).noGoodChosen)
    }

    @Test
    fun aFullStoreIsSaidAloneBecauseSellingIsTheAnswer() {
        val s = yard()
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        s.storageCap = 1
        s.storage[1] = 1
        assertEquals(Texts.s(R.string.blocked_store_full), Blocked.line(s, now))
    }

    @Test
    fun aSlotShortOfItsIngredientSaysSo() {
        val s = yard(1)
        Engine.selectProduct(s, "Lumberyard", 0, barrel)
        assertEquals(
            "Nothing is producing: 1 slot is short of ingredients. Start a slot on a site to begin again.",
            Blocked.line(s, now)
        )
        assertEquals(1, Blocked.count(s, now).shortOfIngredients)
    }

    @Test
    fun automationThatHasRunOutIsCountedAndTheActionIsRestartingIt() {
        val s = yard(1)
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.automate(s, "Lumberyard", 0, now)
        // its ten minutes run out with nothing to carry it on
        Engine.tick(s, now + 10 * 60_000L + 1_000L)
        assertEquals(
            "Nothing is producing: the automation on 1 slot has run out. Restart the automation on a site to begin again.",
            Blocked.line(s, now + 10 * 60_000L + 1_000L)
        )
        assertEquals(1, Blocked.count(s, now + 10 * 60_000L + 1_000L).automationRanOut)
    }

    @Test
    fun aSlotWaitingForATapIsCountedTooSoTheRowIsNeverEmpty() {
        // no automation at all: a slot that finished its cycle is waiting to be started, which is
        // the most common stopped factory there is in the first hour
        val s = yard(1)
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        Engine.tick(s, now + 10_000)
        val line = Blocked.line(s, now + 10_000)!!
        assertTrue("the row did not say what to do: $line", line.contains(Texts.s(R.string.blocked_act_start)))
        assertTrue("the row did not count the waiting slot: $line", line.contains("1 slot is waiting"))
    }

    @Test
    fun theReasonsAreCountedTogetherInOneLine() {
        val s = yard(2)
        Engine.selectProduct(s, "Lumberyard", 1, barrel) // short of Timber
        val line = Blocked.line(s, now)!!
        assertEquals(
            "Nothing is producing: 1 slot is short of ingredients, 1 slot has no good chosen. Start a slot on a site to begin again.",
            line
        )
    }

    @Test
    fun everyCountIsOneSlotWhateverReasonItHas() {
        val s = yard(3)
        Engine.selectProduct(s, "Lumberyard", 0, 1)
        Engine.startProduction(s, "Lumberyard", 0, now)
        Engine.selectProduct(s, "Lumberyard", 1, barrel)
        val c = Blocked.count(s, now)
        assertEquals(1, c.producing)
        assertEquals(1, c.shortOfIngredients)
        assertEquals(1, c.noGoodChosen)
        assertEquals(3, c.ownedSlots)
    }
}
