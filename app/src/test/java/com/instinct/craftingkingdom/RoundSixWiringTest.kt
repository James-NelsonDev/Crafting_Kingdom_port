package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The wiring the round six rows depend on, checked where it lives.
 *
 * The engine branch could not prove any of this on its own: [Engine.tickLive] and [Engine.reanchor]
 * are dead code until the screen calls them, and a row that turns on a rule which never runs is
 * worse than no row at all. So the call sites are read out of the source, the way the ascend guard
 * and the import guard already are.
 */
class RoundSixWiringTest {

    private val main = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
    private val city = File("src/main/java/com/instinct/craftingkingdom/CityScreen.kt").readText()

    private fun count(src: String, needle: String): Int =
        Regex(Regex.escape(needle)).findAll(src).count()

    @Test
    fun theLiveLoopGoesThroughTickLiveWithTheRealForegroundState() {
        assertEquals(
            "the live loop does not call tickLive exactly once",
            1,
            count(main, "Engine.tickLive(")
        )
        assertTrue(
            "tickLive is not given the real foreground state",
            main.contains("Engine.tickLive(state, now, AppLifecycle.inForeground)")
        )
    }

    @Test
    fun theOpenAndCatchUpPathStaysOnThePlainTick() {
        assertEquals(
            "the catch-up path no longer calls Engine.tick exactly once",
            1,
            count(main, "Engine.tick(state, now)")
        )
    }

    @Test
    fun theClockIsCheckedBeforeAnythingIsCaughtUp() {
        val reanchor = main.indexOf("Engine.reanchor(state, now, lastOpen)")
        val catchUp = main.indexOf("Engine.tick(state, now)")
        assertTrue("the open effect does not reanchor the clock", reanchor >= 0)
        assertTrue("the reanchor is not before the catch-up tick", reanchor < catchUp)
        assertTrue(
            "the clock line is not joined to the report",
            main.contains("listOfNotNull(clockMoved, away")
        )
    }

    @Test
    fun aRuleSaleAndAFinishedCycleAreBothSaid() {
        assertTrue(
            "the house rule line is never said",
            main.contains("r.houseRule?.let { say(it.text(), it.urgency, it.spoken) }")
        )
    }

    @Test
    fun aBeatenRecordIsSaidOnceWhereTheNoticesAre() {
        assertTrue("a beaten record is never said", main.contains("Records.takeBeat(state)"))
        assertEquals("a beaten record can be said twice", 1, count(main, "Records.takeBeat("))
    }

    @Test
    fun theMapRowComesFromTheEngine() {
        assertTrue("the map does not ask the engine why nothing produces", main.contains("Blocked.line(s, now)"))
    }

    @Test
    fun theIdleLineComesFromTheEngine() {
        assertTrue(
            "the slot row builds its own idle line instead of asking SlotStatus",
            main.contains("SlotStatus.idleLine(s, product, index + 1)")
        )
    }

    @Test
    fun bothHouseRulesHaveTheirOwnRow() {
        assertTrue("the city has no store rule row", city.contains("R.string.keep_store_clear_off"))
        assertTrue("the store rule cannot be turned on", city.contains("s.keepStoreClear = !s.keepStoreClear"))
        assertTrue("the site has no automation rule row", main.contains("R.string.auto_restart_off"))
        assertTrue("the automation rule cannot be turned on", main.contains("s.autoRestart = !s.autoRestart"))
    }

    @Test
    fun theCodexFindRowIsWiredToTheScreensState() {
        assertTrue("the codex query is not kept by the screen", main.contains("var codexQuery by remember"))
        assertTrue("the codex is not given the query", main.contains("query = { codexQuery }"))
        assertTrue("typing in the codex does not rebuild its rows", main.contains("codexQuery,"))
    }
}
