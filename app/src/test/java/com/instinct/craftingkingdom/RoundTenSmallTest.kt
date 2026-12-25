package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round ten: three small rows, no new model and no save change.
 *
 * `R7-X2` the ascension confirmation said "you keep 0 quest rewards" at the start of a round, which
 * is the moment it costs the most and says the least. `R8-Z5` a phone in do not disturb silences
 * the alerts exactly as thoroughly as a block, and the game said nothing. `R1-E3` the picker row
 * said what a good pays and what it needs, and never what the ingredients are worth.
 *
 * The first and third would have failed before this change. The second cannot be proved here: it
 * needs a phone in a mode, so what is tested is that the row is wired and says the right thing.
 */
class RoundTenSmallTest {

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun castle(s: GameState): List<String> =
        castleRows(s, questCategory = "All", ascendArmed = true, act = { }, navigate = { }, selectCategory = { }, ascendTap = { }, ascendCancel = { })
            .map { it.text }

    // ---- R7-X2 -------------------------------------------------------------------------------

    @Test
    fun theAscensionAskListsWhatGoesWhenNothingIsBanked() {
        val s = GameState()
        assertTrue("this fixture has claims banked, so the test proves nothing", s.claims.isEmpty())
        val ask = castle(s).firstOrNull { it.startsWith(Texts.s(R.string.ascend_ask_nothing).substringBefore("%")) }
        // would have failed before this change: the armed row was the counted one, saying
        // "you keep 0 quest rewards" while everything else went
        assertNotNull("the confirmation is not the nothing version: ${castle(s)}", ask)
        assertFalse("the confirmation still counts rewards: $ask", ask!!.contains("0 quest rewards"))
        assertTrue("the confirmation does not say the sites go: $ask", ask.contains("sites"))
        assertTrue("the confirmation does not say the store goes: $ask", ask.contains("store"))
    }

    @Test
    fun theAskStillCountsWhenThereIsSomethingToKeep() {
        val s = GameState()
        s.claims.add("quest-1")
        val ask = castle(s).firstOrNull { it.startsWith(Texts.s(R.string.ascend_ask).substringBefore("%")) }
        assertNotNull("the counted confirmation is missing: ${castle(s)}", ask)
        assertTrue("the counted confirmation lost the count: $ask", ask!!.contains("1"))
    }

    // ---- R8-Z5 -------------------------------------------------------------------------------

    @Test
    fun theSilencedRowExistsInBothLanguagesAndSaysTheGameCannotChangeIt() {
        val en = ScreensStrings.english()
        val idn = ScreensStrings.indonesian()
        for (key in listOf("options_silenced_row", "options_silenced_test_alert")) {
            assertNotNull("$key is missing in English", en[key])
            assertNotNull("$key is missing in Indonesian", idn[key])
            assertTrue("$key is empty in Indonesian", idn[key]!!.isNotBlank())
        }
        // the row says what is happening and offers nothing: which mode the phone is in is his
        assertTrue("the row does not say the phone is doing it", en["options_silenced_row"]!!.contains("phone"))
        assertTrue("the row does not say the game cannot change it", en["options_silenced_row"]!!.contains("cannot change"))
    }

    @Test
    fun theOptionsScreenAsksThePhoneWhetherItIsSilencing() {
        // a wiring test: the detection itself needs a phone in a mode, so this proves the row is
        // asked for rather than assuming it is
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the Options screen never asks whether the phone is silencing", src.contains("Blocking.silencedByMode(ctx)"))
        assertTrue("the silenced row is never built", src.contains("R.string.options_silenced_row"))
        assertTrue("the test alert does not refuse when silenced", src.contains("R.string.options_silenced_test_alert"))
        val blocking = File("src/main/java/com/instinct/craftingkingdom/Blocking.kt").readText()
        assertTrue("the check does not read the phone's interruption filter", blocking.contains("currentInterruptionFilter"))
    }

    // ---- R1-E3 -------------------------------------------------------------------------------

    @Test
    fun thePickerRowSaysWhatTheIngredientsAreWorth() {
        val timber = Data.productNamed("Timber")!!
        val worth = ProductLine.ingredientWorth(timber)
        assertNotNull("this good has no ingredients, so the test proves nothing", worth)
        var expected = 0L
        for ((name, count) in timber.ingredients) expected += Data.productNamed(name)!!.sale * count
        assertEquals("the worth is not the ingredients at their own prices", expected, worth)
        val line = ProductLine.of(timber)
        // would have failed before this change, when the line ended at the ingredient list
        assertTrue("the row does not say what the ingredients are worth: $line", line.contains("worth"))
        assertTrue("the row does not quote the number: $line", line.contains(Engine.fmt(worth!!)))
    }

    @Test
    fun aGoodWithNoIngredientsGetsNoWorthClause() {
        val logs = Data.productNamed("Logs")!!
        assertNull("a raw good was given an ingredient worth", ProductLine.ingredientWorth(logs))
        assertFalse("a raw good's row talks about worth", ProductLine.of(logs).contains("worth"))
    }

    @Test
    fun theWorthLineDoesNotDoubleTheSentenceEnd() {
        val timber = Data.productNamed("Timber")!!
        val line = ProductLine.of(timber)
        assertFalse("the row ends a sentence twice: $line", line.contains(".."))
    }
}
