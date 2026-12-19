package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import org.json.JSONObject

/**
 * The storage extension price multiplies by one and a half each time, and after about 115 extensions
 * it ran past what a 64 bit number holds and wrapped to a negative price, which the port then
 * charged as one gold. That is a bug whatever the curve ends up being, so the price stops at a cap
 * that is still safe to work with. Nothing he pays today changes.
 */
class StoragePriceWrapTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    private fun stateWithGold(): GameState {
        val s = GameState()
        s.gold = Long.MAX_VALUE / 4
        return s
    }

    @Test
    fun thePriceNeverWrapsHoweverManyExtensionsHeBuys() {
        val s = stateWithGold()
        var last = s.nextStoragePrice
        repeat(200) {
            s.gold = Long.MAX_VALUE / 4
            Engine.extendStorage(s)
            val price = s.nextStoragePrice
            assertTrue("the price went to $price", price > 0)
            assertTrue("the price went down from $last to $price", price >= last)
            assertTrue("the price went past its cap", price <= Tuning.MAX_STORAGE_PRICE)
            last = price
        }
    }

    @Test
    fun thePriceHeIsChargedStaysInsideSixtyFourBits() {
        val s = stateWithGold()
        s.nextStoragePrice = Tuning.MAX_STORAGE_PRICE
        val charged = s.storageExtensionPrice()
        assertTrue("the charged price is negative", charged > 0)
        assertTrue("the charged price wrapped", charged < Long.MAX_VALUE / 2)
    }

    @Test
    fun aSaveWithAWrappedPriceIsRepairedWhenItLoads() {
        val wrapped = JSONObject().put("gold", 500).put("nextStoragePrice", -4_000_000_000_000_000_000L)
        val s = GameState.fromJson(wrapped)
        assertTrue("a wrapped price came back negative", s.nextStoragePrice > 0)
        assertTrue(s.nextStoragePrice <= Tuning.MAX_STORAGE_PRICE)
    }

    @Test
    fun aNormalPriceIsLeftExactlyAsItIs() {
        val s = GameState()
        assertEquals(Tuning.STORAGE_EXTENSION_BASE_PRICE, s.nextStoragePrice)
        s.gold = 10_000
        Engine.extendStorage(s)
        assertEquals("the ordinary curve changed", 450L, s.nextStoragePrice)
    }
}
