package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A store at its cap stops every slot in the game at once, and the only sign of it was one spoken
 * line in a bundled notice that can arrive twenty seconds late, at a moment when he may be reading
 * a quest chain.
 *
 * The cue fires on the change rather than on every tick, taps twice so it cannot be mistaken for
 * the edge of a list, repeats four times while the store stays full, and says nothing in the
 * background, in the first seconds after opening, or on top of a line that has just been said.
 * Whether the store was already full survives a reopen, so opening the app while full does not
 * replay the first warning.
 */
class FullStoreTest {

    private val openedAt = 1_000_000_000_000L
    private val full = 100

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** an alarm for a store that was not full when the app opened */
    private fun alarm(): FullStore.Alarm = FullStore.Alarm().also { it.restore(false, openedAt) }

    private fun FullStore.Alarm.look(used: Int, now: Long, said: Long = 0L, foreground: Boolean = true) =
        tick(used, full, now, openedAt, said, foreground)

    @Test
    fun theCueIsTheOneTheBriefNames() {
        assertEquals("bounds_reached", FullStore.CUE)
        assertEquals("the second tap is not a beat behind the first", 220L, FullStore.SECOND_CUE_MS)
        assertEquals(4, FullStore.REPEATS_SEC.size)
    }

    @Test
    fun itFiresOnTheChangeAndNotOnEveryTick() {
        val a = alarm()
        assertEquals("it fired with room to spare", emptyList<Long>(), a.look(99, openedAt + 4_000))
        assertEquals(
            "it did not fire when the store filled",
            listOf(0L, FullStore.SECOND_CUE_MS),
            a.look(full, openedAt + 5_000)
        )
        for (second in 1..30) {
            assertEquals(
                "it fired again on an ordinary tick",
                emptyList<Long>(),
                a.look(full, openedAt + 5_000 + second * 1_000L)
            )
        }
    }

    @Test
    fun aJumpPastNinetyFivePercentStillFires() {
        // nothing says the store fills one unit at a time: a cycle can take it from ten to the cap
        val a = alarm()
        assertEquals(emptyList<Long>(), a.look(10, openedAt + 4_000))
        assertEquals(listOf(0L, FullStore.SECOND_CUE_MS), a.look(full, openedAt + 5_000))
    }

    @Test
    fun theFourRepeatsLandAtTheirOffsets() {
        val a = alarm()
        val filledAt = openedAt + 4_000
        val fires = mutableListOf<Long>()
        var now = openedAt
        while (now <= openedAt + 900_000) {
            // the store fills at filledAt and stays full: before that there is room
            if (a.look(if (now < filledAt) 0 else full, now).isNotEmpty()) fires.add(now - filledAt)
            now += 1_000
        }
        assertEquals(
            "the repeats are not at 0, 150, 300, 450 and 600 seconds",
            listOf(0L, 150_000L, 300_000L, 450_000L, 600_000L),
            fires
        )
    }

    @Test
    fun itStopsAfterTheLastRepeatUntilTheStoreEmpties() {
        val a = alarm()
        a.look(full, openedAt + 4_000)
        var quiet = 0
        for (second in 1..1_200) {
            if (a.look(full, openedAt + 4_000 + second * 1_000L).isEmpty()) quiet++
        }
        // five cues in twenty minutes: the first warning and four reminders, then silence
        assertEquals("the cue did not stop", 1_200 - 4, quiet)
    }

    @Test
    fun itEmptiesAndFillsAgain() {
        val a = alarm()
        a.look(full, openedAt + 4_000)
        a.look(20, openedAt + 8_000)
        assertFalse("the store is still called full", a.wasFull())
        assertEquals(
            "filling again after it emptied is not a new warning",
            listOf(0L, FullStore.SECOND_CUE_MS),
            a.look(full, openedAt + 12_000)
        )
    }

    @Test
    fun aReopenWhileFullDoesNotReplayTheFirstWarning() {
        // the store fills, he hears the warning, and the app is closed
        val first = alarm()
        assertTrue(first.look(full, openedAt + 4_000).isNotEmpty())
        assertTrue("the full flag was not kept", first.wasFull())
        // it is opened again two minutes later with the store still full
        val reopenedAt = openedAt + 130_000
        val second = FullStore.Alarm().also { it.restore(first.wasFull(), reopenedAt) }
        var cues = 0
        for (second2 in 0..1_000) {
            if (second.look(full, reopenedAt + second2 * 1_000L).isNotEmpty()) cues++
        }
        // the four reminders still come, but the first warning is not played again
        assertEquals("opening the app replayed the first warning", 4, cues)
        assertTrue("the store was forgotten as full", second.wasFull())
    }

    @Test
    fun aStoreThatWasEmptyWhenHeLeftWarnsWhenHeComesBack() {
        val alarm = FullStore.Alarm().also { it.restore(false, openedAt) }
        // the store filled while the app was away, so the first look in front is the change
        assertEquals(listOf(0L, FullStore.SECOND_CUE_MS), alarm.look(full, openedAt + 60_000))
    }

    @Test
    fun nothingPlaysInTheBackground() {
        val a = alarm()
        for (second in 4..600) {
            assertEquals(
                "it played with the app in the background",
                emptyList<Long>(),
                a.look(full, openedAt + second * 1_000L, foreground = false)
            )
        }
        assertFalse("the background tick used up the warning", a.wasFull())
        assertTrue("coming back to a full store said nothing", a.look(full, openedAt + 601_000).isNotEmpty())
    }

    @Test
    fun nothingPlaysInTheFirstThreeSeconds() {
        val a = alarm()
        for (ms in listOf(0L, 500L, 1_000L, 2_000L, 2_999L)) {
            assertEquals(
                "it played $ms ms after opening",
                emptyList<Long>(),
                a.look(full, openedAt + ms)
            )
        }
        assertTrue("it never played once the opening was over", a.look(full, openedAt + 3_000).isNotEmpty())
    }

    @Test
    fun itDoesNotLandOnTopOfALineThatHasJustBeenSaid() {
        val a = alarm()
        assertEquals(
            "it talked over a line that had just gone out",
            emptyList<Long>(),
            a.look(full, openedAt + 5_000, said = openedAt + 4_000)
        )
        assertFalse("the held warning was thrown away", a.wasFull())
        assertTrue(
            "the warning never came once the line was over",
            a.look(full, openedAt + 6_000, said = openedAt + 4_000).isNotEmpty()
        )
    }

    @Test
    fun theFlagIsWhatSurvivesASaveAndLoad() {
        val a = alarm()
        assertFalse(a.wasFull())
        a.look(full, openedAt + 4_000)
        assertTrue(a.wasFull())
        // a fresh alarm restored from the saved flag behaves like a reopened app
        val restored = FullStore.Alarm().also { it.restore(a.wasFull(), openedAt + 500_000) }
        assertTrue(restored.wasFull())
    }

    @Test
    fun theScreenWiresItIn() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the clock does not look at the store", src.contains("fullAlarm.tick("))
        assertTrue("the cue is not played", src.contains("sound.play(FullStore.CUE)"))
        assertTrue("the flag is not kept on the phone", src.contains("FullStoreMemory.remember("))
        assertTrue("the flag is not read on opening", src.contains("FullStoreMemory.wasFull("))
        assertTrue("it is not held to the foreground", src.contains("foreground = AppLifecycle.inForeground"))
    }
}
