package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * "Not enough for the ingredients" was the whole sentence on the most common stall in a crafting
 * game: a slot set to a good whose ingredient he stopped making, with no way to hear which one, how
 * many the recipe wants, or how many he holds. The idle line now names the first ingredient it
 * cannot cover, because the second one is only in the way after the first.
 */
class SlotShortageTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private val barrel = 33
    private val timber = 2

    private fun site(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        s.recipes.add(barrel)
        Engine.selectProduct(s, "Lumberyard", 0, barrel)
        return s
    }

    @Test
    fun theLineNamesTheIngredientTheRecipeWantsAndWhatHeHolds() {
        val s = site()
        // a Barrel wants two Timber and one Metal Parts; he has one Timber
        s.storage[timber] = 1
        val line = SlotStatus.idleLine(s, Data.product(barrel)!!, 1)
        assertEquals("Slot 1, Barrel, idle. It needs 2 Timber and you have 1", line)
    }

    @Test
    fun aSlotShortOfTwoThingsNamesTheFirstOne() {
        val s = site()
        // nothing at all in the store: the recipe wants Timber first and Metal Parts after it
        val line = SlotStatus.idleLine(s, Data.product(barrel)!!, 2)
        assertEquals("Slot 2, Barrel, idle. It needs 2 Timber and you have 0", line)
        assertTrue("the line named the second ingredient instead of the first", !line!!.contains("Metal"))
    }

    @Test
    fun aSlotWithEverythingItNeedsHasNothingToExplain() {
        val s = site()
        s.storage[timber] = 2
        s.storage[Data.productNamed("MetalParts")!!.id] = 1
        assertNull(SlotStatus.idleLine(s, Data.product(barrel)!!, 1))
        assertNull(SlotStatus.missingIngredient(s, Data.product(barrel)!!))
    }

    @Test
    fun aFullStoreIsSaidBeforeAnyIngredient() {
        // with both true, the store is the one that stops every slot and the one he can fix
        val s = site()
        s.storageCap = 1
        s.storage[timber] = 1
        val line = SlotStatus.idleLine(s, Data.product(barrel)!!, 1)
        assertEquals(Texts.s(R.string.slot_idle_store_full, 1, "Barrel"), line)
    }

    @Test
    fun theOldReasonStillAnswersTheSameWay() {
        // the screen's own reason code is unchanged, so nothing that reads it can break
        val s = site()
        assertEquals(R.string.slot_idle_needs, SlotStatus.idleReason(s, Data.product(barrel)!!))
    }

    @Test
    fun theMissingIngredientIsTheRecipeSFirstOneThatIsShort() {
        val s = site()
        val metal = Data.productNamed("MetalParts")!!.id
        s.storage[timber] = 5
        s.storage[metal] = 0
        val missing = SlotStatus.missingIngredient(s, Data.product(barrel)!!)!!
        assertEquals("Metal Parts", missing.name)
        assertEquals(1, missing.need)
        assertEquals(0, missing.held)
    }
}
