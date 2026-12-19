package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * A percentage reward that comes to less than a gold used to round down to nothing: one percent on a
 * good that sells for 5 gold left the price at 5, so about 150 quests paid no money at all until the
 * good got expensive. Money he receives now rounds up, so a reward is never worth zero.
 */
class RewardRoundingTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun onePercentOnACheapGoodIsStillAGold() {
        val cheapest = Data.products.minOf { it.sale }
        assertEquals("one percent of $cheapest rounded away to nothing", cheapest + 1, GameState().applyPctUpPublic(cheapest, 1))
        assertEquals("a reward of nothing must not raise the price", cheapest, GameState().applyPctUpPublic(cheapest, 0))
    }

    @Test
    fun everySalesRewardPaysSomethingOnEveryGood() {
        val s = GameState()
        val bare = Data.products.associate { it.id to s.salePrice(it) }
        for (q in Data.quests.filter { it.rewardType == "SalesPrice" && it.rewardValue > 0 }) {
            val with = GameState()
            with.claims.add(q.id)
            for (p in Data.products) {
                if (p.location != q.affectedLocation) continue
                assertTrue(
                    "${q.id} pays nothing on ${p.name}",
                    with.salePrice(p) > bare.getValue(p.id)
                )
            }
        }
    }

    @Test
    fun aBiggerRewardStillPaysMore() {
        val base = Data.products.map { it.sale }.sorted()[Data.products.size / 2]
        val five = GameState().applyPctUpPublic(base, 5)
        val ten = GameState().applyPctUpPublic(base, 10)
        assertTrue("five percent pays $five and ten percent pays $ten", ten > five)
    }

    @Test
    fun thePrincessFavourIsNotLostToRounding() {
        val s = GameState()
        val cheapest = Data.products.minBy { it.sale }
        val bare = s.salePrice(cheapest)
        s.princessFavour = 1
        assertEquals("one percent of favour rounded away", bare + 1, s.salePrice(cheapest))
    }

    @Test
    fun aCheapGoodGetsAWholeGoldFromAnyReward() {
        // the flip side of rounding up: on a good worth one gold, even one percent is a whole gold
        val cheapest = Data.products.minOf { it.sale }
        assertEquals(cheapest + 1, GameState().applyPctUpPublic(cheapest, 1))
    }

    @Test
    fun aChestRewardIsNeverWorthZero() {
        val s = GameState()
        s.chestGold = 200
        val bare = Engine.chestValue(s)
        s.claims.add(Data.quests.first { it.rewardType == "TreasureChestValue" }.id)
        assertTrue("a chest reward paid nothing", Engine.chestValue(s) > bare)
    }
}
