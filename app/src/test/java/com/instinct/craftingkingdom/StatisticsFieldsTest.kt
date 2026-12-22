package com.instinct.craftingkingdom

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The two counters the statistics screen needs that the save did not carry: the most gold he has
 * ever held and the time he has played for. An older save reads back as its current gold and no
 * time at all, rather than as a record of nothing.
 */
class StatisticsFieldsTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun bothCountersSurviveASaveAndLoad() {
        val s = GameState()
        s.gold = 4_000L
        s.bestGold = 9_000L
        s.playMillis = 3_600_000L
        val back = GameState.fromJson(JSONObject(s.toJson().toString()))
        assertEquals(9_000L, back.bestGold)
        assertEquals(3_600_000L, back.playMillis)
    }

    @Test
    fun anOldSaveReadsBackAsItsCurrentGoldAndNoTime() {
        val old = JSONObject(GameState().apply { gold = 1_234L }.toJson().toString())
        old.remove("bestGold")
        old.remove("playMillis")
        val back = GameState.fromJson(old)
        assertEquals("the old save did not fall back to his gold", 1_234L, back.bestGold)
        assertEquals("the old save did not start its clock at nothing", 0L, back.playMillis)
    }

    @Test
    fun aFreshGameStartsAtNothing() {
        val s = GameState()
        assertEquals(0L, s.bestGold)
        assertEquals(0L, s.playMillis)
    }
}
