package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Round eight, the tap that spends.
 *
 * Three rows took a big purchase on a single tap: a recipe unlock in the picker (the Reliquary is
 * 1,920,000,000 gold, and all 48 recipes together are 4,026,296,500), the estate's goods route,
 * which is the cheaper one he actually takes, and the two of them sat beside a guarded gold route
 * that had been asking twice since round five. Each now goes through the same guard the rest of the
 * game uses, and each is known by a key of its own so arming one can never spend another.
 *
 * The other half is what he hears: a refusal says how much short he is, and the row he taps every
 * session, sell everything, says when it is about to sell what the estate is waiting for.
 */
class RoundEightTapTest {

    private val jeweler = "Jeweler"
    private val reliquary = 52
    private val timber = 2

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** the game's own guard rule, driven exactly the way MainActivity drives it */
    private class Taps {
        var armed: String? = null
        val asked = mutableListOf<String>()
        val spent = mutableListOf<String>()

        fun tap(key: String, price: Long, gold: Long): Boolean {
            if (!BigSpend.needsTwoTaps(price, gold)) {
                armed = null
                return true
            }
            if (armed == key) {
                armed = null
                return true
            }
            armed = key
            return false
        }
    }

    private fun state(gold: Long, site: String? = null): GameState {
        val s = GameState()
        s.gold = gold
        s.storageCap = 10_000
        if (site != null) Engine.openLocation(s, site)
        return s
    }

    private fun picker(s: GameState, taps: Taps, acted: MutableList<Msg>): List<Item> = pickerRows(
        s = s,
        location = jeweler,
        slot = 0,
        act = { acted.add(it) },
        navigate = { },
        spendArmed = taps.armed,
        spendTap = { key, price, what, spend ->
            if (taps.tap(key, price, s.gold)) {
                taps.spent.add(key)
                spend()
            } else {
                taps.asked.add(bigSpendAskLine(what, price, s.gold))
            }
        }
    )

    // ---- S1: a big recipe unlock takes two taps ------------------------------------------------

    @Test
    fun theReliquaryRecipeAsksTwice() {
        val s = state(2_000_000_000L, jeweler)
        val taps = Taps()
        val acted = mutableListOf<Msg>()

        val goldBefore = s.gold
        val row = picker(s, taps, acted).first { it.text.contains("Reliquary") }
        assertTrue("the row does not say what the recipe costs: ${row.text}", row.text.contains(Engine.fmt(1_920_000_000L)))

        row.action!!.invoke()
        assertFalse("one tap unlocked a 1,920,000,000 gold recipe", s.recipes.contains(reliquary))
        assertTrue("nothing was said on the first tap", acted.isEmpty())
        assertEquals(1, taps.asked.size)
        val ask = taps.asked[0]
        assertTrue("the ask does not name the recipe: $ask", ask.contains("Reliquary"))
        assertTrue("the ask does not say the price: $ask", ask.contains(Engine.fmt(1_920_000_000L)))
        assertTrue("the ask does not ask for the second tap: $ask", ask.contains("Double tap to confirm"))
        assertFalse("a placeholder reached him: $ask", ask.contains("%1$"))

        // the row he is on says the same words, so a swipe back over it hears what it is waiting for
        val armedRow = picker(s, taps, acted).first { it.text.contains("Reliquary") }
        assertEquals(ask, armedRow.text)

        armedRow.action!!.invoke()
        assertTrue("the second tap did not unlock it", s.recipes.contains(reliquary))
        assertEquals(goldBefore - 1_920_000_000L, s.gold)
    }

    @Test
    fun aRecipeHisEarlyPurseCanAffordStillOpensOnOneTap() {
        // 1,000,000 gold and a 1,500 gold recipe is a thousandth of his purse: one tap, as before
        val s = state(1_000_000L, "Lumberyard")
        val taps = Taps()
        val acted = mutableListOf<Msg>()
        val row = pickerRows(
            s = s,
            location = "Lumberyard",
            slot = 0,
            act = { acted.add(it) },
            navigate = { },
            spendArmed = taps.armed,
            spendTap = { key, price, what, spend ->
                if (taps.tap(key, price, s.gold)) spend() else taps.asked.add(what)
            }
        ).first { it.text.contains("Timber") }

        row.action!!.invoke()
        assertTrue("a small recipe waited for a second tap", s.recipes.contains(timber))
        assertTrue("a small unlock said nothing", acted.isNotEmpty())
        assertTrue("a small unlock asked twice", taps.asked.isEmpty())
    }

    @Test
    fun everyRecipeHasAKeyOfItsOwn() {
        assertEquals(recipeSpendKey(jeweler, reliquary), recipeSpendKey(jeweler, reliquary))
        assertFalse(recipeSpendKey(jeweler, reliquary) == recipeSpendKey(jeweler, 51))
        assertFalse(recipeSpendKey(jeweler, reliquary) == recipeSpendKey("Mine", reliquary))
        assertFalse(recipeSpendKey(jeweler, reliquary) == SPEND_ESTATE_GOLD)
    }

    // ---- S2: the estate's goods route takes two taps -------------------------------------------

    private fun estate(s: GameState, goodsArmed: Boolean, tapped: MutableList<Long>): List<Item> =
        estateRows(
            s = s,
            act = { },
            navigate = { },
            goodsArmed = goodsArmed,
            goodsTap = { price, spend ->
                tapped.add(price)
                spend()
            }
        )

    private fun estateAt(level: Int): GameState {
        val s = state(1_000_000_000_000L)
        Engine.openLocation(s, "Lumberyard")
        s.estateLevelsBuilt = level - 1
        s.estateLevel = level - 1
        return s
    }

