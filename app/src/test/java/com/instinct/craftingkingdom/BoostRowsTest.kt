package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The empty boost slot announced itself as a button that said "Choose a boost" and then did
 * nothing at all when he pressed it. A row that promises an action has to have one, or it should
 * not claim to be a button.
 */
class BoostRowsTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(s: GameState): List<Item> = boostRows(s, now, act = { }, navigate = { })

    @Test
    fun anEmptySlotIsNotAButton() {
        val empty = rows(GameState()).first { it.text.startsWith("Slot 1") }
        assertNull("the empty slot is still a button that does nothing", empty.action)
    }

    @Test
    fun anEmptySlotStillSaysWhereToStart() {
        val empty = rows(GameState()).first { it.text.startsWith("Slot 1") }
        assertTrue("it no longer points at the list: ${empty.text}", empty.text.contains("below"))
    }

    @Test
    fun anActiveSlotIsInformationToo() {
        val s = GameState()
        val boost = Data.boosts.first()
        s.boostSlots[0] = BoostSlot(boostId = boost.id, startedAt = now, expiresAt = now + 600_000L)
        val slotRow = rows(s).first { it.text.startsWith("Slot 1") }
        assertNull("an active slot is a button", slotRow.action)
        assertTrue("it lost the name", slotRow.text.contains(boostName(boost.id)))
    }

    @Test
    fun theBoostListItselfIsPressable() {
        val boosts = rows(GameState()).filter { it.text.startsWith("Boost ") || it.text.contains("locked") }
        assertTrue("no boosts in the list", boosts.isNotEmpty())
        for (b in boosts) {
            assertTrue("a boost row cannot be pressed: ${b.text}", b.action != null)
        }
    }

    @Test
    fun everySlotGetsARow() {
        val s = GameState()
        val slotRows = rows(s).count { it.text.startsWith("Slot ") }
        assertEquals("not one row per slot", s.boostSlots.size, slotRows)
    }

    @Test
    fun theScreenIsBuiltFromTheSameFunction() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the boosts screen is not using it", src.contains("boostRows(s, now, act, navigate)"))
    }
}
