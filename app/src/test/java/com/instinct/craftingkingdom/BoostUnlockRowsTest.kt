package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The boosts screen said "Master Farmer, 10 percent faster production at the Farm, locked" and a
 * tap said only that it was locked. Sixteen of the twenty are shut at the start, so the four he
 * could use were somewhere inside sixteen rows that did nothing, and the reason each one was shut
 * was already in the app, on the codex.
 *
 * The list is now split, each row carries the codex's own line, and a shut row is information
 * rather than a button with nothing behind it.
 */
class BoostUnlockRowsTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun rows(s: GameState): List<Item> = boostRows(s, now, act = { }, navigate = { })

    @Test
    fun sixteenOfTheTwentyAreShutAtTheStart() {
        val s = GameState()
        assertEquals("the starting locks changed", 16, Data.boosts.count { !Engine.boostUnlocked(s, it) })
        assertEquals("the starting unlocks changed", 4, Data.boosts.count { Engine.boostUnlocked(s, it) })
    }

    @Test
    fun theListIsSplitIntoWhatHeCanStartAndWhatIsShut() {
        val s = GameState()
        val list = rows(s)
        val availableAt = list.indexOfFirst { it.text == Texts.s(R.string.boost_group_available, 4) }
        val lockedAt = list.indexOfFirst { it.text == Texts.s(R.string.boost_group_locked, 16) }
        assertTrue("there is no group of what he can start", availableAt >= 0)
        assertTrue("the locked group is not below it", lockedAt > availableAt)
        for (b in Data.boosts) {
            val at = list.indexOfFirst { it.text == Codex.boostLine(s, b) }
            assertTrue("${b.id} has no row", at >= 0)
            if (Engine.boostUnlocked(s, b)) {
                assertTrue("${b.id} is not under the group he can use", at > availableAt && at < lockedAt)
            } else {
                assertTrue("${b.id} is not under the locked group", at > lockedAt)
            }
        }
    }

    @Test
    fun theGroupSaysHowManyAreInIt() {
        val s = GameState()
        val list = rows(s)
        val open = Data.boosts.count { Engine.boostUnlocked(s, it) }
        assertTrue(
            "the first group does not count itself",
            list.any { it.text == Texts.s(R.string.boost_group_available, open) }
        )
        assertTrue(
            "the locked group does not count itself",
            list.any { it.text == Texts.s(R.string.boost_group_locked, Data.boosts.size - open) }
        )
    }

    @Test
    fun aLockedRowSaysWhatWouldOpenIt() {
        val s = GameState()
        val shut = Data.boosts.first { !Engine.boostUnlocked(s, it) && it.requirement == "HaveDepartment" }
        val row = rows(s).first { it.text == Codex.boostLine(s, shut) }
        assertTrue("the row does not say why: ${row.text}", row.text.contains("Locked until"))
        assertTrue(
            "the row does not name the site: ${row.text}",
            row.text.contains(Codex.boostRequirement(shut))
        )
    }

    @Test
    fun aLockedRowIsNotAButton() {
        val s = GameState()
        for (b in Data.boosts.filterNot { Engine.boostUnlocked(s, it) }) {
            val row = rows(s).first { it.text == Codex.boostLine(s, b) }
            assertNull("a shut boost is still a button: ${row.text}", row.action)
        }
    }

    @Test
    fun everyRowSaysWhatItDoesAndWhatItCosts() {
        val s = GameState()
        val cost = Engine.fmt(Engine.boostCost(s))
        for (b in Data.boosts) {
            val row = rows(s).first { it.text == Codex.boostLine(s, b) }
            assertTrue("${b.id} lost its effect: ${row.text}", row.text.contains(boostEffectText(s, b)))
            assertTrue("${b.id} lost its price: ${row.text}", row.text.contains(cost))
            assertTrue("${b.id} lost its duration: ${row.text}", row.text.contains(Engine.boostDurationMinutes(s).toString()))
        }
    }

    @Test
    fun anAvailableRowStillStartsTheBoost() {
        val s = GameState()
        val b = Data.boosts.first { Engine.boostUnlocked(s, it) }
        val before = s.gold
        rows(s).first { it.text == Codex.boostLine(s, b) }.action!!.invoke()
        assertTrue("the boost did not start", s.boostSlots.any { it.active && it.boostId == b.id })
        assertEquals("it did not charge the price", before - Engine.boostCost(s), s.gold)
    }

    @Test
    fun aLockedBoostOpensWhenItsSiteDoes() {
        // the reason is read from the game, so a row that opens is no longer in the locked group
        val s = GameState()
        val shut = Data.boosts.first { !Engine.boostUnlocked(s, it) && it.requirement == "HaveDepartment" }
        s.loc(shut.requiredLocation).owned = true
        val list = rows(s)
        val row = list.first { it.text == Codex.boostLine(s, shut) }
        assertTrue("the row still says it is shut: ${row.text}", !row.text.contains("Locked until"))
        assertTrue("it did not become a button", row.action != null)
    }

    @Test
    fun theScreenBuildsItFromThisFunction() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the boosts screen is not using it", src.contains("boostRows(s, now, act, navigate)"))
        assertTrue("the boosts screen is not using the codex's line", src.contains("Codex.boostLine(s, b)"))
    }
}
