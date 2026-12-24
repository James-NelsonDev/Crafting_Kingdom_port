package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The princess screen spoke her favour as a percentage and nothing else, so thirty percent of a
 * price he cannot see was thirty percent of nothing, and the row that takes the gift did not say
 * how long he had to take it.
 *
 * The screen now turns the percentage into gold on a good he is holding and on the best one he
 * could make, and the gift row carries the time left. Nothing here changes a rule: the numbers come
 * from the same two prices the city sells at.
 */
class PrincessFavourWorthTest {

    private val day = 86_400_000L
    private val now = 1_000_000_000_000L / day * day + 3_600_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun worth(s: GameState): String = princessWorthLine(s)

    @Test
    fun thePercentageIsTurnedIntoGold() {
        val s = GameState()
        s.princessFavour = 30
        val cheese = Data.productNamed("Cheese")!!
        s.storage[cheese.id] = 4
        val line = worth(s)
        assertTrue("it lost the percentage: $line", line.contains("30"))
        assertTrue("it does not name the good: $line", line.contains(cheese.display))
        assertTrue("it lost the base price: $line", line.contains(Engine.fmt(cheese.sale)))
        assertTrue(
            "it lost what her favour is worth: $line",
            line.contains(Engine.fmt(s.applyPctUpPublic(cheese.sale, 30) - cheese.sale))
        )
    }

    @Test
    fun itReadsTheWayTheBriefAsks() {
        // forty gold of cheese becomes fifty two, and a crown of two and a half thousand becomes
        // three and a quarter, at thirty percent
        val s = GameState()
        s.princessFavour = 30
        s.storage[Data.productNamed("Cheese")!!.id] = 2
        s.loc("Jeweler").owned = true
        s.recipes.add(Data.productNamed("Crown")!!.id)
        val line = worth(s)
        val cheese = Data.productNamed("Cheese")!!
        val crown = Data.productNamed("Crown")!!
        assertTrue(
            "the cheese worth is wrong: $line",
            line.contains("${Engine.fmt(s.applyPctUpPublic(cheese.sale, 30) - cheese.sale)} gold a unit, on a base price of ${Engine.fmt(cheese.sale)} gold")
        )
        assertTrue(
            "the crown worth is wrong: $line",
            line.contains("${Engine.fmt(s.applyPctUpPublic(crown.sale, 30) - crown.sale)} gold on a base of ${Engine.fmt(crown.sale)} gold")
        )
    }

    @Test
    fun itNamesTheMostValuableGoodHeHolds() {
        val s = GameState()
        s.princessFavour = 30
        val logs = Data.productNamed("Logs")!!
        val crown = Data.productNamed("Crown")!!
        s.storage[logs.id] = 900
        s.storage[crown.id] = 1
        val line = worth(s)
        assertTrue("it did not pick the crown: $line", line.contains(crown.display))
        assertTrue(
            "it did not say what the crown is worth: $line",
            line.contains(Engine.fmt(crown.sale))
        )
    }

    @Test
    fun theSecondPriceIsTheBestHeCouldMake() {
        val s = GameState()
        s.princessFavour = 30
        s.storage[Data.productNamed("Cheese")!!.id] = 3
        // the jeweler, with the crown recipe: the best thing he can make
        s.loc("Jeweler").owned = true
        val crown = Data.productNamed("Crown")!!
        s.recipes.add(crown.id)
        val line = worth(s)
        assertTrue("it does not name the crown: $line", line.contains(crown.display))
        assertTrue(
            "it does not say what the crown would be worth: $line",
            line.contains(Engine.fmt(s.applyPctUpPublic(crown.sale, 30) - crown.sale))
        )
    }

    @Test
    fun itFallsBackToCheeseAndLogs() {
        val s = GameState()
        s.princessFavour = 30
        val line = worth(s)
        assertTrue("no cheese fallback: $line", line.contains(Data.productNamed("Cheese")!!.display))
        assertTrue("no logs fallback: $line", line.contains(Data.productNamed("Logs")!!.display))
    }

