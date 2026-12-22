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
        ScreensStrings.install()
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
    fun theBoostsHeCanStartArePressable() {
        val s = GameState()
        val available = Data.boosts.filter { Engine.boostUnlocked(s, it) }
        val list = rows(s)
        assertTrue("no boosts in the list", available.isNotEmpty())
        for (b in available) {
            val row = list.first { it.text == Codex.boostLine(s, b) }
            assertTrue("a boost he can start cannot be pressed: ${row.text}", row.action != null)
        }
    }

    @Test
    fun aLockedBoostIsNotAButtonThatOnlySaysItIsLocked() {
        // the row now ends with what would open it, so a tap has nothing left to add
        val s = GameState()
        val locked = Data.boosts.filterNot { Engine.boostUnlocked(s, it) }
        val list = rows(s)
        assertTrue("no locked boosts to check", locked.isNotEmpty())
        for (b in locked) {
            val row = list.first { it.text == Codex.boostLine(s, b) }
            assertNull("a locked boost is still a button: ${row.text}", row.action)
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
