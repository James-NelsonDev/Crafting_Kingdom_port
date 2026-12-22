package com.instinct.craftingkingdom

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The statistics screen says the most gold he has ever held and the time he has played. Both are
 * counters the save has to carry, and an older save has neither.
 */
class PlayStatsTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theBestIsTheMostHeHasHeld() {
        val s = GameState()
        s.gold = 5_000L
        assertTrue("a new best was not noticed", Engine.noteSecond(s))
        assertEquals(5_000L, s.bestGold)
        s.gold = 4_000L
        assertFalse("spending is not a new best", Engine.noteSecond(s))
        assertEquals(5_000L, s.bestGold)
        s.gold = 9_000L
        assertTrue(Engine.noteSecond(s))
        assertEquals(9_000L, s.bestGold)
    }

    @Test
    fun everySecondIsCounted() {
        val s = GameState()
        repeat(60) { Engine.noteSecond(s) }
        assertEquals(60_000L, s.playMillis)
    }

    @Test
    fun bothSurviveASave() {
        val s = GameState()
        s.gold = 7_000L
        s.bestGold = 9_000L
        s.playMillis = 123_000L
        val back = GameState.fromJson(JSONObject(s.toJson().toString()))
        assertEquals(9_000L, back.bestGold)
        assertEquals(123_000L, back.playMillis)
    }

    @Test
    fun anOlderSaveStartsItsBestFromWhatHeHolds() {
        val back = GameState.fromJson(JSONObject("{\"gold\": 4200}"))
        assertEquals("an older save lost his best", 4_200L, back.bestGold)
        assertEquals(0L, back.playMillis)
    }
}
