package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Every product says what it is, in one short line, in both languages. The original game carries no
 * product descriptions, so these are ours and every product has to have one.
 */
class ProductDescriptionsTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun everyProductHasADescription() {
        val missing = Data.products.filter { ProductDescriptions.of(it) == null }
        assertTrue("no description for: ${missing.map { it.name }}", missing.isEmpty())
    }

    @Test
    fun noDescriptionIsEmptyOrAnId() {
        for (p in Data.products) {
            val text = ProductDescriptions.of(p)!!
            assertTrue("${p.name} says nothing", text.isNotBlank())
            assertFalse("${p.name} still looks like an id: $text", Regex("[a-z][A-Z]").containsMatchIn(text))
            assertTrue("${p.name} is not a sentence: $text", text.length in 8..80)
        }
    }

    @Test
    fun theIndonesianSideHasOneToo() {
        // the same table, read from the Indonesian file
        val doc = javax.xml.parsers.DocumentBuilderFactory.newInstance()
            .newDocumentBuilder().parse(File("src/main/res/values-in/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        val idn = mutableMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            idn[el.attributes.getNamedItem("name").nodeValue] = el.textContent
        }
        for (p in Data.products) {
            val key = "product_desc_" + p.name.replace(" ", "")
            val text = idn[key]
            assertNotNull("Indonesian has no description for ${p.name}", text)
            assertTrue("${p.name} has an empty Indonesian line", text!!.isNotBlank())
            assertFalse("${p.name} Indonesian line is the English one", text == ProductDescriptions.of(p))
        }
    }

    @Test
    fun theLinePutsWhatItIsBeforeWhatItCosts() {
        val cake = Data.productNamed("Cake") ?: Data.products.first { it.ingredients.isNotEmpty() }
        val line = ProductLine.of(cake)
        val description = ProductDescriptions.of(cake)!!
        val at = line.indexOf(description)
        assertTrue("the description is missing: $line", at >= 0)
        assertTrue("the price comes before what it is: $line", line.indexOf("gold each") > at)
    }

    @Test
    fun aLockedProductSaysWhatItIsToo() {
        val locked = Data.products.first { it.needsRecipe }
        val line = ProductLine.locked(locked)
        assertTrue("no description: $line", line.contains(ProductDescriptions.of(locked)!!))
        assertTrue("it no longer says it is locked: $line", line.contains("Locked"))
    }

    @Test
    fun everyLineStillFitsTheOtherFacts() {
        for (p in Data.products) {
            val line = ProductLine.of(p)
            assertTrue("${p.name} lost its price: $line", line.contains(Engine.fmt(p.sale)))
            assertTrue("${p.name} lost its time: $line", line.contains(Durations.spoken(p.timeSec.toLong())))
            if (p.ingredients.isNotEmpty()) {
                assertTrue("${p.name} lost its needs: $line", line.contains("Needs"))
            }
        }
    }

    @Test
    fun thePickerUsesBoth() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue(src.contains("ProductLine.of(p)"))
        assertTrue(src.contains("ProductLine.locked(p)"))
    }

    @Test
    fun theCountIsTheWholeTable() {
        assertEquals("a product was added without a line", 52, Data.products.size)
    }
}
