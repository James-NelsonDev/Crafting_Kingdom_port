package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The princess screen used to say the next gift comes after midnight UTC, which left him to work
 * out what that was in his own day. It now says how long the wait is.
 */
class PrincessCountdownTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theNextGiftIsTheStartOfTheNextUtcDay() {
        val next = Engine.princessNextGiftAt(now)
        assertTrue("the next gift is not in the future", next > now)
        assertTrue("the next gift is more than a day away", next - now <= 86_400_000L)
        assertEquals("the next gift is not on a day boundary", 0L, next % 86_400_000L)
    }

    @Test
    fun itCountsDownToThatMoment() {
        val at = Engine.princessNextGiftAt(now)
        assertEquals(Engine.princessNextGiftAt(now), Engine.princessNextGiftAt(at - 1))
        assertTrue("the countdown did not shrink as the day went on",
            Engine.princessNextGiftAt(at - 1) - (at - 1) < Engine.princessNextGiftAt(now) - now)
    }

    @Test
    fun theWordsReadAsATime() {
        assertEquals(Texts.s(R.string.duration_less_minute), Durations.until(0))
        assertEquals(Texts.s(R.string.duration_less_minute), Durations.until(-5_000))
        assertEquals(Texts.s(R.string.duration_minute), Durations.until(60_000))
        assertEquals(Texts.s(R.string.duration_minutes, 2L), Durations.until(61_000))
        assertEquals(Texts.s(R.string.duration_minutes, 59L), Durations.until(59L * 60_000L))
        assertEquals(Texts.s(R.string.duration_hour), Durations.until(60L * 60_000L))
        assertEquals(Texts.s(R.string.duration_hours_minutes, 7L, 12L), Durations.until((7L * 60L + 12L) * 60_000L))
        assertEquals(Texts.s(R.string.duration_hours, 23L), Durations.until(23L * 60L * 60_000L))
    }

    @Test
    fun itRoundsUpRatherThanPromisingItEarly() {
        // 30 seconds left reads as a minute, never as nothing left
        assertEquals(Texts.s(R.string.duration_minute), Durations.until(30_000))
        assertFalse("it said there was nothing left while time remained", Durations.until(30_000).contains("less"))
    }

    @Test
    fun theScreenNoLongerMakesHimConvertUtc() {
        val taken = Texts.s(R.string.princess_taken, "7 hours 12 minutes", "8:00 AM")
        assertFalse("the screen still talks about UTC: $taken", taken.contains("UTC"))
        assertTrue("the screen does not say how long: $taken", taken.contains("7 hours 12 minutes"))
        // round nine: and it says the hour in his own clock, which is what he plans around
        assertTrue("the screen does not say when: $taken", taken.contains("8:00 AM"))
    }

    @Test
    fun theGiftRowCarriesTheDeadlineToo() {
        // "take it now or later" is answered by the time left, so the row that takes it says both
        val take = Texts.s(R.string.princess_take, "1,000", "7 hours 12 minutes", "8:00 AM")
        assertTrue("the take row lost the gold: $take", take.contains("1,000"))
        assertTrue("the take row does not say how long is left: $take", take.contains("7 hours 12 minutes"))
        assertTrue("the take row does not say when it resets: $take", take.contains("8:00 AM"))
    }

    @Test
    fun thePrincessScreenUsesTheCountdown() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue(
            "the princess screen does not ask when the next gift is",
            src.contains("Engine.princessNextGiftAt(now)")
        )
        assertTrue(
            "the princess screen does not turn that into words",
            src.contains("Durations.until(")
        )
    }
}
