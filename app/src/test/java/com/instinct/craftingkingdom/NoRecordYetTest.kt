package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A record of nothing says so.
 *
 * Round six shipped three records and the statistics screen listed them straight away, so a round
 * a minute old heard a best hour of 0, a biggest sale of 0 and the most goods held of 0: three
 * achievements of nothing, on the screen he opens to see how far he has come.
 */
class NoRecordYetTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun aFreshRoundSaysThereIsNoRecordYet() {
        val texts = statisticsRows(GameState(), 0L, 0L, { }).map { it.text }
        assertTrue("the best hour claims a record", texts.contains(Texts.s(R.string.stats_best_hour_none)))
        assertTrue("the biggest sale claims a record", texts.contains(Texts.s(R.string.stats_best_sale_none)))
        assertTrue("the most held claims a record", texts.contains(Texts.s(R.string.stats_most_held_none)))
        for (line in texts) {
            assertFalse("a record of nothing still carries a number: $line", line.contains(": 0."))
        }
    }

    @Test
    fun aSaveThatHasNeverKeptARecordReadsTheSameWay() {
        // exactly what a 0.9.27 save with no record in it looks like: three zeros
        val s = GameState()
        assertEquals(0L, s.bestHourGold)
        assertEquals(0L, s.bestSaleGold)
        assertEquals(0, s.mostGoodsHeld)
        val texts = statisticsRows(s, 0L, 0L, { }).map { it.text }
        assertTrue(texts.contains(Texts.s(R.string.stats_best_hour_none)))
        assertTrue(texts.contains(Texts.s(R.string.stats_best_sale_none)))
        assertTrue(texts.contains(Texts.s(R.string.stats_most_held_none)))
    }

    @Test
    fun aRecordThatHasBeenSetCarriesItsNumber() {
        val s = GameState()
        s.bestHourGold = 2_000L
        s.bestSaleGold = 1_500L
        s.mostGoodsHeld = 40
        val texts = statisticsRows(s, 0L, 0L, { }).map { it.text }
        assertTrue(texts.contains(Texts.s(R.string.stats_best_hour, Engine.fmt(2_000L))))
        assertTrue(texts.contains(Texts.s(R.string.stats_best_sale, Engine.fmt(1_500L))))
        assertTrue(texts.contains(Texts.s(R.string.stats_most_held, "40")))
        assertFalse(texts.contains(Texts.s(R.string.stats_best_hour_none)))
    }

    @Test
    fun anEmptyHourIsNotAnnouncedAsARecord() {
        val s = GameState()
        s.storageCap = 1_000
        // an hour passes with nothing sold: the window rolls and there is no record in it
        Records.rollHour(s, now)
        Records.rollHour(s, now + 3_600_001L)
        assertEquals(0L, s.bestHourGold)
        assertNull("an hour of nothing was announced as a record", Records.takeBeat(s))
    }

    @Test
    fun anEmptyStoreIsNotAnnouncedAsARecord() {
        val s = GameState()
        s.storageCap = 1_000
        Records.noteHeld(s)
        assertEquals(0, s.mostGoodsHeld)
        assertNull("an empty store was announced as a record", Records.takeBeat(s))
    }

    @Test
    fun aSaleOfNothingIsNotAnnouncedAsARecord() {
        val s = GameState()
        Records.noteSale(s, 0L)
        assertEquals(0L, s.bestSaleGold)
        assertNull("a sale of nothing was announced as a record", Records.takeBeat(s))
    }

    @Test
    fun theFirstRealRecordIsStillSaid() {
        val s = GameState()
        Records.noteSale(s, 500L)
        val line = Records.takeBeat(s)
        assertNotNull("the first real record went unsaid", line)
        assertTrue(line!!.text(), line.text().contains("500"))
    }
}
