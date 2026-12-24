package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round two, the city and the selling flow.
 *
 * S1: Sell everything is the third row he reaches, not the twenty-fourth.
 * U1: a stack says what it is worth, and part of it can be sold without typing.
 * U2: the Sell row quotes what it will pay, a refusal empties the field, and one row clears it.
 * U3: a good the estate is waiting for says so, and there is a tap that keeps it.
 */
class CityRoundTwoTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** Logs the estate's first level is waiting for, and Grain it is not */
    private fun store(logs: Int = 240, grain: Int = 30): GameState {
        val s = GameState()
        s.gold = 1_000
        s.storageCap = 10_000
        s.storage[1] = logs
        s.storage[5] = grain
        return s
    }

    private fun logs() = Data.product(1)!!
    private fun grain() = Data.product(5)!!

    private fun city(s: GameState): List<Item> = cityRows(s, act = { }, navigate = { }, setAmount = { })

    private val sellEverythingStart: String
        get() = Texts.s(R.string.sell_everything).substringBefore("%")

    // ---- S1 -------------------------------------------------------------------------------

    @Test
    fun sellEverythingIsTheThirdRowHeReaches() {
        val rows = city(store())
        val at = rows.indexOfFirst { it.text.startsWith(sellEverythingStart) }
        assertEquals("sell everything is not the third row", 3, at)
    }

    @Test
    fun theThreeRowsAboveItAreTheHeadingTheWayBackAndTheStore() {
        val s = store()
        val rows = city(s)
        assertTrue("the first row is not the heading", rows[0].isHeading)
        assertEquals(Texts.s(R.string.back_to_map), rows[1].text)
        assertEquals(
            Texts.s(
                R.string.city_storage,
                Engine.fmt(s.storageUsed().toLong()),
                Engine.fmt(10_000),
                Engine.fmt((10_000 - s.storageUsed()).coerceAtLeast(0).toLong())
            ),
            rows[2].text
        )
        val before = rows.take(3).sumOf { it.text.length }
        println("MEASURE city: characters before sell everything = $before")
        assertTrue("the selling row is $before characters in", before < 120)
    }

    @Test
    fun theSellingRowIsShort() {
        val rows = city(store())
        val row = rows[3].text
        println("MEASURE city: sell everything row is ${row.length} characters: $row")
        // round eight: when the estate is waiting the row says so, in the shortest words that keep
        // the one thing he needs at that moment: the estate is in there. Five seconds, not seven.
        assertTrue("the row is long: ${row.length}", row.length < 80)
        assertTrue("the row does not quote the money", row.contains(Engine.fmt(Engine.sellAllValue(store()))))
    }

    // ---- U1 -------------------------------------------------------------------------------

    @Test
    fun thePickRowSaysThePriceAndTheStackTotal() {
        val s = store()
        val unit = s.salePrice(logs())
        val row = sellPickRows(s, navigate = { }, setAmount = { }).first { it.text.startsWith(logs().display) }
        assertTrue("no count: ${row.text}", row.text.contains("240 in the store"))
        assertTrue("no unit price: ${row.text}", row.text.contains(Engine.fmt(unit)))
        assertTrue("no stack total: ${row.text}", row.text.contains(Engine.fmt(unit * 240)))
    }

    @Test
    fun theQuickRowsAreOnlyTheOnesThatFitWhatHeHolds() {
        val big = amountTexts(store(logs = 1_500))
        assertTrue("no ten row", big.any { it == Texts.s(R.string.sell_for, "10", Engine.fmt(priceOf(10))) })
        assertTrue("no hundred row", big.any { it.startsWith("Sell 100 for") })
        assertTrue("no thousand row", big.any { it.startsWith("Sell 1000 for") })
        assertTrue("no half row", big.any { it.startsWith("Sell half, 750") })
        assertTrue("no all row", big.any { it.startsWith("Sell all 1500") })

        val small = amountTexts(store(logs = 50))
        assertFalse("a ten row is missing", small.none { it.startsWith("Sell 10 for") })
        assertTrue("a hundred row he cannot fill is showing", small.none { it.startsWith("Sell 100 for") })
        assertTrue("a thousand row he cannot fill is showing", small.none { it.startsWith("Sell 1000 for") })
        assertTrue("no half row", small.any { it.startsWith("Sell half, 25") })
        assertTrue("no all row", small.any { it.startsWith("Sell all 50") })
    }

    @Test
    fun halfIsCountedDownToAWholeNumber() {
        val texts = amountTexts(store(logs = 25))
        assertTrue("half of 25 is not 12: $texts", texts.any { it.startsWith("Sell half, 12,") })
    }

    @Test
    fun aQuickRowSellsThatAmountInOneTap() {
        val s = store()
        val unit = s.salePrice(logs())
        val gold = s.gold
        val got = mutableListOf<Msg>()
        val rows = sellAmountRows(s, 1, amount = { "" }, setAmount = { }, act = { got.add(it) }, navigate = { })
        rows.first { it.text.startsWith("Sell 100 for") }.action!!.invoke()
        assertEquals("it did not sell a hundred", 140, s.storage[1])
        assertEquals("it did not pay for them", gold + unit * 100, s.gold)
        assertTrue("nothing was said", got.single().text().isNotEmpty())
    }

    @Test
    fun theQuickRowsSitAboveTheField() {
        val rows = sellAmountRows(store(), 1, amount = { "" }, setAmount = { }, act = { }, navigate = { })
        val field = rows.indexOfFirst { it.textInput != null }
        val all = rows.indexOfFirst { it.text.startsWith("Sell all ") }
        assertTrue("there is no field", field >= 0)
        assertTrue("the quick rows are below the field", all in 0 until field)
    }

    @Test
    fun theFieldIsStillThereForAnExactAmount() {
        val rows = sellAmountRows(store(), 1, amount = { "" }, setAmount = { }, act = { }, navigate = { })
        assertTrue("the field is gone", rows.any { it.textInput != null })
    }

    private fun priceOf(n: Int): Long {
        val s = store()
        return s.salePrice(logs()) * n
    }

    private fun amountTexts(s: GameState): List<String> =
        sellAmountRows(s, 1, amount = { "" }, setAmount = { }, act = { }, navigate = { }).map { it.text }

    // ---- U2 -------------------------------------------------------------------------------

    @Test
    fun theSellRowQuotesWhatItWillPay() {
        val s = store()
        assertEquals(
            Texts.s(R.string.sell_for, "200", Engine.fmt(s.salePrice(logs()) * 200)),
            Selling.quote(s, 1, "200")
        )
    }

    @Test
    fun theSellRowSaysOnlySellWhenThereIsNoSaleToQuote() {
        val s = store()
        val plain = Texts.s(R.string.sell_amount_do)
        assertEquals("an empty field", plain, Selling.quote(s, 1, ""))
        assertEquals("a decimal", plain, Selling.quote(s, 1, "2.5"))
        assertEquals("letters", plain, Selling.quote(s, 1, "twenty"))
        assertEquals("zero", plain, Selling.quote(s, 1, "0"))
        assertEquals("more than he holds", plain, Selling.quote(s, 1, "241"))
    }

    @Test
    fun theQuoteIsTheMoneyTheSaleActuallyPays() {
        val s = store()
        val quoted = Texts.s(R.string.sell_for, "200", Engine.fmt(s.salePrice(logs()) * 200))
        assertEquals(quoted, Selling.quote(s, 1, "200"))
        val gold = s.gold
        Selling.byAmount(s, 1, "200")
        assertEquals(
            "the row promised a number the sale did not pay",
            Texts.s(R.string.sell_for, "200", Engine.fmt(s.gold - gold)),
            quoted
        )
    }

    @Test
    fun theRowFollowsWhatHeTypes() {
        var typed = "200"
        val labels = mutableListOf<String>()
        labels.add(
            sellAmountRows(store(), 1, amount = { typed }, setAmount = { typed = it }, act = { }, navigate = { })
                .first { it.text.startsWith("Sell 200") || it.text == Texts.s(R.string.sell_amount_do) }
                .text
        )
        typed = "2.5"
        labels.add(
            sellAmountRows(store(), 1, amount = { typed }, setAmount = { typed = it }, act = { }, navigate = { })
                .first { it.text.startsWith("Sell 200") || it.text == Texts.s(R.string.sell_amount_do) }
                .text
        )
        assertEquals(
            listOf(Texts.s(R.string.sell_for, "200", Engine.fmt(store().salePrice(logs()) * 200)), Texts.s(R.string.sell_amount_do)),
            labels
        )
    }

    @Test
    fun aRefusedAmountEmptiesTheField() {
        var typed = "2.5"
        val cleared = mutableListOf<String>()
        val got = mutableListOf<Msg>()
        val rows = sellAmountRows(
            store(), 1,
            amount = { typed },
            setAmount = { cleared.add(it); typed = it },
            act = { got.add(it) },
            navigate = { }
        )
        rows.first { it.text == Texts.s(R.string.sell_amount_do) }.action!!.invoke()
        assertEquals("the rejected text was left in the field", listOf(""), cleared)
        assertEquals(Texts.s(R.string.sell_amount_decimal), got.single().text())
    }

    @Test
    fun aSaleEmptiesTheFieldToo() {
        var typed = "200"
        val cleared = mutableListOf<String>()
        val rows = sellAmountRows(
            store(), 1,
            amount = { typed },
            setAmount = { cleared.add(it); typed = it },
            act = { },
            navigate = { }
        )
        rows.first { it.text.startsWith("Sell 200 for") }.action!!.invoke()
        assertEquals(listOf(""), cleared)
    }

    @Test
    fun thereIsARowThatClearsTheField() {
        var typed = "200"
        val rows = sellAmountRows(store(), 1, amount = { typed }, setAmount = { typed = it }, act = { }, navigate = { })
        val clear = rows.first { it.text == Texts.s(R.string.sell_clear) }
        clear.action!!.invoke()
        assertEquals("", typed)
    }

    // ---- U3 -------------------------------------------------------------------------------

    @Test
    fun aGoodTheEstateNeedsSaysSoAndGetsAKeepRow() {
        val s = store()
        val need = estateNeed(s, 1)
        assertEquals("the estate is not waiting for logs", 100, need)
        val texts = city(s).map { it.text }
        val row = texts.first { it.startsWith(logs().display) }
        assertTrue("no warning on the row: $row", row.contains(Texts.s(R.string.city_line_estate).substringBefore("%")))
        assertTrue("it does not say how many: $row", row.contains("100"))
        val keep = Texts.s(R.string.city_sell_keep, "100", Engine.fmt(s.salePrice(logs()) * 140))
        assertTrue("no keep row: $texts", texts.contains(keep))
    }

    @Test
    fun aGoodTheEstateDoesNotNeedGetsNeither() {
        val s = store()
        assertEquals(0, estateNeed(s, 5))
        val texts = city(s).map { it.text }
        val row = texts.first { it.startsWith(grain().display) }
        assertFalse("a warning on a good it does not want: $row", row.contains("estate"))
        assertTrue(
            "a keep row for a good it does not want",
            texts.none { it == Texts.s(R.string.city_sell_keep, "0", Engine.fmt(s.salePrice(grain()) * 30)) }
        )
    }

    @Test
    fun theKeepRowSellsExactlyWhatTheEstateDoesNotNeed() {
        val s = store()
        val unit = s.salePrice(logs())
        val gold = s.gold
        val row = city(s).first { it.text == Texts.s(R.string.city_sell_keep, "100", Engine.fmt(unit * 140)) }
        row.action!!.invoke()
        assertEquals("it did not keep the hundred the estate wants", 100, s.storage[1])
        assertEquals("it did not pay for the rest", gold + unit * 140, s.gold)
    }

    @Test
    fun withTheNeedAboveWhatHeHoldsTheKeepRowSellsNothingAndSaysSo() {
        val s = store(logs = 40)
        val texts = city(s).map { it.text }
        val label = Texts.s(R.string.city_sell_keep_none, "100", "40")
        assertTrue("no keep row when he has less than the estate needs: $texts", texts.contains(label))
        val got = mutableListOf<Msg>()
        val row = cityRows(s, act = { got.add(it) }, navigate = { }, setAmount = { })
            .first { it.text == label }
        row.action!!.invoke()
        assertEquals("something was sold", 40, s.storage[1])
        assertEquals(Texts.s(R.string.sell_keep_nothing, "100", logs().display, "40"), got.single().text())
        assertEquals("error", got.single().sound)
    }

    @Test
    fun sellEverythingGainsAPartnerRowWhenTheEstateIsWaiting() {
        val s = store()
        val worth = Selling.sellAllButEstateValue(s)
        val gold = s.gold
        val texts = city(s).map { it.text }
        val label = Texts.s(R.string.sell_all_but_estate, Engine.fmt(worth))
        assertTrue("no partner row: $texts", texts.contains(label))
        city(s).first { it.text == label }.action!!.invoke()
        assertEquals("it sold what the estate was waiting for", 100, s.storage[1])
        assertEquals("it left goods it should have sold", 0, s.storage[5])
        assertEquals("it did not pay what the row promised", gold + worth, s.gold)
    }

    @Test
    fun noPartnerRowWhenTheEstateWantsNothing() {
        val s = store()
        s.estateLevelsBuilt = Data.homesteadLevels.size
        s.estateLevel = s.estateLevelsBuilt
        assertTrue(estateNeeds(s).isEmpty())
        val texts = city(s).map { it.text }
        assertTrue("a partner row with nothing to keep", texts.none { it.startsWith("Sell everything except") })
    }

    @Test
    fun everythingHeHoldsBeingWantedSellsNothingAndSaysSo() {
        val s = store(logs = 40, grain = 0)
        val got = mutableListOf<Msg>()
        val worth = Selling.sellAllButEstateValue(s)
        assertEquals(0L, worth)
        val msg = Selling.sellAllButEstate(s)
        assertEquals(Texts.s(R.string.sell_all_but_estate_none), msg.text())
        assertEquals(40, s.storage[1])
        assertTrue(got.isEmpty())
    }
}
