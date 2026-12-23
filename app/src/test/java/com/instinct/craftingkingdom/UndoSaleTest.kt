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

/**
 * Round five, V1: taking back the last sale.
 *
 * A stack row sells the whole stack on one tap with no buy-back, so one mis-tap on the city screen
 * cost an hour of production and there was nothing to press afterwards. The engine keeps the sale
 * in memory and the city offers one row that puts the goods back and takes the gold back.
 *
 * Two things this file exists to hold down. The undo must return exactly what was taken, never
 * more, and selling then taking it back must not be repeatable for gain. And the record must not
 * be in the save: an undo that survives closing the app is not an undo, and a save that carries
 * one is a save that can be reloaded to duplicate the goods it puts back.
 */
class UndoSaleTest {

    /** Logs, the first good the Lumberyard makes */
    private val logs = 1

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun store(vararg goods: Pair<Int, Int>): GameState {
        val s = GameState()
        s.gold = 0L
        s.storageCap = 10_000
        for ((id, have) in goods) s.storage[id] = have
        return s
    }

    private fun unit(s: GameState, id: Int): Long = s.salePrice(Data.product(id)!!)

    // ---- the record -------------------------------------------------------------------------

    @Test
    fun aSaleLeavesARecordOfWhatItTookAndWhatItPaid() {
        val s = store(logs to 100)
        val msg = Engine.sell(s, logs, 100)
        val rec = s.lastSale
        assertNotNull("the sale left nothing to take back", rec)
        assertEquals(1, rec!!.lines.size)
        assertEquals(logs, rec.lines[0].first)
        assertEquals(100, rec.lines[0].second)
        assertEquals(unit(s, logs) * 100L, rec.gold)
        assertTrue("the sale itself must not throw its own record away", msg.keepsLastSale)
    }

    @Test
    fun theRecordKeepsTheGoldItPaidRatherThanWorkingItOutAgain() {
        // a price that moves between the sale and the undo must not change what comes back
        val s = store(logs to 10)
        Engine.sell(s, logs, 10)
        val paid = s.lastSale!!.gold
        s.princessFavour = 50
        val worthNow = unit(s, logs) * 10L
        assertTrue("the favour did not move the price, so this would prove nothing", worthNow > paid)
        Engine.undoSale(s)
        assertEquals("the undo took back the price of today, not the gold it paid", 0L, s.gold)
    }

    @Test
    fun sellingEverythingIsOneRecordOverEveryStack() {
        val s = store(logs to 10, 5 to 20, 13 to 5)
        Engine.sellAll(s)
        val rec = s.lastSale
        assertNotNull(rec)
        assertEquals("a sale of three stacks was recorded as one", 3, rec!!.lines.size)
        assertEquals(
            listOf(logs, 5, 13),
            rec.lines.map { it.first }.sorted()
        )
    }

    @Test
    fun sellingEverythingExceptTheEstateIsAlsoOneRecord() {
        val s = store(logs to 10, 5 to 20, 13 to 5)
        val storeBefore = s.storage.toMap()
        val needs = estateNeeds(s)
        val stacks = s.storage.count { it.value > (needs[it.key] ?: 0) }
        val msg = Selling.sellAllButEstate(s)
        val rec = s.lastSale
        assertNotNull("the tap left nothing to take back", rec)
        assertEquals("only the last stack of that tap could be taken back", stacks, rec!!.lines.size)
        assertTrue(msg.keepsLastSale)
        Engine.undoSale(s)
        assertEquals("the tap could not be taken back whole", storeBefore, s.storage)
    }

    // ---- taking it back ---------------------------------------------------------------------

    @Test
    fun theUndoPutsBackExactlyWhatTheSaleTook() {
        val s = store(logs to 100, 5 to 20)
        s.gold = 500L
        val goldBefore = s.gold
        val storeBefore = s.storage.toMap()
        val soldBefore = s.sold.toMap()
        Engine.sell(s, logs, 40)
        assertTrue("the sale did not move the gold", s.gold > goldBefore)
        Engine.undoSale(s)
        assertEquals("the gold did not come back to what it was", goldBefore, s.gold)
        assertEquals("the store did not come back to what it was", storeBefore, s.storage)
        assertEquals("the sold tally did not come back with the goods", soldBefore, s.sold)
        assertNull("the record was left standing after it was used", s.lastSale)
    }

    @Test
    fun takingBackASaleOfEverythingPutsEveryStackBack() {
        val s = store(logs to 10, 5 to 20, 13 to 5)
        val storeBefore = s.storage.toMap()
        Engine.sellAll(s)
        assertEquals("sell everything did not empty the store", 0, s.storageUsed())
        Engine.undoSale(s)
        assertEquals(storeBefore, s.storage)
        assertEquals(0L, s.gold)
    }

    @Test
    fun theUndoReturnsExactlyWhatWasTakenAndNotAPennyMore() {
        val s = store(logs to 100)
        s.gold = 1_000L
        Engine.sell(s, logs, 60)
        val afterSale = s.gold
        val paid = s.lastSale!!.gold
        Engine.undoSale(s)
        assertEquals("the undo paid him instead of taking the sale back", 1_000L, s.gold)
        assertEquals(afterSale - paid, 1_000L)
    }

