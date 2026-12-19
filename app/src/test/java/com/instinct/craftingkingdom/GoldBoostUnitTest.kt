package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Bag of Gold pays its rate every minute, spread over the seconds. The boosts screen called it
 * "every second", which overstates it sixty times over.
 */
class GoldBoostUnitTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun goldBoost(): BoostDef = Data.boosts.first { it.rewardType == "InstantMoney" }

    @Test
    fun theWordsSayAMinuteNotASecond() {
        val line = boostEffectText(GameState(), goldBoost())
        assertTrue("it does not say a minute: $line", line.contains("minute"))
        assertFalse("it still says a second: $line", line.contains("second"))
    }

    @Test
    fun aFullMinuteOfBoostPaysExactlyItsRate() {
        // the words have to match what the engine actually pays
        val s = GameState()
        val b = goldBoost()
        s.boostSlots[0] = BoostSlot(boostId = b.id, startedAt = now, expiresAt = now + 60_000L)
        val gained = Engine.tickBoosts(s, now + 60_000L)
        assertEquals("a minute paid something other than the rate", b.value.toLong(), gained)
        assertTrue("the line says ${boostEffectText(GameState(), b)}", boostEffectText(GameState(), b).contains(b.value.toString()))
    }

    @Test
    fun halfAMinutePaysHalfAndCarriesTheRest() {
        val s = GameState()
        val b = goldBoost()
        s.boostSlots[0] = BoostSlot(boostId = b.id, startedAt = now, expiresAt = now + 120_000L)
        val half = Engine.tickBoosts(s, now + 30_000L)
        assertEquals(b.value.toLong() / 2, half)
        val whole = Engine.tickBoosts(s, now + 60_000L)
        assertEquals("the minute did not pay its rate in full", b.value.toLong(), half + whole)
    }
}
