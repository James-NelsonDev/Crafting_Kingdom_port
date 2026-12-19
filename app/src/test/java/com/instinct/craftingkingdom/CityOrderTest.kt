package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The city's list of what he holds has to sit in the same place every visit. It used to come out in
 * whatever order the goods happened to reach the store, so the same good was somewhere new each
 * time and he had to hunt for it. It now follows his map: each site's goods together, sites in the
 * order he set, goods in the order they are made.
 */
class CityOrderTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun store(vararg goods: Pair<Int, Int>): GameState {
        val s = GameState()
        s.storageCap = 10_000
        for ((id, have) in goods) s.storage[id] = have
        return s
    }

    @Test
    fun theGoodsComeOutInMapOrderNotInTheOrderTheyWereStored() {
        // stored back to front: Jeweler, Quarry, Lumberyard
        val s = store(24 to 1, 13 to 4, 3 to 2, 1 to 7)
        assertEquals(listOf(1, 3, 13, 24), stockedGoods(s).map { it.first })
    }

    @Test
    fun goodsFromTheSameSiteKeepTheOrderTheyAreMadeIn() {
        val s = store(3 to 2, 1 to 7, 2 to 5)
        assertEquals(listOf(1, 2, 3), stockedGoods(s).map { it.first })
    }

    @Test
    fun anEmptyGoodStaysOutOfTheList() {
        val s = store(1 to 7, 13 to 0)
        assertEquals(listOf(1), stockedGoods(s).map { it.first })
    }

    @Test
    fun theCityRowsFollowTheSameOrder() {
        val s = store(24 to 1, 13 to 4, 1 to 7)
        val texts = cityRows(s, act = { }, navigate = { }, setAmount = { }).map { it.text }
        val at = listOf(1, 13, 24).map { id ->
            texts.indexOfFirst { it.startsWith(Data.product(id)!!.display) }
        }
        assertEquals("a good is missing from the city", 3, at.count { it >= 0 })
        assertEquals("the city list is out of order", at.sorted(), at)
    }
}
