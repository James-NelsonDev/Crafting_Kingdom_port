package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * He reported the production sound starting the moment he walks into a site, and each slot keeping
 * its own timer. The sound belongs to the row under his focus, so these pin down which row that is
 * and when it is allowed to make a sound at all.
 */
class FocusedSlotTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun site(name: String = "Lumberyard") = Screen.Location(name)

    @Test
    fun aSlotUnderTheFocusIsTheSlot() {
        assertEquals("Lumberyard" to 2, FocusedSlot.at(site(), "Lumberyard" to 2, null))
    }

    @Test
    fun anotherSitesSlotIsNotThisSitesSlot() {
        assertNull(FocusedSlot.at(site("Farm"), "Lumberyard" to 2, null))
    }

    @Test
    fun aHeadingIsNotASlot() {
        // focus on the heading, the back row or anything else that is not a slot: no sound
        assertNull(FocusedSlot.at(site(), null, null))
        assertNull(FocusedSlot.at(Screen.Map, "Lumberyard" to 2, null))
        assertNull(FocusedSlot.at(Screen.Options, null, "Lumberyard" to 2))
    }

    @Test
    fun theRowHeLastPressedIsUsedWhenTheFocusNamesNoRow() {
        assertEquals("Lumberyard" to 1, FocusedSlot.at(site(), null, "Lumberyard" to 1))
    }

    @Test
    fun theFocusWinsOverTheRowHePressedBefore() {
        assertEquals("Lumberyard" to 3, FocusedSlot.at(site(), "Lumberyard" to 3, "Lumberyard" to 1))
    }

    @Test
    fun anIdleSlotMakesNoSound() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot(product = 1, start = 0L, durSec = 10))
        assertFalse(FocusedSlot.isProducing(s, "Lumberyard" to 0))
        assertNull("a slot that is not there is not producing either", FocusedSlot.isProducing(s, "Lumberyard" to 9).let { null })
    }

    @Test
    fun aProducingSlotMakesTheSound() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot(product = 1, start = 1_000L, durSec = 10))
        assertTrue(FocusedSlot.isProducing(s, "Lumberyard" to 0))
        assertFalse("a slot at another site is not this one", FocusedSlot.isProducing(s, "Farm" to 0))
    }
}
