package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A stopped slot used to say only "Slot 3, idle": not which product it was set to, and not why it
 * stopped. He had to press it and be told.
 */
class SlotIdleTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun site(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        Engine.selectProduct(s, "Lumberyard", 0, 1) // Logs
        return s
    }

    @Test
    fun anIdleSlotWithRoomAndIngredientsHasNoReason() {
        val s = site()
        assertNull(SlotStatus.idleReason(s, Data.product(1)!!))
    }

    @Test
    fun aFullStoreIsGivenAsTheReason() {
        val s = site()
        s.storageCap = 1
        s.storage[5] = 1 // something in the store, so it is full
        assertEquals(R.string.slot_idle_store_full, SlotStatus.idleReason(s, Data.product(1)!!))
    }

    @Test
    fun missingIngredientsAreGivenAsTheReason() {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Blacksmith")
        s.storageCap = 1_000
        val needsSomething = Data.productsFor("Blacksmith").firstOrNull { it.ingredients.isNotEmpty() }
        assertTrue("no product with ingredients at the blacksmith", needsSomething != null)
        s.recipes.add(needsSomething!!.id)
        assertEquals(R.string.slot_idle_needs, SlotStatus.idleReason(s, needsSomething))
    }

    @Test
    fun aFullStoreIsSaidBeforeIngredients() {
        // when both are true he can fix the store; that is the one that stops everything
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Blacksmith")
        s.storageCap = 1
        val needsSomething = Data.productsFor("Blacksmith").firstOrNull { it.ingredients.isNotEmpty() }!!
        s.recipes.add(needsSomething.id)
        s.storage[5] = 1
        assertEquals(R.string.slot_idle_store_full, SlotStatus.idleReason(s, needsSomething))
    }

    @Test
    fun everyIdleLineNamesItsProduct() {
        val logs = Data.product(1)!!.display
        for (id in listOf(R.string.slot_idle, R.string.slot_idle_store_full, R.string.slot_idle_needs)) {
            val line = Texts.s(id, 3, logs)
            assertTrue("a line lost the product: $line", line.contains(logs))
            assertTrue("a line lost the slot number: $line", line.contains("3"))
        }
        val automated = Texts.s(R.string.slot_idle_automated, 3, logs, Counts.minutes(7))
        assertTrue("the automated line lost the product: $automated", automated.contains(logs))
        assertTrue("the automated line lost the minutes: $automated", automated.contains("7"))
    }

    @Test
    fun theSiteScreenUsesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the site screen does not ask why a slot is idle", src.contains("SlotStatus.idleLine(s, product, index + 1)"))
        assertTrue("the site screen does not use the line it is given", src.contains("val idle = SlotStatus.idleLine(s, product, index + 1)"))
    }
}