    @Test
    fun theGoodsRouteSpendsThroughTheGuardAndNotOnItsOwn() {
        val s = estateAt(6)
        val tapped = mutableListOf<Long>()
        val row = estate(s, goodsArmed = false, tapped = tapped).first { it.text == Texts.s(R.string.estate_build_goods) }
        row.action!!.invoke()
        assertEquals("the goods route did not offer its own price to the guard", 1, tapped.size)
        assertTrue("the price offered was not the level's gold price", tapped[0] > 0L)
    }

    @Test
    fun theGoodsRouteSaysItIsWaitingForTheSecondTap() {
        val s = estateAt(6)
        val row = estate(s, goodsArmed = true, tapped = mutableListOf())
            .first { it.text == Texts.s(R.string.big_spend_estate_goods_ask) }
        assertTrue("the ask does not ask for a second tap", row.text.contains("Double tap to confirm"))
    }

    @Test
    fun theGoodsKeyIsItsOwnAndNotTheGoldRouteS() {
        assertFalse(SPEND_ESTATE_GOODS == SPEND_ESTATE_GOLD)
        val g = PurchaseGuard()
        assertFalse(g.tap(SPEND_ESTATE_GOLD, 6_000L, 20_000L))
        assertEquals(SPEND_ESTATE_GOLD, g.armed)
        assertFalse("arming the goods route bought the gold route", g.tap(SPEND_ESTATE_GOODS, 6_000L, 20_000L))
        assertEquals(SPEND_ESTATE_GOODS, g.armed)
        assertTrue(g.tap(SPEND_ESTATE_GOODS, 6_000L, 20_000L))
    }

    // ---- S3: sell everything says what the estate is waiting for --------------------------------

    @Test
    fun sellEverythingWarnsThatTheEstateIsInItAndKeepsSellingEverything() {
        val s = estateAt(6)
        val req = Engine.estateRequirements(s)
        assertNotNull("level six asks for nothing", req)
        val need = req!!.first.first { it.second > 0 }
        val found = Data.productNamed(need.first)
        assertNotNull("the estate asks for a good that is not in the table: ${need.first}", found)
        val needed: Prod = found!!
        val other = Data.products.first { it.id != needed.id && !req.first.any { n -> n.first == it.name } }

        s.storage[needed.id] = 40
        s.storage[other.id] = 60
        val goldBefore = s.gold

        val acted = mutableListOf<Msg>()
        val rows = cityRows(s, act = { acted.add(it) }, navigate = { }, setAmount = { })
        val safe = rows.indexOfFirst { it.text == Texts.s(R.string.sell_all_but_estate, Engine.fmt(Selling.sellAllButEstateValue(s))) }
        val all = rows.indexOfFirst { it.text.startsWith("Sell everything for") }
        assertTrue("the safe row is missing", safe >= 0)
        assertTrue("sell everything is missing", all >= 0)
        assertTrue("the safe row is not beside sell everything", safe > all && safe <= all + 2)

        val words = rows[all].text
        // the warning is there and the inventory is not: the per-good rows name the goods, and the
        // row he taps every session stays short enough to hear in one breath
        assertTrue("the row does not say the estate is waiting: $words", words.contains("estate is waiting for"))
        assertFalse("the row lists the store again: $words", words.contains(needed.display))
        assertFalse("the row lists the store again: $words", words.contains(other.display))
        assertTrue("the row does not say what it pays: $words", words.contains(Engine.fmt(Engine.sellAllValue(s))))
        assertFalse("a placeholder reached him: $words", words.contains("%1$"))

        rows[all].action!!.invoke()
        assertTrue("sell everything no longer sells everything", s.storage.values.all { it == 0 })
        assertTrue("the sale paid nothing", s.gold > goldBefore)
    }

    @Test
    fun withNothingWaitingTheOrderIsTheOneHeKnows() {
        val s = state(1_000L)
        // every estate level built, so nothing is waiting for anything
        s.estateLevelsBuilt = Data.homesteadLevels.size
        s.estateLevel = s.estateLevelsBuilt
        s.storage[1] = 20
        val rows = cityRows(s, act = { }, navigate = { }, setAmount = { })
        val all = rows.indexOfFirst { it.text.startsWith("Sell everything for") }
        assertTrue(all >= 0)
        assertEquals(
            "the row after sell everything is no longer sell an amount",
            Texts.s(R.string.sell_an_amount),
            rows[all + 1].text
        )
        assertFalse(
            "a row warns about an estate that wants nothing",
            rows.any { it.text.startsWith("Sell everything for") && it.text.contains("waiting for") }
        )
    }

    // ---- J1: a refusal says how much short he is -----------------------------------------------

    @Test
    fun aRefusalSaysHowMuchShortHeIs() {
        val s = state(1_000L)
        val farm = Data.location("Farm")!!
        assertTrue("the Farm is no longer dearer than 1,000 gold", farm.unlock > 1_000L)
        val msg = Engine.openLocation(s, "Farm")
        val short = Engine.fmt(farm.unlock - 1_000L)
        assertTrue("the refusal does not say how short he is: ${msg.text()}", msg.text().contains(short))
        assertTrue("the refusal does not say it in words: ${msg.text()}", msg.text().contains("short by"))
        assertFalse("a placeholder reached him: ${msg.text()}", msg.text().contains("%"))
        assertEquals("error", msg.sound)
    }

    @Test
    fun everyCostRefusalGoesThroughTheOneHelper() {
        val text = cannotAfford(R.string.boost_costs, listOf(Engine.fmt(2_500L), Engine.fmt(1_000L)), 2_500L, 1_000L).text()
        assertTrue("the helper does not work out the shortfall: $text", text.contains(Engine.fmt(1_500L)))
        assertTrue(text.contains("short by"))
        assertEquals("error", cannotAfford(R.string.slot_costs, emptyList(), 5L, 1L).sound)
    }
}
