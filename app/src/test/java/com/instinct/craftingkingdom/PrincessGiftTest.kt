package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The princess gift grows by one base amount a day: the first is 100, then 200, then 300. The screen
 * promised 100 and then paid 200, because the gift count moved before the amount was worked out.
 */
class PrincessGiftTest {

    private val day = 86_400_000L
    private val day0 = 1_000_000_000_000L / day * day

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun goldAfter(days: Int): Long {
        val s = GameState()
        s.gold = 0
        for (d in 0 until days) Engine.princessVisit(s, day0 + d * day + 1_000L)
        return s.gold
    }

    @Test
    fun theFirstGiftIsTheBase() {
        assertEquals(100L, goldAfter(1))
    }

    @Test
    fun eachDayAddsAnotherHundred() {
        assertEquals(300L, goldAfter(2))
        assertEquals(600L, goldAfter(3))
    }

    @Test
    fun theRowPromisesWhatHeIsThenPaid() {
        val s = GameState()
        s.gold = 0
        val promised = Engine.princessGift(s)
        Engine.princessVisit(s, day0 + 1_000L)
        assertEquals("the row promised $promised and he was paid ${s.gold}", promised, s.gold)
    }

    @Test
    fun theSecondDayPromisesWhatItPays() {
        val s = GameState()
        s.gold = 0
        Engine.princessVisit(s, day0 + 1_000L)
        val promised = Engine.princessGift(s)
        val before = s.gold
        Engine.princessVisit(s, day0 + day + 1_000L)
        assertEquals("the row promised $promised", promised, s.gold - before)
        assertEquals(200L, promised)
    }
}
