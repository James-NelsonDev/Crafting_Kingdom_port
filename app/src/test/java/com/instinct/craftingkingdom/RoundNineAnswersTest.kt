package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round nine, branch four: the row that answers instead of eight visits.
 *
 * `R1-A6`: the map said how many slots were producing and nothing about when, so "is anything about
 * to land" cost a visit to every site. `R5-D4`: when the store is nearly full, the order to sell in
 * is a multiplication he does in his head.
 *
 * Both are new rows, so both tests are new-code tests: there was no row to fail. What they pin is
 * the part that could quietly go wrong later, which is the numbers on them: the soonest product
 * rather than any product, the count of producing slots, and a row that stays away when it has
 * nothing to say.
 */
class RoundNineAnswersTest {

    private val now = 1_700_000_000_000L
    private val yard = "Lumberyard"

    @Before
    fun setUp() {
        ScreensStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun site(slots: Int): GameState {
        val s = GameState()
        s.gold = 1_000_000L
        s.storageCap = 10_000
        Engine.openLocation(s, yard)
        val st = s.loc(yard)
        while (st.slots.size < slots) st.slots.add(Slot())
        return s
    }

    private fun produce(s: GameState, index: Int, product: String, secondsLeft: Long) {
        val slot = s.loc(yard).slots[index]
        slot.product = Data.productNamed(product)!!.id
        // started now, so the seconds left are exactly the duration
        slot.start = now
        slot.durSec = secondsLeft.toInt()
        // producing is derived from product and start, so setting those two is what starts it
    }

    /** the part of the map row that is not a placeholder, so a row can be found without guessing */
    private val mapRowMark: String
        get() = Texts.s(R.string.map_producing_row, "S", "P", "T").substringAfter("S").substringBefore("P")

    private fun mapTexts(s: GameState): List<String> =
        mapRows(s, now, act = { }, navigate = { }).map { it.text }

    // ---- R1-A6: one row that answers --------------------------------------------------------

    @Test
    fun theMapSaysHowManyAreProducingAndWhenTheNextLands() {
        val s = site(3)
        produce(s, 0, "Logs", 40)
        produce(s, 1, "Timber", 300)
        val expected = Texts.s(R.string.map_producing_row, Counts.slots(2), "Logs", Durations.spoken(40))
        val texts = mapTexts(s)
        assertTrue("the row is not on the map: $texts", texts.contains(expected))
    }

    @Test
    fun theRowNamesTheProductThatLandsFirstNotJustAny() {
        val s = site(3)
        produce(s, 0, "Timber", 600)
        produce(s, 1, "Logs", 30)
        val texts = mapTexts(s)
        val row = texts.first { it.contains(mapRowMark) }
        assertTrue("the row does not name the soonest product: $row", row.contains("Logs"))
        assertFalse("the row names the later product: $row", row.contains("Timber"))
    }

    @Test
    fun aStoppedFactoryHasNoProductionRow() {
        val s = site(2)
        val texts = mapTexts(s)
        assertFalse(
            "a row claims something is producing when nothing is: $texts",
            texts.any { it.contains(mapRowMark) }
        )
    }

    @Test
    fun theRowSitsLastSoNoSiteRowMoves() {
        // the placement is the point: he walks the map by position, so a row above the sites would
        // move all eight of them down by one whenever something is producing
        val s = site(2)
        produce(s, 0, "Logs", 40)
        val texts = mapTexts(s)
        val row = texts.indexOfFirst { it.contains(mapRowMark) }
        val lastSite = texts.indexOfLast { it.startsWith(Data.siteName(mapOrder().last())) }
        assertTrue("the row is not on the map: $texts", row >= 0)
        assertTrue("the row is not after the last site: $texts", lastSite in 0 until row)
        assertEquals("the row is not the last row on the map", texts.size - 1, row)
    }

    // ---- R5-D4: which good to sell first ----------------------------------------------------

    @Test
    fun aNearlyFullStoreNamesTheGoodToSellFirst() {
        val s = site(1)
        s.storageCap = 100
        s.storage[Data.productNamed("Logs")!!.id] = 85
        s.storage[Data.productNamed("Timber")!!.id] = 10
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        val row = texts.firstOrNull { it.startsWith(Texts.s(R.string.city_sell_first).substringBefore("%")) }
        assertNotNull("no row says which good to sell first: $texts", row)
        assertTrue("the row does not name the biggest stack: $row", row!!.contains("Logs"))
        assertFalse("the row names the smaller stack: $row", row.contains("Timber"))
    }

    @Test
    fun theRowSitsAfterEverySellingActionSoNothingHeTapsHasMoved() {
        val s = site(1)
        s.storageCap = 100
        s.storage[Data.productNamed("Logs")!!.id] = 85
        val rows = cityRows(s, act = { }, navigate = { }, setAmount = { })
        val first = rows.indexOfFirst { it.text.startsWith(Texts.s(R.string.city_sell_first).substringBefore("%")) }
        val sellEverything = rows.indexOfFirst { it.action != null && it.text.startsWith(Texts.s(R.string.sell_everything).substringBefore("%")) }
        val sellAmount = rows.indexOfFirst { it.text == Texts.s(R.string.sell_an_amount) }
        assertTrue("the row is not on the city screen", first > 0)
        assertTrue("the row moved sell everything", first > sellEverything)
        assertTrue("the row moved sell an amount", first > sellAmount)
    }

    @Test
    fun aStoreWithRoomSaysNothingAboutSellingFirst() {
        val s = site(1)
        s.storageCap = 1_000
        s.storage[Data.productNamed("Logs")!!.id] = 70
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        assertFalse(
            "a store with room still tells him what to sell first: $texts",
            texts.any { it.startsWith(Texts.s(R.string.city_sell_first).substringBefore("%")) }
        )
    }

    @Test
    fun theValueOnTheRowIsTheGoodsOwnPriceTimesItsCount() {
        val s = site(1)
        s.storageCap = 100
        val logs = Data.productNamed("Logs")!!
        s.storage[logs.id] = 85
        val rows = cityRows(s, act = { }, navigate = { }, setAmount = { })
        val row = rows.first { it.text.startsWith(Texts.s(R.string.city_sell_first).substringBefore("%")) }
        assertEquals(
            "the row quotes a price the sale would not pay",
            Texts.s(R.string.city_sell_first, logs.display, 85, Engine.fmt(s.salePrice(logs) * 85L)),
            row.text
        )
    }

    @Test
    fun bothRowsExistInBothLanguages() {
        val en = ScreensStrings.english()
        val idn = ScreensStrings.indonesian()
        for (key in listOf("map_producing_row", "city_sell_first")) {
            assertNotNull("$key is missing in English", en[key])
            assertNotNull("$key is missing in Indonesian", idn[key])
            assertTrue("$key is empty in Indonesian", idn[key]!!.isNotBlank())
        }
        assertFalse("the Indonesian row is English", idn["map_producing_row"]!!.contains("producing"))
    }
}
