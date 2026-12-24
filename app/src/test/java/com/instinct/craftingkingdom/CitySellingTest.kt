package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The two selling rows in the city, together. Sell everything says what it is worth before he
 * commits, and Sell an amount lets him take part of it. The quote has to stay true while he does
 * both, or the number on the row becomes a lie.
 */
class CitySellingTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun stocked(): GameState {
        val s = GameState()
        s.gold = 0
        s.storageCap = 10_000
        s.storage[1] = 50   // Logs
        s.storage[5] = 20   // Grain
        return s
    }

    private fun rows(s: GameState): List<Item> =
        cityRows(s, act = { }, navigate = { }, setAmount = { })

    /** "Sell everything for 12,400 gold" without the number */
    private val totalRowStart: String get() = Texts.s(R.string.sell_everything).substringBefore("%")

    @Test
    fun bothRowsAreThereAndTheTotalRowComesFirst() {
        val s = stocked()
        val texts = rows(s).map { it.text }
        val totalAt = texts.indexOfFirst { it.startsWith(totalRowStart) }
        val amountAt = texts.indexOf(Texts.s(R.string.sell_an_amount))
        assertTrue("the sell everything row is missing", totalAt >= 0)
        assertTrue("the sell an amount row is missing", amountAt >= 0)
        assertEquals("the two rows are not next to each other", totalAt + 1, amountAt)
    }

    @Test
    fun theTotalRowShowsTheMoneyItWouldPay() {
        val s = stocked()
        val row = rows(s).first { it.text.startsWith(totalRowStart) }
        // round eight: this store holds goods the estate is waiting for, so the row says so in the
        // same words the per-good rows use. It still names the money, which is what this test is for
        assertEquals(
            Texts.s(
                R.string.sell_everything_estate,
                Engine.fmt(Engine.sellAllValue(s)),
                estateNeedsPhrase(estateNeeds(s))
            ),
            row.text
        )
        assertTrue("the row does not name a number", row.text.contains(Engine.fmt(Engine.sellAllValue(s))))
    }

    @Test
    fun sellingAnAmountLeavesTheQuoteTruthful() {
        val s = stocked()
        val quoteBefore = Engine.sellAllValue(s)
        val goldBefore = s.gold
        Selling.byAmount(s, 1, "20")
        val took = s.gold - goldBefore
        assertTrue("the partial sale paid nothing", took > 0)
        assertEquals("the quote did not drop by what he just sold", quoteBefore - took, Engine.sellAllValue(s))
    }

    @Test
    fun sellingAnAmountThenEverythingPaysTheQuoteThatWasShowing() {
        val s = stocked()
        Selling.byAmount(s, 1, "20")
        val quote = Engine.sellAllValue(s)
        val goldBefore = s.gold
        Engine.sellAll(s)
        assertEquals("the city promised a total it did not pay", quote, s.gold - goldBefore)
    }

    @Test
    fun emptyingTheStoreByAmountLeavesNothingToQuote() {
        val s = stocked()
        Selling.byAmount(s, 1, "50")
        Selling.byAmount(s, 5, "20")
        assertEquals(0L, Engine.sellAllValue(s))
        val texts = rows(s).map { it.text }
        assertTrue("the selling rows are still there with an empty store", !texts.contains(Texts.s(R.string.sell_an_amount)))
        assertTrue("it does not say the store is empty", texts.contains(Texts.s(R.string.storage_empty)))
    }

    @Test
    fun aRefusedAmountLeavesTheQuoteAlone() {
        val s = stocked()
        val quote = Engine.sellAllValue(s)
        Selling.byAmount(s, 1, "2.5")
        assertEquals("a refused sale moved the total", quote, Engine.sellAllValue(s))
    }

    @Test
    fun sellingAllByAmountPaysExactlyWhatTheRowPromised() {
        // the two halves have to agree: emptying the store by hand must pay the same total the
        // sell everything row was showing
        val s = stocked()
        val quote = Engine.sellAllValue(s)
        val goldBefore = s.gold
        Selling.byAmount(s, 1, "50")
        Selling.byAmount(s, 5, "20")
        assertEquals("selling all by amount paid a different total than the row promised", quote, s.gold - goldBefore)
    }
}
