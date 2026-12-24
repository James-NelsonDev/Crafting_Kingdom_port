package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round nine, branch two: the two numbers read from the wrong place.
 *
 * `R8-W2`: the estate header counted from zero while the row under it and the codex counted from
 * one, so a new estate said "Estate, level 0 of 40" over "Level 1 needs 50 Ladder". `R8-W3`: the
 * codex quoted the first slot's automation price for the next slot, which is the price of a slot he
 * has probably already automated.
 *
 * Both tests here would have failed before this branch, and the codex one asserts that the two
 * prices differ before it asserts which one is used, so it cannot pass by accident on a site where
 * they happen to be equal.
 */
class RoundNineNumbersTest {

    private val now = 1_700_000_000_000L
    private val yard = "Lumberyard"

    @Before
    fun setUp() {
        // the codex rows live in strings_screens.xml, so both resource files are installed
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun owned(slots: Int, built: Int = 0): GameState {
        val s = GameState()
        s.gold = 1_000_000_000L
        s.estateLevelsBuilt = built
        s.estateLevel = built
        Engine.openLocation(s, yard)
        val st = s.loc(yard)
        while (st.slots.size < slots) st.slots.add(Slot())
        return s
    }

    private fun estateTexts(s: GameState): List<String> =
        estateRows(s, act = { }, navigate = { }).map { it.text }

    // ---- R8-W2: one level number --------------------------------------------------------------

    @Test
    fun theEstateHeaderSaysTheLevelTheRowUnderItSays() {
        val s = owned(1)
        val texts = estateTexts(s)
        val header = texts.first()
        val needs = texts.firstOrNull { it.contains(Texts.s(R.string.estate_needs).substringBefore("%")) }
        assertTrue("no needs row on the estate", needs != null)
        // would have failed before this branch: the header read estateLevelsBuilt, which is 0 here
        assertTrue("the header does not say level 1: $header", header.contains(Texts.s(R.string.estate_header, 1, Data.homesteadLevels.size, s.storageExtensionSize())))
        assertTrue("the row under it says a different level: $needs", needs!!.contains("1"))
        assertEquals("the two numbers still disagree", 1, Engine.estateLevel(s))
    }

    @Test
    fun theEstateHeaderFollowsTheLevelHeHasBuiltTo() {
        val s = owned(2, built = 3)
        val header = estateTexts(s).first()
        // would have failed before this branch, which said 3 where the row under it said 4
        assertTrue(
            "the header does not say level 4: $header",
            header.contains(Texts.s(R.string.estate_header, 4, Data.homesteadLevels.size, s.storageExtensionSize()))
        )
        assertFalse("the header still counts from zero: $header", header.contains(Texts.s(R.string.estate_header, 3, Data.homesteadLevels.size, s.storageExtensionSize())))
    }

    @Test
    fun theMapRowAndTheEstateScreenAgreeOnTheLevel() {
        val s = owned(1, built = 2)
        val mapRow = mapRows(s, now, act = { }, navigate = { }).first { it.text.startsWith(Texts.s(R.string.nav_estate).substringBefore("%")) }
        val header = estateTexts(s).first()
        // would have failed before this branch: the map row read the built count, the header too,
        // and the row under the header read the level
        assertTrue("the map row does not say level 3: ${mapRow.text}", mapRow.text == Texts.s(R.string.nav_estate, 3))
        assertTrue("the header does not say level 3: $header", header.contains(Texts.s(R.string.estate_header, 3, Data.homesteadLevels.size, s.storageExtensionSize())))
    }

    // ---- R8-W3: the codex automation price ----------------------------------------------------

    @Test
    fun theCodexQuotesTheNextSlotsAutomationRatherThanTheFirsts() {
        val s = owned(3)
        val first = s.automationPrice(yard, 0)
        val next = s.automationPrice(yard, 3)
        assertNotEquals("this site prices both slots the same, so the test proves nothing", first, next)
        val line = Codex.siteLine(s, Data.location(yard)!!)
        // the clause itself, not a substring of the whole line: one price can be part of another
        val clause = line.substringAfter("automation starts at ", "").substringBefore(" gold", "")
        // would have failed before this branch, which passed index 0
        assertEquals("the codex does not quote the next slot's price: $line", Engine.fmt(next), clause)
        assertNotEquals("the codex still quotes the first slot's price: $line", Engine.fmt(first), clause)
    }

    @Test
    fun aFreshlyBoughtSiteQuotesThePriceOfTheSlotItActuallyHas() {
        // one slot: the next slot is slot 1, and the codex must not quote slot 0's price for it
        val s = owned(1)
        val first = s.automationPrice(yard, 0)
        val next = s.automationPrice(yard, 1)
        val line = Codex.siteLine(s, Data.location(yard)!!)
        val clause = line.substringAfter("automation starts at ", "").substringBefore(" gold", "")
        assertTrue("the codex lost the automation clause: $line", clause.isNotEmpty())
        if (first != next) {
            assertEquals("the codex quotes the slot he already has: $line", Engine.fmt(next), clause)
        }
    }
}
