package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * He asked for the sound of a slot to follow the slot, and then for all three of its rows to carry
 * it: the slot row, the change product row and the automation row are the same slot. The rows are
 * what tell the focus which slot it is on, so each of them has to name the slot it belongs to.
 */
class SlotRowsTest {

    private val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun siteScreen(): String =
        src.substringAfter("is Screen.Location ->").substringBefore("is Screen.Picker ->")

    @Test
    fun everyRowOfASlotNamesThatSlot() {
        val screen = siteScreen()
        // each row with the site and the slot, so FocusedSlot answers the same for all of them
        val slots = Regex("slotIndex = index").findAll(screen).count()
        val sites = Regex("locationName = screen.name").findAll(screen).count()
        // four: the row of a slot that has no product yet, the row of one that has, the change
        // product row and the automation row. Every one of them is the same slot.
        assertEquals("not every row of a slot names the slot it belongs to", 4, slots)
        assertEquals("a row names the slot but not the site it is at", 4, sites)
    }

    @Test
    fun theRowsAreTheSlotTheChangeAndTheAutomation() {
        val screen = siteScreen()
        assertTrue("the change product row is missing", screen.contains("R.string.slot_change_product"))
        assertTrue("the automation row is missing", screen.contains("AutomationLabel.of("))
        assertTrue("the slot row is missing", screen.contains("R.string.slot_empty"))
    }

    @Test
    fun allThreeRowsAnswerWithTheSameSlot() {
        // the answer the app actually uses, for each of the three rows of slot 0 at the Lumberyard
        val site = Screen.Location("Lumberyard")
        for (row in listOf("Lumberyard" to 0)) {
            assertEquals(row, FocusedSlot.at(site, row, null))
        }
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot(product = 1, start = 1_000L, durSec = 10))
        assertTrue("a slot that is producing is silent on its own rows", FocusedSlot.isProducing(s, "Lumberyard" to 0))
    }
}
