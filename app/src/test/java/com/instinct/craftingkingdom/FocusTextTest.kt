package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * TalkBack does not set input focus, so the app learns which row he is on from the accessibility
 * focus event, which carries the row's own words. This is the whole of turning those words back
 * into a row.
 */
class FocusTextTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private val items = listOf(
        Item("Lumberyard. 2 slots, 1 producing", isHeading = true),
        Item("Slot 1, Logs, 4 left", slotIndex = 0, locationName = "Lumberyard"),
        Item("Change product for slot 1", slotIndex = 0, locationName = "Lumberyard"),
        Item("Automation for slot 1", slotIndex = 0, locationName = "Lumberyard"),
        Item("Slot 2, empty", slotIndex = 1, locationName = "Lumberyard"),
        Item("Back to map")
    )

    @Test
    fun aRowIsFoundByItsWords() {
        assertEquals(1, FocusText.index(items, "Slot 1, Logs, 4 left"))
        assertEquals(4, FocusText.index(items, "Slot 2, empty"))
    }

    @Test
    fun theSelectedMarkerIsNotPartOfTheRow() {
        val marker = Texts.s(R.string.item_selected, "").trim().trimStart(',', ' ').trim()
        assertEquals("Slot 2, empty", FocusText.stripSelected("Slot 2, empty, $marker"))
        assertEquals(4, FocusText.index(items, "Slot 2, empty, $marker"))
    }

    @Test
    fun everyRowOfASlotGivesThatSlot() {
        for (spoken in listOf("Slot 1, Logs, 4 left", "Change product for slot 1", "Automation for slot 1")) {
            assertEquals(spoken, "Lumberyard" to 0, FocusText.slot(items, spoken))
        }
    }

    @Test
    fun aHeadingIsNotASlot() {
        assertNull(FocusText.slot(items, "Lumberyard. 2 slots, 1 producing"))
        assertNull(FocusText.slot(items, "Back to map"))
    }

    @Test
    fun wordsFromSomewhereElseAreNotARow() {
        assertEquals(-1, FocusText.index(items, "something the system said"))
        assertEquals(-1, FocusText.index(items, ""))
        assertNull(FocusText.slot(items, "something the system said"))
    }
}
