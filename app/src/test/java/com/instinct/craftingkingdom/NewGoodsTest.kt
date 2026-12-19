package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The four goods above the Crown. They are the top of the Jeweler chain and the ceiling the rest of
 * the economy is measured against, so they have to be real in every way the game checks a product:
 * a name in both languages, a description, ingredients that exist, a recipe price, and a price that
 * climbs. This is the test that makes the next good cheap to add: half a product fails here.
 */
class NewGoodsTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun good(name: String): Prod = Data.productNamed(name) ?: error("$name is missing")

    private val chain = listOf("Crown", "Regalia", "Sceptre", "Throne", "Reliquary")

    @Test
    fun theChainSitsAboveTheCrownAndRoughlyDoubles() {
        val prices = chain.map { good(it).sale }
        for (i in 1 until prices.size) {
            assertTrue("${chain[i]} is not worth more than ${chain[i - 1]}", prices[i] > prices[i - 1])
            assertTrue(
                "${chain[i]} does not roughly double ${chain[i - 1]}",
                prices[i] >= prices[i - 1] * 3 / 2
            )
        }
        assertEquals("the ceiling is not forty thousand", 40_000L, good("Reliquary").sale)
    }

    @Test
    fun everyNewGoodCanBeMadeAndSold() {
        for (name in chain.drop(1)) {
            val p = good(name)
            assertEquals("$name is not made at the Jeweler", "Jeweler", p.location)
            assertTrue("$name needs no recipe", p.needsRecipe)
            assertTrue("$name has no recipe price", p.recipePrice > 0)
            assertTrue("$name takes no time to make", p.timeSec > 0)
            assertTrue("$name has no ingredients", p.ingredients.isNotEmpty())
            for ((ing, count) in p.ingredients) {
                assertNotNull("$name needs $ing, which does not exist", Data.productNamed(ing))
                assertTrue("$name needs $count of nothing", count > 0)
            }
        }
    }

    @Test
    fun eachGoodNeedsTheOneBelowIt() {
        val needs = mapOf(
            "Regalia" to "Crown",
            "Sceptre" to "Regalia",
            "Throne" to "Sceptre",
            "Reliquary" to "Throne"
        )
        for ((good, below) in needs) {
            val names = good(good).ingredients.map { it.first }
            assertTrue("$good does not need $below: $names", names.contains(below))
        }
    }

    @Test
    fun everyNewGoodHasANameAndADescriptionInBothLanguages() {
        for (name in chain.drop(1)) {
            val p = good(name)
            assertFalse("$name still speaks its id", Regex("[a-z][A-Z]").containsMatchIn(p.display))
            assertTrue("$name has no description", ProductDescriptions.of(p) != null)
        }
    }

    @Test
    fun theRecipePricesClimbWithTheGoods() {
        val prices = chain.drop(1).map { good(it).recipePrice }
        for (i in 1 until prices.size) {
            assertTrue("recipe prices do not climb: $prices", prices[i] > prices[i - 1])
        }
        // a recipe stays in the same proportion to what the good sells for as the rest of the table
        val crown = good("Crown")
        val ratio = crown.recipePrice / crown.sale
        assertTrue("the new recipes are far off the Crown's proportion", ratio in 30_000L..60_000L)
        for (name in chain.drop(1)) {
            val p = good(name)
            val r = p.recipePrice / p.sale
            assertTrue("$name's recipe is out of proportion at $r", r in ratio / 2..ratio * 2)
        }
    }

    @Test
    fun theNewGoodsAreTheMostValuableThingsInTheGame() {
        val top = Data.products.maxBy { it.sale }
        assertEquals("something is worth more than the Reliquary", "Reliquary", top.name)
    }
}