    @Test
    fun sellingAndTakingItBackCannotBeRepeatedForGain() {
        val s = store(logs to 100)
        s.gold = 7L
        val goldBefore = s.gold
        val storeBefore = s.storage.toMap()
        repeat(50) {
            Engine.sell(s, logs, 25)
            Engine.undoSale(s)
        }
        assertEquals("fifty sell-and-undo rounds made money", goldBefore, s.gold)
        assertEquals("fifty sell-and-undo rounds changed the store", storeBefore, s.storage)
        assertEquals("the sold tally drifted over fifty rounds", 0L, s.sold[logs] ?: 0L)
    }

    @Test
    fun aSaleCanOnlyBeTakenBackOnce() {
        val s = store(logs to 100)
        Engine.sell(s, logs, 100)
        Engine.undoSale(s)
        val goldAfterUndo = s.gold
        val storeAfterUndo = s.storage.toMap()
        val again = Engine.undoSale(s)
        assertEquals(Texts.s(R.string.undo_none), again.text())
        assertEquals(goldAfterUndo, s.gold)
        assertEquals(storeAfterUndo, s.storage)
    }

    @Test
    fun theStoreMayEndUpOverItsRoomRatherThanQuietlyKeepHisGoods() {
        // the slots can refill the space the sale freed before he presses the undo
        val s = GameState()
        s.storageCap = 100
        s.storage[logs] = 100
        Engine.sell(s, logs, 100)
        s.storage[logs] = 100
        Engine.undoSale(s)
        assertEquals("the undo dropped goods it could not fit", 200, s.storage[logs])
        assertTrue(s.storageUsed() > s.storageCap)
    }

    // ---- one action is enough to put it out of reach -----------------------------------------

    @Test
    fun aSaleAndTheUndoAreTheOnlyTwoAnswersThatKeepTheRecord() {
        val s = store(logs to 100)
        s.gold = 10_000L
        assertTrue(Engine.sell(s, logs, 10).keepsLastSale)
        assertTrue(Engine.sellAll(s).keepsLastSale)
        // everything else is an action, and an action puts the sale beyond reach
        assertFalse(Engine.extendStorage(s).keepsLastSale)
        assertFalse(Engine.activateBoost(s, 0, "Salesman", 1_000L).keepsLastSale)
        assertFalse(Engine.buildEstateWithGold(s).keepsLastSale)
    }

    @Test
    fun anyOtherActionPutsTheSaleOutOfReach() {
        // exactly the line act runs for every message: the record survives only when the answer
        // that came back is a sale or the undo itself
        val s = store(logs to 100)
        s.gold = 10_000L
        Engine.sell(s, logs, 100)
        Engine.clearLastSaleUnless(s, Engine.extendStorage(s).keepsLastSale)
        assertNull("a storage extension left the sale standing", s.lastSale)
    }

    @Test
    fun theSaleItselfLeavesTheRecordStandingThroughThatSameLine() {
        val s = store(logs to 100)
        val msg = Engine.sell(s, logs, 100)
        Engine.clearLastSaleUnless(s, msg.keepsLastSale)
        assertNotNull("the sale threw its own record away", s.lastSale)
    }

    // ---- and it is not in the save -----------------------------------------------------------

    @Test
    fun theRecordIsNotWrittenToTheSave() {
        val s = store(logs to 100)
        Engine.sell(s, logs, 100)
        val json = JSONObject(s.toJson().toString())
        assertNotNull("the sale was not recorded at all", s.lastSale)
        assertFalse("the undo was written into the save", json.has("lastSale"))
        assertFalse("the undo was written into the save", json.toString().contains("lastSale"))
    }

    @Test
    fun aSaveThatIsOpenedAgainHasNothingToTakeBack() {
        val s = store(logs to 100)
        Engine.sell(s, logs, 100)
        val back = GameState.fromJson(JSONObject(s.toJson().toString()))
        assertNull("a reloaded save came back with an undo", back.lastSale)
        assertEquals(Texts.s(R.string.undo_none), Engine.undoSale(back).text())
    }

    @Test
    fun theUndoSaysWhatCameBackAndWhatItCost() {
        val s = store(logs to 100)
        s.gold = 500L
        Engine.sell(s, logs, 100)
        val gold = s.lastSale!!.gold
        val msg = Engine.undoSale(s)
        assertEquals(
            Texts.s(
                R.string.undo_done_one,
                100,
                Data.product(logs)!!.display,
                Engine.fmt(gold)
            ),
            msg.text()
        )
        assertFalse("a placeholder reached him", msg.text().contains("%1$"))
    }

    @Test
    fun takingBackEverythingSaysHowManyStacks() {
        val s = store(logs to 10, 5 to 20)
        Engine.sellAll(s)
        val gold = s.lastSale!!.gold
        val msg = Engine.undoSale(s)
        assertEquals(Texts.s(R.string.undo_done_many, 2, Engine.fmt(gold)), msg.text())
    }
}
