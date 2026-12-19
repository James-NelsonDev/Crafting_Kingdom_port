package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/** The city says what selling everything is worth before he commits to it. */
class SellAllValueTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun itMatchesWhatSellingActuallyPays() {
        val s = GameState()
        s.gold = 0
        s.storageCap = 10_000
        s.storage[1] = 50      // Logs
        s.storage[5] = 20      // Grain
        s.storage[13] = 7      // Coal
        val predicted = Engine.sellAllValue(s)
        val before = s.gold
        Engine.sellAll(s)
        assertEquals("the city promised a different total than it paid", predicted, s.gold - before)
    }

    @Test
    fun anEmptyStorageIsWorthNothing() {
        val s = GameState()
        assertEquals(0L, Engine.sellAllValue(s))
    }

    @Test
    fun questRewardsAreIncluded() {
        // a diamond ring sells for 800; the claimed quest raises jeweler sale prices by ten percent
        val ring = Data.productNamed("DiamondRing")!!.id
        val plain = GameState()
        plain.storageCap = 10_000
        plain.storage[ring] = 10
        val withReward = GameState()
        withReward.storageCap = 10_000
        withReward.storage[ring] = 10
        withReward.claims.add("Sell_DiamondRing_00")
        val before = Engine.sellAllValue(plain)
        val after = Engine.sellAllValue(withReward)
        assertTrue("the quote ignored the sale price reward: $after is not above $before", after > before)
    }

    @Test
    fun theRowCarriesTheNumber() {
        val src = File("src/main/java/com/instinct/craftingkingdom/MainActivity.kt").readText()
        assertTrue(
            "the sell everything row does not show a total",
            src.contains("Texts.s(R.string.sell_everything, Engine.fmt(Engine.sellAllValue(s)))")
        )
    }
}
