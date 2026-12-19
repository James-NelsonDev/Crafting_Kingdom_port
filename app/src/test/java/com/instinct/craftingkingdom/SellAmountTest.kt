package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Selling an amount he types himself. Nothing is sold unless the whole thing reads as a whole
 * number of at least one that he actually has, and a refusal always says why.
 */
class SellAmountTest {

    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun stocked(have: Int = 12): GameState {
        val s = GameState()
        s.storage[1] = have // Logs
        return s
    }

    @Test
    fun sellsExactlyWhatHeTyped() {
        val s = stocked()
        val price = s.salePrice(Data.product(1)!!)
        val before = s.gold
        val m = Selling.byAmount(s, 1, "5")
        assertEquals(7, s.storage[1])
        assertEquals(before + price * 5, s.gold)
        assertTrue("the sale was not announced: ${m.text()}", m.text().contains("5"))
        assertTrue("the gold was not announced: ${m.text()}", m.text().contains(Engine.fmt(price * 5)))
    }

    @Test
    fun spacesAroundTheNumberAreForgiven() {
        val s = stocked()
        Selling.byAmount(s, 1, "  5 ")
        assertEquals(7, s.storage[1])
    }

    @Test
    fun sellingAllByAmountEmptiesIt() {
        val s = stocked()
        Selling.byAmount(s, 1, "12")
        assertEquals(0, s.storage[1])
    }

    @Test
    fun aBlankFieldSellsNothing() {
        val s = stocked()
        val before = s.gold
        val m = Selling.byAmount(s, 1, "   ")
        assertEquals(12, s.storage[1])
        assertEquals(before, s.gold)
        assertEquals(Texts.s(R.string.sell_amount_blank), m.text())
    }

    @Test
    fun aDecimalPointIsRefusedAndSaysSo() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "2.5")
        assertEquals(12, s.storage[1])
        assertEquals(Texts.s(R.string.sell_amount_decimal), m.text())
    }

    @Test
    fun aCommaIsRefusedAndSaysSo() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "1,2")
        assertEquals(12, s.storage[1])
        assertEquals(Texts.s(R.string.sell_amount_comma), m.text())
    }

    @Test
    fun lettersAreRefusedAndSaidSo() {
        val s = stocked()
        for (bad in listOf("five", "5a", "1e3", "5 5")) {
            val m = Selling.byAmount(s, 1, bad)
            assertEquals("'$bad' was not refused as letters", Texts.s(R.string.sell_amount_letters), m.text())
        }
        assertEquals(12, s.storage[1])
    }

    @Test
    fun aNegativeNumberIsRefusedAndSaysSo() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "-5")
        assertEquals(12, s.storage[1])
        assertEquals(Texts.s(R.string.sell_amount_negative), m.text())
    }

    @Test
    fun zeroIsRefusedAndSaysSo() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "0")
        assertEquals(12, s.storage[1])
        assertEquals(Texts.s(R.string.sell_amount_zero), m.text())
    }

    @Test
    fun moreThanHeHasIsRefusedAndSaysHowManyHeHas() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "13")
        assertEquals(12, s.storage[1])
        assertTrue("it did not say how many he has: ${m.text()}", m.text().contains("12"))
    }

    @Test
    fun aHugeNumberIsRefusedRatherThanCrashing() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "99999999999999999999")
        assertEquals(12, s.storage[1])
        assertTrue("it did not say how many he has: ${m.text()}", m.text().contains("12"))
    }

    @Test
    fun nothingInStoreIsRefusedInPlainWords() {
        val s = stocked(0)
        val m = Selling.byAmount(s, 1, "1")
        assertEquals(Texts.s(R.string.nothing_to_sell, Data.product(1)!!.display), m.text())
    }

    @Test
    fun aRefusedSaleIsNotAnnouncedAsASale() {
        val s = stocked()
        val m = Selling.byAmount(s, 1, "2.5")
        assertEquals("error", m.sound)
    }
}
