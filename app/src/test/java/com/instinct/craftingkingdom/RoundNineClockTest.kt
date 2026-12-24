package com.instinct.craftingkingdom

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Round nine, branch five: the reset in his own clock.
 *
 * The gift resets at midnight UTC, which is eight in the morning where he lives. The countdown
 * answered how long and nothing answered when, and the refusal said "come back after midnight UTC",
 * which is a timezone sum handed to him. Both now say the hour in the phone's own zone.
 *
 * Both tests would have failed before this branch: the row had no time of day in it and the refusal
 * carried the words "midnight UTC".
 */
class RoundNineClockTest {

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun theTakenRowSaysTheHourHeWouldSetAnAlarmFor() {
        val s = GameState()
        s.princessLastGiftDay = Engine.princessNextGiftAt(now) / 86_400_000L
        val when0 = Durations.clockAt(Engine.princessNextGiftAt(now), Locale.ENGLISH)
        assertTrue("the clock came back empty", when0.isNotBlank())
        val row = princessRows(s, now, act = { }, navigate = { }, locale = Locale.ENGLISH)
            .first { it.text.startsWith(Texts.s(R.string.princess_taken).substringBefore("%")) }
        assertFalse("the row still talks about UTC: ${row.text}", row.text.contains("UTC"))
        // would have failed before this branch: the row had no time of day at all
        assertTrue("the row does not say when it resets: ${row.text}", row.text.contains(when0))
    }

    @Test
    fun theTakeRowSaysTheHourAsWellAsTheTimeLeft() {
        val s = GameState()
        val when0 = Durations.clockAt(Engine.princessNextGiftAt(now), Locale.ENGLISH)
        val row = princessRows(s, now, act = { }, navigate = { }, locale = Locale.ENGLISH)
            .first { it.action != null && it.text.contains("gift") }
        assertTrue("the row does not say when it resets: ${row.text}", row.text.contains(when0))
        assertFalse("the row still talks about UTC: ${row.text}", row.text.contains("UTC"))
    }

    @Test
    fun theRefusalSaysTheHourRatherThanMidnightUtc() {
        val s = GameState()
        s.princessLastGiftDay = Engine.princessNextGiftAt(now) / 86_400_000L
        val msg = Engine.princessVisit(s, now)
        // would have failed before this branch, which ended "Come back after midnight UTC."
        assertFalse("the refusal still says midnight UTC: ${msg.text()}", msg.text().contains("UTC"))
        assertTrue(
            "the refusal does not say the hour: ${msg.text()}",
            msg.text().contains(Durations.clockAt(Engine.princessNextGiftAt(now), Locale.getDefault()))
        )
    }

    @Test
    fun theClockIsThePhoneTimeZoneAndNotUtc() {
        // a moment at exactly midnight UTC: in a zone that is not UTC the hour must not read 00:00
        val midnight = 1_700_006_400_000L
        val utc = Durations.clockAt(midnight, Locale.ENGLISH)
        val offset = java.time.ZoneId.systemDefault().rules.getOffset(java.time.Instant.ofEpochMilli(midnight)).totalSeconds
        if (offset != 0) {
            assertFalse(
                "the clock is reading UTC rather than the phone's zone: $utc",
                utc.startsWith("12:00") || utc.startsWith("00:00")
            )
        }
    }
}
