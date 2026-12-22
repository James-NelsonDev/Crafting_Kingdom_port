package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Coming back to the game used to mean a burst of separate lines, or silence about a store that had
 * filled. One line now answers all of it, and says nothing when there is nothing to say.
 */
class AwayReportTest {

    private val hour = 60L * 60_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun now(): Long = 1_700_000_000_000L

    @Test
    fun aFirstRunSaysNothing() {
        assertNull(AwayReport.build(GameState(), now(), 0L, 0))
    }

    @Test
    fun aGapOfSecondsSaysNothing() {
        val s = GameState()
        s.storage[1] = 4
        assertNull(AwayReport.build(s, now(), now() - 20_000L, 0))
    }

    @Test
    fun nothingHappenedSoNothingIsSaid() {
        // nothing in the store, nothing automated, and today's gift already taken
        val s = GameState()
        s.princessLastGiftDay = now() / 86_400_000L
        assertNull(AwayReport.build(s, now(), now() - 3 * hour, 0))
    }

    @Test
    fun itSaysHowLongHeWasAwayAndWhatFinished() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(Slot())
        val msg = AwayReport.build(s, now(), now() - 3 * hour, finished = 2)
        assertNotNull("a finished slot went unmentioned", msg)
        val text = msg!!.text()
        assertTrue("no away time: $text", text.contains(Durations.until(3 * hour)))
        assertTrue("no finished count: $text", text.contains("2"))
        assertTrue("it spoke twice", text.lines().size == 1)
    }

    @Test
    fun itSaysWhatIsInTheStoreAndWhatItIsWorth() {
        val s = GameState()
        s.storage[1] = 5
        val worth = Engine.sellAllValue(s)
        val text = AwayReport.build(s, now(), now() - hour, 0)!!.text()
        assertTrue("no count in the store: $text", text.contains("5"))
        assertTrue("no worth: $text", text.contains(Engine.fmt(worth)))
    }

    @Test
    fun itSaysWhichSlotsAreStillAutomated() {
        val s = GameState()
        s.loc("Lumberyard").owned = true
        val slot = Slot(product = 1, start = now(), durSec = 60, autoUntil = now() + hour)
        s.loc("Lumberyard").slots.add(slot)
        val text = AwayReport.build(s, now(), now() - hour, 0)!!.text()
        assertTrue("automation went unmentioned: $text", text.contains(Texts.s(R.string.away_automated, 1)))
    }

    @Test
    fun itSaysWhenThePrincessGiftIsWaiting() {
        val s = GameState()
        val text = AwayReport.build(s, now(), now() - hour, 0)!!.text()
        assertTrue("the waiting gift went unmentioned: $text", text.contains(Texts.s(R.string.away_gift)))
    }

    @Test
    fun theAwayTimeIsMeasuredFromWhenHeLeft() {
        val s = GameState()
        s.storage[1] = 1
        val text = AwayReport.build(s, now(), now() - 90 * 60_000L, 0)!!.text()
        assertTrue("it did not say an hour and a half: $text", text.contains(Durations.until(90 * 60_000L)))
    }

    @Test
    fun theReportAndTheNoteAreOneUtterance() {
        // the app speaks with a flush, so a second message cuts the first off
        val line = AwayReport.together(listOf("Away 3 hours", "Your save could not be read."))
        assertEquals("Away 3 hours. Your save could not be read.", line)
        assertEquals("one part is not padded", "Away 3 hours.", AwayReport.together(listOf("Away 3 hours")))
        assertEquals("", AwayReport.together(listOf("", " ")))
    }

    @Test
    fun aFullStoreIsSaidFirst() {
        val s = GameState()
        s.storageCap = 5
        s.storage[1] = 5
        val text = AwayReport.build(s, now(), now() - hour, 0)!!.text()
        assertTrue("a full store went unmentioned: $text", text.contains(Texts.s(R.string.away_store_full)))
    }

    @Test
    fun whatAutomationFinishedIsCountedToo() {
        // automation restarts its own cycles, and the tick's done list never held those, so the
        // away report said nothing had finished while a whole round had been produced
        val s = GameState()
        s.loc("Lumberyard").owned = true
        s.loc("Lumberyard").slots.add(
            Slot(product = 1, start = now() - 10 * 60_000L, durSec = 60, autoUntil = now(), count = 1)
        )
        val r = Engine.tick(s, now())
        assertTrue("the catch-up did not finish any cycle", (r?.finished ?: 0) > 0)
        val text = AwayReport.build(s, now(), now() - hour, r!!.finished)!!.text()
        assertTrue("finished cycles went unmentioned: $text", text.contains(Texts.s(R.string.away_finished, r.finished)))
    }

    @Test
    fun oneSecondIsNotOneSeconds() {
        assertEquals(Texts.s(R.string.duration_second), Durations.spoken(1))
        assertEquals(Texts.s(R.string.duration_seconds, 2L), Durations.spoken(2))
        assertEquals(Texts.s(R.string.duration_hour), Durations.until(hour))
        assertEquals(Texts.s(R.string.duration_hours, 2L), Durations.until(2 * hour))
    }
}
