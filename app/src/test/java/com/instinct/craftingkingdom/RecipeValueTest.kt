package com.instinct.craftingkingdom

import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A craft has to be worth doing.
 *
 * Cut Stone took 65 gold of goods and sold for 45, Rug took 182 and sold for 180, and Ladder and
 * Fishing Rod sold for exactly what their ingredients were worth, so a cycle of any of them lost
 * money or earned nothing. The estate ladder asks for 800 Ladder and 900 Fishing Rod, so the top of
 * it was a lot of nothing. Cheese added one gold for thirty seconds of work and Alloy three for a
 * hundred and twenty.
 */
class RecipeValueTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    /** what a good's ingredients would fetch if he sold them instead of making the good */
    private fun ingredientValue(p: Prod): Long = p.ingredients.sumOf { (name, count) ->
        (Data.productNamed(name)?.sale ?: 0L) * count
    }

    private fun madeGoods(): List<Prod> = Data.products.filter { it.ingredients.isNotEmpty() }

    @Test
    fun everyCraftIsWorthMoreThanItsIngredients() {
        val offenders = madeGoods()
            .filter { it.sale <= ingredientValue(it) }
            .map { "${it.name}: ${ingredientValue(it)} in, ${it.sale} out" }
        assertTrue("crafts that add nothing: $offenders", offenders.isEmpty())
    }

    @Test
    fun theFourThatLostMoneyNowAddValue() {
        for (name in listOf("Cut Stone", "Rug", "Ladder", "FishingRod")) {
            val p = Data.productNamed(name)!!
            val cost = ingredientValue(p)
            assertTrue("$name adds nothing: $cost in, ${p.sale} out", p.sale > cost)
            assertTrue("$name adds less than a quarter of its cost: $cost in, ${p.sale} out", p.sale >= cost + cost / 4)
        }
    }

    @Test
    fun theTwoThatAddedAlmostNothingNowAddValue() {
        for (name in listOf("Cheese", "Alloy")) {
            val p = Data.productNamed(name)!!
            val cost = ingredientValue(p)
            assertTrue("$name adds almost nothing: $cost in, ${p.sale} out", p.sale >= cost + 10)
            assertTrue("$name adds less than a quarter of its cost: $cost in, ${p.sale} out", p.sale >= cost + cost / 4)
        }
    }

    @Test
    fun whatSitsBelowThemStillAddsValue() {
        // Marble Block is two Cut Stone and a Copper, Cart is a Barrel, two Ladder and a Metal, and
        // Stew is the dish Cheese goes into: repricing the goods under them moves their costs too
        for (name in listOf("Marble Block", "Cart", "Stew")) {
            val p = Data.productNamed(name)!!
            val cost = ingredientValue(p)
            assertTrue("$name loses money: $cost in, ${p.sale} out", p.sale > cost)
        }
    }

    @Test
    fun theEstateLadderAsksForGoodsWorthMaking() {
        // the estate asks for these in bulk, so they have to be worth the goods they eat
        for (name in listOf("Ladder", "FishingRod")) {
            val p = Data.productNamed(name)!!
            assertTrue("$name is not worth making", p.sale > ingredientValue(p))
        }
        val asked = Data.homesteadLevels.any { level ->
            level.requiredProducts.zip(level.requiredCounts).any { (n, c) -> n == "Ladder" && c > 0 }
        }
        assertTrue("the estate no longer asks for Ladder", asked)
    }
}
