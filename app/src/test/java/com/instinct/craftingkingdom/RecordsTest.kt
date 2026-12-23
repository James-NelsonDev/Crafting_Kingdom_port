package com.instinct.craftingkingdom

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Three records: the best hour, the biggest single sale and the most goods held at once. Each is
 * recorded where it happens, kept in the save, and worth one line the moment it is beaten.
 */
class RecordsTest {

    private val now = 1_000_000_000_000L
    private val hour = 3_600_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun yard(): GameState {
        val s = GameState()
        s.gold = 10_000_000
        Engine.openLocation(s, "Lumberyard")
        s.storageCap = 1_000
        return s
    }

    @Test
    fun anHourThatBeatsTheBestIsKeptAndSaidOnce() {
        val s = yard()
        s.bestHourGold = 4_000L
        s.hourStartMs = now - hour - 1L
        s.hourGold = 4_100L
        Engine.tick(s, now)
        assertEquals(4_100L, s.bestHourGold)
        val line = Records.takeBeat(s)
        assertNotNull("the record was not said", line)
        assertEquals("A new record: 4100 gold earned in one hour.", line!!.text())
        assertNull("the same record was said twice", Records.takeBeat(s))
    }

    @Test
    fun anHourThatDoesNotBeatTheBestSaysNothing() {
        val s = yard()
        s.bestHourGold = 5_000L
        s.hourStartMs = now - hour - 1L
        s.hourGold = 4_100L
        Engine.tick(s, now)
        assertEquals(5_000L, s.bestHourGold)
        assertNull(Records.takeBeat(s))
    }

    @Test
    fun theHourCountsGoldAsItArrivesRatherThanWhatThePurseHolds() {
        val s = yard()
        s.storage[1] = 100 // Logs, one gold each
        Engine.sell(s, 1, 100)
        assertEquals(100L, s.hourGold)
        // buying something does not make the hour look poorer
        Engine.buySlot(s, "Lumberyard")
        assertEquals(100L, s.hourGold)
    }

    @Test
    fun theHourStartsWithTheFirstGoldRatherThanWithTheApp() {
        val s = yard()
        Engine.tick(s, now)
        assertEquals(now, s.hourStartMs)
        assertEquals(0L, s.hourGold)
    }

    @Test
    fun aSaleIsTheBiggestSingleSaleAndNotThePurse() {
        val s = yard()
        s.storage[1] = 100
        Engine.sell(s, 1, 100)
        assertEquals(100L, s.bestSaleGold)
        val line = Records.takeBeat(s)!!
        assertEquals("A new record: 100 gold from one sale.", line.text())
    }

    @Test
    fun sellingEverythingIsOneSale() {
        val s = yard()
        s.storage[1] = 10 // 10 gold
        s.storage[14] = 10 // Stone, 10 gold each
        Engine.sellAll(s)
        assertEquals(110L, s.bestSaleGold)
    }

    @Test
    fun aRecordBeatenTwiceInARowIsSaidOnce() {
        val s = yard()
        Records.noteSale(s, 500L)
        Records.noteSale(s, 900L)
        val line = Records.takeBeat(s)
        assertNotNull("the second record was lost", line)
        assertTrue("the line named the older sale: ${line!!.text()}", line.text().contains("900"))
        assertNull("the two beats were said as two lines", Records.takeBeat(s))
        assertEquals(900L, s.bestSaleGold)
    }

    @Test
    fun theMostGoodsHeldIsKeptAtEveryNewMaximum() {
        val s = yard()
        s.storage[1] = 50
        Engine.tick(s, now)
        assertEquals(50, s.mostGoodsHeld)
        assertEquals("A new record: 50 goods in the store at once.", Records.takeBeat(s)!!.text())
    }

    @Test
    fun theMostGoodsHeldIsNotSaidForEverySingleGood() {
        // the store climbs one good at a time: a line on every new maximum would be a line a second
        val s = yard()
        s.storage[1] = 50
        Engine.tick(s, now)
        Records.takeBeat(s)
        s.storage[1] = 52
        Engine.tick(s, now + 1_000L)
        assertEquals(52, s.mostGoodsHeld)
        assertNull("a two-good change was announced as a record", Records.takeBeat(s))
        s.storage[1] = 60
        Engine.tick(s, now + 2_000L)
        assertNotNull("a tenth more was not announced", Records.takeBeat(s))
    }

    @Test
    fun theRecordsAreInTheSave() {
        val s = yard()
        s.bestHourGold = 12_345L
        s.bestSaleGold = 678L
        s.mostGoodsHeld = 42
        val back = GameState.fromJson(s.toJson())
        assertEquals(12_345L, back.bestHourGold)
        assertEquals(678L, back.bestSaleGold)
        assertEquals(42, back.mostGoodsHeld)
    }

    @Test
    fun aLineForARecordIsNeverWrittenToTheSave() {
        val s = yard()
        Records.noteSale(s, 500L)
        assertNotNull(s.recordBeat)
        val json = s.toJson().toString()
        assertFalse("the pending line was written into the save", json.contains("recordBeat"))
    }

    @Test
    fun aSaveFromTheBuildBeforeOpensWithTheRecordsAtZeroAndBothRulesOff() {
        val dir = Files.createTempDirectory("records").toFile()
        try {
            // exactly what 0.9.26 wrote: shape 4, and nothing of round six in it
            val old = JSONObject()
                .put("version", 4)
                .put("gold", 4_321L)
                .put("storageCap", 300)
                .put("estateLevelsBuilt", 2)
                .put("freeSlots", 1)
            val main = File(dir, "game.json")
            val backup = File(dir, "game.json.bak")
            main.writeText(old.toString())

            val loaded = Engine.loadFrom(main, backup) { }
            assertNull("a 0.9.26 save needs no word", loaded.note)
            assertNull("a 0.9.26 save is not a newer save", loaded.newerVersion)
            val s = loaded.state
            assertEquals(4_321L, s.gold)
            assertEquals(0L, s.bestHourGold)
            assertEquals(0L, s.bestSaleGold)
            assertEquals(0, s.mostGoodsHeld)
            assertFalse(s.keepStoreClear)
            assertFalse(s.autoRestart)

            // and it is written back in the new shape, so an older build refuses it instead of
            // quietly dropping the records it does not know about
            assertEquals(5, GameState.SAVE_VERSION)
            Engine.saveTo(main, File(dir, "game.json.tmp"), backup, s)
            assertEquals(5, JSONObject(main.readText()).getInt("version"))
        } finally {
            dir.deleteRecursively()
        }
    }
}
