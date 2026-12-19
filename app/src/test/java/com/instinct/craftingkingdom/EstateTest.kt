package com.instinct.craftingkingdom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * The estate runs to twenty levels. Storage extensions grow by ten per level, so the maximum is
 * 300 and the estate screen has to say so.
 */
class EstateTest {

    @Before
    fun setUp() {
        TestStrings.install()
        Data.loadFromText(File("src/main/assets/gamedata.json").readText())
    }

    @Test
    fun twentyLevelsInOrder() {
        assertEquals(20, Data.homesteadLevels.size)
        assertEquals((1..20).toList(), Data.homesteadLevels.map { it.level })
    }

    @Test
    fun everyRequiredProductExists() {
        for (lv in Data.homesteadLevels) {
            for (name in lv.requiredProducts) {
                if (name == "None") continue
                assertNotNull("level ${lv.level} wants $name, which is not a product", Data.productNamed(name))
            }
        }
    }

    @Test
    fun eachLevelAsksForTwoProductsAndMoreThanTheOneBefore() {
        var previous = 0L
        for (lv in Data.homesteadLevels) {
            val needs = lv.requiredProducts.zip(lv.requiredCounts)
                .filter { it.first != "None" && it.second > 0 }
            assertEquals("level ${lv.level} should ask for two goods", 2, needs.size)
            val worth = needs.sumOf { (name, count) ->
                (Data.productNamed(name)?.sale ?: 0L) * count
            }
            assertTrue("level ${lv.level} is worth $worth, not more than the level before it", worth > previous)
            previous = worth
        }
    }

    @Test
    fun theLastLevelIsTheJewelerAndWorkshopCeiling() {
        val last = Data.homesteadLevels.last()
        assertEquals(listOf("Crown", "Gown"), last.requiredProducts.filter { it != "None" })
        assertEquals(listOf(8000, 8000), last.requiredCounts.take(2))
    }

    @Test
    fun storageExtensionsTopOutAtThreeHundred() {
        val s = GameState()
        assertEquals(100, s.storageExtensionSize())
        s.estateLevelsBuilt = 14
        s.estateLevel = 14
        assertEquals(240, s.storageExtensionSize())
        s.estateLevelsBuilt = 20
        s.estateLevel = 20
        assertEquals(300, s.storageExtensionSize())
    }

    @Test
    fun theEstateReportsDoneAfterTwentyLevels() {
        val s = GameState()
        for (level in 1..20) {
            val req = Engine.estateRequirements(s)
            assertNotNull("level $level has no requirements", req)
            s.estateLevelsBuilt++
            s.estateLevel = s.estateLevelsBuilt
        }
        assertNull("there should be nothing left to build", Engine.estateRequirements(s))
        assertEquals(20, s.estateLevelsBuilt)
        assertEquals(300, s.storageExtensionSize())
    }
}
