package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * An active boost slot gave its name and the minutes left, so he had to remember what the name
 * means. It now says what the boost does while it is running.
 */
class BoostLineTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun slot(boostId: String, minutes: Long): BoostSlot =
        BoostSlot(boostId = boostId, startedAt = now, expiresAt = now + minutes * 60_000L)

    @Test
    fun anActiveSlotSaysWhatTheBoostDoes() {
        val boost = Data.boosts.first { it.rewardType == "SalesPrice" }
        val line = BoostLine.active(GameState(), 2, slot(boost.id, 7), now)
        assertTrue("the slot number is gone: $line", line.contains("2"))
        assertTrue("the name is gone: $line", line.contains(boostName(boost.id)))
        assertTrue("the minutes are gone: $line", line.contains("7"))
        assertTrue("the effect is gone: $line", line.contains(boostEffectText(GameState(), boost)))
    }

    @Test
    fun everyKindOfBoostSaysItsOwnEffect() {
        for (b in Data.boosts.take(40)) {
            val line = BoostLine.active(GameState(), 1, slot(b.id, 10), now)
            assertEquals(
                "wrong line for ${b.id}",
                Texts.s(R.string.boost_slot_active_effect, 1, boostName(b.id), Counts.minutes(10), boostEffectText(GameState(), b)),
                line
            )
        }
    }

    @Test
    fun theMinutesNeverGoNegative() {
        val boost = Data.boosts.first()
        val line = BoostLine.active(GameState(), 1, slot(boost.id, 0), now + 60_000L)
        assertTrue("a negative minute leaked: $line", !line.contains("-"))
    }

    @Test
    fun anUnknownBoostStillSaysSomething() {
        val line = BoostLine.active(GameState(), 1, slot("NoSuchBoost", 5), now)
        assertTrue("it went silent: $line", line.isNotEmpty())
        assertTrue("the name is gone: $line", line.contains("5"))
    }

    @Test
    fun noInternalIdIsSpoken() {
        for (b in Data.boosts) {
            val line = BoostLine.active(GameState(), 1, slot(b.id, 10), now)
            assertFalse("an id leaked into: $line", Regex("[a-z][A-Z]").containsMatchIn(line))
        }
    }

    @Test
    fun theBoostsScreenUsesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the boosts screen does not use it", src.contains("BoostLine.active(s, index + 1, slot, now)"))
    }
}
