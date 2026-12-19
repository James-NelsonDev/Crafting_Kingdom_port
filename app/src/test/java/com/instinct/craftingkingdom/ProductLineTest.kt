package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The picker used to say only the price and the time, so he could choose something he had no
 * materials for and only find out when he pressed the slot. It now says what the product needs.
 */
class ProductLineTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun aProductWithIngredientsSaysWhatItNeeds() {
        val cake = Data.products.first { it.ingredients.isNotEmpty() }
        val line = ProductLine.of(cake)
        assertTrue("no needs in: $line", line.contains("Needs"))
        for ((name, count) in cake.ingredients) {
            val ingredient = Data.productNamed(name)!!
            assertTrue("$name missing from: $line", line.contains(ingredient.display))
            assertTrue("the count of $name is missing from: $line", line.contains(count.toString()))
        }
    }

    @Test
    fun aProductWithNothingToMixInDoesNotMentionNeeds() {
        val plain = Data.products.first { it.ingredients.isEmpty() }
        val line = ProductLine.of(plain)
        assertFalse("it promised needs it does not have: $line", line.contains("Needs"))
        val description = ProductDescriptions.of(plain)!!
        assertEquals(
            Texts.s(R.string.product_line_desc, plain.display, description, Engine.fmt(plain.sale), Durations.spoken(plain.timeSec.toLong())),
            line
        )
    }

    @Test
    fun thePriceAndTimeAreStillThere() {
        for (p in Data.products.take(20)) {
            val line = ProductLine.of(p)
            assertTrue("$line lost the name", line.contains(p.display))
            assertTrue("$line lost the price", line.contains(Engine.fmt(p.sale)))
            assertTrue("$line lost the time", line.contains(Durations.spoken(p.timeSec.toLong())))
        }
    }

    @Test
    fun theIngredientsKeepTheOrderTheDataGivesThem() {
        val several = Data.products.firstOrNull { it.ingredients.size >= 2 }
        assertTrue("no product with two ingredients", several != null)
        val needs = ProductLine.needs(several!!)
        val first = Data.productNamed(several.ingredients.first().first)!!.display
        val second = Data.productNamed(several.ingredients[1].first)!!.display
        assertTrue("the order changed: $needs", needs.indexOf(first) < needs.indexOf(second))
    }

    @Test
    fun noIngredientSpeaksAnInternalId() {
        for (p in Data.products) {
            val line = ProductLine.of(p)
            assertFalse("an id leaked into: $line", Regex("[a-z][A-Z]").containsMatchIn(line))
        }
    }

    @Test
    fun aLongProductionIsSaidInMinutes() {
        // the Crown takes 300 seconds; nobody wants to hear "300 seconds"
        val crown = Data.productNamed("Crown")!!
        val line = ProductLine.of(crown)
        assertTrue("still counting in seconds: $line", line.contains("minutes"))
        assertFalse("still counting in seconds: $line", line.contains("300 seconds"))
    }

    @Test
    fun thePickerUsesIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the picker does not use the new line", src.contains("ProductLine.of(p)"))
    }
}
