package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The way back belongs at the top. On the city he also asked for the storage and the extend button
 * to sit above the goods, so the city screen has its own order to check.
 */
class MenuOrderTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun item(text: String, heading: Boolean = false) = Item(text, isHeading = heading)

    private val back get() = Texts.s(R.string.back_to_map)

    @Test
    fun theBackRowMovesUnderTheHeading() {
        val items = mutableListOf(item("A site", heading = true), item("one"), item("two"), item(back))
        MenuOrder.backFirst(items)
        assertEquals(listOf("A site", back, "one", "two"), items.map { it.text })
    }

    @Test
    fun aScreenWithNoHeadingStillPutsItFirst() {
        val items = mutableListOf(item("one"), item("two"), item(back))
        MenuOrder.backFirst(items)
        assertEquals(listOf(back, "one", "two"), items.map { it.text })
    }

    @Test
    fun aScreenWithNoBackRowIsLeftAlone() {
        val items = mutableListOf(item("A site", heading = true), item("one"))
        MenuOrder.backFirst(items)
        assertEquals(listOf("A site", "one"), items.map { it.text })
    }

    @Test
    fun theSubScreensPutTheirBackFirstToo() {
        val items = mutableListOf(item("Choose a product for slot 2", heading = true), item("Cake"), item(Texts.s(R.string.back)))
        MenuOrder.backFirst(items)
        assertEquals(listOf("Choose a product for slot 2", Texts.s(R.string.back), "Cake"), items.map { it.text })
    }

    @Test
    fun aBackRowAlreadyFirstStaysPut() {
        val items = mutableListOf(item("A site", heading = true), item(back), item("one"))
        MenuOrder.backFirst(items)
        assertEquals(listOf("A site", back, "one"), items.map { it.text })
    }

    private fun city(): GameState {
        val s = GameState()
        s.gold = 500
        s.storageCap = 1_000
        s.storage[1] = 40  // Logs
        s.storage[5] = 10  // Grain
        return s
    }

    private fun cityTexts(s: GameState): List<String> {
        val rows = cityRows(s, act = { }, navigate = { }, setAmount = { }).toMutableList()
        MenuOrder.backFirst(rows)
        return rows.map { it.text }
    }

    @Test
    fun theCityOpensWithTheWayBackTheStoreThenTheSelling() {
        val s = city()
        val texts = cityTexts(s)
        assertTrue("the city does not start with its heading", texts[0].startsWith("City."))
        assertEquals(back, texts[1])
        assertEquals(
            Texts.s(
                R.string.city_storage,
                Engine.fmt(s.storageUsed().toLong()),
                Engine.fmt(1_000),
                Engine.fmt((1_000 - s.storageUsed()).coerceAtLeast(0).toLong())
            ),
            texts[2]
        )
        // sell everything is the action he repeats every session, so it is the third row he reaches
        assertTrue(
            "sell everything is not the third row: ${texts[3]}",
            texts[3].startsWith(Texts.s(R.string.sell_everything).substringBefore("%"))
        )
        assertTrue(
            "the extension is not above the goods",
            texts.indexOfFirst { it.startsWith("Extend storage") } <
                texts.indexOfFirst { it.contains(Data.product(1)!!.display) }
        )
    }

    @Test
    fun theGoodsComeAfterThat() {
        val s = city()
        val texts = cityTexts(s)
        // round eight: sell everything now names the goods the estate is waiting for, so the first
        // mention of a good is that warning. The goods rows are the ones that carry the count
        val firstGood = texts.indexOfFirst {
            it.startsWith(Data.product(1)!!.display) && it.contains("in the store")
        }
        assertTrue("no goods on the list", firstGood > 3)
        assertTrue("a good is above the extension button", firstGood > texts.indexOfFirst { it.startsWith("Extend storage") })
        assertTrue("the selling rows left the goods behind", texts.any { it.startsWith("Sell everything") })
    }

    @Test
    fun theCityHeadingNoLongerRepeatsTheStore() {
        val s = city()
        val heading = cityTexts(s)[0]
        assertTrue("the heading still repeats the storage: $heading", !heading.contains("storage"))
        assertTrue("the heading lost the gold: $heading", heading.contains("500"))
    }

    @Test
    fun theStoreIsSaidOnceOnly() {
        val s = city()
        val texts = cityTexts(s)
        val storeRow = Texts.s(R.string.city_storage).substringBefore("%")
        val mentions = texts.count { it.startsWith(storeRow) }
        assertEquals("the store is said $mentions times", 1, mentions)
    }

    @Test
    fun everyScreenGoesThroughIt() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue("the screens do not use the menu order", src.contains("MenuOrder.backFirst(items)"))
    }
}