    @Test
    fun itSaysOnePriceWhenTheTwoGoodsAreTheSame() {
        val s = GameState()
        s.princessFavour = 30
        s.loc("Lumberyard").owned = true
        s.storage[Data.productNamed("Logs")!!.id] = 10
        val logs = Data.productNamed("Logs")!!
        assertEquals(
            "the row repeats the same good twice",
            Texts.s(
                R.string.princess_favour_worth_one,
                30,
                logs.display,
                Engine.fmt(s.applyPctUpPublic(logs.sale, 30) - logs.sale),
                Engine.fmt(logs.sale)
            ),
            worth(s)
        )
    }


    @Test
    fun theFigureIsHerWorthNotTheFullSalePrice() {
        val s = GameState()
        s.princessFavour = 30
        val cheese = Data.productNamed("Cheese")!!
        s.storage[cheese.id] = 2
        val line = princessWorthLine(s)
        val worth = s.applyPctUpPublic(cheese.sale, 30) - cheese.sale
        assertTrue("it does not say what her favour is worth: $line", line.contains(Engine.fmt(worth)))
        assertTrue("it does not name the base price: $line", line.contains(Engine.fmt(cheese.sale)))
        assertFalse(
            "it still claims to be the sale price: $line",
            line.contains(Engine.fmt(s.applyPctUpPublic(cheese.sale, 30)))
        )
    }

    @Test
    fun bothRowsNameTheSameGoodEvenWhenTwoShareAPrice() {
        val s = GameState()
        s.princessFavour = 30
        // two goods at the same price on the same site, so the tie-break is the only decider
        val pair = Data.products.groupBy { it.sale }.values.first { group ->
            group.size > 1 && group.map { s.salePrice(it) }.distinct().size == 1
        }
        pair.forEach { s.storage[it.id] = 5 }
        val city = bestSaleLine(s)!!
        val princess = princessWorthLine(s)
        val winner = pair.minByOrNull { it.id }!!
        assertTrue("the city row does not name the tie winner: $city", city.contains(winner.display))
        assertTrue("the princess row names a different good: $princess", princess.contains(winner.display))
        assertTrue("the princess row is not the worth form: $princess", princess.contains("a unit"))
    }

    @Test
    fun noFavourIsSaidPlainly() {
        val s = GameState()
        s.storage[Data.productNamed("Cheese")!!.id] = 1
        assertEquals(Texts.s(R.string.princess_favour_none), worth(s))
        assertFalse("it promised money a favour of zero does not pay", worth(s).contains("0 gold"))
    }

    @Test
    fun theGiftRowSaysHowLongHeHasToTakeIt() {
        val s = GameState()
        s.gold = 0
        val left = Durations.until(Engine.princessNextGiftAt(now) - now)
        val row = princessRows(s, now, act = { }, navigate = { }).first { it.action != null && it.text.contains("gift") }
        assertTrue("the gift row lost the amount: ${row.text}", row.text.contains(Engine.fmt(Engine.princessGift(s))))
        assertTrue("the gift row does not say how long is left: ${row.text}", row.text.contains(left))
    }

    @Test
    fun theGiftRowPaysWhenHeTakesIt() {
        val s = GameState()
        s.gold = 0
        val row = princessRows(s, now, act = { }, navigate = { }).first { it.action != null && it.text.contains("gift") }
        row.action!!.invoke()
        assertEquals("taking the gift paid nothing", Engine.princessGift(GameState()), s.gold)
    }

    @Test
    fun theScreenUsesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue(
            "the princess screen is not built from its own rows",
            src.contains("princessRows(s, now, act, navigate, copyLocale(shownLanguage(ctx)))")
        )
        assertTrue("the princess screen does not say what the favour is worth", src.contains("princessWorthLine(s)"))
    }
}
