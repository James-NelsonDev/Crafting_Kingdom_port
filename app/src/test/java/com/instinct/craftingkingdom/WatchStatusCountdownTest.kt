package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Round eight, the permanent line: its countdown moved every sixty seconds, and the watcher
 * re-posts the line whenever its words change, so the notification was rewritten every minute of
 * every automation and TalkBack read a line that never settled.
 *
 * The answer is the number he acts on rather than the exact second: five minutes, rounded up, so
 * the words change twice in a ten minute automation instead of ten times, and the promise is never
 * sooner than the truth.
 */
class WatchStatusCountdownTest {

    private val now = 1_700_000_000_000L
    private val minute = 60_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
    }

    private fun line(leftMs: Long, used: Int = 10, cap: Int = 100): String =
        WatchStatus.line(WatchStatus.Snapshot(used, cap, 1, now + leftMs), now)

    @Test
    fun theCountdownIsRoundedUpToFiveMinutes() {
        val nine = line(9 * minute)
        assertTrue("nine minutes is not said as ten: $nine", nine.contains("10 minutes"))
        assertEquals("eight and a half minutes says something else", nine, line(8 * minute + 30_000L))
        assertEquals("eight minutes and a second says something else", nine, line(8 * minute + 1_000L))
    }

    @Test
    fun theWordsChangeAtTheFiveMinuteMarkAndNotBefore() {
        val ten = line(10 * minute)
        assertTrue("ten minutes is not said as ten: $ten", ten.contains("10 minutes"))
        val five = line(5 * minute)
        assertNotEquals("the line never changes", ten, five)
        assertTrue("five minutes is not said as five: $five", five.contains("5 minutes"))
        // and it stays there to the end: the last seconds are still five minutes, never zero
        assertEquals("the last half minute says something else", five, line(30_000L))
        assertEquals("the last second says something else", five, line(1_000L))
    }

    @Test
    fun aWholeAutomationChangesTheLineTwice() {
        // a ten minute automation, read every ten seconds the way the watcher reads it
        val seen = linkedSetOf<String>()
        var left = 10 * minute
        while (left > 0) {
            seen.add(line(left))
            left -= 10_000L
        }
        assertEquals("the shade is rewritten ${seen.size} times in ten minutes: $seen", 2, seen.size)
    }

    @Test
    fun theStoreHalfOfTheLineIsUntouched() {
        assertTrue(line(9 * minute, used = 0).startsWith("The store is empty."))
        assertTrue(line(9 * minute, used = 40).contains("40 of 100"))
        assertTrue(line(9 * minute, used = 100).contains("full at 100"))
        assertEquals(
            "no automation is still said the same way",
            "The store holds 40 of 100. No automation is running.",
            WatchStatus.line(WatchStatus.Snapshot(40, 100, 0, 0L), now)
        )
    }

    @Test
    fun theServiceStillOnlyRepostsWhenTheWordsChange() {
        // the rounding is in the line, and the service's own rule is what turns it into one post
        val service = java.io.File("src/main/java/com/instinct/craftingkingdom/WatchService.kt").readText()
        assertTrue(
            "the service no longer compares the line with the last one it posted",
            service.contains("if (text == lastPersistent) return")
        )
    }
}
