package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import org.json.JSONObject

/**
 * Money is held in 64 bit whole numbers from the file on disk to the words he hears. This holds the
 * top of the game down: the top of the storage ladder, the top Bag of Gold rung, and chest scaling
 * stacked on top of it, with nothing wrapping and nothing rounded away.
 */
class SixtyFourBitTest {

    private val minute = 60_000L
    private val now = 1_000_000_000_000L

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun topOfTheLadder(): GameState {
        val s = GameState()
        s.gold = Long.MAX_VALUE / 2
        repeat(200) {
            s.gold = Long.MAX_VALUE / 2
            Engine.extendStorage(s)
        }
        return s
    }

    @Test
    fun theLastStorageExtensionCostsTheCapAndNotOneGold() {
        val s = topOfTheLadder()
        assertEquals("the price did not reach its cap", Tuning.MAX_STORAGE_PRICE, s.nextStoragePrice)
        assertTrue("the last extension costs one gold again", s.storageExtensionPrice() > 1_000_000)
    }

    @Test
    fun thePriceNeverFallsAnywhereAlongTheLadder() {
        val s = GameState()
        var last = s.nextStoragePrice
        var lastCharged = s.storageExtensionPrice()
        repeat(200) {
            s.gold = Long.MAX_VALUE / 2
            Engine.extendStorage(s)
            val price = s.nextStoragePrice
            val charged = s.storageExtensionPrice()
            assertTrue("the price fell from $last to $price", price >= last)
            assertTrue("the charged price fell from $lastCharged to $charged", charged >= lastCharged)
            assertTrue("a price went negative", price > 0 && charged > 0)
            last = price
            lastCharged = charged
        }
    }

    @Test
    fun theTopBagOfGoldRungIsExact() {
        val s = GameState()
        s.claims.addAll(Data.quests.filter { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }.map { it.id })
        assertEquals("the rung count changed", 20, Engine.bagOfGoldRungs(s))
        assertEquals("the top rate is wrong", 209_715_200L, Engine.bagOfGoldRate(s))
    }

    @Test
    fun oneMinuteAtTheTopRungPaysItsRateExactly() {
        val s = GameState()
        s.claims.addAll(Data.quests.filter { it.taskType == "MinMoneyInBank" && it.rewardType == "InstantMoney" }.map { it.id })
        val boost = Data.boosts.first { it.rewardType == "InstantMoney" }
        // an activation now costs a minute of the rate, so give him that much before he buys one
        s.gold = Engine.boostCost(s)
        Engine.activateBoost(s, 0, boost.id, now)
        s.gold = 0
        // tick every second for a minute, the way the app does
        for (t in 1..60) Engine.tickBoosts(s, now + t * 1_000L)
        assertEquals("a minute at the top rate paid something else", 209_715_200L, s.gold)
    }

    @Test
    fun chestScalingOnTopOfEverythingStaysExactAndPositive() {
        val s = GameState()
        s.ascensions = 100
        s.claims.addAll(Data.quests.filter { it.rewardType == "TreasureChestValue" }.map { it.id })
        Engine.tickChest(s, now)
        val gold = Engine.chestValue(s)
        assertTrue("the chest is worth nothing", gold > 0)
        assertTrue("the chest wrapped", gold < Long.MAX_VALUE / 2)
        assertEquals("the ascension scaling is wrong", (200L..999L).let { it.first * 101 <= gold }, gold >= 200L * 101)
    }

    @Test
    fun aSaveAtTheTopOfTheRangeComesBackExactly() {
        val s = GameState()
        s.gold = 9_000_000_000_000_000_000L
        s.nextStoragePrice = Tuning.MAX_STORAGE_PRICE
        s.chestGold = 4_000_000_000_000_000_000L
        s.sold[1] = 3_000_000_000_000_000_000L
        s.produced[1] = 2_000_000_000_000_000_000L
        s.questBaseline["Sell_Logs_00"] = 1_000_000_000_000_000_000L
        s.boostSlots[0].paid = 5_000_000_000_000_000_000L
        s.boostSlots[0].boostId = "BagOfGold"
        s.boostSlots[0].expiresAt = Long.MAX_VALUE / 4

        val back = GameState.fromJson(JSONObject(s.toJson().toString()))
        assertEquals(s.gold, back.gold)
        assertEquals(s.nextStoragePrice, back.nextStoragePrice)
        assertEquals(s.chestGold, back.chestGold)
        assertEquals(s.sold[1], back.sold[1])
        assertEquals(s.produced[1], back.produced[1])
        assertEquals(s.questBaseline["Sell_Logs_00"], back.questBaseline["Sell_Logs_00"])
        assertEquals(s.boostSlots[0].paid, back.boostSlots[0].paid)
    }

    @Test
    fun anOldSaveStillLoads() {
        // a save from before any of this work: only the fields that existed then, as plain numbers
        val old = JSONObject(
            """
            {"gold": 1234567890123, "storageCap": 400, "storageExtensions": 3,
             "estateLevel": 2, "ascensions": 1, "nextStoragePrice": 1500,
             "storage": {"1": 40, "5": 7}, "sold": {"1": 900000000000},
             "produced": {"1": 5}, "recipes": [1, 2], "claims": ["Sell_Logs_00"],
             "questBaseline": {"Sell_Logs_00": 100}, "princessStamp": 3,
             "princessLastGiftDay": 20000, "princessFavour": 30, "chestAt": 0,
             "chestGold": 0, "chestIndex": -1, "chestsOpened": 4, "boostsUsed": 2}
            """.trimIndent()
        )
        val s = GameState.fromJson(old)
        assertEquals(1_234_567_890_123L, s.gold)
        assertEquals(900_000_000_000L, s.sold[1])
        assertEquals(40, s.storage[1])
        assertEquals(3, s.princessStamp)
        assertEquals(4, s.chestsOpened)
    }
}
