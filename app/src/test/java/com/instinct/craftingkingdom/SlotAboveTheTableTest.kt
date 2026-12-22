package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every site's price table ended at 36 slots, and a table that ends is a wall: 288 slots in the
 * whole game and nothing left to spend gold on past it. Slot 37 now costs slot 36 times 1.5, and so
 * on up, so the slot ladder runs to where the gold ladder is: Lumberyard slot 37 is 6,330,000, slot
 * 45 is 162 million, slot 60 is 71 billion.
 *
 * The first 36 prices do not move, and automation follows the same rule because it is priced from
 * the same tables.
 */
class SlotAboveTheTableTest {

    private val tableEnd = Tuning.SLOT_TABLE_END

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun ownedWithSlots(site: String, slots: Int): GameState {
        val s = GameState()
        s.gold = 1_000_000_000_000_000_000L
        val st = s.loc(site)
        st.owned = true
        repeat(slots) { st.slots.add(Slot()) }
        return s
    }

    @Test
    fun theTablesStillEndAtThirtySix() {
        for (table in Data.priceTables.values) {
            assertEquals("${table.location} slots moved", tableEnd, table.buildingPrices.size)
            assertEquals("${table.location} automations moved", tableEnd, table.automationPrices.size)
        }
    }

    @Test
    fun theFirstThirtySixPricesDoNotMove() {
        val s = GameState()
        for (table in Data.priceTables.values) {
            for (index in 0 until tableEnd) {
                assertEquals(
                    "${table.location} slot ${index + 1} moved",
                    table.buildingPrices[index],
                    s.slotPrice(table.location, index)
                )
            }
        }
    }

    @Test
    fun slotThirtySevenCostsOneAndAHalfTimesSlotThirtySixAtEverySite() {
        val s = GameState()
        for (table in Data.priceTables.values) {
            val last = s.slotPrice(table.location, tableEnd - 1)
            assertEquals(
                "${table.location} slot 37 is not 1.5 times slot 36",
                last * 3 / 2,
                s.slotPrice(table.location, tableEnd)
            )
        }
    }

    @Test
    fun automationFollowsTheSameRule() {
        val s = GameState()
        for (table in Data.priceTables.values) {
            val last = s.automationPrice(table.location, tableEnd - 1)
            assertEquals(
                "${table.location} automation 37 is not 1.5 times automation 36",
                last * 3 / 2,
                s.automationPrice(table.location, tableEnd)
            )
        }
    }

    @Test
    fun theLumberyardsPricesAreTheOnesTheBriefNames() {
        val s = GameState()
        assertEquals("slot 36", 4_220_000L, s.slotPrice("Lumberyard", 35))
        assertEquals("slot 37", 6_330_000L, s.slotPrice("Lumberyard", 36))
        // the brief rounds these for the page; these are the exact prices the rule gives
        assertWithin("slot 40", 21_400_000L, s.slotPrice("Lumberyard", 39))
        assertWithin("slot 45", 162_000_000L, s.slotPrice("Lumberyard", 44))
        assertWithin("slot 50", 1_230_000_000L, s.slotPrice("Lumberyard", 49))
        assertWithin("slot 60", 71_000_000_000L, s.slotPrice("Lumberyard", 59))
    }

    private fun assertWithin(what: String, expected: Long, actual: Long) {
        val off = Math.abs(actual - expected).toDouble() / expected
        assertTrue("$what is $actual, not about $expected", off < 0.01)
    }

    @Test
    fun theSlotLadderKeepsRisingPastTheTable() {
        val s = GameState()
        for (table in Data.priceTables.values) {
            var previous = s.slotPrice(table.location, tableEnd - 1)
            for (index in tableEnd until tableEnd + 24) {
                val price = s.slotPrice(table.location, index)
                assertTrue("${table.location} slot ${index + 1} did not rise", price > previous)
                previous = price
            }
        }
    }

    @Test
    fun theSlotPriceStopsAtItsCapInsteadOfWrapping() {
        val s = GameState()
        for (table in Data.priceTables.values) {
            val price = s.slotPrice(table.location, 500)
            assertTrue("${table.location} wrapped to $price", price > 0)
            assertEquals("${table.location} is not at its cap", Tuning.MAX_SLOT_PRICE, price)
        }
    }

    @Test
    fun aSaveWithThirtySixSlotsCanBuyTheThirtySeventh() {
        val s = ownedWithSlots("Lumberyard", tableEnd)
        val price = s.slotPrice("Lumberyard", tableEnd)
        val goldBefore = s.gold
        val msg = Engine.buySlot(s, "Lumberyard")
        assertTrue("the purchase was refused: ${msg.text()}", msg.sound != "error")
        assertEquals("the slot was not added", tableEnd + 1, s.loc("Lumberyard").slots.size)
        assertEquals("the wrong price was paid", goldBefore - price, s.gold)
        assertEquals("the next price is wrong", price * 3 / 2, s.slotPrice("Lumberyard", tableEnd + 1))
    }

    @Test
    fun aSlotAboveTheTableCanBeAutomated() {
        val s = ownedWithSlots("Lumberyard", tableEnd + 1)
        val slot = s.loc("Lumberyard").slots.last()
        slot.product = Data.products.first { it.location == "Lumberyard" }.id
        val price = s.automationPrice("Lumberyard", tableEnd)
        val goldBefore = s.gold
        val msg = Engine.automate(s, "Lumberyard", tableEnd, 1_000_000_000_000L)
        assertTrue("automation was refused: ${msg.text()}", msg.sound != "error")
        assertTrue("automation was not bought", slot.automationOwned)
        assertEquals("the wrong price was paid", goldBefore - price, s.gold)
    }
}
